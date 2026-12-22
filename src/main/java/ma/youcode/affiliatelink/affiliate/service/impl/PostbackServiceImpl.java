package ma.youcode.affiliatelink.affiliate.service.impl;

import ma.youcode.affiliatelink.affiliate.service.BudgetExhaustionPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.config.AttributionProperties;
import ma.youcode.affiliatelink.affiliate.dto.request.PostbackRequestDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;
import ma.youcode.affiliatelink.affiliate.mapper.ConversionMapper;
import ma.youcode.affiliatelink.affiliate.model.entity.Click;
import ma.youcode.affiliatelink.affiliate.model.entity.Commission;
import ma.youcode.affiliatelink.affiliate.model.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.model.entity.Participation;
import ma.youcode.affiliatelink.affiliate.model.enums.ConversionType;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.PostbackService;
import ma.youcode.affiliatelink.common.exception.BudgetExhaustedException;
import ma.youcode.affiliatelink.common.exception.BusinessRuleException;
import ma.youcode.affiliatelink.common.enums.RaisonRefus;
import ma.youcode.affiliatelink.common.exception.CampaignNotFoundException;
import ma.youcode.affiliatelink.common.exception.ClickOfAnotherAdvertiserException;
import ma.youcode.affiliatelink.common.exception.PostbackNotAllowedException;
import ma.youcode.affiliatelink.common.exception.ClickNotFoundException;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import ma.youcode.affiliatelink.common.exception.PostbackRefusal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostbackServiceImpl implements PostbackService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final ClickRepository clickRepository;

    private final ParticipationRepository participationRepository;

    private final ConversionRepository conversionRepository;

    private final CommissionRepository commissionRepository;

    private final ConversionMapper conversionMapper;

    private final ProfileApi profileApi;

    private final OfferApi offerApi;

    private final BudgetExhaustionPublisher budgetExhaustionPublisher;

    /** A conversion is only attributed if it happens within affiliate.attribution.window after the click. */
    private final AttributionProperties attributionProperties;

    private final MeterRegistry meterRegistry;

    private final ObservationRegistry observationRegistry;

    @Transactional
    @Override
    public PostbackResult declareConversion(PostbackRequestDTO dto) {
        // One observation = one span (HTTP request > postback > SQL queries) + one timer "affiliate.postbacks",
        // both tagged with resultat (accepte, doublon, refuse) and raison (AUCUNE unless refused).
        Observation observation = Observation.createNotStarted("affiliate.postbacks", observationRegistry)
                .contextualName("postback")
                .lowCardinalityKeyValue("resultat", "refuse")
                .lowCardinalityKeyValue("raison", RaisonRefus.AUCUNE.name())
                .start();
        try (Observation.Scope ignored = observation.openScope()) {
            PostbackResult result = process(dto);
            observation.lowCardinalityKeyValue("resultat", result.created() ? "accepte" : "doublon");
            return result;
        } catch (RuntimeException exception) {
            if (exception instanceof PostbackRefusal refusal && refusal.getRaison() != null) {
                observation.lowCardinalityKeyValue("raison", refusal.getRaison().name());
            }
            observation.error(exception);
            throw exception;
        } finally {
            observation.stop();
        }
    }

    private PostbackResult process(PostbackRequestDTO dto) {
        Profile advertiser = currentAdvertiser();

        // Find the click (404)
        Click click = clickRepository.findByClickId(dto.clickId())
                .orElseThrow(() -> unknownClick(dto, advertiser));

        Participation participation = participationRepository.findById(click.getParticipationId())
                .orElseThrow(() -> unknownClick(dto, advertiser));

        CampaignInfo campaign = offerApi.findCampaign(participation.getCampaignId())
                .orElseThrow(() -> new CampaignNotFoundException(
                        "Campaign not found with id: " + participation.getCampaignId()));

        // The click must belong to one of this advertiser's campaigns (403)
        if (!campaign.advertiserId().equals(advertiser.getId())) {
            log.warn("Postback rejected: reason={}, clickId={}, orderId={}, advertiserId={}, campaignId={}",
                    RaisonRefus.AUTRE_MARQUE, dto.clickId(), dto.orderId(), advertiser.getId(), campaign.id());
            throw new ClickOfAnotherAdvertiserException("This click does not belong to one of your campaigns");
        }

        // Same postback sent again: return the existing conversion (200)
        Optional<Conversion> existing = conversionRepository.findByClickIdAndOrderId(dto.clickId(), dto.orderId());
        if (existing.isPresent()) {
            log.info("Postback duplicate ignored: conversionId={}, clickId={}, orderId={}, campaignId={}",
                    existing.get().getId(), dto.clickId(), dto.orderId(), campaign.id());
            Commission existingCommission = commissionRepository.findByConversionId(existing.get().getId())
                    .orElse(null);
            return new PostbackResult(conversionMapper.toResponseDTO(existing.get(), existingCommission), false);
        }

        // Attribution window, affiliate.attribution.window (409)
        Duration attributionWindow = attributionProperties.window();
        LocalDateTime now = LocalDateTime.now();
        if (click.getClickedAt().plus(attributionWindow).isBefore(now)) {
            log.warn("Postback rejected: reason={}, clickId={}, orderId={}, campaignId={}, clickedAt={}, window={}",
                    RaisonRefus.FENETRE_DEPASSEE, dto.clickId(), dto.orderId(), campaign.id(), click.getClickedAt(),
                    attributionWindow);
            throw new BusinessRuleException(
                    "The conversion happened more than " + describe(attributionWindow) + " after the click",
                    RaisonRefus.FENETRE_DEPASSEE);
        }

        // The conversion must match the campaign payout model (409)
        BigDecimal commissionAmount = computeCommission(campaign, dto);

        // Charge the commission to the campaign budget under a row lock (409 "Budget épuisé").
        // Two simultaneous postbacks on the same campaign wait for each other here, so the second one
        // sees the budget already consumed by the first. Rolled back with this transaction on failure.
        BigDecimal remainingBudget;
        try {
            remainingBudget = offerApi.reserveBudget(campaign.id(), commissionAmount);
        } catch (BudgetExhaustedException exception) {
            log.warn("Postback rejected: reason={}, clickId={}, orderId={}, campaignId={}, commission={}",
                    exception.getRaison(), dto.clickId(), dto.orderId(), campaign.id(), commissionAmount);
            throw exception;
        }

        // Budget reached 0: tell the offer module (delivered only if this transaction commits)
        budgetExhaustionPublisher.publishIfExhausted(campaign.id(), remainingBudget);

        Conversion conversion = conversionRepository.save(Conversion.builder()
                .clickId(click.getClickId())
                .participationId(participation.getId())
                .campaignId(campaign.id())
                .publisherId(participation.getPublisherId())
                .orderId(dto.orderId())
                .type(dto.type())
                .amount(dto.amount())
                .build());

        Commission commission = commissionRepository.save(Commission.builder()
                .conversionId(conversion.getId())
                .campaignId(campaign.id())
                .publisherId(participation.getPublisherId())
                .advertiserId(campaign.advertiserId())
                .amount(commissionAmount)
                .build());

        meterRegistry.counter("affiliate.commissions", "modele",
                campaign.payoutModel() == ma.youcode.affiliatelink.offer.model.enums.PayoutModel.CPL ? "CPL" : "CPA").increment();

        log.info("Postback accepted: conversionId={}, clickId={}, orderId={}, campaignId={}, publisherId={}, type={}, "
                        + "saleAmount={}",
                conversion.getId(), dto.clickId(), dto.orderId(), campaign.id(), participation.getPublisherId(),
                dto.type(), dto.amount());
        log.info("Commission created: commissionId={}, source={}, conversionId={}, campaignId={}, publisherId={}, "
                        + "amount={}, status={}, remainingBudget={}",
                commission.getId(), "CONVERSION", conversion.getId(), campaign.id(), participation.getPublisherId(),
                commissionAmount, commission.getStatus(), remainingBudget);

        return new PostbackResult(conversionMapper.toResponseDTO(conversion, commission), true);
    }

    /** Unknown click id (404), logged as a refused postback before the exception is thrown. */
    private static ClickNotFoundException unknownClick(PostbackRequestDTO dto, Profile advertiser) {
        log.warn("Postback rejected: reason={}, clickId={}, orderId={}, advertiserId={}",
                RaisonRefus.CLIC_INCONNU, dto.clickId(), dto.orderId(), advertiser.getId());
        return new ClickNotFoundException("Click not found with id: " + dto.clickId());
    }

    /** "30 days", "12 hours", "45 minutes"... for error messages. */
    private static String describe(Duration duration) {
        if (duration.toSeconds() % 86400 == 0 && duration.toDays() > 0) {
            return duration.toDays() + " days";
        }
        if (duration.toSeconds() % 3600 == 0 && duration.toHours() > 0) {
            return duration.toHours() + " hours";
        }
        if (duration.toSeconds() % 60 == 0 && duration.toMinutes() > 0) {
            return duration.toMinutes() + " minutes";
        }
        return duration.toSeconds() + " seconds";
    }

    private Profile currentAdvertiser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            log.warn("Postback rejected: reason={}, cause={}", RaisonRefus.AUCUNE, "NOT_AUTHENTICATED");
            throw new PostbackNotAllowedException("Profile is not authenticated");
        }

        Profile profile = profileApi.findProfileByEmail(authentication.getName())
                .orElseThrow(() -> new ProfileNotExistException("Advertiser not found."));

        if (!(profile instanceof Advertiser)) {
            log.warn("Postback rejected: reason={}, profileId={}", RaisonRefus.AUCUNE, profile.getId());
            throw new PostbackNotAllowedException("Only advertisers can send a postback");
        }

        return profile;
    }

    /**
     * CPC pays clicks, never conversions. CPL pays leads. CPA_FIXED / CPA_PERCENT pay sales,
     * and CPA_PERCENT needs the sale amount to compute the commission.
     */
    private BigDecimal computeCommission(CampaignInfo campaign, PostbackRequestDTO dto) {
        BigDecimal commission = switch (campaign.payoutModel()) {
            case CPC -> null;
            case CPL -> dto.type() == ConversionType.LEAD ? campaign.payoutValue() : null;
            case CPA_FIXED -> dto.type() == ConversionType.SALE ? campaign.payoutValue() : null;
            case CPA_PERCENT -> dto.type() == ConversionType.SALE && dto.amount() != null
                    && dto.amount().compareTo(BigDecimal.ZERO) > 0
                    ? dto.amount().multiply(campaign.payoutValue()).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                    : null;
        };

        if (commission == null) {
            log.warn("Postback rejected: reason={}, clickId={}, orderId={}, campaignId={}, payoutModel={}, type={}",
                    RaisonRefus.TYPE_INCOMPATIBLE, dto.clickId(), dto.orderId(), campaign.id(),
                    campaign.payoutModel(), dto.type());
            throw new BusinessRuleException("Conversion of type " + dto.type()
                    + " is not compatible with a " + campaign.payoutModel() + " campaign",
                    RaisonRefus.TYPE_INCOMPATIBLE);
        }

        return commission;
    }
}
