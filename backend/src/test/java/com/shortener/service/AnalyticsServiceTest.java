package com.shortener.service;

import com.shortener.dto.ShortUrlStatsResponse;
import com.shortener.entity.ShortUrl;
import com.shortener.exception.ShortUrlNotFoundException;
import com.shortener.repository.ClickEventRepository;
import com.shortener.repository.ClickEventRepository.BrowserClickProjection;
import com.shortener.repository.ClickEventRepository.DailyClickProjection;
import com.shortener.repository.ShortUrlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private ShortUrlRepository shortUrlRepository;

    @Mock
    private ClickEventRepository clickEventRepository;

    private AnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        analyticsService = new AnalyticsService(shortUrlRepository, clickEventRepository, "http://localhost:8080/");
    }

    @Test
    void shouldReturnStatsWithDailyAndBrowserBreakdown() throws Exception {
        ShortUrl entity = new ShortUrl(
                "spring-docs",
                "https://docs.spring.io",
                true,
                Instant.parse("2026-11-20T10:00:00Z"),
                null
        );
        entity.setClickCount(12L);
        var idField = ShortUrl.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(entity, 1L);

        DailyClickProjection day1 = mock(DailyClickProjection.class);
        when(day1.getClickDate()).thenReturn("2026-11-25");
        when(day1.getClickCount()).thenReturn(5L);

        DailyClickProjection day2 = mock(DailyClickProjection.class);
        when(day2.getClickDate()).thenReturn("2026-11-26");
        when(day2.getClickCount()).thenReturn(7L);

        BrowserClickProjection chrome = mock(BrowserClickProjection.class);
        when(chrome.getBrowser()).thenReturn("Chrome");
        when(chrome.getClickCount()).thenReturn(8L);

        BrowserClickProjection firefox = mock(BrowserClickProjection.class);
        when(firefox.getBrowser()).thenReturn("Firefox");
        when(firefox.getClickCount()).thenReturn(4L);

        when(shortUrlRepository.findByShortCode("spring-docs")).thenReturn(Optional.of(entity));
        when(clickEventRepository.findDailyClicksByShortUrlId(1L)).thenReturn(List.of(day1, day2));
        when(clickEventRepository.findBrowserBreakdownByShortUrlId(1L)).thenReturn(List.of(chrome, firefox));

        ShortUrlStatsResponse stats = analyticsService.getStats("spring-docs");

        assertThat(stats.id()).isEqualTo(1L);
        assertThat(stats.shortCode()).isEqualTo("spring-docs");
        assertThat(stats.shortUrl()).isEqualTo("http://localhost:8080/spring-docs");
        assertThat(stats.totalClicks()).isEqualTo(12L);
        assertThat(stats.dailyClicks()).hasSize(2);
        assertThat(stats.dailyClicks().get(0).date()).isEqualTo(LocalDate.of(2026, 11, 25));
        assertThat(stats.dailyClicks().get(0).clicks()).isEqualTo(5L);
        assertThat(stats.browserBreakdown()).hasSize(2);
        assertThat(stats.browserBreakdown().get(0).browser()).isEqualTo("Chrome");
        assertThat(stats.browserBreakdown().get(0).clicks()).isEqualTo(8L);
    }

    @Test
    void shouldThrowNotFoundForUnknownShortCode() {
        when(shortUrlRepository.findByShortCode("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analyticsService.getStats("missing"))
                .isInstanceOf(ShortUrlNotFoundException.class);
    }
}
