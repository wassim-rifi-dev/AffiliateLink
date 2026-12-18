package ma.youcode.affiliatelink.affiliate.config;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Attribution of conversions to clicks.
 *
 * @param window a postback is only attributed to a click if it arrives within this delay after the click
 */
@Validated
@ConfigurationProperties(prefix = "affiliate.attribution")
public record AttributionProperties(
        @NotNull @DurationMin(seconds = 1) @DefaultValue("30d") Duration window
) {
}
