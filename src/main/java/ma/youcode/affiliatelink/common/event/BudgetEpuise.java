package ma.youcode.affiliatelink.common.event;

/**
 * Published by the affiliate module when a campaign budget can no longer pay a commission.
 * Listened to by the offer module, which pauses the campaign.
 * <p>
 * Lives in the shared (OPEN) common module: affiliate already depends on offer (OfferApi),
 * so if offer listened to a type of the affiliate module, the two modules would form a cycle.
 */
public record BudgetEpuise(Long campaignId) {}
