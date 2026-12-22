package ma.youcode.affiliatelink.affiliate.controller;

import ma.youcode.affiliatelink.affiliate.dto.request.PostbackRequestDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.ConversionResponseDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;
import ma.youcode.affiliatelink.affiliate.service.PostbackService;
import ma.youcode.affiliatelink.affiliate.ratelimit.PostbackRateLimiter;
import ma.youcode.affiliatelink.common.enums.RaisonRefus;
import ma.youcode.affiliatelink.common.exception.BusinessRuleException;
import ma.youcode.affiliatelink.common.exception.ClickOfAnotherAdvertiserException;
import ma.youcode.affiliatelink.common.exception.ClickNotFoundException;
import ma.youcode.affiliatelink.security.config.SecurityConfig;
import ma.youcode.affiliatelink.security.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WebMvcTest(controllers = PostbackController.class, properties = "spring.docker.compose.enabled=false")
class PostbackControllerTest {

    private static final String URL = "/api/postbacks";
    private static final String BODY = """
            {"clickId":"0b6f2c1e-1111-4a5b-9c3d-2e7f8a9b0c1d","orderId":"ORDER-42","type":"SALE","amount":249.90}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private PostbackService postbackService;

    @MockitoBean
    private PostbackRateLimiter postbackRateLimiter;

    private org.springframework.test.web.servlet.ResultActions send() throws Exception {
        return mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(BODY));
    }

    @Test
    @WithMockUser(roles = "ADVERTISER")
    void validPostback_returns201() throws Exception {
        when(postbackService.declareConversion(any(PostbackRequestDTO.class)))
                .thenReturn(new PostbackResult(ConversionResponseDTO.builder().id(1L).orderId("ORDER-42").build(), true));

        send().andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser(roles = "ADVERTISER")
    void samePostbackAgain_returns200() throws Exception {
        when(postbackService.declareConversion(any(PostbackRequestDTO.class)))
                .thenReturn(new PostbackResult(ConversionResponseDTO.builder().id(1L).build(), false));

        send().andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser(roles = "ADVERTISER")
    void unknownClick_returns404() throws Exception {
        when(postbackService.declareConversion(any(PostbackRequestDTO.class)))
                .thenThrow(new ClickNotFoundException("Click not found"));

        send().andExpect(status().isNotFound())
                .andExpect(jsonPath("$.raison").value("CLIC_INCONNU"));
    }

    @Test
    @WithMockUser(roles = "ADVERTISER")
    void clickOfAnotherAdvertiser_returns403() throws Exception {
        when(postbackService.declareConversion(any(PostbackRequestDTO.class)))
                .thenThrow(new ClickOfAnotherAdvertiserException("This click does not belong to one of your campaigns"));

        send().andExpect(status().isForbidden())
                .andExpect(jsonPath("$.raison").value("AUTRE_MARQUE"));
    }

    @Test
    @WithMockUser(roles = "ADVERTISER")
    void after30Days_returns409() throws Exception {
        when(postbackService.declareConversion(any(PostbackRequestDTO.class)))
                .thenThrow(new BusinessRuleException("The conversion happened more than 30 days after the click",
                        RaisonRefus.FENETRE_DEPASSEE));

        send().andExpect(status().isConflict())
                .andExpect(jsonPath("$.raison").value("FENETRE_DEPASSEE"));
    }

    @Test
    @WithMockUser(roles = "ADVERTISER")
    void incompatibleConversion_returns409() throws Exception {
        when(postbackService.declareConversion(any(PostbackRequestDTO.class)))
                .thenThrow(new BusinessRuleException("Conversion of type SALE is not compatible with a CPC campaign",
                        RaisonRefus.TYPE_INCOMPATIBLE));

        send().andExpect(status().isConflict())
                .andExpect(jsonPath("$.raison").value("TYPE_INCOMPATIBLE"));
    }

    @Test
    @WithMockUser(roles = "PUBLISHER")
    void publisher_returns403() throws Exception {
        send().andExpect(status().isForbidden());

        verifyNoInteractions(postbackService);
    }

    @Test
    @WithMockUser(roles = "ADVERTISER")
    void missingClickId_returns400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":\"ORDER-42\",\"type\":\"SALE\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(postbackService);
    }
}
