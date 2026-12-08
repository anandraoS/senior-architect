package com.senior.pocketbank.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.pocketbank.application.port.in.AuditUseCase;
import com.senior.pocketbank.application.port.in.TransferMoneyUseCase;
import com.senior.pocketbank.application.port.in.TransferView;
import com.senior.pocketbank.application.port.out.IdempotencyRaceException;
import com.senior.pocketbank.domain.DomainException;

import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

/**
 * Plain JUnit test of the two transaction decorators with a COUNTING executor and a FAILING executor (hand-written, no
 * mocking library, NO Spring). It proves the placement claim of the hexagonal variant from the outside: the transaction is
 * opened by the decorator around the delegate, the delegate knows nothing about it, and the executor's failure reaches the
 * caller. GENERATED / NOT EXECUTED.
 */
class TransactionalDecoratorPlainTest {

    private static final TransferMoneyUseCase.Command COMMAND =
            new TransferMoneyUseCase.Command("key-decorator-1", "ACC-A", "ACC-B", 100L);
    private static final TransferView VIEW =
            new TransferView("TRF-000001", "ACC-A", "ACC-B", 100L, "COMPLETED", 99_900L, 100_100L, "2026-03-01T10:15:30Z");

    /** Counts transactions and tells the delegate whether it runs inside one. */
    private static final class CountingExecutor implements TransactionExecutor {
        int writes;
        int reads;
        boolean active;

        @Override
        public <T> T inTransaction(Supplier<T> work) {
            writes++;
            return run(work);
        }

        @Override
        public <T> T inReadOnlyTransaction(Supplier<T> work) {
            reads++;
            return run(work);
        }

        private <T> T run(Supplier<T> work) {
            active = true;
            try {
                return work.get();
            } finally {
                active = false;
            }
        }
    }

    /** Fails at "begin": the work never runs. */
    private static final class FailingExecutor implements TransactionExecutor {
        @Override
        public <T> T inTransaction(Supplier<T> work) {
            throw new IllegalStateException("cannot begin a transaction");
        }

        @Override
        public <T> T inReadOnlyTransaction(Supplier<T> work) {
            throw new IllegalStateException("cannot begin a read-only transaction");
        }
    }

    /** A delegate that records whether it ran inside a transaction and can be scripted to throw. */
    private static final class ScriptedUseCase implements TransferMoneyUseCase {
        final CountingExecutor executor;
        final RuntimeException[] failures;
        int calls;
        boolean ranInsideTransaction;

        ScriptedUseCase(CountingExecutor executor, RuntimeException... failures) {
            this.executor = executor;
            this.failures = failures;
        }

        @Override
        public Result transfer(Command command) {
            ranInsideTransaction = executor != null && executor.active;
            int index = calls++;
            if (index < failures.length && failures[index] != null) {
                throw failures[index];
            }
            return new Result(VIEW, false);
        }
    }

    @Test
    void theDelegateRunsInsideExactlyOneWriteTransaction() {
        CountingExecutor executor = new CountingExecutor();
        ScriptedUseCase delegate = new ScriptedUseCase(executor);
        TransferMoneyUseCase.Result result = new TransactionalTransferUseCase(delegate, executor).transfer(COMMAND);
        assertEquals(1, executor.writes);
        assertEquals(0, executor.reads);
        assertEquals(1, delegate.calls);
        assertTrue(delegate.ranInsideTransaction, "the delegate must run while the transaction is active");
        assertFalse(executor.active, "the transaction ends when the call returns");
        assertSame(VIEW, result.transfer());
        assertFalse(result.replayed());
    }

    @Test
    void aDelegateFailureIsRethrownAndNotRetried() {
        CountingExecutor executor = new CountingExecutor();
        IllegalArgumentException failure = new IllegalArgumentException("boom");
        ScriptedUseCase delegate = new ScriptedUseCase(executor, failure);
        TransactionalTransferUseCase decorator = new TransactionalTransferUseCase(delegate, executor);
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class, () -> decorator.transfer(COMMAND));
        assertSame(failure, thrown);
        assertEquals(1, executor.writes);
        assertEquals(1, delegate.calls);
    }

    @Test
    void aBusinessFailureIsNotRetried() {
        CountingExecutor executor = new CountingExecutor();
        ScriptedUseCase delegate = new ScriptedUseCase(executor, new DomainException.InsufficientFunds());
        TransactionalTransferUseCase decorator = new TransactionalTransferUseCase(delegate, executor);
        assertThrows(DomainException.InsufficientFunds.class, () -> decorator.transfer(COMMAND));
        assertEquals(1, executor.writes);
        assertEquals(1, delegate.calls);
    }

    @Test
    void anExecutorFailureReachesTheCallerAndTheDelegateNeverRuns() {
        ScriptedUseCase delegate = new ScriptedUseCase(null);
        TransactionalTransferUseCase decorator = new TransactionalTransferUseCase(delegate, new FailingExecutor());
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> decorator.transfer(COMMAND));
        assertEquals("cannot begin a transaction", thrown.getMessage());
        assertEquals(0, delegate.calls);
    }

    @Test
    void anIdempotencyRaceIsRetriedOnceInANewTransaction() {
        CountingExecutor executor = new CountingExecutor();
        ScriptedUseCase delegate = new ScriptedUseCase(executor, new IdempotencyRaceException(new RuntimeException("unique")));
        TransferMoneyUseCase.Result result = new TransactionalTransferUseCase(delegate, executor).transfer(COMMAND);
        assertEquals(2, executor.writes, "the failed transaction ended before the second one began");
        assertEquals(2, delegate.calls);
        assertTrue(delegate.ranInsideTransaction, "the retry also runs inside a transaction");
        assertSame(VIEW, result.transfer());
    }

    @Test
    void aSecondRaceIsNotRetriedAgain() {
        CountingExecutor executor = new CountingExecutor();
        ScriptedUseCase delegate = new ScriptedUseCase(executor,
                new IdempotencyRaceException(new RuntimeException("first")),
                new IdempotencyRaceException(new RuntimeException("second")));
        TransactionalTransferUseCase decorator = new TransactionalTransferUseCase(delegate, executor);
        assertThrows(IdempotencyRaceException.class, () -> decorator.transfer(COMMAND));
        assertEquals(2, executor.writes);
        assertEquals(2, delegate.calls);
    }

    @Test
    void theAuditRunsInsideOneReadOnlyTransaction() {
        CountingExecutor executor = new CountingExecutor();
        AuditUseCase.Summary expected = new AuditUseCase.Summary(2, 200_000, 200_000, true, 0, 0);
        boolean[] inside = new boolean[1];
        AuditUseCase delegate = () -> {
            inside[0] = executor.active;
            return expected;
        };
        AuditUseCase.Summary summary = new TransactionalAuditUseCase(delegate, executor).summary();
        assertSame(expected, summary);
        assertTrue(inside[0], "the audit must read inside the transaction");
        assertEquals(1, executor.reads);
        assertEquals(0, executor.writes);
    }

    @Test
    void anAuditFailureOfTheExecutorReachesTheCaller() {
        AuditUseCase delegate = () -> {
            throw new AssertionError("must not run");
        };
        TransactionalAuditUseCase decorator = new TransactionalAuditUseCase(delegate, new FailingExecutor());
        assertThrows(IllegalStateException.class, decorator::summary);
    }
}
