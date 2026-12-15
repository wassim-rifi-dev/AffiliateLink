package ma.youcode.affiliatelink.affiliate.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.response.CampaignDashboardResponseDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.CommissionStatsDTO;
import ma.youcode.affiliatelink.affiliate.dto.response.PublisherDashboardResponseDTO;
import ma.youcode.affiliatelink.affiliate.model.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.affiliate.repository.projection.CampaignClickStats;
import ma.youcode.affiliatelink.affiliate.repository.projection.CampaignCommissionStats;
import ma.youcode.affiliatelink.affiliate.repository.projection.CampaignCount;
import ma.youcode.affiliatelink.affiliate.repository.projection.ClickStats;
import ma.youcode.affiliatelink.affiliate.repository.projection.CommissionStatusStats;
import ma.youcode.affiliatelink.affiliate.service.DashboardService;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.offer.CampaignBudgetInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Every figure comes from an SQL aggregation (COUNT, SUM, GROUP BY): no entity is loaded to be counted in Java.
 * Java only assembles the few aggregated rows into the response.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final ClickRepository clickRepository;

    private final ConversionRepository conversionRepository;

    private final CommissionRepository commissionRepository;

    private final OfferApi offerApi;

    private final ProfileApi profileApi;

    @Transactional(readOnly = true)
    @Override
    public PublisherDashboardResponseDTO getPublisherDashboard() {
        Long publisherId = currentProfile(Publisher.class).getId();

        ClickStats clicks = clickRepository.aggregateByPublisherId(publisherId);
        long conversions = conversionRepository.countByPublisherId(publisherId);
        List<CommissionStatsDTO> commissions =
                byStatus(commissionRepository.aggregateByPublisherIdGroupByStatus(publisherId));

        log.debug("Publisher dashboard: publisherId={}, clicks={}, conversions={}",
                publisherId, clicks.total(), conversions);

        return PublisherDashboardResponseDTO.builder()
                .publisherId(publisherId)
                .totalClicks(clicks.total())
                .billableClicks(clicks.billable())
                .nonBillableClicks(clicks.total() - clicks.billable())
                .conversions(conversions)
                .validatedEarnings(amountOf(commissions, CommissionStatus.VALIDEE))
                .pendingEarnings(amountOf(commissions, CommissionStatus.EN_ATTENTE))
                .commissionsByStatus(commissions)
                .build();
    }

    @Transactional(readOnly = true)
    @Override
    public Page<CampaignDashboardResponseDTO> getAdvertiserDashboard(Pageable pageable) {
        Long advertiserId = currentProfile(Advertiser.class).getId();

        // 1 paginated query: only this advertiser's campaigns (ownership), with their budget
        Page<CampaignBudgetInfo> campaigns = offerApi.findCampaignBudgets(advertiserId, pageable);
        if (campaigns.isEmpty()) {
            return Page.empty(pageable);
        }

        List<Long> ids = campaigns.map(CampaignBudgetInfo::campaignId).getContent();

        // 3 GROUP BY queries restricted to the campaigns of the current page
        Map<Long, CampaignClickStats> clicks = clickRepository.aggregateByCampaignIds(ids).stream()
                .collect(Collectors.toMap(CampaignClickStats::campaignId, Function.identity()));
        Map<Long, Long> conversions = conversionRepository.countByCampaignIds(ids).stream()
                .collect(Collectors.toMap(CampaignCount::campaignId, CampaignCount::count));
        Map<Long, List<CommissionStatusStats>> commissions =
                commissionRepository.aggregateByCampaignIdsGroupByStatus(ids).stream()
                        .collect(Collectors.groupingBy(
                                CampaignCommissionStats::campaignId,
                                Collectors.mapping(
                                        row -> new CommissionStatusStats(row.status(), row.count(), row.amount()),
                                        Collectors.toList())));

        log.debug("Advertiser dashboard: advertiserId={}, page={}, campaigns={}",
                advertiserId, pageable.getPageNumber(), ids.size());

        return campaigns.map(campaign -> {
            Long id = campaign.campaignId();
            CampaignClickStats click = clicks.getOrDefault(id, new CampaignClickStats(id, 0L, 0L));
            List<CommissionStatsDTO> byStatus = byStatus(commissions.getOrDefault(id, List.of()));

            return CampaignDashboardResponseDTO.builder()
                    .campaignId(id)
                    .campaignName(campaign.campaignName())
                    .status(campaign.status())
                    .totalClicks(click.total())
                    .billableClicks(click.billable())
                    .nonBillableClicks(click.total() - click.billable())
                    .conversions(conversions.getOrDefault(id, 0L))
                    .totalCommissions(byStatus.stream().mapToLong(CommissionStatsDTO::count).sum())
                    .commissionsByStatus(byStatus)
                    .budget(campaign.budget())
                    .consumedBudget(campaign.consumedBudget())
                    .remainingBudget(campaign.remainingBudget())
                    .build();
        });
    }

    /** Always returns the 3 statuses (0 when the database returned no row for one). */
    private List<CommissionStatsDTO> byStatus(List<CommissionStatusStats> rows) {
        Map<CommissionStatus, CommissionStatusStats> byStatus = rows.stream()
                .collect(Collectors.toMap(CommissionStatusStats::status, Function.identity()));

        return Arrays.stream(CommissionStatus.values())
                .map(status -> {
                    CommissionStatusStats row = byStatus.get(status);
                    return row == null
                            ? new CommissionStatsDTO(status, 0, BigDecimal.ZERO)
                            : new CommissionStatsDTO(status, row.count(), row.amount());
                })
                .toList();
    }

    private BigDecimal amountOf(List<CommissionStatsDTO> stats, CommissionStatus status) {
        return stats.stream()
                .filter(stat -> stat.status() == status)
                .map(CommissionStatsDTO::amount)
                .findFirst()
                .orElse(BigDecimal.ZERO);
    }

    private Profile currentProfile(Class<? extends Profile> expectedType) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Profile is not authenticated");
        }

        Profile profile = profileApi.findProfileByEmail(authentication.getName())
                .orElseThrow(() -> new ProfileNotExistException("Profile not found."));

        if (!expectedType.isInstance(profile)) {
            throw new AccessDeniedException("This dashboard is not available for this profile");
        }

        return profile;
    }
}
