package com.bank.atm.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Records outstanding debts between customers.
 *
 * <p>Insertion order is preserved so that debts are repaid first-in-first-out: the creditor who
 * has been waiting the longest is paid first. A debt that is fully repaid is removed, so a new
 * debt to the same creditor joins the back of the queue.
 */
final class DebtLedger {

    private record Key(Customer debtor, Customer creditor) {
    }

    private final Map<Key, Money> debts = new LinkedHashMap<>();

    Money owed(Customer debtor, Customer creditor) {
        return debts.getOrDefault(new Key(debtor, creditor), Money.ZERO);
    }

    void increase(Customer debtor, Customer creditor, Money amount) {
        if (amount.isPositive()) {
            debts.merge(new Key(debtor, creditor), amount, Money::plus);
        }
    }

    /**
     * @throws IllegalStateException if more than the outstanding amount is reduced
     */
    void reduce(Customer debtor, Customer creditor, Money amount) {
        if (amount.isZero()) {
            return;
        }
        Key key = new Key(debtor, creditor);
        Money remaining = owed(debtor, creditor).minus(amount);
        if (remaining.isZero()) {
            debts.remove(key);
        } else {
            debts.put(key, remaining);
        }
    }

    /** Debts the customer owes to others, oldest first. */
    List<Debt> debtsOf(Customer debtor) {
        return debts.entrySet().stream()
                .filter(e -> e.getKey().debtor().equals(debtor))
                .map(e -> new Debt(e.getKey().debtor(), e.getKey().creditor(), e.getValue()))
                .toList();
    }

    /** Debts others owe to the customer, oldest first. */
    List<Debt> creditsOf(Customer creditor) {
        return debts.entrySet().stream()
                .filter(e -> e.getKey().creditor().equals(creditor))
                .map(e -> new Debt(e.getKey().debtor(), e.getKey().creditor(), e.getValue()))
                .toList();
    }
}
