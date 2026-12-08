package com.senior.fulfilment.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.fulfilment.config.LabMode;
import com.senior.fulfilment.store.InMemoryShipmentStore;

/**
 * API layer: the lab endpoints {@code /lab/**} (reset, mode, info). The class exists only when
 * {@code fulfilment.lab.enabled=true}; the {@link LabGuardFilter} additionally answers 404 for every {@code /lab} request
 * when the flag is off and applies the Host and header guard when it is on, before any method here runs. Loopback binding
 * is enforced by {@code StartupChecks}.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "fulfilment.lab.enabled", havingValue = "true")
public class LabController {

    private final InMemoryShipmentStore store;
    private final LabMode labMode;

    /**
     * Creates the controller.
     *
     * @param store   the shipment store (cleared by reset)
     * @param labMode the lab mode holder
     */
    public LabController(InMemoryShipmentStore store, LabMode labMode) {
        this.store = store;
        this.labMode = labMode;
    }

    /**
     * Clears the shipments and the sequence and returns to mode NORMAL.
     *
     * @return 200 {@code {"status":"reset"}}
     */
    @PostMapping("/reset")
    public ResponseEntity<String> reset() {
        store.reset();
        labMode.reset();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "reset");
        return Responses.json(200, ApiJson.write(body));
    }

    /**
     * Sets the sticky mode.
     *
     * @param name NORMAL, FAIL, SLOW or EVOLVED (exact spelling)
     * @return 200 {@code {"mode":"..."}}; 400 invalid_request for any other value, the mode is then unchanged
     */
    @PostMapping("/mode")
    public ResponseEntity<String> mode(@RequestParam(value = "name", required = false) String name) {
        LabMode.Mode requested = LabMode.Mode.parse(name);
        if (requested == null) {
            throw new ApiException(ApiErrors.INVALID_REQUEST);
        }
        labMode.set(requested);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mode", requested.name());
        return Responses.json(200, ApiJson.write(body));
    }

    /**
     * Describes the running service.
     *
     * @return 200 {@code {"service":"fulfilment","mode":"...","labEnabled":true}}
     */
    @GetMapping("/info")
    public ResponseEntity<String> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service", "fulfilment");
        body.put("mode", labMode.current().name());
        body.put("labEnabled", Boolean.TRUE);
        return Responses.json(200, ApiJson.write(body));
    }
}
