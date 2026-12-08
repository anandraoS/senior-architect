package com.senior.ordertown.baseline.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.model.OrderLineRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.model.OrderStatus;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;

/**
 * Service (area inventory): reads stock for the web layer and can recompute what SHOULD be reserved or shipped from the
 * orders.
 *
 * <p>BASELINE FLAW: {@code InventoryService} reads the {@link OrderRepository} (the inventory area depends on the order
 * area), while {@code OrderService} writes to the {@link InventoryRepository} (the order area depends on the inventory
 * area): a dependency cycle between two areas. The modular app breaks it: {@code ordering} may call {@code InventoryApi};
 * {@code inventory} never looks at orders and instead reacts to {@code OrderShipped} and {@code OrderCancelled} events.
 */
@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;

    /**
     * Creates the service.
     *
     * @param inventoryRepository the stock store
     * @param orderRepository     the order store (BASELINE FLAW: another area's repository)
     */
    public InventoryService(InventoryRepository inventoryRepository, OrderRepository orderRepository) {
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
    }

    /** All stock records ordered by product id. */
    public List<InventoryRecord> listStock() {
        return inventoryRepository.findAll();
    }

    /**
     * Stock of one product.
     *
     * @param productId the product id as given in the path
     * @return the stock record
     * @throws com.senior.ordertown.baseline.config.ApiException 404 product_not_found
     */
    public InventoryRecord getStock(String productId) {
        InventoryRecord record = inventoryRepository.find(productId);
        if (record == null) {
            throw Errors.productNotFound();
        }
        return record;
    }

    /**
     * The quantity of a product in orders that are {@code CONFIRMED} or {@code INVOICED}: what {@code reserved} must equal.
     *
     * @param productId the product id
     * @return the quantity
     */
    public int reservedAccordingToOrders(String productId) {
        return sumQuantity(productId, OrderStatus.CONFIRMED, OrderStatus.INVOICED);
    }

    /**
     * The quantity of a product in orders that are {@code SHIPPED}: what has left the warehouse.
     *
     * @param productId the product id
     * @return the quantity
     */
    public int shippedAccordingToOrders(String productId) {
        return sumQuantity(productId, OrderStatus.SHIPPED, OrderStatus.SHIPPED);
    }

    private int sumQuantity(String productId, OrderStatus first, OrderStatus second) {
        int sum = 0;
        for (OrderRecord order : orderRepository.findAll()) {
            OrderStatus status = order.getStatus();
            if (status != first && status != second) {
                continue;
            }
            for (OrderLineRecord line : order.getLines()) {
                if (line.getProductId().equals(productId)) {
                    sum += line.getQuantity();
                }
            }
        }
        return sum;
    }
}
