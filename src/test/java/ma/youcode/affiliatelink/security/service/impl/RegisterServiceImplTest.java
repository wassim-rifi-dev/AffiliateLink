package ma.youcode.affiliatelink.security.service.impl;

import ma.youcode.affiliatelink.common.enums.Niche;
import ma.youcode.affiliatelink.common.exception.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exception.InvalidRoleException;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.security.dto.response.AuthAdvertiserResponseDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthPublisherResponseDTO;
import ma.youcode.affiliatelink.security.dto.response.RegisterAdvertiserRequestDTO;
import ma.youcode.affiliatelink.security.service.JwtService;
import ma.youcode.affiliatelink.security.service.RefreshTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegisterServiceImplTest {

    private static final String EMAIL = "test@email.com";
    private static final String RAW_PASSWORD = "Password123";
    private static final String ENCODED_PASSWORD = "encodedPassword";
    private static final String ACCESS_TOKEN = "access-token";
    private static final String REFRESH_TOKEN = "refresh-token";

    @Mock
    private ProfileApi profileApi;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private RegisterServiceImpl registerService;

    // ---------- helpers ----------

    private RegisterAdvertiserRequestDTO advertiserRequest(Role role) {
        return new RegisterAdvertiserRequestDTO(
                EMAIL, RAW_PASSWORD, RAW_PASSWORD, role,
                "Test Company", "Technology", "https://test.com"
        );
    }

    private CreatePublisherRequestDTO publisherRequest(Role role) {
        return new CreatePublisherRequestDTO(
                EMAIL, "John", "Doe", RAW_PASSWORD, RAW_PASSWORD, role,
                Niche.TECH, "Bio", "Morocco"
        );
    }

    private AdvertiserResponseDTO advertiserResponse() {
        return AdvertiserResponseDTO.builder()
                .id(1L)
                .email(EMAIL)
                .role(Role.ADVERTISER)
                .status(ProfileStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .companyName("Test Company")
                .sector("Technology")
                .website("https://test.com")
                .build();
    }

    private PublisherResponseDTO publisherResponse() {
        return PublisherResponseDTO.builder()
                .id(2L)
                .email(EMAIL)
                .firstName("John")
                .lastName("Doe")
                .niche(Niche.TECH)
                .bio("Bio")
                .country("Morocco")
                .role(Role.PUBLISHER)
                .status(ProfileStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ---------- registerAdvertiser ----------

    @Test
    void registerAdvertiser_shouldReturnTokensAndAdvertiser_whenRequestIsValid() {
        RegisterAdvertiserRequestDTO request = advertiserRequest(Role.ADVERTISER);
        AdvertiserResponseDTO advertiser = advertiserResponse();
        Profile profile = mock(Profile.class);

        when(profileApi.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(ENCODED_PASSWORD);
        when(profileApi.registerAdvertiser(request, ENCODED_PASSWORD)).thenReturn(advertiser);
        when(jwtService.generateAccessToken(any(UserDetails.class))).thenReturn(ACCESS_TOKEN);
        when(profileApi.getProfileReference(1L)).thenReturn(profile);
        when(refreshTokenService.createRefreshToken(profile)).thenReturn(REFRESH_TOKEN);

        AuthAdvertiserResponseDTO result = registerService.registerAdvertiser(request);

        assertEquals(ACCESS_TOKEN, result.accessToken());
        assertEquals(REFRESH_TOKEN, result.refreshToken());
        assertSame(advertiser, result.advertiser());

        verify(profileApi).registerAdvertiser(request, ENCODED_PASSWORD);
        verify(refreshTokenService).createRefreshToken(profile);
    }

    @Test
    void registerAdvertiser_shouldBuildUserDetailsWithAdvertiserRole() {
        RegisterAdvertiserRequestDTO request = advertiserRequest(Role.ADVERTISER);
        AdvertiserResponseDTO advertiser = advertiserResponse();

        when(profileApi.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(ENCODED_PASSWORD);
        when(profileApi.registerAdvertiser(request, ENCODED_PASSWORD)).thenReturn(advertiser);
        when(jwtService.generateAccessToken(any(UserDetails.class))).thenReturn(ACCESS_TOKEN);

        registerService.registerAdvertiser(request);

        ArgumentCaptor<UserDetails> captor = ArgumentCaptor.forClass(UserDetails.class);
        verify(jwtService).generateAccessToken(captor.capture());
        UserDetails userDetails = captor.getValue();

        assertEquals(EMAIL, userDetails.getUsername());
        assertEquals(ENCODED_PASSWORD, userDetails.getPassword());
        assertTrue(userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADVERTISER"::equals));
    }

    @Test
    void registerAdvertiser_shouldThrowInvalidRoleException_whenRoleIsNotAdvertiser() {
        RegisterAdvertiserRequestDTO request = advertiserRequest(Role.PUBLISHER);

        assertThrows(InvalidRoleException.class, () -> registerService.registerAdvertiser(request));

        verify(profileApi, never()).existsByEmail(anyString());
        verifyNoInteractions(passwordEncoder, jwtService, refreshTokenService);
        verify(profileApi, never()).registerAdvertiser(any(), anyString());
    }

    @Test
    void registerAdvertiser_shouldThrowEmailAlreadyExistsException_whenEmailExists() {
        RegisterAdvertiserRequestDTO request = advertiserRequest(Role.ADVERTISER);

        when(profileApi.existsByEmail(EMAIL)).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class, () -> registerService.registerAdvertiser(request));

        verifyNoInteractions(passwordEncoder, jwtService, refreshTokenService);
        verify(profileApi, never()).registerAdvertiser(any(), anyString());
    }

    // ---------- registerPublisher ----------

    @Test
    void registerPublisher_shouldReturnTokensAndPublisher_whenRequestIsValid() {
        CreatePublisherRequestDTO request = publisherRequest(Role.PUBLISHER);
        PublisherResponseDTO publisher = publisherResponse();
        Profile profile = mock(Profile.class);

        when(profileApi.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(ENCODED_PASSWORD);
        when(profileApi.registerPublisher(request, ENCODED_PASSWORD)).thenReturn(publisher);
        when(jwtService.generateAccessToken(any(UserDetails.class))).thenReturn(ACCESS_TOKEN);
        when(profileApi.getProfileReference(2L)).thenReturn(profile);
        when(refreshTokenService.createRefreshToken(profile)).thenReturn(REFRESH_TOKEN);

        AuthPublisherResponseDTO result = registerService.registerPublisher(request);

        assertEquals(ACCESS_TOKEN, result.accessToken());
        assertEquals(REFRESH_TOKEN, result.refreshToken());
        assertSame(publisher, result.publisher());

        verify(profileApi).registerPublisher(request, ENCODED_PASSWORD);
        verify(refreshTokenService).createRefreshToken(profile);
    }

    @Test
    void registerPublisher_shouldBuildUserDetailsWithPublisherRole() {
        CreatePublisherRequestDTO request = publisherRequest(Role.PUBLISHER);
        PublisherResponseDTO publisher = publisherResponse();

        when(profileApi.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(ENCODED_PASSWORD);
        when(profileApi.registerPublisher(request, ENCODED_PASSWORD)).thenReturn(publisher);
        when(jwtService.generateAccessToken(any(UserDetails.class))).thenReturn(ACCESS_TOKEN);

        registerService.registerPublisher(request);

        ArgumentCaptor<UserDetails> captor = ArgumentCaptor.forClass(UserDetails.class);
        verify(jwtService).generateAccessToken(captor.capture());
        UserDetails userDetails = captor.getValue();

        assertEquals(EMAIL, userDetails.getUsername());
        assertEquals(ENCODED_PASSWORD, userDetails.getPassword());
        assertTrue(userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_PUBLISHER"::equals));
    }

    @Test
    void registerPublisher_shouldThrowInvalidRoleException_whenRoleIsNotPublisher() {
        CreatePublisherRequestDTO request = publisherRequest(Role.ADVERTISER);

        assertThrows(InvalidRoleException.class, () -> registerService.registerPublisher(request));

        verify(profileApi, never()).existsByEmail(anyString());
        verifyNoInteractions(passwordEncoder, jwtService, refreshTokenService);
        verify(profileApi, never()).registerPublisher(any(), anyString());
    }

    @Test
    void registerPublisher_shouldThrowEmailAlreadyExistsException_whenEmailExists() {
        CreatePublisherRequestDTO request = publisherRequest(Role.PUBLISHER);

        when(profileApi.existsByEmail(EMAIL)).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class, () -> registerService.registerPublisher(request));

        verifyNoInteractions(passwordEncoder, jwtService, refreshTokenService);
        verify(profileApi, never()).registerPublisher(any(), anyString());
    }
}
