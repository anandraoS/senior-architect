package com.senior.parcelpath.mvc.api;

import java.util.concurrent.CompletableFuture;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.EtaView;
import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.deadline.DeadlineBudget;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.mvc.config.ParcelPathProperties;
import com.senior.parcelpath.mvc.courier.CourierClient;

import jakarta.servlet.http.HttpServletRequest;

/**
 * {@code GET /api/v1/parcels/{id}/eta}: the one endpoint that depends on a slow downstream (the courier planner).
 *
 * <p>Budget (brief 3.4): the client's {@code X-Deadline-Ms} (default and maximum from the properties) starts counting when this
 * handler starts. The courier call gets {@code max(1, remaining - reserve)} ms and the handler thread waits only slightly
 * longer, so the answer is 504 {@code deadline_exceeded} shortly after the budget, never after the courier's own latency. The
 * handler thread blocks while it waits: on platform threads that occupies a Tomcat worker, on virtual threads it does not
 * (that is the comparison of scenario S04-10). A client disconnect is NOT propagated to the courier call here (known defect 7,
 * intentionally shown): the thread waits until the courier answers or the budget ends.
 *
 * <p>Lab baseline: with {@code parcelpath.lab.unbounded-courier=true} the courier call has no timeout and the wait has no limit.
 */
@RestController
@RequestMapping("/api/v1")
public class EtaController {

    private final TrackingService trackingService;
    private final CourierClient courier;
    private final ParcelPathProperties props;

    /**
     * Creates the controller.
     *
     * @param trackingService the in-memory tracking service
     * @param courier         the courier client
     * @param props           deadline defaults
     */
    public EtaController(TrackingService trackingService, CourierClient courier, ParcelPathProperties props) {
        this.trackingService = trackingService;
        this.courier = courier;
        this.props = props;
    }

    /** Answers the estimated minutes until delivery, as planned by the courier. */
    @GetMapping("/parcels/{id}/eta")
    public ResponseEntity<EtaView> eta(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-Deadline-Ms", required = false) String deadlineHeader,
            HttpServletRequest request) {
        RequestValidation.parcelId(id);
        long ms = RequestValidation.deadlineMs(deadlineHeader, props.deadline().defaultMs(), props.deadline().maxMs());
        DeadlineBudget budget = DeadlineBudget.ofMillis(ms);
        String courierId = trackingService.courierFor(id); // 404 and 409 before any courier traffic
        CompletableFuture<EtaView> future = courier.etaAsync(courierId, id, budget, RequestIdFilter.of(request));
        EtaView view = courier.awaitEta(future, budget.courierTimeoutMs(courier.reserveMs()));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_JSON)
                .body(view);
    }
}
