package com.senior.pocketbank.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.senior.pocketbank.port.FixtureEngine;
import com.senior.pocketbank.support.HttpSupport.Response;

/**
 * Common base of every Spring test of this project.
 *
 * <p>One real PostgreSQL, one schema ({@code pocketbank_test}): all test classes share the same tables, so they MUST run
 * sequentially (the Surefire default; do not enable JUnit or Surefire parallel execution). Each test starts from a known
 * state: {@code POST /admin/fixture/reset} (ACC-A and ACC-B with 1,000,000 minor units each, ledger and transfers emptied)
 * and {@code POST /admin/stats/reset}.
 *
 * <p>The admin token is NEVER a literal: it is generated at JVM start ({@link #TOKEN}), published to the Spring environment
 * as {@code pocketbank.test.admin-token} through {@code @DynamicPropertySource}, and the contexts map it with the constant
 * {@link #ADMIN_TOKEN_PROPERTY} (a placeholder). A class that wants a different token (for example an empty one) declares its
 * own {@code @SpringBootTest} with a literal {@code pocketbank.admin.token=} instead of that constant.
 *
 * <p>The {@code @SpringBootTest} here (lab mode on, persistence {@code jdbc}) is the shared default: subclasses that do not
 * declare their own annotation reuse ONE cached application context and therefore ONE connection pool. Classes that need
 * different properties declare their own annotation and are marked {@code @DirtiesContext(AFTER_CLASS)} so their pool is
 * closed afterwards and the database never sees more than two pools at once.
 *
 * <p>The database is checked before any context starts: an unreachable database or a missing password fails the class with
 * a clear message (never a skip). Spring Boot 4 has no TestRestTemplate in these tests: they use {@link HttpSupport}.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPocketBankTest.ADMIN_TOKEN_PROPERTY,
            AbstractPocketBankTest.LAB_ENABLED,
            "pocketbank.persistence=jdbc"
        })
public abstract class AbstractPocketBankTest {

    /** Maps the application's admin token to the per-run random token (placeholder resolved by the environment). */
    public static final String ADMIN_TOKEN_PROPERTY = "pocketbank.admin.token=${pocketbank.test.admin-token}";
    /** Lab endpoints on. */
    public static final String LAB_ENABLED = "pocketbank.lab.enabled=true";

    /** Random per JVM run, never a secret of the project and never written anywhere. */
    protected static final String TOKEN = "pbt-" + UUID.randomUUID().toString().replace("-", "");

    protected static final String A = "ACC-A";
    protected static final String B = "ACC-B";
    protected static final long OPENING = 1_000_000L;
    protected static final long STANDARD = 50_000L;

    @Value("${local.server.port}")
    protected int port;

    @Autowired(required = false)
    protected FixtureEngine fixtureEngine;

    protected HttpSupport http;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        DbTestSupport.springProperties().forEach((key, value) -> registry.add(key, () -> value));
        registry.add("pocketbank.test.admin-token", () -> TOKEN);
    }

    @BeforeAll
    protected static void requireDatabase() {
        DbTestSupport.requireDatabase();
    }

    @BeforeEach
    protected void resetSharedState() {
        http = new HttpSupport(port);
        if (adminTokenConfigured()) {
            Response reset = resetFixture(2, OPENING);
            assertEquals(200, reset.status(), "the fixture reset before each test must work: " + reset.body());
            Response stats = http.post("/admin/stats/reset", null, adminHeaders());
            assertEquals(200, stats.status(), "the stats reset before each test must work: " + stats.body());
        } else {
            assertNotNull(fixtureEngine, "a context without admin token needs the FixtureEngine bean to reset the fixture");
            fixtureEngine.reset(OPENING, 2);
        }
    }

    /** False in a context whose admin token is empty (then the fixture is reset through the FixtureEngine bean). */
    protected boolean adminTokenConfigured() {
        return true;
    }

    // ------------------------------------------------------------------ request helpers

    protected static Map<String, String> adminHeaders() {
        return Map.of("X-Admin-Token", TOKEN);
    }

    /** A fresh valid idempotency key (40 characters). */
    protected static String newKey() {
        return "key-" + UUID.randomUUID();
    }

    /** The JSON body of a transfer; {@code extraFields} (already JSON, without braces) is appended when not blank. */
    protected static String transferBody(String from, String to, long amount, String extraFields) {
        String tail = extraFields == null || extraFields.isBlank() ? "" : "," + extraFields;
        return "{\"from\":\"" + from + "\",\"to\":\"" + to + "\",\"amountMinor\":" + amount + tail + "}";
    }

    /** Lab option fields as JSON text; null arguments are left out. */
    protected static String labOptions(String strategy, String isolation, String lockOrder, Integer gapMs, String failAt) {
        List<String> parts = new ArrayList<>();
        if (strategy != null) {
            parts.add("\"strategy\":\"" + strategy + "\"");
        }
        if (isolation != null) {
            parts.add("\"isolation\":\"" + isolation + "\"");
        }
        if (lockOrder != null) {
            parts.add("\"lockOrder\":\"" + lockOrder + "\"");
        }
        if (gapMs != null) {
            parts.add("\"gapMs\":" + gapMs);
        }
        if (failAt != null) {
            parts.add("\"failAt\":\"" + failAt + "\"");
        }
        return String.join(",", parts);
    }

    /** POST /transfers with the given key. */
    protected Response transfer(String key, String from, String to, long amount) {
        return http.post("/transfers", transferBody(from, to, amount, null), Map.of("Idempotency-Key", key));
    }

    /** POST /lab/transfers with the given key and option fields. */
    protected Response labTransfer(String key, String from, String to, long amount, String extraFields) {
        return http.post("/lab/transfers", transferBody(from, to, amount, extraFields), Map.of("Idempotency-Key", key));
    }

    protected Response resetFixture(int accounts, long balanceMinor) {
        return http.post("/admin/fixture/reset?balanceMinor=" + balanceMinor + "&accounts=" + accounts
                + "&confirm=RESET-POCKETBANK", null, adminHeaders());
    }

    protected Response account(String id) {
        Response response = http.get("/accounts/" + id);
        assertEquals(200, response.status(), "GET /accounts/" + id + " -> " + response.body());
        return response;
    }

    protected long balance(String id) {
        return JsonText.longField(account(id).body(), "balanceMinor");
    }

    protected Response reconciliation() {
        Response response = http.get("/audit/reconciliation");
        assertEquals(200, response.status(), "GET /audit/reconciliation -> " + response.body());
        return response;
    }

    /** The reconciliation object of one account id, from the {@code accounts} array. */
    protected static String accountRecon(String reconciliationBody, String id) {
        for (String object : JsonText.arrayObjects(reconciliationBody, "accounts")) {
            if (id.equals(JsonText.stringField(object, "id"))) {
                return object;
            }
        }
        throw new AssertionError("account " + id + " is not in the reconciliation: " + reconciliationBody);
    }

    /** Asserts INV-TOTAL, INV-LEDGER, INV-PAIRED and the sum of balances through the reconciliation endpoint. */
    protected void assertReconciled(String when, long expectedTotalMinor) {
        String body = reconciliation().body();
        String top = JsonText.withoutArray(body, "accounts");
        assertTrue(JsonText.boolField(top, "ok"), "reconciliation must be ok (INV-LEDGER, INV-TOTAL, INV-PAIRED) " + when
                + ": " + body);
        assertTrue(JsonText.boolField(top, "totalOk"), "INV-TOTAL must hold " + when + ": " + body);
        assertEquals(expectedTotalMinor, JsonText.longField(top, "totalBalanceMinor"),
                "INV-TOTAL: the sum of all balances must be unchanged " + when);
        assertEquals(0L, JsonText.longField(top, "unpairedTransfers"), "INV-PAIRED: no unpaired transfer " + when);
        for (String object : JsonText.arrayObjects(body, "accounts")) {
            assertTrue(JsonText.boolField(object, "ok"), "INV-LEDGER per account must hold " + when + ": " + object);
            assertTrue(JsonText.longField(object, "balanceMinor") >= 0, "INV-NONNEG: no negative balance " + when);
        }
    }

    /** Number of ledger entries in the whole system, from the reconciliation. */
    protected long ledgerEntryCount() {
        return JsonText.longField(JsonText.withoutArray(reconciliation().body(), "accounts"), "ledgerEntries");
    }

    /** Asserts that the standard two-account fixture is untouched: opening balances, empty ledger, ok reconciliation. */
    protected void assertNothingWritten(String when) {
        assertEquals(OPENING, balance(A), "ACC-A balance must be unchanged " + when);
        assertEquals(OPENING, balance(B), "ACC-B balance must be unchanged " + when);
        assertEquals(0L, ledgerEntryCount(), "no ledger entry may exist " + when);
        assertEquals("[]", http.get("/accounts/" + A + "/ledger").body().trim(), "ACC-A ledger must be empty " + when);
        assertEquals("[]", http.get("/accounts/" + B + "/ledger").body().trim(), "ACC-B ledger must be empty " + when);
        assertReconciled(when, 2 * OPENING);
    }

    protected Response stats() {
        Response response = http.get("/admin/stats", adminHeaders());
        assertEquals(200, response.status(), "GET /admin/stats -> " + response.body());
        return response;
    }

    /** One counter of the {@code transfers} section of GET /admin/stats. */
    protected int counter(String name) {
        return JsonText.intFieldInSection(stats().body(), "transfers", name);
    }

    /** Polls until the connection pool reports no active connection (all transactions have finished). */
    protected void awaitPoolIdle() {
        Waits.until(Duration.ofSeconds(10),
                () -> JsonText.intFieldInSection(stats().body(), "pool", "active") == 0,
                () -> "the pool still has active connections: " + stats().body());
    }

    /** Runs the same request together on {@code count} threads, alternating A to B and B to A; fresh key per request. */
    protected List<Response> mixedTransfersTogether(int count, long amount, String labFields) {
        List<Callable<Response>> tasks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            boolean forward = i % 2 == 0;
            String from = forward ? A : B;
            String to = forward ? B : A;
            String key = newKey();
            tasks.add(() -> labFields == null
                    ? transfer(key, from, to, amount)
                    : labTransfer(key, from, to, amount, labFields));
        }
        return Concurrent.valuesTogether(tasks);
    }

    /** Number of responses with the given status. */
    protected static int countStatus(List<Response> responses, int status) {
        int count = 0;
        for (Response response : responses) {
            if (response.status() == status) {
                count++;
            }
        }
        return count;
    }

    /** Asserts a standard error body: the three fields and the matching status number. */
    protected static void assertErrorShape(Response response, int status, String code) {
        assertEquals(status, response.status(), "HTTP status: " + response.body());
        assertTrue(response.bodyContains("\"status\":" + status), "body status field must equal " + status + ": " + response.body());
        assertTrue(response.bodyContains("\"error\":\"" + code + "\""), "error code must be " + code + ": " + response.body());
        assertTrue(response.bodyContains("\"message\":\""), "body must carry a message field: " + response.body());
        assertFalse(response.body().isBlank(), "error body must not be empty");
    }
}
