package com.senior.parcelpath.reactive.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;

import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.deadline.DeadlineBudget;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.reactive.config.ReactiveProperties;
import com.senior.parcelpath.reactive.courier.CourierWebClient;

import reactor.core.publisher.Mono;

/**
 * {@code GET /api/v1/parcels/{id}/eta}: the only endpoint that calls the slow courier.
 *
 * <p>Order of checks: parcel id (400), {@code X-Deadline-Ms} (400), then {@code TrackingService.courierFor} (404 unknown
 * parcel, 409 already delivered), then the courier call. The {@link DeadlineBudget} starts when the handler starts; the
 * courier gets {@code remaining - reserve} ms. The service call is CPU-only and in memory and runs directly on the event loop;
 * the courier call is a nonblocking {@code WebClient} exchange, so while the courier is slow no thread waits (the whole point of
 * the comparison with the MVC runtime). When the client disconnects the returned Mono is cancelled and so is the courier call.
 */
@RestController
@RequestMapping("/api/v1/parcels")
public class EtaController {

    private final TrackingService trackingService;
    private final CourierWebClient courier;
    private final JsonResponses responses;
    private final ReactiveProperties props;

    public EtaController(TrackingService trackingService, CourierWebClient courier, JsonResponses responses,
            ReactiveProperties props) {
        this.trackingService = trackingService;
        this.courier = courier;
        this.responses = responses;
        this.props = props;
    }

    @GetMapping("/{id}/eta")
    public Mono<ResponseEntity<String>> eta(
            @PathVariable("id") String id,
            @RequestHeader(name = "X-Deadline-Ms", required = false) String deadlineHeader,
            ServerWebExchange exchange) {
        return Mono.defer(() -> {
            String parcelId = RequestValidation.parcelId(id);
            long totalMs = RequestValidation.deadlineMs(deadlineHeader, props.deadline().defaultMs(), props.deadline().maxMs());
            DeadlineBudget budget = DeadlineBudget.ofMillis(totalMs);
            String courierId = trackingService.courierFor(parcelId);
            String requestId = exchange.getAttributeOrDefault(RequestFilters.REQUEST_ID_ATTRIBUTE, "unknown");
            return courier.eta(courierId, parcelId, requestId, budget).map(responses::noStore);
        });
    }
}
