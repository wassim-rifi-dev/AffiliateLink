package ma.youcode.affiliatelink.offer;

import ma.youcode.affiliatelink.offer.model.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.model.enums.PayoutModel;

import java.math.BigDecimal;

/**
 * Read-only view of a campaign exposed to other modules.
 */
public record CampaignInfo(
        Long id,
        Long advertiserId,
        CampaignStatus status,
        PayoutModel payoutModel,
        BigDecimal payoutValue
) {}
