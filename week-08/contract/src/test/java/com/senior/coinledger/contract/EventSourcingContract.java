package com.senior.coinledger.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.senior.coinledger.contract.ContractClient.Response;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * Black-box contract suite of the EVENT-SOURCED application only (role: the executable definition of the event-sourcing
 * behaviour of brief sections 3.1 to 3.3: idempotent commands, optimistic concurrency, time travel, the raw event log,
 * schema evolution by upcasting, the delayed and disturbed projection, rebuild, reconciliation and snapshots).
 *
 * <p>It extends {@link LedgerContract}, so the baseline contract is also run against the event-sourced app. Every test
 * starts from an empty store ({@code POST /lab/reset} in the inherited {@code @BeforeEach}, which also clears the paused
 * flag, the held events, the counters and the snapshots). Tests that pause the projector wait for the in-flight pass
 * to finish by calling {@code GET /lab/projection/status}, which takes the projector lock, and resume in a
 * {@code finally} block. No test depends on the timing of the worker: it either polls with a bound
 * ({@link #awaitProjection(String, int)}, {@link #awaitCaughtUp()}) or drives the projector itself with the lab
 * {@code step} endpoint while the worker is paused. The suite requires {@code coinledger.projection.mode=auto}.
 * GENERATED / NOT EXECUTED.
 */
public abstract class EventSourcingContract extends LedgerContract {

    private static final List<String> EVENT_FIELDS = List.of("position", "eventId", "memberId", "version", "type",
            "schemaVersion", "commandId", "recordedAt", "payload");
    private static final List<String> STEP_FIELDS =
            List.of("applied", "heldOutOfOrder", "duplicatesIgnored", "checkpoint", "headPosition");
    private static final List<String> STATUS_FIELDS = List.of("mode", "paused", "checkpoint", "headPosition",
            "lagEvents", "applied", "duplicatesIgnored", "outOfOrderHeld", "heldNow", "rebuilds");
    private static final List<String> RECONCILE_FIELDS = List.of("consistent", "members");
    private static final List<String> RECONCILE_MEMBER_FIELDS = List.of("memberId", "headVersion", "replayBalance",
            "projectionVersion", "projectionBalance", "lagging", "snapshotVersion", "snapshotBalance", "ok", "problems");
    private static final List<String> SNAPSHOT_FIELDS = List.of("memberId", "version", "balance");

    // ----------------------------------------------------------------------------- idempotent commands (replay)

    @Test
    void aDuplicateCommandReplaysWith200TheSameBodyAndTheReplayHeader() {
        Response first = earn("M1", "c-0001", 100, "Welcome bonus", null);
        assertCommand(first, 201, "M1", 1, "PointsEarned", 100, 100);
        assertNull(first.header("Idempotent-Replay"), "the first answer is not a replay");

        // The repeated request names no reason: the reason is not part of the dedupe key, only type and points are.
        Response again = earn("M1", "c-0001", 100);
        assertEquals(200, again.status(), again.body());
        assertEquals(first.body(), again.body(), "a replay answers the SAME body as the original response");
        assertEquals("true", again.header("Idempotent-Replay"), "the replay header");
        Response third = earn("M1", "c-0001", 100, "Another reason", null);
        assertEquals(200, third.status(), third.body());
        assertEquals(first.body(), third.body());

        assertEquals(1, events("M1").size(), "nothing is appended by a replay");
        assertWallet("M1", 100, 1);
    }

    @Test
    void aReplayAnswersTheBalanceAtThatVersionNotTheCurrentBalance() {
        Response e1 = earn("M1", "c-1", 100);
        Response r2 = redeem("M1", "c-2", 30);
        assertEquals(201, earn("M1", "c-3", 5).status());
        assertWallet("M1", 75, 3);

        Response replayEarn = earn("M1", "c-1", 100);
        assertCommand(replayEarn, 200, "M1", 1, "PointsEarned", 100, 100);
        assertEquals(e1.body(), replayEarn.body());
        assertEquals("EV-000001", Json.str(Json.tree(replayEarn.body()), "eventId"), "the stored event's id");
        assertEquals("true", replayEarn.header("Idempotent-Replay"));

        Response replayRedeem = redeem("M1", "c-2", 30);
        assertCommand(replayRedeem, 200, "M1", 2, "PointsRedeemed", 30, 70);
        assertEquals(r2.body(), replayRedeem.body());
        assertEquals("EV-000002", Json.str(Json.tree(replayRedeem.body()), "eventId"));
        assertEquals("true", replayRedeem.header("Idempotent-Replay"));

        assertEquals(3, events("M1").size(), "still three events");
        assertWallet("M1", 75, 3);
    }

    @Test
    void aReplayIsJudgedBeforeTheVersionCheckAndBeforeTheDomainRule() {
        Response e1 = earn("M1", "c-1", 100);
        Response r2 = redeem("M1", "c-2", 100);
        assertCommand(r2, 201, "M1", 2, "PointsRedeemed", 100, 0);

        // The balance is now 0: a fresh redeem of 100 would be insufficient_points and expectedVersion 0 is stale, yet
        // the replay check comes first (brief section 3.1, order of checks).
        Response replayRedeem = redeem("M1", "c-2", 100, null, 0);
        assertEquals(200, replayRedeem.status(), replayRedeem.body());
        assertEquals(r2.body(), replayRedeem.body());
        Response replayEarn = earn("M1", "c-1", 100, null, 7);
        assertEquals(200, replayEarn.status(), replayEarn.body());
        assertEquals(e1.body(), replayEarn.body());

        assertEquals(2, events("M1").size());
        assertWallet("M1", 0, 2);
    }

    @Test
    void theSameCommandIdWithOtherPointsOrAnotherTypeAnswers409CommandConflict() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());

        assertError(earn("M1", "c-1", 101), 409, "command_conflict", "same id, other points (earn)");
        assertError(redeem("M1", "c-2", 31), 409, "command_conflict", "same id, other points (redeem)");
        assertError(redeem("M1", "c-1", 100), 409, "command_conflict", "same id, redeem instead of earn");
        assertError(earn("M1", "c-2", 30), 409, "command_conflict", "same id, earn instead of redeem");
        // A conflicting command is judged before the expectedVersion check.
        assertError(earn("M1", "c-1", 101, null, 99), 409, "command_conflict", "conflict beats a stale expectedVersion");
        // The points range is judged before the replay lookup.
        assertError(earn("M1", "c-1", 0), 422, "invalid_points", "points range beats the replay lookup");

        assertEquals(2, events("M1").size(), "no conflicting command appended anything");
        assertWallet("M1", 70, 2);
    }

    // ------------------------------------------------------------------------------- optimistic concurrency

    @Test
    void staleAndFutureExpectedVersionsAnswer409VersionConflictNamingTheCurrentVersion() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());

        for (int stale : new int[] {0, 1, 3, 5}) {
            Response r = earn("M1", "c-3", 10, null, stale);
            assertError(r, 409, "version_conflict", "expectedVersion " + stale + " on a stream at version 2");
            assertTrue(message(r).contains("2"), "the message names the current version 2: " + r.body());
        }
        Response redeem = redeem("M1", "c-3", 10, null, 5);
        assertError(redeem, 409, "version_conflict", "redeem with a future expectedVersion");
        assertTrue(message(redeem).contains("2"), "the message names the current version 2: " + redeem.body());

        assertEquals(2, events("M1").size(), "no rejected command appended anything");
        assertWallet("M1", 70, 2);
        // The right value is accepted and advances the stream.
        assertCommand(earn("M1", "c-3", 10, null, 2), 201, "M1", 3, "PointsEarned", 10, 80);
    }

    @Test
    void expectedVersionIsJudgedAfterTheMemberLookupAndBeforeTheDomainRule() {
        // 404 first: redeem for a member without events, whatever the expectedVersion.
        assertError(redeem("M9", "c-1", 5, null, 3), 404, "member_not_found", "member lookup before expectedVersion");
        // For an earn on a fresh member the current version is 0, so 5 is stale and the message names 0.
        Response fresh = earn("M9", "c-1", 5, null, 5);
        assertError(fresh, 409, "version_conflict", "expectedVersion 5 on an empty stream");
        assertTrue(message(fresh).contains("0"), "the message names the current version 0: " + fresh.body());
        assertEquals(List.of(), memberIds(), "a rejected command creates no stream");

        assertEquals(201, earn("M1", "c-1", 100).status());
        // 409 before 422: a stale expectedVersion beats insufficient points; the right one reaches the domain rule.
        assertError(redeem("M1", "c-2", 500, null, 99), 409, "version_conflict", "version conflict before the domain rule");
        assertError(redeem("M1", "c-2", 500, null, 1), 422, "insufficient_points", "domain rule with the right version");
        // Neither rejection was remembered: c-2 is a fresh command, a 201 and not a 200 replay.
        assertCommand(redeem("M1", "c-2", 30, null, 1), 201, "M1", 2, "PointsRedeemed", 30, 70);
        // A command rejected for a stale version is not remembered either.
        assertError(earn("M1", "c-9", 5, null, 7), 409, "version_conflict", "stale version");
        assertCommand(earn("M1", "c-9", 5, null, 2), 201, "M1", 3, "PointsEarned", 5, 75);
    }

    @Test
    @Timeout(90)
    void parallelRedeemsWithoutExpectedVersionKeepTheInvariantAndContiguousVersionsInTheStore() throws Exception {
        assertEquals(201, earn("M1", "c-seed", 100).status());
        List<Callable<Response>> jobs = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            final String commandId = "p-" + i;
            jobs.add(() -> redeem("M1", commandId, 30));
        }
        int created = 0;
        for (Response r : inParallel(jobs)) {
            if (r.status() == 201) {
                created++;
            } else if (r.status() == 409) {
                assertError(r, 409, "version_conflict", "a loser after the bounded retries");
            } else {
                assertError(r, 422, "insufficient_points", "a losing redeem");
            }
        }
        // 100 allows at most three redeems of 30; under contention fewer may win (3 attempts in total, then 409).
        assertTrue(created >= 1 && created <= 3, "between one and three redeems succeed but " + created + " did");

        // The stored events are the truth: contiguous versions, ascending positions, distinct command ids, and a replay
        // that never dips below zero and ends at the reported balance.
        JsonNode events = events("M1");
        assertEquals(1 + created, events.size(), "the seed earn and the winning redeems");
        Set<String> commandIds = new HashSet<>();
        long lastPosition = 0;
        long replayed = 0;
        for (int i = 0; i < events.size(); i++) {
            JsonNode event = events.path(i);
            assertEquals((long) (i + 1), Json.num(event, "version"), "versions are contiguous from 1");
            long position = Json.num(event, "position");
            assertTrue(position > lastPosition, "positions ascend: " + position + " after " + lastPosition);
            lastPosition = position;
            assertTrue(commandIds.add(Json.str(event, "commandId")), "command ids are distinct");
            long points = Json.num(event.path("payload"), "points");
            replayed += "PointsEarned".equals(Json.str(event, "type")) ? points : -points;
            assertTrue(replayed >= 0L, "the balance never dips below zero, at version " + (i + 1));
        }
        assertEquals(100L - 30L * created, replayed, "the stored events replay to the reported balance");
        assertWallet("M1", 100L - 30L * created, 1L + created);
    }

    @Test
    void theStoryGetsTheFixtureEventIdsOfTheEventStore() {
        assertEquals("EV-000001", Json.str(Json.tree(earn("M1", "c-0001", 100).body()), "eventId"),
                "the first event after a reset is position 1");
        assertEquals("EV-000002", Json.str(Json.tree(redeem("M1", "c-0002", 30).body()), "eventId"));
        // Positions are global: a second member continues the sequence while its own version starts at 1.
        JsonNode other = Json.tree(earn("M2", "c-0003", 5).body());
        assertEquals("EV-000003", Json.str(other, "eventId"));
        assertEquals(1L, Json.num(other, "version"));
        awaitProjection("M1", 2);
        JsonNode entries = history("M1").path("entries");
        assertEquals("EV-000001", Json.str(entries.path(0), "eventId"), "history carries the event ids");
        assertEquals("EV-000002", Json.str(entries.path(1), "eventId"));
    }

    @Test
    @Timeout(90)
    void parallelDuplicateCommandsAppendExactlyOneEvent() throws Exception {
        List<Callable<Response>> jobs = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            jobs.add(() -> earn("M1", "c-same", 100));
        }
        List<Response> responses = inParallel(jobs);
        Response created = null;
        int createdCount = 0;
        for (Response r : responses) {
            if (r.status() == 201) {
                created = r;
                createdCount++;
            }
        }
        assertEquals(1, createdCount, "exactly one request creates the event");
        assertNotNull(created);
        for (Response r : responses) {
            if (r != created) {
                assertEquals(200, r.status(), "every other request is a replay: " + r.body());
                assertEquals("true", r.header("Idempotent-Replay"));
                assertEquals(created.body(), r.body(), "a replay carries the original body");
            }
        }
        assertEquals(1, events("M1").size(), "one stored event");
        assertWallet("M1", 100, 1);
    }

    @Test
    @Timeout(90)
    void parallelWritersWithTheSameExpectedVersionLetExactlyOneWin() throws Exception {
        List<Callable<Response>> jobs = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            final String commandId = "w-" + i;
            jobs.add(() -> earn("M1", commandId, 10, null, 0));
        }
        int winners = 0;
        for (Response r : inParallel(jobs)) {
            if (r.status() == 201) {
                winners++;
                assertCommand(r, 201, "M1", 1, "PointsEarned", 10, 10);
            } else {
                // With expectedVersion present there is no retry: the loser is told so.
                assertError(r, 409, "version_conflict", "a writer that expected version 0");
            }
        }
        assertEquals(1, winners, "optimistic concurrency lets exactly one writer win");
        assertEquals(1, events("M1").size());
        assertWallet("M1", 10, 1);
    }

    // ------------------------------------------------------------------------------------------- time travel

    @Test
    void timeTravelAnswersTheWalletAsOfEveryVersion() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());

        assertAsOf("M1", 0, 0, 0);
        assertAsOf("M1", 1, 100, 1);
        assertAsOf("M1", 2, 70, 2);
        assertError(http.get(MEMBERS + "/M1/wallet?asOfVersion=3"), 404, "version_not_found", "above the head");
        assertEquals(Json.tree(http.get(MEMBERS + "/M1/wallet").body()), Json.tree(http.get(MEMBERS + "/M1/wallet?asOfVersion=2").body()),
                "as of the head equals the current wallet");

        // A snapshot at version 2 must never leak into the answer for an earlier version.
        Response take = labPost("/lab/snapshot/take?member=M1");
        assertEquals(200, take.status(), take.body());
        assertAsOf("M1", 0, 0, 0);
        assertAsOf("M1", 1, 100, 1);
        assertEquals(201, earn("M1", "c-3", 5).status());
        assertAsOf("M1", 2, 70, 2);
        assertAsOf("M1", 3, 75, 3);
        assertWallet("M1", 75, 3);
    }

    @Test
    void asOfVersionRejectsBadValuesAndUnknownMembers() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        for (String bad : List.of("abc", "-1", "1.5")) {
            assertError(http.get(MEMBERS + "/M1/wallet?asOfVersion=" + bad), 400, "invalid_request",
                    "asOfVersion=" + bad);
        }
        assertError(http.get(MEMBERS + "/M7/wallet?asOfVersion=0"), 404, "member_not_found", "unknown member");
        assertError(http.get(MEMBERS + "/m1/wallet?asOfVersion=0"), 404, "member_not_found", "ill-formed member id");
        assertAsOf("M1", 1, 100, 1);
    }

    // ------------------------------------------------------------------------------- the event log and upcasting

    @Test
    void labEventsShowTheRawStoredPayloadsWithSchemaVersions() {
        assertEquals(201, earn("M1", "c-0001", 100, "Welcome bonus", null).status());
        assertEquals(201, redeem("M1", "c-0002", 30).status());
        assertEquals(201, earn("M2", "c-0003", 7).status());

        Response r = http.get("/lab/events");
        assertEquals(200, r.status(), r.body());
        JsonNode root = Json.tree(r.body());
        assertEquals(List.of("events"), Json.names(root), "events body fields");
        JsonNode events = root.path("events");
        assertTrue(events.isArray(), "events must be an array: " + r.body());
        assertEquals(3, events.size(), "oldest first, all three events: " + r.body());
        for (int i = 0; i < 3; i++) {
            assertEquals(EVENT_FIELDS, Json.names(events.path(i)), "event fields and their order");
            assertEquals((long) (i + 1), Json.num(events.path(i), "position"), "positions are global and gap-free");
            assertEquals("EV-00000" + (i + 1), Json.str(events.path(i), "eventId"));
            assertEquals(2L, Json.num(events.path(i), "schemaVersion"), "commands write the current schema");
            String recordedAt = Json.str(events.path(i), "recordedAt");
            assertNotNull(recordedAt);
            assertTrue(TIMESTAMP.matcher(recordedAt).matches(), "recordedAt: " + recordedAt);
            assertTrue(events.path(i).path("payload").isObject(), "payload is the raw JSON object: " + r.body());
        }
        JsonNode first = events.path(0);
        assertEquals("M1", Json.str(first, "memberId"));
        assertEquals(1L, Json.num(first, "version"));
        assertEquals("PointsEarned", Json.str(first, "type"));
        assertEquals("c-0001", Json.str(first, "commandId"));
        assertEquals(List.of("points", "reason"), Json.names(first.path("payload")), "payload field order");
        assertEquals(100L, Json.num(first.path("payload"), "points"));
        assertEquals("Welcome bonus", Json.str(first.path("payload"), "reason"));
        JsonNode second = events.path(1);
        assertEquals("PointsRedeemed", Json.str(second, "type"));
        assertEquals(2L, Json.num(second, "version"));
        assertEquals(List.of("points", "reason"), Json.names(second.path("payload")));
        assertEquals(30L, Json.num(second.path("payload"), "points"));
        assertEquals("UNSPECIFIED", Json.str(second.path("payload"), "reason"));
        assertEquals("M2", Json.str(events.path(2), "memberId"));
        assertEquals(1L, Json.num(events.path(2), "version"), "versions are per member");
    }

    @Test
    void labEventsCanBeFilteredByMemberAndRejectBadIds() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());
        assertEquals(201, earn("M2", "c-3", 7).status());
        assertEquals(2, events("M1").size());
        assertEquals(1, events("M2").size());
        assertEquals("M2", Json.str(events("M2").path(0), "memberId"));
        assertEquals(0, events("M7").size(), "a valid member without events has an empty log");
        assertError(http.get("/lab/events?member=bad"), 400, "invalid_request", "ill-formed member");
        assertError(http.get("/lab/events?member=m1"), 400, "invalid_request", "lower-case member");
    }

    @Test
    void legacyEventsAreUpcastOnReadAndStayRawInTheStore() {
        assertEquals(201, earn("M1", "c-0001", 100).status());
        Response earned = legacy("M1", "PointsEarned", 50);
        assertEquals(201, earned.status(), earned.body());
        JsonNode earnedBody = Json.tree(earned.body());
        assertEquals(List.of("eventId", "version", "schemaVersion"), Json.names(earnedBody), "append-legacy body fields");
        assertEquals("EV-000002", Json.str(earnedBody, "eventId"));
        assertEquals(2L, Json.num(earnedBody, "version"));
        assertEquals(1L, Json.num(earnedBody, "schemaVersion"));
        Response redeemed = legacy("M1", "PointsRedeemed", 20);
        assertEquals(201, redeemed.status(), redeemed.body());
        assertEquals("EV-000003", Json.str(Json.tree(redeemed.body()), "eventId"));
        assertEquals(3L, Json.num(Json.tree(redeemed.body()), "version"));

        // The wallet replays through the upcast chain: 100 + 50 - 20.
        assertWallet("M1", 130, 3);
        assertAsOf("M1", 2, 150, 2);

        // The stored rows are raw: schema version 1 and the OLD field names.
        JsonNode before = events("M1");
        assertEquals(3, before.size());
        JsonNode legacyEarned = before.path(1);
        assertEquals(1L, Json.num(legacyEarned, "schemaVersion"));
        assertEquals("PointsEarned", Json.str(legacyEarned, "type"));
        assertEquals(List.of("points"), Json.names(legacyEarned.path("payload")), "v1 earned payload is {points}");
        assertEquals(50L, Json.num(legacyEarned.path("payload"), "points"));
        assertTrue(Json.str(legacyEarned, "commandId").startsWith("legacy-"), "legacy command id: " + legacyEarned);
        JsonNode legacyRedeemed = before.path(2);
        assertEquals(1L, Json.num(legacyRedeemed, "schemaVersion"));
        assertEquals("PointsRedeemed", Json.str(legacyRedeemed, "type"));
        assertEquals(List.of("amount"), Json.names(legacyRedeemed.path("payload")), "v1 redeemed payload is {amount}");
        assertEquals(20L, Json.num(legacyRedeemed.path("payload"), "amount"));

        // The read model shows the upcast form: reason LEGACY, and points taken from the renamed amount field.
        awaitProjection("M1", 3);
        JsonNode historyBefore = history("M1");
        JsonNode entries = historyBefore.path("entries");
        assertEquals(3, entries.size());
        assertEquals("UNSPECIFIED", Json.str(entries.path(0), "reason"));
        assertEquals("LEGACY", Json.str(entries.path(1), "reason"));
        assertEquals("LEGACY", Json.str(entries.path(2), "reason"));
        assertEquals(50L, Json.num(entries.path(1), "points"));
        assertEquals(20L, Json.num(entries.path(2), "points"));
        assertEquals("PointsRedeemed", Json.str(entries.path(2), "type"));
        assertEquals(150L, Json.num(entries.path(1), "balanceAfter"));
        assertEquals(130L, Json.num(entries.path(2), "balanceAfter"));

        // A rebuilt projection includes them too, and the stored rows are never rewritten.
        JsonNode rebuilt = labPostOk("/lab/projection/rebuild");
        assertEquals(3L, Json.num(rebuilt, "replayed"));
        assertEquals(1L, Json.num(rebuilt, "members"));
        awaitProjection("M1", 3);
        assertEquals(historyBefore, history("M1"), "the rebuilt history equals the original projection");
        assertEquals(before, events("M1"), "stored rows are unchanged by the rebuild");
        assertWallet("M1", 130, 3);
    }

    @Test
    void appendLegacyValidatesItsParameters() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertError(legacy("M1", "PointsEarned", 0), 422, "invalid_points", "amount 0");
        assertError(legacy("M1", "PointsEarned", 1_000_001), 422, "invalid_points", "amount above the range");
        assertError(legacy("M1", "PointsRedeemed", 101), 422, "insufficient_points",
                "the invariant also holds for history written through the lab");
        assertError(legacy("M1", "Bogus", 5), 400, "invalid_request", "unknown event type");
        assertError(legacy("bad", "PointsEarned", 5), 400, "invalid_request", "ill-formed member id");
        assertError(legacy("m1", "PointsEarned", 5), 400, "invalid_request", "lower-case member id");
        assertEquals(1, events("M1").size(), "no rejected request appended anything");
        assertWallet("M1", 100, 1);

        Response ok = legacy("M1", "PointsRedeemed", 100);
        assertEquals(201, ok.status(), ok.body());
        assertEquals(2L, Json.num(Json.tree(ok.body()), "version"));
        assertWallet("M1", 0, 2);
        // A legacy event on a fresh member creates the stream.
        Response fresh = legacy("M5", "PointsEarned", 9);
        assertEquals(201, fresh.status(), fresh.body());
        assertEquals(1L, Json.num(Json.tree(fresh.body()), "version"));
        assertWallet("M5", 9, 1);
    }

    @Test
    void replayOfALegacyCommandAnswersFromTheUpcastEvent() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, legacy("M1", "PointsEarned", 50).status());
        assertEquals(201, legacy("M1", "PointsRedeemed", 20).status());
        JsonNode events = events("M1");
        String earnedCommand = Json.str(events.path(1), "commandId");
        String redeemedCommand = Json.str(events.path(2), "commandId");

        // The legacy command ids match the command id pattern, so a client can send them: points come from the upcast.
        Response replayEarn = earn("M1", earnedCommand, 50);
        assertCommand(replayEarn, 200, "M1", 2, "PointsEarned", 50, 150);
        assertEquals("EV-000002", Json.str(Json.tree(replayEarn.body()), "eventId"));
        assertEquals("true", replayEarn.header("Idempotent-Replay"));
        Response replayRedeem = redeem("M1", redeemedCommand, 20);
        assertCommand(replayRedeem, 200, "M1", 3, "PointsRedeemed", 20, 130);
        assertEquals("true", replayRedeem.header("Idempotent-Replay"));
        assertError(earn("M1", earnedCommand, 51), 409, "command_conflict", "legacy command with other points");
        assertEquals(3, events("M1").size(), "replays append nothing");
    }

    // --------------------------------------------------------------------------------- the delayed projection

    @Test
    void aPausedProjectionMakesTheBalanceStaleWhileTheWalletStaysStrong() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        awaitProjection("M1", 1);
        pauseAndDrain();
        try {
            assertCommand(earn("M1", "c-2", 50), 201, "M1", 2, "PointsEarned", 50, 150);
            // The write side answers immediately and correctly; the read side still shows the old state.
            assertWallet("M1", 150, 2);
            JsonNode stale = balance("M1");
            assertEquals(100L, Json.num(stale, "balance"), "the read model has not moved");
            assertEquals(1L, Json.num(stale, "asOfVersion"));
            assertEquals(2L, Json.num(stale, "headVersion"));
            assertTrue(stale.path("stale").isBoolean());
            assertTrue(Json.bool(stale, "stale"), "stale while paused");
            JsonNode staleHistory = history("M1");
            assertEquals(1, staleHistory.path("entries").size());
            assertTrue(Json.bool(staleHistory, "stale"));
            assertEquals(2L, Json.num(staleHistory, "headVersion"));
            JsonNode lagging = status();
            assertTrue(Json.bool(lagging, "paused"));
            assertEquals(1L, Json.num(lagging, "checkpoint"));
            assertEquals(2L, Json.num(lagging, "headPosition"));
            assertEquals(1L, Json.num(lagging, "lagEvents"));

            // A member with events and nothing projected yet: balance 0, asOfVersion 0, stale true (not a 404).
            assertEquals(201, earn("M2", "c-3", 40).status());
            JsonNode none = balance("M2");
            assertEquals(0L, Json.num(none, "balance"));
            assertEquals(0L, Json.num(none, "asOfVersion"));
            assertEquals(1L, Json.num(none, "headVersion"));
            assertTrue(Json.bool(none, "stale"));
            JsonNode noneHistory = history("M2");
            assertEquals(0, noneHistory.path("entries").size(), "nothing projected yet");
            assertTrue(Json.bool(noneHistory, "stale"));
            assertEquals(2L, Json.num(status(), "lagEvents"));
        } finally {
            resume();
        }
        awaitProjection("M1", 2);
        awaitProjection("M2", 1);
        JsonNode caughtUp = balance("M1");
        assertEquals(150L, Json.num(caughtUp, "balance"));
        assertFalse(Json.bool(caughtUp, "stale"));
        assertEquals(40L, Json.num(balance("M2"), "balance"));
        awaitCaughtUp();
        JsonNode done = status();
        assertEquals(0L, Json.num(done, "lagEvents"));
        assertEquals(3L, Json.num(done, "checkpoint"));
    }

    @Test
    void stepWhilePausedCatchesUpAndReportsTheNumbersOfThatPassOnly() {
        pauseAndDrain();
        try {
            assertEquals(201, earn("M1", "c-1", 100).status());
            assertEquals(201, earn("M1", "c-2", 50).status());
            assertEquals(201, redeem("M1", "c-3", 30).status());
            JsonNode before = balance("M1");
            assertEquals(0L, Json.num(before, "asOfVersion"));
            assertTrue(Json.bool(before, "stale"));

            Response one = labPost("/lab/projection/step?max=1");
            assertEquals(200, one.status(), one.body());
            JsonNode oneBody = Json.tree(one.body());
            assertEquals(STEP_FIELDS, Json.names(oneBody), "step body fields and their order");
            assertEquals(1L, Json.num(oneBody, "applied"));
            assertEquals(0L, Json.num(oneBody, "heldOutOfOrder"));
            assertEquals(0L, Json.num(oneBody, "duplicatesIgnored"));
            assertEquals(1L, Json.num(oneBody, "checkpoint"));
            assertEquals(3L, Json.num(oneBody, "headPosition"));
            JsonNode partial = balance("M1");
            assertEquals(100L, Json.num(partial, "balance"));
            assertEquals(1L, Json.num(partial, "asOfVersion"));
            assertEquals(3L, Json.num(partial, "headVersion"));
            assertTrue(Json.bool(partial, "stale"));

            JsonNode rest = labPostOk("/lab/projection/step");
            assertEquals(2L, Json.num(rest, "applied"), "the default pass reads everything that is left");
            assertEquals(3L, Json.num(rest, "checkpoint"));
            assertEquals(3L, Json.num(rest, "headPosition"));
            JsonNode full = balance("M1");
            assertEquals(120L, Json.num(full, "balance"));
            assertEquals(3L, Json.num(full, "asOfVersion"));
            assertFalse(Json.bool(full, "stale"));

            assertEquals(0L, Json.num(labPostOk("/lab/projection/step"), "applied"), "nothing left to apply");
            JsonNode status = status();
            assertTrue(Json.bool(status, "paused"), "stepping does not resume the worker");
            assertEquals(3L, Json.num(status, "applied"), "cumulative counter");
            assertEquals(0L, Json.num(status, "lagEvents"));
            assertEquals(0L, Json.num(status, "rebuilds"));
        } finally {
            resume();
        }
    }

    @Test
    void pauseAndResumeShowInInfoAndStatusAndAResetClearsThePause() {
        JsonNode paused = labPostOk("/lab/projection/pause");
        assertEquals(List.of("paused"), Json.names(paused), "pause body fields");
        assertTrue(paused.path("paused").isBoolean());
        assertTrue(Json.bool(paused, "paused"));
        assertTrue(Json.bool(getOk("/lab/info"), "projectionPaused"), "info shows the pause");
        assertTrue(Json.bool(status(), "paused"), "status shows the pause");

        JsonNode resumed = labPostOk("/lab/projection/resume");
        assertEquals(List.of("paused"), Json.names(resumed), "resume body fields");
        assertTrue(resumed.path("paused").isBoolean());
        assertFalse(Json.bool(resumed, "paused"));
        assertFalse(Json.bool(getOk("/lab/info"), "projectionPaused"));
        assertFalse(Json.bool(status(), "paused"));

        labPostOk("/lab/projection/pause");
        assertEquals(200, labPost("/lab/reset").status());
        assertFalse(Json.bool(getOk("/lab/info"), "projectionPaused"), "a reset clears the paused flag");
        assertFalse(Json.bool(status(), "paused"));
    }

    // ----------------------------------------------------------------------- duplicate and out-of-order delivery

    @Test
    void injectedDuplicateAndOutOfOrderEventsAreHandledAndTheReadModelEqualsTheReplay() {
        pauseAndDrain();
        try {
            assertEquals(201, earn("M1", "c-1", 100).status());
            assertEquals(201, earn("M1", "c-2", 50).status());
            assertEquals(201, redeem("M1", "c-3", 30).status());

            // Version 3 arrives first: it skips ahead and is held.
            assertInject("EV-000003", "HELD_OUT_OF_ORDER");
            JsonNode held = status();
            assertEquals(1L, Json.num(held, "outOfOrderHeld"));
            assertEquals(1L, Json.num(held, "heldNow"));
            assertEquals(0L, Json.num(balance("M1"), "asOfVersion"), "nothing was applied yet");
            // Version 1 applies; version 2 applies and drains the held version 3 behind it.
            assertInject("EV-000001", "APPLIED");
            assertInject("EV-000002", "APPLIED");
            // Version 1 again is a duplicate.
            assertInject("EV-000001", "DUPLICATE_IGNORED");

            JsonNode status = status();
            assertEquals(1L, Json.num(status, "duplicatesIgnored"));
            assertEquals(1L, Json.num(status, "outOfOrderHeld"));
            assertEquals(0L, Json.num(status, "heldNow"), "the held event was drained");
            assertTrue(Json.num(status, "applied") >= 2L, "at least the two injected applies are counted");

            JsonNode caught = balance("M1");
            assertEquals(120L, Json.num(caught, "balance"), "100 + 50 - 30");
            assertEquals(3L, Json.num(caught, "asOfVersion"), "the drained event is applied");
            assertEquals(3L, Json.num(caught, "headVersion"));
            assertFalse(Json.bool(caught, "stale"));
            JsonNode entries = history("M1").path("entries");
            assertEquals(3, entries.size(), "no entry twice");
            assertEquals(100L, Json.num(entries.path(0), "balanceAfter"));
            assertEquals(150L, Json.num(entries.path(1), "balanceAfter"));
            assertEquals(120L, Json.num(entries.path(2), "balanceAfter"));
            assertWallet("M1", 120, 3);
            JsonNode report = reconcile();
            assertTrue(Json.bool(report, "consistent"), "reconcile is consistent: " + report);
        } finally {
            resume();
        }
    }

    @Test
    void injectRejectsBadAndUnknownEventIds() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertError(labPost("/lab/projection/inject?eventId=EV-000099"), 404, "event_not_found", "no such event");
        assertError(labPost("/lab/projection/inject?eventId=bad"), 400, "invalid_request", "ill-formed id");
        assertError(labPost("/lab/projection/inject?eventId=EV-1"), 400, "invalid_request", "too few digits");
        assertError(labPost("/lab/projection/inject?eventId=ev-000001"), 400, "invalid_request", "lower-case prefix");
    }

    @Test
    void projectionStatusHasThePinnedShapeAndStartsAtZero() {
        Response r = http.get("/lab/projection/status");
        assertEquals(200, r.status(), r.body());
        JsonNode empty = Json.tree(r.body());
        assertEquals(STATUS_FIELDS, Json.names(empty), "status fields and their order");
        String mode = Json.str(empty, "mode");
        assertTrue("auto".equals(mode) || "manual".equals(mode), "mode auto or manual: " + mode);
        assertFalse(Json.bool(empty, "paused"));
        for (String counter : List.of("checkpoint", "headPosition", "lagEvents", "applied", "duplicatesIgnored",
                "outOfOrderHeld", "heldNow", "rebuilds")) {
            assertEquals(0L, Json.num(empty, counter), counter + " is 0 after a reset: " + r.body());
        }

        assertEquals(201, earn("M1", "c-1", 100).status());
        awaitProjection("M1", 1);
        awaitCaughtUp();
        JsonNode one = status();
        assertEquals(1L, Json.num(one, "checkpoint"));
        assertEquals(1L, Json.num(one, "headPosition"));
        assertEquals(0L, Json.num(one, "lagEvents"));
        assertEquals(1L, Json.num(one, "applied"));
        assertEquals(0L, Json.num(one, "duplicatesIgnored"));
        assertEquals(0L, Json.num(one, "heldNow"));
    }

    // ------------------------------------------------------------------------------- rebuild and reconciliation

    @Test
    void rebuildProducesTheSameReadModelAsTheOriginalProjection() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());
        assertEquals(201, earn("M2", "c-3", 7).status());
        assertEquals(201, earn("M3", "c-4", 9).status());
        awaitProjection("M1", 2);
        awaitProjection("M2", 1);
        awaitProjection("M3", 1);
        List<String> members = List.of("M1", "M2", "M3");
        List<JsonNode> balances = new ArrayList<>();
        List<JsonNode> histories = new ArrayList<>();
        for (String member : members) {
            balances.add(balance(member));
            histories.add(history(member));
        }

        Response r = labPost("/lab/projection/rebuild");
        assertEquals(200, r.status(), r.body());
        JsonNode result = Json.tree(r.body());
        assertEquals(List.of("replayed", "members"), Json.names(result), "rebuild body fields");
        assertEquals(4L, Json.num(result, "replayed"), "every stored event is replayed");
        assertEquals(3L, Json.num(result, "members"));

        for (int i = 0; i < members.size(); i++) {
            awaitProjection(members.get(i), (int) Json.num(balances.get(i), "headVersion"));
            assertEquals(balances.get(i), balance(members.get(i)), "balance of " + members.get(i) + " after the rebuild");
            assertEquals(histories.get(i), history(members.get(i)), "history of " + members.get(i) + " after the rebuild");
            assertEquals(Json.num(balances.get(i), "balance"),
                    Json.num(getOk(MEMBERS + "/" + members.get(i) + "/wallet"), "balance"),
                    "the rebuilt read model equals the replay");
        }
        assertTrue(Json.bool(reconcile(), "consistent"), "reconcile after the rebuild");
        assertEquals(1L, Json.num(status(), "rebuilds"), "the rebuild is counted");
    }

    @Test
    void aCorruptReadModelIsFlaggedByReconcileAndHealedByRebuild() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());
        awaitProjection("M1", 2);
        JsonNode historyBefore = history("M1");

        Response corrupt = labPost("/lab/projection/corrupt?member=M1&balance=999");
        assertEquals(200, corrupt.status(), corrupt.body());
        JsonNode corrupted = Json.tree(corrupt.body());
        assertEquals(List.of("memberId", "balance"), Json.names(corrupted), "corrupt body fields");
        assertEquals("M1", Json.str(corrupted, "memberId"));
        assertEquals(999L, Json.num(corrupted, "balance"));
        assertEquals(999L, Json.num(balance("M1"), "balance"), "the read model now lies");
        assertWallet("M1", 70, 2);
        assertEquals(historyBefore, history("M1"), "the history rows are untouched by the corruption");

        JsonNode report = reconcile();
        assertFalse(Json.bool(report, "consistent"), "reconcile finds the corruption: " + report);
        JsonNode member = memberReport(report, "M1");
        assertFalse(Json.bool(member, "ok"), "the member is not ok: " + member);
        assertFalse(Json.bool(member, "lagging"), "the projection is at the head, so this is not lag");
        assertEquals(70L, Json.num(member, "replayBalance"), "the replay is the truth");
        assertEquals(999L, Json.num(member, "projectionBalance"));
        assertTrue(member.path("problems").isArray() && member.path("problems").size() >= 1, "a problem is named: " + member);

        assertEquals(200, labPost("/lab/projection/rebuild").status());
        awaitProjection("M1", 2);
        assertTrue(Json.bool(reconcile(), "consistent"), "the rebuild heals the read model");
        assertEquals(70L, Json.num(balance("M1"), "balance"));
        assertEquals(historyBefore, history("M1"), "history is unchanged after the rebuild");

        // A member without a read-model wallet row cannot be corrupted.
        assertError(labPost("/lab/projection/corrupt?member=M5&balance=999"), 404, "member_not_found", "no wallet row");
    }

    @Test
    void reconcileHasThePinnedShapeForCaughtUpMembers() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());
        assertEquals(201, earn("M2", "c-3", 5).status());
        awaitProjection("M1", 2);
        awaitProjection("M2", 1);

        Response r = http.get("/lab/reconcile");
        assertEquals(200, r.status(), r.body());
        JsonNode report = Json.tree(r.body());
        assertEquals(RECONCILE_FIELDS, Json.names(report), "reconcile fields and their order");
        assertTrue(report.path("consistent").isBoolean());
        assertTrue(Json.bool(report, "consistent"), r.body());
        JsonNode members = report.path("members");
        assertEquals(2, members.size(), "ordered by member: " + r.body());
        JsonNode m1 = members.path(0);
        JsonNode m2 = members.path(1);
        assertEquals(RECONCILE_MEMBER_FIELDS, Json.names(m1), "member entry fields and their order");
        assertEquals("M1", Json.str(m1, "memberId"));
        assertEquals("M2", Json.str(m2, "memberId"));
        assertEquals(2L, Json.num(m1, "headVersion"));
        assertEquals(70L, Json.num(m1, "replayBalance"));
        assertEquals(2L, Json.num(m1, "projectionVersion"));
        assertEquals(70L, Json.num(m1, "projectionBalance"));
        assertFalse(Json.bool(m1, "lagging"));
        assertTrue(Json.bool(m1, "ok"));
        assertTrue(m1.path("problems").isArray());
        assertEquals(0, m1.path("problems").size(), "no problem: " + m1);
        assertEquals(1L, Json.num(m2, "headVersion"));
        assertEquals(5L, Json.num(m2, "replayBalance"));
        assertEquals(5L, Json.num(m2, "projectionBalance"));
        assertTrue(Json.bool(m2, "ok"));
        int every = snapshotEvery();
        for (JsonNode member : List.of(m1, m2)) {
            JsonNode snapshotVersion = member.path("snapshotVersion");
            JsonNode snapshotBalance = member.path("snapshotBalance");
            assertTrue(snapshotVersion.isNull() || snapshotVersion.isIntegralNumber(), "snapshotVersion: " + member);
            assertTrue(snapshotBalance.isNull() || snapshotBalance.isIntegralNumber(), "snapshotBalance: " + member);
            if (every == 0 || every > 2) {
                assertTrue(snapshotVersion.isNull() && snapshotBalance.isNull(),
                        "no snapshot exists below the interval " + every + ": " + member);
            }
        }
    }

    @Test
    void aLaggingProjectionIsNotAReconcileProblem() {
        pauseAndDrain();
        try {
            assertEquals(201, earn("M1", "c-1", 100).status());
            JsonNode lagging = reconcile();
            assertTrue(Json.bool(lagging, "consistent"), "lag alone is not an inconsistency: " + lagging);
            JsonNode member = memberReport(lagging, "M1");
            assertTrue(Json.bool(member, "lagging"), "the projection is behind the head: " + member);
            assertTrue(Json.bool(member, "ok"), "lagging is not a problem: " + member);
            assertEquals(0, member.path("problems").size());
            assertEquals(1L, Json.num(member, "headVersion"));
            assertEquals(0L, Json.num(member, "projectionVersion"));
            assertEquals(0L, Json.num(member, "projectionBalance"));
            assertEquals(100L, Json.num(member, "replayBalance"));

            assertEquals(1L, Json.num(labPostOk("/lab/projection/step"), "applied"));
            JsonNode caught = reconcile();
            assertTrue(Json.bool(caught, "consistent"));
            JsonNode after = memberReport(caught, "M1");
            assertFalse(Json.bool(after, "lagging"), "caught up: " + after);
            assertTrue(Json.bool(after, "ok"));
            assertEquals(1L, Json.num(after, "projectionVersion"));
            assertEquals(100L, Json.num(after, "projectionBalance"));
        } finally {
            resume();
        }
    }

    // ---------------------------------------------------------------------------------------------- snapshots

    @Test
    void aSnapshotIsTakenAtTheConfiguredIntervalAndNeverBefore() {
        int every = snapshotEvery();
        assumeTrue(every >= 2 && every <= 20, "needs a snapshot interval between 2 and 20, got " + every);
        for (int i = 1; i < every; i++) {
            assertEquals(201, earn("M1", "s-" + i, 10).status());
        }
        assertError(http.get("/lab/snapshot?member=M1"), 404, "snapshot_not_found", "before the interval");

        assertEquals(201, earn("M1", "s-" + every, 10).status());
        Response r = http.get("/lab/snapshot?member=M1");
        assertEquals(200, r.status(), r.body());
        JsonNode snapshot = Json.tree(r.body());
        assertEquals(SNAPSHOT_FIELDS, Json.names(snapshot), "snapshot body fields and their order");
        assertEquals("M1", Json.str(snapshot, "memberId"));
        assertEquals((long) every, Json.num(snapshot, "version"), "the snapshot is at the interval");
        assertEquals(10L * every, Json.num(snapshot, "balance"), "its balance equals the replay");
        assertWallet("M1", 10L * every, every);

        // Two more events: the old snapshot is still the latest one and snapshot plus tail gives the right wallet.
        assertEquals(201, earn("M1", "t-1", 10).status());
        assertEquals(201, earn("M1", "t-2", 10).status());
        assertEquals((long) every, Json.num(getOk("/lab/snapshot?member=M1"), "version"));
        assertWallet("M1", 10L * (every + 2), every + 2);
        assertAsOf("M1", every, 10L * every, every);

        assertError(http.get("/lab/snapshot?member=M7"), 404, "snapshot_not_found", "a member without events");
        assertError(http.get("/lab/snapshot?member=bad"), 400, "invalid_request", "ill-formed member id");
    }

    @Test
    void takingAndDeletingSnapshotsChangesNoAnswer() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());
        assertEquals(201, earn("M2", "c-3", 5).status());

        Response take = labPost("/lab/snapshot/take?member=M1");
        assertEquals(200, take.status(), take.body());
        JsonNode taken = Json.tree(take.body());
        assertEquals(SNAPSHOT_FIELDS, Json.names(taken), "take body fields and their order");
        assertEquals("M1", Json.str(taken, "memberId"));
        assertEquals(2L, Json.num(taken, "version"), "taken at the current version");
        assertEquals(70L, Json.num(taken, "balance"));
        assertEquals(taken, getOk("/lab/snapshot?member=M1"), "the stored snapshot is the one just taken");
        JsonNode takenM2 = labPostOk("/lab/snapshot/take?member=M2");
        assertEquals(1L, Json.num(takenM2, "version"));
        assertEquals(5L, Json.num(takenM2, "balance"));
        assertError(labPost("/lab/snapshot/take?member=M9"), 404, "member_not_found", "take for a member without events");

        JsonNode deletedOne = labPostOk("/lab/snapshot/delete?member=M1");
        assertEquals(List.of("deleted"), Json.names(deletedOne), "delete body fields");
        assertEquals(1L, Json.num(deletedOne, "deleted"));
        assertError(http.get("/lab/snapshot?member=M1"), 404, "snapshot_not_found", "after the delete");
        assertEquals(0L, Json.num(labPostOk("/lab/snapshot/delete?member=M1"), "deleted"), "nothing left to delete");
        assertEquals(1L, Json.num(labPostOk("/lab/snapshot/delete?member=all"), "deleted"), "M2's snapshot");
        assertEquals(0L, Json.num(labPostOk("/lab/snapshot/delete?member=all"), "deleted"));

        // A snapshot is an optimisation: with or without it the answers are identical.
        assertWallet("M1", 70, 2);
        assertWallet("M2", 5, 1);
        assertAsOf("M1", 1, 100, 1);
        assertEquals(201, earn("M1", "c-4", 30).status());
        assertWallet("M1", 100, 3);
        labPostOk("/lab/snapshot/take?member=M1");
        assertEquals(201, redeem("M1", "c-5", 40).status());
        assertWallet("M1", 60, 4);
    }

    @Test
    void aCorruptSnapshotIsFlaggedByReconcileAndHealedByDeletingIt() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());
        awaitProjection("M1", 2);
        labPostOk("/lab/snapshot/take?member=M1");

        Response corrupt = labPost("/lab/snapshot/corrupt?member=M1&balance=999");
        assertEquals(200, corrupt.status(), corrupt.body());
        JsonNode corrupted = Json.tree(corrupt.body());
        assertEquals(SNAPSHOT_FIELDS, Json.names(corrupted), "corrupt body fields and their order");
        assertEquals(2L, Json.num(corrupted, "version"));
        assertEquals(999L, Json.num(corrupted, "balance"));

        JsonNode report = reconcile();
        assertFalse(Json.bool(report, "consistent"), "reconcile flags the lying snapshot: " + report);
        JsonNode member = memberReport(report, "M1");
        assertFalse(Json.bool(member, "ok"), "the member is not ok: " + member);
        assertEquals(2L, Json.num(member, "snapshotVersion"));
        assertEquals(999L, Json.num(member, "snapshotBalance"));
        assertEquals(70L, Json.num(member, "replayBalance"), "the full replay never uses a snapshot");
        assertTrue(member.path("problems").size() >= 1, "a problem is named: " + member);

        // Deleting the snapshot heals it: the log is the source of truth.
        assertEquals(1L, Json.num(labPostOk("/lab/snapshot/delete?member=M1"), "deleted"));
        assertTrue(Json.bool(reconcile(), "consistent"), "healed by deleting the snapshot");
        assertWallet("M1", 70, 2);
        assertError(labPost("/lab/snapshot/corrupt?member=M1&balance=999"), 404, "snapshot_not_found",
                "no snapshot left to corrupt");
    }

    // ------------------------------------------------------------------------------------------ lab info and reset

    @Test
    void labInfoOfTheEventSourcedAppAndTheShapeOfWrongLabRequests() {
        JsonNode info = getOk("/lab/info");
        assertEquals("eventsourced", Json.str(info, "application"));
        assertEquals(2L, Json.num(info, "schemaVersion"));
        assertTrue(Json.bool(info, "labEnabled"));
        assertFalse(Json.bool(info, "projectionPaused"));

        assertError(labPost("/lab/info"), 405, "method_not_allowed", "POST to a GET lab endpoint");
        assertError(http.get("/lab/projection/pause"), 405, "method_not_allowed", "GET to a POST lab endpoint");
        assertError(labPost("/lab/no-such-endpoint"), 404, "not_found", "unknown lab POST path");
    }

    @Test
    void labResetClearsEverythingATestCouldObserve() {
        assertEquals(201, earn("M1", "c-0001", 100).status());
        assertEquals(201, redeem("M1", "c-0002", 30).status());
        awaitProjection("M1", 2);
        labPostOk("/lab/snapshot/take?member=M1");
        assertEquals("DUPLICATE_IGNORED", Json.str(labPostOk("/lab/projection/inject?eventId=EV-000001"), "outcome"));
        assertEquals(200, labPost("/lab/projection/rebuild").status());
        awaitProjection("M1", 2);
        assertEquals(1L, Json.num(status(), "rebuilds"));
        pauseAndDrain();

        Response reset = labPost("/lab/reset");
        assertEquals(200, reset.status(), reset.body());
        JsonNode body = Json.tree(reset.body());
        assertEquals(List.of("status"), Json.names(body));
        assertEquals("reset", Json.str(body, "status"));

        assertEquals(List.of(), memberIds(), "events are gone");
        assertEquals(0, events(null).size(), "the log is empty");
        assertError(http.get(MEMBERS + "/M1/wallet"), 404, "member_not_found", "wallet after reset");
        assertError(http.get(MEMBERS + "/M1/balance"), 404, "member_not_found", "read model after reset");
        assertError(http.get(MEMBERS + "/M1/history"), 404, "member_not_found", "history after reset");
        assertError(http.get("/lab/snapshot?member=M1"), 404, "snapshot_not_found", "snapshots are gone");
        JsonNode status = status();
        assertFalse(Json.bool(status, "paused"), "the pause is cleared");
        for (String counter : List.of("checkpoint", "headPosition", "lagEvents", "applied", "duplicatesIgnored",
                "outOfOrderHeld", "heldNow", "rebuilds")) {
            assertEquals(0L, Json.num(status, counter), counter + " after the reset: " + status);
        }
        assertFalse(Json.bool(getOk("/lab/info"), "projectionPaused"));
        JsonNode report = reconcile();
        assertEquals(RECONCILE_FIELDS, Json.names(report));
        assertTrue(Json.bool(report, "consistent"), "an empty store is consistent");
        assertEquals(0, report.path("members").size());

        // Positions restart at 1 and the earlier commandId is a fresh command again (201, not a 200 replay).
        Response again = earn("M1", "c-0001", 100);
        JsonNode node = assertCommand(again, 201, "M1", 1, "PointsEarned", 100, 100);
        assertEquals("EV-000001", Json.str(node, "eventId"), "the position counter restarts");
        assertNull(again.header("Idempotent-Replay"));
        awaitProjection("M1", 1);
    }

    // --------------------------------------------------------------------------------------------- helpers

    /** The lab event log as an array ({@code member} null means all members). */
    private JsonNode events(String member) {
        JsonNode root = getOk("/lab/events" + (member == null ? "" : "?member=" + member));
        assertEquals(List.of("events"), Json.names(root), "events body fields");
        JsonNode events = root.path("events");
        assertTrue(events.isArray(), "events must be an array: " + root);
        return events;
    }

    /** {@code POST /lab/append-legacy} for a schema v1 event. */
    private Response legacy(String member, String type, long amount) {
        return labPost("/lab/append-legacy?member=" + member + "&type=" + type + "&amount=" + amount);
    }

    /** A lab GET or POST that must answer 200; returns the parsed body. */
    private JsonNode labPostOk(String path) {
        Response r = labPost(path);
        assertEquals(200, r.status(), path + ": " + r.body());
        return Json.tree(r.body());
    }

    /** The parsed {@code /lab/projection/status} body, shape-checked. */
    private JsonNode status() {
        JsonNode status = getOk("/lab/projection/status");
        assertEquals(STATUS_FIELDS, Json.names(status), "status fields and their order");
        return status;
    }

    /** The parsed {@code /lab/reconcile} report. */
    private JsonNode reconcile() {
        return getOk("/lab/reconcile");
    }

    /** The reconcile entry of one member (the test fails when it is missing). */
    private static JsonNode memberReport(JsonNode report, String member) {
        JsonNode members = report.path("members");
        for (int i = 0; i < members.size(); i++) {
            if (member.equals(Json.str(members.path(i), "memberId"))) {
                return members.path(i);
            }
        }
        fail("reconcile report has no entry for " + member + ": " + report);
        return null;
    }

    /** The configured snapshot interval from {@code /lab/info}. */
    private int snapshotEvery() {
        return (int) Json.num(getOk("/lab/info"), "snapshotEvery");
    }

    /**
     * Pauses the projector and waits until a pass that was already running has finished: the status call takes the
     * projector lock, so after it returns no worker pass can still be reading the store, and the next worker iteration
     * sees the flag. Without this barrier a write right after the pause could be projected by an in-flight pass.
     */
    private void pauseAndDrain() {
        JsonNode paused = labPostOk("/lab/projection/pause");
        assertTrue(Json.bool(paused, "paused"), "pause answers paused true: " + paused);
        assertTrue(Json.bool(status(), "paused"), "status confirms the pause");
    }

    /** Resumes the projector. */
    private void resume() {
        JsonNode resumed = labPostOk("/lab/projection/resume");
        assertFalse(Json.bool(resumed, "paused"), "resume answers paused false: " + resumed);
    }

    /** Polls the status until the checkpoint reached the head position: at most 5 seconds in 25 ms steps. */
    protected void awaitCaughtUp() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (true) {
            JsonNode status = status();
            if (Json.num(status, "lagEvents") == 0L && Json.num(status, "checkpoint") == Json.num(status, "headPosition")) {
                return;
            }
            if (System.nanoTime() >= deadline) {
                fail("the projector did not catch up within 5 s; last status: " + status);
            }
            sleepOneStep();
        }
    }

    /** Asserts one time-travel answer: balance and version as of {@code asOfVersion}. */
    private void assertAsOf(String member, int asOfVersion, long balance, long version) {
        Response r = http.get(MEMBERS + "/" + member + "/wallet?asOfVersion=" + asOfVersion);
        assertEquals(200, r.status(), "as of " + asOfVersion + ": " + r.body());
        JsonNode wallet = Json.tree(r.body());
        assertEquals(WALLET_FIELDS, Json.names(wallet), "as-of wallet fields and their order");
        assertEquals(member, Json.str(wallet, "memberId"));
        assertEquals(balance, Json.num(wallet, "balance"), "balance as of version " + asOfVersion + ": " + r.body());
        assertEquals(version, Json.num(wallet, "version"), "version as of version " + asOfVersion + ": " + r.body());
    }

    /** Delivers a stored event to the projector and asserts the outcome. */
    private void assertInject(String eventId, String outcome) {
        Response r = labPost("/lab/projection/inject?eventId=" + eventId);
        assertEquals(200, r.status(), r.body());
        JsonNode body = Json.tree(r.body());
        assertEquals(List.of("eventId", "outcome"), Json.names(body), "inject body fields and their order");
        assertEquals(eventId, Json.str(body, "eventId"));
        assertEquals(outcome, Json.str(body, "outcome"), "outcome of delivering " + eventId);
    }
}
