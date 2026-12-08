package com.senior.pocketbank.usecase;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.AccountNotFoundException;
import com.senior.pocketbank.entity.IdempotencyKeyReusedException;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.entity.RequestFingerprint;
import com.senior.pocketbank.entity.TransferRecord;
import com.senior.pocketbank.entity.TransferRules;

/**
 * Use-case ring, interactor of {@link TransferMoney}: the application-specific rules of one transfer.
 *
 * <p>Order of checks (the contract): key format, amount range, distinct accounts; then, INSIDE the transaction, the
 * idempotency lookup (replay or reuse), the existence of the source and then of the destination, the funds, and finally the
 * apply steps. The interactor owns the transaction scope: it wraps the lookup/apply steps in
 * {@link TransactionBoundary#execute} and never learns whether that is JDBC or a memory snapshot.
 *
 * <p>Locks are taken FIRST in the unit ({@link AccountGateway#lockForUpdate}, ascending id order inside the adapter). That
 * makes two concurrent requests with the same key line up: the second one waits for the lock, then finds the stored
 * transfer and answers a replay. If a gateway still reports a duplicate key (another account pair, another process), the
 * whole unit is run once more and then finds the stored transfer.
 *
 * <p>Collaborators arrive through the constructor as ports and values: there is no Spring, no JDBC, no HTTP here.
 */
public final class TransferMoneyInteractor implements TransferMoney {

    private final AccountGateway accounts;
    private final TransferGateway transfers;
    private final LedgerGateway ledger;
    private final TransactionBoundary transactions;
    private final FaultPoint faults;
    private final Clock clock;

    /**
     * Creates the interactor.
     *
     * @param accounts     account gateway
     * @param transfers    transfer gateway
     * @param ledger       ledger gateway
     * @param transactions the transaction scope
     * @param faults       the failure-injection seam
     * @param clock        time source (creation time is truncated to seconds)
     */
    public TransferMoneyInteractor(AccountGateway accounts, TransferGateway transfers, LedgerGateway ledger,
                                   TransactionBoundary transactions, FaultPoint faults, Clock clock) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.transactions = transactions;
        this.faults = faults;
        this.clock = clock;
    }

    @Override
    public void execute(TransferRequest request, TransferOutputBoundary output) {
        Outcome outcome;
        try {
            outcome = attempt(request);
        } catch (RuntimeException e) {
            // Domain rule violations get their own kind; anything else (an injected fault, a storage error) is a
            // transfer_failed. The transaction boundary has already undone every change when we get here.
            output.presentFailure(new TransferFailure(FailureKind.of(e), e));
            return;
        }
        TransferResponse response = TransferResponse.from(outcome.transfer());
        if (outcome.replay()) {
            output.presentReplay(response);
        } else {
            output.presentSuccess(response);
        }
    }

    private Outcome attempt(TransferRequest request) {
        TransferRules.checkIdempotencyKey(request.idempotencyKey());
        TransferRules.checkAmount(request.amountMinor());
        TransferRules.checkDistinct(request.fromAccount(), request.toAccount());
        try {
            return transactions.execute(() -> applyOnce(request));
        } catch (DuplicateIdempotencyKeyException race) {
            // The competing request committed first. Its row is visible now, so the second run ends as a replay (or a reuse).
            return transactions.execute(() -> applyOnce(request));
        }
    }

    private Outcome applyOnce(TransferRequest request) {
        List<Account> locked = accounts.lockForUpdate(request.fromAccount(), request.toAccount());

        String fingerprint = RequestFingerprint.of(request.fromAccount(), request.toAccount(), request.amountMinor());
        Optional<TransferRecord> known = transfers.findByIdempotencyKey(request.idempotencyKey());
        if (known.isPresent()) {
            if (!known.get().isSameRequest(fingerprint)) {
                throw new IdempotencyKeyReusedException();
            }
            return new Outcome(known.get(), true);
        }

        Account from = pick(locked, request.fromAccount());
        Account to = pick(locked, request.toAccount());
        TransferRules.Plan plan = TransferRules.plan(from, to, request.amountMinor());

        accounts.save(plan.from());
        faults.reach(FailurePoint.AFTER_DEBIT);
        accounts.save(plan.to());

        String transferId = transfers.nextId();
        TransferRecord record = new TransferRecord(transferId, request.idempotencyKey(), fingerprint, from.id(), to.id(),
                request.amountMinor(), plan.from().balanceMinor(), plan.to().balanceMinor(),
                clock.instant().truncatedTo(ChronoUnit.SECONDS));
        transfers.insert(record);
        ledger.append(LedgerEntry.debit(transferId, from.id(), request.amountMinor(), plan.from().balanceMinor()));
        ledger.append(LedgerEntry.credit(transferId, to.id(), request.amountMinor(), plan.to().balanceMinor()));
        faults.reach(FailurePoint.AFTER_CREDIT);
        return new Outcome(record, false);
    }

    private static Account pick(List<Account> locked, String id) {
        for (Account account : locked) {
            if (account.id().equals(id)) {
                return account;
            }
        }
        throw new AccountNotFoundException();
    }

    private record Outcome(TransferRecord transfer, boolean replay) {
    }
}
