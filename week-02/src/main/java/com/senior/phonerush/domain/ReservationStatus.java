package com.senior.phonerush.domain;

/** Lifecycle of a reservation. RESERVED holds stock; CONFIRMED keeps it; EXPIRED returned it. */
public enum ReservationStatus {
    RESERVED,
    CONFIRMED,
    EXPIRED
}
