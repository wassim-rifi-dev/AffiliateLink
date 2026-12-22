package ma.youcode.affiliatelink.common.enums;

/** Why a postback was refused. {@link #AUCUNE} means the exception is not a postback refusal. */
public enum RaisonRefus {
    CLIC_INCONNU,
    AUTRE_MARQUE,
    FENETRE_DEPASSEE,
    TYPE_INCOMPATIBLE,
    BUDGET_EPUISE,
    AUCUNE
}
