package com.bank.atm.cli.command;

import com.bank.atm.cli.Command;
import com.bank.atm.cli.CommandResult;
import com.bank.atm.session.AtmSession;

import java.util.List;

/** {@code exit}: logs out (if needed) and stops the application. */
public final class ExitCommand implements Command {

    private final AtmSession session;

    public ExitCommand(AtmSession session) {
        this.session = session;
    }

    @Override
    public String name() {
        return "exit";
    }

    @Override
    public String usage() {
        return "exit";
    }

    @Override
    public String description() {
        return "Logs out and closes the ATM";
    }

    @Override
    public CommandResult execute(List<String> args) {
        requireArgumentCount(args, 0);
        List<String> lines = session.currentCustomer().isPresent()
                ? List.of("Goodbye, " + session.logout().name() + "!")
                : List.of();
        return CommandResult.exit(lines);
    }
}
