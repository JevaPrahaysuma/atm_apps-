package com.bank.atm.domain;

import com.bank.atm.exception.InvalidAmountException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable, non-negative monetary amount with cent precision.
 *
 * <p>{@link BigDecimal} is used instead of {@code double} so that arithmetic is exact,
 * which is a hard requirement for anything that represents money.
 */
public final class Money implements Comparable<Money> {

    private static final int SCALE = 2;

    /** Up to 15 integer digits and at most 2 decimals; no signs, exponents or separators. */
    private static final Pattern AMOUNT_FORMAT = Pattern.compile("\\d{1,15}(\\.\\d{1,2})?");

    public static final Money ZERO = new Money(BigDecimal.ZERO);

    private final BigDecimal amount;

    private Money(BigDecimal amount) {
        this.amount = amount.setScale(SCALE, RoundingMode.UNNECESSARY);
    }

    public static Money of(long dollars) {
        if (dollars < 0) {
            throw new IllegalArgumentException("Money cannot be negative: " + dollars);
        }
        return new Money(BigDecimal.valueOf(dollars));
    }

    public static Money of(String amount) {
        return new Money(new BigDecimal(amount));
    }

    /**
     * Parses user input into a strictly positive amount.
     *
     * @throws InvalidAmountException if the input is not a positive number with at most two decimals
     */
    public static Money parsePositive(String raw) {
        if (raw == null || !AMOUNT_FORMAT.matcher(raw).matches()) {
            throw new InvalidAmountException(
                    "Invalid amount '" + raw + "'. Use a positive number with at most 2 decimals, e.g. 100 or 12.50");
        }
        Money money = new Money(new BigDecimal(raw));
        if (money.isZero()) {
            throw new InvalidAmountException("Amount must be greater than zero");
        }
        return money;
    }

    public Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    /**
     * @throws IllegalStateException if the result would be negative; callers must check first
     */
    public Money minus(Money other) {
        BigDecimal result = amount.subtract(other.amount);
        if (result.signum() < 0) {
            throw new IllegalStateException("Money cannot be negative: " + this + " - " + other);
        }
        return new Money(result);
    }

    public Money min(Money other) {
        return compareTo(other) <= 0 ? this : other;
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    public boolean isGreaterThan(Money other) {
        return compareTo(other) > 0;
    }

    @Override
    public int compareTo(Money other) {
        return amount.compareTo(other.amount);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Money other && amount.compareTo(other.amount) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount.stripTrailingZeros());
    }

    /** Whole amounts are shown without decimals ({@code $100}); others with cents ({@code $10.50}). */
    @Override
    public String toString() {
        BigDecimal display = amount.stripTrailingZeros().scale() <= 0
                ? amount.setScale(0, RoundingMode.UNNECESSARY)
                : amount;
        return "$" + display.toPlainString();
    }
}
