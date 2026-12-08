package com.senior.pocketbank.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.config.LabFaultPoint;
import com.senior.pocketbank.model.Account;
import com.senior.pocketbank.model.Direction;
import com.senior.pocketbank.model.IdempotencyRaceException;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.model.LedgerTotals;
import com.senior.pocketbank.model.TransferRecord;
import com.senior.pocketbank.service.AccountService;
import com.senior.pocketbank.service.FailurePoint;

/**
 * Tests of the three concrete repositories and the schema against the REAL PostgreSQL database (role: JDBC adapter
 * test of the data layer). Skipped unless the environment variable {@code PB_DB_PASSWORD} is set; it needs the database
 * of {@code scripts/db-up.sh} on 127.0.0.1:20605 and the schema {@code pb_layered}.
 *
 * <p>Why a database is needed in this variant: the repositories are concrete classes over a {@code JdbcClient}, there
 * is no interface and no in-memory implementation, so the only honest test is the real one. The Spring context is the
 * same as in {@code VariantContractTest} (same properties), so it is created once and cached.
 * GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pocketbank.persistence=jdbc", "pocketbank.lab.enabled=true"})
@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")
class JdbcAdapterTest {

    private static final Instant WHEN = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    private AccountRepository accounts;
    @Autowired
    private TransferRepository transfers;
    @Autowired
    private LedgerRepository ledger;
    @Autowired
    private AccountService accountService;
    @Autowired
    private LabFaultPoint faultPoint;
    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void resetFixture() {
        accountService.resetFixture();
        faultPoint.setFailureAt(FailurePoint.NONE);
    }

    @AfterEach
    void disarm() {
        faultPoint.setFailureAt(FailurePoint.NONE);
    }

    private TransferRecord sample(String id, String key) {
        return new TransferRecord(id, key, "hash-" + key, "ACC-A", "ACC-B", 10000L, 90000L, 110000L, WHEN);
    }

    @Test
    void theSchemaIsAppliedAndTheFixtureIsSeeded() {
        List<Account> all = accounts.findAll();
        assertEquals(2, all.size());
        assertEquals(new Account("ACC-A", "Asha Rao", 100000L, 100000L), all.get(0));
        assertEquals(new Account("ACC-B", "Bala Iyer", 100000L, 100000L), all.get(1));
        assertEquals(0L, transfers.count());
        assertEquals(0L, ledger.count());
    }

    @Test
    void lockForUpdateReturnsTheRowsInAscendingIdOrderWhicheverWayTheArgumentsAreGiven() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        List<String> forward = tx.execute(status ->
                accounts.lockForUpdate("ACC-A", "ACC-B").stream().map(Account::id).toList());
        List<String> backward = tx.execute(status ->
                accounts.lockForUpdate("ACC-B", "ACC-A").stream().map(Account::id).toList());
        assertEquals(List.of("ACC-A", "ACC-B"), forward);
        assertEquals(List.of("ACC-A", "ACC-B"), backward, "the statement orders the rows, so the locks are taken ascending");
    }

    @Test
    void lockForUpdateOmitsAccountsThatDoNotExist() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        List<String> ids = tx.execute(status ->
                accounts.lockForUpdate("ACC-A", "ACC-Z").stream().map(Account::id).toList());
        assertEquals(List.of("ACC-A"), ids);
    }

    @Test
    void aTransferRowIsStoredAndReadBackByKeyAndById() {
        String id = transfers.nextId();
        assertEquals("TRF-000001", id, "the sequence restarts at 1 after the reset");
        TransferRecord record = sample(id, "adapter-key-0001");
        transfers.insert(record);
        assertEquals(Optional.of(record), transfers.findByKey("adapter-key-0001"));
        assertEquals(Optional.of(record), transfers.findById(id));
        assertEquals(Optional.empty(), transfers.findByKey("adapter-key-9999"));
        assertEquals(1L, transfers.count());
    }

    @Test
    void theSecondInsertWithTheSameIdempotencyKeyRaisesTheRaceException() {
        transfers.insert(sample(transfers.nextId(), "adapter-key-0002"));
        TransferRecord duplicate = sample(transfers.nextId(), "adapter-key-0002");
        assertThrows(IdempotencyRaceException.class, () -> transfers.insert(duplicate));
        assertEquals(1L, transfers.count(), "the losing insert stored nothing");
    }

    @Test
    void aDuplicateTransferIdIsNotMistakenForAnIdempotencyRace() {
        String id = transfers.nextId();
        transfers.insert(sample(id, "adapter-key-0003"));
        RuntimeException e = assertThrows(RuntimeException.class, () -> transfers.insert(sample(id, "adapter-key-0004")));
        assertFalse(e instanceof IdempotencyRaceException, "a primary key violation must stay an error");
        assertTrue(e instanceof DuplicateKeyException, "but it is still reported as a duplicate key: " + e.getClass());
    }

    @Test
    void ledgerLinesAreReadOldestFirstAndTotalledPerAccount() {
        String id = transfers.nextId();
        transfers.insert(sample(id, "adapter-key-0005"));
        ledger.insert(id, "ACC-A", Direction.DEBIT, 10000L, 90000L);
        ledger.insert(id, "ACC-B", Direction.CREDIT, 10000L, 110000L);

        List<LedgerEntry> a = ledger.findByAccount("ACC-A");
        assertEquals(List.of(new LedgerEntry(id, Direction.DEBIT, 10000L, 90000L)), a);
        assertEquals(List.of(new LedgerEntry(id, Direction.CREDIT, 10000L, 110000L)), ledger.findByAccount("ACC-B"));
        assertEquals(2L, ledger.count());

        List<LedgerTotals> totals = ledger.totalsByAccount();
        assertEquals(2, totals.size());
        for (LedgerTotals t : totals) {
            if (t.accountId().equals("ACC-A")) {
                assertEquals(new LedgerTotals("ACC-A", 0L, 10000L), t);
            } else {
                assertEquals(new LedgerTotals("ACC-B", 10000L, 0L), t);
            }
        }
    }

    @Test
    void theResetClearsTheTablesRestoresTheBalancesAndRestartsTheSequence() {
        String id = transfers.nextId();
        transfers.insert(sample(id, "adapter-key-0006"));
        ledger.insert(id, "ACC-A", Direction.DEBIT, 10000L, 90000L);
        accounts.updateBalance("ACC-A", 90000L);

        int count = accountService.resetFixture();

        assertEquals(2, count);
        assertEquals(0L, transfers.count());
        assertEquals(0L, ledger.count());
        assertEquals(100000L, accounts.findById("ACC-A").orElseThrow().balanceMinor());
        assertEquals("TRF-000001", transfers.nextId());
    }

    @Test
    void theTableRefusesANegativeBalance() {
        assertThrows(DataIntegrityViolationException.class, () -> accounts.updateBalance("ACC-A", -1L));
        assertEquals(100000L, accounts.findById("ACC-A").orElseThrow().balanceMinor());
        assertNotNull(accounts.findById("ACC-B").orElse(null));
    }
}
