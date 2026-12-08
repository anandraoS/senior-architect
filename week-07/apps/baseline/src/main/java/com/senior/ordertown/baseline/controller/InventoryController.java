package com.senior.ordertown.baseline.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.model.InventoryRecord;
import com.senior.ordertown.baseline.service.InventoryService;

/**
 * Controller (area inventory): {@code GET /api/v1/stock} and {@code GET /api/v1/stock/{productId}}.
 *
 * <p>BASELINE FLAW: it serializes the live {@link InventoryRecord} that the order and shipment services change, so a client
 * can read a value in the middle of a half-finished call chain; the modular app serves immutable {@code StockView}
 * snapshots taken under the inventory lock.
 */
@RestController
@RequestMapping("/api/v1")
public class InventoryController {

    private final InventoryService inventoryService;

    /**
     * Creates the controller.
     *
     * @param inventoryService the inventory service
     */
    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    /** Stock of every product ordered by product id. */
    @GetMapping("/stock")
    public ResponseEntity<String> list() {
        List<Object> views = new ArrayList<>();
        for (InventoryRecord record : inventoryService.listStock()) {
            views.add(record.toView());
        }
        return ApiResponses.ok(ApiResponses.field("stock", views));
    }

    /**
     * Stock of one product.
     *
     * @param productId the product id
     * @return 200 with the stock, or 404 product_not_found
     */
    @GetMapping("/stock/{productId}")
    public ResponseEntity<String> get(@PathVariable("productId") String productId) {
        return ApiResponses.ok(inventoryService.getStock(productId).toView());
    }
}
