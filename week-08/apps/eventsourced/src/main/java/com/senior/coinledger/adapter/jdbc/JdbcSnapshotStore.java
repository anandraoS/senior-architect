package com.senior.coinledger.adapter.jdbc;

import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;

/**
 * Adapter (jdbc, PostgreSQL 16) for the {@link SnapshotStore} port: one row per member in {@code snapshots}, replaced
 * by an upsert. A snapshot is an optimisation, never a source of truth: nothing here is part of the event history.
 *
 * <p>Constructor shape: {@code new JdbcSnapshotStore(JdbcClient jdbc)}; every method is a single statement, so no
 * transaction template is needed.
 */
public final class JdbcSnapshotStore implements SnapshotStore {

    private static final RowMapper<Snapshot> MAPPER = (rs, rowNum) -> new Snapshot(
            rs.getString("member_id"),
            rs.getInt("version"),
            rs.getLong("balance"));

    private final JdbcClient jdbc;

    /**
     * Creates the store.
     *
     * @param jdbc the JDBC client of the pool
     */
    public JdbcSnapshotStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public Optional<Snapshot> find(String memberId) {
        return JdbcSupport.guard("snapshot find", () -> jdbc.sql(
                        "SELECT member_id, version, balance FROM snapshots WHERE member_id = :memberId")
                .param("memberId", memberId)
                .query(MAPPER)
                .optional());
    }

    @Override
    public void save(Snapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        JdbcSupport.guard("snapshot save", () -> jdbc.sql(
                        "INSERT INTO snapshots (member_id, version, balance) VALUES (:memberId, :version, :balance) "
                                + "ON CONFLICT (member_id) DO UPDATE SET version = EXCLUDED.version, balance = EXCLUDED.balance")
                .param("memberId", snapshot.memberId())
                .param("version", snapshot.version())
                .param("balance", snapshot.balance())
                .update());
    }

    @Override
    public int deleteOne(String memberId) {
        return JdbcSupport.guard("snapshot delete", () -> jdbc.sql("DELETE FROM snapshots WHERE member_id = :memberId")
                .param("memberId", memberId)
                .update());
    }

    @Override
    public int deleteAll() {
        return JdbcSupport.guard("snapshot delete all", () -> jdbc.sql("DELETE FROM snapshots").update());
    }

    @Override
    public void reset() {
        deleteAll();
    }
}
