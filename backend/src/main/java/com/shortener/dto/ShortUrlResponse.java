package com.shortener.dto;

import java.time.Instant;

/**
 * Rövidített URL válasz DTO.
 */
public record ShortUrlResponse(
        Long id,
        String shortCode,
        String shortUrl,
        String originalUrl,
        boolean customAlias,
        Instant createdAt,
        Instant expiresAt,
        long clickCount
) {
}
