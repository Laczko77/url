package com.shortener.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Böngésző szerinti kattintási megoszlás DTO.
 */
@Schema(description = "Egy böngészőhöz tartozó kattintások száma")
public record BrowserClickStats(
        @Schema(description = "Böngésző neve", example = "Chrome")
        String browser,

        @Schema(description = "Kattintások száma", example = "8")
        long clicks
) {
}
