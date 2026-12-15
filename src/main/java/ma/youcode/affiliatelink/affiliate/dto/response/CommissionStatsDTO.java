package ma.youcode.affiliatelink.affiliate.dto.response;

import ma.youcode.affiliatelink.affiliate.model.enums.CommissionStatus;

import java.math.BigDecimal;

public record CommissionStatsDTO(
        CommissionStatus status,
        long count,
        BigDecimal amount
) {}
