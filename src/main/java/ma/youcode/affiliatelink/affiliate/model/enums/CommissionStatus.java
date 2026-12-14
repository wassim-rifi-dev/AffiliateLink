package ma.youcode.affiliatelink.affiliate.model.enums;

public enum CommissionStatus {
    /** Recorded, the advertiser has not decided yet. Charged to the budget. */
    EN_ATTENTE,
    /** Accepted by the advertiser, counted in the publisher's earnings. Charged to the budget. */
    VALIDEE,
    /** Refused by the advertiser with a reason. Its amount is given back to the budget. */
    REFUSEE;

    public boolean canChangeStatus(CommissionStatus target) {
        return this == EN_ATTENTE && (target == VALIDEE || target == REFUSEE);
    }
}
