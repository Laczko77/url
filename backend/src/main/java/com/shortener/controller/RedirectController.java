package com.shortener.controller;

import com.shortener.dto.ResolvedUrl;
import com.shortener.service.ClickTrackingService;
import com.shortener.service.ShortUrlService;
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
public class RedirectController {

    private final ShortUrlService shortUrlService;
    private final ClickTrackingService clickTrackingService;

    public RedirectController(ShortUrlService shortUrlService, ClickTrackingService clickTrackingService) {
        this.shortUrlService = shortUrlService;
        this.clickTrackingService = clickTrackingService;
    }

    @GetMapping("/{shortCode:[a-zA-Z0-9-]+}")
    public ResponseEntity<Void> redirect(@PathVariable String shortCode, HttpServletRequest request) {
        ResolvedUrl resolved = shortUrlService.resolveOriginalUrl(shortCode);

        String ipAddress = extractClientIp(request);
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        String country = extractCountry(request);
        clickTrackingService.recordClick(resolved.id(), ipAddress, userAgent, country);

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(resolved.originalUrl()))
                .build();
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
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
