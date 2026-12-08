package com.senior.pocketbank.infrastructure.persistence.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import com.senior.pocketbank.application.AuditApplicationService;
import com.senior.pocketbank.application.TransferApplicationService;
import com.senior.pocketbank.application.TransferCommand;
import com.senior.pocketbank.application.TransferFailedException;
import com.senior.pocketbank.application.TransferResult;
import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FaultPoint;
import com.senior.pocketbank.core.repository.FixtureRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;
import com.senior.pocketbank.core.service.TransferDomainService;
import com.senior.pocketbank.infrastructure.config.SpringUnitOfWork;

/**
 * Adapter test of the JDBC persistence against a real PostgreSQL (schema {@code pb_onion}, role {@code pocketbank_app}).
 * Skipped unless the environment variable {@code PB_DB_PASSWORD} is set AND the database answers on 127.0.0.1:20605. The
 * password is read from the environment only. It proves what the memory adapter can only imitate: a REAL rollback, the
 * ascending row-lock order, and the translation of a unique-key violation into a replay under concurrency.
 */
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class JdbcAdapterTest {

    private static final String URL = "jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_onion";
    private static final String USER = "pocketbank_app";
    private static final int THREADS = 20;

    private static DriverManagerDataSource dataSource;
    private static boolean reachable;

    private final AtomicReference<FailurePoint> armed = new AtomicReference<>(FailurePoint.NONE);

    private UnitOfWork unitOfWork;
    private AccountRepository accounts;
    private TransferRepository transfers;
    private LedgerRepository ledger;
    private FixtureRepository fixture;
    private TransferApplicationService transferService;
    private AuditApplicationService auditService;

    @BeforeAll
    static void connect() {
        dataSource = new DriverManagerDataSource(URL, USER, System.getenv("PB_DB_PASSWORD"));
        try (Connection connection = dataSource.getConnection()) {
            reachable = connection.isValid(5);
        } catch (SQLException e) {
            reachable = false;
        }
        assumeTrue(reachable, "no PostgreSQL answers on 127.0.0.1:20605 with the given password: JDBC adapter tests skipped");
    }

    @BeforeEach
    void setUp() {
        JdbcClient jdbc = JdbcClient.create(dataSource);
        new SchemaInitializer(jdbc).initialize();
        unitOfWork = new SpringUnitOfWork(new DataSourceTransactionManager(dataSource));
        accounts = new JdbcAccountRepository(jdbc);
        transfers = new JdbcTransferRepository(jdbc);
        ledger = new JdbcLedgerRepository(jdbc);
        fixture = new JdbcFixtureRepository(jdbc);
        armed.set(FailurePoint.NONE);
        FaultPoint faults = point -> {
            if (armed.get() != FailurePoint.NONE && armed.get() == point) {
                throw new IllegalStateException("test failure at " + point);
            }
        };
        transferService = new TransferApplicationService(new TransferDomainService(), unitOfWork, accounts, transfers,
                ledger, faults, Clock.systemUTC());
        auditService = new AuditApplicationService(unitOfWork, accounts, transfers, ledger);
        unitOfWork.inTransaction(fixture::reset);
    }

    private long balance(String id) {
        return accounts.findById(id).orElseThrow().balanceMinor();
    }

    private TransferResult transfer(String key, String from, String to, long amount) {
        return transferService.transfer(new TransferCommand(key, from, to, amount));
    }

    private static List<TransferResult> runAll(List<Callable<TransferResult>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<TransferResult>> futures = new ArrayList<>();
            for (Callable<TransferResult> task : tasks) {
                futures.add(pool.submit(task));
            }
            List<TransferResult> results = new ArrayList<>();
            for (Future<TransferResult> future : futures) {
                results.add(future.get(60, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void schemaInitializationIsIdempotentAndKeepsExistingData() {
        transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000);
        new SchemaInitializer(JdbcClient.create(dataSource)).initialize();
        assertEquals(90_000, balance("ACC-A"), "a second initialisation must not overwrite the accounts");
        assertEquals(2, accounts.findAll().size());
    }

    @Test
    void standardTransferIsPersistedWithItsLedgerAndABalancedAudit() {
        TransferResult result = transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000);
        assertFalse(result.replayed());
        assertEquals("TRF-000001", result.transfer().transferId(), "reset restarts the database sequence");
        assertEquals(90_000, balance("ACC-A"));
        assertEquals(110_000, balance("ACC-B"));
        assertEquals(2, ledger.count());
        assertEquals(1, transfers.count());
        assertTrue(auditService.summary().balanced());
        TransferResult replay = transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000);
        assertTrue(replay.replayed());
        assertEquals(result.transfer(), replay.transfer(), "the stored row reproduces the same body, createdAt included");
    }

    @Test
    void failureAfterDebitIsRolledBackByTheDatabase() {
        assertRealRollbackAt(FailurePoint.AFTER_DEBIT);
    }

    @Test
    void failureAfterCreditIsRolledBackByTheDatabase() {
        assertRealRollbackAt(FailurePoint.AFTER_CREDIT);
    }

    private void assertRealRollbackAt(FailurePoint point) {
        armed.set(point);
        assertThrows(TransferFailedException.class, () -> transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000));
        assertEquals(100_000, balance("ACC-A"));
        assertEquals(100_000, balance("ACC-B"));
        assertEquals(0, ledger.count());
        assertEquals(0, transfers.count());
        assertTrue(transfers.findByIdempotencyKey("jdbc-key-00001").isEmpty(), "the key was rolled back too");
        armed.set(FailurePoint.NONE);
        assertFalse(transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000).replayed(), "the same key succeeds afterwards");
        assertTrue(auditService.summary().balanced());
    }

    @Test
    void lockForTransferReturnsAscendingIdOrderWhateverTheArgumentOrder() {
        List<String> forward = unitOfWork.inTransaction(
                () -> accounts.lockForTransfer("ACC-A", "ACC-B").stream().map(Account::id).toList());
        List<String> backward = unitOfWork.inTransaction(
                () -> accounts.lockForTransfer("ACC-B", "ACC-A").stream().map(Account::id).toList());
        assertEquals(List.of("ACC-A", "ACC-B"), forward);
        assertEquals(List.of("ACC-A", "ACC-B"), backward);
    }

    @Test
    void theRepositoryTranslatesAUniqueKeyViolationIntoItsOwnException() {
        Transfer first = new Transfer("TRF-000001", "jdbc-key-00001", "hash", "ACC-A", "ACC-B", 100, 99_900, 100_100,
                "2026-01-02T03:04:05Z");
        Transfer second = new Transfer("TRF-000002", "jdbc-key-00001", "hash", "ACC-A", "ACC-B", 100, 99_900, 100_100,
                "2026-01-02T03:04:05Z");
        assertThrows(DuplicateIdempotencyKeyException.class, () -> unitOfWork.inTransaction(() -> {
            transfers.save(first);
            transfers.save(second);
            return null;
        }));
        assertEquals(0, transfers.count(), "the unit of work rolled the first insert back too");
    }

    @Test
    @Timeout(120)
    void parallelRequestsWithTheSameKeyAreAnsweredAsReplaysNeverAsFailures() throws Exception {
        int callers = 8;
        CyclicBarrier start = new CyclicBarrier(callers);
        List<Callable<TransferResult>> tasks = new ArrayList<>();
        for (int i = 0; i < callers; i++) {
            tasks.add(() -> {
                start.await(30, TimeUnit.SECONDS);
                return transfer("jdbc-same-key-1", "ACC-A", "ACC-B", 10_000);
            });
        }
        List<TransferResult> results = runAll(tasks);
        assertEquals(1, results.stream().filter(r -> !r.replayed()).count(), "exactly one request executed the transfer");
        assertEquals(callers - 1L, results.stream().filter(TransferResult::replayed).count());
        assertEquals(90_000, balance("ACC-A"));
        assertEquals(110_000, balance("ACC-B"));
        assertEquals(1, transfers.count());
    }

    @Test
    @Timeout(120)
    void twentyParallelOppositeTransfersNeitherDeadlockNorUnbalanceTheBooks() throws Exception {
        CyclicBarrier start = new CyclicBarrier(THREADS);
        List<Callable<TransferResult>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            boolean forward = i < THREADS / 2;
            String key = String.format("jdbc-par-%s-%02d", forward ? "ab" : "ba", i);
            tasks.add(() -> {
                start.await(30, TimeUnit.SECONDS);
                return transfer(key, forward ? "ACC-A" : "ACC-B", forward ? "ACC-B" : "ACC-A", 1_000);
            });
        }
        List<TransferResult> results = runAll(tasks);
        assertEquals(THREADS, results.size());
        assertEquals(100_000, balance("ACC-A"));
        assertEquals(100_000, balance("ACC-B"));
        assertTrue(auditService.summary().balanced());
        assertEquals(THREADS, transfers.count());
    }

    @Test
    void resetRestoresTheFixtureAndRestartsTheSequence() {
        transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000);
        int restored = unitOfWork.inTransaction(fixture::reset);
        assertEquals(2, restored);
        assertEquals(100_000, balance("ACC-A"));
        assertEquals(0, transfers.count());
        assertEquals(0, ledger.count());
        assertEquals("TRF-000001", transfer("jdbc-key-00001", "ACC-A", "ACC-B", 10_000).transfer().transferId());
    }
}
