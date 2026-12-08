package com.senior.pocketbank.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.pocketbank.model.IdempotencyRaceException;
import com.senior.pocketbank.model.TransferRecord;

/**
 * Transfers table and the transfer sequence (architectural role: CONCRETE repository class of the data layer). Joins the
 * service layer's transaction; the only exception it translates is the idempotency unique violation, which becomes the
 * model's {@link IdempotencyRaceException} so that the layers above need no knowledge of SQL states.
 *
 * <p>A database sequence is not transactional: a value taken by a transfer that is rolled back afterwards is not given
 * back, so ids can have gaps after a failure. The memory-based variants restore their counter instead.
 */
@Repository
public class TransferRepository {

    private static final String COLUMNS = """
            id, idempotency_key, request_hash, from_account, to_account, amount_minor,
            from_balance_minor, to_balance_minor, created_at
            """;

    private static final String SELECT_BY_KEY = "SELECT " + COLUMNS + " FROM transfers WHERE idempotency_key = :key";

    private static final String SELECT_BY_ID = "SELECT " + COLUMNS + " FROM transfers WHERE id = :id";

    private static final String INSERT = """
            INSERT INTO transfers (id, idempotency_key, request_hash, from_account, to_account, amount_minor,
                                   from_balance_minor, to_balance_minor, created_at)
            VALUES (:id, :key, :hash, :from, :to, :amount, :fromBalance, :toBalance, :createdAt)
            """;

    private static final String NEXT_VALUE = "SELECT nextval('transfer_seq')";

    private static final String RESTART_SEQUENCE = "SELECT setval('transfer_seq', 1, false)";

    private static final String COUNT = "SELECT count(*) FROM transfers";

    private static final String DELETE_ALL = "DELETE FROM transfers";

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client over the application's data source
     */
    public TransferRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** The transfer stored for this idempotency key, if any. */
    public Optional<TransferRecord> findByKey(String idempotencyKey) {
        return jdbc.sql(SELECT_BY_KEY).param("key", idempotencyKey).query((rs, n) -> map(rs)).optional();
    }

    /** The transfer with this id, if any. */
    public Optional<TransferRecord> findById(String id) {
        return jdbc.sql(SELECT_BY_ID).param("id", id).query((rs, n) -> map(rs)).optional();
    }

    /** Takes the next transfer id from the sequence: {@code TRF-} plus six digits. */
    public String nextId() {
        Long value = jdbc.sql(NEXT_VALUE).query(Long.class).single();
        return String.format("TRF-%06d", value == null ? 0L : value);
    }

    /**
     * Stores a transfer. A violation of the idempotency unique constraint (a concurrent request with the same key
     * committed first) is raised as {@link IdempotencyRaceException}; anything else propagates unchanged.
     *
     * @param transfer the transfer to store
     */
    public void insert(TransferRecord transfer) {
        try {
            jdbc.sql(INSERT)
                    .param("id", transfer.id())
                    .param("key", transfer.idempotencyKey())
                    .param("hash", transfer.requestHash())
                    .param("from", transfer.fromAccount())
                    .param("to", transfer.toAccount())
                    .param("amount", transfer.amountMinor())
                    .param("fromBalance", transfer.fromBalanceMinor())
                    .param("toBalance", transfer.toBalanceMinor())
                    .param("createdAt", OffsetDateTime.ofInstant(transfer.createdAt(), ZoneOffset.UTC))
                    .update();
        } catch (RuntimeException e) {
            if (UniqueViolations.isIdempotencyKey(e)) {
                throw new IdempotencyRaceException(e);
            }
            throw e;
        }
    }

    /** Number of stored transfers. */
    public long count() {
        Long count = jdbc.sql(COUNT).query(Long.class).single();
        return count == null ? 0L : count;
    }

    /** Deletes every transfer (lab reset; the ledger lines must be deleted first). */
    public void deleteAll() {
        jdbc.sql(DELETE_ALL).update();
    }

    /** Makes the next {@link #nextId()} return {@code TRF-000001} again (lab reset). */
    public void restartSequence() {
        jdbc.sql(RESTART_SEQUENCE).query(Long.class).single();
    }

    private static TransferRecord map(ResultSet rs) throws SQLException {
        OffsetDateTime created = rs.getObject("created_at", OffsetDateTime.class);
        return new TransferRecord(
                rs.getString("id"),
                rs.getString("idempotency_key"),
                rs.getString("request_hash"),
                rs.getString("from_account"),
                rs.getString("to_account"),
                rs.getLong("amount_minor"),
                rs.getLong("from_balance_minor"),
                rs.getLong("to_balance_minor"),
                created.toInstant());
    }
}
