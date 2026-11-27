package com.shortener.service;

import com.shortener.entity.ClickEvent;
import com.shortener.repository.ClickEventRepository;
import com.shortener.repository.ShortUrlRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Kattintási események aszinkron rögzítése, hogy az átirányítás válaszideje ne nőjön.
 */
@Service
public class ClickTrackingService {

    private static final Logger log = LoggerFactory.getLogger(ClickTrackingService.class);

    private final ClickEventRepository clickEventRepository;
    private final ShortUrlRepository shortUrlRepository;

    public ClickTrackingService(ClickEventRepository clickEventRepository, ShortUrlRepository shortUrlRepository) {
        this.clickEventRepository = clickEventRepository;
        this.shortUrlRepository = shortUrlRepository;
    }

    @Async("clickTrackingExecutor")
    @Transactional
    public void recordClick(Long shortUrlId, String ipAddress, String userAgent, String country) {
        try {
            shortUrlRepository.findById(shortUrlId).ifPresent(shortUrl -> {
                String browser = UserAgentParser.extractBrowser(userAgent);
                ClickEvent event = new ClickEvent(
                        shortUrl,
                        Instant.now(),
                        truncate(ipAddress, 45),
                        truncate(userAgent, 512),
                        truncate(browser, 64),
                        truncate(country, 64)
                );
                clickEventRepository.save(event);
                shortUrlRepository.incrementClickCount(shortUrlId);
            });
        } catch (Exception ex) {
            log.warn("Nem sikerült rögzíteni a kattintást a(z) {} azonosítójú linkhez", shortUrlId, ex);
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
