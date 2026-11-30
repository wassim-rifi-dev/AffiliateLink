package ma.youcode.affiliatelink.profile.dto.response;

import lombok.Builder;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.model.enums.Role;

import java.time.LocalDateTime;

@Builder
public record AdvertiserResponseDTO(
        Long id,
        String email,
        Role role,
        ProfileStatus status,
        LocalDateTime createdAt,
        String companyName,
        String sector,
        String website
) implements ProfileResponseDTO {}
