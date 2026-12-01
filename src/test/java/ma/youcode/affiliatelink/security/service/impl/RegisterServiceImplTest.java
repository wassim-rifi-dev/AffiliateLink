package ma.youcode.affiliatelink.security.service.impl;

import ma.youcode.affiliatelink.security.service.JwtService;
import ma.youcode.affiliatelink.security.service.RefreshTokenService;

import ma.youcode.affiliatelink.common.enums.Niche;
import ma.youcode.affiliatelink.common.exception.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.exception.InvalidRoleException;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import ma.youcode.affiliatelink.security.dto.response.AuthPublisherResponseDTO;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.security.dto.response.AuthAdvertiserResponseDTO;
import ma.youcode.affiliatelink.security.dto.response.RegisterAdvertiserRequestDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegisterServiceImplTest {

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

    private RegisterAdvertiserRequestDTO request(Role role) {
        return new RegisterAdvertiserRequestDTO(
                "adv@email.com", "Password123", "Password123", role,
                "Acme", "Technology", "https://acme.com"
        );
    }

    @Test
    void registerAdvertiser_shouldCreateProfileThroughProfileApiAndReturnTokens() {
        RegisterAdvertiserRequestDTO dto = request(Role.ADVERTISER);
        AdvertiserResponseDTO created = AdvertiserResponseDTO.builder()
                .id(1L).email(dto.email()).role(Role.ADVERTISER).status(ProfileStatus.PENDING)
                .companyName("Acme").sector("Technology").website("https://acme.com")
                .build();
        Advertiser reference = new Advertiser();

        when(profileApi.existsByEmail(dto.email())).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hashed");
        when(profileApi.registerAdvertiser(dto, "hashed")).thenReturn(created);
        when(jwtService.generateAccessToken(any(UserDetails.class))).thenReturn("access");
        when(profileApi.getProfileReference(1L)).thenReturn(reference);
        when(refreshTokenService.createRefreshToken(reference)).thenReturn("refresh");

        AuthAdvertiserResponseDTO result = registerService.registerAdvertiser(dto);

        assertEquals("access", result.accessToken());
        assertEquals("refresh", result.refreshToken());
        assertEquals(created, result.advertiser());
        verify(profileApi).registerAdvertiser(dto, "hashed");
    }

    @Test
    void registerAdvertiser_shouldThrow_whenEmailAlreadyExists() {
        RegisterAdvertiserRequestDTO dto = request(Role.ADVERTISER);
        when(profileApi.existsByEmail(dto.email())).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class, () -> registerService.registerAdvertiser(dto));

        verify(profileApi, never()).registerAdvertiser(any(), any());
    }

    @Test
    void registerAdvertiser_shouldThrow_whenRoleIsNotAdvertiser() {
        RegisterAdvertiserRequestDTO dto = request(Role.PUBLISHER);

        assertThrows(InvalidRoleException.class, () -> registerService.registerAdvertiser(dto));

        verify(profileApi, never()).existsByEmail(any());
    }

    private CreatePublisherRequestDTO publisherRequest(Role role) {
        return new CreatePublisherRequestDTO(
                "pub@email.com", "John", "Doe", "Password123", "Password123", role,
                Niche.TECH, "Tech blogger", "Morocco"
        );
    }

    @Test
    void registerPublisher_shouldCreateProfileThroughProfileApiAndReturnTokens() {
        CreatePublisherRequestDTO dto = publisherRequest(Role.PUBLISHER);
        PublisherResponseDTO created = PublisherResponseDTO.builder()
                .id(2L).email(dto.email()).build();
        Publisher reference = new Publisher();

        when(profileApi.existsByEmail(dto.email())).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hashed");
        when(profileApi.registerPublisher(dto, "hashed")).thenReturn(created);
        when(jwtService.generateAccessToken(any(UserDetails.class))).thenReturn("access");
        when(profileApi.getProfileReference(2L)).thenReturn(reference);
        when(refreshTokenService.createRefreshToken(reference)).thenReturn("refresh");

        AuthPublisherResponseDTO result = registerService.registerPublisher(dto);

        assertEquals("access", result.accessToken());
        assertEquals("refresh", result.refreshToken());
        assertEquals(created, result.publisher());
        verify(profileApi).registerPublisher(dto, "hashed");
    }

    @Test
    void registerPublisher_shouldThrow_whenEmailAlreadyExists() {
        CreatePublisherRequestDTO dto = publisherRequest(Role.PUBLISHER);
        when(profileApi.existsByEmail(dto.email())).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class, () -> registerService.registerPublisher(dto));

        verify(profileApi, never()).registerPublisher(any(), any());
    }

    @Test
    void registerPublisher_shouldThrow_whenRoleIsNotPublisher() {
        CreatePublisherRequestDTO dto = publisherRequest(Role.ADVERTISER);

        assertThrows(InvalidRoleException.class, () -> registerService.registerPublisher(dto));

        verify(profileApi, never()).existsByEmail(any());
    }
}
