package com.senior.pocketbank.lab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.sql.Statement;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.api.ApiException;
import com.senior.pocketbank.domain.Isolation;
import com.senior.pocketbank.engine.jdbc.SqlStates;
import com.zaxxer.hikari.HikariDataSource;

/**
 * LAB-ONLY demonstration of isolation anomalies with two threads on two separate pooled connections, ordered with latches and
 * barriers (never with sleeps). It bypasses the transfer engines and talks plain JDBC so the isolation level is exactly the one
 * requested.
 *
 * <ul>
 *   <li>{@code non-repeatable-read}: T1 reads {@code ACC-A} twice, T2 commits a transfer of 1 minor unit ACC-B to ACC-A
 *       in between (full transfer with ledger lines, so reconciliation stays {@code ok}); the anomaly is that the two reads
 *       differ. PostgreSQL shows it at READ COMMITTED but not at REPEATABLE READ or SERIALIZABLE.</li>
 *   <li>{@code write-skew}: table {@code lab_joint}, rows J1 and J2 reset to 100; rule "the SUM must stay >= 0". T1 and T2 each
 *       read the sum, each subtracts 150 from a DIFFERENT row when the sum minus 150 is still >= 0, both commit. Anomaly: the
 *       final sum is negative. PostgreSQL shows it at READ COMMITTED and REPEATABLE READ; SERIALIZABLE aborts one transaction
 *       with 40001.</li>
 * </ul>
 * Every wait has a timeout of a few seconds. The probe holds two connections for its whole run, so it refuses to run when the
 * pool can hold fewer than three (a pool of one or two could deadlock itself). The non-repeatable-read probe moves 1 minor unit
 * from ACC-B to ACC-A each time it runs (the total is unchanged).
 */
@Component
@ConditionalOnProperty(prefix = "pocketbank.lab", name = "enabled", havingValue = "true")
public class IsolationProbe {

    /** JSON result of {@code /lab/isolation-probe}. */
    public record Result(
            String scenario, String isolation, Map<String, Object> observations, boolean anomalyObserved,
            String secondTransaction) {
    }

    private static final Logger LOG = Logger.getLogger(IsolationProbe.class.getName());
    private static final long STEP_TIMEOUT_SECONDS = 5L;
    private static final long TOTAL_TIMEOUT_SECONDS = 15L;
    private static final long SKEW_AMOUNT = 150L;
    private static final AtomicInteger THREAD_COUNTER = new AtomicInteger();

    private final DataSource dataSource;
    private final Clock clock;

    public IsolationProbe(DataSource dataSource, Clock clock) {
        this.dataSource = dataSource;
        this.clock = clock;
    }

    /** Runs one probe; {@code scenario} is {@code non-repeatable-read} or {@code write-skew}. */
    public Result run(String scenario, Isolation isolation) {
        requirePool();
        return switch (scenario) {
            case "non-repeatable-read" -> nonRepeatableRead(isolation);
            case "write-skew" -> writeSkew(isolation);
            default -> throw new ApiException(400, "invalid_request", "scenario must be non-repeatable-read or write-skew");
        };
    }

    // ---------------------------------------------------------------------------------------------------------------
    // non-repeatable read
    // ---------------------------------------------------------------------------------------------------------------

