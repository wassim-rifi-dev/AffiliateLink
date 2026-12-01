package ma.youcode.affiliatelink.profile;

import lombok.AllArgsConstructor;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.service.AdvertiserService;
import ma.youcode.affiliatelink.security.dto.response.RegisterAdvertiserRequestDTO;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class ProfileApi {
    private final AdvertiserService advertiserService;

    private final ProfileRepository profileRepository;

    public boolean advertiserExists(Long id) {
        return advertiserService.advertiserExists(id);
    }

    public boolean isActiveAdvertiser(Long id) {
        return advertiserService.isActiveAdvertiser(id);
    }

    public boolean existsByEmail(String email) {
        return profileRepository.existsByEmail(email);
    }

    public AdvertiserResponseDTO registerAdvertiser(RegisterAdvertiserRequestDTO dto, String encodedPassword) {
        return advertiserService.registerAdvertiser(dto, encodedPassword);
    }

    public Profile getProfileReference(Long id) {
        return profileRepository.getReferenceById(id);
    }
}
