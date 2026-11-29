package com.bank.atm.domain;

import com.bank.atm.exception.InsufficientFundsException;
import com.bank.atm.exception.InvalidCustomerNameException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CustomerTest {

    @ParameterizedTest
    @ValueSource(strings = {"Alice", "bob42", "Mary-Jane", "o'neil", "J.Doe", "user_1", "Ünal", "X"})
    void acceptsValidNames(String name) {
        assertDoesNotThrow(() -> new Customer(name));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"-alice", "al ice", "alice!", "<script>", "abcdefghijklmnopqrstuvwxyz1234567"})
    void rejectsInvalidNames(String name) {
        assertThrows(InvalidCustomerNameException.class, () -> new Customer(name));
    }

    @Test
    void identityIsCaseInsensitive() {
        assertEquals(new Customer("Alice"), new Customer("ALICE"));
    }

    @Test
    void isNeverEqualToObjectsOfOtherTypes() {
        assertNotEquals(new Customer("Alice"), "Alice");
        assertNotEquals(new Customer("Alice"), null);
    }

    @Test
    void toStringIsTheOriginalName() {
        assertEquals("Mary-Jane", new Customer("Mary-Jane").toString());
    }

    @Test
    void debitBeyondBalanceIsRejectedAndLeavesBalanceUnchanged() {
        Customer customer = new Customer("Alice");
        customer.credit(Money.of(10));

        assertThrows(InsufficientFundsException.class, () -> customer.debit(Money.of(11)));
        assertEquals(Money.of(10), customer.balance());
    }
}
