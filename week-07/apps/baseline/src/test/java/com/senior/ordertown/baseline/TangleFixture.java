package com.senior.ordertown.baseline;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import com.senior.ordertown.baseline.config.ConsistencyReport;
import com.senior.ordertown.baseline.config.FailureSwitch;
import com.senior.ordertown.baseline.model.OrderLineRecord;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.InvoiceRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;
import com.senior.ordertown.baseline.repository.ProductRepository;
import com.senior.ordertown.baseline.repository.ShipmentRepository;
import com.senior.ordertown.baseline.service.BillingService;
import com.senior.ordertown.baseline.service.InventoryService;
import com.senior.ordertown.baseline.service.OrderService;
import com.senior.ordertown.baseline.service.ShipmentService;

/**
 * Test support (not a test, no Spring): wires the WHOLE baseline by hand with real in-memory repositories and a fixed clock.
 *
 * <p>This is the honest way to test the baseline without a Spring context, and it shows the cost of the tangle: no service
 * can be built or exercised alone. {@code OrderService} needs {@code BillingService} and {@code ShipmentService}, which need
 * the repositories of other areas, and {@code BillingService} needs {@code OrderService} back (the cycle), so it can only be
 * attached through a setter after construction. There are no fakes here because there is no interface to fake: every
 * collaborator is a concrete class. The modular app's plain tests replace a neighbour with a one-line fake of its API.
 */
public final class TangleFixture {

    /** Fixed clock: 2026-01-15T10:00:00Z. */
    public final Clock clock = Clock.fixed(Instant.parse("2026-01-15T10:00:00Z"), ZoneOffset.UTC);
    /** The failure switch. */
    public final FailureSwitch failures = new FailureSwitch();
    /** Catalog area store. */
    public final ProductRepository productRepository = new ProductRepository();
    /** Inventory area store. */
    public final InventoryRepository inventoryRepository = new InventoryRepository();
    /** Order area store. */
    public final OrderRepository orderRepository = new OrderRepository();
    /** Billing area store. */
    public final InvoiceRepository invoiceRepository = new InvoiceRepository();
    /** Shipment area store. */
    public final ShipmentRepository shipmentRepository = new ShipmentRepository();
    /** Billing step. */
    public final BillingService billingService;
    /** Shipment step. */
    public final ShipmentService shipmentService;
    /** The order service. */
    public final OrderService orderService;
    /** Inventory reads (reads the order repository). */
    public final InventoryService inventoryService;
    /** The consistency check. */
    public final ConsistencyReport consistencyReport;

    /** Builds the tangle. */
    public TangleFixture() {
        billingService = new BillingService(invoiceRepository, failures, clock);
        shipmentService = new ShipmentService(shipmentRepository, inventoryRepository, orderRepository, failures, clock);
        orderService = new OrderService(orderRepository, productRepository, inventoryRepository, invoiceRepository,
                shipmentRepository, billingService, shipmentService, clock);
        billingService.setOrderService(orderService); // closes the OrderService <-> BillingService cycle
        inventoryService = new InventoryService(inventoryRepository, orderRepository);
        consistencyReport = new ConsistencyReport(inventoryRepository, orderRepository, invoiceRepository,
                shipmentRepository, inventoryService);
    }

    /**
     * A list of requested lines from product and quantity pairs.
     *
     * @param pairs alternating product id (String) and quantity (Integer)
     * @return fresh unpriced lines
     */
    public static List<OrderLineRecord> lines(Object... pairs) {
        List<OrderLineRecord> lines = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            lines.add(OrderLineRecord.requested((String) pairs[i], (Integer) pairs[i + 1]));
        }
        return lines;
    }
}
