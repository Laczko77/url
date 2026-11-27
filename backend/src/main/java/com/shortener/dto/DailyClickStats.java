package com.shortener.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/**
 * Napi kattintási összesítő statisztikai DTO.
 */
@Schema(description = "Egy adott naphoz tartozó kattintások száma")
public record DailyClickStats(
        @Schema(description = "Dátum (UTC, ÉÉÉÉ-HH-NN)", example = "2026-11-27")
        LocalDate date,

        @Schema(description = "Napi kattintások száma", example = "15")
        long clicks
) {
}
