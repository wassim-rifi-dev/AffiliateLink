package ma.youcode.affiliatelink.affiliate.ratelimit;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.RateLimitExceededException;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Postback rate limiting with Bucket4j: one independent bucket per advertiser,
 * so Salma reaching her limit never blocks Karim.
 * The bucket holds {@code rateLimit} tokens, all refilled at once every {@code window} (fixed window).
 * Buckets live in memory: the limit applies per application instance.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PostbackRateLimiter {

    private final PostbackRateLimitProperties properties;

    private final MeterRegistry meterRegistry;

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    /** Consumes one token for this advertiser, or throws {@link RateLimitExceededException} (429). */
    public void consume(String advertiserKey) {
        ConsumptionProbe probe = buckets
                .computeIfAbsent(advertiserKey, key -> newBucket())
                .tryConsumeAndReturnRemaining(1);

        if (!probe.isConsumed()) {
            meterRegistry.counter("affiliate.postbacks.limites").increment();
            // round up: never tell the client to retry before the refill actually happens
            long retryAfter = Math.max(1, (long) Math.ceil(probe.getNanosToWaitForRefill() / (double) TimeUnit.SECONDS.toNanos(1)));

            // advertiserKey is the login email: personal data, never logged
            log.warn("Postback limited: reason={}, limit={}, windowSeconds={}, retryAfterSeconds={}",
                    "RATE_LIMIT_EXCEEDED", properties.rateLimit(), properties.window().toSeconds(), retryAfter);

            throw new RateLimitExceededException(
                    "Too many postbacks: limit is " + properties.rateLimit() + " per "
                            + properties.window().toSeconds() + " seconds",
                    retryAfter);
        }
    }

    private Bucket newBucket() {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(properties.rateLimit())
                        .refillIntervally(properties.rateLimit(), properties.window())
                        .build())
                .build();
    }
}
