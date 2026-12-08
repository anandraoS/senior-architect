package com.senior.pocketbank.adapter.persistence.jdbc;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.pocketbank.entity.TransferRecord;
import com.senior.pocketbank.usecase.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.usecase.TransferGateway;

/**
 * Interface adapter (jdbc persistence): implements {@link TransferGateway} over PostgreSQL.
 *
 * <p>The idempotency race: two concurrent requests with one key can both pass the lookup. The loser fails on the unique
 * constraint of {@code transfers.idempotency_key} when it inserts. This adapter translates that technology error (SQLSTATE
 * 23505) into the use-case ring's {@link DuplicateIdempotencyKeyException}; the use case, which owns the transaction scope,
 * then re-runs the unit in a NEW transaction (PostgreSQL has already aborted the old one) and answers a replay.
 */
public final class JdbcTransferGateway implements TransferGateway {

    private static final String COLUMNS = "id, idempotency_key, request_hash, from_account, to_account, amount_minor, "
            + "from_balance_minor, to_balance_minor, created_at";

    private static final String UNIQUE_VIOLATION = "23505";

    private static final int MAX_CAUSE_DEPTH = 32;

    private static final RowMapper<TransferRecord> MAPPER = (rs, rowNum) -> new TransferRecord(
            rs.getString("id"),
            rs.getString("idempotency_key"),
            rs.getString("request_hash"),
            rs.getString("from_account"),
            rs.getString("to_account"),
            rs.getLong("amount_minor"),
            rs.getLong("from_balance_minor"),
            rs.getLong("to_balance_minor"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant());

    private final JdbcClient jdbc;

    /**
     * Creates the gateway.
     *
     * @param jdbc the JDBC client of the variant's data source
     */
    public JdbcTransferGateway(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<TransferRecord> findByIdempotencyKey(String idempotencyKey) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM transfers WHERE idempotency_key = :key")
                .param("key", idempotencyKey)
                .query(MAPPER)
                .optional();
    }

    @Override
    public Optional<TransferRecord> findById(String id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM transfers WHERE id = :id").param("id", id).query(MAPPER).optional();
    }

    @Override
    public String nextId() {
        // A sequence is not rolled back: a failed transfer leaves a gap in the numbers, never a duplicate.
        Long next = jdbc.sql("SELECT nextval('transfer_seq')").query(Long.class).single();
        return String.format(Locale.ROOT, "TRF-%06d", next);
    }

    @Override
    public void insert(TransferRecord transfer) {
        try {
            jdbc.sql("INSERT INTO transfers (" + COLUMNS + ") VALUES (:id, :key, :hash, :from, :to, :amount, :fromBalance, "
                            + ":toBalance, :createdAt)")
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
        } catch (DataAccessException e) {
            if (isUniqueViolation(e)) {
                throw new DuplicateIdempotencyKeyException(e);
            }
            throw e;
        }
    }

    @Override
    public long countTransfers() {
        Long count = jdbc.sql("SELECT count(*) FROM transfers").query(Long.class).single();
        return count;
    }

    /** True when an SQLSTATE 23505 (unique_violation) is anywhere in the cause chain. */
    static boolean isUniqueViolation(Throwable error) {
        int depth = 0;
        for (Throwable cause = error; cause != null && depth < MAX_CAUSE_DEPTH; cause = cause.getCause(), depth++) {
            if (cause instanceof SQLException sql && UNIQUE_VIOLATION.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
