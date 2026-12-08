package com.senior.pocketbank.engine.jdbc;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.port.FixtureEngine;

/**
 * Deterministic fixture for the PostgreSQL tables (used by {@code jdbc} and {@code jpa}). {@link #reset} is destructive for THIS
 * schema only: it truncates the ledger and the transfers, upserts ACC-A, ACC-B, ACC-C, ... and deletes accounts beyond the
 * requested count, all in one transaction.
 *
 * <p>Guard: the unqualified TRUNCATE acts on the schema selected by the JDBC URL, and the engine refuses to run unless that
 * schema is one of PocketBank's own ({@code pocketbank} or {@code pocketbank_test}), so a mis-pointed URL cannot wipe another
 * schema. The append-only trigger does not block TRUNCATE (documented limitation: a guard, not an audit-grade control).
 */
@Component
@ConditionalOnExpression("!'${pocketbank.persistence:jdbc}'.equalsIgnoreCase('mongo')")
public class JdbcFixtureEngine implements FixtureEngine {

    private static final Logger LOG = Logger.getLogger(JdbcFixtureEngine.class.getName());

    private final JdbcClient jdbc;
    private final Clock clock;
    private final TransactionTemplate tx;

    public JdbcFixtureEngine(
            JdbcClient jdbc, PlatformTransactionManager txManager, Clock clock, PocketBankProperties props) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setTimeout(props.transactionTimeoutSeconds());
    }

    @Override
    public boolean isEmpty() {
        Boolean empty = jdbc.sql(JdbcSql.ACCOUNTS_EMPTY).query(Boolean.class).single();
        return empty != null && empty;
    }

    @Override
    public void reset(long balanceMinor, int accounts) {
        if (balanceMinor < 0L || balanceMinor > 100_000_000L || accounts < 2 || accounts > 20) {
            throw new IllegalArgumentException("balanceMinor must be 0..100000000 and accounts 2..20");
        }
        tx.executeWithoutResult(status -> {
            String schema = jdbc.sql(JdbcSql.CURRENT_SCHEMA).query(String.class).single();
            if (!"pocketbank".equals(schema) && !"pocketbank_test".equals(schema)) {
                throw new IllegalStateException("fixture reset refused: the current schema is not a PocketBank schema");
            }
            jdbc.sql(JdbcSql.TRUNCATE_LEDGER_AND_TRANSFERS).update();
            OffsetDateTime now = OffsetDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
            List<String> keep = new ArrayList<>();
            for (int i = 0; i < accounts; i++) {
                String id = accountId(i);
                keep.add(id);
                jdbc.sql(JdbcSql.UPSERT_ACCOUNT)
                        .param("id", id)
                        .param("holder", holder(i))
                        .param("balance", balanceMinor)
                        .param("now", now)
                        .update();
            }
            jdbc.sql(JdbcSql.DELETE_ACCOUNTS_NOT_IN).param("keep", keep).update();
        });
        LOG.info("fixture reset: accounts=" + accounts + " balanceMinor=" + balanceMinor);
    }

    /** ACC-A, ACC-B, ... ACC-T. */
    static String accountId(int index) {
        return "ACC-" + (char) ('A' + index);
    }

    /** "Asha Rao", "Bala Iyer", then "Holder C", "Holder D", ... */
    static String holder(int index) {
        return switch (index) {
            case 0 -> "Asha Rao";
            case 1 -> "Bala Iyer";
            default -> "Holder " + (char) ('A' + index);
        };
    }
}
