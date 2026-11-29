package com.bank.atm.domain;

import com.bank.atm.exception.CustomerNotFoundException;
import com.bank.atm.exception.InvalidTransferException;
import com.bank.atm.repository.CustomerRepository;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Domain service holding all money-moving rules.
 *
 * <p>Invariant: <em>a customer who owes money has a zero balance</em>. Whenever a customer's
 * balance increases (deposit or incoming transfer) their debts are settled first, oldest first.
 *
 * <p>Every public operation is {@code synchronized} so that each one is atomic, which keeps the
 * bank consistent should it ever be shared by several ATM sessions.
 *
 * <p>Money-moving operations come in two flavours. Without a key, every call is a new operation,
 * which is right for the interactive CLI where typing a command twice means doing it twice. With an
 * {@link IdempotencyKey}, retries of the same request are applied at most once, which is what a
 * remote client (ATM hardware, mobile app) needs when a response is lost and it has to retry.
 */
public final class Bank {

    /** How many recent idempotency keys are remembered. */
    static final int IDEMPOTENCY_CAPACITY = 10_000;

    /** Request fingerprints: a reused key must describe exactly the same request. */
    private record DepositRequest(String customerId, Money amount) {
    }

    private record WithdrawRequest(String customerId, Money amount) {
    }

    private record TransferRequest(String senderId, String targetId, Money amount) {
    }

    private final CustomerRepository customers;
    private final DebtLedger ledger = new DebtLedger();
    private final IdempotencyRegistry processed = new IdempotencyRegistry(IDEMPOTENCY_CAPACITY);

    public Bank(CustomerRepository customers) {
        this.customers = Objects.requireNonNull(customers);
    }

    /**
     * Idempotent deposit: a retry with the same {@code key} returns the original result and
     * does not deposit again.
     */
    public synchronized DepositResult deposit(IdempotencyKey key, Customer customer, Money amount) {
        return processed.execute(key, new DepositRequest(customer.id(), amount), DepositResult.class,
                () -> deposit(customer, amount));
    }

    /** Idempotent withdrawal: the same {@code key} never dispenses money twice. */
    public synchronized AccountSummary withdraw(IdempotencyKey key, Customer customer, Money amount) {
        return processed.execute(key, new WithdrawRequest(customer.id(), amount), AccountSummary.class,
                () -> withdraw(customer, amount));
    }

    /** Idempotent transfer: the same {@code key} never moves money or creates debt twice. */
    public synchronized TransferResult transfer(IdempotencyKey key, Customer sender, String targetName,
                                                Money amount) {
        TransferRequest request = new TransferRequest(sender.id(), Customer.idOf(targetName), amount);
        return processed.execute(key, request, TransferResult.class,
                () -> transfer(sender, targetName, amount));
    }

    /** Returns the existing customer with this name, or registers a new one. */
    public synchronized Customer findOrRegister(String name) {
        Customer.validateName(name);
        return customers.findByName(name).orElseGet(() -> customers.save(new Customer(name)));
    }

    public synchronized AccountSummary summaryOf(Customer customer) {
        return new AccountSummary(customer.balance(), ledger.debtsOf(customer), ledger.creditsOf(customer));
    }

    public synchronized DepositResult deposit(Customer customer, Money amount) {
        requirePositive(amount);
        customer.credit(amount);
        List<Debt> repayments = settleDebts(customer);
        return new DepositResult(repayments, summaryOf(customer));
    }

    public synchronized AccountSummary withdraw(Customer customer, Money amount) {
        requirePositive(amount);
        customer.debit(amount);
        return summaryOf(customer);
    }

    /**
     * Transfers {@code amount} from {@code sender} to the customer called {@code targetName}.
     * <ol>
     *     <li>Any debt the target owes the sender is cancelled first (no money moves).</li>
     *     <li>The rest is paid from the sender's balance, as far as it goes.</li>
     *     <li>Whatever the balance cannot cover becomes a debt from the sender to the target.</li>
     * </ol>
     */
    public synchronized TransferResult transfer(Customer sender, String targetName, Money amount) {
        requirePositive(amount);
        Customer target = customers.findByName(targetName)
                .orElseThrow(() -> new CustomerNotFoundException("Customer '" + targetName + "' does not exist"));
        if (target.equals(sender)) {
            throw new InvalidTransferException("You cannot transfer money to yourself");
        }

        Money offset = amount.min(ledger.owed(target, sender));
        ledger.reduce(target, sender, offset);
        Money remaining = amount.minus(offset);

        Money transferred = remaining.min(sender.balance());
        if (transferred.isPositive()) {
            sender.debit(transferred);
            target.credit(transferred);
            settleDebts(target);
        }

        Money addedDebt = remaining.minus(transferred);
        ledger.increase(sender, target, addedDebt);

        return new TransferResult(target, offset, transferred, addedDebt, summaryOf(sender));
    }

    /**
     * Uses {@code debtor}'s balance to repay their debts, oldest first. Money received by a
     * creditor may in turn settle that creditor's own debts, so the settlement cascades. It always
     * terminates because every step strictly reduces the total outstanding debt.
     *
     * @return the repayments made by {@code debtor} itself
     */
    private List<Debt> settleDebts(Customer debtor) {
        List<Debt> ownRepayments = new ArrayList<>();
        Deque<Customer> pending = new ArrayDeque<>();
        pending.add(debtor);

        while (!pending.isEmpty()) {
            Customer payer = pending.poll();
            for (Debt debt : ledger.debtsOf(payer)) {
                if (payer.balance().isZero()) {
                    break;
                }
                Money payment = debt.amount().min(payer.balance());
                payer.debit(payment);
                debt.creditor().credit(payment);
                ledger.reduce(payer, debt.creditor(), payment);
                pending.add(debt.creditor());
                if (payer.equals(debtor)) {
                    ownRepayments.add(new Debt(payer, debt.creditor(), payment));
                }
            }
        }
        return ownRepayments;
    }

    private static void requirePositive(Money amount) {
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("Amount must be positive: " + amount);
        }
    }
}
