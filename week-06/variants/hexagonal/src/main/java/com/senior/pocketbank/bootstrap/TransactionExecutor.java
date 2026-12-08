package com.senior.pocketbank.bootstrap;

import java.util.function.Supplier;

/**
 * The transaction mechanism, as the composition root sees it. It is NOT a port of the application core (there is no
 * transaction port in {@code application.port.out}): the core is not aware that a transaction exists. The decorators
 * {@link TransactionalTransferUseCase} and {@link TransactionalAuditUseCase} use it to wrap calls on the input ports.
 *
 * <p>Two methods with different names because a transfer must not see other transfers half done and an audit must see a
 * consistent snapshot; the implementations are {@link SpringTransactionExecutor} (JDBC) and
 * {@link MemoryTransactionExecutor} (global lock plus snapshot rollback).
 */
public interface TransactionExecutor {

    /**
     * Runs the work in one read-write transaction: commit when it returns, roll back when it throws.
     *
     * @param work the work
     * @param <T>  its result type
     * @return the result of the work
     */
    <T> T inTransaction(Supplier<T> work);

    /**
     * Runs the work in one read-only transaction that sees a consistent snapshot.
     *
     * @param work the work
     * @param <T>  its result type
     * @return the result of the work
     */
    <T> T inReadOnlyTransaction(Supplier<T> work);
}
