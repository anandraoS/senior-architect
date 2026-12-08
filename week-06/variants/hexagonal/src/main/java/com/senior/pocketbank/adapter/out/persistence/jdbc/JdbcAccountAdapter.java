package com.senior.pocketbank.adapter.out.persistence.jdbc;

import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.SaveAccountsPort;
import com.senior.pocketbank.domain.Account;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Driven adapter (PostgreSQL through {@link JdbcClient}) implementing {@link LoadAccountsPort} and
 * {@link SaveAccountsPort}. It has no transaction code: the statements join the transaction that the composition root's
 * decorator opened around the whole use case (the JDBC connection is bound to the thread by the transaction manager).
 *
 * <p>Locking: {@link #loadPairForUpdate} issues ONE statement {@code WHERE id IN (?, ?) ORDER BY id COLLATE "C" FOR UPDATE}, so the two
 * rows are locked in ascending id order whatever the direction of the transfer; opposite concurrent transfers therefore
 * queue instead of deadlocking.
 */
public final class JdbcAccountAdapter implements LoadAccountsPort, SaveAccountsPort {

    private static final String COLUMNS = "SELECT id, holder, balance_minor, opening_minor FROM accounts";

    private static final RowMapper<Account> ACCOUNT = (rs, rowNumber) -> new Account(
            rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the adapter.
     *
     * @param jdbc the JDBC client over the application data source
     */
    public JdbcAccountAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Account> findAccount(String id) {
        return jdbc.sql(COLUMNS + " WHERE id = :id").param("id", id).query(ACCOUNT).optional();
    }

    @Override
    public List<Account> findAllAccounts() {
        return jdbc.sql(COLUMNS + " ORDER BY id").query(ACCOUNT).list();
    }

    @Override
    public Map<String, Account> loadPairForUpdate(String firstId, String secondId) {
        List<Account> rows = jdbc.sql(COLUMNS + " WHERE id IN (:first, :second) ORDER BY id COLLATE \"C\" FOR UPDATE")
                .param("first", firstId)
                .param("second", secondId)
                .query(ACCOUNT)
                .list();
        Map<String, Account> pair = new LinkedHashMap<>();
        for (Account row : rows) {
            pair.put(row.id(), row);
        }
        return pair;
    }

    @Override
    public void saveAccount(Account account) {
        int rows = jdbc.sql("UPDATE accounts SET balance_minor = :balance WHERE id = :id")
                .param("balance", account.balanceMinor())
                .param("id", account.id())
                .update();
        if (rows != 1) {
            throw new IllegalStateException("cannot save an account that does not exist");
        }
    }
}
