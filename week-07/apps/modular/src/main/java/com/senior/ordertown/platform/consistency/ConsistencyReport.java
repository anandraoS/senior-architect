package com.senior.ordertown.platform.consistency;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.senior.ordertown.billing.BillingApi;
import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.fulfilment.FulfilmentApi;
import com.senior.ordertown.fulfilment.ShipmentView;
import com.senior.ordertown.inventory.InventoryApi;
import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.ordering.OrderingApi;
import com.senior.ordertown.shared.Fixture;

/**
 * Composition root (consistency): the cross-module invariant checker behind {@code GET /lab/consistency}. It is the only
 * place that looks at all four state-owning modules at once, and it does so through their PUBLIC APIs only (never an
 * {@code internal} package): that is exactly what a module boundary allows a composition root to do.
 *
 * <p>Invariants (brief section 3.1); each violation adds one text to {@code violations}:
 * <ol>
 *   <li>per product: {@code onHand >= 0}, {@code reserved >= 0}, {@code reserved <= onHand},
 *       {@code available = onHand - reserved};</li>
 *   <li>{@code reserved(product)} equals the quantity of that product in orders {@code CONFIRMED} or {@code INVOICED};</li>
 *   <li>{@code onHand(product)} equals the initial stock minus the quantity in orders {@code SHIPPED};</li>
 *   <li>no order has two invoices; every {@code INVOICED} or {@code SHIPPED} order has exactly one invoice;</li>
 *   <li>every {@code SHIPPED} order has exactly one shipment;</li>
 *   <li>no {@code CANCELLED} order has an invoice or a shipment (it detects a late event applied to a cancelled order,
 *       for example billing issuing an invoice after it missed both {@code OrderConfirmed} and {@code OrderCancelled}
 *       while its listener was armed; known defect 18).</li>
 * </ol>
 * {@code stuckOrders} (orders in {@code CONFIRMED} or {@code INVOICED}) is informational: an order waiting for a failed
 * listener is eventually consistent, not a violation. The report is a snapshot read module by module, so it is only
 * meaningful when no order is being placed at that moment (the lab reads it while holding the bus lock, which excludes
 * deliveries but not a request that is still before its first publish).
 */
@Component
public class ConsistencyReport {

    private final InventoryApi inventory;
    private final OrderingApi ordering;
    private final BillingApi billing;
    private final FulfilmentApi fulfilment;

    /**
     * Creates the report.
     *
     * @param inventory  the inventory module API
     * @param ordering   the ordering module API
     * @param billing    the billing module API
     * @param fulfilment the fulfilment module API
     */
    public ConsistencyReport(InventoryApi inventory, OrderingApi ordering, BillingApi billing, FulfilmentApi fulfilment) {
        this.inventory = inventory;
        this.ordering = ordering;
        this.billing = billing;
        this.fulfilment = fulfilment;
    }

    /**
     * The result, in the field order of the contract body.
     *
     * @param consistent             true when {@code violations} is empty
     * @param violations             one text per broken invariant
     * @param products               the stock of every product, as inventory reports it
     * @param orders                 number of orders
     * @param invoices               number of invoices
     * @param shipments              number of shipments
     * @param stuckOrders            orders in {@code CONFIRMED} or {@code INVOICED}
     * @param duplicateEventsIgnored per module (billing, fulfilment, inventory, ordering) count of ignored duplicate events
     */
    public record Report(boolean consistent, List<String> violations, List<StockView> products, int orders, int invoices,
                         int shipments, int stuckOrders, Map<String, Long> duplicateEventsIgnored) {
    }

    /**
     * Reads the four modules and checks the invariants.
     *
     * @return the report
     */
    public Report build() {
        List<StockView> stock = inventory.stockAll();
        List<OrderView> orders = ordering.list();
        List<InvoiceView> invoices = billing.list();
        List<ShipmentView> shipments = fulfilment.list();

        Map<String, Integer> held = new HashMap<>();      // quantity per product in CONFIRMED or INVOICED orders
        Map<String, Integer> shipped = new HashMap<>();   // quantity per product in SHIPPED orders
        int stuck = 0;
        for (OrderView order : orders) {
            boolean isHeld = "CONFIRMED".equals(order.status()) || "INVOICED".equals(order.status());
            boolean isShipped = "SHIPPED".equals(order.status());
            if (isHeld) {
                stuck++;
            }
            for (OrderLineView line : order.lines()) {
                if (isHeld) {
                    held.merge(line.productId(), line.quantity(), Integer::sum);
                }
                if (isShipped) {
                    shipped.merge(line.productId(), line.quantity(), Integer::sum);
                }
            }
        }

        List<String> violations = new ArrayList<>();
        checkStock(stock, held, shipped, violations);
        checkDocuments(orders, invoices, shipments, violations);

        Map<String, Long> duplicates = new LinkedHashMap<>();
        duplicates.put("billing", billing.duplicateEventsIgnored());
        duplicates.put("fulfilment", fulfilment.duplicateEventsIgnored());
        duplicates.put("inventory", inventory.duplicateEventsIgnored());
        duplicates.put("ordering", ordering.duplicateEventsIgnored());

        return new Report(violations.isEmpty(), List.copyOf(violations), List.copyOf(stock), orders.size(), invoices.size(),
                shipments.size(), stuck, duplicates);
    }

