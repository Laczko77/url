package com.shortener.exception;

/**
 * Akkor dobódik, ha a megadott URL formátuma vagy protokollja érvénytelen.
 */
public class InvalidUrlException extends RuntimeException {

    public InvalidUrlException(String message) {
        super(message);
    }
}
