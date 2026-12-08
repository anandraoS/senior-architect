package com.senior.pocketbank.infrastructure.persistence.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.repository.AccountRepository;

/**
 * Infrastructure (JDBC adapter): implements the domain ring's {@link AccountRepository} with {@link JdbcClient}. The
 * statements run on the connection of the surrounding unit of work (a Spring transaction opened by {@code SpringUnitOfWork}),
 * so {@link #lockForTransfer} holds its row locks until that transaction ends. Registered only when
 * {@code pocketbank.persistence=jdbc}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
public class JdbcAccountRepository implements AccountRepository {

    private static final RowMapper<Account> ACCOUNT = (rs, rowNumber) -> new Account(
            rs.getString("id"), rs.getString("holder"), rs.getLong("balance_minor"), rs.getLong("opening_minor"));

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client of the single data source
     */
    public JdbcAccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Account> findAll() {
        return jdbc.sql(JdbcSql.ACCOUNTS_ALL).query(ACCOUNT).list();
    }

    @Override
    public Optional<Account> findById(String id) {
        return jdbc.sql(JdbcSql.ACCOUNT_BY_ID).param("id", id).query(ACCOUNT).optional();
    }

    /** One statement, ascending id order, {@code FOR UPDATE}: whatever the argument order, the lock order is the same. */
    @Override
    public List<Account> lockForTransfer(String firstId, String secondId) {
        return jdbc.sql(JdbcSql.ACCOUNTS_LOCK_ORDERED)
                .param("first", firstId)
                .param("second", secondId)
                .query(ACCOUNT)
                .list();
    }

    @Override
    public void save(Account account) {
        int rows = jdbc.sql(JdbcSql.ACCOUNT_SET_BALANCE)
                .param("balance", account.balanceMinor())
                .param("id", account.id())
                .update();
        if (rows != 1) {
            throw new IllegalStateException("expected to update exactly one account row but updated " + rows);
        }
    }
}
