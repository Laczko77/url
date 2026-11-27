package com.shortener.exception;

/**
 * Akkor dobódik, ha a rövid link lejárati ideje már elmúlt.
 */
public class ShortUrlExpiredException extends RuntimeException {

    public ShortUrlExpiredException(String shortCode) {
        super("A(z) '" + shortCode + "' rövid link lejárt.");
    }
}
