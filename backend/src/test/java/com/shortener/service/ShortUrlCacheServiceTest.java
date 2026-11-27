package com.shortener.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.shortener.dto.CachedShortUrl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShortUrlCacheServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ObjectMapper objectMapper;
    private ShortUrlCacheService cacheService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        cacheService = new ShortUrlCacheService(redisTemplate, objectMapper, 60);
    }

    @Test
    void shouldReturnCachedEntryOnHit() throws Exception {
        CachedShortUrl entry = new CachedShortUrl(1L, "q0U", "https://example.com", null);
        when(valueOperations.get("short_url:q0U")).thenReturn(objectMapper.writeValueAsString(entry));

        Optional<CachedShortUrl> result = cacheService.get("q0U");

        assertThat(result).isPresent();
        assertThat(result.get().originalUrl()).isEqualTo("https://example.com");
    }

    @Test
    void shouldFallbackGracefullyWhenRedisThrowsOnGet() {
        when(valueOperations.get("short_url:q0U")).thenThrow(new RedisConnectionFailureException("Redis down"));

        Optional<CachedShortUrl> result = cacheService.get("q0U");

        assertThat(result).isEmpty();
    }

    @Test
    void shouldCapTtlWhenExpiresAtIsSoonerThanDefaultTtl() {
        Instant expiresSoon = Instant.now().plus(5, ChronoUnit.MINUTES);
        CachedShortUrl entry = new CachedShortUrl(1L, "soon", "https://example.com", expiresSoon);

        cacheService.put(entry);

        verify(valueOperations).set(eq("short_url:soon"), anyString(), org.mockito.ArgumentMatchers.argThat(
                (Duration ttl) -> ttl.toMinutes() <= 5 && ttl.getSeconds() > 0
        ));
    }

    @Test
    void shouldNotCacheAlreadyExpiredEntry() {
        CachedShortUrl expired = new CachedShortUrl(1L, "old", "https://example.com", Instant.now().minus(1, ChronoUnit.MINUTES));

        cacheService.put(expired);

        verify(valueOperations, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void shouldEvictKeyFromRedis() {
        cacheService.evict("q0U");

        verify(redisTemplate).delete("short_url:q0U");
    }
}
