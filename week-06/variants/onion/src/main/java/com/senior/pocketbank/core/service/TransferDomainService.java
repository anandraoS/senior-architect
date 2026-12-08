package com.senior.pocketbank.core.service;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.InsufficientFundsException;
import com.senior.pocketbank.core.model.InvalidAmountException;
import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.model.SameAccountException;
import com.senior.pocketbank.core.model.Transfer;

/**
 * Domain service: the business rules of a transfer, with no storage, no transaction and no framework. It validates the
 * request, decides the new balances and produces the transfer record and its two ledger lines. WHEN to load, store and
 * commit is the application ring's concern; WHAT is allowed is decided here.
 */
public final class TransferDomainService {

    /** Smallest transferable amount in minor units. */
    public static final long MIN_AMOUNT_MINOR = 1L;

    /** Largest transferable amount in minor units (INR 1,000,000.00). */
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;

    /**
     * The outcome of applying the rules: both accounts as they will be stored.
     *
     * @param source      the debited account with its new balance
     * @param target      the credited account with its new balance
     * @param amountMinor the moved amount
     */
    public record Plan(Account source, Account target, long amountMinor) {
    }

    /**
     * Checks the rules that need no stored state: the amount range first, then distinct accounts.
     *
     * @param fromAccount debited account id
     * @param toAccount   credited account id
     * @param amountMinor amount in minor units
     * @throws InvalidAmountException when the amount is outside 1..100000000
     * @throws SameAccountException   when both ids are equal
     */
    public void validateRequest(String fromAccount, String toAccount, long amountMinor) {
        if (amountMinor < MIN_AMOUNT_MINOR || amountMinor > MAX_AMOUNT_MINOR) {
            throw new InvalidAmountException(amountMinor);
        }
        if (fromAccount.equals(toAccount)) {
            throw new SameAccountException(fromAccount);
        }
    }

    /**
     * Applies the funds rule and computes the new balances. A transfer of exactly the balance is allowed. The arguments
     * are not modified (accounts are immutable values).
     *
     * @param source      the account to debit, as loaded
     * @param target      the account to credit, as loaded
     * @param amountMinor the validated amount
     * @return the new state of both accounts
     * @throws InsufficientFundsException when the source balance is below the amount
     */
    public Plan plan(Account source, Account target, long amountMinor) {
        if (source.balanceMinor() < amountMinor) {
            throw new InsufficientFundsException(source.id(), source.balanceMinor(), amountMinor);
        }
        Account debited = source.withBalance(source.balanceMinor() - amountMinor);
        Account credited = target.withBalance(Math.addExact(target.balanceMinor(), amountMinor));
        return new Plan(debited, credited, amountMinor);
    }

    /**
     * Builds the transfer record of an applied plan.
     *
     * @param transferId     the new transfer id
     * @param idempotencyKey the client's key
     * @param requestHash    the request fingerprint
     * @param plan           the applied plan
     * @param createdAt      creation instant as UTC ISO-8601 text with seconds
     * @return the transfer
     */
    public Transfer transferOf(String transferId, String idempotencyKey, String requestHash, Plan plan, String createdAt) {
        return new Transfer(transferId, idempotencyKey, requestHash, plan.source().id(), plan.target().id(),
                plan.amountMinor(), plan.source().balanceMinor(), plan.target().balanceMinor(), createdAt);
    }

    /**
     * The DEBIT ledger line of a transfer.
     *
     * @param transfer the transfer
     * @return the line on the source account
     */
    public LedgerEntry debitEntry(Transfer transfer) {
        return new LedgerEntry(transfer.id(), transfer.fromAccount(), LedgerEntry.Direction.DEBIT, transfer.amountMinor(),
                transfer.fromBalanceMinor());
    }

    /**
     * The CREDIT ledger line of a transfer.
     *
     * @param transfer the transfer
     * @return the line on the target account
     */
    public LedgerEntry creditEntry(Transfer transfer) {
        return new LedgerEntry(transfer.id(), transfer.toAccount(), LedgerEntry.Direction.CREDIT, transfer.amountMinor(),
                transfer.toBalanceMinor());
    }
}
