package com.senior.phonerush.service;

import com.senior.phonerush.domain.Reservation;

/** Result of a checkout: the reservation and whether it is a replay of an earlier request with the same key. */
public record ReserveOutcome(Reservation reservation, boolean replayed) {
}
