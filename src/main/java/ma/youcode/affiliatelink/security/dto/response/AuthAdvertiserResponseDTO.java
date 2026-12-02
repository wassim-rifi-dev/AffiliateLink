package ma.youcode.affiliatelink.security.dto.response;

import lombok.Builder;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;

@Builder
public record AuthAdvertiserResponseDTO(
        AdvertiserResponseDTO advertiser,
        String accessToken,
        String refreshToken
) {}
