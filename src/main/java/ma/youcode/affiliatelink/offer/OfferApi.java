package ma.youcode.affiliatelink.offer;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.offer.model.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public API of the offer module, used by other modules (e.g. affiliate)
 * so they never touch offer entities or repositories directly.
 */
@Component
@RequiredArgsConstructor
public class OfferApi {
    private final CampaignRepository campaignRepository;

    @Transactional(readOnly = true)
    public boolean campaignExists(Long campaignId) {
        return campaignRepository.existsById(campaignId);
    }

    @Transactional(readOnly = true)
    public boolean isActiveCampaign(Long campaignId) {
        return campaignRepository.existsByIdAndStatus(campaignId, CampaignStatus.ACTIVE);
    }
}
