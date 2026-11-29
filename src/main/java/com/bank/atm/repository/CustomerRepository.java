package com.bank.atm.repository;

import com.bank.atm.domain.Customer;

import java.util.Optional;

/**
 * Storage abstraction for customers, so the in-memory implementation can later be replaced
 * by a persistent one without touching the domain logic.
 */
public interface CustomerRepository {

    /** Looks a customer up by name, case-insensitively. */
    Optional<Customer> findByName(String name);

    Customer save(Customer customer);
}
