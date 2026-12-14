package ma.youcode.affiliatelink.affiliate.dto.response;

import lombok.Builder;
import ma.youcode.affiliatelink.affiliate.model.enums.CommissionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Builder
public record CommissionResponseDTO(
        Long id,
        Long conversionId,
        Long campaignId,
        Long publisherId,
        BigDecimal amount,
        CommissionStatus status,
        String rejectionReason,
        LocalDateTime createdAt,
        LocalDateTime decidedAt
) {}
