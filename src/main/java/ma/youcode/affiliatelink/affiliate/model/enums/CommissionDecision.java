package ma.youcode.affiliatelink.affiliate.model.enums;

/** Decision taken by the advertiser when reviewing a commission. */
public enum CommissionDecision {
    /** EN_ATTENTE -> VALIDEE */
    VALIDER,
    /** EN_ATTENTE -> REFUSEE, the amount goes back to the campaign budget. */
    REFUSER
}
