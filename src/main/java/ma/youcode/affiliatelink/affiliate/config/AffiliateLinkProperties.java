package ma.youcode.affiliatelink.affiliate.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Affiliate links given to publishers ({@code <base-url>/<code>}).
 *
 * @param baseUrl    public redirect URL the affiliate code is appended to
 * @param codeLength number of characters of a generated affiliate code (at most 32, the column size)
 */
@Validated
@ConfigurationProperties(prefix = "affiliate.link")
public record AffiliateLinkProperties(
        @NotBlank @DefaultValue("http://localhost:8080/r") String baseUrl,
        @Positive @Max(AffiliateLinkProperties.MAX_CODE_LENGTH) @DefaultValue("12") int codeLength
) {
    public static final int MAX_CODE_LENGTH = 32;

    public AffiliateLinkProperties {
        // no trailing slash: links are built as <base-url>/<code> (validation runs after construction: null-safe)
        if (baseUrl != null && baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
    }
}
