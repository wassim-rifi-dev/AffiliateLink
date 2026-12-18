package ma.youcode.affiliatelink.security.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * JWT authentication.
 *
 * @param secret                 HMAC signing key, at least 32 characters (256 bits, required by HS256)
 * @param accessTokenExpiration  lifetime of a JWT access token
 * @param refreshTokenExpiration lifetime of a refresh token
 */
@Validated
@ConfigurationProperties(prefix = "affiliate.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32) String secret,
        @NotNull @DurationMin(seconds = 1) @DefaultValue("15m") Duration accessTokenExpiration,
        @NotNull @DurationMin(seconds = 1) @DefaultValue("7d") Duration refreshTokenExpiration
) {
}
