package com.senior.parcelpath.mvc.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.mvc.config.ParcelPathProperties;
import com.senior.parcelpath.mvc.config.RuntimeInfo;
import com.senior.parcelpath.mvc.stats.ServiceStats;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Lab endpoints, present only with {@code parcelpath.lab.enabled=true}: counters, reset and effective settings. Loopback only
 * and without a token (ADR-013, known defect 13); never enable them outside a lab. The requests are not counted by the stats
 * filter (it only watches {@code /api/v1/**}), so reading the stats does not change them. The effective settings never include
 * the courier token or the keystore password.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(name = "parcelpath.lab.enabled", havingValue = "true")
public class LabController {

    private final ServiceStats stats;
    private final TrackingService trackingService;
    private final RuntimeInfo runtime;
    private final ParcelPathProperties props;
    private final JsonMapper mapper;

    /**
     * Creates the controller.
     *
     * @param stats           the counters
     * @param trackingService the in-memory service whose fixture {@code POST /lab/reset} re-creates
     * @param runtime         mode and bound ports
     * @param props           effective settings
     * @param mapper          shared mapper
     */
    public LabController(ServiceStats stats, TrackingService trackingService, RuntimeInfo runtime,
                         ParcelPathProperties props, JsonMapper mapper) {
        this.stats = stats;
        this.trackingService = trackingService;
        this.runtime = runtime;
        this.props = props;
        this.mapper = mapper;
    }

    /** {@code GET /lab/stats} as JSON, or {@code ?format=flat} as {@code path=value} lines. */
    @GetMapping("/stats")
    public ResponseEntity<String> stats(@RequestParam(value = "format", required = false) String format) {
        if (format == null || "json".equals(format)) {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(stats.toJson(mapper));
        }
        if ("flat".equals(format)) {
            return ResponseEntity.ok().contentType(new MediaType("text", "plain", java.nio.charset.StandardCharsets.UTF_8))
                    .body(stats.toFlat());
        }
        throw new ParcelPathException(400, "invalid_request", "format must be flat or json");
    }

    /** {@code POST /lab/stats/reset}: clears counters, remote ports and thread sets. */
    @PostMapping("/stats/reset")
    public ResponseEntity<String> resetStats() {
        stats.reset();
        return json("{\"status\":\"reset\"}");
    }

    /** {@code POST /lab/reset}: re-creates the fixture (forgets courier events). */
    @PostMapping("/reset")
    public ResponseEntity<String> resetFixture() {
        trackingService.reset();
        return json("{\"status\":\"reset\",\"parcels\":" + trackingService.parcelCount() + ",\"events\":"
                + trackingService.eventCount() + "}");
    }

    /** {@code GET /lab/config}: the effective runtime settings (no secrets). */
    @GetMapping("/config")
    public ResponseEntity<String> config() {
        ObjectNode root = mapper.createObjectNode();
        ObjectNode rt = root.putObject("runtime");
        rt.put("mode", runtime.mode());
        rt.put("virtualThreads", runtime.virtualThreads());
        rt.put("tomcatMaxThreads", runtime.tomcatMaxThreads());
        ObjectNode ports = root.putObject("ports");
        ports.put("rest", runtime.restPort());
        ports.put("grpc", runtime.grpcPort());
        ports.put("tls", runtime.tlsPort());
        ObjectNode deadline = root.putObject("deadline");
        deadline.put("defaultMs", props.deadline().defaultMs());
        deadline.put("maxMs", props.deadline().maxMs());
        deadline.put("reserveMs", props.deadline().reserveMs());
        ObjectNode courier = root.putObject("courier");
        courier.put("baseUrl", props.courier().baseUrl());
        courier.put("connectTimeoutMs", props.courier().connectTimeoutMs());
        courier.put("unbounded", props.lab().unboundedCourier());
        courier.put("updatesEnabled", props.courierToken() != null && !props.courierToken().isEmpty());
        ObjectNode grpc = root.putObject("grpc");
        grpc.put("enabled", props.grpc().enabled());
        grpc.put("maxInboundMessageBytes", props.grpc().maxInboundMessageBytes());
        ObjectNode tls = root.putObject("tls");
        tls.put("enabled", props.tls().enabled());
        root.put("labEnabled", props.lab().enabled());
        return json(mapper.writeValueAsString(root));
    }

    private static ResponseEntity<String> json(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
