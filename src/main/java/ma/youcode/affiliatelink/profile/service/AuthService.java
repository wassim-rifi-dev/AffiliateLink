package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.dto.request.CreateAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;

public interface AuthService {
        AdvertiserResponseDTO registerAdvertiser(CreateAdvertiserRequestDTO requestDTO);

        PublisherResponseDTO registerPublisher(CreatePublisherRequestDTO requestDTO);
}
