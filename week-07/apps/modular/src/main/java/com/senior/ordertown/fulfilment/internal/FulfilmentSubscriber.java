package com.senior.ordertown.fulfilment.internal;

import java.util.List;

import org.springframework.stereotype.Component;

import com.senior.ordertown.fulfilment.FulfilmentPort;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentRequest;
import com.senior.ordertown.shared.EventEnvelope;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.EventSubscriber;
import com.senior.ordertown.shared.InvoiceIssued;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.OrderShipped;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (fulfilment): the event subscriber and the only class that drives the {@link FulfilmentPort}. It
 * handles three types: {@code OrderConfirmed} (remember the lines, because {@code InvoiceIssued} does not carry them),
 * {@code InvoiceIssued} (ship, record, publish {@code OrderShipped}) and {@code OrderCancelled} (remember).
 *
 * <p>Failure rule: when the port throws {@code FulfilmentUnavailableException} the exception is NOT caught here. It
 * propagates to the bus, which records the delivery as FAILED; the event id is deliberately not marked processed, so a
 * later redelivery tries again. Success marks the id processed only after the shipment is recorded.
 *
 * <p>The subscriber depends on the port interface, never on an adapter: switching between the in-process and the remote
 * adapter changes nothing here.
 */
@Component
public class FulfilmentSubscriber implements EventSubscriber {

    /** The subscriber name used by the bus (delivery order, the event log and the lab failure switch). */
    public static final String NAME = "fulfilment";

    private final InMemoryShipmentStore store;
    private final ShipmentService shipments;
    private final FulfilmentPort port;
    private final EventPublisher publisher;

    /**
     * Creates the subscriber.
     *
     * @param store     the module-private state
     * @param shipments the shipment records
     * @param port      the shipping port (in-process or remote adapter)
     * @param publisher the shared-kernel publisher port
     */
    public FulfilmentSubscriber(InMemoryShipmentStore store, ShipmentService shipments, FulfilmentPort port,
            EventPublisher publisher) {
        this.store = store;
        this.shipments = shipments;
        this.port = port;
        this.publisher = publisher;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void on(EventEnvelope envelope) {
        switch (envelope.payload()) {
            case OrderConfirmed confirmed -> remember(envelope.eventId(), confirmed);
            case InvoiceIssued invoiced -> ship(envelope.eventId(), invoiced);
            case OrderCancelled cancelled -> cancel(envelope.eventId(), cancelled);
            default -> {
                // OrderShipped is fulfilment's own output; nothing to do when it comes back
            }
        }
    }

    private void remember(String eventId, OrderConfirmed confirmed) {
        if (!store.markProcessed(eventId)) {
            store.countIgnored();
            return;
        }
        store.rememberLines(confirmed.orderId(), confirmed.lines());
    }

    private void cancel(String eventId, OrderCancelled cancelled) {
        if (!store.markProcessed(eventId)) {
            store.countIgnored();
            return;
        }
        store.markCancelled(cancelled.orderId());
    }

    private void ship(String eventId, InvoiceIssued invoiced) {
        String orderId = invoiced.orderId();
        if (store.isProcessed(eventId)) {
            store.countIgnored();
            return;
        }
        if (store.isCancelled(orderId) || store.isShipped(orderId)) {
            store.markProcessed(eventId);
            store.countIgnored();
            return;
        }
        List<StockLine> lines = store.linesOf(orderId).orElseThrow(
                () -> new IllegalStateException("fulfilment has not seen the confirmation of this order"));
        // may throw FulfilmentUnavailableException: deliberately propagated, the bus records FAILED
        ShipmentReceipt receipt = port.ship(new ShipmentRequest(orderId, lines));
        shipments.record(receipt);
        store.markProcessed(eventId);
        publisher.publish(new OrderShipped(orderId, receipt.shipmentId(), receipt.trackingCode(), lines));
    }
}
