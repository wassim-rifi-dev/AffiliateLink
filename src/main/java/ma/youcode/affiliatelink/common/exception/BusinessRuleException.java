package ma.youcode.affiliatelink.common.exception;

import ma.youcode.affiliatelink.common.enums.RaisonRefus;

public class BusinessRuleException extends RuntimeException implements PostbackRefusal {
    private final RaisonRefus raison;

    public BusinessRuleException(String message) {
        this(message, RaisonRefus.AUCUNE);
    }

    public BusinessRuleException(String message, RaisonRefus raison) {
        super(message);
        this.raison = raison;
    }

    @Override
    public RaisonRefus getRaison() {
        return raison;
    }
}
