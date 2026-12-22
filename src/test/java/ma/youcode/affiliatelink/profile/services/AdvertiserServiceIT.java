package ma.youcode.affiliatelink.profile.services;

import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.common.exception.CompanyNameAlreadyExistsException;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.profile.dto.request.RegisterAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import ma.youcode.affiliatelink.profile.service.AdvertiserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.docker.compose.enabled=false")
@Testcontainers
@Transactional
public class AdvertiserServiceIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private AdvertiserService advertiserService;

    @Autowired
    private AdvertiserRepository advertiserRepository;

    private RegisterAdvertiserRequestDTO buildRequest(String email, String companyName) {
        return new RegisterAdvertiserRequestDTO(
                email,
                "Password123",
                "Password123",
                Role.ADVERTISER,
                companyName,
                "Technology",
                "https://test.com"
        );
    }

    private Advertiser saveAdvertiser(String email, String companyName, ProfileStatus status) {
        return advertiserRepository.saveAndFlush(Advertiser.builder()
                .email(email)
                .password("encoded-password")
                .companyName(companyName)
                .sector("Technology")
                .website("https://test.com")
                .status(status)
                .build());
    }

    @Test
    void registerAdvertiser_shouldPersistAndReturnResponse() {

        // Arrange
        RegisterAdvertiserRequestDTO requestDTO = buildRequest("test@email.com", "Test Company");

        // Act
        AdvertiserResponseDTO result = advertiserService.registerAdvertiser(requestDTO, "encodedPassword");

        // Assert
        assertNotNull(result);
        assertNotNull(result.id());
        assertNotNull(result.createdAt());
        assertEquals("test@email.com", result.email());
        assertEquals("Test Company", result.companyName());
        assertEquals("Technology", result.sector());
        assertEquals("https://test.com", result.website());
        assertTrue(advertiserRepository.existsById(result.id()));
    }

    @Test
    void registerAdvertiser_shouldReturnStatusPending() {

        // Arrange
        RegisterAdvertiserRequestDTO requestDTO = buildRequest("test@email.com", "Test Company");

        // Act
        AdvertiserResponseDTO result = advertiserService.registerAdvertiser(requestDTO, "encodedPassword");

        // Assert
        assertEquals(ProfileStatus.PENDING, result.status());
    }

    @Test
    void registerAdvertiser_shouldThrowCompanyNameAlreadyExistsException_whenCompanyNameExists() {

        // Arrange
        saveAdvertiser("first@email.com", "Test Company", ProfileStatus.PENDING);
        RegisterAdvertiserRequestDTO requestDTO = buildRequest("second@email.com", "Test Company");

        // Act & Assert
        assertThrows(CompanyNameAlreadyExistsException.class,
                () -> advertiserService.registerAdvertiser(requestDTO, "encodedPassword"));
    }

    @Test
    void getAllAdvertisers_shouldReturnAllAdvertisers() {

        // Arrange
        saveAdvertiser("first@email.com", "First Company", ProfileStatus.PENDING);
        saveAdvertiser("second@email.com", "Second Company", ProfileStatus.ACTIVE);

        // Act
        List<AdvertiserResponseDTO> result = advertiserService.getAllAdvertisers();

        // Assert
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(a -> a.email().equals("first@email.com")));
        assertTrue(result.stream().anyMatch(a -> a.email().equals("second@email.com")));
    }

    @Test
    void getAllAdvertisers_shouldReturnEmptyList_whenNoAdvertisers() {

        // Act
        List<AdvertiserResponseDTO> result = advertiserService.getAllAdvertisers();

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getAdvertiserById_shouldReturnAdvertiser_whenExists() {

        // Arrange
        Advertiser saved = saveAdvertiser("test@email.com", "Test Company", ProfileStatus.PENDING);
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        "test@email.com", null, java.util.List.of()));

        // Act
        AdvertiserResponseDTO result = advertiserService.getAdvertiserById(saved.getId());

        // Assert
        assertEquals(saved.getId(), result.id());
        assertEquals("test@email.com", result.email());
        assertEquals("Test Company", result.companyName());
    }

    @Test
    void getAdvertiserById_shouldThrowProfileNotExistException_whenNotFound() {

        // Act & Assert
        assertThrows(ProfileNotExistException.class,
                () -> advertiserService.getAdvertiserById(999L));
    }

    @Test
    void advertiserExists_shouldReturnTrue_whenExists() {

        // Arrange
        Advertiser saved = saveAdvertiser("test@email.com", "Test Company", ProfileStatus.PENDING);

        // Act
        boolean result = advertiserService.advertiserExists(saved.getId());

        // Assert
        assertTrue(result);
    }

    @Test
    void advertiserExists_shouldReturnFalse_whenNotExists() {

        // Act
        boolean result = advertiserService.advertiserExists(999L);

        // Assert
        assertFalse(result);
    }

    @Test
    void isActiveAdvertiser_shouldReturnTrue_whenStatusIsActive() {

        // Arrange
        Advertiser saved = saveAdvertiser("test@email.com", "Test Company", ProfileStatus.ACTIVE);

        // Act
        boolean result = advertiserService.isActiveAdvertiser(saved.getId());

        // Assert
        assertTrue(result);
    }

    @Test
    void isActiveAdvertiser_shouldReturnFalse_whenStatusIsPending() {

        // Arrange
        Advertiser saved = saveAdvertiser("test@email.com", "Test Company", ProfileStatus.PENDING);

        // Act
        boolean result = advertiserService.isActiveAdvertiser(saved.getId());

        // Assert
        assertFalse(result);
    }

    @Test
    void isActiveAdvertiser_shouldReturnFalse_whenStatusIsSuspended() {

        // Arrange
        Advertiser saved = saveAdvertiser("test@email.com", "Test Company", ProfileStatus.SUSPENDED);

        // Act
        boolean result = advertiserService.isActiveAdvertiser(saved.getId());

        // Assert
        assertFalse(result);
    }

    @Test
    void isActiveAdvertiser_shouldReturnFalse_whenNotExists() {

        // Act
        boolean result = advertiserService.isActiveAdvertiser(999L);

        // Assert
        assertFalse(result);
    }
}
