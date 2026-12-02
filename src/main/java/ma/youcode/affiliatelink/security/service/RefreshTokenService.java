package ma.youcode.affiliatelink.security.service;

import ma.youcode.affiliatelink.profile.model.entity.Profile;

public interface RefreshTokenService {
    public String createRefreshToken(Profile profile);

    public String verifyAndRotateRefreshToken(String rawToken);
}
