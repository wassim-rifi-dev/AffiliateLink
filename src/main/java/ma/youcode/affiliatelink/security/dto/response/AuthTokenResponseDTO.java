package ma.youcode.affiliatelink.security.dto.response;

public record AuthTokenResponseDTO(
    String accessToken,
    String refreshToken
) {}
