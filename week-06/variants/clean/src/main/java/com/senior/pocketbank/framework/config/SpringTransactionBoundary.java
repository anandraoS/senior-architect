package com.senior.pocketbank.framework.config;

import java.util.function.Supplier;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.pocketbank.usecase.TransactionBoundary;

/**
 * Framework ring: implements the use-case ring's {@link TransactionBoundary} with Spring's {@link TransactionTemplate}. This
 * class, and the same type of class in the memory adapter, are the ONLY places where a transaction mechanism appears; the
 * interactor that decides the scope never imports one.
 *
 * <p>Default propagation and the database's default isolation (READ COMMITTED). A {@link RuntimeException} thrown by the work
 * rolls the transaction back and propagates unchanged, so the interactor sees the original exception.
 */
public final class SpringTransactionBoundary implements TransactionBoundary {

    private final TransactionTemplate template;

    /**
     * Creates the boundary.
     *
     * @param transactionManager the JDBC transaction manager of the variant's data source
     */
    public SpringTransactionBoundary(PlatformTransactionManager transactionManager) {
        this.template = new TransactionTemplate(transactionManager);
    }

    @Override
    public <T> T execute(Supplier<T> work) {
        return template.execute(status -> work.get());
    }
}
