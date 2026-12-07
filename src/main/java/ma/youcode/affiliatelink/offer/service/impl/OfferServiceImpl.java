package ma.youcode.affiliatelink.offer.service.impl;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.AdvertiserDoesNotOwnOfferException;
import ma.youcode.affiliatelink.common.exception.BusinessRuleException;
import ma.youcode.affiliatelink.common.exception.OfferNotFoundException;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import ma.youcode.affiliatelink.offer.dto.request.CreateOfferRequestDTO;
import ma.youcode.affiliatelink.offer.dto.request.OfferSearchCriteria;
import ma.youcode.affiliatelink.offer.dto.request.UpdateOfferRequestDTO;
import ma.youcode.affiliatelink.offer.dto.response.OfferResponseDTO;
import ma.youcode.affiliatelink.offer.mapper.OfferMapper;
import ma.youcode.affiliatelink.offer.model.entity.Offer;
import ma.youcode.affiliatelink.offer.model.entity.Tag;
import ma.youcode.affiliatelink.offer.repository.OfferRepository;
import ma.youcode.affiliatelink.offer.repository.OfferSpecifications;
import ma.youcode.affiliatelink.offer.repository.TagRepository;
import ma.youcode.affiliatelink.offer.service.OfferService;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.model.entity.Advertiser;
import ma.youcode.affiliatelink.profile.model.entity.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@AllArgsConstructor
public class OfferServiceImpl implements OfferService {
    private final OfferRepository offerRepository;
    private final TagRepository tagRepository;
    private final OfferMapper offerMapper;
    private final ProfileApi profileApi;

    @Override
    @Transactional
    public OfferResponseDTO createOffer(CreateOfferRequestDTO dto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Profile is not authenticated");
        }

        Profile profile = profileApi.findProfileByEmail(authentication.getName())
                .orElseThrow(() -> new ProfileNotExistException("Advertiser not found."));

        if (!(profile instanceof Advertiser)) {
            log.warn("Profile with id={} is not a advertiser", profile.getId());
            throw new AccessDeniedException("Advertiser not found.");
        }

        if (!profileApi.isActiveAdvertiser(profile.getId())) {
            log.warn("Offer creation rejected: advertiser not active, advertiserId={}", profile.getId());
            throw new BusinessRuleException("Advertiser must be active to create an offer");
        }

        Offer offer = new Offer(profile.getId(), dto.title(), dto.description(), dto.landingUrl(), dto.niche());
        offer.replaceTags(resolveTags(dto.tags()));

        Offer createdOffer = offerRepository.save(offer);

        log.info("Offer created: offerId={}, advertiserId={}", createdOffer.getId(), createdOffer.getAdvertiserId());

        return offerMapper.toResponseDTO(createdOffer);
    }

    @Override
    @Transactional(readOnly = true)
    public OfferResponseDTO getOfferById(Long id) {
        Offer offer = offerRepository.findById(id)
                .orElseThrow(() -> new OfferNotFoundException("Offer not found with id: " + id));

        return offerMapper.toResponseDTO(offer);
    }

    @Override
    @Transactional
    public OfferResponseDTO updateOffer(Long id, UpdateOfferRequestDTO dto) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Profile is not authenticated");
        }

        Profile profile = profileApi.findProfileByEmail(authentication.getName())
                .orElseThrow(() -> new ProfileNotExistException("Advertiser not found."));

        if (!(profile instanceof Advertiser)) {
            log.warn("Profile with id={} is not a advertiser", profile.getId());
            throw new AccessDeniedException("Advertiser not found.");
        }

        Offer offer = offerRepository.findById(id)
                .orElseThrow(() -> new OfferNotFoundException("Offer not found with id: " + id));

        if (!offer.getAdvertiserId().equals(profile.getId())) {
            throw new AdvertiserDoesNotOwnOfferException("This advertiser don't have access for this offer.");
        }

        offer.update(dto.title(), dto.description(), dto.landingUrl(), dto.niche());
        offer.replaceTags(resolveTags(dto.tags()));

        Offer updatedOffer = offerRepository.save(offer);

        log.info("Offer updated: offerId={}", updatedOffer.getId());

        return offerMapper.toResponseDTO(updatedOffer);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OfferResponseDTO> searchOffers(OfferSearchCriteria criteria, Pageable pageable) {
        log.debug("Searching offers: niche={}, advertiserId={}, tag={}, keyword={}, page={}, size={}, sort={}",
                criteria.niche(), criteria.advertiserId(), criteria.tag(), criteria.keyword(),
                pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());

        List<Specification<Offer>> specs = new ArrayList<>();

        if (criteria.niche() != null) {
            specs.add(OfferSpecifications.hasNiche(criteria.niche()));
        }
        if (criteria.advertiserId() != null) {
            specs.add(OfferSpecifications.hasAdvertiser(criteria.advertiserId()));
        }
        if (criteria.tag() != null && !criteria.tag().isBlank()) {
            specs.add(OfferSpecifications.hasTag(criteria.tag()));
        }
        if (criteria.keyword() != null && !criteria.keyword().isBlank()) {
            specs.add(OfferSpecifications.titleContains(criteria.keyword()));
        }

        return offerRepository.findAll(Specification.allOf(specs), pageable)
                .map(offerMapper::toResponseDTO);
    }

    private Set<Tag> resolveTags(Set<String> names) {
        if (names == null || names.isEmpty()) {
            return Set.of();
        }

        Set<String> normalizedNames = names.stream()
                .map(Tag::normalize)
                .collect(Collectors.toSet());

        Set<Tag> tags = new HashSet<>(tagRepository.findByNameIn(normalizedNames));

        Set<String> existingNames = tags.stream()
                .map(Tag::getName)
                .collect(Collectors.toSet());

        Set<String> missingNames = normalizedNames.stream()
                .filter(name -> !existingNames.contains(name))
                .collect(Collectors.toSet());

        if (missingNames.isEmpty()) {
            return tags;
        }

        missingNames.forEach(tagRepository::insertIfAbsent);
        tags.addAll(tagRepository.findByNameIn(missingNames));

        return tags;
    }
}
