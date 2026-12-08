package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport.Response;
import com.senior.phonerush.support.JsonText;
import com.senior.phonerush.support.Waits;

/**
 * Deadlines and cancellation: {@code /lab/slow} sets a server-side statement timeout, so PostgreSQL itself cancels a 3 s
 * {@code pg_sleep} after 300 ms (SQLSTATE 57014) and the request is answered 504 {@code deadline_exceeded} long before the
 * statement would have finished. The cancelled connection must go back to the pool. Own context (lab on), closed after the
 * class. Shares the schema {@code phonerush_test}; no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=test-token-not-a-secret",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=true"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class DeadlineCancellationTest extends AbstractPhoneRushTest {

    private static final Duration LIMIT = Duration.ofSeconds(10);

    private String statsBody() {
        return http.get("/admin/stats", Map.of("X-Admin-Token", TOKEN)).body();
    }

    @Test
    void aStatementWithAShortDeadlineIsCancelledAndAnswered504QuicklyInsteadOfRunningFor3Seconds() {
        long start = System.nanoTime();
        Response response = http.get("/lab/slow?ms=3000&deadlineMs=300");
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertEquals(504, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"deadline_exceeded\""), response.body());
        assertFalse(response.bodyContains("Exception"), response.body());
        assertTrue(elapsedMs < 2500, "cancellation took " + elapsedMs + " ms; the statement alone would take 3000 ms");
    }

    @Test
    void afterTheCancellationTheConnectionIsBackInThePoolAndReadsWork() {
        assertEquals(504, http.get("/lab/slow?ms=3000&deadlineMs=300").status());
        Response product = http.get("/products/" + SKU);
        assertEquals(200, product.status(), product.body());
        Waits.until(LIMIT, () -> JsonText.intFieldInSection(statsBody(), "pool", "active") == 0,
                () -> "connection not returned: " + statsBody());
    }

    @Test
    void moreCancellationsThanThePoolSizeNeverLeakAConnection() {
        int poolSize = JsonText.intFieldInSection(statsBody(), "pool", "max");
        for (int i = 0; i < poolSize + 2; i++) {
            Response response = http.get("/lab/slow?ms=2000&deadlineMs=100");
            assertEquals(504, response.status(), "call " + i + ": " + response.body());
        }
        assertEquals(200, http.get("/products/" + SKU).status());
        assertEquals(200, http.get("/inventory/" + SKU).status());
        Waits.until(LIMIT, () -> JsonText.intFieldInSection(statsBody(), "pool", "active") == 0,
                () -> "connections leaked: " + statsBody());
    }

    @Test
    void aStatementThatFinishesBeforeItsDeadlineSucceeds() {
        Response response = http.get("/lab/slow?ms=100&deadlineMs=2000");
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"sleptMs\":100"), response.body());
        assertTrue(response.bodyContains("\"deadlineMs\":2000"), response.body());
        Response noDeadline = http.get("/lab/slow?ms=50");
        assertEquals(200, noDeadline.status(), noDeadline.body());
        assertTrue(noDeadline.bodyContains("\"deadlineMs\":0"), noDeadline.body());
    }

    @Test
    void outOfRangeSlowParametersGive400() {
        assertEquals(400, http.get("/lab/slow?ms=0").status());
        assertEquals(400, http.get("/lab/slow?ms=5001").status());
        assertEquals(400, http.get("/lab/slow?ms=100&deadlineMs=-1").status());
        assertEquals(400, http.get("/lab/slow?ms=100&deadlineMs=5001").status());
    }
}
