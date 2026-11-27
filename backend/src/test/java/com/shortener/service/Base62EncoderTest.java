package com.shortener.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Base62EncoderTest {

    private final Base62Encoder encoder = new Base62Encoder();

    @ParameterizedTest
    @ValueSource(longs = {0L, 1L, 9L, 10L, 61L, 62L, 3843L, 100_000L, 999_999_999L, Long.MAX_VALUE})
    void shouldEncodeAndDecodeBijectively(long input) {
        String encoded = encoder.encode(input);
        long decoded = encoder.decode(encoded);

        assertThat(encoded).matches("^[0-9a-zA-Z]+$");
        assertThat(decoded).isEqualTo(input);
    }

    @Test
    void shouldRejectNegativeValues() {
        assertThatThrownBy(() -> encoder.encode(-1L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "abc-123", "abc_def", "árvíz"})
    void shouldRejectInvalidShortCodes(String invalidCode) {
        assertThatThrownBy(() -> encoder.decode(invalidCode))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullShortCode() {
        assertThatThrownBy(() -> encoder.decode(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
