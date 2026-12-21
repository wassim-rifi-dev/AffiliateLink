package ma.youcode.affiliatelink.common.exception;

import ma.youcode.affiliatelink.common.enums.RaisonRefus;

public class BudgetExhaustedException extends RuntimeException implements PostbackRefusal {
    public BudgetExhaustedException(String message) {
        super(message);
    }

    @Override
    public RaisonRefus getRaison() {
        return RaisonRefus.BUDGET_EPUISE;
    }
}
