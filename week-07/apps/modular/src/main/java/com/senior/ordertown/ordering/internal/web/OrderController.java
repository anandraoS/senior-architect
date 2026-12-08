package com.senior.ordertown.ordering.internal.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.ordering.OrderLineView;
import com.senior.ordertown.ordering.OrderView;
import com.senior.ordertown.ordering.OrderingApi;
import com.senior.ordertown.ordering.PlaceOrderCommand;
import com.senior.ordertown.ordering.internal.OrderErrors;
import com.senior.ordertown.shared.Fixture;
import com.senior.ordertown.shared.web.ApiJson;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Module internal (ordering web): the order endpoints under {@code /api/v1}.
 *
 * <p>Role: HTTP adapter of the ordering module. It talks to the module through {@link OrderingApi} only. Check order of
 * {@code POST /orders}: media type (415 {@code unsupported_media_type}), then body shape (400 {@code invalid_request},
 * see {@link OrderRequestParser}), then the business checks inside {@code OrderingApi.place}. The body is read by hand
 * and parsed with the strict {@link ApiJson} reader, never by Spring's converter, so duplicate properties, trailing
 * tokens and wrong types cannot slip through. Responses are {@code ResponseEntity<String>} built from maps in contract
 * field order. Business failures are thrown as {@code DomainException} and mapped by the platform's exception handler.
 */
@RestController
@RequestMapping("/api/v1")
public class OrderController {

    private final OrderingApi ordering;

    /**
     * Creates the controller.
     *
     * @param ordering the ordering module API
     */
    public OrderController(OrderingApi ordering) {
        this.ordering = ordering;
    }

    /**
     * Places an order.
     *
     * @param request the servlet request (media type and body are read here, strictly)
     * @return 201 with the order as it is AFTER synchronous event delivery, or 415
     * @throws IOException                       when the body stream cannot be read
     * @throws HttpMediaTypeNotSupportedException for a media type other than JSON in UTF-8 (the platform handler answers
     *                                            415 {@code unsupported_media_type})
     */
    @PostMapping("/orders")
    public ResponseEntity<String> place(HttpServletRequest request) throws IOException, HttpMediaTypeNotSupportedException {
        ApiJson.requireJsonUtf8(request.getContentType());
        PlaceOrderCommand command = OrderRequestParser.parse(OrderRequestParser.readBody(request.getInputStream()));
        return json(HttpStatus.CREATED, ApiJson.write(orderJson(ordering.place(command))));
    }

    /**
     * One order.
     *
     * @param id the order id from the path
     * @return 200 with the order, or (through the exception handler) 404 {@code order_not_found}
     */
    @GetMapping("/orders/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        OrderView order = ordering.find(id).orElseThrow(OrderErrors::orderNotFound);
        return json(HttpStatus.OK, ApiJson.write(orderJson(order)));
    }

    /**
     * All orders.
     *
     * @return 200 {@code {"orders":[...]}} ordered by order id
     */
    @GetMapping("/orders")
    public ResponseEntity<String> list() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (OrderView order : ordering.list()) {
            items.add(orderJson(order));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("orders", items);
        return json(HttpStatus.OK, ApiJson.write(body));
    }

    /**
     * Cancels a CONFIRMED order (no request body is read).
     *
     * @param id the order id from the path
     * @return 200 with the order (CANCELLED), or 404 {@code order_not_found} / 409 {@code invalid_transition}
     */
    @PostMapping("/orders/{id}/cancel")
    public ResponseEntity<String> cancel(@PathVariable("id") String id) {
        return json(HttpStatus.OK, ApiJson.write(orderJson(ordering.cancel(id))));
    }

    /** The contract shape of one order: {@code orderId, customerId, status, lines, totalMinor, currency, createdAt}. */
    static Map<String, Object> orderJson(OrderView order) {
        List<Map<String, Object>> lines = new ArrayList<>();
        for (OrderLineView line : order.lines()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", line.productId());
            item.put("quantity", line.quantity());
            item.put("unitPriceMinor", line.unitPriceMinor());
            item.put("lineTotalMinor", line.lineTotalMinor());
            lines.add(item);
        }
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("orderId", order.orderId());
        node.put("customerId", order.customerId());
        node.put("status", order.status());
        node.put("lines", lines);
        node.put("totalMinor", order.totalMinor());
        node.put("currency", Fixture.CURRENCY);
        node.put("createdAt", order.createdAt());
        return node;
    }

    private static ResponseEntity<String> json(HttpStatus status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
