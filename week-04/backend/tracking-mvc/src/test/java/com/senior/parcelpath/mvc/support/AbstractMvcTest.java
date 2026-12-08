package com.senior.parcelpath.mvc.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc;
import com.senior.parcelpath.mvc.ParcelPathMvcApplication;
import com.senior.parcelpath.mvc.config.RuntimeInfo;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;

/**
 * Common base of every Spring test of tracking-mvc.
 *
 * <p>The {@code @SpringBootTest} here (lab mode on, platform threads, gRPC on an ephemeral port, the courier token of the
 * tests) is the shared default: subclasses that do not declare their own annotation reuse ONE cached application context.
 * A class that needs other properties declares its own {@code @SpringBootTest} listing the {@code P_*} constants it keeps and
 * is marked {@code @DirtiesContext(AFTER_CLASS)}. The courier base URL is not a constant: it is the ephemeral port of the
 * {@link #FAKE} courier, published through {@code @DynamicPropertySource} (a dynamic property wins over the annotation
 * properties, so a class must not try to override {@code parcelpath.courier.base-url} that way; it starts a
 * {@link StandaloneApp} instead).
 *
 * <p>Each test starts from a known state: the {@code trackingService} bean is reset, the lab statistics are reset through
 * {@code POST /lab/stats/reset} (only when {@link #labEnabled()}), and the fake courier is idle with zeroed counters, delay 0
 * and mode OK. Classes run one after another (Surefire default, no parallel execution): the contexts share the fake courier.
 */
@SpringBootTest(
        classes = ParcelPathMvcApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractMvcTest.P_ADDRESS,
            AbstractMvcTest.P_LAB_ON,
            AbstractMvcTest.P_TOKEN,
            AbstractMvcTest.P_GRPC_PORT,
            AbstractMvcTest.P_VIRTUAL_OFF
        })
public abstract class AbstractMvcTest {

    /** The courier token of the tests. It is a test constant, not a secret of the project. */
    public static final String COURIER_TOKEN = "test-courier-token-0001";

    public static final String P_ADDRESS = "server.address=127.0.0.1";
    public static final String P_LAB_ON = "parcelpath.lab.enabled=true";
    public static final String P_LAB_OFF = "parcelpath.lab.enabled=false";
    public static final String P_TOKEN = "parcelpath.courier-token=" + COURIER_TOKEN;
    public static final String P_GRPC_PORT = "parcelpath.grpc.port=0";
    public static final String P_VIRTUAL_OFF = "spring.threads.virtual.enabled=false";

    /** Metadata key of the REST error code on a failed gRPC call (brief 3.2). */
    public static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("error-code", Metadata.ASCII_STRING_MARSHALLER);

    /** The courier of every context of this JVM, started once on an ephemeral port. */
    protected static final FakeCourier FAKE = FakeCourier.start();

    @Autowired
    protected RuntimeInfo runtimeInfo;

    @Autowired
    protected TrackingService trackingService;

    protected HttpSupport http;

    private final List<ManagedChannel> channels = new ArrayList<>();

    @DynamicPropertySource
    static void courier(DynamicPropertyRegistry registry) {
        registry.add("parcelpath.courier.base-url", FAKE::baseUrl);
    }

    @BeforeEach
    protected void resetSharedState() {
        http = new HttpSupport(runtimeInfo.restPort());
        // A call that the application cancelled keeps sleeping in the fake until its delay is over; wait for it so that its
        // late abort is not counted into the next test.
        FAKE.awaitIdle(Duration.ofSeconds(10));
        trackingService.reset();
        FAKE.reset();
        if (labEnabled()) {
            Response reset = http.post("/lab/stats/reset", null, Map.of());
            assertEquals(200, reset.status(), "the stats reset before each test must work: " + reset.body());
        }
    }

