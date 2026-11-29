package com.bank.atm.exception;

/** The amount entered is not a valid positive amount. */
public class InvalidAmountException extends AtmException {

    public InvalidAmountException(String message) {
        super(message);
    }
}
