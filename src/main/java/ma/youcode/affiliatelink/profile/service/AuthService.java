package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.dto.request.CreateAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;

public interface AuthService {
        AdvertiserResponseDTO registerAdvertiser(CreateAdvertiserRequestDTO requestDTO);
}
