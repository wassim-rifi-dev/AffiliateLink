package ma.youcode.affiliatelink.affiliate.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResponseDTO;
import ma.youcode.affiliatelink.affiliate.config.AffiliateLinkProperties;
import ma.youcode.affiliatelink.affiliate.mapper.ParticipationMapper;
import ma.youcode.affiliatelink.affiliate.model.entity.Participation;
import ma.youcode.affiliatelink.affiliate.model.enums.ParticipationStatus;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.ParticipationService;
import ma.youcode.affiliatelink.common.exception.AlreadyParticipatingException;
import ma.youcode.affiliatelink.common.exception.BusinessRuleException;
import ma.youcode.affiliatelink.common.exception.CampaignNotFoundException;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.UUID;
import java.util.stream.IntStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParticipationServiceImpl implements ParticipationService {

    private final SecureRandom random = new SecureRandom();

    private final ParticipationRepository participationRepository;

    private final ParticipationMapper participationMapper;

    private final ProfileApi profileApi;

    private final OfferApi offerApi;

    private final AffiliateLinkProperties affiliateLinkProperties;

    @Transactional
    @Override
    public ParticipationResponseDTO joinCampaign(Long campaignId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Profile is not authenticated");
        }

        Profile profile = profileApi.findProfileByEmail(authentication.getName())
                .orElseThrow(() -> new ProfileNotExistException("Publisher not found."));

        if (!(profile instanceof Publisher)) {
            log.warn("Join campaign rejected: profile is not a publisher, profileId={}", profile.getId());
            throw new AccessDeniedException("Only publishers can join a campaign.");
        }

        if (profile.getStatus() != ProfileStatus.ACTIVE) {
            log.warn("Join campaign rejected: publisher not active, publisherId={}, status={}", profile.getId(), profile.getStatus());
            throw new BusinessRuleException("Publisher account must be active to join a campaign");
        }

        if (!offerApi.campaignExists(campaignId)) {
            throw new CampaignNotFoundException("Campaign not found with id: " + campaignId);
        }

        if (!offerApi.isActiveCampaign(campaignId)) {
            log.warn("Join campaign rejected: campaign not active, campaignId={}, publisherId={}", campaignId, profile.getId());
            throw new BusinessRuleException("Campaign must be active to be joined");
        }

        if (participationRepository.existsByPublisherIdAndCampaignId(profile.getId(), campaignId)) {
            log.warn("Join campaign rejected: already participating, campaignId={}, publisherId={}", campaignId, profile.getId());
            throw new AlreadyParticipatingException("Publisher already participates in this campaign");
        }

        Participation participation = Participation.builder()
                .publisherId(profile.getId())
                .campaignId(campaignId)
                .affiliateCode(generateUniqueAffiliateCode())
                .build();

        Participation saved = participationRepository.save(participation);

        log.info("Publisher joined campaign: participationId={}, campaignId={}, publisherId={}", saved.getId(), campaignId, profile.getId());

        return participationMapper.toResponseDTO(saved, buildAffiliateLink(saved.getAffiliateCode()));
    }

    private String generateUniqueAffiliateCode() {
        return IntStream.range(0, 5)
                .mapToObj(i -> UUID.randomUUID().toString().replace("-", "").substring(0, affiliateLinkProperties.codeLength()))
                .filter(code -> !participationRepository.existsByAffiliateCode(code))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unable to generate unique code"));
    }

    private String buildAffiliateLink(String affiliateCode) {
        return affiliateLinkProperties.baseUrl() + "/" + affiliateCode;
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ParticipationResponseDTO> getMyParticipations(ParticipationStatus status, Pageable pageable) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Profile is not authenticated");
        }

        Profile profile = profileApi.findProfileByEmail(authentication.getName())
                .orElseThrow(() -> new ProfileNotExistException("Publisher not found."));

        if (!(profile instanceof Publisher)) {
            throw new AccessDeniedException("Only publishers have participations.");
        }

        Page<Participation> page = status == null
                ? participationRepository.findByPublisherId(profile.getId(), pageable)
                : participationRepository.findByPublisherIdAndStatus(profile.getId(), status, pageable);

        return page.map(participation ->
                participationMapper.toResponseDTO(participation, buildAffiliateLink(participation.getAffiliateCode())));
    }

    @Transactional
    @Override
    public int suspendParticipationsOfCampaign(Long campaignId) {
        int suspended = participationRepository.updateStatusByCampaignId(
                campaignId, ParticipationStatus.ACTIVE, ParticipationStatus.SUSPENDED);

        log.info("Participations suspended, campaign paused: campaignId={}, suspendedCount={}", campaignId, suspended);

        return suspended;
    }
}
