package com.senior.pocketbank.infrastructure.config;

import java.time.Clock;

import javax.sql.DataSource;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import com.senior.pocketbank.application.AccountApplicationService;
import com.senior.pocketbank.application.AuditApplicationService;
import com.senior.pocketbank.application.LabApplicationService;
import com.senior.pocketbank.application.TransferApplicationService;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.FixtureRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;
import com.senior.pocketbank.core.service.TransferDomainService;

/**
 * Infrastructure (configuration adapter): the composition root of the onion. It creates the inner-ring objects (the domain
 * service and the application services, which carry no annotation) and hands them whichever persistence adapter is active.
 *
 * <p>Choosing the adapter: each persistence adapter registers itself under
 * {@code @ConditionalOnProperty(pocketbank.persistence=...)}, so this class depends only on the repository INTERFACES of
 * the domain ring and never names a JDBC or memory class (adapters must not depend on each other, which the onion rule
 * checks, and the configuration ring is an adapter too). The one adapter piece that lives here is the transaction boundary
 * for JDBC: {@link SpringUnitOfWork}, conditional on {@code jdbc}.
 */
@Configuration(proxyBeanMethods = false)
public class AppConfig {

    /** UTC system clock handed to the transfer use case. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** The transfer rules (pure Java). */
    @Bean
    public TransferDomainService transferDomainService() {
        return new TransferDomainService();
    }

    /** The lab bean behind the failure-injection seam; also the switch the lab application service arms. */
    @Bean
    public LabFaultPoint labFaultPoint() {
        return new LabFaultPoint();
    }

    /**
     * The transfer use case. The services that need a unit of work depend on {@code startupChecks}, so a refused setting
     * (an unknown {@code pocketbank.persistence} value leaves no persistence adapter to inject) is always reported by the
     * startup checks with their message, never as a missing-bean error.
     */
    @Bean
    @DependsOn("startupChecks")
    public TransferApplicationService transferApplicationService(TransferDomainService domain, UnitOfWork unitOfWork,
                                                                 AccountRepository accounts, TransferRepository transfers,
                                                                 LedgerRepository ledger, LabFaultPoint faults, Clock clock) {
        return new TransferApplicationService(domain, unitOfWork, accounts, transfers, ledger, faults, clock);
    }

    /** The account read use cases. */
    @Bean
    @DependsOn("startupChecks")
    public AccountApplicationService accountApplicationService(UnitOfWork unitOfWork, AccountRepository accounts,
                                                               LedgerRepository ledger) {
        return new AccountApplicationService(unitOfWork, accounts, ledger);
    }

    /** The audit use case. */
    @Bean
    @DependsOn("startupChecks")
    public AuditApplicationService auditApplicationService(UnitOfWork unitOfWork, AccountRepository accounts,
                                                           TransferRepository transfers, LedgerRepository ledger) {
        return new AuditApplicationService(unitOfWork, accounts, transfers, ledger);
    }

    /** The lab use cases; reads the validated settings, so it runs after the startup checks. */
    @Bean
    @DependsOn("startupChecks")
    public LabApplicationService labApplicationService(UnitOfWork unitOfWork, FixtureRepository fixture,
                                                       LabFaultPoint faults, PocketBankProperties props) {
        return new LabApplicationService(unitOfWork, fixture, faults, props.persistence(), props.labEnabled());
    }

    /** The JDBC transaction boundary; present only with {@code pocketbank.persistence=jdbc}. */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")
    static class JdbcTransactionConfig {

        @Bean
        UnitOfWork springUnitOfWork(DataSource dataSource) {
            return new SpringUnitOfWork(new DataSourceTransactionManager(dataSource));
        }
    }
}
