package com.bank.atm.cli;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandLineTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void blankInputIsIgnored(String input) {
        assertTrue(CommandLine.parse(input).isEmpty());
    }

    @Test
    void splitsNameAndArguments() {
        assertEquals(new CommandLine("transfer", List.of("Alice", "50")),
                CommandLine.parse("transfer Alice 50").orElseThrow());
    }

    @Test
    void toleratesExtraWhitespaceAndLowercasesOnlyTheCommand() {
        assertEquals(new CommandLine("login", List.of("Alice")),
                CommandLine.parse("  LOGIN \t  Alice  ").orElseThrow());
    }

    @Test
    void commandWithoutArguments() {
        assertEquals(new CommandLine("logout", List.of()), CommandLine.parse("logout").orElseThrow());
    }
}