    @AfterEach
    protected void closeChannels() {
        for (ManagedChannel channel : channels) {
            channel.shutdownNow();
            try {
                channel.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        channels.clear();
    }

    /** False in a context without lab endpoints (then the statistics are not reset). */
    protected boolean labEnabled() {
        return true;
    }

    // ------------------------------------------------------------------ REST helpers

    protected static String trackingPath(String parcelId) {
        return "/api/v1/parcels/" + parcelId + "/tracking";
    }

    protected static String historyPath(String parcelId) {
        return "/api/v1/parcels/" + parcelId + "/history";
    }

    protected static String eventsPath(String parcelId) {
        return "/api/v1/parcels/" + parcelId + "/events";
    }

    protected static String etaPath(String parcelId) {
        return "/api/v1/parcels/" + parcelId + "/eta";
    }

    /** GET eta with an optional X-Deadline-Ms header. */
    protected final Response eta(String parcelId, String deadlineMsOrNull) {
        Map<String, String> headers = deadlineMsOrNull == null ? Map.of() : Map.of("X-Deadline-Ms", deadlineMsOrNull);
        return http.get(etaPath(parcelId), headers);
    }

    /** POST a courier event with the valid test token. */
    protected final Response postEvent(String parcelId, String jsonBody) {
        return http.post(eventsPath(parcelId), jsonBody, Map.of("X-Courier-Token", COURIER_TOKEN));
    }

    /** The JSON body of an event; a null {@code note} leaves the property out. Arguments must not need JSON escaping. */
    protected static String eventJson(String eventId, String status, String location, String note) {
        StringBuilder json = new StringBuilder("{\"eventId\":\"").append(eventId)
                .append("\",\"status\":\"").append(status)
                .append("\",\"location\":\"").append(location).append('"');
        if (note != null) {
            json.append(",\"note\":\"").append(note).append('"');
        }
        return json.append('}').toString();
    }

    /** A fresh valid event id (40 characters of [A-Za-z0-9-]). */
    protected static String uniqueEventId() {
        return "evt-" + UUID.randomUUID();
    }

    /** GET tracking, asserting 200, parsed. */
    protected final JsonNode tracking(String parcelId) {
        Response response = http.get(trackingPath(parcelId));
        assertEquals(200, response.status(), "GET " + trackingPath(parcelId) + " -> " + response.body());
        return Json.tree(response.body());
    }

    // ------------------------------------------------------------------ lab statistics helpers

    /** GET /lab/stats?format=flat as a path-to-value map (values as text, a null value is the empty string). */
    protected final Map<String, String> flatStats() {
        Response response = http.get("/lab/stats?format=flat");
        assertEquals(200, response.status(), "GET /lab/stats?format=flat -> " + response.body());
        Map<String, String> map = new LinkedHashMap<>();
        for (String line : response.body().split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            int eq = line.indexOf('=');
            assertTrue(eq > 0, "a flat line must be path=value: '" + line + "'");
            map.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return map;
    }

    /** One integer of the flat statistics; 0 when the key is absent or empty (a counter that never occurred). */
    protected final int flatInt(String key) {
        String value = flatStats().get(key);
        return value == null || value.isBlank() ? 0 : Integer.parseInt(value.trim());
    }

    /** GET /lab/stats parsed. */
    protected final JsonNode labStats() {
        Response response = http.get("/lab/stats");
        assertEquals(200, response.status(), "GET /lab/stats -> " + response.body());
        return Json.tree(response.body());
    }

    // ------------------------------------------------------------------ gRPC helpers

    /** A new plaintext channel to the real gRPC port of the context; closed after the test. */
    protected final ManagedChannel channel() {
        int grpcPort = runtimeInfo.grpcPort();
        assertTrue(grpcPort > 0, "the gRPC server must be running (parcelpath.grpc.port=0 binds an ephemeral port): " + grpcPort);
        ManagedChannel channel = ManagedChannelBuilder.forAddress("127.0.0.1", grpcPort).usePlaintext().build();
        channels.add(channel);
        return channel;
    }

    protected final ParcelTrackingGrpc.ParcelTrackingBlockingStub blockingStub() {
        return ParcelTrackingGrpc.newBlockingStub(channel());
    }

    protected final ParcelTrackingGrpc.ParcelTrackingStub asyncStub() {
        return ParcelTrackingGrpc.newStub(channel());
    }

    /** The {@code error-code} trailer of a failed call, or null. */
    protected static String errorCode(StatusRuntimeException failure) {
        Metadata trailers = failure.getTrailers();
        return trailers == null ? null : trailers.get(ERROR_CODE);
    }
}
