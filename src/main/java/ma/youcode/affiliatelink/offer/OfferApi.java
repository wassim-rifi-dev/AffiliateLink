package ma.youcode.affiliatelink.offer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.CampaignNotFoundException;
import ma.youcode.affiliatelink.offer.model.entity.Campaign;
import ma.youcode.affiliatelink.offer.model.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Public API of the offer module, used by other modules (e.g. affiliate)
 * so they never touch offer entities or repositories directly.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfferApi {
    private final CampaignRepository campaignRepository;

    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public boolean campaignExists(Long campaignId) {
        return campaignRepository.existsById(campaignId);
    }

    @Transactional(readOnly = true)
    public boolean isActiveCampaign(Long campaignId) {
        return campaignRepository.existsByIdAndStatus(campaignId, CampaignStatus.ACTIVE);
    }

    @Transactional(readOnly = true)
    public Optional<CampaignInfo> findCampaign(Long campaignId) {
        return campaignRepository.findById(campaignId)
                .map(campaign -> new CampaignInfo(
                        campaign.getId(),
                        campaign.getOffer().getAdvertiserId(),
                        campaign.getStatus(),
                        campaign.getPayoutModel(),
                        campaign.getPayoutValue()
                ));
    }

    /** Paginated budget view of the advertiser's campaigns (dashboard). */
    @Transactional(readOnly = true)
    public Page<CampaignBudgetInfo> findCampaignBudgets(Long advertiserId, Pageable pageable) {
        return campaignRepository.findBudgetsByAdvertiserId(advertiserId, pageable);
    }

    /** Landing URL (advertiser's website page) of the offer the campaign belongs to. */
    @Transactional(readOnly = true)
    public Optional<String> findLandingUrl(Long campaignId) {
        return campaignRepository.findLandingUrlByCampaignId(campaignId);
    }

    /**
     * Charges {@code amount} to the campaign budget, or throws {@code BudgetExhaustedException} (409).
     * <p>
     * Must run inside the caller's transaction ({@link Propagation#MANDATORY}): the campaign row is locked
     * with {@code SELECT ... FOR UPDATE} until that transaction commits or rolls back, so two concurrent
     * postbacks on the same campaign are processed one after the other and never overspend the budget.
     * If the caller's transaction rolls back, the reservation is rolled back with it.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public BigDecimal reserveBudget(Long campaignId, BigDecimal amount) {
        Campaign campaign = lockCampaign(campaignId);
        campaign.reserveBudget(amount);

        log.info("Budget reserved: campaignId={}, amount={}, remaining={}",
                campaignId, amount, campaign.getRemainingBudget());

        return campaign.getRemainingBudget();
    }

    /**
     * Like {@link #reserveBudget} but never throws when the budget is too low: returns empty instead.
     * Used for CPC clicks, where the visitor must still be redirected (the click is just not billed).
     * An exception would mark the caller's transaction rollback-only even if caught.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<BigDecimal> tryReserveBudget(Long campaignId, BigDecimal amount) {
        Campaign campaign = lockCampaign(campaignId);
        if (campaign.getRemainingBudget().compareTo(amount) < 0) {
            log.info("Budget too low to reserve: campaignId={}, amount={}, remaining={}",
                    campaignId, amount, campaign.getRemainingBudget());
            return Optional.empty();
        }
        campaign.reserveBudget(amount);

        log.info("Budget reserved: campaignId={}, amount={}, remaining={}",
                campaignId, amount, campaign.getRemainingBudget());

        return Optional.of(campaign.getRemainingBudget());
    }

    /** Gives back the amount of a refused commission, under the same lock. */
    @Transactional(propagation = Propagation.MANDATORY)
    public BigDecimal releaseBudget(Long campaignId, BigDecimal amount) {
        Campaign campaign = lockCampaign(campaignId);
        campaign.releaseBudget(amount);

        log.info("Budget released: campaignId={}, amount={}, remaining={}",
                campaignId, amount, campaign.getRemainingBudget());

        return campaign.getRemainingBudget();
    }

    /**
     * Loads the campaign and locks its row (PESSIMISTIC_WRITE).
     * {@code refresh} is used rather than a locking query because the campaign may already be in the
     * persistence context (read earlier in the same transaction): a locking query would lock the row but
     * keep the stale in-memory budget, while {@code refresh} re-reads it after the lock is acquired.
     */
    private Campaign lockCampaign(Long campaignId) {
        Campaign campaign = entityManager.find(Campaign.class, campaignId);
        if (campaign == null) {
            throw new CampaignNotFoundException("Campaign not found with id: " + campaignId);
        }
        entityManager.refresh(campaign, LockModeType.PESSIMISTIC_WRITE);
        return campaign;
    }
}
