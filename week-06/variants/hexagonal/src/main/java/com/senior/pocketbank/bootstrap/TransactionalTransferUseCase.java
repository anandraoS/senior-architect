package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.out.IdempotencyRaceException;

/**
 * Decorator on the input port {@link TransferMoneyUseCase}: runs {@code delegate.transfer(command)} inside one
 * transaction of the {@link TransactionExecutor}. THIS is where the hexagonal variant places the transaction: outside the
 * application core, applied in the composition root ({@link UseCaseConfig}); the web adapter calls the decorated port and
 * cannot tell, and the plain service stays free of transaction code.
 *
 * <p>Idempotency race: when a database adapter reports that a concurrent request stored the same key first
 * ({@link IdempotencyRaceException}), the failed transaction has already been rolled back by the executor; the decorator
 * then runs the use case ONCE more in a new transaction, which finds the stored transfer and answers a replay (or a key
 * reuse). A second race is not retried and propagates.
 */
public final class TransactionalTransferUseCase implements TransferMoneyUseCase {

    private final TransferMoneyUseCase delegate;
    private final TransactionExecutor executor;

    /**
     * Creates the decorator.
     *
     * @param delegate the plain use case
     * @param executor the transaction mechanism
     */
    public TransactionalTransferUseCase(TransferMoneyUseCase delegate, TransactionExecutor executor) {
        this.delegate = delegate;
        this.executor = executor;
    }

    @Override
    public Result transfer(Command command) {
        try {
            return executor.inTransaction(() -> delegate.transfer(command));
        } catch (IdempotencyRaceException race) {
            return executor.inTransaction(() -> delegate.transfer(command));
        }
    }
}
