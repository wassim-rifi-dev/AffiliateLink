package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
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
public class AdvertiserControllerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AdvertiserRepository advertiserRepository;

    private Advertiser saveAdvertiser(String email, String companyName) {
        return advertiserRepository.saveAndFlush(Advertiser.builder()
                .email(email)
                .password("encoded-password")
                .companyName(companyName)
                .sector("Technology")
                .website("https://test.com")
                .status(ProfileStatus.PENDING)
                .build());
    }

    @Test
    void getAdvertiserById_shouldReturn200_whenOwnProfile() throws Exception {
        Advertiser saved = saveAdvertiser("test@email.com", "Test Company");

        mockMvc.perform(get("/api/advertisers/{id}", saved.getId())
                        .with(user("test@email.com").roles("ADVERTISER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.companyName").value("Test Company"));
    }

    @Test
    void getAdvertiserById_shouldReturn404_whenAnotherAdvertiserProfile() throws Exception {
        Advertiser saved = saveAdvertiser("owner@email.com", "Owner Company");

        mockMvc.perform(get("/api/advertisers/{id}", saved.getId())
                        .with(user("other@email.com").roles("ADVERTISER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAdvertiserById_shouldReturn404_whenNotFound() throws Exception {
        mockMvc.perform(get("/api/advertisers/{id}", 999L)
                        .with(user("test@email.com").roles("ADVERTISER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Profile not found"));
    }

    @Test
    void getAdvertiserById_shouldReturn401_whenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/advertisers/{id}", 1L))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminGetAdvertiserById_shouldReturn200_forAnyProfile() throws Exception {
        Advertiser saved = saveAdvertiser("owner@email.com", "Owner Company");

        mockMvc.perform(get("/api/admin/profiles/advertisers/{id}", saved.getId())
                        .with(user("admin@email.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("owner@email.com"));
    }
}
