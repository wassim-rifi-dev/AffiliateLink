package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.event.BudgetEpuise;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Publishes {@link BudgetEpuise} for the affiliate module (CPC clicks and postbacks).
 * The event is published inside the caller's transaction: Spring Modulith delivers it to the offer
 * module only after that transaction commits, so a rolled back charge never pauses a campaign.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BudgetExhaustionPublisher {

    private final ApplicationEventPublisher eventPublisher;

    /** The budget reached zero after a charge. */
    public void publishIfExhausted(Long campaignId, BigDecimal remainingBudget) {
        if (remainingBudget.signum() <= 0) {
            publish(campaignId, "budget reached 0");
        }
    }

    /** A charge could not be made: what is left cannot pay it. */
    public void publish(Long campaignId, String why) {
        eventPublisher.publishEvent(new BudgetEpuise(campaignId));

        log.info("BudgetEpuise event published: campaignId={}, why={}", campaignId, why);
    }
}
