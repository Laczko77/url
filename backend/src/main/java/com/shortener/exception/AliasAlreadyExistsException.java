package com.shortener.exception;

/**
 * Akkor dobódik, ha a kért egyedi alias már foglalt.
 */
public class AliasAlreadyExistsException extends RuntimeException {

    public AliasAlreadyExistsException(String alias) {
        super("A(z) '" + alias + "' rövid kód már foglalt.");
    }
}
