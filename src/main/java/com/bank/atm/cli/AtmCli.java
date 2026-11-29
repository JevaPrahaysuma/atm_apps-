package com.bank.atm.cli;

import com.bank.atm.domain.Bank;
import com.bank.atm.exception.AtmException;
import com.bank.atm.repository.InMemoryCustomerRepository;
import com.bank.atm.session.AtmSession;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;

/**
 * Read-eval-print loop. Reads one command per line until {@code exit} or end of input.
 *
 * <p>Error policy: expected failures ({@link AtmException}) are shown as {@code Error: ...}; any
 * other exception is reported as an internal error. Either way the loop keeps running and the
 * failed command has no effect, so one bad input never ends the session.
 */
public final class AtmCli {

    public static final String DEFAULT_PROMPT = "$ ";

    private final CommandRegistry registry;
    private final String prompt;

    public AtmCli(CommandRegistry registry, String prompt) {
        this.registry = registry;
        this.prompt = prompt;
    }

    /** A CLI on a brand-new, empty bank: nothing is shared between instances. */
    public static AtmCli createDefault(String prompt) {
        Bank bank = new Bank(new InMemoryCustomerRepository());
        return new AtmCli(CommandRegistry.withDefaultCommands(bank, new AtmSession()), prompt);
    }

    public void run(BufferedReader in, PrintStream out) {
        out.println("Welcome to the ATM. Type 'help' to see available commands.");
        out.println();
        while (true) {
            out.print(prompt);
            out.flush();
            String line = readLine(in);
            if (line == null) {
                return;
            }
            Optional<CommandLine> commandLine = CommandLine.parse(line);
            if (commandLine.isEmpty()) {
                continue;
            }
            CommandResult result = execute(commandLine.get());
            result.lines().forEach(out::println);
            if (!result.lines().isEmpty()) {
                out.println();
            }
            if (result.exit()) {
                return;
            }
        }
    }

    private CommandResult execute(CommandLine commandLine) {
        try {
            return registry.get(commandLine.name()).execute(commandLine.args());
        } catch (AtmException e) {
            return CommandResult.of(List.of("Error: " + e.getMessage()));
        } catch (RuntimeException e) {
            System.err.println("Internal error while executing '" + commandLine.name() + "': " + e);
            return CommandResult.of(List.of("Error: something went wrong, please try again"));
        }
    }

    private static String readLine(BufferedReader in) {
        try {
            return in.readLine();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read input", e);
        }
    }
}
