package ma.youcode.affiliatelink.security.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.exception.InvalidRoleException;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.security.dto.response.AuthAdvertiserResponseDTO;
import ma.youcode.affiliatelink.security.dto.response.AuthPublisherResponseDTO;
import ma.youcode.affiliatelink.security.dto.response.RegisterAdvertiserRequestDTO;
import ma.youcode.affiliatelink.security.service.JwtService;
import ma.youcode.affiliatelink.security.service.RefreshTokenService;
import ma.youcode.affiliatelink.security.service.RegisterService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegisterServiceImpl implements RegisterService {
    private final ProfileApi profileApi;

    private final PasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;

    @Override
    @Transactional
    public AuthAdvertiserResponseDTO registerAdvertiser(RegisterAdvertiserRequestDTO requestDTO) {
        checkRegistration(requestDTO.role(), Role.ADVERTISER, requestDTO.email());

        String encodedPassword = passwordEncoder.encode(requestDTO.password());

        AdvertiserResponseDTO advertiser = profileApi.registerAdvertiser(requestDTO, encodedPassword);

        log.info("Advertiser registered: profileId={}", advertiser.id());

        return AuthAdvertiserResponseDTO.builder()
                .accessToken(generateAccessToken(advertiser.email(), encodedPassword, Role.ADVERTISER))
                .refreshToken(generateRefreshToken(advertiser.id()))
                .advertiser(advertiser)
                .build();
    }

    @Override
    @Transactional
    public AuthPublisherResponseDTO registerPublisher(CreatePublisherRequestDTO requestDTO) {
        checkRegistration(requestDTO.role(), Role.PUBLISHER, requestDTO.email());

        String encodedPassword = passwordEncoder.encode(requestDTO.password());

        PublisherResponseDTO publisher = profileApi.registerPublisher(requestDTO, encodedPassword);

        log.info("Publisher registered: profileId={}", publisher.id());

        return AuthPublisherResponseDTO.builder()
                .accessToken(generateAccessToken(publisher.email(), encodedPassword, Role.PUBLISHER))
                .refreshToken(generateRefreshToken(publisher.id()))
                .publisher(publisher)
                .build();
    }

    private void checkRegistration(Role requested, Role expected, String email) {
        if (requested != expected) {
            throw new InvalidRoleException("Role invalid.");
        }

        if (profileApi.existsByEmail(email)) {
            throw new EmailAlreadyExistsException("Email already exist.");
        }
    }

    private String generateAccessToken(String email, String encodedPassword, Role role) {
        UserDetails userDetails = User
                .withUsername(email)
                .password(encodedPassword)
                .roles(role.name())
                .build();

        return jwtService.generateAccessToken(userDetails);
    }

    private String generateRefreshToken(Long profileId) {
        return refreshTokenService.createRefreshToken(profileApi.getProfileReference(profileId));
    }
}
