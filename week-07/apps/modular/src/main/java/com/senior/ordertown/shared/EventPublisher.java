package com.senior.ordertown.shared;

/**
 * Shared kernel port (outbound): how a module announces a fact. The module neither knows nor cares who listens; the
 * in-process bus of the composition root implements this port. Publishing never throws because of a subscriber: delivery
 * is isolated by the bus.
 */
public interface EventPublisher {

    /**
     * Publishes an event. The bus assigns the envelope; events published while a delivery is running are delivered after
     * the current one, in order.
     *
     * @param event the event
     */
    void publish(DomainEvent event);
}
