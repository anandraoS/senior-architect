package com.senior.ordertown.ordering.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.ordertown.catalog.CatalogApi;
import com.senior.ordertown.catalog.ProductView;
import com.senior.ordertown.inventory.InventoryApi;
import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.ordering.PlaceOrderCommand;
import com.senior.ordertown.shared.DomainEvent;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit test (no Spring) of {@link OrderService} with hand-written fakes of the two allowed module APIs and of the
 * event publisher: check order, ids, prices, what is stored, what is published, and the "current view after delivery".
 */
class OrderServicePlainTest {

    /** Catalog fake: P1 25000, P2 120000. */
    private static final class FakeCatalog implements CatalogApi {
        private final Map<String, ProductView> products = new LinkedHashMap<>();

        FakeCatalog() {
            products.put("P1", new ProductView("P1", "Notebook", 25_000L));
            products.put("P2", new ProductView("P2", "Desk Lamp", 120_000L));
        }

        @Override
        public List<ProductView> list() {
            return List.copyOf(products.values());
        }

        @Override
        public Optional<ProductView> find(String productId) {
            return Optional.ofNullable(products.get(productId));
        }
    }

    /** Inventory fake: all-or-nothing in line order, records each successful reservation. */
    private static final class FakeInventory implements InventoryApi {
        private final Map<String, Integer> available = new HashMap<>();
        private final List<String> reservedOrders = new ArrayList<>();
        private final List<List<StockLine>> reservedLines = new ArrayList<>();
        private int calls;
        private long ignored;

        FakeInventory() {
            available.put("P1", 5);
            available.put("P2", 1);
        }

        @Override
        public List<StockView> stockAll() {
            return List.of();
        }

        @Override
        public Optional<StockView> stock(String productId) {
            return Optional.empty();
        }

        @Override
        public void reserve(String orderId, List<StockLine> lines) {
            calls++;
            for (StockLine line : lines) {
                int have = available.getOrDefault(line.productId(), 0);
                if (line.quantity() > have) {
                    throw new DomainException(ErrorKind.UNPROCESSABLE, "insufficient_stock", "no stock for " + line.productId());
                }
            }
            for (StockLine line : lines) {
                available.merge(line.productId(), -line.quantity(), Integer::sum);
            }
            reservedOrders.add(orderId);
            reservedLines.add(List.copyOf(lines));
        }

        @Override
        public long duplicateEventsIgnored() {
            return ignored;
        }
    }

    /** Publisher fake: records events and may run a hook, standing in for synchronous subscribers. */
    private static final class RecordingPublisher implements EventPublisher {
        private final List<DomainEvent> events = new ArrayList<>();
        private Consumer<DomainEvent> hook = event -> { };

        @Override
        public void publish(DomainEvent event) {
            events.add(event);
            hook.accept(event);
        }
    }

    private FakeCatalog catalog;
    private FakeInventory inventory;
    private RecordingPublisher publisher;
    private OrderIdSequence ids;
    private InMemoryOrderStore store;
    private OrderService service;

    @BeforeEach
    void setUp() {
        catalog = new FakeCatalog();
        inventory = new FakeInventory();
        publisher = new RecordingPublisher();
        ids = new OrderIdSequence();
        store = new InMemoryOrderStore();
        Clock clock = Clock.fixed(Instant.parse("2026-03-04T05:06:07.891Z"), ZoneOffset.UTC);
        service = new OrderService(catalog, inventory, publisher, ids, store, clock);
    }

    private static PlaceOrderCommand command(StockLine... lines) {
        return new PlaceOrderCommand("C-100", List.of(lines));
    }

    private static DomainException failure(Runnable action) {
        return assertThrows(DomainException.class, action::run);
    }

    @Test
    void standardOrderIsPricedStoredAndConfirmed() {
        OrderView view = service.place(command(new StockLine("P1", 2)));
        assertEquals("ORD-000001", view.orderId());
        assertEquals("C-100", view.customerId());
        assertEquals("CONFIRMED", view.status());
        assertEquals(1, view.lines().size());
        assertEquals(25_000L, view.lines().get(0).unitPriceMinor());
        assertEquals(50_000L, view.lines().get(0).lineTotalMinor());
        assertEquals(50_000L, view.totalMinor());
        assertEquals("2026-03-04T05:06:07Z", view.createdAt(), "truncated to seconds, ISO instant");
        assertEquals(view, service.find("ORD-000001").orElseThrow());
    }

