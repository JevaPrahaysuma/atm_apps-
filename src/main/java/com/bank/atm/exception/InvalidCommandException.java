package com.bank.atm.exception;

/** The input is an unknown command or has the wrong arguments. */
public class InvalidCommandException extends AtmException {

    public InvalidCommandException(String message) {
        super(message);
    }
}
