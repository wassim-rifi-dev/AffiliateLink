package ma.youcode.affiliatelink.security.service;

import ma.youcode.affiliatelink.security.dto.request.RefreshTokenRequestDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthTokenResponseDTO;

public interface RefreshAuthService {
    public AuthTokenResponseDTO refresh(RefreshTokenRequestDTO requestDTO);
}
