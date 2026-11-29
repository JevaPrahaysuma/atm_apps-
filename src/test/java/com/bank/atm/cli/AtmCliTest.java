package com.bank.atm.cli;

import com.bank.atm.cli.command.ExitCommand;
import com.bank.atm.session.AtmSession;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Edge cases of the read-eval-print loop that the default commands never trigger. */
class AtmCliTest {

    private static final String WELCOME = "Welcome to the ATM. Type 'help' to see available commands.\n\n";

    /** A command with fixed behaviour, so the CLI loop can be tested on its own. */
    private record StubCommand(String name, Runnable action, List<String> output) implements Command {
        @Override
        public String usage() {
            return name;
        }

        @Override
        public String description() {
            return "stub";
        }

        @Override
        public CommandResult execute(List<String> args) {
            action.run();
            return CommandResult.of(output);
        }
    }

    private static String run(CommandRegistry registry, String input) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        new AtmCli(registry, "").run(new BufferedReader(new StringReader(input)),
                new PrintStream(bytes, true, StandardCharsets.UTF_8));
        return bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n").substring(WELCOME.length());
    }

    @Test
    void unexpectedExceptionIsReportedAndTheLoopContinues() {
        CommandRegistry registry = new CommandRegistry();
        registry.register(new StubCommand("boom", () -> {
            throw new IllegalStateException("bug");
        }, List.of()));
        registry.register(new StubCommand("ping", () -> { }, List.of("pong")));

        assertEquals("Error: something went wrong, please try again\n\npong\n\n",
                run(registry, "boom\nping\n"));
    }

    @Test
    void commandWithNoOutputPrintsNoBlankLine() {
        CommandRegistry registry = new CommandRegistry();
        registry.register(new StubCommand("quiet", () -> { }, List.of()));
        registry.register(new StubCommand("ping", () -> { }, List.of("pong")));

        assertEquals("pong\n\n", run(registry, "quiet\nping\n"));
    }

    @Test
    void exitWhenLoggedOutPrintsNothingAndStops() {
        CommandRegistry registry = new CommandRegistry();
        registry.register(new ExitCommand(new AtmSession()));
        registry.register(new StubCommand("ping", () -> { }, List.of("pong")));

        assertEquals("", run(registry, "exit\nping\n"));
    }

    @Test
    void inputFailureIsRethrownAsUnchecked() {
        Reader broken = new Reader() {
            @Override
            public int read(char[] buf, int off, int len) throws IOException {
                throw new IOException("disk gone");
            }

            @Override
            public void close() {
            }
        };
        AtmCli cli = new AtmCli(new CommandRegistry(), "");
        PrintStream out = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);

        UncheckedIOException e = assertThrows(UncheckedIOException.class,
                () -> cli.run(new BufferedReader(broken), out));

        assertEquals("Failed to read input", e.getMessage());
        assertInstanceOf(IOException.class, e.getCause());
    }
}
