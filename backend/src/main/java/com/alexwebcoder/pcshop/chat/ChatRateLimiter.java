package com.alexwebcoder.pcshop.chat;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import com.alexwebcoder.pcshop.common.TooManyRequestsException;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.springframework.stereotype.Component;

/** Global token bucket for chat messages, like the order limiter, with a minute and a day limit. */
@Component
class ChatRateLimiter {

    private final Bucket bucket;

    ChatRateLimiter(ChatProperties properties) {
        int perMinute = properties.requestsPerMinute();
        int perDay = properties.requestsPerDay();
        this.bucket = Bucket.builder()
                .addLimit(limit -> limit.capacity(perMinute).refillGreedy(perMinute, Duration.ofMinutes(1)))
                .addLimit(limit -> limit.capacity(perDay).refillIntervally(perDay, Duration.ofDays(1)))
                .build();
    }

    void acquire() {
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            long retryAfterSeconds = TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1;
            throw new TooManyRequestsException(
                    "The assistant is answering too many questions right now. Please try again later.",
                    retryAfterSeconds);
        }
    }
}
