package com.shortener.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * Új rövid URL létrehozására szolgáló kérés DTO.
 */
public record CreateShortUrlRequest(
        @NotBlank(message = "Az eredeti URL megadása kötelező.")
        @Size(max = 2048, message = "Az URL legfeljebb 2048 karakter hosszú lehet.")
        String originalUrl,

        @Size(max = 32, message = "Az egyedi alias legfeljebb 32 karakter hosszú lehet.")
        @Pattern(
                regexp = "^$|^[a-zA-Z0-9-]+$",
                message = "Az egyedi alias csak betűket, számokat és kötőjelet tartalmazhat."
        )
        String customAlias,

        Instant expiresAt
) {
}
