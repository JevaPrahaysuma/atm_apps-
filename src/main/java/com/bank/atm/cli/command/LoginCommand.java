package com.bank.atm.cli.command;

import com.bank.atm.cli.AccountPresenter;
import com.bank.atm.cli.Command;
import com.bank.atm.cli.CommandResult;
import com.bank.atm.domain.Bank;
import com.bank.atm.domain.Customer;
import com.bank.atm.session.AtmSession;

import java.util.ArrayList;
import java.util.List;

/** {@code login [name]}: logs in, registering the customer on first use. */
public final class LoginCommand implements Command {

    private final Bank bank;
    private final AtmSession session;
    private final AccountPresenter presenter;

    public LoginCommand(Bank bank, AtmSession session, AccountPresenter presenter) {
        this.bank = bank;
        this.session = session;
        this.presenter = presenter;
    }

    @Override
    public String name() {
        return "login";
    }

    @Override
    public String usage() {
        return "login [name]";
    }

    @Override
    public String description() {
        return "Logs in as this customer and creates the customer if not exist";
    }

    @Override
    public CommandResult execute(List<String> args) {
        requireArgumentCount(args, 1);
        // Reject before registering, so a refused login does not create a customer as a side effect.
        session.requireLoggedOut();
        Customer customer = bank.findOrRegister(args.get(0));
        session.login(customer);

        List<String> lines = new ArrayList<>();
        lines.add("Hello, " + customer.name() + "!");
        lines.addAll(presenter.summary(bank.summaryOf(customer)));
        return CommandResult.of(lines);
    }
}
