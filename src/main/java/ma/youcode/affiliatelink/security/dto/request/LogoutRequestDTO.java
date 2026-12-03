package ma.youcode.affiliatelink.security.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LogoutRequestDTO(
    @NotBlank(message = "Refresh token is required")
    String refreshToken
) {}
