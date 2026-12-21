package ma.youcode.affiliatelink.affiliate.service.impl;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResponseDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.EarningsResponseDTO;
import ma.youcode.affiliatelink.affiliate.mapper.CommissionMapper;
import ma.youcode.affiliatelink.affiliate.model.entity.Commission;
import ma.youcode.affiliatelink.affiliate.model.enums.CommissionDecision;
import ma.youcode.affiliatelink.affiliate.model.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.service.CommissionService;
import ma.youcode.affiliatelink.common.exception.CommissionNotFoundException;
import ma.youcode.affiliatelink.common.exception.InvalidStatusTransitionException;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommissionServiceImpl implements CommissionService {

    private final CommissionRepository commissionRepository;

    private final CommissionMapper commissionMapper;

    private final ProfileApi profileApi;

    private final OfferApi offerApi;

    private final MeterRegistry meterRegistry;

    @Transactional
    @Override
    public CommissionResponseDTO approve(Long commissionId) {
        Profile advertiser = currentProfile(Advertiser.class);
        Commission commission = lockOwnedCommission(commissionId, advertiser);

        try {
            commission.approve();
        } catch (InvalidStatusTransitionException exception) {
            log.warn("Commission validation refused: reason={}, commissionId={}, status={}",
                    "INVALID_STATUS_TRANSITION", commissionId, commission.getStatus());
            throw exception;
        }

        meterRegistry.counter("affiliate.commissions.decisions", "decision", "validee").increment();

        log.info("Commission validated: commissionId={}, campaignId={}, publisherId={}, advertiserId={}, amount={}, "
                        + "status={}",
                commissionId, commission.getCampaignId(), commission.getPublisherId(), advertiser.getId(),
                commission.getAmount(), commission.getStatus());

        return commissionMapper.toResponseDTO(commission);
    }

    @Transactional
    @Override
    public CommissionResponseDTO reject(Long commissionId, String reason) {
        Profile advertiser = currentProfile(Advertiser.class);
        Commission commission = lockOwnedCommission(commissionId, advertiser);

        try {
            commission.reject(reason);
        } catch (InvalidStatusTransitionException exception) {
            log.warn("Commission rejection refused: reason={}, commissionId={}, status={}",
                    "INVALID_STATUS_TRANSITION", commissionId, commission.getStatus());
            throw exception;
        }

        // REFUSEE gives the reserved amount back to the campaign budget (same lock as the reservation)
        BigDecimal remaining = offerApi.releaseBudget(commission.getCampaignId(), commission.getAmount());

        meterRegistry.counter("affiliate.commissions.decisions", "decision", "refusee").increment();

        log.info("Commission rejected: commissionId={}, campaignId={}, publisherId={}, advertiserId={}, amount={}, "
                        + "status={}, remainingBudget={}",
                commissionId, commission.getCampaignId(), commission.getPublisherId(), advertiser.getId(),
                commission.getAmount(), commission.getStatus(), remaining);

        return commissionMapper.toResponseDTO(commission);
    }

    @Transactional
    @Override
    public CommissionResponseDTO review(Long commissionId, CommissionDecision decision, String reason) {
        return switch (decision) {
            case VALIDER -> approve(commissionId);
            case REFUSER -> reject(commissionId, reason);
        };
    }

    @Transactional(readOnly = true)
    @Override
    public Page<CommissionResponseDTO> getMyCommissions(CommissionStatus status, Pageable pageable) {
        Profile profile = currentProfile(Profile.class);

        Page<Commission> page;
        if (profile instanceof Advertiser) {
            page = status == null
                    ? commissionRepository.findByAdvertiserId(profile.getId(), pageable)
                    : commissionRepository.findByAdvertiserIdAndStatus(profile.getId(), status, pageable);
        } else if (profile instanceof Publisher) {
            page = status == null
                    ? commissionRepository.findByPublisherId(profile.getId(), pageable)
                    : commissionRepository.findByPublisherIdAndStatus(profile.getId(), status, pageable);
        } else {
            throw new AccessDeniedException("Only advertisers and publishers have commissions");
        }

        return page.map(commissionMapper::toResponseDTO);
    }

    @Transactional(readOnly = true)
    @Override
    public EarningsResponseDTO getMyEarnings() {
        Profile publisher = currentProfile(Publisher.class);

        return new EarningsResponseDTO(
                publisher.getId(),
                commissionRepository.sumAmountByPublisherIdAndStatus(publisher.getId(), CommissionStatus.VALIDEE),
                commissionRepository.sumAmountByPublisherIdAndStatus(publisher.getId(), CommissionStatus.EN_ATTENTE)
        );
    }

    private Commission lockOwnedCommission(Long commissionId, Profile advertiser) {
        Commission commission = commissionRepository.findByIdForUpdate(commissionId)
                .orElseThrow(() -> new CommissionNotFoundException("Commission not found with id: " + commissionId));

        if (!commission.getAdvertiserId().equals(advertiser.getId())) {
            log.warn("Commission decision refused: reason={}, commissionId={}, advertiserId={}",
                    "NOT_THE_CAMPAIGN_OWNER", commissionId, advertiser.getId());
            throw new AccessDeniedException("This commission does not belong to one of your campaigns");
        }

        return commission;
    }

    private Profile currentProfile(Class<? extends Profile> expectedType) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Profile is not authenticated");
        }

        Profile profile = profileApi.findProfileByEmail(authentication.getName())
                .orElseThrow(() -> new ProfileNotExistException("Profile not found."));

        if (!expectedType.isInstance(profile)) {
            throw new AccessDeniedException("This action is not allowed for this profile");
        }

        return profile;
    }
}
