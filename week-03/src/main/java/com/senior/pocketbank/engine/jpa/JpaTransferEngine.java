package com.senior.pocketbank.engine.jpa;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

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
import com.senior.pocketbank.domain.UnsupportedOptionException;
import com.senior.pocketbank.engine.jdbc.SqlStates;
import com.senior.pocketbank.port.TransferEngine;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Comparison adapter: the same transfer contract as the JDBC engine, written with a plain {@link EntityManager} (no Spring
 * Data repositories). One call performs exactly one attempt in one transaction; retries belong to the service.
 *
 * <p>Strategies: {@code CONDITIONAL_UPDATE} uses a native guarded UPDATE ... RETURNING (no entity is loaded), {@code PESSIMISTIC}
 * uses {@code em.find(..., PESSIMISTIC_WRITE)} per account in lock order, {@code OPTIMISTIC} loads both entities without a
 * lock and lets Hibernate's {@code @Version} check fail the flush. {@code UNSAFE_READ_MODIFY_WRITE} and non-transactional
 * mode are refused before anything is written.
 *
 * <p>Hooks: {@code failAt} fires immediately after the physical write it names. With lock order ID the credit leg can run
 * before the debit leg, in which case AFTER_DEBIT fires after both legs; every variant still rolls back completely.
 *
 * <p>Idempotency: a pre-check in a short read-only transaction replays or rejects a known key. A concurrent insert of the
 * same key ends in a unique violation (SQLSTATE 23505) inside the transaction; that is handled OUTSIDE it, by re-reading
 * in a NEW transaction (the failed one is rolled back and cannot be used).
 *
 * <p>Several APIs are UNVERIFIED on Spring Boot 4 / Hibernate 7: UPDATE ... RETURNING through {@code getResultList()},
 * binding of {@code Instant} in native queries, and the exact exception types raised by a stale-version flush.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jpa")
public class JpaTransferEngine implements TransferEngine {

    private static final String UNIQUE_VIOLATION = "23505";
    private static final int MAX_CAUSE_DEPTH = 16;

    // The guard (balance_minor >= :a) and the debit are ONE statement: no window between the check and the write.
    private static final String SQL_DEBIT =
            "UPDATE accounts SET balance_minor = balance_minor - :a, version = version + 1, updated_at = :now "
                    + "WHERE id = :id AND balance_minor >= :a RETURNING balance_minor";
    private static final String SQL_CREDIT =
            "UPDATE accounts SET balance_minor = balance_minor + :a, version = version + 1, updated_at = :now "
                    + "WHERE id = :id RETURNING balance_minor";
    private static final String SQL_EXISTS = "SELECT count(*) FROM accounts WHERE id = :id";
    private static final String SQL_EXISTING_IDS = "SELECT id FROM accounts WHERE id IN (:first, :second)";

    private final Clock clock;
    private final Map<Isolation, TransactionTemplate> templates = new EnumMap<>(Isolation.class);
    private final TransactionTemplate readTemplate;

    @PersistenceContext
    private EntityManager em;

    public JpaTransferEngine(
            PlatformTransactionManager transactionManager,
            Clock clock,
            @Value("${pocketbank.transaction-timeout-seconds:5}") int timeoutSeconds) {
        this.clock = clock;
        for (Isolation isolation : Isolation.values()) {
            TransactionTemplate template = new TransactionTemplate(transactionManager);
            template.setIsolationLevel(level(isolation));
            template.setTimeout(timeoutSeconds);
            templates.put(isolation, template);
        }
        TransactionTemplate read = new TransactionTemplate(transactionManager);
        read.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        read.setReadOnly(true);
        read.setTimeout(timeoutSeconds);
        this.readTemplate = read;
    }

    @Override
    public String name() {
        return "jpa";
    }

    @Override
    public Set<Strategy> supportedStrategies() {
        return Set.of(Strategy.CONDITIONAL_UPDATE, Strategy.PESSIMISTIC, Strategy.OPTIMISTIC);
    }

    @Override
    public boolean supportsNonTransactional() {
        return false;
    }

    @Override
    public TransferResult transfer(TransferCommand command, TransferOptions options) {
        // Refuse unsupported options first: nothing may be written (or even read) for them.
        if (!options.transactional()) {
            throw new UnsupportedOptionException("the jpa adapter cannot run without a transaction");
        }
        if (options.strategy() == Strategy.UNSAFE_READ_MODIFY_WRITE) {
            throw new UnsupportedOptionException("strategy UNSAFE_READ_MODIFY_WRITE is not supported by the jpa adapter");
        }
        try {
            TransferResult known = replayOrConflict(command, options);
            if (known != null) {
                return known;
            }
            return templates.get(options.isolation()).execute(status -> attempt(command, options));
        } catch (RuntimeException e) {
            if (hasSqlState(e, UNIQUE_VIOLATION) || e instanceof InsufficientFundsException) {
                // A concurrent request with the same key committed first (its insert collided, or its debit made our guarded
                // debit match 0 rows): its transaction is visible now, so the loser must end as a replay, not as an error.
                TransferResult known = replayAfterFailure(command, options, e);
                if (known != null) {
                    return known;
                }
            }
            throw translate(e);
        }
    }

