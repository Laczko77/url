package com.shortener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AnalyticsAndRedisIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Test
    void shouldRecordStatsCacheRedirectInRedisAndEvictOnDelete() throws Exception {
        String body = """
                {
                  "originalUrl": "https://spring.io/projects/spring-boot"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/urls")
                        .header("X-Forwarded-For", "198.51.100.77")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String shortCode = created.get("shortCode").asText();
        String cacheKey = "short_url:" + shortCode;

        assertThat(stringRedisTemplate.hasKey(cacheKey)).isFalse();

        // First redirect: DB lookup -> populates Redis cache + async click event
        mockMvc.perform(get("/" + shortCode)
                        .header("User-Agent", "Mozilla/5.0 Chrome/130.0.0.0 Safari/537.36")
                        .header("X-Forwarded-For", "198.51.100.77"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://spring.io/projects/spring-boot"));

        assertThat(stringRedisTemplate.hasKey(cacheKey)).isTrue();

        // Second redirect: served from Redis cache + async click event
        mockMvc.perform(get("/" + shortCode)
                        .header("User-Agent", "Mozilla/5.0 Firefox/132.0")
                        .header("X-Forwarded-For", "198.51.100.78"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://spring.io/projects/spring-boot"));

        // Verify async clicks appear in GET /api/urls/{shortCode}/stats
        Awaitility.await()
                .atMost(Duration.ofSeconds(5))
                .pollInterval(Duration.ofMillis(50))
                .untilAsserted(() -> mockMvc.perform(get("/api/urls/" + shortCode + "/stats"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.shortCode").value(shortCode))
                        .andExpect(jsonPath("$.totalClicks").value(2))
                        .andExpect(jsonPath("$.dailyClicks[0].clicks").value(2))
                        .andExpect(jsonPath("$.browserBreakdown.length()").value(2)));

        // Delete link and verify immediate Redis cache eviction and 404 on redirect & stats
        mockMvc.perform(delete("/api/urls/" + shortCode))
                .andExpect(status().isNoContent());

        assertThat(stringRedisTemplate.hasKey(cacheKey)).isFalse();

        mockMvc.perform(get("/" + shortCode))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/urls/" + shortCode + "/stats"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldExposeSeededStatsAndOpenApiDocs() throws Exception {
        mockMvc.perform(get("/api/urls/spring-docs/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortCode").value("spring-docs"))
                .andExpect(jsonPath("$.totalClicks").value(12))
                .andExpect(jsonPath("$.dailyClicks").isArray())
                .andExpect(jsonPath("$.dailyClicks").isNotEmpty())
                .andExpect(jsonPath("$.browserBreakdown").isArray())
                .andExpect(jsonPath("$.browserBreakdown").isNotEmpty());

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("URL Shortener API"))
                .andExpect(jsonPath("$.paths['/api/urls/{shortCode}/stats'].get").exists());
    }
}
