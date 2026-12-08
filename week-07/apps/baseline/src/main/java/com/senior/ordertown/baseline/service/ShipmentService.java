package com.senior.ordertown.baseline.service;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.FailureSwitch;
import com.senior.ordertown.baseline.config.Timestamps;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;
import com.senior.ordertown.baseline.model.ShipmentRecord;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;
import com.senior.ordertown.baseline.repository.ShipmentRepository;

/**
 * Service (area shipment): creates the simulated shipment and reads shipments for the web layer.
 *
 * <p>BASELINE FLAW 1 (cycle and reach-through): {@link #ship} is called by {@code OrderService.place}, and then it reaches
 * into two other areas' repositories itself: the {@link InventoryRepository} to commit the stock, and the
 * {@link OrderRepository} to set the order to {@code SHIPPED}. One method changes three areas' data. In the modular app the
 * fulfilment module only ships (behind {@code FulfilmentPort}) and publishes {@code OrderShipped}; the inventory and ordering
 * modules apply their own part.
 *
 * <p>BASELINE FLAW 2 (no isolation, no compensation): while {@code fulfilment} is armed in the lab this method throws after
 * the invoice exists. The client gets 500 {@code order_failed}; the order stays {@code INVOICED}, stock stays reserved, and
 * cancel is rejected because only a CONFIRMED order can be cancelled. The modular app leaves the same order {@code INVOICED}
 * but with a recorded FAILED delivery that the lab redelivers later.
 */
@Service
public class ShipmentService {

    private static final String CARRIER = "SIMPOST";

    private final ShipmentRepository shipmentRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final FailureSwitch failureSwitch;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param shipmentRepository  the shipment store
     * @param inventoryRepository the stock store (BASELINE FLAW: another area's repository)
     * @param orderRepository     the order store (BASELINE FLAW: another area's repository)
     * @param failureSwitch       the lab failure switch
     * @param clock               the injected clock
     */
    public ShipmentService(ShipmentRepository shipmentRepository, InventoryRepository inventoryRepository,
                           OrderRepository orderRepository, FailureSwitch failureSwitch, Clock clock) {
        this.shipmentRepository = shipmentRepository;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
        this.failureSwitch = failureSwitch;
        this.clock = clock;
    }

    /**
     * Ships an order: stores the shipment, commits the stock, sets the order to SHIPPED.
     *
     * @param order the stored order (the same shared object the order service holds)
     * @return the new shipment
     * @throws com.senior.ordertown.baseline.config.InjectedFailureException while {@code fulfilment} is armed
     */
    public ShipmentRecord ship(OrderRecord order) {
        failureSwitch.failIfArmed(FailureSwitch.FULFILMENT);
        String shipmentId = shipmentRepository.nextId();
        String trackingCode = "TRK-" + shipmentId.substring("SHP-".length());
        ShipmentRecord shipment = new ShipmentRecord(shipmentId, order.getOrderId(), CARRIER, trackingCode, "SHIPPED",
                Timestamps.now(clock));
        shipmentRepository.save(shipment);
        inventoryRepository.commit(order.getLines()); // BASELINE FLAW: stock changed from the shipment area
        OrderRecord stored = orderRepository.find(order.getOrderId());
        stored.setStatus(OrderStatus.SHIPPED); // BASELINE FLAW: order state changed from the shipment area, no check
        return shipment;
    }

    /** All shipments ordered by shipment id. */
    public List<ShipmentRecord> list() {
        return shipmentRepository.findAll();
    }

    /**
     * The shipment of an order.
     *
     * @param orderId the order id as given in the path
     * @return the shipment
     * @throws com.senior.ordertown.baseline.config.ApiException 404 shipment_not_found
     */
    public ShipmentRecord getByOrder(String orderId) {
        ShipmentRecord shipment = shipmentRepository.findByOrder(orderId);
        if (shipment == null) {
            throw Errors.shipmentNotFound();
        }
        return shipment;
    }
}
