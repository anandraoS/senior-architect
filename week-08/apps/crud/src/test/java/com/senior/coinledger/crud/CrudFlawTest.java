package com.senior.coinledger.crud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.ContractClient;
import com.senior.coinledger.contract.Json;

import tools.jackson.databind.JsonNode;

/**
 * Spring context test that PINS the five BASELINE FLAWS of the CRUD ledger through HTTP (brief section 5; check C-16). These
 * tests describe behaviour that must NEVER be copied and never be "fixed": the event-sourced app answers every one of these
 * situations differently (replay, conflict, immutable history, time travel). Same context configuration as
 * {@code CrudContractTest} (lab enabled), so Spring caches one context; every test resets the application first.
 * UNVERIFIED (C-01): the Boot 4 package of {@code LocalServerPort}. GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"coinledger.lab.enabled=true"})
class CrudFlawTest {

    private static final Map<String, String> LAB = Map.of("X-CoinLedger-Lab", "1");

    @LocalServerPort
    int port;

    private ContractClient client;

    @BeforeEach
    void resetApplication() {
        client = new ContractClient("http://127.0.0.1:" + port);
        assertEquals(200, client.post("/lab/reset", null, LAB).status());
    }

    private ContractClient.Response earn(String member, String commandId, long points, String extraFields) {
        return client.post("/api/v1/members/" + member + "/earn",
                "{\"commandId\":\"" + commandId + "\",\"points\":" + points + extraFields + "}", Map.of());
    }

    private ContractClient.Response redeem(String member, String commandId, long points, String extraFields) {
        return client.post("/api/v1/members/" + member + "/redeem",
                "{\"commandId\":\"" + commandId + "\",\"points\":" + points + extraFields + "}", Map.of());
    }

    private JsonNode getOk(String path) {
        ContractClient.Response response = client.get(path);
        assertEquals(200, response.status(), path + " " + response.body());
        return Json.tree(response.body());
    }

    @Test
    void flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays() {
        ContractClient.Response first = earn("M1", "c-dup", 100, "");
        ContractClient.Response second = earn("M1", "c-dup", 100, "");

        assertEquals(201, first.status(), first.body());
        assertEquals(201, second.status(), second.body());
        assertNull(first.header("Idempotent-Replay"));
        assertNull(second.header("Idempotent-Replay"));
        JsonNode one = Json.tree(first.body());
        JsonNode two = Json.tree(second.body());
        assertEquals(List.of("memberId", "eventId", "version", "type", "points", "balance"), Json.names(one));
        assertEquals("TX-000001", Json.str(one, "eventId"));
        assertEquals("TX-000002", Json.str(two, "eventId"));
        assertEquals(100, Json.num(one, "balance"));
        assertEquals(200, Json.num(two, "balance"));
        assertEquals(2, Json.num(two, "version"));
        assertEquals(200, Json.num(getOk("/api/v1/members/M1/wallet"), "balance"));
        assertEquals(2, getOk("/api/v1/members/M1/history").path("entries").size());
    }

    @Test
    void flaw1TheSameCommandIdWithOtherPointsIsNotAConflictEither() {
        assertEquals(201, earn("M1", "c-dup", 100, "").status());

        ContractClient.Response other = earn("M1", "c-dup", 50, "");
        ContractClient.Response differentType = redeem("M1", "c-dup", 10, "");

        assertEquals(201, other.status(), other.body());
        assertEquals(201, differentType.status(), differentType.body());
        assertEquals(140, Json.num(getOk("/api/v1/members/M1/wallet"), "balance"));
    }

    @Test
    void flaw2AStaleOrFutureExpectedVersionIsAccepted() {
        ContractClient.Response future = earn("M1", "c-1", 100, ",\"expectedVersion\":5");
        assertEquals(201, future.status(), future.body());
        assertEquals(1, Json.num(Json.tree(future.body()), "version"));

        ContractClient.Response stale = redeem("M1", "c-2", 30, ",\"expectedVersion\":0");
        assertEquals(201, stale.status(), stale.body());
        assertEquals(2, Json.num(Json.tree(stale.body()), "version"));
        assertEquals(70, Json.num(Json.tree(stale.body()), "balance"));

        // a malformed expectedVersion is still refused by the shape check (validated, then ignored)
        assertEquals(400, earn("M1", "c-3", 1, ",\"expectedVersion\":\"1\"").status());
        assertEquals(400, earn("M1", "c-3", 1, ",\"expectedVersion\":-1").status());
        assertEquals(2, Json.num(getOk("/api/v1/members/M1/wallet"), "version"));
    }

    @Test
    void flaw3AnEditedHistoryRowLeavesTheBalanceAloneAndTheConsistencyCheckFlagsTheDrift() {
        assertEquals(201, earn("M1", "c-1", 100, "").status());
        assertEquals(201, redeem("M1", "c-2", 30, "").status());
        JsonNode clean = getOk("/lab/consistency");
        assertTrue(Json.bool(clean, "consistent"), clean.toString());
        assertEquals(0, clean.path("violations").size());

        ContractClient.Response edit = client.post("/lab/edit-transaction?member=M1&version=1&points=500", null, LAB);

        assertEquals(200, edit.status(), edit.body());
        JsonNode edited = Json.tree(edit.body());
        assertEquals(List.of("memberId", "version", "points"), Json.names(edited));
        assertEquals(500, Json.num(edited, "points"));
        JsonNode entries = getOk("/api/v1/members/M1/history").path("entries");
        assertEquals(500, Json.num(entries.get(0), "points"));
        assertEquals(100, Json.num(entries.get(0), "balanceAfter"));
        assertEquals(70, Json.num(getOk("/api/v1/members/M1/wallet"), "balance"));
        JsonNode drift = getOk("/lab/consistency");
        assertFalse(Json.bool(drift, "consistent"), drift.toString());
        assertEquals(1, drift.path("violations").size());
        assertTrue(Json.text(drift.path("violations").get(0)).contains("M1"));
    }

    @Test
    void flaw3TheLabEditRefusesUnknownMembersVersionsAndPoints() {
        assertEquals(201, earn("M1", "c-1", 100, "").status());

        assertEquals(404, client.post("/lab/edit-transaction?member=M2&version=1&points=5", null, LAB).status());
        ContractClient.Response noVersion = client.post("/lab/edit-transaction?member=M1&version=2&points=5", null, LAB);
        assertEquals(404, noVersion.status());
        assertEquals("version_not_found", Json.str(Json.tree(noVersion.body()), "error"));
        ContractClient.Response noPoints = client.post("/lab/edit-transaction?member=M1&version=1&points=0", null, LAB);
        assertEquals(422, noPoints.status());
        assertEquals("invalid_points", Json.str(Json.tree(noPoints.body()), "error"));
        assertEquals(400, client.post("/lab/edit-transaction?member=M1&version=x&points=5", null, LAB).status());
        assertEquals(400, client.post("/lab/edit-transaction?member=bad&version=1&points=5", null, LAB).status());
        assertEquals(400, client.post("/lab/edit-transaction?member=M1&version=1", null, LAB).status());
        assertEquals(100, Json.num(getOk("/api/v1/members/M1/history").path("entries").get(0), "points"));
    }

    @Test
    void flaw4TimeTravelIsNotSupported() {
        assertEquals(201, earn("M1", "c-1", 100, "").status());
        assertEquals(201, redeem("M1", "c-2", 30, "").status());

        for (String version : new String[] {"0", "1", "2", "99"}) {
            ContractClient.Response response = client.get("/api/v1/members/M1/wallet?asOfVersion=" + version);
            assertEquals(501, response.status(), response.body());
            JsonNode body = Json.tree(response.body());
            assertEquals("not_supported", Json.str(body, "error"));
            assertEquals(List.of("status", "error", "message"), Json.names(body));
        }
        assertEquals(404, client.get("/api/v1/members/M9/wallet?asOfVersion=1").status());
        assertEquals(400, client.get("/api/v1/members/M1/wallet?asOfVersion=abc").status());
        assertEquals(400, client.get("/api/v1/members/M1/wallet?asOfVersion=-1").status());
        assertEquals(70, Json.num(getOk("/api/v1/members/M1/wallet"), "balance"));
    }

    @Test
    void flaw5TheBalanceIsUpdatedInPlaceSoThereIsNoProjectionAndNothingIsEverStale() {
        assertEquals(201, earn("M1", "c-1", 100, "").status());
        assertEquals(201, redeem("M1", "c-2", 30, "").status());

        JsonNode balance = getOk("/api/v1/members/M1/balance");

        assertEquals(List.of("memberId", "balance", "asOfVersion", "headVersion", "stale"), Json.names(balance));
        assertEquals(70, Json.num(balance, "balance"));
        assertEquals(2, Json.num(balance, "asOfVersion"));
        assertEquals(2, Json.num(balance, "headVersion"));
        assertFalse(Json.bool(balance, "stale"));
        JsonNode history = getOk("/api/v1/members/M1/history");
        assertEquals(List.of("memberId", "asOfVersion", "headVersion", "stale", "entries"), Json.names(history));
        assertFalse(Json.bool(history, "stale"));
        assertEquals(2, history.path("entries").size());
        assertEquals(List.of("version", "eventId", "type", "points", "reason", "recordedAt", "balanceAfter"),
                Json.names(history.path("entries").get(0)));
        assertEquals("UNSPECIFIED", Json.str(history.path("entries").get(0), "reason"));
        assertEquals(100, Json.num(history.path("entries").get(0), "balanceAfter"));
        assertEquals(70, Json.num(history.path("entries").get(1), "balanceAfter"));
    }

    @Test
    @Timeout(60)
    void flaw5ParallelEarnsLoseNoUpdateInMemoryBecauseOfTheLockNotBecauseOfTheDesign() throws Exception {
        int threads = 12;
        int perThread = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<List<Integer>>> futures = new ArrayList<>();
        try {
            for (int t = 0; t < threads; t++) {
                final int worker = t;
                futures.add(pool.submit(() -> {
                    start.await();
                    List<Integer> statuses = new ArrayList<>();
                    for (int i = 0; i < perThread; i++) {
                        statuses.add(earn("M1", "c-" + worker + "-" + i, 1, "").status());
                    }
                    return statuses;
                }));
            }
            start.countDown();
            for (Future<List<Integer>> future : futures) {
                for (int status : future.get(30, TimeUnit.SECONDS)) {
                    assertEquals(201, status);
                }
            }
        } finally {
            pool.shutdownNow();
        }

        JsonNode wallet = getOk("/api/v1/members/M1/wallet");
        assertEquals(threads * perThread, Json.num(wallet, "balance"));
        assertEquals(threads * perThread, Json.num(wallet, "version"));
        assertTrue(Json.bool(getOk("/lab/consistency"), "consistent"));
    }

    @Test
    void theEventSourcingLabEndpointsDoNotExistInTheBaseline() {
        String[] getPaths = {
            "/lab/events", "/lab/reconcile", "/lab/snapshot?member=M1", "/lab/projection/status", "/lab/does-not-exist"
        };
        String[] postPaths = {
            "/lab/append-legacy?member=M1&type=PointsEarned&amount=5", "/lab/projection/pause", "/lab/projection/resume",
            "/lab/projection/step", "/lab/projection/inject?eventId=EV-000001", "/lab/projection/rebuild",
            "/lab/projection/corrupt?member=M1&balance=9", "/lab/snapshot/take?member=M1",
            "/lab/snapshot/corrupt?member=M1&balance=9", "/lab/snapshot/delete?member=all"
        };
        for (String path : getPaths) {
            ContractClient.Response response = client.get(path);
            assertEquals(404, response.status(), path);
            assertEquals("not_found", Json.str(Json.tree(response.body()), "error"), path);
        }
        for (String path : postPaths) {
            ContractClient.Response response = client.post(path, null, LAB);
            assertEquals(404, response.status(), path);
            assertEquals("not_found", Json.str(Json.tree(response.body()), "error"), path);
        }
    }

    @Test
    void labInfoDescribesTheBaselineAndResetRestartsTheTransactionCounter() {
        JsonNode info = getOk("/lab/info");
        assertEquals(List.of("application", "storage", "projectionMode", "projectionPaused", "snapshotEvery",
                "schemaVersion", "labEnabled"), Json.names(info));
        assertEquals("crud", Json.str(info, "application"));
        assertEquals("memory", Json.str(info, "storage"));
        assertEquals("none", Json.str(info, "projectionMode"));
        assertTrue(Json.bool(info, "labEnabled"));

        ContractClient.Response first = earn("M1", "c-1", 5, "");
        assertEquals("TX-000001", Json.str(Json.tree(first.body()), "eventId"));
        assertEquals(200, client.post("/lab/reset", null, LAB).status());
        assertEquals(404, client.get("/api/v1/members/M1/wallet").status());
        ContractClient.Response again = earn("M2", "c-1", 5, "");
        assertEquals("TX-000001", Json.str(Json.tree(again.body()), "eventId"));
        assertNotEquals("M1", Json.str(Json.tree(again.body()), "memberId"));
    }
}
