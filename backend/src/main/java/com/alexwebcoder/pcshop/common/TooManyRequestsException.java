package com.alexwebcoder.pcshop.common;

/**
 * A rate limit was exceeded; the client may try again after {@code retryAfterSeconds}.
 * The message is sent to the client as the problem detail.
 */
public class TooManyRequestsException extends RuntimeException {

    private final long retryAfterSeconds;

    public TooManyRequestsException(String message, long retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
