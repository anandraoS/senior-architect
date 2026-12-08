package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.application.port.in.AuditUseCase;

/**
 * Decorator on the input port {@link AuditUseCase}: the audit reads several things (accounts, ledger, counts) and must
 * see them from ONE consistent state, so the composition root runs it inside a read-only transaction. Same placement
 * idea as {@link TransactionalTransferUseCase}: the application service itself knows nothing about it.
 */
public final class TransactionalAuditUseCase implements AuditUseCase {

    private final AuditUseCase delegate;
    private final TransactionExecutor executor;

    /**
     * Creates the decorator.
     *
     * @param delegate the plain use case
     * @param executor the transaction mechanism
     */
    public TransactionalAuditUseCase(AuditUseCase delegate, TransactionExecutor executor) {
        this.delegate = delegate;
        this.executor = executor;
    }

    @Override
    public Summary summary() {
        return executor.inReadOnlyTransaction(delegate::summary);
    }
}
