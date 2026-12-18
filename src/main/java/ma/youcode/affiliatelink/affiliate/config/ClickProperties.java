package ma.youcode.affiliatelink.affiliate.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * affiliate.click.billable-interval: minimum delay between two billable clicks
 * from the same IP on the same affiliate link (e.g. {@code 24h}).
 * A click inside this delay is still redirected but is not billable.
 */
@ConfigurationProperties(prefix = "affiliate.click")
public record ClickProperties(@DefaultValue("24h") Duration billableInterval) {
    public ClickProperties {
        if (billableInterval == null || billableInterval.isNegative()) {
            throw new IllegalArgumentException("affiliate.click.billable-interval must be a positive or zero duration");
        }
    }
}
