package com.senior.pocketbank.service;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import com.senior.pocketbank.config.PocketBankProperties;
import com.senior.pocketbank.domain.InjectedFailureException;
import com.senior.pocketbank.domain.InsufficientFundsException;
import com.senior.pocketbank.domain.RetryableTransferException;
import com.senior.pocketbank.domain.TransferCommand;
import com.senior.pocketbank.domain.TransferOptions;
import com.senior.pocketbank.domain.TransferResult;
import com.senior.pocketbank.port.TransferEngine;

/**
 * Runs transfers through the active {@link TransferEngine} with the ONE retry policy shared by every adapter.
 *
 * <p>At most {@code pocketbank.retry.max-attempts} attempts. Only {@link RetryableTransferException} is retried; between attempts
 * the thread sleeps a full-jitter backoff ({@link RetryPolicy}). Business errors ({@code InsufficientFundsException},
 * {@code UnknownAccountException}, {@code IdempotencyConflictException}), {@link InjectedFailureException} and unknown exceptions
 * are not retried. When the attempts are used up, the last {@link RetryableTransferException} is rethrown (the exception handler
 * answers 503 {@code try_again}); money did NOT move, and the same Idempotency-Key may be retried safely.
 *
 * <p>The worst-case time of one request is about {@code maxAttempts * (transaction timeout + backoff ceiling)}: 5 attempts of at
 * most 5 s plus backoff waits of at most 10, 20, 40 and 80 ms after attempts 1 to 4 (150 ms in total; the 200 ms cap is only
 * reached from attempt 6 on) with the defaults, plus any connection waits, PREDICTED from the settings, not measured. This class maps nothing
 * to HTTP.
 *
 * <p>{@code @DependsOn("engineConfig")}: the startup validation must run (and refuse a bad configuration with a clear
 * IllegalStateException) BEFORE Spring tries to inject a {@link TransferEngine}; with an unknown persistence value no engine
 * bean exists and the injection failure would otherwise hide the real reason.
 */
@Service
@DependsOn("engineConfig")
public class TransferService {

    private static final Logger LOG = Logger.getLogger(TransferService.class.getName());

    private final TransferEngine engine;
    private final PocketBankProperties props;
    private final TransferMetrics metrics;

    public TransferService(TransferEngine engine, PocketBankProperties props, TransferMetrics metrics) {
        this.engine = engine;
        this.props = props;
        this.metrics = metrics;
        // Fail at startup, with the real reason, instead of answering 400 unsupported_option to every production transfer.
        if (!engine.supportedStrategies().contains(props.transfer().strategy())) {
            throw new IllegalStateException("pocketbank.transfer.strategy=" + props.transfer().strategy()
                    + " is not supported by the " + engine.name() + " adapter (supported: " + engine.supportedStrategies()
                    + "); choose a supported default strategy or another pocketbank.persistence");
        }
    }

    /** Runs the transfer with retry; the returned result carries the number of attempts that were needed. */
    public TransferResult transfer(TransferCommand command, TransferOptions options) {
        int maxAttempts = props.retry().maxAttempts();
        for (int attempt = 1; ; attempt++) {
            metrics.attempt();
            try {
                TransferResult result = engine.transfer(command, options);
                if (result.replayed()) {
                    metrics.replayed();
                } else {
                    metrics.committed();
                }
                return result.withAttempts(attempt);
            } catch (RetryableTransferException e) {
                metrics.retryable(e.kind());
                if (attempt >= maxAttempts) {
                    metrics.exhausted();
                    LOG.log(Level.WARNING, "transfer attempts exhausted after " + attempt + " attempts, last cause: " + e.kind());
                    throw e;
                }
                metrics.retry();
                backoff(attempt);
            } catch (InsufficientFundsException e) {
                metrics.insufficientFunds();
                throw e;
            } catch (InjectedFailureException e) {
                metrics.injectedFailure();
                throw e;
            }
        }
    }

    /** The options of the production endpoint, built from the application properties (never unsafe unless lab mode is on). */
    public TransferOptions defaultOptions() {
        PocketBankProperties.Transfer transfer = props.transfer();
        return TransferOptions.defaults(transfer.strategy(), transfer.isolation(), transfer.lockOrder());
    }

    public TransferEngine engine() {
        return engine;
    }

    public TransferMetrics metrics() {
        return metrics;
    }

    private void backoff(int attempt) {
        long ceiling = RetryPolicy.backoffCeilingMs(attempt, props.retry().baseBackoffMs(), props.retry().maxBackoffMs());
        long waitMs = RetryPolicy.jitterMs(ceiling);
        if (waitMs <= 0L) {
            return;
        }
        try {
            Thread.sleep(waitMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while waiting to retry a transfer", e);
        }
    }
}
