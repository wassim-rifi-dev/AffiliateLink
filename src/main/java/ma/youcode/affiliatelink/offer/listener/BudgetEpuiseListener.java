package ma.youcode.affiliatelink.offer.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.event.BudgetEpuise;
import ma.youcode.affiliatelink.offer.service.CampaignService;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/** Affiliate -> Offer: the budget is exhausted, the campaign is paused. */
@Slf4j
@Component
@RequiredArgsConstructor
public class BudgetEpuiseListener {

    private final CampaignService campaignService;

    @ApplicationModuleListener
    public void on(BudgetEpuise event) {
        log.info("BudgetEpuise event received: campaignId={}", event.campaignId());

        campaignService.pauseCampaignForExhaustedBudget(event.campaignId());
    }
}
