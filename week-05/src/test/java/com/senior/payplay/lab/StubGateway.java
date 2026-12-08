package com.senior.payplay.lab;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Test helper: a tiny JDK {@link HttpServer} on 127.0.0.1 (port 0, chosen by the system) that plays the gateway for the
 * Cli tests. Every request is recorded and answered by a rule written by the test. Not a test class.
 * GENERATED / NOT EXECUTED.
 */
final class StubGateway implements AutoCloseable {

    /** One received request. */
    record Seen(String method, String path, String signature, String idempotencyKey, byte[] body) {
        String bodyText() {
            return new String(body, StandardCharsets.UTF_8);
        }
    }

    /** One scripted answer; the body must not be empty. */
    record Answer(int status, String body) {
    }

    /** The scripted behaviour; called from several server threads at once, so it must be thread safe. */
    interface Rule {
        Answer answer(Seen seen);
    }

    private final HttpServer server;
    private final ExecutorService pool = Executors.newFixedThreadPool(16);
    private final List<Seen> seen = new CopyOnWriteArrayList<>();
    private final Rule rule;

    StubGateway(Rule rule) throws IOException {
        this.rule = rule;
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), 0), 64);
        this.server.createContext("/", this::handle);
        this.server.setExecutor(pool);
        this.server.start();
    }

    /** The origin of the stub, for example {@code http://127.0.0.1:51234}. */
    String base() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** A snapshot of the requests received so far, in arrival order. */
    List<Seen> seen() {
        return List.copyOf(seen);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            byte[] body = exchange.getRequestBody().readAllBytes();
            Seen request = new Seen(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
                    exchange.getRequestHeaders().getFirst("X-Provider-Signature"),
                    exchange.getRequestHeaders().getFirst("Idempotency-Key"), body);
            seen.add(request);
            Answer answer = rule.answer(request);
            byte[] out = answer.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(answer.status(), out.length);
            exchange.getResponseBody().write(out);
        }
    }

    @Override
    public void close() {
        server.stop(0);
        pool.shutdownNow();
    }
}
