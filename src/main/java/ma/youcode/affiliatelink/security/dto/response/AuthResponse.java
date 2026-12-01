package ma.youcode.affiliatelink.security.dto.response;

public record AuthResponse(
    String accessToken,
    String refreshToken
) {}
