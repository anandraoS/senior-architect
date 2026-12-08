package com.senior.payplay.provider;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.VendorSnapshot;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Helpers shared by the provider tests: bounded polling (never a fixed sleep to wait for another thread), a charge
 * factory, a vendor snapshot lookup, and a tiny "run a blocking vendor call on its own thread" harness.
 */
public final class ProviderTestSupport {

    private ProviderTestSupport() {
    }

    /** Polls every 10 ms until the condition holds or the timeout passes. */
    public static boolean until(BooleanSupplier condition, long timeoutMs) {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000L;
        while (true) {
            if (condition.getAsBoolean()) {
                return true;
            }
            if (System.nanoTime() >= deadline) {
                return false;
            }
            try {
                Thread.sleep(10); // polling interval, the wait is bounded by the deadline above
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return condition.getAsBoolean();
            }
        }
    }

    public static void awaitTrue(String what, BooleanSupplier condition, long timeoutMs) {
        assertTrue(until(condition, timeoutMs), "timed out waiting for: " + what);
    }

    public static VendorSnapshot snapshot(VendorSimulators simulators, String vendor) {
        return simulators.snapshots().stream().filter(s -> s.name().equals(vendor)).findFirst()
                .orElseGet(() -> fail("no snapshot for " + vendor));
    }

    public static ProviderCharge charge(String merchantRef, PaymentMethod method, String instrument) {
        return ProviderCharge.builder().merchantRef(merchantRef).amount(99900).currency("INR")
                .method(method).instrument(instrument).build();
    }

    /** A vendor call running on its own daemon thread, so a test can watch it sleep and interrupt it. */
    public static final class Call<T> {
        private final Thread thread;
        private volatile T result;
        private volatile Throwable error;
        private volatile boolean interruptedAtEnd;

        private Call(Supplier<T> body) {
            this.thread = new Thread(() -> {
                try {
                    result = body.get();
                } catch (Throwable t) {
                    error = t;
                } finally {
                    interruptedAtEnd = Thread.currentThread().isInterrupted();
                }
            }, "test-vendor-call");
            this.thread.setDaemon(true);
        }

        public static <T> Call<T> start(Supplier<T> body) {
            Call<T> call = new Call<>(body);
            call.thread.start();
            return call;
        }

        /** True once the thread sits in Thread.sleep (TIMED_WAITING) within the timeout. */
        public boolean awaitSleeping(long timeoutMs) {
            return until(() -> thread.getState() == Thread.State.TIMED_WAITING, timeoutMs);
        }

        public void interrupt() {
            thread.interrupt();
        }

        /** True when the thread ended within the timeout. */
        public boolean awaitDone(long timeoutMs) {
            return until(() -> !thread.isAlive(), timeoutMs);
        }

        public T result() {
            return result;
        }

        public Throwable error() {
            return error;
        }

        /** The interrupt flag of the call's thread when its body ended (true: the vendor restored it). */
        public boolean interruptedAtEnd() {
            return interruptedAtEnd;
        }
    }
}
