package com.bank.atm.domain;

/**
 * Client-chosen identifier of one business intent (e.g. "this withdrawal at this ATM").
 *
 * <p>A client that is unsure whether a request was applied, typically after a timeout,
 * retries with the <em>same</em> key. The bank then applies the operation at most once.
 */
public record IdempotencyKey(String value) {

    private static final int MAX_LENGTH = 64;

    public IdempotencyKey {
        if (value == null || value.isBlank() || value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Idempotency key must be 1-" + MAX_LENGTH + " non-blank characters: " + value);
        }
    }
}
