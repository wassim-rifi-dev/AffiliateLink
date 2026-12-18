package ma.youcode.affiliatelink.affiliate.config;

import ma.youcode.affiliatelink.affiliate.ratelimit.PostbackRateLimitProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Registers every business setting of the affiliate module (affiliate.* in application.yaml). */
@Configuration
@EnableConfigurationProperties({
        AttributionProperties.class,
        ClickProperties.class,
        AffiliateLinkProperties.class,
        PostbackRateLimitProperties.class
})
public class AffiliatePropertiesConfig {
}
