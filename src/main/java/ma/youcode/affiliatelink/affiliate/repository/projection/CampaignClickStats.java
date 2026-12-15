package ma.youcode.affiliatelink.affiliate.repository.projection;

/** Clicks aggregated per campaign (GROUP BY campaign). */
public record CampaignClickStats(Long campaignId, Long total, Long billable) {}
