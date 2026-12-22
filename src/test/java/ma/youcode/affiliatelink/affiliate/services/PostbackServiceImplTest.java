package ma.youcode.affiliatelink.affiliate.services;

import ma.youcode.affiliatelink.affiliate.config.AttributionProperties;
import ma.youcode.affiliatelink.affiliate.dto.request.PostbackRequestDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.ConversionResponseDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;
import ma.youcode.affiliatelink.affiliate.mapper.ConversionMapper;
import ma.youcode.affiliatelink.affiliate.model.entity.Click;
import ma.youcode.affiliatelink.affiliate.model.entity.Commission;
import ma.youcode.affiliatelink.affiliate.model.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.model.entity.Participation;
import ma.youcode.affiliatelink.affiliate.model.enums.ConversionType;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.BudgetExhaustionPublisher;
import ma.youcode.affiliatelink.affiliate.service.impl.PostbackServiceImpl;
import ma.youcode.affiliatelink.common.exception.BusinessRuleException;
import ma.youcode.affiliatelink.common.exception.ClickNotFoundException;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.offer.model.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.model.enums.PayoutModel;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostbackServiceImplTest {

    private static final String EMAIL = "salma@shop.ma";
    private static final Long SALMA_ID = 1L;
    private static final Long CAMPAIGN_ID = 3L;
    private static final UUID CLICK_ID = UUID.fromString("0b6f2c1e-1111-4a5b-9c3d-2e7f8a9b0c1d");

    @Mock
    private ClickRepository clickRepository;

    @Mock
    private ParticipationRepository participationRepository;

    @Mock
    private ConversionRepository conversionRepository;

    @Mock
    private ConversionMapper conversionMapper;

    @Mock
    private ProfileApi profileApi;

    @Mock
    private OfferApi offerApi;

    @Mock
    private CommissionRepository commissionRepository;

    @Mock
    private BudgetExhaustionPublisher budgetExhaustionPublisher;

    private PostbackServiceImpl postbackService;

    private final io.micrometer.core.instrument.simple.SimpleMeterRegistry meterRegistry =
            new io.micrometer.core.instrument.simple.SimpleMeterRegistry();

    private final io.micrometer.observation.ObservationRegistry observationRegistry = observationRegistry();

    private io.micrometer.observation.ObservationRegistry observationRegistry() {
        io.micrometer.observation.ObservationRegistry registry = io.micrometer.observation.ObservationRegistry.create();
        registry.observationConfig().observationHandler(
                new io.micrometer.core.instrument.observation.DefaultMeterObservationHandler(meterRegistry));
        return registry;
    }

    /** Builds the service with the given affiliate.attribution.window. */
    private PostbackServiceImpl serviceWithAttributionWindow(Duration window) {
        return new PostbackServiceImpl(clickRepository, participationRepository, conversionRepository,
                commissionRepository, conversionMapper, profileApi, offerApi, budgetExhaustionPublisher,
                new AttributionProperties(window), meterRegistry, observationRegistry);
    }

    @BeforeEach
    void authenticate() {
        postbackService = serviceWithAttributionWindow(Duration.ofDays(30));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(EMAIL, null, List.of()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void loggedInAsSalma() {
        when(profileApi.findProfileByEmail(EMAIL))
                .thenReturn(Optional.of(Advertiser.builder().id(SALMA_ID).email(EMAIL).build()));
    }

    private void clickExists(LocalDateTime clickedAt, Long campaignOwnerId, PayoutModel model, String payoutValue) {
        when(clickRepository.findByClickId(CLICK_ID)).thenReturn(Optional.of(Click.builder()
                .id(100L).clickId(CLICK_ID).participationId(10L).ipHash("h").billable(true)
                .clickedAt(clickedAt).build()));
        when(participationRepository.findById(10L)).thenReturn(Optional.of(Participation.builder()
                .id(10L).publisherId(7L).campaignId(CAMPAIGN_ID).affiliateCode("code").build()));
        when(offerApi.findCampaign(CAMPAIGN_ID)).thenReturn(Optional.of(new CampaignInfo(
                CAMPAIGN_ID, campaignOwnerId, CampaignStatus.ACTIVE, model, new BigDecimal(payoutValue))));
    }

    private void newConversionAccepted() {
        when(conversionRepository.findByClickIdAndOrderId(CLICK_ID, "ORDER-42")).thenReturn(Optional.empty());
        when(offerApi.reserveBudget(eq(CAMPAIGN_ID), any(BigDecimal.class))).thenReturn(new BigDecimal("1000"));
        when(conversionRepository.save(any(Conversion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(commissionRepository.save(any(Commission.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static PostbackRequestDTO sale(String amount) {
        return new PostbackRequestDTO(CLICK_ID, "ORDER-42", ConversionType.SALE,
                amount == null ? null : new BigDecimal(amount));
    }

    @Test
    void commissionCounter_increasesForCplAndCpa() {
        loggedInAsSalma();
        newConversionAccepted();
        when(conversionMapper.toResponseDTO(any(Conversion.class), any(Commission.class)))
                .thenReturn(ConversionResponseDTO.builder().build());

        clickExists(LocalDateTime.now().minusDays(2), SALMA_ID, PayoutModel.CPL, "5");
        postbackService.declareConversion(new PostbackRequestDTO(CLICK_ID, "ORDER-42", ConversionType.LEAD, null));
        assertEquals(1.0, meterRegistry.get("affiliate.commissions").tag("modele", "CPL").counter().count());

        clickExists(LocalDateTime.now().minusDays(2), SALMA_ID, PayoutModel.CPA_FIXED, "5");
        postbackService.declareConversion(sale("100"));
        assertEquals(1.0, meterRegistry.get("affiliate.commissions").tag("modele", "CPA").counter().count());
    }

    @Test
    void postbackTimer_isTaggedByResultAndReason() {
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(2), SALMA_ID, PayoutModel.CPA_PERCENT, "10");
        newConversionAccepted();
        when(conversionMapper.toResponseDTO(any(Conversion.class), any(Commission.class)))
                .thenReturn(ConversionResponseDTO.builder().build());
        postbackService.declareConversion(sale("100"));

        when(conversionRepository.findByClickIdAndOrderId(CLICK_ID, "ORDER-42"))
                .thenReturn(Optional.of(Conversion.builder().id(1L).build()));
        postbackService.declareConversion(sale("100"));

        clickExists(LocalDateTime.now().minusDays(40), SALMA_ID, PayoutModel.CPA_PERCENT, "10");
        when(conversionRepository.findByClickIdAndOrderId(CLICK_ID, "ORDER-42")).thenReturn(Optional.empty());
        assertThrows(BusinessRuleException.class, () -> postbackService.declareConversion(sale("100")));

        var endpoint = new org.springframework.boot.micrometer.metrics.actuate.endpoint.MetricsEndpoint(meterRegistry);
        var refused = endpoint.metric("affiliate.postbacks", List.of("resultat:refuse", "raison:FENETRE_DEPASSEE"));
        System.out.println("ACTUATOR affiliate.postbacks refuse/FENETRE_DEPASSEE -> " + refused.getMeasurements());
        assertEquals(java.util.Set.of("COUNT", "TOTAL_TIME", "MAX"),
                refused.getMeasurements().stream().map(m -> m.getStatistic().name()).collect(java.util.stream.Collectors.toSet()));
        assertEquals(1, meterRegistry.get("affiliate.postbacks").tags("resultat", "accepte", "raison", "AUCUNE").timer().count());
        assertEquals(1, meterRegistry.get("affiliate.postbacks").tags("resultat", "doublon", "raison", "AUCUNE").timer().count());
        assertEquals(1, meterRegistry.get("affiliate.postbacks").tags("resultat", "refuse", "raison", "FENETRE_DEPASSEE").timer().count());
    }

    @Test
    void validPostback_createsConversionWithPercentCommission() {
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(2), SALMA_ID, PayoutModel.CPA_PERCENT, "10");
        newConversionAccepted();
        when(conversionMapper.toResponseDTO(any(Conversion.class), any(Commission.class)))
                .thenReturn(ConversionResponseDTO.builder().build());

        PostbackResult result = postbackService.declareConversion(sale("249.90"));

        assertTrue(result.created());
        ArgumentCaptor<Conversion> savedConversion = ArgumentCaptor.forClass(Conversion.class);
        verify(conversionRepository).save(savedConversion.capture());
        assertEquals(7L, savedConversion.getValue().getPublisherId());
        assertEquals(CAMPAIGN_ID, savedConversion.getValue().getCampaignId());
        ArgumentCaptor<Commission> savedCommission = ArgumentCaptor.forClass(Commission.class);
        verify(commissionRepository).save(savedCommission.capture());
        assertEquals(new BigDecimal("24.99"), savedCommission.getValue().getAmount());
    }

    @Test
    void validPostback_fixedCommission() {
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(29), SALMA_ID, PayoutModel.CPA_FIXED, "15.00");
        newConversionAccepted();

        postbackService.declareConversion(sale(null));

        ArgumentCaptor<Commission> saved = ArgumentCaptor.forClass(Commission.class);
        verify(commissionRepository).save(saved.capture());
        assertEquals(new BigDecimal("15.00"), saved.getValue().getAmount());
    }

    @Test
    void samePostbackAgain_returnsExistingWithoutCreating() {
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(40), SALMA_ID, PayoutModel.CPA_FIXED, "15.00");
        Conversion existing = Conversion.builder().id(5L).clickId(CLICK_ID).orderId("ORDER-42").build();
        when(conversionRepository.findByClickIdAndOrderId(CLICK_ID, "ORDER-42")).thenReturn(Optional.of(existing));
        when(commissionRepository.findByConversionId(5L)).thenReturn(Optional.empty());
        when(conversionMapper.toResponseDTO(eq(existing), isNull())).thenReturn(ConversionResponseDTO.builder().id(5L).build());

        PostbackResult result = postbackService.declareConversion(sale("10"));

        assertFalse(result.created());
        assertEquals(5L, result.conversion().id());
        verify(conversionRepository, never()).save(any());
    }

    @Test
    void unknownClick_throwsNotFound() {
        loggedInAsSalma();
        when(clickRepository.findByClickId(CLICK_ID)).thenReturn(Optional.empty());

        assertThrows(ClickNotFoundException.class, () -> postbackService.declareConversion(sale("10")));
    }

    @Test
    void clickOfAnotherAdvertiser_isForbidden() {
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(1), 99L, PayoutModel.CPA_FIXED, "15.00");

        assertThrows(AccessDeniedException.class, () -> postbackService.declareConversion(sale("10")));
        verify(conversionRepository, never()).save(any());
    }

    @Test
    void after30Days_isRejected() {
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(31), SALMA_ID, PayoutModel.CPA_FIXED, "15.00");
        when(conversionRepository.findByClickIdAndOrderId(CLICK_ID, "ORDER-42")).thenReturn(Optional.empty());

        assertThrows(BusinessRuleException.class, () -> postbackService.declareConversion(sale("10")));
        verify(conversionRepository, never()).save(any());
    }

    @Test
    void attributionWindowComesFromConfiguration_shorterWindowRejectsClick() {
        // same 10-day-old click: accepted with 30d, rejected once affiliate.attribution.window=7d
        postbackService = serviceWithAttributionWindow(Duration.ofDays(7));
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(10), SALMA_ID, PayoutModel.CPA_FIXED, "15.00");
        when(conversionRepository.findByClickIdAndOrderId(CLICK_ID, "ORDER-42")).thenReturn(Optional.empty());

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> postbackService.declareConversion(sale("10")));
        assertTrue(error.getMessage().contains("7 days"), error.getMessage());
        verify(conversionRepository, never()).save(any());
    }

    @Test
    void attributionWindowComesFromConfiguration_longerWindowAcceptsClick() {
        // a 40-day-old click is out of the default 30d window, but inside affiliate.attribution.window=60d
        postbackService = serviceWithAttributionWindow(Duration.ofDays(60));
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(40), SALMA_ID, PayoutModel.CPA_FIXED, "15.00");
        newConversionAccepted();

        PostbackResult result = postbackService.declareConversion(sale(null));

        assertTrue(result.created());
    }

    @Test
    void saleOnCpcCampaign_isIncompatible() {
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(1), SALMA_ID, PayoutModel.CPC, "0.50");
        when(conversionRepository.findByClickIdAndOrderId(CLICK_ID, "ORDER-42")).thenReturn(Optional.empty());

        assertThrows(BusinessRuleException.class, () -> postbackService.declareConversion(sale("10")));
        verify(conversionRepository, never()).save(any());
    }

    @Test
    void saleOnCplCampaign_isIncompatible() {
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(1), SALMA_ID, PayoutModel.CPL, "2.00");
        when(conversionRepository.findByClickIdAndOrderId(CLICK_ID, "ORDER-42")).thenReturn(Optional.empty());

        assertThrows(BusinessRuleException.class, () -> postbackService.declareConversion(sale("10")));
    }

    @Test
    void percentCampaignWithoutAmount_isIncompatible() {
        loggedInAsSalma();
        clickExists(LocalDateTime.now().minusDays(1), SALMA_ID, PayoutModel.CPA_PERCENT, "10");
        when(conversionRepository.findByClickIdAndOrderId(CLICK_ID, "ORDER-42")).thenReturn(Optional.empty());

        assertThrows(BusinessRuleException.class, () -> postbackService.declareConversion(sale(null)));
    }

    @Test
    void publisher_isForbidden() {
        when(profileApi.findProfileByEmail(EMAIL))
                .thenReturn(Optional.of(Publisher.builder().id(7L).email(EMAIL).build()));

        assertThrows(AccessDeniedException.class, () -> postbackService.declareConversion(sale("10")));
        verify(clickRepository, never()).findByClickId(any());
    }
}
