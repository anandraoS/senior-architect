package com.senior.pocketbank.infrastructure.persistence.jdbc;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.LedgerEntry;
import com.senior.pocketbank.core.repository.LedgerRepository;

/**
 * Infrastructure (JDBC adapter): implements the domain ring's {@link LedgerRepository}. Lines are read back in insertion
 * order ({@code bigserial id}). Registered only when {@code pocketbank.persistence=jdbc}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
public class JdbcLedgerRepository implements LedgerRepository {

    private static final RowMapper<LedgerEntry> ENTRY = (rs, rowNumber) -> new LedgerEntry(
            rs.getString("transfer_id"),
            rs.getString("account_id"),
            LedgerEntry.Direction.valueOf(rs.getString("direction")),
            rs.getLong("amount_minor"),
            rs.getLong("balance_after_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client of the single data source
     */
    public JdbcLedgerRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void append(LedgerEntry entry) {
        jdbc.sql(JdbcSql.LEDGER_INSERT)
                .param("transferId", entry.transferId())
                .param("accountId", entry.accountId())
                .param("direction", entry.direction().name())
                .param("amount", entry.amountMinor())
                .param("balanceAfter", entry.balanceAfterMinor())
                .update();
    }

    @Override
    public List<LedgerEntry> findByAccount(String accountId) {
        return jdbc.sql(JdbcSql.LEDGER_BY_ACCOUNT).param("accountId", accountId).query(ENTRY).list();
    }

    @Override
    public long count() {
        Long count = jdbc.sql(JdbcSql.LEDGER_COUNT).query(Long.class).single();
        return count;
    }
}
