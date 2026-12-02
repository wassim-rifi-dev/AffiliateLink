package ma.youcode.affiliatelink.security.service.impl;

import ma.youcode.affiliatelink.common.exception.InvalidCredentialsException;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.model.entity.Admin;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.security.dto.request.LoginRequestDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthProfileResponseDTO;
import ma.youcode.affiliatelink.security.service.JwtService;
import ma.youcode.affiliatelink.security.service.RefreshTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceImplTest {

    private static final String EMAIL = "test@email.com";
    private static final String PASSWORD = "Password123";

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private ProfileApi profileApi;

    @InjectMocks
    private LoginServiceImpl loginService;

    @Test
    void login_withValidCredentials_returnsTokensAndProfile() {
        UserDetails userDetails = User.withUsername(EMAIL).password("encoded").roles(Role.ADMIN.name()).build();
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        LocalDateTime createdAt = LocalDateTime.now();
        Profile profile = Admin.builder()
                .id(1L).email(EMAIL).password("encoded").role(Role.ADMIN)
                .status(ProfileStatus.ACTIVE).createdAt(createdAt)
                .build();

        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(profileApi.findProfileByEmail(EMAIL)).thenReturn(Optional.of(profile));
        when(profileApi.getProfileReference(1L)).thenReturn(profile);
        when(jwtService.generateAccessToken(userDetails)).thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(profile)).thenReturn("refresh-token");

        AuthProfileResponseDTO response = loginService.login(new LoginRequestDTO(EMAIL, PASSWORD));

        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
        assertEquals(1L, response.profile().id());
        assertEquals(EMAIL, response.profile().email());
        assertEquals(ProfileStatus.ACTIVE, response.profile().status());
        assertEquals(createdAt, response.profile().createdAt());
    }

    @Test
    void login_withBadCredentials_throwsInvalidCredentials() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThrows(InvalidCredentialsException.class,
                () -> loginService.login(new LoginRequestDTO(EMAIL, "wrongPass1")));

        verifyNoInteractions(jwtService, refreshTokenService, profileApi);
    }
}
