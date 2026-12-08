package com.senior.payplay.observer;

/**
 * Observer role: receives every {@link PaymentDomainEvent} published on the bus. Implementations are
 * called synchronously on the publishing thread, so they must be fast and thread safe; an exception is
 * caught by the bus and never reaches the payment flow.
 */
public interface PaymentListener {

    void onEvent(PaymentDomainEvent e);
}
