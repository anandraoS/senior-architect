package com.senior.payplay.core;

import com.senior.payplay.core.method.MethodHandler;
import com.senior.payplay.core.method.MethodHandlers;
import com.senior.payplay.core.view.PayResult;
import com.senior.payplay.core.view.PaymentEventView;
import com.senior.payplay.core.view.PaymentView;
import com.senior.payplay.core.view.ProviderView;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.core.view.RefundResult;
import com.senior.payplay.core.view.RefundView;
import com.senior.payplay.core.view.WebhookResult;
import com.senior.payplay.domain.Order;
import com.senior.payplay.domain.OrderCatalog;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentMethod;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import com.senior.payplay.domain.Refund;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.port.PaymentProvider;
import com.senior.payplay.port.ProviderCharge;
import com.senior.payplay.port.ProviderRefund;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.ProviderRegistry;
import com.senior.payplay.provider.routing.RoutingRequest;
import com.senior.payplay.provider.routing.RoutingStrategy;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * The orchestration of the refactored gateway: it knows the order of the steps, never a vendor.
 *
 * <p>Patterns and principles: Facade implementation and GRASP Controller (one use-case entry per
 * method), Dependency Inversion (only ports, the registry, a routing Strategy and the domain are
 * imported; an architecture test forbids {@code provider.vendor} and {@code legacy}), Open/Closed (a new
 * provider or method changes no line here), Single Responsibility (webhooks, reconciliation, state
 * announcements and storage live in their own collaborators).
 *
 * <p>Payment creation, in this order (brief 3.1): validation without side effects, idempotency claim, order
 * guard and creation under a per-order lock, charging OUTSIDE every lock, claim completion. A claim is
 * always completed or abandoned: errors are never stored, so the same key can be retried.
 */
public final class PaymentService implements PaymentFacade {

    private static final String SCOPE_PAY = "pay";
    private static final String SCOPE_REFUND = "refund";

    private final Clock clock;
    private final OrderCatalog orders;
    private final ProviderRegistry providers;
    private final RoutingStrategy routing;
    private final IdempotencyRegistry idempotency;
    private final PaymentEventBus bus;
    private final long idempotencyWaitMs;
    private final MethodHandlers methods = new MethodHandlers();
    private final PaymentStore store = new PaymentStore();
    private final Transitions transitions;
    private final WebhookProcessor webhooks;
    private final Reconciler reconciler;

