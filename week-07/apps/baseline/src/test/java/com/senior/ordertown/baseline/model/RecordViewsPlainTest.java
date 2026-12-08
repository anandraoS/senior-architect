package com.senior.ordertown.baseline.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.baseline.TangleFixture;
import com.senior.ordertown.baseline.config.JsonSupport;

/**
 * Plain test (no Spring context) of the JSON shapes that the shared mutable records produce through {@code toView()}: the
 * field ORDER is part of the contract (not alphabetical). The records have no collaborators, so these tests are truly
 * isolated, in contrast with the service tests.
 */
class RecordViewsPlainTest {

    private static List<String> keys(Map<String, Object> view) {
        return new ArrayList<>(view.keySet());
    }

    @Test
    void orderAndLineViewsKeepTheContractFieldOrder() {
        List<OrderLineRecord> lines = TangleFixture.lines("P1", 2);
        lines.get(0).setUnitPriceMinor(25000L);
        lines.get(0).setLineTotalMinor(50000L);
        OrderRecord order = new OrderRecord("ORD-000001", "C-100", OrderStatus.CONFIRMED, lines, 50000L,
                "2026-01-15T10:00:00Z");

        assertEquals(List.of("orderId", "customerId", "status", "lines", "totalMinor", "currency", "createdAt"),
                keys(order.toView()));
        assertEquals(List.of("productId", "quantity", "unitPriceMinor", "lineTotalMinor"), keys(lines.get(0).toView()));
        assertEquals("{\"productId\":\"P1\",\"quantity\":2,\"unitPriceMinor\":25000,\"lineTotalMinor\":50000}",
                JsonSupport.write(lines.get(0).toView()));
    }

    @Test
    void invoiceShipmentProductAndStockViewsKeepTheContractFieldOrder() {
        InvoiceRecord invoice = new InvoiceRecord("INV-000001", "ORD-000001", 50000L, 9000L, 59000L, "INR",
                "2026-01-15T10:00:00Z");
        ShipmentRecord shipment = new ShipmentRecord("SHP-000001", "ORD-000001", "SIMPOST", "TRK-000001", "SHIPPED",
                "2026-01-15T10:00:00Z");
        ProductRecord product = new ProductRecord("P1", "Notebook", 25000L);
        InventoryRecord stock = new InventoryRecord("P1", 5);
        stock.setReserved(2);

        assertEquals(List.of("invoiceId", "orderId", "subtotalMinor", "taxMinor", "totalMinor", "currency", "issuedAt"),
                keys(invoice.toView()));
        assertEquals(List.of("shipmentId", "orderId", "carrier", "trackingCode", "status", "shippedAt"),
                keys(shipment.toView()));
        assertEquals(List.of("id", "name", "priceMinor", "currency"), keys(product.toView()));
        assertEquals(List.of("productId", "onHand", "reserved", "available"), keys(stock.toView()));
        assertEquals(3, stock.toView().get("available"));
    }
}
