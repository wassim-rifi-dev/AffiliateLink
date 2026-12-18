package ma.youcode.affiliatelink.security.service.impl;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.InvalidCredentialsException;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.dto.response.ProfileStatusResponseDTO;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import ma.youcode.affiliatelink.security.dto.request.LoginRequestDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthProfileResponseDTO;
import ma.youcode.affiliatelink.security.service.JwtService;
import ma.youcode.affiliatelink.security.service.LoginService;
import ma.youcode.affiliatelink.security.service.RefreshTokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@AllArgsConstructor
public class LoginServiceImpl implements LoginService {
    private final AuthenticationManager authenticationManager;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;

    private final ProfileApi profileApi;

    @Override
    @Transactional
    public AuthProfileResponseDTO login(LoginRequestDTO requestDTO) {
        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            requestDTO.email(),
                            requestDTO.password()
                    )
            );
        } catch (AuthenticationException e) {
            // no email in the logs (personal data): only the kind of failure
            log.warn("Login rejected: reason={}", e.getClass().getSimpleName());
            throw new InvalidCredentialsException("Invalid email or password.");
        }

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        Profile profile = profileApi.findProfileByEmail(userDetails.getUsername())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password."));

        log.info("Profile logged in: profileId={}", profile.getId());

        return AuthProfileResponseDTO.builder()
                .accessToken(jwtService.generateAccessToken(userDetails))
                .refreshToken(generateRefreshToken(profile.getId()))
                .profile(toProfileStatus(profile))
                .build();
    }

    private String generateRefreshToken(Long profileId) {
        return refreshTokenService.createRefreshToken(profileApi.getProfileReference(profileId));
    }

    private ProfileStatusResponseDTO toProfileStatus(Profile profile) {
        return ProfileStatusResponseDTO.builder()
                .id(profile.getId())
                .email(profile.getEmail())
                .status(profile.getStatus())
                .createdAt(profile.getCreatedAt())
                .build();
    }
}
