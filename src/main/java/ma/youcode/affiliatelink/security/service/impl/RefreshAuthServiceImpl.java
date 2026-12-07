package ma.youcode.affiliatelink.security.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.InvalidRefreshTokenException;
import ma.youcode.affiliatelink.security.dto.RotatedRefreshToken;
import ma.youcode.affiliatelink.security.dto.request.RefreshTokenRequestDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthTokenResponseDTO;
import ma.youcode.affiliatelink.security.service.JwtService;
import ma.youcode.affiliatelink.security.service.RefreshAuthService;
import ma.youcode.affiliatelink.security.service.RefreshTokenService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshAuthServiceImpl implements RefreshAuthService {
    private final RefreshTokenService refreshTokenService;

    private final JwtService jwtService;

    private final UserDetailsService userDetailsService;

    @Override
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public AuthTokenResponseDTO refresh(RefreshTokenRequestDTO requestDTO) {
        RotatedRefreshToken rotated = refreshTokenService.verifyAndRotateRefreshToken(requestDTO.refreshToken());

        UserDetails userDetails = userDetailsService.loadUserByUsername(rotated.email());

        if (!userDetails.isEnabled() || !userDetails.isAccountNonLocked()) {
            log.warn("Refresh rejected: account is not active");
            throw new InvalidRefreshTokenException("Account is not active.");
        }

        log.info("Tokens refreshed via refresh token rotation");

        return new AuthTokenResponseDTO(
                jwtService.generateAccessToken(userDetails),
                rotated.refreshToken()
        );
    }
}
