package com.bank.atm.cli;

import java.util.List;

/**
 * What a command wants shown to the user, and whether the CLI should stop afterwards.
 * Commands return output instead of printing it, which keeps them free of I/O and easy to test.
 */
public record CommandResult(List<String> lines, boolean exit) {

    public CommandResult {
        lines = List.copyOf(lines);
    }

    public static CommandResult of(List<String> lines) {
        return new CommandResult(lines, false);
    }

    public static CommandResult exit(List<String> lines) {
        return new CommandResult(lines, true);
    }
}
