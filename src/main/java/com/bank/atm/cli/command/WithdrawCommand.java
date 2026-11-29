package com.bank.atm.cli.command;

import com.bank.atm.cli.AccountPresenter;
import com.bank.atm.cli.Command;
import com.bank.atm.cli.CommandResult;
import com.bank.atm.domain.Bank;
import com.bank.atm.domain.Customer;
import com.bank.atm.domain.Money;
import com.bank.atm.session.AtmSession;

import java.util.List;

/** {@code withdraw [amount]}: takes cash out; never more than the balance. */
public final class WithdrawCommand implements Command {

    private final Bank bank;
    private final AtmSession session;
    private final AccountPresenter presenter;

    public WithdrawCommand(Bank bank, AtmSession session, AccountPresenter presenter) {
        this.bank = bank;
        this.session = session;
        this.presenter = presenter;
    }

    @Override
    public String name() {
        return "withdraw";
    }

    @Override
    public String usage() {
        return "withdraw [amount]";
    }

    @Override
    public String description() {
        return "Withdraws this amount from the logged in customer";
    }

    @Override
    public CommandResult execute(List<String> args) {
        requireArgumentCount(args, 1);
        Customer customer = session.requireCustomer();
        Money amount = Money.parsePositive(args.get(0));
        return CommandResult.of(presenter.summary(bank.withdraw(customer, amount)));
    }
}
