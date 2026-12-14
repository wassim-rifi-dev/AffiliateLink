package ma.youcode.affiliatelink.affiliate.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import ma.youcode.affiliatelink.affiliate.model.enums.ConversionType;

import java.math.BigDecimal;
import java.util.UUID;

public record PostbackRequestDTO(
        @NotNull(message = "clickId is required")
        UUID clickId,

        @NotBlank(message = "orderId is required")
        @Size(max = 100, message = "orderId must not exceed 100 characters")
        String orderId,

        @NotNull(message = "type is required")
        ConversionType type,

        @PositiveOrZero(message = "amount must be positive")
        BigDecimal amount
) {}
