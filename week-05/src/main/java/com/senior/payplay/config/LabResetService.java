package com.senior.payplay.config;

import org.springframework.stereotype.Component;

import com.senior.payplay.core.PaymentFacade;
import com.senior.payplay.idempotency.IdempotencyRegistry;
import com.senior.payplay.observer.AuditTrailListener;
import com.senior.payplay.observer.CounterListener;
import com.senior.payplay.observer.FaultyListener;
import com.senior.payplay.observer.PaymentEventBus;
import com.senior.payplay.observer.ReceiptListener;
import com.senior.payplay.provider.decorator.ProviderMetrics;
import com.senior.payplay.provider.routing.RoutingMode;
import com.senior.payplay.provider.routing.SwitchableRouting;
import com.senior.payplay.provider.vendor.VendorSimulators;

/**
 * The one place that knows everything a lab reset must clear: payments, idempotency entries, vendor ledgers and modes,
 * provider metrics, bus counters, the listeners' memory, the faulty flag, the replay and webhook counters and the routing mode
 * (back to {@code BY_METHOD}). The providers that are enabled do not change. Used by
 * {@code POST /lab/reset} and by the test base class.
 *
 * <p>Principle: Pure Fabrication / High Cohesion. Neither the engine nor the controllers have to know the full list.
 */
@Component
public class LabResetService {

    private final PaymentFacade facade;
    private final IdempotencyRegistry idempotency;
    private final VendorSimulators vendors;
    private final ProviderMetrics metrics;
    private final PaymentEventBus bus;
    private final AuditTrailListener audit;
    private final ReceiptListener receipts;
    private final CounterListener counters;
    private final FaultyListener faulty;
    private final SwitchableRouting routing;
    private final ServiceStats stats;

    /**
     * Creates the service.
     *
     * @param facade      the engine (its {@code reset()} forgets payments)
     * @param idempotency the idempotency registry
     * @param vendors     the vendor simulators
     * @param metrics     provider call metrics
     * @param bus         the event bus
     * @param audit       audit trail listener
     * @param receipts    receipt listener
     * @param counters    counter listener
     * @param faulty      the faulty listener
     * @param routing     the switchable routing strategy
     * @param stats       HTTP-level counters
     */
    public LabResetService(PaymentFacade facade, IdempotencyRegistry idempotency, VendorSimulators vendors,
                           ProviderMetrics metrics, PaymentEventBus bus, AuditTrailListener audit, ReceiptListener receipts,
                           CounterListener counters, FaultyListener faulty, SwitchableRouting routing, ServiceStats stats) {
        this.facade = facade;
        this.idempotency = idempotency;
        this.vendors = vendors;
        this.metrics = metrics;
        this.bus = bus;
        this.audit = audit;
        this.receipts = receipts;
        this.counters = counters;
        this.faulty = faulty;
        this.routing = routing;
        this.stats = stats;
    }

    /** Clears all lab-visible state; safe to call at any time (one reset at a time). */
    public synchronized void resetAll() {
        facade.reset();
        idempotency.clear();
        vendors.resetAll();
        metrics.reset();
        bus.reset();
        audit.clear();
        receipts.clear();
        counters.clear();
        faulty.setEnabled(false);
        routing.setMode(RoutingMode.BY_METHOD);
        stats.resetDomainCounters();
    }
}
