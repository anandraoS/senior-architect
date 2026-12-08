package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManagerFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * The local TLS connector (brief 3.6, ADR-011): a throw-away self-signed certificate is generated for this run by the JDK
 * {@code keytool} (PKCS12, RSA 2048, SAN {@code dns:localhost,ip:127.0.0.1}, valid 2 days) into a temporary directory; the
 * keystore password is random, goes to keytool through {@code -storepass:file} and to the application through the Spring
 * environment, and is never printed. The pinned client trusts only the exported PEM. The HTTPS URLs use 127.0.0.1 (covered by
 * the IP SAN) because "localhost" may resolve to ::1 first while the connector listens on IPv4 loopback only.
 *
 * <p>C-05 (ALPN h2 on the additional Tomcat connector) is PREDICTED and asserted in its own test so that a failure there does
 * not hide the other results. Own context, closed after the class.
 */
@SpringBootTest(
        classes = ParcelPathMvcApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractMvcTest.P_ADDRESS,
            AbstractMvcTest.P_LAB_ON,
            AbstractMvcTest.P_TOKEN,
            AbstractMvcTest.P_GRPC_PORT,
            AbstractMvcTest.P_VIRTUAL_OFF,
            "parcelpath.tls.enabled=true",
            "parcelpath.tls.port=0"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Timeout(120)
class TlsTest extends AbstractMvcTest {

    private static Path directory;
    private static Path keystore;
    private static Path certificate;
    private static String keystorePassword;

    /**
     * Generates keystore and certificate once. Called from {@code @BeforeAll} and, because the application context may be
     * created before or after that callback depending on the extension order, also from the property supplier.
     */
    private static synchronized void prepareKeystore() {
        if (directory != null) {
            return;
        }
        try {
            Path dir = Files.createTempDirectory("parcelpath-tls-");
            String password = "pw-" + UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
            Path passwordFile = dir.resolve("pw.txt");
            Files.writeString(passwordFile, password, StandardCharsets.UTF_8);
            Path store = dir.resolve("ks.p12");
            Path pem = dir.resolve("cert.pem");

            keytool("-genkeypair", "-alias", "parcelpath", "-keyalg", "RSA", "-keysize", "2048", "-validity", "2",
                    "-dname", "CN=localhost", "-ext", "SAN=dns:localhost,ip:127.0.0.1", "-storetype", "PKCS12",
                    "-keystore", store.toString(), "-storepass:file", passwordFile.toString());
            keytool("-exportcert", "-rfc", "-alias", "parcelpath", "-keystore", store.toString(),
                    "-storepass:file", passwordFile.toString(), "-file", pem.toString());

            directory = dir;
            keystore = store;
            certificate = pem;
            keystorePassword = password;
        } catch (IOException e) {
            throw new UncheckedIOException("the test keystore could not be generated: " + e, e);
        }
    }

    /** Runs the JDK's own keytool; its output is shown only when it fails (it never contains the password). */
    private static void keytool(String... args) throws IOException {
        Path binDir = Path.of(System.getProperty("java.home"), "bin");
        Path executable = Files.exists(binDir.resolve("keytool.exe")) ? binDir.resolve("keytool.exe") : binDir.resolve("keytool");
        List<String> command = new ArrayList<>();
        command.add(executable.toString());
        command.addAll(List.of(args));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        process.getOutputStream().close();
        try {
            if (!process.waitFor(60, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("keytool did not finish within 60 s");
            }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (process.exitValue() != 0) {
                throw new IOException("keytool " + args[0] + " failed with exit code " + process.exitValue() + ": " + output);
            }
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while waiting for keytool", e);
        }
    }

    @BeforeAll
    static void generateKeystore() {
        prepareKeystore();
    }

    @AfterAll
    static void deleteKeystore() throws IOException {
        if (directory == null) {
            return;
        }
        Files.deleteIfExists(keystore);
        Files.deleteIfExists(certificate);
        Files.deleteIfExists(directory.resolve("pw.txt"));
        Files.deleteIfExists(directory);
    }

    @DynamicPropertySource
    static void tlsProperties(DynamicPropertyRegistry registry) {
        prepareKeystore();
        registry.add("parcelpath.tls.keystore-path", () -> keystore.toString());
        registry.add("parcelpath.tls.keystore-password", () -> keystorePassword);
    }

    /** An SSLContext that trusts exactly the generated certificate and nothing else. */
    private static SSLContext pinnedContext() throws Exception {
        X509Certificate cert;
        try (InputStream in = Files.newInputStream(certificate)) {
            cert = (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(in);
        }
        KeyStore trust = KeyStore.getInstance("PKCS12");
        trust.load(null, null);
        trust.setCertificateEntry("parcelpath", cert);
        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init(trust);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, factory.getTrustManagers(), null);
        return context;
    }

    private HttpClient pinnedClient(HttpClient.Version version) throws Exception {
        return HttpClient.newBuilder().sslContext(pinnedContext()).version(version).connectTimeout(Duration.ofSeconds(5)).build();
    }

    private String httpsUrl(String path) {
        assertTrue(runtimeInfo.tlsPort() > 0, "the TLS connector must be bound: " + runtimeInfo.tlsPort());
        return "https://127.0.0.1:" + runtimeInfo.tlsPort() + path;
    }

    private static boolean hasCause(Throwable failure, Class<? extends Throwable> type) {
        for (Throwable t = failure; t != null; t = t.getCause()) {
            if (type.isInstance(t)) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }

    @Test
    void theRuntimeReportsTheBoundTlsPort() {
        // Proves: parcelpath.tls.port=0 binds an ephemeral port that RuntimeInfo reports, different from the cleartext port.
        assertTrue(runtimeInfo.tlsPort() > 0, "tlsPort " + runtimeInfo.tlsPort());
        assertNotEquals(runtimeInfo.restPort(), runtimeInfo.tlsPort());
    }

    @Test
    void httpsTrackingAnswers200WhenTheCertificateIsPinned() throws Exception {
        // Proves: HTTPS GET tracking answers 200 with the same contract body; the client asks for HTTP/2 (C-05 is the next test).
        Response response = HttpSupport.sendWith(pinnedClient(HttpClient.Version.HTTP_2), httpsUrl("/api/v1/parcels/PP-000050/tracking"));
        assertEquals(200, response.status(), response.body());
        assertTrue(response.bodyContains("\"parcelId\":\"PP-000050\""), response.body());
    }

    @Test
    void httpsNegotiatesHttp2ThroughAlpn() throws Exception {
        // Proves: C-05 PREDICTED: the additional connector offers ALPN h2, so a client that asks for HTTP/2 gets it.
        Response response = HttpSupport.sendWith(pinnedClient(HttpClient.Version.HTTP_2), httpsUrl("/api/v1/parcels/PP-000001/tracking"));
        assertEquals(200, response.status(), response.body());
        assertEquals(HttpClient.Version.HTTP_2, response.version(), "ALPN h2 (C-05 PREDICTED)");
    }

    @Test
    void anHttp11ClientAlsoWorksOverTls() throws Exception {
        // Proves: ALPN falls back to http/1.1 for a client that asks for it, with the same answer.
        Response response = HttpSupport.sendWith(pinnedClient(HttpClient.Version.HTTP_1_1), httpsUrl("/api/v1/parcels/PP-000001/tracking"));
        assertEquals(200, response.status(), response.body());
        assertEquals(HttpClient.Version.HTTP_1_1, response.version());
    }

    @Test
    void theTlsPortServesTheSameBodyAsTheCleartextPort() throws Exception {
        // Proves: brief 3.6: the TLS connector serves the same REST routes with identical content.
        Response secure = HttpSupport.sendWith(pinnedClient(HttpClient.Version.HTTP_1_1), httpsUrl("/api/v1/parcels/PP-000050/history?limit=5"));
        Response plain = http.get("/api/v1/parcels/PP-000050/history?limit=5");
        assertEquals(200, secure.status(), secure.body());
        assertEquals(plain.body(), secure.body());
    }

    @Test
    void aClientWithTheDefaultTrustStoreRejectsTheSelfSignedCertificate() {
        // Proves: known defect 6 / ADR-011: the certificate is trusted only when the PEM is passed explicitly; the JVM's
        // default trust store fails the handshake with an SSLException somewhere in the cause chain.
        HttpClient defaultClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        IOException failure = assertThrows(IOException.class,
                () -> HttpSupport.sendWith(defaultClient, httpsUrl("/api/v1/parcels/PP-000001/tracking")));
        assertTrue(hasCause(failure, SSLException.class), "an SSLException is expected in the cause chain: " + failure);
    }

    @Test
    void plainHttpToTheTlsPortDoesNotSucceed() throws Exception {
        // Proves: cleartext HTTP to the TLS port is not served: an IOException (connection closed) or a non-200 answer.
        HttpClient client = HttpSupport.newClient(HttpClient.Version.HTTP_1_1);
        String url = "http://127.0.0.1:" + runtimeInfo.tlsPort() + "/api/v1/parcels/PP-000001/tracking";
        try {
            Response response = HttpSupport.sendWith(client, url);
            assertNotEquals(200, response.status(), "cleartext must not be served on the TLS port: " + response.body());
        } catch (IOException expected) {
            // closed or reset by the TLS endpoint: the expected outcome
        }
    }

    @Test
    void aTls11ClientFailsTheHandshake() throws Exception {
        // Proves: the connector speaks TLS 1.3 and 1.2 only. A client restricted to TLSv1.1 cannot connect: it fails either
        // inside the JDK (TLS 1.1 is disabled in current JDKs: no appropriate protocol) or in the handshake with the server;
        // both are IOExceptions (SSLHandshakeException is one).
        SSLParameters parameters = new SSLParameters();
        parameters.setProtocols(new String[] {"TLSv1.1"});
        HttpClient client = HttpClient.newBuilder().sslContext(pinnedContext()).sslParameters(parameters)
                .connectTimeout(Duration.ofSeconds(5)).build();
        assertThrows(IOException.class, () -> HttpSupport.sendWith(client, httpsUrl("/api/v1/parcels/PP-000001/tracking")));
    }

    @Test
    void aTls12OnlyClientIsAccepted() throws Exception {
        // Proves: TLS 1.2 is still offered (brief 3.6: TLS 1.3 and 1.2).
        SSLParameters parameters = new SSLParameters();
        parameters.setProtocols(new String[] {"TLSv1.2"});
        HttpClient client = HttpClient.newBuilder().sslContext(pinnedContext()).sslParameters(parameters)
                .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(5)).build();
        Response response = HttpSupport.sendWith(client, httpsUrl("/api/v1/parcels/PP-000001/tracking"));
        assertEquals(200, response.status(), response.body());
    }
}
