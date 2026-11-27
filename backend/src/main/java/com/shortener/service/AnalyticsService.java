package com.shortener.service;

import com.shortener.dto.BrowserClickStats;
import com.shortener.dto.DailyClickStats;
import com.shortener.dto.ShortUrlStatsResponse;
import com.shortener.entity.ShortUrl;
import com.shortener.exception.ShortUrlNotFoundException;
import com.shortener.repository.ClickEventRepository;
import com.shortener.repository.ShortUrlRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Szolgáltatás a rövidített URL-ek kattintási statisztikáinak aggregálásához.
 */
@Service
public class AnalyticsService {

    private final ShortUrlRepository shortUrlRepository;
    private final ClickEventRepository clickEventRepository;
    private final String baseUrl;

    public AnalyticsService(
            ShortUrlRepository shortUrlRepository,
            ClickEventRepository clickEventRepository,
            @Value("${app.base-url:http://localhost:8080}") String baseUrl
    ) {
        this.shortUrlRepository = shortUrlRepository;
        this.clickEventRepository = clickEventRepository;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    @Transactional(readOnly = true)
    public ShortUrlStatsResponse getStats(String shortCode) {
        ShortUrl entity = shortUrlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ShortUrlNotFoundException(shortCode));

        List<DailyClickStats> dailyClicks = clickEventRepository.findDailyClicksByShortUrlId(entity.getId())
                .stream()
                .map(row -> new DailyClickStats(LocalDate.parse(row.getClickDate()), row.getClickCount()))
                .toList();

        List<BrowserClickStats> browserBreakdown = clickEventRepository.findBrowserBreakdownByShortUrlId(entity.getId())
                .stream()
                .map(row -> new BrowserClickStats(row.getBrowser(), row.getClickCount()))
                .toList();

        return new ShortUrlStatsResponse(
                entity.getId(),
                entity.getShortCode(),
                baseUrl + "/" + entity.getShortCode(),
                entity.getOriginalUrl(),
                entity.isCustomAlias(),
                entity.getCreatedAt(),
                entity.getExpiresAt(),
                entity.getClickCount(),
                dailyClicks,
                browserBreakdown
        );
    }
}
