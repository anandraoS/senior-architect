package com.senior.parcelpath.reactive.api;

import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.domain.ParcelStatus;
import com.senior.parcelpath.core.service.TrackingService;

import reactor.core.publisher.Mono;

/**
 * Read endpoints: tracking, history and the parcel list (brief 3.1). They never call the courier.
 *
 * <p>Threading: {@link TrackingService} is CPU-only and in memory (no I/O, no lock held across a call), so it is called
 * directly on the event loop thread; offloading it to another scheduler would only add a thread hop. Any failure thrown by
 * the service or by {@link RequestValidation} becomes an error signal and is rendered by {@link ApiExceptionHandler}.
 * Query parameters are taken as raw strings and validated by the shared core rules so that every invalid value gives the
 * contract code ({@code invalid_limit}, {@code invalid_status}, {@code invalid_cursor}) and not a framework conversion error.
 */
@RestController
@RequestMapping("/api/v1/parcels")
public class TrackingController {

    @org.springframework.beans.factory.annotation.Autowired
    private lab.events.BusinessEvents events;

    private final TrackingService trackingService;
    private final JsonResponses responses;

    public TrackingController(TrackingService trackingService, JsonResponses responses) {
        this.trackingService = trackingService;
        this.responses = responses;
    }

    /** {@code GET /api/v1/parcels/{id}/tracking}. */
    @GetMapping("/{id}/tracking")
    public Mono<ResponseEntity<String>> tracking(@PathVariable("id") String id) {
        return Mono.fromSupplier(() -> responses.noStore(trackingService.tracking(RequestValidation.parcelId(id))))
                .doOnNext(reply -> events.publish("ParcelTracked", "parcelId", reply.getBody(),
                        "parcelId", "status", "eventCount"));
    }

    /** {@code GET /api/v1/parcels/{id}/history?limit=&cursor=}. */
    @GetMapping("/{id}/history")
    public Mono<ResponseEntity<String>> history(
            @PathVariable("id") String id,
            @RequestParam(name = "limit", required = false) String limit,
            @RequestParam(name = "cursor", required = false) String cursor) {
        return Mono.fromSupplier(() -> {
            String parcelId = RequestValidation.parcelId(id);
            int effectiveLimit = RequestValidation.limit(limit);
            return responses.noStore(trackingService.history(parcelId, effectiveLimit, cursor));
        });
    }

    /** {@code GET /api/v1/parcels?status=&limit=&cursor=}. */
    @GetMapping
    public Mono<ResponseEntity<String>> list(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "limit", required = false) String limit,
            @RequestParam(name = "cursor", required = false) String cursor) {
        return Mono.fromSupplier(() -> {
            Optional<ParcelStatus> statusFilter = RequestValidation.statusFilter(status);
            int effectiveLimit = RequestValidation.limit(limit);
            return responses.noStore(trackingService.list(statusFilter, effectiveLimit, cursor));
        });
    }
}
