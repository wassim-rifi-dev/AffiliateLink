package ma.youcode.affiliatelink.security.service;

import ma.youcode.affiliatelink.security.dto.request.LoginRequestDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthProfileResponseDTO;

public interface LoginService {
    public AuthProfileResponseDTO login(LoginRequestDTO requestDTO);
}
