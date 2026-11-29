package com.bank.atm.exception;

/** The customer name entered is not valid. */
public class InvalidCustomerNameException extends AtmException {

    public InvalidCustomerNameException(String message) {
        super(message);
    }
}
