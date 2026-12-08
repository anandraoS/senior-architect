package com.senior.parcelpath.reactive.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.reactive.config.ReactiveProperties;
import com.senior.parcelpath.reactive.stats.ReactiveStats;

import reactor.core.publisher.Mono;

/**
 * Lab endpoints (brief 3.7), present only with {@code parcelpath.lab.enabled=true}: statistics (JSON or the flat
 * {@code path=value} text for shell scripts), a statistics reset, a fixture reset and the effective settings. Loopback only and
 * without a token (ADR-013); the courier token is never part of any answer. With the lab off, {@link LabDisabledController}
 * answers 404 for the whole {@code /lab/**} family instead.
 */
@RestController
@RequestMapping("/lab")
@ConditionalOnProperty(prefix = "parcelpath.lab", name = "enabled", havingValue = "true")
public class LabController {

    private final ReactiveStats stats;
    private final TrackingService trackingService;
    private final ReactiveProperties props;
    private final Environment environment;
    private final JsonResponses responses;

    public LabController(ReactiveStats stats, TrackingService trackingService, ReactiveProperties props,
            Environment environment, JsonResponses responses) {
        this.stats = stats;
        this.trackingService = trackingService;
        this.props = props;
        this.environment = environment;
        this.responses = responses;
    }

    /** {@code GET /lab/stats} (JSON) and {@code GET /lab/stats?format=flat} (text/plain, one {@code path=value} per line). */
    @GetMapping("/stats")
    public Mono<ResponseEntity<String>> stats(@RequestParam(name = "format", required = false) String format) {
        return Mono.fromSupplier(() -> {
            // Same rule as tracking-mvc: absent or json gives JSON, flat gives text, anything else (also empty) is a 400.
            if (format == null || format.equals("json")) {
                return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(stats.json());
            }
            if (format.equals("flat")) {
                return responses.plain(stats.flat());
            }
            throw new ParcelPathException(400, "invalid_request", "format must be flat or json");
        });
    }

    /** {@code POST /lab/stats/reset}: clears counters, remote ports and thread names. */
    @PostMapping("/stats/reset")
    public Mono<ResponseEntity<String>> resetStats() {
        return Mono.fromSupplier(() -> {
            stats.reset();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("status", "reset");
            return responses.ok(body);
        });
    }

    /** {@code POST /lab/reset}: re-creates the fixture (forgets courier events). */
    @PostMapping("/reset")
    public Mono<ResponseEntity<String>> resetFixture() {
        return Mono.fromSupplier(() -> {
            trackingService.reset();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("status", "reset");
            body.put("parcels", trackingService.parcelCount());
            body.put("events", trackingService.eventCount());
            return responses.ok(body);
        });
    }

    /** {@code GET /lab/config}: the effective runtime settings (no secret). */
    @GetMapping("/config")
    public Mono<ResponseEntity<String>> config() {
        return Mono.fromSupplier(() -> {
            Map<String, Object> courier = new LinkedHashMap<>();
            courier.put("baseUrl", props.courier().baseUrl());
            courier.put("connectTimeoutMs", props.courier().connectTimeoutMs());
            Map<String, Object> deadline = new LinkedHashMap<>();
            deadline.put("defaultMs", props.deadline().defaultMs());
            deadline.put("maxMs", props.deadline().maxMs());
            deadline.put("reserveMs", props.deadline().reserveMs());
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("mode", ReactiveStats.MODE);
            body.put("serverAddress", environment.getProperty("server.address", ""));
            body.put("serverPort", environment.getProperty("server.port", ""));
            body.put("http2Enabled", environment.getProperty("server.http2.enabled", "false"));
            body.put("labEnabled", props.lab().enabled());
            body.put("unboundedCourier", props.lab().unboundedCourier());
            body.put("courierTokenConfigured", props.tokenConfigured());
            body.put("courier", courier);
            body.put("deadline", deadline);
            return responses.ok(body);
        });
    }
}
