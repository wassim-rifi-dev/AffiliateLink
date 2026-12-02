package ma.youcode.affiliatelink.security.service;

import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthAdvertiserResponseDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthPublisherResponseDTO;
import ma.youcode.affiliatelink.security.dto.response.RegisterAdvertiserRequestDTO;

public interface RegisterService {

    AuthAdvertiserResponseDTO registerAdvertiser(RegisterAdvertiserRequestDTO requestDTO);

    AuthPublisherResponseDTO registerPublisher(CreatePublisherRequestDTO requestDTO);
}
