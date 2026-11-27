package com.shortener.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Csúszó időablakos, IP-alapú in-memory rate limiter szolgáltatás.
 */
@Service
public class RateLimiterService {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final int maxRequests;
    private final long windowMillis;
    private final Clock clock;
    private final ConcurrentHashMap<String, Deque<Long>> requestLogs = new ConcurrentHashMap<>();

    @Autowired
    public RateLimiterService(
            @Value("${app.rate-limit.max-requests:10}") int maxRequests,
            @Value("${app.rate-limit.window-seconds:60}") long windowSeconds
    ) {
        this(maxRequests, windowSeconds, Clock.systemUTC());
    }

    public RateLimiterService(int maxRequests, long windowSeconds, Clock clock) {
        this.maxRequests = maxRequests;
        this.windowMillis = Math.max(0L, windowSeconds) * 1000L;
        this.clock = clock;
    }

    public RateLimitDecision tryConsume(String clientIp) {
        if (maxRequests <= 0 || windowMillis <= 0L) {
            return RateLimitDecision.allowedDecision(Math.max(0, maxRequests), Math.max(0, maxRequests));
        }

        String key = (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp.trim();
        long now = clock.millis();
        long cutoff = now - windowMillis;

        if (requestLogs.size() > CLEANUP_THRESHOLD) {
            pruneExpiredBuckets(cutoff);
        }

        Deque<Long> timestamps = requestLogs.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            evictExpired(timestamps, cutoff);
            if (timestamps.size() < maxRequests) {
                timestamps.addLast(now);
                int remaining = maxRequests - timestamps.size();
                return RateLimitDecision.allowedDecision(maxRequests, remaining);
            }

            long oldest = timestamps.peekFirst();
            long waitMillis = Math.max(1L, (oldest + windowMillis) - now);
            long retryAfterSeconds = (waitMillis + 999L) / 1000L;
            return RateLimitDecision.blockedDecision(maxRequests, retryAfterSeconds);
        }
    }

    private void evictExpired(Deque<Long> timestamps, long cutoff) {
        while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
            timestamps.pollFirst();
        }
    }

    private void pruneExpiredBuckets(long cutoff) {
        Iterator<Map.Entry<String, Deque<Long>>> iterator = requestLogs.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Deque<Long>> entry = iterator.next();
            Deque<Long> timestamps = entry.getValue();
            synchronized (timestamps) {
                evictExpired(timestamps, cutoff);
                if (timestamps.isEmpty()) {
                    iterator.remove();
                }
            }
        }
    }

    public record RateLimitDecision(
            boolean allowed,
            int limit,
            int remaining,
            long retryAfterSeconds
    ) {
        public static RateLimitDecision allowedDecision(int limit, int remaining) {
            return new RateLimitDecision(true, limit, remaining, 0L);
        }

        public static RateLimitDecision blockedDecision(int limit, long retryAfterSeconds) {
            return new RateLimitDecision(false, limit, 0, retryAfterSeconds);
        }
    }
}
