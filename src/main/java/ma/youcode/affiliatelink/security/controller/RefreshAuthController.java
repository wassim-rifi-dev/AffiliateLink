package ma.youcode.affiliatelink.security.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.security.dto.request.RefreshTokenRequestDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthTokenResponseDTO;
import ma.youcode.affiliatelink.security.service.RefreshAuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class RefreshAuthController {

    private final RefreshAuthService refreshAuthService;

    @PostMapping("/refresh")
    public ResponseEntity<AuthTokenResponseDTO> refresh(
        @Valid @RequestBody RefreshTokenRequestDTO requestDTO
    ) {
        return ResponseEntity.ok(refreshAuthService.refresh(requestDTO));
    }
}
