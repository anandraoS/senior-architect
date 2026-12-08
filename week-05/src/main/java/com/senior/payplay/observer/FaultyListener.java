package com.senior.payplay.observer;

/**
 * Lab-only listener that throws on every event while enabled. It exists to demonstrate failure
 * isolation: a payment must still succeed, and {@link PaymentEventBus#listenerFailures()} must grow.
 * Disabled by default.
 */
public final class FaultyListener implements PaymentListener {

    private volatile boolean enabled;

    public FaultyListener() {
        // disabled until the lab switches it on
    }

    public void setEnabled(boolean on) {
        this.enabled = on;
    }

    public boolean enabled() {
        return enabled;
    }

    @Override
    public void onEvent(PaymentDomainEvent e) {
        if (enabled) {
            throw new IllegalStateException("faulty listener (lab): deliberate failure");
        }
    }
}