    private Result nonRepeatableRead(Isolation isolation) {
        CountDownLatch firstReadDone = new CountDownLatch(1);
        CountDownLatch writerFinished = new CountDownLatch(1);
        ExecutorService exec = Executors.newFixedThreadPool(2, daemonFactory());
        try (Connection c1 = dataSource.getConnection(); Connection c2 = dataSource.getConnection();
                WorkerStop stop = new WorkerStop(exec)) {
            Future<long[]> reader = exec.submit(() -> readTwice(c1, isolation, firstReadDone, writerFinished));
            Future<Boolean> writer = exec.submit(() -> commitSmallTransfer(c2, firstReadDone, writerFinished));
            long[] reads = reader.get(TOTAL_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            writer.get(TOTAL_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            restore(c1);
            restore(c2);
            Map<String, Object> observations = new LinkedHashMap<>();
            observations.put("firstRead", reads[0]);
            observations.put("secondRead", reads[1]);
            return new Result("non-repeatable-read", isolation.name(), observations, reads[0] != reads[1], "committed");
        } catch (ExecutionException e) {
            throw fail(e.getCause());
        } catch (TimeoutException e) {
            throw new ApiException(504, "deadline_exceeded", "the isolation probe timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, "db_busy", "the isolation probe was interrupted");
        } catch (SQLException e) {
            throw fail(e);
        } finally {
            exec.shutdownNow();
        }
    }

    private long[] readTwice(Connection c, Isolation isolation, CountDownLatch firstReadDone, CountDownLatch writerFinished)
            throws Exception {
        try {
            c.setTransactionIsolation(level(isolation));
            c.setAutoCommit(false);
            long first = readBalance(c, "ACC-A");
            firstReadDone.countDown();
            if (!writerFinished.await(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("the second transaction did not finish in time");
            }
            long second = readBalance(c, "ACC-A");
            c.commit();
            return new long[] {first, second};
        } catch (Exception e) {
            firstReadDone.countDown();
            rollbackQuietly(c);
            throw e;
        }
    }

    private Boolean commitSmallTransfer(Connection c, CountDownLatch firstReadDone, CountDownLatch writerFinished)
            throws Exception {
        try {
            if (!firstReadDone.await(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("the first transaction did not read in time");
            }
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            plainTransfer(c, "ACC-B", "ACC-A", 1L);
            c.commit();
            return Boolean.TRUE;
        } catch (Exception e) {
            rollbackQuietly(c);
            throw e;
        } finally {
            writerFinished.countDown();
        }
    }

    /** A complete transfer (balances, transfers row, DEBIT and CREDIT ledger lines) through plain JDBC. */
    private void plainTransfer(Connection c, String from, String to, long amount) throws SQLException {
        OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        // Row locks are taken in account-id order, like every normal transfer (LockOrder.ID), so the probe can never deadlock
        // with a concurrent transfer; the ledger lines below are still written DEBIT then CREDIT.
        long fromBalance;
        long toBalance;
        if (from.compareTo(to) <= 0) {
            fromBalance = debitAccount(c, from, amount, now);
            toBalance = creditAccount(c, to, amount, now);
        } else {
            toBalance = creditAccount(c, to, amount, now);
            fromBalance = debitAccount(c, from, amount, now);
        }
        UUID transferId = UUID.randomUUID();
        try (PreparedStatement insert = c.prepareStatement(
                "INSERT INTO transfers (id, idempotency_key, from_account, to_account, amount_minor, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)")) {
            insert.setObject(1, transferId);
            insert.setString(2, "probe-" + transferId);
            insert.setString(3, from);
            insert.setString(4, to);
            insert.setLong(5, amount);
            insert.setObject(6, now);
            insert.executeUpdate();
        }
        insertLedger(c, transferId, from, "DEBIT", amount, fromBalance, now);
        insertLedger(c, transferId, to, "CREDIT", amount, toBalance, now);
    }

    /** Conditional debit; returns the new balance. */
    private static long debitAccount(Connection c, String account, long amount, OffsetDateTime now) throws SQLException {
        try (PreparedStatement debit = c.prepareStatement(
                "UPDATE accounts SET balance_minor = balance_minor - ?, version = version + 1, updated_at = ? "
                        + "WHERE id = ? AND balance_minor >= ? RETURNING balance_minor")) {
            debit.setLong(1, amount);
            debit.setObject(2, now);
            debit.setString(3, account);
            debit.setLong(4, amount);
            try (ResultSet rs = debit.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("the probe transfer cannot be funded from " + account);
                }
                return rs.getLong(1);
            }
        }
    }

    /** Credit; returns the new balance. */
    private static long creditAccount(Connection c, String account, long amount, OffsetDateTime now) throws SQLException {
        try (PreparedStatement credit = c.prepareStatement(
                "UPDATE accounts SET balance_minor = balance_minor + ?, version = version + 1, updated_at = ? "
                        + "WHERE id = ? RETURNING balance_minor")) {
            credit.setLong(1, amount);
            credit.setObject(2, now);
            credit.setString(3, account);
            try (ResultSet rs = credit.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("the probe transfer target " + account + " does not exist");
                }
                return rs.getLong(1);
            }
        }
    }

    private static void insertLedger(
            Connection c, UUID transferId, String account, String direction, long amount, long balanceAfter,
            OffsetDateTime now) throws SQLException {
        try (PreparedStatement insert = c.prepareStatement(
                "INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)")) {
            insert.setObject(1, transferId);
            insert.setString(2, account);
            insert.setString(3, direction);
            insert.setLong(4, amount);
            insert.setLong(5, balanceAfter);
            insert.setObject(6, now);
            insert.executeUpdate();
        }
    }

    private static long readBalance(Connection c, String account) throws SQLException {
        try (PreparedStatement select = c.prepareStatement("SELECT balance_minor FROM accounts WHERE id = ?")) {
            select.setString(1, account);
            try (ResultSet rs = select.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("account " + account + " does not exist");
                }
                return rs.getLong(1);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // write skew
    // ---------------------------------------------------------------------------------------------------------------

    /** What one write-skew transaction saw and how it ended. */
    private record Outcome(long readSum, boolean committed, boolean abortedWith40001) {
    }

    private Result writeSkew(Isolation isolation) {
        CyclicBarrier readsDone = new CyclicBarrier(2);
        CyclicBarrier updatesDone = new CyclicBarrier(2);
        ExecutorService exec = Executors.newFixedThreadPool(2, daemonFactory());
        try (Connection c1 = dataSource.getConnection(); Connection c2 = dataSource.getConnection();
                WorkerStop stop = new WorkerStop(exec)) {
            resetJoint(c1);
            Future<Outcome> first = exec.submit(() -> skewWorker(c1, isolation, "J1", readsDone, updatesDone));
            Future<Outcome> second = exec.submit(() -> skewWorker(c2, isolation, "J2", readsDone, updatesDone));
            Outcome o1 = first.get(TOTAL_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            Outcome o2 = second.get(TOTAL_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            restore(c1);
            restore(c2);
            long j1 = readJoint(c1, "J1");
            long j2 = readJoint(c1, "J2");
            long finalSum = j1 + j2;
            Map<String, Object> observations = new LinkedHashMap<>();
            observations.put("t1ReadSum", o1.readSum());
            observations.put("t2ReadSum", o2.readSum());
            observations.put("t1", describe(o1));
            observations.put("t2", describe(o2));
            observations.put("j1Final", j1);
            observations.put("j2Final", j2);
            observations.put("finalSum", finalSum);
            String secondTransaction = o1.abortedWith40001() || o2.abortedWith40001() ? "aborted_40001" : "committed";
            return new Result("write-skew", isolation.name(), observations, finalSum < 0L, secondTransaction);
        } catch (ExecutionException e) {
            throw fail(e.getCause());
        } catch (TimeoutException e) {
            throw new ApiException(504, "deadline_exceeded", "the isolation probe timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, "db_busy", "the isolation probe was interrupted");
        } catch (SQLException e) {
            throw fail(e);
        } finally {
            exec.shutdownNow();
        }
    }

    private Outcome skewWorker(
            Connection c, Isolation isolation, String target, CyclicBarrier readsDone, CyclicBarrier updatesDone)
            throws Exception {
        long sum = -1L;
        try {
            c.setTransactionIsolation(level(isolation));
            c.setAutoCommit(false);
            sum = readJointSum(c);
            awaitQuietly(readsDone); // both transactions hold a snapshot of the same data before either writes
            if (sum - SKEW_AMOUNT >= 0L) {
                try (PreparedStatement update = c.prepareStatement(
                        "UPDATE lab_joint SET balance_minor = balance_minor - ? WHERE id = ?")) {
                    update.setLong(1, SKEW_AMOUNT);
                    update.setString(2, target);
                    update.executeUpdate();
                }
            }
            awaitQuietly(updatesDone); // both have written before either commits
            c.commit();
            return new Outcome(sum, true, false);
        } catch (SQLException e) {
            rollbackQuietly(c);
            // Release the peer: it must not wait for a barrier this thread will never reach.
            readsDone.reset();
            updatesDone.reset();
            if ("40001".equals(e.getSQLState())) {
                return new Outcome(sum, false, true);
            }
            throw e;
        }
    }

    private static String describe(Outcome outcome) {
        if (outcome.abortedWith40001()) {
            return "aborted_40001";
        }
        return outcome.committed() ? "committed" : "not_committed";
    }

    private static void resetJoint(Connection c) throws SQLException {
        try (Statement statement = c.createStatement()) {
            statement.executeUpdate(
                    "INSERT INTO lab_joint (id, balance_minor) VALUES ('J1', 100), ('J2', 100) "
                            + "ON CONFLICT (id) DO UPDATE SET balance_minor = EXCLUDED.balance_minor");
        }
    }

    private static long readJointSum(Connection c) throws SQLException {
        try (Statement statement = c.createStatement();
                ResultSet rs = statement.executeQuery("SELECT COALESCE(SUM(balance_minor), 0) FROM lab_joint")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static long readJoint(Connection c, String id) throws SQLException {
        try (PreparedStatement select = c.prepareStatement("SELECT balance_minor FROM lab_joint WHERE id = ?")) {
            select.setString(1, id);
            try (ResultSet rs = select.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("lab_joint row " + id + " is missing");
                }
                return rs.getLong(1);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------------------------------------------------------

    /** Refuses when the pool cannot serve the probe's two connections plus ordinary traffic. */
    private void requirePool() {
        HikariDataSource hikari = hikari();
        if (hikari != null && hikari.getMaximumPoolSize() < 3) {
            throw new ApiException(400, "probe_needs_pool",
                    "the isolation probe holds two connections: the pool maximum must be at least 3");
        }
    }

    private HikariDataSource hikari() {
        if (dataSource instanceof HikariDataSource direct) {
            return direct;
        }
        try {
            if (dataSource.isWrapperFor(HikariDataSource.class)) {
                return dataSource.unwrap(HikariDataSource.class);
            }
        } catch (SQLException e) {
            LOG.warning("cannot unwrap the DataSource: " + e.getClass().getSimpleName());
        }
        return null;
    }

    private static int level(Isolation isolation) {
        return switch (isolation) {
            case READ_COMMITTED -> Connection.TRANSACTION_READ_COMMITTED;
            case REPEATABLE_READ -> Connection.TRANSACTION_REPEATABLE_READ;
            case SERIALIZABLE -> Connection.TRANSACTION_SERIALIZABLE;
        };
    }

    /** Waits for the peer; a broken barrier or a timeout means the peer failed, so this side simply carries on. */
    private static void awaitQuietly(CyclicBarrier barrier) {
        try {
            barrier.await(STEP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (BrokenBarrierException | TimeoutException e) {
            LOG.fine("barrier released without the peer: " + e.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted at a probe barrier", e);
        }
    }

    private static void rollbackQuietly(Connection c) {
        try {
            c.rollback();
        } catch (SQLException e) {
            LOG.log(Level.FINE, "rollback failed after a probe error: " + e.getClass().getSimpleName());
        }
    }

    /** Returns the connection to the default state before it goes back to the pool. */
    private static void restore(Connection c) {
        try {
            if (!c.getAutoCommit()) {
                c.rollback();
            }
            c.setAutoCommit(true);
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        } catch (SQLException e) {
            LOG.log(Level.FINE, "connection restore failed: " + e.getClass().getSimpleName());
        }
    }

    /** Maps a failure inside a probe thread to an API error; details go to the server log only. */
    private static ApiException fail(Throwable cause) {
        LOG.log(Level.WARNING, "isolation probe failed", cause);
        if (SqlStates.isCancelled(cause)) {
            return new ApiException(504, "deadline_exceeded", "the isolation probe was cancelled by a timeout");
        }
        if (cause instanceof SQLTransientConnectionException) {
            return new ApiException(503, "db_busy", "no database connection available for the isolation probe", 1);
        }
        return new ApiException(500, "probe_failed", "the isolation probe failed; see the server log");
    }

    /**
     * Resource declared AFTER the two connections in the try-with-resources header, so it is closed BEFORE them: on a timeout or
     * an error the workers are interrupted and given a short moment to leave their statement before their connections go back to
     * the pool (otherwise a worker could still be mid-statement on a connection the pool has already handed to someone else).
     * Best effort: a thread blocked in a socket read ignores the interrupt, hence the bounded wait.
     */
    private static final class WorkerStop implements AutoCloseable {

        private static final long AWAIT_SECONDS = 2L;

        private final ExecutorService exec;

        WorkerStop(ExecutorService exec) {
            this.exec = exec;
        }

        @Override
        public void close() {
            exec.shutdownNow();
            try {
                if (!exec.awaitTermination(AWAIT_SECONDS, TimeUnit.SECONDS)) {
                    LOG.warning("isolation probe workers did not stop within " + AWAIT_SECONDS + " s");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static ThreadFactory daemonFactory() {
        return runnable -> {
            Thread thread = new Thread(runnable, "isolation-probe-" + THREAD_COUNTER.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
