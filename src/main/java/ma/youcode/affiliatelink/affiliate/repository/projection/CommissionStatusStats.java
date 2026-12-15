package ma.youcode.affiliatelink.affiliate.repository.projection;

import ma.youcode.affiliatelink.affiliate.model.enums.CommissionStatus;

import java.math.BigDecimal;

/** Commissions aggregated per status (GROUP BY status). */
public record CommissionStatusStats(CommissionStatus status, Long count, BigDecimal amount) {}
