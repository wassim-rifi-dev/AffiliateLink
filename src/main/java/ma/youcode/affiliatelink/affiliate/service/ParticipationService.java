package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResponseDTO;

public interface ParticipationService {

    ParticipationResponseDTO joinCampaign(Long campaignId);
}
