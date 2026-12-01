package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.security.dto.response.RegisterAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;

import java.util.List;

public interface AdvertiserService {

    AdvertiserResponseDTO createAdvertiser(RegisterAdvertiserRequestDTO dto);

    AdvertiserResponseDTO registerAdvertiser(RegisterAdvertiserRequestDTO dto, String encodedPassword);

    List<AdvertiserResponseDTO> getAllAdvertisers();

    AdvertiserResponseDTO getAdvertiserById(Long id);

    boolean advertiserExists(Long id);

    boolean isActiveAdvertiser(Long id);
}
