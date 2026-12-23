package io.dataforstartups.sdk;

import java.time.Duration;

/**
 * Thrown on HTTP 429 when rate limited by the API.
 */
public class RateLimitException extends DataForStartupsException {
    private final Long retryAfterSeconds;

    public RateLimitException(int statusCode, String errorCode, String apiMessage, Long retryAfterSeconds) {
        super(statusCode, errorCode, apiMessage);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public Long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }

    public Duration getRetryAfter() {
        return retryAfterSeconds != null ? Duration.ofSeconds(retryAfterSeconds) : null;
    }
}
