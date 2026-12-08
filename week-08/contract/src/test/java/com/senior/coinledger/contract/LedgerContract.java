package com.senior.coinledger.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.senior.coinledger.contract.ContractClient.Response;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * Shared black-box contract suite of CoinLedger for BOTH applications (role: the executable definition of the HTTP
 * contract of brief sections 3.1 and 3.2, run once against the event-sourced app and once against the CRUD baseline).
 *
 * <p>The suite talks to a running server only through HTTP ({@link ContractClient}); it never starts Spring and has no
 * Spring import. A variant provides the server through {@link #baseUrl()} and {@link #expectedApplication()}
 * ({@code eventsourced} or {@code crud}). Every test starts from an empty ledger because {@code @BeforeEach} calls
 * {@code POST /lab/reset} with the lab header; the lab endpoints therefore must be enabled
 * ({@code coinledger.lab.enabled=true}).
 *
 * <p>What is deliberately NOT here, because the two apps differ by design: command replay and {@code command_conflict},
 * {@code version_conflict}, the lab endpoints of the event store, snapshots, projection control and time travel
 * (all in {@link EventSourcingContract}); the pinned flaws of the baseline (they live in its own flaw test); the lab
 * guard and the lab-off 404 (they live in the apps' own tests). Where a body field differs by application the test
 * branches on {@link #expectedApplication()} and says so.
 *
 * <p>Read-model reads ({@code /balance}, {@code /history}) are eventually consistent in the event-sourced app, so every
 * test that asserts them first calls {@link #awaitProjection(String, int)}, which polls with a bound. The wallet
 * ({@code /wallet}) is strongly consistent and is asserted without waiting. This suite requires
 * {@code coinledger.projection.mode=auto} (the default). Only status and the {@code error} code of failures are
 * compared; message texts are free. GENERATED / NOT EXECUTED.
 */
public abstract class LedgerContract {

    /** API base path. */
    protected static final String API = "/api/v1";
    /** Member collection path. */
    protected static final String MEMBERS = API + "/members";
    /** The header every lab POST must carry (brief section 3.3, lab guard). */
    protected static final Map<String, String> LAB = Map.of("X-CoinLedger-Lab", "1");

    /** Event or transaction id: {@code EV-} (event store) or {@code TX-} (baseline) plus six digits. */
    protected static final Pattern EVENT_ID = Pattern.compile("^(EV|TX)-[0-9]{6}$");
    /** UTC ISO-8601 with seconds and the {@code Z} suffix (brief section 1, time format). */
    protected static final Pattern TIMESTAMP =
            Pattern.compile("^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z$");

    /** Error body fields (brief section 3). */
    protected static final List<String> ERROR_FIELDS = List.of("status", "error", "message");
    /** Command success body fields (brief section 3.1). */
    protected static final List<String> COMMAND_FIELDS =
            List.of("memberId", "eventId", "version", "type", "points", "balance");
    /** Wallet body fields (brief section 3.2). */
    protected static final List<String> WALLET_FIELDS = List.of("memberId", "balance", "version");
    /** Balance body fields (brief section 3.2). */
    protected static final List<String> BALANCE_FIELDS =
            List.of("memberId", "balance", "asOfVersion", "headVersion", "stale");
    /** History body fields (brief section 3.2). */
    protected static final List<String> HISTORY_FIELDS =
            List.of("memberId", "asOfVersion", "headVersion", "stale", "entries");
    /** History entry fields (brief section 3.2). */
    protected static final List<String> ENTRY_FIELDS =
            List.of("version", "eventId", "type", "points", "reason", "recordedAt", "balanceAfter");
    /** {@code /lab/info} fields (brief section 3.3). */
    protected static final List<String> LAB_INFO_FIELDS = List.of("application", "storage", "projectionMode",
            "projectionPaused", "snapshotEvery", "schemaVersion", "labEnabled");

    /** The HTTP client of the current test, created in {@link #resetToEmptyLedger()}. */
    protected ContractClient http;

    /** Base URL of the server under test, for example {@code http://127.0.0.1:20801}. */
    protected abstract String baseUrl();

    /** The application name the server must report in {@code /lab/info}: {@code eventsourced} or {@code crud}. */
    protected abstract String expectedApplication();

    /** Every test starts from an empty ledger: {@code POST /lab/reset} (both apps have it). */
    @BeforeEach
    protected void resetToEmptyLedger() {
        http = new ContractClient(baseUrl());
        Response reset = labPost("/lab/reset");
        assertEquals(200, reset.status(), "POST /lab/reset must answer 200 (is lab mode enabled?): " + reset.body());
    }

    /** True when the server under test is the event-sourced application. */
    protected boolean eventSourced() {
        return "eventsourced".equals(expectedApplication());
    }

    // ------------------------------------------------------------------------------------------ the standard story

    @Test
    void healthAnswersUpAndApiBodiesAreJson() {
        Response health = http.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertEquals("UP", Json.str(Json.tree(health.body()), "status"), "health status");

        // The actuator uses its own vendor media type, so only the API bodies are checked for application/json.
        List<Response> responses = List.of(earn("M1", "c-0001", 100), http.get(MEMBERS), http.get(MEMBERS + "/M1/wallet"),
                http.get(MEMBERS + "/M9/wallet"), earn("M1", "c-0002", 0));
        for (Response r : responses) {
            String type = r.header("Content-Type");
            assertNotNull(type, "Content-Type present for status " + r.status());
            assertTrue(type.toLowerCase().startsWith("application/json"),
                    "Content-Type must be application/json but was " + type + " for status " + r.status());
        }
    }

    @Test
    void earnThenRedeemAnswersTheExactBodiesInContractOrder() {
        Response earn = earn("M1", "c-0001", 100);
        JsonNode first = assertCommand(earn, 201, "M1", 1, "PointsEarned", 100, 100);
        assertRawOrder(earn.body(), COMMAND_FIELDS, "earn body in the raw text");
        assertNull(earn.header("Idempotent-Replay"), "a first success is never a replay");

        Response redeem = redeem("M1", "c-0002", 30);
        JsonNode second = assertCommand(redeem, 201, "M1", 2, "PointsRedeemed", 30, 70);
        assertRawOrder(redeem.body(), COMMAND_FIELDS, "redeem body in the raw text");
        assertNull(redeem.header("Idempotent-Replay"), "a first success is never a replay");
        // The id prefix differs by application (EV- or TX-); the exact EV- fixture ids are asserted in EventSourcingContract.
        assertTrue(!Json.str(first, "eventId").equals(Json.str(second, "eventId")), "every command gets its own id");
    }

    @Test
    void walletIsStronglyConsistentWithoutWaiting() {
        assertEquals(201, earn("M1", "c-0001", 100).status());
        assertWallet("M1", 100, 1);
        assertEquals(201, redeem("M1", "c-0002", 30).status());
        assertWallet("M1", 70, 2);
        Response r = http.get(MEMBERS + "/M1/wallet");
        assertRawOrder(r.body(), WALLET_FIELDS, "wallet body in the raw text");
    }

    @Test
    void balanceCatchesUpToTheStoryAndIsNotStale() {
        assertEquals(201, earn("M1", "c-0001", 100).status());
        assertEquals(201, redeem("M1", "c-0002", 30).status());
        awaitProjection("M1", 2);
        Response r = http.get(MEMBERS + "/M1/balance");
        assertEquals(200, r.status(), r.body());
        JsonNode balance = Json.tree(r.body());
        assertEquals(BALANCE_FIELDS, Json.names(balance), "balance body fields and their order");
        assertRawOrder(r.body(), BALANCE_FIELDS, "balance body in the raw text");
        assertEquals("M1", Json.str(balance, "memberId"));
        assertEquals(70L, Json.num(balance, "balance"), "balance from the read model");
        assertEquals(2L, Json.num(balance, "asOfVersion"));
        assertEquals(2L, Json.num(balance, "headVersion"));
        assertTrue(balance.path("stale").isBoolean(), "stale is a JSON boolean: " + r.body());
        assertFalse(Json.bool(balance, "stale"), "stale after the projection caught up");
    }

    @Test
    void historyListsBothEntriesInVersionOrderWithBalanceAfter() {
        assertEquals(201, earn("M1", "c-0001", 100).status());
        assertEquals(201, redeem("M1", "c-0002", 30).status());
        awaitProjection("M1", 2);
        Response r = http.get(MEMBERS + "/M1/history");
        assertEquals(200, r.status(), r.body());
        JsonNode history = Json.tree(r.body());
        assertEquals(HISTORY_FIELDS, Json.names(history), "history body fields and their order");
        assertEquals("M1", Json.str(history, "memberId"));
        assertEquals(2L, Json.num(history, "asOfVersion"));
        assertEquals(2L, Json.num(history, "headVersion"));
        assertFalse(Json.bool(history, "stale"), "stale after the projection caught up");
        JsonNode entries = history.path("entries");
        assertTrue(entries.isArray(), "entries must be an array: " + r.body());
        assertEquals(2, entries.size(), "two entries: " + r.body());
        for (int i = 0; i < 2; i++) {
            assertEquals(ENTRY_FIELDS, Json.names(entries.path(i)), "entry fields and their order");
            String recordedAt = Json.str(entries.path(i), "recordedAt");
            assertNotNull(recordedAt, "recordedAt present");
            assertTrue(TIMESTAMP.matcher(recordedAt).matches(), "recordedAt must be UTC ISO-8601 with seconds: " + recordedAt);
            Instant.parse(recordedAt);
        }
        JsonNode one = entries.path(0);
        assertEquals(1L, Json.num(one, "version"));
        assertTrue(EVENT_ID.matcher(String.valueOf(Json.str(one, "eventId"))).matches(),
                "history eventId must be EV-/TX- plus six digits: " + one);
        assertEquals("PointsEarned", Json.str(one, "type"));
        assertEquals(100L, Json.num(one, "points"));
        assertEquals("UNSPECIFIED", Json.str(one, "reason"), "the default reason");
        assertEquals(100L, Json.num(one, "balanceAfter"));
        JsonNode two = entries.path(1);
        assertEquals(2L, Json.num(two, "version"));
        assertTrue(EVENT_ID.matcher(String.valueOf(Json.str(two, "eventId"))).matches(),
                "history eventId must be EV-/TX- plus six digits: " + two);
        assertEquals("PointsRedeemed", Json.str(two, "type"));
        assertEquals(30L, Json.num(two, "points"));
        assertEquals("UNSPECIFIED", Json.str(two, "reason"));
        assertEquals(70L, Json.num(two, "balanceAfter"));
    }

    @Test
    void sevenCommandsKeepEveryBalanceAfterAndTheWalletInStep() {
        String[] kinds = {"earn", "earn", "redeem", "earn", "redeem", "earn", "redeem"};
        long[] points = {10, 20, 5, 30, 15, 1, 41};
        long[] expectedBalance = {10, 30, 25, 55, 40, 41, 0};
        for (int i = 0; i < kinds.length; i++) {
            Response r = "earn".equals(kinds[i])
                    ? earn("M1", "s-" + i, points[i]) : redeem("M1", "s-" + i, points[i]);
            assertCommand(r, 201, "M1", i + 1, "earn".equals(kinds[i]) ? "PointsEarned" : "PointsRedeemed",
                    points[i], expectedBalance[i]);
        }
        assertWallet("M1", 0, 7);
        awaitProjection("M1", 7);
        JsonNode entries = history("M1").path("entries");
        assertEquals(7, entries.size(), "seven entries");
        for (int i = 0; i < 7; i++) {
            assertEquals((long) (i + 1), Json.num(entries.path(i), "version"), "version of entry " + i);
            assertEquals(expectedBalance[i], Json.num(entries.path(i), "balanceAfter"), "balanceAfter of entry " + i);
            assertEquals("earn".equals(kinds[i]) ? "PointsEarned" : "PointsRedeemed", Json.str(entries.path(i), "type"));
        }
    }

    @Test
    void customReasonsAreKeptInTheHistory() {
        assertEquals(201, earn("M1", "c-0001", 100, "Welcome bonus", null).status());
        assertEquals(201, redeem("M1", "c-0002", 30, "Coffee_reward-2.0", null).status());
        assertEquals(201, earn("M1", "c-0003", 5).status());
        awaitProjection("M1", 3);
        JsonNode entries = history("M1").path("entries");
        assertEquals(3, entries.size());
        assertEquals("Welcome bonus", Json.str(entries.path(0), "reason"));
        assertEquals("Coffee_reward-2.0", Json.str(entries.path(1), "reason"));
        assertEquals("UNSPECIFIED", Json.str(entries.path(2), "reason"), "no reason means UNSPECIFIED");
    }

    @Test
    void membersAreListedSortedByNumericIdThenText() {
        // Insertion order is deliberately neither numeric nor textual order.
        for (String member : List.of("M999999", "M10", "M2", "M1", "M01", "M0")) {
            assertEquals(201, earn(member, "c-" + member, 10).status(), "earn for " + member);
        }
        Response r = http.get(MEMBERS);
        assertEquals(200, r.status(), r.body());
        assertEquals(List.of("members"), Json.names(Json.tree(r.body())), "members body fields");
        assertEquals(List.of("M0", "M01", "M1", "M2", "M10", "M999999"), memberIds(),
                "sorted by numeric id, ties broken by text");
    }

    @Test
    void membersListIsEmptyBeforeAnyEvent() {
        Response r = http.get(MEMBERS);
        assertEquals(200, r.status(), r.body());
        JsonNode root = Json.tree(r.body());
        assertEquals(List.of("members"), Json.names(root));
        assertTrue(root.path("members").isArray(), "members must be an array: " + r.body());
        assertEquals(0, root.path("members").size(), "no member exists before the first earn");
    }

    // ---------------------------------------------------------------------------------- points, redeem, invariants

    @Test
    void pointsBoundariesOneAndOneMillionAreAccepted() {
        assertCommand(earn("M1", "c-1", 1_000_000), 201, "M1", 1, "PointsEarned", 1_000_000, 1_000_000);
        assertCommand(redeem("M1", "c-2", 1_000_000), 201, "M1", 2, "PointsRedeemed", 1_000_000, 0);
        assertCommand(earn("M1", "c-3", 1), 201, "M1", 3, "PointsEarned", 1, 1);
        assertCommand(redeem("M1", "c-4", 1), 201, "M1", 4, "PointsRedeemed", 1, 0);
        assertWallet("M1", 0, 4);
    }

    @Test
    void pointsOutsideTheRangeAnswer422InvalidPointsForEarnAndRedeem() {
        long[] bad = {0, -1, 1_000_001, Long.MAX_VALUE, Long.MIN_VALUE};
        // The member does not exist yet: the range check comes before the member lookup of a redeem.
        for (long points : bad) {
            assertError(earn("M1", "c-e", points), 422, "invalid_points", "earn " + points);
            assertError(redeem("M1", "c-r", points), 422, "invalid_points", "redeem of an unknown member " + points);
        }
        assertNothingHappened("invalid points on an unknown member");

        assertEquals(201, earn("M1", "c-1", 100).status());
        for (long points : bad) {
            assertError(earn("M1", "c-e", points), 422, "invalid_points", "earn " + points + " for an existing member");
            assertError(redeem("M1", "c-r", points), 422, "invalid_points", "redeem " + points + " for an existing member");
        }
        assertWallet("M1", 100, 1);
    }

    @Test
    void redeemForAnUnknownMemberAnswers404AndCreatesNothing() {
        assertError(redeem("M1", "c-1", 30), 404, "member_not_found", "redeem for a member without events");
        assertError(redeem("M7", "c-2", 1), 404, "member_not_found", "redeem for another unknown member");
        assertNothingHappened("redeem for unknown members");
        assertError(http.get(MEMBERS + "/M1/wallet"), 404, "member_not_found", "no wallet was created");

        assertEquals(201, earn("M1", "c-3", 100).status());
        assertError(redeem("M2", "c-4", 1), 404, "member_not_found", "M2 still has no events");
        assertEquals(List.of("M1"), memberIds(), "only the member that earned exists");
    }

    @Test
    void insufficientPointsAnswers422AndChangesNothing() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertError(redeem("M1", "c-2", 101), 422, "insufficient_points", "one point too many");
        assertError(redeem("M1", "c-3", 1_000_000), 422, "insufficient_points", "far too many");
        assertWallet("M1", 100, 1);
        awaitProjection("M1", 1);
        assertEquals(1, history("M1").path("entries").size(), "a rejected redeem leaves no history entry");
    }

    @Test
    void theWholeBalanceCanBeRedeemedAndThenNothingIsLeft() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertCommand(redeem("M1", "c-2", 100), 201, "M1", 2, "PointsRedeemed", 100, 0);
        assertError(redeem("M1", "c-3", 1), 422, "insufficient_points", "nothing left");
        assertWallet("M1", 0, 2);
    }

    @Test
    void aRejectedCommandIsNotRememberedSoItsCommandIdCanBeUsedAgain() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertError(redeem("M1", "c-9", 500), 422, "insufficient_points", "rejected redeem");
        // Nothing was stored under c-9, so this is a fresh command and a 201 (never a 200 replay).
        assertCommand(redeem("M1", "c-9", 50), 201, "M1", 2, "PointsRedeemed", 50, 50);
        assertError(earn("M1", "c-8", 0), 422, "invalid_points", "rejected earn");
        assertCommand(earn("M1", "c-8", 5), 201, "M1", 3, "PointsEarned", 5, 55);
    }

    @Test
    void theSameCommandIdOnTwoMembersIsTwoCommands() {
        assertCommand(earn("M1", "shared", 100), 201, "M1", 1, "PointsEarned", 100, 100);
        assertCommand(earn("M2", "shared", 100), 201, "M2", 1, "PointsEarned", 100, 100);
        assertWallet("M1", 100, 1);
        assertWallet("M2", 100, 1);
    }

    @Test
    void expectedVersionOfTheRightValueIsAccepted() {
        assertCommand(earn("M1", "c-1", 100, null, 0), 201, "M1", 1, "PointsEarned", 100, 100);
        assertCommand(earn("M1", "c-2", 50, null, 1), 201, "M1", 2, "PointsEarned", 50, 150);
        assertCommand(redeem("M1", "c-3", 30, null, 2), 201, "M1", 3, "PointsRedeemed", 30, 120);
        assertWallet("M1", 120, 3);
    }

    @Test
    void commandIdsAndReasonsOfAllowedShapesAreAccepted() {
        String[] commandIds = {"1", "A_b-9", "a".repeat(64)};
        for (int i = 0; i < commandIds.length; i++) {
            Response r = earn("M1", commandIds[i], 1);
            assertCommand(r, 201, "M1", i + 1, "PointsEarned", 1, i + 1);
        }
        String[] reasons = {"a", "A b_c.d-1", "a".repeat(40)};
        for (int i = 0; i < reasons.length; i++) {
            Response r = earn("M1", "r-" + i, 1, reasons[i], null);
            assertEquals(201, r.status(), "reason '" + reasons[i] + "': " + r.body());
        }
        awaitProjection("M1", 6);
        JsonNode entries = history("M1").path("entries");
        assertEquals("a".repeat(40), Json.str(entries.path(5), "reason"), "the 40 character reason is kept whole");
    }

    // ---------------------------------------------------------------------- validation: media type, JSON, ids (4xx)

    @Test
    void nonJsonMediaTypeAnswers415() {
        String body = body("c-1", 100);
        for (String kind : List.of("earn", "redeem")) {
            String path = MEMBERS + "/M1/" + kind;
            assertError(http.post(path, body, Map.of("Content-Type", "text/plain")), 415, "unsupported_media_type",
                    kind + " text/plain");
            assertError(http.post(path, body, Map.of("Content-Type", "application/xml")), 415,
                    "unsupported_media_type", kind + " application/xml");
            assertError(http.post(path, body, Map.of("Content-Type", "application/json; charset=ISO-8859-1")), 415,
                    "unsupported_media_type", kind + " charset other than UTF-8");
            // The media type is judged before the body is read.
            assertError(http.post(path, "{bad", Map.of("Content-Type", "text/plain")), 415, "unsupported_media_type",
                    kind + " malformed body with the wrong media type");
            assertError(http.post(path, "", Map.of("Content-Type", "text/plain")), 415, "unsupported_media_type",
                    kind + " empty body with the wrong media type");
        }
        assertNothingHappened("unsupported media type");
    }

    @Test
    void jsonContentTypeWithUtf8CharsetIsAccepted() {
        Response r = http.post(MEMBERS + "/M1/earn", body("c-1", 100), Map.of("Content-Type", "application/json; charset=UTF-8"));
        assertEquals(201, r.status(), r.body());
    }

    @Test
    void malformedJsonAnswers400InvalidRequest() {
        assertInvalid("truncated object", "{\"commandId\":\"c-1\",\"points\":");
        assertInvalid("unquoted names", "{commandId:\"c-1\",points:100}");
        assertInvalid("not json", "not json");
        assertInvalid("trailing comma", "{\"commandId\":\"c-1\",\"points\":100,}");
        assertInvalid("single quotes", "{'commandId':'c-1','points':100}");
        assertInvalid("leading zeros in a number", "{\"commandId\":\"c-1\",\"points\":0100}");
        assertNothingHappened("malformed JSON");
    }

    @Test
    void trailingTokenAnswers400InvalidRequest() {
        String valid = body("c-1", 100);
        assertInvalid("second object after the first", valid + " {}");
        assertInvalid("garbage after the object", valid + " x");
        assertInvalid("object written twice", valid + valid);
        assertNothingHappened("trailing token");
    }

    @Test
    void duplicatePropertyAnswers400InvalidRequest() {
        assertInvalid("duplicate commandId", "{\"commandId\":\"c-1\",\"commandId\":\"c-2\",\"points\":100}");
        assertInvalid("duplicate points", "{\"commandId\":\"c-1\",\"points\":100,\"points\":100}");
        assertInvalid("duplicate reason", "{\"commandId\":\"c-1\",\"points\":100,\"reason\":\"a\",\"reason\":\"a\"}");
        assertInvalid("duplicate expectedVersion",
                "{\"commandId\":\"c-1\",\"points\":100,\"expectedVersion\":0,\"expectedVersion\":0}");
        assertNothingHappened("duplicate property");
    }

    @Test
    void unknownFieldAnswers400InvalidRequest() {
        assertInvalid("extra property", "{\"commandId\":\"c-1\",\"points\":100,\"note\":\"hi\"}");
        assertInvalid("misspelled commandId", "{\"commandID\":\"c-1\",\"points\":100}");
        assertInvalid("amount instead of points", "{\"commandId\":\"c-1\",\"amount\":100}");
        assertInvalid("member id in the body", "{\"commandId\":\"c-1\",\"points\":100,\"memberId\":\"M1\"}");
        assertNothingHappened("unknown field");
    }

    @Test
    void wronglyTypedPointsAnswer400InvalidRequest() {
        for (String points : List.of("\"100\"", "\"\"", "2.5", "-0.5", "true", "null", "[100]", "{}")) {
            assertInvalid("points " + points, rawBody("\"c-1\"", points, ""));
        }
        assertNothingHappened("wrongly typed points");
    }

    @Test
    void pointsBeyondTheRangeOfALongAnswer400InvalidRequest() {
        for (String huge : List.of("9223372036854775808", "99999999999999999999", "-9223372036854775809")) {
            assertInvalid("points " + huge, rawBody("\"c-1\"", huge, ""));
        }
        assertNothingHappened("points beyond long");
    }

    @Test
    void missingRequiredFieldAnswers400InvalidRequest() {
        assertInvalid("no commandId", "{\"points\":100}");
        assertInvalid("no points", "{\"commandId\":\"c-1\"}");
        assertInvalid("only optional fields", "{\"reason\":\"x\",\"expectedVersion\":0}");
        assertInvalid("empty object", "{}");
        assertNothingHappened("missing field");
    }

    @Test
    void emptyAndNonObjectBodiesAnswer400InvalidRequest() {
        assertInvalid("empty body", "");
        assertInvalid("whitespace only body", "   ");
        assertInvalid("array body", "[]");
        assertInvalid("number body", "12");
        assertInvalid("null body", "null");
        assertInvalid("string body", "\"text\"");
        assertNothingHappened("empty or non-object body");
    }

    @Test
    void bodiesAbove16KiBAnswer400InvalidRequest() {
        // Valid JSON, padded with whitespace beyond the 16 KiB cap: only the size rule can reject it.
        String padded = "{\"commandId\":\"c-1\",\"points\":100}" + " ".repeat(17_000);
        assertInvalid("valid but oversized (whitespace padding)", padded);
        String bigReason = "{\"commandId\":\"c-1\",\"points\":100,\"reason\":\"" + "a".repeat(20_000) + "\"}";
        assertInvalid("oversized reason", bigReason);
        assertNothingHappened("oversized body");
    }

    @Test
    void commandIdsThatDoNotMatchTheirPatternAnswer400InvalidRequest() {
        for (String id : List.of("", "bad id", "c;1", "c.1", "c/1", "a".repeat(65))) {
            assertInvalid("commandId '" + id + "'", rawBody("\"" + id + "\"", "100", ""));
        }
        for (String json : List.of("5", "null", "true", "[]", "{}")) {
            assertInvalid("commandId " + json, rawBody(json, "100", ""));
        }
        assertNothingHappened("invalid commandIds");
    }

    @Test
    void reasonsThatDoNotMatchTheirPatternAnswer400InvalidRequest() {
        for (String reason : List.of("", "bad;reason", "bad/reason", "bad\\treason", "a".repeat(41))) {
            assertInvalid("reason '" + reason + "'", rawBody("\"c-1\"", "100", ",\"reason\":\"" + reason + "\""));
        }
        for (String json : List.of("5", "true", "[]", "{}")) {
            assertInvalid("reason " + json, rawBody("\"c-1\"", "100", ",\"reason\":" + json));
        }
        assertNothingHappened("invalid reasons");
    }

    @Test
    void expectedVersionThatIsNotANonNegativeIntAnswers400InvalidRequest() {
        for (String json : List.of("\"1\"", "1.5", "true", "[]", "{}", "-1", "2147483648", "99999999999999999999")) {
            assertInvalid("expectedVersion " + json, rawBody("\"c-1\"", "100", ",\"expectedVersion\":" + json));
        }
        assertNothingHappened("invalid expectedVersion");
    }

    @Test
    void memberIdsThatDoNotMatchTheirPatternAnswer400OnCommands() {
        for (String member : List.of("m1", "M", "M1234567", "X1", "M1a", "1", "MM1")) {
            for (String kind : List.of("earn", "redeem")) {
                assertError(command(kind, member, body("c-1", 100)), 400, "invalid_request",
                        kind + " for member id '" + member + "'");
            }
        }
        assertNothingHappened("invalid member ids");
    }

    @Test
    void shapeErrorsAreJudgedBeforeTheBusinessRules() {
        // 400 before 422: an invalid reason beats an invalid points value.
        assertError(earn("M1", "c-1", 0, "bad;reason", null), 400, "invalid_request", "bad reason with points 0");
        // 400 before 422: an invalid member id beats an invalid points value.
        assertError(command("earn", "m1", body("c-1", 0)), 400, "invalid_request", "bad member id with points 0");
        // 400 before 404: a bad commandId beats the unknown member of a redeem.
        assertError(command("redeem", "M1", rawBody("\"bad id\"", "30", "")), 400, "invalid_request",
                "bad commandId for an unknown member");
        // 422 before 404: the points range beats the member lookup.
        assertError(redeem("M1", "c-2", 0), 422, "invalid_points", "points 0 for an unknown member");
        // And only then the member lookup.
        assertError(redeem("M1", "c-3", 30), 404, "member_not_found", "valid points for an unknown member");
        assertNothingHappened("order of checks");
    }

    // --------------------------------------------------------------------------- 404, 405 and the error body shape

    @Test
    void unknownMemberOnEveryQueryAnswers404MemberNotFound() {
        for (String member : List.of("M1", "M999999")) {
            assertError(http.get(MEMBERS + "/" + member + "/wallet"), 404, "member_not_found", "wallet of " + member);
            assertError(http.get(MEMBERS + "/" + member + "/balance"), 404, "member_not_found", "balance of " + member);
            assertError(http.get(MEMBERS + "/" + member + "/history"), 404, "member_not_found", "history of " + member);
        }
        // An id that does not match the regex is "no such member" for the wallet (brief section 3.2).
        for (String member : List.of("m1", "bad", "M1234567")) {
            assertError(http.get(MEMBERS + "/" + member + "/wallet"), 404, "member_not_found",
                    "wallet of the ill-formed id " + member);
        }
        assertEquals(201, earn("M2", "c-1", 5).status());
        assertError(http.get(MEMBERS + "/M1/wallet"), 404, "member_not_found", "M1 still unknown after M2 earned");
    }

    @Test
    void unknownPathAnswers404NotFound() {
        assertError(http.get(API + "/no-such-path"), 404, "not_found", "unknown path under the API");
        assertError(http.get("/no-such-root"), 404, "not_found", "unknown root path");
        assertError(http.get(MEMBERS + "/M1"), 404, "not_found", "the member resource itself has no representation");
        assertError(http.get(MEMBERS + "/M1/unknown"), 404, "not_found", "unknown member sub-resource");
        assertError(http.get(MEMBERS + "/M1/wallet/extra"), 404, "not_found", "unknown deeper wallet path");
        assertError(http.get("/lab/no-such-endpoint"), 404, "not_found", "unknown lab path (lab is enabled)");
    }

    @Test
    void wrongMethodAnswers405MethodNotAllowed() {
        assertError(http.send("DELETE", MEMBERS, null, Map.of()), 405, "method_not_allowed", "DELETE members");
        assertError(http.post(MEMBERS, "{}", Map.of()), 405, "method_not_allowed", "POST members");
        assertError(http.get(MEMBERS + "/M1/earn"), 405, "method_not_allowed", "GET earn");
        assertError(http.get(MEMBERS + "/M1/redeem"), 405, "method_not_allowed", "GET redeem");
        assertError(http.send("PUT", MEMBERS + "/M1/earn", "{}", Map.of()), 405, "method_not_allowed", "PUT earn");
        assertError(http.send("DELETE", MEMBERS + "/M1/redeem", null, Map.of()), 405, "method_not_allowed",
                "DELETE redeem");
        assertError(http.post(MEMBERS + "/M1/wallet", "{}", Map.of()), 405, "method_not_allowed", "POST wallet");
        assertError(http.post(MEMBERS + "/M1/balance", "{}", Map.of()), 405, "method_not_allowed", "POST balance");
        assertError(http.post(MEMBERS + "/M1/history", "{}", Map.of()), 405, "method_not_allowed", "POST history");
        assertError(http.send("DELETE", MEMBERS + "/M1/wallet", null, Map.of()), 405, "method_not_allowed",
                "DELETE wallet");
        assertNothingHappened("wrong methods");
    }

    @Test
    void everyErrorBodyHasExactlyStatusErrorMessageInOrder() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        String valid = body("c-2", 10);
        List<Response> errors = new ArrayList<>();
        errors.add(http.get(MEMBERS + "/M9/wallet"));
        errors.add(http.get(MEMBERS + "/M9/balance"));
        errors.add(http.get(MEMBERS + "/M9/history"));
        errors.add(http.post(MEMBERS + "/M1/earn", "{bad", Map.of()));
        errors.add(http.post(MEMBERS + "/M1/earn", valid, Map.of("Content-Type", "text/plain")));
        errors.add(earn("M1", "c-3", 0));
        errors.add(redeem("M9", "c-4", 5));
        errors.add(redeem("M1", "c-5", 500));
        errors.add(command("earn", "bad", valid));
        errors.add(http.get(API + "/no-such-path"));
        errors.add(http.send("DELETE", MEMBERS, null, Map.of()));
        errors.add(http.post("/lab/reset", null, Map.of()));
        for (Response r : errors) {
            assertTrue(r.status() >= 400, "expected an error status but got " + r.status() + " " + r.body());
            JsonNode body = Json.tree(r.body());
            assertEquals(ERROR_FIELDS, Json.names(body), "error body fields for status " + r.status() + ": " + r.body());
            assertRawOrder(r.body(), ERROR_FIELDS, "error fields in the raw text for status " + r.status());
            assertEquals((long) r.status(), Json.num(body, "status"), "body status equals the HTTP status: " + r.body());
            String message = message(r);
            assertNotNull(message, "message present: " + r.body());
            assertFalse(message.isBlank(), "message not blank: " + r.body());
            assertFalse(r.body().contains("Exception"), "no exception class in the body: " + r.body());
            assertFalse(r.body().contains("at com."), "no stack trace in the body: " + r.body());
        }
    }

    @Test
    void queryBodiesKeepTheContractFieldOrderInTheRawText() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());
        awaitProjection("M1", 2);
        assertRawOrder(http.get(MEMBERS + "/M1/wallet").body(), WALLET_FIELDS, "wallet");
        assertRawOrder(http.get(MEMBERS + "/M1/balance").body(), BALANCE_FIELDS, "balance");
        List<String> historyKeys = new ArrayList<>(HISTORY_FIELDS);
        historyKeys.addAll(ENTRY_FIELDS);
        assertRawOrder(http.get(MEMBERS + "/M1/history").body(), historyKeys, "history and its first entry");
        assertRawOrder(http.get(MEMBERS).body(), List.of("members"), "members");
    }

    // ----------------------------------------------------------------------------- time travel: the two apps differ

    @Test
    void asOfVersionIsSupportedByTheEventSourcedAppAndNotSupportedByTheBaseline() {
        assertEquals(201, earn("M1", "c-1", 100).status());
        assertEquals(201, redeem("M1", "c-2", 30).status());
        Response r = http.get(MEMBERS + "/M1/wallet?asOfVersion=1");
        if (eventSourced()) {
            assertEquals(200, r.status(), r.body());
            JsonNode wallet = Json.tree(r.body());
            assertEquals(WALLET_FIELDS, Json.names(wallet), "as-of wallet body fields and their order");
            assertEquals("M1", Json.str(wallet, "memberId"));
            assertEquals(100L, Json.num(wallet, "balance"), "balance as of version 1");
            assertEquals(1L, Json.num(wallet, "version"));
        } else {
            assertError(r, 501, "not_supported", "the baseline cannot answer a past balance");
        }
    }

    // ---------------------------------------------------------------------------------------------- concurrency

    @Test
    @Timeout(90)
    void twelveParallelRedeemsOfThirtyFromOneHundredKeepTheBalanceNonNegative() throws Exception {
        assertEquals(201, earn("M1", "c-seed", 100).status());
        List<Callable<Response>> jobs = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            final String commandId = "p-" + i;
            jobs.add(() -> redeem("M1", commandId, 30));
        }
        List<Response> responses = inParallel(jobs);

        // At most three redeems can win (100 -> 70 -> 40 -> 10). A loser is an insufficient-points rejection, or in the
        // event-sourced app a version conflict once its bounded retries (3 attempts in total) are used up. Only the
        // invariants are asserted, never how many writers win.
        List<Long> versions = new ArrayList<>();
        for (Response r : responses) {
            if (r.status() == 201) {
                JsonNode n = Json.tree(r.body());
                long version = Json.num(n, "version");
                versions.add(version);
                assertEquals("PointsRedeemed", Json.str(n, "type"));
                assertEquals(130L - 30L * version, Json.num(n, "balance"), "balance after version " + version);
            } else if (eventSourced() && r.status() == 409) {
                assertError(r, 409, "version_conflict", "a loser that exhausted its retries");
            } else {
                assertError(r, 422, "insufficient_points", "a losing parallel redeem");
            }
        }
        Collections.sort(versions);
        int winners = versions.size();
        assertTrue(winners >= 1 && winners <= 3, "between one and three redeems succeed but " + winners + " did");
        List<Long> contiguous = new ArrayList<>();
        for (int i = 0; i < winners; i++) {
            contiguous.add(2L + i);
        }
        assertEquals(contiguous, versions, "the winning versions are contiguous after the seed");
        long finalBalance = 100L - 30L * winners;
        assertTrue(finalBalance >= 0L, "the balance never goes below zero");
        assertWallet("M1", finalBalance, 1L + winners);
        awaitProjection("M1", 1 + winners);
        JsonNode entries = history("M1").path("entries");
        assertEquals(1 + winners, entries.size(), "the seed earn and the winning redeems");
        for (int i = 0; i <= winners; i++) {
            assertEquals((long) (i + 1), Json.num(entries.path(i), "version"));
            assertEquals(100L - 30L * i, Json.num(entries.path(i), "balanceAfter"), "balanceAfter of entry " + i);
        }
    }

    // ---------------------------------------------------------------------------------------------- lab endpoints

    @Test
    void labInfoNamesTheApplicationAndHasThePinnedShape() {
        Response r = http.get("/lab/info");
        assertEquals(200, r.status(), r.body());
        JsonNode info = Json.tree(r.body());
        assertEquals(LAB_INFO_FIELDS, Json.names(info), "lab info fields and their order");
        assertEquals(expectedApplication(), Json.str(info, "application"), "application");
        assertFalse(Json.bool(info, "projectionPaused"), "not paused after a reset");
        assertTrue(Json.bool(info, "labEnabled"), "labEnabled");
        assertTrue(info.path("snapshotEvery").isIntegralNumber(), "snapshotEvery is a number: " + r.body());
        assertTrue(info.path("schemaVersion").isIntegralNumber(), "schemaVersion is a number: " + r.body());
        if (eventSourced()) {
            String storage = Json.str(info, "storage");
            assertTrue("memory".equals(storage) || "jdbc".equals(storage), "storage memory or jdbc: " + storage);
            String mode = Json.str(info, "projectionMode");
            assertTrue("auto".equals(mode) || "manual".equals(mode), "projectionMode auto or manual: " + mode);
            assertEquals(2L, Json.num(info, "schemaVersion"), "current event schema version");
            assertTrue(Json.num(info, "snapshotEvery") >= 0L, "snapshotEvery is not negative");
        } else {
            assertEquals("memory", Json.str(info, "storage"));
            assertEquals("none", Json.str(info, "projectionMode"));
            assertEquals(0L, Json.num(info, "snapshotEvery"));
            assertEquals(0L, Json.num(info, "schemaVersion"));
        }
    }

    @Test
    void labResetClearsEverythingAndLetsEarlierCommandIdsBeUsedAgain() {
        assertEquals(201, earn("M1", "c-0001", 100).status());
        assertEquals(201, redeem("M1", "c-0002", 30).status());
        assertEquals(201, earn("M2", "c-0003", 5).status());
        awaitProjection("M1", 2);

        Response reset = labPost("/lab/reset");
        assertEquals(200, reset.status(), reset.body());
        JsonNode body = Json.tree(reset.body());
        assertEquals(List.of("status"), Json.names(body), "reset body fields");
        assertEquals("reset", Json.str(body, "status"));

        assertNothingHappened("after reset");
        for (String member : List.of("M1", "M2")) {
            assertError(http.get(MEMBERS + "/" + member + "/wallet"), 404, "member_not_found", "wallet after reset");
            assertError(http.get(MEMBERS + "/" + member + "/balance"), 404, "member_not_found", "balance after reset");
            assertError(http.get(MEMBERS + "/" + member + "/history"), 404, "member_not_found", "history after reset");
        }
        // The stream restarts at version 1, and an earlier commandId is usable again (a fresh 201 in both apps).
        Response again = earn("M1", "c-0001", 100);
        assertCommand(again, 201, "M1", 1, "PointsEarned", 100, 100);
        assertNull(again.header("Idempotent-Replay"), "not a replay after a reset");
    }

    // --------------------------------------------------------------------------------------------- helpers: HTTP

    /** POST to a lab path with the lab header and no body. */
    protected Response labPost(String path) {
        return http.post(path, null, LAB);
    }

    /** POST a raw body to {@code /members/{member}/{kind}} with the default media type {@code application/json}. */
    protected Response command(String kind, String member, String body) {
        return http.post(MEMBERS + "/" + member + "/" + kind, body, Map.of());
    }

    /** Earn without reason and without expectedVersion. */
    protected Response earn(String member, String commandId, long points) {
        return earn(member, commandId, points, null, null);
    }

    /** Earn; a null reason or expectedVersion leaves the optional field out of the body. */
    protected Response earn(String member, String commandId, long points, String reason, Integer expectedVersion) {
        return command("earn", member, body(commandId, points, reason, expectedVersion));
    }

    /** Redeem without reason and without expectedVersion. */
    protected Response redeem(String member, String commandId, long points) {
        return redeem(member, commandId, points, null, null);
    }

    /** Redeem; a null reason or expectedVersion leaves the optional field out of the body. */
    protected Response redeem(String member, String commandId, long points, String reason, Integer expectedVersion) {
        return command("redeem", member, body(commandId, points, reason, expectedVersion));
    }

    /** The minimal valid command body. */
    protected static String body(String commandId, long points) {
        return body(commandId, points, null, null);
    }

    /** A command body in the field order of the contract; the reason must not contain characters that need escaping. */
    protected static String body(String commandId, long points, String reason, Integer expectedVersion) {
        StringBuilder sb = new StringBuilder("{\"commandId\":\"").append(commandId).append("\",\"points\":").append(points);
        if (reason != null) {
            sb.append(",\"reason\":\"").append(reason).append('"');
        }
        if (expectedVersion != null) {
            sb.append(",\"expectedVersion\":").append(expectedVersion);
        }
        return sb.append('}').toString();
    }

    /**
     * A body with raw JSON values (the caller quotes strings), used to build wrongly typed requests.
     *
     * @param extraFields further members starting with a comma, or the empty string
     */
    protected static String rawBody(String commandIdJson, String pointsJson, String extraFields) {
        return "{\"commandId\":" + commandIdJson + ",\"points\":" + pointsJson + extraFields + "}";
    }

    /** GET a path that must answer 200 and return its parsed body. */
    protected JsonNode getOk(String path) {
        Response r = http.get(path);
        assertEquals(200, r.status(), path + ": " + r.body());
        return Json.tree(r.body());
    }

    /** The parsed {@code /history} body of a member (must be 200). */
    protected JsonNode history(String member) {
        JsonNode history = getOk(MEMBERS + "/" + member + "/history");
        assertEquals(HISTORY_FIELDS, Json.names(history), "history body fields and their order");
        return history;
    }

    /** The parsed {@code /balance} body of a member (must be 200). */
    protected JsonNode balance(String member) {
        JsonNode balance = getOk(MEMBERS + "/" + member + "/balance");
        assertEquals(BALANCE_FIELDS, Json.names(balance), "balance body fields and their order");
        return balance;
    }

    /** The member ids of {@code GET /members} in the order delivered. */
    protected List<String> memberIds() {
        JsonNode root = getOk(MEMBERS);
        assertEquals(List.of("members"), Json.names(root), "members body fields");
        JsonNode array = root.path("members");
        assertTrue(array.isArray(), "members must be an array: " + root);
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < array.size(); i++) {
            ids.add(Json.text(array.path(i)));
        }
        return ids;
    }

    /**
     * Polls {@code GET /members/{member}/balance} until {@code asOfVersion >= version} and {@code stale} is false: at
     * most 5 seconds in 25 ms steps. A failed wait is a test failure that carries the last response body.
     */
    protected void awaitProjection(String member, int version) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        String last;
        while (true) {
            Response r = http.get(MEMBERS + "/" + member + "/balance");
            last = "HTTP " + r.status() + " " + r.body();
            if (r.status() == 200) {
                JsonNode node = Json.tree(r.body());
                if (Json.num(node, "asOfVersion") >= version && node.path("stale").isBoolean()
                        && !Json.bool(node, "stale")) {
                    return;
                }
            }
            if (System.nanoTime() >= deadline) {
                fail("the projection of " + member + " did not reach version " + version + " within 5 s; last: " + last);
            }
            sleepOneStep();
        }
    }

    /** Sleeps one 25 ms polling step; an interrupt is restored and fails the test. */
    protected static void sleepOneStep() {
        try {
            Thread.sleep(25);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("interrupted while polling");
        }
    }

    /**
     * Runs the jobs at the same instant (ready latch, then one start latch; every wait is bounded) and returns their
     * responses in job order.
     */
    protected List<Response> inParallel(List<Callable<Response>> jobs) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(jobs.size());
        CountDownLatch ready = new CountDownLatch(jobs.size());
        CountDownLatch go = new CountDownLatch(1);
        List<Response> responses = new ArrayList<>();
        try {
            List<Future<Response>> futures = new ArrayList<>();
            for (Callable<Response> job : jobs) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return job.call();
                }));
            }
            assertTrue(ready.await(20, TimeUnit.SECONDS), "all workers must be ready");
            go.countDown();
            for (Future<Response> future : futures) {
                responses.add(future.get(60, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
        return responses;
    }

    // ------------------------------------------------------------------------------------------ helpers: assertions

    /** The message text of an error response, or null. */
    protected static String message(Response r) {
        return Json.str(Json.tree(r.body()), "message");
    }

    /** Asserts the strongly consistent wallet of a member. */
    protected void assertWallet(String member, long balance, long version) {
        Response r = http.get(MEMBERS + "/" + member + "/wallet");
        assertEquals(200, r.status(), "wallet of " + member + ": " + r.body());
        JsonNode wallet = Json.tree(r.body());
        assertEquals(WALLET_FIELDS, Json.names(wallet), "wallet body fields and their order");
        assertEquals(member, Json.str(wallet, "memberId"));
        assertEquals(balance, Json.num(wallet, "balance"), "wallet balance of " + member + ": " + r.body());
        assertEquals(version, Json.num(wallet, "version"), "wallet version of " + member + ": " + r.body());
    }

    /** Asserts a command success: status, field order, ids and values; returns the parsed body. */
    protected static JsonNode assertCommand(Response r, int status, String member, int version, String type, long points,
            long balance) {
        assertEquals(status, r.status(), r.body());
        JsonNode node = Json.tree(r.body());
        assertEquals(COMMAND_FIELDS, Json.names(node), "command body fields and their order: " + r.body());
        assertEquals(member, Json.str(node, "memberId"), "memberId");
        String eventId = Json.str(node, "eventId");
        assertNotNull(eventId, "eventId present: " + r.body());
        assertTrue(EVENT_ID.matcher(eventId).matches(), "eventId must be EV-/TX- plus six digits but was " + eventId);
        assertEquals((long) version, Json.num(node, "version"), "version: " + r.body());
        assertEquals(type, Json.str(node, "type"), "type: " + r.body());
        assertEquals(points, Json.num(node, "points"), "points: " + r.body());
        assertEquals(balance, Json.num(node, "balance"), "balance after the event: " + r.body());
        return node;
    }

    /** Nothing happened: no member has any event. */
    protected void assertNothingHappened(String context) {
        assertEquals(List.of(), memberIds(), context + ": no member may exist");
    }

    /** A command body that must be rejected with 400 invalid_request on both earn and redeem (valid media type). */
    protected void assertInvalid(String label, String body) {
        assertError(command("earn", "M1", body), 400, "invalid_request", "earn: " + label);
        assertError(command("redeem", "M1", body), 400, "invalid_request", "redeem: " + label);
    }

    /** Asserts HTTP status and error code, and that the body has exactly status, error, message in that order. */
    protected static void assertError(Response r, int status, String code, String context) {
        assertEquals(status, r.status(), context + ": HTTP status (body " + r.body() + ")");
        JsonNode body = Json.tree(r.body());
        assertEquals(ERROR_FIELDS, Json.names(body), context + ": error body fields (body " + r.body() + ")");
        assertEquals((long) status, Json.num(body, "status"), context + ": status field equals the HTTP status");
        assertEquals(code, Json.str(body, "error"), context + ": error code (body " + r.body() + ")");
        String message = Json.str(body, "message");
        assertNotNull(message, context + ": message present");
        assertFalse(message.isBlank(), context + ": message not blank");
    }

    /** The keys must appear in the raw text in the given order (the contract fixes the field order). */
    protected static void assertRawOrder(String raw, List<String> keys, String context) {
        int last = -1;
        for (String key : keys) {
            int index = raw.indexOf("\"" + key + "\"", last + 1);
            assertTrue(index > last, context + ": key '" + key + "' missing or out of order in " + raw);
            last = index;
        }
    }
}
