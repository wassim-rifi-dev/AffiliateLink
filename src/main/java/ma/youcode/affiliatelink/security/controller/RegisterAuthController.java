package ma.youcode.affiliatelink.security.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.security.dto.response.RegisterAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthAdvertiserResponseDTO;
import ma.youcode.affiliatelink.security.service.RegisterService;
import ma.youcode.affiliatelink.security.dto.response.AuthPublisherResponseDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/auth/profiles")
@RequiredArgsConstructor
public class RegisterAuthController {

    private final RegisterService registerService;

    @PostMapping("/advertisers")
    public ResponseEntity<AuthAdvertiserResponseDTO> registerAdvertiser(
        @Valid @RequestBody RegisterAdvertiserRequestDTO requestDTO
    ) {

        AuthAdvertiserResponseDTO responseDTO = registerService.registerAdvertiser(requestDTO);

        URI uri = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/advertisers/{id}")
                .buildAndExpand(responseDTO.advertiser().id())
                .toUri();

        return ResponseEntity.created(uri).body(responseDTO);
    }

    @PostMapping("/publishers")
    public ResponseEntity<AuthPublisherResponseDTO> registerPublisher(
        @Valid @RequestBody CreatePublisherRequestDTO requestDTO
    ) {

        AuthPublisherResponseDTO responseDTO = registerService.registerPublisher(requestDTO);

        URI uri = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/publishers/{id}")
                .buildAndExpand(responseDTO.publisher().id())
                .toUri();

        return ResponseEntity.created(uri).body(responseDTO);
    }
}
