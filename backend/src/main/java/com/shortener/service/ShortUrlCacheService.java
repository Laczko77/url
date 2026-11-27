package com.shortener.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortener.dto.CachedShortUrl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Redis-alapú gyorsítótár rövid kódok feloldásához, hibatűrő fallbackkel.
 */
@Service
public class ShortUrlCacheService {

    private static final Logger log = LoggerFactory.getLogger(ShortUrlCacheService.class);
    private static final String KEY_PREFIX = "short_url:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration defaultTtl;

    public ShortUrlCacheService(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${app.cache.short-url-ttl-minutes:60}") long ttlMinutes
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.defaultTtl = Duration.ofMinutes(Math.max(1L, ttlMinutes));
    }

    public Optional<CachedShortUrl> get(String shortCode) {
        try {
            String raw = redisTemplate.opsForValue().get(cacheKey(shortCode));
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(raw, CachedShortUrl.class));
        } catch (Exception ex) {
            log.warn("Redis cache olvasási hiba a(z) '{}' kódnál, visszaesés adatbázisra: {}", shortCode, ex.getMessage());
            return Optional.empty();
        }
    }

    public void put(CachedShortUrl entry) {
        try {
            Duration ttl = calculateEffectiveTtl(entry.expiresAt());
            if (ttl == null) {
                return;
            }
            String payload = objectMapper.writeValueAsString(entry);
            redisTemplate.opsForValue().set(cacheKey(entry.shortCode()), payload, ttl);
        } catch (Exception ex) {
            log.warn("Redis cache írási hiba a(z) '{}' kódnál: {}", entry.shortCode(), ex.getMessage());
        }
    }

    public void evict(String shortCode) {
        try {
            redisTemplate.delete(cacheKey(shortCode));
        } catch (Exception ex) {
            log.warn("Redis cache törlési hiba a(z) '{}' kódnál: {}", shortCode, ex.getMessage());
        }
    }

    private Duration calculateEffectiveTtl(Instant expiresAt) {
        if (expiresAt == null) {
            return defaultTtl;
        }
        Duration untilExpiry = Duration.between(Instant.now(), expiresAt);
        if (!untilExpiry.isPositive()) {
            return null;
        }
        return untilExpiry.compareTo(defaultTtl) < 0 ? untilExpiry : defaultTtl;
    }

    private String cacheKey(String shortCode) {
        return KEY_PREFIX + shortCode;
    }
}
