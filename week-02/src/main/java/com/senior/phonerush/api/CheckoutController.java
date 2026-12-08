package com.senior.phonerush.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.service.CheckoutService;
import com.senior.phonerush.service.ReserveCommand;
import com.senior.phonerush.service.ReserveOutcome;

/** Checkout: reserves the stock for the shopper's cart line. Idempotent per {@code Idempotency-Key}. */
@RestController
public class CheckoutController {

    private final CheckoutService checkout;

    public CheckoutController(CheckoutService checkout) {
        this.checkout = checkout;
    }

    /** 201 for a new reservation, 200 when the same key replays an earlier one. */
    @PostMapping("/checkout/{shopperId}/reserve")
    public ResponseEntity<ReservationResponse> reserve(
            @PathVariable String shopperId,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey) {
        ReserveOutcome outcome = checkout.reserve(
                new ReserveCommand(Ids.shopper(shopperId), Ids.idempotencyKey(idempotencyKey)));
        return ResponseEntity.status(outcome.replayed() ? 200 : 201).body(ReservationResponse.of(outcome));
    }
}
