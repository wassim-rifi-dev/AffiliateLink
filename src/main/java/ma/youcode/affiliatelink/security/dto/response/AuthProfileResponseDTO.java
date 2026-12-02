package ma.youcode.affiliatelink.security.dto.response;

import ma.youcode.affiliatelink.profile.dto.response.ProfileStatusResponseDTO;

public record AuthProfileResponseDTO(
   ProfileStatusResponseDTO profile,
   String accessToken,
   String refreshToken
) {}
