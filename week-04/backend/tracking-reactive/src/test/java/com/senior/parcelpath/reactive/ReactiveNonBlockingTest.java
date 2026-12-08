package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;

/**
 * The point of the WebFlux runtime: 60 concurrent ETA requests against a courier that needs 500 ms each are all answered
 * together, on a handful of event loop threads. A thread-per-request runtime with 20 threads would need three waves (that is
 * scenario S04-10); here the wall time stays near one courier delay and the number of distinct handler threads is small.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveNonBlockingTest extends AbstractReactiveTest {

    private static final int REQUESTS = 60;

    @Test
    void sixtyConcurrentSlowEtaRequestsShareFewThreads() throws Exception {
        // Proves: all 60 requests are 200 and the whole batch takes less than 3000 ms (one courier delay is 500 ms);
        // distinctHandlerThreads <= max(4, cores) (event loops, not one thread per request); maxInFlight >= 30 shows the requests
        // really overlapped (PREDICTED, check C-13/C-20: depends on the machine, 60 requests were sent at the same instant).
        // Warm-up first so class loading and the first connection are not part of the timed window.
        Response warm = http.get("/api/v1/parcels/" + PARCEL + "/eta", Map.of("X-Deadline-Ms", "5000"));
        assertEquals(200, warm.status(), "warm-up: " + warm.body());
        COURIER.reset();
        COURIER.setDelayMs(500);
        assertEquals(200, http.post("/lab/stats/reset", "", Map.of()).status());

        ExecutorService pool = Executors.newFixedThreadPool(REQUESTS);
        try {
            CountDownLatch ready = new CountDownLatch(REQUESTS);
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < REQUESTS; i++) {
                results.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return http.get("/api/v1/parcels/" + PARCEL + "/eta", Map.of("X-Deadline-Ms", "5000")).status();
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "all client threads must be ready");
            long begin = System.nanoTime();
            start.countDown();
            for (Future<Integer> result : results) {
                assertEquals(200, result.get(20, TimeUnit.SECONDS));
            }
            long elapsedMs = (System.nanoTime() - begin) / 1_000_000;
            assertTrue(elapsedMs < 3_000, "60 concurrent 500 ms calls must finish in one wave, took " + elapsedMs + " ms");
        } finally {
            pool.shutdownNow();
        }

        Map<String, String> stats = flatStats();
        long threads = Long.parseLong(stats.get("threads.distinctHandlerThreads"));
        long maxInFlight = Long.parseLong(stats.get("requests.maxInFlight"));
        // The structural bound: Reactor Netty runs max(4, availableProcessors) event loop threads (reactor.netty.ioWorkerCount),
        // so the handlers can never use more distinct threads than that, however many requests are in flight. A fixed "16"
        // would fail on a machine with more than 16 cores although nothing blocks.
        int eventLoops = Math.max(4, Runtime.getRuntime().availableProcessors());
        assertTrue(threads >= 1 && threads <= eventLoops, "distinct handler threads: " + threads + ", event loops: " + eventLoops);
        assertEquals("0", stats.get("threads.virtualHandlerThreads"));
        assertTrue(maxInFlight >= 30, "requests must overlap, maxInFlight was " + maxInFlight);
        assertEquals(REQUESTS, Long.parseLong(stats.get("requests.total")));
        assertEquals(REQUESTS, Long.parseLong(stats.get("courier.ok")));
        assertEquals(REQUESTS, Long.parseLong(stats.get("requests.byStatus.200")));
    }
}
