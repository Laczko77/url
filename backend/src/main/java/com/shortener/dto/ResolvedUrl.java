package com.shortener.dto;

/**
 * Átirányításhoz feloldott URL metaadat.
 */
public record ResolvedUrl(
        Long id,
        String shortCode,
        String originalUrl
) {
}
