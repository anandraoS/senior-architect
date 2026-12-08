package com.senior.parcelpath.core.service;

import com.senior.parcelpath.core.api.AddEventResult;
import com.senior.parcelpath.core.api.EventCommand;
import com.senior.parcelpath.core.api.EventView;
import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.api.ParcelPage;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.api.ParcelSummary;
import com.senior.parcelpath.core.api.TrackingView;
import com.senior.parcelpath.core.domain.Cursor;
import com.senior.parcelpath.core.domain.ParcelStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests of the business rules of {@link TrackingService}: reads, pagination, validation, idempotency, concurrency. */
class TrackingServiceTest {

    private static final Instant NOW = Instant.parse("2026-02-01T10:15:30.789Z");
    private static final String CREATED_PARCEL = "PP-000001";
    private static final String TRANSIT_PARCEL = "PP-000040";
    private static final String DELIVERED_PARCEL = "PP-000100";
    private static final String SPECIAL_PARCEL = "PP-000050";

    private TrackingService service;

    @BeforeEach
    void setUp() {
        service = new TrackingService(Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static EventCommand cmd(String eventId, String status, String location, String note) {
        return new EventCommand(eventId, status, location, note);
    }

    private static void assertError(int httpStatus, String code, Executable call) {
        ParcelPathException e = assertThrows(ParcelPathException.class, call);
        assertEquals(httpStatus, e.httpStatus());
        assertEquals(code, e.code());
        assertNotNull(e.getMessage());
    }

    private List<Integer> allSeqs(String parcelId) {
        List<Integer> seqs = new ArrayList<>();
        String cursor = null;
        for (int guard = 0; guard < 100; guard++) {
            HistoryPage page = service.history(parcelId, 100, cursor);
            for (EventView e : page.items()) {
                seqs.add(e.seq());
            }
            cursor = page.nextCursor();
            if (cursor == null) {
                return seqs;
            }
        }
        throw new AssertionError("history did not end");
    }

    // ------------------------------------------------------------------------------------------ tracking

    @Test
    void trackingOfTheSpecialParcel() {
        TrackingView v = service.tracking(SPECIAL_PARCEL);
        assertEquals(SPECIAL_PARCEL, v.parcelId());
        assertEquals("IN_TRANSIT", v.status());
        assertEquals(45, v.eventCount());
        assertEquals(45, v.lastEvent().seq());
        assertEquals("IN_TRANSIT", v.lastEvent().status());
        assertEquals("Scanned at hub", v.lastEvent().note());
        assertEquals("2026-01-06T01:00:00Z", v.estimatedDelivery());
        assertTrue(v.lastEvent().occurredAt().endsWith("Z"));
    }

    @Test
    void trackingOfADeliveredParcelHasNoEstimatedDelivery() {
        TrackingView v = service.tracking(DELIVERED_PARCEL);
        assertEquals("DELIVERED", v.status());
        assertNull(v.estimatedDelivery());
        assertEquals("DELIVERED", v.lastEvent().status());
        assertEquals("Delivered to recipient", v.lastEvent().note());
    }

    @Test
    void trackingOfACreatedParcelHasOneEvent() {
        TrackingView v = service.tracking(CREATED_PARCEL);
        assertEquals("CREATED", v.status());
        assertEquals(1, v.eventCount());
        assertEquals(1, v.lastEvent().seq());
        assertEquals("2026-01-01T00:00:00Z", v.lastEvent().occurredAt());
        assertEquals("Label created", v.lastEvent().note());
    }

    @Test
    void trackingRejectsInvalidAndUnknownIds() {
        assertError(400, "invalid_parcel_id", () -> service.tracking("PP-12"));
        assertError(400, "invalid_parcel_id", () -> service.tracking("pp-000001"));
        assertError(400, "invalid_parcel_id", () -> service.tracking(null));
        assertError(404, "parcel_not_found", () -> service.tracking("PP-000101"));
        assertError(404, "parcel_not_found", () -> service.tracking("PP-000999"));
        assertError(404, "parcel_not_found", () -> service.tracking("PP-000000"));
    }

    // ------------------------------------------------------------------------------------------ history

    @Test
    void historyPagesAreTwentyTwentyAndFive() {
        HistoryPage p1 = service.history(SPECIAL_PARCEL, 20, null);
        assertEquals(20, p1.items().size());
        assertEquals(20, p1.limit());
        assertEquals(SPECIAL_PARCEL, p1.parcelId());
        assertNotNull(p1.nextCursor());
        assertEquals(1, p1.items().get(0).seq());
        assertEquals(20, p1.items().get(19).seq());
        assertEquals("CREATED", p1.items().get(0).status());

        HistoryPage p2 = service.history(SPECIAL_PARCEL, 20, p1.nextCursor());
        assertEquals(20, p2.items().size());
        assertNotNull(p2.nextCursor());
        assertEquals(21, p2.items().get(0).seq());
        assertEquals(40, p2.items().get(19).seq());

        HistoryPage p3 = service.history(SPECIAL_PARCEL, 20, p2.nextCursor());
        assertEquals(5, p3.items().size());
        assertNull(p3.nextCursor());
        assertEquals(41, p3.items().get(0).seq());
        assertEquals(45, p3.items().get(4).seq());
    }

    @Test
    void historyWithLimitOneHundredReturnsEverythingWithoutACursor() {
        HistoryPage page = service.history(SPECIAL_PARCEL, 100, null);
        assertEquals(45, page.items().size());
        assertNull(page.nextCursor());
        assertEquals(100, page.limit());
    }

    @Test
    void historyOfExactlyOnePageHasNoNextCursor() {
        HistoryPage page = service.history(SPECIAL_PARCEL, 45, null);
        assertEquals(45, page.items().size());
        assertNull(page.nextCursor());
        HistoryPage almost = service.history(SPECIAL_PARCEL, 44, null);
        assertEquals(44, almost.items().size());
        assertEquals(Cursor.encodeSeq(44), almost.nextCursor());
    }

    @Test
    void historyTreatsNullAndEmptyCursorAsTheFirstPage() {
        assertEquals(1, service.history(SPECIAL_PARCEL, 5, null).items().get(0).seq());
        assertEquals(1, service.history(SPECIAL_PARCEL, 5, "").items().get(0).seq());
    }

    @Test
    void historyCursorAtOrBeyondTheEndGivesAnEmptyPage() {
        HistoryPage atEnd = service.history(SPECIAL_PARCEL, 20, Cursor.encodeSeq(45));
        assertTrue(atEnd.items().isEmpty());
        assertNull(atEnd.nextCursor());
        HistoryPage beyond = service.history(SPECIAL_PARCEL, 20, Cursor.encodeSeq(5000));
        assertTrue(beyond.items().isEmpty());
        assertNull(beyond.nextCursor());
    }

    @Test
    void historyRejectsBadInput() {
        assertError(400, "invalid_parcel_id", () -> service.history("PP-12", 20, null));
        assertError(400, "invalid_limit", () -> service.history(SPECIAL_PARCEL, 0, null));
        assertError(400, "invalid_limit", () -> service.history(SPECIAL_PARCEL, 101, null));
        assertError(400, "invalid_limit", () -> service.history(SPECIAL_PARCEL, -5, null));
        assertError(400, "invalid_cursor", () -> service.history(SPECIAL_PARCEL, 20, "not-a-cursor"));
        assertError(400, "invalid_cursor", () -> service.history(SPECIAL_PARCEL, 20, Cursor.encodeId("PP-000001")));
        assertError(404, "parcel_not_found", () -> service.history("PP-000999", 20, null));
        // 400 rules are checked before the 404 lookup
        assertError(400, "invalid_cursor", () -> service.history("PP-000999", 20, "not-a-cursor"));
    }

    @Test
    void anEventAppendedBetweenPagesIsNeitherDuplicatedNorSkipped() {
        HistoryPage first = service.history(SPECIAL_PARCEL, 20, null);
        service.addEvent(SPECIAL_PARCEL, cmd("between-pages-1", "IN_TRANSIT", "Aster Hub", "late scan"));
        List<Integer> seqs = new ArrayList<>();
        first.items().forEach(e -> seqs.add(e.seq()));
        String cursor = first.nextCursor();
        while (cursor != null) {
            HistoryPage page = service.history(SPECIAL_PARCEL, 20, cursor);
            page.items().forEach(e -> seqs.add(e.seq()));
            cursor = page.nextCursor();
        }
        assertEquals(46, seqs.size());
        for (int i = 0; i < seqs.size(); i++) {
            assertEquals(i + 1, seqs.get(i));
        }
    }

    // ------------------------------------------------------------------------------------------ list

    @Test
    void listWalksFivePagesOfTwentyInAscendingOrder() {
        List<String> ids = new ArrayList<>();
        String cursor = null;
        int pages = 0;
        do {
            ParcelPage page = service.list(Optional.empty(), 20, cursor);
            assertEquals(20, page.limit());
            assertEquals(20, page.items().size());
            page.items().forEach(p -> ids.add(p.parcelId()));
            cursor = page.nextCursor();
            pages++;
            if (pages < 5) {
                assertNotNull(cursor);
            }
        } while (cursor != null && pages < 10);
        assertEquals(5, pages);
        assertNull(cursor);
        assertEquals(100, ids.size());
        assertEquals(100, new HashSet<>(ids).size());
        for (int i = 0; i < 100; i++) {
            assertEquals(String.format("PP-%06d", i + 1), ids.get(i));
        }
    }

    @Test
    void listWithLimitOneHundredIsASinglePage() {
        ParcelPage page = service.list(Optional.empty(), 100, null);
        assertEquals(100, page.items().size());
        assertNull(page.nextCursor());
        assertEquals(100, page.limit());
        ParcelSummary last = page.items().get(99);
        assertEquals("PP-000100", last.parcelId());
        assertEquals("DELIVERED", last.status());
    }

    @Test
    void listStatusFilterReturnsThirtyFortyThirty() {
        assertEquals(30, countWalking(Optional.of(ParcelStatus.CREATED), 7));
        assertEquals(40, countWalking(Optional.of(ParcelStatus.IN_TRANSIT), 15));
        assertEquals(30, countWalking(Optional.of(ParcelStatus.DELIVERED), 100));
        assertEquals(100, countWalking(Optional.empty(), 33));
    }

    private int countWalking(Optional<ParcelStatus> filter, int limit) {
        int count = 0;
        String previous = "";
        String cursor = null;
        for (int guard = 0; guard < 200; guard++) {
            ParcelPage page = service.list(filter, limit, cursor);
            for (ParcelSummary s : page.items()) {
                filter.ifPresent(f -> assertEquals(f.name(), s.status()));
                assertTrue(s.parcelId().compareTo(previous) > 0);
                previous = s.parcelId();
                count++;
            }
            cursor = page.nextCursor();
            if (cursor == null) {
                return count;
            }
        }
        throw new AssertionError("list did not end");
    }

    @Test
    void listNextCursorIsNullWhenTheFilteredRemainderFitsExactly() {
        ParcelPage page = service.list(Optional.of(ParcelStatus.DELIVERED), 30, null);
        assertEquals(30, page.items().size());
        assertNull(page.nextCursor());
        ParcelPage shorter = service.list(Optional.of(ParcelStatus.DELIVERED), 29, null);
        assertEquals(29, shorter.items().size());
        assertNotNull(shorter.nextCursor());
        ParcelPage rest = service.list(Optional.of(ParcelStatus.DELIVERED), 29, shorter.nextCursor());
        assertEquals(1, rest.items().size());
        assertNull(rest.nextCursor());
    }

    @Test
    void listRejectsBadInputAndAcceptsANullFilter() {
        assertError(400, "invalid_limit", () -> service.list(Optional.empty(), 0, null));
        assertError(400, "invalid_limit", () -> service.list(Optional.empty(), 101, null));
        assertError(400, "invalid_cursor", () -> service.list(Optional.empty(), 20, "not-a-cursor"));
        assertError(400, "invalid_cursor", () -> service.list(Optional.empty(), 20, Cursor.encodeSeq(3)));
        assertEquals(20, service.list(null, 20, null).items().size());
        assertEquals(20, service.list(Optional.empty(), 20, "").items().size());
        assertTrue(service.list(Optional.empty(), 20, Cursor.encodeId("PP-000100")).items().isEmpty());
    }

    // ------------------------------------------------------------------------------------------ addEvent

    @Test
    void addEventHappyPathAppendsAndUpdatesTheParcel() {
        AddEventResult r = service.addEvent(CREATED_PARCEL, cmd("evt-0000001", "IN_TRANSIT", "Aster Hub", "picked up"));
        assertFalse(r.replayed());
        assertEquals("evt-0000001", r.eventId());
        assertEquals(2, r.event().seq());
        assertEquals("IN_TRANSIT", r.event().status());
        assertEquals("Aster Hub", r.event().location());
        assertEquals("picked up", r.event().note());
        assertEquals("2026-02-01T10:15:30Z", r.event().occurredAt());

        TrackingView v = service.tracking(CREATED_PARCEL);
        assertEquals("IN_TRANSIT", v.status());
        assertEquals(2, v.eventCount());
        assertEquals(r.event(), v.lastEvent());
        assertEquals("2026-01-04T00:00:00Z", v.estimatedDelivery());
        assertEquals(384, service.eventCount());
        assertEquals(100, service.parcelCount());
    }

    @Test
    void aNullNoteIsStoredAsAnEmptyString() {
        AddEventResult r = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000002", "IN_TRANSIT", "Birch Depot", null));
        assertEquals("", r.event().note());
    }

    @Test
    void deliveringClearsTheEstimateAndBlocksFurtherEvents() {
        AddEventResult r = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000003", "DELIVERED", "Northvale", "left at door"));
        assertFalse(r.replayed());
        TrackingView v = service.tracking(TRANSIT_PARCEL);
        assertEquals("DELIVERED", v.status());
        assertNull(v.estimatedDelivery());
        assertError(409, "already_delivered", () -> service.courierFor(TRANSIT_PARCEL));
        assertError(409, "invalid_transition",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000004", "IN_TRANSIT", "Aster Hub", null)));
        assertError(409, "invalid_transition",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000005", "DELIVERED", "Aster Hub", null)));
    }

    @Test
    void theSameEventIdWithTheSameContentIsAReplay() {
        EventCommand command = cmd("evt-0000006", "IN_TRANSIT", "Cedar Hub", "scan");
        AddEventResult first = service.addEvent(TRANSIT_PARCEL, command);
        int countAfterFirst = service.tracking(TRANSIT_PARCEL).eventCount();
        AddEventResult second = service.addEvent(TRANSIT_PARCEL, command);
        assertFalse(first.replayed());
        assertTrue(second.replayed());
        assertEquals(first.event(), second.event());
        assertEquals(countAfterFirst, service.tracking(TRANSIT_PARCEL).eventCount());
        assertEquals(384, service.eventCount());
    }

    @Test
    void aReplayWithANullNoteMatchesTheStoredEmptyNote() {
        service.addEvent(TRANSIT_PARCEL, cmd("evt-0000007", "IN_TRANSIT", "Cedar Hub", null));
        AddEventResult again = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000007", "IN_TRANSIT", "Cedar Hub", ""));
        assertTrue(again.replayed());
    }

    @Test
    void aReplayStillWorksAfterTheParcelWasDelivered() {
        EventCommand delivered = cmd("evt-0000008", "DELIVERED", "Northvale", "ok");
        service.addEvent(TRANSIT_PARCEL, delivered);
        // The transition rule would now refuse it, but the idempotency check comes first.
        assertTrue(service.addEvent(TRANSIT_PARCEL, delivered).replayed());
    }

    @Test
    void theSameEventIdWithDifferentContentIsRejected() {
        service.addEvent(TRANSIT_PARCEL, cmd("evt-0000009", "IN_TRANSIT", "Cedar Hub", "scan"));
        int count = service.tracking(TRANSIT_PARCEL).eventCount();
        assertError(409, "event_id_reused",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000009", "IN_TRANSIT", "Dune Depot", "scan")));
        assertError(409, "event_id_reused",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000009", "IN_TRANSIT", "Cedar Hub", "other")));
        assertError(409, "event_id_reused",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000009", "DELIVERED", "Cedar Hub", "scan")));
        assertEquals(count, service.tracking(TRANSIT_PARCEL).eventCount());
    }

    @Test
    void eventIdsAreScopedPerParcel() {
        AddEventResult a = service.addEvent(TRANSIT_PARCEL, cmd("shared-event-id", "IN_TRANSIT", "Cedar Hub", null));
        AddEventResult b = service.addEvent("PP-000041", cmd("shared-event-id", "IN_TRANSIT", "Cedar Hub", null));
        assertFalse(a.replayed());
        assertFalse(b.replayed());
    }

    @Test
    void invalidTransitionsAreRejectedAndNothingIsAppended() {
        // CREATED can never be posted, whatever the current status
        assertError(409, "invalid_transition",
                () -> service.addEvent(CREATED_PARCEL, cmd("evt-0000010", "CREATED", "Aster Hub", null)));
        assertError(409, "invalid_transition",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000011", "CREATED", "Aster Hub", null)));
        assertError(409, "invalid_transition",
                () -> service.addEvent(DELIVERED_PARCEL, cmd("evt-0000012", "CREATED", "Aster Hub", null)));
        // CREATED -> DELIVERED is not allowed, DELIVERED is final
        assertError(409, "invalid_transition",
                () -> service.addEvent(CREATED_PARCEL, cmd("evt-0000013", "DELIVERED", "Aster Hub", null)));
        assertError(409, "invalid_transition",
                () -> service.addEvent(DELIVERED_PARCEL, cmd("evt-0000014", "IN_TRANSIT", "Aster Hub", null)));
        assertError(409, "invalid_transition",
                () -> service.addEvent(DELIVERED_PARCEL, cmd("evt-0000015", "DELIVERED", "Aster Hub", null)));
        assertEquals(383, service.eventCount());
        assertEquals("CREATED", service.tracking(CREATED_PARCEL).status());
    }

    @Test
    void aRejectedEventIdCanBeUsedAgainWithAValidTransition() {
        assertError(409, "invalid_transition",
                () -> service.addEvent(CREATED_PARCEL, cmd("evt-0000016", "DELIVERED", "Aster Hub", null)));
        AddEventResult r = service.addEvent(CREATED_PARCEL, cmd("evt-0000016", "IN_TRANSIT", "Aster Hub", null));
        assertFalse(r.replayed());
    }

    @Test
    void addEventValidatesTheParcelId() {
        EventCommand ok = cmd("evt-0000017", "IN_TRANSIT", "Aster Hub", null);
        assertError(400, "invalid_parcel_id", () -> service.addEvent("PP-12", ok));
        assertError(400, "invalid_parcel_id", () -> service.addEvent(null, ok));
        assertError(404, "parcel_not_found", () -> service.addEvent("PP-000999", ok));
    }

    @Test
    void addEventValidatesTheEventId() {
        String[] bad = {null, "", "short", "1234567", "a".repeat(65), "has space 123", "bad/char/id", "emoji-id-éé"};
        for (String id : bad) {
            assertError(400, "invalid_request",
                    () -> service.addEvent(TRANSIT_PARCEL, cmd(id, "IN_TRANSIT", "Aster Hub", null)));
        }
        assertFalse(service.addEvent(TRANSIT_PARCEL, cmd("12345678", "IN_TRANSIT", "Aster Hub", null)).replayed());
        assertFalse(service.addEvent(TRANSIT_PARCEL, cmd("a".repeat(64), "IN_TRANSIT", "Aster Hub", null)).replayed());
        assertFalse(service.addEvent(TRANSIT_PARCEL, cmd("A.b_c-d.e_f-1", "IN_TRANSIT", "Aster Hub", null)).replayed());
    }

    @Test
    void addEventValidatesTheStatus() {
        assertError(400, "invalid_request",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000018", null, "Aster Hub", null)));
        String[] unknown = {"", "LOST", "in_transit", "In_Transit", " IN_TRANSIT", "IN_TRANSIT ", "DELIVERED!"};
        for (String status : unknown) {
            assertError(400, "invalid_status",
                    () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000019", status, "Aster Hub", null)));
        }
    }

    @Test
    void addEventValidatesTheLocation() {
        String[] bad = {null, "", "<script>", "Aster;Hub", "x".repeat(61), "café", "line\nbreak"};
        for (String location : bad) {
            assertError(400, "invalid_request",
                    () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000020", "IN_TRANSIT", location, null)));
        }
        assertFalse(service.addEvent(TRANSIT_PARCEL, cmd("evt-0000021", "IN_TRANSIT", "x".repeat(60), null)).replayed());
        assertFalse(service.addEvent(TRANSIT_PARCEL, cmd("evt-0000022", "IN_TRANSIT", "St. John's, Hub-2", null)).replayed());
    }

    @Test
    void addEventValidatesTheNote() {
        assertError(400, "invalid_request",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000023", "IN_TRANSIT", "Aster Hub", "n".repeat(201))));
        assertError(400, "invalid_request",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000024", "IN_TRANSIT", "Aster Hub", "two\nlines")));
        assertError(400, "invalid_request",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000025", "IN_TRANSIT", "Aster Hub", "tab\there")));
        assertError(400, "invalid_request",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000026", "IN_TRANSIT", "Aster Hub", "nul\u0000char")));
        AddEventResult r = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000027", "IN_TRANSIT", "Aster Hub", "n".repeat(200)));
        assertEquals(200, r.event().note().length());
    }

    @Test
    void addEventRejectsAMissingCommand() {
        assertError(400, "invalid_request", () -> service.addEvent(TRANSIT_PARCEL, null));
    }

    @Test
    void validationOrderIsParcelThenEventIdThenStatusThenLocationThenNoteThenTransition() {
        // unknown parcel wins over everything in the body
        assertError(404, "parcel_not_found", () -> service.addEvent("PP-000999", cmd(null, null, null, null)));
        // eventId before status
        assertError(400, "invalid_request", () -> service.addEvent(TRANSIT_PARCEL, cmd("bad", "LOST", "<>", "x")));
        // status before location
        assertError(400, "invalid_status",
                () -> service.addEvent(TRANSIT_PARCEL, cmd("evt-0000028", "LOST", "<>", "x".repeat(300))));
        // all fields valid, only the transition is wrong: transition (409) comes last
        assertError(409, "invalid_transition",
                () -> service.addEvent(DELIVERED_PARCEL, cmd("evt-0000029", "IN_TRANSIT", "Aster Hub", null)));
        // a field violation wins over a transition violation
        assertError(400, "invalid_request",
                () -> service.addEvent(DELIVERED_PARCEL, cmd("evt-0000030", "IN_TRANSIT", "<>", null)));
    }

    @Test
    void occurredAtIsTheClockInstantTruncatedToSeconds() {
        AddEventResult r = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000031", "IN_TRANSIT", "Aster Hub", null));
        assertEquals("2026-02-01T10:15:30Z", r.event().occurredAt());
        assertFalse(r.event().occurredAt().contains("."));
    }

    // ------------------------------------------------------------------------------------------ courierFor, reset

    @Test
    void courierForReturnsTheAssignedCourierOrRefusesDelivered() {
        assertEquals("CR-02", service.courierFor(CREATED_PARCEL));
        assertEquals("CR-01", service.courierFor(SPECIAL_PARCEL));
        assertError(409, "already_delivered", () -> service.courierFor(DELIVERED_PARCEL));
        assertError(400, "invalid_parcel_id", () -> service.courierFor("PP-12"));
        assertError(404, "parcel_not_found", () -> service.courierFor("PP-000999"));
    }

    @Test
    void resetRestoresTheFixtureAndForgetsEventIds() {
        service.addEvent(TRANSIT_PARCEL, cmd("evt-0000032", "DELIVERED", "Northvale", null));
        service.addEvent(CREATED_PARCEL, cmd("evt-0000033", "IN_TRANSIT", "Aster Hub", null));
        assertEquals(385, service.eventCount());

        service.reset();

        assertEquals(100, service.parcelCount());
        assertEquals(383, service.eventCount());
        assertEquals("IN_TRANSIT", service.tracking(TRANSIT_PARCEL).status());
        assertEquals("CREATED", service.tracking(CREATED_PARCEL).status());
        assertEquals(45, service.tracking(SPECIAL_PARCEL).eventCount());
        // the event id is forgotten: the same id is a fresh append, not a replay
        AddEventResult again = service.addEvent(TRANSIT_PARCEL, cmd("evt-0000032", "DELIVERED", "Northvale", null));
        assertFalse(again.replayed());
    }

    // ------------------------------------------------------------------------------------------ concurrency

    @Test
    void concurrentAppendsGiveContiguousUniqueSequenceNumbers() throws Exception {
        final int threads = 16;
        final int perThread = 25;
        final int initial = service.tracking(TRANSIT_PARCEL).eventCount();
        final CyclicBarrier start = new CyclicBarrier(threads);
        final ConcurrentLinkedQueue<Integer> seqs = new ConcurrentLinkedQueue<>();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final int thread = t;
                Callable<Integer> worker = () -> {
                    start.await(30, TimeUnit.SECONDS);
                    int done = 0;
                    for (int n = 0; n < perThread; n++) {
                        String id = String.format("t%02d-n%02d-concurrent", thread, n);
                        AddEventResult r = service.addEvent(TRANSIT_PARCEL, cmd(id, "IN_TRANSIT", "Aster Hub", "load"));
                        assertFalse(r.replayed());
                        seqs.add(r.event().seq());
                        done++;
                    }
                    return done;
                };
                futures.add(executor.submit(worker));
            }
            for (Future<Integer> f : futures) {
                assertEquals(perThread, f.get(60, TimeUnit.SECONDS));
            }
        } finally {
            executor.shutdownNow();
        }

        int total = threads * perThread;
        assertEquals(total, seqs.size());
        Set<Integer> unique = new HashSet<>(seqs);
        assertEquals(total, unique.size(), "duplicate seq values");
        for (int seq = initial + 1; seq <= initial + total; seq++) {
            assertTrue(unique.contains(seq), "missing seq " + seq);
        }
        TrackingView v = service.tracking(TRANSIT_PARCEL);
        assertEquals(initial + total, v.eventCount());
        assertEquals(initial + total, v.lastEvent().seq());
        List<Integer> history = allSeqs(TRANSIT_PARCEL);
        assertEquals(initial + total, history.size());
        for (int i = 0; i < history.size(); i++) {
            assertEquals(i + 1, history.get(i));
        }
        assertEquals(383 + total, service.eventCount());
    }

    @Test
    void concurrentPostsOfTheSameEventIdAppendExactlyOnce() throws Exception {
        final int threads = 16;
        final String parcel = "PP-000041";
        final int initial = service.tracking(parcel).eventCount();
        final EventCommand command = cmd("same-event-for-all", "IN_TRANSIT", "Aster Hub", "race");
        final CyclicBarrier start = new CyclicBarrier(threads);
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        int fresh = 0;
        int replays = 0;
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                Callable<Boolean> worker = () -> {
                    start.await(30, TimeUnit.SECONDS);
                    return service.addEvent(parcel, command).replayed();
                };
                futures.add(executor.submit(worker));
            }
            for (Future<Boolean> f : futures) {
                if (f.get(60, TimeUnit.SECONDS)) {
                    replays++;
                } else {
                    fresh++;
                }
            }
        } finally {
            executor.shutdownNow();
        }
        assertEquals(1, fresh);
        assertEquals(threads - 1, replays);
        assertEquals(initial + 1, service.tracking(parcel).eventCount());
    }
}
