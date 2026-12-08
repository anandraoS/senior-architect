package com.senior.ordertown.baseline.service;

import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.InjectedFailureException;
import com.senior.ordertown.baseline.config.Timestamps;
import com.senior.ordertown.baseline.model.OrderLineRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;
import com.senior.ordertown.baseline.model.ProductRecord;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.InvoiceRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;
import com.senior.ordertown.baseline.repository.ProductRepository;
import com.senior.ordertown.baseline.repository.ShipmentRepository;

/**
 * Service (area order): places, reads and cancels orders. This is the centre of the tangle.
 *
 * <p>BASELINE FLAW 1 (reach-through): {@link #place} uses the {@link ProductRepository} (catalog area), the
 * {@link InventoryRepository} (inventory area), the {@link InvoiceRepository} (billing area) and the
 * {@link ShipmentRepository} (shipment area) DIRECTLY. Five areas' data are touched by one method of the order area. In the
 * modular app {@code ordering} may call only {@code CatalogApi} and {@code InventoryApi}, and the rule-checked boundary
 * forbids everything else.
 *
 * <p>BASELINE FLAW 2 (one synchronous chain, no events, no compensation): after the order is stored {@code CONFIRMED},
 * {@link BillingService#issueInvoice} and then {@link ShipmentService#ship} run inside the request, one after the other. If
 * either throws, the earlier steps are NOT undone and nothing is retried: the client sees 500 {@code order_failed} and the
 * order stays half applied. The modular app publishes {@code OrderConfirmed} and lets isolated subscribers react, so a failing
 * subscriber leaves a recorded FAILED delivery that can be redelivered, and the client still gets 201.
 *
 * <p>BASELINE FLAW 3 (cycles): {@link BillingService} calls back into {@link #markInvoiced}; {@link ShipmentService} calls
 * back into the {@link OrderRepository}; {@link InventoryService} reads the {@link OrderRepository}.
 */
@Service
public class OrderService {

    private static final int MAX_LINES = 5;
    private static final int MIN_QUANTITY = 1;
    private static final int MAX_QUANTITY = 100;

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final InvoiceRepository invoiceRepository;
    private final ShipmentRepository shipmentRepository;
    private final BillingService billingService;
    private final ShipmentService shipmentService;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param orderRepository     the order store
     * @param productRepository   the product store (BASELINE FLAW: another area's repository)
     * @param inventoryRepository the stock store (BASELINE FLAW: another area's repository)
     * @param invoiceRepository   the invoice store (BASELINE FLAW: another area's repository)
     * @param shipmentRepository  the shipment store (BASELINE FLAW: another area's repository)
     * @param billingService      the billing step of the chain
     * @param shipmentService     the shipment step of the chain
     * @param clock               the injected clock
     */
    public OrderService(OrderRepository orderRepository, ProductRepository productRepository,
                        InventoryRepository inventoryRepository, InvoiceRepository invoiceRepository,
                        ShipmentRepository shipmentRepository, BillingService billingService,
                        ShipmentService shipmentService, Clock clock) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.invoiceRepository = invoiceRepository;
        this.shipmentRepository = shipmentRepository;
        this.billingService = billingService;
        this.shipmentService = shipmentService;
        this.clock = clock;
    }

    /**
     * Places an order and runs the whole chain before returning. Check order: lines, quantities, product existence (line
     * order), stock (all or nothing).
     *
     * @param customerId a customer id that already matches the id pattern
     * @param lines      the requested lines (productId and quantity set; prices are filled in here, BASELINE FLAW: the
     *                   request objects are mutated and kept)
     * @return the stored order in the state the chain reached (normally SHIPPED)
     * @throws com.senior.ordertown.baseline.config.ApiException invalid_lines, invalid_quantity, product_not_found,
     *                                                           insufficient_stock, or 500 order_failed when the chain failed
     */
    public OrderRecord place(String customerId, List<OrderLineRecord> lines) {
        validateLines(lines);
        long total = 0;
        for (OrderLineRecord line : lines) {
            ProductRecord product = productRepository.find(line.getProductId()); // BASELINE FLAW: catalog repository
            if (product == null) {
                throw Errors.productNotFound();
            }
            line.setUnitPriceMinor(product.getPriceMinor());
            line.setLineTotalMinor(product.getPriceMinor() * line.getQuantity());
            total += line.getLineTotalMinor();
        }
        inventoryRepository.reserveAll(lines); // BASELINE FLAW: inventory repository, all or nothing
        OrderRecord order = new OrderRecord(orderRepository.nextId(), customerId, OrderStatus.CONFIRMED, lines, total,
                Timestamps.now(clock));
        orderRepository.save(order);
        try {
            if (invoiceRepository.findByOrder(order.getOrderId()) == null) { // BASELINE FLAW: billing repository
                billingService.issueInvoice(order);
            }
            if (shipmentRepository.findByOrder(order.getOrderId()) == null) { // BASELINE FLAW: shipment repository
                shipmentService.ship(order);
            }
        } catch (InjectedFailureException e) {
            // BASELINE FLAW: no compensation. The order is stored, the stock is reserved, and a later step failed.
            throw Errors.orderFailed();
        }
        return order;
    }

    /**
     * One order.
     *
     * @param orderId the order id as given in the path
     * @return the order
     * @throws com.senior.ordertown.baseline.config.ApiException 404 order_not_found (also for a malformed id)
     */
    public OrderRecord get(String orderId) {
        OrderRecord order = orderRepository.find(orderId);
        if (order == null) {
            throw Errors.orderNotFound();
        }
        return order;
    }

    /** All orders ordered by order id. */
    public List<OrderRecord> list() {
        return orderRepository.findAll();
    }

    /**
     * Cancels a CONFIRMED order and releases its stock.
     *
     * @param orderId the order id as given in the path
     * @return the cancelled order
     * @throws com.senior.ordertown.baseline.config.ApiException 404 order_not_found, 409 invalid_transition when the order
     *                                                           is not CONFIRMED
     */
    public OrderRecord cancel(String orderId) {
        OrderRecord order = get(orderId);
        synchronized (order) {
            if (order.getStatus() != OrderStatus.CONFIRMED) {
                throw Errors.invalidTransition();
            }
            inventoryRepository.release(order.getLines()); // BASELINE FLAW: inventory repository again
            order.setStatus(OrderStatus.CANCELLED);
        }
        return order;
    }

    /**
     * Moves an order from CONFIRMED to INVOICED. Called BACK by {@link BillingService} (BASELINE FLAW: the cycle).
     *
     * @param orderId the order id
     * @throws com.senior.ordertown.baseline.config.ApiException 404 order_not_found, 409 invalid_transition
     */
    public void markInvoiced(String orderId) {
        OrderRecord order = get(orderId);
        synchronized (order) {
            if (order.getStatus() != OrderStatus.CONFIRMED) {
                throw Errors.invalidTransition();
            }
            order.setStatus(OrderStatus.INVOICED);
        }
    }

    private static void validateLines(List<OrderLineRecord> lines) {
        if (lines.isEmpty() || lines.size() > MAX_LINES) {
            throw Errors.invalidLines();
        }
        Set<String> seen = new HashSet<>();
        for (OrderLineRecord line : lines) {
            if (!seen.add(line.getProductId())) {
                throw Errors.invalidLines();
            }
        }
        for (OrderLineRecord line : lines) {
            if (line.getQuantity() < MIN_QUANTITY || line.getQuantity() > MAX_QUANTITY) {
                throw Errors.invalidQuantity();
            }
        }
    }
}
