package com.senior.parcelpath.reactive.support;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import com.senior.parcelpath.core.domain.ParcelId;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * A fake courier-planning service for the tests: a JDK {@link HttpServer} on an ephemeral loopback port with a settable delay,
 * a failure mode and an abort counter. Its own copy for this module (the real simulator is a separate module).
 *
 * <p>Answer: {@code GET /courier/{courierId}/eta?parcel=PP-000050} gives
 * {@code {"courierId":"CR-01","parcelId":"PP-000050","etaMinutes":N}} with {@code N = 15 + (parcelIndex * 7) % 165}, after
 * sleeping {@code delayMs}. The body is written in two halves with a short pause between them: a client that disconnected
 * while the courier was still thinking makes the second write fail with an {@link IOException} (a first write to a closed
 * socket can still succeed locally), which is counted as {@code aborted} (check C-11 on the JDK server).
 */
public final class FakeCourier implements AutoCloseable {

    /** What the next answers look like. */
    public enum Mode {
        /** Valid ETA JSON. */
        OK,
        /** HTTP 500 with a JSON error body. */
        FAIL_500,
        /** HTTP 200 whose body is not the expected shape (no etaMinutes). */
        BAD_SHAPE
    }

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final AtomicLong requests = new AtomicLong();
    private final AtomicLong completed = new AtomicLong();
    private final AtomicLong aborted = new AtomicLong();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger generation = new AtomicInteger();
    private volatile long delayMs;
    private volatile Mode mode = Mode.OK;
    private volatile String lastRequestId;
    private volatile String lastDeadlineHeader;

    private FakeCourier() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), 0), 0);
        server.createContext("/courier/", this::handle);
        server.setExecutor(executor);
        server.start();
    }

    /** Starts a fake courier on an ephemeral port. */
    public static FakeCourier start() {
        try {
            return new FakeCourier();
        } catch (IOException e) {
            throw new UncheckedIOException("cannot start the fake courier", e);
        }
    }

    public int port() {
        return server.getAddress().getPort();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + port();
    }

    public void setDelayMs(long delayMs) {
        this.delayMs = delayMs;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public long requests() {
        return requests.get();
    }

    public long completed() {
        return completed.get();
    }

    public long aborted() {
        return aborted.get();
    }

    public String lastRequestId() {
        return lastRequestId;
    }

    public String lastDeadlineHeader() {
        return lastDeadlineHeader;
    }

    /** Back to delay 0, mode OK, counters zero. */
    public void reset() {
        generation.incrementAndGet();
        delayMs = 0;
        mode = Mode.OK;
        requests.set(0);
        completed.set(0);
        aborted.set(0);
        lastRequestId = null;
        lastDeadlineHeader = null;
    }

    private void handle(HttpExchange exchange) throws IOException {
        requests.incrementAndGet();
        inFlight.incrementAndGet();
        // A handler that outlives a reset() (a call abandoned by the runtime that is still sleeping) must not touch the
        // counters of the next test: it only counts while the generation it started in is still the current one.
        int generationAtStart = generation.get();
        try (exchange) {
            lastRequestId = exchange.getRequestHeaders().getFirst("X-Request-Id");
            lastDeadlineHeader = exchange.getRequestHeaders().getFirst("X-Deadline-Ms");
            String[] segments = exchange.getRequestURI().getPath().split("/");
            String courierId = segments.length > 2 ? segments[2] : "CR-00";
            String parcelId = queryParcel(exchange.getRequestURI().getRawQuery());
            long delay = delayMs;
            if (delay > 0) {
                try {
                    // The delay IS the slow dependency under test; it runs on a virtual thread of this fake.
                    Thread.sleep(delay);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            Mode current = mode;
            if (current == Mode.FAIL_500) {
                respond(exchange, generationAtStart, 500,
                        "{\"status\":500,\"error\":\"internal_error\",\"message\":\"fake failure\"}");
            } else if (current == Mode.BAD_SHAPE) {
                respond(exchange, generationAtStart, 200,
                        "{\"courierId\":\"" + courierId + "\",\"parcelId\":\"" + parcelId + "\"}");
            } else {
                int eta = 15 + (ParcelId.index(parcelId) * 7) % 165;
                respond(exchange, generationAtStart, 200,
                        "{\"courierId\":\"" + courierId + "\",\"parcelId\":\"" + parcelId + "\",\"etaMinutes\":" + eta + "}");
            }
        } finally {
            inFlight.decrementAndGet();
        }
    }

    private void respond(HttpExchange exchange, int generationAtStart, int status, String body) {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        int half = bytes.length / 2;
        try {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, 0);
            OutputStream out = exchange.getResponseBody();
            out.write(bytes, 0, half);
            out.flush();
            try {
                // Gives a disconnected client's RST time to arrive so that the second write fails (see class comment).
                Thread.sleep(80);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            out.write(bytes, half, bytes.length - half);
            out.flush();
            if (generationAtStart == generation.get()) {
                completed.incrementAndGet();
            }
        } catch (IOException e) {
            if (generationAtStart == generation.get()) {
                aborted.incrementAndGet();
            }
        }
    }

    private static String queryParcel(String rawQuery) {
        if (rawQuery != null) {
            for (String pair : rawQuery.split("&")) {
                if (pair.startsWith("parcel=")) {
                    return pair.substring("parcel=".length());
                }
            }
        }
        return "PP-000001";
    }

    @Override
    public void close() {
        server.stop(0);
        executor.shutdownNow();
    }
}
