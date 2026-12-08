package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import com.senior.parcelpath.mvc.support.StandaloneApp;
import com.senior.parcelpath.mvc.support.Waits;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

/**
 * The flawed baseline of brief 3.4 (lab only): with {@code parcelpath.lab.unbounded-courier=true} the ETA call waits for the
 * courier without any timeout, so a 100 ms deadline is ignored (the contrast to EtaTimeoutTest), and the startup check refuses
 * the option when lab mode is off. Own context, closed after the class.
 */
@SpringBootTest(
        classes = ParcelPathMvcApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractMvcTest.P_ADDRESS,
            AbstractMvcTest.P_LAB_ON,
            AbstractMvcTest.P_TOKEN,
            AbstractMvcTest.P_GRPC_PORT,
            AbstractMvcTest.P_VIRTUAL_OFF,
            "parcelpath.lab.unbounded-courier=true"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class UnboundedBaselineTest extends AbstractMvcTest {

    /** The first IllegalStateException in the cause chain (Spring wraps the failure of a bean or runner). */
    private static IllegalStateException illegalState(Throwable failure) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof IllegalStateException e && e.getMessage() != null) {
                String message = e.getMessage().toLowerCase(Locale.ROOT);
                if (message.contains("lab") || message.contains("unbounded")) {
                    return e;
                }
            }
            if (t.getCause() == t) {
                break;
            }
        }
        throw new AssertionError("no IllegalStateException about lab mode or the unbounded courier in the cause chain of "
                + failure, failure);
    }

    @Test
    void theUnboundedBaselineIgnoresTheDeadline() {
        // Proves: S04-05 baseline: courier delay 700 ms, X-Deadline-Ms 100: the answer is 200 and arrives only after the
        // courier did (at least 600 ms), where the bounded default gives 504 after about 100 ms.
        FAKE.delayMs(700);
        long start = System.nanoTime();
        Response response = eta("PP-000050", "100");
        long elapsed = Waits.elapsedMs(start);
        assertEquals(200, response.status(), response.body());
        assertTrue(elapsed >= 600, "the unbounded call must wait for the courier, took " + elapsed + " ms");
        assertEquals(35, Json.num(Json.tree(response.body()), "etaMinutes"));
    }

    @Test
    void theLabStatsReportTheUnboundedChoice() {
        // Proves: runtime.unboundedCourier is true in the effective runtime settings (so a lab run is never mistaken for a safe one).
        assertEquals(true, labStats().path("runtime").path("unboundedCourier").booleanValue());
        assertEquals("true", flatStats().get("runtime.unboundedCourier"));
    }

    @Test
    void theUnboundedBaselineIsRefusedWhileLabModeIsOff() {
        // Proves: brief 3.4: parcelpath.lab.unbounded-courier=true without parcelpath.lab.enabled=true stops the startup with
        // an IllegalStateException (StartupChecks). Plain JUnit test: a web-less second context, command-line arguments
        // (highest precedence; the builder's properties() would only be defaults and never reach the check).
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> StandaloneApp.start(WebApplicationType.NONE, "parcelpath.lab.enabled=false",
                        "parcelpath.lab.unbounded-courier=true").close());
        assertTrue(illegalState(failure) != null);
    }

    @Test
    void theSameOptionStartsWhenLabModeIsOn() {
        // Proves: the refusal is about lab mode only: with parcelpath.lab.enabled=true the option is accepted and effective.
        try (ConfigurableApplicationContext started = StandaloneApp.start(WebApplicationType.NONE,
                "parcelpath.lab.enabled=true", "parcelpath.lab.unbounded-courier=true")) {
            assertTrue(started.isActive(), "the lab-mode context must start");
            assertEquals("true", started.getEnvironment().getProperty("parcelpath.lab.unbounded-courier"));
        }
    }
}
