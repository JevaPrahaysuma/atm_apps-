package com.bank.atm.domain;

import com.bank.atm.exception.IdempotencyConflictException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Remembers the outcome of operations by idempotency key, so a retried request returns the
 * original result instead of being applied a second time.
 *
 * <ul>
 *     <li>Same key, same request: the stored result is returned and nothing is executed.</li>
 *     <li>Same key, different request: rejected with {@link IdempotencyConflictException}.</li>
 *     <li>Failed operations are <em>not</em> stored: they changed nothing, so a retry runs
 *         again (e.g. a withdrawal refused for insufficient funds may succeed after a deposit).</li>
 * </ul>
 *
 * <p>Only the most recent {@code capacity} keys are kept, so memory stays bounded. In a real
 * system this would be a persistent table with a retention period that is longer than any
 * client's retry window.
 *
 * <p>Not thread-safe on its own: the caller ({@link Bank}) serialises access.
 */
final class IdempotencyRegistry {

    private record Outcome(Object request, Object result) {
    }

    private final Map<IdempotencyKey, Outcome> entries;

    IdempotencyRegistry(int capacity) {
        this.entries = new LinkedHashMap<>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<IdempotencyKey, Outcome> eldest) {
                return size() > capacity;
            }
        };
    }

    /**
     * @param request a value object describing the request; compared with {@code equals} on replay
     */
    <T> T execute(IdempotencyKey key, Object request, Class<T> resultType, Supplier<T> operation) {
        Outcome previous = entries.get(key);
        if (previous != null) {
            if (!previous.request().equals(request)) {
                throw new IdempotencyConflictException(
                        "Idempotency key '" + key.value() + "' was already used for a different request");
            }
            return resultType.cast(previous.result());
        }
        T result = operation.get();
        entries.put(key, new Outcome(request, result));
        return result;
    }
}
