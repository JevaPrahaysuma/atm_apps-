package com.bank.atm.cli.command;

import com.bank.atm.cli.Command;
import com.bank.atm.cli.CommandResult;
import com.bank.atm.domain.Customer;
import com.bank.atm.session.AtmSession;

import java.util.List;

/** {@code logout}: ends the current customer's session. */
public final class LogoutCommand implements Command {

    private final AtmSession session;

    public LogoutCommand(AtmSession session) {
        this.session = session;
    }

    @Override
    public String name() {
        return "logout";
    }

    @Override
    public String usage() {
        return "logout";
    }

    @Override
    public String description() {
        return "Logs out of the current customer";
    }

    @Override
    public CommandResult execute(List<String> args) {
        requireArgumentCount(args, 0);
        Customer customer = session.logout();
        return CommandResult.of(List.of("Goodbye, " + customer.name() + "!"));
    }
}
