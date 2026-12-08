package com.senior.ordertown.ordering.internal;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.senior.ordertown.catalog.CatalogApi;
import com.senior.ordertown.catalog.ProductView;
import com.senior.ordertown.inventory.InventoryApi;
import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.ordering.OrderingApi;
import com.senior.ordertown.ordering.PlaceOrderCommand;
import com.senior.ordertown.shared.EventPublisher;
import com.senior.ordertown.shared.OrderCancelled;
import com.senior.ordertown.shared.OrderConfirmed;
import com.senior.ordertown.shared.StockLine;

/**
 * Module internal (ordering): the application service behind {@link OrderingApi}.
 *
 * <p>Role: orchestrates an order. It is the only class that may call other modules, and only through the two allowed
 * synchronous edges: {@link CatalogApi} (product and price) and {@link InventoryApi} (reservation). Everything that
 * happens after the order is confirmed (invoice, shipment, stock commit) is reached through
 * {@link EventPublisher}, never by a call.
 *
 * <p>{@code place} order of work, which is also the order of the contract's error checks after the JSON shape:
 * <ol>
 *   <li>{@code invalid_lines} (none, more than 5, a null line, the same product twice);</li>
 *   <li>{@code invalid_quantity} (the first line outside 1..100 decides);</li>
 *   <li>{@code product_not_found} (the first unknown product in line order);</li>
 *   <li>draw the order id, then reserve stock (all or nothing; {@code insufficient_stock} names the first failing
 *       line; a failed reservation stores and publishes nothing, but the id is burned);</li>
 *   <li>store the order as CONFIRMED and publish {@code OrderConfirmed};</li>
 *   <li>re-read the order and return THAT view: the bus delivers synchronously, so by now the order may already be
 *       INVOICED or SHIPPED (or still CONFIRMED when a subscriber failed).</li>
 * </ol>
 */
@Service
public class OrderService implements OrderingApi {

    static final int MAX_LINES = 5;
    static final int MIN_QUANTITY = 1;
    static final int MAX_QUANTITY = 100;

    private final CatalogApi catalog;
    private final InventoryApi inventory;
    private final EventPublisher publisher;
    private final OrderIdSequence ids;
    private final InMemoryOrderStore store;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param catalog   the catalog module API
     * @param inventory the inventory module API
     * @param publisher the event publisher port of the shared kernel
     * @param ids       the order id sequence
     * @param store     the module's order store
     * @param clock     the injected clock (UTC timestamps, seconds)
     */
    public OrderService(CatalogApi catalog, InventoryApi inventory, EventPublisher publisher,
                        OrderIdSequence ids, InMemoryOrderStore store, Clock clock) {
        this.catalog = catalog;
        this.inventory = inventory;
        this.publisher = publisher;
        this.ids = ids;
        this.store = store;
        this.clock = clock;
    }

    @Override
    public OrderView place(PlaceOrderCommand command) {
        Objects.requireNonNull(command, "command");
        List<StockLine> lines = validateLines(command.lines());
        List<OrderLineView> priced = priceLines(lines);

        String orderId = ids.next();
        // Build (and thereby validate) the aggregate BEFORE reserving, so that no failure after the reservation can
        // leave stock held for an order that was never stored.
        Order order = Order.confirmed(orderId, command.customerId(), priced, createdAt());
        inventory.reserve(orderId, lines);
        store.add(order);
        publisher.publish(new OrderConfirmed(orderId, command.customerId(), lines, order.totalMinor()));

        // Read again: synchronous delivery may have moved the order on (INVOICED, SHIPPED) before publish returned.
        return store.find(orderId)
                .orElseThrow(() -> new IllegalStateException("order vanished after publish: " + orderId));
    }

    @Override
    public Optional<OrderView> find(String orderId) {
        return store.find(orderId);
    }

    @Override
    public List<OrderView> list() {
        return store.list();
    }

    @Override
    public OrderView cancel(String orderId) {
        InMemoryOrderStore.Move move = store.moveTo(orderId, OrderStatus.CANCELLED);
        switch (move.outcome()) {
            case UNKNOWN_ORDER -> throw OrderErrors.orderNotFound();
            case REJECTED -> throw OrderErrors.cannotCancel(orderId, move.view().status());
            case APPLIED -> publisher.publish(new OrderCancelled(orderId, move.stockLines()));
        }
        return store.find(orderId)
                .orElseThrow(() -> new IllegalStateException("order vanished after publish: " + orderId));
    }

    @Override
    public long duplicateEventsIgnored() {
        return store.duplicateEventsIgnored();
    }

    private static List<StockLine> validateLines(List<StockLine> lines) {
        if (lines == null || lines.isEmpty()) {
            throw OrderErrors.invalidLines("an order needs at least one line");
        }
        if (lines.size() > MAX_LINES) {
            throw OrderErrors.invalidLines("an order has at most " + MAX_LINES + " lines");
        }
        Set<String> seen = new HashSet<>();
        for (StockLine line : lines) {
            if (line == null || line.productId() == null) {
                throw OrderErrors.invalidLines("a line needs a product id");
            }
            if (!seen.add(line.productId())) {
                throw OrderErrors.invalidLines("product " + line.productId() + " appears more than once");
            }
        }
        for (StockLine line : lines) {
            if (line.quantity() < MIN_QUANTITY || line.quantity() > MAX_QUANTITY) {
                throw OrderErrors.invalidQuantity(line.productId(), line.quantity());
            }
        }
        return List.copyOf(lines);
    }

    private List<OrderLineView> priceLines(List<StockLine> lines) {
        List<OrderLineView> priced = new ArrayList<>();
        for (StockLine line : lines) {
            ProductView product = catalog.find(line.productId())
                    .orElseThrow(() -> OrderErrors.unknownProduct(line.productId()));
            priced.add(Order.line(line.productId(), line.quantity(), product.priceMinor()));
        }
        return priced;
    }

    private String createdAt() {
        return DateTimeFormatter.ISO_INSTANT.format(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }
}
