package com.shortener.service;

import org.springframework.stereotype.Component;

/**
 * Base62 (0-9, a-z, A-Z) kódoló és dekódoló rövid URL kódok generálásához.
 */
@Component
public class Base62Encoder {

    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int BASE = ALPHABET.length();

    public String encode(long value) {
        if (value < 0) {
            throw new IllegalArgumentException("A Base62 kódoláshoz nemnegatív szám szükséges.");
        }
        if (value == 0) {
            return String.valueOf(ALPHABET.charAt(0));
        }

        StringBuilder encoded = new StringBuilder();
        long remaining = value;
        while (remaining > 0) {
            int remainder = (int) (remaining % BASE);
            encoded.append(ALPHABET.charAt(remainder));
            remaining /= BASE;
        }
        return encoded.reverse().toString();
    }

    public long decode(String shortCode) {
        if (shortCode == null || shortCode.isBlank()) {
            throw new IllegalArgumentException("A rövid kód nem lehet üres.");
        }

        long decoded = 0L;
        for (int i = 0; i < shortCode.length(); i++) {
            char ch = shortCode.charAt(i);
            int index = ALPHABET.indexOf(ch);
            if (index < 0) {
                throw new IllegalArgumentException("Érvénytelen Base62 karakter: '" + ch + "'");
            }
            decoded = Math.addExact(Math.multiplyExact(decoded, (long) BASE), index);
        }
        return decoded;
    }
}
