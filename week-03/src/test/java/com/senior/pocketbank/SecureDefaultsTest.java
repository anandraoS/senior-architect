package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.DbTestSupport;
import com.senior.pocketbank.support.HttpSupport.Response;

/**
 * The secure defaults, on a context with lab mode OFF: lab endpoints do not exist, only {@code health} and {@code metrics}
 * are exposed by the actuator, the server is bound to loopback and error bodies leak nothing internal. The startup checks
 * start extra application contexts (no web server) through {@link SpringApplicationBuilder} and expect the flawed lab
 * choices to be refused with an {@link IllegalStateException} unless lab mode is on. Shares the schema
 * {@code pocketbank_test}; no parallel execution. Own context, closed after the class.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPocketBankTest.ADMIN_TOKEN_PROPERTY,
            "pocketbank.lab.enabled=false",
            "pocketbank.persistence=jdbc"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class SecureDefaultsTest extends AbstractPocketBankTest {

    @Value("${server.address}")
    private String serverAddress;

    @Autowired
    private ApplicationContext context;

    /**
     * Command-line arguments of a second, web-less application context that talks to the same TEST database (schema
     * {@code pocketbank_test}, never {@code pocketbank}). Every override is a {@code --key=value} argument, which has the
     * HIGHEST precedence: {@code SpringApplicationBuilder.properties(...)} would only set DEFAULT properties (lowest
     * precedence), so {@code application.properties} would silently win and a flawed choice would never reach the check.
     * Each key must appear once (two arguments with the same name are joined into one comma separated value).
     */
    private static String[] standaloneArguments(String... extra) {
        String[] fixed = {
            "spring.main.banner-mode=off",
            "spring.datasource.url=" + DbTestSupport.jdbcUrl(),
            "spring.datasource.username=" + DbTestSupport.USERNAME,
            "spring.datasource.password=" + DbTestSupport.password(),
            "pocketbank.admin.token=",
        };
        String[] all = new String[fixed.length + extra.length];
        System.arraycopy(fixed, 0, all, 0, fixed.length);
        System.arraycopy(extra, 0, all, fixed.length, extra.length);
        for (int i = 0; i < all.length; i++) {
            all[i] = "--" + all[i];
        }
        return all;
    }

    private static ConfigurableApplicationContext start(String... extra) {
        return new SpringApplicationBuilder(PocketBankApplication.class)
                .web(WebApplicationType.NONE)
                .run(standaloneArguments(extra));
    }

    /** The IllegalStateException somewhere in the cause chain of a startup failure (the failure is wrapped by Spring). */
    private static IllegalStateException illegalState(Throwable failure) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof IllegalStateException e && e.getMessage() != null
                    && e.getMessage().toLowerCase(Locale.ROOT).contains("lab")) {
                return e;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        throw new AssertionError("no IllegalStateException about lab mode in the cause chain of " + failure, failure);
    }

    @Test
    void labEndpointsAnswer404WhenLabModeIsOff() {
        // Proves: lab endpoints do not exist without pocketbank.lab.enabled=true (LabDisabledController answers 404 not_found for every method on /lab/**).
        for (String path : List.of("/lab/persistence", "/lab/statement?account=PL-0007&variant=indexed",
                "/lab/isolation-probe?scenario=write-skew&isolation=SERIALIZABLE")) {
            Response response = http.get(path);
            assertEquals(404, response.status(), path + " -> " + response.body());
        }
        Response post = http.post("/lab/transfers", transferBody(A, B, STANDARD, null), Map.of("Idempotency-Key", newKey()));
        assertEquals(404, post.status(), "POST /lab/transfers -> " + post.body());
        assertEquals(OPENING, balance(A), "the 404 did not move money");
    }

    @Test
    void theProductionEndpointIgnoresOrRefusesLabOptions() {
        // Proves: the production endpoint never runs the unsafe strategy or a gap: either 400, or a normal fast, correct transfer.
        // Warm-up: one plain transfer with another key, so the timed call below does not include the cold first request
        // (class loading, connection use, JSON mapping). The fixture is reset before each test, so the balances stay known.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status(), "the warm-up transfer must work");
        String body = transferBody(A, B, STANDARD, labOptions("UNSAFE_READ_MODIFY_WRITE", null, "REQUEST", 2000, "AFTER_DEBIT"));
        long start = System.nanoTime();
        Response response = http.post("/transfers", body, Map.of("Idempotency-Key", newKey()));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertTrue(elapsedMs < 1_900, "a gapMs of 2000 must not be honoured by the production endpoint, took " + elapsedMs + " ms");
        assertTrue(response.status() == 400 || response.status() == 201,
                "either refused (400) or executed as a plain transfer (201): " + response.status() + " " + response.body());
        assertFalse(response.bodyContains("injected_failure"), "failAt must not be honoured: " + response.body());
        if (response.status() == 201) {
            assertFalse(response.bodyContains("UNSAFE_READ_MODIFY_WRITE"),
                    "an executed production transfer must not report the unsafe strategy: " + response.body());
        }
        // The warm-up moved STANDARD once; a 201 of the timed call moved it a second time; a 400 moved nothing.
        long moved = STANDARD * (response.status() == 201 ? 2 : 1);
        assertEquals(OPENING - moved, balance(A), "only plain transfers moved money from ACC-A");
        assertEquals(OPENING + moved, balance(B), "only plain transfers moved money to ACC-B");
        assertReconciled("after lab options were sent to the production endpoint", 2 * OPENING);
    }

    @Test
    void unsafeStrategyAsDefaultFailsStartupWhileLabModeIsOff() {
        // Proves: defect 9: pocketbank.transfer.strategy=UNSAFE_READ_MODIFY_WRITE is refused without lab mode.
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> start("pocketbank.lab.enabled=false", "pocketbank.transfer.strategy=UNSAFE_READ_MODIFY_WRITE").close());
        assertNotNull(illegalState(failure));
    }

    @Test
    void lockOrderRequestAsDefaultFailsStartupWhileLabModeIsOff() {
        // Proves: defect 9: pocketbank.transfer.lock-order=REQUEST (the deadlock-prone order) is refused without lab mode.
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> start("pocketbank.lab.enabled=false", "pocketbank.transfer.lock-order=REQUEST").close());
        assertNotNull(illegalState(failure));
    }

    @Test
    void theSameFlawedDefaultsStartWhenLabModeIsOn() {
        // Proves: the refusal is about lab mode only: with pocketbank.lab.enabled=true the same properties are accepted.
        // The override really reaches the application (command-line arguments): the effective values are read back.
        ConfigurableApplicationContext started = start("pocketbank.lab.enabled=true",
                "pocketbank.transfer.strategy=UNSAFE_READ_MODIFY_WRITE", "pocketbank.transfer.lock-order=REQUEST");
        try {
            assertTrue(started.isActive(), "the lab-mode context must start");
            assertEquals("true", started.getEnvironment().getProperty("pocketbank.lab.enabled"));
            assertEquals("UNSAFE_READ_MODIFY_WRITE", started.getEnvironment().getProperty("pocketbank.transfer.strategy"));
            assertEquals("REQUEST", started.getEnvironment().getProperty("pocketbank.transfer.lock-order"));
        } finally {
            started.close();
        }
    }

    @Test
    void anInvalidPersistenceValueFailsStartup() {
        // Proves: pocketbank.persistence must be jdbc, jpa or mongo; anything else stops the application at startup.
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> start("pocketbank.lab.enabled=false", "pocketbank.persistence=oracle").close());
        boolean found = false;
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (t instanceof IllegalStateException) {
                found = true;
                break;
            }
        }
        assertTrue(found, "an IllegalStateException is expected somewhere in the cause chain: " + failure);
    }

    @Test
    void theServerIsBoundToTheLoopbackAddress() {
        // Proves: server.address is 127.0.0.1 (no external exposure of the admin and lab surface).
        assertEquals("127.0.0.1", serverAddress);
        assertEquals("127.0.0.1", context.getEnvironment().getProperty("server.address"));
    }

    @Test
    void errorBodiesNeverContainDatabaseOrJavaInternals() {
        // Proves: clients never see SQL text, driver names, exception class names or stack traces on forced error paths.
        List<Response> errors = List.of(
                http.get("/accounts/ACC-ZZZ"),
                http.get("/accounts/ACC_A"),
                http.get("/accounts/" + A + "/ledger?limit=abc"),
                http.get("/no/such/path"),
                http.post("/transfers", "{\"from\":", Map.of("Idempotency-Key", newKey())),
                transfer(newKey(), A, B, OPENING + 1),
                transfer(newKey(), A, "ACC-ZZZ", STANDARD),
                http.post("/transfers", transferBody(A, B, STANDARD, null), Map.of()));
        for (Response response : errors) {
            assertTrue(response.status() >= 400 && response.status() < 500, "a client error: " + response.status() + " " + response.body());
            for (String forbidden : List.of("org.postgresql", "SQL", "Exception", "java.lang", "\"trace\"", "stackTrace", "\tat ", "at com.")) {
                assertFalse(response.bodyContains(forbidden), "error body leaks '" + forbidden + "': " + response.body());
            }
        }
    }

    @Test
    void actuatorExposesOnlyHealthAndMetrics() {
        // Proves: health and metrics are served; env, beans, heapdump and the other sensitive endpoints are 404.
        assertEquals(200, http.get("/actuator/health").status());
        assertEquals(200, http.get("/actuator/metrics").status());
        for (String endpoint : List.of("env", "beans", "heapdump", "threaddump", "mappings", "configprops", "loggers", "shutdown")) {
            Response response = http.get("/actuator/" + endpoint);
            assertEquals(404, response.status(), endpoint + " -> " + response.body());
        }
    }
}
