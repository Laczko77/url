package com.shortener.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * Egy rövidített URL részletes statisztikai válasz DTO-ja.
 */
@Schema(description = "Rövidített URL metaadatai és részletes kattintási statisztikái")
public record ShortUrlStatsResponse(
        @Schema(description = "Az URL belső azonosítója", example = "1")
        Long id,

        @Schema(description = "Rövid kód vagy egyedi alias", example = "spring-docs")
        String shortCode,

        @Schema(description = "Teljes rövidített URL", example = "http://localhost:8080/spring-docs")
        String shortUrl,

        @Schema(description = "Eredeti cél URL", example = "https://docs.spring.io/spring-boot/index.html")
        String originalUrl,

        @Schema(description = "Egyedi alias volt-e megadva", example = "true")
        boolean customAlias,

        @Schema(description = "Létrehozás időpontja (UTC)")
        Instant createdAt,

        @Schema(description = "Lejárat időpontja (UTC), ha van")
        Instant expiresAt,

        @Schema(description = "Összes kattintás száma", example = "12")
        long totalClicks,

        @Schema(description = "Napi bontású kattintások időrendben")
        List<DailyClickStats> dailyClicks,

        @Schema(description = "Böngésző szerinti megoszlás csökkenő sorrendben")
        List<BrowserClickStats> browserBreakdown
) {
}
