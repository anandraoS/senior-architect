package com.senior.ordertown.fulfilment.internal;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.senior.ordertown.fulfilment.FulfilmentApi;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentView;

/**
 * Module internal (fulfilment): implements the public {@link FulfilmentApi} and keeps the module's own
 * {@link ShipmentView} records. {@link #record} is where a port receipt becomes the monolith's view: only the known
 * fields are copied and {@code shippedAt} comes from the injected {@link Clock}, so a field the remote service adds in a
 * later contract version never leaks into this module's view.
 */
@Service
public class ShipmentService implements FulfilmentApi {

    private final InMemoryShipmentStore store;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param store the module-private state
     * @param clock the injected clock
     */
    public ShipmentService(InMemoryShipmentStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    /**
     * Records the shipment described by a port receipt.
     *
     * @param receipt the receipt returned by the {@code FulfilmentPort}
     * @return the stored view
     */
    public ShipmentView record(ShipmentReceipt receipt) {
        ShipmentView view = new ShipmentView(
                receipt.shipmentId(),
                receipt.orderId(),
                receipt.carrier(),
                receipt.trackingCode(),
                receipt.status(),
                DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS)));
        store.save(view);
        return view;
    }

    @Override
    public Optional<ShipmentView> findByOrder(String orderId) {
        return store.findByOrder(orderId);
    }

    @Override
    public List<ShipmentView> list() {
        return store.list();
    }

    @Override
    public long duplicateEventsIgnored() {
        return store.ignoredCount();
    }
}
