package com.senior.pocketbank.bootstrap;

import java.util.function.Supplier;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * {@link TransactionExecutor} for the JDBC adapters, built on Spring's {@link TransactionTemplate}. This class (and
 * nothing in the application core) is where the framework's transaction API is used. The template rolls back on any
 * RuntimeException or Error and rethrows it unchanged, so an injected failure or a unique violation reaches the caller
 * after the rollback and is never swallowed inside the transaction.
 *
 * <p>The read-only template uses REPEATABLE READ, which in PostgreSQL is a snapshot for the whole transaction (a
 * read-only snapshot transaction never fails with a serialization error).
 */
public final class SpringTransactionExecutor implements TransactionExecutor {

    private static final int TIMEOUT_SECONDS = 10;

    private final TransactionTemplate write;
    private final TransactionTemplate read;

    /**
     * Creates the executor.
     *
     * @param transactionManager the JDBC transaction manager bound to the application data source
     */
    public SpringTransactionExecutor(PlatformTransactionManager transactionManager) {
        this.write = new TransactionTemplate(transactionManager);
        this.write.setTimeout(TIMEOUT_SECONDS);
        this.read = new TransactionTemplate(transactionManager);
        this.read.setReadOnly(true);
        this.read.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        this.read.setTimeout(TIMEOUT_SECONDS);
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return write.execute(status -> work.get());
    }

    @Override
    public <T> T inReadOnlyTransaction(Supplier<T> work) {
        return read.execute(status -> work.get());
    }
}
