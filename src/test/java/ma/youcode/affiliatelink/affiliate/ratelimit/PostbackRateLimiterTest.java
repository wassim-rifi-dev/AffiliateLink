package ma.youcode.affiliatelink.affiliate.ratelimit;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ma.youcode.affiliatelink.common.exception.RateLimitExceededException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PostbackRateLimiterTest {

    @Test
    void limitCounter_increasesWhenAPostbackIsLimited() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        PostbackRateLimiter limiter = new PostbackRateLimiter(
                new PostbackRateLimitProperties(1, Duration.ofMinutes(1)), registry);

        limiter.consume("salma@test.com");
        assertThrows(RateLimitExceededException.class, () -> limiter.consume("salma@test.com"));
        assertThrows(RateLimitExceededException.class, () -> limiter.consume("salma@test.com"));

        assertEquals(2.0, registry.get("affiliate.postbacks.limites").counter().count());
    }
}
