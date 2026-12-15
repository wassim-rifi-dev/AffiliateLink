package ma.youcode.affiliatelink.affiliate.repository.projection;

import ma.youcode.affiliatelink.affiliate.model.enums.CommissionStatus;

import java.math.BigDecimal;

/** Commissions aggregated per campaign and status (GROUP BY campaign, status). */
public record CampaignCommissionStats(Long campaignId, CommissionStatus status, Long count, BigDecimal amount) {}
