package com.senior.payplay.provider.decorator;

import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderCodes;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Decorator that bounds every provider call. The call runs on an executor thread; the caller waits at most
 * {@code timeoutMs}. On timeout the future is cancelled WITH interrupt (so the vendor's own sleep ends) and the result is
 * {@code UNKNOWN provider_timeout}: the charge may exist at the vendor, which is exactly the situation the explicit
 * UNKNOWN state and reconciliation exist for.
 *
 * <p>The executor is owned by the caller (the {@code ProviderFactory}), not by this decorator. A vendor's "down"
 * exception is translated by the adapter below this decorator, never here; a bug (an unexpected runtime exception that
 * escapes the adapter) is rethrown unchanged.</p>
 */
public final class TimeoutGuardProvider implements PaymentProvider {

    private final PaymentProvider delegate;
    private final ExecutorService executor;
    private final long timeoutMs;

    public TimeoutGuardProvider(PaymentProvider delegate, ExecutorService executor, long timeoutMs) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.executor = Objects.requireNonNull(executor, "executor");
        if (timeoutMs < 1) {
            throw new IllegalArgumentException("timeoutMs must be at least 1");
        }
        this.timeoutMs = timeoutMs;
    }

    @Override
    public String name() {
        return delegate.name();
    }

    @Override
    public ProviderCapabilities capabilities() {
        return delegate.capabilities();
    }

    @Override
    public ProviderResult charge(ProviderCharge charge) {
        return guarded(() -> delegate.charge(charge));
    }

    @Override
    public ProviderResult refund(ProviderRefund refund) {
        return guarded(() -> delegate.refund(refund));
    }

    @Override
    public ProviderResult queryStatus(String merchantRef) {
        return guarded(() -> delegate.queryStatus(merchantRef));
    }

    private ProviderResult guarded(Callable<ProviderResult> call) {
        Future<ProviderResult> future;
        try {
            future = executor.submit(call);
        } catch (RejectedExecutionException e) {
            return ProviderResult.notProcessed(ProviderCodes.PROVIDER_CLOSED, ProviderCodes.MSG_CLOSED);
        }
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true); // interrupts the vendor's sleep
            return ProviderResult.unknown(ProviderCodes.PROVIDER_TIMEOUT, ProviderCodes.MSG_TIMEOUT);
        } catch (InterruptedException e) {
            future.cancel(true);
            Thread.currentThread().interrupt(); // never swallow the caller's interrupt
            return ProviderResult.unknown(ProviderCodes.PROVIDER_INTERRUPTED, ProviderCodes.MSG_INTERRUPTED);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("provider call failed", cause);
        }
    }

    @Override
    public String toString() {
        return "TimeoutGuard[" + delegate + "]";
    }
}
