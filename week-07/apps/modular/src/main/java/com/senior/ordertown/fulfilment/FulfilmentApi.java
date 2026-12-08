package com.senior.ordertown.fulfilment;

import java.util.List;
import java.util.Optional;

/**
 * Module API of {@code fulfilment}: the read-only queries of the module. Shipments are created only as the reaction to the
 * {@code InvoiceIssued} domain event (see the module's subscriber), never by a direct call from another module.
 */
public interface FulfilmentApi {

    /**
     * Finds the shipment of one order.
     *
     * @param orderId the order id
     * @return the shipment, or empty when the order was not shipped
     */
    Optional<ShipmentView> findByOrder(String orderId);

    /**
     * All shipments ordered by shipment id.
     *
     * @return an immutable snapshot
     */
    List<ShipmentView> list();

    /**
     * How many deliveries fulfilment ignored: a repeated event id, a cancelled order, or an order already shipped.
     *
     * @return the counter since the last reset
     */
    long duplicateEventsIgnored();
}
