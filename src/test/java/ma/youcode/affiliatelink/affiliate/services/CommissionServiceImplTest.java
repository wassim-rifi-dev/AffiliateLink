package ma.youcode.affiliatelink.affiliate.services;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ma.youcode.affiliatelink.affiliate.mapper.CommissionMapper;
import ma.youcode.affiliatelink.affiliate.model.entity.Commission;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.service.impl.CommissionServiceImpl;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CommissionServiceImplTest {

    private final CommissionRepository commissions = mock(CommissionRepository.class);
    private final ProfileApi profileApi = mock(ProfileApi.class);
    private final OfferApi offerApi = mock(OfferApi.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final CommissionServiceImpl service = new CommissionServiceImpl(
            commissions, mock(CommissionMapper.class), profileApi, offerApi, registry);

    @BeforeEach
    void authenticate() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("adv@test.com", null, List.of()));
        when(profileApi.findProfileByEmail("adv@test.com"))
                .thenReturn(Optional.of(Advertiser.builder().id(1L).email("adv@test.com").build()));
        when(offerApi.releaseBudget(anyLong(), any(BigDecimal.class))).thenReturn(BigDecimal.TEN);
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private void pendingCommission(long id) {
        when(commissions.findByIdForUpdate(id)).thenReturn(Optional.of(Commission.builder()
                .id(id).campaignId(3L).publisherId(7L).advertiserId(1L).amount(BigDecimal.ONE).build()));
    }

    @Test
    void decisionCounter_increasesForValidatedAndRefusedCommissions() {
        pendingCommission(1L);
        service.approve(1L);
        assertEquals(1.0, registry.get("affiliate.commissions.decisions").tag("decision", "validee").counter().count());

        pendingCommission(2L);
        service.reject(2L, "fraud");
        assertEquals(1.0, registry.get("affiliate.commissions.decisions").tag("decision", "refusee").counter().count());
    }
}
