package com.senior.pocketbank.application;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.DomainException;
import com.senior.pocketbank.core.model.InsufficientFundsException;
import com.senior.pocketbank.core.model.InvalidAmountException;
import com.senior.pocketbank.core.model.SameAccountException;
import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FaultPoint;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;
import com.senior.pocketbank.core.service.IdempotencyHasher;
import com.senior.pocketbank.core.service.TransferDomainService;

/**
 * Application service (second ring): orchestrates the transfer use case. TRANSACTION PLACEMENT: this class opens the unit
 * of work around the whole use case through the {@link UnitOfWork} interface that the domain ring owns; it has no
 * annotation and no transaction manager. The business rules themselves live in {@link TransferDomainService}.
 *
 * <p>Order of checks (identical in all variants): key present, key valid, amount range, same account (all before the
 * transaction), then INSIDE it: idempotency lookup, source account, target account, funds, apply. A rejected request stores
 * nothing, so its key stays free.
 */
public final class TransferApplicationService {

    private static final Pattern KEY_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");
    private static final String STATUS_COMPLETED = "COMPLETED";

    private final TransferDomainService domain;
    private final UnitOfWork unitOfWork;
    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final LedgerRepository ledger;
    private final FaultPoint faults;
    private final Clock clock;

    /**
     * Creates the service (the composition root of the outer ring supplies every collaborator).
     *
     * @param domain     the transfer rules
     * @param unitOfWork the transaction boundary, an interface of the domain ring
     * @param accounts   account persistence interface
     * @param transfers  transfer persistence interface
     * @param ledger     ledger persistence interface
     * @param faults     failure-injection seam
     * @param clock      time source
     */
    public TransferApplicationService(TransferDomainService domain, UnitOfWork unitOfWork, AccountRepository accounts,
                                      TransferRepository transfers, LedgerRepository ledger, FaultPoint faults,
                                      Clock clock) {
        this.domain = domain;
        this.unitOfWork = unitOfWork;
        this.accounts = accounts;
        this.transfers = transfers;
        this.ledger = ledger;
        this.faults = faults;
        this.clock = clock;
    }

    /**
     * Executes a transfer, or answers a replay of an earlier identical request.
     *
     * @param command the request
     * @return the transfer and whether it was a replay
     * @throws ApplicationException for every expected failure; any unexpected failure arrives as
     *                              {@link TransferFailedException} after the unit of work rolled back
     */
    public TransferResult transfer(TransferCommand command) {
        try {
            return execute(command);
        } catch (ApplicationException e) {
            throw e;
        } catch (DomainException e) {
            throw translate(e);
        } catch (RuntimeException e) {
            throw new TransferFailedException(e);
        }
    }

    /**
     * Reads one stored transfer.
     *
     * @param transferId the transfer id, any text
     * @return the transfer
     * @throws NotFoundException when the id is ill-formed or unknown
     */
    public TransferView get(String transferId) {
        if (!Transfer.isValidId(transferId)) {
            throw NotFoundException.transfer();
        }
        return unitOfWork.inReadOnlyTransaction(() -> transfers.findById(transferId)
                .map(TransferApplicationService::toView)
                .orElseThrow(NotFoundException::transfer));
    }

    private TransferResult execute(TransferCommand command) {
        String key = requireValidKey(command.idempotencyKey());
        domain.validateRequest(command.fromAccount(), command.toAccount(), command.amountMinor());
        String hash = IdempotencyHasher.fingerprint(command.fromAccount(), command.toAccount(), command.amountMinor());
        try {
            return unitOfWork.inTransaction(() -> applyOrReplay(command, key, hash));
        } catch (DuplicateIdempotencyKeyException raced) {
            // Two requests with the same key ran at once; the other one committed first and this unit of work was rolled
            // back. Read the winner in a fresh unit of work and answer as a replay (or a reuse), never as a 500.
            return unitOfWork.inTransaction(() -> replayAfterRace(key, hash));
        }
    }

    private TransferResult applyOrReplay(TransferCommand command, String key, String hash) {
        Optional<Transfer> existing = transfers.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return outcomeOfExistingKey(existing.get(), hash);
        }
        List<Account> locked = accounts.lockForTransfer(command.fromAccount(), command.toAccount());
        // A request with the same key may have committed while this one waited for the account locks (read committed:
        // the lookup above could not see it, the locked rows already reflect it). Look again, so that a replay still wins
        // over "insufficient funds" of the later state, exactly as it does without concurrency.
        Optional<Transfer> committedMeanwhile = transfers.findByIdempotencyKey(key);
        if (committedMeanwhile.isPresent()) {
            return outcomeOfExistingKey(committedMeanwhile.get(), hash);
        }
        Account source = pick(locked, command.fromAccount());
        Account target = pick(locked, command.toAccount());

        TransferDomainService.Plan plan = domain.plan(source, target, command.amountMinor());
        String transferId = transfers.nextTransferId();
        Transfer transfer = domain.transferOf(transferId, key, hash, plan, now());

        transfers.save(transfer);
        accounts.save(plan.source());
        ledger.append(domain.debitEntry(transfer));
        faults.reach(FailurePoint.AFTER_DEBIT);
        accounts.save(plan.target());
        ledger.append(domain.creditEntry(transfer));
        faults.reach(FailurePoint.AFTER_CREDIT);
        return new TransferResult(toView(transfer), false);
    }

    private TransferResult replayAfterRace(String key, String hash) {
        Transfer winner = transfers.findByIdempotencyKey(key)
                .orElseThrow(() -> new IllegalStateException("a duplicate key was reported but no transfer holds it"));
        return outcomeOfExistingKey(winner, hash);
    }

    /** The same request replays the stored transfer; a different request must not reuse the key. */
    private static TransferResult outcomeOfExistingKey(Transfer stored, String hash) {
        if (!stored.requestHash().equals(hash)) {
            throw RuleViolationException.idempotencyKeyReused();
        }
        return new TransferResult(toView(stored), true);
    }

    private static Account pick(List<Account> locked, String id) {
        for (Account account : locked) {
            if (account.id().equals(id)) {
                return account;
            }
        }
        throw NotFoundException.account();
    }

    private static String requireValidKey(String key) {
        if (key == null) {
            throw InvalidInputException.idempotencyKeyRequired();
        }
        if (!KEY_PATTERN.matcher(key).matches()) {
            throw InvalidInputException.invalidIdempotencyKey();
        }
        return key;
    }

    /** The one place where a domain rule violation becomes an application error. */
    private static ApplicationException translate(DomainException e) {
        if (e instanceof InvalidAmountException) {
            return RuleViolationException.invalidAmount();
        }
        if (e instanceof SameAccountException) {
            return RuleViolationException.sameAccount();
        }
        if (e instanceof InsufficientFundsException) {
            return RuleViolationException.insufficientFunds();
        }
        return new TransferFailedException(e);
    }

    private String now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private static TransferView toView(Transfer t) {
        return new TransferView(t.id(), t.fromAccount(), t.toAccount(), t.amountMinor(), STATUS_COMPLETED,
                t.fromBalanceMinor(), t.toBalanceMinor(), t.createdAt());
    }
}
