package com.senior.pocketbank.repository;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.senior.pocketbank.model.Direction;
import com.senior.pocketbank.model.LedgerEntry;
import com.senior.pocketbank.model.LedgerTotals;

/**
 * Ledger table access (architectural role: CONCRETE repository class of the data layer). Joins the service layer's
 * transaction. Lines are read in the order they were written (the bigserial id).
 */
@Repository
public class LedgerRepository {

    private static final String INSERT = """
            INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor)
            VALUES (:transferId, :accountId, :direction, :amount, :balanceAfter)
            """;

    private static final String SELECT_BY_ACCOUNT = """
            SELECT transfer_id, direction, amount_minor, balance_after_minor
              FROM ledger_entries
             WHERE account_id = :accountId
             ORDER BY id
            """;

    private static final String COUNT = "SELECT count(*) FROM ledger_entries";

    /** One row per account that has lines; sums are cast so the driver returns bigint. */
    private static final String TOTALS = """
            SELECT account_id,
                   CAST(COALESCE(SUM(CASE WHEN direction = 'CREDIT' THEN amount_minor END), 0) AS bigint) AS credits,
                   CAST(COALESCE(SUM(CASE WHEN direction = 'DEBIT' THEN amount_minor END), 0) AS bigint) AS debits
              FROM ledger_entries
             GROUP BY account_id
            """;

    private static final String DELETE_ALL = "DELETE FROM ledger_entries";

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client over the application's data source
     */
    public LedgerRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Writes one ledger line.
     *
     * @param transferId   the owning transfer (the transfers row must exist already)
     * @param accountId    the account
     * @param direction    DEBIT or CREDIT
     * @param amountMinor  amount in minor units
     * @param balanceAfter account balance right after the line
     */
    public void insert(String transferId, String accountId, Direction direction, long amountMinor, long balanceAfter) {
        jdbc.sql(INSERT)
                .param("transferId", transferId)
                .param("accountId", accountId)
                .param("direction", direction.name())
                .param("amount", amountMinor)
                .param("balanceAfter", balanceAfter)
                .update();
    }

    /** The lines of one account, oldest first. */
    public List<LedgerEntry> findByAccount(String accountId) {
        return jdbc.sql(SELECT_BY_ACCOUNT).param("accountId", accountId).query((rs, n) -> new LedgerEntry(
                rs.getString("transfer_id"),
                Direction.valueOf(rs.getString("direction")),
                rs.getLong("amount_minor"),
                rs.getLong("balance_after_minor"))).list();
    }

    /** Number of ledger lines. */
    public long count() {
        Long count = jdbc.sql(COUNT).query(Long.class).single();
        return count == null ? 0L : count;
    }

    /** Credits and debits per account (accounts without lines are absent). */
    public List<LedgerTotals> totalsByAccount() {
        return jdbc.sql(TOTALS).query((rs, n) -> new LedgerTotals(
                rs.getString("account_id"), rs.getLong("credits"), rs.getLong("debits"))).list();
    }

    /** Deletes every line (lab reset). */
    public void deleteAll() {
        jdbc.sql(DELETE_ALL).update();
    }
}
