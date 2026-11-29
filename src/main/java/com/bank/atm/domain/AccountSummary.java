package com.bank.atm.domain;

import java.util.List;

/**
 * Snapshot of a customer's position after an operation.
 *
 * @param balance  money available in the account
 * @param owedTo   debts this customer owes to others
 * @param owedFrom debts others owe to this customer
 */
public record AccountSummary(Money balance, List<Debt> owedTo, List<Debt> owedFrom) {

    public AccountSummary {
        owedTo = List.copyOf(owedTo);
        owedFrom = List.copyOf(owedFrom);
    }
}
