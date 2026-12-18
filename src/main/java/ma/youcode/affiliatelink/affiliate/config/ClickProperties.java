package ma.youcode.affiliatelink.affiliate.config;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Click tracking.
 *
 * @param billableInterval minimum delay between two billable clicks from the same IP on the same affiliate link;
 *                         a click inside this delay is still redirected but not billable (0 = every click is billable)
 */
@Validated
@ConfigurationProperties(prefix = "affiliate.click")
public record ClickProperties(
        @NotNull @DurationMin(seconds = 0) @DefaultValue("24h") Duration billableInterval
) {
}
