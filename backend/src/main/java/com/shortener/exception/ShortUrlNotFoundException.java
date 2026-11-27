package com.shortener.exception;

/**
 * Akkor dobódik, ha a kért rövid kód nem található.
 */
public class ShortUrlNotFoundException extends RuntimeException {

    public ShortUrlNotFoundException(String shortCode) {
        super("A(z) '" + shortCode + "' rövid link nem található.");
    }
}
