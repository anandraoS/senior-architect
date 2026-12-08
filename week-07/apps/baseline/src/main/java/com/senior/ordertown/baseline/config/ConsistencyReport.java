package com.senior.ordertown.baseline.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.model.InvoiceRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;
import com.senior.ordertown.baseline.model.ShipmentRecord;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.InvoiceRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;
import com.senior.ordertown.baseline.repository.ShipmentRepository;
import com.senior.ordertown.baseline.service.InventoryService;

/**
 * Lab tooling (area {@code other}): builds the body of {@code GET /lab/consistency} with the same invariants and the same
 * shape as the modular app.
 *
 * <p>Invariants (each violation adds one text and sets {@code consistent} false): per product {@code onHand >= 0},
 * {@code reserved >= 0}, {@code reserved <= onHand}, {@code available = onHand - reserved}; {@code reserved} equals the
 * quantity in CONFIRMED or INVOICED orders; {@code onHand} equals the initial stock minus the quantity in SHIPPED orders; no
 * order has two invoices; every INVOICED or SHIPPED order has exactly one invoice; every SHIPPED order has exactly one
 * shipment; no CANCELLED order has an invoice or a shipment (the invariant that detects an out-of-order redelivery in the
 * modular app; the baseline has no redelivery, so it cannot trip here except through a corrupted shared record).
 * {@code stuckOrders} counts CONFIRMED and INVOICED orders (informational, not a violation).
 *
 * <p>BASELINE FLAW: the checker reads the repositories of four areas directly, and {@code duplicateEventsIgnored} is always
 * zero because the baseline has no events to deduplicate. The modular app asks each module's API for its own numbers and
 * counts the duplicate events its idempotent subscribers ignored.
 */
@Component
public class ConsistencyReport {

    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final InvoiceRepository invoiceRepository;
    private final ShipmentRepository shipmentRepository;
    private final InventoryService inventoryService;

    /**
     * Creates the report builder.
     *
     * @param inventoryRepository the stock store
     * @param orderRepository     the order store
     * @param invoiceRepository   the invoice store
     * @param shipmentRepository  the shipment store
     * @param inventoryService    recomputes reserved and shipped quantities from the orders
     */
    public ConsistencyReport(InventoryRepository inventoryRepository, OrderRepository orderRepository,
                             InvoiceRepository invoiceRepository, ShipmentRepository shipmentRepository,
                             InventoryService inventoryService) {
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
        this.invoiceRepository = invoiceRepository;
        this.shipmentRepository = shipmentRepository;
        this.inventoryService = inventoryService;
    }

    /**
     * Checks the invariants now.
     *
     * @return the response body as an ordered map (consistent, violations, products, orders, invoices, shipments,
     *         stuckOrders, duplicateEventsIgnored)
     */
    public Map<String, Object> build() {
        List<String> violations = new ArrayList<>();
        List<InventoryRecord> stock = inventoryRepository.findAll();
        List<OrderRecord> orders = orderRepository.findAll();
        List<InvoiceRecord> invoices = invoiceRepository.findAll();
        List<ShipmentRecord> shipments = shipmentRepository.findAll();

        List<Object> products = new ArrayList<>();
        for (InventoryRecord record : stock) {
            String id = record.getProductId();
            int onHand = record.getOnHand();
            int reserved = record.getReserved();
            if (onHand < 0) {
                violations.add(id + ": onHand is negative");
            }
            if (reserved < 0) {
                violations.add(id + ": reserved is negative");
            }
            if (reserved > onHand) {
                violations.add(id + ": reserved is above onHand");
            }
            if (record.available() != onHand - reserved) {
                violations.add(id + ": available differs from onHand minus reserved");
            }
            int expectedReserved = inventoryService.reservedAccordingToOrders(id);
            if (reserved != expectedReserved) {
                violations.add(id + ": reserved " + reserved + " differs from the CONFIRMED and INVOICED orders "
                        + expectedReserved);
            }
            int expectedOnHand = Fixture.INITIAL_STOCK.getOrDefault(id, 0) - inventoryService.shippedAccordingToOrders(id);
            if (onHand != expectedOnHand) {
                violations.add(id + ": onHand " + onHand + " differs from initial stock minus SHIPPED orders "
                        + expectedOnHand);
            }
            products.add(record.toView());
        }

        Map<String, Integer> invoicesPerOrder = new HashMap<>();
        for (InvoiceRecord invoice : invoices) {
            invoicesPerOrder.merge(invoice.getOrderId(), 1, Integer::sum);
        }
        Map<String, Integer> shipmentsPerOrder = new HashMap<>();
        for (ShipmentRecord shipment : shipments) {
            shipmentsPerOrder.merge(shipment.getOrderId(), 1, Integer::sum);
        }
        for (Map.Entry<String, Integer> entry : invoicesPerOrder.entrySet()) {
            if (entry.getValue() > 1) {
                violations.add(entry.getKey() + ": has " + entry.getValue() + " invoices");
            }
        }
        int stuck = 0;
        for (OrderRecord order : orders) {
            OrderStatus status = order.getStatus();
            String id = order.getOrderId();
            if (status == OrderStatus.CONFIRMED || status == OrderStatus.INVOICED) {
                stuck++;
            }
            if ((status == OrderStatus.INVOICED || status == OrderStatus.SHIPPED)
                    && invoicesPerOrder.getOrDefault(id, 0) != 1) {
                violations.add(id + ": " + status + " but not exactly one invoice");
            }
            if (status == OrderStatus.SHIPPED && shipmentsPerOrder.getOrDefault(id, 0) != 1) {
                violations.add(id + ": SHIPPED but not exactly one shipment");
            }
            if (status == OrderStatus.CANCELLED && invoicesPerOrder.getOrDefault(id, 0) > 0) {
                violations.add(id + ": CANCELLED but has an invoice");
            }
            if (status == OrderStatus.CANCELLED && shipmentsPerOrder.getOrDefault(id, 0) > 0) {
                violations.add(id + ": CANCELLED but has a shipment");
            }
        }

        Map<String, Object> duplicates = new LinkedHashMap<>();
        duplicates.put("billing", 0);
        duplicates.put("fulfilment", 0);
        duplicates.put("inventory", 0);
        duplicates.put("ordering", 0);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("consistent", violations.isEmpty());
        body.put("violations", violations);
        body.put("products", products);
        body.put("orders", orders.size());
        body.put("invoices", invoices.size());
        body.put("shipments", shipments.size());
        body.put("stuckOrders", stuck);
        body.put("duplicateEventsIgnored", duplicates);
        return body;
    }
}
