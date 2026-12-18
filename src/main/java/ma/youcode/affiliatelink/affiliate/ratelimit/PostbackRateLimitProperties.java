package ma.youcode.affiliatelink.affiliate.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/** affiliate.postback.*: each advertiser may send at most {@code rateLimit} postbacks per {@code window}. */
@ConfigurationProperties(prefix = "affiliate.postback")
public record PostbackRateLimitProperties(
        @DefaultValue("5") int rateLimit,
        @DefaultValue("60s") Duration window
) {
    public PostbackRateLimitProperties {
        if (rateLimit <= 0) {
            throw new IllegalArgumentException("affiliate.postback.rate-limit must be greater than 0");
        }
        if (window == null || window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("affiliate.postback.window must be a positive duration");
        }
    }
}
