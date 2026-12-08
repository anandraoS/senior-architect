package com.senior.payplay.legacy;

import com.senior.payplay.core.Errors;
import com.senior.payplay.core.PayCommand;
import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.core.RefundCommand;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.core.view.RefundView;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.PayPlayException;
import com.senior.payplay.provider.vendor.CardCoRefundRequest;
import com.senior.payplay.provider.vendor.CardCoRequest;
import com.senior.payplay.provider.vendor.CardCoResponse;
import com.senior.payplay.provider.vendor.CardCoUnavailableException;
import com.senior.payplay.provider.vendor.UpiCollectRequest;
import com.senior.payplay.provider.vendor.UpiNetUnreachableException;
import com.senior.payplay.provider.vendor.VendorSimulators;
import com.senior.payplay.provider.vendor.WalletDebit;
import com.senior.payplay.provider.vendor.WalletDebitResult;
import com.senior.payplay.provider.vendor.WalletlyDownException;

import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * THE ANTI-EXAMPLE OF THE WEEK: the coupled first version of the payment gateway, kept (lab only) so that the refactor
 * can be compared against it. It implements {@link PaymentFacade}, so the same HTTP tests and scenarios drive it and
 * the pattern-based {@code PaymentService}. Do not copy this style. Do not fix it: its defects are the lesson.
 *
 * <p>It is written the way a hurried first version looks: one class, one long {@code pay} method with a nested
 * {@code if / else if / else} per payment method, direct calls on the vendor clients (CardCo, Walletly, UpiNet),
 * inline fee arithmetic, inline status strings, inline regular expressions, no abstraction between the gateway and
 * any vendor. It is compilable and readable on purpose, only badly designed.
 *
 * <p>Deliberate defects (each one is demonstrated by a test or a scenario):
 * <ol>
 *   <li>No idempotency: the {@code Idempotency-Key} is ignored and every request gets a fresh merchant reference
 *       {@code LEG-<n>}, so N identical requests charge N times (vendors that dedupe by reference cannot help).</li>
 *   <li>No order guard and no order amount check: two payments of the same order can both succeed, the amount is
 *       whatever the caller sends (within 1..10000000).</li>
 *   <li>A provider timeout (a bounded wait of its own, {@code timeoutMs}, through a plain {@link Future}) is treated as
 *       FAILED. The vendor may have charged anyway ({@code late} keyword), so the customer's retry charges again.</li>
 *   <li>No UNKNOWN state and no reconciliation: {@code reconcile} reports nothing, whatever the vendors hold.</li>
 *   <li>No state machine: the status is a String that is simply overwritten; a refund of a payment in any state is
 *       attempted.</li>
 *   <li>Refunds only check {@code 0 < amount <= original amount} per call, so the cumulative refund can exceed the
 *       payment (over-refund).</li>
 *   <li>UPI is asynchronous at the vendor, but without webhook support this class blocks the request thread, polling
 *       the vendor status every 50 ms for at most 2500 ms; after that the payment stays PENDING for ever.</li>
 *   <li>Webhooks are not supported ({@code 404 not_found}), events are never recorded (empty list), the provider list is
 *       a fixed literal, there is no routing choice, no failover and no provider hint.</li>
 *   <li>Validation rules (ids, instrument grammars) are duplicated here as inline regular expressions instead of being
 *       shared with the refactored engine; a rule change must be made in two places.</li>
 *   <li>Check-then-act races in refund; the vendor call runs on a cached thread pool that is never bounded.</li>
 * </ol>
 *
 * <p>What it still does like the refactored engine, so that both can be compared: it returns the same view records
 * with plausible values (status strings are the {@code PaymentStatus} names SUCCEEDED, DECLINED, FAILED, PENDING and,
 * after refunds, PARTIALLY_REFUNDED and REFUNDED), payment ids are {@code PAY-} plus six digits (restarting after
 * {@link #reset()}), and the error codes {@code unsupported_method}, {@code invalid_instrument} and
 * {@code invalid_request} are the same.
 *
 * <p>Thread safety: the payment map and the counters are thread safe; a payment's mutable fields are read and written
 * under its own monitor. Nothing is locked while a vendor is called.
 */
public final class LegacyPaymentProcessor implements PaymentFacade {

    private static final long UPI_POLL_BOUND_MS = 2500;
    private static final long UPI_POLL_INTERVAL_MS = 50;
    /** Same text as the refactored engine's api.ApiErrors.MSG_NOT_FOUND (not imported: legacy must not depend on api). */
    private static final String NOT_FOUND_MESSAGE = "not found";

    /** One legacy payment: a bag of mutable fields, the status is a plain String. */
    private static final class LegacyPayment {
        String id;
        String orderId;
        long amount;
        String currency;
        String method;
        String mask;
        String provider;
        long fee;
        String status;
        long refunded;
        String failure;
        String merchantRef;
        Instant created;
        Instant updated;
    }

    private final Clock clock;
    private final VendorSimulators vendors;
    private final long timeoutMs;
    private final ExecutorService pool = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "legacy-vendor-call");
        t.setDaemon(true);
        return t;
    });
    private final Map<String, LegacyPayment> payments = new ConcurrentHashMap<>();
    private final AtomicInteger paymentSeq = new AtomicInteger();
    private final AtomicInteger refundSeq = new AtomicInteger();
    private final AtomicInteger merchantRefSeq = new AtomicInteger();

    public LegacyPaymentProcessor(Clock clock, VendorSimulators vendors, long timeoutMs) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.vendors = Objects.requireNonNull(vendors, "vendors");
        if (timeoutMs < 1) {
            throw new IllegalArgumentException("timeoutMs must be at least 1");
        }
        this.timeoutMs = timeoutMs;
    }

    /** Stops the vendor call threads (found by Spring as the bean's destroy method; tests may call it too). */
    public void close() {
        pool.shutdownNow();
    }

    @Override
    public PayResult pay(PayCommand c) {
        // ---- validation, copied inline from the refactored engine (and shortened)
        String orderId = c.orderId();
        if (orderId == null || !orderId.matches("^O[0-9]{1,6}$")) {
            throw Errors.invalidRequest("orderId is required and must look like O1");
        }
        if (c.amount() == null || c.amount() < 1 || c.amount() > 10000000L) {
            throw Errors.invalidRequest("amount must be an integer from 1 to 10000000");
        }
        long amount = c.amount();
        String currency = c.currency() == null ? "INR" : c.currency();
        String method = c.method();
        if (method == null || !(method.equals("CARD") || method.equals("UPI") || method.equals("WALLET"))) {
            throw Errors.unsupportedMethod();
        }
        String instrument = c.instrument();

        // ---- one merchant reference per REQUEST: this is what makes duplicates charge again
        String ref = "LEG-" + merchantRefSeq.incrementAndGet();

        String provider;
        long fee;
        String mask;
        String status = "FAILED";
        String failure = null;

        if (method.equals("CARD")) {
            if (instrument == null || !instrument.matches("^tok_card_(ok|decline|slow|timeout|late|error)_[0-9]{3}$")) {
                throw Errors.invalidInstrument();
            }
            provider = "cardco";
            fee = amount * 200 / 10000;
            mask = "***" + instrument.substring(instrument.length() - 3);
            CardCoRequest request = new CardCoRequest(ref, amount, currency, instrument);
            Future<CardCoResponse> call = pool.submit(() -> {
                return vendors.cardCo().authorizeAndCapture(request);
            });
            try {
                CardCoResponse response = call.get(timeoutMs, TimeUnit.MILLISECONDS);
                if (response.code().equals("00")) {
                    status = "SUCCEEDED";
                } else if (response.code().equals("51")) {
                    status = "DECLINED";
                    failure = response.reason();
                } else {
                    status = "FAILED";
                    failure = response.reason();
                }
            } catch (TimeoutException e) {
                call.cancel(true);
                status = "FAILED";            // the vendor may have charged: nobody will ever know
                failure = "provider_timeout";
            } catch (ExecutionException e) {
                status = "FAILED";
                failure = e.getCause() instanceof CardCoUnavailableException ? "provider_down" : "provider_error";
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                status = "FAILED";
                failure = "interrupted";
            }
        } else if (method.equals("WALLET")) {
            if (instrument == null || !instrument.matches("^wal_(ok|low|timeout|late|error)_[0-9]{3}$")) {
                throw Errors.invalidInstrument();
            }
            provider = "walletly";
            fee = amount * 100 / 10000;
            mask = "***" + instrument.substring(instrument.length() - 3);
            WalletDebit debit = new WalletDebit(ref, amount, instrument);
            Future<WalletDebitResult> call = pool.submit(() -> {
                return vendors.walletly().debit(debit);
            });
            try {
                WalletDebitResult result = call.get(timeoutMs, TimeUnit.MILLISECONDS);
                if (result.ok()) {
                    status = "SUCCEEDED";
                } else if (result.errorCode().equals("insufficient_balance")) {
                    status = "DECLINED";
                    failure = result.errorCode();
                } else {
                    status = "FAILED";
                    failure = result.errorCode();
                }
            } catch (TimeoutException e) {
                call.cancel(true);
                status = "FAILED";
                failure = "provider_timeout";
            } catch (ExecutionException e) {
                status = "FAILED";
                failure = e.getCause() instanceof WalletlyDownException ? "provider_down" : "provider_error";
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                status = "FAILED";
                failure = "interrupted";
            }
        } else {
            // UPI: the only method that is asynchronous at the vendor; blocks the request thread polling status
            if (instrument == null || !instrument.matches("^(ok|slow|fail|never)[0-9]{3}@payplay$")) {
                throw Errors.invalidInstrument();
            }
            provider = "upinet";
            fee = 0;
            mask = "***" + instrument.substring(instrument.length() - 11);
            try {
                String accepted = vendors.upiNet().collect(new UpiCollectRequest(ref, amount, instrument));
                if (!accepted.equals("ACCEPTED")) {
                    status = "FAILED";
                    failure = "rejected";
                } else {
                    long deadline = System.currentTimeMillis() + UPI_POLL_BOUND_MS;
                    String state = "PENDING";
                    while (state.equals("PENDING") && System.currentTimeMillis() < deadline) {
                        state = vendors.upiNet().status(ref);
                        if (state.equals("PENDING")) {
                            Thread.sleep(UPI_POLL_INTERVAL_MS);
                        }
                    }
                    if (state.equals("SUCCESS")) {
                        status = "SUCCEEDED";
                    } else if (state.equals("FAILED")) {
                        status = "DECLINED";
                        failure = "declined_by_payer";
                    } else if (state.equals("PENDING")) {
                        status = "PENDING";   // gave up polling; no webhook support, so it stays PENDING for ever
                    } else {
                        status = "FAILED";
                        failure = "unknown_reference";
                    }
                }
            } catch (UpiNetUnreachableException e) {
                status = "FAILED";
                failure = "provider_down";
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                status = "FAILED";
                failure = "interrupted";
            }
        }

        // the id is taken only now: a request rejected by the validation above must not burn a payment number
        String paymentId = String.format("PAY-%06d", paymentSeq.incrementAndGet());
        Instant now = clock.instant();
        LegacyPayment p = new LegacyPayment();
        p.id = paymentId;
        p.orderId = orderId;
        p.amount = amount;
        p.currency = currency;
        p.method = method;
        p.mask = mask;
        p.provider = provider;
        p.fee = fee;
        p.status = status;
        p.refunded = 0;
        p.failure = failure;
        p.merchantRef = ref;
        p.created = now;
        p.updated = now;
        payments.put(paymentId, p);
        return new PayResult(view(p), true, false);
    }

    @Override
    public PaymentView get(String paymentId) {
        return view(find(paymentId));
    }

    @Override
    public List<PaymentView> forOrder(String orderId) {
        if (orderId == null || !orderId.matches("^O[0-9]{1,6}$")) {
            throw Errors.invalidOrderId();
        }
        List<PaymentView> found = new ArrayList<>();
        for (LegacyPayment p : payments.values()) {
            if (p.orderId.equals(orderId)) {
                found.add(view(p));
            }
        }
        found.sort(Comparator.comparing(PaymentView::paymentId));
        return found;
    }

    @Override
    public List<PaymentEventView> events(String paymentId) {
        find(paymentId);          // 404 for an unknown payment, otherwise nothing: no history is kept
        return List.of();
    }

    @Override
    public RefundResult refund(RefundCommand c) {
        LegacyPayment p = find(c.paymentId());
        if (c.amount() == null || c.amount() < 1) {
            throw Errors.invalidRefundAmount();
        }
        if (c.reason() == null || c.reason().isEmpty()) {
            throw Errors.invalidRequest("reason must be 1 to 100 characters");
        }
        long amount = c.amount();
        // the only guard: per call, never cumulative (known defect)
        if (amount > p.amount) {
            throw Errors.refundExceedsCaptured();
        }
        String refundId = String.format("RFD-%06d", refundSeq.incrementAndGet());
        boolean done;
        try {
            if (p.method.equals("CARD")) {
                done = vendors.cardCo().refund(new CardCoRefundRequest(p.merchantRef, refundId, amount))
                        .code().equals("00");
            } else if (p.method.equals("WALLET")) {
                done = vendors.walletly().refund(p.merchantRef, refundId, amount).done();
            } else {
                done = vendors.upiNet().reverse(p.merchantRef, refundId, amount).equals("REVERSED");
            }
        } catch (CardCoUnavailableException | WalletlyDownException | UpiNetUnreachableException e) {
            throw Errors.providerUnavailable();
        }
        if (!done) {
            throw Errors.refundDeclined();
        }
        Instant now = clock.instant();
        synchronized (p) {
            p.refunded = p.refunded + amount;
            p.status = p.refunded >= p.amount ? "REFUNDED" : "PARTIALLY_REFUNDED";
            p.updated = now;
            return new RefundResult(new RefundView(refundId, p.id, amount, c.reason(), p.status, p.refunded,
                    timestamp(now)), false);
        }
    }

    @Override
    public WebhookResult webhook(String provider, String signature, byte[] rawBody) {
        throw new PayPlayException(404, "not_found", NOT_FOUND_MESSAGE);
    }

    @Override
    public ReconcileReport reconcile() {
        return new ReconcileReport(0, 0, 0, List.of(), List.of());
    }

    @Override
    public List<ProviderView> providers() {
        // a fixed literal: adding a provider means editing this class
        return List.of(
                new ProviderView("cardco", List.of("CARD"), false, "2.00 percent of the amount"),
                new ProviderView("upinet", List.of("UPI"), true, "flat 0 minor units"),
                new ProviderView("walletly", List.of("WALLET"), false, "1.00 percent of the amount"));
    }

    @Override
    public void reset() {
        payments.clear();
        paymentSeq.set(0);
        refundSeq.set(0);
        // merchantRefSeq keeps counting: a reference is never reused, even when the vendors were not reset
    }

    private LegacyPayment find(String paymentId) {
        if (paymentId == null || !paymentId.matches("^PAY-[0-9]{6}$")) {
            throw Errors.invalidPaymentId();
        }
        LegacyPayment p = payments.get(paymentId);
        if (p == null) {
            throw Errors.paymentNotFound();
        }
        return p;
    }

    private PaymentView view(LegacyPayment p) {
        synchronized (p) {
            return new PaymentView(p.id, p.orderId, p.amount, p.currency, p.method, p.mask, p.provider, p.fee,
                    p.status, p.refunded, p.failure, timestamp(p.created), timestamp(p.updated));
        }
    }

    private static String timestamp(Instant at) {
        return DateTimeFormatter.ISO_INSTANT.format(at.truncatedTo(ChronoUnit.SECONDS));
    }
}
