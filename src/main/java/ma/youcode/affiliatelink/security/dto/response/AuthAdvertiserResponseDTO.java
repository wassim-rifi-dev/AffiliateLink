package ma.youcode.affiliatelink.security.dto.response;

import lombok.Builder;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;

@Builder
public record AuthAdvertiserResponseDTO(
        String accessToken,
        String refreshToken,
        AdvertiserResponseDTO advertiser
) {}
