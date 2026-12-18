package ma.youcode.affiliatelink.security.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Registers the settings of the security module (affiliate.jwt.* in application.yaml). */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityPropertiesConfig {
}
