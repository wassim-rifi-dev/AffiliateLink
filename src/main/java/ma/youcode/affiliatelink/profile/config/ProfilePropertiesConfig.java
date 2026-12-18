package ma.youcode.affiliatelink.profile.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Registers the settings of the profile module (affiliate.admin.* in application.yaml). */
@Configuration
@EnableConfigurationProperties(AdminProperties.class)
public class ProfilePropertiesConfig {
}
