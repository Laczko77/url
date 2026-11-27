package com.shortener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortener.entity.ShortUrl;
import com.shortener.repository.ClickEventRepository;
import com.shortener.repository.ShortUrlRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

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
class ShortUrlIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @Autowired
    private ClickEventRepository clickEventRepository;

    @Test
    void shouldLoadSeedDataOrderedByClickCountDesc() throws Exception {
        mockMvc.perform(get("/api/urls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$[0].shortCode").value("spring-docs"))
                .andExpect(jsonPath("$[0].clickCount").value(12));
    }

    @Test
    void shouldCreateShortUrlRedirectAndRecordClickAsynchronously() throws Exception {
        String body = """
                {
                  "originalUrl": "https://docs.spring.io/spring-framework/reference/"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortCode").isNotEmpty())
                .andExpect(jsonPath("$.customAlias").value(false))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String shortCode = createdJson.get("shortCode").asText();
        long shortUrlId = createdJson.get("id").asLong();

        mockMvc.perform(get("/" + shortCode)
                        .header("User-Agent", "Mozilla/5.0 Chrome/130.0.0.0 Safari/537.36")
                        .header("X-Forwarded-For", "203.0.113.10"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://docs.spring.io/spring-framework/reference/"));

        awaitClickRecorded(shortUrlId, 1L);

        ShortUrl updated = shortUrlRepository.findById(shortUrlId).orElseThrow();
        assertThat(updated.getClickCount()).isEqualTo(1L);
        assertThat(clickEventRepository.countByShortUrlId(shortUrlId)).isEqualTo(1L);

        mockMvc.perform(delete("/api/urls/" + shortCode))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/" + shortCode))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnConflictOnDuplicateCustomAliasAndGoneWhenExpired() throws Exception {
        String alias = "custom-test-link";
        String pastExpiration = Instant.now().minus(5, ChronoUnit.MINUTES).toString();
        String body = """
                {
                  "originalUrl": "https://example.org",
                  "customAlias": "%s",
                  "expiresAt": "%s"
                }
                """.formatted(alias, pastExpiration);

        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customAlias").value(true));

        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/" + alias))
                .andExpect(status().isGone());
    }

    private void awaitClickRecorded(long shortUrlId, long expectedCount) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000L;
        while (System.currentTimeMillis() < deadline) {
            if (clickEventRepository.countByShortUrlId(shortUrlId) >= expectedCount
                    && shortUrlRepository.findById(shortUrlId).map(ShortUrl::getClickCount).orElse(0L) >= expectedCount) {
                return;
            }
            Thread.sleep(50L);
        }
        assertThat(clickEventRepository.countByShortUrlId(shortUrlId)).isGreaterThanOrEqualTo(expectedCount);
    }
}
