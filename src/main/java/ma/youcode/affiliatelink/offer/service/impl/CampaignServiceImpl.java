package ma.youcode.affiliatelink.offer.service.impl;

import ma.youcode.affiliatelink.common.exception.*;
import ma.youcode.affiliatelink.offer.service.CampaignService;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.offer.dto.request.CreateCampaignRequestDTO;
import ma.youcode.affiliatelink.offer.dto.request.UpdateCampaignStatusRequestDTO;
import ma.youcode.affiliatelink.offer.dto.response.CampaignResponseDTO;
import ma.youcode.affiliatelink.offer.mapper.CampaignMapper;
import ma.youcode.affiliatelink.offer.model.entity.Campaign;
import ma.youcode.affiliatelink.offer.model.entity.Offer;
import ma.youcode.affiliatelink.offer.model.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import ma.youcode.affiliatelink.offer.repository.OfferRepository;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.offer.CampagneMiseEnPause;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class CampaignServiceImpl implements CampaignService {
    private final CampaignRepository campaignRepository;
    private final OfferRepository offerRepository;
    private final CampaignMapper campaignMapper;
    private final ProfileApi profileApi;
    private final ApplicationEventPublisher eventPublisher;
    private final io.micrometer.core.instrument.MeterRegistry meterRegistry;

    @Transactional
    @Override
    public CampaignResponseDTO createCampaign(Long offerId, CreateCampaignRequestDTO dto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Profile is not authenticated");
        }

        Profile profile = profileApi.findProfileByEmail(authentication.getName())
                .orElseThrow(() -> new ProfileNotExistException("Advertiser not found."));

        if (!(profile instanceof Advertiser)) {
            log.warn("Profile with id={} is not a advertiser", profile.getId());
            throw new AccessDeniedException("Advertiser not found.");
        }

        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new OfferNotFoundException("Offer not found with id: " + offerId));

        if (!offer.getAdvertiserId().equals(profile.getId())) {
            throw new AdvertiserDoesNotOwnOfferException("This advertiser don't have access for this offer.");
        }

        if (!profileApi.isActiveAdvertiser(offer.getAdvertiserId())) {
            log.warn("Campaign creation rejected: advertiser not active, offerId={}, advertiserId={}",
                    offerId, offer.getAdvertiserId());
            throw new BusinessRuleException("Advertiser owning the offer must be active to create a campaign");
        }

        Campaign campaign = new Campaign(
                dto.name(), dto.startDate(), dto.endDate(),
                dto.budget(), dto.payoutModel(), dto.payoutValue()
        );
        offer.addCampaign(campaign);

        Campaign createdCampaign = campaignRepository.save(campaign);

        log.info("Campaign created: campaignId={}, offerId={}, status={}",
                createdCampaign.getId(), offerId, createdCampaign.getStatus());

        return campaignMapper.toResponseDTO(createdCampaign);
    }

    @Transactional
    @Override
    public void updateStatus(Long id, UpdateCampaignStatusRequestDTO dto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Profile is not authenticated");
        }

        Profile profile = profileApi.findProfileByEmail(authentication.getName())
                .orElseThrow(() -> new ProfileNotExistException("Advertiser not found."));

        if (!(profile instanceof Advertiser)) {
            log.warn("Profile with id={} is not a advertiser", profile.getId());
            throw new AccessDeniedException("Advertiser not found.");
        }

        Campaign campaign = campaignRepository.findById(id)
                .orElseThrow(() -> new CampaignNotFoundException("Campaign not found with id: " + id));

        if (!campaign.getOffer().getAdvertiserId().equals(profile.getId())) {
            throw new AdvertiserDoesNotOwnOfferException("This advertiser don't have access for this offer.");
        }

        if (!profileApi.isActiveAdvertiser(profile.getId())) {
            log.warn("Campaign status update rejected: advertiser not active, campaignId={}, advertiserId={}",
                    id, profile.getId());
            throw new BusinessRuleException("Advertiser must be active to change a campaign status");
        }

        CampaignStatus previousStatus = campaign.getStatus();

        try {
            campaign.transitionTo(dto.status(), LocalDate.now());
        } catch (InvalidStatusTransitionException exception) {
            log.warn("Campaign status transition refused: campaignId={}, from={}, to={}",
                    id, previousStatus, dto.status());
            throw exception;
        } catch (BusinessRuleException exception) {
            log.warn("Campaign activation refused, end date passed: campaignId={}, endDate={}",
                    id, campaign.getEndDate());
            throw exception;
        }

        log.info("Campaign status changed: campaignId={}, from={}, to={}",
                id, previousStatus, campaign.getStatus());

        if (campaign.getStatus() == CampaignStatus.PAUSED) {
            publishPaused(campaign.getId(), CampagneMiseEnPause.Reason.PAUSED_BY_ADVERTISER);
        }
    }

    @Transactional
    @Override
    public void pauseActiveCampaignsOfAdvertiser(Long advertiserId) {
        List<Campaign> activeCampaigns =
                campaignRepository.findByOfferAdvertiserIdAndStatus(advertiserId, CampaignStatus.ACTIVE);

        activeCampaigns.forEach(campaign -> {
            campaign.pause();
            publishPaused(campaign.getId(), CampagneMiseEnPause.Reason.ADVERTISER_SUSPENDED);
        });

        log.info("Active campaigns paused for suspended advertiser: advertiserId={}, pausedCount={}",
                advertiserId, activeCampaigns.size());
    }

    @Transactional
    @Override
    public void pauseCampaignForExhaustedBudget(Long campaignId) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new CampaignNotFoundException("Campaign not found with id: " + campaignId));

        // the event may be delivered again (publication registry): only an ACTIVE campaign is paused
        if (campaign.getStatus() != CampaignStatus.ACTIVE) {
            log.info("Budget exhausted but campaign not active, nothing to do: campaignId={}, status={}",
                    campaignId, campaign.getStatus());
            return;
        }

        campaign.pause();

        log.debug("Budget exhausted: campaignId={}, budget={}, remaining={}",
                campaignId, campaign.getBudget(), campaign.getRemainingBudget());

        publishPaused(campaignId, CampagneMiseEnPause.Reason.BUDGET_EPUISE);
    }

    /** Published inside the current transaction: delivered to listeners only once it commits. */
    private void publishPaused(Long campaignId, CampagneMiseEnPause.Reason reason) {
        eventPublisher.publishEvent(new CampagneMiseEnPause(campaignId, reason));

        switch (reason) {
            case BUDGET_EPUISE -> meterRegistry.counter("affiliate.campagnes.pauses", "cause", "budget_epuise").increment();
            case ADVERTISER_SUSPENDED -> meterRegistry.counter("affiliate.campagnes.pauses", "cause", "advertiser_suspendu").increment();
            default -> { }
        }

        log.info("Campaign paused: campaignId={}, reason={}", campaignId, reason);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<CampaignResponseDTO> getCampaigns(CampaignStatus status, Pageable pageable) {
        log.debug("Listing campaigns: status={}, page={}, size={}, sort={}",
                status, pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());

        Page<Campaign> campaigns = (status == null)
                ? campaignRepository.findAll(pageable)
                : campaignRepository.findByStatus(status, pageable);

        return campaigns.map(campaignMapper::toResponseDTO);
    }
}
