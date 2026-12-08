package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Asserts;
import com.senior.parcelpath.mvc.support.FakeCourier;
import com.senior.parcelpath.mvc.support.HttpSupport;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.StandaloneApp;
import com.senior.parcelpath.mvc.support.Waits;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import tools.jackson.databind.JsonNode;

/**
 * The ETA endpoint against a slow or failing courier (brief 3.4): the formula, the timeout budget (header and default), the
 * 502 and 409 mappings, the headers the courier receives, and the point of the whole lesson: a stuck ETA call does not slow
 * down tracking. All timing tolerances are PREDICTIONS (check C-20). Shared application context.
 */
@Timeout(120)
class EtaTimeoutTest extends AbstractMvcTest {

    @Test
    void anImmediateCourierGivesTheFormulaMinutes() {
        // Proves: 200 EtaView with etaMinutes = 15 + (index * 7) % 165, the parcel's courier and source "courier".
        for (String parcel : List.of("PP-000001", "PP-000010", "PP-000050", "PP-000070")) {
            Response response = eta(parcel, null);
            assertEquals(200, response.status(), parcel + " -> " + response.body());
            JsonNode body = Json.tree(response.body());
            assertEquals(parcel, Json.str(body, "parcelId"));
            int index = Integer.parseInt(parcel.substring(3));
            assertEquals(String.format("CR-%02d", (index % 5) + 1), Json.str(body, "courierId"), parcel);
            assertEquals(15 + (index * 7) % 165, Json.num(body, "etaMinutes"), parcel);
            assertEquals(FakeCourier.expectedEtaMinutes(parcel), Json.num(body, "etaMinutes"));
            assertEquals("courier", Json.str(body, "source"));
        }
        assertEquals(35, Json.num(Json.tree(eta("PP-000050", null).body()), "etaMinutes"));
    }

    @Test
    void aShortDeadlineGives504WithinTheBudget() {
        // Proves: S04-05 / brief 3.4: courier delay 1500 ms, X-Deadline-Ms 300: 504 deadline_exceeded, PREDICTED within
        // budget + 150 ms (asserted at 900 ms to leave slack for a slow machine).
        FAKE.delayMs(1500);
        long start = System.nanoTime();
        Response response = eta("PP-000050", "300");
        long elapsed = Waits.elapsedMs(start);
        Asserts.error(response, 504, "deadline_exceeded");
        assertTrue(elapsed < 900, "the 504 must arrive within the budget, took " + elapsed + " ms");
    }

    @Test
    void theDefaultBudgetGives504AfterAboutOneSecond() {
        // Proves: without X-Deadline-Ms the budget is 1000 ms: courier delay 3000 ms -> 504 in about 1000 ms (+ 500 ms slack).
        FAKE.delayMs(3000);
        long start = System.nanoTime();
        Response response = eta("PP-000050", null);
        long elapsed = Waits.elapsedMs(start);
        Asserts.error(response, 504, "deadline_exceeded");
        assertTrue(elapsed < 1500, "the default budget is 1000 ms, took " + elapsed + " ms");
        assertTrue(elapsed >= 500, "the call must really wait for the courier first, took " + elapsed + " ms");
    }

    @Test
    void aFailingCourierGives502() {
        // Proves: a non-2xx answer of the courier is 502 courier_unavailable (the 500 of the courier is not passed through).
        FAKE.mode(FakeCourier.Mode.HTTP_500);
        Response response = eta("PP-000050", null);
        Asserts.error(response, 502, "courier_unavailable");
        assertEquals(1, FAKE.requests());
    }

    @Test
    void aCourierAnswerOfTheWrongFormIs502() {
        // Proves: brief 3.4: an answer that is not valid JSON of the expected shape is 502 courier_unavailable.
        FAKE.mode(FakeCourier.Mode.GARBAGE);
        Asserts.error(eta("PP-000050", null), 502, "courier_unavailable");
        FAKE.mode(FakeCourier.Mode.WRONG_SHAPE);
        Asserts.error(eta("PP-000050", null), 502, "courier_unavailable");
    }

