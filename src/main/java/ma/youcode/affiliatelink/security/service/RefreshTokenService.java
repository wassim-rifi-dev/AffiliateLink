package ma.youcode.affiliatelink.security.service;

import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.security.dto.RotatedRefreshToken;

public interface RefreshTokenService {
    public String createRefreshToken(Profile profile);

    public RotatedRefreshToken verifyAndRotateRefreshToken(String rawToken);

    public void revokeRefreshToken(String rawToken);
}
