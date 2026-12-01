package ma.youcode.affiliatelink.security.service.impl;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceImplTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    private JwtServiceImpl jwtService;

    private final UserDetails user = User
            .withUsername("user@email.com")
            .password("hashed")
            .roles("ADVERTISER")
            .build();

    @BeforeEach
    void setUp() {
        jwtService = newJwtService(SECRET, 900_000L);
    }

    private static JwtServiceImpl newJwtService(String secret, long expiration) {
        JwtServiceImpl service = new JwtServiceImpl();
        ReflectionTestUtils.setField(service, "secret", secret);
        ReflectionTestUtils.setField(service, "expiration", expiration);
        return service;
    }

    @Test
    void generateAccessToken_shouldReturnTokenWhoseSubjectIsTheUsername() {
        String token = jwtService.generateAccessToken(user);

        assertFalse(token.isBlank());
        assertEquals("user@email.com", jwtService.extractUsername(token));
    }

    @Test
    void extractUsername_shouldThrow_whenTokenSignedWithAnotherSecret() {
        JwtServiceImpl other = newJwtService("ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff", 900_000L);
        String foreignToken = other.generateAccessToken(user);

        assertThrows(SignatureException.class, () -> jwtService.extractUsername(foreignToken));
    }

    @Test
    void extractUsername_shouldThrow_whenTokenIsExpired() {
        JwtServiceImpl expiredIssuer = newJwtService(SECRET, -1_000L);
        String expiredToken = expiredIssuer.generateAccessToken(user);

        assertThrows(ExpiredJwtException.class, () -> jwtService.extractUsername(expiredToken));
    }
}
