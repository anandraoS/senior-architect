package com.senior.coinledger.adapter.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.support.DbGate;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Adapter test of {@link JdbcEventStore} against a REAL PostgreSQL: the unique constraints, the advisory lock, the
 * translation of unique violations, positions and reset. SKIPPED unless {@code CL_DB_PASSWORD} is set and
 * 127.0.0.1:20805 answers (see {@link DbGate}). It empties the tables of the schema {@code coinledger}.
 */
class JdbcEventStoreAdapterTest {

    private static HikariDataSource dataSource;
    private static JdbcClient jdbc;
    private static JdbcEventStore store;

    @BeforeAll
    static void connect() {
        DbGate.require();
        dataSource = DbGate.newDataSource(12);
        jdbc = JdbcClient.create(dataSource);
        new JdbcSchema(jdbc).apply();
        TransactionTemplate transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        store = new JdbcEventStore(jdbc, transactions, Clock.fixed(Instant.parse("2026-01-01T00:00:00.500Z"), ZoneOffset.UTC));
    }

    @AfterAll
    static void disconnect() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @BeforeEach
    void emptyTheTables() {
        store.reset();
    }

    private static NewEvent event(String commandId) {
        return new NewEvent("PointsEarned", 2, "{\"points\":10,\"reason\":\"UNSPECIFIED\"}", commandId);
    }

    private static StoredEvent appended(AppendOutcome outcome) {
        AppendOutcome.Appended appended = assertInstanceOf(AppendOutcome.Appended.class, outcome);
        return appended.event();
    }

    @Test
    void theSchemaScriptCanBeAppliedTwiceAndTheDataSurvives() {
        appended(store.append("M1", 0, event("c-1")));
        new JdbcSchema(jdbc).apply();
        new JdbcSchema(jdbc).apply();
        assertEquals(1, store.currentVersion("M1"));
        assertEquals(1L, store.headPosition());
    }

    @Test
    void appendAssignsPositionsEventIdsVersionsAndTruncatedTime() {
        StoredEvent first = appended(store.append("M1", 0, event("c-1")));
        StoredEvent second = appended(store.append("M2", 0, event("c-1")));
        StoredEvent third = appended(store.append("M1", 1, event("c-2")));
        assertEquals(1L, first.position());
        assertEquals("EV-000001", first.eventId());
        assertEquals(1, first.version());
        assertEquals(2L, second.position());
        assertEquals(1, second.version());
        assertEquals(3L, third.position());
        assertEquals("EV-000003", third.eventId());
        assertEquals(2, third.version());
        assertEquals("2026-01-01T00:00:00Z", first.recordedAt());
        assertEquals(first, store.findByEventId("EV-000001").orElseThrow());
        assertEquals(third, store.findByCommand("M1", "c-2").orElseThrow());
    }

    @Test
    void duplicateIsReportedBeforeConflict() {
        StoredEvent original = appended(store.append("M1", 0, event("c-1")));
        appended(store.append("M1", 1, event("c-2")));
        AppendOutcome.Duplicate sameVersion = assertInstanceOf(AppendOutcome.Duplicate.class, store.append("M1", 0, event("c-1")));
        AppendOutcome.Duplicate wrongVersion = assertInstanceOf(AppendOutcome.Duplicate.class, store.append("M1", 99, event("c-1")));
        assertEquals(original, sameVersion.existing());
        assertEquals(original, wrongVersion.existing());
        assertEquals(2L, store.headPosition());
    }

    @Test
    void conflictCarriesTheActualVersionAndStoresNothing() {
        appended(store.append("M1", 0, event("c-1")));
        appended(store.append("M1", 1, event("c-2")));
        AppendOutcome.Conflict stale = assertInstanceOf(AppendOutcome.Conflict.class, store.append("M1", 1, event("c-3")));
        assertEquals(2, stale.actualVersion());
        AppendOutcome.Conflict ahead = assertInstanceOf(AppendOutcome.Conflict.class, store.append("M1", 6, event("c-3")));
        assertEquals(2, ahead.actualVersion());
        assertEquals(2, store.currentVersion("M1"));
        assertTrue(store.findByCommand("M1", "c-3").isEmpty());
    }

    @Test
    void readsAnswerInTheOrderOfThePortContract() {
        for (int i = 0; i < 5; i++) {
            appended(store.append(i % 2 == 0 ? "M1" : "M10", i / 2, event("c-" + i)));
        }
        List<Long> afterTwo = new ArrayList<>();
        for (StoredEvent e : store.readAfter(2, 2)) {
            afterTwo.add(e.position());
        }
        assertEquals(List.of(3L, 4L), afterTwo);
        assertEquals(3, store.loadStream("M1", 0).size());
        assertEquals(List.of(2, 3), versionsOf(store.loadStream("M1", 1)));
        assertTrue(store.loadStream("M1", 3).isEmpty());
        assertTrue(store.readAfter(5, 10).isEmpty());
        assertEquals(5L, store.headPosition());
        assertEquals(List.of("M1", "M10"), store.memberIds());
        assertEquals(0, store.currentVersion("M404"));
    }

    @Test
    void recentReturnsTheLastEventsOldestFirst() {
        for (int i = 0; i < 6; i++) {
            appended(store.append(i % 2 == 0 ? "M1" : "M2", i / 2, event("c-" + i)));
        }
        List<Long> lastThree = new ArrayList<>();
        for (StoredEvent e : store.recent(null, 3)) {
            lastThree.add(e.position());
        }
        assertEquals(List.of(4L, 5L, 6L), lastThree);
        List<Long> m1 = new ArrayList<>();
        for (StoredEvent e : store.recent("M1", 2)) {
            m1.add(e.position());
        }
        assertEquals(List.of(3L, 5L), m1);
        assertTrue(store.recent("M9", 10).isEmpty());
    }

