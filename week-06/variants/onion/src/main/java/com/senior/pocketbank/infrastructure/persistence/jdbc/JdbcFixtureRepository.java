package com.senior.pocketbank.infrastructure.persistence.jdbc;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.senior.pocketbank.core.model.Account;
import com.senior.pocketbank.core.model.DemoAccounts;
import com.senior.pocketbank.core.repository.FixtureRepository;

/**
 * Infrastructure (JDBC adapter): resets the schema's data to the demo fixture (ledger first, then transfers because of the
 * foreign keys, then the accounts, then the sequence). Runs inside the lab application service's unit of work. Registered
 * only when {@code pocketbank.persistence=jdbc}.
 */
@Component
@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
public class JdbcFixtureRepository implements FixtureRepository {

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc the JDBC client of the single data source
     */
    public JdbcFixtureRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public int reset() {
        jdbc.sql(JdbcSql.LEDGER_DELETE_ALL).update();
        jdbc.sql(JdbcSql.TRANSFERS_DELETE_ALL).update();
        List<Account> fixture = DemoAccounts.fixture();
        for (Account account : fixture) {
            jdbc.sql(JdbcSql.ACCOUNT_UPSERT)
                    .param("id", account.id())
                    .param("holder", account.holder())
                    .param("balance", account.balanceMinor())
                    .param("opening", account.openingMinor())
                    .update();
        }
        jdbc.sql(JdbcSql.SEQUENCE_RESTART).query(Long.class).single();
        return fixture.size();
    }
}
