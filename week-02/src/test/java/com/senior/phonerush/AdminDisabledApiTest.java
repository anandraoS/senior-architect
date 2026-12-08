package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport.Response;

/**
 * Secure default: with NO admin token configured (empty value) every admin endpoint answers 503 {@code admin_disabled}, even
 * to a caller that presents a token. Needs its own application context (different properties); the context is closed after
 * the class so its connection pool does not stay open. Shares the schema {@code phonerush_test}; no parallel execution.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "phonerush.admin.token=",
            "phonerush.expiry.worker-enabled=false",
            "phonerush.lab.enabled=false"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(60)
class AdminDisabledApiTest extends AbstractPhoneRushTest {

    private static final String PRESENTED = "presented-token-not-real";

    @Test
    void statsGives503AdminDisabledWithoutAToken() {
        Response response = http.get("/admin/stats");
        assertEquals(503, response.status(), response.body());
        assertTrue(response.bodyContains("\"error\":\"admin_disabled\""), response.body());
    }

    @Test
    void everyAdminEndpointStaysClosedEvenWhenATokenIsPresented() {
        Map<String, String> headers = Map.of("X-Admin-Token", PRESENTED);
        Response stats = http.get("/admin/stats", headers);
        Response expire = http.post("/admin/expire", null, headers);
        Response reset = http.post("/admin/fixture/reset?stock=5&confirm=RESET-PHONERUSH", null, headers);
        for (Response response : new Response[] {stats, expire, reset}) {
            assertEquals(503, response.status(), response.body());
            assertTrue(response.bodyContains("\"error\":\"admin_disabled\""), response.body());
            assertFalse(response.bodyContains(PRESENTED), response.body());
        }
        // The refused reset did not touch the fixture.
        assertEquals(3, stock().total());
    }

    @Test
    void publicEndpointsStillWorkWhileAdminIsDisabled() {
        assertEquals(200, http.get("/products/" + SKU).status());
        assertEquals(200, http.get("/inventory/" + SKU).status());
    }
}
