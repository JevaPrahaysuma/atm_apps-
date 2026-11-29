package com.bank.atm.exception;

/** The transfer is not allowed, e.g. a transfer to oneself. */
public class InvalidTransferException extends AtmException {

    public InvalidTransferException(String message) {
        super(message);
    }
}
