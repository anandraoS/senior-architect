package com.senior.ordertown.platform.consistency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.billing.BillingApi;
import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.fulfilment.FulfilmentApi;
import com.senior.ordertown.fulfilment.ShipmentView;
import com.senior.ordertown.inventory.InventoryApi;
import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.ordering.OrderingApi;
import com.senior.ordertown.ordering.PlaceOrderCommand;
import com.senior.ordertown.shared.StockLine;
import com.senior.ordertown.shared.web.ApiJson;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context) of {@link ConsistencyReport} with hand-written fake module APIs: every invariant and every
 * violation text. GENERATED / NOT EXECUTED.
 */
class ConsistencyReportPlainTest {

    // ---- fakes of the four pinned module APIs (hand-written, no mocks) ----

    static final class FakeInventory implements InventoryApi {
        final List<StockView> rows = new ArrayList<>();
        long duplicates;

        @Override
        public List<StockView> stockAll() {
            return rows;
        }

        @Override
        public Optional<StockView> stock(String productId) {
            return rows.stream().filter(r -> r.productId().equals(productId)).findFirst();
        }

        @Override
        public void reserve(String orderId, List<StockLine> lines) {
            throw new UnsupportedOperationException();
        }

        @Override
        public long duplicateEventsIgnored() {
            return duplicates;
        }
    }

    static final class FakeOrdering implements OrderingApi {
        final List<OrderView> orders = new ArrayList<>();
        long duplicates;

        @Override
        public OrderView place(PlaceOrderCommand command) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<OrderView> find(String orderId) {
            return orders.stream().filter(o -> o.orderId().equals(orderId)).findFirst();
        }

        @Override
        public List<OrderView> list() {
            return orders;
        }

        @Override
        public OrderView cancel(String orderId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public long duplicateEventsIgnored() {
            return duplicates;
        }
    }

    static final class FakeBilling implements BillingApi {
        final List<InvoiceView> invoices = new ArrayList<>();
        long duplicates;

        @Override
        public Optional<InvoiceView> findByOrder(String orderId) {
            return invoices.stream().filter(i -> i.orderId().equals(orderId)).findFirst();
        }

        @Override
        public List<InvoiceView> list() {
            return invoices;
        }

        @Override
        public long duplicateEventsIgnored() {
            return duplicates;
        }
    }

    static final class FakeFulfilment implements FulfilmentApi {
        final List<ShipmentView> shipments = new ArrayList<>();
        long duplicates;

        @Override
        public Optional<ShipmentView> findByOrder(String orderId) {
            return shipments.stream().filter(s -> s.orderId().equals(orderId)).findFirst();
        }

        @Override
        public List<ShipmentView> list() {
            return shipments;
        }

        @Override
        public long duplicateEventsIgnored() {
            return duplicates;
        }
    }

    private final FakeInventory inventory = new FakeInventory();
    private final FakeOrdering ordering = new FakeOrdering();
    private final FakeBilling billing = new FakeBilling();
    private final FakeFulfilment fulfilment = new FakeFulfilment();

    private ConsistencyReport.Report build() {
        return new ConsistencyReport(inventory, ordering, billing, fulfilment).build();
    }

    private void stock(String productId, int onHand, int reserved) {
        inventory.rows.add(new StockView(productId, onHand, reserved, onHand - reserved));
    }

    private void freshStock() {
        stock("P1", 5, 0);
        stock("P2", 1, 0);
    }

    private void order(String id, String status, String productId, int quantity) {
        long unit = 25000L;
        ordering.orders.add(new OrderView(id, "C-100", status,
                List.of(new OrderLineView(productId, quantity, unit, unit * quantity)), unit * quantity,
                "2026-01-01T00:00:00Z"));
    }

    private void invoice(String invoiceId, String orderId) {
        billing.invoices.add(new InvoiceView(invoiceId, orderId, 50000L, 9000L, 59000L, "INR", "2026-01-01T00:00:01Z"));
    }

    private void shipment(String shipmentId, String orderId) {
        fulfilment.shipments.add(new ShipmentView(shipmentId, orderId, "SIMPOST", "TRK-" + shipmentId.substring(4), "SHIPPED",
                "2026-01-01T00:00:02Z"));
    }

