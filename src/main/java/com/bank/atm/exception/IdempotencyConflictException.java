package com.bank.atm.exception;

/** An idempotency key was reused for a different request, which indicates a client bug. */
public class IdempotencyConflictException extends AtmException {

    public IdempotencyConflictException(String message) {
        super(message);
    }
}
