package com.bank.atm.domain;

import com.bank.atm.exception.CustomerNotFoundException;
import com.bank.atm.exception.InsufficientFundsException;
import com.bank.atm.exception.InvalidTransferException;
import com.bank.atm.repository.InMemoryCustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BankTest {

    private Bank bank;
    private Customer alice;
    private Customer bob;

    @BeforeEach
    void setUp() {
        bank = new Bank(new InMemoryCustomerRepository());
        alice = bank.findOrRegister("Alice");
        bob = bank.findOrRegister("Bob");
    }

    private static Money usd(long dollars) {
        return Money.of(dollars);
    }

    private Money owed(Customer debtor, Customer creditor) {
        return bank.summaryOf(debtor).owedTo().stream()
                .filter(d -> d.creditor().equals(creditor))
                .map(Debt::amount)
                .findFirst()
                .orElse(Money.ZERO);
    }

    @Nested
    class Registration {

        @Test
        void newCustomerStartsWithNothing() {
            AccountSummary summary = bank.summaryOf(alice);
            assertEquals(Money.ZERO, summary.balance());
            assertTrue(summary.owedTo().isEmpty());
            assertTrue(summary.owedFrom().isEmpty());
        }

        @Test
        void sameNameInAnyCaseIsTheSameCustomer() {
            assertSame(alice, bank.findOrRegister("alice"));
            assertSame(alice, bank.findOrRegister("ALICE"));
        }
    }

    @Nested
    class DepositAndWithdraw {

        @Test
        void depositIncreasesBalance() {
            DepositResult result = bank.deposit(alice, usd(100));
            assertEquals(usd(100), result.account().balance());
            assertTrue(result.repayments().isEmpty());
        }

        @Test
        void withdrawDecreasesBalance() {
            bank.deposit(alice, usd(100));
            assertEquals(usd(40), bank.withdraw(alice, usd(60)).balance());
        }

        @Test
        void withdrawWholeBalance() {
            bank.deposit(alice, usd(100));
            assertEquals(Money.ZERO, bank.withdraw(alice, usd(100)).balance());
        }

        @Test
        void withdrawMoreThanBalanceFailsWithoutSideEffects() {
            bank.deposit(alice, usd(50));
            assertThrows(InsufficientFundsException.class, () -> bank.withdraw(alice, usd(51)));
            assertEquals(usd(50), alice.balance());
        }

        @Test
        void rejectsNonPositiveAmountsDefensively() {
            assertThrows(IllegalArgumentException.class, () -> bank.deposit(alice, Money.ZERO));
            assertThrows(IllegalArgumentException.class, () -> bank.withdraw(alice, Money.ZERO));
            assertThrows(IllegalArgumentException.class, () -> bank.transfer(alice, "Bob", Money.ZERO));
        }
    }

    @Nested
    class Transfers {

        @Test
        void fullyCoveredTransferMovesMoney() {
            bank.deposit(bob, usd(80));

            TransferResult result = bank.transfer(bob, "Alice", usd(50));

            assertEquals(usd(50), result.transferred());
            assertEquals(Money.ZERO, result.addedDebt());
            assertEquals(usd(30), bob.balance());
            assertEquals(usd(50), alice.balance());
        }

        @Test
        void shortfallBecomesDebtToTarget() {
            bank.deposit(bob, usd(30));

            TransferResult result = bank.transfer(bob, "Alice", usd(100));

            assertEquals(usd(30), result.transferred());
            assertEquals(usd(70), result.addedDebt());
            assertEquals(Money.ZERO, bob.balance());
            assertEquals(usd(30), alice.balance());
            assertEquals(usd(70), owed(bob, alice));
            assertEquals(List.of(new Debt(bob, alice, usd(70))), bank.summaryOf(alice).owedFrom());
        }

        @Test
        void transferWithZeroBalanceIsEntirelyDebt() {
            TransferResult result = bank.transfer(bob, "Alice", usd(20));

            assertEquals(Money.ZERO, result.transferred());
            assertEquals(usd(20), owed(bob, alice));
        }

        @Test
        void transferToDebtorCancelsTheirDebtWithoutMovingMoney() {
            bank.transfer(bob, "Alice", usd(40));          // Bob owes Alice 40
            bank.deposit(alice, usd(210));

            TransferResult result = bank.transfer(alice, "Bob", usd(30));

            assertEquals(usd(30), result.offsetAgainstDebt());
            assertEquals(Money.ZERO, result.transferred());
            assertEquals(usd(210), alice.balance());
            assertEquals(Money.ZERO, bob.balance());
            assertEquals(usd(10), owed(bob, alice));
        }

        @Test
        void transferLargerThanDebtCancelsDebtThenMovesTheRest() {
            bank.transfer(bob, "Alice", usd(40));          // Bob owes Alice 40
            bank.deposit(alice, usd(100));

            TransferResult result = bank.transfer(alice, "Bob", usd(50));

            assertEquals(usd(40), result.offsetAgainstDebt());
            assertEquals(usd(10), result.transferred());
            assertEquals(usd(90), alice.balance());
            assertEquals(usd(10), bob.balance());
            assertEquals(Money.ZERO, owed(bob, alice));
        }

        @Test
        void targetNameIsCaseInsensitive() {
            bank.deposit(bob, usd(10));
            assertEquals(alice, bank.transfer(bob, "aLiCe", usd(10)).target());
        }

        @Test
        void unknownTargetIsRejected() {
            bank.deposit(bob, usd(10));
            assertThrows(CustomerNotFoundException.class, () -> bank.transfer(bob, "Nobody", usd(5)));
            assertEquals(usd(10), bob.balance());
        }

        @Test
        void transferToSelfIsRejected() {
            bank.deposit(bob, usd(10));
            assertThrows(InvalidTransferException.class, () -> bank.transfer(bob, "bob", usd(5)));
            assertEquals(usd(10), bob.balance());
        }
    }

    @Nested
    class DebtRepayment {

        @Test
        void depositRepaysDebtBeforeIncreasingBalance() {
            bank.transfer(bob, "Alice", usd(70));

            DepositResult result = bank.deposit(bob, usd(30));

            assertEquals(List.of(new Debt(bob, alice, usd(30))), result.repayments());
            assertEquals(Money.ZERO, bob.balance());
            assertEquals(usd(40), owed(bob, alice));
            assertEquals(usd(30), alice.balance());
        }

        @Test
        void depositLargerThanDebtClearsItAndKeepsTheRest() {
            bank.transfer(bob, "Alice", usd(10));

            DepositResult result = bank.deposit(bob, usd(100));

            assertEquals(List.of(new Debt(bob, alice, usd(10))), result.repayments());
            assertEquals(usd(90), bob.balance());
            assertTrue(bank.summaryOf(bob).owedTo().isEmpty());
        }

        @Test
        void multipleCreditorsAreRepaidOldestFirst() {
            Customer carol = bank.findOrRegister("Carol");
            bank.transfer(bob, "Carol", usd(20));
            bank.transfer(bob, "Alice", usd(30));

            DepositResult result = bank.deposit(bob, usd(35));

            assertEquals(List.of(new Debt(bob, carol, usd(20)), new Debt(bob, alice, usd(15))), result.repayments());
            assertEquals(usd(15), owed(bob, alice));
            assertEquals(Money.ZERO, owed(bob, carol));
        }

        @Test
        void depositSmallerThanOldestDebtLeavesLaterCreditorsUnpaid() {
            Customer carol = bank.findOrRegister("Carol");
            bank.transfer(bob, "Carol", usd(20));
            bank.transfer(bob, "Alice", usd(30));

            DepositResult result = bank.deposit(bob, usd(10));

            assertEquals(List.of(new Debt(bob, carol, usd(10))), result.repayments());
            assertEquals(Money.ZERO, bob.balance());
            assertEquals(usd(10), owed(bob, carol));
            assertEquals(usd(30), owed(bob, alice));
            assertEquals(Money.ZERO, alice.balance());
        }

        @Test
        void incomingTransferAlsoRepaysRecipientsDebts() {
            Customer carol = bank.findOrRegister("Carol");
            bank.transfer(alice, "Carol", usd(25));        // Alice owes Carol 25
            bank.deposit(bob, usd(100));

            bank.transfer(bob, "Alice", usd(40));

            assertEquals(usd(15), alice.balance());
            assertEquals(Money.ZERO, owed(alice, carol));
            assertEquals(usd(25), carol.balance());
        }

        @Test
        void repaymentCascadesThroughChainOfDebts() {
            Customer carol = bank.findOrRegister("Carol");
            bank.transfer(bob, "Alice", usd(10));          // Bob owes Alice 10
            bank.transfer(alice, "Carol", usd(10));        // Alice owes Carol 10

            bank.deposit(bob, usd(10));

            assertEquals(Money.ZERO, owed(bob, alice));
            assertEquals(Money.ZERO, owed(alice, carol));
            assertEquals(usd(10), carol.balance());
        }

        @Test
        void totalMoneyIsConservedAcrossOperations() {
            bank.deposit(alice, usd(100));
            bank.deposit(bob, usd(80));
            bank.transfer(bob, "Alice", usd(50));
            bank.transfer(bob, "Alice", usd(100));
            bank.deposit(bob, usd(30));
            bank.transfer(alice, "Bob", usd(30));
            bank.withdraw(alice, usd(10));

            Money total = alice.balance().plus(bob.balance());
            assertEquals(usd(100 + 80 + 30 - 10), total);
        }
    }
}