    /**
     * Re-reads the key in a NEW read transaction after a failed attempt. Returns the replay, or null when the key is unknown
     * (the caller then rethrows the original failure). An idempotency conflict propagates; any other lookup failure is attached
     * to the original exception as suppressed and never masks it.
     */
    private TransferResult replayAfterFailure(TransferCommand cmd, TransferOptions opts, RuntimeException original) {
        try {
            return replayOrConflict(cmd, opts);
        } catch (IdempotencyConflictException conflict) {
            throw conflict;
        } catch (RuntimeException lookupFailure) {
            original.addSuppressed(lookupFailure);
            return null;
        }
    }

    // ------------------------------------------------------------------ one attempt, inside the transaction

    private TransferResult attempt(TransferCommand cmd, TransferOptions opts) {
        Instant now = clock.instant();
        long[] balances = switch (opts.strategy()) {
            case CONDITIONAL_UPDATE -> conditionalUpdate(cmd, opts, now);
            case PESSIMISTIC -> pessimistic(cmd, opts, now);
            case OPTIMISTIC -> optimistic(cmd, opts, now);
            case UNSAFE_READ_MODIFY_WRITE ->
                    throw new UnsupportedOptionException("strategy UNSAFE_READ_MODIFY_WRITE is not supported by the jpa adapter");
        };
        long fromBalance = balances[0];
        long toBalance = balances[1];

        UUID transferId = UUID.randomUUID();
        em.persist(new TransferEntity(transferId, cmd.idempotencyKey(), cmd.from(), cmd.to(), cmd.amountMinor(), now));
        // The ledger id is IDENTITY (inserted at persist time), so the parent row must reach the database first.
        em.flush();
        em.persist(new LedgerEntryEntity(transferId, cmd.from(), "DEBIT", cmd.amountMinor(), fromBalance, now));
        em.persist(new LedgerEntryEntity(transferId, cmd.to(), "CREDIT", cmd.amountMinor(), toBalance, now));
        em.flush();
        failIf(opts, FailAt.AFTER_LEDGER);

        return new TransferResult(
                transferId.toString(), cmd.from(), cmd.to(), cmd.amountMinor(), fromBalance, toBalance, false, 1,
                opts.isolation().name());
    }

    /** Guarded native UPDATEs in lock order; the row locks are taken by the UPDATE statements themselves. */
    private long[] conditionalUpdate(TransferCommand cmd, TransferOptions opts, Instant now) {
        // Same validation order as the JDBC adapter: both accounts must exist before any write.
        requireBothExist(cmd);
        boolean debitFirst = firstId(cmd, opts).equals(cmd.from());
        long fromBalance = 0;
        long toBalance = 0;
        for (int step = 0; step < 2; step++) {
            if (step == 1) {
                gap(opts);
            }
            boolean debitLeg = (step == 0) == debitFirst;
            if (debitLeg) {
                fromBalance = debit(cmd.from(), cmd.amountMinor(), now);
                failIf(opts, FailAt.AFTER_DEBIT);
            } else {
                toBalance = credit(cmd.to(), cmd.amountMinor(), now);
                failIf(opts, FailAt.AFTER_CREDIT);
            }
        }
        return new long[] {fromBalance, toBalance};
    }

    /** Row locks first (one find per account, in lock order), funds check in Java, then Hibernate writes both rows. */
    private long[] pessimistic(TransferCommand cmd, TransferOptions opts, Instant now) {
        String first = firstId(cmd, opts);
        String second = first.equals(cmd.from()) ? cmd.to() : cmd.from();
        boolean requestOrder = opts.lockOrder() == LockOrder.REQUEST;
        AccountEntity firstRow = lockedAccount(first);
        if (requestOrder) {
            // Lab only: the gap sits BETWEEN the two lock acquisitions (opposite directions then deadlock), as in the JDBC adapter.
            gap(opts);
        }
        AccountEntity secondRow = lockedAccount(second);
        AccountEntity from = first.equals(cmd.from()) ? firstRow : secondRow;
        AccountEntity to = first.equals(cmd.from()) ? secondRow : firstRow;
        // Lock order ID: both rows are locked in id order with no gap between the locks; the gap is taken after the locks,
        // between the two writes (same placement as the JDBC adapter), so the locks are held while the lab waits.
        return applyEntities(cmd, opts, now, from, to, first.equals(cmd.from()), !requestOrder);
    }

