package com.shortener.controller;

import com.shortener.config.ClientIpResolver;
import com.shortener.dto.ErrorResponse;
import com.shortener.dto.ResolvedUrl;
import com.shortener.service.ClickTrackingService;
import com.shortener.service.ShortUrlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/**
 * Publikus HTTP 302 átirányítási végpont aszinkron kattintás-naplózással.
 */
@RestController
@Tag(name = "Redirect", description = "Publikus rövid URL feloldás és HTTP 302 átirányítás")
public class RedirectController {

    private final ShortUrlService shortUrlService;
    private final ClickTrackingService clickTrackingService;

    public RedirectController(ShortUrlService shortUrlService, ClickTrackingService clickTrackingService) {
        this.shortUrlService = shortUrlService;
        this.clickTrackingService = clickTrackingService;
    }

    @GetMapping("/{shortCode:[a-zA-Z0-9-]+}")
    @Operation(
            summary = "Átirányítás az eredeti URL-re",
            description = "Feloldja a rövid kódot (Redis cache-ből vagy adatbázisból), aszinkron rögzíti a kattintást és HTTP 302 Found választ ad."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "302", description = "Sikeres átirányítás a Location fejlécben szereplő URL-re",
                    headers = @Header(name = "Location", description = "Az eredeti cél URL")),
            @ApiResponse(responseCode = "404", description = "A megadott rövid kód nem található",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "410", description = "A rövid link lejárt",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> redirect(
            @Parameter(description = "Rövid kód vagy egyedi alias", example = "spring-docs")
            @PathVariable String shortCode,
            HttpServletRequest request
    ) {
        ResolvedUrl resolved = shortUrlService.resolveOriginalUrl(shortCode);

        String ipAddress = ClientIpResolver.resolve(request);
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        String country = extractCountry(request);
        clickTrackingService.recordClick(resolved.id(), ipAddress, userAgent, country);

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(resolved.originalUrl()))
                .build();
    }

    private String extractCountry(HttpServletRequest request) {
        String cfCountry = request.getHeader("CF-IPCountry");
        if (cfCountry != null && !cfCountry.isBlank()) {
            return cfCountry.trim();
        }
        String customCountry = request.getHeader("X-Country");
        if (customCountry != null && !customCountry.isBlank()) {
            return customCountry.trim();
        }
        return null;
    }
}
