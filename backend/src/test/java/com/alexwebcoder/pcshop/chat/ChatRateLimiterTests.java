package com.alexwebcoder.pcshop.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.alexwebcoder.pcshop.common.TooManyRequestsException;
import org.junit.jupiter.api.Test;

class ChatRateLimiterTests {

    @Test
    void allowsTheMinuteLimitThenRefuses() {
        ChatRateLimiter limiter = new ChatRateLimiter(new ChatProperties(2, 100));

        assertThatNoException().isThrownBy(limiter::acquire);
        assertThatNoException().isThrownBy(limiter::acquire);
        assertThatThrownBy(limiter::acquire).isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void theDailyCapAppliesEvenBelowTheMinuteLimit() {
        ChatRateLimiter limiter = new ChatRateLimiter(new ChatProperties(10, 1));

        assertThatNoException().isThrownBy(limiter::acquire);
        assertThatThrownBy(limiter::acquire)
                .isInstanceOf(TooManyRequestsException.class)
                .satisfies(e -> assertThat(((TooManyRequestsException) e).getRetryAfterSeconds()).isGreaterThan(60));
    }
}