    /** No lock while reading; a concurrent change makes the version predicate of Hibernate's UPDATE match 0 rows. */
    private long[] optimistic(TransferCommand cmd, TransferOptions opts, Instant now) {
        String first = firstId(cmd, opts);
        String second = first.equals(cmd.from()) ? cmd.to() : cmd.from();
        AccountEntity firstRow = plainAccount(first);
        AccountEntity secondRow = plainAccount(second);
        AccountEntity from = first.equals(cmd.from()) ? firstRow : secondRow;
        AccountEntity to = first.equals(cmd.from()) ? secondRow : firstRow;
        return applyEntities(cmd, opts, now, from, to, first.equals(cmd.from()), true);
    }

    /**
     * Shared by PESSIMISTIC and OPTIMISTIC: funds check, then mutate and flush the two entities in lock order. For the
     * optimistic strategy the flush is where a stale version surfaces (OptimisticLockException); for the pessimistic one it
     * only writes rows this transaction already holds locks on. {@code gapBetweenWrites} is false only for the pessimistic
     * strategy with lock order REQUEST, whose gap was already taken between the two lock acquisitions.
     */
    private long[] applyEntities(
            TransferCommand cmd, TransferOptions opts, Instant now, AccountEntity from, AccountEntity to,
            boolean debitFirst, boolean gapBetweenWrites) {
        if (from.balanceMinor < cmd.amountMinor()) {
            throw new InsufficientFundsException("insufficient funds in " + from.id);
        }
        for (int step = 0; step < 2; step++) {
            if (step == 1 && gapBetweenWrites) {
                gap(opts);
            }
            boolean debitLeg = (step == 0) == debitFirst;
            if (debitLeg) {
                from.balanceMinor -= cmd.amountMinor();
                from.updatedAt = now;
                em.flush();
                failIf(opts, FailAt.AFTER_DEBIT);
            } else {
                to.balanceMinor += cmd.amountMinor();
                to.updatedAt = now;
                em.flush();
                failIf(opts, FailAt.AFTER_CREDIT);
            }
        }
        return new long[] {from.balanceMinor, to.balanceMinor};
    }

    // ------------------------------------------------------------------ statements

