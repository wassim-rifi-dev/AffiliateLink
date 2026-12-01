package ma.youcode.affiliatelink.profile.service.impl;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.profile.dto.request.CreateAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.exception.InvalidRoleException;
import ma.youcode.affiliatelink.profile.mapper.AdvertiserMapper;
import ma.youcode.affiliatelink.profile.mapper.PublisherMapper;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
import ma.youcode.affiliatelink.profile.service.AuthService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@AllArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final AdvertiserRepository advertiserRepository;

    private final PublisherRepository publisherRepository;

    private final AdvertiserMapper advertiserMapper;

    private final PublisherMapper publisherMapper;

    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public AdvertiserResponseDTO registerAdvertiser(CreateAdvertiserRequestDTO requestDTO) {
//        if (requestDTO.isRoleAllowedForRegistration() || requestDTO.role() != Role.ADVERTISER) {
//            throw new InvalidRoleException("Role invalid.");
//        }

        if (advertiserRepository.existsByEmail(requestDTO.email())) {
            throw new EmailAlreadyExistsException("Email already exist.");
        }

        Advertiser advertiser = advertiserMapper.toEntity(requestDTO);
        advertiser.setPassword(passwordEncoder.encode(requestDTO.password()));

        Advertiser createdAdvertiser = advertiserRepository.save(advertiser);

        log.info("Advertiser profile created: profileId={}, status={}", createdAdvertiser.getId(), createdAdvertiser.getStatus());

        return advertiserMapper.toResponseDTO(createdAdvertiser);
    }

    @Override
    @Transactional
    public PublisherResponseDTO registerPublisher(CreatePublisherRequestDTO requestDTO) {
//        if (requestDTO.isRoleAllowedForRegistration() || requestDTO.role() != Role.ADVERTISER) {
//            throw new InvalidRoleException("Role invalid.");
//        }

        if (publisherRepository.existsByEmail(requestDTO.email())) {
            throw new EmailAlreadyExistsException("Email already existe.");
        }

        Publisher publisher = publisherMapper.toEntity(requestDTO);
        publisher.setPassword(requestDTO.password());

        Publisher createdPublisher = publisherRepository.save(publisher);

        log.info("Publisher profile created: profileId={}, status={}",
                createdPublisher.getId(), createdPublisher.getStatus());

        return publisherMapper.toResponseDTO(createdPublisher);
    }
}
