package ma.youcode.affiliatelink.affiliate.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.service.ParticipationService;
import ma.youcode.affiliatelink.offer.CampagneMiseEnPause;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Offer -> Affiliate: the campaign is paused, its affiliate links stop working. */
@Slf4j
@Component
@RequiredArgsConstructor
public class CampagneMiseEnPauseListener {

    private final ParticipationService participationService;

    @ApplicationModuleListener
    public void on(CampagneMiseEnPause event) {
        log.info("CampagneMiseEnPause event received: campaignId={}, reason={}", event.campaignId(), event.reason());

        participationService.suspendParticipationsOfCampaign(event.campaignId());
    }
}
