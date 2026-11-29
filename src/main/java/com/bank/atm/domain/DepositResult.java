package com.bank.atm.domain;

import java.util.List;

/**
 * Outcome of a deposit.
 *
 * @param repayments debts that were automatically (partly) repaid from the deposited money
 * @param account    the depositor's position afterwards
 */
public record DepositResult(List<Debt> repayments, AccountSummary account) {

    public DepositResult {
        repayments = List.copyOf(repayments);
    }
}
