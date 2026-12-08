package com.senior.pocketbank.adapter.out.persistence.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.adapter.out.fault.LabFaultAdapter;
import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase.Command;
import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.port.out.IdempotencyRaceException;
import com.senior.pocketbank.application.service.AuditService;
import com.senior.pocketbank.application.service.QueryAccountsService;
import com.senior.pocketbank.application.service.TransferMoneyService;
import com.senior.pocketbank.bootstrap.SpringTransactionExecutor;
import com.senior.pocketbank.bootstrap.TransactionalAuditUseCase;
import com.senior.pocketbank.bootstrap.TransactionalTransferUseCase;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.DomainException;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.Transfer;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Adapter test of the JDBC persistence adapters against a REAL PostgreSQL, wired like the composition root wires them
 * (the real services, the real {@code SpringTransactionExecutor}, both decorators). It is SKIPPED unless the environment
 * variable {@code PB_DB_PASSWORD} is set (the password is read from the environment only and never written anywhere) AND
 * the database on 127.0.0.1:20605 answers. It works on the schema {@code pb_hexagonal} and RESETS it: do not run it while
 * a hexagonal instance is in use against the same schema. GENERATED / NOT EXECUTED.
 */
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class JdbcAdapterTest {

    private static final String URL = "jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_hexagonal";
    private static final String USER = "pocketbank_app";

    private static DataSource dataSource;

    private JdbcAccountAdapter accountAdapter;
    private JdbcTransferStoreAdapter transferAdapter;
    private JdbcLedgerAdapter ledgerAdapter;
    private JdbcFixtureAdapter fixtureAdapter;
    private SpringTransactionExecutor executor;
    private LabFaultAdapter faults;
    private TransferMoneyUseCase transfers;
    private QueryAccountsUseCase accounts;
    private AuditUseCase audit;

    @BeforeAll
    static void connectOrSkip() {
        DriverManagerDataSource ds = new DriverManagerDataSource(URL, USER, System.getenv("PB_DB_PASSWORD"));
        boolean answers;
        try (Connection connection = ds.getConnection()) {
            answers = connection.isValid(3);
        } catch (SQLException e) {
            answers = false;
        }
        Assumptions.assumeTrue(answers, "no PostgreSQL answers on 127.0.0.1:20605 with the configured password");
        dataSource = ds;
    }

    @BeforeEach
    void setUp() {
        JdbcClient jdbc = JdbcClient.create(dataSource);
        accountAdapter = new JdbcAccountAdapter(jdbc);
        transferAdapter = new JdbcTransferStoreAdapter(jdbc);
        ledgerAdapter = new JdbcLedgerAdapter(jdbc);
        fixtureAdapter = new JdbcFixtureAdapter(jdbc);
        new SchemaInitializer(jdbc, fixtureAdapter).initialize();
        executor = new SpringTransactionExecutor(new DataSourceTransactionManager(dataSource));
        faults = new LabFaultAdapter();
        transfers = new TransactionalTransferUseCase(new TransferMoneyService(accountAdapter, accountAdapter,
                transferAdapter, ledgerAdapter, faults, Clock.systemUTC()), executor);
        accounts = new QueryAccountsService(accountAdapter, ledgerAdapter);
        audit = new TransactionalAuditUseCase(new AuditService(accountAdapter, transferAdapter, ledgerAdapter), executor);
        executor.inTransaction(() -> {
            fixtureAdapter.resetToFixture();
            return Boolean.TRUE;
        });
    }

    private TransferMoneyUseCase.Result move(String key, String from, String to, long amount) {
        return transfers.transfer(new Command(key, from, to, amount));
    }

    private long balance(String id) {
        return accounts.getAccount(id).balanceMinor();
    }

    private void assertUntouched(String context) {
        assertEquals(100_000L, balance("ACC-A"), context + ": ACC-A");
        assertEquals(100_000L, balance("ACC-B"), context + ": ACC-B");
        assertEquals(0L, transferAdapter.countTransfers(), context + ": transfers");
        assertEquals(0L, ledgerAdapter.countEntries(), context + ": ledger");
        assertTrue(audit.summary().balanced(), context + ": audit");
    }

    @Test
    void initializingTwiceKeepsTheSchemaAndTheFixture() {
        JdbcClient jdbc = JdbcClient.create(dataSource);
        new SchemaInitializer(jdbc, fixtureAdapter).initialize();
        assertEquals(2, accounts.listAccounts().size());
        assertEquals("ACC-A", accounts.listAccounts().get(0).id());
        assertUntouched("after a second initialisation");
    }

    @Test
    void theStandardTransferMovesTheMoneyAndTheAuditIsBalanced() {
        TransferMoneyUseCase.Result result = move("key-jdbc-0001", "ACC-A", "ACC-B", 10_000);
        assertEquals("TRF-000001", result.transfer().transferId());
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(110_000L, balance("ACC-B"));
        AuditUseCase.Summary summary = audit.summary();
        assertTrue(summary.balanced());
        assertEquals(1L, summary.transfers());
        assertEquals(2L, summary.ledgerEntries());
        assertEquals(2, accounts.getLedger("ACC-A").entries().size() + accounts.getLedger("ACC-B").entries().size());
    }

    @Test
    void aFailureAfterTheDebitIsRolledBackByTheRealTransaction() {
        faults.arm(FailurePoint.AFTER_DEBIT);
        assertThrows(InjectedFailureException.class, () -> move("key-jdbc-0002", "ACC-A", "ACC-B", 10_000));
        assertUntouched("after AFTER_DEBIT");
        assertTrue(transferAdapter.findByIdempotencyKey("key-jdbc-0002").isEmpty());
    }

    @Test
    void aFailureAfterTheCreditIsRolledBackEvenWithTheLedgerWritten() {
        faults.arm(FailurePoint.AFTER_CREDIT);
        assertThrows(InjectedFailureException.class, () -> move("key-jdbc-0003", "ACC-A", "ACC-B", 10_000));
        assertUntouched("after AFTER_CREDIT");
        faults.arm(FailurePoint.NONE);
        assertFalse(move("key-jdbc-0003", "ACC-A", "ACC-B", 10_000).replayed(), "the retry is a first execution");
        assertEquals(90_000L, balance("ACC-A"));
    }

    @Test
    void aReplayReturnsTheStoredTransferAndAReuseIsRefused() {
        TransferMoneyUseCase.Result first = move("key-jdbc-0004", "ACC-A", "ACC-B", 10_000);
        TransferMoneyUseCase.Result replay = move("key-jdbc-0004", "ACC-A", "ACC-B", 10_000);
        assertTrue(replay.replayed());
        assertEquals(first.transfer(), replay.transfer());
        assertThrows(DomainException.IdempotencyKeyReused.class, () -> move("key-jdbc-0004", "ACC-A", "ACC-B", 5_000));
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(1L, transferAdapter.countTransfers());
    }

    @Test
    void insufficientFundsStoresNothing() {
        assertThrows(DomainException.InsufficientFunds.class, () -> move("key-jdbc-0005", "ACC-A", "ACC-B", 100_001));
        assertUntouched("after insufficient funds");
        assertEquals(200_000L, move("key-jdbc-0006", "ACC-A", "ACC-B", 100_000).transfer().toBalanceMinor(),
                "a transfer of exactly the balance succeeds");
    }

    @Test
    void thePairIsLockedAndReturnedInAscendingIdOrderWhateverTheArgumentOrder() {
        Map<String, Account> forward = executor.inTransaction(() -> accountAdapter.loadPairForUpdate("ACC-A", "ACC-B"));
        Map<String, Account> backward = executor.inTransaction(() -> accountAdapter.loadPairForUpdate("ACC-B", "ACC-A"));
        assertEquals(List.of("ACC-A", "ACC-B"), new ArrayList<>(forward.keySet()));
        assertEquals(List.of("ACC-A", "ACC-B"), new ArrayList<>(backward.keySet()));
    }

    @Test
    void aUniqueViolationOnTheKeyBecomesAnIdempotencyRaceAndNothingIsKept() {
        Instant now = Instant.parse("2026-03-01T10:15:30Z");
        Transfer first = new Transfer("TRF-000001", "key-jdbc-race1", "h1", "ACC-A", "ACC-B", 1L, 99_999L, 100_001L, now);
        Transfer second = new Transfer("TRF-000002", "key-jdbc-race1", "h1", "ACC-A", "ACC-B", 1L, 99_999L, 100_001L, now);
        assertThrows(IdempotencyRaceException.class, () -> executor.inTransaction(() -> {
            transferAdapter.saveTransfer(first);
            transferAdapter.saveTransfer(second);
            return Boolean.TRUE;
        }));
        assertEquals(0L, transferAdapter.countTransfers(), "the whole transaction rolled back");
    }

    @Test
    void theDatabaseItselfRefusesANegativeBalance() {
        JdbcClient jdbc = JdbcClient.create(dataSource);
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.sql("UPDATE accounts SET balance_minor = -1 WHERE id = 'ACC-A'").update());
        assertEquals(100_000L, balance("ACC-A"));
    }

    @Test
    void theResetRestoresTheFixtureAndRestartsTheSequence() {
        move("key-jdbc-0007", "ACC-A", "ACC-B", 10_000);
        move("key-jdbc-0008", "ACC-A", "ACC-B", 10_000);
        executor.inTransaction(() -> {
            fixtureAdapter.resetToFixture();
            return Boolean.TRUE;
        });
        assertUntouched("after reset");
        assertEquals("TRF-000001", move("key-jdbc-0007", "ACC-A", "ACC-B", 10_000).transfer().transferId());
    }

    @Test
    @Timeout(90)
    void twentyParallelOppositeTransfersLoseNoMoneyAndNeverDeadlock() throws Exception {
        int tasks = 20;
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<TransferMoneyUseCase.Result>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                boolean forward = i < tasks / 2;
                String key = String.format("par-%s-%02d", forward ? "ab" : "ba", i);
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return forward ? move(key, "ACC-A", "ACC-B", 1_000) : move(key, "ACC-B", "ACC-A", 1_000);
                }));
            }
            assertTrue(ready.await(20, TimeUnit.SECONDS));
            go.countDown();
            for (Future<TransferMoneyUseCase.Result> future : futures) {
                assertFalse(future.get(60, TimeUnit.SECONDS).replayed());
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(100_000L, balance("ACC-A"));
        assertEquals(100_000L, balance("ACC-B"));
        AuditUseCase.Summary summary = audit.summary();
        assertTrue(summary.balanced());
        assertEquals(20L, summary.transfers());
    }

    @Test
    @Timeout(90)
    void parallelRequestsWithTheSameKeyCreateExactlyOneTransferAndTheLosersReplay() throws Exception {
        int tasks = 8;
        ExecutorService pool = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<TransferMoneyUseCase.Result>> futures = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return move("key-jdbc-same1", "ACC-A", "ACC-B", 10_000);
                }));
            }
            assertTrue(ready.await(20, TimeUnit.SECONDS));
            go.countDown();
            int replays = 0;
            for (Future<TransferMoneyUseCase.Result> future : futures) {
                if (future.get(60, TimeUnit.SECONDS).replayed()) {
                    replays++;
                }
            }
            assertEquals(tasks - 1, replays, "one execution; the unique-key losers were answered as replays, never as errors");
        } finally {
            pool.shutdownNow();
        }
        assertEquals(90_000L, balance("ACC-A"));
        assertEquals(1L, transferAdapter.countTransfers());
        assertEquals(2L, ledgerAdapter.countEntries());
    }
}
