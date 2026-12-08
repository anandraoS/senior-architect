package com.senior.pocketbank.engine.jdbc;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.domain.FailAt;
import com.senior.pocketbank.domain.IdempotencyConflictException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.InsufficientFundsException;
import com.senior.pocketbank.domain.Isolation;
import com.senior.pocketbank.domain.LockOrder;
import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.domain.UnknownAccountException;
import com.senior.pocketbank.port.TransferEngine;

/**
 * The primary write path: plain SQL through {@link JdbcClient} inside a {@link TransactionTemplate}. {@link #transfer} performs
 * exactly ONE attempt in ONE transaction at the requested isolation level; retry lives in {@code TransferService}.
 *
 * <p>Inside the transaction: idempotency pre-check, money movement per {@link Strategy} and {@link LockOrder}, the
 * {@code transfers} row, the two ledger lines (DEBIT first), the {@code failAt} hooks. Anything thrown rolls back every leg.
 *
 * <p>The idempotency race: two requests with the same key can both pass the pre-check. The loser fails on the unique
 * constraint when it inserts the {@code transfers} row. PostgreSQL has aborted that transaction by then, so the violation is
 * caught OUTSIDE the template and the key is re-read in a NEW short transaction, which yields the winner's result (replay) or
 * an {@link IdempotencyConflictException}; it is never an error.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc", matchIfMissing = true)
public class JdbcTransferEngine implements TransferEngine {

    /** Name given explicitly to the unique constraint in schema.sql. */
    static final String IDEMPOTENCY_CONSTRAINT = "transfers_idempotency_key_key";

    private static final String INJECTED_MESSAGE = "injected failure; all legs rolled back";

    private final JdbcClient jdbc;
    private final Clock clock;
    /** One template per isolation level, all over the single transaction manager (check C-05). */
    private final Map<Isolation, TransactionTemplate> templates = new EnumMap<>(Isolation.class);

    public JdbcTransferEngine(
            JdbcClient jdbc, PlatformTransactionManager txManager, Clock clock, PocketBankProperties props) {
        this.jdbc = jdbc;
        this.clock = clock;
        for (Isolation isolation : Isolation.values()) {
            TransactionTemplate template = new TransactionTemplate(txManager);
            template.setIsolationLevel(level(isolation));
            template.setTimeout(props.transactionTimeoutSeconds());
            templates.put(isolation, template);
        }
    }

    @Override
    public TransferResult transfer(TransferCommand command, TransferOptions options) {
        TransactionTemplate template = templates.get(options.isolation());
        try {
            return template.execute(status -> attempt(command, options));
        } catch (RuntimeException e) {
            if (e instanceof RetryableTransferException) {
                throw e;
            }
            if (SqlStates.isUniqueViolation(e, IDEMPOTENCY_CONSTRAINT)) {
                return replayAfterRace(command, options, e);
            }
            if (e instanceof InsufficientFundsException) {
                // A concurrent duplicate of the same key may have committed between our pre-check and our guarded debit, which
                // then matched 0 rows. Such a request must end as a replay, never as an error for a transfer that committed.
                return replayOrRethrow(command, options, e);
            }
            Optional<RetryableTransferException.Kind> kind = SqlStates.classify(e);
            if (kind.isPresent()) {
                // Nothing was committed (also true for a commit-time 40001): a new attempt may succeed.
                throw new RetryableTransferException(kind.get(), "transfer attempt failed: " + kind.get(), e);
            }
            // 57014 (statement timeout), connection failures and everything else are left to ApiExceptionHandler.
            throw e;
        }
    }

    @Override
    public String name() {
        return "jdbc";
    }

    @Override
    public Set<Strategy> supportedStrategies() {
        return EnumSet.allOf(Strategy.class);
    }

    @Override
    public boolean supportsNonTransactional() {
        return false;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // one attempt
    // ---------------------------------------------------------------------------------------------------------------

    private TransferResult attempt(TransferCommand cmd, TransferOptions opt) {
        Optional<TransferResult> replay = findReplay(cmd, opt);
        if (replay.isPresent()) {
            return replay.get();
        }
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        Balances after = switch (opt.strategy()) {
            case CONDITIONAL_UPDATE -> conditionalUpdate(cmd, opt, now);
            case PESSIMISTIC -> pessimistic(cmd, opt, now);
            case OPTIMISTIC -> optimistic(cmd, opt, now);
            case UNSAFE_READ_MODIFY_WRITE -> unsafeReadModifyWrite(cmd, opt, now);
        };
        UUID transferId = UUID.randomUUID();
        jdbc.sql(JdbcSql.INSERT_TRANSFER)
                .param("id", transferId)
                .param("key", cmd.idempotencyKey())
                .param("from", cmd.from())
                .param("to", cmd.to())
                .param("amount", cmd.amountMinor())
                .param("now", now)
                .update();
        insertLedger(transferId, cmd.from(), "DEBIT", cmd.amountMinor(), after.from(), now);
        insertLedger(transferId, cmd.to(), "CREDIT", cmd.amountMinor(), after.to(), now);
        failIf(opt, FailAt.AFTER_LEDGER);
        return new TransferResult(
                transferId.toString(), cmd.from(), cmd.to(), cmd.amountMinor(), after.from(), after.to(), false, 1,
                opt.isolation().name());
    }

    /** Correct default: the funds check and the debit are one guarded UPDATE; credit is a plain relative UPDATE. */
    private Balances conditionalUpdate(TransferCommand cmd, TransferOptions opt, OffsetDateTime now) {
        requireBothExist(cmd);
        boolean debitFirst = debitFirst(cmd, opt);
        long fromBalance = 0L;
        long toBalance = 0L;
        for (int step = 0; step < 2; step++) {
            boolean debitStep = (step == 0) == debitFirst;
            if (debitStep) {
                fromBalance = debitGuarded(cmd, now);
                failIf(opt, FailAt.AFTER_DEBIT);
            } else {
                toBalance = adjust(cmd.to(), cmd.amountMinor(), now);
                failIf(opt, FailAt.AFTER_CREDIT);
            }
            if (step == 0) {
                pause(opt.gapMs());
            }
        }
        return new Balances(fromBalance, toBalance);
    }

    /** Row locks first, funds checked in Java under the locks, then plain relative updates. */
    private Balances pessimistic(TransferCommand cmd, TransferOptions opt, OffsetDateTime now) {
        long fromBalance;
        long toBalance;
        if (opt.lockOrder() == LockOrder.ID) {
            // One ordered statement: the rows are locked in ascending id order whatever the direction.
            List<Row> rows = jdbc.sql(JdbcSql.LOCK_BOTH_ORDERED)
                    .param("a", cmd.from())
                    .param("b", cmd.to())
                    .query((rs, n) -> new Row(rs.getString("id"), rs.getLong("balance_minor")))
                    .list();
            fromBalance = balanceOf(rows, cmd.from());
            toBalance = balanceOf(rows, cmd.to());
        } else {
            // Lab only: request order, with the optional gap between the two lock statements (opposite directions deadlock).
            fromBalance = lockOne(cmd.from());
            pause(opt.gapMs());
            toBalance = lockOne(cmd.to());
        }
        if (fromBalance < cmd.amountMinor()) {
            throw new InsufficientFundsException("insufficient funds in " + cmd.from());
        }
        boolean debitFirst = debitFirst(cmd, opt);
        long newFrom = 0L;
        long newTo = 0L;
        for (int step = 0; step < 2; step++) {
            boolean debitStep = (step == 0) == debitFirst;
            if (debitStep) {
                newFrom = adjust(cmd.from(), -cmd.amountMinor(), now);
                failIf(opt, FailAt.AFTER_DEBIT);
            } else {
                newTo = adjust(cmd.to(), cmd.amountMinor(), now);
                failIf(opt, FailAt.AFTER_CREDIT);
            }
            if (step == 0 && opt.lockOrder() == LockOrder.ID) {
                pause(opt.gapMs());
            }
        }
        return new Balances(newFrom, newTo);
    }

    /** No locks while reading; each write is guarded by the version that was read. A stale version is retryable. */
    private Balances optimistic(TransferCommand cmd, TransferOptions opt, OffsetDateTime now) {
        List<VersionedRow> rows = jdbc.sql(JdbcSql.READ_WITH_VERSION)
                .param("a", cmd.from())
                .param("b", cmd.to())
                .query((rs, n) -> new VersionedRow(rs.getString("id"), rs.getLong("balance_minor"), rs.getLong("version")))
                .list();
        VersionedRow from = versioned(rows, cmd.from());
        VersionedRow to = versioned(rows, cmd.to());
        if (from.balance() < cmd.amountMinor()) {
            throw new InsufficientFundsException("insufficient funds in " + cmd.from());
        }
        long newFrom = from.balance() - cmd.amountMinor();
        long newTo = to.balance() + cmd.amountMinor();
        boolean debitFirst = debitFirst(cmd, opt);
        for (int step = 0; step < 2; step++) {
            boolean debitStep = (step == 0) == debitFirst;
            if (debitStep) {
                writeIfVersion(from.id(), newFrom, from.version(), now);
                failIf(opt, FailAt.AFTER_DEBIT);
            } else {
                writeIfVersion(to.id(), newTo, to.version(), now);
                failIf(opt, FailAt.AFTER_CREDIT);
            }
            if (step == 0) {
                pause(opt.gapMs());
            }
        }
        return new Balances(newFrom, newTo);
    }

    /**
     * FLAWED lab baseline: read both balances with no lock, decide in Java, optionally wait (the gap widens the race window
     * between the read and the writes), then write ABSOLUTE values. At READ COMMITTED a concurrent transfer's effect is lost
     * (money is created or destroyed); at REPEATABLE READ and SERIALIZABLE PostgreSQL aborts the second writer with 40001.
     */
    private Balances unsafeReadModifyWrite(TransferCommand cmd, TransferOptions opt, OffsetDateTime now) {
        List<Row> rows = jdbc.sql(JdbcSql.READ_BALANCES)
                .param("a", cmd.from())
                .param("b", cmd.to())
                .query((rs, n) -> new Row(rs.getString("id"), rs.getLong("balance_minor")))
                .list();
        long fromBalance = balanceOf(rows, cmd.from());
        long toBalance = balanceOf(rows, cmd.to());
        if (fromBalance < cmd.amountMinor()) {
            throw new InsufficientFundsException("insufficient funds in " + cmd.from());
        }
        pause(opt.gapMs());
        long newFrom = fromBalance - cmd.amountMinor();
        long newTo = toBalance + cmd.amountMinor();
        boolean debitFirst = debitFirst(cmd, opt);
        for (int step = 0; step < 2; step++) {
            boolean debitStep = (step == 0) == debitFirst;
            if (debitStep) {
                writeAbsolute(cmd.from(), newFrom, now);
                failIf(opt, FailAt.AFTER_DEBIT);
            } else {
                writeAbsolute(cmd.to(), newTo, now);
                failIf(opt, FailAt.AFTER_CREDIT);
            }
        }
        return new Balances(newFrom, newTo);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // statements
    // ---------------------------------------------------------------------------------------------------------------

    /** Guarded debit: 0 rows means either the account is missing or the money is not there; the second write never runs. */
    private long debitGuarded(TransferCommand cmd, OffsetDateTime now) {
        Optional<Long> balance = jdbc.sql(JdbcSql.DEBIT_GUARDED)
                .param("amount", cmd.amountMinor())
                .param("now", now)
                .param("id", cmd.from())
                .query(Long.class)
                .optional();
        if (balance.isPresent()) {
            return balance.get();
        }
        if (!accountExists(cmd.from())) {
            throw new UnknownAccountException("unknown account: " + cmd.from());
        }
        throw new InsufficientFundsException("insufficient funds in " + cmd.from());
    }

    /** Relative update by a signed delta; returns the new balance. */
    private long adjust(String accountId, long delta, OffsetDateTime now) {
        Optional<Long> balance = jdbc.sql(JdbcSql.ADJUST)
                .param("delta", delta)
                .param("now", now)
                .param("id", accountId)
                .query(Long.class)
                .optional();
        return balance.orElseThrow(() -> new UnknownAccountException("unknown account: " + accountId));
    }

    private long lockOne(String accountId) {
        Optional<Long> balance = jdbc.sql(JdbcSql.LOCK_ONE).param("id", accountId).query(Long.class).optional();
        return balance.orElseThrow(() -> new UnknownAccountException("unknown account: " + accountId));
    }

    private void writeIfVersion(String accountId, long newBalance, long version, OffsetDateTime now) {
        int rows = jdbc.sql(JdbcSql.WRITE_IF_VERSION)
                .param("newBalance", newBalance)
                .param("now", now)
                .param("id", accountId)
                .param("version", version)
                .update();
        if (rows != 1) {
            // The caller returns immediately: the second write must never run after a 0-row first write.
            throw new RetryableTransferException(
                    RetryableTransferException.Kind.VERSION_CONFLICT, "account " + accountId + " changed since it was read", null);
        }
    }

    private void writeAbsolute(String accountId, long newBalance, OffsetDateTime now) {
        int rows = jdbc.sql(JdbcSql.WRITE_ABSOLUTE)
                .param("newBalance", newBalance)
                .param("now", now)
                .param("id", accountId)
                .update();
        if (rows != 1) {
            throw new UnknownAccountException("unknown account: " + accountId);
        }
    }

    private void insertLedger(
            UUID transferId, String accountId, String direction, long amount, long balanceAfter, OffsetDateTime now) {
        jdbc.sql(JdbcSql.INSERT_LEDGER)
                .param("transferId", transferId)
                .param("accountId", accountId)
                .param("direction", direction)
                .param("amount", amount)
                .param("balanceAfter", balanceAfter)
                .param("now", now)
                .update();
    }

    private void requireBothExist(TransferCommand cmd) {
        List<String> existing = jdbc.sql(JdbcSql.ACCOUNT_IDS_EXISTING)
                .param("a", cmd.from())
                .param("b", cmd.to())
                .query(String.class)
                .list();
        if (!existing.contains(cmd.from())) {
            throw new UnknownAccountException("unknown account: " + cmd.from());
        }
        if (!existing.contains(cmd.to())) {
            throw new UnknownAccountException("unknown account: " + cmd.to());
        }
    }

    private boolean accountExists(String accountId) {
        Long count = jdbc.sql(JdbcSql.ACCOUNT_EXISTS).param("id", accountId).query(Long.class).single();
        return count != null && count > 0L;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // idempotency
    // ---------------------------------------------------------------------------------------------------------------

    /** Returns the stored result for a known key with the same from/to/amount; throws for the same key with other values. */
    private Optional<TransferResult> findReplay(TransferCommand cmd, TransferOptions opt) {
        Optional<StoredTransfer> found = jdbc.sql(JdbcSql.FIND_TRANSFER_BY_KEY)
                .param("key", cmd.idempotencyKey())
                .query((rs, n) -> new StoredTransfer(
                        rs.getObject("id", UUID.class), rs.getString("from_account"), rs.getString("to_account"),
                        rs.getLong("amount_minor")))
                .optional();
        if (found.isEmpty()) {
            return Optional.empty();
        }
        StoredTransfer stored = found.get();
        if (!stored.from().equals(cmd.from()) || !stored.to().equals(cmd.to()) || stored.amount() != cmd.amountMinor()) {
            throw new IdempotencyConflictException("the Idempotency-Key was already used with a different from, to or amount");
        }
        List<BalanceLine> lines = jdbc.sql(JdbcSql.LEDGER_BALANCES_OF_TRANSFER)
                .param("transferId", stored.id())
                .query((rs, n) -> new BalanceLine(rs.getString("direction"), rs.getLong("balance_after_minor")))
                .list();
        Long fromBalance = null;
        Long toBalance = null;
        for (BalanceLine line : lines) {
            if ("DEBIT".equals(line.direction())) {
                fromBalance = line.balance();
            } else if ("CREDIT".equals(line.direction())) {
                toBalance = line.balance();
            }
        }
        if (fromBalance == null || toBalance == null) {
            throw new IllegalStateException("stored transfer " + stored.id() + " has no complete ledger pair");
        }
        return Optional.of(new TransferResult(
                stored.id().toString(), stored.from(), stored.to(), stored.amount(), fromBalance, toBalance, true, 1,
                opt.isolation().name()));
    }

    /** The losing side of an idempotency race: re-read the key in a fresh transaction (the failed one is aborted). */
    private TransferResult replayAfterRace(TransferCommand cmd, TransferOptions opt, RuntimeException original) {
        TransferResult result = lookupReplayFresh(cmd, opt);
        if (result == null) {
            throw new IllegalStateException("unique violation on the idempotency key but no stored transfer was found", original);
        }
        return result;
    }

    /**
     * Business failure of the guarded statements (insufficient funds): re-read the key in a fresh transaction. A stored result
     * means a concurrent duplicate committed first and is returned as a replay; an {@link IdempotencyConflictException}
     * propagates; otherwise the original exception is rethrown (a failing lookup is attached as suppressed, never masks it).
     */
    private TransferResult replayOrRethrow(TransferCommand cmd, TransferOptions opt, RuntimeException original) {
        TransferResult known;
        try {
            known = lookupReplayFresh(cmd, opt);
        } catch (IdempotencyConflictException conflict) {
            throw conflict;
        } catch (RuntimeException lookupFailure) {
            original.addSuppressed(lookupFailure);
            throw original;
        }
        if (known != null) {
            return known;
        }
        throw original;
    }

    /** The replay lookup in a NEW short READ_COMMITTED transaction (the failed one is aborted); null when the key is unknown. */
    private TransferResult lookupReplayFresh(TransferCommand cmd, TransferOptions opt) {
        TransactionTemplate fresh = templates.get(Isolation.READ_COMMITTED);
        return fresh.execute(status -> findReplay(cmd, opt).orElse(null));
    }

    // ---------------------------------------------------------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------------------------------------------------------

    /** LockOrder.ID: the smaller id first (byte order, same as COLLATE "C"); REQUEST: the source first. */
    private static boolean debitFirst(TransferCommand cmd, TransferOptions opt) {
        return opt.lockOrder() == LockOrder.REQUEST || cmd.from().compareTo(cmd.to()) < 0;
    }

    private static void failIf(TransferOptions opt, FailAt point) {
        if (opt.failAt() == point) {
            throw new InjectedFailureException(INJECTED_MESSAGE);
        }
    }

    /** Lab gap: holds the row locks already taken (and the connection) on purpose. */
    private static void pause(int gapMs) {
        if (gapMs <= 0) {
            return;
        }
        try {
            Thread.sleep(gapMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted during the lab gap", e);
        }
    }

    private static long balanceOf(List<Row> rows, String accountId) {
        for (Row row : rows) {
            if (row.id().equals(accountId)) {
                return row.balance();
            }
        }
        throw new UnknownAccountException("unknown account: " + accountId);
    }

    private static VersionedRow versioned(List<VersionedRow> rows, String accountId) {
        for (VersionedRow row : rows) {
            if (row.id().equals(accountId)) {
                return row;
            }
        }
        throw new UnknownAccountException("unknown account: " + accountId);
    }

    private static int level(Isolation isolation) {
        return switch (isolation) {
            case READ_COMMITTED -> TransactionDefinition.ISOLATION_READ_COMMITTED;
            case REPEATABLE_READ -> TransactionDefinition.ISOLATION_REPEATABLE_READ;
            case SERIALIZABLE -> TransactionDefinition.ISOLATION_SERIALIZABLE;
        };
    }

    private record Balances(long from, long to) {
    }

    private record Row(String id, long balance) {
    }

    private record VersionedRow(String id, long balance, long version) {
    }

    private record StoredTransfer(UUID id, String from, String to, long amount) {
    }

    private record BalanceLine(String direction, long balance) {
    }
}
