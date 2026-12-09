package ma.youcode.affiliatelink.affiliate.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResponseDTO;
import ma.youcode.affiliatelink.affiliate.service.ParticipationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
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
}
