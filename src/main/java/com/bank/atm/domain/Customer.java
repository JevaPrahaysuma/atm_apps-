package com.bank.atm.domain;

import com.bank.atm.exception.InsufficientFundsException;
import com.bank.atm.exception.InvalidCustomerNameException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * A bank customer and their account balance.
 *
 * <p>Identity is the case-insensitive name ({@link #id()}), so {@code alice} and {@code Alice}
 * refer to the same customer. The name as first registered is kept for display.
 */
public final class Customer {

    private static final int MAX_NAME_LENGTH = 32;
    private static final Pattern NAME_FORMAT =
            Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N}_.'-]{0," + (MAX_NAME_LENGTH - 1) + "}");

    private final String name;
    private Money balance = Money.ZERO;

    public Customer(String name) {
        validateName(name);
        this.name = name;
    }

    public static void validateName(String name) {
        if (name == null || !NAME_FORMAT.matcher(name).matches()) {
            throw new InvalidCustomerNameException(
                    "Invalid name '" + name + "'. Use 1-" + MAX_NAME_LENGTH
                            + " letters or digits (may also contain _ . ' -)");
        }
    }

    public static String idOf(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    public String id() {
        return idOf(name);
    }

    public String name() {
        return name;
    }

    public Money balance() {
        return balance;
    }

    void credit(Money amount) {
        balance = balance.plus(amount);
    }

    void debit(Money amount) {
        if (amount.isGreaterThan(balance)) {
            throw new InsufficientFundsException(
                    "Insufficient funds: cannot withdraw " + amount + ", your balance is " + balance);
        }
        balance = balance.minus(amount);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Customer other && id().equals(other.id());
    }

    @Override
    public int hashCode() {
        return id().hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
