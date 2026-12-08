package com.senior.ordertown.baseline.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.model.ShipmentRecord;
import com.senior.ordertown.baseline.service.ShipmentService;

/**
 * Controller (area shipment): {@code GET /api/v1/shipments} and {@code GET /api/v1/shipments/{orderId}}.
 *
 * <p>BASELINE FLAW: the web layer holds the mutable {@link ShipmentRecord} of the shipment area. The baseline has no
 * {@code FulfilmentPort}: there is no interface that a remote service could implement, which is why this area cannot be
 * extracted the way the modular app's fulfilment module can.
 */
@RestController
@RequestMapping("/api/v1")
public class ShipmentController {

    private final ShipmentService shipmentService;

    /**
     * Creates the controller.
     *
     * @param shipmentService the shipment service
     */
    public ShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    /** All shipments ordered by shipment id. */
    @GetMapping("/shipments")
    public ResponseEntity<String> list() {
        List<Object> views = new ArrayList<>();
        for (ShipmentRecord shipment : shipmentService.list()) {
            views.add(shipment.toView());
        }
        return ApiResponses.ok(ApiResponses.field("shipments", views));
    }

    /**
     * The shipment of an order.
     *
     * @param orderId the order id
     * @return 200 with the shipment, or 404 shipment_not_found
     */
    @GetMapping("/shipments/{orderId}")
    public ResponseEntity<String> getByOrder(@PathVariable("orderId") String orderId) {
        return ApiResponses.ok(shipmentService.getByOrder(orderId).toView());
    }
}
