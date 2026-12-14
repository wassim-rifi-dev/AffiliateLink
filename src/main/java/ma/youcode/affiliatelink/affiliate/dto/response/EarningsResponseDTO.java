package ma.youcode.affiliatelink.affiliate.dto.response;

import java.math.BigDecimal;

/**
 * Publisher earnings: only VALIDEE commissions are earned, EN_ATTENTE ones are shown apart.
 */
public record EarningsResponseDTO(
        Long publisherId,
        BigDecimal validated,
        BigDecimal pending
) {}
