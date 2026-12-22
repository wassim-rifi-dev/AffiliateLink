package ma.youcode.affiliatelink.profile.service.impl;

import ma.youcode.affiliatelink.profile.service.PublisherService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.mapper.PublisherMapper;
import ma.youcode.affiliatelink.profile.model.entity.Publisher;
import ma.youcode.affiliatelink.profile.model.enums.Role;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class PublisherServiceImpl implements PublisherService {
    private final PublisherRepository publisherRepository;
    private final PublisherMapper publisherMapper;

    @Transactional
    @Override
    public PublisherResponseDTO registerPublisher(CreatePublisherRequestDTO dto, String encodedPassword) {
        Publisher publisher = publisherMapper.toEntity(dto);
        publisher.setRole(Role.PUBLISHER);
        publisher.setPassword(encodedPassword);

        Publisher createdPublisher = publisherRepository.save(publisher);

        log.info("Publisher profile registered: profileId={}, status={}",
                createdPublisher.getId(), createdPublisher.getStatus());

        return publisherMapper.toResponseDTO(createdPublisher);
    }

    @Override
    public List<PublisherResponseDTO> getAllPublisher() {
        List<Publisher> publishers = publisherRepository.findAll();

        return publishers.stream()
                .map(publisherMapper::toResponseDTO)
                .toList();
    }

    @Override
    public PublisherResponseDTO getPublisherById(Long id) {
        Publisher publisher = publisherRepository.findById(id)
                .orElseThrow(() -> new ProfileNotExistException("Publisher not found with id: " + id));

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Profile is not authenticated");
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        if (!isAdmin && !publisher.getEmail().equalsIgnoreCase(authentication.getName())) {
            log.warn("Publisher profile access denied: requestedId={}", id);
            // same answer as a missing profile, so ids cannot be probed
            throw new ProfileNotExistException("Publisher not found with id: " + id);
        }

        return publisherMapper.toResponseDTO(publisher);
    }
}