    private static List<String> names(JsonNode node) {
        List<String> names = new ArrayList<>();
        for (String name : node.propertyNames()) {
            names.add(name);
        }
        return names;
    }

    @Test
    void theFreshFixtureIsConsistentAndEmpty() {
        freshStock();
        ConsistencyReport.Report report = build();
        assertTrue(report.consistent());
        assertTrue(report.violations().isEmpty());
        assertEquals(2, report.products().size());
        assertEquals(0, report.orders());
        assertEquals(0, report.invoices());
        assertEquals(0, report.shipments());
        assertEquals(0, report.stuckOrders());
    }

    @Test
    void theStandardOrderAfterShippingIsConsistent() {
        stock("P1", 3, 0);
        stock("P2", 1, 0);
        order("ORD-000001", "SHIPPED", "P1", 2);
        invoice("INV-000001", "ORD-000001");
        shipment("SHP-000001", "ORD-000001");
        ConsistencyReport.Report report = build();
        assertTrue(report.consistent(), report.violations().toString());
        assertEquals(1, report.orders());
        assertEquals(1, report.invoices());
        assertEquals(1, report.shipments());
        assertEquals(0, report.stuckOrders());
    }

    @Test
    void stuckOrdersAreCountedButAreNotViolations() {
        stock("P1", 5, 2);
        stock("P2", 1, 0);
        order("ORD-000001", "CONFIRMED", "P1", 1);   // waiting for a failed billing listener
        order("ORD-000002", "INVOICED", "P1", 1);    // waiting for a failed fulfilment listener
        invoice("INV-000001", "ORD-000002");
        ConsistencyReport.Report report = build();
        assertTrue(report.consistent(), report.violations().toString());
        assertEquals(2, report.stuckOrders());
        assertEquals(2, report.orders());
        assertEquals(1, report.invoices());
    }

    @Test
    void everyStockRowInvariantIsReportedWithItsOwnText() {
        inventory.rows.add(new StockView("P1", -1, 0, -1));     // onHand negative
        inventory.rows.add(new StockView("P2", 1, 2, -1));      // reserved above onHand
        inventory.rows.add(new StockView("P3", 0, -1, 1));      // reserved negative
        inventory.rows.add(new StockView("P4", 5, 0, 4));       // available is not onHand - reserved
        ConsistencyReport.Report report = build();
        assertFalse(report.consistent());
        List<String> v = report.violations();
        assertTrue(v.contains("product P1: onHand is negative (-1)"), v.toString());
        assertTrue(v.contains("product P2: reserved 2 exceeds onHand 1"), v.toString());
        assertTrue(v.contains("product P3: reserved is negative (-1)"), v.toString());
        assertTrue(v.contains("product P4: available 4 differs from onHand - reserved (5)"), v.toString());
    }

    @Test
    void reservedMustEqualTheQuantityHeldByConfirmedAndInvoicedOrders() {
        stock("P1", 5, 2);
        stock("P2", 1, 0);
        List<String> orphan = build().violations();
        assertEquals(List.of("product P1: reserved 2 but orders CONFIRMED or INVOICED hold 0"), orphan);

        order("ORD-000001", "CONFIRMED", "P1", 3);
        List<String> mismatch = build().violations();
        assertEquals(List.of("product P1: reserved 2 but orders CONFIRMED or INVOICED hold 3"), mismatch);
    }

    @Test
    void onHandMustEqualTheInitialStockMinusTheShippedQuantity() {
        freshStock();
        order("ORD-000001", "SHIPPED", "P1", 2);
        invoice("INV-000001", "ORD-000001");
        shipment("SHP-000001", "ORD-000001");
        ConsistencyReport.Report report = build();
        assertFalse(report.consistent());
        assertEquals(List.of("product P1: onHand 5 but initial stock 5 minus shipped quantity gives 3"), report.violations());
    }