    @Test
    void totalIsTheSumOfLineTotalsWithoutTax() {
        OrderView view = service.place(command(new StockLine("P1", 2), new StockLine("P2", 1)));
        assertEquals(170_000L, view.totalMinor());
        assertEquals(2, view.lines().size());
        assertEquals("P1", view.lines().get(0).productId());
        assertEquals("P2", view.lines().get(1).productId());
    }

    @Test
    void placePublishesOrderConfirmedWithLinesAndSubtotal() {
        service.place(command(new StockLine("P1", 2)));
        assertEquals(1, publisher.events.size());
        OrderConfirmed event = assertInstanceOf(OrderConfirmed.class, publisher.events.get(0));
        assertEquals("ORD-000001", event.orderId());
        assertEquals("C-100", event.customerId());
        assertEquals(List.of(new StockLine("P1", 2)), event.lines());
        assertEquals(50_000L, event.subtotalMinor());
    }

    @Test
    void placeReservesWithTheNewOrderIdAndTheSameLines() {
        service.place(command(new StockLine("P1", 2), new StockLine("P2", 1)));
        assertEquals(List.of("ORD-000001"), inventory.reservedOrders);
        assertEquals(List.of(new StockLine("P1", 2), new StockLine("P2", 1)), inventory.reservedLines.get(0));
    }

    @Test
    void placeReturnsTheCurrentViewAfterSynchronousDelivery() {
        publisher.hook = event -> {
            store.moveTo(event.orderId(), OrderStatus.INVOICED);
            store.moveTo(event.orderId(), OrderStatus.SHIPPED);
        };
        OrderView view = service.place(command(new StockLine("P1", 2)));
        assertEquals("SHIPPED", view.status(), "the view is read after publish returned, not before");
    }

    @Test
    void idsCountUpAcrossOrders() {
        assertEquals("ORD-000001", service.place(command(new StockLine("P1", 1))).orderId());
        assertEquals("ORD-000002", service.place(command(new StockLine("P1", 1))).orderId());
        assertEquals(List.of("ORD-000001", "ORD-000002"), service.list().stream().map(OrderView::orderId).toList());
    }

    @Test
    void emptyLinesAreInvalidLinesAndNothingHappens() {
        DomainException e = failure(() -> service.place(new PlaceOrderCommand("C-100", List.of())));
        assertEquals("invalid_lines", e.code());
        assertEquals(ErrorKind.UNPROCESSABLE, e.kind());
        assertEquals(0, inventory.calls);
        assertTrue(publisher.events.isEmpty());
        assertTrue(service.list().isEmpty());
    }

