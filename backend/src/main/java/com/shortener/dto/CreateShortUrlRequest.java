package com.shortener.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * Új rövid URL létrehozására szolgáló kérés DTO.
 */
@Schema(description = "Új rövidített URL létrehozási kérés")
public record CreateShortUrlRequest(
        @Schema(description = "Az eredeti cél URL (http:// vagy https://)", example = "https://docs.spring.io/spring-boot/index.html")
        @NotBlank(message = "Az eredeti URL megadása kötelező.")
        @Size(max = 2048, message = "Az URL legfeljebb 2048 karakter hosszú lehet.")
        String originalUrl,

        @Schema(description = "Opcionális egyedi alias (alfanumerikus és kötőjel, max. 32 karakter)", example = "my-portfolio", nullable = true)
        @Size(max = 32, message = "Az egyedi alias legfeljebb 32 karakter hosszú lehet.")
        @Pattern(
                regexp = "^$|^[a-zA-Z0-9-]+$",
                message = "Az egyedi alias csak betűket, számokat és kötőjelet tartalmazhat."
        )
        String customAlias,

        @Schema(description = "Opcionális lejárati időpont ISO-8601 UTC formátumban", example = "2027-01-01T00:00:00Z", nullable = true)
        Instant expiresAt
) {
}
