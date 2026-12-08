package com.senior.pocketbank.adapter.out.persistence.jdbc;

import com.senior.pocketbank.application.port.out.FixturePort;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.Fixture;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Driven adapter (PostgreSQL) implementing {@link FixturePort}. {@link #ensureFixture()} (called once at startup by the
 * {@link SchemaInitializer}) inserts the fixture accounts only when they are missing; {@link #resetToFixture()} (called in
 * a transaction by the lab) restores them and empties everything else. The statements act on the schema selected by the
 * JDBC URL ({@code currentSchema=pb_hexagonal}), nowhere else.
 */
public final class JdbcFixtureAdapter implements FixturePort {

    private static final String INSERT = "INSERT INTO accounts (id, holder, balance_minor, opening_minor)"
            + " VALUES (:id, :holder, :balance, :opening)";

    private final JdbcClient jdbc;

    /**
     * Creates the adapter.
     *
     * @param jdbc the JDBC client over the application data source
     */
    public JdbcFixtureAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Inserts the fixture accounts that do not exist yet; existing rows are left untouched. */
    public void ensureFixture() {
        for (Account account : Fixture.accounts()) {
            insert(account, " ON CONFLICT (id) DO NOTHING");
        }
    }

    @Override
    public void resetToFixture() {
        jdbc.sql("DELETE FROM ledger_entries").update();
        jdbc.sql("DELETE FROM transfers").update();
        List<String> ids = Fixture.accounts().stream().map(Account::id).toList();
        jdbc.sql("DELETE FROM accounts WHERE id NOT IN (:ids)").param("ids", ids).update();
        for (Account account : Fixture.accounts()) {
            insert(account, " ON CONFLICT (id) DO UPDATE SET holder = EXCLUDED.holder,"
                    + " balance_minor = EXCLUDED.balance_minor, opening_minor = EXCLUDED.opening_minor");
        }
        jdbc.sql("SELECT setval('transfer_seq', 1, false)").query(Long.class).single();
    }

    private void insert(Account account, String conflictClause) {
        jdbc.sql(INSERT + conflictClause)
                .param("id", account.id())
                .param("holder", account.holder())
                .param("balance", account.balanceMinor())
                .param("opening", account.openingMinor())
                .update();
    }
}
