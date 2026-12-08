package com.senior.ordertown.inventory.internal.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.inventory.StockView;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Plain unit test (no Spring context) of the stock response shape and its field order.
 */
class InventoryControllerPlainTest {

    @Test
    void stockJsonKeepsTheContractFieldOrder() {
        assertEquals("{\"productId\":\"P1\",\"onHand\":5,\"reserved\":2,\"available\":3}",
                ApiJson.write(InventoryController.stockJson(new StockView("P1", 5, 2, 3))));
    }
}
