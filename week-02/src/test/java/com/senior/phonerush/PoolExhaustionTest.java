package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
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
 * Connection-pool exhaustion with a pool of only 2 connections and a 300 ms connection timeout. Two {@code /lab/hold}
 * requests pin both connections inside PostgreSQL ({@code pg_sleep}); a third request needing a connection must be answered
 * 503 {@code db_busy} within the connection timeout, and everything works again once the holds end. Own context (lab on,
 * small pool), closed after the class. Waits are bounded polls on {@code /admin/stats}. Shares the schema
 * {@code phonerush_test}; no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=test-token-not-a-secret",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=true",
            "spring.datasource.hikari.maximum-pool-size=2",
            "spring.datasource.hikari.minimum-idle=2",
            "spring.datasource.hikari.connection-timeout=300",
            "phonerush.admission.read.max-concurrent=8"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class PoolExhaustionTest extends AbstractPhoneRushTest {

    private static final int HOLD_MS = 1500;
    private static final Duration LIMIT = Duration.ofSeconds(10);

    private ExecutorService executor;
    private final List<Future<Response>> holds = new ArrayList<>();

    @BeforeEach
    void startExecutor() {
        executor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "pool-test-hold");
            thread.setDaemon(true);
            return thread;
        });
        holds.clear();
    }

    /** Waits for every hold to finish (bounded) so no test leaves connections pinned for the next one. */
    @AfterEach
    void finishHolds() {
        for (Future<Response> hold : holds) {
            try {
                hold.get(15, TimeUnit.SECONDS);
            } catch (Exception ignored) {
                hold.cancel(true);
            }
        }
        executor.shutdownNow();
    }

    private void startTwoHolds() {
        HttpSupport holdClient = new HttpSupport(port, Duration.ofSeconds(20));
        for (int i = 0; i < 2; i++) {
            holds.add(executor.submit(() -> holdClient.get("/lab/hold?ms=" + HOLD_MS)));
        }
        Waits.until(LIMIT, () -> poolActive() == 2, () -> "pool never showed 2 active connections: " + statsBody());
    }

    private String statsBody() {
        return http.get("/admin/stats", Map.of("X-Admin-Token", TOKEN)).body();
    }

    private int poolActive() {
        return JsonText.intFieldInSection(statsBody(), "pool", "active");
    }

    private void awaitHoldsAndAssertTheyFinishedNormally() throws Exception {
        for (Future<Response> hold : holds) {
            Response response = hold.get(15, TimeUnit.SECONDS);
            assertEquals(200, response.status(), response.body());
            assertTrue(response.bodyContains("\"heldMs\":" + HOLD_MS), response.body());
        }
    }

    @Test
    void aThirdReadGets503DbBusyWithinAboutTheConnectionTimeoutWhileTwoHoldsPinTheWholePool() throws Exception {
        startTwoHolds();
        long start = System.nanoTime();
        Response third = http.get("/products/" + SKU);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        assertEquals(503, third.status(), third.body());
        assertTrue(third.bodyContains("\"error\":\"db_busy\""), third.body());
        assertEquals("1", third.header("Retry-After"));
        assertFalse(third.bodyContains("Exception"), third.body());
        assertTrue(elapsedMs < 2500, "db_busy took " + elapsedMs + " ms");
        awaitHoldsAndAssertTheyFinishedNormally();
    }

    @Test
    void afterTheHoldsFinishTheProductReadSucceedsAgainAndThePoolIsIdle() throws Exception {
        startTwoHolds();
        awaitHoldsAndAssertTheyFinishedNormally();

        Response recovered = http.get("/products/" + SKU);
        assertEquals(200, recovered.status(), recovered.body());
        assertTrue(recovered.bodyContains("\"priceMinor\":4999900"), recovered.body());
        Waits.until(LIMIT, () -> poolActive() == 0, () -> "pool still busy: " + statsBody());
        assertEquals(2, JsonText.intFieldInSection(statsBody(), "pool", "max"));
    }

    @Test
    void aReserveWhileThePoolIsExhaustedGets503DbBusyLeavesStockUntouchedAndWorksAfterwards() throws Exception {
        putCart("S001", 1);
        startTwoHolds();
        Response during = http.post("/checkout/S001/reserve", null, Map.of("Idempotency-Key", "pool-key-0001"));
        assertEquals(503, during.status(), during.body());
        assertTrue(during.bodyContains("\"error\":\"db_busy\""), during.body());
        awaitHoldsAndAssertTheyFinishedNormally();

        assertEquals(3, stock().available());
        assertEquals(0, reservationRepo.count());
        Response after = http.post("/checkout/S001/reserve", null, Map.of("Idempotency-Key", "pool-key-0001"));
        assertEquals(201, after.status(), after.body());
        assertEquals(2, stock().available());
    }
}
