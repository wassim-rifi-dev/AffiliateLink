package ma.youcode.affiliatelink.profile.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.StringUtils;

/**
 * affiliate.admin.*: credentials of the admin account created at startup when none exists.
 * Both empty (the default) means no seeding.
 */
@ConfigurationProperties(prefix = "affiliate.admin")
public record AdminProperties(@DefaultValue("") String email, @DefaultValue("") String password) {

    /** True when both the email and the password are set. */
    public boolean isConfigured() {
        return StringUtils.hasText(email) && StringUtils.hasText(password);
    }
}
