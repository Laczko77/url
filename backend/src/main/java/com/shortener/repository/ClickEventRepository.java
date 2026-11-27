package com.shortener.repository;

import com.shortener.entity.ClickEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * JPA repository a kattintási események kezeléséhez és statisztikai aggregálásához.
 */
public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    long countByShortUrlId(Long shortUrlId);

    @Query(value = """
            SELECT TO_CHAR(DATE(clicked_at AT TIME ZONE 'UTC'), 'YYYY-MM-DD') AS clickDate,
                   COUNT(*) AS clickCount
            FROM click_events
            WHERE short_url_id = :shortUrlId
            GROUP BY DATE(clicked_at AT TIME ZONE 'UTC')
            ORDER BY DATE(clicked_at AT TIME ZONE 'UTC') ASC
            """, nativeQuery = true)
    List<DailyClickProjection> findDailyClicksByShortUrlId(@Param("shortUrlId") Long shortUrlId);

    @Query(value = """
            SELECT COALESCE(NULLIF(TRIM(browser), ''), 'Unknown') AS browser,
                   COUNT(*) AS clickCount
            FROM click_events
            WHERE short_url_id = :shortUrlId
            GROUP BY COALESCE(NULLIF(TRIM(browser), ''), 'Unknown')
            ORDER BY clickCount DESC, browser ASC
            """, nativeQuery = true)
    List<BrowserClickProjection> findBrowserBreakdownByShortUrlId(@Param("shortUrlId") Long shortUrlId);

    interface DailyClickProjection {
        String getClickDate();

        long getClickCount();
    }

    interface BrowserClickProjection {
        String getBrowser();

        long getClickCount();
    }
}
