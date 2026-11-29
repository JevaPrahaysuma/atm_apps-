package com.bank.atm.cli;

import com.bank.atm.domain.AccountSummary;
import com.bank.atm.domain.Debt;
import com.bank.atm.domain.Money;

import java.util.ArrayList;
import java.util.List;

/** Turns domain results into the text lines shown to the user. Single place for wording. */
public final class AccountPresenter {

    public List<String> summary(AccountSummary account) {
        List<String> lines = new ArrayList<>();
        lines.add("Your balance is " + account.balance());
        for (Debt debt : account.owedTo()) {
            lines.add("Owed " + debt.amount() + " to " + debt.creditor().name());
        }
        for (Debt debt : account.owedFrom()) {
            lines.add("Owed " + debt.amount() + " from " + debt.debtor().name());
        }
        return lines;
    }

    public String transferred(Money amount, String targetName) {
        return "Transferred " + amount + " to " + targetName;
    }
}
