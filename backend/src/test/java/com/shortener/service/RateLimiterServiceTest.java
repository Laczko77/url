package com.shortener.service;

import com.shortener.service.RateLimiterService.RateLimitDecision;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterServiceTest {

    @Test
    void shouldBlockRequestsAboveLimitAndResetAfterWindow() {
        AtomicLong currentMillis = new AtomicLong(1_700_000_000_000L);
        Clock mutableClock = new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneId.of("UTC");
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return Instant.ofEpochMilli(currentMillis.get());
            }
        };

        RateLimiterService limiter = new RateLimiterService(3, 60, mutableClock);

        assertThat(limiter.tryConsume("192.0.2.10").allowed()).isTrue();
        assertThat(limiter.tryConsume("192.0.2.10").allowed()).isTrue();
        RateLimitDecision third = limiter.tryConsume("192.0.2.10");
        assertThat(third.allowed()).isTrue();
        assertThat(third.remaining()).isZero();

        RateLimitDecision blocked = limiter.tryConsume("192.0.2.10");
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.retryAfterSeconds()).isEqualTo(60L);

        // Other IP has an independent bucket
        assertThat(limiter.tryConsume("198.51.100.20").allowed()).isTrue();

        // Advance past the 60-second window
        currentMillis.addAndGet(61_000L);
        RateLimitDecision afterWindow = limiter.tryConsume("192.0.2.10");
        assertThat(afterWindow.allowed()).isTrue();
        assertThat(afterWindow.remaining()).isEqualTo(2);
    }
}
