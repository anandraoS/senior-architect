package com.senior.phonerush.service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.api.RequestContext;
import com.senior.phonerush.domain.Reservation;
import com.senior.phonerush.domain.ReservationStatus;
import com.senior.phonerush.repo.ReservationRepository;

/**
 * Confirms a reservation after a simulated payment. The payment runs between two short database calls, never inside one.
 * The confirming UPDATE requires {@code status = 'RESERVED' AND expires_at > now}; the expiry UPDATE requires
 * {@code status = 'RESERVED' AND expires_at <= now}. A reservation therefore ends up either CONFIRMED or EXPIRED, never both.
 */
@Service
public class ConfirmService {

    private final Admission admission;
    private final ReservationRepository reservations;
    private final Clock clock;

    public ConfirmService(Admission admission, ReservationRepository reservations, Clock clock) {
        this.admission = admission;
        this.reservations = reservations;
        this.clock = clock;
    }

    public ReserveOutcome confirm(UUID id, String paymentMethod) {
        RequestContext.requireTime();
        return admission.checkout().execute(RequestContext.remainingMs(), () -> doConfirm(id, paymentMethod));
    }

    private ReserveOutcome doConfirm(UUID id, String paymentMethod) {
        Reservation current = reservations.findById(id).orElseThrow(this::notFound);
        String ref = SimulatedPayment.authorise(paymentMethod, id);
        Instant now = clock.instant();
        if (reservations.confirm(id, ref, now) == 1) {
            return new ReserveOutcome(reservations.findById(id).orElseThrow(this::notFound), false);
        }
        Reservation latest = reservations.findById(id).orElseThrow(this::notFound);
        if (latest.status() == ReservationStatus.CONFIRMED) {
            return new ReserveOutcome(latest, true);
        }
        String why = latest.status() == ReservationStatus.EXPIRED ? "has expired" : "is past its deadline";
        throw new ApiException(409, "reservation_expired", "reservation " + current.id() + " " + why);
    }

    private ApiException notFound() {
        return new ApiException(404, "reservation_not_found", "no such reservation");
    }
}
