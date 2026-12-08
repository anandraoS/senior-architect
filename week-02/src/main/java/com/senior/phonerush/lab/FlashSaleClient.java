package com.senior.phonerush.lab;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The flash-sale shopper flow over HTTP for scenarios S02-01 .. S02-03: N shoppers add a phone to a cart, then all try
 * to reserve it at the same moment. The tool only REPORTS what happened; the scenario scripts assert on the output.
 *
 * <p>Command line:
 * <pre>
 *   --base URL            default http://127.0.0.1:20201 (loopback only: 127.0.0.1, localhost or [::1]; http only)
 *   --shoppers N          1..200, default 10; shopper ids are S001, S002, ...
 *   --sku SKU             default PHONE-001 (1..64 characters of letters, digits, _ and -)
 *   --qty Q               1..10, default 1 (the server accepts 1..2; anything else is a 400 reported as a failed cart)
 *   --key-mode unique|same|per-shopper   default unique
 *   --run-id TEXT         default run1 (1..32 characters of letters, digits, _ and -); makes keys deterministic
 *   --repeat-same-key N   1..10, default 1: each shopper sends its reserve request N times with the same key
 *   --sequential          flag: send the reserve calls one after another instead of releasing them together
 *   --stock-check         flag: after the tally, GET /inventory/{sku} and print inventory_* lines
 *   --timeout-ms N        100..60000, default 10000 (per request)
 * </pre>
 * {@code shoppers * repeat-same-key} is limited to 1000 concurrent requests.
 *
 * <p>Idempotency keys (always 8..64 characters of {@code [A-Za-z0-9_-]}, as the server requires):
 * <ul>
 *   <li>{@code unique}: {@code flash-<runId>-<NNN>} where NNN is the 3-digit shopper index; different per shopper,
 *       deterministic for a given run id.</li>
 *   <li>{@code same}: {@code flash-<runId>-shared}, ONE key for all shoppers. The first request wins; the others
 *       should get 422 idempotency_key_reused, and exactly one unit should be reserved.</li>
 *   <li>{@code per-shopper}: {@code shopper-<S###>}, derived from the shopper id only (the run id is ignored), so
 *       running the client again replays the earlier reservations instead of creating new ones.</li>
 * </ul>
 * With {@code --repeat-same-key N > 1} every shopper's N requests use that shopper's key (concurrent duplicate-key
 * test: one 201, the rest replays or in-flight conflicts).
 *
 * <p>Flow. Step 1 (sequential, one shopper at a time, so connection limits do not distort setup):
 * {@code PUT /carts/S001/items/<sku>} body {@code {"qty":Q}}, 200 expected. When EVERY cart fails the tool prints the
 * summary (with {@code reserve_requests=0}) and exits 1 without reserving. Otherwise step 2 runs for ALL shoppers
 * (a shopper whose cart failed will typically show up as {@code other}, from a 404 cart_empty): each request is
 * {@code POST /checkout/<id>/reserve} with header {@code Idempotency-Key}. Unless {@code --sequential}, all requests
 * are created first, wait on a start gate (a {@link CountDownLatch}) and are released together; each request runs on its
 * own virtual thread. Step 3 tallies.
 *
 * <p>Response parsing is plain regex extraction, NOT a JSON parser. Assumptions: the body is a flat JSON object with
 * double-quoted keys; string values contain no escaped quotes (true for ids, codes and enum names); the error body is
 * {@code {"status":409,"error":"out_of_stock","message":"..."}} ({@code "error":"..."} is read); a reservation body
 * contains {@code "reservationId":"<uuid>"} and {@code "replayed":true|false}; the inventory body contains numeric
 * {@code total}, {@code available}, {@code reserved}, {@code confirmed} and boolean {@code reconciled}. The first 8192
 * characters of a body are examined. The {@code "status"} field of the body is not used: classification uses the HTTP
 * status code plus the {@code error} code.
 *
 * <p>Output (one {@code key=value} per line):
 * <ul>
 *   <li>{@code base}, {@code shoppers}, {@code sku}, {@code qty}, {@code key_mode}, {@code run_id},
 *       {@code repeat_same_key}, {@code sequential}: configuration echoed.</li>
 *   <li>{@code carts_ok} (HTTP 200), {@code carts_failed} (anything else, including timeouts).</li>
 *   <li>{@code reserve_requests}: reserve requests issued (shoppers * repeat-same-key); the next eight keys partition
 *       them: {@code reserved} (HTTP 201), {@code replayed} (HTTP 200 whose body has {@code "replayed":true}),
 *       {@code out_of_stock} (409 with error out_of_stock), {@code already_reserved} (409 with error
 *       already_reserved), {@code key_reused} (422 with error idempotency_key_reused), {@code rejected_503} (any 503:
 *       admission_rejected or db_busy), {@code deadline_504} (any 504), {@code other} (everything else, including
 *       timeouts and connection errors); when {@code other > 0}, {@code other_status_<code>} lines give the HTTP status
 *       breakdown ({@code timeout} and {@code connection_error} for requests without a response).</li>
 *   <li>{@code distinct_reservation_ids}: number of distinct reservationId values seen in 201 and replayed 200 bodies,
 *       then one line {@code reservation_id=<id> shopper=<S###>} per id, sorted by id (shopper = the shopper whose
 *       request first returned that id, in shopper order).</li>
 *   <li>With {@code --stock-check}: {@code inventory_total}, {@code inventory_available}, {@code inventory_reserved},
 *       {@code inventory_confirmed}, {@code inventory_reconciled}, or {@code inventory_check=failed}.</li>
 * </ul>
 *
 * <p>Exit status: 0 when the run completed (whatever the outcomes), 2 on usage errors (including a refused
 * non-loopback target), 1 when cart setup failed for every shopper.
 */
public final class FlashSaleClient {

    private static final Pattern SKU = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern RUN_ID = Pattern.compile("[A-Za-z0-9_-]{1,32}");
    private static final int MAX_REQUESTS = 1_000;
    private static final int MAX_BODY_CHARS = 8_192;
    private static final int STATUS_TIMEOUT = -2;
    private static final int STATUS_CONNECTION_ERROR = -1;

    private record Config(String origin, int shoppers, String sku, int qty, String keyMode, String runId,
                          int repeat, boolean sequential, boolean stockCheck, long timeoutMs) {
    }

    /** One finished HTTP exchange; status is negative when no response arrived. */
    private record Outcome(int shopperIndex, int status, String body) {
    }

    private FlashSaleClient() {
    }

    public static void main(String[] args) throws InterruptedException {
        Config config;
        try {
            config = parseConfig(args);
        } catch (IllegalArgumentException e) {
            usage(e.getMessage());
            return;
        }
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .proxy(HttpClient.Builder.NO_PROXY)
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofMillis(Math.min(config.timeoutMs(), 5_000L)))
                .build();
        int exitCode = run(config, client);
        System.out.flush();
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    private static void usage(String message) {
        System.err.println("error: " + message);
        System.err.println("usage: FlashSaleClient [--base URL] [--shoppers 1..200] [--sku SKU] [--qty 1..10]");
        System.err.println("       [--key-mode unique|same|per-shopper] [--run-id TEXT] [--repeat-same-key 1..10]");
        System.err.println("       [--sequential] [--stock-check] [--timeout-ms 100..60000]");
        System.err.println("       --base must be http://127.0.0.1:PORT, http://localhost:PORT or http://[::1]:PORT");
        System.exit(2);
    }

    private static Config parseConfig(String[] args) {
        Cli cli = Cli.parse(args,
                Set.of("base", "shoppers", "sku", "qty", "key-mode", "run-id", "repeat-same-key", "timeout-ms"),
                Set.of("sequential", "stock-check"));
        String origin = LoadGenerator.requireLoopback(cli.string("base", "http://127.0.0.1:20201"));
        int shoppers = cli.integer("shoppers", 10, 1, 200);
        String sku = cli.string("sku", "PHONE-001");
        if (!SKU.matcher(sku).matches()) {
            throw new IllegalArgumentException("--sku must be 1..64 characters of letters, digits, _ and -");
        }
        int qty = cli.integer("qty", 1, 1, 10);
        String keyMode = cli.string("key-mode", "unique");
        switch (keyMode) {
            case "unique", "same", "per-shopper" -> {
            }
            default -> throw new IllegalArgumentException("--key-mode must be unique, same or per-shopper");
        }
        String runId = cli.string("run-id", "run1");
        if (!RUN_ID.matcher(runId).matches()) {
            throw new IllegalArgumentException("--run-id must be 1..32 characters of letters, digits, _ and -");
        }
        int repeat = cli.integer("repeat-same-key", 1, 1, 10);
        if ((long) shoppers * repeat > MAX_REQUESTS) {
            throw new IllegalArgumentException("--shoppers times --repeat-same-key must not exceed " + MAX_REQUESTS);
        }
        long timeoutMs = cli.integer("timeout-ms", 10_000, 100, 60_000);
        return new Config(origin, shoppers, sku, qty, keyMode, runId, repeat, cli.flag("sequential"),
                cli.flag("stock-check"), timeoutMs);
    }

    // ------------------------------------------------------------------------------------------------- the flow

    private static int run(Config config, HttpClient client) throws InterruptedException {
        // Step 1: carts, one shopper at a time.
        int cartsOk = 0;
        int cartsFailed = 0;
        for (int i = 1; i <= config.shoppers(); i++) {
            Outcome outcome = send(client, cartRequest(config, i), i, config.timeoutMs());
            if (outcome.status() == 200) {
                cartsOk++;
            } else {
                cartsFailed++;
            }
        }

        // Step 2: reserve, all released together unless --sequential.
        Outcome[] outcomes = new Outcome[0];
        if (cartsOk > 0) {
            outcomes = config.sequential() ? reserveSequentially(config, client) : reserveTogether(config, client);
        }

        // Step 3: tally.
        int reserved = 0;
        int replayed = 0;
        int outOfStock = 0;
        int alreadyReserved = 0;
        int keyReused = 0;
        int rejected503 = 0;
        int deadline504 = 0;
        int other = 0;
        Map<Integer, Integer> otherStatuses = new TreeMap<>();
        Map<String, String> reservationShopper = new TreeMap<>();
        for (Outcome outcome : outcomes) {
            int status = outcome.status();
            String error = jsonString(outcome.body(), "error");
            if (status == 201) {
                reserved++;
                rememberReservation(reservationShopper, outcome);
            } else if (status == 200 && "true".equals(jsonBoolean(outcome.body(), "replayed"))) {
                replayed++;
                rememberReservation(reservationShopper, outcome);
            } else if (status == 409 && "out_of_stock".equals(error)) {
                outOfStock++;
            } else if (status == 409 && "already_reserved".equals(error)) {
                alreadyReserved++;
            } else if (status == 422 && "idempotency_key_reused".equals(error)) {
                keyReused++;
            } else if (status == 503) {
                rejected503++;
            } else if (status == 504) {
                deadline504++;
            } else {
                other++;
                otherStatuses.merge(status, 1, Integer::sum);
            }
        }

        System.out.println("base=" + config.origin());
        System.out.println("shoppers=" + config.shoppers());
        System.out.println("sku=" + config.sku());
        System.out.println("qty=" + config.qty());
        System.out.println("key_mode=" + config.keyMode());
        System.out.println("run_id=" + config.runId());
        System.out.println("repeat_same_key=" + config.repeat());
        System.out.println("sequential=" + config.sequential());
        System.out.println("carts_ok=" + cartsOk);
        System.out.println("carts_failed=" + cartsFailed);
        System.out.println("reserve_requests=" + outcomes.length);
        System.out.println("reserved=" + reserved);
        System.out.println("replayed=" + replayed);
        System.out.println("out_of_stock=" + outOfStock);
        System.out.println("already_reserved=" + alreadyReserved);
        System.out.println("key_reused=" + keyReused);
        System.out.println("rejected_503=" + rejected503);
        System.out.println("deadline_504=" + deadline504);
        System.out.println("other=" + other);
        for (Map.Entry<Integer, Integer> entry : otherStatuses.entrySet()) {
            String name = entry.getKey() == STATUS_TIMEOUT ? "timeout"
                    : entry.getKey() == STATUS_CONNECTION_ERROR ? "connection_error" : Integer.toString(entry.getKey());
            System.out.println("other_status_" + name + "=" + entry.getValue());
        }
        System.out.println("distinct_reservation_ids=" + reservationShopper.size());
        for (Map.Entry<String, String> entry : reservationShopper.entrySet()) {
            System.out.println("reservation_id=" + entry.getKey() + " shopper=" + entry.getValue());
        }
        if (config.stockCheck()) {
            printInventory(config, client);
        }
        return cartsOk == 0 ? 1 : 0;
    }

    private static void rememberReservation(Map<String, String> reservationShopper, Outcome outcome) {
        String id = jsonString(outcome.body(), "reservationId");
        if (id != null) {
            reservationShopper.putIfAbsent(id, shopperId(outcome.shopperIndex()));
        }
    }

    private static Outcome[] reserveSequentially(Config config, HttpClient client) throws InterruptedException {
        int total = config.shoppers() * config.repeat();
        Outcome[] outcomes = new Outcome[total];
        for (int task = 0; task < total; task++) {
            int shopper = task / config.repeat() + 1;
            outcomes[task] = send(client, reserveRequest(config, shopper), shopper, config.timeoutMs());
        }
        return outcomes;
    }

    private static Outcome[] reserveTogether(Config config, HttpClient client) throws InterruptedException {
        int total = config.shoppers() * config.repeat();
        CountDownLatch ready = new CountDownLatch(total);
        CountDownLatch go = new CountDownLatch(1);
        Outcome[] outcomes = new Outcome[total];
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Outcome>> futures = new ArrayList<>(total);
            for (int task = 0; task < total; task++) {
                final int shopper = task / config.repeat() + 1;
                Callable<Outcome> work = () -> {
                    ready.countDown();
                    try {
                        go.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return new Outcome(shopper, STATUS_CONNECTION_ERROR, "");
                    }
                    return send(client, reserveRequest(config, shopper), shopper, config.timeoutMs());
                };
                futures.add(executor.submit(work));
            }
            if (!ready.await(30, TimeUnit.SECONDS)) {
                System.err.println("warning: not every request reached the start gate within 30 s; releasing anyway");
            }
            go.countDown();
            long waitMs = config.timeoutMs() + 30_000L;
            for (int task = 0; task < total; task++) {
                int shopper = task / config.repeat() + 1;
                try {
                    outcomes[task] = futures.get(task).get(waitMs, TimeUnit.MILLISECONDS);
                } catch (ExecutionException | TimeoutException e) {
                    outcomes[task] = new Outcome(shopper, STATUS_CONNECTION_ERROR, "");
                }
            }
        }
        return outcomes;
    }

    // ---------------------------------------------------------------------------------------------- requests

    private static String shopperId(int index) {
        return String.format(Locale.ROOT, "S%03d", index);
    }

    private static String keyFor(Config config, int shopperIndex) {
        return switch (config.keyMode()) {
            case "same" -> "flash-" + config.runId() + "-shared";
            case "per-shopper" -> "shopper-" + shopperId(shopperIndex);
            default -> "flash-" + config.runId() + "-" + String.format(Locale.ROOT, "%03d", shopperIndex);
        };
    }

    private static HttpRequest cartRequest(Config config, int shopperIndex) {
        return HttpRequest.newBuilder(URI.create(config.origin() + "/carts/" + shopperId(shopperIndex)
                        + "/items/" + config.sku()))
                .timeout(Duration.ofMillis(config.timeoutMs()))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString("{\"qty\":" + config.qty() + "}"))
                .build();
    }

    private static HttpRequest reserveRequest(Config config, int shopperIndex) {
        return HttpRequest.newBuilder(URI.create(config.origin() + "/checkout/" + shopperId(shopperIndex) + "/reserve"))
                .timeout(Duration.ofMillis(config.timeoutMs()))
                .header("Idempotency-Key", keyFor(config, shopperIndex))
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
    }

    /** Sends one request; never throws except for interruption. No response means a negative status. */
    private static Outcome send(HttpClient client, HttpRequest request, int shopperIndex, long timeoutMs)
            throws InterruptedException {
        try {
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String body = response.body();
            if (body == null) {
                body = "";
            } else if (body.length() > MAX_BODY_CHARS) {
                body = body.substring(0, MAX_BODY_CHARS);
            }
            return new Outcome(shopperIndex, response.statusCode(), body);
        } catch (HttpTimeoutException e) {
            return new Outcome(shopperIndex, STATUS_TIMEOUT, "");
        } catch (IOException | RuntimeException e) {
            return new Outcome(shopperIndex, STATUS_CONNECTION_ERROR, "");
        }
    }

    private static void printInventory(Config config, HttpClient client) throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(config.origin() + "/inventory/" + config.sku()))
                .timeout(Duration.ofMillis(config.timeoutMs()))
                .header("Accept", "application/json")
                .GET()
                .build();
        Outcome outcome = send(client, request, 0, config.timeoutMs());
        String total = jsonNumber(outcome.body(), "total");
        String available = jsonNumber(outcome.body(), "available");
        if (outcome.status() != 200 || total == null || available == null) {
            System.out.println("inventory_check=failed");
            return;
        }
        System.out.println("inventory_total=" + total);
        System.out.println("inventory_available=" + available);
        System.out.println("inventory_reserved=" + orUnknown(jsonNumber(outcome.body(), "reserved")));
        System.out.println("inventory_confirmed=" + orUnknown(jsonNumber(outcome.body(), "confirmed")));
        System.out.println("inventory_reconciled=" + orUnknown(jsonBoolean(outcome.body(), "reconciled")));
    }

    private static String orUnknown(String value) {
        return value == null ? "unknown" : value;
    }

    // ------------------------------------------------------------------------------------ response extraction

    private static String extract(String body, String key, String valuePattern) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*" + valuePattern).matcher(body);
        return matcher.find() ? matcher.group(1) : null;
    }

    /** Value of {@code "key":"..."}, or null when absent or not a string. */
    private static String jsonString(String body, String key) {
        return extract(body, key, "\"([^\"\\\\]*)\"");
    }

    /** "true" or "false" for {@code "key":true|false}, or null. */
    private static String jsonBoolean(String body, String key) {
        return extract(body, key, "(true|false)");
    }

    /** Digits of {@code "key":123} (optionally negative), or null. */
    private static String jsonNumber(String body, String key) {
        return extract(body, key, "(-?\\d{1,18})");
    }
}
