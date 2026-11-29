package com.bank.atm.exception;

/** The command is not allowed in the current session state (e.g. not logged in). */
public class SessionException extends AtmException {

    public SessionException(String message) {
        super(message);
    }
}
