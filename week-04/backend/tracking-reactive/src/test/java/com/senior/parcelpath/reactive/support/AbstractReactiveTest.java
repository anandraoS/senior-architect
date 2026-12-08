package com.senior.parcelpath.reactive.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.senior.parcelpath.core.service.TrackingService;

/**
 * Shared base of the lab-mode tests of tracking-reactive. The concrete classes declare {@code @SpringBootTest} themselves
 * (same property set, so Spring caches one context for all of them): lab mode on, the test courier token, and the courier base
 * URL pointed at the one {@link FakeCourier} of this JVM (a static, started before any context). Before every test the fixture,
 * the lab statistics and the fake courier are reset, so tests do not depend on each other or on their order.
 */
public abstract class AbstractReactiveTest {

    /** Test constant (not a secret): the courier token of the test contexts. */
    public static final String TOKEN = "test-courier-token-0001";
    /** Property switching lab mode on. */
    public static final String LAB_ON = "parcelpath.lab.enabled=true";
    /** Property that configures {@link #TOKEN}. */
    public static final String TOKEN_PROPERTY = "parcelpath.courier-token=" + TOKEN;
    /** The special parcel with 45 events, IN_TRANSIT, courier CR-01. */
    public static final String PARCEL = "PP-000050";

    /** One fake courier for the whole test JVM; contexts that point at it are shared. */
    protected static final FakeCourier COURIER = FakeCourier.start();

    @DynamicPropertySource
    static void courierProperties(DynamicPropertyRegistry registry) {
        registry.add("parcelpath.courier.base-url", COURIER::baseUrl);
    }

    @LocalServerPort
    protected int port;

    @Autowired
    protected TrackingService trackingService;

    protected HttpSupport http;

    @BeforeEach
    protected void resetState() {
        http = new HttpSupport(port);
        trackingService.reset();
        COURIER.reset();
        assertEquals(200, http.post("/lab/stats/reset", "", Map.of()).status(), "lab stats reset must work in lab mode");
    }

    /** {@code GET /lab/stats?format=flat} parsed into a path to value map. */
    protected Map<String, String> flatStats() {
        HttpSupport.Response response = http.get("/lab/stats?format=flat");
        assertEquals(200, response.status(), response.body());
        Map<String, String> values = new HashMap<>();
        for (String line : response.body().split("\n")) {
            int eq = line.indexOf('=');
            if (eq > 0) {
                values.put(line.substring(0, eq), line.substring(eq + 1));
            }
        }
        return values;
    }

    /** A numeric statistic of the flat format (0 when absent). */
    protected long stat(String key) {
        String value = flatStats().get(key);
        return value == null || value.isEmpty() ? 0 : Long.parseLong(value);
    }

    /** Event body with every field; a null note is left out. */
    protected static String eventBody(String eventId, String status, String location, String note) {
        StringBuilder body = new StringBuilder("{\"eventId\":\"").append(eventId).append("\",\"status\":\"").append(status)
                .append("\",\"location\":\"").append(location).append('"');
        if (note != null) {
            body.append(",\"note\":\"").append(note).append('"');
        }
        return body.append('}').toString();
    }

    /** POST an event with the test token. */
    protected HttpSupport.Response postEvent(String parcelId, String body) {
        return http.post("/api/v1/parcels/" + parcelId + "/events", body, Map.of("X-Courier-Token", TOKEN));
    }
}
