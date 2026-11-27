package com.shortener.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Rövidített URL válasz DTO.
 */
@Schema(description = "Rövidített URL válasz")
public record ShortUrlResponse(
        @Schema(description = "Az URL belső azonosítója", example = "1")
        Long id,

        @Schema(description = "Rövid kód vagy egyedi alias", example = "q0U")
        String shortCode,

        @Schema(description = "Teljes kattintható rövidített URL", example = "http://localhost:8080/q0U")
        String shortUrl,

        @Schema(description = "Eredeti cél URL", example = "https://martinfowler.com/articles/patterns-of-distributed-systems/")
        String originalUrl,

        @Schema(description = "Egyedi alias volt-e megadva", example = "false")
        boolean customAlias,

        @Schema(description = "Létrehozás időpontja (UTC)")
        Instant createdAt,

        @Schema(description = "Lejárat időpontja (UTC), ha van", nullable = true)
        Instant expiresAt,

        @Schema(description = "Összesített kattintásszám", example = "6")
        long clickCount
) {
}
