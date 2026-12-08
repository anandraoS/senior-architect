package com.senior.pocketbank.framework.config;

import java.time.Clock;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;

import com.senior.pocketbank.adapter.persistence.jdbc.JdbcAccountGateway;
import com.senior.pocketbank.adapter.persistence.jdbc.JdbcFixtureGateway;
import com.senior.pocketbank.adapter.persistence.jdbc.JdbcLedgerGateway;
import com.senior.pocketbank.adapter.persistence.jdbc.JdbcTransferGateway;
import com.senior.pocketbank.adapter.persistence.jdbc.SchemaInitializer;
import com.senior.pocketbank.adapter.persistence.memory.MemoryAccountGateway;
import com.senior.pocketbank.adapter.persistence.memory.MemoryFixtureGateway;
import com.senior.pocketbank.adapter.persistence.memory.MemoryLedgerGateway;
import com.senior.pocketbank.adapter.persistence.memory.MemoryStore;
import com.senior.pocketbank.adapter.persistence.memory.MemoryTransactionBoundary;
import com.senior.pocketbank.adapter.persistence.memory.MemoryTransferGateway;
import com.senior.pocketbank.adapter.web.WebJson;
import com.senior.pocketbank.usecase.AccountGateway;
import com.senior.pocketbank.usecase.FaultPoint;
import com.senior.pocketbank.usecase.FixtureGateway;
import com.senior.pocketbank.usecase.GetAccount;
import com.senior.pocketbank.usecase.GetAccounts;
import com.senior.pocketbank.usecase.GetAuditSummary;
import com.senior.pocketbank.usecase.GetLedger;
import com.senior.pocketbank.usecase.GetTransfer;
import com.senior.pocketbank.usecase.LedgerGateway;
import com.senior.pocketbank.usecase.TransactionBoundary;
import com.senior.pocketbank.usecase.TransferGateway;
import com.senior.pocketbank.usecase.TransferMoney;
import com.senior.pocketbank.usecase.TransferMoneyInteractor;

import tools.jackson.databind.json.JsonMapper;

/**
 * Framework ring, the COMPOSITION ROOT: the only place that knows both the use cases and the adapters. It creates the
 * interactors as beans and picks the gateway set by {@code pocketbank.persistence} ({@code memory} or {@code jdbc}); swapping
 * the property changes nothing in {@code entity} or {@code usecase} (C-15).
 *
 * <p>The interactor beans are {@code @DependsOn("startupChecks")}, so an unknown persistence value or a missing database
 * password is refused with a clear message before a missing gateway bean would fail with a lower-level error.
 */
@Configuration(proxyBeanMethods = false)
public class WiringConfig {

    /** UTC system clock handed to the transfer interactor. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** The strict web-layer mapper; because this bean exists, Boot's own mapper auto-configuration backs off. */
    @Bean
    public JsonMapper pocketBankJsonMapper() {
        return WebJson.newMapper();
    }

    /** The failure-injection seam of the use-case ring, answered by the lab bean. */
    @Bean
    public LabFaultPoint labFaultPoint() {
        return new LabFaultPoint();
    }

    /** The transfer use case, behind its input boundary. */
    @Bean
    @DependsOn("startupChecks")
    public TransferMoney transferMoney(AccountGateway accounts, TransferGateway transfers, LedgerGateway ledger,
                                       TransactionBoundary transactions, FaultPoint faults, Clock clock) {
        return new TransferMoneyInteractor(accounts, transfers, ledger, transactions, faults, clock);
    }

    /** The account list use case. */
    @Bean
    @DependsOn("startupChecks")
    public GetAccounts getAccounts(AccountGateway accounts) {
        return new GetAccounts(accounts);
    }

    /** The single account use case. */
    @Bean
    @DependsOn("startupChecks")
    public GetAccount getAccount(AccountGateway accounts) {
        return new GetAccount(accounts);
    }

    /** The ledger use case. */
    @Bean
    @DependsOn("startupChecks")
    public GetLedger getLedger(AccountGateway accounts, LedgerGateway ledger) {
        return new GetLedger(accounts, ledger);
    }

    /** The transfer read use case. */
    @Bean
    @DependsOn("startupChecks")
    public GetTransfer getTransfer(TransferGateway transfers) {
        return new GetTransfer(transfers);
    }

    /** The audit use case. */
    @Bean
    @DependsOn("startupChecks")
    public GetAuditSummary getAuditSummary(AccountGateway accounts, TransferGateway transfers, LedgerGateway ledger,
                                           TransactionBoundary transactions) {
        return new GetAuditSummary(accounts, transfers, ledger, transactions);
    }

    /** The in-memory gateway set (the default): maps, one global lock, snapshot rollback. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "memory", matchIfMissing = true)
    static class MemoryPersistence {

        @Bean
        MemoryStore memoryStore() {
            return new MemoryStore();
        }

        @Bean
        AccountGateway accountGateway(MemoryStore store) {
            return new MemoryAccountGateway(store);
        }

        @Bean
        TransferGateway transferGateway(MemoryStore store) {
            return new MemoryTransferGateway(store);
        }

        @Bean
        LedgerGateway ledgerGateway(MemoryStore store) {
            return new MemoryLedgerGateway(store);
        }

        @Bean
        FixtureGateway fixtureGateway(MemoryStore store) {
            return new MemoryFixtureGateway(store);
        }

        @Bean
        TransactionBoundary transactionBoundary(MemoryStore store) {
            return new MemoryTransactionBoundary(store);
        }
    }

    /** The PostgreSQL gateway set: plain SQL, ordered row locks, a Spring transaction around each unit. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
    static class JdbcPersistence {

        @Bean
        JdbcClient pocketBankJdbcClient(DataSource dataSource) {
            return JdbcClient.create(dataSource);
        }

        @Bean
        @DependsOn("startupChecks")
        SchemaInitializer schemaInitializer(JdbcClient pocketBankJdbcClient) {
            return new SchemaInitializer(pocketBankJdbcClient);
        }

        @Bean
        @DependsOn("schemaInitializer")
        AccountGateway accountGateway(JdbcClient pocketBankJdbcClient) {
            return new JdbcAccountGateway(pocketBankJdbcClient);
        }

        @Bean
        @DependsOn("schemaInitializer")
        TransferGateway transferGateway(JdbcClient pocketBankJdbcClient) {
            return new JdbcTransferGateway(pocketBankJdbcClient);
        }

        @Bean
        @DependsOn("schemaInitializer")
        LedgerGateway ledgerGateway(JdbcClient pocketBankJdbcClient) {
            return new JdbcLedgerGateway(pocketBankJdbcClient);
        }

        @Bean
        @DependsOn("schemaInitializer")
        FixtureGateway fixtureGateway(JdbcClient pocketBankJdbcClient) {
            return new JdbcFixtureGateway(pocketBankJdbcClient);
        }

        @Bean
        TransactionBoundary transactionBoundary(PlatformTransactionManager transactionManager) {
            return new SpringTransactionBoundary(transactionManager);
        }
    }
}
