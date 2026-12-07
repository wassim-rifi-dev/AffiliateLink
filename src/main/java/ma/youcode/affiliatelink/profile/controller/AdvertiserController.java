package ma.youcode.affiliatelink.profile.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.security.dto.response.RegisterAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.service.AdvertiserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/advertisers")
@RequiredArgsConstructor
public class AdvertiserController {
    private final AdvertiserService advertiserService;

    @GetMapping
    public ResponseEntity<List<AdvertiserResponseDTO>> getAllAdvertisers() {
        log.debug("GET /api/advertisers");

        List<AdvertiserResponseDTO> advertisers = advertiserService.getAllAdvertisers();

        return ResponseEntity.ok(advertisers);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdvertiserResponseDTO> getAdvertiserById(@PathVariable Long id) {
        log.debug("GET /api/advertisers/{}", id);

        AdvertiserResponseDTO response = advertiserService.getAdvertiserById(id);

        return ResponseEntity.ok(response);
    }
}
