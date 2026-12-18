package ma.youcode.affiliatelink.affiliate.ratelimit;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Postback rate limiting, per advertiser.
 *
 * @param rateLimit maximum number of postbacks an advertiser may send per window
 * @param window    length of the fixed window after which the quota is fully refilled
 */
@Validated
@ConfigurationProperties(prefix = "affiliate.postback")
public record PostbackRateLimitProperties(
        @Positive @DefaultValue("5") int rateLimit,
        @NotNull @DurationMin(seconds = 1) @DefaultValue("60s") Duration window
) {
}
