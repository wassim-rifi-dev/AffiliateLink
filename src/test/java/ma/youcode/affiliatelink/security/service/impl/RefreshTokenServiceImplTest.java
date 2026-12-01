package ma.youcode.affiliatelink.security.service.impl;

import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.security.entity.RefreshToken;
import ma.youcode.affiliatelink.security.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceImplTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private RefreshTokenServiceImpl refreshTokenService;

    @Test
    void createRefreshToken_shouldPersistHashedTokenAndReturnRawToken() throws Exception {
        Profile profile = new Advertiser();
        LocalDateTime before = LocalDateTime.now();

        String rawToken = refreshTokenService.createRefreshToken(profile);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        RefreshToken saved = captor.getValue();

        String expectedHash = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8))
        );

        assertEquals(expectedHash, saved.getTokenHash());
        assertNotEquals(rawToken, saved.getTokenHash());
        assertSame(profile, saved.getProfile());
        assertFalse(saved.isRevoked());
        assertTrue(saved.getExpiresAt().isAfter(before.plusDays(7).minusMinutes(1)));
        assertTrue(saved.getExpiresAt().isBefore(LocalDateTime.now().plusDays(7).plusMinutes(1)));
    }

    @Test
    void createRefreshToken_shouldReturnDifferentTokensOnEachCall() {
        Profile profile = new Advertiser();

        String first = refreshTokenService.createRefreshToken(profile);
        String second = refreshTokenService.createRefreshToken(profile);

        assertNotEquals(first, second);
        verify(refreshTokenRepository, times(2)).save(org.mockito.ArgumentMatchers.any(RefreshToken.class));
    }
}
