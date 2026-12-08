package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.out.fault.LabFaultAdapter;
import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.in.QueryAccountsUseCase;
import com.senior.pocketbank.application.port.in.QueryTransferUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.out.FaultPort;
import com.senior.pocketbank.application.port.out.LedgerPort;
import com.senior.pocketbank.application.port.out.LoadAccountsPort;
import com.senior.pocketbank.application.port.out.SaveAccountsPort;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.application.service.AuditService;
import com.senior.pocketbank.application.service.QueryAccountsService;
import com.senior.pocketbank.application.service.QueryTransferService;
import com.senior.pocketbank.application.service.TransferMoneyService;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;

/**
 * The composition root for the application core: it creates the plain application services (they carry no annotation, so
 * Spring cannot find them by scanning; this class is the only place that knows which class implements which input port)
 * and decides about the transaction. The transfer use case and the audit use case are exposed to the driving adapters
 * only as DECORATED ports: {@code TransactionalTransferUseCase} and {@code TransactionalAuditUseCase} wrap the plain
 * services in a transaction of the {@link TransactionExecutor} chosen by {@link PersistenceConfig}.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PocketBankProperties.class)
public class UseCaseConfig {

    /**
     * UTC system clock handed to the transfer service.
     *
     * @return the clock
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * The failure-injection adapter (always present, disarmed until the lab arms it).
     *
     * @return the adapter, which implements the {@link FaultPort}
     */
    @Bean
    public LabFaultAdapter labFaultAdapter() {
        return new LabFaultAdapter();
    }

    /**
     * The transfer input port: the plain service inside the transaction decorator.
     *
     * @param accountsIn  account reading port
     * @param accountsOut account writing port
     * @param transfers   transfer store port
     * @param ledger      ledger port
     * @param faults      failure-injection port
     * @param clock       time source
     * @param executor    the transaction mechanism
     * @return the decorated input port
     */
    @Bean
    @DependsOn("startupChecks")
    public TransferMoneyUseCase transferMoneyUseCase(LoadAccountsPort accountsIn, SaveAccountsPort accountsOut,
                                                     TransferStorePort transfers, LedgerPort ledger, FaultPort faults,
                                                     Clock clock, TransactionExecutor executor) {
        TransferMoneyUseCase plain = new TransferMoneyService(accountsIn, accountsOut, transfers, ledger, faults, clock);
        return new TransactionalTransferUseCase(plain, executor);
    }

    /**
     * The account query input port (single statements, no decorator needed).
     *
     * @param accounts account reading port
     * @param ledger   ledger port
     * @return the input port
     */
    @Bean
    @DependsOn("startupChecks")
    public QueryAccountsUseCase queryAccountsUseCase(LoadAccountsPort accounts, LedgerPort ledger) {
        return new QueryAccountsService(accounts, ledger);
    }

    /**
     * The transfer query input port.
     *
     * @param transfers transfer store port
     * @return the input port
     */
    @Bean
    @DependsOn("startupChecks")
    public QueryTransferUseCase queryTransferUseCase(TransferStorePort transfers) {
        return new QueryTransferService(transfers);
    }

    /**
     * The audit input port: the plain service inside the read-only transaction decorator.
     *
     * @param accounts  account reading port
     * @param transfers transfer store port
     * @param ledger    ledger port
     * @param executor  the transaction mechanism
     * @return the decorated input port
     */
    @Bean
    @DependsOn("startupChecks")
    public AuditUseCase auditUseCase(LoadAccountsPort accounts, TransferStorePort transfers, LedgerPort ledger,
                                     TransactionExecutor executor) {
        return new TransactionalAuditUseCase(new AuditService(accounts, transfers, ledger), executor);
    }
}
