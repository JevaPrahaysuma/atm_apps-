package com.bank.atm.cli.command;

import com.bank.atm.cli.AccountPresenter;
import com.bank.atm.cli.Command;
import com.bank.atm.cli.CommandResult;
import com.bank.atm.domain.Bank;
import com.bank.atm.domain.Customer;
import com.bank.atm.domain.Money;
import com.bank.atm.domain.TransferResult;
import com.bank.atm.session.AtmSession;

import java.util.ArrayList;
import java.util.List;

/** {@code transfer [target] [amount]}: sends money, owing the target whatever the balance cannot cover. */
public final class TransferCommand implements Command {

    private final Bank bank;
    private final AtmSession session;
    private final AccountPresenter presenter;

    public TransferCommand(Bank bank, AtmSession session, AccountPresenter presenter) {
        this.bank = bank;
        this.session = session;
        this.presenter = presenter;
    }

    @Override
    public String name() {
        return "transfer";
    }

    @Override
    public String usage() {
        return "transfer [target] [amount]";
    }

    @Override
    public String description() {
        return "Transfers this amount from the logged in customer to the target customer";
    }

    @Override
    public CommandResult execute(List<String> args) {
        requireArgumentCount(args, 2);
        Customer customer = session.requireCustomer();
        Money amount = Money.parsePositive(args.get(1));

        TransferResult result = bank.transfer(customer, args.get(0), amount);

        List<String> lines = new ArrayList<>();
        if (result.transferred().isPositive()) {
            lines.add(presenter.transferred(result.transferred(), result.target().name()));
        }
        lines.addAll(presenter.summary(result.account()));
        return CommandResult.of(lines);
    }
}
