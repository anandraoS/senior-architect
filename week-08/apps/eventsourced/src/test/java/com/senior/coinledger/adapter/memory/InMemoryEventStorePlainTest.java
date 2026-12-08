package com.senior.coinledger.adapter.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoredEvent;

/** Plain test of the in-memory event store: positions, versions, duplicate before conflict, reads, reset, concurrency. */
class InMemoryEventStorePlainTest {

    private InMemoryEventStore store;

    @BeforeEach
    void create() {
        // A fixed clock with a fractional second: recordedAt must come out truncated to whole seconds.
        store = new InMemoryEventStore(Clock.fixed(Instant.parse("2026-01-01T00:00:00.987Z"), ZoneOffset.UTC));
    }

    private static NewEvent event(String commandId) {
        return new NewEvent("PointsEarned", 2, "{\"points\":10,\"reason\":\"UNSPECIFIED\"}", commandId);
    }

    private static StoredEvent appended(AppendOutcome outcome) {
        AppendOutcome.Appended appended = assertInstanceOf(AppendOutcome.Appended.class, outcome);
        return appended.event();
    }

    @Test
    void appendAssignsGlobalPositionsEventIdsAndPerMemberVersions() {
        StoredEvent first = appended(store.append("M1", 0, event("c-1")));
        StoredEvent second = appended(store.append("M2", 0, event("c-1")));
        StoredEvent third = appended(store.append("M1", 1, event("c-2")));
        assertEquals(1L, first.position());
        assertEquals("EV-000001", first.eventId());
        assertEquals(1, first.version());
        assertEquals(2L, second.position());
        assertEquals("EV-000002", second.eventId());
        assertEquals(1, second.version());
        assertEquals(3L, third.position());
        assertEquals("EV-000003", third.eventId());
        assertEquals(2, third.version());
        assertEquals("2026-01-01T00:00:00Z", first.recordedAt());
        assertEquals("PointsEarned", first.type());
        assertEquals(2, first.schemaVersion());
        assertEquals("c-1", first.commandId());
    }

    @Test
    void conflictCarriesTheActualCurrentVersion() {
        appended(store.append("M1", 0, event("c-1")));
        appended(store.append("M1", 1, event("c-2")));
        AppendOutcome.Conflict stale = assertInstanceOf(AppendOutcome.Conflict.class, store.append("M1", 1, event("c-3")));
        assertEquals(2, stale.actualVersion());
        AppendOutcome.Conflict ahead = assertInstanceOf(AppendOutcome.Conflict.class, store.append("M1", 7, event("c-3")));
        assertEquals(2, ahead.actualVersion());
        assertEquals(2, store.currentVersion("M1"));
        assertEquals(2L, store.headPosition());
    }

    @Test
    void duplicateIsReportedBeforeConflict() {
        StoredEvent original = appended(store.append("M1", 0, event("c-1")));
        appended(store.append("M1", 1, event("c-2")));
        // Same command id with the version the client first saw, and with a hopelessly wrong version: both are Duplicate.
        AppendOutcome.Duplicate sameVersion = assertInstanceOf(AppendOutcome.Duplicate.class, store.append("M1", 0, event("c-1")));
        AppendOutcome.Duplicate wrongVersion = assertInstanceOf(AppendOutcome.Duplicate.class, store.append("M1", 99, event("c-1")));
        assertEquals(original, sameVersion.existing());
        assertEquals(original, wrongVersion.existing());
        assertEquals(2L, store.headPosition());
    }

    @Test
    void theSameCommandIdOnAnotherMemberIsAnotherCommand() {
        appended(store.append("M1", 0, event("c-1")));
        StoredEvent other = appended(store.append("M2", 0, event("c-1")));
        assertEquals(2L, other.position());
        assertEquals("M2", other.memberId());
    }

    @Test
    void loadStreamReturnsVersionsAfterTheGivenOneInAscendingOrder() {
        for (int i = 0; i < 4; i++) {
            appended(store.append("M1", i, event("c-" + i)));
        }
        appended(store.append("M2", 0, event("x-0")));
        assertEquals(List.of(1, 2, 3, 4), versions(store.loadStream("M1", 0)));
        assertEquals(List.of(3, 4), versions(store.loadStream("M1", 2)));
        assertTrue(store.loadStream("M1", 4).isEmpty());
        assertTrue(store.loadStream("M1", 50).isEmpty());
        assertTrue(store.loadStream("M9", 0).isEmpty());
        assertEquals(List.of(1, 2, 3, 4), versions(store.loadStream("M1", -3)));
    }

