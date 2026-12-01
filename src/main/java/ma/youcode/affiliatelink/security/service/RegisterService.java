package ma.youcode.affiliatelink.security.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.exception.InvalidRoleException;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.security.dto.response.AuthAdvertiserResponseDTO;
import ma.youcode.affiliatelink.security.dto.response.RegisterAdvertiserRequestDTO;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegisterService {
    private final ProfileApi profileApi;

    private final PasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;

    @Transactional
    public AuthAdvertiserResponseDTO registerAdvertiser(RegisterAdvertiserRequestDTO requestDTO) {
        if (requestDTO.role() != Role.ADVERTISER) {
            throw new InvalidRoleException("Role invalid.");
        }

        if (profileApi.existsByEmail(requestDTO.email())) {
            throw new EmailAlreadyExistsException("Email already exist.");
        }

        String encodedPassword = passwordEncoder.encode(requestDTO.password());

        AdvertiserResponseDTO advertiser = profileApi.registerAdvertiser(requestDTO, encodedPassword);

        UserDetails userDetails = User
                .withUsername(advertiser.email())
                .password(encodedPassword)
                .roles(Role.ADVERTISER.name())
                .build();

        String accessToken = jwtService.generateAccessToken(userDetails);
        String refreshToken = refreshTokenService.createRefreshToken(
                profileApi.getProfileReference(advertiser.id())
        );

        log.info("Advertiser registered: profileId={}", advertiser.id());

        return AuthAdvertiserResponseDTO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .advertiser(advertiser)
                .build();
    }
}
