package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.model.enums.ParticipationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResponseDTO;

public interface ParticipationService {

    ParticipationResponseDTO joinCampaign(Long campaignId);

    /** The connected publisher's participations (affiliate links) with their status: SUSPENDED once the campaign is paused. */
    Page<ParticipationResponseDTO> getMyParticipations(ParticipationStatus status, Pageable pageable);

    /** Reaction to CampagneMiseEnPause: every ACTIVE participation of the campaign becomes SUSPENDED. */
    int suspendParticipationsOfCampaign(Long campaignId);
}
