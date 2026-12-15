package ma.youcode.affiliatelink.offer;

/**
 * Published by the offer module every time a campaign goes to PAUSED
 * (budget exhausted, advertiser suspended, or paused by the advertiser).
 * Listened to by the affiliate module, which deactivates the campaign's participations.
 */
public record CampagneMiseEnPause(Long campaignId, Reason reason) {

    public enum Reason {
        BUDGET_EPUISE,
        ADVERTISER_SUSPENDED,
        PAUSED_BY_ADVERTISER
    }
}
