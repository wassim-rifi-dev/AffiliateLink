package ma.youcode.affiliatelink.security.service;

import ma.youcode.affiliatelink.profile.model.entity.Profile;

public interface RefreshTokenService {

    String createRefreshToken(Profile profile);
}
