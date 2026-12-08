package com.senior.payplay.core;

import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCapabilities;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.fee.FeePolicy;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Hand-written configurable provider for the core tests (no mocking library): scripted outcomes (one queue
 * per operation, an approving default), call counters, an optional blocking latch and an optional delay.
 * Thread safe: the orchestration calls it from many threads.
 */
final class FakeProvider implements PaymentProvider {

    /** Fixed fee, the simplest FeePolicy. */
    record FlatTestFee(long minor) implements FeePolicy {
        @Override
        public long feeFor(long amount) {
            return minor;
        }

        @Override
        public String description() {
            return "test flat " + minor;
        }
    }

    private final String name;
    private final ProviderCapabilities capabilities;

    private final ConcurrentLinkedQueue<ProviderResult> chargeScript = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<ProviderResult> refundScript = new ConcurrentLinkedQueue<>();
    private final Map<String, ProviderResult> statusAnswers = new ConcurrentHashMap<>();
    private final Map<String, ProviderResult> ledger = new ConcurrentHashMap<>();
    private final List<ProviderCharge> charges = new CopyOnWriteArrayList<>();
    private final List<ProviderRefund> refunds = new CopyOnWriteArrayList<>();
    private final AtomicInteger chargeCalls = new AtomicInteger();
    private final AtomicInteger refundCalls = new AtomicInteger();
    private final AtomicInteger queryCalls = new AtomicInteger();

    private volatile CountDownLatch entered;
    private volatile CountDownLatch gate;
    private volatile long delayMs;
    private volatile RuntimeException chargeFailure;

    FakeProvider(String name, Set<PaymentMethod> methods, boolean asynchronous, long fee) {
        this.name = name;
        this.capabilities = new ProviderCapabilities(methods, asynchronous, new FlatTestFee(fee));
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public ProviderCapabilities capabilities() {
        return capabilities;
    }

    // ------------------------------------------------------------ scripting

    /** The next charge answers with this result (FIFO); when the script is empty the charge is approved. */
    FakeProvider thenCharge(ProviderResult result) {
        chargeScript.add(result);
        return this;
    }

    FakeProvider thenRefund(ProviderResult result) {
        refundScript.add(result);
        return this;
    }

    /** What queryStatus answers for this merchant reference (overrides the automatic ledger). */
    FakeProvider answerStatus(String merchantRef, ProviderResult result) {
        statusAnswers.put(merchantRef, result);
        return this;
    }

    /** Every charge call counts this latch down on entry, then waits for {@link #gate(CountDownLatch)}. */
    FakeProvider notifyEntered(CountDownLatch latch) {
        this.entered = latch;
        return this;
    }

    /** Charges block (bounded, 10 s) until this latch is released. */
    FakeProvider gate(CountDownLatch latch) {
        this.gate = latch;
        return this;
    }

    /** A delay that IS the thing under test; keep it small. */
    FakeProvider delayMs(long ms) {
        this.delayMs = ms;
        return this;
    }

    FakeProvider failCharges(RuntimeException e) {
        this.chargeFailure = e;
        return this;
    }

    // ------------------------------------------------------------- counters

    int chargeCalls() {
        return chargeCalls.get();
    }

    int refundCalls() {
        return refundCalls.get();
    }

    int queryCalls() {
        return queryCalls.get();
    }

    List<ProviderCharge> charges() {
        return List.copyOf(charges);
    }

    List<ProviderRefund> refunds() {
        return List.copyOf(refunds);
    }

    // ------------------------------------------------------- PaymentProvider

    @Override
    public ProviderResult charge(ProviderCharge charge) {
        int n = chargeCalls.incrementAndGet();
        charges.add(charge);
        CountDownLatch e = entered;
        if (e != null) {
            e.countDown();
        }
        CountDownLatch g = gate;
        if (g != null) {
            try {
                if (!g.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("test gate was never released");
                }
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return ProviderResult.unknown("interrupted", "interrupted");
            }
        }
        long d = delayMs;
        if (d > 0) {
            try {
                Thread.sleep(d);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return ProviderResult.unknown("interrupted", "interrupted");
            }
        }
        RuntimeException failure = chargeFailure;
        if (failure != null) {
            throw failure;
        }
        ProviderResult scripted = chargeScript.poll();
        ProviderResult result = scripted != null ? scripted : ProviderResult.approved("ref-" + name + "-" + n);
        if (result.outcome() == ProviderResult.Outcome.APPROVED || result.outcome() == ProviderResult.Outcome.DECLINED) {
            ledger.put(charge.merchantRef(), result);
        }
        return result;
    }

    @Override
    public ProviderResult refund(ProviderRefund refund) {
        refundCalls.incrementAndGet();
        refunds.add(refund);
        ProviderResult scripted = refundScript.poll();
        return scripted != null ? scripted : ProviderResult.approved("rfd-" + refund.refundRef());
    }

    @Override
    public ProviderResult queryStatus(String merchantRef) {
        queryCalls.incrementAndGet();
        ProviderResult answer = statusAnswers.get(merchantRef);
        if (answer != null) {
            return answer;
        }
        ProviderResult recorded = ledger.get(merchantRef);
        return recorded != null ? recorded : ProviderResult.notProcessed("no_record", "no record");
    }
}
