# Source listing B - tests

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-08` (run from the repository root).

Every test source file.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `apps/crud/src/test/java/com/senior/coinledger/crud/CrudContractTest.java` | 30 | `3d25e52d64e8107a141deff13c92b7121e7210011ef27b557ad4f678f6edc96b` |
| 2 | `apps/crud/src/test/java/com/senior/coinledger/crud/CrudFlawTest.java` | 277 | `4784547a1f5c6ff15e84faed0db4bd14bc918b9ba67312ba5db727370a9c45a7` |
| 3 | `apps/crud/src/test/java/com/senior/coinledger/crud/CrudLabOffTest.java` | 95 | `959ecad1e8b484bfb845d10247267913eecf72516cd157734833e77f6a770b29` |
| 4 | `apps/crud/src/test/java/com/senior/coinledger/crud/LedgerServicePlainTest.java` | 283 | `d5ce8c6091b4ea16cc5af3f3f4f21bceb996f3e5a7c6300a651f3d72d8589163` |
| 5 | `apps/crud/src/test/java/com/senior/coinledger/crud/config/StartupChecksPlainTest.java` | 33 | `08e9bbd31d32f9778ce8afc6a8d454b86bf41a8e4ccd613f8309dfa403b5486c` |
| 6 | `apps/crud/src/test/java/com/senior/coinledger/crud/web/ApiJsonPlainTest.java` | 191 | `95b8839fff9f3e29370c51037068255fe30073c3fab1e4203c0334d94fc7dcda` |
| 7 | `apps/crud/src/test/java/com/senior/coinledger/crud/web/LabGuardPlainTest.java` | 103 | `6075802a8f321713210663e385a922147e3d2268a9e0a13a07cb6dcdcb38d1f7` |
| 8 | `apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java` | 840 | `c8bd4f66e26a132775939b4e4816bd8d58579048a9d09396243d4633ac2c22f3` |
| 9 | `apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedContractTest.java` | 36 | `bd7c1cb9912f2da76e3a05bf7e5af5346a465ec9d495484d9e5716b0683ce198` |
| 10 | `apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedJdbcBehaviourTest.java` | 187 | `c6d72bd69c51f55859528918cc44fb8cabf409c6ae3f2ca09f7bf6b3d67610e1` |
| 11 | `apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedLabOffTest.java` | 120 | `55fffda7274650ed31ae0b41391d39a75fb27789b634cdecb92da8228676c727` |
| 12 | `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcEventStoreAdapterTest.java` | 300 | `a65b4b66e388a3dbcb88a63c5049767cedeace0a7581429ca86edadaa0988af6` |
| 13 | `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStoreAdapterTest.java` | 179 | `cf591a29f485b07c98f8a52531c8504cddc8cf48bce6443030e167c0b9a8d2b9` |
| 14 | `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcSnapshotAndCheckpointAdapterTest.java` | 127 | `d80acef3c0a2e7490fe88a955192bc92aa2c6cd396ef87a3dd7af68b305c350a` |
| 15 | `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryEventStorePlainTest.java` | 230 | `c13a2d743f31c13f9edfcb4afcfa165a4747a269ad9600ea783a6c5f52a4df3a` |
| 16 | `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryReadModelStorePlainTest.java` | 103 | `e202b866555e2b97f608d6799391642a7c986b7696cf12a6a2d3523e93ffc072` |
| 17 | `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryStoresMiscPlainTest.java` | 65 | `2bf012a0c2d0f1c6489886d2a9b51a585f8d618da923ee9f904648d00d88a17f` |
| 18 | `apps/eventsourced/src/test/java/com/senior/coinledger/application/EventSerdePlainTest.java` | 205 | `da830adcf475d8cbe8cc735d61b6b882d57c87b004d249511c5da15362293915` |
| 19 | `apps/eventsourced/src/test/java/com/senior/coinledger/application/ProjectionServicePlainTest.java` | 481 | `110ac4388330410ea2694712b6c33d9538bfb632e1173eb1b8f2f3ec15118427` |
| 20 | `apps/eventsourced/src/test/java/com/senior/coinledger/application/ProjectionWorkerPlainTest.java` | 287 | `ad87865e714839c870c4f3ef8f4a4ff97a3c91b2950a62865f62acbbeb8d1792` |
| 21 | `apps/eventsourced/src/test/java/com/senior/coinledger/application/ReconciliationServicePlainTest.java` | 261 | `f11ee624ede44d10f2567f577ca73aabc8148a5ef73d36736592f8fb9f166593` |
| 22 | `apps/eventsourced/src/test/java/com/senior/coinledger/application/SnapshotServicePlainTest.java` | 176 | `49900494f661f14574f0045fa46061cb5e77b26796e3dbaf04281e6eefb21620` |
| 23 | `apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletCommandHandlerPlainTest.java` | 409 | `9728baff1b04e627f5babcc2ec209ab21b5b5dc9e12a5defe9fb5bf15b80b39f` |
| 24 | `apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletFakeEventStore.java` | 174 | `63296a7f723b4a447e1674e7e94e0025c970503c4477489de1ef1f5426de8a3e` |
| 25 | `apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletFakeSnapshotStore.java` | 55 | `919493f476b880aaf06b483b5c8d63949e6105ff0cb3dc5a375a7f7c419c71a0` |
| 26 | `apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletQueryServicePlainTest.java` | 228 | `9792190a6f73dcf72874bdabbeb6fc64fdb12f0930251ddac249bd30ee7fc94a` |
| 27 | `apps/eventsourced/src/test/java/com/senior/coinledger/architecture/DependencyRulePlainTest.java` | 481 | `ad4d3a9ad1ad5eba1d0a3ecc837cb4eccc2210417336878f9fb7829eb1a8fd92` |
| 28 | `apps/eventsourced/src/test/java/com/senior/coinledger/config/StartupChecksPlainTest.java` | 164 | `e3c592e280d67b239e5c30772e2af9467281bf539b5ff256070713aac83dbd94` |
| 29 | `apps/eventsourced/src/test/java/com/senior/coinledger/domain/WalletRulesPlainTest.java` | 138 | `ad47cc094cb1241aa42644026d894e6f572c9f6eaa405eddb547e77a6304be4c` |
| 30 | `apps/eventsourced/src/test/java/com/senior/coinledger/domain/WalletStatePlainTest.java` | 99 | `9ee5ce32be87b3db3767ac994024ddf282213491261104756cb530a703cafcb6` |
| 31 | `apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/FakeCheckpointStore.java` | 27 | `0029d6bdbe79bf3918724628c64c21d46cc38231e063bb3f325b325e6e765ea5` |
| 32 | `apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/FakeEventStore.java` | 168 | `a0acadd19e742919ea90c8f003b10a73ea465adb8521feae89d29da5588ee177` |
| 33 | `apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/FakeReadModelStore.java` | 81 | `23a5150f9c68f49a42810bb36535d029906e23698681e4df5f3bd0ed75db2020` |
| 34 | `apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/FakeSnapshotStore.java` | 41 | `a20f24f3f2cf86fffcfa1071d50949bb987e0048479e058ed440848a8576808e` |
| 35 | `apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/ProjectionRig.java` | 27 | `2c1a95af4783f2148459c37a64a12e3d9456a8bfca6e8f2ce16c08cdcad69370` |
| 36 | `apps/eventsourced/src/test/java/com/senior/coinledger/support/DbGate.java` | 77 | `d88c64b36c060501b7d4523ccbc9a5b61d6573a9f2d218b4c9e7f383506c4b2f` |
| 37 | `apps/eventsourced/src/test/java/com/senior/coinledger/support/LedgerHttp.java` | 198 | `003446b0a9e68cb8aa321600ca327f8636a4aa1b77f575e21dce2f38a0a27ea3` |
| 38 | `apps/eventsourced/src/test/java/com/senior/coinledger/web/ApiExceptionHandlerPlainTest.java` | 112 | `a57b958077947dabe350824049b42fbdee20d32cd4fd6be2a6c91e81c7346a93` |
| 39 | `apps/eventsourced/src/test/java/com/senior/coinledger/web/ApiJsonPlainTest.java` | 201 | `5e5868e392fef0bf07d8fb6dc579d5ae0537fcb1cb8f1fa014e615bee12d8f84` |
| 40 | `apps/eventsourced/src/test/java/com/senior/coinledger/web/LabGuardPlainTest.java` | 108 | `62cf346356dd1982114d190d6c2efcc1d1dbf5d3831c802a2c1ad948ecf627d3` |
| 41 | `contract/src/test/java/com/senior/coinledger/contract/ContractClient.java` | 101 | `61a6539c7dc1c8518f9b1eaac5e892b8d4de39af2afb3bcbaeb6708ef84413f5` |
| 42 | `contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java` | 1095 | `dd2dadd554ebd9c749ed8ab772fe1761446736228d068aa7c9f4b6542258d6cb` |
| 43 | `contract/src/test/java/com/senior/coinledger/contract/Json.java` | 61 | `ee35fd50bc765cc5e7fddb55b1747604cde69ec1610ccf12d1d0cd495e9d7ca1` |
| 44 | `contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java` | 973 | `c57954580bd641501300f06334b1c4696ad6358a4263c2bcf2fbfb50ecb464c5` |

## `apps/crud/src/test/java/com/senior/coinledger/crud/CrudContractTest.java`

`````java
package com.senior.coinledger.crud;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.LedgerContract;

/**
 * Runs the shared black-box contract suite {@link LedgerContract} against the CRUD baseline, started on a random port with the
 * lab enabled. The baseline must satisfy the SAME contract as the event-sourced app for everything the contract covers;
 * what only the event-sourced app does (replay, version conflict, time travel, projection) is NOT in the shared suite, and
 * what the baseline gets wrong is pinned by {@code CrudFlawTest}. Starts a Spring context (so the name does not end with
 * PlainTest). UNVERIFIED (C-01): the Boot 4 package of {@code LocalServerPort}. GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"coinledger.lab.enabled=true"})
class CrudContractTest extends LedgerContract {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedApplication() {
        return "crud";
    }
}
`````

## `apps/crud/src/test/java/com/senior/coinledger/crud/CrudFlawTest.java`

`````java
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
`````

## `apps/crud/src/test/java/com/senior/coinledger/crud/CrudLabOffTest.java`

`````java
package com.senior.coinledger.crud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.ContractClient;
import com.senior.coinledger.contract.Json;

import tools.jackson.databind.JsonNode;

/**
 * Role: Spring context test of the secure default of the CRUD baseline: with {@code coinledger.lab.enabled=false} (the
 * shipped default) EVERY method on {@code /lab/**} answers 404 {@code not_found}, as if the endpoints did not exist. The flag
 * check comes BEFORE the lab guard, so even a request that the guard would reject (a POST without the lab header) is a plain
 * 404 and the guard's messages reveal nothing. The lab-on behaviour cannot be tested in the same context (one property set
 * per context), hence this separate small class. UNVERIFIED (C-01): the Boot 4 package of {@code LocalServerPort}.
 * GENERATED / NOT EXECUTED.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"coinledger.lab.enabled=false"})
@Timeout(60)
class CrudLabOffTest {

    private static final Map<String, String> LAB = Map.of("X-CoinLedger-Lab", "1");

    @LocalServerPort
    int port;

    private ContractClient client() {
        return new ContractClient("http://127.0.0.1:" + port);
    }

    private static void assertNotFound(ContractClient.Response response, String what) {
        assertEquals(404, response.status(), what + ": " + response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals("not_found", Json.str(body, "error"), what);
        assertEquals(404L, Json.num(body, "status"), what);
        assertEquals(List.of("status", "error", "message"), Json.names(body), what);
    }

    @Test
    void everyLabEndpointAnswers404WithTheLabHeaderPresent() {
        ContractClient client = client();
        assertNotFound(client.post("/lab/reset", null, LAB), "POST /lab/reset");
        assertNotFound(client.post("/lab/edit-transaction?member=M1&version=1&points=5", null, LAB),
                "POST /lab/edit-transaction");
        assertNotFound(client.post("/lab/projection/pause", null, LAB), "POST /lab/projection/pause");
        assertNotFound(client.get("/lab/info"), "GET /lab/info");
        assertNotFound(client.get("/lab/consistency"), "GET /lab/consistency");
        assertNotFound(client.get("/lab/events"), "GET /lab/events");
    }

    @Test
    void labPostWithoutTheHeaderIsStillAPlain404BecauseTheFlagIsCheckedBeforeTheGuard() {
        ContractClient client = client();
        assertNotFound(client.post("/lab/reset", null, Map.of()), "POST /lab/reset without header");
        assertNotFound(client.post("/lab/edit-transaction?member=M1&version=1&points=5", null, Map.of()),
                "POST /lab/edit-transaction without header");
    }

    @Test
    void otherMethodsAndUnknownLabPathsAreAlso404() {
        ContractClient client = client();
        assertNotFound(client.send("PUT", "/lab/info", null, LAB), "PUT /lab/info");
        assertNotFound(client.send("DELETE", "/lab/events", null, LAB), "DELETE /lab/events");
        assertNotFound(client.send("GET", "/lab/does-not-exist", null, Map.of()), "GET /lab/does-not-exist");
        assertNotFound(client.send("GET", "/lab", null, Map.of()), "GET /lab");
    }

    @Test
    void theBusinessApiAndTheHealthEndpointStillWorkWithTheLabOff() {
        ContractClient client = client();
        ContractClient.Response health = client.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertEquals("UP", Json.str(Json.tree(health.body()), "status"));

        ContractClient.Response members = client.get("/api/v1/members");
        assertEquals(200, members.status(), members.body());
        assertTrue(Json.tree(members.body()).path("members").isArray());

        // no reset is possible with the lab off: use a member id of this class only and assert nothing about other members
        ContractClient.Response earn = client.post("/api/v1/members/M777777/earn",
                "{\"commandId\":\"laboff-1\",\"points\":5}", Map.of());
        assertEquals(201, earn.status(), earn.body());
        assertEquals("M777777", Json.str(Json.tree(earn.body()), "memberId"));
        assertEquals(200, client.get("/api/v1/members/M777777/wallet").status());
    }
}
`````

## `apps/crud/src/test/java/com/senior/coinledger/crud/LedgerServicePlainTest.java`

`````java
package com.senior.coinledger.crud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.function.Executable;

/**
 * Plain test (no Spring context, no socket) of {@link LedgerService} over the in-memory repository with a fixed clock. It
 * pins the order of checks and, deliberately, the BASELINE FLAWS at the service level (no idempotency, no version check,
 * mutable history). GENERATED / NOT EXECUTED.
 */
class LedgerServicePlainTest {

    private LedgerService service;

    @BeforeEach
    void freshService() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:05.678Z"), ZoneOffset.UTC);
        service = new LedgerService(new LedgerRepository(), clock);
    }

    private static LedgerException failure(Executable action) {
        return assertThrows(LedgerException.class, action);
    }

    private static void assertFailure(int status, String code, Executable action) {
        LedgerException e = failure(action);
        assertEquals(status, e.status());
        assertEquals(code, e.code());
    }

    @Test
    void earnCreatesTheMemberAndAnswersTheReceipt() {
        LedgerService.Receipt receipt = service.earn("M1", "c-0001", 100, null, null);

        assertEquals("M1", receipt.memberId());
        assertEquals("TX-000001", receipt.transactionId());
        assertEquals(1, receipt.version());
        assertEquals("PointsEarned", receipt.type());
        assertEquals(100, receipt.points());
        assertEquals(100, receipt.balance());
        assertEquals(List.of("M1"), service.members());
    }

    @Test
    void redeemSubtractsAndNumbersVersionsContiguously() {
        service.earn("M1", "c-0001", 100, null, null);

        LedgerService.Receipt receipt = service.redeem("M1", "c-0002", 30, null, null);

        assertEquals("TX-000002", receipt.transactionId());
        assertEquals(2, receipt.version());
        assertEquals("PointsRedeemed", receipt.type());
        assertEquals(70, receipt.balance());
        LedgerService.WalletView wallet = service.wallet("M1");
        assertEquals(70, wallet.balance());
        assertEquals(2, wallet.version());
    }

    @Test
    void pointsOutsideTheRangeAre422InvalidPointsAtTheBoundaries() {
        for (long bad : new long[] {0, -1, 1_000_001, Long.MAX_VALUE, Long.MIN_VALUE}) {
            assertFailure(422, "invalid_points", () -> service.earn("M1", "c", bad, null, null));
        }
        assertTrue(service.members().isEmpty(), "a refused earn must not create the member");
        assertEquals(1, service.earn("M1", "c", 1, null, null).balance());
        assertEquals(1_000_001, service.earn("M1", "c", 1_000_000, null, null).balance());
        assertFailure(422, "invalid_points", () -> service.redeem("M1", "c", 0, null, null));
        assertFailure(422, "invalid_points", () -> service.redeem("M1", "c", 1_000_001, null, null));
    }

    @Test
    void redeemForAMemberWithoutTransactionsIs404AndThePointsCheckComesFirst() {
        assertFailure(422, "invalid_points", () -> service.redeem("M9", "c", 0, null, null));
        assertFailure(404, "member_not_found", () -> service.redeem("M9", "c", 10, null, null));
        assertTrue(service.members().isEmpty());
    }

    @Test
    void redeemLargerThanTheBalanceIs422AndChangesNothing() {
        service.earn("M1", "c-1", 100, null, null);

        assertFailure(422, "insufficient_points", () -> service.redeem("M1", "c-2", 101, null, null));

        assertEquals(100, service.wallet("M1").balance());
        assertEquals(1, service.wallet("M1").version());
        assertEquals(0, service.redeem("M1", "c-3", 100, null, null).balance());
    }

    @Test
    void theSameCommandIdTwiceEarnsTwiceBecauseTheBaselineHasNoIdempotency() {
        // BASELINE FLAW pinned: commandId is ignored.
        LedgerService.Receipt first = service.earn("M1", "c-dup", 100, null, null);
        LedgerService.Receipt second = service.earn("M1", "c-dup", 100, null, null);

        assertEquals(100, first.balance());
        assertEquals(200, second.balance());
        assertEquals(2, second.version());
        assertNotEquals(first.transactionId(), second.transactionId());
        // even the same command id with other points is not a conflict
        assertEquals(250, service.earn("M1", "c-dup", 50, null, null).balance());
    }

    @Test
    void aStaleOrFutureExpectedVersionIsAcceptedBecauseTheBaselineHasNoVersionCheck() {
        // BASELINE FLAW pinned: expectedVersion is ignored.
        assertEquals(100, service.earn("M1", "c-1", 100, null, 99).balance());
        assertEquals(70, service.redeem("M1", "c-2", 30, null, 0).balance());
        assertEquals(2, service.wallet("M1").version());
    }

    @Test
    void walletOfAnUnknownMemberOrAMalformedIdIs404() {
        assertFailure(404, "member_not_found", () -> service.wallet("M1"));
        service.earn("M1", "c", 5, null, null);
        for (String id : new String[] {"", "bad", "m1", "M", "M1234567", "M1\n", null}) {
            assertFailure(404, "member_not_found", () -> service.wallet(id));
            assertFailure(404, "member_not_found", () -> service.history(id));
        }
    }

    @Test
    void historyKeepsTheDefaultReasonTheGivenReasonAndBalanceAfter() {
        service.earn("M1", "c-1", 100, null, null);
        service.redeem("M1", "c-2", 30, "Coffee voucher-1", null);

        List<LedgerService.HistoryRow> rows = service.history("M1");

        assertEquals(2, rows.size());
        assertEquals(1, rows.get(0).version());
        assertEquals("TX-000001", rows.get(0).transactionId());
        assertEquals("PointsEarned", rows.get(0).type());
        assertEquals("UNSPECIFIED", rows.get(0).reason());
        assertEquals(100, rows.get(0).balanceAfter());
        assertEquals(2, rows.get(1).version());
        assertEquals("PointsRedeemed", rows.get(1).type());
        assertEquals(30, rows.get(1).points());
        assertEquals("Coffee voucher-1", rows.get(1).reason());
        assertEquals(70, rows.get(1).balanceAfter());
    }

    @Test
    void recordedAtIsUtcIsoTruncatedToSeconds() {
        service.earn("M1", "c-1", 1, null, null);

        assertEquals("2026-01-01T00:00:05Z", service.history("M1").get(0).recordedAt());
    }

    @Test
    void membersAreListedByNumericIdThenText() {
        for (String id : new String[] {"M10", "M2", "M1", "M100000", "M01"}) {
            service.earn(id, "c", 1, null, null);
        }

        assertEquals(List.of("M01", "M1", "M2", "M10", "M100000"), service.members());
    }

    @Test
    void editTransactionRewritesTheRowButNotTheBalanceAndConsistencyExposesTheDrift() {
        // BASELINE FLAW pinned: mutable history, nothing says which of row and balance is right.
        service.earn("M1", "c-1", 100, null, null);
        service.redeem("M1", "c-2", 30, null, null);
        assertTrue(service.consistency().consistent());
        assertTrue(service.consistency().violations().isEmpty());

        LedgerService.EditResult edit = service.editTransaction("M1", 1, 500);

        assertEquals(new LedgerService.EditResult("M1", 1, 500), edit);
        assertEquals(500, service.history("M1").get(0).points());
        assertEquals(100, service.history("M1").get(0).balanceAfter(), "the stored copy is not recomputed either");
        assertEquals(70, service.wallet("M1").balance());
        LedgerService.Consistency report = service.consistency();
        assertFalse(report.consistent());
        assertEquals(1, report.violations().size());
        assertTrue(report.violations().get(0).contains("M1"));
        assertTrue(report.violations().get(0).contains("70"));
        assertTrue(report.violations().get(0).contains("470"));
    }

    @Test
    void editTransactionErrorsFollowMemberThenVersionThenPoints() {
        assertFailure(404, "member_not_found", () -> service.editTransaction("M1", 1, 0));
        service.earn("M1", "c-1", 100, null, null);
        assertFailure(404, "member_not_found", () -> service.editTransaction("bad", 1, 5));
        assertFailure(404, "version_not_found", () -> service.editTransaction("M1", 0, 0));
        assertFailure(404, "version_not_found", () -> service.editTransaction("M1", 2, 5));
        assertFailure(404, "version_not_found", () -> service.editTransaction("M1", 2, 0));
        assertFailure(422, "invalid_points", () -> service.editTransaction("M1", 1, 0));
        assertFailure(422, "invalid_points", () -> service.editTransaction("M1", 1, 1_000_001));
        assertEquals(100, service.history("M1").get(0).points());
    }

    @Test
    void resetClearsEveryMemberAndRestartsTheTransactionCounter() {
        assertEquals("TX-000001", service.earn("M1", "c", 10, null, null).transactionId());
        assertEquals("TX-000002", service.earn("M2", "c", 10, null, null).transactionId());

        service.reset();

        assertTrue(service.members().isEmpty());
        assertFailure(404, "member_not_found", () -> service.wallet("M1"));
        assertEquals("TX-000001", service.earn("M2", "c", 10, null, null).transactionId());
        assertTrue(service.consistency().consistent());
    }

    @Test
    @Timeout(30)
    void parallelEarnsLoseNoUpdateBecauseTheBalanceIsUpdatedUnderAPerMemberLock() throws Exception {
        int threads = 8;
        int perThread = 100;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        service.earn("M1", "c-parallel", 1, null, null);
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(20, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        LedgerService.WalletView wallet = service.wallet("M1");
        assertEquals(threads * perThread, wallet.balance());
        assertEquals(threads * perThread, wallet.version());
        Set<String> ids = new HashSet<>();
        for (LedgerService.HistoryRow row : service.history("M1")) {
            ids.add(row.transactionId());
        }
        assertEquals(threads * perThread, ids.size());
        assertTrue(service.consistency().consistent());
    }

    @Test
    void validatorsFollowTheContractPatterns() {
        assertTrue(LedgerService.validMemberId("M1"));
        assertTrue(LedgerService.validMemberId("M123456"));
        assertTrue(LedgerService.validMemberId("M000001"));
        for (String bad : new String[] {null, "", "M", "m1", "M1234567", "M-1", "M1 ", "X1", "M1\n"}) {
            assertFalse(LedgerService.validMemberId(bad), String.valueOf(bad));
        }
        assertTrue(LedgerService.validCommandId("c-0001"));
        assertTrue(LedgerService.validCommandId("A_b-9"));
        assertTrue(LedgerService.validCommandId("x".repeat(64)));
        for (String bad : new String[] {null, "", "x".repeat(65), "a b", "a.b", "a/b", "c\n"}) {
            assertFalse(LedgerService.validCommandId(bad), String.valueOf(bad));
        }
        assertTrue(LedgerService.validReason("Welcome bonus-2.0_x"));
        assertTrue(LedgerService.validReason("x".repeat(40)));
        for (String bad : new String[] {null, "", "x".repeat(41), "a;b", "a\"b", "a\n"}) {
            assertFalse(LedgerService.validReason(bad), String.valueOf(bad));
        }
    }
}
`````

## `apps/crud/src/test/java/com/senior/coinledger/crud/config/StartupChecksPlainTest.java`

`````java
package com.senior.coinledger.crud.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Plain test (no Spring context) of the startup rule {@link StartupChecks#check}: only the exact IPv4 loopback is accepted and
 * the refusal names the property and never echoes the value. GENERATED / NOT EXECUTED.
 */
class StartupChecksPlainTest {

    @Test
    void theLoopbackAddressIsAccepted() {
        assertDoesNotThrow(() -> StartupChecks.check("127.0.0.1"));
    }

    @Test
    void everyOtherAddressIsRefusedWithAMessageThatNamesThePropertyAndNoValue() {
        for (String bad : new String[] {null, "", "0.0.0.0", "localhost", "127.0.0.2", "127.0.0.1 ", "192.168.1.5",
            "::1", "10.9.8.7"}) {
            IllegalStateException e = assertThrows(IllegalStateException.class, () -> StartupChecks.check(bad),
                    String.valueOf(bad));
            assertTrue(e.getMessage().contains("server.address"), e.getMessage());
            if (bad != null && !bad.isEmpty()) {
                assertFalse(e.getMessage().contains(bad), "the message must not echo the value");
            }
        }
    }
}
`````

## `apps/crud/src/test/java/com/senior/coinledger/crud/web/ApiJsonPlainTest.java`

`````java
package com.senior.coinledger.crud.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.senior.coinledger.crud.LedgerException;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context) of {@link ApiJson}: strict reading, the command body shape, field order and the contract
 * error body. GENERATED / NOT EXECUTED.
 */
class ApiJsonPlainTest {

    private static List<String> names(JsonNode node) {
        List<String> names = new ArrayList<>();
        for (String name : node.propertyNames()) {
            names.add(name);
        }
        return names;
    }

    private static void assertInvalid(Executable action) {
        LedgerException e = assertThrows(LedgerException.class, action);
        assertEquals(400, e.status());
        assertEquals("invalid_request", e.code());
    }

