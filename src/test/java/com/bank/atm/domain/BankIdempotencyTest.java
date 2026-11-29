package com.bank.atm.domain;

import com.bank.atm.exception.IdempotencyConflictException;
import com.bank.atm.exception.InsufficientFundsException;
import com.bank.atm.repository.InMemoryCustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A retried request (same idempotency key) must never be applied twice. */
class BankIdempotencyTest {

    private Bank bank;
    private Customer alice;
    private Customer bob;

    @BeforeEach
    void setUp() {
        bank = new Bank(new InMemoryCustomerRepository());
        alice = bank.findOrRegister("Alice");
        bob = bank.findOrRegister("Bob");
    }

    private static IdempotencyKey key(String value) {
        return new IdempotencyKey(value);
    }

    @Test
    void retriedDepositIsAppliedOnce() {
        DepositResult first = bank.deposit(key("atm1-0001"), alice, Money.of(100));
        DepositResult retry = bank.deposit(key("atm1-0001"), alice, Money.of(100));

        assertEquals(first, retry);
        assertEquals(Money.of(100), alice.balance());
    }

    @Test
    void retriedWithdrawalDispensesOnce() {
        bank.deposit(alice, Money.of(100));

        bank.withdraw(key("atm1-0002"), alice, Money.of(60));
        AccountSummary retry = bank.withdraw(key("atm1-0002"), alice, Money.of(60));

        assertEquals(Money.of(40), retry.balance());
        assertEquals(Money.of(40), alice.balance());
    }

    @Test
    void retriedTransferMovesMoneyAndCreatesDebtOnce() {
        bank.deposit(bob, Money.of(30));

        TransferResult first = bank.transfer(key("t-1"), bob, "Alice", Money.of(100));
        TransferResult retry = bank.transfer(key("t-1"), bob, "alice", Money.of(100));

        assertEquals(first, retry);
        assertEquals(Money.of(30), alice.balance());
        assertEquals(Money.of(70), bank.summaryOf(bob).owedTo().get(0).amount());
    }

    @Test
    void retryReturnsTheOriginalResultEvenAfterLaterChanges() {
        DepositResult first = bank.deposit(key("d-1"), alice, Money.of(10));
        bank.deposit(alice, Money.of(5));

        DepositResult retry = bank.deposit(key("d-1"), alice, Money.of(10));

        assertEquals(Money.of(10), retry.account().balance(), "replay returns the stored outcome");
        assertEquals(first, retry);
        assertEquals(Money.of(15), alice.balance());
    }

    @Test
    void differentKeysAreDifferentOperations() {
        bank.deposit(key("d-1"), alice, Money.of(10));
        bank.deposit(key("d-2"), alice, Money.of(10));

        assertEquals(Money.of(20), alice.balance());
    }

    @Test
    void operationsWithoutKeyAreNeverDeduplicated() {
        bank.deposit(alice, Money.of(10));
        bank.deposit(alice, Money.of(10));

        assertEquals(Money.of(20), alice.balance());
    }

    @Test
    void reusingAKeyForADifferentAmountIsAConflict() {
        bank.deposit(key("k"), alice, Money.of(10));

        assertThrows(IdempotencyConflictException.class, () -> bank.deposit(key("k"), alice, Money.of(11)));
        assertEquals(Money.of(10), alice.balance());
    }

    @Test
    void reusingAKeyForADifferentOperationOrCustomerIsAConflict() {
        bank.deposit(key("k"), alice, Money.of(10));

        assertThrows(IdempotencyConflictException.class, () -> bank.withdraw(key("k"), alice, Money.of(10)));
        assertThrows(IdempotencyConflictException.class, () -> bank.deposit(key("k"), bob, Money.of(10)));
        assertThrows(IdempotencyConflictException.class,
                () -> bank.transfer(key("k"), alice, "Bob", Money.of(10)));
        assertEquals(Money.of(10), alice.balance());
        assertEquals(Money.ZERO, bob.balance());
    }

    @Test
    void failedOperationIsNotRememberedSoARetryCanSucceed() {
        assertThrows(InsufficientFundsException.class, () -> bank.withdraw(key("w"), alice, Money.of(50)));
        bank.deposit(alice, Money.of(50));

        AccountSummary retry = bank.withdraw(key("w"), alice, Money.of(50));

        assertEquals(Money.ZERO, retry.balance());
    }

    @Test
    void oldestKeysAreForgottenBeyondCapacity() {
        bank.deposit(key("first"), alice, Money.of(1));
        for (int i = 0; i < Bank.IDEMPOTENCY_CAPACITY; i++) {
            bank.deposit(key("filler-" + i), bob, Money.of(1));
        }

        bank.deposit(key("first"), alice, Money.of(1));

        assertEquals(Money.of(2), alice.balance(), "an evicted key is treated as a new request");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "x2345678901234567890123456789012345678901234567890123456789012345"})
    void rejectsInvalidKeys(String value) {
        assertThrows(IllegalArgumentException.class, () -> new IdempotencyKey(value));
    }
}
