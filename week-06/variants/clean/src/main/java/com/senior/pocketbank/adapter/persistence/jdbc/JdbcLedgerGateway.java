package com.senior.pocketbank.adapter.persistence.jdbc;

import java.util.List;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.pocketbank.entity.Direction;
import com.senior.pocketbank.entity.LedgerEntry;
import com.senior.pocketbank.usecase.LedgerGateway;

/** Interface adapter (jdbc persistence): implements {@link LedgerGateway} over the append-only {@code ledger_entries} table. */
public final class JdbcLedgerGateway implements LedgerGateway {

    private static final RowMapper<LedgerEntry> MAPPER = (rs, rowNum) -> new LedgerEntry(
            rs.getString("transfer_id"),
            rs.getString("account_id"),
            Direction.valueOf(rs.getString("direction")),
            rs.getLong("amount_minor"),
            rs.getLong("balance_after_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the gateway.
     *
     * @param jdbc the JDBC client of the variant's data source
     */
    public JdbcLedgerGateway(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void append(LedgerEntry entry) {
        jdbc.sql("INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor) "
                        + "VALUES (:transferId, :accountId, :direction, :amount, :balanceAfter)")
                .param("transferId", entry.transferId())
                .param("accountId", entry.accountId())
                .param("direction", entry.direction().name())
                .param("amount", entry.amountMinor())
                .param("balanceAfter", entry.balanceAfterMinor())
                .update();
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        // The bigserial id grows with every insert, so ordering by it is the order the lines were written in.
        return jdbc.sql("SELECT transfer_id, account_id, direction, amount_minor, balance_after_minor "
                        + "FROM ledger_entries WHERE account_id = :accountId ORDER BY id")
                .param("accountId", accountId)
                .query(MAPPER)
                .list();
    }

    @Override
    public long countEntries() {
        Long count = jdbc.sql("SELECT count(*) FROM ledger_entries").query(Long.class).single();
        return count;
    }
}
