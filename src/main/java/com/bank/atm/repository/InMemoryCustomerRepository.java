package com.bank.atm.repository;

import com.bank.atm.domain.Customer;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Volatile repository: every application start begins with no customers, as required. */
public final class InMemoryCustomerRepository implements CustomerRepository {

    private final Map<String, Customer> customersById = new HashMap<>();

    @Override
    public Optional<Customer> findByName(String name) {
        return Optional.ofNullable(customersById.get(Customer.idOf(name)));
    }

    @Override
    public Customer save(Customer customer) {
        customersById.put(customer.id(), customer);
        return customer;
    }
}
