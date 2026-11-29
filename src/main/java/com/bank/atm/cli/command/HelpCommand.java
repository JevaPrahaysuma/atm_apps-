package com.bank.atm.cli.command;

import com.bank.atm.cli.Command;
import com.bank.atm.cli.CommandResult;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/** {@code help}: lists all available commands. */
public final class HelpCommand implements Command {

    private final Supplier<Collection<Command>> commands;

    public HelpCommand(Supplier<Collection<Command>> commands) {
        this.commands = commands;
    }

    @Override
    public String name() {
        return "help";
    }

    @Override
    public String usage() {
        return "help";
    }

    @Override
    public String description() {
        return "Shows this list of commands";
    }

    @Override
    public CommandResult execute(List<String> args) {
        requireArgumentCount(args, 0);
        List<String> lines = new ArrayList<>();
        lines.add("Available commands:");
        for (Command command : commands.get()) {
            lines.add(String.format("  %-28s %s", command.usage(), command.description()));
        }
        return CommandResult.of(lines);
    }
}
