package ma.youcode.affiliatelink.affiliate.service;

import jakarta.servlet.http.HttpServletRequest;

public interface ClickService {

    /**
     * Records a click on an affiliate link and returns the URL the visitor must be redirected to.
     */
    String registerClick(String affiliateCode, HttpServletRequest request);
}
