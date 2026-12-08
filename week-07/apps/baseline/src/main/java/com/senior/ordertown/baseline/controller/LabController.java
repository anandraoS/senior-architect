package com.senior.ordertown.baseline.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.config.ConsistencyReport;
import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.FailureSwitch;
import com.senior.ordertown.baseline.repository.InventoryRepository;
import com.senior.ordertown.baseline.repository.InvoiceRepository;
import com.senior.ordertown.baseline.repository.OrderRepository;
import com.senior.ordertown.baseline.repository.ProductRepository;
import com.senior.ordertown.baseline.repository.ShipmentRepository;

/**
 * Lab tooling (area {@code other}): the {@code /lab/**} endpoints of the baseline: {@code POST /lab/reset},
 * {@code POST /lab/fail}, {@code GET /lab/info}, {@code GET /lab/consistency}. Every request has already passed
 * {@code LabGuardFilter}, which also answers 404 for the whole {@code /lab/**} tree while the flag is off.
 *
 * <p>There is deliberately NO {@code /lab/redeliver}, {@code /lab/redeliver-failed} or {@code /lab/events}: the baseline
 * has no events, so those paths are unmapped and answer 404 {@code not_found}. A half-applied order cannot be healed by the
 * lab; only {@code POST /orders/{id}/cancel} can clean a CONFIRMED one.
 *
 * <p>BASELINE FLAW: the reset reaches into the five repositories directly. The modular app resets every
 * {@code Resettable} store through one shared-kernel interface.
 */
@RestController
@RequestMapping("/lab")
public class LabController {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final InvoiceRepository invoiceRepository;
    private final ShipmentRepository shipmentRepository;
    private final FailureSwitch failureSwitch;
    private final ConsistencyReport consistencyReport;

    /**
     * Creates the controller.
     *
     * @param productRepository   product store
     * @param inventoryRepository stock store
     * @param orderRepository     order store
     * @param invoiceRepository   invoice store
     * @param shipmentRepository  shipment store
     * @param failureSwitch       the failure switch
     * @param consistencyReport   the consistency check
     */
    public LabController(ProductRepository productRepository, InventoryRepository inventoryRepository,
                         OrderRepository orderRepository, InvoiceRepository invoiceRepository,
                         ShipmentRepository shipmentRepository, FailureSwitch failureSwitch,
                         ConsistencyReport consistencyReport) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
        this.invoiceRepository = invoiceRepository;
        this.shipmentRepository = shipmentRepository;
        this.failureSwitch = failureSwitch;
        this.consistencyReport = consistencyReport;
    }

    /**
     * Restores the fixture, deletes orders, invoices and shipments, restarts every sequence, disarms the failure.
     *
     * @return 200 {@code {"status":"reset"}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        productRepository.reset();
        inventoryRepository.reset();
        orderRepository.reset();
        invoiceRepository.reset();
        shipmentRepository.reset();
        failureSwitch.clear();
        return ApiResponses.ok(ApiResponses.field("status", "reset"));
    }

    /**
     * Arms or disarms a failing service call (sticky until {@code none} or a reset).
     *
     * @param listener {@code billing}, {@code fulfilment} or {@code none}
     * @return 200 {@code {"failingListener":"..."}}; 400 invalid_request for any other value (also {@code inventory} and
     *         {@code ordering}, which the baseline does not have)
     */
    @PostMapping("/fail")
    public ResponseEntity<String> fail(@RequestParam(name = "listener", required = false) String listener) {
        if (!FailureSwitch.isAccepted(listener)) {
            throw Errors.invalidRequest();
        }
        failureSwitch.arm(listener);
        return ApiResponses.ok(ApiResponses.field("failingListener", failureSwitch.current()));
    }

    /**
     * Describes the running application.
     *
     * @return 200 with application {@code baseline}, fulfilmentMode {@code in-process}, the armed call and the lab flag
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("application", "baseline");
        body.put("fulfilmentMode", "in-process");
        body.put("failingListener", failureSwitch.current());
        body.put("labEnabled", true);
        return ApiResponses.ok(body);
    }

    /**
     * The consistency report.
     *
     * @return 200 with the report of {@link ConsistencyReport}
     */
    @GetMapping("/consistency")
    public ResponseEntity<String> consistency() {
        return ApiResponses.ok(consistencyReport.build());
    }
}