    @Test
    void resetEmptiesAllTablesAndRestartsThePositionSequenceAtOne() {
        appended(store.append("M1", 0, event("c-1")));
        appended(store.append("M1", 1, event("c-2")));
        store.reset();
        assertEquals(0L, store.headPosition());
        assertTrue(store.memberIds().isEmpty());
        StoredEvent again = appended(store.append("M1", 0, event("c-1")));
        assertEquals(1L, again.position());
        assertEquals("EV-000001", again.eventId());
    }

    @Test
    void theUniqueConstraintOnMemberAndVersionIsTheLastLineOfDefence() {
        appended(store.append("M1", 0, event("c-1")));
        // Bypass the store (and its lock and checks): the database itself must still refuse a second version 1.
        assertThrows(DuplicateKeyException.class, () -> jdbc.sql(
                        "INSERT INTO events (position, event_id, member_id, version, schema_version, type, payload, "
                                + "command_id, recorded_at) VALUES (:position, :eventId, :memberId, :version, 2, "
                                + "'PointsEarned', '{}', :commandId, '2026-01-01T00:00:00Z')")
                .param("position", 900L)
                .param("eventId", "EV-000900")
                .param("memberId", "M1")
                .param("version", 1)
                .param("commandId", "other-command")
                .update());
        assertThrows(DuplicateKeyException.class, () -> jdbc.sql(
                        "INSERT INTO events (position, event_id, member_id, version, schema_version, type, payload, "
                                + "command_id, recorded_at) VALUES (:position, :eventId, :memberId, :version, 2, "
                                + "'PointsEarned', '{}', :commandId, '2026-01-01T00:00:00Z')")
                .param("position", 901L)
                .param("eventId", "EV-000901")
                .param("memberId", "M1")
                .param("version", 2)
                .param("commandId", "c-1")
                .update());
        assertEquals(1, store.currentVersion("M1"));
    }

    @Test
    @Timeout(60)
    void concurrentAppendsAtTheSameVersionHaveExactlyOneWinnerAndTheRestConflict() throws Exception {
        int threads = 8;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        int appendedCount = 0;
        int conflicts = 0;
        try {
            List<Future<AppendOutcome>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final String commandId = "race-" + t;
                Callable<AppendOutcome> writer = () -> {
                    go.await();
                    return store.append("M1", 0, event(commandId));
                };
                futures.add(pool.submit(writer));
            }
            go.countDown();
            for (Future<AppendOutcome> future : futures) {
                AppendOutcome outcome = future.get(30, TimeUnit.SECONDS);
                if (outcome instanceof AppendOutcome.Appended) {
                    appendedCount++;
                } else if (outcome instanceof AppendOutcome.Conflict conflict) {
                    assertEquals(1, conflict.actualVersion());
                    conflicts++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, appendedCount, "exactly one writer wins the version");
        assertEquals(threads - 1, conflicts, "every other writer sees a Conflict with the actual version");
        assertEquals(1, store.currentVersion("M1"));
        assertEquals(1L, store.headPosition());
    }

    @Test
    @Timeout(60)
    void concurrentAppendsOfTheSameCommandEndAsOneEventAndDuplicates() throws Exception {
        int threads = 6;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        int appendedCount = 0;
        int duplicates = 0;
        try {
            List<Future<AppendOutcome>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                Callable<AppendOutcome> writer = () -> {
                    go.await();
                    return store.append("M1", 0, event("same-command"));
                };
                futures.add(pool.submit(writer));
            }
            go.countDown();
            for (Future<AppendOutcome> future : futures) {
                AppendOutcome outcome = future.get(30, TimeUnit.SECONDS);
                if (outcome instanceof AppendOutcome.Appended) {
                    appendedCount++;
                } else if (outcome instanceof AppendOutcome.Duplicate) {
                    duplicates++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, appendedCount);
        assertEquals(threads - 1, duplicates);
        assertEquals(1L, store.headPosition());
        assertFalse(store.loadStream("M1", 0).isEmpty());
    }

    @Test
    void aConnectionFailureIsAStoreExceptionWithoutThePasswordInItsMessage() {
        String password = System.getenv("CL_DB_PASSWORD");
        // A role that does not exist: the server refuses the login, and the message must not echo any credential.
        DriverManagerDataSource refused = new DriverManagerDataSource(DbGate.URL, "coinledger_nobody", password);
        JdbcClient refusedJdbc = JdbcClient.create(refused);
        TransactionTemplate refusedTx = new TransactionTemplate(new DataSourceTransactionManager(refused));
        JdbcEventStore broken = new JdbcEventStore(refusedJdbc, refusedTx, Clock.systemUTC());
        StoreException onRead = assertThrows(StoreException.class, () -> broken.currentVersion("M1"));
        StoreException onWrite = assertThrows(StoreException.class, () -> broken.append("M1", 0, event("c-1")));
        assertFalse(onRead.getMessage().contains(password));
        assertFalse(onWrite.getMessage().contains(password));
    }

    private static List<Integer> versionsOf(List<StoredEvent> events) {
        List<Integer> result = new ArrayList<>();
        for (StoredEvent e : events) {
            result.add(e.version());
        }
        return result;
    }
}
