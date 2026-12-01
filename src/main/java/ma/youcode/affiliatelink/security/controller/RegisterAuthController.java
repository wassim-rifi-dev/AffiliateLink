package ma.youcode.affiliatelink.security.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.profile.dto.request.CreateAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/profiles/auth")
@RequiredArgsConstructor
public class RegisterAuthController {

    private final AuthService authService;

    @PostMapping("/advertisers")
    public ResponseEntity<AdvertiserResponseDTO> registerAdvertiser(
        @Valid @RequestBody CreateAdvertiserRequestDTO requestDTO
    ) {

        AdvertiserResponseDTO responseDTO = authService.registerAdvertiser(requestDTO);

        URI uri = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/advertisers/{id}")
                .buildAndExpand(responseDTO.id())
                .toUri();

        return ResponseEntity.created(uri).body(responseDTO);
    }

    @PostMapping("/publishers")
    public ResponseEntity<PublisherResponseDTO> registerPublisher(
        @Valid @RequestBody CreatePublisherRequestDTO requestDTO
    ) {

        PublisherResponseDTO responseDTO = authService.registerPublisher(requestDTO);

        URI uri = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/publishers/{id}")
                .buildAndExpand(responseDTO.id())
                .toUri();

        return ResponseEntity.created(uri).body(responseDTO);
    }
}
