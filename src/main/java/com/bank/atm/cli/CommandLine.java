package com.bank.atm.cli;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * A tokenized line of user input: a case-insensitive command name followed by its arguments.
 *
 * @param name command name, lower-cased
 * @param args remaining whitespace-separated tokens, as typed
 */
public record CommandLine(String name, List<String> args) {

    public CommandLine {
        args = List.copyOf(args);
    }

    /** @return the parsed line, or empty if the input is blank */
    public static Optional<CommandLine> parse(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        String[] tokens = input.strip().split("\\s+");
        return Optional.of(new CommandLine(
                tokens[0].toLowerCase(Locale.ROOT),
                Arrays.asList(tokens).subList(1, tokens.length)));
    }
}
