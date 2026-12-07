package ma.youcode.affiliatelink.security.service.impl;

import ma.youcode.affiliatelink.common.exception.InvalidRefreshTokenException;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.security.dto.RotatedRefreshToken;
import ma.youcode.affiliatelink.security.dto.request.RefreshTokenRequestDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthTokenResponseDTO;
import ma.youcode.affiliatelink.security.service.JwtService;
import ma.youcode.affiliatelink.security.service.RefreshTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshAuthServiceImplTest {

    private static final String EMAIL = "test@email.com";

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private RefreshAuthServiceImpl refreshAuthService;

    @Test
    void refresh_withValidToken_returnsNewAccessAndRefreshTokens() {
        UserDetails userDetails = User.withUsername(EMAIL).password("encoded").roles(Role.ADMIN.name()).build();
        when(refreshTokenService.verifyAndRotateRefreshToken("old-refresh"))
                .thenReturn(new RotatedRefreshToken(EMAIL, "new-refresh"));
        when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(userDetails);
        when(jwtService.generateAccessToken(userDetails)).thenReturn("new-access");

        AuthTokenResponseDTO response = refreshAuthService.refresh(new RefreshTokenRequestDTO("old-refresh"));

        assertEquals("new-access", response.accessToken());
        assertEquals("new-refresh", response.refreshToken());
    }

    @Test
    void refresh_withDisabledAccount_issuesNoAccessToken() {
        UserDetails userDetails = User.withUsername(EMAIL).password("encoded").roles(Role.ADMIN.name())
                .disabled(true).build();
        when(refreshTokenService.verifyAndRotateRefreshToken("old-refresh"))
                .thenReturn(new RotatedRefreshToken(EMAIL, "new-refresh"));
        when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(userDetails);

        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshAuthService.refresh(new RefreshTokenRequestDTO("old-refresh")));
        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void refresh_withLockedAccount_issuesNoAccessToken() {
        UserDetails userDetails = User.withUsername(EMAIL).password("encoded").roles(Role.ADMIN.name())
                .accountLocked(true).build();
        when(refreshTokenService.verifyAndRotateRefreshToken("old-refresh"))
                .thenReturn(new RotatedRefreshToken(EMAIL, "new-refresh"));
        when(userDetailsService.loadUserByUsername(EMAIL)).thenReturn(userDetails);

        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshAuthService.refresh(new RefreshTokenRequestDTO("old-refresh")));
        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void refresh_withInvalidToken_propagatesExceptionAndIssuesNoAccessToken() {
        when(refreshTokenService.verifyAndRotateRefreshToken("bad"))
                .thenThrow(new InvalidRefreshTokenException("Invalid refresh token."));

        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshAuthService.refresh(new RefreshTokenRequestDTO("bad")));
        verify(jwtService, never()).generateAccessToken(any());
        verifyNoInteractions(userDetailsService);
    }
}
