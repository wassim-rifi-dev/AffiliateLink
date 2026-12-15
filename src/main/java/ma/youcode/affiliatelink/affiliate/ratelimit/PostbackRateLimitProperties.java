package ma.youcode.affiliatelink.affiliate.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** affiliate.postback.rate-limit / affiliate.postback.window */
@ConfigurationProperties(prefix = "affiliate.postback")
public record PostbackRateLimitProperties(int rateLimit, Duration window) {
    public PostbackRateLimitProperties {
        if (rateLimit <= 0) rateLimit = 5;
        if (window == null || window.isZero() || window.isNegative()) window = Duration.ofSeconds(60);
    }
}
