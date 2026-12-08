package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.RawHttp;
import com.senior.parcelpath.mvc.support.Waits;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Known defect 7 (brief 9): on Spring MVC a REST client disconnect is NOT propagated to the courier call. This test
 * DOCUMENTS A LIMITATION, it does not assert desirable behaviour: it is the PREDICTED behaviour of Tomcat plus a blocking
 * {@code get} in the handler (checks C-09 and C-11), the contrast to gRPC and WebFlux, which do cancel (S04-06). If a future
 * change makes the handler cancel on disconnect, this test fails on purpose and the defect list must be updated.
 *
 * <p>The ETA request carries {@code X-Deadline-Ms: 3000}, above the courier delay of 1000 ms, so the handler thread simply
 * waits for the courier's answer; without that header the 1000 ms default budget would end the call by timeout, which cancels
 * the courier call for a different reason and would make the courier see an abort. Shared application context.
 */
@Timeout(120)
class RestDisconnectIsNotCancelledTest extends AbstractMvcTest {

    @Test
    void aClientThatHangsUpDoesNotCancelTheCourierCall() throws IOException {
        // Proves: PREDICTED limitation: after the client closed its socket, the courier still gets no abort and the
        // application counts no cancellation.
        FAKE.delayMs(1000);
        int port = runtimeInfo.restPort();
        long start = System.nanoTime();
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 3000);
            OutputStream out = socket.getOutputStream();
            out.write(RawHttp.getRequest(port, "/api/v1/parcels/PP-000050/eta", "X-Deadline-Ms: 3000")
                    .getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
            // Hang up only after the courier holds the request (about 200 ms in practice): an asynchronous effect.
            Waits.until(Duration.ofSeconds(3), () -> FAKE.requests() >= 1, () -> "the ETA call never reached the courier");
        }

        // The courier answers after 1000 ms; wait until 1500 ms after the request was sent so that its write has happened.
        // The delay IS the thing under test: an abort, if it were to happen, would be counted at that moment.
        long remaining = 1500 - Waits.elapsedMs(start);
        if (remaining > 0) {
            try {
                Thread.sleep(remaining);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted", e);
            }
        }
        assertEquals(1, FAKE.requests(), "the request reached the courier exactly once");
        assertEquals(0, FAKE.aborted(), "PREDICTED (defect 7): the handler still waits, so the courier is not aborted");
        assertEquals(0, flatInt("courier.cancelled"), "PREDICTED (defect 7): no cancellation is counted on REST/MVC");
    }
}
