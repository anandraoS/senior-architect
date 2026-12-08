package com.senior.ordertown.ordering.internal.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Plain unit test (no Spring context) of the order response shape: field order must follow the contract, not the
 * alphabet.
 */
class OrderControllerPlainTest {

    @Test
    void orderJsonKeepsTheContractFieldOrderAndAddsTheCurrency() {
        OrderView view = new OrderView("ORD-000001", "C-100", "SHIPPED",
                List.of(new OrderLineView("P1", 2, 25_000L, 50_000L)), 50_000L, "2026-01-01T00:00:00Z");
        Map<String, Object> json = OrderController.orderJson(view);
        assertEquals(List.of("orderId", "customerId", "status", "lines", "totalMinor", "currency", "createdAt"),
                List.copyOf(json.keySet()));
        assertEquals("{\"orderId\":\"ORD-000001\",\"customerId\":\"C-100\",\"status\":\"SHIPPED\","
                + "\"lines\":[{\"productId\":\"P1\",\"quantity\":2,\"unitPriceMinor\":25000,\"lineTotalMinor\":50000}],"
                + "\"totalMinor\":50000,\"currency\":\"INR\",\"createdAt\":\"2026-01-01T00:00:00Z\"}",
                ApiJson.write(json));
    }
}