    private static void checkStock(List<StockView> stock, Map<String, Integer> held, Map<String, Integer> shipped,
                                   List<String> violations) {
        Map<String, StockView> byProduct = new HashMap<>();
        for (StockView view : stock) {
            byProduct.put(view.productId(), view);
            String p = "product " + view.productId() + ": ";
            if (view.onHand() < 0) {
                violations.add(p + "onHand is negative (" + view.onHand() + ")");
            }
            if (view.reserved() < 0) {
                violations.add(p + "reserved is negative (" + view.reserved() + ")");
            }
            if (view.reserved() > view.onHand()) {
                violations.add(p + "reserved " + view.reserved() + " exceeds onHand " + view.onHand());
            }
            if (view.available() != view.onHand() - view.reserved()) {
                violations.add(p + "available " + view.available() + " differs from onHand - reserved ("
                        + (view.onHand() - view.reserved()) + ")");
            }
            int expectedReserved = held.getOrDefault(view.productId(), 0);
            if (view.reserved() != expectedReserved) {
                violations.add(p + "reserved " + view.reserved() + " but orders CONFIRMED or INVOICED hold "
                        + expectedReserved);
            }
            int initial = Fixture.INITIAL_STOCK.getOrDefault(view.productId(), 0);
            int expectedOnHand = initial - shipped.getOrDefault(view.productId(), 0);
            if (view.onHand() != expectedOnHand) {
                violations.add(p + "onHand " + view.onHand() + " but initial stock " + initial
                        + " minus shipped quantity gives " + expectedOnHand);
            }
        }
        for (String productId : Fixture.INITIAL_STOCK.keySet()) {
            if (!byProduct.containsKey(productId)) {
                violations.add("product " + productId + ": missing from the stock list");
            }
        }
    }

    private static void checkDocuments(List<OrderView> orders, List<InvoiceView> invoices, List<ShipmentView> shipments,
                                       List<String> violations) {
        Map<String, Integer> invoiceCount = new HashMap<>();
        for (InvoiceView invoice : invoices) {
            invoiceCount.merge(invoice.orderId(), 1, Integer::sum);
        }
        Map<String, Integer> shipmentCount = new HashMap<>();
        for (ShipmentView shipment : shipments) {
            shipmentCount.merge(shipment.orderId(), 1, Integer::sum);
        }
        for (OrderView order : orders) {
            String o = "order " + order.orderId() + ": ";
            int invoicesOfOrder = invoiceCount.getOrDefault(order.orderId(), 0);
            if (invoicesOfOrder > 1) {
                violations.add(o + "has " + invoicesOfOrder + " invoices");
            }
            boolean needsInvoice = "INVOICED".equals(order.status()) || "SHIPPED".equals(order.status());
            if (needsInvoice && invoicesOfOrder == 0) {
                violations.add(o + "status " + order.status() + " but it has no invoice");
            }
            if ("SHIPPED".equals(order.status())) {
                int shipmentsOfOrder = shipmentCount.getOrDefault(order.orderId(), 0);
                if (shipmentsOfOrder != 1) {
                    violations.add(o + "status SHIPPED but it has " + shipmentsOfOrder + " shipments");
                }
            }
            if ("CANCELLED".equals(order.status())) {
                // known defect 18: a cancelled order must never get an invoice or a shipment from a late or replayed event
                if (invoicesOfOrder > 0) {
                    violations.add(o + "status CANCELLED but it has " + invoicesOfOrder + " invoice(s)");
                }
                int shipmentsOfCancelled = shipmentCount.getOrDefault(order.orderId(), 0);
                if (shipmentsOfCancelled > 0) {
                    violations.add(o + "status CANCELLED but it has " + shipmentsOfCancelled + " shipment(s)");
                }
            }
        }
    }
}
