package com.senior.pocketbank.port;

import java.util.Set;

import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;

/**
 * The write path of one persistence adapter. {@link #transfer} performs exactly ONE attempt in ONE transaction (or, for the
 * MongoDB non-transactional lab option, two plain writes) and never retries: the retry policy lives in the service so that it
 * is identical for every adapter.
 *
 * <p>Contract:
 * <ul>
 *   <li>An existing idempotency key with the same from/to/amount returns the stored result with {@code replayed=true}; with a
 *       different from/to/amount it throws {@code IdempotencyConflictException}. A concurrent insert of the same key must end
 *       the same way (re-read after the unique violation), never as an error.</li>
 *   <li>Unknown account: {@code UnknownAccountException}. Not enough money: {@code InsufficientFundsException}, nothing written.</li>
 *   <li>Failures that leave nothing committed and may succeed later are thrown as {@code RetryableTransferException}.</li>
 *   <li>{@code InjectedFailureException} is thrown at {@code options.failAt()} inside the transaction (rollback of every leg).</li>
 *   <li>An option the adapter cannot honour: {@code UnsupportedOptionException}, before anything is written.</li>
 * </ul>
 */
public interface TransferEngine {

    TransferResult transfer(TransferCommand command, TransferOptions options);

    /** Adapter name: jdbc, jpa or mongo. */
    String name();

    Set<Strategy> supportedStrategies();

    boolean supportsNonTransactional();
}
