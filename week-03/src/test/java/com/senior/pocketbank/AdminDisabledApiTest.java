package com.senior.pocketbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.pocketbank.support.AbstractPocketBankTest;
import com.senior.pocketbank.support.HttpSupport.Response;

/**
 * Secure default: with NO admin token configured (empty value) every admin endpoint answers 503 {@code admin_disabled},
 * even to a caller that presents a token. Needs its own application context (the token property is the literal empty value
 * here, not the per-run placeholder); the context is closed after the class. The fixture is reset through the
 * {@code FixtureEngine} bean because the HTTP reset is exactly what is disabled. Shares the schema {@code pocketbank_test};
 * no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "pocketbank.admin.token=",
            AbstractPocketBankTest.LAB_ENABLED,
            "pocketbank.persistence=jdbc"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class AdminDisabledApiTest extends AbstractPocketBankTest {

    private static final String PRESENTED = "presented-token-not-real";

    @Override
    protected boolean adminTokenConfigured() {
        return false;
    }

    @Test
    void statsGives503AdminDisabledWithoutAToken() {
        // Proves: an empty configured token disables the admin API instead of accepting any caller.
        Response response = http.get("/admin/stats");
        assertEquals(503, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"admin_disabled\""), response.body());
    }

    @Test
    void everyAdminEndpointStaysClosedEvenWhenATokenIsPresented() {
        // Proves: presenting a token does not help, the token is not echoed, and the refused reset touched nothing.
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
        Map<String, String> headers = Map.of("X-Admin-Token", PRESENTED);
        List<Response> responses = List.of(
                http.get("/admin/stats", headers),
                http.post("/admin/stats/reset", null, headers),
                http.post("/admin/fixture/reset?balanceMinor=1000000&accounts=2&confirm=RESET-POCKETBANK", null, headers));
        for (Response response : responses) {
            assertEquals(503, response.status(), response.body());
            assertTrue(response.bodyContains("\"error\":\"admin_disabled\""), response.body());
            assertFalse(response.bodyContains(PRESENTED), response.body());
        }
        assertEquals(OPENING - STANDARD, balance(A), "the refused reset did not touch the fixture");
    }

    @Test
    void adminDisabledIsReportedBeforeTheConfirmValueIsChecked() {
        // Proves: the disabled check is first: no confirm and no token still yields 503, not 400 or 401.
        Response response = http.post("/admin/fixture/reset", null, Map.of());
        assertEquals(503, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"admin_disabled\""), response.body());
    }

    @Test
    void publicEndpointsStillWorkWhileAdminIsDisabled() {
        // Proves: disabling admin does not disable the business API or the audit.
        assertEquals(200, http.get("/accounts").status());
        assertEquals(200, http.get("/audit/reconciliation").status());
        assertEquals(201, transfer(newKey(), A, B, STANDARD).status());
    }
}
