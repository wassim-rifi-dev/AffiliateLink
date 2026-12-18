package ma.youcode.affiliatelink.security.service.impl;

import ma.youcode.affiliatelink.common.exception.InvalidRefreshTokenException;
import ma.youcode.affiliatelink.profile.model.entity.Admin;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.security.dto.RotatedRefreshToken;
import ma.youcode.affiliatelink.security.entity.RefreshToken;
import ma.youcode.affiliatelink.security.repository.RefreshTokenRepository;
import ma.youcode.affiliatelink.security.config.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceImplTest {

    private static final String EMAIL = "test@email.com";

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenServiceImpl refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenServiceImpl(refreshTokenRepository, new JwtProperties(
                "test-secret-test-secret-test-secret-123", Duration.ofMinutes(15), Duration.ofDays(7)));
    }

    private Profile profile() {
        return profile(ProfileStatus.ACTIVE);
    }

    private Profile profile(ProfileStatus status) {
        return Admin.builder().id(1L).email(EMAIL).password("encoded").role(Role.ADMIN).status(status).build();
    }

    private RefreshToken storedToken(boolean revoked, LocalDateTime expiresAt) {
        return storedToken(revoked, expiresAt, ProfileStatus.ACTIVE);
    }

    private RefreshToken storedToken(boolean revoked, LocalDateTime expiresAt, ProfileStatus status) {
        return RefreshToken.builder()
                .tokenHash("hash")
                .profile(profile(status))
                .revoked(revoked)
                .expiresAt(expiresAt)
                .build();
    }

    @Test
    void createRefreshToken_storesHashNotRawToken() {
        String raw = refreshTokenService.createRefreshToken(profile());

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());

        assertNotNull(raw);
        assertNotEquals(raw, captor.getValue().getTokenHash());
        assertEquals(64, captor.getValue().getTokenHash().length());
        assertFalse(captor.getValue().isRevoked());
    }

    @Test
    void verifyAndRotate_withValidToken_revokesOldAndReturnsNewToken() {
        RefreshToken stored = storedToken(false, LocalDateTime.now().plusDays(1));
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));

        RotatedRefreshToken result = refreshTokenService.verifyAndRotateRefreshToken("raw-token");

        assertTrue(stored.isRevoked());
        assertEquals(EMAIL, result.email());
        assertNotNull(result.refreshToken());
        assertNotEquals("raw-token", result.refreshToken());
        verify(refreshTokenRepository).save(stored);
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }

    @Test
    void verifyAndRotate_withSuspendedProfile_revokesTokenAndIssuesNoNewOne() {
        RefreshToken stored = storedToken(false, LocalDateTime.now().plusDays(1), ProfileStatus.SUSPENDED);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));

        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshTokenService.verifyAndRotateRefreshToken("raw-token"));

        assertTrue(stored.isRevoked());
        verify(refreshTokenRepository, times(1)).save(stored);
    }

    @Test
    void verifyAndRotate_withPendingProfile_revokesTokenAndIssuesNoNewOne() {
        RefreshToken stored = storedToken(false, LocalDateTime.now().plusDays(1), ProfileStatus.PENDING);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));

        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshTokenService.verifyAndRotateRefreshToken("raw-token"));

        assertTrue(stored.isRevoked());
        verify(refreshTokenRepository, times(1)).save(stored);
    }

    @Test
    void verifyAndRotate_withUnknownToken_throws() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshTokenService.verifyAndRotateRefreshToken("unknown"));
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void verifyAndRotate_withRevokedToken_throws() {
        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(storedToken(true, LocalDateTime.now().plusDays(1))));

        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshTokenService.verifyAndRotateRefreshToken("revoked"));
        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void verifyAndRotate_withExpiredToken_throws() {
        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(storedToken(false, LocalDateTime.now().minusMinutes(1))));

        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshTokenService.verifyAndRotateRefreshToken("expired"));
        verify(refreshTokenRepository, never()).save(any());
    }
}
