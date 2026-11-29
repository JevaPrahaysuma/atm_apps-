package com.bank.atm.cli;

import com.bank.atm.cli.command.LogoutCommand;
import com.bank.atm.session.AtmSession;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommandRegistryTest {

    @Test
    void duplicateCommandNameIsRejectedAndOriginalKept() {
        CommandRegistry registry = new CommandRegistry();
        Command first = new LogoutCommand(new AtmSession());
        registry.register(first);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> registry.register(new LogoutCommand(new AtmSession())));

        assertEquals("Duplicate command: logout", e.getMessage());
        assertSame(first, registry.get("logout"));
        assertEquals(1, registry.all().size());
    }
}
