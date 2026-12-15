package ma.youcode.affiliatelink.affiliate.dto.response;

import lombok.Builder;
import ma.youcode.affiliatelink.offer.model.enums.CampaignStatus;

import java.math.BigDecimal;
import java.util.List;

@Builder
public record CampaignDashboardResponseDTO(
        Long campaignId,
        String campaignName,
        CampaignStatus status,
        long totalClicks,
        long billableClicks,
        long nonBillableClicks,
        long conversions,
        long totalCommissions,
        List<CommissionStatsDTO> commissionsByStatus,
        BigDecimal budget,
        BigDecimal consumedBudget,
        BigDecimal remainingBudget
) {}
