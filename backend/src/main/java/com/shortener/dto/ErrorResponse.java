package com.shortener.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Egységes API hibaválasz DTO.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}
