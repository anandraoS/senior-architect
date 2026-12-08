package com.senior.coinledger.adapter.jdbc;

import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.coinledger.application.port.CheckpointStore;

/**
 * Adapter (jdbc, PostgreSQL 16) for the {@link CheckpointStore} port: the position a named projector has reached, one
 * row per name in {@code projector_checkpoint}. Because it lives in the database, the projector resumes after a restart
 * where it stopped and never projects an event twice.
 *
 * <p>Constructor shape: {@code new JdbcCheckpointStore(JdbcClient jdbc)}; every method is a single statement.
 */
public final class JdbcCheckpointStore implements CheckpointStore {

    private final JdbcClient jdbc;

    /**
     * Creates the store.
     *
     * @param jdbc the JDBC client of the pool
     */
    public JdbcCheckpointStore(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public long get(String name) {
        return JdbcSupport.guard("checkpoint get", () -> jdbc.sql(
                        "SELECT position FROM projector_checkpoint WHERE name = :name")
                .param("name", name)
                .query(Long.class)
                .optional()
                .orElse(0L));
    }

    @Override
    public void set(String name, long position) {
        Objects.requireNonNull(name, "name");
        JdbcSupport.guard("checkpoint set", () -> jdbc.sql(
                        "INSERT INTO projector_checkpoint (name, position) VALUES (:name, :position) "
                                + "ON CONFLICT (name) DO UPDATE SET position = EXCLUDED.position")
                .param("name", name)
                .param("position", position)
                .update());
    }

    @Override
    public void reset() {
        JdbcSupport.guard("checkpoint reset", () -> jdbc.sql("DELETE FROM projector_checkpoint").update());
    }
}
