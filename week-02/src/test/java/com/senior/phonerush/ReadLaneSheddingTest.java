package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport;
import com.senior.phonerush.support.HttpSupport.Response;
import com.senior.phonerush.support.JsonText;
import com.senior.phonerush.support.Waits;

/**
 * Load shedding and protected capacity: the read lane allows ONE request at a time and has NO waiting room, the pool is the
 * normal 10. While one {@code /lab/hold} occupies the read lane, a second read is shed at once with 503
 * {@code admission_rejected} and a {@code Retry-After} header, while the separate checkout lane still serves a reserve.
 * Own context (lab on, tiny read lane), closed after the class. Waits are bounded polls on {@code /admin/stats}. Shares the
 * schema {@code phonerush_test}; no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=test-token-not-a-secret",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=true",
            "phonerush.admission.read.max-concurrent=1",
            "phonerush.admission.read.max-queue=0",
            "phonerush.admission.read.max-wait-ms=500"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class ReadLaneSheddingTest extends AbstractPhoneRushTest {

    private static final int HOLD_MS = 3000;
    private static final Duration LIMIT = Duration.ofSeconds(10);

    private ExecutorService executor;
    private Future<Response> hold;

    @BeforeEach
    void startExecutor() {
        executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "lane-test-hold");
            thread.setDaemon(true);
            return thread;
        });
        hold = null;
    }

    @AfterEach
    void finishHold() {
        if (hold != null) {
            try {
                hold.get(15, TimeUnit.SECONDS);
            } catch (Exception ignored) {
                hold.cancel(true);
            }
        }
        executor.shutdownNow();
    }

    private String statsBody() {
        return http.get("/admin/stats", Map.of("X-Admin-Token", TOKEN)).body();
    }

    private void startHoldAndWaitUntilItOccupiesTheReadLane() {
        HttpSupport holdClient = new HttpSupport(port, Duration.ofSeconds(20));
        hold = executor.submit(() -> holdClient.get("/lab/hold?ms=" + HOLD_MS));
        Waits.until(LIMIT, () -> JsonText.intFieldInSection(statsBody(), "read", "inflight") == 1,
                () -> "read lane never showed one request in flight: " + statsBody());
    }

    private void assertHoldFinishedNormally() throws Exception {
        Response response = hold.get(15, TimeUnit.SECONDS);
        assertEquals(200, response.status(), response.body());
    }

    @Test
    void aReadWhileTheReadLaneIsFullIsShedWith503AdmissionRejectedAndRetryAfter() throws Exception {
        startHoldAndWaitUntilItOccupiesTheReadLane();
        Response shed = http.get("/products/" + SKU);
        assertEquals(503, shed.status(), shed.body());
        assertTrue(shed.bodyContains("\"error\":\"admission_rejected\""), shed.body());
        assertEquals("1", shed.header("Retry-After"));
        assertHoldFinishedNormally();
    }

    @Test
    void theCheckoutLaneStillServesAReserveWhileTheReadLaneIsSaturated() throws Exception {
        putCart("S001", 1);
        startHoldAndWaitUntilItOccupiesTheReadLane();

        // Proof that the read lane is saturated right now ...
        Response shed = http.get("/inventory/" + SKU);
        assertEquals(503, shed.status(), shed.body());
        assertTrue(shed.bodyContains("\"error\":\"admission_rejected\""), shed.body());
        // ... and the protected checkout lane is unaffected.
        Response reserved = http.post("/checkout/S001/reserve", null, Map.of("Idempotency-Key", "lane-key-0001"));
        assertEquals(201, reserved.status(), reserved.body());
        assertTrue(reserved.bodyContains("\"status\":\"RESERVED\""), reserved.body());
        assertHoldFinishedNormally();
    }

    @Test
    void afterTheHoldEndsReadsWorkAgainAndTheStatsCountedTheShedRequest() throws Exception {
        startHoldAndWaitUntilItOccupiesTheReadLane();
        assertEquals(503, http.get("/products/" + SKU).status());
        assertHoldFinishedNormally();

        Response recovered = http.get("/products/" + SKU);
        assertEquals(200, recovered.status(), recovered.body());
        String stats = statsBody();
        assertTrue(JsonText.intFieldInSection(stats, "read", "rejectedQueueFull") >= 1, stats);
        assertEquals(0, JsonText.intFieldInSection(stats, "read", "inflight"), stats);
        assertEquals(0, JsonText.intFieldInSection(stats, "checkout", "rejectedQueueFull"), stats);
    }
}
