package ma.youcode.affiliatelink.profile;

import lombok.AllArgsConstructor;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.service.AdvertiserService;
import ma.youcode.affiliatelink.profile.service.PublisherService;
import ma.youcode.affiliatelink.security.dto.response.RegisterAdvertiserRequestDTO;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@AllArgsConstructor
public class ProfileApi {
    private final AdvertiserService advertiserService;

    private final PublisherService publisherService;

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

    public PublisherResponseDTO registerPublisher(CreatePublisherRequestDTO dto, String encodedPassword) {
        return publisherService.registerPublisher(dto, encodedPassword);
    }

    public Optional<Profile> findProfileByEmail(String email) {
        return profileRepository.findByEmail(email);
    }

    public Profile getProfileReference(Long id) {
        return profileRepository.getReferenceById(id);
    }
}