    @Test
    void aCourierThatRefusesConnectionsGives502() throws IOException {
        // Proves: connection refused is 502 courier_unavailable. The shared courier cannot be stopped without breaking the
        // other tests (a restart on the same port is not guaranteed), so a second application is started whose courier base
        // URL is a port that was bound and closed a moment ago.
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByAddress(new byte[] {127, 0, 0, 1}))) {
            closedPort = socket.getLocalPort();
        }
        try (ConfigurableApplicationContext other = StandaloneApp.start(WebApplicationType.SERVLET,
                "parcelpath.lab.enabled=false", "parcelpath.courier.base-url=http://127.0.0.1:" + closedPort)) {
            HttpSupport otherHttp = new HttpSupport(StandaloneApp.restPort(other));
            Response response = otherHttp.get(etaPath("PP-000050"), Map.of("X-Deadline-Ms", "3000"));
            Asserts.error(response, 502, "courier_unavailable");
            assertEquals(200, otherHttp.get(trackingPath("PP-000050")).status(), "tracking does not need the courier");
        }
    }

    @Test
    void aDeliveredParcelGives409WithoutCallingTheCourier() {
        // Proves: already_delivered 409 from TrackingService.courierFor, before any courier call.
        Asserts.error(eta("PP-000100", null), 409, "already_delivered");
        assertEquals(0, FAKE.requests());
    }

    @Test
    void theCourierReceivesTheRequestIdAndTheRemainingDeadline() {
        // Proves: brief 3.4: the courier request carries X-Request-Id and X-Deadline-Ms: <remaining>, never above the budget.
        Response response = http.get(etaPath("PP-000050"), Map.of("X-Request-Id", "req-eta-0001", "X-Deadline-Ms", "2000"));
        assertEquals(200, response.status(), response.body());
        assertEquals("req-eta-0001", FAKE.lastRequestId());
        long remaining = FAKE.lastDeadlineHeaderMs();
        assertTrue(remaining >= 1 && remaining <= 2000, "the courier sees the remaining budget, not more: " + remaining);
    }

    @Test
    void parallelEtaCallsOverlapInsteadOfQueueing() throws Exception {
        // Proves: eight ETA calls to a courier that needs 400 ms each finish together (about 400 ms), not one after the
        // other (3200 ms): the blocking handler of MVC occupies one thread per call, and the pool has plenty of them.
        FAKE.delayMs(400);
        int calls = 8;
        ExecutorService pool = Executors.newFixedThreadPool(calls);
        try {
            CountDownLatch ready = new CountDownLatch(calls);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Response>> futures = new ArrayList<>();
            for (int i = 0; i < calls; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    return eta("PP-000050", "3000");
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "all callers are ready");
            long start = System.nanoTime();
            go.countDown();
            for (Future<Response> future : futures) {
                Response response = future.get(15, TimeUnit.SECONDS);
                assertEquals(200, response.status(), response.body());
            }
            long elapsed = Waits.elapsedMs(start);
            assertTrue(elapsed < 1600, "eight overlapping 400 ms calls took " + elapsed + " ms");
        } finally {
            pool.shutdownNow();
        }
        assertEquals(calls, FAKE.requests());
    }

    @Test
    void trackingStaysFastWhileAnEtaCallIsStuck() throws Exception {
        // Proves: the lesson of the week: a slow courier holds only the ETA handler. Tracking, which never calls the courier,
        // answers in under 200 ms while an ETA call waits 1500 ms for the courier (run concurrently).
        for (int i = 0; i < 3; i++) {
            assertEquals(200, http.get(trackingPath("PP-000050")).status(), "warm-up");
        }
        FAKE.delayMs(1500);
        CompletableFuture<Response> stuck = CompletableFuture.supplyAsync(() -> eta("PP-000050", "3000"));
        // Wait (bounded) until the courier really holds the call: an asynchronous effect without a completion signal.
        Waits.until(Duration.ofSeconds(3), () -> FAKE.inFlight() >= 1, () -> "the ETA call never reached the courier");

        for (int i = 0; i < 5; i++) {
            long start = System.nanoTime();
            Response tracking = http.get(trackingPath("PP-000050"));
            long elapsed = Waits.elapsedMs(start);
            assertEquals(200, tracking.status(), tracking.body());
            assertTrue(elapsed < 200, "tracking took " + elapsed + " ms while an ETA call was stuck");
        }
        assertEquals(0, FAKE.completed(), "the stuck call was still waiting during the tracking calls");

        Response eta = stuck.get(10, TimeUnit.SECONDS);
        assertEquals(200, eta.status(), "the stuck call finishes normally within its budget: " + eta.body());
    }
}
