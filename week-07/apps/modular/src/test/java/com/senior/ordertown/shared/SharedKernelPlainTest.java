package com.senior.ordertown.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Plain test (no Spring) of the shared kernel: the exception, the envelope, the sealed events and the fixture.
 * GENERATED / NOT EXECUTED.
 */
class SharedKernelPlainTest {

    private static String describe(DomainEvent event) {
        // exhaustive switch over the sealed interface: adding a fifth event makes this test class stop compiling
        return switch (event) {
            case OrderConfirmed e -> "confirmed " + e.orderId() + " " + e.subtotalMinor();
            case OrderCancelled e -> "cancelled " + e.orderId();
            case InvoiceIssued e -> "invoiced " + e.orderId() + " " + e.invoiceId();
            case OrderShipped e -> "shipped " + e.orderId() + " " + e.trackingCode();
        };
    }

    @Test
    void domainExceptionCarriesKindCodeAndMessageAndRejectsNulls() {
        DomainException e = new DomainException(ErrorKind.UNPROCESSABLE, "insufficient_stock", "not enough P1");
        assertEquals(ErrorKind.UNPROCESSABLE, e.kind());
        assertEquals("insufficient_stock", e.code());
        assertEquals("not enough P1", e.getMessage());
        assertEquals(4, ErrorKind.values().length);
        assertThrows(NullPointerException.class, () -> new DomainException(null, "x", "m"));
        assertThrows(NullPointerException.class, () -> new DomainException(ErrorKind.INVALID, null, "m"));
    }

    @Test
    void envelopeTypeIsThePayloadSimpleNameForAllFourEvents() {
        List<StockLine> lines = List.of(new StockLine("P1", 2));
        DomainEvent[] events = {
            new OrderConfirmed("ORD-000001", "C-100", lines, 50000L),
            new OrderCancelled("ORD-000001", lines),
            new InvoiceIssued("ORD-000001", "INV-000001", 59000L),
            new OrderShipped("ORD-000001", "SHP-000001", "TRK-000001", lines)
        };
        String[] types = {"OrderConfirmed", "OrderCancelled", "InvoiceIssued", "OrderShipped"};
        String[] described = {"confirmed ORD-000001 50000", "cancelled ORD-000001", "invoiced ORD-000001 INV-000001",
            "shipped ORD-000001 TRK-000001"};
        for (int i = 0; i < events.length; i++) {
            EventEnvelope envelope = new EventEnvelope("EVT-00000" + (i + 1), Instant.EPOCH, events[i]);
            assertEquals(types[i], envelope.type());
            assertEquals("ORD-000001", events[i].orderId());
            assertEquals(described[i], describe(events[i]));
            assertSame(events[i], envelope.payload());
        }
        assertThrows(NullPointerException.class, () -> new EventEnvelope(null, Instant.EPOCH, events[0]));
        assertThrows(NullPointerException.class, () -> new EventEnvelope("EVT-000001", null, events[0]));
        assertThrows(NullPointerException.class, () -> new EventEnvelope("EVT-000001", Instant.EPOCH, null));
    }

    @Test
    void eventsCopyTheirLinesSoALoggedEventCannotChange() {
        List<StockLine> source = new ArrayList<>();
        source.add(new StockLine("P1", 2));
        OrderConfirmed confirmed = new OrderConfirmed("ORD-000001", "C-100", source, 50000L);
        OrderCancelled cancelled = new OrderCancelled("ORD-000001", source);
        OrderShipped shipped = new OrderShipped("ORD-000001", "SHP-000001", "TRK-000001", source);
        source.add(new StockLine("P2", 1));
        assertEquals(1, confirmed.lines().size());
        assertEquals(1, cancelled.lines().size());
        assertEquals(1, shipped.lines().size());
        assertThrows(UnsupportedOperationException.class, () -> confirmed.lines().add(new StockLine("P2", 1)));
        assertEquals(new StockLine("P1", 2), confirmed.lines().get(0));
    }

    @Test
    void fixtureHasTheTwoProductsInOrderAndIsUnmodifiable() {
        assertEquals("INR", Fixture.CURRENCY);
        assertEquals(List.of("P1", "P2"), new ArrayList<>(Fixture.INITIAL_STOCK.keySet()));
        assertEquals(5, Fixture.INITIAL_STOCK.get("P1").intValue());
        assertEquals(1, Fixture.INITIAL_STOCK.get("P2").intValue());
        assertThrows(UnsupportedOperationException.class, () -> Fixture.INITIAL_STOCK.put("P3", 1));
    }

    @Test
    void stockLineIsAValueRecord() {
        assertEquals(new StockLine("P1", 2), new StockLine("P1", 2));
        assertEquals("P1", new StockLine("P1", 2).productId());
        assertEquals(2, new StockLine("P1", 2).quantity());
    }
}
