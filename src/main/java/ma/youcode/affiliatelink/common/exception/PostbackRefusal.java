package ma.youcode.affiliatelink.common.exception;

import ma.youcode.affiliatelink.common.enums.RaisonRefus;

/** Implemented by exceptions that can refuse a postback: exposes the reason from {@link RaisonRefus}. */
public interface PostbackRefusal {
    RaisonRefus getRaison();
}
