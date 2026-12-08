package com.senior.ordertown.catalog.internal.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.catalog.ProductView;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Plain unit test (no Spring context) of the product response shape and its field order.
 */
class CatalogControllerPlainTest {

    @Test
    void productJsonKeepsTheContractFieldOrderAndAddsTheCurrency() {
        assertEquals("{\"id\":\"P1\",\"name\":\"Notebook\",\"priceMinor\":25000,\"currency\":\"INR\"}",
                ApiJson.write(CatalogController.productJson(new ProductView("P1", "Notebook", 25_000L))));
    }
}
