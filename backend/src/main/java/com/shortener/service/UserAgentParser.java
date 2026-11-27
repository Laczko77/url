package com.shortener.service;

/**
 * Egyszerű User-Agent elemző a böngésző nevének kinyeréséhez.
 */
public final class UserAgentParser {

    private UserAgentParser() {
    }

    public static String extractBrowser(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown";
        }
        if (userAgent.contains("Edg/") || userAgent.contains("Edge/")) {
            return "Edge";
        }
        if (userAgent.contains("OPR/") || userAgent.contains("Opera")) {
            return "Opera";
        }
        if (userAgent.contains("Chrome/") || userAgent.contains("CriOS/")) {
            return "Chrome";
        }
        if (userAgent.contains("Firefox/") || userAgent.contains("FxiOS/")) {
            return "Firefox";
        }
        if (userAgent.contains("Safari/")) {
            return "Safari";
        }
        if (userAgent.contains("curl/")) {
            return "curl";
        }
        if (userAgent.contains("PostmanRuntime/")) {
            return "Postman";
        }
        return "Other";
    }
}
