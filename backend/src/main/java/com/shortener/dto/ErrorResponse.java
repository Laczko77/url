package com.shortener.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

/**
 * Egységes API hibaválasz DTO.
 */
@Schema(description = "Egységes REST hibaválasz")
public record ErrorResponse(
        @Schema(description = "Hiba időpontja (UTC)")
        Instant timestamp,

        @Schema(description = "HTTP státuszkód", example = "400")
        int status,

        @Schema(description = "HTTP hiba megnevezése", example = "Bad Request")
        String error,

        @Schema(description = "Részletes hibaüzenet", example = "Az URL csak http:// vagy https:// protokollt használhat.")
        String message,

        @Schema(description = "A kérés útvonala", example = "/api/urls")
        String path,

        @Schema(description = "Mezőszintű validációs hibák, ha vannak", nullable = true)
        Map<String, String> fieldErrors
) {
}
