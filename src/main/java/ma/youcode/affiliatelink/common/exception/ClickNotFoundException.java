package ma.youcode.affiliatelink.common.exception;

import ma.youcode.affiliatelink.common.enums.RaisonRefus;

public class ClickNotFoundException extends RuntimeException implements PostbackRefusal {
    public ClickNotFoundException(String message) {
        super(message);
    }

    @Override
    public RaisonRefus getRaison() {
        return RaisonRefus.CLIC_INCONNU;
    }
}
