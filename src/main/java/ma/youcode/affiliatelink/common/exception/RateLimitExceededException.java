package ma.youcode.affiliatelink.common.exception;

import lombok.Getter;

/** The caller sent too many requests in the current window (429). */
@Getter
public class RateLimitExceededException extends RuntimeException {
    /** Seconds the caller must wait before a new request is accepted (Retry-After header). */
    private final long retryAfterSeconds;

    public RateLimitExceededException(String message, long retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
