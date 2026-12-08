package com.senior.phonerush.api;

import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.service.ReserveOutcome;

/**
 * JSON view of a reservation. Times are ISO-8601 UTC strings; {@code replayed} is true when the response repeats an earlier
 * result for the same idempotency key (or an already confirmed reservation).
 */
public record ReservationResponse(
        String reservationId, String shopperId, String sku, int qty, String status, String expiresAt,
        String paymentRef, boolean replayed) {

    public static ReservationResponse of(ReserveOutcome outcome) {
        Reservation r = outcome.reservation();
        return new ReservationResponse(
                r.id().toString(), r.shopperId(), r.sku(), r.qty(), r.status().name(), r.expiresAt().toString(),
                r.paymentRef(), outcome.replayed());
    }

    public static ReservationResponse of(Reservation r) {
        return of(new ReserveOutcome(r, false));
    }
}
