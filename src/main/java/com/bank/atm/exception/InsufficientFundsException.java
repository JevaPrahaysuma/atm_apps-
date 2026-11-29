package com.bank.atm.exception;

/** The balance does not cover the requested withdrawal. */
public class InsufficientFundsException extends AtmException {

    public InsufficientFundsException(String message) {
        super(message);
    }
}