    public PaymentService(Clock clock, OrderCatalog orders, ProviderRegistry providers, RoutingStrategy routing,
                          IdempotencyRegistry idempotency, PaymentEventBus bus, WebhookSigner signer,
                          long idempotencyWaitMs, long minReconcileAgeMs) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.orders = Objects.requireNonNull(orders, "orders");
        this.providers = Objects.requireNonNull(providers, "providers");
        this.routing = Objects.requireNonNull(routing, "routing");
        this.idempotency = Objects.requireNonNull(idempotency, "idempotency");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.idempotencyWaitMs = idempotencyWaitMs;
        this.transitions = new Transitions(clock, bus);
        this.webhooks = new WebhookProcessor(providers, store, transitions, Objects.requireNonNull(signer, "signer"));
        this.reconciler = new Reconciler(clock, providers, store, transitions, minReconcileAgeMs);
    }

    /** Everything the validation step decided, so that routing is asked exactly once per request. */
    private record Validated(Order order, MethodHandler handler, PaymentMethod method, String instrument,
                             String providerHint, List<PaymentProvider> candidates, long fee, String fingerprint) {
    }

    // ------------------------------------------------------------------ pay

    @Override
    public PayResult pay(PayCommand c) {
        Objects.requireNonNull(c, "command");
        RequestValidation.requireKey(c.idempotencyKey());
        RequestValidation.requireWait(c.waitMs());
        Validated v = validate(c);

        String key = c.idempotencyKey();
        IdempotencyRegistry.Claim claim = idempotency.claim(SCOPE_PAY, key, v.fingerprint());
        if (!claim.fresh()) {
            return replayOfPayment(claim);
        }

        boolean settled = false; // true once the claim was completed
        try {
            Payment payment = createUnderOrderGuard(v, key);
            try {
                transitions.publish("payment.created", payment, "order " + payment.orderId() + " amount " + payment.amount());
                charge(payment, v);
            } catch (RuntimeException e) {
                failInternally(payment);
                throw Errors.internalError();
            }
            idempotency.complete(SCOPE_PAY, key, payment.id());
            settled = true;
            awaitConfirmation(payment, c.waitMs());
            return new PayResult(ViewMapper.payment(payment), true, false);
        } finally {
            if (!settled) {
                idempotency.abandon(SCOPE_PAY, key);
            }
        }
    }

    private PayResult replayOfPayment(IdempotencyRegistry.Claim claim) {
        if (!claim.fingerprintMatches()) {
            throw Errors.idempotencyKeyReused();
        }
        String paymentId = claim.awaitResourceId(idempotencyWaitMs);
        Payment payment = store.find(paymentId).orElseThrow(Errors::paymentNotFound);
        return new PayResult(ViewMapper.payment(payment), false, true);
    }

    /** Step 2: every check that has no side effect, in the documented order. */
    private Validated validate(PayCommand c) {
        if (c.orderId() == null || c.amount() == null || c.currency() == null || c.method() == null
                || c.instrument() == null) {
            throw Errors.invalidRequest("orderId, amount, currency, method and instrument are required");
        }
        Order order = orders.find(c.orderId()).orElseThrow(Errors::unknownOrder);
        if (!order.currency().equals(c.currency())) {
            throw Errors.invalidCurrency();
        }
        long amount = c.amount();
        RequestValidation.requireAmountInRange(amount);
        if (amount != order.amount()) {
            throw Errors.amountMismatch();
        }
        PaymentMethod method = PaymentMethod.parse(c.method()).orElseThrow(Errors::unsupportedMethod);
        MethodHandler handler = methods.of(method);
        handler.validate(c.instrument());
        String hint = c.providerHint();
        if (hint != null) {
            PaymentProvider hinted = providers.find(hint).orElseThrow(Errors::unsupportedProvider);
            if (!hinted.capabilities().methods().contains(method)) {
                throw Errors.providerNotCapable();
            }
        }
        List<PaymentProvider> candidates = List.copyOf(
                routing.route(new RoutingRequest(method, amount, Optional.ofNullable(hint))));
        if (candidates.isEmpty()) {
            throw Errors.noProviderForMethod();
        }
        // The fee is the first candidate's: a documented simplification, it is not updated after a failover.
        long fee = candidates.get(0).capabilities().fee().feeFor(amount);
        String fingerprint = RequestValidation.fingerprint(order.orderId(), Long.toString(amount), c.currency(),
                method.name(), c.instrument(), hint);
        return new Validated(order, handler, method, c.instrument(), hint, candidates, fee, fingerprint);
    }

    /**
     * Steps 4 and 5: the duplicate-payment guard and the creation of the payment form one critical section per
     * order, otherwise two requests with different keys could both pass the guard. Nothing slow happens in it.
     */
    private Payment createUnderOrderGuard(Validated v, String key) {
        String orderId = v.order().orderId();
        synchronized (store.orderLock(orderId)) {
            guardOrder(orderId);
            Payment payment = new Payment(store.nextPaymentId(), key, v.fingerprint(), v.order(), v.method(),
                    v.handler().mask(v.instrument()), v.fee(), clock.instant());
            store.add(payment);
            return payment;
        }
    }

    private void guardOrder(String orderId) {
        boolean inProgress = false;
        for (Payment other : store.forOrder(orderId)) {
            PaymentStatus s = other.status();
            if (s == PaymentStatus.SUCCEEDED || s == PaymentStatus.PARTIALLY_REFUNDED || s == PaymentStatus.REFUNDED) {
                throw Errors.orderAlreadyPaid();
            }
            if (s == PaymentStatus.PENDING || s == PaymentStatus.UNKNOWN || s == PaymentStatus.CREATED) {
                inProgress = true;
            }
        }
        if (inProgress) {
            throw Errors.paymentInProgress();
        }
    }

    /**
     * Step 6: the candidate loop, run without any lock. Failover happens only for NOT_PROCESSED (the provider
     * certainly did nothing); UNKNOWN never fails over because a second provider could charge twice.
     */
    private void charge(Payment p, Validated v) {
        List<PaymentProvider> candidates = v.candidates();
        ProviderCharge request = ProviderCharge.builder().merchantRef(p.id()).amount(p.amount())
                .currency(p.currency()).method(p.method()).instrument(v.instrument()).build();
        for (int i = 0; i < candidates.size(); i++) {
            PaymentProvider candidate = candidates.get(i);
            p.assignProvider(candidate.name());
            if (i == 0) {
                transitions.apply(p, PaymentTrigger.SENT, "sent to " + candidate.name(), null);
            }
            ProviderResult result = candidate.charge(request);
            if (result == null) {
                throw new IllegalStateException("provider returned no result");
            }
            boolean hasNext = i + 1 < candidates.size();
            if (result.outcome() == ProviderResult.Outcome.NOT_PROCESSED && hasNext) {
                transitions.publish("payment.failover", p, candidate.name() + "->" + candidates.get(i + 1).name()
                        + " after " + result.code());
                continue;
            }
            applyOutcome(p, result);
            return;
        }
    }

    /** Maps a final provider answer to a trigger; a payment decided meanwhile by a webhook is left alone. */
    private void applyOutcome(Payment p, ProviderResult result) {
        switch (result.outcome()) {
            case APPROVED ->
                    transitions.tryApply(p, PaymentTrigger.PROVIDER_SUCCESS, "approved by " + p.provider(), null);
            case DECLINED ->
                    transitions.tryApply(p, PaymentTrigger.PROVIDER_DECLINE, "declined by " + p.provider(), result.code());
            case NOT_PROCESSED ->
                    transitions.tryApply(p, PaymentTrigger.PROVIDER_FAILURE, "not processed by " + p.provider(), result.code());
            case UNKNOWN ->
                    transitions.tryApply(p, PaymentTrigger.PROVIDER_TIMEOUT, "no answer from " + p.provider(), null);
            case ACCEPTED_PENDING -> {
                // Stay PENDING: the webhook or reconciliation decides.
            }
        }
    }

    /** A bug escaped from a provider or a listener: the payment must not stay PENDING forever. */
    private void failInternally(Payment p) {
        try {
            transitions.tryApply(p, PaymentTrigger.PROVIDER_FAILURE, "internal error", "internal_error");
        } catch (RuntimeException ignored) {
            // The original problem is what the caller must see; the order guard still protects against a second charge.
        }
    }

    /** waitMs turns an asynchronous confirmation into a bounded synchronous answer (the cost: a held request thread). */
    private void awaitConfirmation(Payment p, long waitMs) {
        if (waitMs > 0 && p.status() == PaymentStatus.PENDING) {
            try {
                p.awaitSettled(waitMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    // ----------------------------------------------------------- queries

    @Override
    public PaymentView get(String paymentId) {
        return ViewMapper.payment(require(paymentId));
    }

    @Override
    public List<PaymentView> forOrder(String orderId) {
        RequestValidation.requireOrderId(orderId);
        if (orders.find(orderId).isEmpty()) {
            throw Errors.unknownOrder();
        }
        return store.forOrder(orderId).stream().map(ViewMapper::payment).toList();
    }

    @Override
    public List<PaymentEventView> events(String paymentId) {
        Payment p = require(paymentId);
        synchronized (p) {
            return p.events().stream().map(ViewMapper::event).toList();
        }
    }

    private Payment require(String paymentId) {
        RequestValidation.requirePaymentId(paymentId);
        return store.find(paymentId).orElseThrow(Errors::paymentNotFound);
    }

    @Override
    public List<ProviderView> providers() {
        return providers.all().stream()
                .map(p -> new ProviderView(p.name(),
                        p.capabilities().methods().stream().map(PaymentMethod::name).sorted().toList(),
                        p.capabilities().asynchronous(),
                        p.capabilities().fee().description()))
                .toList();
    }

    // ------------------------------------------------------------ refund

    @Override
    public RefundResult refund(RefundCommand c) {
        Objects.requireNonNull(c, "command");
        RequestValidation.requireKey(c.idempotencyKey());
        Payment payment = require(c.paymentId());
        RequestValidation.requireRefundAmount(c.amount());
        RequestValidation.requireReason(c.reason());
        long amount = c.amount();

        String key = c.idempotencyKey();
        String fingerprint = RequestValidation.fingerprint(payment.id(), Long.toString(amount), c.reason());
        IdempotencyRegistry.Claim claim = idempotency.claim(SCOPE_REFUND, key, fingerprint);
        if (!claim.fresh()) {
            return replayOfRefund(payment, claim);
        }

        boolean settled = false;
        ReentrantLock lock = store.refundLock(payment.id());
        lock.lock(); // serializes the refunds of THIS payment, held across the provider call on purpose
        try {
            RefundView view = refundLocked(payment, c, amount, fingerprint);
            idempotency.complete(SCOPE_REFUND, key, view.refundId());
            settled = true;
            return new RefundResult(view, false);
        } finally {
            lock.unlock();
            if (!settled) {
                idempotency.abandon(SCOPE_REFUND, key);
            }
        }
    }

    private RefundResult replayOfRefund(Payment payment, IdempotencyRegistry.Claim claim) {
        if (!claim.fingerprintMatches()) {
            throw Errors.idempotencyKeyReused();
        }
        String refundId = claim.awaitResourceId(idempotencyWaitMs);
        Refund refund = payment.refunds().stream()
                .filter(r -> r.refundId().equals(refundId))
                .findFirst()
                .orElseThrow(Errors::paymentNotFound);
        return new RefundResult(ViewMapper.refund(payment, refund), true);
    }

    /** Steps 3 and 4 of the refund, called with the payment's refund lock held. */
    private RefundView refundLocked(Payment payment, RefundCommand c, long amount, String fingerprint) {
        PaymentStatus status = payment.status();
        if (status != PaymentStatus.SUCCEEDED && status != PaymentStatus.PARTIALLY_REFUNDED) {
            throw Errors.invalidRefundState();
        }
        if (amount > payment.refundable()) {
            throw Errors.refundExceedsCaptured();
        }
        // Allocated only after the checks, so rejected requests do not burn refund numbers.
        String refundId = store.refundIdFor(c.idempotencyKey(), fingerprint);
        ProviderResult result = askProviderToRefund(payment, refundId, amount);
        if (result.outcome() == ProviderResult.Outcome.DECLINED) {
            throw Errors.refundDeclined();
        }
        if (result.outcome() != ProviderResult.Outcome.APPROVED) {
            // Nothing is recorded; the claim is abandoned so the client may retry with the same key and refundRef.
            throw Errors.providerUnavailable();
        }
        PaymentStatus from;
        PaymentStatus to;
        Refund refund;
        synchronized (payment) {
            from = payment.status();
            refund = payment.addRefund(refundId, c.idempotencyKey(), amount, c.reason(), clock.instant());
            to = payment.status();
        }
        PaymentTrigger trigger = to == PaymentStatus.REFUNDED ? PaymentTrigger.REFUND_FULL : PaymentTrigger.REFUND_PARTIAL;
        transitions.announce(payment, new Transitions.Change(from, to, trigger));
        transitions.publish("refund.completed", payment, refundId + " amount " + amount);
        return ViewMapper.refund(payment, refund);
    }

    private ProviderResult askProviderToRefund(Payment payment, String refundId, long amount) {
        Optional<PaymentProvider> provider = payment.provider() == null
                ? Optional.empty() : providers.find(payment.provider());
        if (provider.isEmpty()) {
            throw Errors.providerUnavailable();
        }
        ProviderResult result = provider.get().refund(new ProviderRefund(payment.id(), refundId, amount));
        if (result == null) {
            throw Errors.providerUnavailable();
        }
        return result;
    }

    // ------------------------------------------- webhook, reconcile, reset

    @Override
    public WebhookResult webhook(String provider, String signature, byte[] rawBody) {
        return webhooks.process(provider, signature, rawBody);
    }

    @Override
    public ReconcileReport reconcile() {
        return reconciler.run();
    }

    /** Lab reset: payments, event ids, both id sequences and the idempotency registry; not for use under load. */
    @Override
    public void reset() {
        store.clear();
        webhooks.clear();
        idempotency.clear();
    }

    /** For the lab statistics: number of payments held. */
    public int paymentCount() {
        return store.size();
    }

    /** For the lab statistics: every payment, ascending by id. */
    public List<PaymentView> allPayments() {
        return store.all().stream().map(ViewMapper::payment).toList();
    }

    /**
     * Lookup of the aggregate for observers that need amount, currency and provider (wire it into
     * {@code ReceiptListener.setPaymentLookup}). Not part of the facade: the aggregate never leaves the core
     * through the web layer.
     */
    public Optional<Payment> findPayment(String paymentId) {
        return store.find(paymentId);
    }
}
