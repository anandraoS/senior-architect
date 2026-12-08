package com.senior.ordertown.fulfilment.internal.web;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.fulfilment.FulfilmentApi;
import com.senior.ordertown.fulfilment.ShipmentView;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Module internal (fulfilment, web adapter): the read-only HTTP endpoints {@code GET /api/v1/shipments} and
 * {@code GET /api/v1/shipments/{orderId}} of the monolith. Do not confuse them with the POST endpoint of the extracted
 * fulfilment service: this controller only shows what the monolith recorded. Failures are {@link DomainException}s that
 * the platform's exception handler maps to the contract error body.
 */
@RestController
@RequestMapping("/api/v1")
public class ShipmentController {

    private final FulfilmentApi fulfilment;

    /**
     * Creates the controller.
     *
     * @param fulfilment the module API
     */
    public ShipmentController(FulfilmentApi fulfilment) {
        this.fulfilment = fulfilment;
    }

    /**
     * All shipments ordered by shipment id.
     *
     * @return 200 with {@code {"shipments":[...]}}
     */
    @GetMapping("/shipments")
    public ResponseEntity<String> list() {
        return json(ApiJson.write(Map.of("shipments", fulfilment.list())));
    }

    /**
     * The shipment of one order.
     *
     * @param orderId the order id from the path (any text: an unknown value is simply not found)
     * @return 200 with the shipment
     * @throws DomainException 404 {@code shipment_not_found} when the order has no shipment
     */
    @GetMapping("/shipments/{orderId}")
    public ResponseEntity<String> get(@PathVariable("orderId") String orderId) {
        ShipmentView shipment = fulfilment.findByOrder(orderId)
                .orElseThrow(() -> new DomainException(ErrorKind.NOT_FOUND, "shipment_not_found",
                        "no shipment exists for this order"));
        return json(ApiJson.write(shipment));
    }

    private static ResponseEntity<String> json(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
