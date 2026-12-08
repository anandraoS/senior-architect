package com.senior.ordertown.inventory.internal.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.inventory.InventoryApi;
import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.inventory.internal.InventoryErrors;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Module internal (inventory web): {@code GET /api/v1/stock} and {@code GET /api/v1/stock/{productId}}.
 *
 * <p>Role: HTTP adapter of the inventory module; it uses {@link InventoryApi} only. An unknown or malformed product id
 * is 404 {@code product_not_found}.
 */
@RestController
@RequestMapping("/api/v1")
public class InventoryController {

    private final InventoryApi inventory;

    /**
     * Creates the controller.
     *
     * @param inventory the inventory module API
     */
    public InventoryController(InventoryApi inventory) {
        this.inventory = inventory;
    }

    /**
     * Stock of every product.
     *
     * @return 200 {@code {"stock":[...]}} ordered by product id
     */
    @GetMapping("/stock")
    public ResponseEntity<String> list() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (StockView stock : inventory.stockAll()) {
            items.add(stockJson(stock));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("stock", items);
        return ok(ApiJson.write(body));
    }

    /**
     * Stock of one product.
     *
     * @param productId the product id from the path
     * @return 200 with the stock object, or (through the exception handler) 404 {@code product_not_found}
     */
    @GetMapping("/stock/{productId}")
    public ResponseEntity<String> get(@PathVariable("productId") String productId) {
        StockView stock = inventory.stock(productId).orElseThrow(InventoryErrors::productNotFound);
        return ok(ApiJson.write(stockJson(stock)));
    }

    /** The contract shape of one stock entry: {@code productId, onHand, reserved, available}. */
    static Map<String, Object> stockJson(StockView stock) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("productId", stock.productId());
        json.put("onHand", stock.onHand());
        json.put("reserved", stock.reserved());
        json.put("available", stock.available());
        return json;
    }

    private static ResponseEntity<String> ok(String json) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(json);
    }
}
