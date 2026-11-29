package com.bank.atm.cli;

import com.bank.atm.exception.InvalidCommandException;

import java.util.List;

/**
 * A CLI command. Adding a feature means adding one implementation and registering it in
 * {@link CommandRegistry}; nothing else has to change.
 */
public interface Command {

    /** The word the user types, lower-case. */
    String name();

    /** Syntax shown in help and usage errors, e.g. {@code deposit [amount]}. */
    String usage();

    String description();

    CommandResult execute(List<String> args);

    /** @throws InvalidCommandException if the number of arguments is not {@code expected} */
    default void requireArgumentCount(List<String> args, int expected) {
        if (args.size() != expected) {
            throw new InvalidCommandException("Usage: " + usage());
        }
    }
}