    @Test
    void moreThanFiveLinesAreInvalidLines() {
        List<StockLine> six = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            six.add(new StockLine("P" + i, 1));
        }
        assertEquals("invalid_lines", failure(() -> service.place(new PlaceOrderCommand("C-100", six))).code());
    }

    @Test
    void fiveDistinctLinesPassTheLineCountCheck() {
        // five lines are legal; the unknown product P3 is then found by the catalog step, proving the count check passed
        DomainException e = failure(() -> service.place(command(new StockLine("P1", 1), new StockLine("P2", 1),
                new StockLine("P3", 1), new StockLine("P4", 1), new StockLine("P5", 1))));
        assertEquals("product_not_found", e.code());
    }

    @Test
    void sameProductTwiceIsInvalidLines() {
        DomainException e = failure(() -> service.place(command(new StockLine("P1", 1), new StockLine("P1", 2))));
        assertEquals("invalid_lines", e.code());
    }

    @Test
    void invalidLinesIsCheckedBeforeInvalidQuantity() {
        // duplicate product AND a bad quantity: the lines rule wins
        DomainException e = failure(() -> service.place(command(new StockLine("P1", 0), new StockLine("P1", 500))));
        assertEquals("invalid_lines", e.code());
    }

    @Test
    void quantityOutsideOneToHundredIsInvalidQuantityAndTheFirstBadLineDecides() {
        DomainException low = failure(() -> service.place(command(new StockLine("P1", 0))));
        assertEquals("invalid_quantity", low.code());
        DomainException high = failure(() -> service.place(command(new StockLine("P1", 101))));
        assertEquals("invalid_quantity", high.code());
        DomainException first = failure(() -> service.place(command(new StockLine("P1", 1), new StockLine("P2", 0),
                new StockLine("P9", 500))));
        assertEquals("invalid_quantity", first.code());
        assertTrue(first.getMessage().contains("P2"), "the first bad line is named: " + first.getMessage());
    }

    @Test
    void quantityBoundariesOneAndHundredAreAccepted() {
        inventory.available.put("P1", 1000);
        assertEquals("CONFIRMED", service.place(command(new StockLine("P1", 1))).status());
        assertEquals("CONFIRMED", service.place(command(new StockLine("P1", 100))).status());
    }

    @Test
    void invalidQuantityIsCheckedBeforeProductExistence() {
        DomainException e = failure(() -> service.place(command(new StockLine("P9", 1), new StockLine("P1", 0))));
        assertEquals("invalid_quantity", e.code());
    }

    @Test
    void firstUnknownProductInLineOrderIsReportedAndNothingIsReserved() {
        DomainException e = failure(() -> service.place(command(new StockLine("P1", 1), new StockLine("P8", 1),
                new StockLine("P9", 1))));
        assertEquals("product_not_found", e.code());
        assertEquals(ErrorKind.NOT_FOUND, e.kind());
        assertTrue(e.getMessage().contains("P8"), e.getMessage());
        assertEquals(0, inventory.calls);
        assertTrue(publisher.events.isEmpty());
    }

    @Test
    void insufficientStockNamesTheFirstFailingLineAndStoresAndPublishesNothing() {
        DomainException e = failure(() -> service.place(command(new StockLine("P1", 1), new StockLine("P2", 5))));
        assertEquals("insufficient_stock", e.code());
        assertEquals(ErrorKind.UNPROCESSABLE, e.kind());
        assertTrue(e.getMessage().contains("P2"), e.getMessage());
        assertTrue(service.list().isEmpty(), "no order is stored");
        assertTrue(publisher.events.isEmpty(), "no event is published");
        assertEquals(5, inventory.available.get("P1"), "all or nothing: the first line was not reserved either");
    }

    @Test
    void aRejectedOrderMayBurnAnIdButNeverReusesOne() {
        failure(() -> service.place(command(new StockLine("P2", 5))));
        OrderView next = service.place(command(new StockLine("P1", 1)));
        assertEquals("ORD-000002", next.orderId());
    }

    @Test
    void cancelOfAConfirmedOrderPublishesOrderCancelledWithLinesAndReturnsCancelled() {
        service.place(command(new StockLine("P1", 2), new StockLine("P2", 1)));
        OrderView cancelled = service.cancel("ORD-000001");
        assertEquals("CANCELLED", cancelled.status());
        assertEquals(2, publisher.events.size());
        OrderCancelled event = assertInstanceOf(OrderCancelled.class, publisher.events.get(1));
        assertEquals("ORD-000001", event.orderId());
        assertEquals(List.of(new StockLine("P1", 2), new StockLine("P2", 1)), event.lines());
        assertEquals("CANCELLED", service.find("ORD-000001").orElseThrow().status());
    }

    @Test
    void cancelOfAnUnknownOrderIsNotFound() {
        DomainException e = failure(() -> service.cancel("ORD-000404"));
        assertEquals("order_not_found", e.code());
        assertEquals(ErrorKind.NOT_FOUND, e.kind());
        assertTrue(publisher.events.isEmpty());
    }

    @Test
    void cancelOfAnInvoicedOrderIsAConflictAndPublishesNothing() {
        service.place(command(new StockLine("P1", 1)));
        store.moveTo("ORD-000001", OrderStatus.INVOICED);
        int before = publisher.events.size();
        DomainException e = failure(() -> service.cancel("ORD-000001"));
        assertEquals("invalid_transition", e.code());
        assertEquals(ErrorKind.CONFLICT, e.kind());
        assertEquals(before, publisher.events.size());
    }

    @Test
    void cancelTwiceIsAConflictTheSecondTime() {
        service.place(command(new StockLine("P1", 1)));
        service.cancel("ORD-000001");
        int before = publisher.events.size();
        DomainException e = failure(() -> service.cancel("ORD-000001"));
        assertEquals("invalid_transition", e.code());
        assertEquals(before, publisher.events.size(), "OrderCancelled is published once");
    }

    @Test
    void duplicateEventsIgnoredReflectsTheStoreCounter() {
        assertEquals(0, service.duplicateEventsIgnored());
        store.recordDuplicateIgnored();
        assertEquals(1, service.duplicateEventsIgnored());
        assertTrue(service.find("ORD-000404").isEmpty());
    }
}
