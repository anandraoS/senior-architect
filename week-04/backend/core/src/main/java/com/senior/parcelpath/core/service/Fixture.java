package com.senior.parcelpath.core.service;

import com.senior.parcelpath.core.domain.Parcel;
import com.senior.parcelpath.core.domain.ParcelId;
import com.senior.parcelpath.core.domain.ParcelStatus;
import com.senior.parcelpath.core.domain.TrackingEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Deterministic synthetic data (brief section 4): 100 parcels PP-000001..PP-000100 with 383 events. Parcels 1..30 are
 * CREATED, 31..70 IN_TRANSIT, 71..100 DELIVERED; PP-000050 has 45 events so that limit=20 gives pages of 20, 20 and 5.
 * Everything is fictional. Event k (0-based) happens at {@code createdAt + k * 30 minutes}; seq is k + 1.
 */
final class Fixture {

    /** One parcel with its initial events. */
    record Entry(Parcel parcel, List<TrackingEvent> events) {
    }

    static final int PARCEL_COUNT = 100;
    static final int SPECIAL_PARCEL = 50;
    static final int SPECIAL_TRANSIT_EVENTS = 44;

    private static final Instant BASE = Instant.parse("2026-01-01T00:00:00Z");
    private static final String[] CITIES = {
            "Northvale", "Eastmere", "Southgate", "Westbrook", "Highfield", "Lakeside", "Stonebridge", "Riverton"
    };
    private static final String[] HUBS = {
            "Aster Hub", "Birch Depot", "Cedar Hub", "Dune Depot", "Elm Hub", "Fern Depot",
            "Gale Hub", "Heath Depot", "Iris Hub", "Juniper Depot", "Kestrel Hub", "Linden Depot"
    };

    private Fixture() {
    }

    /** Builds a fresh copy of the whole fixture, parcel 1 first. */
    static List<Entry> build() {
        List<Entry> entries = new ArrayList<>(PARCEL_COUNT);
        for (int i = 1; i <= PARCEL_COUNT; i++) {
            entries.add(entry(i));
        }
        return entries;
    }

    private static Entry entry(int i) {
        ParcelStatus status = i <= 30 ? ParcelStatus.CREATED : (i <= 70 ? ParcelStatus.IN_TRANSIT : ParcelStatus.DELIVERED);
        String origin = CITIES[i % 8];
        String destination = CITIES[(i + 3) % 8];
        Instant createdAt = BASE.plus(Duration.ofHours(i - 1L));
        Instant estimatedDelivery = status == ParcelStatus.DELIVERED ? null : createdAt.plus(Duration.ofHours(72));
        Parcel parcel = new Parcel(
                ParcelId.format(i),
                status,
                origin,
                destination,
                200 + (i * 37) % 4800,
                String.format(Locale.ROOT, "CR-%02d", (i % 5) + 1),
                createdAt,
                estimatedDelivery);

        List<TrackingEvent> events = new ArrayList<>();
        events.add(new TrackingEvent(1, ParcelStatus.CREATED, origin, "Label created", createdAt, null));
        if (status != ParcelStatus.CREATED) {
            int transit = i == SPECIAL_PARCEL ? SPECIAL_TRANSIT_EVENTS : 1 + (i % 5);
            for (int k = 1; k <= transit; k++) {
                events.add(new TrackingEvent(k + 1, ParcelStatus.IN_TRANSIT, HUBS[(i + k) % 12], "Scanned at hub",
                        createdAt.plus(Duration.ofMinutes(30L * k)), null));
            }
            if (status == ParcelStatus.DELIVERED) {
                int k = transit + 1;
                events.add(new TrackingEvent(k + 1, ParcelStatus.DELIVERED, destination, "Delivered to recipient",
                        createdAt.plus(Duration.ofMinutes(30L * k)), null));
            }
        }
        return new Entry(parcel, events);
    }
}
