package ma.youcode.affiliatelink.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * affiliate.jwt.*: signing secret and lifetime of the access / refresh tokens.
 *
 * @param secret                 HMAC-SHA key, at least 32 bytes (256 bits) as required by HS256
 * @param accessTokenExpiration  lifetime of a JWT access token (e.g. {@code 15m})
 * @param refreshTokenExpiration lifetime of a refresh token (e.g. {@code 7d})
 */
@ConfigurationProperties(prefix = "affiliate.jwt")
public record JwtProperties(
        String secret,
        @DefaultValue("15m") Duration accessTokenExpiration,
        @DefaultValue("7d") Duration refreshTokenExpiration
) {
    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("affiliate.jwt.secret (JWT_SECRET) must be at least 32 bytes long");
        }
        requirePositive(accessTokenExpiration, "affiliate.jwt.access-token-expiration");
        requirePositive(refreshTokenExpiration, "affiliate.jwt.refresh-token-expiration");
    }

    private static void requirePositive(Duration duration, String name) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(name + " must be a positive duration");
        }
    }
}
