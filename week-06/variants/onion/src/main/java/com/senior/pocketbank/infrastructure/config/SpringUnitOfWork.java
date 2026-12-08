package com.senior.pocketbank.infrastructure.config;

import java.util.function.Supplier;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.core.repository.UnitOfWork;

/**
 * Infrastructure (configuration adapter): the {@link UnitOfWork} for the JDBC adapter, built on Spring's
 * {@link TransactionTemplate}. This is the ONLY place of the variant that touches a transaction manager. The template
 * rolls back on any {@link RuntimeException} or {@link Error} thrown by the work and rethrows it unchanged, so the
 * application service's exception handling sees exactly what the work threw.
 *
 * <p>The read-only unit of work uses REPEATABLE READ so that several statements (the audit) see one snapshot.
 */
public final class SpringUnitOfWork implements UnitOfWork {

    private final TransactionTemplate writeTemplate;
    private final TransactionTemplate readTemplate;

    /**
     * Creates the unit of work.
     *
     * @param transactionManager the JDBC transaction manager of the single data source
     */
    public SpringUnitOfWork(PlatformTransactionManager transactionManager) {
        this.writeTemplate = new TransactionTemplate(transactionManager);
        this.readTemplate = new TransactionTemplate(transactionManager);
        this.readTemplate.setReadOnly(true);
        this.readTemplate.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return writeTemplate.execute(status -> work.get());
    }

    @Override
    public <T> T inReadOnlyTransaction(Supplier<T> work) {
        return readTemplate.execute(status -> work.get());
    }
}
