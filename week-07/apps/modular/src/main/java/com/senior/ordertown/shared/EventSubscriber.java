package com.senior.ordertown.shared;

/**
 * Shared kernel port (inbound): how a module listens. A subscriber receives EVERY envelope and ignores the types it does
 * not handle (a {@code switch} with {@code default -> {}}). It must be an idempotent consumer: the same envelope may be
 * delivered again (lab redelivery) and must then change nothing.
 */
public interface EventSubscriber {

    /**
     * Returns the stable subscriber name ({@code billing}, {@code fulfilment}, {@code inventory}, {@code ordering}); the
     * bus sorts by it, records deliveries under it and the lab failure switch is armed by it.
     *
     * @return the name
     */
    String name();

    /**
     * Handles one envelope.
     *
     * @param envelope the delivered event
     */
    void on(EventEnvelope envelope);
}
