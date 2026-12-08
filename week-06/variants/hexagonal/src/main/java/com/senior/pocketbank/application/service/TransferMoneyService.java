package com.senior.pocketbank.application.service;

import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.port.out.FaultPort;
import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.SaveAccountsPort;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Transfer;
import com.senior.pocketbank.domain.TransferPolicy;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;

/**
 * Application service implementing the {@link TransferMoneyUseCase} input port. A PLAIN class: no annotation, no
 * framework import, no transaction code. It orchestrates the domain rules and the output ports in the order fixed by the
 * HTTP contract. Atomicity is NOT its business: the composition root wraps the whole call in a transaction (decorator
 * {@code TransactionalTransferUseCase}), which is exactly why this class can be tested with plain in-memory port fakes.
 *
 * <p>Order: key present then valid, amount range, distinct accounts; then idempotency lookup (replay or reuse), source
 * account, target account, funds; then the writes. A request that is rejected before the writes stores nothing.
 */
public class TransferMoneyService implements TransferMoneyUseCase {

    private final LoadAccountsPort loadAccounts;
    private final SaveAccountsPort saveAccounts;
    private final TransferStorePort transfers;
    private final LedgerPort ledger;
    private final FaultPort faults;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param loadAccounts reading and locking accounts
     * @param saveAccounts writing balances
     * @param transfers    transfer store and id sequence
     * @param ledger       ledger
     * @param faults       failure-injection seam
     * @param clock        time source
     */
    public TransferMoneyService(LoadAccountsPort loadAccounts, SaveAccountsPort saveAccounts,
                                TransferStorePort transfers, LedgerPort ledger, FaultPort faults, Clock clock) {
        this.loadAccounts = loadAccounts;
        this.saveAccounts = saveAccounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.faults = faults;
        this.clock = clock;
    }

    @Override
    public Result transfer(Command command) {
        TransferPolicy.requireIdempotencyKey(command.idempotencyKey());
        TransferPolicy.requireAmountInRange(command.amountMinor());
        TransferPolicy.requireDistinctAccounts(command.fromAccount(), command.toAccount());

        String from = command.fromAccount();
        String to = command.toAccount();
        long amount = command.amountMinor();
        String hash = TransferPolicy.requestHash(from, to, amount);

        // Idempotency first: a replay must win even if the balances changed since (and before any account lookup).
        Optional<Result> earlier = earlierResult(command.idempotencyKey(), hash);
        if (earlier.isPresent()) {
            return earlier.get();
        }

        Map<String, Account> locked = loadAccounts.loadPairForUpdate(from, to);
        // Look again now that the account rows are locked. A concurrent request with the same key may have committed
        // while this one waited for the lock; it may even have spent the whole balance, and the answer must then still
        // be the replay, not insufficient_funds. (The unique key on the transfer row remains the last arbiter.)
        earlier = earlierResult(command.idempotencyKey(), hash);
        if (earlier.isPresent()) {
            return earlier.get();
        }
        Account source = locked.get(from);
        if (source == null) {
            throw new DomainException.AccountNotFound();
        }
        Account target = locked.get(to);
        if (target == null) {
            throw new DomainException.AccountNotFound();
        }
        TransferPolicy.requireFunds(source, amount);

        Account debited = TransferPolicy.debit(source, amount);
        Account credited = TransferPolicy.credit(target, amount);
        String id = transfers.nextTransferId();
        Transfer transfer = new Transfer(id, command.idempotencyKey(), hash, from, to, amount,
                debited.balanceMinor(), credited.balanceMinor(), Instant.now(clock).truncatedTo(ChronoUnit.SECONDS));

        // The transfer row goes first: a concurrent duplicate key fails here, before any balance was touched, and the
        // ledger lines (which reference the transfer) can follow.
        transfers.saveTransfer(transfer);
        saveAccounts.saveAccount(debited);
        faults.reach(FailurePoint.AFTER_DEBIT);
        saveAccounts.saveAccount(credited);
        ledger.append(LedgerEntry.debit(id, debited, amount));
        ledger.append(LedgerEntry.credit(id, credited, amount));
        faults.reach(FailurePoint.AFTER_CREDIT);
        return new Result(Views.transfer(transfer), false);
    }

    /** The replay of an earlier identical request, or a key reuse failure, or empty when the key is new. */
    private Optional<Result> earlierResult(String key, String hash) {
        Optional<Transfer> existing = transfers.findByIdempotencyKey(key);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        if (!existing.get().requestHash().equals(hash)) {
            throw new DomainException.IdempotencyKeyReused();
        }
        return Optional.of(new Result(Views.transfer(existing.get()), true));
    }
}
