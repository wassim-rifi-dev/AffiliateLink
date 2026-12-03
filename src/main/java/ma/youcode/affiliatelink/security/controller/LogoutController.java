package ma.youcode.affiliatelink.security.controller;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import ma.youcode.affiliatelink.security.dto.request.LogoutRequestDTO;
import ma.youcode.affiliatelink.security.service.RefreshTokenService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@AllArgsConstructor
public class LogoutController {
    private final RefreshTokenService refreshTokenService;

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
        @Valid @RequestBody LogoutRequestDTO requestDTO
    ) {
        refreshTokenService.revokeRefreshToken(requestDTO.refreshToken());
        return ResponseEntity.noContent().build();
    }
}
