package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.common.enums.Niche;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.docker.compose.enabled=false")
@AutoConfigureMockMvc
@Testcontainers
@Transactional
public class PublisherControllerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PublisherRepository publisherRepository;

    private Publisher savePublisher(String email) {
        return publisherRepository.saveAndFlush(Publisher.builder()
                .email(email)
                .password("encoded-password")
                .firstName("John")
                .lastName("Doe")
                .niche(Niche.TECH)
                .bio("Tech publisher")
                .country("Morocco")
                .status(ProfileStatus.PENDING)
                .build());
    }

    @Test
    void getPublisherById_shouldReturn200_whenOwnProfile() throws Exception {
        Publisher saved = savePublisher("test@email.com");

        mockMvc.perform(get("/api/publishers/{id}", saved.getId())
                        .with(user("test@email.com").roles("PUBLISHER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.email").value("test@email.com"));
    }

    @Test
    void getPublisherById_shouldReturn404_whenAnotherPublisherProfile() throws Exception {
        Publisher saved = savePublisher("owner@email.com");

        mockMvc.perform(get("/api/publishers/{id}", saved.getId())
                        .with(user("other@email.com").roles("PUBLISHER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void getPublisherById_shouldReturn404_whenNotFound() throws Exception {
        mockMvc.perform(get("/api/publishers/{id}", 999L)
                        .with(user("test@email.com").roles("PUBLISHER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Profile not found"));
    }

    @Test
    void getPublisherById_shouldReturn401_whenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/publishers/{id}", 1L))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminGetPublisherById_shouldReturn200_forAnyProfile() throws Exception {
        Publisher saved = savePublisher("owner@email.com");

        mockMvc.perform(get("/api/admin/profiles/publishers/{id}", saved.getId())
                        .with(user("admin@email.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("owner@email.com"));
    }
}
