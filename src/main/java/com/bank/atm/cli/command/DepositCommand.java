package com.bank.atm.cli.command;

import com.bank.atm.cli.AccountPresenter;
import com.bank.atm.cli.Command;
import com.bank.atm.cli.CommandResult;
import com.bank.atm.domain.Bank;
import com.bank.atm.domain.Customer;
import com.bank.atm.domain.Debt;
import com.bank.atm.domain.DepositResult;
import com.bank.atm.domain.Money;
import com.bank.atm.session.AtmSession;

import java.util.ArrayList;
import java.util.List;

/** {@code deposit [amount]}: adds money, automatically repaying outstanding debts first. */
public final class DepositCommand implements Command {

    private final Bank bank;
    private final AtmSession session;
    private final AccountPresenter presenter;

    public DepositCommand(Bank bank, AtmSession session, AccountPresenter presenter) {
        this.bank = bank;
        this.session = session;
        this.presenter = presenter;
    }

    @Override
    public String name() {
        return "deposit";
    }

    @Override
    public String usage() {
        return "deposit [amount]";
    }

    @Override
    public String description() {
        return "Deposits this amount to the logged in customer";
    }

    @Override
    public CommandResult execute(List<String> args) {
        requireArgumentCount(args, 1);
        Customer customer = session.requireCustomer();
        Money amount = Money.parsePositive(args.get(0));

        DepositResult result = bank.deposit(customer, amount);

        List<String> lines = new ArrayList<>();
        for (Debt repayment : result.repayments()) {
            lines.add(presenter.transferred(repayment.amount(), repayment.creditor().name()));
        }
        lines.addAll(presenter.summary(result.account()));
        return CommandResult.of(lines);
    }
}
