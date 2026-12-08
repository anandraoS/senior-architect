package com.senior.parcelpath.reactive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.Socket;
import java.util.Map;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.senior.parcelpath.reactive.support.AbstractReactiveTest;
import com.senior.parcelpath.reactive.support.HttpSupport.Response;
import com.senior.parcelpath.reactive.support.RawHttp;

/**
 * C-12 (PREDICTED): on the WebFlux runtime a client that disconnects while the courier is still thinking cancels the
 * subscription, and with it the WebClient exchange to the courier. Observable in two places: the runtime counts
 * {@code courier.cancelled}, and the fake courier sees an abort when it finally writes to the closed connection. The MVC
 * runtime does not do this (known defect 7); that contrast is scenario S04-06.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {AbstractReactiveTest.LAB_ON, AbstractReactiveTest.TOKEN_PROPERTY})
class ReactiveCancellationTest extends AbstractReactiveTest {

    /** Polls a condition every 25 ms for at most the given time (the events under test happen on other threads). */
    private static boolean eventually(BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.nanoTime() + timeoutMs * 1_000_000;
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            Thread.sleep(25);
        }
        return condition.getAsBoolean();
    }

    /**
     * Warms the runtime up, makes the courier slow (2000 ms), sends an ETA request over a raw socket, waits until the courier
     * really received the call, lets it think for 200 ms and then closes the socket (the client disconnects).
     */
    private void sendEtaAndDisconnect() throws IOException, InterruptedException {
        Response warm = http.get("/api/v1/parcels/" + PARCEL + "/eta", Map.of("X-Deadline-Ms", "5000"));
        assertEquals(200, warm.status(), "warm-up: " + warm.body());
        COURIER.reset();
        assertEquals(200, http.post("/lab/stats/reset", "", Map.of()).status());
        COURIER.setDelayMs(2000);

        try (Socket socket = RawHttp.connect(port, 2_000)) {
            RawHttp.send(socket, "GET /api/v1/parcels/" + PARCEL + "/eta HTTP/1.1\r\n"
                    + "Host: 127.0.0.1\r\n"
                    + "X-Deadline-Ms: 5000\r\n"
                    + "\r\n");
            assertTrue(eventually(() -> COURIER.requests() >= 1, 2_000), "the courier must receive the call");
            // The 200 ms is the scenario: the client leaves while the courier (delay 2000 ms) is still working.
            Thread.sleep(200);
        }
    }

    @Test
    void aClientDisconnectCancelsTheCourierCall() throws Exception {
        // Proves (PREDICTED, C-12): courier.cancelled reaches 1 within 3 s of the disconnect, and the fake courier sees an
        // abort (its write to the closed connection fails); the call is neither a timeout nor an unavailable courier.
        sendEtaAndDisconnect();
        assertTrue(eventually(() -> stat("courier.cancelled") >= 1, 3_000),
                "courier.cancelled must become >= 1, stats: " + flatStats());
        // The fake only notices when its delay ends (about 1.8 s after the disconnect) and it writes a second time.
        assertTrue(eventually(() -> COURIER.aborted() >= 1, 4_500),
                "the fake courier must see an aborted connection, aborted=" + COURIER.aborted());
        assertEquals(0, stat("courier.timeouts"));
        assertEquals(0, stat("courier.unavailable"));
    }

    @Test
    void aCancelledRequestIsCountedAndReleasesTheInFlightGauge() throws Exception {
        // Proves: the request that lost its client is recorded under the pseudo status 499 and the in-flight gauge returns
        // to 0 (no leak), and the runtime keeps serving.
        sendEtaAndDisconnect();
        assertTrue(eventually(() -> stat("requests.byStatus.499") >= 1, 3_000),
                "the cancelled request must be counted as 499, stats: " + flatStats());
        assertTrue(eventually(() -> stat("requests.inFlight") == 0, 3_000), "in-flight must return to 0: " + flatStats());
        Response tracking = http.get("/api/v1/parcels/" + PARCEL + "/tracking");
        assertEquals(200, tracking.status(), tracking.body());
    }
}
