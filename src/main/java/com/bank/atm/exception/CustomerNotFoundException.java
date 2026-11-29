package com.bank.atm.exception;

/** The referenced customer is not registered. */
public class CustomerNotFoundException extends AtmException {

    public CustomerNotFoundException(String message) {
        super(message);
    }
}
