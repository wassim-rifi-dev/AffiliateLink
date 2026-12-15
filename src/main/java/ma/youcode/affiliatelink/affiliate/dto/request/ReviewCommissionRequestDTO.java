package ma.youcode.affiliatelink.affiliate.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.youcode.affiliatelink.affiliate.model.enums.CommissionDecision;

public record ReviewCommissionRequestDTO(
        @NotNull(message = "Decision is required (VALIDER or REFUSER)")
        CommissionDecision decision,

        @Size(max = 500, message = "Reason must not exceed 500 characters")
        String reason
) {
    /** A reason is mandatory when the commission is refused. */
    @AssertTrue(message = "A reason is required to refuse a commission")
    public boolean isReasonPresentWhenRefused() {
        return decision != CommissionDecision.REFUSER || (reason != null && !reason.isBlank());
    }
}
