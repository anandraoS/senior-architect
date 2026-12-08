package com.senior.payplay.provider.vendor;

import com.senior.payplay.provider.WebhookEmitter;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * Simulated UpiNet collect gateway (an adaptee, the asynchronous one). Its vocabulary: {@code collect} answers the
 * string {@code ACCEPTED} at once and the real result arrives later as a webhook; {@code status} answers
 * PENDING / SUCCESS / FAILED / UNKNOWN_REF; {@code reverse} refunds.
 *
 * <p>Behaviour by address keyword ({@code <keyword>ddd@payplay}): {@code ok} and {@code fail} confirm after 200 ms,
 * {@code slow} after 1500 ms ({@code ok} and {@code slow} confirm {@code payment.succeeded}, {@code fail} confirms
 * {@code payment.declined}); {@code never} records the success but NEVER emits (a lost callback). While a confirmation
 * is scheduled {@code status} answers PENDING. Idempotent by merchant reference. The confirmation is recorded in the
 * ledger first and emitted second, so a receiver that reacts to the webhook already finds a consistent ledger.</p>
 *
 * <p>Bookkeeping (pending set, ledger writes, status reads) happens under one private lock; the emitter is always
 * called outside it. A reset bumps a generation counter so confirmations scheduled before the reset do nothing.</p>
 */
public final class UpiNetGateway {

    public static final String ACCEPTED = "ACCEPTED";
    public static final String REJECTED = "REJECTED";
    public static final String PENDING = "PENDING";
    public static final String SUCCESS = "SUCCESS";
    public static final String FAILED = "FAILED";
    public static final String UNKNOWN_REF = "UNKNOWN_REF";
    public static final String REVERSED = "REVERSED";

    static final String NAME = "upinet";
    private static final Pattern VPA = Pattern.compile("^(ok|slow|fail|never)[0-9]{3}@payplay$");

    private final VendorLedger ledger = new VendorLedger("UPI");
    private final VendorControl control = new VendorControl();
    private final ScheduledExecutorService scheduler;
    private final WebhookEmitter emitter;
    private final Object lock = new Object();
    private final Set<String> pending = new HashSet<>();
    private final AtomicInteger emitFailures = new AtomicInteger();
    private int generation;
    private int eventSeq;

    UpiNetGateway(ScheduledExecutorService scheduler, WebhookEmitter emitter) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.emitter = Objects.requireNonNull(emitter, "emitter");
    }

    public String collect(UpiCollectRequest request) {
        Objects.requireNonNull(request, "request");
        enter();
        String keyword = VendorSupport.keyword(VPA, request.vpa());
        if (keyword == null) {
            return REJECTED;
        }
        String ref = request.merchantRef();
        int gen;
        synchronized (lock) {
            gen = generation;
            if (pending.contains(ref) || ledger.find(ref).isPresent()) {
                return ACCEPTED; // idempotent by merchant reference: no second confirmation
            }
            if (keyword.equals("never")) {
                ledger.recordChargeOnce(ref, request.amountMinor(), true, "success");
                return ACCEPTED; // success recorded, callback deliberately lost
            }
            pending.add(ref);
        }
        long delay = keyword.equals("slow") ? VendorSupport.UPI_SLOW_CONFIRM_MS : VendorSupport.UPI_FAST_CONFIRM_MS;
        boolean approve = !keyword.equals("fail");
        long amount = request.amountMinor();
        try {
            scheduler.schedule(() -> confirm(gen, ref, amount, approve), delay, TimeUnit.MILLISECONDS);
        } catch (RejectedExecutionException e) {
            synchronized (lock) {
                pending.remove(ref);
            }
            throw new UpiNetUnreachableException("gateway is shut down");
        }
        return ACCEPTED;
    }

    public String status(String merchantRef) {
        enter();
        synchronized (lock) {
            if (pending.contains(merchantRef)) {
                return PENDING;
            }
            return ledger.find(merchantRef)
                    .map(entry -> entry.approved() ? SUCCESS : FAILED)
                    .orElse(UNKNOWN_REF);
        }
    }

    /** Refund (UpiNet calls it a reversal); idempotent by {@code refundRef}. */
    public String reverse(String merchantRef, String refundRef, long amountMinor) {
        enter();
        return ledger.recordRefund(merchantRef, refundRef, amountMinor) ? REVERSED : UNKNOWN_REF;
    }

    /** How many webhook emissions threw (the emitter is outside this vendor's control). */
    public int emitFailures() {
        return emitFailures.get();
    }

    private void confirm(int gen, String ref, long amount, boolean approve) {
        int n;
        synchronized (lock) {
            if (gen != generation) {
                return; // a reset happened after this confirmation was scheduled
            }
            ledger.recordChargeOnce(ref, amount, approve, approve ? "success" : "declined_by_payer");
            pending.remove(ref);
            n = ++eventSeq;
        }
        String event = approve ? "payment.succeeded" : "payment.declined";
        String body = "{\"eventId\":\"evt-" + n + "-" + VendorSupport.jsonEscape(ref) + "\",\"merchantRef\":\""
                + VendorSupport.jsonEscape(ref) + "\",\"event\":\"" + event + "\"}";
        try {
            emitter.emit(NAME, body);
        } catch (RuntimeException e) {
            emitFailures.incrementAndGet(); // never let the receiver's failure escape into the scheduler thread
        }
    }

    private void enter() {
        if (control.isDown()) {
            throw new UpiNetUnreachableException("connection refused");
        }
        if (!control.pass()) {
            throw new UpiNetUnreachableException("call aborted");
        }
    }

    VendorControl control() {
        return control;
    }

    VendorSnapshot snapshot() {
        return VendorSnapshot.of(NAME, control, ledger.totals());
    }

    void reset() {
        synchronized (lock) {
            generation++;
            pending.clear();
            eventSeq = 0;
            ledger.reset();
        }
    }
}
