package com.senior.coinledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.ContractClient;
import com.senior.coinledger.contract.Json;
import com.senior.coinledger.support.LedgerHttp;

import tools.jackson.databind.JsonNode;

/**
 * Role: Spring context test of the EVENT-SOURCED behaviour of CoinLedger (scenarios S08-01 and S08-03 to S08-09), driven
 * only through HTTP and the lab endpoints, so no internal class is touched.
 *
 * <p>The projection mode is {@code manual}: no projector thread exists and every read-model change happens when the test
 * calls {@code POST /lab/projection/step} (or injects an event). That makes "the read model is stale, now it catches up"
 * deterministic without a single sleep. Snapshots are taken every 5 events. The in-memory store is used; the database
 * variant of the story lives in {@code EventSourcedJdbcBehaviourTest}. The lab guard with a foreign Host header cannot be
 * sent through java.net.http (Host is a restricted header) and is covered by the plain LabGuard tests; this class checks
 * the missing header. UNVERIFIED (C-01): the package of {@code LocalServerPort} in Spring Boot 4.0.0.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "coinledger.lab.enabled=true",
        "coinledger.projection.mode=manual",
        "coinledger.snapshot.every=5"})
@Timeout(120)
class EventSourcedBehaviourTest {

    private static final String FIRST_EARN_BODY =
            "{\"memberId\":\"M1\",\"eventId\":\"EV-000001\",\"version\":1,\"type\":\"PointsEarned\",\"points\":100,\"balance\":100}";
    private static final String REDEEM_BODY =
            "{\"memberId\":\"M1\",\"eventId\":\"EV-000002\",\"version\":2,\"type\":\"PointsRedeemed\",\"points\":30,\"balance\":70}";

    @LocalServerPort
    int port;

    private LedgerHttp http;

    @BeforeEach
    void resetTheLab() {
        http = new LedgerHttp("http://127.0.0.1:" + port);
        http.reset();
    }

    // ------------------------------------------------------------------ helpers

    private JsonNode wallet(String member) {
        return http.getJson("/api/v1/members/" + member + "/wallet");
    }

    private JsonNode balance(String member) {
        return http.getJson("/api/v1/members/" + member + "/balance");
    }

    private JsonNode history(String member) {
        return http.getJson("/api/v1/members/" + member + "/history");
    }

    private void assertWallet(String member, long balance, long version) {
        JsonNode wallet = wallet(member);
        assertEquals(balance, Json.num(wallet, "balance"), "wallet balance: " + wallet);
        assertEquals(version, Json.num(wallet, "version"), "wallet version: " + wallet);
    }

    private void assertReadModel(String member, long balance, long asOfVersion, long headVersion, boolean stale) {
        JsonNode view = balance(member);
        assertEquals(balance, Json.num(view, "balance"), "read-model balance: " + view);
        assertEquals(asOfVersion, Json.num(view, "asOfVersion"), "asOfVersion: " + view);
        assertEquals(headVersion, Json.num(view, "headVersion"), "headVersion: " + view);
        assertEquals(stale, Json.bool(view, "stale"), "stale: " + view);
    }

    private static void assertEntry(JsonNode entry, long version, String type, long points, String reason, long balanceAfter) {
        assertEquals(version, Json.num(entry, "version"), entry.toString());
        assertEquals(type, Json.str(entry, "type"), entry.toString());
        assertEquals(points, Json.num(entry, "points"), entry.toString());
        assertEquals(reason, Json.str(entry, "reason"), entry.toString());
        assertEquals(balanceAfter, Json.num(entry, "balanceAfter"), entry.toString());
    }

    /** Delivers one stored event directly to the projector and returns its outcome. */
    private String inject(String eventId) {
        JsonNode answer = http.labPostJson("/lab/projection/inject?eventId=" + eventId);
        assertEquals(eventId, Json.str(answer, "eventId"));
        assertEquals(List.of("eventId", "outcome"), Json.names(answer));
        return Json.str(answer, "outcome");
    }

    /** M1: earn 100 (balance 100), earn 50 (150), redeem 30 (120); positions 1, 2, 3. */
    private void writeThreeEvents() {
        http.earned("M1", "c-1", 100);
        http.earned("M1", "c-2", 50);
        http.redeemed("M1", "c-3", 30);
    }

    private ContractClient.Response labPostWithoutHeader(String path) {
        return http.client().post(path, null, Map.of());
    }

    // ------------------------------------------------------------------ S08-01 the story

    @Test
    void labInfoShowsTheContextConfiguration() {
        JsonNode info = http.getJson("/lab/info");
        assertEquals(List.of("application", "storage", "projectionMode", "projectionPaused", "snapshotEvery",
                "schemaVersion", "labEnabled"), Json.names(info));
        assertEquals("eventsourced", Json.str(info, "application"));
        assertEquals("memory", Json.str(info, "storage"));
        assertEquals("manual", Json.str(info, "projectionMode"));
        assertFalse(Json.bool(info, "projectionPaused"));
        assertEquals(5L, Json.num(info, "snapshotEvery"));
        assertEquals(2L, Json.num(info, "schemaVersion"));
        assertTrue(Json.bool(info, "labEnabled"));
    }

    @Test
    void storyCommandsReturnThePinnedBodies() {
        ContractClient.Response earn = http.earn("M1", "c-0001", 100);
        assertEquals(201, earn.status(), earn.body());
        assertEquals(FIRST_EARN_BODY, earn.body());
        assertNull(earn.header("Idempotent-Replay"), "a first application is not a replay");

        ContractClient.Response redeem = http.redeem("M1", "c-0002", 30);
        assertEquals(201, redeem.status(), redeem.body());
        assertEquals(REDEEM_BODY, redeem.body());
    }

    @Test
    void walletIsStronglyConsistentWhileTheReadModelWaitsForTheProjector() {
        http.earned("M1", "c-0001", 100);
        http.redeemed("M1", "c-0002", 30);

        ContractClient.Response wallet = http.get("/api/v1/members/M1/wallet");
        assertEquals("{\"memberId\":\"M1\",\"balance\":70,\"version\":2}", wallet.body());

        // manual mode: no thread exists, so the read model has not seen a single event yet
        JsonNode before = balance("M1");
        assertEquals(List.of("memberId", "balance", "asOfVersion", "headVersion", "stale"), Json.names(before));
        assertReadModel("M1", 0, 0, 2, true);

        JsonNode pass = http.step();
        assertEquals(List.of("applied", "heldOutOfOrder", "duplicatesIgnored", "checkpoint", "headPosition"), Json.names(pass));
        assertEquals(2L, Json.num(pass, "applied"));
        assertEquals(0L, Json.num(pass, "heldOutOfOrder"));
        assertEquals(0L, Json.num(pass, "duplicatesIgnored"));
        assertEquals(2L, Json.num(pass, "checkpoint"));
        assertEquals(2L, Json.num(pass, "headPosition"));

        assertReadModel("M1", 70, 2, 2, false);
    }

    @Test
    void historyHasTwoEntriesWithTheRunningBalance() {
        http.earned("M1", "c-0001", 100);
        http.redeemed("M1", "c-0002", 30);
        http.step();

        JsonNode history = history("M1");
        assertEquals(List.of("memberId", "asOfVersion", "headVersion", "stale", "entries"), Json.names(history));
        assertFalse(Json.bool(history, "stale"));
        JsonNode entries = history.path("entries");
        assertEquals(2, entries.size());
        assertEquals(List.of("version", "eventId", "type", "points", "reason", "recordedAt", "balanceAfter"),
                Json.names(entries.path(0)));
        assertEntry(entries.path(0), 1, "PointsEarned", 100, "UNSPECIFIED", 100);
        assertEntry(entries.path(1), 2, "PointsRedeemed", 30, "UNSPECIFIED", 70);
        assertEquals("EV-000001", Json.str(entries.path(0), "eventId"));
        assertEquals("EV-000002", Json.str(entries.path(1), "eventId"));
        // the value must parse; the exact time is never asserted
        assertNotNull(Instant.parse(Json.str(entries.path(0), "recordedAt")));
    }

    @Test
    void eventsHoldTheCurrentSchemaPayloadsInStoredOrder() {
        http.earned("M1", "c-0001", 100);
        http.redeemed("M1", "c-0002", 30);

        JsonNode events = http.events();
        assertEquals(2, events.size());
        JsonNode first = events.path(0);
        assertEquals(List.of("position", "eventId", "memberId", "version", "type", "schemaVersion", "commandId",
                "recordedAt", "payload"), Json.names(first));
        assertEquals(1L, Json.num(first, "position"));
        assertEquals("EV-000001", Json.str(first, "eventId"));
        assertEquals("PointsEarned", Json.str(first, "type"));
        assertEquals(2L, Json.num(first, "schemaVersion"));
        assertEquals("c-0001", Json.str(first, "commandId"));
        assertEquals(List.of("points", "reason"), Json.names(first.path("payload")));
        assertEquals(100L, Json.num(first.path("payload"), "points"));
        assertEquals("UNSPECIFIED", Json.str(first.path("payload"), "reason"));

        JsonNode second = events.path(1);
        assertEquals("PointsRedeemed", Json.str(second, "type"));
        assertEquals(2L, Json.num(second, "version"));
        assertEquals(30L, Json.num(second.path("payload"), "points"));
    }

    @Test
    void timeTravelAnswersFromTheReplayOfTheFirstNEvents() {
        http.earned("M1", "c-0001", 100);
        http.redeemed("M1", "c-0002", 30);

        assertEquals("{\"memberId\":\"M1\",\"balance\":100,\"version\":1}",
                http.get("/api/v1/members/M1/wallet?asOfVersion=1").body());
        assertEquals("{\"memberId\":\"M1\",\"balance\":0,\"version\":0}",
                http.get("/api/v1/members/M1/wallet?asOfVersion=0").body());
        assertEquals("{\"memberId\":\"M1\",\"balance\":70,\"version\":2}",
                http.get("/api/v1/members/M1/wallet?asOfVersion=2").body());
        LedgerHttp.assertError(http.get("/api/v1/members/M1/wallet?asOfVersion=3"), 404, "version_not_found");
        LedgerHttp.assertError(http.get("/api/v1/members/M1/wallet?asOfVersion=-1"), 400, "invalid_request");
        LedgerHttp.assertError(http.get("/api/v1/members/M1/wallet?asOfVersion=abc"), 400, "invalid_request");
        LedgerHttp.assertError(http.get("/api/v1/members/M9/wallet?asOfVersion=0"), 404, "member_not_found");
    }

    @Test
    void membersAreListedByNumericIdFromTheEventStore() {
        http.earned("M10", "c-1", 5);
        http.earned("M2", "c-1", 5);
        http.earned("M1", "c-1", 5);

        JsonNode members = http.getJson("/api/v1/members").path("members");
        assertEquals(3, members.size());
        assertEquals("M1", Json.text(members.path(0)));
        assertEquals("M2", Json.text(members.path(1)));
        assertEquals("M10", Json.text(members.path(2)));
    }

    // ------------------------------------------------------------------ S08-03 duplicate command

    @Test
    void duplicateCommandIsReplayedWithTheSameBodyAndNothingIsAppended() {
        ContractClient.Response first = http.earn("M1", "c-0001", 100);
        assertEquals(201, first.status(), first.body());

        for (int attempt = 0; attempt < 2; attempt++) {
            ContractClient.Response replay = http.earn("M1", "c-0001", 100);
            assertEquals(200, replay.status(), replay.body());
            assertEquals("true", replay.header("Idempotent-Replay"));
            assertEquals(first.body(), replay.body());
        }
        assertEquals(1, http.events().size(), "a replay appends nothing");
        assertWallet("M1", 100, 1);
    }

    @Test
    void replayOfAnEarlierCommandReportsTheBalanceAtThatVersion() {
        ContractClient.Response earn = http.earn("M1", "c-1", 100);
        ContractClient.Response redeem = http.redeem("M1", "c-2", 30);
        http.earned("M1", "c-3", 50);

        ContractClient.Response replayedRedeem = http.redeem("M1", "c-2", 30);
        assertEquals(200, replayedRedeem.status(), replayedRedeem.body());
        assertEquals(redeem.body(), replayedRedeem.body(), "balance 70 at version 2, not the current 120");
        assertEquals(earn.body(), http.earn("M1", "c-1", 100).body());
        assertEquals(3, http.events().size());
        assertWallet("M1", 120, 3);
    }

    @Test
    void sameCommandIdWithOtherPointsOrOtherTypeIsACommandConflict() {
        http.earned("M1", "c-1", 100);

        LedgerHttp.assertError(http.earn("M1", "c-1", 200), 409, "command_conflict");
        LedgerHttp.assertError(http.redeem("M1", "c-1", 100), 409, "command_conflict");
        assertEquals(1, http.events().size());
        assertWallet("M1", 100, 1);
    }

    @Test
    void sameCommandIdOnTwoMembersIsTwoCommands() {
        http.earned("M1", "c-1", 100);
        ContractClient.Response other = http.earn("M2", "c-1", 100);
        assertEquals(201, other.status(), other.body());
        assertNull(other.header("Idempotent-Replay"));
        assertEquals(200, http.earn("M2", "c-1", 100).status());
        assertEquals(2, http.events().size());
    }

    // ------------------------------------------------------------------ S08-04 stale version and concurrency

    @Test
    void staleAndFutureExpectedVersionsAreRejectedAndTheRightOneSucceeds() {
        http.earned("M1", "c-1", 100);
        http.redeemed("M1", "c-2", 30);

        ContractClient.Response future = http.earnAt("M1", "c-3", 10, 5);
        LedgerHttp.assertError(future, 409, "version_conflict");
        assertTrue(Json.str(Json.tree(future.body()), "message").contains("2"), "the message names the current version");
        LedgerHttp.assertError(http.earnAt("M1", "c-3", 10, 1), 409, "version_conflict");
        assertEquals(2, http.events().size(), "a rejected command appends nothing");

        JsonNode accepted = LedgerHttp.json(http.earnAt("M1", "c-3", 10, 2), 201);
        assertEquals(3L, Json.num(accepted, "version"));
        assertEquals(80L, Json.num(accepted, "balance"));
    }

    @Test
    void expectedVersionZeroCreatesTheStreamAndOneDoesNot() {
        ContractClient.Response created = http.earnAt("M5", "c-1", 10, 0);
        assertEquals(201, created.status(), created.body());
        assertEquals(1L, Json.num(Json.tree(created.body()), "version"));

        LedgerHttp.assertError(http.earnAt("M6", "c-1", 10, 1), 409, "version_conflict");
        LedgerHttp.assertError(http.get("/api/v1/members/M6/wallet"), 404, "member_not_found");
    }

    @Test
    @Timeout(60)
    void parallelRedeemsKeepTheBalanceNonNegativeAndTheVersionsContiguous() {
        http.earned("M1", "c-0", 100);

        List<Supplier<ContractClient.Response>> tasks = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            final int n = i;
            tasks.add(() -> http.redeem("M1", "p-" + n, 30));
        }
        int created = 0;
        for (ContractClient.Response response : LedgerHttp.runTogether(tasks)) {
            if (response.status() == 201) {
                created++;
            } else if (response.status() == 422) {
                LedgerHttp.assertError(response, 422, "insufficient_points");
            } else {
                LedgerHttp.assertError(response, 409, "version_conflict");
            }
        }
        assertTrue(created >= 1 && created <= 3, "successful redeems: " + created);

        assertWallet("M1", 100 - 30L * created, 1 + created);
        JsonNode events = http.events();
        assertEquals(1 + created, events.size());
        long replayed = 0;
        for (int i = 0; i < events.size(); i++) {
            JsonNode event = events.path(i);
            assertEquals((long) (i + 1), Json.num(event, "version"), "versions are contiguous from 1");
            long points = Json.num(event.path("payload"), "points");
            replayed += "PointsEarned".equals(Json.str(event, "type")) ? points : -points;
        }
        assertEquals(100 - 30L * created, replayed, "the stored events replay to the reported balance");
    }

    @Test
    @Timeout(60)
    void parallelCommandsWithTheSameExpectedVersionLetExactlyOneWin() {
        List<Supplier<ContractClient.Response>> tasks = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            final int n = i;
            tasks.add(() -> http.earnAt("M1", "x-" + n, 10, 0));
        }
        int created = 0;
        for (ContractClient.Response response : LedgerHttp.runTogether(tasks)) {
            if (response.status() == 201) {
                created++;
            } else {
                LedgerHttp.assertError(response, 409, "version_conflict");
            }
        }
        assertEquals(1, created, "one writer wins the version");
        assertEquals(1, http.events().size());
        assertWallet("M1", 10, 1);
    }

    // ------------------------------------------------------------------ S08-05 paused projection, then catch-up

    @Test
    void pausedProjectionIsVisiblyStaleAndTheStepCatchesUp() {
        http.earned("M1", "c-1", 100);
        http.step();
        assertReadModel("M1", 100, 1, 1, false);

        assertTrue(Json.bool(http.labPostJson("/lab/projection/pause"), "paused"));
        http.earned("M1", "c-2", 50);

        assertWallet("M1", 150, 2);
        assertReadModel("M1", 100, 1, 2, true);
        JsonNode lagging = http.status();
        assertEquals(List.of("mode", "paused", "checkpoint", "headPosition", "lagEvents", "applied", "duplicatesIgnored",
                "outOfOrderHeld", "heldNow", "rebuilds"), Json.names(lagging));
        assertEquals("manual", Json.str(lagging, "mode"));
        assertTrue(Json.bool(lagging, "paused"));
        assertEquals(1L, Json.num(lagging, "checkpoint"));
        assertEquals(2L, Json.num(lagging, "headPosition"));
        assertEquals(1L, Json.num(lagging, "lagEvents"));

        // a step is allowed while paused: this is how the catch-up is driven in manual mode
        assertEquals(1L, Json.num(http.step(), "applied"));
        assertReadModel("M1", 150, 2, 2, false);
        assertEquals(0L, Json.num(http.status(), "lagEvents"));

        assertFalse(Json.bool(http.labPostJson("/lab/projection/resume"), "paused"));
    }

    @Test
    void pauseAndResumeFlipTheFlagAndTheInfoShowsIt() {
        assertTrue(Json.bool(http.labPostJson("/lab/projection/pause"), "paused"));
        assertTrue(Json.bool(http.getJson("/lab/info"), "projectionPaused"));
        assertTrue(Json.bool(http.status(), "paused"));

        assertFalse(Json.bool(http.labPostJson("/lab/projection/resume"), "paused"));
        assertFalse(Json.bool(http.getJson("/lab/info"), "projectionPaused"));
        assertFalse(Json.bool(http.status(), "paused"));
    }

    @Test
    void stepWithAMaxAppliesAtMostThatManyEvents() {
        http.earned("M1", "c-1", 10);
        http.earned("M1", "c-2", 10);
        http.earned("M1", "c-3", 10);

        JsonNode first = http.step(2);
        assertEquals(2L, Json.num(first, "applied"));
        assertEquals(2L, Json.num(first, "checkpoint"));
        assertEquals(3L, Json.num(first, "headPosition"));
        assertReadModel("M1", 20, 2, 3, true);

        JsonNode second = http.step(2);
        assertEquals(1L, Json.num(second, "applied"));
        assertEquals(3L, Json.num(second, "checkpoint"));
        assertEquals(0L, Json.num(http.step(), "applied"), "nothing is left");
        assertReadModel("M1", 30, 3, 3, false);
    }

    @Test
    void stepRejectsAMalformedMaxAndAppliesNothing() {
        http.earned("M1", "c-1", 10);

        for (String max : new String[] {"0", "1001", "-1", "abc"}) {
            LedgerHttp.assertError(http.labPost("/lab/projection/step?max=" + max), 400, "invalid_request");
        }
        assertEquals(0L, Json.num(http.status(), "checkpoint"));
        assertEquals(1L, Json.num(http.step(1000), "applied"));
    }

    // ------------------------------------------------------------------ S08-06 duplicate and out-of-order delivery

    @Test
    void injectedOutOfOrderAndDuplicateEventsEndWithTheReplayState() {
        writeThreeEvents();

        assertEquals("HELD_OUT_OF_ORDER", inject("EV-000003"));
        JsonNode held = http.status();
        assertEquals(1L, Json.num(held, "heldNow"));
        assertEquals(1L, Json.num(held, "outOfOrderHeld"));
        assertReadModel("M1", 0, 0, 3, true);

        assertEquals("APPLIED", inject("EV-000001"));
        assertReadModel("M1", 100, 1, 3, true);

        // version 2 is applied and the held version 3 drains because its predecessor is now there
        assertEquals("APPLIED", inject("EV-000002"));
        assertReadModel("M1", 120, 3, 3, false);

        assertEquals("DUPLICATE_IGNORED", inject("EV-000001"));
        JsonNode status = http.status();
        assertEquals(1L, Json.num(status, "duplicatesIgnored"));
        assertEquals(1L, Json.num(status, "outOfOrderHeld"));
        assertEquals(0L, Json.num(status, "heldNow"));

        JsonNode entries = history("M1").path("entries");
        assertEquals(3, entries.size(), "no entry twice");
        assertEntry(entries.path(0), 1, "PointsEarned", 100, "UNSPECIFIED", 100);
        assertEntry(entries.path(1), 2, "PointsEarned", 50, "UNSPECIFIED", 150);
        assertEntry(entries.path(2), 3, "PointsRedeemed", 30, "UNSPECIFIED", 120);
        assertTrue(Json.bool(http.reconcile(), "consistent"), "the read model equals the replay");
    }

    @Test
    void aStepAfterInjectionIgnoresTheEventsThatWereAlreadyApplied() {
        writeThreeEvents();
        inject("EV-000003");
        inject("EV-000001");
        inject("EV-000002");

        // the checkpoint is still 0, so the pass reads all three events again: each one is a duplicate
        JsonNode pass = http.step();
        assertEquals(0L, Json.num(pass, "applied"));
        assertEquals(3L, Json.num(pass, "duplicatesIgnored"));
        assertEquals(3L, Json.num(pass, "checkpoint"));
        assertReadModel("M1", 120, 3, 3, false);
        assertEquals(3, history("M1").path("entries").size());
    }

    @Test
    void injectRejectsAnUnknownAndAMalformedEventId() {
        http.earned("M1", "c-1", 10);

        LedgerHttp.assertError(http.labPost("/lab/projection/inject?eventId=EV-999999"), 404, "event_not_found");
        LedgerHttp.assertError(http.labPost("/lab/projection/inject?eventId=EV-1"), 400, "invalid_request");
        LedgerHttp.assertError(http.labPost("/lab/projection/inject?eventId=not-an-event"), 400, "invalid_request");
        LedgerHttp.assertError(http.labPost("/lab/projection/inject"), 400, "invalid_request");
    }

    // ------------------------------------------------------------------ S08-07 rebuild and reconciliation

    @Test
    void reconcileDescribesAConsistentProjectionWithAllItsFields() {
        http.earned("M1", "c-1", 100);
        http.redeemed("M1", "c-2", 30);
        http.step();

        JsonNode report = http.reconcile();
        assertEquals(List.of("consistent", "members"), Json.names(report));
        assertTrue(Json.bool(report, "consistent"));
        assertEquals(1, report.path("members").size());
        JsonNode member = report.path("members").path(0);
        assertEquals(List.of("memberId", "headVersion", "replayBalance", "projectionVersion", "projectionBalance",
                "lagging", "snapshotVersion", "snapshotBalance", "ok", "problems"), Json.names(member));
        assertEquals("M1", Json.str(member, "memberId"));
        assertEquals(2L, Json.num(member, "headVersion"));
        assertEquals(70L, Json.num(member, "replayBalance"));
        assertEquals(2L, Json.num(member, "projectionVersion"));
        assertEquals(70L, Json.num(member, "projectionBalance"));
        assertFalse(Json.bool(member, "lagging"));
        assertTrue(member.path("snapshotVersion").isNull(), "no snapshot exists below the interval");
        assertTrue(member.path("snapshotBalance").isNull());
        assertTrue(Json.bool(member, "ok"));
        assertEquals(0, member.path("problems").size());
    }

    @Test
    void corruptThenReconcileFlagsTheMemberAndRebuildHealsIt() {
        http.earned("M1", "c-1", 100);
        http.redeemed("M1", "c-2", 30);
        http.step();

        JsonNode corrupted = http.labPostJson("/lab/projection/corrupt?member=M1&balance=999");
        assertEquals(List.of("memberId", "balance"), Json.names(corrupted));
        assertEquals(999L, Json.num(corrupted, "balance"));
        assertReadModel("M1", 999, 2, 2, false);
        assertWallet("M1", 70, 2);

        JsonNode flagged = http.reconcile();
        assertFalse(Json.bool(flagged, "consistent"));
        JsonNode member = flagged.path("members").path(0);
        assertFalse(Json.bool(member, "ok"));
        assertTrue(member.path("problems").size() >= 1, member.toString());
        assertEquals(70L, Json.num(member, "replayBalance"));
        assertEquals(999L, Json.num(member, "projectionBalance"));
        assertFalse(Json.bool(member, "lagging"));
        assertEquals(70L, Json.num(history("M1").path("entries").path(1), "balanceAfter"), "history is untouched");

        JsonNode rebuilt = http.labPostJson("/lab/projection/rebuild");
        assertEquals(List.of("replayed", "members"), Json.names(rebuilt));
        assertEquals(2L, Json.num(rebuilt, "replayed"));
        assertEquals(1L, Json.num(rebuilt, "members"));

        assertTrue(Json.bool(http.reconcile(), "consistent"));
        assertReadModel("M1", 70, 2, 2, false);
        JsonNode entries = history("M1").path("entries");
        assertEntry(entries.path(0), 1, "PointsEarned", 100, "UNSPECIFIED", 100);
        assertEntry(entries.path(1), 2, "PointsRedeemed", 30, "UNSPECIFIED", 70);
        JsonNode status = http.status();
        assertEquals(1L, Json.num(status, "rebuilds"));
        assertEquals(2L, Json.num(status, "checkpoint"));
    }

    @Test
    void aProjectionBehindTheHeadIsLaggingAndNotAProblem() {
        http.earned("M1", "c-1", 100);
        http.redeemed("M1", "c-2", 30);

        JsonNode report = http.reconcile();
        assertTrue(Json.bool(report, "consistent"));
        JsonNode member = report.path("members").path(0);
        assertTrue(Json.bool(member, "lagging"));
        assertEquals(0L, Json.num(member, "projectionVersion"));
        assertEquals(70L, Json.num(member, "replayBalance"), "the replay never goes through the read model");
        assertTrue(Json.bool(member, "ok"));
        assertEquals(0, member.path("problems").size());
    }

    @Test
    void corruptOfAMemberWithoutAWalletRowIsNotFound() {
        http.earned("M1", "c-1", 100);

        // M1 has events but nothing is projected yet; M9 has no events at all
        LedgerHttp.assertError(http.labPost("/lab/projection/corrupt?member=M1&balance=999"), 404, "member_not_found");
        LedgerHttp.assertError(http.labPost("/lab/projection/corrupt?member=M9&balance=999"), 404, "member_not_found");
    }

    @Test
    void rebuildOfAnEmptyStoreReplaysNothingAndCountsOneRebuild() {
        JsonNode rebuilt = http.labPostJson("/lab/projection/rebuild");
        assertEquals(0L, Json.num(rebuilt, "replayed"));
        assertEquals(0L, Json.num(rebuilt, "members"));
        assertEquals(1L, Json.num(http.status(), "rebuilds"));
        assertTrue(Json.bool(http.reconcile(), "consistent"));
    }

    // ------------------------------------------------------------------ S08-08 snapshots

    @Test
    void snapshotIsTakenAtTheIntervalAndMatchesTheReplay() {
        for (int i = 1; i <= 4; i++) {
            http.earned("M1", "c-" + i, 10);
        }
        LedgerHttp.assertError(http.get("/lab/snapshot?member=M1"), 404, "snapshot_not_found");

        http.earned("M1", "c-5", 10);
        JsonNode snapshot = http.getJson("/lab/snapshot?member=M1");
        assertEquals(List.of("memberId", "version", "balance"), Json.names(snapshot));
        assertEquals(5L, Json.num(snapshot, "version"));
        assertEquals(50L, Json.num(snapshot, "balance"));
        assertWallet("M1", 50, 5);

        for (int i = 6; i <= 10; i++) {
            http.earned("M1", "c-" + i, 10);
        }
        JsonNode second = http.getJson("/lab/snapshot?member=M1");
        assertEquals(10L, Json.num(second, "version"), "the snapshot is replaced at the next multiple");
        assertEquals(100L, Json.num(second, "balance"));
    }

    @Test
    void deletingTheSnapshotsChangesNoAnswerBecauseTheyAreOnlyAnOptimisation() {
        for (int i = 1; i <= 7; i++) {
            http.earned("M1", "c-" + i, 10);
        }
        assertEquals(5L, Json.num(http.getJson("/lab/snapshot?member=M1"), "version"));
        String walletBefore = http.get("/api/v1/members/M1/wallet").body();
        String timeTravelBefore = http.get("/api/v1/members/M1/wallet?asOfVersion=6").body();

        assertEquals(1L, Json.num(http.labPostJson("/lab/snapshot/delete?member=all"), "deleted"));
        LedgerHttp.assertError(http.get("/lab/snapshot?member=M1"), 404, "snapshot_not_found");
        assertEquals(walletBefore, http.get("/api/v1/members/M1/wallet").body());
        assertEquals(timeTravelBefore, http.get("/api/v1/members/M1/wallet?asOfVersion=6").body());

        http.earned("M1", "c-8", 10);
        assertWallet("M1", 80, 8);
        assertEquals(0L, Json.num(http.labPostJson("/lab/snapshot/delete?member=M1"), "deleted"));

        JsonNode taken = http.labPostJson("/lab/snapshot/take?member=M1");
        assertEquals(8L, Json.num(taken, "version"));
        assertEquals(80L, Json.num(taken, "balance"));
        http.earned("M1", "c-9", 10);
        assertWallet("M1", 90, 9);
    }

    @Test
    void corruptedSnapshotIsFlaggedByReconcileAndHealedByDeletingIt() {
        for (int i = 1; i <= 5; i++) {
            http.earned("M1", "c-" + i, 10);
        }
        http.step();

        JsonNode corrupted = http.labPostJson("/lab/snapshot/corrupt?member=M1&balance=999");
        assertEquals(5L, Json.num(corrupted, "version"));
        assertEquals(999L, Json.num(corrupted, "balance"));

        JsonNode flagged = http.reconcile();
        assertFalse(Json.bool(flagged, "consistent"));
        JsonNode member = flagged.path("members").path(0);
        assertFalse(Json.bool(member, "ok"));
        assertEquals(5L, Json.num(member, "snapshotVersion"));
        assertEquals(999L, Json.num(member, "snapshotBalance"));
        assertEquals(50L, Json.num(member, "replayBalance"));
        assertTrue(member.path("problems").size() >= 1, member.toString());

        assertEquals(1L, Json.num(http.labPostJson("/lab/snapshot/delete?member=M1"), "deleted"));
        assertTrue(Json.bool(http.reconcile(), "consistent"));
        assertWallet("M1", 50, 5);
        http.earned("M1", "c-6", 10);
        assertWallet("M1", 60, 6);
    }

    @Test
    void snapshotEndpointsAnswerTheirErrorsAndValidateTheirParameters() {
        for (int i = 1; i <= 3; i++) {
            http.earned("M1", "c-" + i, 10);
        }
        LedgerHttp.assertError(http.labPost("/lab/snapshot/take?member=M9"), 404, "member_not_found");
        LedgerHttp.assertError(http.labPost("/lab/snapshot/corrupt?member=M1&balance=999"), 404, "snapshot_not_found");

        JsonNode taken = http.labPostJson("/lab/snapshot/take?member=M1");
        assertEquals(List.of("memberId", "version", "balance"), Json.names(taken));
        assertEquals(3L, Json.num(taken, "version"));
        assertEquals(30L, Json.num(taken, "balance"));
        assertEquals(3L, Json.num(http.getJson("/lab/snapshot?member=M1"), "version"));

        LedgerHttp.assertError(http.get("/lab/snapshot?member=bad"), 400, "invalid_request");
        LedgerHttp.assertError(http.labPost("/lab/snapshot/delete?member=bad"), 400, "invalid_request");
        LedgerHttp.assertError(http.labPost("/lab/snapshot/take"), 400, "invalid_request");
        assertEquals(1L, Json.num(http.labPostJson("/lab/snapshot/delete?member=all"), "deleted"));
    }

    // ------------------------------------------------------------------ S08-09 schema evolution

    @Test
    void legacyEventsAreUpcastOnReadAndTheStoredRowsNeverChange() {
        http.earned("M1", "c-1", 100);
        http.redeemed("M1", "c-2", 30);

        JsonNode legacyEarn = LedgerHttp.json(http.labPost("/lab/append-legacy?member=M1&type=PointsEarned&amount=50"), 201);
        assertEquals(List.of("eventId", "version", "schemaVersion"), Json.names(legacyEarn));
        assertEquals("EV-000003", Json.str(legacyEarn, "eventId"));
        assertEquals(3L, Json.num(legacyEarn, "version"));
        assertEquals(1L, Json.num(legacyEarn, "schemaVersion"));
        JsonNode legacyRedeem = LedgerHttp.json(http.labPost("/lab/append-legacy?member=M1&type=PointsRedeemed&amount=20"), 201);
        assertEquals("EV-000004", Json.str(legacyRedeem, "eventId"));
        assertEquals(4L, Json.num(legacyRedeem, "version"));

        assertWallet("M1", 100, 4);
        assertEquals(120L, Json.num(http.getJson("/api/v1/members/M1/wallet?asOfVersion=3"), "balance"));

        // the raw rows: schemaVersion 1 and the old field names, next to the current rows of schemaVersion 2
        JsonNode events = http.events();
        assertEquals(4, events.size());
        assertEquals(2L, Json.num(events.path(0), "schemaVersion"));
        JsonNode rawEarn = events.path(2);
        assertEquals(1L, Json.num(rawEarn, "schemaVersion"));
        assertEquals("legacy-3", Json.str(rawEarn, "commandId"));
        assertEquals(List.of("points"), Json.names(rawEarn.path("payload")));
        assertEquals(50L, Json.num(rawEarn.path("payload"), "points"));
        JsonNode rawRedeem = events.path(3);
        assertEquals(1L, Json.num(rawRedeem, "schemaVersion"));
        assertEquals("legacy-4", Json.str(rawRedeem, "commandId"));
        assertEquals(List.of("amount"), Json.names(rawRedeem.path("payload")));
        assertEquals(20L, Json.num(rawRedeem.path("payload"), "amount"));
        String rawBefore = http.get("/lab/events").body();

        assertEquals(4L, Json.num(http.step(), "applied"));
        assertLegacyHistory();

        http.labPostJson("/lab/projection/rebuild");
        assertLegacyHistory();
        assertReadModel("M1", 100, 4, 4, false);
        assertEquals(rawBefore, http.get("/lab/events").body(), "a rebuild never rewrites a stored row");
        assertTrue(Json.bool(http.reconcile(), "consistent"));
    }

    private void assertLegacyHistory() {
        JsonNode entries = history("M1").path("entries");
        assertEquals(4, entries.size());
        assertEntry(entries.path(0), 1, "PointsEarned", 100, "UNSPECIFIED", 100);
        assertEntry(entries.path(2), 3, "PointsEarned", 50, "LEGACY", 120);
        assertEntry(entries.path(3), 4, "PointsRedeemed", 20, "LEGACY", 100);
    }

    @Test
    void appendLegacyValidatesItsParametersAndKeepsTheInvariant() {
        http.earned("M1", "c-1", 100);

        LedgerHttp.assertError(http.labPost("/lab/append-legacy?member=M1&type=PointsEarned&amount=0"), 422, "invalid_points");
        LedgerHttp.assertError(http.labPost("/lab/append-legacy?member=M1&type=PointsEarned&amount=1000001"), 422, "invalid_points");
        LedgerHttp.assertError(http.labPost("/lab/append-legacy?member=M1&type=PointsRedeemed&amount=500"), 422, "insufficient_points");
        LedgerHttp.assertError(http.labPost("/lab/append-legacy?member=M1&type=Bogus&amount=5"), 400, "invalid_request");
        LedgerHttp.assertError(http.labPost("/lab/append-legacy?member=bad&type=PointsEarned&amount=5"), 400, "invalid_request");
        LedgerHttp.assertError(http.labPost("/lab/append-legacy?member=M1&type=PointsEarned&amount=abc"), 400, "invalid_request");
        LedgerHttp.assertError(http.labPost("/lab/append-legacy?member=M1&type=PointsEarned"), 400, "invalid_request");

        assertEquals(1, http.events().size(), "a refused legacy append stores nothing");
        assertWallet("M1", 100, 1);
    }

    // ------------------------------------------------------------------ reset, guard, event listing

    @Test
    void resetClearsEverythingATestCouldObserve() {
        writeThreeEvents();
        inject("EV-000003");
        inject("EV-000001");
        inject("EV-000001");
        http.labPostJson("/lab/projection/rebuild");
        http.labPostJson("/lab/projection/pause");
        http.labPostJson("/lab/snapshot/take?member=M1");
        assertEquals(1L, Json.num(http.status(), "rebuilds"));

        http.reset();

        assertEquals(0, http.events().size());
        assertEquals(0, http.getJson("/api/v1/members").path("members").size());
        LedgerHttp.assertError(http.get("/api/v1/members/M1/wallet"), 404, "member_not_found");
        LedgerHttp.assertError(http.get("/lab/snapshot?member=M1"), 404, "snapshot_not_found");
        JsonNode status = http.status();
        for (String counter : new String[] {"checkpoint", "headPosition", "lagEvents", "applied", "duplicatesIgnored",
                "outOfOrderHeld", "heldNow", "rebuilds"}) {
            assertEquals(0L, Json.num(status, counter), counter + " after reset: " + status);
        }
        assertFalse(Json.bool(status, "paused"));
        assertFalse(Json.bool(http.getJson("/lab/info"), "projectionPaused"));

        // the position restarts at 1 and nothing held from before can interfere
        assertEquals("EV-000001", Json.str(http.earned("M1", "c-1", 10), "eventId"));
        assertEquals(1L, Json.num(http.step(), "applied"));
        assertReadModel("M1", 10, 1, 1, false);
    }

    @Test
    void labPostNeedsTheLabHeaderAndLabGetDoesNot() {
        for (int i = 1; i <= 5; i++) {
            http.earned("M1", "c-" + i, 10);
        }
        LedgerHttp.assertError(labPostWithoutHeader("/lab/reset"), 400, "lab_header_required");
        LedgerHttp.assertError(http.client().post("/lab/reset", null, Map.of("X-CoinLedger-Lab", "0")), 400, "lab_header_required");
        LedgerHttp.assertError(labPostWithoutHeader("/lab/projection/step"), 400, "lab_header_required");
        LedgerHttp.assertError(labPostWithoutHeader("/lab/projection/pause"), 400, "lab_header_required");
        LedgerHttp.assertError(labPostWithoutHeader("/lab/append-legacy?member=M1&type=PointsEarned&amount=5"), 400,
                "lab_header_required");
        LedgerHttp.assertError(labPostWithoutHeader("/lab/snapshot/delete?member=all"), 400, "lab_header_required");

        // the refused requests changed nothing
        assertEquals(5, http.events().size());
        assertEquals(5L, Json.num(http.getJson("/lab/snapshot?member=M1"), "version"));
        assertFalse(Json.bool(http.status(), "paused"));
        assertEquals("eventsourced", Json.str(http.getJson("/lab/info"), "application"));
    }

    @Test
    void eventsCanBeFilteredByMemberAndAMalformedMemberIsRejected() {
        http.earned("M1", "c-1", 10);
        http.earned("M1", "c-2", 10);
        http.earned("M2", "c-1", 10);

        assertEquals(3, http.events().size());
        assertEquals(2, http.events("M1").size());
        JsonNode other = http.events("M2");
        assertEquals(1, other.size());
        assertEquals(3L, Json.num(other.path(0), "position"), "positions are global across members");
        assertEquals(1L, Json.num(other.path(0), "version"), "versions are per member");
        assertNotNull(Instant.parse(Json.str(other.path(0), "recordedAt")));
        assertEquals(0, http.events("M3").size());
        LedgerHttp.assertError(http.get("/lab/events?member=bad"), 400, "invalid_request");
    }
}
