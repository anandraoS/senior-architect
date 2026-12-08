package com.senior.phonerush.api;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.repo.ReservationRepository;
import com.senior.phonerush.service.ConfirmService;

/** Reservation read and confirm endpoints. */
@RestController
public class ReservationController {

    /** Request body of the confirm call. */
    public record ConfirmRequest(String paymentMethod) {
    }

    private final ConfirmService confirm;
    private final ReservationRepository reservations;
    private final Admission admission;

    public ReservationController(ConfirmService confirm, ReservationRepository reservations, Admission admission) {
        this.confirm = confirm;
        this.reservations = reservations;
        this.admission = admission;
    }

    @PostMapping("/reservations/{id}/confirm")
    public ReservationResponse confirm(@PathVariable String id, @RequestBody ConfirmRequest body) {
        UUID reservationId = Ids.reservationId(id);
        if (body == null || body.paymentMethod() == null) {
            throw new ApiException(400, "invalid_request", "paymentMethod is required");
        }
        return ReservationResponse.of(confirm.confirm(reservationId, body.paymentMethod()));
    }

    @GetMapping("/reservations/{id}")
    public ReservationResponse get(@PathVariable String id) {
        UUID reservationId = Ids.reservationId(id);
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> reservations.findById(reservationId)
                .map(ReservationResponse::of)
                .orElseThrow(() -> new ApiException(404, "reservation_not_found", "no such reservation")));
    }
}
