package com.bank.atm.domain;

/** An amount the {@code debtor} owes the {@code creditor}. */
public record Debt(Customer debtor, Customer creditor, Money amount) {
}
