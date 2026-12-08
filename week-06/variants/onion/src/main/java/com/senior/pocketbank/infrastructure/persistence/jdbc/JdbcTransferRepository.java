package com.senior.pocketbank.infrastructure.persistence.jdbc;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Transfer;
import com.senior.pocketbank.core.repository.DuplicateIdempotencyKeyException;
import com.senior.pocketbank.core.repository.TransferRepository;

/**
 * Infrastructure (JDBC adapter): implements the domain ring's {@link TransferRepository}. The unique constraint on
 * {@code transfers.idempotency_key} is the last line of defence against two concurrent requests with the same key: its
 * violation is translated into the repository contract's {@link DuplicateIdempotencyKeyException}, so the application ring
 * never sees a Spring or JDBC exception type. Registered only when {@code pocketbank.persistence=jdbc}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
public class JdbcTransferRepository implements TransferRepository {

    private static final RowMapper<Transfer> TRANSFER = (rs, rowNumber) -> new Transfer(
            rs.getString("id"),
            rs.getString("idempotency_key"),
            rs.getString("request_hash"),
            rs.getString("from_account"),
            rs.getString("to_account"),
            rs.getLong("amount_minor"),
            rs.getLong("from_balance_minor"),
            rs.getLong("to_balance_minor"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant().truncatedTo(ChronoUnit.SECONDS).toString());

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client of the single data source
     */
    public JdbcTransferRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(String idempotencyKey) {
        return jdbc.sql(JdbcSql.TRANSFER_BY_KEY).param("key", idempotencyKey).query(TRANSFER).optional();
    }

    @Override
    public Optional<Transfer> findById(String transferId) {
        return jdbc.sql(JdbcSql.TRANSFER_BY_ID).param("id", transferId).query(TRANSFER).optional();
    }

    /** Takes the next database sequence value; the sequence is not rolled back, so a failed transfer leaves a gap. */
    @Override
    public String nextTransferId() {
        Long next = jdbc.sql(JdbcSql.TRANSFER_NEXT_SEQUENCE).query(Long.class).single();
        return Transfer.idFor(next);
    }

    @Override
    public void save(Transfer transfer) {
        try {
            jdbc.sql(JdbcSql.TRANSFER_INSERT)
                    .param("id", transfer.id())
                    .param("key", transfer.idempotencyKey())
                    .param("hash", transfer.requestHash())
                    .param("from", transfer.fromAccount())
                    .param("to", transfer.toAccount())
                    .param("amount", transfer.amountMinor())
                    .param("fromBalance", transfer.fromBalanceMinor())
                    .param("toBalance", transfer.toBalanceMinor())
                    .param("createdAt", OffsetDateTime.ofInstant(Instant.parse(transfer.createdAt()), ZoneOffset.UTC))
                    .update();
        } catch (DuplicateKeyException e) {
            throw new DuplicateIdempotencyKeyException();
        }
    }

    @Override
    public long count() {
        Long count = jdbc.sql(JdbcSql.TRANSFER_COUNT).query(Long.class).single();
        return count;
    }
}
