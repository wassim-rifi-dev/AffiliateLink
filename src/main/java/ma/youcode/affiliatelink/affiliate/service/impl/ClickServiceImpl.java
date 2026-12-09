package ma.youcode.affiliatelink.affiliate.service.impl;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.model.entity.Click;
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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;
import java.util.stream.IntStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClickServiceImpl implements ClickService {

    private final ParticipationRepository participationRepository;

    private final ClickRepository clickRepository;

    private final OfferApi offerApi;

    @Transactional
    @Override
    public String registerClick(String affiliateCode, HttpServletRequest request) {

        Participation participation = participationRepository.findByAffiliateCode(affiliateCode)
                .orElseThrow(() -> new AffiliateLinkNotFoundException("Affiliate link not found"));

        if (participation.getStatus() != ParticipationStatus.ACTIVE) {
            log.warn("Click rejected: participation not active, participationId={}, status={}", participation.getId(), participation.getStatus());
            throw new BusinessRuleException("This affiliate link is no longer active");
        }

        if (!offerApi.isActiveCampaign(participation.getCampaignId())) {
            log.warn("Click rejected: campaign not active, participationId={}, campaignId={}", participation.getId(), participation.getCampaignId());
            throw new BusinessRuleException("The campaign of this affiliate link is no longer active");
        }

        String landingUrl = offerApi.findLandingUrl(participation.getCampaignId())
                .orElseThrow(() -> new CampaignNotFoundException("Campaign not found with id: " + participation.getCampaignId()));

        String ipHash = hashIp(request.getRemoteAddr());

        boolean billable = !clickRepository.existsByParticipationIdAndIpHashAndClickedAtAfter(
                participation.getId(), ipHash, LocalDateTime.now().minusHours(24));

        Click click = clickRepository.save(Click.builder()
                .clickId(generateUniqueClickId())
                .participationId(participation.getId())
                .ipHash(ipHash)
                .billable(billable)
                .build());

        log.info("Click recorded: clickId={}, participationId={}, campaignId={}, billable={}",
                click.getClickId(), participation.getId(), participation.getCampaignId(), billable);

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
