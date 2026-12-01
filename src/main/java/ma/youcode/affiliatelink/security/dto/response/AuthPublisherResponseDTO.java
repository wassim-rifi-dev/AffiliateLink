package ma.youcode.affiliatelink.security.dto.response;

import lombok.Builder;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;

@Builder
public record AuthPublisherResponseDTO(
        String accessToken,
        String refreshToken,
        PublisherResponseDTO publisher
) {}
