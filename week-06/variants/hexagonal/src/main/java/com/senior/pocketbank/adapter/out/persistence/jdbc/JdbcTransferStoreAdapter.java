package com.senior.pocketbank.adapter.out.persistence.jdbc;

import com.senior.pocketbank.application.port.out.IdempotencyRaceException;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.Transfer;
import com.senior.pocketbank.domain.TransferPolicy;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Driven adapter (PostgreSQL) implementing {@link TransferStorePort}. The transfers table carries the idempotency key
 * with a UNIQUE constraint, which is the final arbiter of two concurrent requests with the same key: the loser's insert
 * fails with a unique violation, which this adapter translates into the technology-free
 * {@link IdempotencyRaceException}. It is thrown straight out of the transaction (PostgreSQL has aborted it anyway); the
 * decorator in the composition root re-runs the use case after the rollback, and the second run answers a replay.
 * Transfer ids come from the database sequence {@code transfer_seq} (a rolled-back transfer leaves a gap, a lab reset
 * restarts the sequence).
 */
public final class JdbcTransferStoreAdapter implements TransferStorePort {

    private static final String SELECT = "SELECT id, idempotency_key, request_hash, from_account, to_account, amount_minor,"
            + " from_balance_minor, to_balance_minor, created_at FROM transfers";

    private static final RowMapper<Transfer> TRANSFER = (rs, rowNumber) -> new Transfer(
            rs.getString("id"), rs.getString("idempotency_key"), rs.getString("request_hash"),
            rs.getString("from_account"), rs.getString("to_account"), rs.getLong("amount_minor"),
            rs.getLong("from_balance_minor"), rs.getLong("to_balance_minor"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant());

    private final JdbcClient jdbc;

    /**
     * Creates the adapter.
     *
     * @param jdbc the JDBC client over the application data source
     */
    public JdbcTransferStoreAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Transfer> findTransfer(String id) {
        return jdbc.sql(SELECT + " WHERE id = :id").param("id", id).query(TRANSFER).optional();
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String key) {
        return jdbc.sql(SELECT + " WHERE idempotency_key = :key").param("key", key).query(TRANSFER).optional();
    }

    @Override
    public String nextTransferId() {
        Long next = jdbc.sql("SELECT nextval('transfer_seq')").query(Long.class).single();
        return TransferPolicy.formatTransferId(next);
    }

    @Override
    public void saveTransfer(Transfer transfer) {
        try {
            jdbc.sql("INSERT INTO transfers (id, idempotency_key, request_hash, from_account, to_account, amount_minor,"
                            + " from_balance_minor, to_balance_minor, created_at)"
                            + " VALUES (:id, :key, :hash, :from, :to, :amount, :fromBalance, :toBalance, :createdAt)")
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
        } catch (DuplicateKeyException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains("idempotency_key")) {
                throw new IdempotencyRaceException(e);
            }
            throw e;
        }
    }

    @Override
    public long countTransfers() {
        Long count = jdbc.sql("SELECT count(*) FROM transfers").query(Long.class).single();
        return count;
    }
}