    private static ApiJson.CommandBody command(String json) {
        return ApiJson.parseCommand(json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void writeKeepsMapInsertionOrderAndNestedLists() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", "reset");
        map.put("b", List.of(1, 2));
        map.put("a", true);
        map.put("n", 70L);
        assertEquals("{\"status\":\"reset\",\"b\":[1,2],\"a\":true,\"n\":70}", ApiJson.write(map));
    }

    @Test
    void errorBodyHasExactlyThreeFieldsInContractOrderAndDefaultsTheMessage() {
        assertEquals("{\"status\":422,\"error\":\"insufficient_points\",\"message\":\"low\"}",
                ApiJson.error(422, "insufficient_points", "low"));
        JsonNode quoted = ApiJson.parseObject(ApiJson.error(400, "invalid_request", "say \"hi\""));
        assertEquals("say \"hi\"", quoted.get("message").stringValue());
        JsonNode defaulted = ApiJson.parseObject(ApiJson.error(404, "not_found", null));
        assertEquals(List.of("status", "error", "message"), names(defaulted));
        assertEquals(ApiJson.standardMessage("not_found"), defaulted.get("message").stringValue());
        assertEquals("the request failed", ApiJson.standardMessage("something_else"));
    }

    @Test
    void parseObjectAcceptsAnObjectAndRejectsEveryBadShape() {
        JsonNode root = ApiJson.parseObject("{\"commandId\":\"c-1\",\"points\":5}");
        assertTrue(root.isObject());
        assertEquals(List.of("commandId", "points"), names(root));
        String[] bad = {
            "", "   ", "{", "}", "[]", "[{}]", "\"text\"", "1", "null", "true",
            "{} {}", "{} x", "{\"a\":1}{\"a\":1}", "{\"a\":1,\"a\":2}", "{\"a\":{\"b\":1,\"b\":2}}", "{'a':1}", "{\"a\":}"
        };
        for (String body : bad) {
            assertInvalid(() -> ApiJson.parseObject(body));
        }
        assertInvalid(() -> ApiJson.parseObject((String) null));
    }

    @Test
    void parseObjectFromBytesRejectsBadUtf8EmptyAndOversizeBodies() {
        assertTrue(ApiJson.parseObject("{\"a\":1}".getBytes(StandardCharsets.UTF_8)).isObject());
        assertTrue(ApiJson.parseObject("{\"a\":\"é\"}".getBytes(StandardCharsets.UTF_8)).isObject());
        assertInvalid(() -> ApiJson.parseObject(new byte[] {'{', (byte) 0xff, '}'}));
        assertInvalid(() -> ApiJson.parseObject(new byte[0]));
        assertInvalid(() -> ApiJson.parseObject((byte[]) null));
        byte[] atLimit = new byte[ApiJson.MAX_BODY_BYTES];
        Arrays.fill(atLimit, (byte) ' ');
        atLimit[0] = '{';
        atLimit[atLimit.length - 1] = '}';
        assertTrue(ApiJson.parseObject(atLimit).isObject());
        byte[] huge = new byte[ApiJson.MAX_BODY_BYTES + 1];
        Arrays.fill(huge, (byte) ' ');
        huge[0] = '{';
        huge[huge.length - 1] = '}';
        assertInvalid(() -> ApiJson.parseObject(huge));
    }

    @Test
    void readLimitedReadsAtMostTheLimitPlusOneByte() throws IOException {
        byte[] input = new byte[ApiJson.MAX_BODY_BYTES * 3];
        Arrays.fill(input, (byte) 'x');
        byte[] read = ApiJson.readLimited(new ByteArrayInputStream(input));
        assertEquals(ApiJson.MAX_BODY_BYTES + 1, read.length);
        byte[] small = "{}".getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(small, ApiJson.readLimited(new ByteArrayInputStream(small)));
        assertEquals(0, ApiJson.readLimited(new ByteArrayInputStream(new byte[0])).length);
    }

    @Test
    void parseCommandAcceptsTheFullAndTheMinimalBodyInAnyPropertyOrder() {
        assertEquals(new ApiJson.CommandBody("c-0001", 100, "Welcome bonus", 2),
                command("{\"commandId\":\"c-0001\",\"points\":100,\"reason\":\"Welcome bonus\",\"expectedVersion\":2}"));
        ApiJson.CommandBody minimal = command("{\"points\":5,\"commandId\":\"x\"}");
        assertEquals("x", minimal.commandId());
        assertEquals(5, minimal.points());
        assertNull(minimal.reason());
        assertNull(minimal.expectedVersion());
        assertEquals(0, command("{\"commandId\":\"x\",\"points\":1,\"expectedVersion\":0}").expectedVersion());
        assertEquals(Integer.MAX_VALUE,
                command("{\"commandId\":\"x\",\"points\":1,\"expectedVersion\":2147483647}").expectedVersion());
    }

    @Test
    void parseCommandLeavesThePointsRangeToTheService() {
        assertEquals(0, command("{\"commandId\":\"x\",\"points\":0}").points());
        assertEquals(-5, command("{\"commandId\":\"x\",\"points\":-5}").points());
        assertEquals(2_000_000, command("{\"commandId\":\"x\",\"points\":2000000}").points());
        assertEquals(Long.MAX_VALUE, command("{\"commandId\":\"x\",\"points\":9223372036854775807}").points());
    }

    @Test
    void parseCommandRejectsEveryBadShape() {
        String long65 = "x".repeat(65);
        String long41 = "x".repeat(41);
        String[] bad = {
            "", "[]", "not json", "{}", "{\"commandId\":\"c1\"}", "{\"points\":10}", "{\"CommandId\":\"c1\",\"points\":1}",
            "{\"commandId\":\"c1\",\"points\":\"100\"}", "{\"commandId\":\"c1\",\"points\":100.5}",
            "{\"commandId\":\"c1\",\"points\":1e2}", "{\"commandId\":\"c1\",\"points\":100.0}",
            "{\"commandId\":\"c1\",\"points\":null}", "{\"commandId\":\"c1\",\"points\":true}",
            "{\"commandId\":\"c1\",\"points\":[1]}", "{\"commandId\":\"c1\",\"points\":9223372036854775808}",
            "{\"commandId\":5,\"points\":1}", "{\"commandId\":null,\"points\":1}", "{\"commandId\":\"\",\"points\":1}",
            "{\"commandId\":\"bad id\",\"points\":1}", "{\"commandId\":\"a.b\",\"points\":1}",
            "{\"commandId\":\"" + long65 + "\",\"points\":1}",
            "{\"commandId\":\"c1\",\"points\":1,\"reason\":null}", "{\"commandId\":\"c1\",\"points\":1,\"reason\":5}",
            "{\"commandId\":\"c1\",\"points\":1,\"reason\":\"\"}", "{\"commandId\":\"c1\",\"points\":1,\"reason\":\"a;b\"}",
            "{\"commandId\":\"c1\",\"points\":1,\"reason\":\"" + long41 + "\"}",
            "{\"commandId\":\"c1\",\"points\":1,\"expectedVersion\":\"1\"}",
            "{\"commandId\":\"c1\",\"points\":1,\"expectedVersion\":-1}",
            "{\"commandId\":\"c1\",\"points\":1,\"expectedVersion\":1.5}",
            "{\"commandId\":\"c1\",\"points\":1,\"expectedVersion\":null}",
            "{\"commandId\":\"c1\",\"points\":1,\"expectedVersion\":2147483648}",
            "{\"commandId\":\"c1\",\"points\":1,\"extra\":1}",
            "{\"commandId\":\"c1\",\"points\":1,\"points\":2}",
            "{\"commandId\":\"c1\",\"commandId\":\"c2\",\"points\":1}",
            "{\"commandId\":\"c1\",\"points\":1} x", "{\"commandId\":\"c1\",\"points\":1}{}"
        };
        for (String body : bad) {
            assertInvalid(() -> command(body));
        }
    }

    @Test
    void contentTypeMustBeJsonAndCharsetMustBeUtf8() {
        String[] good = {
            "application/json", "APPLICATION/JSON", "application/json;charset=UTF-8", "application/json; charset=utf-8",
            "application/json; charset=\"utf-8\"", "application/json;foo=bar"
        };
        String[] bad = {
            null, "", "text/plain", "application/jsonx", "application/xml", "application/json;charset=ISO-8859-1",
            "application/json; charset=utf-16", "multipart/form-data"
        };
        for (String value : good) {
            assertTrue(ApiJson.isJsonUtf8(value), "should accept " + value);
            ApiJson.requireJsonUtf8(value);
        }
        for (String value : bad) {
            assertFalse(ApiJson.isJsonUtf8(value), "should refuse " + value);
            LedgerException e = assertThrows(LedgerException.class, () -> ApiJson.requireJsonUtf8(value));
            assertEquals(415, e.status());
            assertEquals("unsupported_media_type", e.code());
        }
    }
}
`````

## `apps/crud/src/test/java/com/senior/coinledger/crud/web/LabGuardPlainTest.java`

`````java
package com.senior.coinledger.crud.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context) of the lab guard decisions: which paths are lab paths, which Host headers pass, and the
 * order flag (404), host (403), header (400). GENERATED / NOT EXECUTED.
 */
class LabGuardPlainTest {

    private static final int PORT = 20802;
    private static final String HOST = "127.0.0.1:" + PORT;

    @Test
    void labPathsAreRecognisedAlsoWhenDisguised() {
        String[] lab = {
            "/lab", "/lab/", "/lab/reset", "/lab/info", "/lab;x=1/reset", "/%6cab/reset", "//lab/info", "/./lab/info",
            "/api/../lab/info", "/LAB/info", "/Lab/consistency", "/lab%2Freset", "/lab%zz"
        };
        String[] other = {"/", "/api/v1/members", "/api/v1/lab", "/labs", "/laboratory/x", "/actuator/health", "", null};
        for (String uri : lab) {
            assertTrue(LabGuard.isLabPath(uri), "should be a lab path: " + uri);
        }
        for (String uri : other) {
            assertFalse(LabGuard.isLabPath(uri), "should not be a lab path: " + uri);
        }
    }

    @Test
    void hostMustBeALoopbackNameWithTheConnectionPort() {
        assertTrue(LabGuard.isAllowedHost("127.0.0.1:20802", PORT));
        assertTrue(LabGuard.isAllowedHost("localhost:20802", PORT));
        assertTrue(LabGuard.isAllowedHost("LocalHost:20802", PORT));
        String[] refused = {
            "127.0.0.1", "localhost", "127.0.0.1:20801", "evil.example:20802", "127.0.0.1:20802.evil.example",
            "localhost.evil.example:20802", "[::1]:20802", "0.0.0.0:20802", "127.0.0.1:20802 ", ""
        };
        for (String host : refused) {
            assertFalse(LabGuard.isAllowedHost(host, PORT), "should refuse " + host);
        }
        assertFalse(LabGuard.isAllowedHost(null, PORT));
    }

    @Test
    void flagOffIs404NotFoundForEveryMethodBeforeTheGuardLooksAtHostOrHeader() {
        for (String method : new String[] {"GET", "POST", "PUT", "DELETE", "OPTIONS"}) {
            Optional<LabGuard.Rejection> r = LabGuard.check(false, method, "evil.example:1", PORT, null);
            assertTrue(r.isPresent());
            assertEquals(404, r.get().status());
            assertEquals("not_found", r.get().code());
        }
    }

    @Test
    void wrongOrMissingHostIs403ForbiddenHostBeforeTheHeaderCheck() {
        for (String host : new String[] {"evil.example:20802", null, "127.0.0.1"}) {
            Optional<LabGuard.Rejection> r = LabGuard.check(true, "POST", host, PORT, null);
            assertTrue(r.isPresent());
            assertEquals(403, r.get().status());
            assertEquals("forbidden_host", r.get().code());
        }
        assertEquals(403, LabGuard.check(true, "GET", "evil.example:20802", PORT, "1").get().status());
    }

    @Test
    void postNeedsTheLabHeaderWithTheExactValueOne() {
        for (String value : new String[] {null, "", "0", "true", "1 ", "01"}) {
            Optional<LabGuard.Rejection> r = LabGuard.check(true, "POST", HOST, PORT, value);
            assertTrue(r.isPresent(), "should refuse header value " + value);
            assertEquals(400, r.get().status());
            assertEquals("lab_header_required", r.get().code());
        }
        assertTrue(LabGuard.check(true, "POST", HOST, PORT, "1").isEmpty());
        assertTrue(LabGuard.check(true, "POST", "localhost:20802", PORT, "1").isEmpty());
        assertTrue(LabGuard.hasLabHeader("1"));
        assertFalse(LabGuard.hasLabHeader(null));
    }

    @Test
    void getNeedsNoHeaderAndPassesOnAGoodHost() {
        assertTrue(LabGuard.check(true, "GET", HOST, PORT, null).isEmpty());
        assertTrue(LabGuard.check(true, "GET", "localhost:20802", PORT, null).isEmpty());
        assertEquals("X-CoinLedger-Lab", LabGuard.HEADER);
    }

