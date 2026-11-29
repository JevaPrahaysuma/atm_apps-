package com.bank.atm.cli;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Drives the full application through its text interface, exactly as a user would. */
class AtmCliIntegrationTest {

    private static final String WELCOME = "Welcome to the ATM. Type 'help' to see available commands.\n\n";

    /** Runs the commands on a fresh ATM (empty prompt, to keep expected output readable). */
    private static String run(String input) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        AtmCli.createDefault("").run(new BufferedReader(new StringReader(input)), out);
        String output = bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertTrue(output.startsWith(WELCOME), "missing welcome banner");
        return output.substring(WELCOME.length());
    }

    @Test
    void reproducesTheSampleSessionFromTheProblemStatement() {
        String input = """
                login Alice
                deposit 100
                logout
                login Bob
                deposit 80
                transfer Alice 50
                transfer Alice 100
                deposit 30
                logout
                login Alice
                transfer Bob 30
                logout
                login Bob
                deposit 100
                logout
                """;

        String expected = """
                Hello, Alice!
                Your balance is $0

                Your balance is $100

                Goodbye, Alice!

                Hello, Bob!
                Your balance is $0

                Your balance is $80

                Transferred $50 to Alice
                Your balance is $30

                Transferred $30 to Alice
                Your balance is $0
                Owed $70 to Alice

                Transferred $30 to Alice
                Your balance is $0
                Owed $40 to Alice

                Goodbye, Bob!

                Hello, Alice!
                Your balance is $210
                Owed $40 from Bob

                Your balance is $210
                Owed $10 from Bob

                Goodbye, Alice!

                Hello, Bob!
                Your balance is $0
                Owed $10 to Alice

                Transferred $10 to Alice
                Your balance is $90

                Goodbye, Bob!

                """;

        assertEquals(expected, run(input));
    }

    @Test
    void eachCliInstanceStartsWithAnEmptyBank() {
        run("login Alice\ndeposit 100\n");
        assertEquals("Hello, Alice!\nYour balance is $0\n\n", run("login Alice\n"));
    }

    @Test
    void commandsRequiringLoginAreRejectedWhenLoggedOut() {
        String output = run("deposit 10\nwithdraw 10\ntransfer Bob 10\nlogout\n");
        assertEquals(4, output.lines()
                .filter(l -> l.equals("Error: You are not logged in. Use 'login [name]' first"))
                .count());
    }

    @Test
    void cannotLoginWhileAlreadyLoggedIn() {
        String output = run("login Alice\nlogin Bob\ntransfer Bob 1\n");
        assertTrue(output.contains("Error: You are already logged in as Alice. Please logout first"));
        // The rejected login must not register Bob as a side effect.
        assertTrue(output.contains("Error: Customer 'Bob' does not exist"));
    }

    @Test
    void invalidInputIsReportedAndTheSessionContinues() {
        String output = run("""
                login Alice
                deposit abc
                deposit -5
                deposit 0
                deposit 1.234
                deposit
                deposit 1 2
                fly away
                transfer Alice 10
                transfer Ghost 10
                withdraw 1
                deposit 25.5
                """);

        assertTrue(output.contains("Error: Invalid amount 'abc'"));
        assertTrue(output.contains("Error: Invalid amount '-5'"));
        assertTrue(output.contains("Error: Amount must be greater than zero"));
        assertTrue(output.contains("Error: Invalid amount '1.234'"));
        assertTrue(output.contains("Error: Usage: deposit [amount]"));
        assertTrue(output.contains("Error: Unknown command 'fly'"));
        assertTrue(output.contains("Error: You cannot transfer money to yourself"));
        assertTrue(output.contains("Error: Customer 'Ghost' does not exist"));
        assertTrue(output.contains("Error: Insufficient funds: cannot withdraw $1, your balance is $0"));
        assertTrue(output.endsWith("Your balance is $25.50\n\n"), "session must still work after errors");
    }

    @Test
    void invalidNameIsRejected() {
        assertTrue(run("login <bad>\n").startsWith("Error: Invalid name '<bad>'"));
    }

    @Test
    void commandsAreCaseInsensitiveAndBlankLinesIgnored() {
        assertEquals("Hello, Alice!\nYour balance is $0\n\nYour balance is $5\n\n",
                run("\n   \nLOGIN Alice\n  Deposit   5  \n"));
    }

    @Test
    void customerNamesAreCaseInsensitiveButKeepOriginalSpelling() {
        String output = run("login Alice\ndeposit 10\nlogout\nlogin ALICE\n");
        assertTrue(output.endsWith("Hello, Alice!\nYour balance is $10\n\n"));
    }

    @Test
    void withdrawShowsRemainingBalance() {
        assertTrue(run("login Alice\ndeposit 100\nwithdraw 30\n").endsWith("Your balance is $70\n\n"));
    }

    @Test
    void exitLogsOutAndStopsReadingInput() {
        assertEquals("Hello, Alice!\nYour balance is $0\n\nGoodbye, Alice!\n\n",
                run("login Alice\nexit\nlogin Bob\n"));
    }

    @Test
    void endOfInputEndsTheProgramGracefully() {
        assertEquals("", run(""));
    }

    @Test
    void helpListsAllCommands() {
        String output = run("help\n");
        for (String usage : new String[]{"login [name]", "deposit [amount]", "withdraw [amount]",
                "transfer [target] [amount]", "logout", "help", "exit"}) {
            assertTrue(output.contains(usage), "help should mention " + usage);
        }
    }

    @Test
    void promptIsPrintedBeforeEachCommand() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        AtmCli.createDefault("$ ").run(new BufferedReader(new StringReader("login Alice\n")),
                new PrintStream(bytes, true, StandardCharsets.UTF_8));
        String output = bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertTrue(output.endsWith("$ Hello, Alice!\nYour balance is $0\n\n$ "));
    }
}
