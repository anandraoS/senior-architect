package com.senior.fulfilment.api;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.fulfilment.config.FulfilmentProperties;
import com.senior.fulfilment.config.LabMode;
import com.senior.fulfilment.domain.Shipment;
import com.senior.fulfilment.domain.ShipmentRules;
import com.senior.fulfilment.store.InMemoryShipmentStore;

import jakarta.servlet.http.HttpServletRequest;

/**
 * API layer: controller of {@code /api/v1/shipments}. Thin: it applies the lab mode, checks the HTTP shape (media type,
 * strict JSON), asks {@link ShipmentRules} to validate, asks the store to decide and create atomically, and writes the answer
 * as text so the field order and the status are under its control.
 *
 * <p>Check order (the contract): lab mode (FAIL 503, SLOW delay), media type 415, JSON shape 400 invalid_request, id formats
 * 400 invalid_request, lines 422 invalid_lines, then the idempotency decision: 201 created, 200 replay with
 * {@code Idempotent-Replay: true}, 409 shipment_conflict. The lab mode applies to the two mapped routes below; a request
 * the framework rejects before dispatch (405 for another method on the collection path) is not affected.
 */
@RestController
@RequestMapping("/api/v1")
public class ShipmentController {

    /** Replay marker header. */
    static final String REPLAY_HEADER = "Idempotent-Replay";
    /** Value of the extra field in lab mode EVOLVED. */
    static final int ESTIMATED_DELIVERY_DAYS = 2;

    private final InMemoryShipmentStore store;
    private final LabMode labMode;
    private final FulfilmentProperties props;

    /**
     * Creates the controller.
     *
     * @param store   the shipment store
     * @param labMode the current lab mode holder
     * @param props   the bound properties (SLOW delay)
     */
    public ShipmentController(InMemoryShipmentStore store, LabMode labMode, FulfilmentProperties props) {
        this.store = store;
        this.labMode = labMode;
        this.props = props;
    }

    /**
     * Creates a shipment, or replays the one that exists for the same order and lines.
     *
     * @param request the servlet request (the body is read here, strictly)
     * @return 201 with the shipment, or 200 with {@code Idempotent-Replay: true} for a replay
     * @throws IOException when the body cannot be read
     */
    @PostMapping("/shipments")
    public ResponseEntity<String> create(HttpServletRequest request) throws IOException {
        LabMode.Mode mode = applyLabMode();
        StrictBodyReader.requireJsonContentType(request.getContentType());
        StrictBodyReader.ShipmentBody body = StrictBodyReader.parseShipment(ApiJson.MAPPER,
                StrictBodyReader.readLimited(request.getInputStream()));
        ShipmentRules.Verdict verdict = ShipmentRules.validate(body.orderId(), body.lines());
        if (verdict == ShipmentRules.Verdict.INVALID_REQUEST) {
            throw new ApiException(ApiErrors.INVALID_REQUEST);
        }
        if (verdict == ShipmentRules.Verdict.INVALID_LINES) {
            throw new ApiException(ApiErrors.INVALID_LINES);
        }
        InMemoryShipmentStore.Outcome outcome = store.createOrReplay(body.orderId(), body.lines());
        String json = toJson(outcome.shipment(), mode == LabMode.Mode.EVOLVED);
        return switch (outcome.decision()) {
            case CREATE -> Responses.json(201, json);
            case REPLAY -> ResponseEntity.status(200).contentType(MediaType.APPLICATION_JSON)
                    .header(REPLAY_HEADER, "true").body(json);
            case CONFLICT -> throw new ApiException(ApiErrors.SHIPMENT_CONFLICT);
        };
    }

    /**
     * The shipment of an order.
     *
     * @param orderId the order id
     * @return 200 with the shipment, or 404 shipment_not_found (also for an id that is not an order id)
     */
    @GetMapping("/shipments/{orderId}")
    public ResponseEntity<String> get(@PathVariable("orderId") String orderId) {
        LabMode.Mode mode = applyLabMode();
        Optional<Shipment> found = ShipmentRules.isOrderId(orderId) ? store.find(orderId) : Optional.empty();
        Shipment shipment = found.orElseThrow(() -> new ApiException(ApiErrors.SHIPMENT_NOT_FOUND));
        return Responses.json(200, toJson(shipment, mode == LabMode.Mode.EVOLVED));
    }

    /**
     * Applies the sticky lab mode before anything else.
     *
     * @return the mode that was read once for this request
     */
    private LabMode.Mode applyLabMode() {
        LabMode.Mode mode = labMode.current();
        if (mode == LabMode.Mode.FAIL) {
            throw new ApiException(ApiErrors.SERVICE_UNAVAILABLE);
        }
        if (mode == LabMode.Mode.SLOW) {
            try {
                Thread.sleep(props.slowMs());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return mode;
    }

    /**
     * Writes a shipment object. Field order is fixed: shipmentId, orderId, carrier, trackingCode, status, and in mode EVOLVED
     * the extra field estimatedDeliveryDays after status (an addition: old readers keep working).
     */
    private static String toJson(Shipment shipment, boolean evolved) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("shipmentId", shipment.shipmentId());
        body.put("orderId", shipment.orderId());
        body.put("carrier", shipment.carrier());
        body.put("trackingCode", shipment.trackingCode());
        body.put("status", shipment.status());
        if (evolved) {
            body.put("estimatedDeliveryDays", ESTIMATED_DELIVERY_DAYS);
        }
        return ApiJson.write(body);
    }
}
