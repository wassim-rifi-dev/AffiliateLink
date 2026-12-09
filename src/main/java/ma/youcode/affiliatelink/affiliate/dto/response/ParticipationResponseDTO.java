package ma.youcode.affiliatelink.affiliate.dto.response;

import lombok.Builder;
import ma.youcode.affiliatelink.affiliate.model.enums.ParticipationStatus;

import java.time.LocalDateTime;

@Builder
public record ParticipationResponseDTO(
        Long id,
        Long publisherId,
        Long campaignId,
        String affiliateCode,
        String affiliateLink,
        ParticipationStatus status,
        LocalDateTime joinedAt
) {}
