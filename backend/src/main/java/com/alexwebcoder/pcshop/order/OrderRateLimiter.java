package com.alexwebcoder.pcshop.order;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import com.alexwebcoder.pcshop.common.TooManyRequestsException;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.springframework.stereotype.Component;

/**
 * Limits order creation with a token bucket. The limit is global, not per client:
 * a demo shop has little real traffic, and a per-client limit depends on which
 * proxy's client IP can be trusted, which is decided together with the deployment.
 */
@Component
class OrderRateLimiter {

    private final Bucket bucket;

    OrderRateLimiter(RateLimitProperties properties) {
        int perMinute = properties.ordersPerMinute();
        this.bucket = Bucket.builder()
                .addLimit(limit -> limit.capacity(perMinute).refillGreedy(perMinute, Duration.ofMinutes(1)))
                .build();
    }

    void acquire() {
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            long retryAfterSeconds = TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1;
            throw new TooManyRequestsException("Too many orders right now. Please try again later.", retryAfterSeconds);
        }
    }
}
