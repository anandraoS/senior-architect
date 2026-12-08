package com.senior.coinledger.adapter.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.WalletView;
import com.senior.coinledger.support.DbGate;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Adapter test of {@link JdbcReadModelStore} against a REAL PostgreSQL: the atomic history-plus-wallet write, the primary
 * key that refuses a second row for a version, corrupt and clear. SKIPPED unless {@code CL_DB_PASSWORD} is set and
 * 127.0.0.1:20805 answers (see {@link DbGate}). It empties the tables of the schema {@code coinledger}.
 */
class JdbcReadModelStoreAdapterTest {

    private static HikariDataSource dataSource;
    private static JdbcClient jdbc;
    private static JdbcReadModelStore store;

    @BeforeAll
    static void connect() {
        DbGate.require();
        dataSource = DbGate.newDataSource(10);
        jdbc = JdbcClient.create(dataSource);
        new JdbcSchema(jdbc).apply();
        TransactionTemplate transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        store = new JdbcReadModelStore(jdbc, transactions);
        // The event store owns the reset of every table; the read model tests only need empty tables.
        new JdbcEventStore(jdbc, transactions, Clock.systemUTC()).reset();
    }

    @AfterAll
    static void disconnect() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @BeforeEach
    void emptyTheReadModel() {
        store.reset();
    }

    private static HistoryEntry entry(int version, String type, long points, long balanceAfter) {
        return new HistoryEntry(version, "EV-00000" + version, type, points, "UNSPECIFIED", "2026-01-01T00:00:00Z", balanceAfter);
    }

    @Test
    void appendWritesTheHistoryRowAndMovesTheWalletRowInOneStep() {
        assertTrue(store.wallet("M1").isEmpty());
        assertEquals(0, store.lastVersion("M1"));
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.append("M1", entry(2, "PointsRedeemed", 30, 70));
        assertEquals(new WalletView("M1", 70, 2), store.wallet("M1").orElseThrow());
        assertEquals(2, store.lastVersion("M1"));
        List<HistoryEntry> history = store.history("M1");
        assertEquals(2, history.size());
        assertEquals(entry(1, "PointsEarned", 100, 100), history.get(0));
        assertEquals(entry(2, "PointsRedeemed", 30, 70), history.get(1));
    }

    @Test
    void historyIsOrderedByVersionWhateverTheInsertionOrder() {
        store.append("M1", entry(2, "PointsRedeemed", 30, 70));
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        List<HistoryEntry> history = store.history("M1");
        assertEquals(1, history.get(0).version());
        assertEquals(2, history.get(1).version());
    }

    @Test
    void aSecondRowForTheSameVersionIsRefusedAndTheWalletRowIsRolledBack() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        StoreException refused = assertThrows(StoreException.class,
                () -> store.append("M1", entry(1, "PointsEarned", 5, 5)));
        assertFalse(refused.getMessage().isBlank());
        // The whole transaction rolled back: the wallet row still shows the first projection.
        assertEquals(new WalletView("M1", 100, 1), store.wallet("M1").orElseThrow());
        assertEquals(1, store.history("M1").size());
    }

    @Test
    void membersAreIndependentAndUnknownMembersAreEmpty() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.append("M2", entry(1, "PointsEarned", 7, 7));
        assertEquals(100L, store.wallet("M1").orElseThrow().balance());
        assertEquals(7L, store.wallet("M2").orElseThrow().balance());
        assertTrue(store.history("M3").isEmpty());
        assertEquals(0, store.lastVersion("M3"));
    }

    @Test
    void corruptChangesOnlyTheWalletBalance() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        assertTrue(store.corrupt("M1", 999));
        WalletView view = store.wallet("M1").orElseThrow();
        assertEquals(999L, view.balance());
        assertEquals(1, view.lastVersion());
        assertEquals(100L, store.history("M1").get(0).balanceAfter());
        assertFalse(store.corrupt("M9", 5));
    }

    @Test
    void clearAndResetEmptyBothTables() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.clear();
        assertTrue(store.wallet("M1").isEmpty());
        assertTrue(store.history("M1").isEmpty());
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.reset();
        assertTrue(store.wallet("M1").isEmpty());
        assertTrue(store.history("M1").isEmpty());
    }

    @Test
    @Timeout(60)
    void concurrentAppendsOfTheSameVersionHaveExactlyOneWinner() throws Exception {
        int threads = 6;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        int succeeded = 0;
        int refused = 0;
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final long balance = 100 + t;
                Callable<Boolean> writer = () -> {
                    go.await();
                    try {
                        store.append("M1", entry(1, "PointsEarned", balance, balance));
                        return Boolean.TRUE;
                    } catch (StoreException e) {
                        return Boolean.FALSE;
                    }
                };
                futures.add(pool.submit(writer));
            }
            go.countDown();
            for (Future<Boolean> future : futures) {
                if (future.get(30, TimeUnit.SECONDS)) {
                    succeeded++;
                } else {
                    refused++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, succeeded);
        assertEquals(threads - 1, refused);
        assertEquals(1, store.history("M1").size());
        // The wallet row belongs to the one history row that survived.
        assertEquals(store.history("M1").get(0).balanceAfter(), store.wallet("M1").orElseThrow().balance());
    }
}
