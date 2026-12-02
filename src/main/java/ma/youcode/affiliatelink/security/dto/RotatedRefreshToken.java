package ma.youcode.affiliatelink.security.dto;

public record RotatedRefreshToken(
    String email,
    String refreshToken
) {}
