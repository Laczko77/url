package com.shortener.service;

import com.shortener.dto.CachedShortUrl;
import com.shortener.dto.CreateShortUrlRequest;
import com.shortener.dto.ResolvedUrl;
import com.shortener.dto.ShortUrlResponse;
import com.shortener.entity.ShortUrl;
import com.shortener.exception.AliasAlreadyExistsException;
import com.shortener.exception.InvalidUrlException;
import com.shortener.exception.ShortUrlExpiredException;
import com.shortener.exception.ShortUrlNotFoundException;
import com.shortener.repository.ShortUrlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShortUrlServiceTest {

    @Mock
    private ShortUrlRepository shortUrlRepository;

    @Mock
    private ShortUrlCacheService shortUrlCacheService;

    private ShortUrlService shortUrlService;

    @BeforeEach
    void setUp() {
        shortUrlService = new ShortUrlService(
                shortUrlRepository,
                new Base62Encoder(),
                shortUrlCacheService,
                "http://localhost:8080/"
        );
    }

    @Test
    void shouldGenerateBase62ShortCodeWhenNoCustomAliasProvided() {
        when(shortUrlRepository.getNextShortCodeSequence()).thenReturn(100_000L);
        when(shortUrlRepository.existsByShortCode("q0U")).thenReturn(false);
        when(shortUrlRepository.save(any(ShortUrl.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShortUrlResponse response = shortUrlService.createShortUrl(
                new CreateShortUrlRequest("https://example.com/articles/1", null, null)
        );

        assertThat(response.shortCode()).isEqualTo("q0U");
        assertThat(response.shortUrl()).isEqualTo("http://localhost:8080/q0U");
        assertThat(response.customAlias()).isFalse();
        assertThat(response.originalUrl()).isEqualTo("https://example.com/articles/1");
    }

    @Test
    void shouldThrowConflictWhenCustomAliasAlreadyExists() {
        when(shortUrlRepository.existsByShortCode("my-portfolio")).thenReturn(true);

        assertThatThrownBy(() -> shortUrlService.createShortUrl(
                new CreateShortUrlRequest("https://example.com", "my-portfolio", null)
        )).isInstanceOf(AliasAlreadyExistsException.class);
    }

    @Test
    void shouldRejectNonHttpProtocols() {
        assertThatThrownBy(() -> shortUrlService.createShortUrl(
                new CreateShortUrlRequest("ftp://example.com/file", null, null)
        )).isInstanceOf(InvalidUrlException.class);

        assertThatThrownBy(() -> shortUrlService.createShortUrl(
                new CreateShortUrlRequest("javascript:alert(1)", null, null)
        )).isInstanceOf(InvalidUrlException.class);
    }

    @Test
    void shouldThrowGoneWhenResolvingExpiredShortUrl() {
        ShortUrl expired = new ShortUrl(
                "old-link",
                "https://example.com",
                true,
                Instant.now().minus(2, ChronoUnit.DAYS),
                Instant.now().minus(1, ChronoUnit.MINUTES)
        );
        when(shortUrlCacheService.get("old-link")).thenReturn(Optional.empty());
        when(shortUrlRepository.findByShortCode("old-link")).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> shortUrlService.resolveOriginalUrl("old-link"))
                .isInstanceOf(ShortUrlExpiredException.class);
        verify(shortUrlCacheService, never()).put(any());
    }

    @Test
    void shouldResolveActiveShortUrlFromDbAndPopulateCacheOnMiss() {
        ShortUrl active = new ShortUrl(
                "active-link",
                "https://spring.io",
                true,
                Instant.now().minus(1, ChronoUnit.HOURS),
                Instant.now().plus(1, ChronoUnit.DAYS)
        );
        when(shortUrlCacheService.get("active-link")).thenReturn(Optional.empty());
        when(shortUrlRepository.findByShortCode("active-link")).thenReturn(Optional.of(active));

        ResolvedUrl resolved = shortUrlService.resolveOriginalUrl("active-link");

        assertThat(resolved.shortCode()).isEqualTo("active-link");
        assertThat(resolved.originalUrl()).isEqualTo("https://spring.io");
        verify(shortUrlCacheService).put(any(CachedShortUrl.class));
    }

    @Test
    void shouldResolveFromCacheWithoutQueryingDatabaseOnHit() {
        CachedShortUrl cached = new CachedShortUrl(
                42L,
                "cached-link",
                "https://redis.io",
                Instant.now().plus(1, ChronoUnit.HOURS)
        );
        when(shortUrlCacheService.get("cached-link")).thenReturn(Optional.of(cached));

        ResolvedUrl resolved = shortUrlService.resolveOriginalUrl("cached-link");

        assertThat(resolved.id()).isEqualTo(42L);
        assertThat(resolved.originalUrl()).isEqualTo("https://redis.io");
        verify(shortUrlRepository, never()).findByShortCode(any());
    }

    @Test
    void shouldEvictAndThrowGoneWhenCachedUrlIsExpired() {
        CachedShortUrl expiredCached = new CachedShortUrl(
                42L,
                "expired-cached",
                "https://redis.io",
                Instant.now().minus(1, ChronoUnit.MINUTES)
        );
        when(shortUrlCacheService.get("expired-cached")).thenReturn(Optional.of(expiredCached));

        assertThatThrownBy(() -> shortUrlService.resolveOriginalUrl("expired-cached"))
                .isInstanceOf(ShortUrlExpiredException.class);
        verify(shortUrlCacheService).evict("expired-cached");
        verify(shortUrlRepository, never()).findByShortCode(any());
    }

    @Test
    void shouldThrowNotFoundWhenDeletingUnknownShortCode() {
        when(shortUrlRepository.findByShortCode("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shortUrlService.deleteShortUrl("missing"))
                .isInstanceOf(ShortUrlNotFoundException.class);
        verify(shortUrlCacheService, never()).evict(any());
    }

    @Test
    void shouldDeleteExistingShortUrlAndEvictCache() {
        ShortUrl entity = new ShortUrl("del-me", "https://example.com", true, Instant.now(), null);
        when(shortUrlRepository.findByShortCode("del-me")).thenReturn(Optional.of(entity));

        shortUrlService.deleteShortUrl("del-me");

        verify(shortUrlRepository).delete(entity);
        verify(shortUrlCacheService).evict("del-me");
    }
}
