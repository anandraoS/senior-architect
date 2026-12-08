package com.senior.coinledger.adapter.jdbc;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.WalletView;

/**
 * Adapter (jdbc, PostgreSQL 16) for the {@link ReadModelStore} port: the query side of CQRS in the tables
 * {@code wallet_view} and {@code history_view}, written only by the projector.
 *
 * <p>{@code append} inserts the history row and upserts the wallet row in ONE transaction. A second history row for the
 * same member and version violates the primary key {@code (member_id, version)}: the transaction rolls back (the wallet
 * row stays as it was) and the violation is reported as a {@link StoreException}, never silently overwritten.
 *
 * <p>Constructor shape: {@code new JdbcReadModelStore(JdbcClient jdbc, TransactionTemplate transactions)}; the template
 * must be built over the same {@code DataSource} as the client.
 */
public final class JdbcReadModelStore implements ReadModelStore {

    private static final RowMapper<WalletView> WALLET_MAPPER = (rs, rowNum) -> new WalletView(
            rs.getString("member_id"),
            rs.getLong("balance"),
            rs.getInt("last_version"));

    private static final RowMapper<HistoryEntry> HISTORY_MAPPER = (rs, rowNum) -> new HistoryEntry(
            rs.getInt("version"),
            rs.getString("event_id"),
            rs.getString("type"),
            rs.getLong("points"),
            rs.getString("reason"),
            rs.getString("recorded_at"),
            rs.getLong("balance_after"));

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;

    /**
     * Creates the store.
     *
     * @param jdbc the JDBC client of the pool
     * @param transactions the transaction template over the same data source
     */
    public JdbcReadModelStore(JdbcClient jdbc, TransactionTemplate transactions) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    @Override
    public Optional<WalletView> wallet(String memberId) {
        return JdbcSupport.guard("wallet read", () -> jdbc.sql(
                        "SELECT member_id, balance, last_version FROM wallet_view WHERE member_id = :memberId")
                .param("memberId", memberId)
                .query(WALLET_MAPPER)
                .optional());
    }

    @Override
    public List<HistoryEntry> history(String memberId) {
        return JdbcSupport.guard("history read", () -> jdbc.sql(
                        "SELECT version, event_id, type, points, reason, recorded_at, balance_after "
                                + "FROM history_view WHERE member_id = :memberId ORDER BY version")
                .param("memberId", memberId)
                .query(HISTORY_MAPPER)
                .list());
    }

    @Override
    public int lastVersion(String memberId) {
        return JdbcSupport.guard("last version read", () -> jdbc.sql(
                        "SELECT last_version FROM wallet_view WHERE member_id = :memberId")
                .param("memberId", memberId)
                .query(Integer.class)
                .optional()
                .orElse(0));
    }

    @Override
    public void append(String memberId, HistoryEntry entry) {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(entry, "entry");
        try {
            transactions.executeWithoutResult(status -> {
                jdbc.sql("INSERT INTO history_view (member_id, version, event_id, type, points, reason, recorded_at, "
                                + "balance_after) VALUES (:memberId, :version, :eventId, :type, :points, :reason, "
                                + ":recordedAt, :balanceAfter)")
                        .param("memberId", memberId)
                        .param("version", entry.version())
                        .param("eventId", entry.eventId())
                        .param("type", entry.type())
                        .param("points", entry.points())
                        .param("reason", entry.reason())
                        .param("recordedAt", entry.recordedAt())
                        .param("balanceAfter", entry.balanceAfter())
                        .update();
                jdbc.sql("INSERT INTO wallet_view (member_id, balance, last_version) "
                                + "VALUES (:memberId, :balance, :lastVersion) "
                                + "ON CONFLICT (member_id) DO UPDATE SET balance = EXCLUDED.balance, "
                                + "last_version = EXCLUDED.last_version")
                        .param("memberId", memberId)
                        .param("balance", entry.balanceAfter())
                        .param("lastVersion", entry.version())
                        .update();
            });
        } catch (DuplicateKeyException violation) {
            // Reported after the rollback, outside the aborted transaction.
            throw new StoreException("history row already exists for " + memberId + " version " + entry.version());
        } catch (DataAccessException | TransactionException e) {
            throw JdbcSupport.failure("read model append", e);
        }
    }

    @Override
    public void clear() {
        // One statement: both tables are emptied atomically. history_view is listed first because append() touches the
        // tables in that order (TRUNCATE locks in list order), which keeps the two operations deadlock-free.
        JdbcSupport.guard("read model clear", () -> jdbc.sql("TRUNCATE TABLE history_view, wallet_view").update());
    }

    @Override
    public boolean corrupt(String memberId, long balance) {
        int rows = JdbcSupport.guard("read model corrupt", () -> jdbc.sql(
                        "UPDATE wallet_view SET balance = :balance WHERE member_id = :memberId")
                .param("balance", balance)
                .param("memberId", memberId)
                .update());
        return rows > 0;
    }

    @Override
    public void reset() {
        clear();
    }
}
