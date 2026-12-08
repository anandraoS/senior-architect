package com.senior.parcelpath.mvc.support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The courier-planning service of the tests: a JDK {@link HttpServer} on 127.0.0.1 and an ephemeral port that answers
 * {@code GET /courier/{id}/eta?parcel=PP-000050} with the JSON of brief 3.3. The delay and the failure mode can be changed at
 * any time; the counters tell the tests what the application did to it.
 *
 * <p>{@code aborted} counts responses whose write raised an {@link IOException}, that is requests whose client had gone away
 * (check C-11). A kernel accepts the FIRST write to a socket whose peer has already closed it (the reset only comes back
 * afterwards), so the response is written in several small flushed chunks with a short pause in between: the second chunk
 * then fails reliably and an abort is not mistaken for a normal completion. The pause costs a normal request about 30 ms.
 *
 * <p>Every request runs on its own virtual thread, so a long delay never exhausts the fake.
 */
public final class FakeCourier {

    /** What the fake answers with. */
    public enum Mode {
        /** 200 and the JSON of brief 3.3. */
        OK,
        /** 500 with an error body (the application must answer 502 courier_unavailable). */
        HTTP_500,
        /** 200 with a body that is not JSON. */
        GARBAGE,
        /** 200 with valid JSON of the wrong shape (no etaMinutes). */
        WRONG_SHAPE
    }

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final int port;

    private volatile long delayMs;
    private volatile Mode mode = Mode.OK;
    private volatile String lastRequestId;
    private volatile long lastDeadlineHeaderMs = -1;

    private final AtomicInteger requests = new AtomicInteger();
    private final AtomicInteger completed = new AtomicInteger();
    private final AtomicInteger aborted = new AtomicInteger();
    private final AtomicInteger inFlight = new AtomicInteger();

    /** Starts a fake on an ephemeral loopback port; it is stopped by a JVM shutdown hook. */
    public static FakeCourier start() {
        try {
            FakeCourier fake = new FakeCourier();
            Runtime.getRuntime().addShutdownHook(new Thread(fake::stop, "fake-courier-shutdown"));
            return fake;
        } catch (IOException e) {
            throw new UncheckedIOException("the fake courier could not start: " + e, e);
        }
    }

    private FakeCourier() throws IOException {
        InetAddress loopback = InetAddress.getByAddress(new byte[] {127, 0, 0, 1});
        this.server = HttpServer.create(new InetSocketAddress(loopback, 0), 0);
        this.port = server.getAddress().getPort();
        server.createContext("/courier/", this::handle);
        server.setExecutor(executor);
        server.start();
    }

    /** {@code etaMinutes = 15 + (parcelIndex * 7) % 165} (brief 3.3) for a parcel id such as PP-000050. */
    public static int expectedEtaMinutes(String parcelId) {
        int index = Integer.parseInt(parcelId.substring(3));
        return 15 + (index * 7) % 165;
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + port;
    }

    public int port() {
        return port;
    }

    public void delayMs(long value) {
        this.delayMs = value;
    }

    public void mode(Mode value) {
        this.mode = value;
    }

    public int requests() {
        return requests.get();
    }

    public int completed() {
        return completed.get();
    }

    public int aborted() {
        return aborted.get();
    }

    public int inFlight() {
        return inFlight.get();
    }

    /** The X-Request-Id header of the latest request, or null. */
    public String lastRequestId() {
        return lastRequestId;
    }

    /** The X-Deadline-Ms header of the latest request, or -1 when it was absent or not a number. */
    public long lastDeadlineHeaderMs() {
        return lastDeadlineHeaderMs;
    }

    /** Zeroes the counters and restores delay 0 and mode OK. Call it only when {@link #inFlight()} is 0. */
    public void reset() {
        delayMs = 0;
        mode = Mode.OK;
        lastRequestId = null;
        lastDeadlineHeaderMs = -1;
        requests.set(0);
        completed.set(0);
        aborted.set(0);
    }

    /**
     * Waits (bounded) until no request is being served. A request that the application cancelled keeps sleeping in the fake
     * until its delay is over; its abort is counted only then, so the counters must not be reset before that moment.
     */
    public void awaitIdle(Duration limit) {
        Waits.until(limit, () -> inFlight.get() == 0, () -> "the fake courier still serves " + inFlight.get() + " request(s)");
    }

    public void stop() {
        server.stop(0);
        executor.shutdownNow();
    }

    private void handle(HttpExchange exchange) throws IOException {
        requests.incrementAndGet();
        inFlight.incrementAndGet();
        try {
            lastRequestId = exchange.getRequestHeaders().getFirst("X-Request-Id");
            lastDeadlineHeaderMs = parseLong(exchange.getRequestHeaders().getFirst("X-Deadline-Ms"));

            String[] parts = exchange.getRequestURI().getPath().split("/");
            String parcel = queryParam(exchange.getRequestURI().getRawQuery(), "parcel");
            boolean wellFormed = "GET".equals(exchange.getRequestMethod())
                    && parts.length == 4
                    && "eta".equals(parts[3])
                    && parts[2].matches("CR-[0-9]{2}")
                    && parcel != null
                    && parcel.matches("PP-[0-9]{6}");
            if (!wellFormed) {
                write(exchange, 400, "{\"status\":400,\"error\":\"invalid_request\",\"message\":\"bad request\"}");
                return;
            }

            long wait = delayMs;
            if (wait > 0) {
                try {
                    // The delay IS the behaviour of a slow downstream; it is not a synchronisation sleep.
                    Thread.sleep(wait);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }

            switch (mode) {
                case HTTP_500 -> write(exchange, 500,
                        "{\"status\":500,\"error\":\"internal_error\",\"message\":\"simulated failure\"}");
                case GARBAGE -> write(exchange, 200, "<html>this is not json</html>");
                case WRONG_SHAPE -> write(exchange, 200, "{\"courierId\":\"" + parts[2] + "\",\"unexpected\":true}");
                case OK -> write(exchange, 200, "{\"courierId\":\"" + parts[2] + "\",\"parcelId\":\"" + parcel
                        + "\",\"etaMinutes\":" + expectedEtaMinutes(parcel) + "}");
                default -> throw new IllegalStateException("unknown mode " + mode);
            }
        } finally {
            inFlight.decrementAndGet();
            exchange.close();
        }
    }

    /** Writes the answer in four flushed chunks; an IOException means the client was gone (aborted), else completed. */
    private void write(HttpExchange exchange, int status, String body) {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        try {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            OutputStream out = exchange.getResponseBody();
            int chunk = Math.max(1, bytes.length / 4);
            for (int offset = 0; offset < bytes.length; offset += chunk) {
                out.write(bytes, offset, Math.min(chunk, bytes.length - offset));
                out.flush();
                if (offset + chunk < bytes.length) {
                    // Gives the kernel time to deliver a reset from a vanished peer before the next chunk is written.
                    Thread.sleep(10);
                }
            }
            out.close();
            completed.incrementAndGet();
        } catch (IOException e) {
            aborted.incrementAndGet();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static long parseLong(String value) {
        if (value == null) {
            return -1;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String queryParam(String rawQuery, String name) {
        if (rawQuery == null) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(name)) {
                return pair.substring(eq + 1);
            }
        }
        return null;
    }
}
