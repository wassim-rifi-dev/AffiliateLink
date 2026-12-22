package ma.youcode.affiliatelink.common.config;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers every affiliate.* counter at startup, at 0, so that all of them exist in Prometheus / Grafana
 * (and in /actuator/metrics) before the first event instead of only after it.
 */
@Configuration(proxyBeanMethods = false)
class AffiliateMetricsConfig {

    @Bean
    MeterBinder affiliateCounters() {
        return (MeterRegistry registry) -> {
            registry.counter("affiliate.clics", "facturable", "true");
            registry.counter("affiliate.clics", "facturable", "false");
            registry.counter("affiliate.postbacks.limites");
            for (String modele : new String[]{"CPC", "CPL", "CPA"}) {
                registry.counter("affiliate.commissions", "modele", modele);
            }
            for (String decision : new String[]{"validee", "refusee"}) {
                registry.counter("affiliate.commissions.decisions", "decision", decision);
            }
            for (String cause : new String[]{"budget_epuise", "advertiser_suspendu"}) {
                registry.counter("affiliate.campagnes.pauses", "cause", cause);
            }
        };
    }
}
