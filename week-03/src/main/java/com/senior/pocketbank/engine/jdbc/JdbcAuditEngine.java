package com.senior.pocketbank.engine.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.domain.Account;
import com.senior.pocketbank.domain.AccountRecon;
import com.senior.pocketbank.domain.LedgerEntry;
import com.senior.pocketbank.domain.Reconciliation;
import com.senior.pocketbank.port.AuditEngine;

/**
 * Read side for the PostgreSQL tables, shared by the {@code jdbc} and {@code jpa} adapters (same tables, same DataSource).
 * Reads never take row locks.
 *
 * <p>{@link #reconcile()} runs in ONE read-only REPEATABLE READ transaction: PostgreSQL then gives every statement the same
 * snapshot, so the per-account sums, the ledger count and the unpaired-transfer count cannot disagree because a transfer
 * committed in between (at READ COMMITTED each statement would see a different moment and the auditor could report a false
 * mismatch while transfers run).
 */
@Component
@ConditionalOnExpression("!'${pocketbank.persistence:jdbc}'.equalsIgnoreCase('mongo')")
public class JdbcAuditEngine implements AuditEngine {

    private final JdbcClient jdbc;
    private final TransactionTemplate snapshot;

    public JdbcAuditEngine(JdbcClient jdbc, PlatformTransactionManager txManager, PocketBankProperties props) {
        this.jdbc = jdbc;
        this.snapshot = new TransactionTemplate(txManager);
        this.snapshot.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.snapshot.setReadOnly(true);
        this.snapshot.setTimeout(props.transactionTimeoutSeconds());
    }

    @Override
    public List<Account> accounts() {
        return jdbc.sql(JdbcSql.ACCOUNTS_ALL)
                .query((rs, n) -> new Account(
                        rs.getString("id"), rs.getString("holder"), rs.getString("currency"), rs.getLong("balance_minor"),
                        rs.getLong("opening_minor"), rs.getLong("version")))
                .list();
    }

    @Override
    public Optional<Account> account(String id) {
        return jdbc.sql(JdbcSql.ACCOUNT_BY_ID)
                .param("id", id)
                .query((rs, n) -> new Account(
                        rs.getString("id"), rs.getString("holder"), rs.getString("currency"), rs.getLong("balance_minor"),
                        rs.getLong("opening_minor"), rs.getLong("version")))
                .optional();
    }

    @Override
    public List<LedgerEntry> ledger(String accountId, int limit) {
        return jdbc.sql(JdbcSql.LEDGER_OF_ACCOUNT)
                .param("accountId", accountId)
                .param("limit", Integer.valueOf(limit))
                .query((rs, n) -> new LedgerEntry(
                        rs.getLong("id"), rs.getString("transfer_id"), rs.getString("account_id"), rs.getString("direction"),
                        rs.getLong("amount_minor"), rs.getLong("balance_after_minor"),
                        rs.getObject("created_at", java.time.OffsetDateTime.class).toInstant()))
                .list();
    }

    @Override
    public Reconciliation reconcile() {
        return snapshot.execute(status -> {
            List<AccountRecon> accounts = jdbc.sql(JdbcSql.RECON_ACCOUNTS)
                    .query((rs, n) -> {
                        long balance = rs.getLong("balance_minor");
                        long opening = rs.getLong("opening_minor");
                        long credits = rs.getLong("credits");
                        long debits = rs.getLong("debits");
                        long expected = opening + credits - debits;
                        return new AccountRecon(rs.getString("id"), balance, opening, credits, debits, expected, expected == balance);
                    })
                    .list();
            Long ledgerEntries = jdbc.sql(JdbcSql.RECON_LEDGER_COUNT).query(Long.class).single();
            Long unpaired = jdbc.sql(JdbcSql.RECON_UNPAIRED).query(Long.class).single();
            long totalBalance = 0L;
            long totalOpening = 0L;
            boolean accountsOk = true;
            for (AccountRecon account : accounts) {
                totalBalance += account.balanceMinor();
                totalOpening += account.openingMinor();
                accountsOk &= account.ok();
            }
            boolean totalOk = totalBalance == totalOpening;
            long unpairedCount = unpaired == null ? 0L : unpaired;
            boolean ok = totalOk && accountsOk && unpairedCount == 0L;
            return new Reconciliation(
                    ok, totalBalance, totalOpening, totalOk, ledgerEntries == null ? 0L : ledgerEntries, unpairedCount,
                    accounts);
        });
    }
}
