package com.senior.payplay.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.payplay.core.view.WebhookResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** Plain unit tests of the HTTP-level counters (no Spring): publication order, webhook derivation and the flat format. */
class ServiceStatsTest {

    private static long number(Object value) {
        return ((Number) value).longValue();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    @Test
    @Timeout(60)
    void theRequestTotalIsPublishedLastSoAReaderNeverSeesAHalfUpdatedRequest() throws InterruptedException {
        // Proves: a reader that sees total=N also sees at least N counted statuses (the total is incremented after the status).
        ServiceStats stats = new ServiceStats();
        int requests = 50_000;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<String> violation = new AtomicReference<>();

        Thread writer = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < requests; i++) {
                    stats.requestStarted();
                    stats.requestFinished(i % 2 == 0 ? 200 : 404);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                done.countDown();
            }
        }, "stats-writer");
        writer.start();
        start.countDown();

        while (done.getCount() > 0) {
            Map<String, Object> snapshot = stats.requests(); // total is read first, the statuses after it
            long total = number(snapshot.get("total"));
            long statuses = 0;
            for (Object count : map(snapshot.get("byStatus")).values()) {
                statuses += number(count);
            }
            if (statuses < total) {
                violation.set("total " + total + " published before the statuses " + statuses);
                break;
            }
        }
        assertTrue(done.await(30, TimeUnit.SECONDS));
        writer.join(10_000);
        assertNull(violation.get());
        Map<String, Object> last = stats.requests();
        assertEquals(requests, number(last.get("total")));
        assertEquals(0, number(last.get("inFlight")));
        assertEquals(1, number(last.get("maxInFlight")));
        assertEquals(requests / 2, number(map(last.get("byStatus")).get("200")));
        assertEquals(requests / 2, number(map(last.get("byStatus")).get("404")));
    }

    @Test
    void webhookCountersAreDerivedFromTheResultAndRejectionsAreCountedSeparately() {
        ServiceStats stats = new ServiceStats();
        stats.webhookResult(new WebhookResult("applied", "PAY-000001", "SUCCEEDED", null));
        stats.webhookResult(new WebhookResult("applied", "PAY-000002", "DECLINED", null));
        stats.webhookResult(new WebhookResult("duplicate", "PAY-000001", "SUCCEEDED", null));
        stats.webhookResult(new WebhookResult("ignored", "PAY-000001", "SUCCEEDED", "illegal_transition"));
        stats.webhookResult(new WebhookResult("something-else", null, null, null));
        stats.webhookResult(null);
        stats.webhookRejected();
        stats.webhookRejected();
        stats.webhookRejected();
        stats.replay();

        Map<String, Object> webhooks = stats.webhooks();
        assertEquals(List.of("applied", "duplicate", "ignored", "rejected"), List.copyOf(webhooks.keySet()));
        assertEquals(2, number(webhooks.get("applied")));
        assertEquals(1, number(webhooks.get("duplicate")));
        assertEquals(1, number(webhooks.get("ignored")));
        assertEquals(3, number(webhooks.get("rejected")));
        assertEquals(1, stats.replays());

        stats.resetDomainCounters();
        assertEquals(0, number(stats.webhooks().get("applied")));
        assertEquals(0, stats.replays());
    }

    @Test
    void resetClearsTheCountersAndKeepsTheLiveInFlightGauge() {
        ServiceStats stats = new ServiceStats();
        stats.requestStarted();
        stats.requestStarted();
        stats.requestFinished(200);
        stats.reset();
        Map<String, Object> after = stats.requests();
        assertEquals(0, number(after.get("total")));
        assertEquals(1, number(after.get("inFlight")), "one request is still running");
        assertEquals(1, number(after.get("maxInFlight")), "the live gauge becomes the new maximum");
        assertEquals(0, number(map(after.get("byStatus")).get("200")), "200 is always present");
        stats.requestFinished(500);
        assertEquals(0, number(stats.requests().get("inFlight")));
    }

    @Test
    void theFlatFormatIsSortedPathValueWithListsJoinedAndNullsEmpty() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("b", 2L);
        inner.put("a", true);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("zeta", "last");
        root.put("list", List.of("x", "y", "z"));
        root.put("nothing", null);
        root.put("group", inner);
        root.put("empty", List.of());

        assertEquals("empty=\ngroup.a=true\ngroup.b=2\nlist=x,y,z\nnothing=\nzeta=last\n", ServiceStats.flat(root));
    }
}
