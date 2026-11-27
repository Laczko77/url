INSERT INTO short_urls (short_code, original_url, custom_alias, created_at, expires_at, click_count)
VALUES
    ('spring-docs', 'https://docs.spring.io/spring-boot/index.html', TRUE, NOW() - INTERVAL '7 days', NULL, 12),
    ('react-guide', 'https://react.dev/learn', TRUE, NOW() - INTERVAL '6 days', NULL, 9),
    ('pg-indexes', 'https://www.postgresql.org/docs/16/indexes.html', TRUE, NOW() - INTERVAL '5 days', NULL, 7),
    ('q0U', 'https://martinfowler.com/articles/patterns-of-distributed-systems/', FALSE, NOW() - INTERVAL '4 days', NOW() + INTERVAL '30 days', 6),
    ('q0V', 'https://redis.io/docs/latest/', FALSE, NOW() - INTERVAL '3 days', NULL, 4);

-- Seed click events distributed across the last 7 days
INSERT INTO click_events (short_url_id, clicked_at, ip_address, user_agent, browser, country)
SELECT id, NOW() - (offset_hours || ' hours')::INTERVAL, ip, ua, browser, country
FROM short_urls,
(VALUES
    (160, '192.168.1.10', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'HU'),
    (145, '192.168.1.11', 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) Safari/605.1.15', 'Safari', 'HU'),
    (132, '10.0.0.5', 'Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0', 'Firefox', 'DE'),
    (118, '10.0.0.8', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Edg/130.0.0.0', 'Edge', 'HU'),
    (102, '172.16.0.3', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'US'),
    (90,  '172.16.0.4', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'HU'),
    (74,  '192.168.1.22', 'Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0', 'Firefox', 'GB'),
    (55,  '192.168.1.30', 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) Safari/605.1.15', 'Safari', 'DE'),
    (42,  '10.0.0.12', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'HU'),
    (28,  '10.0.0.15', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Edg/130.0.0.0', 'Edge', 'HU'),
    (14,  '172.16.0.9', 'curl/8.7.1', 'curl', 'NL'),
    (4,   '192.168.1.40', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'HU')
) AS clicks(offset_hours, ip, ua, browser, country)
WHERE short_urls.short_code = 'spring-docs';

INSERT INTO click_events (short_url_id, clicked_at, ip_address, user_agent, browser, country)
SELECT id, NOW() - (offset_hours || ' hours')::INTERVAL, ip, ua, browser, country
FROM short_urls,
(VALUES
    (138, '192.168.1.50', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'HU'),
    (120, '10.0.0.21', 'Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0', 'Firefox', 'US'),
    (96,  '10.0.0.22', 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) Safari/605.1.15', 'Safari', 'HU'),
    (72,  '172.16.0.11', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'DE'),
    (50,  '192.168.1.51', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Edg/130.0.0.0', 'Edge', 'HU'),
    (36,  '192.168.1.52', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'HU'),
    (22,  '10.0.0.25', 'Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0', 'Firefox', 'GB'),
    (10,  '10.0.0.28', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'HU'),
    (2,   '172.16.0.15', 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) Safari/605.1.15', 'Safari', 'HU')
) AS clicks(offset_hours, ip, ua, browser, country)
WHERE short_urls.short_code = 'react-guide';

INSERT INTO click_events (short_url_id, clicked_at, ip_address, user_agent, browser, country)
SELECT id, NOW() - (offset_hours || ' hours')::INTERVAL, ip, ua, browser, country
FROM short_urls,
(VALUES
    (112, '192.168.2.10', 'Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0', 'Firefox', 'HU'),
    (95,  '192.168.2.11', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'DE'),
    (70,  '10.0.1.5', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'HU'),
    (48,  '10.0.1.8', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Edg/130.0.0.0', 'Edge', 'US'),
    (30,  '172.16.1.3', 'curl/8.7.1', 'curl', 'HU'),
    (18,  '172.16.1.4', 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) Safari/605.1.15', 'Safari', 'HU'),
    (6,   '192.168.2.20', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'NL')
) AS clicks(offset_hours, ip, ua, browser, country)
WHERE short_urls.short_code = 'pg-indexes';

INSERT INTO click_events (short_url_id, clicked_at, ip_address, user_agent, browser, country)
SELECT id, NOW() - (offset_hours || ' hours')::INTERVAL, ip, ua, browser, country
FROM short_urls,
(VALUES
    (88, '192.168.3.10', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'HU'),
    (64, '192.168.3.11', 'Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0', 'Firefox', 'DE'),
    (44, '10.0.2.5', 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) Safari/605.1.15', 'Safari', 'HU'),
    (26, '10.0.2.8', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'GB'),
    (12, '172.16.2.3', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Edg/130.0.0.0', 'Edge', 'HU'),
    (3,  '172.16.2.4', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'US')
) AS clicks(offset_hours, ip, ua, browser, country)
WHERE short_urls.short_code = 'q0U';

INSERT INTO click_events (short_url_id, clicked_at, ip_address, user_agent, browser, country)
SELECT id, NOW() - (offset_hours || ' hours')::INTERVAL, ip, ua, browser, country
FROM short_urls,
(VALUES
    (60, '192.168.4.10', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'HU'),
    (40, '192.168.4.11', 'Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0', 'Firefox', 'HU'),
    (16, '10.0.3.5', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/130.0.0.0 Safari/537.36', 'Chrome', 'DE'),
    (5,  '10.0.3.8', 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) Safari/605.1.15', 'Safari', 'US')
) AS clicks(offset_hours, ip, ua, browser, country)
WHERE short_urls.short_code = 'q0V';
