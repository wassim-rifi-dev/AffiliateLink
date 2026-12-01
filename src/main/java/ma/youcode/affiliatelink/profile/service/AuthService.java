package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;

public interface AuthService {
        PublisherResponseDTO registerPublisher(CreatePublisherRequestDTO requestDTO);
}