    private long debit(String accountId, long amount, Instant now) {
        List<?> rows = em.createNativeQuery(SQL_DEBIT)
                .setParameter("a", amount)
                .setParameter("now", now)
                .setParameter("id", accountId)
                .getResultList();
        if (rows.isEmpty()) {
            // 0 rows: either the account is missing or the guard failed. Nothing has been written by this statement and the
            // caller never runs the second write after this exception.
            if (accountExists(accountId)) {
                throw new InsufficientFundsException("insufficient funds in " + accountId);
            }
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return ((Number) rows.get(0)).longValue();
    }

    private long credit(String accountId, long amount, Instant now) {
        List<?> rows = em.createNativeQuery(SQL_CREDIT)
                .setParameter("a", amount)
                .setParameter("now", now)
                .setParameter("id", accountId)
                .getResultList();
        if (rows.isEmpty()) {
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return ((Number) rows.get(0)).longValue();
    }

    private void requireBothExist(TransferCommand cmd) {
        List<?> existing = em.createNativeQuery(SQL_EXISTING_IDS)
                .setParameter("first", cmd.from())
                .setParameter("second", cmd.to())
                .getResultList();
        if (!existing.contains(cmd.from())) {
            throw new UnknownAccountException("unknown account " + cmd.from());
        }
        if (!existing.contains(cmd.to())) {
            throw new UnknownAccountException("unknown account " + cmd.to());
        }
    }

    private boolean accountExists(String accountId) {
        Object count = em.createNativeQuery(SQL_EXISTS).setParameter("id", accountId).getSingleResult();
        return ((Number) count).longValue() > 0;
    }

    private AccountEntity lockedAccount(String accountId) {
        AccountEntity row = em.find(AccountEntity.class, accountId, LockModeType.PESSIMISTIC_WRITE);
        if (row == null) {
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return row;
    }

    private AccountEntity plainAccount(String accountId) {
        AccountEntity row = em.find(AccountEntity.class, accountId);
        if (row == null) {
            throw new UnknownAccountException("unknown account " + accountId);
        }
        return row;
    }

    // ------------------------------------------------------------------ idempotency

    /** Returns the stored result as a replay, throws on a key bound to other parameters, or returns null for a new key. */
    private TransferResult replayOrConflict(TransferCommand cmd, TransferOptions opts) {
        Optional<Stored> stored = readTemplate.execute(status -> findStored(cmd.idempotencyKey()));
        if (stored == null || stored.isEmpty()) {
            return null;
        }
        Stored s = stored.get();
        if (!s.from().equals(cmd.from()) || !s.to().equals(cmd.to()) || s.amountMinor() != cmd.amountMinor()) {
            throw new IdempotencyConflictException("the idempotency key was already used with different parameters");
        }
        return new TransferResult(
                s.transferId(), s.from(), s.to(), s.amountMinor(), s.fromBalanceMinor(), s.toBalanceMinor(), true, 1,
                opts.isolation().name());
    }

    private Optional<Stored> findStored(String idempotencyKey) {
        List<TransferEntity> rows = em.createQuery(
                        "select t from TransferEntity t where t.idempotencyKey = :k", TransferEntity.class)
                .setParameter("k", idempotencyKey)
                .getResultList();
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        TransferEntity t = rows.get(0);
        List<LedgerEntryEntity> entries = em.createQuery(
                        "select l from LedgerEntryEntity l where l.transferId = :id", LedgerEntryEntity.class)
                .setParameter("id", t.id)
                .getResultList();
        long fromBalance = 0;
        long toBalance = 0;
        for (LedgerEntryEntity entry : entries) {
            if ("DEBIT".equals(entry.direction)) {
                fromBalance = entry.balanceAfterMinor;
            } else {
                toBalance = entry.balanceAfterMinor;
            }
        }
        return Optional.of(new Stored(
                t.id.toString(), t.fromAccount, t.toAccount, t.amountMinor, fromBalance, toBalance));
    }

    private record Stored(
            String transferId, String from, String to, long amountMinor, long fromBalanceMinor, long toBalanceMinor) {
    }

    // ------------------------------------------------------------------ helpers

    private static String firstId(TransferCommand cmd, TransferOptions opts) {
        if (opts.lockOrder() == LockOrder.REQUEST) {
            return cmd.from();
        }
        // LockOrder.ID: the smaller id first whatever the direction, so two opposite transfers cannot wait for each other.
        return cmd.from().compareTo(cmd.to()) <= 0 ? cmd.from() : cmd.to();
    }

    private static void failIf(TransferOptions opts, FailAt point) {
        if (opts.failAt() == point) {
            throw new InjectedFailureException("injected failure " + point);
        }
    }

    /** Lab amplifier: sleeps while holding whatever the transaction holds so far (connection, and row locks). */
    private static void gap(TransferOptions opts) {
        if (opts.gapMs() <= 0) {
            return;
        }
        try {
            Thread.sleep(opts.gapMs());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted during the lab gap", e);
        }
    }

    private static int level(Isolation isolation) {
        return switch (isolation) {
            case READ_COMMITTED -> TransactionDefinition.ISOLATION_READ_COMMITTED;
            case REPEATABLE_READ -> TransactionDefinition.ISOLATION_REPEATABLE_READ;
            case SERIALIZABLE -> TransactionDefinition.ISOLATION_SERIALIZABLE;
        };
    }

    /**
     * Maps what escaped the transaction. Business exceptions pass through; database serialization, deadlock and lock timeout
     * go through {@link SqlStates#classify(Throwable)}; a stale version becomes VERSION_CONFLICT. The messages never carry SQL
     * text; the original exception stays as the cause for server-side logging.
     */
    private static RuntimeException translate(RuntimeException e) {
        if (e instanceof UnknownAccountException
                || e instanceof InsufficientFundsException
                || e instanceof IdempotencyConflictException
                || e instanceof InjectedFailureException
                || e instanceof UnsupportedOptionException
                || e instanceof RetryableTransferException) {
            return e;
        }
        Optional<RetryableTransferException.Kind> kind = SqlStates.classify(e);
        if (kind.isPresent()) {
            return new RetryableTransferException(kind.get(), "retryable database failure: " + kind.get(), e);
        }
        if (isOptimisticFailure(e)) {
            return new RetryableTransferException(
                    RetryableTransferException.Kind.VERSION_CONFLICT, "stale account version", e);
        }
        return e;
    }

    /**
     * True when the cause chain holds a stale-version failure: the jakarta OptimisticLockException (possibly inside a
     * RollbackException), Spring's translated ObjectOptimisticLockingFailureException, or Hibernate's own stale-state
     * exceptions (matched by simple name so that this class does not depend on Hibernate internals; UNVERIFIED for Hibernate 7).
     */
    private static boolean isOptimisticFailure(Throwable error) {
        int depth = 0;
        for (Throwable c = error; c != null && depth < MAX_CAUSE_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof OptimisticLockException || c instanceof OptimisticLockingFailureException) {
                return true;
            }
            String simple = c.getClass().getSimpleName();
            if (simple.equals("StaleObjectStateException") || simple.equals("StaleStateException")) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasSqlState(Throwable error, String state) {
        int depth = 0;
        for (Throwable c = error; c != null && depth < MAX_CAUSE_DEPTH; c = c.getCause(), depth++) {
            if (c instanceof SQLException sql && state.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
