package com.bank.atm.session;

import com.bank.atm.domain.Customer;
import com.bank.atm.exception.SessionException;

import java.util.Objects;
import java.util.Optional;

/** Tracks which customer, if any, is currently using the ATM. */
public final class AtmSession {

    private Customer current;

    public Optional<Customer> currentCustomer() {
        return Optional.ofNullable(current);
    }

    /** @throws SessionException if nobody is logged in */
    public Customer requireCustomer() {
        if (current == null) {
            throw new SessionException("You are not logged in. Use 'login [name]' first");
        }
        return current;
    }

    /** @throws SessionException if a customer is already logged in */
    public void requireLoggedOut() {
        if (current != null) {
            throw new SessionException(
                    "You are already logged in as " + current.name() + ". Please logout first");
        }
    }

    /** @throws SessionException if a customer is already logged in */
    public void login(Customer customer) {
        Objects.requireNonNull(customer);
        requireLoggedOut();
        current = customer;
    }

    /** @return the customer who was logged out */
    public Customer logout() {
        Customer customer = requireCustomer();
        current = null;
        return customer;
    }
}
