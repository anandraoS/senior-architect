package com.senior.parcelpath.mvc.api;

import java.util.Optional;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.api.ParcelPage;
import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.api.TrackingView;
import com.senior.parcelpath.core.domain.ParcelStatus;
import com.senior.parcelpath.core.service.TrackingService;

/**
 * Read endpoints: tracking, history (keyset pagination by cursor) and the parcel list. All validation rules live in the core
 * ({@link RequestValidation}, {@link TrackingService}); this class only maps HTTP to them. Query parameters are taken as raw
 * strings on purpose, so a bad value is reported by the core with the contract error code instead of by a framework type
 * mismatch. Responses carry {@code Cache-Control: no-store} because tracking data changes.
 */
@RestController
@RequestMapping("/api/v1")
public class TrackingController {

    private final TrackingService trackingService;

    /**
     * Creates the controller.
     *
     * @param trackingService the in-memory tracking service
     */
    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    /** {@code GET /api/v1/parcels/{id}/tracking}. */
    @GetMapping("/parcels/{id}/tracking")
    public ResponseEntity<TrackingView> tracking(@PathVariable("id") String id) {
        RequestValidation.parcelId(id);
        return json(trackingService.tracking(id));
    }

    /** {@code GET /api/v1/parcels/{id}/history?limit=&cursor=}. */
    @GetMapping("/parcels/{id}/history")
    public ResponseEntity<HistoryPage> history(@PathVariable("id") String id,
                                               @RequestParam(value = "limit", required = false) String limit,
                                               @RequestParam(value = "cursor", required = false) String cursor) {
        RequestValidation.parcelId(id);
        int effectiveLimit = RequestValidation.limit(limit);
        return json(trackingService.history(id, effectiveLimit, cursor));
    }

    /** {@code GET /api/v1/parcels?status=&limit=&cursor=}. */
    @GetMapping("/parcels")
    public ResponseEntity<ParcelPage> list(@RequestParam(value = "status", required = false) String status,
                                           @RequestParam(value = "limit", required = false) String limit,
                                           @RequestParam(value = "cursor", required = false) String cursor) {
        Optional<ParcelStatus> filter = RequestValidation.statusFilter(status);
        int effectiveLimit = RequestValidation.limit(limit);
        return json(trackingService.list(filter, effectiveLimit, cursor));
    }

    private static <T> ResponseEntity<T> json(T body) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }
}
