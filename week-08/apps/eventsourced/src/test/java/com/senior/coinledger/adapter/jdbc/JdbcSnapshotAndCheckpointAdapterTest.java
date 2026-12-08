package com.senior.coinledger.adapter.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.support.DbGate;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Adapter test of {@link JdbcSnapshotStore}, {@link JdbcCheckpointStore} and of the schema script against a REAL
 * PostgreSQL. SKIPPED unless {@code CL_DB_PASSWORD} is set and 127.0.0.1:20805 answers (see {@link DbGate}). It empties
 * the tables of the schema {@code coinledger}.
 */
class JdbcSnapshotAndCheckpointAdapterTest {

    private static HikariDataSource dataSource;
    private static JdbcClient jdbc;
    private static JdbcSnapshotStore snapshots;
    private static JdbcCheckpointStore checkpoints;
    private static JdbcEventStore events;

    @BeforeAll
    static void connect() {
        DbGate.require();
        dataSource = DbGate.newDataSource(4);
        jdbc = JdbcClient.create(dataSource);
        new JdbcSchema(jdbc).apply();
        snapshots = new JdbcSnapshotStore(jdbc);
        checkpoints = new JdbcCheckpointStore(jdbc);
        events = new JdbcEventStore(jdbc, new TransactionTemplate(new DataSourceTransactionManager(dataSource)), Clock.systemUTC());
    }

    @AfterAll
    static void disconnect() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @BeforeEach
    void emptyTheTables() {
        events.reset();
    }

    @Test
    void snapshotSaveReplacesThePreviousSnapshotOfTheMember() {
        assertTrue(snapshots.find("M1").isEmpty());
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.save(new Snapshot("M1", 10, 250));
        assertEquals(new Snapshot("M1", 10, 250), snapshots.find("M1").orElseThrow());
    }

    @Test
    void snapshotDeleteOneAndDeleteAllReturnHowManyRowsWereRemoved() {
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.save(new Snapshot("M2", 5, 40));
        snapshots.save(new Snapshot("M3", 5, 10));
        assertEquals(1, snapshots.deleteOne("M1"));
        assertEquals(0, snapshots.deleteOne("M1"));
        assertEquals(2, snapshots.deleteAll());
        assertEquals(0, snapshots.deleteAll());
        assertTrue(snapshots.find("M2").isEmpty());
    }

    @Test
    void snapshotResetEmptiesTheTable() {
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.reset();
        assertTrue(snapshots.find("M1").isEmpty());
    }

    @Test
    void checkpointIsZeroWhenUnknownAndSetReplacesIt() {
        assertEquals(0L, checkpoints.get("wallet-projection"));
        checkpoints.set("wallet-projection", 7);
        assertEquals(7L, checkpoints.get("wallet-projection"));
        checkpoints.set("wallet-projection", 12);
        assertEquals(12L, checkpoints.get("wallet-projection"));
    }

    @Test
    void checkpointNamesAreIndependentAndResetClearsThem() {
        checkpoints.set("wallet-projection", 7);
        checkpoints.set("other-projection", 3);
        assertEquals(3L, checkpoints.get("other-projection"));
        assertEquals(7L, checkpoints.get("wallet-projection"));
        checkpoints.reset();
        assertEquals(0L, checkpoints.get("wallet-projection"));
        assertEquals(0L, checkpoints.get("other-projection"));
    }

    @Test
    void theSchemaScriptCreatedTheFiveTablesAndTheSequence() {
        Integer tables = jdbc.sql("SELECT count(*) FROM information_schema.tables WHERE table_schema = 'coinledger' "
                        + "AND table_name IN ('events', 'snapshots', 'wallet_view', 'history_view', 'projector_checkpoint')")
                .query(Integer.class).single();
        assertEquals(5, tables);
        Integer sequences = jdbc.sql("SELECT count(*) FROM information_schema.sequences WHERE sequence_schema = 'coinledger' "
                        + "AND sequence_name = 'event_position_seq'")
                .query(Integer.class).single();
        assertEquals(1, sequences);
    }

    @Test
    void theEventTableHasTheUniqueConstraintsThatGuardVersionsAndCommands() {
        Integer named = jdbc.sql("SELECT count(*) FROM information_schema.table_constraints "
                        + "WHERE table_schema = 'coinledger' AND table_name = 'events' AND constraint_type = 'UNIQUE' "
                        + "AND constraint_name IN ('events_member_version_key', 'events_member_command_key')")
                .query(Integer.class).single();
        assertEquals(2, named);
        Integer primaryKeys = jdbc.sql("SELECT count(*) FROM information_schema.table_constraints "
                        + "WHERE table_schema = 'coinledger' AND table_name = 'history_view' AND constraint_type = 'PRIMARY KEY'")
                .query(Integer.class).single();
        assertEquals(1, primaryKeys);
    }
}