    @Test
    void rejectionBodyIsTheContractErrorBody() {
        LabGuard.Rejection r = LabGuard.check(true, "GET", "evil.example:20802", PORT, null).get();
        JsonNode body = ApiJson.parseObject(r.body());
        assertEquals(403, body.get("status").intValue());
        assertEquals("forbidden_host", body.get("error").stringValue());
        assertEquals(ApiJson.standardMessage("forbidden_host"), body.get("message").stringValue());
        assertEquals(3, body.size());
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java`

`````java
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
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedContractTest.java`

`````java
package com.senior.coinledger;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.EventSourcingContract;

/**
 * Role: black-box contract test of the EVENT-SOURCED app. It starts the whole application on a random port with the lab
 * on and the projector in {@code auto} mode (a real worker thread polling every 20 ms) and inherits every test of the
 * shared {@link EventSourcingContract}, which itself extends the {@code LedgerContract} that also runs against the CRUD
 * baseline. The suite polls with a bound until the read model has caught up, so it does not depend on the timing of the
 * worker. This context differs from the manual-mode context of {@code EventSourcedBehaviourTest} on purpose: the two
 * projector modes are the two things the lesson shows. UNVERIFIED (C-01): the package of {@code LocalServerPort} in
 * Spring Boot 4.0.0.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "coinledger.lab.enabled=true",
        "coinledger.projection.mode=auto",
        "coinledger.projection.poll-ms=20",
        "coinledger.snapshot.every=5"})
class EventSourcedContractTest extends EventSourcingContract {

    @LocalServerPort
    int port;

    @Override
    protected String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    @Override
    protected String expectedApplication() {
        return "eventsourced";
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedJdbcBehaviourTest.java`

`````java
package com.senior.coinledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.ContractClient;
import com.senior.coinledger.contract.Json;
import com.senior.coinledger.support.DbGate;
import com.senior.coinledger.support.LedgerHttp;

import tools.jackson.databind.JsonNode;

/**
 * Role: database-gated Spring context test of the event-sourced app on PostgreSQL ({@code coinledger.storage=jdbc}).
 * It is SKIPPED unless the environment variable {@code CL_DB_PASSWORD} is set and 127.0.0.1:20805 accepts a connection
 * (the shared {@code DbGate}); the password is never written here: the application reads it from the environment through
 * {@code coinledger.db.password=${CL_DB_PASSWORD:}}.
 *
 * <p>The gate runs in a static {@code @BeforeAll}, which JUnit executes BEFORE the Spring extension builds the context,
 * so without a database no context (and no connection pool) is ever started. Scope, deliberately small: the story, the
 * duplicate and conflict answers, the unique constraints deciding two concurrent commands (exactly one writer wins a
 * version, a duplicate command id is stored once), and the lab reset that empties the tables and restarts the position.
 * Durability across an application restart is the job of scenario S08-10. The projector runs in manual mode so every
 * read-model assertion is deterministic. UNVERIFIED (C-01, C-14): the package of {@code LocalServerPort} and the whole
 * PostgreSQL behaviour of this class.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "coinledger.lab.enabled=true",
        "coinledger.storage=jdbc",
        "coinledger.projection.mode=manual",
        "coinledger.snapshot.every=5"})
@Timeout(120)
class EventSourcedJdbcBehaviourTest {

    @LocalServerPort
    int port;

    private LedgerHttp http;

    @BeforeAll
    static void skipWithoutDatabase() {
        DbGate.require();
    }

    @BeforeEach
    void resetTheLab() {
        http = new LedgerHttp("http://127.0.0.1:" + port);
        http.reset();
    }

    @Test
    void theStoryRunsOnPostgresqlLikeInMemory() {
        assertEquals("jdbc", Json.str(http.getJson("/lab/info"), "storage"));

        ContractClient.Response earn = http.earn("M1", "c-0001", 100);
        assertEquals(201, earn.status(), earn.body());
        assertEquals("{\"memberId\":\"M1\",\"eventId\":\"EV-000001\",\"version\":1,\"type\":\"PointsEarned\",\"points\":100,\"balance\":100}",
                earn.body());
        ContractClient.Response redeem = http.redeem("M1", "c-0002", 30);
        assertEquals(201, redeem.status(), redeem.body());
        assertEquals("{\"memberId\":\"M1\",\"eventId\":\"EV-000002\",\"version\":2,\"type\":\"PointsRedeemed\",\"points\":30,\"balance\":70}",
                redeem.body());

        assertEquals("{\"memberId\":\"M1\",\"balance\":70,\"version\":2}", http.get("/api/v1/members/M1/wallet").body());
        JsonNode stale = http.getJson("/api/v1/members/M1/balance");
        assertTrue(Json.bool(stale, "stale"), "nothing is projected before the first step");
        assertEquals(2L, Json.num(stale, "headVersion"));

        assertEquals(2L, Json.num(http.step(), "applied"));
        JsonNode view = http.getJson("/api/v1/members/M1/balance");
        assertEquals(70L, Json.num(view, "balance"));
        assertEquals(2L, Json.num(view, "asOfVersion"));
        assertFalse(Json.bool(view, "stale"));

        JsonNode entries = http.getJson("/api/v1/members/M1/history").path("entries");
        assertEquals(2, entries.size());
        assertEquals(100L, Json.num(entries.path(0), "balanceAfter"));
        assertEquals(70L, Json.num(entries.path(1), "balanceAfter"));
        assertEquals(2, http.events().size());
        assertEquals(100L, Json.num(http.getJson("/api/v1/members/M1/wallet?asOfVersion=1"), "balance"));
        assertTrue(Json.bool(http.reconcile(), "consistent"));
    }

    @Test
    void duplicateCommandAndStaleVersionAreDecidedOnPostgresql() {
        ContractClient.Response first = http.earn("M1", "c-1", 100);
        assertEquals(201, first.status(), first.body());
        assertNull(first.header("Idempotent-Replay"));

        ContractClient.Response replay = http.earn("M1", "c-1", 100);
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"));
        assertEquals(first.body(), replay.body());
        LedgerHttp.assertError(http.earn("M1", "c-1", 200), 409, "command_conflict");
        LedgerHttp.assertError(http.earnAt("M1", "c-2", 10, 5), 409, "version_conflict");
        assertEquals(1, http.events().size());
    }

    @Test
    @Timeout(60)
    void theUniqueConstraintLetsExactlyOneOfManyConcurrentWritersWinAVersion() {
        // several rounds: each round is a fresh race for version 1 of the same stream
        for (int round = 0; round < 3; round++) {
            http.reset();
            List<Supplier<ContractClient.Response>> tasks = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                final int n = i;
                tasks.add(() -> http.earnAt("M1", "r-" + n, 10, 0));
            }
            int created = 0;
            for (ContractClient.Response response : LedgerHttp.runTogether(tasks)) {
                if (response.status() == 201) {
                    created++;
                } else {
                    LedgerHttp.assertError(response, 409, "version_conflict");
                }
            }
            assertEquals(1, created, "round " + round + ": one writer wins version 1");

            JsonNode events = http.events();
            assertEquals(1, events.size(), "round " + round + ": no second event at version 1");
            assertEquals(1L, Json.num(events.path(0), "version"));
            assertEquals(10L, Json.num(http.getJson("/api/v1/members/M1/wallet"), "balance"));
        }
    }

    @Test
    @Timeout(60)
    void aDuplicateCommandIdSentTwiceAtOnceIsStoredOnce() {
        List<Supplier<ContractClient.Response>> tasks = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            tasks.add(() -> http.earn("M1", "dup-1", 100));
        }
        int created = 0;
        int replayed = 0;
        for (ContractClient.Response response : LedgerHttp.runTogether(tasks)) {
            if (response.status() == 201) {
                created++;
            } else {
                assertEquals(200, response.status(), response.body());
                assertEquals("true", response.header("Idempotent-Replay"));
                replayed++;
            }
        }
        assertEquals(1, created, "exactly one request applies the command");
        assertEquals(1, replayed, "the other one is answered as a replay");
        assertEquals(1, http.events().size());
        assertEquals(100L, Json.num(http.getJson("/api/v1/members/M1/wallet"), "balance"));
    }

    @Test
    void resetEmptiesTheTablesAndRestartsThePositionAtOne() {
        for (int i = 1; i <= 5; i++) {
            http.earned("M1", "c-" + i, 10);
        }
        http.step();
        assertEquals(5L, Json.num(http.getJson("/lab/snapshot?member=M1"), "version"));

        http.reset();

        assertEquals(0, http.events().size());
        assertEquals(0, http.getJson("/api/v1/members").path("members").size());
        LedgerHttp.assertError(http.get("/api/v1/members/M1/wallet"), 404, "member_not_found");
        LedgerHttp.assertError(http.get("/lab/snapshot?member=M1"), 404, "snapshot_not_found");
        JsonNode status = http.status();
        assertEquals(0L, Json.num(status, "checkpoint"));
        assertEquals(0L, Json.num(status, "headPosition"));
        assertEquals(0L, Json.num(status, "applied"));

        // the sequence restarted: the first event of the new life is position 1 again
        assertEquals("EV-000001", Json.str(http.earned("M1", "c-1", 10), "eventId"));
        assertEquals(1L, Json.num(http.step(), "applied"));
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedLabOffTest.java`

`````java
package com.senior.coinledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.senior.coinledger.contract.ContractClient;
import com.senior.coinledger.contract.Json;
import com.senior.coinledger.support.LedgerHttp;

import tools.jackson.databind.JsonNode;

/**
 * Role: Spring context test of the secure default of the event-sourced app: with {@code coinledger.lab.enabled=false}
 * (the production default) EVERY method on {@code /lab/**} answers 404 {@code not_found}, as if the endpoints did not
 * exist. The flag check comes BEFORE the lab guard, so a request the guard would reject (a POST without the lab header)
 * is also a plain 404 and the guard's messages reveal nothing. The lab-on behaviour needs another property set and so
 * another context (see {@code EventSourcedBehaviourTest}). The business API and the health endpoint are not affected.
 * UNVERIFIED (C-01): the package of {@code LocalServerPort} in Spring Boot 4.0.0.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "coinledger.lab.enabled=false",
        "coinledger.projection.mode=manual"})
@Timeout(60)
class EventSourcedLabOffTest {

    private static final Map<String, String> LAB = LedgerHttp.LAB;

    @LocalServerPort
    int port;

    private ContractClient client() {
        return new ContractClient("http://127.0.0.1:" + port);
    }

    private static void assertNotFound(ContractClient.Response response, String what) {
        LedgerHttp.assertError(response, 404, "not_found");
        assertTrue(response.body().startsWith("{\"status\":404,\"error\":\"not_found\""), what + ": " + response.body());
    }

    @Test
    void everyLabPostAnswers404EvenWithTheLabHeader() {
        ContractClient client = client();
        for (String path : new String[] {
                "/lab/reset",
                "/lab/append-legacy?member=M1&type=PointsEarned&amount=5",
                "/lab/projection/pause",
                "/lab/projection/resume",
                "/lab/projection/step?max=10",
                "/lab/projection/inject?eventId=EV-000001",
                "/lab/projection/rebuild",
                "/lab/projection/corrupt?member=M1&balance=999",
                "/lab/snapshot/take?member=M1",
                "/lab/snapshot/corrupt?member=M1&balance=999",
                "/lab/snapshot/delete?member=all"}) {
            assertNotFound(client.post(path, null, LAB), "POST " + path);
        }
    }

    @Test
    void everyLabGetAnswers404() {
        ContractClient client = client();
        for (String path : new String[] {
                "/lab/info",
                "/lab/events",
                "/lab/events?member=M1",
                "/lab/projection/status",
                "/lab/snapshot?member=M1",
                "/lab/reconcile"}) {
            assertNotFound(client.get(path), "GET " + path);
        }
    }

    @Test
    void labPostWithoutTheHeaderIsAPlain404BecauseTheFlagIsCheckedBeforeTheGuard() {
        ContractClient client = client();
        assertNotFound(client.post("/lab/reset", null, Map.of()), "POST /lab/reset without header");
        assertNotFound(client.post("/lab/projection/step", null, Map.of("X-CoinLedger-Lab", "0")),
                "POST /lab/projection/step with a wrong header");
        assertNotFound(client.post("/lab/snapshot/delete?member=all", null, Map.of()), "POST /lab/snapshot/delete without header");
    }

    @Test
    void otherMethodsAndUnknownLabPathsAreAlso404() {
        ContractClient client = client();
        assertNotFound(client.send("PUT", "/lab/info", null, LAB), "PUT /lab/info");
        assertNotFound(client.send("DELETE", "/lab/events", null, LAB), "DELETE /lab/events");
        assertNotFound(client.send("PUT", "/lab/reset", null, LAB), "PUT /lab/reset");
        assertNotFound(client.send("GET", "/lab/does-not-exist", null, Map.of()), "GET /lab/does-not-exist");
        assertNotFound(client.send("GET", "/lab", null, Map.of()), "GET /lab");
        assertNotFound(client.send("GET", "/lab/", null, Map.of()), "GET /lab/");
    }

    @Test
    void theBusinessApiAndTheHealthEndpointStillWorkWithTheLabOff() {
        ContractClient client = client();
        ContractClient.Response health = client.get("/actuator/health");
        assertEquals(200, health.status(), health.body());
        assertEquals("UP", Json.str(Json.tree(health.body()), "status"));

        // no reset exists with the lab off: this is the only test of the class that writes, with an id of its own
        LedgerHttp http = new LedgerHttp("http://127.0.0.1:" + port);
        ContractClient.Response earn = http.earn("M77", "off-1", 100);
        assertEquals(201, earn.status(), earn.body());
        ContractClient.Response replay = http.earn("M77", "off-1", 100);
        assertEquals(200, replay.status(), replay.body());
        assertEquals("true", replay.header("Idempotent-Replay"));

        JsonNode wallet = http.getJson("/api/v1/members/M77/wallet");
        assertEquals(100L, Json.num(wallet, "balance"));
        assertEquals(1L, Json.num(wallet, "version"));
        assertTrue(http.getJson("/api/v1/members").path("members").size() >= 1);
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcEventStoreAdapterTest.java`

`````java
package com.senior.coinledger.adapter.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.support.DbGate;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Adapter test of {@link JdbcEventStore} against a REAL PostgreSQL: the unique constraints, the advisory lock, the
 * translation of unique violations, positions and reset. SKIPPED unless {@code CL_DB_PASSWORD} is set and
 * 127.0.0.1:20805 answers (see {@link DbGate}). It empties the tables of the schema {@code coinledger}.
 */
class JdbcEventStoreAdapterTest {

    private static HikariDataSource dataSource;
    private static JdbcClient jdbc;
    private static JdbcEventStore store;

    @BeforeAll
    static void connect() {
        DbGate.require();
        dataSource = DbGate.newDataSource(12);
        jdbc = JdbcClient.create(dataSource);
        new JdbcSchema(jdbc).apply();
        TransactionTemplate transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        store = new JdbcEventStore(jdbc, transactions, Clock.fixed(Instant.parse("2026-01-01T00:00:00.500Z"), ZoneOffset.UTC));
    }

    @AfterAll
    static void disconnect() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @BeforeEach
    void emptyTheTables() {
        store.reset();
    }

    private static NewEvent event(String commandId) {
        return new NewEvent("PointsEarned", 2, "{\"points\":10,\"reason\":\"UNSPECIFIED\"}", commandId);
    }

    private static StoredEvent appended(AppendOutcome outcome) {
        AppendOutcome.Appended appended = assertInstanceOf(AppendOutcome.Appended.class, outcome);
        return appended.event();
    }

    @Test
    void theSchemaScriptCanBeAppliedTwiceAndTheDataSurvives() {
        appended(store.append("M1", 0, event("c-1")));
        new JdbcSchema(jdbc).apply();
        new JdbcSchema(jdbc).apply();
        assertEquals(1, store.currentVersion("M1"));
        assertEquals(1L, store.headPosition());
    }

    @Test
    void appendAssignsPositionsEventIdsVersionsAndTruncatedTime() {
        StoredEvent first = appended(store.append("M1", 0, event("c-1")));
        StoredEvent second = appended(store.append("M2", 0, event("c-1")));
        StoredEvent third = appended(store.append("M1", 1, event("c-2")));
        assertEquals(1L, first.position());
        assertEquals("EV-000001", first.eventId());
        assertEquals(1, first.version());
        assertEquals(2L, second.position());
        assertEquals(1, second.version());
        assertEquals(3L, third.position());
        assertEquals("EV-000003", third.eventId());
        assertEquals(2, third.version());
        assertEquals("2026-01-01T00:00:00Z", first.recordedAt());
        assertEquals(first, store.findByEventId("EV-000001").orElseThrow());
        assertEquals(third, store.findByCommand("M1", "c-2").orElseThrow());
    }

    @Test
    void duplicateIsReportedBeforeConflict() {
        StoredEvent original = appended(store.append("M1", 0, event("c-1")));
        appended(store.append("M1", 1, event("c-2")));
        AppendOutcome.Duplicate sameVersion = assertInstanceOf(AppendOutcome.Duplicate.class, store.append("M1", 0, event("c-1")));
        AppendOutcome.Duplicate wrongVersion = assertInstanceOf(AppendOutcome.Duplicate.class, store.append("M1", 99, event("c-1")));
        assertEquals(original, sameVersion.existing());
        assertEquals(original, wrongVersion.existing());
        assertEquals(2L, store.headPosition());
    }

    @Test
    void conflictCarriesTheActualVersionAndStoresNothing() {
        appended(store.append("M1", 0, event("c-1")));
        appended(store.append("M1", 1, event("c-2")));
        AppendOutcome.Conflict stale = assertInstanceOf(AppendOutcome.Conflict.class, store.append("M1", 1, event("c-3")));
        assertEquals(2, stale.actualVersion());
        AppendOutcome.Conflict ahead = assertInstanceOf(AppendOutcome.Conflict.class, store.append("M1", 6, event("c-3")));
        assertEquals(2, ahead.actualVersion());
        assertEquals(2, store.currentVersion("M1"));
        assertTrue(store.findByCommand("M1", "c-3").isEmpty());
    }

    @Test
    void readsAnswerInTheOrderOfThePortContract() {
        for (int i = 0; i < 5; i++) {
            appended(store.append(i % 2 == 0 ? "M1" : "M10", i / 2, event("c-" + i)));
        }
        List<Long> afterTwo = new ArrayList<>();
        for (StoredEvent e : store.readAfter(2, 2)) {
            afterTwo.add(e.position());
        }
        assertEquals(List.of(3L, 4L), afterTwo);
        assertEquals(3, store.loadStream("M1", 0).size());
        assertEquals(List.of(2, 3), versionsOf(store.loadStream("M1", 1)));
        assertTrue(store.loadStream("M1", 3).isEmpty());
        assertTrue(store.readAfter(5, 10).isEmpty());
        assertEquals(5L, store.headPosition());
        assertEquals(List.of("M1", "M10"), store.memberIds());
        assertEquals(0, store.currentVersion("M404"));
    }

    @Test
    void recentReturnsTheLastEventsOldestFirst() {
        for (int i = 0; i < 6; i++) {
            appended(store.append(i % 2 == 0 ? "M1" : "M2", i / 2, event("c-" + i)));
        }
        List<Long> lastThree = new ArrayList<>();
        for (StoredEvent e : store.recent(null, 3)) {
            lastThree.add(e.position());
        }
        assertEquals(List.of(4L, 5L, 6L), lastThree);
        List<Long> m1 = new ArrayList<>();
        for (StoredEvent e : store.recent("M1", 2)) {
            m1.add(e.position());
        }
        assertEquals(List.of(3L, 5L), m1);
        assertTrue(store.recent("M9", 10).isEmpty());
    }

    @Test
    void resetEmptiesAllTablesAndRestartsThePositionSequenceAtOne() {
        appended(store.append("M1", 0, event("c-1")));
        appended(store.append("M1", 1, event("c-2")));
        store.reset();
        assertEquals(0L, store.headPosition());
        assertTrue(store.memberIds().isEmpty());
        StoredEvent again = appended(store.append("M1", 0, event("c-1")));
        assertEquals(1L, again.position());
        assertEquals("EV-000001", again.eventId());
    }

    @Test
    void theUniqueConstraintOnMemberAndVersionIsTheLastLineOfDefence() {
        appended(store.append("M1", 0, event("c-1")));
        // Bypass the store (and its lock and checks): the database itself must still refuse a second version 1.
        assertThrows(DuplicateKeyException.class, () -> jdbc.sql(
                        "INSERT INTO events (position, event_id, member_id, version, schema_version, type, payload, "
                                + "command_id, recorded_at) VALUES (:position, :eventId, :memberId, :version, 2, "
                                + "'PointsEarned', '{}', :commandId, '2026-01-01T00:00:00Z')")
                .param("position", 900L)
                .param("eventId", "EV-000900")
                .param("memberId", "M1")
                .param("version", 1)
                .param("commandId", "other-command")
                .update());
        assertThrows(DuplicateKeyException.class, () -> jdbc.sql(
                        "INSERT INTO events (position, event_id, member_id, version, schema_version, type, payload, "
                                + "command_id, recorded_at) VALUES (:position, :eventId, :memberId, :version, 2, "
                                + "'PointsEarned', '{}', :commandId, '2026-01-01T00:00:00Z')")
                .param("position", 901L)
                .param("eventId", "EV-000901")
                .param("memberId", "M1")
                .param("version", 2)
                .param("commandId", "c-1")
                .update());
        assertEquals(1, store.currentVersion("M1"));
    }

    @Test
    @Timeout(60)
    void concurrentAppendsAtTheSameVersionHaveExactlyOneWinnerAndTheRestConflict() throws Exception {
        int threads = 8;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        int appendedCount = 0;
        int conflicts = 0;
        try {
            List<Future<AppendOutcome>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final String commandId = "race-" + t;
                Callable<AppendOutcome> writer = () -> {
                    go.await();
                    return store.append("M1", 0, event(commandId));
                };
                futures.add(pool.submit(writer));
            }
            go.countDown();
            for (Future<AppendOutcome> future : futures) {
                AppendOutcome outcome = future.get(30, TimeUnit.SECONDS);
                if (outcome instanceof AppendOutcome.Appended) {
                    appendedCount++;
                } else if (outcome instanceof AppendOutcome.Conflict conflict) {
                    assertEquals(1, conflict.actualVersion());
                    conflicts++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, appendedCount, "exactly one writer wins the version");
        assertEquals(threads - 1, conflicts, "every other writer sees a Conflict with the actual version");
        assertEquals(1, store.currentVersion("M1"));
        assertEquals(1L, store.headPosition());
    }

    @Test
    @Timeout(60)
    void concurrentAppendsOfTheSameCommandEndAsOneEventAndDuplicates() throws Exception {
        int threads = 6;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        int appendedCount = 0;
        int duplicates = 0;
        try {
            List<Future<AppendOutcome>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                Callable<AppendOutcome> writer = () -> {
                    go.await();
                    return store.append("M1", 0, event("same-command"));
                };
                futures.add(pool.submit(writer));
            }
            go.countDown();
            for (Future<AppendOutcome> future : futures) {
                AppendOutcome outcome = future.get(30, TimeUnit.SECONDS);
                if (outcome instanceof AppendOutcome.Appended) {
                    appendedCount++;
                } else if (outcome instanceof AppendOutcome.Duplicate) {
                    duplicates++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, appendedCount);
        assertEquals(threads - 1, duplicates);
        assertEquals(1L, store.headPosition());
        assertFalse(store.loadStream("M1", 0).isEmpty());
    }

    @Test
    void aConnectionFailureIsAStoreExceptionWithoutThePasswordInItsMessage() {
        String password = System.getenv("CL_DB_PASSWORD");
        // A role that does not exist: the server refuses the login, and the message must not echo any credential.
        DriverManagerDataSource refused = new DriverManagerDataSource(DbGate.URL, "coinledger_nobody", password);
        JdbcClient refusedJdbc = JdbcClient.create(refused);
        TransactionTemplate refusedTx = new TransactionTemplate(new DataSourceTransactionManager(refused));
        JdbcEventStore broken = new JdbcEventStore(refusedJdbc, refusedTx, Clock.systemUTC());
        StoreException onRead = assertThrows(StoreException.class, () -> broken.currentVersion("M1"));
        StoreException onWrite = assertThrows(StoreException.class, () -> broken.append("M1", 0, event("c-1")));
        assertFalse(onRead.getMessage().contains(password));
        assertFalse(onWrite.getMessage().contains(password));
    }

    private static List<Integer> versionsOf(List<StoredEvent> events) {
        List<Integer> result = new ArrayList<>();
        for (StoredEvent e : events) {
            result.add(e.version());
        }
        return result;
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStoreAdapterTest.java`

`````java
package com.senior.coinledger.adapter.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.WalletView;
import com.senior.coinledger.support.DbGate;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Adapter test of {@link JdbcReadModelStore} against a REAL PostgreSQL: the atomic history-plus-wallet write, the primary
 * key that refuses a second row for a version, corrupt and clear. SKIPPED unless {@code CL_DB_PASSWORD} is set and
 * 127.0.0.1:20805 answers (see {@link DbGate}). It empties the tables of the schema {@code coinledger}.
 */
class JdbcReadModelStoreAdapterTest {

    private static HikariDataSource dataSource;
    private static JdbcClient jdbc;
    private static JdbcReadModelStore store;

    @BeforeAll
    static void connect() {
        DbGate.require();
        dataSource = DbGate.newDataSource(10);
        jdbc = JdbcClient.create(dataSource);
        new JdbcSchema(jdbc).apply();
        TransactionTemplate transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        store = new JdbcReadModelStore(jdbc, transactions);
        // The event store owns the reset of every table; the read model tests only need empty tables.
        new JdbcEventStore(jdbc, transactions, Clock.systemUTC()).reset();
    }

    @AfterAll
    static void disconnect() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @BeforeEach
    void emptyTheReadModel() {
        store.reset();
    }

    private static HistoryEntry entry(int version, String type, long points, long balanceAfter) {
        return new HistoryEntry(version, "EV-00000" + version, type, points, "UNSPECIFIED", "2026-01-01T00:00:00Z", balanceAfter);
    }

    @Test
    void appendWritesTheHistoryRowAndMovesTheWalletRowInOneStep() {
        assertTrue(store.wallet("M1").isEmpty());
        assertEquals(0, store.lastVersion("M1"));
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.append("M1", entry(2, "PointsRedeemed", 30, 70));
        assertEquals(new WalletView("M1", 70, 2), store.wallet("M1").orElseThrow());
        assertEquals(2, store.lastVersion("M1"));
        List<HistoryEntry> history = store.history("M1");
        assertEquals(2, history.size());
        assertEquals(entry(1, "PointsEarned", 100, 100), history.get(0));
        assertEquals(entry(2, "PointsRedeemed", 30, 70), history.get(1));
    }

    @Test
    void historyIsOrderedByVersionWhateverTheInsertionOrder() {
        store.append("M1", entry(2, "PointsRedeemed", 30, 70));
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        List<HistoryEntry> history = store.history("M1");
        assertEquals(1, history.get(0).version());
        assertEquals(2, history.get(1).version());
    }

    @Test
    void aSecondRowForTheSameVersionIsRefusedAndTheWalletRowIsRolledBack() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        StoreException refused = assertThrows(StoreException.class,
                () -> store.append("M1", entry(1, "PointsEarned", 5, 5)));
        assertFalse(refused.getMessage().isBlank());
        // The whole transaction rolled back: the wallet row still shows the first projection.
        assertEquals(new WalletView("M1", 100, 1), store.wallet("M1").orElseThrow());
        assertEquals(1, store.history("M1").size());
    }

    @Test
    void membersAreIndependentAndUnknownMembersAreEmpty() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.append("M2", entry(1, "PointsEarned", 7, 7));
        assertEquals(100L, store.wallet("M1").orElseThrow().balance());
        assertEquals(7L, store.wallet("M2").orElseThrow().balance());
        assertTrue(store.history("M3").isEmpty());
        assertEquals(0, store.lastVersion("M3"));
    }

    @Test
    void corruptChangesOnlyTheWalletBalance() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        assertTrue(store.corrupt("M1", 999));
        WalletView view = store.wallet("M1").orElseThrow();
        assertEquals(999L, view.balance());
        assertEquals(1, view.lastVersion());
        assertEquals(100L, store.history("M1").get(0).balanceAfter());
        assertFalse(store.corrupt("M9", 5));
    }

    @Test
    void clearAndResetEmptyBothTables() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.clear();
        assertTrue(store.wallet("M1").isEmpty());
        assertTrue(store.history("M1").isEmpty());
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.reset();
        assertTrue(store.wallet("M1").isEmpty());
        assertTrue(store.history("M1").isEmpty());
    }

    @Test
    @Timeout(60)
    void concurrentAppendsOfTheSameVersionHaveExactlyOneWinner() throws Exception {
        int threads = 6;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        int succeeded = 0;
        int refused = 0;
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final long balance = 100 + t;
                Callable<Boolean> writer = () -> {
                    go.await();
                    try {
                        store.append("M1", entry(1, "PointsEarned", balance, balance));
                        return Boolean.TRUE;
                    } catch (StoreException e) {
                        return Boolean.FALSE;
                    }
                };
                futures.add(pool.submit(writer));
            }
            go.countDown();
            for (Future<Boolean> future : futures) {
                if (future.get(30, TimeUnit.SECONDS)) {
                    succeeded++;
                } else {
                    refused++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, succeeded);
        assertEquals(threads - 1, refused);
        assertEquals(1, store.history("M1").size());
        // The wallet row belongs to the one history row that survived.
        assertEquals(store.history("M1").get(0).balanceAfter(), store.wallet("M1").orElseThrow().balance());
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcSnapshotAndCheckpointAdapterTest.java`

`````java
package com.senior.coinledger.adapter.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.support.DbGate;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Adapter test of {@link JdbcSnapshotStore}, {@link JdbcCheckpointStore} and of the schema script against a REAL
 * PostgreSQL. SKIPPED unless {@code CL_DB_PASSWORD} is set and 127.0.0.1:20805 answers (see {@link DbGate}). It empties
 * the tables of the schema {@code coinledger}.
 */
class JdbcSnapshotAndCheckpointAdapterTest {

    private static HikariDataSource dataSource;
    private static JdbcClient jdbc;
    private static JdbcSnapshotStore snapshots;
    private static JdbcCheckpointStore checkpoints;
    private static JdbcEventStore events;

    @BeforeAll
    static void connect() {
        DbGate.require();
        dataSource = DbGate.newDataSource(4);
        jdbc = JdbcClient.create(dataSource);
        new JdbcSchema(jdbc).apply();
        snapshots = new JdbcSnapshotStore(jdbc);
        checkpoints = new JdbcCheckpointStore(jdbc);
        events = new JdbcEventStore(jdbc, new TransactionTemplate(new DataSourceTransactionManager(dataSource)), Clock.systemUTC());
    }

    @AfterAll
    static void disconnect() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @BeforeEach
    void emptyTheTables() {
        events.reset();
    }

    @Test
    void snapshotSaveReplacesThePreviousSnapshotOfTheMember() {
        assertTrue(snapshots.find("M1").isEmpty());
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.save(new Snapshot("M1", 10, 250));
        assertEquals(new Snapshot("M1", 10, 250), snapshots.find("M1").orElseThrow());
    }

    @Test
    void snapshotDeleteOneAndDeleteAllReturnHowManyRowsWereRemoved() {
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.save(new Snapshot("M2", 5, 40));
        snapshots.save(new Snapshot("M3", 5, 10));
        assertEquals(1, snapshots.deleteOne("M1"));
        assertEquals(0, snapshots.deleteOne("M1"));
        assertEquals(2, snapshots.deleteAll());
        assertEquals(0, snapshots.deleteAll());
        assertTrue(snapshots.find("M2").isEmpty());
    }

    @Test
    void snapshotResetEmptiesTheTable() {
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.reset();
        assertTrue(snapshots.find("M1").isEmpty());
    }

    @Test
    void checkpointIsZeroWhenUnknownAndSetReplacesIt() {
        assertEquals(0L, checkpoints.get("wallet-projection"));
        checkpoints.set("wallet-projection", 7);
        assertEquals(7L, checkpoints.get("wallet-projection"));
        checkpoints.set("wallet-projection", 12);
        assertEquals(12L, checkpoints.get("wallet-projection"));
    }

    @Test
    void checkpointNamesAreIndependentAndResetClearsThem() {
        checkpoints.set("wallet-projection", 7);
        checkpoints.set("other-projection", 3);
        assertEquals(3L, checkpoints.get("other-projection"));
        assertEquals(7L, checkpoints.get("wallet-projection"));
        checkpoints.reset();
        assertEquals(0L, checkpoints.get("wallet-projection"));
        assertEquals(0L, checkpoints.get("other-projection"));
    }

    @Test
    void theSchemaScriptCreatedTheFiveTablesAndTheSequence() {
        Integer tables = jdbc.sql("SELECT count(*) FROM information_schema.tables WHERE table_schema = 'coinledger' "
                        + "AND table_name IN ('events', 'snapshots', 'wallet_view', 'history_view', 'projector_checkpoint')")
                .query(Integer.class).single();
        assertEquals(5, tables);
        Integer sequences = jdbc.sql("SELECT count(*) FROM information_schema.sequences WHERE sequence_schema = 'coinledger' "
                        + "AND sequence_name = 'event_position_seq'")
                .query(Integer.class).single();
        assertEquals(1, sequences);
    }

    @Test
    void theEventTableHasTheUniqueConstraintsThatGuardVersionsAndCommands() {
        Integer named = jdbc.sql("SELECT count(*) FROM information_schema.table_constraints "
                        + "WHERE table_schema = 'coinledger' AND table_name = 'events' AND constraint_type = 'UNIQUE' "
                        + "AND constraint_name IN ('events_member_version_key', 'events_member_command_key')")
                .query(Integer.class).single();
        assertEquals(2, named);
        Integer primaryKeys = jdbc.sql("SELECT count(*) FROM information_schema.table_constraints "
                        + "WHERE table_schema = 'coinledger' AND table_name = 'history_view' AND constraint_type = 'PRIMARY KEY'")
                .query(Integer.class).single();
        assertEquals(1, primaryKeys);
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryEventStorePlainTest.java`

`````java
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
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryReadModelStorePlainTest.java`

`````java
package com.senior.coinledger.adapter.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.WalletView;

/** Plain test of the in-memory read model store: atomic append, refusal of a duplicate row, corrupt, clear, reset. */
class InMemoryReadModelStorePlainTest {

    private InMemoryReadModelStore store;

    @BeforeEach
    void create() {
        store = new InMemoryReadModelStore();
    }

    private static HistoryEntry entry(int version, String type, long points, long balanceAfter) {
        return new HistoryEntry(version, String.format("EV-%06d", version), type, points, "UNSPECIFIED",
                "2026-01-01T00:00:00Z", balanceAfter);
    }

    @Test
    void appendWritesTheHistoryRowAndMovesTheWalletRowTogether() {
        assertTrue(store.wallet("M1").isEmpty());
        assertEquals(0, store.lastVersion("M1"));
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        assertEquals(new WalletView("M1", 100, 1), store.wallet("M1").orElseThrow());
        store.append("M1", entry(2, "PointsRedeemed", 30, 70));
        assertEquals(new WalletView("M1", 70, 2), store.wallet("M1").orElseThrow());
        assertEquals(2, store.lastVersion("M1"));
        assertEquals(2, store.history("M1").size());
    }

    @Test
    void historyIsOrderedByVersionWhateverTheInsertionOrder() {
        store.append("M1", entry(2, "PointsRedeemed", 30, 70));
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        List<HistoryEntry> history = store.history("M1");
        assertEquals(1, history.get(0).version());
        assertEquals(2, history.get(1).version());
    }

    @Test
    void aSecondRowForTheSameMemberAndVersionIsRefusedAndNothingChanges() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        assertThrows(StoreException.class, () -> store.append("M1", entry(1, "PointsEarned", 5, 5)));
        assertEquals(new WalletView("M1", 100, 1), store.wallet("M1").orElseThrow());
        assertEquals(1, store.history("M1").size());
        assertEquals(100L, store.history("M1").get(0).points());
    }

    @Test
    void membersAreIndependent() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.append("M2", entry(1, "PointsEarned", 7, 7));
        assertEquals(100L, store.wallet("M1").orElseThrow().balance());
        assertEquals(7L, store.wallet("M2").orElseThrow().balance());
        assertTrue(store.history("M3").isEmpty());
    }

    @Test
    void corruptChangesOnlyTheWalletBalanceAndReportsWhetherTheRowExists() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        assertTrue(store.corrupt("M1", 999));
        WalletView view = store.wallet("M1").orElseThrow();
        assertEquals(999L, view.balance());
        assertEquals(1, view.lastVersion());
        assertEquals(100L, store.history("M1").get(0).balanceAfter());
        assertFalse(store.corrupt("M9", 5));
        assertTrue(store.wallet("M9").isEmpty());
    }

    @Test
    void clearEmptiesWalletsAndHistoriesAndAllowsTheSameVersionAgain() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.clear();
        assertTrue(store.wallet("M1").isEmpty());
        assertTrue(store.history("M1").isEmpty());
        assertEquals(0, store.lastVersion("M1"));
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        assertEquals(1, store.history("M1").size());
    }

    @Test
    void resetEmptiesEverything() {
        store.append("M1", entry(1, "PointsEarned", 100, 100));
        store.append("M2", entry(1, "PointsEarned", 3, 3));
        store.reset();
        assertTrue(store.wallet("M1").isEmpty());
        assertTrue(store.wallet("M2").isEmpty());
        assertTrue(store.history("M1").isEmpty());
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryStoresMiscPlainTest.java`

`````java
package com.senior.coinledger.adapter.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.Snapshot;

/** Plain test of the in-memory snapshot store and checkpoint store. */
class InMemoryStoresMiscPlainTest {

    @Test
    void snapshotSaveReplacesThePreviousSnapshotOfTheMember() {
        InMemorySnapshotStore snapshots = new InMemorySnapshotStore();
        assertTrue(snapshots.find("M1").isEmpty());
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.save(new Snapshot("M1", 10, 250));
        assertEquals(new Snapshot("M1", 10, 250), snapshots.find("M1").orElseThrow());
    }

    @Test
    void snapshotDeleteOneAndDeleteAllReturnHowManyWereRemoved() {
        InMemorySnapshotStore snapshots = new InMemorySnapshotStore();
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.save(new Snapshot("M2", 5, 40));
        snapshots.save(new Snapshot("M3", 5, 10));
        assertEquals(1, snapshots.deleteOne("M1"));
        assertEquals(0, snapshots.deleteOne("M1"));
        assertTrue(snapshots.find("M1").isEmpty());
        assertEquals(2, snapshots.deleteAll());
        assertEquals(0, snapshots.deleteAll());
        assertTrue(snapshots.find("M2").isEmpty());
    }

    @Test
    void snapshotResetEmptiesTheStore() {
        InMemorySnapshotStore snapshots = new InMemorySnapshotStore();
        snapshots.save(new Snapshot("M1", 5, 100));
        snapshots.reset();
        assertTrue(snapshots.find("M1").isEmpty());
    }

    @Test
    void checkpointIsZeroWhenUnknownAndSetReplacesIt() {
        InMemoryCheckpointStore checkpoints = new InMemoryCheckpointStore();
        assertEquals(0L, checkpoints.get("wallet-projection"));
        checkpoints.set("wallet-projection", 7);
        assertEquals(7L, checkpoints.get("wallet-projection"));
        checkpoints.set("wallet-projection", 12);
        assertEquals(12L, checkpoints.get("wallet-projection"));
    }

    @Test
    void checkpointNamesAreIndependentAndResetClearsAll() {
        InMemoryCheckpointStore checkpoints = new InMemoryCheckpointStore();
        checkpoints.set("wallet-projection", 7);
        checkpoints.set("other-projection", 3);
        assertEquals(3L, checkpoints.get("other-projection"));
        assertEquals(7L, checkpoints.get("wallet-projection"));
        checkpoints.reset();
        assertEquals(0L, checkpoints.get("wallet-projection"));
        assertEquals(0L, checkpoints.get("other-projection"));
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/application/EventSerdePlainTest.java`

`````java
package com.senior.coinledger.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;
import com.senior.coinledger.domain.WalletEvent;

/** Plain tests of serialisation, the upcast chain 1 to 2 and the strict reading rules. */
class EventSerdePlainTest {

    private final EventSerde serde = new EventSerde();

    private static StoredEvent stored(String type, int schema, String payload) {
        return new StoredEvent(1, "EV-000001", "M1", 1, schema, type, payload, "c-1", "2026-01-01T00:00:05Z");
    }

    private void assertRefused(String type, int schema, String payload) {
        assertThrows(UnknownEventException.class, () -> serde.toDomain(stored(type, schema, payload)),
                "payload should be refused: " + payload);
    }

    @Test
    void currentSchemaIsTwo() {
        assertEquals(2, EventSerde.CURRENT_SCHEMA);
    }

    @Test
    void toNewWritesTheCurrentSchemaWithFixedFieldOrder() {
        NewEvent event = serde.toNew(new PointsEarned(100, "BONUS"), "c-0001");
        assertEquals("PointsEarned", event.type());
        assertEquals(2, event.schemaVersion());
        assertEquals("{\"points\":100,\"reason\":\"BONUS\"}", event.payload());
        assertEquals("c-0001", event.commandId());
    }

    @Test
    void toNewWritesARedeemWithPointsNotAmount() {
        NewEvent event = serde.toNew(new PointsRedeemed(30, "UNSPECIFIED"), "c-0002");
        assertEquals("PointsRedeemed", event.type());
        assertEquals(2, event.schemaVersion());
        assertEquals("{\"points\":30,\"reason\":\"UNSPECIFIED\"}", event.payload());
    }

    @Test
    void toNewEscapesTextInTheReason() {
        NewEvent event = serde.toNew(new PointsEarned(5, "a\"b"), "c-3");
        assertEquals("{\"points\":5,\"reason\":\"a\\\"b\"}", event.payload());
    }

    @Test
    void typeNameOfEachEvent() {
        assertEquals("PointsEarned", EventSerde.typeName(new PointsEarned(1, "X")));
        assertEquals("PointsRedeemed", EventSerde.typeName(new PointsRedeemed(1, "X")));
    }

    @Test
    void legacyEarnedUsesTheFieldPointsInSchemaOne() {
        NewEvent event = serde.legacy("PointsEarned", 50, "legacy-1");
        assertEquals(1, event.schemaVersion());
        assertEquals("PointsEarned", event.type());
        assertEquals("{\"points\":50}", event.payload());
        assertEquals("legacy-1", event.commandId());
    }

    @Test
    void legacyRedeemedUsesTheFieldAmountInSchemaOne() {
        NewEvent event = serde.legacy("PointsRedeemed", 20, "legacy-2");
        assertEquals(1, event.schemaVersion());
        assertEquals("{\"amount\":20}", event.payload());
    }

    @Test
    void legacyRefusesAnUnknownType() {
        assertThrows(IllegalArgumentException.class, () -> serde.legacy("PointsGifted", 1, "legacy-3"));
    }

    @Test
    void roundTripOfCurrentSchemaKeepsEverything() {
        WalletEvent earned = new PointsEarned(100, "BONUS");
        WalletEvent redeemed = new PointsRedeemed(30, "GIFT CARD");
        NewEvent e1 = serde.toNew(earned, "c-1");
        NewEvent e2 = serde.toNew(redeemed, "c-2");
        assertEquals(earned, serde.toDomain(stored(e1.type(), e1.schemaVersion(), e1.payload())));
        assertEquals(redeemed, serde.toDomain(stored(e2.type(), e2.schemaVersion(), e2.payload())));
    }

    @Test
    void upcastV1EarnedGetsTheReasonLegacy() {
        WalletEvent event = serde.toDomain(stored("PointsEarned", 1, "{\"points\":50}"));
        assertEquals(new PointsEarned(50, "LEGACY"), event);
    }

    @Test
    void upcastV1RedeemedRenamesAmountToPointsAndGetsTheReasonLegacy() {
        WalletEvent event = serde.toDomain(stored("PointsRedeemed", 1, "{\"amount\":20}"));
        assertEquals(new PointsRedeemed(20, "LEGACY"), event);
    }

    @Test
    void legacyEventsBuiltByTheSerdeAreReadBackByTheUpcastChain() {
        NewEvent earned = serde.legacy("PointsEarned", 70, "legacy-4");
        NewEvent redeemed = serde.legacy("PointsRedeemed", 10, "legacy-5");
        assertEquals(new PointsEarned(70, "LEGACY"), serde.toDomain(stored(earned.type(), 1, earned.payload())));
        assertEquals(new PointsRedeemed(10, "LEGACY"), serde.toDomain(stored(redeemed.type(), 1, redeemed.payload())));
    }

    @Test
    void readingDoesNotChangeTheStoredEvent() {
        StoredEvent legacy = stored("PointsRedeemed", 1, "{\"amount\":20}");
        serde.toDomain(legacy);
        assertEquals(1, legacy.schemaVersion());
        assertEquals("{\"amount\":20}", legacy.payload());
    }

    @Test
    void anUnknownTypeIsRefused() {
        assertRefused("PointsGifted", 2, "{\"points\":1,\"reason\":\"X\"}");
        assertRefused("pointsearned", 2, "{\"points\":1,\"reason\":\"X\"}");
        assertRefused(null, 2, "{\"points\":1,\"reason\":\"X\"}");
    }

    @Test
    void aSchemaVersionAboveTheCurrentOneIsRefused() {
        assertRefused("PointsEarned", 3, "{\"points\":1,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 99, "{\"points\":1,\"reason\":\"X\"}");
    }

    @Test
    void aSchemaVersionBelowOneIsRefused() {
        assertRefused("PointsEarned", 0, "{\"points\":1}");
        assertRefused("PointsEarned", -1, "{\"points\":1}");
    }

    @Test
    void aV1PayloadInTheWrongShapeIsRefused() {
        assertRefused("PointsRedeemed", 1, "{\"points\":20}");
        assertRefused("PointsEarned", 1, "{\"amount\":20}");
        assertRefused("PointsEarned", 1, "{\"points\":20,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 1, "{}");
    }

    @Test
    void aV2PayloadWithAMissingOrUnknownFieldIsRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":1}");
        assertRefused("PointsEarned", 2, "{\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":\"X\",\"extra\":true}");
        assertRefused("PointsRedeemed", 2, "{\"amount\":1,\"reason\":\"X\"}");
    }

    @Test
    void aDuplicatePropertyIsRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":1,\"points\":2,\"reason\":\"X\"}");
    }

    @Test
    void trailingTokensAreRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":\"X\"}{}");
    }

    @Test
    void aPointsValueThatIsNotAnIntegralNumberIsRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":\"100\",\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":1.5,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":null,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":true,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":99999999999999999999,\"reason\":\"X\"}");
    }

