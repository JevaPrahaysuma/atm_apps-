package com.bank.atm.domain;

import com.bank.atm.exception.InvalidAmountException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoneyTest {

    @ParameterizedTest
    @CsvSource({
            "100,     $100",
            "0.5,     $0.50",
            "12.34,   $12.34",
            "10.00,   $10",
            "007,     $7",
            "999999999999999.99, $999999999999999.99"
    })
    void parsesValidPositiveAmounts(String input, String expected) {
        assertEquals(expected, Money.parsePositive(input).toString());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"0", "0.00", "-5", "+5", "abc", "1.234", "1e3", "1,000", ".5", "5.", " 5", "NaN",
            "Infinity", "1234567890123456"})
    void rejectsInvalidAmounts(String input) {
        assertThrows(InvalidAmountException.class, () -> Money.parsePositive(input));
    }

    @Test
    void arithmeticIsExact() {
        Money sum = Money.parsePositive("0.10").plus(Money.parsePositive("0.20"));
        assertEquals(Money.of("0.30"), sum);
        assertEquals(Money.of(70), Money.of(100).minus(Money.of(30)));
    }

    @Test
    void minusRefusesToGoNegative() {
        assertThrows(IllegalStateException.class, () -> Money.of(10).minus(Money.of(11)));
    }

    @Test
    void ofRejectsNegative() {
        assertThrows(IllegalArgumentException.class, () -> Money.of(-1));
    }

    @Test
    void comparisons() {
        assertEquals(Money.of(3), Money.of(3).min(Money.of(5)));
        assertEquals(Money.of(3), Money.of(5).min(Money.of(3)));
        assertTrue(Money.of(5).isGreaterThan(Money.of(3)));
        assertFalse(Money.of(3).isGreaterThan(Money.of(3)));
        assertTrue(Money.ZERO.isZero());
        assertFalse(Money.ZERO.isPositive());
    }

    @Test
    void equalityIgnoresScale() {
        assertEquals(Money.of("10"), Money.of("10.00"));
        assertEquals(Money.of("10").hashCode(), Money.of("10.00").hashCode());
    }

    @Test
    void isNeverEqualToObjectsOfOtherTypes() {
        assertNotEquals(Money.of(10), "$10");
        assertNotEquals(Money.of(10), null);
    }
}
