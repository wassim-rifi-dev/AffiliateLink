package ma.youcode.affiliatelink.affiliate.dto.response;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

@Builder
public record PublisherDashboardResponseDTO(
        Long publisherId,
        long totalClicks,
        long billableClicks,
        long nonBillableClicks,
        long conversions,
        /** Sum of VALIDEE commissions. */
        BigDecimal validatedEarnings,
        /** Sum of EN_ATTENTE commissions. */
        BigDecimal pendingEarnings,
        List<CommissionStatsDTO> commissionsByStatus
) {}
