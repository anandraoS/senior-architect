package com.senior.phonerush;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.phonerush.support.AbstractPhoneRushTest;
import com.senior.phonerush.support.HttpSupport.Response;
import com.senior.phonerush.support.JsonText;

/**
 * The lab endpoints, which exist only with {@code phonerush.lab.enabled=true}: context propagation across threads, the
 * pinning pair and parameter validation. Own context (lab on), closed after the class. Platform threads (the default), so
 * {@code virtualThread} is false on the request thread. Shares the schema {@code phonerush_test}; no parallel execution.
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
class LabEndpointsTest extends AbstractPhoneRushTest {

    private static final Pattern UUID_TEXT =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    @Test
    void contextEndpointShowsTheRequestIdSurvivingOnlyOnThreadsThatUsedWrap() {
        Response response = http.get("/lab/context", Map.of("X-Request-Id", "ctx-test-12345"));
        assertEquals(200, response.status(), response.body());
        String body = response.body();
        assertTrue(body.contains("\"requestThread\":\"ctx-test-12345\""), body);
        assertTrue(body.contains("\"naivePlatform\":\"none\""), body);
        assertTrue(body.contains("\"wrappedPlatform\":\"ctx-test-12345\""), body);
        assertTrue(body.contains("\"naiveVirtual\":\"none\""), body);
        assertTrue(body.contains("\"wrappedVirtual\":\"ctx-test-12345\""), body);
        assertEquals("ctx-test-12345", response.header("X-Request-Id"));
    }

    @Test
    void contextEndpointUsesTheGeneratedIdWhenNoneIsSent() {
        Response response = http.get("/lab/context");
        assertEquals(200, response.status(), response.body());
        String requestThread = JsonText.stringField(response.body(), "requestThread");
        assertTrue(UUID_TEXT.matcher(requestThread).matches(), requestThread);
        assertEquals(requestThread, JsonText.stringField(response.body(), "wrappedPlatform"));
        assertEquals(requestThread, JsonText.stringField(response.body(), "wrappedVirtual"));
        assertEquals("none", JsonText.stringField(response.body(), "naivePlatform"));
        assertEquals("none", JsonText.stringField(response.body(), "naiveVirtual"));
        assertEquals(requestThread, response.header("X-Request-Id"));
        assertNotEquals("none", requestThread);
    }

    @Test
    void pinAndNopinReturnTheirVariantNamesAndAVirtualThreadFlag() {
        Response pin = http.get("/lab/pin?ms=20");
        assertEquals(200, pin.status(), pin.body());
        assertTrue(pin.bodyContains("\"variant\":\"synchronized\""), pin.body());
        assertTrue(pin.bodyContains("\"ms\":20"), pin.body());
        assertTrue(Pattern.compile("\"virtualThread\":(true|false)").matcher(pin.body()).find(), pin.body());
        assertTrue(pin.bodyContains("\"virtualThread\":false"), "platform threads are the default: " + pin.body());

        Response nopin = http.get("/lab/nopin?ms=20");
        assertEquals(200, nopin.status(), nopin.body());
        assertTrue(nopin.bodyContains("\"variant\":\"reentrantlock\""), nopin.body());
        assertTrue(nopin.bodyContains("\"ms\":20"), nopin.body());
        assertTrue(Pattern.compile("\"virtualThread\":(true|false)").matcher(nopin.body()).find(), nopin.body());
    }

    @Test
    void msOutOfRangeOrNotANumberGives400() {
        for (String path : new String[] {
            "/lab/pin?ms=0", "/lab/pin?ms=5001", "/lab/nopin?ms=-1", "/lab/nopin?ms=5001", "/lab/hold?ms=0",
            "/lab/hold?ms=5001", "/lab/pin?ms=abc", "/lab/hold"}) {
            Response response = http.get(path);
            assertEquals(400, response.status(), path + " -> " + response.body());
        }
        Response range = http.get("/lab/pin?ms=5001");
        assertTrue(range.bodyContains("\"error\":\"invalid_request\""), range.body());
    }

    @Test
    void holdAndTheProductHoldKnobWorkInLabModeAndAreRangeChecked() {
        Response hold = http.get("/lab/hold?ms=50");
        assertEquals(200, hold.status(), hold.body());
        assertTrue(hold.bodyContains("\"heldMs\":50"), hold.body());

        Response product = http.get("/products/" + SKU + "?holdMs=50");
        assertEquals(200, product.status(), product.body());
        assertTrue(product.bodyContains("\"sku\":\"PHONE-001\""), product.body());

        for (String holdMs : new String[] {"-1", "5001"}) {
            Response bad = http.get("/products/" + SKU + "?holdMs=" + holdMs);
            assertEquals(400, bad.status(), holdMs + " -> " + bad.body());
            assertTrue(bad.bodyContains("\"error\":\"invalid_request\""), bad.body());
        }
    }
}
