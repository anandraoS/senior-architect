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
