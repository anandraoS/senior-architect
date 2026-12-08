package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import java.io.IOException;
import java.net.http.HttpClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * HTTP/2 over cleartext (h2c) on the REST port (brief 3.1, {@code server.http2.enabled=true}). Whether the JDK
 * {@link HttpClient} upgrade to h2c is accepted by Tomcat 11 is UNVERIFIED (check C-04): the tests assert what is certain
 * (the request is answered, with HTTP/1.1 or HTTP/2) and print the negotiated version so the first run documents the
 * result. Shared application context.
 */
@Timeout(120)
class Http2CleartextTest extends AbstractMvcTest {

    @Test
    void anHttp2ClientIsAnsweredOverCleartext() throws IOException, InterruptedException {
        // Proves: C-04 UNVERIFIED: a client that prefers HTTP/2 gets a 200 over cleartext, whichever version results.
        HttpClient client = HttpSupport.newClient(HttpClient.Version.HTTP_2);
        Response response = HttpSupport.sendWith(client, "http://127.0.0.1:" + runtimeInfo.restPort() + "/api/v1/parcels/PP-000050/tracking");
        System.out.println("Http2CleartextTest: negotiated version over cleartext = " + response.version() + " (C-04 UNVERIFIED)");
        assertEquals(200, response.status(), response.body());
        assertTrue(response.version() == HttpClient.Version.HTTP_1_1 || response.version() == HttpClient.Version.HTTP_2,
                "unexpected version " + response.version());
    }

    @Test
    void bothProtocolVersionsReturnTheSameBody() throws IOException, InterruptedException {
        // Proves: the protocol version changes the framing, never the content.
        String url = "http://127.0.0.1:" + runtimeInfo.restPort() + "/api/v1/parcels/PP-000050/history?limit=10";
        Response h1 = HttpSupport.sendWith(HttpSupport.newClient(HttpClient.Version.HTTP_1_1), url);
        Response h2 = HttpSupport.sendWith(HttpSupport.newClient(HttpClient.Version.HTTP_2), url);
        assertEquals(200, h1.status(), h1.body());
        assertEquals(200, h2.status(), h2.body());
        assertEquals(h1.body(), h2.body());
        assertEquals(HttpClient.Version.HTTP_1_1, h1.version());
    }
}
