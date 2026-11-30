package ma.youcode.affiliatelink.profile.service.impl;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.profile.dto.request.ProfileRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.ProfileResponseDTO;
import ma.youcode.affiliatelink.profile.service.AuthService;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@AllArgsConstructor
public class AuthServiceImpl implements AuthService {
    @Override
    public ProfileResponseDTO register(ProfileRequestDTO requestDTO) {
        return null;
    }
}
