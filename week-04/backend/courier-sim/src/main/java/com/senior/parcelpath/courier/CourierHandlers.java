package com.senior.parcelpath.courier;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * HTTP handlers of the courier simulator (brief 3.3). GENERATED / NOT EXECUTED.
 *
 * <p>Routes: {@code GET /courier/health}, {@code GET /courier/stats}, {@code POST /courier/config?delayMs=N},
 * {@code POST /courier/stats/reset} and the catch-all {@code /courier/} for {@code GET /courier/{id}/eta?parcel=..}.
 * The JDK server matches a context by path PREFIX (longest wins), so every handler also checks the exact path and
 * answers a JSON 404 otherwise. Errors use the contract body {@code {"status":N,"error":"code","message":"text"}}.
 *
 * <p>Threading: the server runs on a virtual-thread-per-task executor (see {@link CourierSimMain}), so the
 * {@link Thread#sleep(long)} that models the slow downstream parks a virtual thread and a long delay never exhausts the
 * simulator. The response is written AFTER the delay: when the client has gone by then the write (or the close) raises
 * an {@link IOException} and the request is counted as {@code aborted}, never as {@code completed}.
 */
final class CourierHandlers {

    /** Upper bound of every delay in milliseconds (query parameter and configuration). */
    static final long MAX_DELAY_MS = 10_000;

    private static final Pattern COURIER_ID = Pattern.compile("^CR-[0-9]{2}$");
    private static final Pattern PARCEL_ID = Pattern.compile("^PP-[0-9]{6}$");
    private static final Pattern DELAY = Pattern.compile("^[0-9]{1,5}$");
    private static final String PREFIX = "/courier/";

    private final CourierStats stats;

    CourierHandlers(CourierStats stats) {
        this.stats = stats;
    }

    /** Registers all contexts on the server (the caller sets the executor and starts it). */
    void register(HttpServer server) {
        server.createContext("/courier/health", this::health);
        server.createContext("/courier/stats", this::statsHandler);
        server.createContext("/courier/stats/reset", this::reset);
        server.createContext("/courier/config", this::config);
        server.createContext(PREFIX, this::eta);
    }

    // ---------------------------------------------------------------- simple endpoints

    private void health(HttpExchange exchange) throws IOException {
        try {
            if (!exactPath(exchange, "/courier/health")) {
                return;
            }
            if (!requireMethod(exchange, "GET")) {
                return;
            }
            sendJson(exchange, 200, "{\"status\":\"UP\"}");
        } finally {
            exchange.close();
        }
    }

    private void statsHandler(HttpExchange exchange) throws IOException {
        try {
            if (!exactPath(exchange, "/courier/stats")) {
                return;
            }
            if (!requireMethod(exchange, "GET")) {
                return; // a "?format=" query is accepted and ignored
            }
            sendJson(exchange, 200, stats.toJson());
        } finally {
            exchange.close();
        }
    }

    private void reset(HttpExchange exchange) throws IOException {
        try {
            if (!exactPath(exchange, "/courier/stats/reset")) {
                return;
            }
            if (!requireMethod(exchange, "POST")) {
                return;
            }
            stats.reset();
            sendJson(exchange, 200, "{\"status\":\"reset\"}");
        } finally {
            exchange.close();
        }
    }

    private void config(HttpExchange exchange) throws IOException {
        try {
            if (!exactPath(exchange, "/courier/config")) {
                return;
            }
            if (!requireMethod(exchange, "POST")) {
                return;
            }
            Map<String, String> query;
            try {
                query = query(exchange.getRequestURI());
            } catch (IllegalArgumentException e) {
                sendError(exchange, 400, "invalid_request", "malformed query string");
                return;
            }
            long delay = parseDelay(query.get("delayMs"));
            if (delay < 0) {
                sendError(exchange, 400, "invalid_request", "delayMs must be an integer between 0 and 10000");
                return;
            }
            stats.setDefaultDelayMs(delay);
            sendJson(exchange, 200, "{\"defaultDelayMs\":" + delay + "}");
        } finally {
            exchange.close();
        }
    }

    // ---------------------------------------------------------------- the ETA endpoint

    private void eta(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            // The context prefix guarantees the path starts with "/courier/"; the shape must be exactly {id}/eta.
            String[] parts = path.substring(PREFIX.length()).split("/", -1);
            if (parts.length != 2 || !parts[1].equals("eta")) {
                sendError(exchange, 404, "not_found", "no such resource");
                return;
            }
            if (!requireMethod(exchange, "GET")) {
                return;
            }
            String courierId = parts[0];
            if (!COURIER_ID.matcher(courierId).matches()) {
                sendError(exchange, 400, "invalid_request", "courier id must look like CR-01");
                return;
            }
            Map<String, String> query;
            try {
                query = query(exchange.getRequestURI());
            } catch (IllegalArgumentException e) {
                sendError(exchange, 400, "invalid_request", "malformed query string");
                return;
            }
            String parcel = query.get("parcel");
            if (parcel == null || !PARCEL_ID.matcher(parcel).matches()) {
                sendError(exchange, 400, "invalid_request", "parcel must look like PP-000050");
                return;
            }
            long delay = stats.defaultDelayMs();
            if (query.containsKey("delayMs")) {
                delay = parseDelay(query.get("delayMs"));
                if (delay < 0) {
                    sendError(exchange, 400, "invalid_request", "delayMs must be an integer between 0 and 10000");
                    return;
                }
            }
            answerAfterDelay(exchange, courierId, parcel, delay);
        } finally {
            exchange.close();
        }
    }

    /**
     * Sleeps, then answers. Counters: requests/inFlight/maxInFlight around the whole handler; completed only after a
     * successful write and close; aborted when either raised an IOException.
     */
    private void answerAfterDelay(HttpExchange exchange, String courierId, String parcel, long delayMs) {
        stats.requestStarted(parseDeadlineHeader(exchange.getRequestHeaders().getFirst("X-Deadline-Ms")));
        try {
            if (delayMs > 0) {
                Thread.sleep(delayMs); // the delay IS the simulated slow downstream; virtual thread, so cheap
            }
            int parcelIndex = Integer.parseInt(parcel.substring(3));
            long etaMinutes = 15 + ((long) parcelIndex * 7) % 165;
            byte[] body = ("{\"courierId\":\"" + courierId + "\",\"parcelId\":\"" + parcel
                    + "\",\"etaMinutes\":" + etaMinutes + "}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            OutputStream out = exchange.getResponseBody();
            // Write the body in two parts with a 2 ms pause. When the client closed its socket during the delay, the
            // first write is accepted by the local TCP stack and only provokes the peer's reset; the second write then
            // fails reliably with an IOException (without the pause the reset can arrive after the last write and the
            // abort would go unnoticed, check C-11).
            int half = body.length / 2;
            out.write(body, 0, half);
            out.flush();
            Thread.sleep(2);
            out.write(body, half, body.length - half);
            out.close();
            stats.completed();
        } catch (IOException e) {
            stats.aborted();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // simulator is stopping: the request is simply dropped
        } finally {
            stats.requestFinished();
        }
    }

    // ---------------------------------------------------------------- helpers

    /** The delay in ms, or -1 when {@code raw} is null, not plain digits or above {@link #MAX_DELAY_MS}. */
    static long parseDelay(String raw) {
        if (raw == null || !DELAY.matcher(raw).matches()) {
            return -1;
        }
        long value = Long.parseLong(raw);
        return value <= MAX_DELAY_MS ? value : -1;
    }

    /** The X-Deadline-Ms header as a non-negative number, otherwise -1 (absent or not a number). */
    static long parseDeadlineHeader(String raw) {
        if (raw == null) {
            return -1;
        }
        try {
            long value = Long.parseLong(raw.trim());
            return value >= 0 ? value : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Parses the raw query string into a map (first occurrence wins); throws IllegalArgumentException on bad escapes. */
    static Map<String, String> query(URI uri) {
        Map<String, String> result = new HashMap<>();
        String raw = uri.getRawQuery();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        for (String pair : raw.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int eq = pair.indexOf('=');
            String key = URLDecoder.decode(eq < 0 ? pair : pair.substring(0, eq), StandardCharsets.UTF_8);
            String value = eq < 0 ? "" : URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            result.putIfAbsent(key, value);
        }
        return result;
    }

    private static boolean exactPath(HttpExchange exchange, String expected) throws IOException {
        if (expected.equals(exchange.getRequestURI().getPath())) {
            return true;
        }
        sendError(exchange, 404, "not_found", "no such resource");
        return false;
    }

    private static boolean requireMethod(HttpExchange exchange, String method) throws IOException {
        if (method.equals(exchange.getRequestMethod())) {
            return true;
        }
        exchange.getResponseHeaders().set("Allow", method);
        sendError(exchange, 405, "method_not_allowed", "use " + method + " for this resource");
        return false;
    }

    private static void sendError(HttpExchange exchange, int status, String code, String message) throws IOException {
        sendJson(exchange, status,
                "{\"status\":" + status + ",\"error\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
