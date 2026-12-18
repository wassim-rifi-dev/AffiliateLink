package ma.youcode.affiliatelink.profile.config;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;

/**
 * Admin account created at startup when none exists. Both empty (the default) means no seeding.
 *
 * @param email    email of the seeded admin
 * @param password raw password of the seeded admin (stored hashed)
 */
@Validated
@ConfigurationProperties(prefix = "affiliate.admin")
public record AdminProperties(
        @NotNull @Email @DefaultValue("") String email,
        @NotNull @DefaultValue("") String password
) {

    /** True when both the email and the password are set. */
    public boolean isConfigured() {
        return StringUtils.hasText(email) && StringUtils.hasText(password);
    }
}
