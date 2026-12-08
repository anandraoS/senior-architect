package com.senior.ordertown.billing.internal;

import org.springframework.stereotype.Component;

import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;

/**
 * Module internal (billing): the event subscriber, the ONLY way anything reaches this module. It receives every envelope
 * from the bus and handles two types: {@code OrderConfirmed} (issue the invoice, then publish {@code InvoiceIssued}) and
 * {@code OrderCancelled} (remember the order). It depends on the shared kernel's {@link EventPublisher} port, never on
 * the platform's bus class or on another module.
 */
@Component
public class BillingSubscriber implements EventSubscriber {

    /** The subscriber name used by the bus (delivery order, the event log and the lab failure switch). */
    public static final String NAME = "billing";

    private final InvoiceService service;
    private final EventPublisher publisher;

    /**
     * Creates the subscriber.
     *
     * @param service   the billing rule
     * @param publisher the shared-kernel publisher port
     */
    public BillingSubscriber(InvoiceService service, EventPublisher publisher) {
        this.service = service;
        this.publisher = publisher;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void on(EventEnvelope envelope) {
        switch (envelope.payload()) {
            case OrderConfirmed confirmed -> service.issueFor(envelope.eventId(), confirmed)
                    .ifPresent(invoice -> publisher.publish(
                            new InvoiceIssued(confirmed.orderId(), invoice.invoiceId(), invoice.totalMinor())));
            case OrderCancelled cancelled -> service.orderCancelled(envelope.eventId(), cancelled.orderId());
            default -> {
                // the other event types are not billing's business
            }
        }
    }
}
