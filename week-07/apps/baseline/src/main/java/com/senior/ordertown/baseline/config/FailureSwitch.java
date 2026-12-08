package com.senior.ordertown.baseline.config;

import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Lab tooling (area {@code other}): the sticky failure switch of {@code POST /lab/fail?listener=billing|fulfilment|none}.
 *
 * <p>BASELINE FLAW (what it injects): the baseline has no event subscribers, so "failing a listener" can only mean that the
 * named SERVICE CALL in the middle of the synchronous chain throws. The modular app arms a subscriber and its bus records
 * a {@code FAILED} delivery that the lab can redeliver; here nothing is recorded and nothing can be redelivered.
 */
@Component
public class FailureSwitch {

    /** Switch value: nothing fails. */
    public static final String NONE = "none";
    /** Switch value: {@code BillingService.issueInvoice} throws. */
    public static final String BILLING = "billing";
    /** Switch value: {@code ShipmentService.ship} throws. */
    public static final String FULFILMENT = "fulfilment";

    private static final Set<String> ACCEPTED = Set.of(NONE, BILLING, FULFILMENT);

    private volatile String armed = NONE;

    /** True for the three values the baseline accepts ({@code inventory} and {@code ordering} are NOT accepted here). */
    public static boolean isAccepted(String value) {
        return value != null && ACCEPTED.contains(value);
    }

    /**
     * Arms a call (or disarms with {@code none}).
     *
     * @param value one of the accepted values
     * @throws IllegalArgumentException for any other value
     */
    public void arm(String value) {
        if (!isAccepted(value)) {
            throw new IllegalArgumentException("unsupported failure target");
        }
        this.armed = value;
    }

    /** The armed value, {@code none} by default. */
    public String current() {
        return armed;
    }

    /** Disarms (lab reset). */
    public void clear() {
        this.armed = NONE;
    }

    /**
     * Called at the top of the guarded service call.
     *
     * @param call {@code billing} or {@code fulfilment}
     * @throws InjectedFailureException while that call is armed
     */
    public void failIfArmed(String call) {
        if (armed.equals(call)) {
            throw new InjectedFailureException(call);
        }
    }
}
