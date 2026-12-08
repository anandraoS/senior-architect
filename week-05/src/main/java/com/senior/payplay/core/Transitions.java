package com.senior.payplay.core;

import com.senior.payplay.domain.IllegalTransitionException;
import com.senior.payplay.domain.Payment;
import com.senior.payplay.domain.PaymentStatus;
import com.senior.payplay.domain.PaymentTrigger;
import com.senior.payplay.observer.PaymentDomainEvent;
import com.senior.payplay.observer.PaymentEventBus;

import java.time.Clock;

/**
 * Applies triggers to payments and tells the observers.
 *
 * <p>Pattern: Observer publisher side. Principle: every state change is announced exactly once with the
 * detail {@code FROM->TO via TRIGGER} (the receipt listener and the audit trail rely on that format).
 * The from/to pair is read under the payment's monitor so a concurrent webhook cannot make the announced
 * pair wrong; the announcement itself happens after the monitor is released (a listener may be slow).
 */
final class Transitions {

    /** What one successful transition did. */
    record Change(PaymentStatus from, PaymentStatus to, PaymentTrigger trigger) {
        String detail() {
            return PaymentDomainEvent.stateChangeDetail(from, to, trigger);
        }
    }

    private final Clock clock;
    private final PaymentEventBus bus;

    Transitions(Clock clock, PaymentEventBus bus) {
        this.clock = clock;
        this.bus = bus;
    }

    void publish(String type, Payment p, String detail) {
        bus.publish(new PaymentDomainEvent(type, p.id(), p.orderId(), detail, clock.instant()));
    }

    /** Applies the trigger (and records the failure code when given) and announces it; throws IllegalTransitionException. */
    Change apply(Payment p, PaymentTrigger trigger, String detail, String failureCode) {
        Change change;
        synchronized (p) {
            PaymentStatus from = p.status();
            PaymentStatus to = p.apply(trigger, clock.instant(), detail);
            if (failureCode != null) {
                p.failureCode(failureCode);
            }
            change = new Change(from, to, trigger);
        }
        announce(p, change);
        return change;
    }

    /**
     * Like {@link #apply} but returns null instead of throwing when the state does not accept the trigger.
     * Used where another actor (a webhook, reconciliation) may legitimately have decided the payment first.
     */
    Change tryApply(Payment p, PaymentTrigger trigger, String detail, String failureCode) {
        try {
            return apply(p, trigger, detail, failureCode);
        } catch (IllegalTransitionException e) {
            return null;
        }
    }

    /** Announces a change that the payment made itself (a refund moves it inside the aggregate). */
    void announce(Payment p, Change change) {
        publish("payment.state_changed", p, change.detail());
    }
}