    @Test
    void readAfterReturnsPositionsAfterTheGivenOneAscendingAtMostLimit() {
        for (int i = 0; i < 5; i++) {
            appended(store.append(i % 2 == 0 ? "M1" : "M2", i / 2, event("c-" + i)));
        }
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), positions(store.readAfter(0, 100)));
        assertEquals(List.of(3L, 4L), positions(store.readAfter(2, 2)));
        assertEquals(List.of(5L), positions(store.readAfter(4, 10)));
        assertTrue(store.readAfter(5, 10).isEmpty());
        assertTrue(store.readAfter(99, 10).isEmpty());
        assertTrue(store.readAfter(0, 0).isEmpty());
    }

    @Test
    void lookupsAndMemberListAnswerForKnownAndUnknownIds() {
        assertEquals(0, store.currentVersion("M1"));
        assertEquals(0L, store.headPosition());
        assertTrue(store.memberIds().isEmpty());
        assertTrue(store.findByCommand("M1", "c-1").isEmpty());
        assertTrue(store.findByEventId("EV-000001").isEmpty());

        appended(store.append("M10", 0, event("c-1")));
        StoredEvent m2 = appended(store.append("M2", 0, event("c-1")));
        appended(store.append("M1", 0, event("c-1")));
        // Numeric order of the id, not text order: M1, M2, M10.
        assertEquals(List.of("M1", "M2", "M10"), store.memberIds());
        assertEquals(m2, store.findByCommand("M2", "c-1").orElseThrow());
        assertEquals(m2, store.findByEventId("EV-000002").orElseThrow());
        assertTrue(store.findByCommand("M2", "c-404").isEmpty());
        assertTrue(store.findByEventId("EV-000099").isEmpty());
    }

    @Test
    void recentReturnsTheLastEventsOldestFirstOptionallyForOneMember() {
        for (int i = 0; i < 6; i++) {
            appended(store.append(i % 2 == 0 ? "M1" : "M2", i / 2, event("c-" + i)));
        }
        assertEquals(List.of(4L, 5L, 6L), positions(store.recent(null, 3)));
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L, 6L), positions(store.recent(null, 1000)));
        assertEquals(List.of(3L, 5L), positions(store.recent("M1", 2)));
        assertTrue(store.recent("M9", 10).isEmpty());
        assertTrue(store.recent(null, 0).isEmpty());
    }

    @Test
    void resetRestartsEverythingIncludingThePositionCounterAndTheDedupeIndex() {
        appended(store.append("M1", 0, event("c-1")));
        appended(store.append("M1", 1, event("c-2")));
        store.reset();
        assertEquals(0L, store.headPosition());
        assertEquals(0, store.currentVersion("M1"));
        assertTrue(store.memberIds().isEmpty());
        assertTrue(store.findByCommand("M1", "c-1").isEmpty());
        StoredEvent again = appended(store.append("M1", 0, event("c-1")));
        assertEquals(1L, again.position());
        assertEquals("EV-000001", again.eventId());
        assertEquals(1, again.version());
    }

    @Test
    @Timeout(30)
    void concurrentWritersOnOneMemberProduceContiguousVersionsAndGapFreePositions() throws Exception {
        int threads = 8;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final String commandId = "thread-" + t;
                Callable<Integer> writer = () -> {
                    go.await();
                    int conflicts = 0;
                    // The optimistic-concurrency loop a command handler runs: read the version, try, retry on Conflict.
                    while (true) {
                        AppendOutcome outcome = store.append("M1", store.currentVersion("M1"), event(commandId));
                        if (outcome instanceof AppendOutcome.Appended) {
                            return conflicts;
                        }
                        assertInstanceOf(AppendOutcome.Conflict.class, outcome);
                        conflicts++;
                    }
                };
                futures.add(pool.submit(writer));
            }
            go.countDown();
            for (Future<Integer> future : futures) {
                future.get(20, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        List<StoredEvent> stream = store.loadStream("M1", 0);
        assertEquals(threads, stream.size());
        for (int i = 0; i < threads; i++) {
            assertEquals(i + 1, stream.get(i).version());
            assertEquals(i + 1L, stream.get(i).position());
        }
        assertEquals(threads, store.currentVersion("M1"));
        assertFalse(store.readAfter(0, 100).isEmpty());
    }

    private static List<Integer> versions(List<StoredEvent> events) {
        List<Integer> result = new ArrayList<>();
        for (StoredEvent e : events) {
            result.add(e.version());
        }
        return result;
    }

    private static List<Long> positions(List<StoredEvent> events) {
        List<Long> result = new ArrayList<>();
        for (StoredEvent e : events) {
            result.add(e.position());
        }
        return result;
    }
}
