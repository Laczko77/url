package com.shortener.controller;

import com.shortener.dto.CreateShortUrlRequest;
import com.shortener.dto.ErrorResponse;
import com.shortener.dto.ShortUrlResponse;
import com.shortener.dto.ShortUrlStatsResponse;
import com.shortener.service.AnalyticsService;
import com.shortener.service.ShortUrlService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * REST végpontok a rövid URL-ek létrehozásához, listázásához, statisztikájához és törléséhez.
 */
@RestController
@RequestMapping("/api/urls")
@Tag(name = "Short URLs", description = "Rövidített URL-ek kezelése és kattintási statisztikák")
public class ShortUrlController {

    private final ShortUrlService shortUrlService;
    private final AnalyticsService analyticsService;

    public ShortUrlController(ShortUrlService shortUrlService, AnalyticsService analyticsService) {
        this.shortUrlService = shortUrlService;
        this.analyticsService = analyticsService;
    }

    @PostMapping
    @Operation(
            summary = "Új rövid URL létrehozása",
            description = "Létrehoz egy Base62 alapú vagy egyedi aliasszal ellátott rövid URL-t. IP-alapon rate limitelt végpont."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Rövid URL sikeresen létrehozva",
                    content = @Content(schema = @Schema(implementation = ShortUrlResponse.class))),
            @ApiResponse(responseCode = "400", description = "Érvénytelen URL vagy alias formátum",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Az egyedi alias már foglalt",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit túllépve",
                    headers = @Header(name = "Retry-After", description = "Várakozási idő másodpercben"),
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ShortUrlResponse> createShortUrl(@Valid @RequestBody CreateShortUrlRequest request) {
        ShortUrlResponse created = shortUrlService.createShortUrl(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{shortCode}")
                .buildAndExpand(created.shortCode())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(
            summary = "Rövid URL-ek listázása",
            description = "Visszaadja az összes rövid URL-t kattintásszám szerint csökkenő sorrendben."
    )
    @ApiResponse(responseCode = "200", description = "Linkek listája",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = ShortUrlResponse.class))))
    public ResponseEntity<List<ShortUrlResponse>> getAllShortUrls() {
        return ResponseEntity.ok(shortUrlService.getAllShortUrls());
    }

    @GetMapping("/{shortCode}/stats")
    @Operation(
            summary = "Részletes statisztika lekérdezése",
            description = "Visszaadja a kiválasztott rövid link összes kattintását, napi bontását és böngésző szerinti megoszlását."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statisztikai adatok sikeresen lekérdezve",
                    content = @Content(schema = @Schema(implementation = ShortUrlStatsResponse.class))),
            @ApiResponse(responseCode = "404", description = "A megadott rövid kód nem található",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ShortUrlStatsResponse> getStats(
            @Parameter(description = "Rövid kód vagy egyedi alias", example = "spring-docs")
            @PathVariable String shortCode
    ) {
        return ResponseEntity.ok(analyticsService.getStats(shortCode));
    }

    @DeleteMapping("/{shortCode}")
    @Operation(
            summary = "Rövid URL törlése",
            description = "Törli a linket a hozzá tartozó kattintásokkal együtt, és invalidálja a Redis cache-t."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Rövid URL sikeresen törölve"),
            @ApiResponse(responseCode = "404", description = "A megadott rövid kód nem található",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<Void> deleteShortUrl(
            @Parameter(description = "Rövid kód vagy egyedi alias", example = "spring-docs")
            @PathVariable String shortCode
    ) {
        shortUrlService.deleteShortUrl(shortCode);
        return ResponseEntity.noContent().build();
    }
}
