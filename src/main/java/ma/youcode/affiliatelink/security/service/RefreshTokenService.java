package ma.youcode.affiliatelink.security.service;

import lombok.AllArgsConstructor;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.security.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class RefreshTokenService {
    private final RefreshTokenRepository refreshTokenRepository;

    private final ProfileApi profileApi;
}
