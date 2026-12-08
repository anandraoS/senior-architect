package com.senior.pocketbank.adapter.out.persistence.jdbc;

import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.domain.LedgerEntry;

import java.util.List;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Driven adapter (PostgreSQL) implementing {@link LedgerPort}; lines are read back in id (= write) order. */
public final class JdbcLedgerAdapter implements LedgerPort {

    private static final RowMapper<LedgerEntry> ENTRY = (rs, rowNumber) -> new LedgerEntry(
            rs.getString("transfer_id"), rs.getString("account_id"),
            LedgerEntry.Direction.valueOf(rs.getString("direction")),
            rs.getLong("amount_minor"), rs.getLong("balance_after_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the adapter.
     *
     * @param jdbc the JDBC client over the application data source
     */
    public JdbcLedgerAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void append(LedgerEntry entry) {
        jdbc.sql("INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor)"
                        + " VALUES (:transferId, :accountId, :direction, :amount, :balanceAfter)")
                .param("transferId", entry.transferId())
                .param("accountId", entry.accountId())
                .param("direction", entry.direction().name())
                .param("amount", entry.amountMinor())
                .param("balanceAfter", entry.balanceAfterMinor())
                .update();
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        return jdbc.sql("SELECT transfer_id, account_id, direction, amount_minor, balance_after_minor"
                        + " FROM ledger_entries WHERE account_id = :accountId ORDER BY id")
                .param("accountId", accountId)
                .query(ENTRY)
                .list();
    }

    @Override
    public long countEntries() {
        Long count = jdbc.sql("SELECT count(*) FROM ledger_entries").query(Long.class).single();
        return count;
    }
}
