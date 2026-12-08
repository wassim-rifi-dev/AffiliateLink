package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.profile.dto.request.UpdateProfileStatusRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.ProfileStatusResponseDTO;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.service.AdvertiserService;
import ma.youcode.affiliatelink.profile.service.ProfileService;
import ma.youcode.affiliatelink.profile.service.PublisherService;
import ma.youcode.affiliatelink.security.config.SecurityConfig;
import ma.youcode.affiliatelink.security.service.JwtService;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
@WebMvcTest(controllers = AdminProfileController.class, properties = "spring.docker.compose.enabled=false")
public class AdminProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private ProfileService profileService;

    @MockitoBean
    private AdvertiserService advertiserService;

    @MockitoBean
    private PublisherService publisherService;

    @Test
    void updateStatus_shouldReturn200() throws Exception {

        // Arrange
        String requestBody = """
                {
                  "status": "ACTIVE"
                }
                """;

        UpdateProfileStatusRequestDTO requestDTO = new UpdateProfileStatusRequestDTO(ProfileStatus.ACTIVE);

        ProfileStatusResponseDTO responseDTO = ProfileStatusResponseDTO.builder()
                .id(1L)
                .email("test@email.com")
                .status(ProfileStatus.ACTIVE)
                .build();

        when(profileService.updateStatus(1L, requestDTO)).thenReturn(responseDTO);

        // Act & Assert
        mockMvc.perform(patch("/api/admin/profiles/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("test@email.com"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Verify
        verify(profileService).updateStatus(1L, requestDTO);
    }

    @Test
    void updateStatus_shouldReturn404_whenProfileNotFound() throws Exception {

        // Arrange
        String requestBody = """
                {
                  "status": "ACTIVE"
                }
                """;

        UpdateProfileStatusRequestDTO requestDTO = new UpdateProfileStatusRequestDTO(ProfileStatus.ACTIVE);

        when(profileService.updateStatus(1L, requestDTO))
                .thenThrow(new ProfileNotExistException("Profile not found with id: 1"));

        // Act & Assert
        mockMvc.perform(patch("/api/admin/profiles/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Profile not found"))
                .andExpect(jsonPath("$.detail").value("Profile not found with id: 1"));

        // Verify
        verify(profileService).updateStatus(1L, requestDTO);
    }

    @Test
    void updateStatus_shouldReturn400_whenStatusIsNull() throws Exception {

        // Arrange
        String requestBody = """
                {
                  "status": null
                }
                """;

        // Act & Assert
        mockMvc.perform(patch("/api/admin/profiles/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        // Verify
        verifyNoInteractions(profileService);
    }

    @Test
    void getAllAdvertisers_shouldReturn200() throws Exception {

        // Arrange
        AdvertiserResponseDTO responseDTO1 = AdvertiserResponseDTO.builder()
                .id(1L)
                .email("test1@email.com")
                .companyName("Test Company 1")
                .build();

        AdvertiserResponseDTO responseDTO2 = AdvertiserResponseDTO.builder()
                .id(2L)
                .email("test2@email.com")
                .companyName("Test Company 2")
                .build();

        when(advertiserService.getAllAdvertisers()).thenReturn(List.of(responseDTO1, responseDTO2));

        // Act & Assert
        mockMvc.perform(get("/api/admin/profiles/advertisers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].companyName").value("Test Company 1"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].companyName").value("Test Company 2"));

        // Verify
        verify(advertiserService).getAllAdvertisers();
    }

    @Test
    void getAllPublisher_shouldReturn200() throws Exception {

        // Arrange
        PublisherResponseDTO responseDTO1 = PublisherResponseDTO.builder()
                .id(1L)
                .email("test1@email.com")
                .firstName("John")
                .build();

        PublisherResponseDTO responseDTO2 = PublisherResponseDTO.builder()
                .id(2L)
                .email("test2@email.com")
                .firstName("Jane")
                .build();

        when(publisherService.getAllPublisher()).thenReturn(List.of(responseDTO1, responseDTO2));

        // Act & Assert
        mockMvc.perform(get("/api/admin/profiles/publishers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].firstName").value("John"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].firstName").value("Jane"));

        // Verify
        verify(publisherService).getAllPublisher();
    }
}
