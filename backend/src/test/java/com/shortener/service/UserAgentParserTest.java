package com.shortener.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserAgentParserTest {

    @Test
    void shouldExtractKnownBrowsers() {
        assertThat(UserAgentParser.extractBrowser("Mozilla/5.0 Chrome/130.0.0.0 Safari/537.36")).isEqualTo("Chrome");
        assertThat(UserAgentParser.extractBrowser("Mozilla/5.0 Chrome/130.0.0.0 Edg/130.0.0.0")).isEqualTo("Edge");
        assertThat(UserAgentParser.extractBrowser("Mozilla/5.0 Firefox/132.0")).isEqualTo("Firefox");
        assertThat(UserAgentParser.extractBrowser("Mozilla/5.0 Macintosh Safari/605.1.15")).isEqualTo("Safari");
        assertThat(UserAgentParser.extractBrowser("curl/8.7.1")).isEqualTo("curl");
        assertThat(UserAgentParser.extractBrowser(null)).isEqualTo("Unknown");
        assertThat(UserAgentParser.extractBrowser("CustomBot/1.0")).isEqualTo("Other");
    }
}
