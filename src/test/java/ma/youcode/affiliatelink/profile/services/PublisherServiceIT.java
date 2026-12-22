package ma.youcode.affiliatelink.profile.services;

import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.common.enums.Niche;
import ma.youcode.affiliatelink.common.exception.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
import ma.youcode.affiliatelink.profile.service.PublisherService;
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
public class PublisherServiceIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private PublisherService publisherService;

    @Autowired
    private PublisherRepository publisherRepository;

    private CreatePublisherRequestDTO buildRequest(String email) {
        return new CreatePublisherRequestDTO(
                email,
                "John",
                "Doe",
                "Password123",
                "Password123",
                Role.PUBLISHER,
                Niche.TECH,
                "Tech publisher",
                "Morocco"
        );
    }

    private Publisher savePublisher(String email) {
        return publisherRepository.saveAndFlush(Publisher.builder()
                .email(email)
                .password("encoded-password")
                .firstName("John")
                .lastName("Doe")
                .niche(Niche.TECH)
                .bio("Tech publisher")
                .country("Morocco")
                .build());
    }

    @Test
    void getAllPublisher_shouldReturnAllPublishers() {

        // Arrange
        savePublisher("first@email.com");
        savePublisher("second@email.com");

        // Act
        List<PublisherResponseDTO> result = publisherService.getAllPublisher();

        // Assert
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(p -> p.email().equals("first@email.com")));
        assertTrue(result.stream().anyMatch(p -> p.email().equals("second@email.com")));
    }

    @Test
    void getAllPublisher_shouldReturnEmptyList_whenNoPublishers() {

        // Act
        List<PublisherResponseDTO> result = publisherService.getAllPublisher();

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getPublisherById_shouldReturnPublisher_whenExists() {

        // Arrange
        Publisher saved = savePublisher("test@email.com");
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        "test@email.com", null, List.of()));

        // Act
        PublisherResponseDTO result = publisherService.getPublisherById(saved.getId());

        // Assert
        assertEquals(saved.getId(), result.id());
        assertEquals("test@email.com", result.email());
        assertEquals("John", result.firstName());
        assertEquals("Doe", result.lastName());
    }

    @Test
    void getPublisherById_shouldThrowProfileNotExistException_whenNotFound() {

        // Act & Assert
        assertThrows(ProfileNotExistException.class,
                () -> publisherService.getPublisherById(999L));
    }
}
