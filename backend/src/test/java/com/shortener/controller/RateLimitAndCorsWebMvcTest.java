package com.shortener.controller;

import com.shortener.config.CorsConfig;
import com.shortener.config.RateLimitFilter;
import com.shortener.dto.ShortUrlResponse;
import com.shortener.service.AnalyticsService;
import com.shortener.service.RateLimiterService;
import com.shortener.service.ShortUrlService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShortUrlController.class)
@Import({RateLimiterService.class, RateLimitFilter.class, CorsConfig.class})
@TestPropertySource(properties = {
        "app.rate-limit.max-requests=2",
        "app.rate-limit.window-seconds=60",
        "app.cors.allowed-origins=http://localhost:5173"
})
class RateLimitAndCorsWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ShortUrlService shortUrlService;

    @MockitoBean
    private AnalyticsService analyticsService;

    @Test
    void shouldReturn429WithRetryAfterWhenPostRateLimitExceeded() throws Exception {
        ShortUrlResponse stubResponse = new ShortUrlResponse(
                1L,
                "q0U",
                "http://localhost:8080/q0U",
                "https://example.com",
                false,
                Instant.now(),
                null,
                0L
        );
        when(shortUrlService.createShortUrl(any())).thenReturn(stubResponse);
        when(shortUrlService.getAllShortUrls()).thenReturn(List.of(stubResponse));

        String payload = """
                {
                  "originalUrl": "https://example.com"
                }
                """;

        // 1st and 2nd requests succeed
        mockMvc.perform(post("/api/urls")
                        .header("X-Forwarded-For", "203.0.113.50")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-RateLimit-Limit", "2"))
                .andExpect(header().string("X-RateLimit-Remaining", "1"));

        mockMvc.perform(post("/api/urls")
                        .header("X-Forwarded-For", "203.0.113.50")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-RateLimit-Remaining", "0"));

        // 3rd request from same IP is blocked with 429 and Retry-After
        mockMvc.perform(post("/api/urls")
                        .header("Origin", "http://localhost:5173")
                        .header("X-Forwarded-For", "203.0.113.50")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"))
                .andExpect(jsonPath("$.status").value(429));

        // Different IP is unaffected
        mockMvc.perform(post("/api/urls")
                        .header("X-Forwarded-For", "203.0.113.51")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        // GET /api/urls is not rate-limited even for the blocked IP
        mockMvc.perform(get("/api/urls")
                        .header("X-Forwarded-For", "203.0.113.50"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAllowCorsPreflightFromConfiguredFrontendOrigin() throws Exception {
        mockMvc.perform(options("/api/urls")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }
}
