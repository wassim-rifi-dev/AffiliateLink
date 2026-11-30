package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.dto.request.ProfileRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.ProfileResponseDTO;

public interface AuthService {
    ProfileResponseDTO register(ProfileRequestDTO requestDTO);
}
