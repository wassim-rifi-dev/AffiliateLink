package ma.youcode.affiliatelink.affiliate.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectCommissionRequestDTO(
        @NotBlank(message = "A reason is required to refuse a commission")
        @Size(max = 500, message = "Reason must not exceed 500 characters")
        String reason
) {}
