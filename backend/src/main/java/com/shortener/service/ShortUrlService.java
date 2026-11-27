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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Üzleti logika a rövid URL-ek létrehozásához, feloldásához, listázásához és törléséhez.
 */
@Service
public class ShortUrlService {

    private final ShortUrlRepository shortUrlRepository;
    private final Base62Encoder base62Encoder;
    private final ShortUrlCacheService shortUrlCacheService;
    private final String baseUrl;

    public ShortUrlService(
            ShortUrlRepository shortUrlRepository,
            Base62Encoder base62Encoder,
            ShortUrlCacheService shortUrlCacheService,
            @Value("${app.base-url:http://localhost:8080}") String baseUrl
    ) {
        this.shortUrlRepository = shortUrlRepository;
        this.base62Encoder = base62Encoder;
        this.shortUrlCacheService = shortUrlCacheService;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    @Transactional
    public ShortUrlResponse createShortUrl(CreateShortUrlRequest request) {
        String normalizedUrl = validateAndNormalizeUrl(request.originalUrl());
        String alias = request.customAlias() == null ? null : request.customAlias().trim();
        boolean hasCustomAlias = alias != null && !alias.isEmpty();

        String shortCode;
        if (hasCustomAlias) {
            if (shortUrlRepository.existsByShortCode(alias)) {
                throw new AliasAlreadyExistsException(alias);
            }
            shortCode = alias;
        } else {
            shortCode = generateUniqueBase62Code();
        }

        ShortUrl entity = new ShortUrl(shortCode, normalizedUrl, hasCustomAlias, Instant.now(), request.expiresAt());
        try {
            ShortUrl saved = shortUrlRepository.save(entity);
            return toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            if (hasCustomAlias) {
                throw new AliasAlreadyExistsException(shortCode);
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<ShortUrlResponse> getAllShortUrls() {
        return shortUrlRepository.findAllByOrderByClickCountDescCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResolvedUrl resolveOriginalUrl(String shortCode) {
        Instant now = Instant.now();
        Optional<CachedShortUrl> cached = shortUrlCacheService.get(shortCode);
        if (cached.isPresent()) {
            CachedShortUrl entry = cached.get();
            if (entry.expiresAt() != null && !entry.expiresAt().isAfter(now)) {
                shortUrlCacheService.evict(shortCode);
                throw new ShortUrlExpiredException(shortCode);
            }
            return new ResolvedUrl(entry.id(), entry.shortCode(), entry.originalUrl());
        }

        ShortUrl entity = shortUrlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ShortUrlNotFoundException(shortCode));

        if (entity.isExpired(now)) {
            throw new ShortUrlExpiredException(shortCode);
        }

        shortUrlCacheService.put(new CachedShortUrl(
                entity.getId(),
                entity.getShortCode(),
                entity.getOriginalUrl(),
                entity.getExpiresAt()
        ));

        return new ResolvedUrl(entity.getId(), entity.getShortCode(), entity.getOriginalUrl());
    }

    @Transactional
    public void deleteShortUrl(String shortCode) {
        ShortUrl entity = shortUrlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ShortUrlNotFoundException(shortCode));
        shortUrlRepository.delete(entity);
        shortUrlCacheService.evict(shortCode);
    }

    private String generateUniqueBase62Code() {
        String candidate;
        do {
            long nextSeq = shortUrlRepository.getNextShortCodeSequence();
            candidate = base62Encoder.encode(nextSeq);
        } while (shortUrlRepository.existsByShortCode(candidate));
        return candidate;
    }

    private String validateAndNormalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new InvalidUrlException("Az eredeti URL nem lehet üres.");
        }
        String trimmed = rawUrl.trim();
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                throw new InvalidUrlException("Az URL csak http:// vagy https:// protokollt használhat.");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new InvalidUrlException("Az URL-nek érvényes hostnevet kell tartalmaznia.");
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            throw new InvalidUrlException("Érvénytelen URL formátum: " + trimmed);
        }
    }

    private ShortUrlResponse toResponse(ShortUrl entity) {
        return new ShortUrlResponse(
                entity.getId(),
                entity.getShortCode(),
                baseUrl + "/" + entity.getShortCode(),
                entity.getOriginalUrl(),
                entity.isCustomAlias(),
                entity.getCreatedAt(),
                entity.getExpiresAt(),
                entity.getClickCount()
        );
    }
}
