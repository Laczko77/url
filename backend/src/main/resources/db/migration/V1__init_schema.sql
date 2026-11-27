CREATE SEQUENCE IF NOT EXISTS short_code_seq START WITH 100000 INCREMENT BY 1;

CREATE TABLE short_urls (
    id BIGSERIAL PRIMARY KEY,
    short_code VARCHAR(32) NOT NULL,
    original_url TEXT NOT NULL,
    custom_alias BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ,
    click_count BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX idx_short_urls_code ON short_urls(short_code);

CREATE TABLE click_events (
    id BIGSERIAL PRIMARY KEY,
    short_url_id BIGINT NOT NULL REFERENCES short_urls(id) ON DELETE CASCADE,
    clicked_at TIMESTAMPTZ NOT NULL,
    ip_address VARCHAR(45),
    user_agent VARCHAR(512),
    browser VARCHAR(64),
    country VARCHAR(64)
);

CREATE INDEX idx_click_events_url_date ON click_events(short_url_id, clicked_at);
