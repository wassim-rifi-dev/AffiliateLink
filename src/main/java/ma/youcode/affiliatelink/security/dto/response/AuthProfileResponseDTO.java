package ma.youcode.affiliatelink.security.dto.response;

import lombok.Builder;
import ma.youcode.affiliatelink.profile.dto.response.ProfileStatusResponseDTO;

@Builder
public record AuthProfileResponseDTO(
   ProfileStatusResponseDTO profile,
   String accessToken,
   String refreshToken
) {}
