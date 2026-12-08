package com.senior.payplay.core;

import com.senior.payplay.core.view.ReconcileItem;
import com.senior.payplay.core.view.ReconcileReport;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import com.senior.payplay.port.ProviderResult;
import com.senior.payplay.provider.ProviderRegistry;
import com.senior.payplay.port.PaymentProvider;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Resolves payments whose outcome the gateway does not know (PENDING or UNKNOWN) by asking the provider's
 * own ledger, then compares the two ledgers.
 *
 * <p>Principle: when a call times out the honest answer is "unknown", never "failed" (a failure would let
 * the customer pay twice). The way out is to ask the provider afterwards with the same merchant reference.
 * Known defect 4: this runs only when called; there is no schedule, no backoff and no alert.
 */
final class Reconciler {

    private final Clock clock;
    private final ProviderRegistry providers;
    private final PaymentStore store;
    private final Transitions transitions;
    private final long minAgeMs;

    Reconciler(Clock clock, ProviderRegistry providers, PaymentStore store, Transitions transitions, long minAgeMs) {
        this.clock = clock;
        this.providers = providers;
        this.store = store;
        this.transitions = transitions;
        this.minAgeMs = minAgeMs;
    }

    ReconcileReport run() {
        Instant now = clock.instant();
        int examined = 0;
        int resolved = 0;
        int stillUnknown = 0;
        List<ReconcileItem> items = new ArrayList<>();
        for (Payment p : store.all()) {
            PaymentStatus status = p.status();
            if ((status != PaymentStatus.PENDING && status != PaymentStatus.UNKNOWN) || !oldEnough(p, now)) {
                continue;
            }
            examined++;
            ReconcileItem item = resolve(p, status);
            if (item == null) {
                stillUnknown++;
            } else {
                resolved++;
                items.add(item);
            }
        }
        return new ReconcileReport(examined, resolved, stillUnknown, List.copyOf(items), ledgerMismatches());
    }

    private boolean oldEnough(Payment p, Instant now) {
        return Duration.between(p.createdAt(), now).toMillis() >= minAgeMs;
    }

    /** The resolved item, or null when the provider could not tell (or the payment was decided meanwhile). */
    private ReconcileItem resolve(Payment p, PaymentStatus before) {
        ProviderResult answer = ask(p);
        PaymentTrigger trigger;
        String failureCode = null;
        String reason;
        switch (answer.outcome()) {
            case APPROVED -> {
                trigger = PaymentTrigger.RECONCILED_SUCCESS;
                reason = "vendor_approved";
            }
            case DECLINED -> {
                trigger = PaymentTrigger.RECONCILED_DECLINE;
                failureCode = answer.code();
                reason = "vendor_declined";
            }
            case NOT_PROCESSED -> {
                trigger = PaymentTrigger.RECONCILED_FAILURE;
                failureCode = "not_found_at_provider";
                reason = "not_found_at_provider";
            }
            default -> {
                return null;
            }
        }
        Transitions.Change change = transitions.tryApply(p, trigger, "reconciliation: " + reason, failureCode);
        if (change == null) {
            return null;
        }
        transitions.publish("reconcile.resolved", p, change.detail() + " reason=" + reason);
        return new ReconcileItem(p.id(), p.provider(), before.name(), change.to().name(), reason);
    }

    /** Provider answer for the payment's merchant reference; any problem is reported as UNKNOWN. */
    private ProviderResult ask(Payment p) {
        String name = p.provider();
        Optional<PaymentProvider> provider = name == null ? Optional.empty() : providers.find(name);
        if (provider.isEmpty()) {
            return ProviderResult.unknown("provider_missing", "provider is not enabled");
        }
        try {
            ProviderResult r = provider.get().queryStatus(p.id());
            return r == null ? ProviderResult.unknown("no_answer", "provider gave no answer") : r;
        } catch (RuntimeException e) {
            return ProviderResult.unknown("query_failed", "status query failed");
        }
    }

    /**
     * One line per payment where the gateway and the vendor disagree on whether money moved, e.g.
     * {@code paymentId=PAY-000001 gateway=FAILED vendor=APPROVED}. Empty means the ledgers agree.
     */
    private List<String> ledgerMismatches() {
        List<String> lines = new ArrayList<>();
        for (Payment p : store.all()) {
            if (p.provider() == null) {
                continue;
            }
            PaymentStatus gateway = p.status();
            boolean gatewayMoney = gateway == PaymentStatus.SUCCEEDED || gateway == PaymentStatus.PARTIALLY_REFUNDED
                    || gateway == PaymentStatus.REFUNDED;
            boolean gatewayNoMoney = gateway == PaymentStatus.DECLINED || gateway == PaymentStatus.FAILED;
            if (!gatewayMoney && !gatewayNoMoney) {
                continue;
            }
            ProviderResult.Outcome vendor = ask(p).outcome();
            boolean vendorMoney = vendor == ProviderResult.Outcome.APPROVED;
            if ((gatewayMoney && !vendorMoney) || (gatewayNoMoney && vendorMoney)) {
                lines.add("paymentId=" + p.id() + " gateway=" + gateway + " vendor=" + vendor);
            }
        }
        return List.copyOf(lines);
    }
}
