package ma.youcode.affiliatelink.affiliate.config;

import ma.youcode.affiliatelink.affiliate.mapper.ParticipationMapper;
import ma.youcode.affiliatelink.affiliate.model.entity.Click;
import ma.youcode.affiliatelink.affiliate.model.entity.Participation;
import ma.youcode.affiliatelink.affiliate.ratelimit.PostbackRateLimitProperties;
import ma.youcode.affiliatelink.affiliate.ratelimit.PostbackRateLimiter;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.BudgetExhaustionPublisher;
import ma.youcode.affiliatelink.affiliate.service.impl.ClickServiceImpl;
import ma.youcode.affiliatelink.affiliate.service.impl.ParticipationServiceImpl;
import ma.youcode.affiliatelink.common.exception.RateLimitExceededException;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.offer.model.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.model.enums.PayoutModel;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The affiliate business settings are read from application.yaml at startup:
 * changing a value there changes the behaviour, no recompilation needed.
 * Each test starts a context with the real config files, then overrides one property
 * exactly as an edited application.yaml / environment variable would.
 */
class AffiliatePropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer()) // loads src/main/resources/application.yaml
            .withBean(io.micrometer.core.instrument.MeterRegistry.class,
                    io.micrometer.core.instrument.simple.SimpleMeterRegistry::new)
            .withUserConfiguration(AffiliatePropertiesConfig.class, PostbackRateLimiter.class);

    @Test
    void defaultValuesComeFromApplicationYaml() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(AttributionProperties.class).window()).isEqualTo(Duration.ofDays(30));
            assertThat(context.getBean(ClickProperties.class).billableInterval()).isEqualTo(Duration.ofHours(24));
            PostbackRateLimitProperties postback = context.getBean(PostbackRateLimitProperties.class);
            assertThat(postback.rateLimit()).isEqualTo(5);
            assertThat(postback.window()).isEqualTo(Duration.ofSeconds(60));
            AffiliateLinkProperties link = context.getBean(AffiliateLinkProperties.class);
            assertThat(link.codeLength()).isEqualTo(12);
            assertThat(link.baseUrl()).startsWith("http");
        });
    }

    @Test
    void affiliateLinkFollowsConfiguration() {
        assertThat(affiliateLinkWith("affiliate.link.base-url=https://go.affiliate.ma/r/", "affiliate.link.code-length=12"))
                .matches("https://go[.]affiliate[.]ma/r/[0-9a-f]{12}");
        assertThat(affiliateLinkWith("affiliate.link.base-url=https://trk.shop.ma", "affiliate.link.code-length=20"))
                .matches("https://trk[.]shop[.]ma/[0-9a-f]{20}");
    }

    @Test
    void affiliateCodeLongerThanColumnFailsAtStartup() {
        contextRunner
                .withPropertyValues("affiliate.link.code-length=33")
                .run(context -> assertThat(context).getFailure().hasRootCauseInstanceOf(BindValidationException.class));
    }

    @Test
    void changedValuesAreBoundAsDurations() {
        contextRunner
                .withPropertyValues(
                        "affiliate.attribution.window=7d",
                        "affiliate.click.billable-interval=30m",
                        "affiliate.postback.rate-limit=100",
                        "affiliate.postback.window=1h")
                .run(context -> {
                    assertThat(context.getBean(AttributionProperties.class).window()).isEqualTo(Duration.ofDays(7));
                    assertThat(context.getBean(ClickProperties.class).billableInterval()).isEqualTo(Duration.ofMinutes(30));
                    assertThat(context.getBean(PostbackRateLimitProperties.class).rateLimit()).isEqualTo(100);
                    assertThat(context.getBean(PostbackRateLimitProperties.class).window()).isEqualTo(Duration.ofHours(1));
                });
    }

    @Test
    void invalidAttributionWindowFailsAtStartup() {
        contextRunner
                .withPropertyValues("affiliate.attribution.window=-1d")
                .run(context -> assertThat(context).getFailure().hasRootCauseInstanceOf(BindValidationException.class));
    }

    @Test
    void zeroPostbackRateLimitFailsValidation() {
        contextRunner
                .withPropertyValues("affiliate.postback.rate-limit=0")
                .run(context -> assertThat(context).getFailure()
                        .hasRootCauseInstanceOf(BindValidationException.class)
                        .rootCause().hasMessageContaining("affiliate.postback.rateLimit"));
    }

    @Test
    void negativeBillableIntervalFailsValidation() {
        contextRunner
                .withPropertyValues("affiliate.click.billable-interval=-1h")
                .run(context -> assertThat(context).getFailure().hasRootCauseInstanceOf(BindValidationException.class));
    }

    @Test
    void postbackRateLimitFollowsConfiguration() {
        contextRunner
                .withPropertyValues("affiliate.postback.rate-limit=2")
                .run(context -> {
                    PostbackRateLimiter limiter = context.getBean(PostbackRateLimiter.class);
                    limiter.consume("salma");
                    limiter.consume("salma");
                    // default is 5, the third postback is only refused because the config says 2
                    assertThatThrownBy(() -> limiter.consume("salma"))
                            .isInstanceOf(RateLimitExceededException.class)
                            .hasMessageContaining("limit is 2");
                    limiter.consume("karim"); // independent bucket per advertiser
                });
    }

    @Test
    void billableClickIntervalFollowsConfiguration() {
        assertThat(billabilityCutoffWith("affiliate.click.billable-interval=24h"))
                .isCloseTo(LocalDateTime.now().minusHours(24), within5s());
        assertThat(billabilityCutoffWith("affiliate.click.billable-interval=2h"))
                .isCloseTo(LocalDateTime.now().minusHours(2), within5s());
    }

    /**
     * Registers a click with the given config and returns the date before which a previous click from the
     * same IP no longer prevents the new one from being billable.
     */
    @Test
    void cpcBillableClick_increasesCommissionCounter() {
        var registry = new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
        ParticipationRepository participations = mock(ParticipationRepository.class);
        ClickRepository clicks = mock(ClickRepository.class);
        OfferApi offerApi = mock(OfferApi.class);
        CommissionRepository commissions = mock(CommissionRepository.class);
        ClickServiceImpl clickService = new ClickServiceImpl(participations, clicks, offerApi, commissions,
                mock(BudgetExhaustionPublisher.class), new ClickProperties(Duration.ofHours(24)), registry);
        when(participations.findByAffiliateCode("code")).thenReturn(Optional.of(
                Participation.builder().id(10L).publisherId(7L).campaignId(3L).affiliateCode("code").build()));
        when(offerApi.isActiveCampaign(3L)).thenReturn(true);
        when(offerApi.findLandingUrl(3L)).thenReturn(Optional.of("https://shop.ma/product"));
        when(offerApi.findCampaign(3L)).thenReturn(Optional.of(new CampaignInfo(
                3L, 1L, CampaignStatus.ACTIVE, PayoutModel.CPC, new BigDecimal("0.50"))));
        when(offerApi.tryReserveBudget(3L, new BigDecimal("0.50"))).thenReturn(Optional.of(new BigDecimal("99")));
        when(clicks.save(any(Click.class))).thenAnswer(inv -> inv.getArgument(0));
        when(commissions.save(any(ma.youcode.affiliatelink.affiliate.model.entity.Commission.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        clickService.registerClick("code", new MockHttpServletRequest());

        org.junit.jupiter.api.Assertions.assertEquals(1.0,
                registry.get("affiliate.commissions").tag("modele", "CPC").counter().count());
    }

    private LocalDateTime billabilityCutoffWith(String property) {
        ArgumentCaptor<LocalDateTime> cutoff = ArgumentCaptor.forClass(LocalDateTime.class);
        contextRunner.withPropertyValues(property).run(context -> {
            ParticipationRepository participations = mock(ParticipationRepository.class);
            ClickRepository clicks = mock(ClickRepository.class);
            OfferApi offerApi = mock(OfferApi.class);
            var registry = new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
            ClickServiceImpl clickService = new ClickServiceImpl(participations, clicks, offerApi,
                    mock(CommissionRepository.class), mock(BudgetExhaustionPublisher.class),
                    context.getBean(ClickProperties.class), registry);

            when(participations.findByAffiliateCode("code")).thenReturn(Optional.of(
                    Participation.builder().id(10L).publisherId(7L).campaignId(3L).affiliateCode("code").build()));
            when(offerApi.isActiveCampaign(3L)).thenReturn(true);
            when(offerApi.findLandingUrl(3L)).thenReturn(Optional.of("https://shop.ma/product"));
            when(offerApi.findCampaign(3L)).thenReturn(Optional.of(new CampaignInfo(
                    3L, 1L, CampaignStatus.ACTIVE, PayoutModel.CPA_FIXED, new BigDecimal("15.00"))));
            when(clicks.save(any(Click.class))).thenAnswer(inv -> inv.getArgument(0));

            clickService.registerClick("code", new MockHttpServletRequest());

            verify(clicks).existsByParticipationIdAndIpHashAndClickedAtAfter(eq(10L), anyString(), cutoff.capture());
            System.out.println("ACTUATOR affiliate.clics facturable:true -> " + new org.springframework.boot.micrometer.metrics.actuate.endpoint.MetricsEndpoint(registry)
                    .metric("affiliate.clics", java.util.List.of("facturable:true")).getMeasurements());
            org.junit.jupiter.api.Assertions.assertEquals(1.0, registry.get("affiliate.clics").tag("facturable", "true").counter().count());
        });
        return cutoff.getValue();
    }

    /** A publisher joins a campaign with the given config: returns the affiliate link given back. */
    private String affiliateLinkWith(String... properties) {
        String[] link = new String[1];
        contextRunner.withPropertyValues(properties).run(context -> {
            ParticipationRepository participations = mock(ParticipationRepository.class);
            ParticipationMapper mapper = mock(ParticipationMapper.class);
            ProfileApi profileApi = mock(ProfileApi.class);
            OfferApi offerApi = mock(OfferApi.class);
            ParticipationServiceImpl participationService = new ParticipationServiceImpl(
                    participations, mapper, profileApi, offerApi, context.getBean(AffiliateLinkProperties.class));

            when(profileApi.findProfileByEmail("karim@blog.ma")).thenReturn(Optional.of(
                    Publisher.builder().id(7L).email("karim@blog.ma").status(ProfileStatus.ACTIVE).build()));
            when(offerApi.campaignExists(3L)).thenReturn(true);
            when(offerApi.isActiveCampaign(3L)).thenReturn(true);
            when(participations.save(any(Participation.class))).thenAnswer(inv -> inv.getArgument(0));
            when(mapper.toResponseDTO(any(Participation.class), anyString()))
                    .thenAnswer(inv -> ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResponseDTO.builder()
                            .affiliateLink(inv.getArgument(1)).build());

            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("karim@blog.ma", null, List.of()));
            try {
                link[0] = participationService.joinCampaign(3L).affiliateLink();
            } finally {
                SecurityContextHolder.clearContext();
            }
        });
        return link[0];
    }

    private static org.assertj.core.data.TemporalUnitOffset within5s() {
        return org.assertj.core.api.Assertions.within(5, java.time.temporal.ChronoUnit.SECONDS);
    }
}