    @Test
    void cancelledOrdersHoldNoStockAndMustHaveNoInvoiceOrShipment() {
        freshStock();
        order("ORD-000001", "CANCELLED", "P1", 2);
        assertTrue(build().consistent(), "a clean cancelled order is consistent");

        ordering.orders.clear();
        order("ORD-000001", "CANCELLED", "P1", 1);
        order("ORD-000002", "CANCELLED", "P1", 1);
        order("ORD-000003", "CANCELLED", "P1", 1);
        invoice("INV-000001", "ORD-000001");
        shipment("SHP-000001", "ORD-000002");
        invoice("INV-000002", "ORD-000003");
        shipment("SHP-000002", "ORD-000003");
        ConsistencyReport.Report report = build();
        assertFalse(report.consistent());
        assertEquals(List.of(
                "order ORD-000001: status CANCELLED but it has 1 invoice(s)",
                "order ORD-000002: status CANCELLED but it has 1 shipment(s)",
                "order ORD-000003: status CANCELLED but it has 1 invoice(s)",
                "order ORD-000003: status CANCELLED but it has 1 shipment(s)"), report.violations());
    }

    @Test
    void invoiceRulesNoDoubleInvoiceAndInvoicedOrShippedNeedsOne() {
        stock("P1", 5, 2);
        stock("P2", 0, 0);
        order("ORD-000001", "INVOICED", "P1", 1);
        invoice("INV-000001", "ORD-000001");
        invoice("INV-000002", "ORD-000001");               // second invoice for the same order
        order("ORD-000002", "SHIPPED", "P2", 1);           // shipped without an invoice
        shipment("SHP-000001", "ORD-000002");
        order("ORD-000003", "INVOICED", "P1", 1);          // invoiced without an invoice
        ConsistencyReport.Report report = build();
        assertEquals(List.of(
                "order ORD-000001: has 2 invoices",
                "order ORD-000002: status SHIPPED but it has no invoice",
                "order ORD-000003: status INVOICED but it has no invoice"), report.violations());
        assertEquals(2, report.invoices());
    }

    @Test
    void aShippedOrderNeedsExactlyOneShipment() {
        stock("P1", 3, 0);
        stock("P2", 1, 0);
        order("ORD-000001", "SHIPPED", "P1", 1);
        invoice("INV-000001", "ORD-000001");               // no shipment at all
        order("ORD-000002", "SHIPPED", "P1", 1);
        invoice("INV-000002", "ORD-000002");
        shipment("SHP-000001", "ORD-000002");
        shipment("SHP-000002", "ORD-000002");              // two shipments
        ConsistencyReport.Report report = build();
        assertEquals(List.of(
                "order ORD-000001: status SHIPPED but it has 0 shipments",
                "order ORD-000002: status SHIPPED but it has 2 shipments"), report.violations());
        assertEquals(2, report.shipments());
    }

    @Test
    void aMissingFixtureProductIsReportedAndTheDuplicateCountersComeFromTheFourModules() {
        stock("P1", 5, 0);
        billing.duplicates = 1;
        fulfilment.duplicates = 2;
        inventory.duplicates = 3;
        ordering.duplicates = 4;
        ConsistencyReport.Report report = build();
        assertEquals(List.of("product P2: missing from the stock list"), report.violations());
        assertEquals(List.of("billing", "fulfilment", "inventory", "ordering"),
                new ArrayList<>(report.duplicateEventsIgnored().keySet()));
        assertEquals(1L, report.duplicateEventsIgnored().get("billing").longValue());
        assertEquals(2L, report.duplicateEventsIgnored().get("fulfilment").longValue());
        assertEquals(3L, report.duplicateEventsIgnored().get("inventory").longValue());
        assertEquals(4L, report.duplicateEventsIgnored().get("ordering").longValue());
    }

    @Test
    void theReportSerialisesInTheFieldOrderOfTheContract() {
        freshStock();
        JsonNode json = ApiJson.parseObject(ApiJson.write(build()));
        assertEquals(List.of("consistent", "violations", "products", "orders", "invoices", "shipments", "stuckOrders",
                "duplicateEventsIgnored"), names(json));
        assertTrue(json.get("consistent").booleanValue());
        assertEquals(0, json.get("violations").size());
        assertEquals(List.of("productId", "onHand", "reserved", "available"), names(json.get("products").get(0)));
        assertEquals(List.of("billing", "fulfilment", "inventory", "ordering"), names(json.get("duplicateEventsIgnored")));
    }
}
