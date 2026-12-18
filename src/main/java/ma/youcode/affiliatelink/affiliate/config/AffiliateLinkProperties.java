package ma.youcode.affiliatelink.affiliate.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.StringUtils;

/**
 * affiliate.link.*: how affiliate links given to publishers are built.
 *
 * @param baseUrl    public redirect URL, the affiliate code is appended to it ({@code <base-url>/<code>})
 * @param codeLength number of characters of a generated affiliate code (1 to 32, the column size)
 */
@ConfigurationProperties(prefix = "affiliate.link")
public record AffiliateLinkProperties(
        @DefaultValue("http://localhost:8080/r") String baseUrl,
        @DefaultValue("12") int codeLength
) {
    public static final int MAX_CODE_LENGTH = 32;

    public AffiliateLinkProperties {
        if (!StringUtils.hasText(baseUrl)) {
            throw new IllegalArgumentException("affiliate.link.base-url must not be empty");
        }
        if (codeLength < 1 || codeLength > MAX_CODE_LENGTH) {
            throw new IllegalArgumentException("affiliate.link.code-length must be between 1 and " + MAX_CODE_LENGTH);
        }
        // no trailing slash: links are built as <base-url>/<code>
        baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }
}
