package com.senior.pocketbank.adapter.persistence.jdbc;

import org.springframework.jdbc.core.simple.JdbcClient;

import com.senior.pocketbank.entity.Account;
import com.senior.pocketbank.entity.Fixture;
import com.senior.pocketbank.usecase.FixtureGateway;

/**
 * Interface adapter (jdbc persistence): implements the lab's {@link FixtureGateway}. Runs inside the caller's transaction:
 * ledger first (it references transfers), then transfers, then the accounts are upserted back to the fixture, then the
 * sequence restarts at 1.
 */
public final class JdbcFixtureGateway implements FixtureGateway {

    private final JdbcClient jdbc;

    /**
     * Creates the gateway.
     *
     * @param jdbc the JDBC client of the variant's data source
     */
    public JdbcFixtureGateway(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void reset() {
        jdbc.sql("DELETE FROM ledger_entries").update();
        jdbc.sql("DELETE FROM transfers").update();
        for (Account account : Fixture.accounts()) {
            jdbc.sql("INSERT INTO accounts (id, holder, balance_minor, opening_minor) VALUES (:id, :holder, :balance, :opening) "
                            + "ON CONFLICT (id) DO UPDATE SET holder = EXCLUDED.holder, "
                            + "balance_minor = EXCLUDED.balance_minor, opening_minor = EXCLUDED.opening_minor")
                    .param("id", account.id())
                    .param("holder", account.holder())
                    .param("balance", account.balanceMinor())
                    .param("opening", account.openingMinor())
                    .update();
        }
        // setval(seq, 1, false): the NEXT nextval() returns 1.
        jdbc.sql("SELECT setval('transfer_seq', 1, false)").query(Long.class).single();
    }
}
