package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.Waits;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import tools.jackson.databind.JsonNode;

/**
 * Spring MVC on virtual threads ({@code spring.threads.virtual.enabled=true}, brief 1 runtime mode {@code mvc-virtual}). Whether
 * the property really switches the Tomcat executor to virtual threads is UNVERIFIED (check C-08); the tests that depend on it
 * say so. Own context, closed after the class.
 */
@SpringBootTest(
        classes = ParcelPathMvcApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractMvcTest.P_ADDRESS,
            AbstractMvcTest.P_LAB_ON,
            AbstractMvcTest.P_TOKEN,
            AbstractMvcTest.P_GRPC_PORT,
            "spring.threads.virtual.enabled=true"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class VirtualThreadModeTest extends AbstractMvcTest {

    @Test
    void theStatsReportTheVirtualMode() {
        // Proves: runtime.mode is mvc-virtual and runtime.virtualThreads is true; RuntimeInfo agrees.
        JsonNode runtime = labStats().path("runtime");
        assertEquals("mvc-virtual", Json.str(runtime, "mode"));
        assertEquals(true, runtime.path("virtualThreads").booleanValue());
        assertEquals("mvc-virtual", runtimeInfo.mode());
        assertTrue(runtimeInfo.virtualThreads());
        assertEquals("true", flatStats().get("runtime.virtualThreads"));
    }

    @Test
    void handlerThreadsAreVirtualAfterTwentyRequests() {
        // Proves: C-08 UNVERIFIED: after 20 requests at least one distinct handler thread was virtual.
        for (int i = 0; i < 20; i++) {
            assertEquals(200, http.get(trackingPath("PP-000050")).status(), "request " + i);
        }
        Waits.until(Duration.ofSeconds(3), () -> flatInt("threads.distinctHandlerThreads") >= 1, () -> flatStats().toString());
        int virtual = flatInt("threads.virtualHandlerThreads");
        assertTrue(virtual >= 1, "virtualHandlerThreads = " + virtual + " (C-08 UNVERIFIED): " + flatStats());
    }

    @Test
    void theEtaCallWorksOnVirtualThreads() {
        // Proves: the blocking courier call is unchanged in behaviour on virtual threads: 200 with the formula minutes.
        assertEquals(200, eta("PP-000050", null).status());
        assertEquals(35, Json.num(Json.tree(eta("PP-000050", null).body()), "etaMinutes"));
        // The counter is written by the thread that completes the courier future, just after the handler was released.
        Waits.until(Duration.ofSeconds(3), () -> flatInt("courier.ok") == 2, () -> flatStats().toString());
        assertEquals(2, flatInt("courier.ok"));
    }

    @Test
    void aSlowEtaStillHonoursTheDeadlineOnVirtualThreads() {
        // Proves: virtual threads change the cost of waiting, not the budget: delay 1500 ms, deadline 300 ms is 504 in time.
        FAKE.delayMs(1500);
        long start = System.nanoTime();
        assertEquals(504, eta("PP-000050", "300").status());
        long elapsed = Waits.elapsedMs(start);
        assertTrue(elapsed < 900, "the 504 must arrive within the budget, took " + elapsed + " ms");
    }
}
