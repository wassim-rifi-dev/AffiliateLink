package ma.youcode.affiliatelink.offer;

import ma.youcode.affiliatelink.offer.model.enums.CampaignStatus;

import java.math.BigDecimal;

/**
 * Read-only budget view of a campaign exposed to other modules (dashboards).
 * consumedBudget = amounts charged by EN_ATTENTE and VALIDEE commissions.
 */
public record CampaignBudgetInfo(
        Long campaignId,
        String campaignName,
        CampaignStatus status,
        BigDecimal budget,
        BigDecimal consumedBudget,
        BigDecimal remainingBudget
) {}
