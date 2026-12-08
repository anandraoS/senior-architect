package com.senior.payplay.lab;

import java.io.IOException;
import java.io.PrintStream;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * {@code duplicates}: releases N payment requests for one order at the same instant and classifies the answers.
 * GENERATED / NOT EXECUTED.
 *
 * <p>Options: {@code --base URL --count N --mode same-key|different-keys [--order O1] [--method CARD|UPI|WALLET]
 * [--instrument TEXT] [--concurrency C] [--amount MINOR_UNITS]}. {@code N} is 1..200, {@code C} is 1..64 and defaults
 * to {@code min(N, 64)}. Order amounts default to the fixture totals (O1 99900, O2 250000, O3 4950; another order id
 * falls back to 99900, the server then answers 404 or 422, which is counted in {@code other} or
 * {@code unprocessable_422}).
 *
 * <p>Mechanism: a fixed pool of C threads; every task counts a {@code ready} latch down and then waits on a start
 * latch, which the main thread releases once, so the first C requests leave together (with C = N all of them). In
 * mode {@code same-key} every request carries the same {@code Idempotency-Key}, in mode {@code different-keys} each has
 * its own. The client never retries and never follows redirects.
 *
 * <p>Output (one {@code key=value} per line): {@code requests}, {@code created_201}, {@code accepted_202},
 * {@code replay_200}, {@code conflict_409}, {@code unprocessable_422}, {@code other} (any other status and every
 * request that failed on the way), {@code distinct_payment_ids} (distinct {@code paymentId} values found in the 2xx
 * bodies), {@code elapsed_ms}. When not a single request could be made the command ends with exit status 3.
 */
final class DuplicatesCommand {

    private static final Pattern ORDER_ID = Pattern.compile("^O[0-9]{1,6}$");
    private static final Pattern INSTRUMENT = Pattern.compile("^[A-Za-z0-9@._-]{1,64}$");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
    private static final Map<String, Long> ORDER_TOTALS = Map.of("O1", 99_900L, "O2", 250_000L, "O3", 4_950L);

    private DuplicatesCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv,
                Set.of("base", "order", "count", "mode", "method", "instrument", "concurrency", "amount"), Set.of());
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        String order = args.matching("order", "O1", ORDER_ID, "an order id such as O1");
        args.required("count");
        int count = args.integer("count", 0, 1, 200);
        String mode = args.requiredChoice("mode", "same-key", "different-keys");
        String method = args.choice("method", "CARD", "CARD", "UPI", "WALLET");
        String instrument = args.matching("instrument", defaultInstrument(method), INSTRUMENT,
                "1..64 characters of letters, digits, '@', '.', '_' or '-'");
        int concurrency = args.integer("concurrency", Math.min(count, 64), 1, 64);
        long amount = args.longValue("amount", ORDER_TOTALS.getOrDefault(order, 99_900L), 1, 10_000_000L);

        String body = "{\"orderId\":" + Json.quote(order)
                + ",\"amount\":" + amount
                + ",\"currency\":\"INR\""
                + ",\"method\":" + Json.quote(method)
                + ",\"instrument\":" + Json.quote(instrument) + "}";
        byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
        String url = base.url() + "/api/v1/payments";
        String tag = Long.toString(System.nanoTime(), 36);
        boolean sameKey = mode.equals("same-key");

        AtomicInteger created = new AtomicInteger();
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger replay = new AtomicInteger();
        AtomicInteger conflict = new AtomicInteger();
        AtomicInteger unprocessable = new AtomicInteger();
        AtomicInteger other = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        Set<String> paymentIds = ConcurrentHashMap.newKeySet();

        CountDownLatch ready = new CountDownLatch(Math.min(count, concurrency));
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(concurrency);
        HttpClient client = Http.newClient();
        long startNanos;
        try {
            for (int i = 0; i < count; i++) {
                final String key = "cli-" + tag + (sameKey ? "-same" : "-" + i);
                pool.execute(() -> {
                    ready.countDown();
                    try {
                        go.await();
                        Http.Reply reply = Http.postJson(client, url, bodyBytes, "Idempotency-Key", key, REQUEST_TIMEOUT);
                        switch (reply.status()) {
                            case 201 -> created.incrementAndGet();
                            case 202 -> accepted.incrementAndGet();
                            case 200 -> replay.incrementAndGet();
                            case 409 -> conflict.incrementAndGet();
                            case 422 -> unprocessable.incrementAndGet();
                            default -> other.incrementAndGet();
                        }
                        if (reply.status() >= 200 && reply.status() < 300) {
                            String id = Json.stringValue(reply.body(), "paymentId");
                            if (id != null) {
                                paymentIds.add(id);
                            }
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        failed.incrementAndGet();
                        other.incrementAndGet();
                    } catch (IOException | RuntimeException e) {
                        failed.incrementAndGet();
                        other.incrementAndGet();
                    }
                });
            }
            // Bounded wait for the first wave to be parked on the latch, then release everybody at once.
            ready.await(5, TimeUnit.SECONDS);
            startNanos = System.nanoTime();
            go.countDown();
            pool.shutdown();
            long waves = (count + concurrency - 1L) / concurrency;
            long budgetSeconds = waves * (REQUEST_TIMEOUT.toSeconds() + 1) + 5;
            if (!pool.awaitTermination(budgetSeconds, TimeUnit.SECONDS)) {
                err.println("duplicates: requests still running after the time budget were interrupted");
            }
        } finally {
            go.countDown();
            pool.shutdownNow();
            client.close();
        }
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

        if (failed.get() == count) {
            throw new IOException("no request could be made to the target");
        }
        out.println("requests=" + count);
        out.println("created_201=" + created.get());
        out.println("accepted_202=" + accepted.get());
        out.println("replay_200=" + replay.get());
        out.println("conflict_409=" + conflict.get());
        out.println("unprocessable_422=" + unprocessable.get());
        out.println("other=" + other.get());
        out.println("distinct_payment_ids=" + paymentIds.size());
        out.println("elapsed_ms=" + elapsedMs);
        return 0;
    }

    private static String defaultInstrument(String method) {
        return switch (method) {
            case "UPI" -> "ok001@payplay";
            case "WALLET" -> "wal_ok_001";
            default -> "tok_card_ok_001";
        };
    }
}
