package com.senior.phonerush.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.service.InventoryService;

/** Inventory reconciliation view. Contains no personal data and no secrets, so it needs no token. */
@RestController
public class InventoryController {

    private final InventoryService inventory;

    public InventoryController(InventoryService inventory) {
        this.inventory = inventory;
    }

    @GetMapping("/inventory/{sku}")
    public StockView get(@PathVariable String sku) {
        return inventory.view(Ids.sku(sku));
    }
}
