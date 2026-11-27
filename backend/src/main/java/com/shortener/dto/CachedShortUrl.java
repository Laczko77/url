package com.shortener.dto;

import java.time.Instant;

/**
 * Redis cache-ben tárolt feloldott rövid URL bejegyzés.
 */
public record CachedShortUrl(
        Long id,
        String shortCode,
        String originalUrl,
        Instant expiresAt
) {
}
