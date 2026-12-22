package ma.youcode.affiliatelink.profile.service.impl;

import ma.youcode.affiliatelink.profile.service.AdvertiserService;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.CompanyNameAlreadyExistsException;
import ma.youcode.affiliatelink.common.exception.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.profile.dto.request.RegisterAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.mapper.AdvertiserMapper;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.enums.ProfileStatus;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@AllArgsConstructor
public class AdvertiserServiceImpl implements AdvertiserService {
    private final AdvertiserRepository advertiserRepository;
    private final AdvertiserMapper advertiserMapper;

    @Transactional
    @Override
    public AdvertiserResponseDTO registerAdvertiser(RegisterAdvertiserRequestDTO dto, String encodedPassword) {
        if (advertiserRepository.existsByCompanyName(dto.companyName())) {
            throw new CompanyNameAlreadyExistsException("Company name already exist.");
        }

        Advertiser advertiser = advertiserMapper.toEntity(dto);
        advertiser.setRole(Role.ADVERTISER);
        advertiser.setPassword(encodedPassword);

        Advertiser createdAdvertiser = advertiserRepository.save(advertiser);

        log.info("Advertiser profile registered: profileId={}, status={}",
                createdAdvertiser.getId(), createdAdvertiser.getStatus());

        return advertiserMapper.toResponseDTO(createdAdvertiser);
    }

    @Override
    public List<AdvertiserResponseDTO> getAllAdvertisers() {
        List<Advertiser> advertisers = advertiserRepository.findAll();

        return advertisers.stream()
                .map(advertiserMapper::toResponseDTO)
                .toList();
    }

    @Override
    public AdvertiserResponseDTO getAdvertiserById(Long id) {
        Advertiser advertiser = advertiserRepository.findById(id)
                .orElseThrow(() -> new ProfileNotExistException("Advertiser not found with id: " + id));

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Profile is not authenticated");
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        if (!isAdmin && !advertiser.getEmail().equalsIgnoreCase(authentication.getName())) {
            log.warn("Advertiser profile access denied: requestedId={}", id);
            // same answer as a missing profile, so ids cannot be probed
            throw new ProfileNotExistException("Advertiser not found with id: " + id);
        }

        return advertiserMapper.toResponseDTO(advertiser);
    }

    @Override
    public boolean advertiserExists(Long id) {
        return advertiserRepository.existsById(id);
    }

    @Override
    public boolean isActiveAdvertiser(Long id) {
        Optional<Advertiser> advertiser = advertiserRepository.findById(id);

        if (advertiser.isEmpty() || advertiser.get().getStatus() != ProfileStatus.ACTIVE) {
            return false;
        }

        return true;
    }
}
