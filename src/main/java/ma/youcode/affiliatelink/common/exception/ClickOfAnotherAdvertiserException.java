package ma.youcode.affiliatelink.common.exception;

import ma.youcode.affiliatelink.common.enums.RaisonRefus;
import org.springframework.security.access.AccessDeniedException;

public class ClickOfAnotherAdvertiserException extends AccessDeniedException implements PostbackRefusal {
    public ClickOfAnotherAdvertiserException(String message) {
        super(message);
    }

    @Override
    public RaisonRefus getRaison() {
        return RaisonRefus.AUTRE_MARQUE;
    }
}
