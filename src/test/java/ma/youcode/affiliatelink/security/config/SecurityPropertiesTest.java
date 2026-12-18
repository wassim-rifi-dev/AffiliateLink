package ma.youcode.affiliatelink.security.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import ma.youcode.affiliatelink.profile.model.entity.Admin;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.security.entity.RefreshToken;
import ma.youcode.affiliatelink.security.repository.RefreshTokenRepository;
import ma.youcode.affiliatelink.security.service.impl.JwtServiceImpl;
import ma.youcode.affiliatelink.security.service.impl.RefreshTokenServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.core.userdetails.User;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.byLessThan;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * affiliate.jwt.* is read from application.yaml: changing it changes the token lifetimes
 * and the signing key without recompiling.
 */
class SecurityPropertiesTest {

    private static final String SECRET = "a-test-secret-of-at-least-32-bytes!!";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer()) // loads src/main/resources/application.yaml
            .withUserConfiguration(SecurityPropertiesConfig.class, JwtServiceImpl.class)
            .withPropertyValues("JWT_SECRET=" + SECRET);

    @Test
    void defaultValuesComeFromApplicationYaml() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            JwtProperties jwt = context.getBean(JwtProperties.class);
            assertThat(jwt.secret()).isEqualTo(SECRET); // from the JWT_SECRET variable
            assertThat(jwt.accessTokenExpiration()).isEqualTo(Duration.ofMinutes(15));
            assertThat(jwt.refreshTokenExpiration()).isEqualTo(Duration.ofDays(7));
        });
    }

    @Test
    void accessTokenLifetimeFollowsConfiguration() {
        assertThat(accessTokenLifetimeWith("affiliate.jwt.access-token-expiration=15m"))
                .isCloseTo(Duration.ofMinutes(15).toSeconds(), byLessThan(3L));
        assertThat(accessTokenLifetimeWith("affiliate.jwt.access-token-expiration=2h"))
                .isCloseTo(Duration.ofHours(2).toSeconds(), byLessThan(3L));
    }

    @Test
    void refreshTokenLifetimeFollowsConfiguration() {
        assertThat(refreshTokenExpiryWith("affiliate.jwt.refresh-token-expiration=7d"))
                .isCloseTo(LocalDateTime.now().plusDays(7), within(5, ChronoUnit.SECONDS));
        assertThat(refreshTokenExpiryWith("affiliate.jwt.refresh-token-expiration=1d"))
                .isCloseTo(LocalDateTime.now().plusDays(1), within(5, ChronoUnit.SECONDS));
    }

    @Test
    void tooShortSecretFailsAtStartup() {
        contextRunner
                .withPropertyValues("JWT_SECRET=too-short")
                .run(context -> assertThat(context).getFailure()
                        .hasRootCauseInstanceOf(BindValidationException.class)
                        .rootCause().hasMessageContaining("affiliate.jwt.secret"));
    }

    @Test
    void invalidDurationFailsAtStartup() {
        contextRunner
                .withPropertyValues("affiliate.jwt.access-token-expiration=0s")
                .run(context -> assertThat(context).getFailure().hasRootCauseInstanceOf(BindValidationException.class));
    }

    /** Generates an access token with the given config and returns its lifetime in seconds (exp - iat). */
    private long accessTokenLifetimeWith(String property) {
        long[] lifetime = new long[1];
        contextRunner.withPropertyValues(property).run(context -> {
            String token = context.getBean(JwtServiceImpl.class).generateAccessToken(
                    User.withUsername("salma@shop.ma").password("x").authorities(List.of()).build());
            Claims claims = Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            lifetime[0] = (claims.getExpiration().getTime() - claims.getIssuedAt().getTime()) / 1000;
        });
        return lifetime[0];
    }

    /** Creates a refresh token with the given config and returns its stored expiry date. */
    private LocalDateTime refreshTokenExpiryWith(String property) {
        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        contextRunner.withPropertyValues(property).run(context -> {
            RefreshTokenRepository repository = mock(RefreshTokenRepository.class);
            new RefreshTokenServiceImpl(repository, context.getBean(JwtProperties.class))
                    .createRefreshToken(Admin.builder().id(1L).email("admin@affiliate.ma").password("encoded")
                            .role(Role.ADMIN).status(ProfileStatus.ACTIVE).build());
            verify(repository).save(saved.capture());
        });
        return saved.getValue().getExpiresAt();
    }
}
