package ma.youcode.affiliatelink.affiliate.dto.response;

import lombok.Builder;
import ma.youcode.affiliatelink.affiliate.model.enums.ConversionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record ConversionResponseDTO(
        Long id,
        UUID clickId,
        Long campaignId,
        Long publisherId,
        String orderId,
        ConversionType type,
        BigDecimal amount,
        LocalDateTime createdAt,
        CommissionResponseDTO commission
) {}
