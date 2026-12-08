package com.senior.pocketbank.adapter.persistence.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.usecase.AccountGateway;

/**
 * Interface adapter (jdbc persistence): implements the use-case ring's {@link AccountGateway} with plain SQL through
 * {@link JdbcClient}. The transaction is not opened here: it belongs to the surrounding {@code TransactionBoundary}, and
 * {@link JdbcClient} joins it through the shared connection.
 *
 * <p>Locking (ADR-008): {@link #lockForUpdate} issues ONE statement {@code WHERE id IN (?, ?) ORDER BY id FOR UPDATE}, so
 * the two rows are locked in ascending id order whichever way the transfer goes. {@code COLLATE "C"} fixes the order to
 * byte order, independent of the database locale.
 */
public final class JdbcAccountGateway implements AccountGateway {

    private static final String COLUMNS = "id, holder, balance_minor, opening_minor";

    private static final RowMapper<Account> MAPPER = (rs, rowNum) -> new Account(
            rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the gateway.
     *
     * @param jdbc the JDBC client of the variant's data source
     */
    public JdbcAccountGateway(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Account> findAll() {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts ORDER BY id COLLATE \"C\"").query(MAPPER).list();
    }

    @Override
    public Optional<Account> findById(String id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE id = :id").param("id", id).query(MAPPER).optional();
    }

    @Override
    public List<Account> lockForUpdate(String firstId, String secondId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE id IN (:a, :b) ORDER BY id COLLATE \"C\" FOR UPDATE")
                .param("a", firstId)
                .param("b", secondId)
                .query(MAPPER)
                .list();
    }

    @Override
    public void save(Account account) {
        int rows = jdbc.sql("UPDATE accounts SET balance_minor = :balance WHERE id = :id")
                .param("balance", account.balanceMinor())
                .param("id", account.id())
                .update();
        if (rows != 1) {
            throw new IllegalStateException("account row to update was not found");
        }
    }
}
