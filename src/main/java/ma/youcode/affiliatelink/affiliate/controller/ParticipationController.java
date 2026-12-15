package ma.youcode.affiliatelink.affiliate.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResponseDTO;
import ma.youcode.affiliatelink.affiliate.service.ParticipationService;
import ma.youcode.affiliatelink.affiliate.model.enums.ParticipationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ParticipationController {
    private final ParticipationService participationService;

    @PreAuthorize("hasRole('PUBLISHER')")
    @PostMapping("/api/campaigns/{campaignId}/participations")
    public ResponseEntity<ParticipationResponseDTO> joinCampaign(@PathVariable Long campaignId) {
        log.debug("POST /api/campaigns/{}/participations", campaignId);

        ParticipationResponseDTO created = participationService.joinCampaign(campaignId);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /** Amine's affiliate links and their status (SUSPENDED when the campaign was paused: the link no longer works). */
    @PreAuthorize("hasRole('PUBLISHER')")
    @GetMapping("/api/v1/participations")
    public ResponseEntity<PagedModel<ParticipationResponseDTO>> getMyParticipations(
            @RequestParam(required = false) ParticipationStatus status,
            @PageableDefault(sort = "joinedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.debug("GET /api/v1/participations: status={}", status);

        return ResponseEntity.ok(new PagedModel<>(participationService.getMyParticipations(status, pageable)));
    }
}
