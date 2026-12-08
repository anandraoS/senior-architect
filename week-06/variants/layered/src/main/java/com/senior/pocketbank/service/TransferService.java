package com.senior.pocketbank.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.AccountNotFoundException;
import com.senior.pocketbank.model.Direction;
import com.senior.pocketbank.model.IdempotencyKeyReusedException;
import com.senior.pocketbank.model.Ids;
import com.senior.pocketbank.model.InsufficientFundsException;
import com.senior.pocketbank.model.InvalidAmountException;
import com.senior.pocketbank.model.SameAccountException;
import com.senior.pocketbank.model.TransferCommand;
import com.senior.pocketbank.model.TransferNotFoundException;
import com.senior.pocketbank.model.TransferRecord;
import com.senior.pocketbank.model.TransferResult;
import com.senior.pocketbank.repository.AccountRepository;
import com.senior.pocketbank.repository.LedgerRepository;
import com.senior.pocketbank.repository.TransferRepository;

/**
 * The transfer use case (architectural role: business logic of the SERVICE layer in a classic n-tier design).
 *
 * <p>What this class shows, honestly: the business rules sit next to the data layer's CONCRETE classes
 * ({@link AccountRepository}, {@link TransferRepository}, {@link LedgerRepository}), and the transaction is declared with
 * the framework annotation {@link Transactional} right here. There is no inner circle: this class cannot be created
 * without a {@code JdbcClient} behind its repositories, so its rules are exercised through the contract suite and through
 * tests against a real database; only the static pieces ({@link #validate}, {@link IdempotencyHasher}) are plain.
 *
 * <p>Order of the checks (identical in every variant): amount range, same account, then inside the transaction the
 * idempotency lookup (replay or reuse), account existence (source first, then destination), funds, apply.
 *
 * <p>Locking: both account rows are locked with one {@code SELECT ... ORDER BY id FOR UPDATE}, so opposite transfers take
 * the locks in the same order and cannot deadlock. The idempotency lookup is repeated right after the locks: a concurrent
 * request with the same key that held the locks has committed by then, so the second lookup sees it and this request
 * becomes a replay instead of failing on funds or on the unique constraint. The unique constraint stays as the last
 * line of defence (different accounts, same key): the repository raises an exception that leaves this method, the
 * transaction rolls back, and the web layer re-reads the key through {@link #replayAfterRace}.
 */
@Service
public class TransferService {

    /** Smallest allowed amount: 1 minor unit. */
    public static final long MIN_AMOUNT_MINOR = 1L;

    /** Largest allowed amount: INR 1,000,000.00. */
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;

    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LedgerRepository ledger;
    private final FaultPoint faultPoint;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param accounts   account rows
     * @param transfers  transfer rows and the id sequence
     * @param ledger     ledger lines
     * @param faultPoint the lab's failure seam (a no-op while no failure is armed)
     * @param clock      time source
     */
    public TransferService(AccountRepository accounts, TransferRepository transfers, LedgerRepository ledger,
                           FaultPoint faultPoint, Clock clock) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.faultPoint = faultPoint;
        this.clock = clock;
    }

    /**
     * Moves money between two accounts, or answers a replay of an earlier identical request. One database transaction:
     * any exception that leaves this method (a business error, an injected failure, a unique violation) rolls everything
     * back, declaratively.
     *
     * @param command the request (its key already has the right format)
     * @return the stored transfer and whether it was a replay
     */
    @Transactional
    public TransferResult transfer(TransferCommand command) {
        validate(command.fromAccount(), command.toAccount(), command.amountMinor());
        String hash = IdempotencyHasher.hash(command.fromAccount(), command.toAccount(), command.amountMinor());

        Optional<TransferRecord> known = transfers.findByKey(command.idempotencyKey());
        if (known.isPresent()) {
            return resolveKnown(known.get(), hash);
        }

        if (!Ids.isAccountId(command.fromAccount()) || !Ids.isAccountId(command.toAccount())) {
            throw new AccountNotFoundException();
        }
        List<Account> locked = accounts.lockForUpdate(command.fromAccount(), command.toAccount());
        Account source = pick(locked, command.fromAccount());
        Account target = pick(locked, command.toAccount());

        // Second lookup under the locks (see the class comment): a duplicate that held the locks has committed.
        known = transfers.findByKey(command.idempotencyKey());
        if (known.isPresent()) {
            return resolveKnown(known.get(), hash);
        }

        if (source.balanceMinor() < command.amountMinor()) {
            throw new InsufficientFundsException();
        }
        long newSource = source.balanceMinor() - command.amountMinor();
        long newTarget = target.balanceMinor() + command.amountMinor();

        accounts.updateBalance(source.id(), newSource);
        faultPoint.reach(FailurePoint.AFTER_DEBIT);
        accounts.updateBalance(target.id(), newTarget);

        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.SECONDS);
        TransferRecord record = new TransferRecord(transfers.nextId(), command.idempotencyKey(), hash,
                source.id(), target.id(), command.amountMinor(), newSource, newTarget, now);
        transfers.insert(record);
        ledger.insert(record.id(), source.id(), Direction.DEBIT, command.amountMinor(), newSource);
        ledger.insert(record.id(), target.id(), Direction.CREDIT, command.amountMinor(), newTarget);
        faultPoint.reach(FailurePoint.AFTER_CREDIT);
        return new TransferResult(record, false);
    }

    /**
     * Answers a request whose first attempt lost the idempotency race: re-reads the key in a NEW transaction (the failed
     * one was aborted). Must be called from outside this class, through the proxy, after
     * {@link #transfer(TransferCommand)} threw the repository's race exception.
     *
     * @param command the same request
     * @return the replay of the winner's transfer
     */
    @Transactional(readOnly = true)
    public TransferResult replayAfterRace(TransferCommand command) {
        String hash = IdempotencyHasher.hash(command.fromAccount(), command.toAccount(), command.amountMinor());
        TransferRecord stored = transfers.findByKey(command.idempotencyKey()).orElseThrow(
                () -> new IllegalStateException("unique violation on the idempotency key but no stored transfer was found"));
        return resolveKnown(stored, hash);
    }

    /**
     * One stored transfer.
     *
     * @param id a transfer id; an ill-formed id is simply "not found"
     * @return the transfer
     */
    @Transactional(readOnly = true)
    public TransferRecord find(String id) {
        if (!Ids.isTransferId(id)) {
            throw new TransferNotFoundException();
        }
        return transfers.findById(id).orElseThrow(TransferNotFoundException::new);
    }

    /**
     * The static request rules: the amount range first, then source and destination must differ. Plain Java, so tests can
     * call it without a database or a Spring context.
     *
     * @param fromAccount debited account id
     * @param toAccount   credited account id
     * @param amountMinor amount in minor units
     */
    public static void validate(String fromAccount, String toAccount, long amountMinor) {
        if (amountMinor < MIN_AMOUNT_MINOR || amountMinor > MAX_AMOUNT_MINOR) {
            throw new InvalidAmountException(MIN_AMOUNT_MINOR, MAX_AMOUNT_MINOR);
        }
        if (fromAccount.equals(toAccount)) {
            throw new SameAccountException();
        }
    }

    private static TransferResult resolveKnown(TransferRecord stored, String requestHash) {
        if (!stored.requestHash().equals(requestHash)) {
            throw new IdempotencyKeyReusedException();
        }
        return new TransferResult(stored, true);
    }

    private static Account pick(List<Account> rows, String id) {
        for (Account row : rows) {
            if (row.id().equals(id)) {
                return row;
            }
        }
        throw new AccountNotFoundException();
    }
}
