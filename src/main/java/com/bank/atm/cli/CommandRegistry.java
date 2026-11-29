package com.bank.atm.cli;

import com.bank.atm.cli.command.DepositCommand;
import com.bank.atm.cli.command.ExitCommand;
import com.bank.atm.cli.command.HelpCommand;
import com.bank.atm.cli.command.LoginCommand;
import com.bank.atm.cli.command.LogoutCommand;
import com.bank.atm.cli.command.TransferCommand;
import com.bank.atm.cli.command.WithdrawCommand;
import com.bank.atm.domain.Bank;
import com.bank.atm.exception.InvalidCommandException;
import com.bank.atm.session.AtmSession;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Looks commands up by name. Registration order is the order shown in {@code help}. */
public final class CommandRegistry {

    private final Map<String, Command> commands = new LinkedHashMap<>();

    public static CommandRegistry withDefaultCommands(Bank bank, AtmSession session) {
        AccountPresenter presenter = new AccountPresenter();
        CommandRegistry registry = new CommandRegistry();
        registry.register(new LoginCommand(bank, session, presenter));
        registry.register(new DepositCommand(bank, session, presenter));
        registry.register(new WithdrawCommand(bank, session, presenter));
        registry.register(new TransferCommand(bank, session, presenter));
        registry.register(new LogoutCommand(session));
        registry.register(new HelpCommand(registry::all));
        registry.register(new ExitCommand(session));
        return registry;
    }

    public void register(Command command) {
        if (commands.putIfAbsent(command.name(), command) != null) {
            throw new IllegalArgumentException("Duplicate command: " + command.name());
        }
    }

    /** @throws InvalidCommandException if no command has this name */
    public Command get(String name) {
        Command command = commands.get(name);
        if (command == null) {
            throw new InvalidCommandException("Unknown command '" + name + "'. Type 'help' to see available commands");
        }
        return command;
    }

    public Collection<Command> all() {
        return Collections.unmodifiableCollection(commands.values());
    }
}
