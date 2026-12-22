package ma.youcode.affiliatelink.common.exception;

import ma.youcode.affiliatelink.common.enums.RaisonRefus;
import org.springframework.security.access.AccessDeniedException;

/** The caller may not send a postback at all (not authenticated, not an advertiser): reason is AUCUNE. */
public class PostbackNotAllowedException extends AccessDeniedException implements PostbackRefusal {
    public PostbackNotAllowedException(String message) {
        super(message);
    }

    @Override
    public RaisonRefus getRaison() {
        return RaisonRefus.AUCUNE;
    }
}