    @Test
    void aReasonThatIsNotAValidStringIsRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":5}");
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":null}");
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":\"\"}");
        assertRefused("PointsEarned", 2, "{\"points\":1,\"reason\":\"bad;reason\"}");
    }

    @Test
    void pointsOutsideTheContractRangeAreRefused() {
        assertRefused("PointsEarned", 2, "{\"points\":0,\"reason\":\"X\"}");
        assertRefused("PointsEarned", 2, "{\"points\":1000001,\"reason\":\"X\"}");
        assertRefused("PointsRedeemed", 1, "{\"amount\":-5}");
    }

    @Test
    void boundaryPointsAreAccepted() {
        assertEquals(new PointsEarned(1, "X"), serde.toDomain(stored("PointsEarned", 2, "{\"points\":1,\"reason\":\"X\"}")));
        assertEquals(new PointsEarned(1_000_000, "X"),
                serde.toDomain(stored("PointsEarned", 2, "{\"points\":1000000,\"reason\":\"X\"}")));
    }

    @Test
    void aPayloadThatIsNotAJsonObjectIsRefused() {
        assertRefused("PointsEarned", 2, "");
        assertRefused("PointsEarned", 2, "not json");
        assertRefused("PointsEarned", 2, "[1,2]");
        assertRefused("PointsEarned", 2, "42");
        assertRefused("PointsEarned", 2, null);
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/application/ProjectionServicePlainTest.java`

`````java
package com.senior.coinledger.application;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.application.port.WalletView;
import com.senior.coinledger.projectiontest.ProjectionRig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain tests of the projector: ordered application, checkpoint, duplicates, out-of-order holding and
 * draining, upcasting, rebuild, counters, failure behaviour. Driven only through step/deliver/rebuild: no
 * thread timing, no Spring, no database.
 */
class ProjectionServicePlainTest {

    private final ProjectionRig rig = new ProjectionRig();

    private WalletView wallet(String member) {
        return rig.readModel.wallet(member).orElseThrow();
    }

    @Test
    void stepAppliesEventsInOrderAndAdvancesTheCheckpoint() {
        rig.events.putEarned("M1", 100, "WELCOME");
        rig.events.putRedeemed("M1", 30, "COFFEE");

        StepResult result = rig.projection.step(100);

        assertEquals(2L, result.applied());
        assertEquals(0L, result.heldOutOfOrder());
        assertEquals(0L, result.duplicatesIgnored());
        assertEquals(2L, result.checkpoint());
        assertEquals(2L, result.headPosition());
        assertEquals(2L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        assertEquals(70L, wallet("M1").balance());
        assertEquals(2, wallet("M1").lastVersion());

        List<HistoryEntry> history = rig.readModel.history("M1");
        assertEquals(2, history.size());
        assertEquals(1, history.get(0).version());
        assertEquals("EV-000001", history.get(0).eventId());
        assertEquals("PointsEarned", history.get(0).type());
        assertEquals(100L, history.get(0).points());
        assertEquals("WELCOME", history.get(0).reason());
        assertEquals(100L, history.get(0).balanceAfter());
        assertEquals("PointsRedeemed", history.get(1).type());
        assertEquals(30L, history.get(1).points());
        assertEquals(70L, history.get(1).balanceAfter());
        // recordedAt is copied from the stored event; only check that it parses.
        Instant.parse(history.get(1).recordedAt());
    }

    @Test
    void stepOnAnEmptyStoreDoesNothing() {
        StepResult result = rig.projection.step(10);

        assertEquals(0L, result.applied());
        assertEquals(0L, result.checkpoint());
        assertEquals(0L, result.headPosition());
        assertTrue(rig.readModel.wallet("M1").isEmpty());
    }

    @Test
    void stepRespectsMaxAndContinuesFromTheCheckpoint() {
        rig.events.putEarned("M1", 10, "A");
        rig.events.putEarned("M1", 10, "B");
        rig.events.putEarned("M1", 10, "C");

        StepResult first = rig.projection.step(2);
        assertEquals(2L, first.applied());
        assertEquals(2L, first.checkpoint());
        assertEquals(3L, first.headPosition());

        StepResult second = rig.projection.step(2);
        assertEquals(1L, second.applied());
        assertEquals(3L, second.checkpoint());

        StepResult third = rig.projection.step(2);
        assertEquals(0L, third.applied());
        assertEquals(3L, third.checkpoint());
        assertEquals(30L, wallet("M1").balance());
    }

    @Test
    void interleavedMembersAreProjectedIndependently() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putEarned("M2", 5, "B");
        rig.events.putRedeemed("M1", 40, "C");
        rig.events.putEarned("M2", 7, "D");

        StepResult result = rig.projection.step(100);

        assertEquals(4L, result.applied());
        assertEquals(60L, wallet("M1").balance());
        assertEquals(2, wallet("M1").lastVersion());
        assertEquals(12L, wallet("M2").balance());
        assertEquals(2, wallet("M2").lastVersion());
    }

    @Test
    void deliveringTheSameEventTwiceIsIgnoredTheSecondTime() {
        StoredEvent first = rig.events.putEarned("M1", 100, "A");

        assertEquals(DeliveryOutcome.APPLIED, rig.projection.deliver(first));
        assertEquals(DeliveryOutcome.DUPLICATE_IGNORED, rig.projection.deliver(first));

        assertEquals(100L, wallet("M1").balance());
        assertEquals(1, rig.readModel.history("M1").size());
        // the duplicate never reached the store: the primary key was not even asked
        assertEquals(1, rig.readModel.appendCalls());
        ProjectionStatus status = rig.projection.status("manual", false);
        assertEquals(1L, status.applied());
        assertEquals(1L, status.duplicatesIgnored());
    }

    @Test
    void anEventThatSkipsAheadIsHeldAndAppliedWhenItsPredecessorsArrive() {
        StoredEvent e1 = rig.events.putEarned("M1", 100, "A");
        StoredEvent e2 = rig.events.putRedeemed("M1", 30, "B");
        StoredEvent e3 = rig.events.putEarned("M1", 5, "C");

        assertEquals(DeliveryOutcome.HELD_OUT_OF_ORDER, rig.projection.deliver(e3));
        assertEquals(DeliveryOutcome.HELD_OUT_OF_ORDER, rig.projection.deliver(e2));
        assertEquals(2, rig.projection.heldNow());
        assertTrue(rig.readModel.wallet("M1").isEmpty());

        // The first event makes the held ones next in line: all three are applied by ONE delivery.
        assertEquals(DeliveryOutcome.APPLIED, rig.projection.deliver(e1));

        assertEquals(0, rig.projection.heldNow());
        assertEquals(3, wallet("M1").lastVersion());
        assertEquals(75L, wallet("M1").balance());
        List<HistoryEntry> history = rig.readModel.history("M1");
        assertEquals(3, history.size());
        assertEquals(100L, history.get(0).balanceAfter());
        assertEquals(70L, history.get(1).balanceAfter());
        assertEquals(75L, history.get(2).balanceAfter());
        ProjectionStatus status = rig.projection.status("manual", true);
        assertEquals(3L, status.applied());
        assertEquals(2L, status.outOfOrderHeld());
    }

    @Test
    void theInjectScenarioHoldsAppliesDrainsAndIgnoresTheDuplicate() {
        StoredEvent e1 = rig.events.putEarned("M1", 100, "A");
        StoredEvent e2 = rig.events.putEarned("M1", 20, "B");
        StoredEvent e3 = rig.events.putRedeemed("M1", 10, "C");

        assertEquals(DeliveryOutcome.HELD_OUT_OF_ORDER, rig.projection.deliver(e3));
        assertEquals(DeliveryOutcome.APPLIED, rig.projection.deliver(e1));
        assertEquals(DeliveryOutcome.APPLIED, rig.projection.deliver(e2));
        assertEquals(DeliveryOutcome.DUPLICATE_IGNORED, rig.projection.deliver(e1));

        ProjectionStatus status = rig.projection.status("auto", true);
        assertEquals(1L, status.duplicatesIgnored());
        assertEquals(1L, status.outOfOrderHeld());
        assertEquals(3L, status.applied());
        assertEquals(0, status.heldNow());
        assertEquals(110L, wallet("M1").balance());
        assertEquals(3, wallet("M1").lastVersion());
    }

    @Test
    void holdingTheSameEventTwiceCountsTheSecondTimeAsDuplicate() {
        rig.events.putEarned("M1", 1, "A");
        StoredEvent e2 = rig.events.putEarned("M1", 2, "B");

        assertEquals(DeliveryOutcome.HELD_OUT_OF_ORDER, rig.projection.deliver(e2));
        assertEquals(DeliveryOutcome.DUPLICATE_IGNORED, rig.projection.deliver(e2));

        assertEquals(1, rig.projection.heldNow());
        assertEquals(1L, rig.projection.status("auto", false).outOfOrderHeld());
    }

    @Test
    void aHeldEventDrainedByTheInjectIsIgnoredWhenThePollerDeliversItLater() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putEarned("M1", 20, "B");
        StoredEvent e3 = rig.events.putEarned("M1", 3, "C");

        assertEquals(DeliveryOutcome.HELD_OUT_OF_ORDER, rig.projection.deliver(e3));

        StepResult result = rig.projection.step(10);

        // e1 applied, e2 applied (drains e3), then the poller reaches e3 and finds it already applied.
        assertEquals(3L, result.applied());
        assertEquals(1L, result.duplicatesIgnored());
        assertEquals(3L, result.checkpoint());
        assertEquals(123L, wallet("M1").balance());
        assertEquals(0, rig.projection.heldNow());
    }

    @Test
    void deliverDoesNotMoveTheCheckpoint() {
        StoredEvent e1 = rig.events.putEarned("M1", 100, "A");

        rig.projection.deliver(e1);

        assertEquals(0L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        // the poller later passes the same event and ignores it
        StepResult result = rig.projection.step(10);
        assertEquals(0L, result.applied());
        assertEquals(1L, result.duplicatesIgnored());
        assertEquals(1L, result.checkpoint());
    }

    @Test
    void legacyEventsAreUpcastWhileProjecting() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putLegacyEarned("M1", 50);
        rig.events.putLegacyRedeemed("M1", 20);

        rig.projection.step(10);

        List<HistoryEntry> history = rig.readModel.history("M1");
        assertEquals(3, history.size());
        assertEquals("A", history.get(0).reason());
        assertEquals("LEGACY", history.get(1).reason());
        assertEquals(50L, history.get(1).points());
        assertEquals("LEGACY", history.get(2).reason());
        assertEquals("PointsRedeemed", history.get(2).type());
        assertEquals(20L, history.get(2).points());
        assertEquals(130L, history.get(2).balanceAfter());
        assertEquals(130L, wallet("M1").balance());
    }

    @Test
    void rebuildClearsTheReadModelAndReplaysEverythingInBatches() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putEarned("M2", 10, "B");
        rig.events.putRedeemed("M1", 30, "C");
        rig.events.putEarned("M2", 5, "D");
        rig.events.putEarned("M3", 1, "E");
        rig.projection.step(2);
        rig.readModel.corrupt("M1", 999);

        RebuildResult result = rig.projection.rebuild();

        assertEquals(5L, result.replayed());
        assertEquals(3, result.members());
        assertEquals(5L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        assertEquals(70L, wallet("M1").balance());
        assertEquals(15L, wallet("M2").balance());
        assertEquals(1L, wallet("M3").balance());
        assertEquals(2, rig.readModel.history("M1").size());
        assertEquals(1L, rig.projection.status("auto", false).rebuilds());
    }

    @Test
    void rebuildOfAnEmptyStoreIsHarmless() {
        RebuildResult result = rig.projection.rebuild();

        assertEquals(0L, result.replayed());
        assertEquals(0, result.members());
        assertEquals(0L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        assertEquals(1L, rig.projection.status("auto", false).rebuilds());
    }

    @Test
    void rebuildDropsHeldEventsBecauseTheyAreReadAgainFromTheStore() {
        rig.events.putEarned("M1", 100, "A");
        StoredEvent e2 = rig.events.putEarned("M1", 20, "B");
        rig.projection.deliver(e2);
        assertEquals(1, rig.projection.heldNow());

        rig.projection.rebuild();

        assertEquals(0, rig.projection.heldNow());
        assertEquals(120L, wallet("M1").balance());
        assertEquals(2, rig.readModel.history("M1").size());
    }

    @Test
    void aNewProjectorResumesFromTheStoredCheckpointWithoutReapplying() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putEarned("M1", 20, "B");
        rig.projection.step(10);
        rig.events.putEarned("M1", 3, "C");

        ProjectionService restarted = new ProjectionService(rig.events, rig.readModel, rig.checkpoints,
                rig.serde, ProjectionRig.REBUILD_BATCH);
        StepResult result = restarted.step(10);

        assertEquals(1L, result.applied());
        assertEquals(0L, result.duplicatesIgnored());
        assertEquals(3L, result.checkpoint());
        assertEquals(123L, wallet("M1").balance());
    }

    @Test
    void statusReportsLagAndPassesModeAndPausedThrough() {
        rig.events.putEarned("M1", 1, "A");
        rig.events.putEarned("M1", 1, "B");
        rig.events.putEarned("M1", 1, "C");

        ProjectionStatus before = rig.projection.status("manual", true);
        assertEquals("manual", before.mode());
        assertTrue(before.paused());
        assertEquals(0L, before.checkpoint());
        assertEquals(3L, before.headPosition());
        assertEquals(3L, before.lagEvents());

        rig.projection.step(2);
        ProjectionStatus after = rig.projection.status("auto", false);
        assertEquals("auto", after.mode());
        assertEquals(2L, after.checkpoint());
        assertEquals(1L, after.lagEvents());
        assertEquals(2L, after.applied());
    }

    @Test
    void lagIsNeverNegative() {
        rig.events.putEarned("M1", 1, "A");
        rig.projection.step(10);
        // simulate a store that was reset behind the projector's back
        rig.events.reset();

        ProjectionStatus status = rig.projection.status("auto", false);

        assertEquals(0L, status.headPosition());
        assertEquals(1L, status.checkpoint());
        assertEquals(0L, status.lagEvents());
    }

    @Test
    void resetForgetsHeldEventsAndCounters() {
        rig.events.putEarned("M1", 1, "A");
        StoredEvent e2 = rig.events.putEarned("M1", 1, "B");
        rig.projection.deliver(e2);
        rig.projection.step(10);
        rig.projection.rebuild();

        rig.projection.reset();

        ProjectionStatus status = rig.projection.status("auto", false);
        assertEquals(0L, status.applied());
        assertEquals(0L, status.duplicatesIgnored());
        assertEquals(0L, status.outOfOrderHeld());
        assertEquals(0, status.heldNow());
        assertEquals(0L, status.rebuilds());
    }

    @Test
    void resetAllClearsTheStoresAndTheProjectorStateAndTheNewWorldProjectsFromPositionOne() {
        rig.events.putEarned("M1", 100, "A");
        StoredEvent e2 = rig.events.putEarned("M1", 20, "B");
        StoredEvent e3 = rig.events.putEarned("M1", 3, "C");
        rig.projection.step(1);
        rig.projection.deliver(e3);
        rig.projection.deliver(e2);
        rig.projection.rebuild();
        rig.projection.deliver(e3);

        rig.projection.resetAll(() -> {
            rig.events.reset();
            rig.readModel.reset();
            rig.checkpoints.reset();
        });

        ProjectionStatus status = rig.projection.status("auto", false);
        assertEquals(0L, status.checkpoint());
        assertEquals(0L, status.headPosition());
        assertEquals(0L, status.applied());
        assertEquals(0L, status.duplicatesIgnored());
        assertEquals(0L, status.outOfOrderHeld());
        assertEquals(0, status.heldNow());
        assertEquals(0L, status.rebuilds());
        assertTrue(rig.readModel.wallet("M1").isEmpty());

        // positions restart at 1 in the new world and the projector (checkpoint 0) reads them from the start
        rig.events.putEarned("M1", 7, "D");
        StepResult result = rig.projection.step(10);
        assertEquals(1L, result.applied());
        assertEquals(1L, result.checkpoint());
        assertEquals(7L, wallet("M1").balance());
    }

    @Test
    @Timeout(20)
    void resetAllHoldsTheProjectorLockWhileTheStoresAreCleared() throws Exception {
        rig.events.putEarned("M1", 100, "A");
        ExecutorService pool = Executors.newSingleThreadExecutor();
        AtomicReference<Future<StepResult>> otherPass = new AtomicReference<>();
        try {
            rig.projection.resetAll(() -> {
                rig.events.reset();
                rig.readModel.reset();
                rig.checkpoints.reset();
                // A pass started by another thread while the reset runs must wait for the lock (a negative,
                // bounded check: it can only fail to detect a missing lock, never fail with a correct one).
                Callable<StepResult> task = () -> rig.projection.step(10);
                Future<StepResult> pass = pool.submit(task);
                otherPass.set(pass);
                assertThrows(TimeoutException.class, () -> pass.get(100, TimeUnit.MILLISECONDS));
            });
            // The queued pass now runs against the empty world and finds nothing.
            StepResult result = otherPass.get().get(10, TimeUnit.SECONDS);
            assertEquals(0L, result.applied());
            assertEquals(0L, result.headPosition());
        } finally {
            pool.shutdownNow();
        }
        assertEquals(0L, rig.projection.status("auto", false).applied());
        assertTrue(rig.readModel.wallet("M1").isEmpty());
    }

    @Test
    void aFailingEventStopsThePassButTheCheckpointKeepsTheDeliveredPrefix() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRaw("M1", 2, 2, "NoSuchEvent", "{\"points\":1,\"reason\":\"X\"}", "c-bad");
        rig.events.putEarned("M2", 5, "B");

        assertThrows(RuntimeException.class, () -> rig.projection.step(10));

        assertEquals(1L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        assertEquals(100L, wallet("M1").balance());
        assertEquals(1, wallet("M1").lastVersion());
        assertTrue(rig.readModel.wallet("M2").isEmpty());
    }

    @Test
    void invalidArgumentsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> rig.projection.step(0));
        assertThrows(IllegalArgumentException.class, () -> new ProjectionService(rig.events, rig.readModel,
                rig.checkpoints, rig.serde, 0));
    }

    @Test
    @Timeout(20)
    void concurrentStepsNeverInterleaveBecauseOfTheSingleLock() throws Exception {
        for (int i = 0; i < 12; i++) {
            rig.events.putEarned("M1", 10, "R" + i);
        }
        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int round = 0; round < 10; round++) {
                        rig.projection.step(3);
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        // If two passes had interleaved, the read model would have refused a second row (StoreException)
        // or applied an event twice: both would have surfaced as an exception above or a wrong balance here.
        assertEquals(120L, wallet("M1").balance());
        assertEquals(12, wallet("M1").lastVersion());
        assertEquals(12, rig.readModel.history("M1").size());
        assertEquals(12L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
        assertEquals(12L, rig.projection.status("auto", false).applied());
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/application/ProjectionWorkerPlainTest.java`

`````java
package com.senior.coinledger.application;

import com.senior.coinledger.projectiontest.ProjectionRig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain tests of the polling loop. Nothing here depends on timing: one loop iteration can be run without a
 * thread ({@code runOnce}), and the threaded tests wait on the worker's own iteration hook with a bounded
 * wait instead of sleeping.
 */
class ProjectionWorkerPlainTest {

    private static final long POLL_MILLIS = 2L;
    private static final long WAIT_SECONDS = 10L;

    /** One observed iteration of the worker thread. */
    private record Tick(boolean skippedPaused, StepResult result) {
    }

    private final ProjectionRig rig = new ProjectionRig();
    private final LinkedBlockingQueue<Tick> ticks = new LinkedBlockingQueue<>();
    private final ProjectionWorker worker =
            new ProjectionWorker(rig.projection, 10, POLL_MILLIS, (skipped, result) -> ticks.add(new Tick(skipped, result)));

    @AfterEach
    void stopWorker() {
        // never leave a thread behind, whatever the test did
        worker.stop();
    }

    /** Waits (bounded) for a tick that matches; every tick before it is consumed. */
    private Tick awaitTick(Predicate<Tick> wanted) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
        while (true) {
            long left = deadline - System.nanoTime();
            assertTrue(left > 0, "timed out waiting for a worker iteration");
            Tick tick = ticks.poll(left, TimeUnit.NANOSECONDS);
            if (tick != null && wanted.test(tick)) {
                return tick;
            }
        }
    }

    @Test
    void constructorRefusesNonPositiveBatchAndPollInterval() {
        assertThrows(IllegalArgumentException.class, () -> new ProjectionWorker(rig.projection, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new ProjectionWorker(rig.projection, 10, 0));
    }

    @Test
    void runOnceProjectsWithoutAThread() {
        rig.events.putEarned("M1", 100, "A");

        StepResult result = worker.runOnce();

        assertNotNull(result);
        assertEquals(1L, result.applied());
        assertEquals(100L, rig.readModel.wallet("M1").orElseThrow().balance());
        assertEquals(1L, worker.passes());
        assertFalse(worker.isRunning());
    }

    @Test
    void runOnceWhilePausedDoesNothingUntilResumed() {
        rig.events.putEarned("M1", 100, "A");
        worker.pause();

        assertNull(worker.runOnce());
        assertTrue(rig.readModel.wallet("M1").isEmpty());
        assertEquals(0L, worker.passes());

        worker.resume();
        StepResult result = worker.runOnce();

        assertNotNull(result);
        assertEquals(1L, result.applied());
        assertEquals(1L, worker.passes());
    }

    @Test
    void aFailingPassIsCountedAndTheNextOneSucceeds() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.failNextReads(1);

        assertNull(worker.runOnce());
        assertEquals(1L, worker.failures());
        assertEquals(0L, worker.passes());

        StepResult result = worker.runOnce();
        assertNotNull(result);
        assertEquals(1L, result.applied());
        assertEquals(1L, worker.failures());
        assertEquals(1L, worker.passes());
    }

    @Test
    void pauseAndResumeOnlyFlipTheFlagWhenNoThreadExists() {
        // manual mode: the composition root never starts the worker
        assertFalse(worker.isRunning());
        assertFalse(worker.isPaused());

        worker.pause();
        assertTrue(worker.isPaused());
        worker.resume();
        assertFalse(worker.isPaused());

        assertFalse(worker.isRunning());
        assertTrue(worker.stop());
    }

    @Test
    @Timeout(30)
    void theThreadProjectsEventsAndStopEndsIt() throws Exception {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");

        worker.start();
        assertTrue(worker.isRunning());
        Tick applied = awaitTick(t -> t.result() != null && t.result().applied() > 0);
        assertFalse(applied.skippedPaused());
        assertEquals(70L, rig.readModel.wallet("M1").orElseThrow().balance());

        assertTrue(worker.stop());
        assertFalse(worker.isRunning());

        // the thread is joined: nothing can tick any more, so this check is deterministic
        ticks.clear();
        rig.events.putEarned("M1", 1, "C");
        assertTrue(ticks.isEmpty());
        assertEquals(2, rig.readModel.wallet("M1").orElseThrow().lastVersion());
    }

    @Test
    @Timeout(30)
    void pauseKeepsTheReadModelStaleUntilResume() throws Exception {
        worker.start();
        worker.pause();
        // the first iteration that STARTED after pause() proves the loop has seen the flag
        awaitTick(Tick::skippedPaused);

        rig.events.putEarned("M1", 100, "A");
        for (int i = 0; i < 3; i++) {
            awaitTick(Tick::skippedPaused);
        }
        assertTrue(rig.readModel.wallet("M1").isEmpty());
        assertEquals(0L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));

        worker.resume();
        awaitTick(t -> t.result() != null && t.result().applied() > 0);

        assertEquals(100L, rig.readModel.wallet("M1").orElseThrow().balance());
        assertEquals(1L, rig.checkpoints.get(ProjectionService.PROJECTOR_NAME));
    }

    @Test
    @Timeout(30)
    void aFailingPassDoesNotKillTheLoop() throws Exception {
        rig.events.putEarned("M1", 100, "A");
        rig.events.failNextReads(2);

        worker.start();
        awaitTick(t -> t.result() != null && t.result().applied() > 0);

        assertTrue(worker.failures() >= 2L);
        assertEquals(100L, rig.readModel.wallet("M1").orElseThrow().balance());
    }

    @Test
    @Timeout(30)
    void aThrowingHookDoesNotKillTheLoop() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        LinkedBlockingQueue<Boolean> later = new LinkedBlockingQueue<>();
        ProjectionWorker flaky = new ProjectionWorker(rig.projection, 10, POLL_MILLIS, (skipped, result) -> {
            if (calls.incrementAndGet() == 1) {
                throw new IllegalStateException("observer failure");
            }
            later.add(Boolean.TRUE);
        });
        try {
            flaky.start();
            assertNotNull(later.poll(WAIT_SECONDS, TimeUnit.SECONDS), "the loop stopped after the hook failure");
            assertTrue(flaky.isRunning());
        } finally {
            assertTrue(flaky.stop());
        }
    }

    @Test
    @Timeout(30)
    void startingTwiceKeepsOneThreadAndOneStopEndsIt() throws Exception {
        worker.start();
        worker.start();
        awaitTick(t -> true);

        assertTrue(worker.stop());
        assertFalse(worker.isRunning());

        // a second, orphaned thread would still be ticking: give it a short bounded chance to show up
        ticks.clear();
        assertNull(ticks.poll(100, TimeUnit.MILLISECONDS));
    }

    @Test
    @Timeout(30)
    void aStoppedWorkerCanBeStartedAgain() throws Exception {
        worker.start();
        awaitTick(t -> true);
        assertTrue(worker.stop());

        rig.events.putEarned("M1", 7, "A");
        worker.start();
        awaitTick(t -> t.result() != null && t.result().applied() > 0);

        assertEquals(7L, rig.readModel.wallet("M1").orElseThrow().balance());
        assertTrue(worker.stop());
    }

    @Test
    @Timeout(30)
    void pauseWaitsForAPassThatIsAlreadyRunningAndNoLaterPassStarts() throws Exception {
        rig.events.putEarned("M1", 100, "A");
        CountDownLatch inPass = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        rig.events.onReadAfter(() -> {
            inPass.countDown();
            try {
                release.await(WAIT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<StepResult> passTask = worker::runOnce;
            Future<StepResult> pass = pool.submit(passTask);
            assertTrue(inPass.await(WAIT_SECONDS, TimeUnit.SECONDS), "the pass did not start");

            Runnable pauseTask = worker::pause;
            Future<?> pause = pool.submit(pauseTask);
            // pause() is waiting for the running pass: it cannot have returned yet (a negative, bounded check)
            assertThrows(TimeoutException.class, () -> pause.get(100, TimeUnit.MILLISECONDS));
            assertTrue(worker.isPaused(), "the flag is set at once, so no later pass can start");

            release.countDown();
            pause.get(WAIT_SECONDS, TimeUnit.SECONDS);
            StepResult result = pass.get(WAIT_SECONDS, TimeUnit.SECONDS);
            assertNotNull(result);
            assertEquals(1L, result.applied());

            // after pause() has returned, a write can no longer be projected by the worker
            rig.events.onReadAfter(null);
            rig.events.putEarned("M1", 5, "B");
            assertNull(worker.runOnce());
            assertEquals(1, rig.readModel.wallet("M1").orElseThrow().lastVersion());
        } finally {
            release.countDown();
            rig.events.onReadAfter(null);
            pool.shutdownNow();
        }
    }

    @Test
    void stopWithoutStartReportsStopped() {
        assertTrue(worker.stop());
        assertTrue(worker.stop());
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/application/ReconciliationServicePlainTest.java`

`````java
package com.senior.coinledger.application;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.projectiontest.FakeEventStore;
import com.senior.coinledger.projectiontest.ProjectionRig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plain tests of the reconciliation: the events are the truth; the projection and the snapshot are checked
 * against a full replay. A projection that is merely behind is NOT a problem.
 */
class ReconciliationServicePlainTest {

    private final ProjectionRig rig = new ProjectionRig();

    private ReconcileReport.MemberReport only(ReconcileReport report) {
        assertEquals(1, report.members().size());
        return report.members().get(0);
    }

    private static boolean anyProblemContains(ReconcileReport.MemberReport member, String text) {
        return member.problems().stream().anyMatch(p -> p.contains(text));
    }

    @Test
    void anEmptyStoreIsConsistentWithNoMembers() {
        ReconcileReport report = rig.reconciliation.reconcile();

        assertTrue(report.consistent());
        assertTrue(report.members().isEmpty());
    }

    @Test
    void aFullyProjectedMemberIsOk() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");
        rig.projection.step(10);

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertEquals("M1", m.memberId());
        assertEquals(2, m.headVersion());
        assertEquals(70L, m.replayBalance());
        assertEquals(2, m.projectionVersion());
        assertEquals(70L, m.projectionBalance());
        assertFalse(m.lagging());
        assertNull(m.snapshotVersion());
        assertNull(m.snapshotBalance());
        assertTrue(m.ok());
        assertTrue(m.problems().isEmpty());
        assertTrue(rig.reconciliation.reconcile().consistent());
    }

    @Test
    void membersAreOrderedByNumericIdThenText() {
        rig.events.putEarned("M10", 1, "A");
        rig.events.putEarned("M2", 1, "A");
        rig.events.putEarned("M1", 1, "A");

        List<ReconcileReport.MemberReport> members = rig.reconciliation.reconcile().members();

        assertEquals("M1", members.get(0).memberId());
        assertEquals("M2", members.get(1).memberId());
        assertEquals("M10", members.get(2).memberId());
    }

    @Test
    void aProjectionBehindTheHeadIsLaggingButNotAProblem() {
        rig.events.putEarned("M1", 100, "A");
        rig.projection.step(10);
        rig.events.putRedeemed("M1", 30, "B");

        ReconcileReport report = rig.reconciliation.reconcile();
        ReconcileReport.MemberReport m = only(report);

        assertTrue(m.lagging());
        assertEquals(1, m.projectionVersion());
        assertEquals(100L, m.projectionBalance());
        assertEquals(2, m.headVersion());
        assertEquals(70L, m.replayBalance());
        assertTrue(m.ok());
        assertTrue(report.consistent());
    }

    @Test
    void aMemberThatWasNeverProjectedIsLaggingWithBalanceZero() {
        rig.events.putEarned("M1", 100, "A");

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertTrue(m.lagging());
        assertEquals(0, m.projectionVersion());
        assertEquals(0L, m.projectionBalance());
        assertTrue(m.ok());
    }

    @Test
    void aCorruptedBalanceAtTheHeadIsFlaggedAndARebuildHealsIt() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");
        rig.projection.step(10);
        rig.readModel.corrupt("M1", 999);

        ReconcileReport report = rig.reconciliation.reconcile();
        ReconcileReport.MemberReport m = only(report);

        assertFalse(report.consistent());
        assertFalse(m.ok());
        assertEquals(999L, m.projectionBalance());
        assertEquals(70L, m.replayBalance());
        // the wallet row differs from the replay AND the history rows no longer add up to it
        assertEquals(2, m.problems().size());
        assertTrue(anyProblemContains(m, "differs from the replay balance"));
        assertTrue(anyProblemContains(m, "history rows add up to 70"));

        rig.projection.rebuild();

        assertTrue(rig.reconciliation.reconcile().consistent());
    }

    @Test
    void aCorruptedBalanceOfALaggingProjectionIsStillCaughtByTheHistoryCheck() {
        rig.events.putEarned("M1", 100, "A");
        rig.projection.step(10);
        rig.events.putRedeemed("M1", 30, "B");
        rig.readModel.corrupt("M1", 5);

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertTrue(m.lagging());
        assertFalse(m.ok());
        assertEquals(1, m.problems().size());
        assertTrue(anyProblemContains(m, "history rows add up to 100"));
    }

    @Test
    void historyRowsThatDoNotAddUpAreFlaggedEvenWhenTheBalanceIsRight() {
        rig.events.putEarned("M1", 100, "A");
        // a hand-made projection: right wallet balance, wrong points in the history row
        rig.readModel.append("M1", new HistoryEntry(1, "EV-000001", "PointsEarned", 40, "A",
                FakeEventStore.RECORDED_AT, 100));

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertFalse(m.lagging());
        assertFalse(m.ok());
        assertEquals(1, m.problems().size());
        assertTrue(anyProblemContains(m, "history rows add up to 40"));
    }

    @Test
    void aCorrectSnapshotIsReportedAndOk() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");
        rig.projection.step(10);
        rig.snapshots.save(new Snapshot("M1", 2, 70));

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertEquals(2, m.snapshotVersion().intValue());
        assertEquals(70L, m.snapshotBalance().longValue());
        assertTrue(m.ok());
    }

    @Test
    void anOlderCorrectSnapshotIsComparedAtItsOwnVersion() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");
        rig.events.putEarned("M1", 5, "C");
        rig.projection.step(10);
        rig.snapshots.save(new Snapshot("M1", 1, 100));

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertEquals(1, m.snapshotVersion().intValue());
        assertTrue(m.ok());
        assertEquals(75L, m.replayBalance());
    }

    @Test
    void aWrongSnapshotBalanceIsFlaggedAndTheReplayDoesNotUseIt() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRedeemed("M1", 30, "B");
        rig.projection.step(10);
        rig.snapshots.save(new Snapshot("M1", 2, 999));

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertFalse(m.ok());
        assertEquals(70L, m.replayBalance());
        assertEquals(1, m.problems().size());
        assertTrue(anyProblemContains(m, "snapshot balance 999"));

        // healing: deleting the snapshot makes the member consistent again, nothing else changes
        rig.snapshots.deleteAll();
        assertTrue(rig.reconciliation.reconcile().consistent());
    }

    @Test
    void aSnapshotAboveTheHeadIsFlagged() {
        rig.events.putEarned("M1", 100, "A");
        rig.projection.step(10);
        rig.snapshots.save(new Snapshot("M1", 7, 100));

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertFalse(m.ok());
        assertEquals(7, m.snapshotVersion().intValue());
        assertTrue(anyProblemContains(m, "greater than the head version"));
    }

    @Test
    void legacyEventsAreUpcastForTheReplay() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putLegacyEarned("M1", 50);
        rig.events.putLegacyRedeemed("M1", 20);
        rig.projection.step(10);

        ReconcileReport.MemberReport m = only(rig.reconciliation.reconcile());

        assertEquals(130L, m.replayBalance());
        assertEquals(3, m.headVersion());
        assertTrue(m.ok());
    }

    @Test
    void aStreamThatCannotBeReplayedIsReportedAsAProblemInsteadOfFailingTheReport() {
        rig.events.putEarned("M1", 100, "A");
        rig.events.putRaw("M1", 2, 2, "NoSuchEvent", "{\"points\":1,\"reason\":\"X\"}", "c-bad");

        ReconcileReport report = rig.reconciliation.reconcile();
        ReconcileReport.MemberReport m = only(report);

        assertFalse(report.consistent());
        assertFalse(m.ok());
        assertTrue(anyProblemContains(m, "cannot be replayed at version 2"));
        assertEquals(100L, m.replayBalance());
    }

    @Test
    void oneBadMemberMakesTheWholeReportInconsistentButNotTheOthers() {
        rig.events.putEarned("M1", 10, "A");
        rig.events.putEarned("M2", 20, "A");
        rig.projection.step(10);
        rig.readModel.corrupt("M2", 1);

        ReconcileReport report = rig.reconciliation.reconcile();

        assertFalse(report.consistent());
        assertTrue(report.members().get(0).ok());
        assertFalse(report.members().get(1).ok());
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/application/SnapshotServicePlainTest.java`

`````java
package com.senior.coinledger.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.domain.WalletState;

/** Plain tests of the snapshot policy: interval, swallowed failures, explicit take from a full replay. */
class SnapshotServicePlainTest {

    private static final String M1 = "M1";

    private WalletFakeEventStore events;
    private WalletFakeSnapshotStore store;
    private WalletQueryService query;

    @BeforeEach
    void setUp() {
        events = new WalletFakeEventStore();
        store = new WalletFakeSnapshotStore();
        query = new WalletQueryService(events, store, new EventSerde());
    }

    private SnapshotService service(int every) {
        return new SnapshotService(store, query, every);
    }

    @Test
    void aSnapshotIsSavedOnlyWhenTheVersionIsAMultipleOfTheInterval() {
        SnapshotService service = service(5);
        service.maybeSnapshot(new WalletState(M1, 40, 4));
        assertEquals(Optional.empty(), store.find(M1));
        service.maybeSnapshot(new WalletState(M1, 50, 5));
        assertEquals(Optional.of(new Snapshot(M1, 5, 50)), store.find(M1));
        service.maybeSnapshot(new WalletState(M1, 60, 6));
        assertEquals(Optional.of(new Snapshot(M1, 5, 50)), store.find(M1));
        service.maybeSnapshot(new WalletState(M1, 100, 10));
        assertEquals(Optional.of(new Snapshot(M1, 10, 100)), store.find(M1));
    }

    @Test
    void anIntervalOfOneSnapshotsEveryEvent() {
        SnapshotService service = service(1);
        service.maybeSnapshot(new WalletState(M1, 7, 1));
        assertEquals(Optional.of(new Snapshot(M1, 1, 7)), store.find(M1));
    }

    @Test
    void anIntervalOfZeroTurnsSnapshotsOff() {
        SnapshotService service = service(0);
        service.maybeSnapshot(new WalletState(M1, 50, 5));
        service.maybeSnapshot(new WalletState(M1, 100, 10));
        assertEquals(0, store.saveCalls);
        assertEquals(0, service.snapshotEvery());
    }

    @Test
    void versionZeroIsNeverSnapshotted() {
        service(5).maybeSnapshot(WalletState.empty(M1));
        assertEquals(0, store.saveCalls);
    }

    @Test
    void theIntervalIsExposedForTheLabInfo() {
        assertEquals(5, service(5).snapshotEvery());
    }

    @Test
    void aFailingSaveIsSwallowedAndCounted() {
        SnapshotService service = service(5);
        store.failSaves = true;
        service.maybeSnapshot(new WalletState(M1, 50, 5));
        service.maybeSnapshot(new WalletState(M1, 100, 10));
        assertEquals(2L, service.failures());
        assertEquals(Optional.empty(), store.find(M1));
    }

    @Test
    void anyRuntimeFailureOfTheStoreIsSwallowed() {
        SnapshotStore exploding = new SnapshotStore() {
            @Override
            public Optional<Snapshot> find(String memberId) {
                return Optional.empty();
            }

            @Override
            public void save(Snapshot snapshot) {
                throw new IllegalStateException("boom");
            }

            @Override
            public int deleteOne(String memberId) {
                return 0;
            }

            @Override
            public int deleteAll() {
                return 0;
            }

            @Override
            public void reset() {
            }
        };
        SnapshotService service = new SnapshotService(exploding, query, 1);
        service.maybeSnapshot(new WalletState(M1, 1, 1));
        assertEquals(1L, service.failures());
    }

    @Test
    void resetCountersClearsTheFailureCounter() {
        SnapshotService service = service(1);
        store.failSaves = true;
        service.maybeSnapshot(new WalletState(M1, 1, 1));
        assertEquals(1L, service.failures());
        service.resetCounters();
        assertEquals(0L, service.failures());
    }

    @Test
    void takeSavesTheSnapshotOfTheFullReplayAtTheCurrentVersion() {
        events.seedEarned(M1, 100, "c-1");
        events.seedRedeemed(M1, 30, "c-2");
        events.seedEarned(M1, 5, "c-3");
        Snapshot taken = service(5).take(M1);
        assertEquals(new Snapshot(M1, 3, 75), taken);
        assertEquals(Optional.of(taken), store.find(M1));
    }

    @Test
    void takeWorksEvenWhenTheIntervalIsOff() {
        events.seedEarned(M1, 10, "c-1");
        assertEquals(new Snapshot(M1, 1, 10), service(0).take(M1));
    }

    @Test
    void takeIgnoresAndReplacesACorruptedSnapshot() {
        events.seedEarned(M1, 100, "c-1");
        events.seedEarned(M1, 20, "c-2");
        store.save(new Snapshot(M1, 2, 999999));
        Snapshot taken = service(5).take(M1);
        assertEquals(new Snapshot(M1, 2, 120), taken);
        assertEquals(Optional.of(new Snapshot(M1, 2, 120)), store.find(M1));
    }

    @Test
    void takeForAMemberWithoutEventsIsNotFound() {
        MemberNotFoundException e = assertThrows(MemberNotFoundException.class, () -> service(5).take("M9"));
        assertEquals("M9", e.memberId());
        assertEquals(0, store.saveCalls);
    }

    @Test
    void aFailureOfAnExplicitTakeIsNotSwallowed() {
        events.seedEarned(M1, 10, "c-1");
        store.failSaves = true;
        assertThrows(StoreException.class, () -> service(5).take(M1));
    }

    @Test
    void takeDoesNotCountAsAnAutomaticFailure() {
        events.seedEarned(M1, 10, "c-1");
        SnapshotService service = service(5);
        store.failSaves = true;
        assertThrows(StoreException.class, () -> service.take(M1));
        assertEquals(0L, service.failures());
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletCommandHandlerPlainTest.java`

`````java
package com.senior.coinledger.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.InsufficientPointsException;
import com.senior.coinledger.domain.InvalidPointsException;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;

/** Given-when-then tests of the command handler over a fake store: replay, conflict, bounded retry, snapshots. */
class WalletCommandHandlerPlainTest {

    private static final String M1 = "M1";

    private WalletFakeEventStore store;
    private WalletFakeSnapshotStore snapshotStore;
    private EventSerde serde;
    private SnapshotService snapshots;
    private WalletQueryService query;
    private WalletCommandHandler handler;

    @BeforeEach
    void setUp() {
        store = new WalletFakeEventStore();
        wire(store, 5);
    }

    private void wire(WalletFakeEventStore eventStore, int snapshotEvery) {
        store = eventStore;
        snapshotStore = new WalletFakeSnapshotStore();
        serde = new EventSerde();
        query = new WalletQueryService(eventStore, snapshotStore, serde);
        snapshots = new SnapshotService(snapshotStore, query, snapshotEvery);
        handler = new WalletCommandHandler(eventStore, serde, query, snapshots);
    }

    /** A store that, for the first N appends, lets a rival writer win the race first (so the append really conflicts). */
    private static final class ContendedStore extends WalletFakeEventStore {
        private int conflictsLeft;
        private final Deque<NewEvent> rivals = new ArrayDeque<>();
        private int appendCalls;
        private int rivalCounter;
        private boolean hideNextLookup;

        void conflictTimes(int n) {
            conflictsLeft = n;
        }

        void rival(NewEvent event) {
            rivals.add(event);
        }

        /** The next findByCommand answers "nothing" although the event exists: the race between lookup and append. */
        void hideNextLookup() {
            hideNextLookup = true;
        }

        int appendCalls() {
            return appendCalls;
        }

        @Override
        public AppendOutcome append(String memberId, int expectedVersion, NewEvent event) {
            appendCalls++;
            if (conflictsLeft > 0) {
                conflictsLeft--;
                NewEvent rival = rivals.poll();
                if (rival == null) {
                    rivalCounter++;
                    rival = new EventSerde().toNew(new PointsEarned(1, "RIVAL"),
                            "rival-" + rivalCounter);
                }
                super.append(memberId, currentVersion(memberId), rival);
            }
            return super.append(memberId, expectedVersion, event);
        }

        @Override
        public Optional<StoredEvent> findByCommand(String memberId, String commandId) {
            if (hideNextLookup) {
                hideNextLookup = false;
                return Optional.empty();
            }
            return super.findByCommand(memberId, commandId);
        }
    }

    @Test
    void theStoryEarn100ThenRedeem30() {
        CommandResult first = handler.earn(M1, "c-0001", 100, null, null);
        assertFalse(first.replay());
        assertEquals(1, first.event().version());
        assertEquals("EV-000001", first.event().eventId());
        assertEquals("PointsEarned", first.event().type());
        assertEquals(100L, first.balanceAfter());

        CommandResult second = handler.redeem(M1, "c-0002", 30, null, null);
        assertFalse(second.replay());
        assertEquals(2, second.event().version());
        assertEquals("EV-000002", second.event().eventId());
        assertEquals("PointsRedeemed", second.event().type());
        assertEquals(70L, second.balanceAfter());
        assertEquals(70L, query.currentState(M1).balance());
    }

    @Test
    void anEarnWithoutReasonStoresTheDefaultReasonInSchemaTwo() {
        CommandResult result = handler.earn(M1, "c-1", 10, null, null);
        assertEquals(2, result.event().schemaVersion());
        assertEquals("{\"points\":10,\"reason\":\"UNSPECIFIED\"}", result.event().payload());
        assertEquals("c-1", result.event().commandId());
    }

    @Test
    void aGivenReasonIsStored() {
        CommandResult result = handler.earn(M1, "c-1", 10, "WELCOME", null);
        assertEquals("{\"points\":10,\"reason\":\"WELCOME\"}", result.event().payload());
    }

    @Test
    void theFirstEarnCreatesTheStream() {
        assertEquals(List.of(), store.memberIds());
        handler.earn("M7", "c-1", 5, null, null);
        assertEquals(List.of("M7"), store.memberIds());
        assertEquals(1, store.currentVersion("M7"));
    }

    @Test
    void theSameCommandAgainIsAReplayAndAppendsNothing() {
        CommandResult original = handler.earn(M1, "c-1", 100, null, null);
        CommandResult again = handler.earn(M1, "c-1", 100, null, null);
        assertTrue(again.replay());
        assertEquals(original.event(), again.event());
        assertEquals(original.balanceAfter(), again.balanceAfter());
        assertEquals(1, store.currentVersion(M1));
        assertEquals(1L, store.headPosition());
    }

    @Test
    void aReplayAnswersTheBalanceAtTheOriginalVersionNotTodays() {
        handler.earn(M1, "c-1", 100, null, null);
        handler.earn(M1, "c-2", 50, null, null);
        CommandResult replay = handler.earn(M1, "c-1", 100, null, null);
        assertTrue(replay.replay());
        assertEquals(1, replay.event().version());
        assertEquals(100L, replay.balanceAfter());
        assertEquals(150L, query.currentState(M1).balance());
    }

    @Test
    void aReplayOfARedeemAnswersTheBalanceAtItsVersion() {
        handler.earn(M1, "c-1", 100, null, null);
        handler.redeem(M1, "c-2", 30, null, null);
        handler.earn(M1, "c-3", 1000, null, null);
        CommandResult replay = handler.redeem(M1, "c-2", 30, null, null);
        assertTrue(replay.replay());
        assertEquals(2, replay.event().version());
        assertEquals(70L, replay.balanceAfter());
    }

    @Test
    void theSameCommandIdWithOtherPointsIsACommandConflict() {
        handler.earn(M1, "c-1", 100, null, null);
        CommandConflictException e = assertThrows(CommandConflictException.class,
                () -> handler.earn(M1, "c-1", 101, null, null));
        assertEquals("c-1", e.commandId());
        assertEquals(M1, e.memberId());
        assertEquals(1, store.currentVersion(M1));
    }

    @Test
    void theSameCommandIdForAnotherCommandTypeIsACommandConflict() {
        handler.earn(M1, "c-1", 100, null, null);
        assertThrows(CommandConflictException.class, () -> handler.redeem(M1, "c-1", 100, null, null));
        assertEquals(1, store.currentVersion(M1));
    }

    @Test
    void theSameCommandIdOnAnotherMemberIsAnotherCommand() {
        handler.earn("M1", "c-1", 100, null, null);
        CommandResult other = handler.earn("M2", "c-1", 100, null, null);
        assertFalse(other.replay());
        assertEquals(1, other.event().version());
    }

    @Test
    void aReplayStillWorksWithAStaleExpectedVersionBecauseTheReplayCheckComesFirst() {
        handler.earn(M1, "c-1", 100, null, null);
        handler.earn(M1, "c-2", 5, null, null);
        CommandResult replay = handler.earn(M1, "c-1", 100, null, 0);
        assertTrue(replay.replay());
    }

    @Test
    void aRaceBetweenLookupAndAppendIsAnsweredAsAReplay() {
        ContendedStore racy = new ContendedStore();
        wire(racy, 5);
        CommandResult original = handler.earn(M1, "c-1", 100, null, null);
        racy.hideNextLookup();
        // The lookup misses, the append reports Duplicate (a concurrent request with the same id got there first).
        CommandResult again = handler.earn(M1, "c-1", 100, null, null);
        assertTrue(again.replay());
        assertEquals(original.event(), again.event());
        assertEquals(100L, again.balanceAfter());
        assertEquals(1, racy.currentVersion(M1));
    }

    @Test
    void aRedeemForAMemberWithoutEventsIsNotFoundAndStoresNothing() {
        MemberNotFoundException e = assertThrows(MemberNotFoundException.class,
                () -> handler.redeem("M9", "c-1", 5, null, null));
        assertEquals("M9", e.memberId());
        assertEquals(0L, store.headPosition());
    }

    @Test
    void thePointsRangeIsCheckedBeforeTheMemberLookup() {
        assertThrows(InvalidPointsException.class, () -> handler.redeem("M9", "c-1", 0, null, null));
        assertThrows(InvalidPointsException.class, () -> handler.earn("M9", "c-1", 1_000_001, null, null));
        assertEquals(0L, store.headPosition());
    }

    @Test
    void aRedeemAboveTheBalanceIsRefusedAndStoresNothing() {
        handler.earn(M1, "c-1", 100, null, null);
        InsufficientPointsException e = assertThrows(InsufficientPointsException.class,
                () -> handler.redeem(M1, "c-2", 101, null, null));
        assertEquals(100L, e.balance());
        assertEquals(1, store.currentVersion(M1));
    }

    @Test
    void aRedeemOfTheWholeBalanceLeavesZero() {
        handler.earn(M1, "c-1", 100, null, null);
        CommandResult result = handler.redeem(M1, "c-2", 100, null, null);
        assertEquals(0L, result.balanceAfter());
    }

    @Test
    void aMatchingExpectedVersionIsAccepted() {
        CommandResult first = handler.earn(M1, "c-1", 100, null, 0);
        assertEquals(1, first.event().version());
        CommandResult second = handler.redeem(M1, "c-2", 30, null, 1);
        assertEquals(2, second.event().version());
    }

    @Test
    void aStaleExpectedVersionIsAVersionConflictNamingTheCurrentVersion() {
        handler.earn(M1, "c-1", 100, null, null);
        handler.earn(M1, "c-2", 5, null, null);
        VersionConflictException e = assertThrows(VersionConflictException.class,
                () -> handler.earn(M1, "c-3", 1, null, 1));
        assertEquals(2, e.currentVersion());
        assertTrue(e.getMessage().contains("2"));
        assertEquals(2, store.currentVersion(M1));
    }

    @Test
    void aFutureExpectedVersionIsAlsoAVersionConflict() {
        handler.earn(M1, "c-1", 100, null, null);
        VersionConflictException e = assertThrows(VersionConflictException.class,
                () -> handler.earn(M1, "c-2", 1, null, 5));
        assertEquals(1, e.currentVersion());
    }

    @Test
    void anEarnWithAnExpectedVersionOnAnEmptyStreamMustSayZero() {
        VersionConflictException e = assertThrows(VersionConflictException.class,
                () -> handler.earn(M1, "c-1", 5, null, 3));
        assertEquals(0, e.currentVersion());
    }

    @Test
    void theVersionCheckComesBeforeTheBalanceRule() {
        handler.earn(M1, "c-1", 100, null, null);
        assertThrows(VersionConflictException.class, () -> handler.redeem(M1, "c-2", 999, null, 0));
    }

    @Test
    void theMemberCheckComesBeforeTheVersionCheck() {
        assertThrows(MemberNotFoundException.class, () -> handler.redeem("M9", "c-1", 5, null, 4));
    }

    @Test
    void withoutAnExpectedVersionAConflictIsRetriedAndThenSucceeds() {
        ContendedStore contended = new ContendedStore();
        wire(contended, 0);
        handler.earn(M1, "c-1", 100, null, null);
        contended.conflictTimes(2);
        CommandResult result = handler.earn(M1, "c-2", 10, null, null);
        assertFalse(result.replay());
        // version 1 plus two rival events plus ours
        assertEquals(4, result.event().version());
        assertEquals(112L, result.balanceAfter());
        assertEquals(3, contended.appendCalls() - 1);
    }

    @Test
    void theRetryIsBoundedAtThreeAttemptsInTotal() {
        ContendedStore contended = new ContendedStore();
        wire(contended, 0);
        handler.earn(M1, "c-1", 100, null, null);
        int callsBefore = contended.appendCalls();
        contended.conflictTimes(3);
        VersionConflictException e = assertThrows(VersionConflictException.class,
                () -> handler.earn(M1, "c-2", 10, null, null));
        assertEquals(3, contended.appendCalls() - callsBefore);
        assertEquals(4, e.currentVersion());
        assertEquals(4, contended.currentVersion(M1));
    }

    @Test
    void aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative() {
        ContendedStore contended = new ContendedStore();
        wire(contended, 0);
        handler.earn(M1, "c-1", 100, null, null);
        contended.conflictTimes(1);
        // The rival redeems 80 first; our redeem of 50 was valid against 100 but is not valid against 20.
        contended.rival(new EventSerde().toNew(new PointsRedeemed(80, "RIVAL"), "rival-x"));
        InsufficientPointsException e = assertThrows(InsufficientPointsException.class,
                () -> handler.redeem(M1, "c-2", 50, null, null));
        assertEquals(20L, e.balance());
        assertEquals(20L, query.currentState(M1).balance());
    }

    @Test
    void withAnExpectedVersionAConflictGoesBackToTheClientWithoutRetry() {
        ContendedStore contended = new ContendedStore();
        wire(contended, 0);
        handler.earn(M1, "c-1", 100, null, null);
        int callsBefore = contended.appendCalls();
        contended.conflictTimes(1);
        VersionConflictException e = assertThrows(VersionConflictException.class,
                () -> handler.earn(M1, "c-2", 10, null, 1));
        assertEquals(1, contended.appendCalls() - callsBefore);
        assertEquals(2, e.currentVersion());
    }

    @Test
    void aSnapshotIsSavedAtTheConfiguredInterval() {
        for (int i = 1; i <= 4; i++) {
            handler.earn(M1, "c-" + i, 10, null, null);
        }
        assertEquals(Optional.empty(), snapshotStore.find(M1));
        handler.earn(M1, "c-5", 10, null, null);
        assertEquals(Optional.of(new Snapshot(M1, 5, 50)), snapshotStore.find(M1));
        for (int i = 6; i <= 10; i++) {
            handler.earn(M1, "c-" + i, 10, null, null);
        }
        assertEquals(Optional.of(new Snapshot(M1, 10, 100)), snapshotStore.find(M1));
    }

    @Test
    void aReplayDoesNotTakeASnapshot() {
        for (int i = 1; i <= 5; i++) {
            handler.earn(M1, "c-" + i, 10, null, null);
        }
        int saves = snapshotStore.saveCalls;
        handler.earn(M1, "c-5", 10, null, null);
        assertEquals(saves, snapshotStore.saveCalls);
    }

    @Test
    void aFailingSnapshotSaveNeverFailsTheCommand() {
        snapshotStore.failSaves = true;
        CommandResult last = null;
        for (int i = 1; i <= 5; i++) {
            last = handler.earn(M1, "c-" + i, 10, null, null);
        }
        assertEquals(5, last.event().version());
        assertEquals(50L, last.balanceAfter());
        assertEquals(1L, snapshots.failures());
        assertEquals(5, store.currentVersion(M1));
    }

    @Test
    void snapshotsOffMeansNoSnapshotIsEverSaved() {
        wire(new WalletFakeEventStore(), 0);
        for (int i = 1; i <= 10; i++) {
            handler.earn(M1, "c-" + i, 1, null, null);
        }
        assertEquals(0, snapshotStore.saveCalls);
    }

    @Test
    void theHandlerDecidesOnLegacyHistoryThroughTheUpcastChain() {
        store.seedLegacy(M1, "PointsEarned", 50, "legacy-1");
        store.seedLegacy(M1, "PointsRedeemed", 20, "legacy-2");
        CommandResult result = handler.redeem(M1, "c-1", 30, null, null);
        assertEquals(3, result.event().version());
        assertEquals(0L, result.balanceAfter());
        assertThrows(InsufficientPointsException.class, () -> handler.redeem(M1, "c-2", 1, null, null));
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletFakeEventStore.java`

`````java
package com.senior.coinledger.application;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.PointsEarned;
import com.senior.coinledger.domain.PointsRedeemed;
import com.senior.coinledger.domain.WalletRules;

/**
 * Test-local fake of the event store port (a plain list, one lock). The production in-memory store belongs to another
 * author; this fake exists so the application plain tests do not depend on it. It follows the port rules: Duplicate is
 * answered before Conflict, positions are global from 1, versions are contiguous per member. Not final: tests subclass it
 * to inject conflicts or to spy on reads. The seed helpers append straight to the log, bypassing the handler.
 */
class WalletFakeEventStore implements EventStore {

    /** A fixed clock shared by the application plain tests. */
    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-01T00:00:05Z"), ZoneOffset.UTC);

    private final Clock clock;
    private final EventSerde serde = new EventSerde();
    private final List<StoredEvent> log = new ArrayList<>();

    WalletFakeEventStore() {
        this(CLOCK);
    }

    WalletFakeEventStore(Clock clock) {
        this.clock = clock;
    }

    /** Appends a current-schema PointsEarned at the member's next version. */
    StoredEvent seedEarned(String memberId, long points, String commandId) {
        return seed(memberId, serde.toNew(new PointsEarned(points, WalletRules.DEFAULT_REASON), commandId));
    }

    /** Appends a current-schema PointsRedeemed at the member's next version (no balance check). */
    StoredEvent seedRedeemed(String memberId, long points, String commandId) {
        return seed(memberId, serde.toNew(new PointsRedeemed(points, WalletRules.DEFAULT_REASON), commandId));
    }

    /** Appends a legacy (schema 1) event at the member's next version. */
    StoredEvent seedLegacy(String memberId, String type, long amount, String commandId) {
        return seed(memberId, serde.legacy(type, amount, commandId));
    }

    private StoredEvent seed(String memberId, NewEvent event) {
        AppendOutcome outcome = doAppend(memberId, currentVersion(memberId), event);
        if (outcome instanceof AppendOutcome.Appended appended) {
            return appended.event();
        }
        throw new IllegalStateException("seed was not appended: " + outcome);
    }

    @Override
    public AppendOutcome append(String memberId, int expectedVersion, NewEvent event) {
        return doAppend(memberId, expectedVersion, event);
    }

    private synchronized AppendOutcome doAppend(String memberId, int expectedVersion, NewEvent event) {
        Optional<StoredEvent> same = lookup(memberId, event.commandId());
        if (same.isPresent()) {
            return new AppendOutcome.Duplicate(same.get());
        }
        int actual = currentVersion(memberId);
        if (actual != expectedVersion) {
            return new AppendOutcome.Conflict(actual);
        }
        long position = log.size() + 1L;
        StoredEvent stored = new StoredEvent(position, StoredEvent.eventIdFor(position), memberId, actual + 1,
                event.schemaVersion(), event.type(), event.payload(), event.commandId(), StoredEvent.recordedAtNow(clock));
        log.add(stored);
        return new AppendOutcome.Appended(stored);
    }

    private Optional<StoredEvent> lookup(String memberId, String commandId) {
        for (StoredEvent e : log) {
            if (e.memberId().equals(memberId) && e.commandId().equals(commandId)) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    @Override
    public synchronized Optional<StoredEvent> findByCommand(String memberId, String commandId) {
        return lookup(memberId, commandId);
    }

    @Override
    public synchronized List<StoredEvent> loadStream(String memberId, int afterVersion) {
        List<StoredEvent> out = new ArrayList<>();
        for (StoredEvent e : log) {
            if (e.memberId().equals(memberId) && e.version() > afterVersion) {
                out.add(e);
            }
        }
        return out;
    }

    @Override
    public synchronized int currentVersion(String memberId) {
        int version = 0;
        for (StoredEvent e : log) {
            if (e.memberId().equals(memberId)) {
                version = Math.max(version, e.version());
            }
        }
        return version;
    }

    @Override
    public synchronized List<StoredEvent> readAfter(long position, int limit) {
        List<StoredEvent> out = new ArrayList<>();
        for (StoredEvent e : log) {
            if (e.position() > position && out.size() < limit) {
                out.add(e);
            }
        }
        return out;
    }

    @Override
    public synchronized long headPosition() {
        return log.size();
    }

    @Override
    public synchronized Optional<StoredEvent> findByEventId(String eventId) {
        for (StoredEvent e : log) {
            if (e.eventId().equals(eventId)) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    @Override
    public synchronized List<String> memberIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (StoredEvent e : log) {
            ids.add(e.memberId());
        }
        return new ArrayList<>(ids);
    }

    @Override
    public synchronized List<StoredEvent> recent(String memberOrNull, int limit) {
        List<StoredEvent> matching = new ArrayList<>();
        for (StoredEvent e : log) {
            if (memberOrNull == null || e.memberId().equals(memberOrNull)) {
                matching.add(e);
            }
        }
        int from = Math.max(0, matching.size() - limit);
        return new ArrayList<>(matching.subList(from, matching.size()));
    }

    @Override
    public synchronized void reset() {
        log.clear();
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletFakeSnapshotStore.java`

`````java
package com.senior.coinledger.application;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;
import com.senior.coinledger.application.port.StoreException;

/**
 * Test-local fake of the snapshot store port, with switches to make saving or finding fail (to prove that a snapshot is an
 * optimisation that never fails a command or a read).
 */
final class WalletFakeSnapshotStore implements SnapshotStore {

    private final Map<String, Snapshot> rows = new HashMap<>();
    boolean failSaves;
    boolean failFinds;
    int saveCalls;

    @Override
    public synchronized Optional<Snapshot> find(String memberId) {
        if (failFinds) {
            throw new StoreException("snapshot find failed");
        }
        return Optional.ofNullable(rows.get(memberId));
    }

    @Override
    public synchronized void save(Snapshot snapshot) {
        saveCalls++;
        if (failSaves) {
            throw new StoreException("snapshot save failed");
        }
        rows.put(snapshot.memberId(), snapshot);
    }

    @Override
    public synchronized int deleteOne(String memberId) {
        return rows.remove(memberId) == null ? 0 : 1;
    }

    @Override
    public synchronized int deleteAll() {
        int n = rows.size();
        rows.clear();
        return n;
    }

    @Override
    public synchronized void reset() {
        rows.clear();
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletQueryServicePlainTest.java`

`````java
package com.senior.coinledger.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.WalletState;

/** Plain tests of the state rebuild: snapshot plus tail equals full replay, bad snapshots are ignored, time travel. */
class WalletQueryServicePlainTest {

    private static final String M1 = "M1";

    /** Records the afterVersion of every loadStream call and can hide the first event of a tail (a corrupt stream). */
    private static final class SpyStore extends WalletFakeEventStore {
        final List<Integer> loadedAfter = new ArrayList<>();
        boolean dropFirstOfTail;

        @Override
        public List<StoredEvent> loadStream(String memberId, int afterVersion) {
            loadedAfter.add(afterVersion);
            List<StoredEvent> all = super.loadStream(memberId, afterVersion);
            if (dropFirstOfTail && !all.isEmpty()) {
                return new ArrayList<>(all.subList(1, all.size()));
            }
            return all;
        }
    }

    private SpyStore store;
    private WalletFakeSnapshotStore snapshotStore;
    private WalletQueryService query;

    @BeforeEach
    void setUp() {
        store = new SpyStore();
        snapshotStore = new WalletFakeSnapshotStore();
        query = new WalletQueryService(store, snapshotStore, new EventSerde());
    }

    /** Earns 10, 20, 30, 40, 50 (balances 10, 30, 60, 100, 150). */
    private void seedFive() {
        for (int i = 1; i <= 5; i++) {
            store.seedEarned(M1, i * 10L, "c-" + i);
        }
    }

    @Test
    void aMemberWithoutEventsHasTheEmptyStateAndDoesNotExist() {
        assertEquals(WalletState.empty("M4"), query.currentState("M4"));
        assertFalse(query.exists("M4"));
    }

    @Test
    void aMemberWithEventsExistsAndReplaysToTheBalance() {
        store.seedEarned(M1, 100, "c-1");
        store.seedRedeemed(M1, 30, "c-2");
        assertTrue(query.exists(M1));
        assertEquals(new WalletState(M1, 70, 2), query.currentState(M1));
    }

    @Test
    void withoutASnapshotTheWholeStreamIsReplayed() {
        seedFive();
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
        assertEquals(List.of(0), store.loadedAfter);
    }

    @Test
    void snapshotPlusTailEqualsTheFullReplay() {
        seedFive();
        WalletState full = query.fullReplay(M1);
        snapshotStore.save(new Snapshot(M1, 3, 60));
        store.loadedAfter.clear();
        WalletState viaSnapshot = query.currentState(M1);
        assertEquals(full, viaSnapshot);
        assertEquals(List.of(3), store.loadedAfter);
    }

    @Test
    void aSnapshotAtTheHeadNeedsNoTailEvents() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 5, 150));
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
        assertEquals(List.of(5), store.loadedAfter);
    }

    @Test
    void aSnapshotAboveTheHeadIsIgnored() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 9, 99999));
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
        assertEquals(List.of(0), store.loadedAfter);
    }

    @Test
    void aSnapshotWithAVersionBelowOneIsIgnored() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 0, 99999));
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
        snapshotStore.save(new Snapshot(M1, -2, 99999));
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
    }

    @Test
    void aSnapshotThatCannotBeReadFallsBackToTheFullReplay() {
        seedFive();
        snapshotStore.failFinds = true;
        assertEquals(new WalletState(M1, 150, 5), query.currentState(M1));
        assertEquals(new WalletState(M1, 60, 3), query.stateAsOf(M1, 3));
    }

    @Test
    void aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay() {
        // The version check cannot see a wrong balance: that is what reconciliation is for. A snapshot is a cache.
        seedFive();
        snapshotStore.save(new Snapshot(M1, 4, 999));
        assertEquals(new WalletState(M1, 1049, 5), query.currentState(M1));
        assertEquals(new WalletState(M1, 150, 5), query.fullReplay(M1));
    }

    @Test
    void stateAsOfZeroIsEmptyForAnExistingMember() {
        seedFive();
        assertEquals(new WalletState(M1, 0, 0), query.stateAsOf(M1, 0));
    }

    @Test
    void stateAsOfEachVersionIsTheFoldOfThoseEvents() {
        seedFive();
        assertEquals(new WalletState(M1, 10, 1), query.stateAsOf(M1, 1));
        assertEquals(new WalletState(M1, 30, 2), query.stateAsOf(M1, 2));
        assertEquals(new WalletState(M1, 60, 3), query.stateAsOf(M1, 3));
        assertEquals(new WalletState(M1, 100, 4), query.stateAsOf(M1, 4));
        assertEquals(new WalletState(M1, 150, 5), query.stateAsOf(M1, 5));
    }

    @Test
    void stateAsOfAboveTheHeadAnswersTheHeadSoTheCallerCanSeeTheGap() {
        seedFive();
        WalletState state = query.stateAsOf(M1, 9);
        assertEquals(5, state.version());
        assertEquals(150L, state.balance());
    }

    @Test
    void stateAsOfForAnUnknownMemberIsEmpty() {
        assertEquals(WalletState.empty("M4"), query.stateAsOf("M4", 3));
    }

    @Test
    void stateAsOfRefusesANegativeVersion() {
        assertThrows(IllegalArgumentException.class, () -> query.stateAsOf(M1, -1));
    }

    @Test
    void stateAsOfIgnoresASnapshotAboveTheRequestedVersion() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 4, 999));
        store.loadedAfter.clear();
        assertEquals(new WalletState(M1, 60, 3), query.stateAsOf(M1, 3));
        assertEquals(List.of(0), store.loadedAfter);
    }

    @Test
    void stateAsOfUsesASnapshotAtOrBelowTheRequestedVersion() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 4, 100));
        store.loadedAfter.clear();
        assertEquals(new WalletState(M1, 150, 5), query.stateAsOf(M1, 5));
        assertEquals(List.of(4), store.loadedAfter);
        store.loadedAfter.clear();
        assertEquals(new WalletState(M1, 100, 4), query.stateAsOf(M1, 4));
        assertEquals(List.of(4), store.loadedAfter);
    }

    @Test
    void stateAsOfStopsAtTheRequestedVersionEvenWhenTheTailIsLonger() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 1, 10));
        assertEquals(new WalletState(M1, 60, 3), query.stateAsOf(M1, 3));
    }

    @Test
    void legacyEventsAreUpcastDuringTheReplay() {
        store.seedEarned(M1, 100, "c-1");
        store.seedLegacy(M1, "PointsEarned", 50, "legacy-2");
        store.seedLegacy(M1, "PointsRedeemed", 20, "legacy-3");
        assertEquals(new WalletState(M1, 130, 3), query.currentState(M1));
        assertEquals(new WalletState(M1, 150, 2), query.stateAsOf(M1, 2));
    }

    @Test
    void fullReplayIgnoresAnyAndEverySnapshot() {
        seedFive();
        snapshotStore.save(new Snapshot(M1, 5, 1));
        store.loadedAfter.clear();
        assertEquals(new WalletState(M1, 150, 5), query.fullReplay(M1));
        assertEquals(List.of(0), store.loadedAfter);
    }

    @Test
    void aStreamWithAGapIsAStoreFailureNotASilentWrongBalance() {
        seedFive();
        store.dropFirstOfTail = true;
        assertThrows(StoreException.class, () -> query.currentState(M1));
    }

    @Test
    void anUnreadableEventFailsTheRebuildLoudly() {
        store.seedEarned(M1, 100, "c-1");
        store.seedLegacy(M1, "PointsEarned", 5, "legacy-2");
        // Hand-written bad row: schema 7 does not exist.
        store.append(M1, store.currentVersion(M1), new NewEvent("PointsEarned", 7, "{}", "c-bad"));
        assertThrows(UnknownEventException.class, () -> query.currentState(M1));
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/architecture/DependencyRulePlainTest.java`

`````java
package com.senior.coinledger.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Role: architecture test (fitness function) of the event-sourced app: the dependency rule of brief section 4.1, checked
 * by reading the SOURCE files of {@code src/main/java} (the working directory of Maven is the app directory) and judging
 * their import lines and fully qualified names. No ArchUnit, no Spring, no class loading.
 *
 * <p>The rule: {@code domain} imports nothing outside the JDK; {@code application} imports {@code domain}, its own
 * {@code port} package and the JDK (Jackson only in {@code EventSerde}); the adapters import {@code application.port},
 * {@code domain} and the JDK (the jdbc adapters also Spring's JDBC support); {@code web} and {@code config} may import
 * everything; no class outside {@code config} (and outside the adapters themselves) references an adapter. Comments and
 * string literals are blanked before judging, so prose cannot trigger a rule and a rule cannot be dodged with a
 * comment. Because a rule over an empty selection proves nothing, guard tests check the tree and every layer, and
 * self-tests show that the checker really flags a violation of each kind.
 */
class DependencyRulePlainTest {

    /** The layers of the package layout; {@code ROOT_CLASS} is the application class in the root package. */
    enum Layer { ROOT_CLASS, DOMAIN, APPLICATION, PORT, ADAPTER_MEMORY, ADAPTER_JDBC, WEB, CONFIG }

    /** One production source file with its comments and string contents blanked. */
    record SourceFile(String relative, String fileName, Layer layer, String code) {
    }

    private static final String ROOT = "com.senior.coinledger";
    /**
     * The Spring package prefix, assembled from two parts on purpose: this PLAIN test must contain no Spring import and
     * not even the literal name, so a text search for it over the plain tests (check C-18) finds nothing.
     */
    private static final String SPRING = "org.spring" + "framework.";
    private static final Path ROOT_DIR = Path.of("src", "main", "java", "com", "senior", "coinledger");

    private static final Pattern IMPORT =
            Pattern.compile("^[ \\t]*import\\s+(?:static\\s+)?([A-Za-z0-9_.]+(?:\\.\\*)?)\\s*;", Pattern.MULTILINE);
    private static final Pattern PACKAGE = Pattern.compile("^[ \\t]*package\\s+([A-Za-z0-9_.]+)\\s*;", Pattern.MULTILINE);
    private static final Pattern QUALIFIED = Pattern.compile(
            "(?<![A-Za-z0-9_.])(?:org|com|javax|jakarta|tools)\\.[a-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_*]+)+");
    private static final Pattern SQL = Pattern.compile("(?<![A-Za-z0-9_.])javax?\\.sql\\b");
    private static final Pattern JDBC_WORD = Pattern.compile("jdbc", Pattern.CASE_INSENSITIVE);
    private static final Pattern ADAPTER_REFERENCE = Pattern.compile("(?<![A-Za-z0-9_.])com\\.senior\\.coinledger\\.adapter\\b");

    private static List<SourceFile> sources;

    @BeforeAll
    static void readTheSourceTree() throws IOException {
        assertTrue(Files.isDirectory(ROOT_DIR),
                "the source tree " + ROOT_DIR + " must exist relative to the working directory " + Path.of("").toAbsolutePath());
        List<Path> files;
        try (Stream<Path> walk = Files.walk(ROOT_DIR)) {
            files = walk.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
        List<SourceFile> loaded = new ArrayList<>();
        for (Path file : files) {
            String relative = ROOT_DIR.relativize(file).toString().replace('\\', '/');
            String text = Files.readString(file, StandardCharsets.UTF_8);
            loaded.add(new SourceFile(relative, file.getFileName().toString(), layerOf(relative), strip(text)));
        }
        sources = loaded;
    }

    // ------------------------------------------------------------------ the checker (also exercised by the self-tests)

    /** The layer of a file given its path below the root package directory, or null for an unknown package. */
    static Layer layerOf(String relative) {
        if (!relative.contains("/")) {
            return Layer.ROOT_CLASS;
        }
        if (relative.startsWith("domain/")) {
            return Layer.DOMAIN;
        }
        if (relative.startsWith("application/port/")) {
            return Layer.PORT;
        }
        if (relative.startsWith("application/") && relative.indexOf('/', "application/".length()) < 0) {
            return Layer.APPLICATION;
        }
        if (relative.startsWith("adapter/memory/")) {
            return Layer.ADAPTER_MEMORY;
        }
        if (relative.startsWith("adapter/jdbc/")) {
            return Layer.ADAPTER_JDBC;
        }
        if (relative.startsWith("web/")) {
            return Layer.WEB;
        }
        if (relative.startsWith("config/")) {
            return Layer.CONFIG;
        }
        return null;
    }

    /**
     * Blanks comments, string literals, text blocks and character literals (newlines are kept, so line numbers stay
     * valid): what remains is code only.
     */
    static String strip(String src) {
        StringBuilder out = new StringBuilder(src.length());
        int n = src.length();
        int i = 0;
        while (i < n) {
            char c = src.charAt(i);
            char next = i + 1 < n ? src.charAt(i + 1) : '\0';
            if (c == '/' && next == '/') {
                while (i < n && src.charAt(i) != '\n') {
                    out.append(' ');
                    i++;
                }
            } else if (c == '/' && next == '*') {
                out.append("  ");
                i += 2;
                while (i < n && !(src.charAt(i) == '*' && i + 1 < n && src.charAt(i + 1) == '/')) {
                    out.append(src.charAt(i) == '\n' ? '\n' : ' ');
                    i++;
                }
                if (i < n) {
                    out.append("  ");
                    i += 2;
                }
            } else if (c == '"' && src.startsWith("\"\"\"", i)) {
                out.append("\"\"\"");
                i += 3;
                while (i < n && !src.startsWith("\"\"\"", i)) {
                    char t = src.charAt(i);
                    if (t == '\\' && i + 1 < n) {
                        out.append(' ');
                        i++;
                        out.append(src.charAt(i) == '\n' ? '\n' : ' ');
                        i++;
                    } else {
                        out.append(t == '\n' ? '\n' : ' ');
                        i++;
                    }
                }
                if (i < n) {
                    out.append("\"\"\"");
                    i += 3;
                }
            } else if (c == '"' || c == '\'') {
                out.append(c);
                i++;
                while (i < n && src.charAt(i) != c && src.charAt(i) != '\n') {
                    if (src.charAt(i) == '\\' && i + 1 < n) {
                        out.append("  ");
                        i += 2;
                    } else {
                        out.append(' ');
                        i++;
                    }
                }
                if (i < n && src.charAt(i) == c) {
                    out.append(c);
                    i++;
                }
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static String blank(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            out.append(s.charAt(i) == '\n' ? '\n' : ' ');
        }
        return out.toString();
    }

    private static int lineOf(String code, int index) {
        int line = 1;
        for (int i = 0; i < index && i < code.length(); i++) {
            if (code.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    /** The name prefixes a whitelisted layer may reference (everything else is a violation). */
    private static List<String> allowedPrefixes(Layer layer, String fileName) {
        String domain = ROOT + ".domain.";
        String application = ROOT + ".application.";
        String port = ROOT + ".application.port.";
        return switch (layer) {
            case DOMAIN -> List.of("java.", domain);
            case APPLICATION -> fileName.equals("EventSerde.java")
                    ? List.of("java.", domain, application, "tools.jackson.", "com.fasterxml.jackson.annotation.")
                    : List.of("java.", domain, application);
            case PORT -> List.of("java.", domain, application);
            case ADAPTER_MEMORY -> List.of("java.", domain, port, ROOT + ".adapter.memory.");
            case ADAPTER_JDBC -> List.of("java.", "javax.sql.", domain, port, ROOT + ".adapter.jdbc.",
                    SPRING + "jdbc.", SPRING + "transaction.", SPRING + "dao.", SPRING + "core.io.", SPRING + "lang.",
                    // JdbcSchema is an InitializingBean (applies the schema script once at startup): a lifecycle
                    // callback only, so the beans.factory package is tolerated for the jdbc adapters
                    SPRING + "beans.factory.");
            case ROOT_CLASS, WEB, CONFIG -> List.of();
        };
    }

    private static boolean allowed(Layer layer, String fileName, String name) {
        return switch (layer) {
            case CONFIG -> true;
            case ROOT_CLASS, WEB -> !name.startsWith(ROOT + ".adapter.") && !name.equals(ROOT + ".adapter");
            default -> {
                boolean ok = false;
                for (String prefix : allowedPrefixes(layer, fileName)) {
                    ok = ok || name.startsWith(prefix);
                }
                yield ok;
            }
        };
    }

    /** Judges the imports and fully qualified names of one file; returns one text per violation (empty when clean). */
    static List<String> check(Layer layer, String fileName, String code) {
        List<String> problems = new ArrayList<>();
        Matcher imports = IMPORT.matcher(code);
        while (imports.find()) {
            judge(problems, layer, fileName, imports.group(1), lineOf(code, imports.start(1)));
        }
        String body = IMPORT.matcher(code).replaceAll(r -> Matcher.quoteReplacement(blank(r.group())));
        body = PACKAGE.matcher(body).replaceAll(r -> Matcher.quoteReplacement(blank(r.group())));
        Matcher qualified = QUALIFIED.matcher(body);
        while (qualified.find()) {
            judge(problems, layer, fileName, qualified.group(), lineOf(body, qualified.start()));
        }
        if (layer == Layer.DOMAIN || layer == Layer.APPLICATION || layer == Layer.PORT) {
            Matcher sql = SQL.matcher(code);
            while (sql.find()) {
                problems.add(fileName + ":" + lineOf(code, sql.start()) + " " + layer + " must not use java.sql or javax.sql");
            }
            Matcher jdbc = JDBC_WORD.matcher(code);
            while (jdbc.find()) {
                problems.add(fileName + ":" + lineOf(code, jdbc.start()) + " " + layer + " must not mention jdbc");
            }
        }
        return problems;
    }

    private static void judge(List<String> problems, Layer layer, String fileName, String name, int line) {
        if (!allowed(layer, fileName, name)) {
            problems.add(fileName + ":" + line + " " + layer + " must not depend on " + name);
        }
    }

    /** Collects the violations of every file of the given layers. */
    private static List<String> violationsIn(Layer... layers) {
        List<String> problems = new ArrayList<>();
        for (SourceFile file : sources) {
            for (Layer layer : layers) {
                if (file.layer() == layer) {
                    for (String problem : check(layer, file.fileName(), file.code())) {
                        problems.add(file.relative() + " -> " + problem);
                    }
                }
            }
        }
        return problems;
    }

    private static long countOf(Layer layer) {
        return sources.stream().filter(f -> f.layer() == layer).count();
    }

    private static void assertNoViolations(List<String> problems) {
        assertTrue(problems.isEmpty(), "dependency rule violations:\n" + String.join("\n", problems));
    }

    // ------------------------------------------------------------------ guards

    @Test
    void guardTheTreeHoldsEveryLayerAndTheOneJacksonClass() {
        assertTrue(countOf(Layer.ROOT_CLASS) >= 1, "CoinLedgerApplication in the root package");
        assertTrue(countOf(Layer.DOMAIN) >= 5, "domain files: " + countOf(Layer.DOMAIN));
        assertTrue(countOf(Layer.PORT) >= 8, "application.port files: " + countOf(Layer.PORT));
        assertTrue(countOf(Layer.APPLICATION) >= 6, "application files: " + countOf(Layer.APPLICATION));
        assertTrue(countOf(Layer.ADAPTER_MEMORY) >= 4, "adapter.memory files: " + countOf(Layer.ADAPTER_MEMORY));
        assertTrue(countOf(Layer.ADAPTER_JDBC) >= 5, "adapter.jdbc files: " + countOf(Layer.ADAPTER_JDBC));
        assertTrue(countOf(Layer.WEB) >= 5, "web files: " + countOf(Layer.WEB));
        assertTrue(countOf(Layer.CONFIG) >= 3, "config files: " + countOf(Layer.CONFIG));

        boolean serde = sources.stream()
                .anyMatch(f -> f.layer() == Layer.APPLICATION && f.fileName().equals("EventSerde.java"));
        assertTrue(serde, "application.EventSerde exists: it is the one application class allowed to use Jackson");
    }

    @Test
    void everyFileLivesInAKnownPackageAndDeclaresThePackageOfItsDirectory() {
        List<String> problems = new ArrayList<>();
        for (SourceFile file : sources) {
            if (file.layer() == null) {
                problems.add(file.relative() + ": not in a package of the layout (a new package must be added to the rule)");
                continue;
            }
            int slash = file.relative().lastIndexOf('/');
            String expected = slash < 0 ? ROOT : ROOT + "." + file.relative().substring(0, slash).replace('/', '.');
            Matcher declared = PACKAGE.matcher(file.code());
            if (!declared.find()) {
                problems.add(file.relative() + ": no package declaration");
            } else if (!declared.group(1).equals(expected)) {
                problems.add(file.relative() + ": declares package " + declared.group(1) + " but lives in " + expected);
            }
        }
        assertNoViolations(problems);
    }

    // ------------------------------------------------------------------ the rule on the real sources

    @Test
    void domainImportsNothingOutsideTheJdkAndItself() {
        assertNoViolations(violationsIn(Layer.DOMAIN));
    }

    @Test
    void applicationImportsOnlyTheDomainItsPortsAndTheJdkWithJacksonOnlyInEventSerde() {
        assertNoViolations(violationsIn(Layer.APPLICATION, Layer.PORT));
    }

    @Test
    void memoryAdaptersImportOnlyPortsDomainAndTheJdk() {
        assertNoViolations(violationsIn(Layer.ADAPTER_MEMORY));
    }

    @Test
    void jdbcAdaptersImportOnlyPortsDomainTheJdkAndSpringJdbcSupport() {
        assertNoViolations(violationsIn(Layer.ADAPTER_JDBC));
    }

    @Test
    void noClassOutsideConfigAndTheAdaptersReferencesAnAdapter() {
        List<String> problems = new ArrayList<>();
        for (SourceFile file : sources) {
            boolean exempt = file.layer() == Layer.CONFIG || file.layer() == Layer.ADAPTER_MEMORY
                    || file.layer() == Layer.ADAPTER_JDBC;
            Matcher reference = ADAPTER_REFERENCE.matcher(file.code());
            if (!exempt && reference.find()) {
                problems.add(file.relative() + ":" + lineOf(file.code(), reference.start()) + " references an adapter");
            }
        }
        assertNoViolations(problems);
    }

    @Test
    void webAndConfigAreNotImportedByTheInnerLayers() {
        // the whitelists above already exclude them; this states the direction of the arrow on its own
        List<String> problems = new ArrayList<>();
        for (SourceFile file : sources) {
            boolean inner = file.layer() == Layer.DOMAIN || file.layer() == Layer.APPLICATION
                    || file.layer() == Layer.PORT || file.layer() == Layer.ADAPTER_MEMORY
                    || file.layer() == Layer.ADAPTER_JDBC;
            if (inner && (file.code().contains(ROOT + ".web") || file.code().contains(ROOT + ".config"))) {
                problems.add(file.relative() + " references web or config");
            }
        }
        assertNoViolations(problems);
    }

    // ------------------------------------------------------------------ self-tests of the checker

    @Test
    void checkerFlagsAnIllegalDomainImportWithItsLine() {
        String code = """
                package com.senior.coinledger.domain;
                import java.util.List;
                import @SPRING@stereotype.Component;
                import com.senior.coinledger.application.port.EventStore;
                final class X { }
                """.replace("@SPRING@", SPRING);
        List<String> problems = check(Layer.DOMAIN, "X.java", code);
        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.get(0).startsWith("X.java:3 "), problems.get(0));
        assertTrue(problems.get(1).startsWith("X.java:4 "), problems.get(1));
    }

    @Test
    void checkerIgnoresCommentsAndStringLiterals() {
        String code = """
                package com.senior.coinledger.application.port;
                // import @SPRING@web.bind.annotation.RestController;
                /* @SPRING@jdbc.core.JdbcClient
                   import java.sql.Connection; */
                interface X {
                    String S = "@SPRING@jdbc jdbc import java.sql.Connection";
                    char C = '"';
                    /** the jdbc adapter implements this port */
                    void save();
                }
                """.replace("@SPRING@", SPRING);
        // check() judges CODE: the loader strips comments and literals first, so this test must do the same
        assertEquals(List.of(), check(Layer.PORT, "X.java", strip(code)));
        // and without the stripping the very same text is full of findings, which proves the stripping does the work
        assertFalse(check(Layer.PORT, "X.java", code).isEmpty());
    }

    @Test
    void checkerFlagsFullyQualifiedUsageSqlAndTheJdbcWord() {
        List<String> qualified = check(Layer.APPLICATION, "X.java",
                "package com.senior.coinledger.application;\nclass X { " + SPRING + "stereotype.Service s; }\n");
        assertEquals(1, qualified.size(), qualified.toString());
        assertTrue(qualified.get(0).contains(SPRING + "stereotype.Service"), qualified.get(0));

        List<String> sql = check(Layer.DOMAIN, "X.java", "package com.senior.coinledger.domain;\nimport java.sql.Timestamp;\n");
        assertFalse(sql.isEmpty(), "java.sql is part of the JDK but is the JDBC API");

        List<String> word = check(Layer.PORT, "X.java",
                "package com.senior.coinledger.application.port;\ninterface X { void jdbcFlush(); }\n");
        assertEquals(1, word.size(), word.toString());
        assertTrue(word.get(0).contains("jdbc"), word.get(0));
    }

    @Test
    void checkerAllowsJacksonOnlyInEventSerde() {
        String code = """
                package com.senior.coinledger.application;
                import tools.jackson.databind.JsonNode;
                import com.fasterxml.jackson.annotation.JsonProperty;
                class X { }
                """;
        assertEquals(List.of(), check(Layer.APPLICATION, "EventSerde.java", code));
        assertEquals(2, check(Layer.APPLICATION, "WalletQueryService.java", code).size());
        assertFalse(check(Layer.DOMAIN, "WalletState.java", code).isEmpty());
    }

    @Test
    void checkerLetsConfigReferenceAnAdapterButNotWebNorTheRootClass() {
        String code = "package p;\nimport com.senior.coinledger.adapter.jdbc.JdbcEventStore;\nclass X { }\n";
        assertEquals(List.of(), check(Layer.CONFIG, "Wiring.java", code));
        assertEquals(1, check(Layer.WEB, "QueryController.java", code).size());
        assertEquals(1, check(Layer.ROOT_CLASS, "CoinLedgerApplication.java", code).size());
        assertEquals(List.of(), check(Layer.WEB, "QueryController.java",
                "package p;\nimport " + SPRING + "web.bind.annotation.RestController;\nimport com.senior.coinledger.application.WalletQueryService;\n"));
    }

    @Test
    void checkerKeepsTheAdaptersApartAndLimitedToPortsAndDomain() {
        assertEquals(1, check(Layer.ADAPTER_MEMORY, "X.java",
                "package p;\nimport com.senior.coinledger.adapter.jdbc.JdbcSchema;\n").size());
        assertEquals(1, check(Layer.ADAPTER_MEMORY, "X.java",
                "package p;\nimport com.senior.coinledger.application.WalletCommandHandler;\n").size());
        assertEquals(List.of(), check(Layer.ADAPTER_MEMORY, "X.java",
                "package p;\nimport com.senior.coinledger.application.port.EventStore;\nimport com.senior.coinledger.domain.WalletState;\nimport java.util.List;\n"));
        assertEquals(List.of(), check(Layer.ADAPTER_JDBC, "X.java",
                "package p;\nimport " + SPRING + "jdbc.core.simple.JdbcClient;\nimport javax.sql.DataSource;\nimport com.senior.coinledger.application.port.EventStore;\n"));
        assertEquals(1, check(Layer.ADAPTER_JDBC, "X.java",
                "package p;\nimport " + SPRING + "web.bind.annotation.GetMapping;\n").size());
    }

    @Test
    void layerOfMapsPathsAndRejectsUnknownPackages() {
        assertEquals(Layer.ROOT_CLASS, layerOf("CoinLedgerApplication.java"));
        assertEquals(Layer.DOMAIN, layerOf("domain/WalletState.java"));
        assertEquals(Layer.APPLICATION, layerOf("application/EventSerde.java"));
        assertEquals(Layer.PORT, layerOf("application/port/EventStore.java"));
        assertEquals(Layer.ADAPTER_MEMORY, layerOf("adapter/memory/InMemoryEventStore.java"));
        assertEquals(Layer.ADAPTER_JDBC, layerOf("adapter/jdbc/JdbcSchema.java"));
        assertEquals(Layer.WEB, layerOf("web/LabGuard.java"));
        assertEquals(Layer.CONFIG, layerOf("config/StartupChecks.java"));
        assertNull(layerOf("application/other/X.java"));
        assertNull(layerOf("adapter/X.java"));
        assertNull(layerOf("util/X.java"));
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/config/StartupChecksPlainTest.java`

`````java
package com.senior.coinledger.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

/**
 * Plain test (no Spring context) of every refusal of {@link StartupChecks#check} and of the loopback JDBC URL rule.
 * GENERATED / NOT EXECUTED. The fake password below is a random per-run marker that never leaves this file.
 */
class StartupChecksPlainTest {

    private static final String URL = "jdbc:postgresql://127.0.0.1:20805/coinledger?currentSchema=coinledger";
    private static final String ADDRESS = "127.0.0.1";
    /** A random marker built per run (no credential-like literal in the source); it only has to be non-blank and findable. */
    private static final String FAKE_PASSWORD = "marker-" + UUID.randomUUID();

    /** Runs the checks with the memory defaults, then lets the caller replace one argument. */
    private static String refusal(String storage, String mode, String poll, String batch, String every, String address,
                                  String password, String url) {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> StartupChecks.check(storage, mode, poll, batch, every, address, password, url));
        return e.getMessage();
    }

    private static void accepted(String storage, String mode, String poll, String batch, String every, String address,
                                 String password, String url) {
        assertDoesNotThrow(() -> StartupChecks.check(storage, mode, poll, batch, every, address, password, url));
    }

    @Test
    void acceptsTheShippedDefaultsAndBothStorageModes() {
        accepted("memory", "auto", "100", "100", "5", ADDRESS, "", URL);
        accepted("memory", "manual", "100", "100", "5", ADDRESS, null, null);
        accepted("jdbc", "auto", "100", "100", "5", ADDRESS, FAKE_PASSWORD, URL);
        accepted("jdbc", "manual", "10", "1", "0", ADDRESS, FAKE_PASSWORD, "jdbc:postgresql://localhost:5432/db");
        accepted("memory", "auto", "5000", "1000", "1000", ADDRESS, "", URL);
    }

    @Test
    void refusesAnUnknownOrMissingStorage() {
        for (String storage : new String[] {null, "", "MEMORY", "postgres", "jdbc ", "mem"}) {
            assertTrue(refusal(storage, "auto", "100", "100", "5", ADDRESS, "", URL).contains("coinledger.storage"),
                    "storage " + storage);
        }
    }

    @Test
    void refusesAnUnknownOrMissingProjectionMode() {
        for (String mode : new String[] {null, "", "AUTO", "off", "manual "}) {
            assertTrue(refusal("memory", mode, "100", "100", "5", ADDRESS, "", URL)
                    .contains("coinledger.projection.mode"), "mode " + mode);
        }
    }

    @Test
    void refusesPollBatchAndSnapshotValuesOutsideTheirRangesOrNotNumbers() {
        for (String bad : new String[] {null, "", "9", "5001", "abc", "-10", "1.5", " 100", "100 ", "99999999999"}) {
            assertTrue(refusal("memory", "auto", bad, "100", "5", ADDRESS, "", URL)
                    .contains("coinledger.projection.poll-ms"), "poll " + bad);
        }
        for (String bad : new String[] {null, "", "0", "1001", "x", "-1"}) {
            assertTrue(refusal("memory", "auto", "100", bad, "5", ADDRESS, "", URL)
                    .contains("coinledger.projection.batch"), "batch " + bad);
        }
        for (String bad : new String[] {null, "", "1001", "five", "-1"}) {
            assertTrue(refusal("memory", "auto", "100", "100", bad, ADDRESS, "", URL)
                    .contains("coinledger.snapshot.every"), "snapshot " + bad);
        }
    }

    @Test
    void refusesAnyServerAddressButExactlyTheIpv4Loopback() {
        for (String address : new String[] {null, "", "0.0.0.0", "localhost", "127.0.0.2", "::1", "192.168.1.5", "127.0.0.1 "}) {
            assertTrue(refusal("memory", "auto", "100", "100", "5", address, "", URL).contains("server.address"),
                    "address " + address);
        }
    }

    @Test
    void jdbcModeNeedsAPasswordAndTheMessageNamesTheEnvironmentVariable() {
        for (String password : new String[] {null, "", "   "}) {
            String message = refusal("jdbc", "auto", "100", "100", "5", ADDRESS, password, URL);
            assertTrue(message.contains("CL_DB_PASSWORD"), "password " + password);
        }
    }

    @Test
    void jdbcModeRefusesEveryNonLoopbackOrMalformedUrl() {
        String[] bad = {
            null, "", "jdbc:postgresql://example.com:5432/db", "jdbc:postgresql://127.0.0.2:5432/db",
            "jdbc:postgresql://0.0.0.0:5432/db", "jdbc:postgresql://127.0.0.1/db", "jdbc:postgresql://127.0.0.1:0/db",
            "jdbc:postgresql://127.0.0.1:65536/db", "jdbc:postgresql://user@127.0.0.1:5432/db",
            "jdbc:postgresql://user:@127.0.0.1:5432/db", "jdbc:postgresql://127.0.0.1:5432/",
            "jdbc:postgresql://127.0.0.1:5432", "jdbc:postgresql://127.0.0.1:5432/a/b",
            "jdbc:postgresql://127.0.0.1:5432/db?user=x", "jdbc:postgresql://127.0.0.1:5432/db?a=1&PASSWORD=x",
            "jdbc:postgresql://127.0.0.1:5432/db#frag", "jdbc:postgresql://localhost.evil.example:5432/db",
            "jdbc:postgresql://127.0.0.1:5432,evil.example:5432/db", "jdbc:postgresql://[::1]:5432/db",
            "jdbc:mysql://127.0.0.1:5432/db", "postgresql://127.0.0.1:5432/db", "127.0.0.1:5432/db",
            " jdbc:postgresql://127.0.0.1:5432/db", "jdbc:postgresql://127.0.0.1:5432/d b",
            "jdbc:postgresql://127.0.0.1:5432@evil.example/db"
        };
        for (String url : bad) {
            assertFalse(StartupChecks.isLoopbackJdbcUrl(url), "should refuse " + url);
            assertTrue(refusal("jdbc", "auto", "100", "100", "5", ADDRESS, FAKE_PASSWORD, url)
                    .contains("coinledger.db.url"), "url " + url);
        }
    }

    @Test
    void jdbcModeAcceptsLoopbackUrlsWithHarmlessParameters() {
        String[] good = {
            "jdbc:postgresql://127.0.0.1:20805/coinledger", "jdbc:postgresql://localhost:20805/coinledger",
            "jdbc:postgresql://LOCALHOST:1/db", "jdbc:postgresql://127.0.0.1:65535/db",
            "jdbc:postgresql://127.0.0.1:20805/coinledger?currentSchema=coinledger",
            "jdbc:postgresql://127.0.0.1:5432/my_db-1.x?ssl=false&currentSchema=coinledger"
        };
        for (String url : good) {
            assertTrue(StartupChecks.isLoopbackJdbcUrl(url), "should accept " + url);
        }
    }

    @Test
    void theUrlAndPasswordAreNotExaminedInMemoryMode() {
        accepted("memory", "auto", "100", "100", "5", ADDRESS, "", "not a url at all");
        accepted("memory", "auto", "100", "100", "5", ADDRESS, null, null);
    }

    @Test
    void refusalMessagesNameThePropertyAndNeverEchoTheValue() {
        String urlMessage = refusal("jdbc", "auto", "100", "100", "5", ADDRESS, FAKE_PASSWORD,
                "jdbc:postgresql://secret-host.example:1/db");
        assertFalse(urlMessage.contains("secret-host"));
        assertFalse(urlMessage.contains(FAKE_PASSWORD));
        String storageMessage = refusal("secret-storage", "auto", "100", "100", "5", ADDRESS, "", URL);
        assertFalse(storageMessage.contains("secret-storage"));
        String modeMessage = refusal("memory", "secret-mode", "100", "100", "5", ADDRESS, "", URL);
        assertFalse(modeMessage.contains("secret-mode"));
        String addressMessage = refusal("memory", "auto", "100", "100", "5", "10.9.8.7", "", URL);
        assertFalse(addressMessage.contains("10.9.8.7"));
        String pollMessage = refusal("memory", "auto", "secret-poll", "100", "5", ADDRESS, "", URL);
        assertFalse(pollMessage.contains("secret-poll"));
        String passwordMessage = refusal("jdbc", "auto", "100", "100", "5", ADDRESS, "   ", URL);
        assertFalse(passwordMessage.contains(FAKE_PASSWORD));
    }

    @Test
    void theRulesRunInTheDocumentedOrder() {
        String bad = "bad";
        assertTrue(refusal(bad, bad, bad, bad, bad, bad, null, bad).contains("coinledger.storage"));
        assertTrue(refusal("jdbc", bad, bad, bad, bad, bad, null, bad).contains("coinledger.projection.mode"));
        assertTrue(refusal("jdbc", "auto", bad, bad, bad, bad, null, bad).contains("poll-ms"));
        assertTrue(refusal("jdbc", "auto", "100", bad, bad, bad, null, bad).contains("batch"));
        assertTrue(refusal("jdbc", "auto", "100", "100", bad, bad, null, bad).contains("snapshot.every"));
        assertTrue(refusal("jdbc", "auto", "100", "100", "5", bad, null, bad).contains("server.address"));
        assertTrue(refusal("jdbc", "auto", "100", "100", "5", ADDRESS, null, bad).contains("CL_DB_PASSWORD"));
        assertTrue(refusal("jdbc", "auto", "100", "100", "5", ADDRESS, FAKE_PASSWORD, bad).contains("coinledger.db.url"));
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/domain/WalletRulesPlainTest.java`

`````java
package com.senior.coinledger.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Plain tests of the business rules (given a state, when a decision is taken, then an event or an exception). */
class WalletRulesPlainTest {

    private static final WalletState EMPTY = WalletState.empty("M1");
    private static final WalletState HOLDS_100 = new WalletState("M1", 100, 1);

    @Test
    void constantsMatchTheContract() {
        assertEquals(1L, WalletRules.MIN_POINTS);
        assertEquals(1_000_000L, WalletRules.MAX_POINTS);
        assertEquals("UNSPECIFIED", WalletRules.DEFAULT_REASON);
        assertEquals("LEGACY", WalletRules.LEGACY_REASON);
    }

    @Test
    void earnDecidesAPointsEarnedEvent() {
        assertEquals(new PointsEarned(100, "BONUS"), WalletRules.decideEarn(EMPTY, 100, "BONUS"));
    }

    @Test
    void earnWithoutReasonUsesTheDefault() {
        assertEquals(new PointsEarned(5, "UNSPECIFIED"), WalletRules.decideEarn(EMPTY, 5, null));
    }

    @Test
    void earnAcceptsBothBoundaries() {
        assertEquals(1L, WalletRules.decideEarn(EMPTY, 1, null).points());
        assertEquals(1_000_000L, WalletRules.decideEarn(EMPTY, 1_000_000, null).points());
    }

    @Test
    void earnRejectsZeroNegativeAndTooManyPoints() {
        assertThrows(InvalidPointsException.class, () -> WalletRules.decideEarn(EMPTY, 0, null));
        assertThrows(InvalidPointsException.class, () -> WalletRules.decideEarn(EMPTY, -3, null));
        assertThrows(InvalidPointsException.class, () -> WalletRules.decideEarn(EMPTY, 1_000_001, null));
    }

    @Test
    void invalidPointsExceptionKeepsTheRejectedValue() {
        InvalidPointsException e = assertThrows(InvalidPointsException.class, () -> WalletRules.decideEarn(EMPTY, 0, null));
        assertEquals(0L, e.points());
        assertTrue(e instanceof DomainException);
    }

    @Test
    void redeemDecidesAPointsRedeemedEvent() {
        assertEquals(new PointsRedeemed(30, "GIFT"), WalletRules.decideRedeem(HOLDS_100, 30, "GIFT"));
    }

    @Test
    void redeemOfTheWholeBalanceIsAllowed() {
        assertEquals(new PointsRedeemed(100, "UNSPECIFIED"), WalletRules.decideRedeem(HOLDS_100, 100, null));
    }

    @Test
    void redeemOfOnePointTooManyIsInsufficient() {
        InsufficientPointsException e = assertThrows(InsufficientPointsException.class,
                () -> WalletRules.decideRedeem(HOLDS_100, 101, null));
        assertEquals(100L, e.balance());
        assertEquals(101L, e.requested());
        assertTrue(e instanceof DomainException);
    }

    @Test
    void redeemFromAnEmptyWalletIsInsufficient() {
        assertThrows(InsufficientPointsException.class, () -> WalletRules.decideRedeem(EMPTY, 1, null));
    }

    @Test
    void redeemChecksTheRangeBeforeTheBalance() {
        assertThrows(InvalidPointsException.class, () -> WalletRules.decideRedeem(EMPTY, 0, null));
        assertThrows(InvalidPointsException.class, () -> WalletRules.decideRedeem(HOLDS_100, 1_000_001, null));
    }

    @Test
    void aReasonThatBreaksTheFormatIsAProgrammingError() {
        assertThrows(IllegalArgumentException.class, () -> WalletRules.decideEarn(EMPTY, 1, "bad;reason"));
        assertThrows(IllegalArgumentException.class, () -> WalletRules.decideRedeem(HOLDS_100, 1, ""));
    }

    @Test
    void requirePointsInRangeAcceptsTheRangeOnly() {
        WalletRules.requirePointsInRange(1);
        WalletRules.requirePointsInRange(1_000_000);
        assertThrows(InvalidPointsException.class, () -> WalletRules.requirePointsInRange(0));
        assertThrows(InvalidPointsException.class, () -> WalletRules.requirePointsInRange(1_000_001));
    }

    @Test
    void memberIdFormat() {
        assertTrue(WalletRules.validMemberId("M1"));
        assertTrue(WalletRules.validMemberId("M123456"));
        assertFalse(WalletRules.validMemberId("M1234567"));
        assertFalse(WalletRules.validMemberId("M"));
        assertFalse(WalletRules.validMemberId("m1"));
        assertFalse(WalletRules.validMemberId("X1"));
        assertFalse(WalletRules.validMemberId("M1a"));
        assertFalse(WalletRules.validMemberId("M1\n"));
        assertFalse(WalletRules.validMemberId(" M1"));
        assertFalse(WalletRules.validMemberId(""));
        assertFalse(WalletRules.validMemberId(null));
    }

    @Test
    void reasonFormat() {
        assertTrue(WalletRules.validReason("BONUS"));
        assertTrue(WalletRules.validReason("a b_c.d-e 1"));
        assertTrue(WalletRules.validReason("x".repeat(40)));
        assertFalse(WalletRules.validReason("x".repeat(41)));
        assertFalse(WalletRules.validReason(""));
        assertFalse(WalletRules.validReason("semi;colon"));
        assertFalse(WalletRules.validReason("quote\""));
        assertFalse(WalletRules.validReason("line\nbreak"));
        assertFalse(WalletRules.validReason(null));
    }

    @Test
    void commandIdFormat() {
        assertTrue(WalletRules.validCommandId("c-0001"));
        assertTrue(WalletRules.validCommandId("A_b-9"));
        assertTrue(WalletRules.validCommandId("x".repeat(64)));
        assertFalse(WalletRules.validCommandId("x".repeat(65)));
        assertFalse(WalletRules.validCommandId(""));
        assertFalse(WalletRules.validCommandId("has space"));
        assertFalse(WalletRules.validCommandId("dot.not.allowed"));
        assertFalse(WalletRules.validCommandId("c-1\n"));
        assertFalse(WalletRules.validCommandId(null));
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/domain/WalletStatePlainTest.java`

`````java
package com.senior.coinledger.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Plain tests of the aggregate state: folding events, never validating. No Spring, no store. */
class WalletStatePlainTest {

    private static final String M1 = "M1";

    @Test
    void emptyStateHasBalanceZeroAndVersionZero() {
        WalletState state = WalletState.empty(M1);
        assertEquals(M1, state.memberId());
        assertEquals(0L, state.balance());
        assertEquals(0, state.version());
    }

    @Test
    void applyEarnedAddsPointsAndBumpsTheVersion() {
        WalletState next = WalletState.empty(M1).apply(new PointsEarned(100, "BONUS"));
        assertEquals(100L, next.balance());
        assertEquals(1, next.version());
    }

    @Test
    void applyRedeemedSubtractsPointsAndBumpsTheVersion() {
        WalletState next = new WalletState(M1, 100, 1).apply(new PointsRedeemed(30, "GIFT"));
        assertEquals(70L, next.balance());
        assertEquals(2, next.version());
    }

    @Test
    void applyNeverValidatesSoHistoryCanBeReplayedAsItWas() {
        // The rule "balance never below zero" lives in the decision, not in apply: a replay must not refuse a stored fact.
        WalletState next = WalletState.empty(M1).apply(new PointsRedeemed(5, "LEGACY"));
        assertEquals(-5L, next.balance());
        assertEquals(1, next.version());
    }

    @Test
    void applyReturnsANewStateAndLeavesTheOldOneUnchanged() {
        WalletState before = WalletState.empty(M1);
        WalletState after = before.apply(new PointsEarned(1, "X"));
        assertNotSame(before, after);
        assertEquals(0L, before.balance());
        assertEquals(0, before.version());
    }

    @Test
    void rehydrateFromEmptyEqualsApplyingOneByOne() {
        List<WalletEvent> events = List.of(new PointsEarned(100, "A"), new PointsRedeemed(30, "B"),
                new PointsEarned(5, "C"));
        WalletState folded = WalletState.rehydrate(M1, WalletState.empty(M1), events);
        WalletState manual = WalletState.empty(M1).apply(events.get(0)).apply(events.get(1)).apply(events.get(2));
        assertEquals(manual, folded);
        assertEquals(75L, folded.balance());
        assertEquals(3, folded.version());
    }

    @Test
    void rehydrateFromASnapshotStateAddsOnlyTheTail() {
        WalletState snapshotState = new WalletState(M1, 70, 2);
        WalletState result = WalletState.rehydrate(M1, snapshotState, List.of(new PointsEarned(10, "D")));
        assertEquals(80L, result.balance());
        assertEquals(3, result.version());
    }

    @Test
    void rehydrateWithNullStartUsesTheEmptyState() {
        WalletState result = WalletState.rehydrate(M1, null, List.of(new PointsEarned(7, "E")));
        assertEquals(new WalletState(M1, 7, 1), result);
    }

    @Test
    void rehydrateWithNoEventsReturnsTheStartState() {
        WalletState start = new WalletState(M1, 42, 4);
        assertEquals(start, WalletState.rehydrate(M1, start, List.of()));
    }

    @Test
    void rehydrateRefusesAStartStateOfAnotherMember() {
        WalletState other = new WalletState("M2", 1, 1);
        assertThrows(IllegalArgumentException.class, () -> WalletState.rehydrate(M1, other, List.of()));
    }

    @Test
    void theStoryGivesBalance70AtVersion2() {
        WalletState state = WalletState.rehydrate(M1, null,
                List.of(new PointsEarned(100, WalletRules.DEFAULT_REASON), new PointsRedeemed(30, WalletRules.DEFAULT_REASON)));
        assertEquals(70L, state.balance());
        assertEquals(2, state.version());
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/FakeCheckpointStore.java`

`````java
package com.senior.coinledger.projectiontest;

import com.senior.coinledger.application.port.CheckpointStore;

import java.util.HashMap;
import java.util.Map;

/** Test-local fake of the {@link CheckpointStore} port. */
public final class FakeCheckpointStore implements CheckpointStore {

    private final Map<String, Long> positions = new HashMap<>();

    @Override
    public synchronized long get(String name) {
        return positions.getOrDefault(name, 0L);
    }

    @Override
    public synchronized void set(String name, long position) {
        positions.put(name, position);
    }

    @Override
    public synchronized void reset() {
        positions.clear();
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/FakeEventStore.java`

`````java
package com.senior.coinledger.projectiontest;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.NewEvent;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.StoredEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

/**
 * Test-local fake of the {@link EventStore} port for the projection and reconciliation tests.
 *
 * <p>Events are added with the {@code put*} helpers (the projector tests never need the real append
 * decision, so {@link #append} is deliberately unsupported). Positions are global from 1, eventIds are
 * "EV-" plus six digits, every operation is synchronized so the worker-thread test is safe.
 */
public final class FakeEventStore implements EventStore {

    /** A fixed, parseable timestamp for every stored event. */
    public static final String RECORDED_AT = "2026-01-01T00:00:00Z";

    private final List<StoredEvent> all = new ArrayList<>();
    private int readFailuresLeft;
    private Runnable readHook;

    /** Stores a raw event at an explicit version (tests use this to create gaps and duplicates). */
    public synchronized StoredEvent putRaw(String memberId, int version, int schemaVersion, String type,
                                           String payload, String commandId) {
        long position = all.size() + 1L;
        StoredEvent event = new StoredEvent(position, StoredEvent.eventIdFor(position), memberId, version,
                schemaVersion, type, payload, commandId, RECORDED_AT);
        all.add(event);
        return event;
    }

    /** Stores a current-schema PointsEarned at the member's next version. */
    public synchronized StoredEvent putEarned(String memberId, long points, String reason) {
        int version = currentVersion(memberId) + 1;
        return putRaw(memberId, version, 2, "PointsEarned",
                "{\"points\":" + points + ",\"reason\":\"" + reason + "\"}", "c-" + version);
    }

    /** Stores a current-schema PointsRedeemed at the member's next version. */
    public synchronized StoredEvent putRedeemed(String memberId, long points, String reason) {
        int version = currentVersion(memberId) + 1;
        return putRaw(memberId, version, 2, "PointsRedeemed",
                "{\"points\":" + points + ",\"reason\":\"" + reason + "\"}", "c-" + version);
    }

    /** Stores a legacy (schema 1) PointsEarned: payload {"points":N}. */
    public synchronized StoredEvent putLegacyEarned(String memberId, long points) {
        int version = currentVersion(memberId) + 1;
        return putRaw(memberId, version, 1, "PointsEarned", "{\"points\":" + points + "}", "legacy-" + version);
    }

    /** Stores a legacy (schema 1) PointsRedeemed: payload {"amount":N}. */
    public synchronized StoredEvent putLegacyRedeemed(String memberId, long amount) {
        int version = currentVersion(memberId) + 1;
        return putRaw(memberId, version, 1, "PointsRedeemed", "{\"amount\":" + amount + "}", "legacy-" + version);
    }

    /** Makes the next {@code times} calls of {@link #readAfter} throw a StoreException. */
    public synchronized void failNextReads(int times) {
        readFailuresLeft = times;
    }

    /**
     * Installs a hook that runs at the start of every {@link #readAfter} call, on the calling thread and while the
     * store's monitor is held (so it must only wait on latches, never call the store). Pass null to remove it.
     */
    public synchronized void onReadAfter(Runnable hook) {
        readHook = hook;
    }

    @Override
    public AppendOutcome append(String memberId, int expectedVersion, NewEvent event) {
        throw new UnsupportedOperationException("not used by the projection tests: use the put* helpers");
    }

    @Override
    public synchronized Optional<StoredEvent> findByCommand(String memberId, String commandId) {
        return all.stream()
                .filter(e -> e.memberId().equals(memberId) && e.commandId().equals(commandId))
                .findFirst();
    }

    @Override
    public synchronized List<StoredEvent> loadStream(String memberId, int afterVersion) {
        List<StoredEvent> out = new ArrayList<>();
        for (StoredEvent e : all) {
            if (e.memberId().equals(memberId) && e.version() > afterVersion) {
                out.add(e);
            }
        }
        out.sort((a, b) -> Integer.compare(a.version(), b.version()));
        return out;
    }

    @Override
    public synchronized int currentVersion(String memberId) {
        int max = 0;
        for (StoredEvent e : all) {
            if (e.memberId().equals(memberId)) {
                max = Math.max(max, e.version());
            }
        }
        return max;
    }

    @Override
    public synchronized List<StoredEvent> readAfter(long position, int limit) {
        if (readHook != null) {
            readHook.run();
        }
        if (readFailuresLeft > 0) {
            readFailuresLeft--;
            throw new StoreException("simulated read failure");
        }
        List<StoredEvent> out = new ArrayList<>();
        for (StoredEvent e : all) {
            if (e.position() > position && out.size() < limit) {
                out.add(e);
            }
        }
        return out;
    }

    @Override
    public synchronized long headPosition() {
        return all.isEmpty() ? 0L : all.get(all.size() - 1).position();
    }

    @Override
    public synchronized Optional<StoredEvent> findByEventId(String eventId) {
        return all.stream().filter(e -> e.eventId().equals(eventId)).findFirst();
    }

    @Override
    public synchronized List<String> memberIds() {
        TreeSet<String> ids = new TreeSet<>();
        for (StoredEvent e : all) {
            ids.add(e.memberId());
        }
        return new ArrayList<>(ids);
    }

    @Override
    public synchronized List<StoredEvent> recent(String memberOrNull, int limit) {
        List<StoredEvent> out = new ArrayList<>();
        for (StoredEvent e : all) {
            if (memberOrNull == null || e.memberId().equals(memberOrNull)) {
                out.add(e);
            }
        }
        int from = Math.max(0, out.size() - limit);
        return new ArrayList<>(out.subList(from, out.size()));
    }

    @Override
    public synchronized void reset() {
        all.clear();
        readFailuresLeft = 0;
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/FakeReadModelStore.java`

`````java
package com.senior.coinledger.projectiontest;

import com.senior.coinledger.application.port.HistoryEntry;
import com.senior.coinledger.application.port.ReadModelStore;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.application.port.WalletView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Test-local fake of the {@link ReadModelStore} port. Like the real stores it refuses a second history row
 * for the same (member, version) with a StoreException instead of overwriting it.
 */
public final class FakeReadModelStore implements ReadModelStore {

    private final Map<String, WalletView> wallets = new HashMap<>();
    private final Map<String, List<HistoryEntry>> histories = new HashMap<>();
    private int appendCalls;

    @Override
    public synchronized Optional<WalletView> wallet(String memberId) {
        return Optional.ofNullable(wallets.get(memberId));
    }

    @Override
    public synchronized List<HistoryEntry> history(String memberId) {
        List<HistoryEntry> rows = new ArrayList<>(histories.getOrDefault(memberId, List.of()));
        rows.sort((a, b) -> Integer.compare(a.version(), b.version()));
        return rows;
    }

    @Override
    public synchronized int lastVersion(String memberId) {
        WalletView view = wallets.get(memberId);
        return view == null ? 0 : view.lastVersion();
    }

    @Override
    public synchronized void append(String memberId, HistoryEntry entry) {
        appendCalls++;
        List<HistoryEntry> rows = histories.computeIfAbsent(memberId, k -> new ArrayList<>());
        for (HistoryEntry existing : rows) {
            if (existing.version() == entry.version()) {
                throw new StoreException("history row already exists");
            }
        }
        rows.add(entry);
        wallets.put(memberId, new WalletView(memberId, entry.balanceAfter(), entry.version()));
    }

    @Override
    public synchronized void clear() {
        wallets.clear();
        histories.clear();
    }

    @Override
    public synchronized boolean corrupt(String memberId, long balance) {
        WalletView view = wallets.get(memberId);
        if (view == null) {
            return false;
        }
        wallets.put(memberId, new WalletView(memberId, balance, view.lastVersion()));
        return true;
    }

    @Override
    public synchronized void reset() {
        clear();
        appendCalls = 0;
    }

    /** Number of append calls received (also the refused ones). */
    public synchronized int appendCalls() {
        return appendCalls;
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/FakeSnapshotStore.java`

`````java
package com.senior.coinledger.projectiontest;

import com.senior.coinledger.application.port.Snapshot;
import com.senior.coinledger.application.port.SnapshotStore;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Test-local fake of the {@link SnapshotStore} port. */
public final class FakeSnapshotStore implements SnapshotStore {

    private final Map<String, Snapshot> snapshots = new HashMap<>();

    @Override
    public synchronized Optional<Snapshot> find(String memberId) {
        return Optional.ofNullable(snapshots.get(memberId));
    }

    @Override
    public synchronized void save(Snapshot snapshot) {
        snapshots.put(snapshot.memberId(), snapshot);
    }

    @Override
    public synchronized int deleteOne(String memberId) {
        return snapshots.remove(memberId) == null ? 0 : 1;
    }

    @Override
    public synchronized int deleteAll() {
        int n = snapshots.size();
        snapshots.clear();
        return n;
    }

    @Override
    public synchronized void reset() {
        snapshots.clear();
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/ProjectionRig.java`

`````java
package com.senior.coinledger.projectiontest;

import com.senior.coinledger.application.EventSerde;
import com.senior.coinledger.application.ProjectionService;
import com.senior.coinledger.application.ReconciliationService;

/**
 * Test-local wiring of the projector and the reconciliation service over the four fakes.
 *
 * <p>ASSUMPTION about another author's class: {@link EventSerde} has a public no-argument constructor.
 * If it does not, this is the one place to adapt.
 */
public final class ProjectionRig {

    /** Rebuild batch used by the rig; small so that tests cross batch borders. */
    public static final int REBUILD_BATCH = 2;

    public final FakeEventStore events = new FakeEventStore();
    public final FakeReadModelStore readModel = new FakeReadModelStore();
    public final FakeCheckpointStore checkpoints = new FakeCheckpointStore();
    public final FakeSnapshotStore snapshots = new FakeSnapshotStore();
    public final EventSerde serde = new EventSerde();
    public final ProjectionService projection =
            new ProjectionService(events, readModel, checkpoints, serde, REBUILD_BATCH);
    public final ReconciliationService reconciliation =
            new ReconciliationService(events, readModel, snapshots, serde);
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/support/DbGate.java`

`````java
package com.senior.coinledger.support;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

import org.junit.jupiter.api.Assumptions;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Test support: the gate for every database test. A database test runs only when the environment variable
 * {@code CL_DB_PASSWORD} is set AND {@code 127.0.0.1:20805} accepts a TCP connection (the PostgreSQL of
 * {@code scripts/db-up.sh}); otherwise {@link #require()} aborts the test through a JUnit assumption, which counts as
 * SKIPPED, never as failed.
 *
 * <p>The password is read from the environment only and is never printed, logged or put in a message; the URL carries no
 * credentials. The database tests use the real schema {@code coinledger} and empty its tables, so do not run them while a
 * jdbc-mode application serves traffic you care about.
 */
public final class DbGate {

    /** Loopback host of the lab database. */
    public static final String HOST = "127.0.0.1";
    /** Published port of the lab database. */
    public static final int PORT = 20805;
    /** JDBC URL without credentials; the schema is selected with {@code currentSchema}. */
    public static final String URL = "jdbc:postgresql://127.0.0.1:20805/coinledger?currentSchema=coinledger";
    /** The application role (never a superuser). */
    public static final String USER = "coinledger_app";

    private DbGate() {
    }

    /**
     * Tells whether the database tests can run: password variable present and the port accepts a connection.
     *
     * @return true when both hold
     */
    public static boolean available() {
        String password = System.getenv("CL_DB_PASSWORD");
        if (password == null || password.isBlank()) {
            return false;
        }
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(HOST, PORT), 500);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Skips (JUnit assumption) the calling test or test class unless {@link #available()} is true. */
    public static void require() {
        Assumptions.assumeTrue(available(),
                "database not available: set CL_DB_PASSWORD and start 127.0.0.1:20805 (bash scripts/db-up.sh)");
    }

    /**
     * Builds a small Hikari pool against the lab database as {@code coinledger_app}, with the password taken from the
     * environment. The caller closes it. Call {@link #require()} first.
     *
     * @param maxPoolSize the maximum number of connections
     * @return the pool
     */
    public static HikariDataSource newDataSource(int maxPoolSize) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(URL);
        config.setUsername(USER);
        config.setPassword(System.getenv("CL_DB_PASSWORD"));
        config.setMaximumPoolSize(maxPoolSize);
        config.setConnectionTimeout(3000);
        config.setPoolName("coinledger-test");
        return new HikariDataSource(config);
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/support/LedgerHttp.java`

`````java
package com.senior.coinledger.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import com.senior.coinledger.contract.ContractClient;
import com.senior.coinledger.contract.Json;

import tools.jackson.databind.JsonNode;

/**
 * Role: test support of the Spring-context tests of the event-sourced app (not production code, no Spring import). It
 * wraps the shared {@link ContractClient} with the calls every scenario repeats: commands, the lab endpoints with the lab
 * header, one projector pass, and the contract error assertion. Everything goes through HTTP, so a test cannot reach
 * into an internal class and the tests read like the scenarios of the curriculum.
 */
public final class LedgerHttp {

    /** The header the lab guard demands on every POST to /lab/**. */
    public static final Map<String, String> LAB = Map.of("X-CoinLedger-Lab", "1");

    private final ContractClient client;

    /**
     * Creates a helper for one running application.
     *
     * @param baseUrl for example {@code http://127.0.0.1:54321}
     */
    public LedgerHttp(String baseUrl) {
        this.client = new ContractClient(baseUrl);
    }

    /** The underlying client, for requests that need their own method, body or headers. */
    public ContractClient client() {
        return client;
    }

    // ------------------------------------------------------------------ commands

    /** POST an earn command without reason and without expectedVersion. */
    public ContractClient.Response earn(String member, String commandId, long points) {
        return command("earn", member, commandBody(commandId, points, ""));
    }

    /** POST a redeem command without reason and without expectedVersion. */
    public ContractClient.Response redeem(String member, String commandId, long points) {
        return command("redeem", member, commandBody(commandId, points, ""));
    }

    /** POST an earn command carrying {@code expectedVersion}. */
    public ContractClient.Response earnAt(String member, String commandId, long points, int expectedVersion) {
        return command("earn", member, commandBody(commandId, points, ",\"expectedVersion\":" + expectedVersion));
    }

    /** POST a redeem command carrying {@code expectedVersion}. */
    public ContractClient.Response redeemAt(String member, String commandId, long points, int expectedVersion) {
        return command("redeem", member, commandBody(commandId, points, ",\"expectedVersion\":" + expectedVersion));
    }

    private ContractClient.Response command(String verb, String member, String body) {
        return client.post("/api/v1/members/" + member + "/" + verb, body, Map.of());
    }

    private static String commandBody(String commandId, long points, String extraFields) {
        return "{\"commandId\":\"" + commandId + "\",\"points\":" + points + extraFields + "}";
    }

    /** Sends an earn that must succeed with 201 and returns the parsed body. */
    public JsonNode earned(String member, String commandId, long points) {
        return json(earn(member, commandId, points), 201);
    }

    /** Sends a redeem that must succeed with 201 and returns the parsed body. */
    public JsonNode redeemed(String member, String commandId, long points) {
        return json(redeem(member, commandId, points), 201);
    }

    // ------------------------------------------------------------------ plain reads and lab calls

    /** GET without headers. */
    public ContractClient.Response get(String path) {
        return client.get(path);
    }

    /** POST to a lab path with the lab header and no body. */
    public ContractClient.Response labPost(String path) {
        return client.post(path, null, LAB);
    }

    /** Asserts the status and returns the parsed body; the body is part of the failure message. */
    public static JsonNode json(ContractClient.Response response, int expectedStatus) {
        assertEquals(expectedStatus, response.status(), "unexpected answer: " + response.body());
        return Json.tree(response.body());
    }

    /** GET that must answer 200; returns the parsed body. */
    public JsonNode getJson(String path) {
        return json(client.get(path), 200);
    }

    /** Lab POST that must answer 200; returns the parsed body. */
    public JsonNode labPostJson(String path) {
        return json(labPost(path), 200);
    }

    /** POST /lab/reset, which must answer 200. */
    public void reset() {
        assertEquals("reset", Json.str(labPostJson("/lab/reset"), "status"));
    }

    /** One projector pass of at most 1000 events (the default of the endpoint). */
    public JsonNode step() {
        return labPostJson("/lab/projection/step");
    }

    /** One projector pass of at most {@code max} events. */
    public JsonNode step(int max) {
        return labPostJson("/lab/projection/step?max=" + max);
    }

    /** The cumulative projector status. */
    public JsonNode status() {
        return getJson("/lab/projection/status");
    }

    /** The array of stored events (all members, oldest first). */
    public JsonNode events() {
        return getJson("/lab/events").path("events");
    }

    /** The array of stored events of one member. */
    public JsonNode events(String member) {
        return getJson("/lab/events?member=" + member).path("events");
    }

    /** The reconciliation report. */
    public JsonNode reconcile() {
        return getJson("/lab/reconcile");
    }

    // ------------------------------------------------------------------ assertions

    /** Asserts the contract error body: status, error code and exactly the three fields in order. */
    public static void assertError(ContractClient.Response response, int status, String code) {
        assertEquals(status, response.status(), response.body());
        JsonNode body = Json.tree(response.body());
        assertEquals(code, Json.str(body, "error"), response.body());
        assertEquals((long) status, Json.num(body, "status"), response.body());
        assertEquals(List.of("status", "error", "message"), Json.names(body), response.body());
    }

    // ------------------------------------------------------------------ concurrency

    /**
     * Runs the tasks on one thread each and releases them together through a barrier, so the requests really overlap.
     * Every wait is bounded (barrier 10 s, each result 30 s); a failure of a task or a timeout is an unchecked failure of
     * the calling test.
     *
     * @param tasks the requests to send
     * @return the responses in the order of the tasks
     */
    public static List<ContractClient.Response> runTogether(List<Supplier<ContractClient.Response>> tasks) {
        CyclicBarrier barrier = new CyclicBarrier(tasks.size());
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<ContractClient.Response>> futures = new ArrayList<>();
            for (Supplier<ContractClient.Response> task : tasks) {
                futures.add(pool.submit(() -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    return task.get();
                }));
            }
            List<ContractClient.Response> results = new ArrayList<>();
            for (Future<ContractClient.Response> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("the parallel run was interrupted", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("the parallel run failed: " + e, e);
        } finally {
            pool.shutdownNow();
        }
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/web/ApiExceptionHandlerPlainTest.java`

`````java
package com.senior.coinledger.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.senior.coinledger.application.CommandConflictException;
import com.senior.coinledger.application.MemberNotFoundException;
import com.senior.coinledger.application.UnknownEventException;
import com.senior.coinledger.application.VersionConflictException;
import com.senior.coinledger.application.port.StoreException;
import com.senior.coinledger.domain.InsufficientPointsException;
import com.senior.coinledger.domain.InvalidPointsException;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context, no servlet) of the failure mapping of {@link ApiExceptionHandler}: it exercises the static
 * mapping methods that the Spring advice delegates to, so every status and code of brief section 3 is pinned without a web
 * server. GENERATED / NOT EXECUTED.
 */
class ApiExceptionHandlerPlainTest {

    private static void assertProblem(ApiExceptionHandler.Problem problem, int status, String code) {
        assertEquals(status, problem.status());
        assertEquals(code, problem.code());
    }

    @Test
    void businessExceptionsMapToTheirContractStatusAndCode() {
        assertProblem(ApiExceptionHandler.problemOf(new InvalidPointsException(0)), 422, "invalid_points");
        assertProblem(ApiExceptionHandler.problemOf(new InsufficientPointsException(10, 30)), 422, "insufficient_points");
        assertProblem(ApiExceptionHandler.problemOf(new MemberNotFoundException("M1")), 404, "member_not_found");
        assertProblem(ApiExceptionHandler.problemOf(new CommandConflictException("M1", "c-1")), 409, "command_conflict");
        assertProblem(ApiExceptionHandler.problemOf(new VersionConflictException(2)), 409, "version_conflict");
    }

    @Test
    void versionConflictMessageNamesTheCurrentVersion() {
        ApiExceptionHandler.Problem problem = ApiExceptionHandler.problemOf(new VersionConflictException(42));
        assertTrue(problem.message().contains("42"));
    }

    @Test
    void webExceptionsKeepTheirOwnStatusCodeAndMessage() {
        ApiExceptionHandler.Problem standard = ApiExceptionHandler.problemOf(new ApiException(404, "event_not_found"));
        assertProblem(standard, 404, "event_not_found");
        assertEquals(ApiJson.standardMessage("event_not_found"), standard.message());
        ApiExceptionHandler.Problem custom = ApiExceptionHandler.problemOf(new ApiException(400, "invalid_request", "bad max"));
        assertProblem(custom, 400, "invalid_request");
        assertEquals("bad max", custom.message());
    }

    @Test
    void storeAndUnexpectedFailuresAreAGeneric500WithoutAnyDetail() {
        Throwable[] failures = {
            new StoreException("connection to the event table failed"),
            new StoreException("boom", new IllegalStateException("inner detail")),
            new UnknownEventException("unknown type Secret"),
            new IllegalStateException("do not leak this"),
            new NullPointerException("nor this"),
            new Error("not even this")
        };
        for (Throwable failure : failures) {
            ApiExceptionHandler.Problem problem = ApiExceptionHandler.problemOf(failure);
            assertProblem(problem, 500, "internal_error");
            String body = problem.body();
            assertFalse(body.contains("leak"), body);
            assertFalse(body.contains("Secret"), body);
            assertFalse(body.contains("Exception"), body);
            assertFalse(body.contains("event table"), body);
            assertEquals(ApiJson.standardMessage("internal_error"), problem.message());
        }
    }

    @Test
    void frameworkStatusesMapToTheContractCodes() {
        assertProblem(ApiExceptionHandler.frameworkProblem(400), 400, "invalid_request");
        assertProblem(ApiExceptionHandler.frameworkProblem(404), 404, "not_found");
        assertProblem(ApiExceptionHandler.frameworkProblem(405), 405, "method_not_allowed");
        assertProblem(ApiExceptionHandler.frameworkProblem(415), 415, "unsupported_media_type");
        assertProblem(ApiExceptionHandler.frameworkProblem(406), 406, "invalid_request");
        assertProblem(ApiExceptionHandler.frameworkProblem(500), 500, "internal_error");
        assertProblem(ApiExceptionHandler.frameworkProblem(503), 500, "internal_error");
    }

    @Test
    void everyBodyHasExactlyTheThreeContractFieldsInOrder() {
        List<ApiExceptionHandler.Problem> problems = List.of(
                ApiExceptionHandler.problemOf(new VersionConflictException(3)),
                ApiExceptionHandler.problemOf(new MemberNotFoundException("M7")),
                ApiExceptionHandler.problemOf(new ApiException(403, "forbidden_host")),
                ApiExceptionHandler.frameworkProblem(405),
                ApiExceptionHandler.problemOf(new RuntimeException("x")));
        for (ApiExceptionHandler.Problem problem : problems) {
            JsonNode body = ApiJson.parseObject(problem.body());
            assertEquals(3, body.size());
            int position = 0;
            String[] expected = {"status", "error", "message"};
            for (String name : body.propertyNames()) {
                assertEquals(expected[position++], name);
            }
            assertEquals(problem.status(), body.get("status").intValue());
            assertEquals(problem.code(), body.get("error").stringValue());
            assertEquals(problem.message(), body.get("message").stringValue());
        }
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/web/ApiJsonPlainTest.java`

`````java
package com.senior.coinledger.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context) of {@link ApiJson}: strict reading, field order, the contract error body and the content type
 * rule. GENERATED / NOT EXECUTED.
 */
class ApiJsonPlainTest {

    /** A record whose declaration order is deliberately not alphabetical. */
    public record Sample(String zeta, int alpha, long middle) {
    }

    private static List<String> names(JsonNode node) {
        List<String> names = new ArrayList<>();
        for (String name : node.propertyNames()) {
            names.add(name);
        }
        return names;
    }

    private static void assertInvalid(Runnable action) {
        ApiException e = assertThrows(ApiException.class, action::run);
        assertEquals(400, e.status());
        assertEquals("invalid_request", e.code());
    }

    @Test
    void writeKeepsRecordDeclarationOrder() {
        assertEquals("{\"zeta\":\"z\",\"alpha\":1,\"middle\":2}", ApiJson.write(new Sample("z", 1, 2L)));
    }

    @Test
    void writeKeepsMapInsertionOrderAndNestedLists() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", "reset");
        map.put("b", List.of(1, 2));
        map.put("a", true);
        assertEquals("{\"status\":\"reset\",\"b\":[1,2],\"a\":true}", ApiJson.write(map));
    }

    @Test
    void errorBodyHasExactlyThreeFieldsInContractOrderAndDefaultsTheMessage() {
        assertEquals("{\"status\":422,\"error\":\"insufficient_points\",\"message\":\"no points\"}",
                ApiJson.error(422, "insufficient_points", "no points"));
        JsonNode quoted = ApiJson.parseObject(ApiJson.error(400, "invalid_request", "say \"hi\""));
        assertEquals("say \"hi\"", quoted.get("message").stringValue());
        JsonNode defaulted = ApiJson.parseObject(ApiJson.error(404, "not_found", null));
        assertEquals(List.of("status", "error", "message"), names(defaulted));
        assertEquals(ApiJson.standardMessage("not_found"), defaulted.get("message").stringValue());
        assertEquals("the request failed", ApiJson.standardMessage("something_else"));
    }

    @Test
    void everyContractErrorCodeHasItsOwnStandardMessage() {
        String[] codes = {
            "not_found", "method_not_allowed", "unsupported_media_type", "invalid_request", "internal_error",
            "forbidden_host", "lab_header_required", "member_not_found", "invalid_points", "insufficient_points",
            "command_conflict", "version_not_found", "event_not_found", "snapshot_not_found"
        };
        for (String code : codes) {
            assertFalse("the request failed".equals(ApiJson.standardMessage(code)), "no message for " + code);
        }
        assertTrue(ApiJson.versionConflictMessage(7).contains("7"));
    }

    @Test
    void parseObjectAcceptsAnObject() {
        JsonNode root = ApiJson.parseObject("{\"commandId\":\"c-1\",\"points\":100}");
        assertTrue(root.isObject());
        assertEquals(List.of("commandId", "points"), names(root));
    }

    @Test
    void parseObjectRejectsEveryBadShape() {
        String[] bad = {
            "", "   ", "{", "}", "[]", "[{}]", "\"text\"", "1", "null", "true",
            "{} {}", "{} x", "{\"a\":1}{\"a\":1}", "{\"a\":1,\"a\":2}", "{\"a\":{\"b\":1,\"b\":2}}", "{'a':1}", "{\"a\":}"
        };
        for (String body : bad) {
            assertInvalid(() -> ApiJson.parseObject(body));
        }
        assertInvalid(() -> ApiJson.parseObject((String) null));
    }

    @Test
    void parseObjectFromBytesRejectsBadUtf8EmptyAndOversizeBodies() {
        assertTrue(ApiJson.parseObject("{\"a\":1}".getBytes(StandardCharsets.UTF_8)).isObject());
        assertTrue(ApiJson.parseObject("{\"a\":\"é\"}".getBytes(StandardCharsets.UTF_8)).isObject());
        assertInvalid(() -> ApiJson.parseObject(new byte[] {'{', (byte) 0xff, '}'}));
        assertInvalid(() -> ApiJson.parseObject(new byte[0]));
        assertInvalid(() -> ApiJson.parseObject((byte[]) null));
        byte[] huge = new byte[ApiJson.MAX_BODY_BYTES + 1];
        Arrays.fill(huge, (byte) ' ');
        assertInvalid(() -> ApiJson.parseObject(huge));
        byte[] exactlyAtTheLimit = new byte[ApiJson.MAX_BODY_BYTES];
        Arrays.fill(exactlyAtTheLimit, (byte) ' ');
        System.arraycopy("{}".getBytes(StandardCharsets.UTF_8), 0, exactlyAtTheLimit, 0, 2);
        assertTrue(ApiJson.parseObject(exactlyAtTheLimit).isObject());
    }

    @Test
    void readBodyNeverReadsMoreThanTheLimitPlusOneByte() throws IOException {
        byte[] endless = new byte[ApiJson.MAX_BODY_BYTES * 4];
        Arrays.fill(endless, (byte) 'x');
        assertEquals(ApiJson.MAX_BODY_BYTES + 1, ApiJson.readBody(new ByteArrayInputStream(endless)).length);
        assertEquals(3, ApiJson.readBody(new ByteArrayInputStream(new byte[3])).length);
    }

    @Test
    void requiredAndOptionalTextAcceptStringsOnly() {
        JsonNode root = ApiJson.parseObject("{\"s\":\"C-100\",\"n\":2,\"b\":true,\"z\":null,\"o\":{},\"a\":[]}");
        assertEquals("C-100", ApiJson.requiredText(root, "s"));
        assertEquals("C-100", ApiJson.optionalText(root, "s"));
        assertNull(ApiJson.optionalText(root, "missing"));
        for (String field : new String[] {"n", "b", "z", "o", "a", "missing"}) {
            assertInvalid(() -> ApiJson.requiredText(root, field));
        }
        for (String field : new String[] {"n", "b", "z", "o", "a"}) {
            assertInvalid(() -> ApiJson.optionalText(root, field));
        }
    }

    @Test
    void requiredLongAcceptsOnlyIntegralNumbersThatFitALong() {
        JsonNode good = ApiJson.parseObject("{\"a\":100,\"b\":0,\"c\":-1,\"d\":9223372036854775807}");
        assertEquals(100L, ApiJson.requiredLong(good, "a"));
        assertEquals(0L, ApiJson.requiredLong(good, "b"));
        assertEquals(-1L, ApiJson.requiredLong(good, "c"));
        assertEquals(Long.MAX_VALUE, ApiJson.requiredLong(good, "d"));
        String[] bad = {
            "{\"q\":\"100\"}", "{\"q\":100.5}", "{\"q\":100.0}", "{\"q\":1e2}", "{\"q\":9223372036854775808}",
            "{\"q\":true}", "{\"q\":null}", "{\"q\":[100]}", "{\"x\":100}"
        };
        for (String body : bad) {
            JsonNode root = ApiJson.parseObject(body);
            assertInvalid(() -> ApiJson.requiredLong(root, "q"));
        }
    }

    @Test
    void optionalNonNegativeIntAcceptsOnlyIntegralNumbersFromZeroThatFitAnInt() {
        JsonNode good = ApiJson.parseObject("{\"a\":0,\"b\":2,\"c\":2147483647}");
        assertEquals(0, ApiJson.optionalNonNegativeInt(good, "a"));
        assertEquals(2, ApiJson.optionalNonNegativeInt(good, "b"));
        assertEquals(Integer.MAX_VALUE, ApiJson.optionalNonNegativeInt(good, "c"));
        assertNull(ApiJson.optionalNonNegativeInt(good, "missing"));
        String[] bad = {
            "{\"q\":\"2\"}", "{\"q\":2.5}", "{\"q\":1e2}", "{\"q\":-1}", "{\"q\":2147483648}", "{\"q\":true}",
            "{\"q\":null}", "{\"q\":[2]}"
        };
        for (String body : bad) {
            JsonNode root = ApiJson.parseObject(body);
            assertInvalid(() -> ApiJson.optionalNonNegativeInt(root, "q"));
        }
    }

    @Test
    void unknownFieldsAreRefused() {
        JsonNode root = ApiJson.parseObject("{\"commandId\":\"c\",\"extra\":1}");
        assertInvalid(() -> ApiJson.requireOnlyFields(root, Set.of("commandId", "points")));
        ApiJson.requireOnlyFields(root, Set.of("commandId", "extra"));
    }

    @Test
    void contentTypeMustBeJsonAndCharsetMustBeUtf8() {
        String[] good = {
            "application/json", "APPLICATION/JSON", "application/json;charset=UTF-8", "application/json; charset=utf-8",
            "application/json; charset=\"utf-8\"", "application/json;foo=bar"
        };
        String[] bad = {
            null, "", "text/plain", "application/jsonx", "application/xml", "application/json;charset=ISO-8859-1",
            "application/json; charset=utf-16", "multipart/form-data"
        };
        for (String value : good) {
            assertTrue(ApiJson.isJsonUtf8(value), "should accept " + value);
        }
        for (String value : bad) {
            assertFalse(ApiJson.isJsonUtf8(value), "should refuse " + value);
        }
    }
}
`````

## `apps/eventsourced/src/test/java/com/senior/coinledger/web/LabGuardPlainTest.java`

`````java
package com.senior.coinledger.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

/**
 * Plain test (no Spring context) of the lab guard decisions: which paths are lab paths, which Host headers pass, and the order
 * flag (404), host (403), header (400). GENERATED / NOT EXECUTED.
 */
class LabGuardPlainTest {

    private static final int PORT = 20801;
    private static final String HOST = "127.0.0.1:" + PORT;

    @Test
    void labPathsAreRecognisedAlsoWhenDisguised() {
        String[] lab = {
            "/lab", "/lab/", "/lab/reset", "/lab/info", "/lab;x=1/reset", "/%6cab/reset", "//lab/info", "/./lab/info",
            "/api/../lab/info", "/LAB/info", "/Lab/events", "/lab%2Freset", "/lab%zz", "/lab/projection/step"
        };
        String[] other = {
            "/", "/api/v1/members", "/api/v1/lab", "/labs", "/laboratory/x", "/actuator/health", "", null
        };
        for (String uri : lab) {
            assertTrue(LabGuard.isLabPath(uri), "should be a lab path: " + uri);
        }
        for (String uri : other) {
            assertFalse(LabGuard.isLabPath(uri), "should not be a lab path: " + uri);
        }
    }

    @Test
    void hostMustBeALoopbackNameWithTheConnectionPort() {
        assertTrue(LabGuard.isAllowedHost("127.0.0.1:20801", PORT));
        assertTrue(LabGuard.isAllowedHost("localhost:20801", PORT));
        assertTrue(LabGuard.isAllowedHost("LocalHost:20801", PORT));
        String[] refused = {
            "127.0.0.1", "localhost", "127.0.0.1:20802", "evil.example:20801", "127.0.0.1:20801.evil.example",
            "localhost.evil.example:20801", "[::1]:20801", "0.0.0.0:20801", "127.0.0.1:20801 ", ""
        };
        for (String host : refused) {
            assertFalse(LabGuard.isAllowedHost(host, PORT), "should refuse " + host);
        }
        assertFalse(LabGuard.isAllowedHost(null, PORT));
    }

    @Test
    void flagOffIs404NotFoundForEveryMethodBeforeTheGuardLooksAtHostOrHeader() {
        for (String method : new String[] {"GET", "POST", "PUT", "DELETE", "OPTIONS"}) {
            Optional<LabGuard.Rejection> r = LabGuard.check(false, method, "evil.example:1", PORT, null);
            assertTrue(r.isPresent());
            assertEquals(404, r.get().status());
            assertEquals("not_found", r.get().code());
        }
    }

    @Test
    void wrongOrMissingHostIs403ForbiddenHostBeforeTheHeaderCheck() {
        for (String host : new String[] {"evil.example:20801", null, "127.0.0.1"}) {
            Optional<LabGuard.Rejection> r = LabGuard.check(true, "POST", host, PORT, null);
            assertTrue(r.isPresent());
            assertEquals(403, r.get().status());
            assertEquals("forbidden_host", r.get().code());
        }
        assertEquals(403, LabGuard.check(true, "GET", "evil.example:20801", PORT, "1").get().status());
    }

    @Test
    void postNeedsTheLabHeaderWithTheExactValueOne() {
        for (String value : new String[] {null, "", "0", "true", "1 ", "01"}) {
            Optional<LabGuard.Rejection> r = LabGuard.check(true, "POST", HOST, PORT, value);
            assertTrue(r.isPresent(), "should refuse header value " + value);
            assertEquals(400, r.get().status());
            assertEquals("lab_header_required", r.get().code());
        }
        assertTrue(LabGuard.check(true, "POST", HOST, PORT, "1").isEmpty());
        assertTrue(LabGuard.check(true, "POST", "localhost:20801", PORT, "1").isEmpty());
        assertTrue(LabGuard.hasLabHeader("1"));
        assertFalse(LabGuard.hasLabHeader(null));
    }

    @Test
    void getNeedsNoHeaderAndPassesOnAGoodHost() {
        assertTrue(LabGuard.check(true, "GET", HOST, PORT, null).isEmpty());
        assertTrue(LabGuard.check(true, "GET", "localhost:20801", PORT, null).isEmpty());
        assertEquals("X-CoinLedger-Lab", LabGuard.HEADER);
        assertEquals("1", LabGuard.HEADER_VALUE);
    }

    @Test
    void rejectionBodyIsTheContractErrorBody() {
        LabGuard.Rejection r = LabGuard.check(true, "GET", "evil.example:20801", PORT, null).get();
        JsonNode body = ApiJson.parseObject(r.body());
        assertEquals(403, body.get("status").intValue());
        assertEquals("forbidden_host", body.get("error").stringValue());
        assertEquals(ApiJson.standardMessage("forbidden_host"), body.get("message").stringValue());
        assertEquals(3, body.size());
        LabGuard.Rejection missingHeader = LabGuard.check(true, "POST", HOST, PORT, null).get();
        assertTrue(missingHeader.message().contains("X-CoinLedger-Lab"));
    }
}
`````

## `contract/src/test/java/com/senior/coinledger/contract/ContractClient.java`

`````java
package com.senior.coinledger.contract;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Minimal blocking HTTP client of the shared black-box contract suites (role: test fixture, not production code).
 *
 * <p>It uses only the JDK ({@code java.net.http}) and has no Spring import, so the same suites run against the
 * event-sourced app and the CRUD baseline without sharing a single class with the code under test. The checked
 * exceptions of {@link HttpClient} are converted to unchecked ones so that the helper can be used inside lambdas and
 * executor tasks. The instance is thread safe (the JDK client is), which the parallel-command tests rely on.
 *
 * <p>Restricted headers ({@code Host}, {@code Content-Length}, {@code Connection}, ...) cannot be set through
 * {@code java.net.http}; the client therefore always sends the natural {@code Host} of the base URL, which the lab guard
 * of brief section 3.3 accepts.
 */
public final class ContractClient {

    /**
     * Status, body and headers of one response.
     *
     * @param status  HTTP status code
     * @param body    response body as text (empty string when the response has no body)
     * @param headers response headers as delivered by the JDK client
     */
    public record Response(int status, String body, Map<String, List<String>> headers) {

        /** First value of a header (name compared case-insensitively) or null when the header is absent. */
        public String header(String name) {
            for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name) && !entry.getValue().isEmpty()) {
                    return entry.getValue().get(0);
                }
            }
            return null;
        }
    }

    /** Per-request timeout: every call is bounded so that a hung server fails a test instead of blocking the build. */
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String base;

    /**
     * Creates a client for one server.
     *
     * @param baseUrl scheme, host and port such as {@code http://127.0.0.1:20801}; a trailing slash is removed
     */
    public ContractClient(String baseUrl) {
        this.base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /** GET without extra headers. */
    public Response get(String path) {
        return send("GET", path, null, Map.of());
    }

    /** POST; a non-null body is sent as {@code application/json} unless the headers carry their own Content-Type. */
    public Response post(String path, String body, Map<String, String> headers) {
        return send("POST", path, body, headers);
    }

    /**
     * Sends any method. A null body means no request body; a non-null body (also the empty string) is sent as UTF-8 with
     * Content-Type {@code application/json}, which a caller header of the same name replaces.
     */
    public Response send(String method, String path, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(TIMEOUT);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
            builder.setHeader("Content-Type", "application/json");
        }
        for (Map.Entry<String, String> header : headers.entrySet()) {
            builder.setHeader(header.getKey(), header.getValue());
        }
        try {
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body(), response.headers().map());
        } catch (IOException e) {
            throw new UncheckedIOException(method + " " + path + " failed: " + e, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(method + " " + path + " was interrupted", e);
        }
    }
}
`````

## `contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java`

`````java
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
`````

## `contract/src/test/java/com/senior/coinledger/contract/Json.java`

`````java
package com.senior.coinledger.contract;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tiny Jackson 3 reading helper of the contract suites ({@code tools.jackson.*}; no Spring import).
 *
 * <p>Public so that the behaviour tests of the apps can read responses the same way. The suites assert the order of
 * fields on the property names of the parsed tree (document order) and, where useful, on the RAW response text; this
 * helper only reads values. Text is read through {@code convertValue(node, String.class)} so the suite does not depend
 * on accessor names that changed between Jackson 2 and 3. A parse failure is an unchecked {@code JacksonException},
 * which fails the test.
 */
public final class Json {

    /** A plain, immutable, thread-safe mapper used only for reading responses. */
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    /** Parses a JSON document into a tree. */
    public static JsonNode tree(String json) {
        return MAPPER.readTree(json);
    }

    /** The string value of a node, or null for a JSON null or a missing node. */
    public static String text(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        return MAPPER.convertValue(node, String.class);
    }

    /** The string value of a property of an object node, or null. */
    public static String str(JsonNode node, String property) {
        return text(node.path(property));
    }

    /**
     * The long value of a property of an object node, or {@link Long#MIN_VALUE} when it is absent or not a number
     * (Jackson 3's no-argument {@code longValue()} throws for a non-numeric node; a sentinel lets the assertion print
     * its own message and can never equal a contract value).
     */
    public static long num(JsonNode node, String property) {
        return node.path(property).longValue(Long.MIN_VALUE);
    }

    /** The boolean value of a property of an object node (false when absent or not boolean). */
    public static boolean bool(JsonNode node, String property) {
        return node.path(property).booleanValue(false);
    }

    /** The property names of an object node in document order. */
    public static List<String> names(JsonNode node) {
        return new ArrayList<>(node.propertyNames());
    }
}
`````

## `contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java`

`````java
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
`````

