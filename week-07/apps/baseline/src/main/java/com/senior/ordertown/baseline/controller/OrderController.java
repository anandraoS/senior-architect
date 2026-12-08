package com.senior.ordertown.baseline.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.JsonSupport;
import com.senior.ordertown.baseline.model.OrderLineRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.service.OrderService;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.JsonNode;

/**
 * Controller (area order): the order endpoints under {@code /api/v1/orders}. It checks the HTTP shape (media type, strict
 * JSON, id patterns, integral quantity), then hands over to {@link OrderService}. Check order of {@code POST /orders}:
 * media type, JSON shape and id patterns ({@code invalid_request}), then the service's {@code invalid_lines},
 * {@code invalid_quantity}, product existence and stock.
 *
 * <p>BASELINE FLAW: the controller builds {@link OrderLineRecord}s (the shared mutable model class) straight from the
 * request and the service fills in their prices and keeps the very same objects as the stored order. The modular app turns
 * the request into an immutable {@code PlaceOrderCommand} of shared-kernel {@code StockLine}s.
 */
@RestController
@RequestMapping("/api/v1")
public class OrderController {

    private static final Set<String> BODY_FIELDS = Set.of("customerId", "lines");
    private static final Set<String> LINE_FIELDS = Set.of("productId", "quantity");

    private final OrderService orderService;

    /**
     * Creates the controller.
     *
     * @param orderService the order service
     */
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * The shape-checked fields of a place-order request.
     *
     * @param customerId customer id matching the id pattern
     * @param lines      unpriced lines (productId and quantity set), at most as many as the body had
     */
    public record PlaceRequest(String customerId, List<OrderLineRecord> lines) {
    }

    /**
     * Parses and shape-checks a request body. The VALUES (number of lines, quantity range, existence) are the service's.
     *
     * @param body the raw body
     * @return the shape-checked request
     * @throws com.senior.ordertown.baseline.config.ApiException 400 invalid_request for every shape violation
     */
    public static PlaceRequest parse(byte[] body) {
        JsonNode root = JsonSupport.parseObject(body);
        JsonSupport.requireOnly(root, BODY_FIELDS);
        String customerId = JsonSupport.requiredText(root, "customerId");
        if (!JsonSupport.isIdentifier(customerId)) {
            throw Errors.invalidRequest();
        }
        JsonNode linesNode = root.get("lines");
        if (linesNode == null || !linesNode.isArray()) {
            throw Errors.invalidRequest();
        }
        List<OrderLineRecord> lines = new ArrayList<>();
        for (int i = 0; i < linesNode.size(); i++) {
            JsonNode line = linesNode.get(i);
            if (!line.isObject()) {
                throw Errors.invalidRequest();
            }
            JsonSupport.requireOnly(line, LINE_FIELDS);
            String productId = JsonSupport.requiredText(line, "productId");
            if (!JsonSupport.isIdentifier(productId)) {
                throw Errors.invalidRequest();
            }
            lines.add(OrderLineRecord.requested(productId, JsonSupport.requiredInt(line, "quantity")));
        }
        return new PlaceRequest(customerId, lines);
    }

    /**
     * Places an order: 201 with the order in the state the synchronous chain reached.
     *
     * @param request the servlet request (the body is read here, strictly)
     * @return 201 with the order view
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/orders")
    public ResponseEntity<String> place(HttpServletRequest request) throws IOException {
        JsonSupport.requireJsonContentType(request.getContentType());
        PlaceRequest placeRequest = parse(JsonSupport.readLimited(request.getInputStream()));
        OrderRecord order = orderService.place(placeRequest.customerId(), placeRequest.lines());
        return ApiResponses.created(order.toView());
    }

    /**
     * One order.
     *
     * @param id the order id
     * @return 200 with the order, or 404 order_not_found
     */
    @GetMapping("/orders/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return ApiResponses.ok(orderService.get(id).toView());
    }

    /** All orders ordered by order id. */
    @GetMapping("/orders")
    public ResponseEntity<String> list() {
        List<Object> views = new ArrayList<>();
        for (OrderRecord order : orderService.list()) {
            views.add(order.toView());
        }
        return ApiResponses.ok(ApiResponses.field("orders", views));
    }

    /**
     * Cancels a CONFIRMED order (no body).
     *
     * @param id the order id
     * @return 200 with the cancelled order; 404 order_not_found; 409 invalid_transition
     */
    @PostMapping("/orders/{id}/cancel")
    public ResponseEntity<String> cancel(@PathVariable("id") String id) {
        return ApiResponses.ok(orderService.cancel(id).toView());
    }
}
