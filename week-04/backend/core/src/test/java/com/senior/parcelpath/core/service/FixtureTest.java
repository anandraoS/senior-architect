package com.senior.parcelpath.core.service;

import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.api.TrackingView;
import com.senior.parcelpath.core.domain.Parcel;
import com.senior.parcelpath.core.domain.ParcelId;
import com.senior.parcelpath.core.domain.ParcelStatus;
import com.senior.parcelpath.core.domain.TrackingEvent;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.EnumMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the deterministic fixture of brief section 4. */
class FixtureTest {

    private final List<Fixture.Entry> entries = Fixture.build();

    @Test
    void hasThirtyFortyThirtyParcels() {
        Map<ParcelStatus, Integer> counts = new EnumMap<>(ParcelStatus.class);
        for (Fixture.Entry e : entries) {
            counts.merge(e.parcel().status(), 1, Integer::sum);
        }
        assertEquals(100, entries.size());
        assertEquals(30, counts.get(ParcelStatus.CREATED));
        assertEquals(40, counts.get(ParcelStatus.IN_TRANSIT));
        assertEquals(30, counts.get(ParcelStatus.DELIVERED));
    }

    @Test
    void hasThreeHundredEightyThreeEventsSplitThirtyTwoHundredThreeOneHundredFifty() {
        int total = 0;
        Map<ParcelStatus, Integer> eventsByStatus = new EnumMap<>(ParcelStatus.class);
        for (Fixture.Entry e : entries) {
            total += e.events().size();
            eventsByStatus.merge(e.parcel().status(), e.events().size(), Integer::sum);
        }
        assertEquals(383, total);
        assertEquals(30, eventsByStatus.get(ParcelStatus.CREATED));
        assertEquals(203, eventsByStatus.get(ParcelStatus.IN_TRANSIT));
        assertEquals(150, eventsByStatus.get(ParcelStatus.DELIVERED));
    }

    @Test
    void specialParcelHasFortyFiveEvents() {
        Fixture.Entry special = entries.get(49);
        assertEquals("PP-000050", special.parcel().id());
        assertEquals(ParcelStatus.IN_TRANSIT, special.parcel().status());
        assertEquals(45, special.events().size());
        // every other IN_TRANSIT parcel has 2..6 events
        for (int i = 31; i <= 70; i++) {
            if (i != 50) {
                int size = entries.get(i - 1).events().size();
                assertTrue(size >= 2 && size <= 6, "PP-" + i + " has " + size);
            }
        }
    }

    @Test
    void idsAreContiguousFromOneToOneHundred() {
        for (int i = 1; i <= 100; i++) {
            assertEquals(ParcelId.format(i), entries.get(i - 1).parcel().id());
        }
    }

    @Test
    void firstAndLastEventStatusesMatchTheParcelStatus() {
        for (Fixture.Entry e : entries) {
            List<TrackingEvent> events = e.events();
            assertEquals(ParcelStatus.CREATED, events.get(0).status());
            assertEquals(e.parcel().status(), events.get(events.size() - 1).status(), e.parcel().id());
            // CREATED only first, DELIVERED only last
            for (int k = 1; k < events.size(); k++) {
                assertNotEquals(ParcelStatus.CREATED, events.get(k).status());
                if (k < events.size() - 1) {
                    assertEquals(ParcelStatus.IN_TRANSIT, events.get(k).status());
                }
            }
        }
    }

    @Test
    void sequencesAreContiguousTimesAreThirtyMinutesApartAndFixtureEventsHaveNoEventId() {
        for (Fixture.Entry e : entries) {
            Parcel p = e.parcel();
            for (int k = 0; k < e.events().size(); k++) {
                TrackingEvent ev = e.events().get(k);
                assertEquals(k + 1, ev.seq());
                assertEquals(p.createdAt().plusSeconds(1800L * k), ev.occurredAt());
                assertNull(ev.eventId());
                assertNotNull(ev.location());
                assertNotNull(ev.note());
            }
        }
    }

    @Test
    void estimatedDeliveryIsNullOnlyForDeliveredParcels() {
        for (Fixture.Entry e : entries) {
            Parcel p = e.parcel();
            if (p.status() == ParcelStatus.DELIVERED) {
                assertNull(p.estimatedDelivery(), p.id());
            } else {
                assertEquals(p.createdAt().plusSeconds(72L * 3600), p.estimatedDelivery(), p.id());
            }
        }
    }

    @Test
    void originDiffersFromDestinationAndOtherAttributesFollowTheFormulas() {
        for (int i = 1; i <= 100; i++) {
            Parcel p = entries.get(i - 1).parcel();
            assertNotEquals(p.origin(), p.destination(), p.id());
            assertEquals(200 + (i * 37) % 4800, p.weightGrams());
            assertEquals(String.format("CR-%02d", (i % 5) + 1), p.courierId());
            assertEquals(Instant.parse("2026-01-01T00:00:00Z").plusSeconds(3600L * (i - 1)), p.createdAt());
        }
        Parcel first = entries.get(0).parcel();
        assertEquals("Eastmere", first.origin());
        assertEquals("Highfield", first.destination());
        assertEquals(237, first.weightGrams());
        assertEquals("CR-02", first.courierId());
    }

    @Test
    void deliveredParcelsEndAtTheDestinationCity() {
        for (Fixture.Entry e : entries) {
            if (e.parcel().status() == ParcelStatus.DELIVERED) {
                TrackingEvent last = e.events().get(e.events().size() - 1);
                assertEquals(e.parcel().destination(), last.location());
                assertEquals("Delivered to recipient", last.note());
            }
            assertEquals(e.parcel().origin(), e.events().get(0).location());
            assertEquals("Label created", e.events().get(0).note());
        }
    }

    @Test
    void buildIsDeterministic() {
        assertEquals(entries, Fixture.build());
    }

    @Test
    void serviceExposesTheSameFixture() {
        TrackingService service = new TrackingService(Clock.fixed(Instant.parse("2026-02-01T00:00:00Z"), ZoneOffset.UTC));
        assertEquals(100, service.parcelCount());
        assertEquals(383, service.eventCount());
        TrackingView special = service.tracking("PP-000050");
        assertEquals(45, special.eventCount());
        assertEquals("IN_TRANSIT", special.status());
        assertEquals("Southgate", special.origin());
        assertEquals("Lakeside", special.destination());
        assertEquals(2050, special.weightGrams());
        assertEquals("CR-01", special.courierId());
        assertEquals("2026-01-06T01:00:00Z", special.estimatedDelivery());
        HistoryPage all = service.history("PP-000050", 100, null);
        assertEquals(45, all.items().size());
    }
}
