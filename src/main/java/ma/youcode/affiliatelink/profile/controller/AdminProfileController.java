package ma.youcode.affiliatelink.profile.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.profile.dto.request.UpdateProfileStatusRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.dto.response.ProfileStatusResponseDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.service.AdvertiserService;
import ma.youcode.affiliatelink.profile.service.ProfileService;
import ma.youcode.affiliatelink.profile.service.PublisherService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/admin/profiles")
@RequiredArgsConstructor
public class AdminProfileController {

    private final ProfileService profileService;

    private final AdvertiserService advertiserService;

    private final PublisherService publisherService;

    @PatchMapping("/{id}/status")
    public ResponseEntity<ProfileStatusResponseDTO> updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateProfileStatusRequestDTO dto) {
        log.debug("PATCH /api/admin/profiles/{}/status: targetStatus={}", id, dto.status());

        ProfileStatusResponseDTO response = profileService.updateStatus(id, dto);
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/advertisers")
    public ResponseEntity<List<AdvertiserResponseDTO>> getAllAdvertisers() {
        log.debug("GET /api/admin/advertisers");

        List<AdvertiserResponseDTO> advertisers = advertiserService.getAllAdvertisers();

        return ResponseEntity.ok(advertisers);
    }

    @GetMapping("/advertisers/{id}")
    public ResponseEntity<AdvertiserResponseDTO> getAdvertiserById(@PathVariable Long id) {
        log.debug("GET /api/admin/profiles/advertisers/{}", id);

        return ResponseEntity.ok(advertiserService.getAdvertiserById(id));
    }

    @GetMapping("/publishers/{id}")
    public ResponseEntity<PublisherResponseDTO> getPublisherById(@PathVariable Long id) {
        log.debug("GET /api/admin/profiles/publishers/{}", id);

        return ResponseEntity.ok(publisherService.getPublisherById(id));
    }

    @GetMapping("/publishers")
    public ResponseEntity<List<PublisherResponseDTO>> getAllPublisher() {
        log.debug("GET /api/admin/publishers");

        List<PublisherResponseDTO> allPublishers = publisherService.getAllPublisher();

        return ResponseEntity.ok(allPublishers);
    }
}
