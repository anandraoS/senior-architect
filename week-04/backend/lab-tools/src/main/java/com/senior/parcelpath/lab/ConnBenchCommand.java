package com.senior.parcelpath.lab;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;

/**
 * {@code connbench}: sequential GET requests under different connection strategies. GENERATED / NOT EXECUTED.
 *
 * <p>Modes: {@code h1-new} (a fresh TCP connection per request: raw HTTP/1.1 with {@code Connection: close}, only the
 * status line is parsed), {@code h1-keepalive} (one shared JDK HttpClient, HTTP/1.1), {@code h2c} (one shared client
 * asking for HTTP/2 over cleartext through the upgrade), {@code tls-h1-new} (fresh TLS socket per request, ALPN
 * http/1.1, endpoint identification HTTPS), {@code tls-h1} and {@code tls-h2} (shared client with the PEM-trusting
 * {@link SSLContext}). The request is {@code GET /api/v1/parcels/<parcel>/tracking}. Ten warm-up requests are sent
 * first and not measured. {@code ok} counts HTTP 200 answers; every other outcome, including an exception, is an
 * error. Latencies of requests that got an answer feed the percentiles.
 *
 * <p>This is a simple timed loop, not JMH (known limitation 9): numbers are indicative only. The TLS modes require the
 * certificate through {@code --cacert}; nothing else is trusted.
 */
final class ConnBenchCommand {

    private static final int WARMUP = 10;
    private static final int CONNECT_TIMEOUT_MS = 2000;
    private static final int READ_TIMEOUT_MS = 5000;
    private static final String[] MODES = {"h1-new", "h1-keepalive", "h2c", "tls-h1-new", "tls-h1", "tls-h2"};

    private ConnBenchCommand() {
    }

    /** Status code and the HTTP version actually used. */
    private record Outcome(int status, String version) {
    }

    /** One request strategy; closing releases connections. */
    private interface Requester extends AutoCloseable {
        Outcome request() throws Exception;

        @Override
        void close();
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("mode", "base", "requests", "cacert", "parcel"), Set.of());
        String mode = args.requiredChoice("mode", MODES);
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        int requests = args.integer("requests", 200, 1, 100_000);
        String parcel = args.parcel("parcel", "PP-000001");
        boolean tls = mode.startsWith("tls-");
        if (tls && !base.scheme().equals("https")) {
            throw new Args.UsageException("--base must be https:// for mode " + mode);
        }
        if (!tls && !base.scheme().equals("http")) {
            throw new Args.UsageException("--base must be http:// for mode " + mode);
        }
        SSLContext sslContext = null;
        if (tls) {
            sslContext = trustContext(args.required("cacert"));
        }
        String path = "/api/v1/parcels/" + parcel + "/tracking";

