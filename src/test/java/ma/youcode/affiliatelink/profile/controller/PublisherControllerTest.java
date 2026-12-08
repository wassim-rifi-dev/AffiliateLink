package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.common.enums.Niche;
import ma.youcode.affiliatelink.common.exception.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WithMockUser(roles = "PUBLISHER")
@WebMvcTest(controllers = PublisherController.class, properties = "spring.docker.compose.enabled=false")
public class PublisherControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private PublisherService publisherService;

    private static final String VALID_REQUEST_BODY = """
            {
              "email": "test@email.com",
              "firstName": "John",
              "lastName": "Doe",
              "niche": "TECH",
              "bio": "Tech blogger",
              "country": "Morocco"
            }
            """;

    private static final CreatePublisherRequestDTO VALID_REQUEST_DTO = new CreatePublisherRequestDTO(
            "test@email.com",
            "John",
            "Doe",
            "Password123",
            "Password123",
            Role.PUBLISHER,
            Niche.TECH,
            "Tech blogger",
            "Morocco"
    );

    @Test
    void getPublisherById_shouldReturn200() throws Exception {

        // Arrange
        PublisherResponseDTO responseDTO = PublisherResponseDTO.builder()
                .id(1L)
                .email("test@email.com")
                .firstName("John")
                .lastName("Doe")
                .status(ProfileStatus.ACTIVE)
                .build();

        when(publisherService.getPublisherById(1L)).thenReturn(responseDTO);

        // Act & Assert
        mockMvc.perform(get("/api/publishers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("test@email.com"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Verify
        verify(publisherService).getPublisherById(1L);
    }

    @Test
    void getPublisherById_shouldReturn404_whenNotFound() throws Exception {

        // Arrange
        when(publisherService.getPublisherById(1L))
                .thenThrow(new ProfileNotExistException("Publisher not found with id: 1"));

        // Act & Assert
        mockMvc.perform(get("/api/publishers/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Profile not found"))
                .andExpect(jsonPath("$.detail").value("Publisher not found with id: 1"));

        // Verify
        verify(publisherService).getPublisherById(1L);
    }
}
