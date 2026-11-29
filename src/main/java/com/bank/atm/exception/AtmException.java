package com.bank.atm.exception;

/**
 * Base type for every expected, user-facing failure. The CLI shows its message to the user and
 * keeps running; any other exception is treated as an unexpected internal error.
 */
public abstract class AtmException extends RuntimeException {

    protected AtmException(String message) {
        super(message);
    }
}