        try (Requester requester = create(mode, base, path, sslContext)) {
            for (int i = 0; i < WARMUP; i++) {
                try {
                    requester.request();
                } catch (IOException | RuntimeException e) {
                    // warm-up failures are not measured; a persistent failure shows up as errors below
                }
            }
            long[] latencies = new long[requests];
            int measured = 0;
            int ok = 0;
            int errors = 0;
            Set<String> versions = new TreeSet<>();
            boolean reportedFailure = false;
            long wallStart = System.nanoTime();
            for (int i = 0; i < requests; i++) {
                long start = System.nanoTime();
                try {
                    Outcome outcome = requester.request();
                    latencies[measured++] = System.nanoTime() - start;
                    versions.add(outcome.version());
                    if (outcome.status() == 200) {
                        ok++;
                    } else {
                        errors++;
                    }
                } catch (IOException | RuntimeException e) {
                    errors++;
                    if (!reportedFailure) {
                        reportedFailure = true;
                        err.println("first failure: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                    }
                }
            }
            long wallNanos = System.nanoTime() - wallStart;

            out.println("mode=" + mode);
            out.println("requests=" + requests);
            out.println("ok=" + ok);
            out.println("errors=" + errors);
            out.println("http_version_seen=" + (versions.isEmpty() ? "none" : String.join(",", versions)));
            out.println("elapsed_ms=" + wallNanos / 1_000_000);
            Percentiles.print(out, Arrays.copyOf(latencies, measured));
            out.println("throughput_per_s=" + Percentiles.throughputPerSecond(requests, wallNanos));
        }
        return 0;
    }

    private static SSLContext trustContext(String cacert) throws Exception {
        Path pem;
        try {
            pem = Path.of(cacert);
        } catch (InvalidPathException e) {
            throw new Args.UsageException("--cacert is not a valid path");
        }
        if (!Files.isRegularFile(pem) || !Files.isReadable(pem)) {
            throw new Args.UsageException("--cacert must be a readable certificate file");
        }
        return PemTrust.contextFor(pem);
    }

    private static Requester create(String mode, Loopback.Base base, String path, SSLContext sslContext) {
        switch (mode) {
            case "h1-new":
                return socketRequester(base, path, null);
            case "tls-h1-new":
                return socketRequester(base, path, sslContext);
            case "h1-keepalive":
                return clientRequester(base, path, HttpClient.Version.HTTP_1_1, null);
            case "h2c":
                return clientRequester(base, path, HttpClient.Version.HTTP_2, null);
            case "tls-h1":
                return clientRequester(base, path, HttpClient.Version.HTTP_1_1, sslContext);
            case "tls-h2":
                return clientRequester(base, path, HttpClient.Version.HTTP_2, sslContext);
            default:
                throw new IllegalStateException("unhandled mode " + mode);
        }
    }

    // ---------------------------------------------------------------- shared JDK HttpClient modes

    private static Requester clientRequester(Loopback.Base base, String path, HttpClient.Version version,
                                             SSLContext sslContext) {
        HttpClient.Builder builder = HttpClient.newBuilder()
                .version(version)
                .connectTimeout(Duration.ofMillis(CONNECT_TIMEOUT_MS));
        if (sslContext != null) {
            builder.sslContext(sslContext); // host name verification (HTTPS) stays on: the JDK client does it by default
        }
        HttpClient client = builder.build();
        URI uri = URI.create(base.url() + path);
        return new Requester() {
            @Override
            public Outcome request() throws Exception {
                HttpRequest request = HttpRequest.newBuilder(uri)
                        .version(version)
                        .timeout(Duration.ofMillis(READ_TIMEOUT_MS))
                        .header("Accept", "application/json")
                        .GET().build();
                HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
                return new Outcome(response.statusCode(), versionName(response.version()));
            }

            @Override
            public void close() {
                client.close();
            }
        };
    }

    private static String versionName(HttpClient.Version version) {
        return version == HttpClient.Version.HTTP_2 ? "HTTP/2" : "HTTP/1.1";
    }

    // ---------------------------------------------------------------- raw socket modes (new connection per request)

    private static Requester socketRequester(Loopback.Base base, String path, SSLContext sslContext) {
        byte[] request = ("GET " + path + " HTTP/1.1\r\n"
                + "Host: " + base.host() + ":" + base.port() + "\r\n"
                + "Accept: application/json\r\n"
                + "Connection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
        return new Requester() {
            @Override
            public Outcome request() throws Exception {
                return freshConnection(base, request, sslContext);
            }

            @Override
            public void close() {
                // nothing is kept between requests
            }
        };
    }

    /** One TCP (and optionally TLS) connection, one request, status line parsed, connection closed. */
    private static Outcome freshConnection(Loopback.Base base, byte[] request, SSLContext sslContext)
            throws IOException {
        try (Socket plain = new Socket()) {
            plain.connect(new InetSocketAddress(base.host(), base.port()), CONNECT_TIMEOUT_MS);
            plain.setSoTimeout(READ_TIMEOUT_MS);
            if (sslContext == null) {
                return exchange(plain, request);
            }
            try (SSLSocket ssl = (SSLSocket) sslContext.getSocketFactory()
                    .createSocket(plain, base.host(), base.port(), true)) {
                SSLParameters parameters = ssl.getSSLParameters();
                parameters.setEndpointIdentificationAlgorithm("HTTPS"); // verify the host name against the certificate
                parameters.setApplicationProtocols(new String[] {"http/1.1"});
                ssl.setSSLParameters(parameters);
                ssl.setSoTimeout(READ_TIMEOUT_MS);
                ssl.startHandshake();
                return exchange(ssl, request);
            }
        }
    }

    private static Outcome exchange(Socket socket, byte[] request) throws IOException {
        OutputStream output = socket.getOutputStream();
        output.write(request);
        output.flush();
        InputStream input = new BufferedInputStream(socket.getInputStream());
        int status = parseStatus(readLine(input));
        // Drain the rest (the server closes after the answer because of Connection: close). Closing a socket with
        // unread data would turn the close into a reset and distort the measurement; errors here do not matter.
        try {
            byte[] sink = new byte[4096];
            while (input.read(sink) != -1) {
                // discard
            }
        } catch (IOException ignored) {
            // the status line was already read
        }
        return new Outcome(status, "HTTP/1.1");
    }

    /** Reads one line (up to the line feed, at most 512 bytes) as ASCII without the trailing CR. */
    private static String readLine(InputStream input) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream(64);
        int b;
        while ((b = input.read()) != -1 && b != '\n') {
            if (line.size() >= 512) {
                throw new IOException("status line too long");
            }
            line.write(b);
        }
        if (b == -1 && line.size() == 0) {
            throw new IOException("connection closed before the status line");
        }
        return line.toString(StandardCharsets.US_ASCII).trim();
    }

    /** Parses {@code HTTP/1.1 200 OK} and returns 200. */
    private static int parseStatus(String statusLine) throws IOException {
        String[] parts = statusLine.split(" ", 3);
        if (parts.length < 2 || !parts[0].startsWith("HTTP/")) {
            throw new IOException("not an HTTP status line");
        }
        try {
            return Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            throw new IOException("not an HTTP status line");
        }
    }
}
