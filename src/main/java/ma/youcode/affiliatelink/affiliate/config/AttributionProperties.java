package ma.youcode.affiliatelink.affiliate.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * affiliate.attribution.window: a conversion is only attributed to a click
 * if the postback arrives within this delay after the click (e.g. {@code 30d}).
 */
@ConfigurationProperties(prefix = "affiliate.attribution")
public record AttributionProperties(@DefaultValue("30d") Duration window) {
    public AttributionProperties {
        if (window == null || window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("affiliate.attribution.window must be a positive duration");
        }
    }
}
