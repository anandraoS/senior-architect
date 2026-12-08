package com.senior.pocketbank.adapter.persistence.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import com.senior.pocketbank.framework.config.SpringTransactionBoundary;
import com.senior.pocketbank.usecase.FailurePoint;
import com.senior.pocketbank.usecase.GetAuditSummary;
import com.senior.pocketbank.usecase.RecordingTransferOutput;
import com.senior.pocketbank.usecase.ScriptedFaultPoint;
import com.senior.pocketbank.usecase.TransferMoneyInteractor;
import com.senior.pocketbank.usecase.TransferRequest;

/**
 * Adapter test of the jdbc persistence against a REAL PostgreSQL (real transaction rollback, real row locks, real unique
 * constraint). SKIPPED unless the environment variable {@code PB_DB_PASSWORD} is set and the database of
 * {@code scripts/db-up.sh} answers on 127.0.0.1:20605. The password is read from the environment only, never written here.
 * It uses the schema {@code pb_clean}, so do not run it while a clean variant serves traffic you care about (it resets the
 * fixture).
 */
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class JdbcAdapterTest {

    private static final String URL = "jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_clean";
    private static final String USER = "pocketbank_app";

    private static JdbcClient jdbc;
    private static TransferMoneyInteractor interactor;
    private static ScriptedFaultPoint faults;
    private static JdbcFixtureGateway fixtures;
    private static JdbcAccountGateway accounts;
    private static JdbcTransferGateway transfers;
    private static JdbcLedgerGateway ledger;
    private static GetAuditSummary audit;
    private static SpringTransactionBoundary transactions;

    @BeforeAll
    static void connect() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(URL, USER, System.getenv("PB_DB_PASSWORD"));
        try (Connection connection = dataSource.getConnection()) {
            Assumptions.assumeTrue(connection.isValid(5), "the database does not answer");
        } catch (SQLException e) {
            Assumptions.assumeTrue(false, "the database on 127.0.0.1:20605 is not reachable: " + e.getSQLState());
        }
        jdbc = JdbcClient.create(dataSource);
        new SchemaInitializer(jdbc).afterPropertiesSet();
        transactions = new SpringTransactionBoundary(new DataSourceTransactionManager(dataSource));
        accounts = new JdbcAccountGateway(jdbc);
        transfers = new JdbcTransferGateway(jdbc);
        ledger = new JdbcLedgerGateway(jdbc);
        fixtures = new JdbcFixtureGateway(jdbc);
        faults = new ScriptedFaultPoint();
        interactor = new TransferMoneyInteractor(accounts, transfers, ledger, transactions, faults,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
        audit = new GetAuditSummary(accounts, transfers, ledger, transactions);
    }

    @BeforeEach
    void resetFixture() {
        faults.arm(FailurePoint.NONE);
        transactions.execute(() -> {
            fixtures.reset();
            return Boolean.TRUE;
        });
    }

    private static RecordingTransferOutput transfer(String key, String from, String to, long amount) {
        RecordingTransferOutput output = new RecordingTransferOutput();
        interactor.execute(new TransferRequest(key, from, to, amount), output);
        return output;
    }

    private static long balance(String id) {
        return accounts.findById(id).orElseThrow().balanceMinor();
    }

    @Test
    void schemaScriptCanBeAppliedTwiceAndTheFixtureSurvives() {
        new SchemaInitializer(jdbc).afterPropertiesSet();
        new SchemaInitializer(jdbc).afterPropertiesSet();
        assertEquals(100_000L, balance("ACC-A"));
        assertEquals(2, accounts.findAll().size());
    }

    @Test
    void standardTransferCommitsInARealTransaction() {
        RecordingTransferOutput output = transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(List.of("success"), output.calls());
        assertEquals("TRF-000001", output.response().transferId());
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(110_000L, balance("ACC-B"));
        assertEquals(2L, ledger.countEntries());
        assertTrue(audit.execute().balanced());
    }

    @Test
    void failureAfterDebitIsRolledBackByTheDatabase() {
        assertDatabaseRollback(FailurePoint.AFTER_DEBIT);
    }

    @Test
    void failureAfterCreditIsRolledBackByTheDatabaseIncludingTheLedgerRows() {
        assertDatabaseRollback(FailurePoint.AFTER_CREDIT);
    }

    private void assertDatabaseRollback(FailurePoint point) {
        faults.arm(point);
        RecordingTransferOutput failed = transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000);
        assertEquals(List.of("failure"), failed.calls());
        assertEquals(100_000L, balance("ACC-A"), point + ": source");
        assertEquals(100_000L, balance("ACC-B"), point + ": destination");
        assertEquals(0L, transfers.countTransfers(), point + ": transfer rows");
        assertEquals(0L, ledger.countEntries(), point + ": ledger rows");
        assertTrue(transfers.findByIdempotencyKey("key-0001-ok").isEmpty(), point + ": the key was not stored");
        faults.arm(FailurePoint.NONE);
        assertEquals(List.of("success"), transfer("key-0001-ok", "ACC-A", "ACC-B", 10_000).calls(), "the same key now succeeds");
    }

    @Test
    @Timeout(60)
    void concurrentRequestsWithOneKeyEndAsOneSuccessAndOneReplayNeverAsAnError() throws Exception {
        int threads = 4;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        int successes = 0;
        int replays = 0;
        try {
            List<Future<RecordingTransferOutput>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<RecordingTransferOutput> task = () -> {
                    go.await();
                    return transfer("same-key-0001", "ACC-A", "ACC-B", 10_000);
                };
                futures.add(pool.submit(task));
            }
            go.countDown();
            for (Future<RecordingTransferOutput> future : futures) {
                List<String> calls = future.get(30, TimeUnit.SECONDS).calls();
                if (calls.equals(List.of("success"))) {
                    successes++;
                } else if (calls.equals(List.of("replay"))) {
                    replays++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, successes, "exactly one request applies the transfer");
        assertEquals(threads - 1, replays, "every other request is answered as a replay");
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(1L, transfers.countTransfers());
    }

    @Test
    @Timeout(60)
    void oppositeTransfersInParallelDoNotDeadlockBecauseRowsAreLockedInIdOrder() throws Exception {
        int perDirection = 10;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2 * perDirection);
        try {
            List<Future<RecordingTransferOutput>> futures = new ArrayList<>();
            for (int i = 0; i < perDirection; i++) {
                final String forwardKey = "fwd-key-" + i;
                final String backwardKey = "bwd-key-" + i;
                Callable<RecordingTransferOutput> forward = () -> {
                    go.await();
                    return transfer(forwardKey, "ACC-A", "ACC-B", 1_000);
                };
                Callable<RecordingTransferOutput> backward = () -> {
                    go.await();
                    return transfer(backwardKey, "ACC-B", "ACC-A", 1_000);
                };
                futures.add(pool.submit(forward));
                futures.add(pool.submit(backward));
            }
            go.countDown();
            for (Future<RecordingTransferOutput> future : futures) {
                assertEquals(List.of("success"), future.get(40, TimeUnit.SECONDS).calls());
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(100_000L, balance("ACC-A"));
        assertEquals(100_000L, balance("ACC-B"));
        assertTrue(audit.execute().balanced());
        assertEquals(2L * perDirection, transfers.countTransfers());
    }
}
