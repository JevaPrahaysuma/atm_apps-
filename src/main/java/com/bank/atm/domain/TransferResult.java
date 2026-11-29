package com.bank.atm.domain;

/**
 * Outcome of a transfer. The requested amount is always fully accounted for:
 * {@code requested = offsetAgainstDebt + transferred + addedDebt}.
 *
 * @param target            recipient of the transfer
 * @param offsetAgainstDebt part that cancelled debt the recipient owed the sender (no money moved)
 * @param transferred       part actually moved from the sender's balance to the recipient
 * @param addedDebt         part the sender could not cover, now owed to the recipient
 * @param account           the sender's position afterwards
 */
public record TransferResult(
        Customer target,
        Money offsetAgainstDebt,
        Money transferred,
        Money addedDebt,
        AccountSummary account) {
}
