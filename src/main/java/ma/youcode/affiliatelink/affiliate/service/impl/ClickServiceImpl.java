package ma.youcode.affiliatelink.affiliate.service.impl;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.config.ClickProperties;
import ma.youcode.affiliatelink.affiliate.model.entity.Click;
import ma.youcode.affiliatelink.affiliate.model.entity.Commission;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.service.BudgetExhaustionPublisher;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.model.enums.PayoutModel;
import ma.youcode.affiliatelink.affiliate.model.entity.Participation;
import ma.youcode.affiliatelink.affiliate.model.enums.ParticipationStatus;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.ClickService;
import ma.youcode.affiliatelink.common.exception.AffiliateLinkNotFoundException;
import ma.youcode.affiliatelink.common.exception.BusinessRuleException;
import ma.youcode.affiliatelink.common.exception.CampaignNotFoundException;
import ma.youcode.affiliatelink.offer.OfferApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClickServiceImpl implements ClickService {

    private final ParticipationRepository participationRepository;

    private final ClickRepository clickRepository;

    private final OfferApi offerApi;

    private final CommissionRepository commissionRepository;

    private final BudgetExhaustionPublisher budgetExhaustionPublisher;

    private final ClickProperties clickProperties;

    private final MeterRegistry meterRegistry;

    @Transactional
    @Override
    public String registerClick(String affiliateCode, HttpServletRequest request) {

        Participation participation = participationRepository.findByAffiliateCode(affiliateCode)
                .orElseThrow(() -> {
                    log.warn("Click rejected: reason={}, affiliateCode={}", "UNKNOWN_AFFILIATE_LINK", affiliateCode);
                    return new AffiliateLinkNotFoundException("Affiliate link not found");
                });

        if (participation.getStatus() != ParticipationStatus.ACTIVE) {
            log.warn("Click rejected: reason={}, participationId={}, campaignId={}, participationStatus={}",
                    "PARTICIPATION_NOT_ACTIVE", participation.getId(), participation.getCampaignId(),
                    participation.getStatus());
            throw new BusinessRuleException("This affiliate link is no longer active");
        }

        if (!offerApi.isActiveCampaign(participation.getCampaignId())) {
            log.warn("Click rejected: reason={}, participationId={}, campaignId={}",
                    "CAMPAIGN_NOT_ACTIVE", participation.getId(), participation.getCampaignId());
            throw new BusinessRuleException("The campaign of this affiliate link is no longer active");
        }

        String landingUrl = offerApi.findLandingUrl(participation.getCampaignId())
                .orElseThrow(() -> new CampaignNotFoundException("Campaign not found with id: " + participation.getCampaignId()));

        String ipHash = hashIp(request.getRemoteAddr());

        boolean billable = !clickRepository.existsByParticipationIdAndIpHashAndClickedAtAfter(
                participation.getId(), ipHash, LocalDateTime.now().minus(clickProperties.billableInterval()));

        // CPC: every billable click is paid, charged to the budget under the campaign row lock
        CampaignInfo campaign = offerApi.findCampaign(participation.getCampaignId())
                .orElseThrow(() -> new CampaignNotFoundException("Campaign not found with id: " + participation.getCampaignId()));
        Optional<BigDecimal> remainingBudget = Optional.empty();

        if (billable && campaign.payoutModel() == PayoutModel.CPC) {
            remainingBudget = offerApi.tryReserveBudget(campaign.id(), campaign.payoutValue());
            if (remainingBudget.isEmpty()) {
                // what is left cannot pay one more click: the visitor is still redirected, the click is not paid
                billable = false;
                log.warn("CPC click not paid: reason={}, participationId={}, campaignId={}, cpc={}",
                        "BUDGET_TOO_LOW", participation.getId(), campaign.id(), campaign.payoutValue());
                budgetExhaustionPublisher.publish(campaign.id(), "remaining budget lower than CPC");
            }
        }

        Click click = clickRepository.save(Click.builder()
                .clickId(generateUniqueClickId())
                .participationId(participation.getId())
                .ipHash(ipHash)
                .billable(billable)
                .build());

        meterRegistry.counter("affiliate.clics", "facturable", String.valueOf(billable)).increment();

        if (remainingBudget.isPresent()) {
            Commission commission = commissionRepository.save(Commission.builder()
                    .clickId(click.getClickId())
                    .campaignId(campaign.id())
                    .publisherId(participation.getPublisherId())
                    .advertiserId(campaign.advertiserId())
                    .amount(campaign.payoutValue())
                    .build());

            meterRegistry.counter("affiliate.commissions", "modele", "CPC").increment();

            log.info("Commission created: commissionId={}, source={}, clickId={}, campaignId={}, publisherId={}, "
                            + "amount={}, status={}, remainingBudget={}",
                    commission.getId(), "CLICK", click.getClickId(), campaign.id(), participation.getPublisherId(),
                    campaign.payoutValue(), commission.getStatus(), remainingBudget.get());

            // budget reached 0: BudgetEpuise -> offer pauses the campaign -> participations suspended
            budgetExhaustionPublisher.publishIfExhausted(campaign.id(), remainingBudget.get());
        }

        log.info("Click recorded: clickId={}, participationId={}, campaignId={}, publisherId={}, payoutModel={}, "
                        + "billable={}",
                click.getClickId(), participation.getId(), participation.getCampaignId(),
                participation.getPublisherId(), campaign.payoutModel(), billable);

        return UriComponentsBuilder.fromUriString(landingUrl)
                .queryParam("click_id", click.getClickId())
                .build()
                .toUriString();
    }

    private UUID generateUniqueClickId() {

        return IntStream.range(0, 5)
                .mapToObj(i -> UUID.randomUUID())
                .filter(id -> !clickRepository.existsByClickId(id))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Could not generate a unique click id"));
    }

    private static String hashIp(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
