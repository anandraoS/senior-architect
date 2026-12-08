package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.RawHttp;
import com.senior.parcelpath.mvc.support.Waits;
import java.io.IOException;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Connection reuse seen from the server (S04-07): {@code connections.distinctRemotePorts} of {@code /lab/stats} is the number
 * of distinct client TCP ports seen on tracking requests, a PROXY for the number of connections (known defect 8). One
 * keep-alive client needs one or two connections for 40 requests; {@code Connection: close} costs one connection per
 * request. Shared application context.
 */
@Timeout(120)
class ConnectionReuseTest extends AbstractMvcTest {

    @Test
    void aKeepAliveClientReusesItsConnection() {
        // Proves: 40 sequential requests of one HTTP/1.1 client use at most 2 distinct client ports (normally 1).
        HttpSupport client = new HttpSupport(runtimeInfo.restPort());
        for (int i = 0; i < 40; i++) {
            Response response = client.get(trackingPath("PP-000050"));
            assertEquals(200, response.status(), "request " + i + ": " + response.body());
        }
        // The counter of the last request is written by the filter after the response left the server: wait (bounded).
        Waits.until(Duration.ofSeconds(3), () -> flatInt("requests.total") == 40, () -> flatStats().toString());
        int ports = flatInt("connections.distinctRemotePorts");
        assertTrue(ports >= 1 && ports <= 2, "40 keep-alive requests used " + ports + " client ports");
        assertEquals(40, flatInt("requests.total"));
    }

    @Test
    void connectionCloseCostsOneConnectionPerRequest() throws IOException {
        // Proves: 20 requests with Connection: close (a restricted header, so raw sockets) show at least 15 distinct client
        // ports (a few may be reused by the operating system, hence the tolerance: defect 8).
        for (int i = 0; i < 20; i++) {
            String raw = RawHttp.roundTrip(runtimeInfo.restPort(),
                    RawHttp.getRequest(runtimeInfo.restPort(), trackingPath("PP-000050")), Duration.ofSeconds(5));
            assertEquals(200, RawHttp.status(raw), "request " + i + ": " + raw);
        }
        int ports = flatInt("connections.distinctRemotePorts");
        assertTrue(ports >= 15, "20 closed connections showed only " + ports + " distinct client ports");
    }
}
