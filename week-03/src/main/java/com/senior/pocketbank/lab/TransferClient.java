package com.senior.pocketbank.lab;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Concurrent transfer driver for the PocketBank scenarios S03-02 .. S03-07 and S03-10. It fires N transfers from C
 * worker threads that all start together, tallies the outcomes and then reads the total balance from
 * {@code GET /accounts}. It only REPORTS what happened; the scenario scripts assert on the output.
 * GENERATED / NOT EXECUTED: no number it prints exists until you run it. Plain JDK only (java.net.http,
 * java.util.concurrent); no endpoint it calls needs a token.
 *
 * <p>Command line ({@code --help} prints a summary on standard output and exits 0):
 * <pre>
 *   --base URL            default http://127.0.0.1:20301, origin only (127.0.0.1, localhost or [::1]; http only)
 *   --transfers N         1..2000, default 100
 *   --concurrency C       1..100, default 10 (worker threads; at most min(C, N) are started)
 *   --mode MODE           same-direction (default) | opposite | mixed | hot-account | random-pairs
 *   --accounts N          2..20, default 2: how many accounts EXIST (ACC-A, ACC-B, ACC-C, ...); seed them first
 *                         with the admin reset (accounts=N). Only random-pairs and hot-account use more than two.
 *   --amount MINOR        1..100000000, default 50000 (INR 500.00 in paise)
 *   --lab-json FIELDS     extra fields merged into the request body; the request then goes to /lab/transfers
 *                         instead of /transfers (the server must run with lab mode on). Either a JSON object
 *                         '{"strategy":"OPTIMISTIC","gapMs":200}' or just the fields '"strategy":"OPTIMISTIC"'.
 *   --seed N              any 64-bit integer, default 1
 *   --key-prefix TEXT     2..58 characters of [A-Za-z0-9_-]; default "tc-" + seed + "-" + hex(nanoTime), i.e.
 *                         different on every run so a repeated run does NOT replay the previous one
 *   --timeout-ms N        100..120000, default 15000 (per request)
 *   --expected-total MINOR  optional 0..1000000000000: adds total_expected_minor and total_ok
 * </pre>
 *
 * <p>Modes (A = ACC-A, B = ACC-B, ...):
 * <ul>
 *   <li>{@code same-direction}: every transfer is A to B.</li>
 *   <li>{@code opposite}: transfer i is A to B for even i and B to A for odd i (the deadlock pattern when the
 *       server uses lock order REQUEST with a gap).</li>
 *   <li>{@code mixed}: a random direction between A and B per transfer.</li>
 *   <li>{@code hot-account}: every transfer goes TO ACC-A, FROM a random other account (needs the other
 *       accounts to hold money; with a small balance expect {@code insufficient_funds}).</li>
 *   <li>{@code random-pairs}: a random DISTINCT pair among the N accounts.</li>
 * </ul>
 * The (from, to) plan is computed up front, before any thread starts, from {@code new Random(seed)} only. The plan
 * is therefore identical for the same seed, mode, accounts and transfers whatever the thread scheduling; the
 * OUTCOMES (which transfer meets which lock, which one retries) still depend on timing and are not reproducible.
 *
 * <p>Idempotency keys: {@code <prefix>-<index as 5 digits>}, always 8..64 characters of {@code [A-Za-z0-9_-]}, unique
 * inside a run. To replay a previous run on purpose pass the same {@code --key-prefix}, seed, mode and amount
 * (every response is then HTTP 200).
 *
 * <p>Start gate: every worker is created first, counts down a ready latch and then waits on a start latch; the main
 * thread opens the gate after all workers are ready, and wall time is measured from the gate opening to the
 * last worker finishing ({@code elapsed_ms}; it includes the slowest request).
 *
 * <p>Response parsing is plain regex extraction, NOT a JSON parser. Assumptions: flat JSON objects with
 * double-quoted keys; string values without escaped quotes (true for ids and codes); the error body is
 * {@code {"status":422,"error":"insufficient_funds","message":"..."}}; a committed body contains numeric
 * {@code "attempts":N}; each element of the {@code GET /accounts} array contains numeric {@code "balanceMinor":N}.
 * Only the first 8192 characters of a transfer response and the first 1 MiB of the account list are examined.
 *
 * <p>Output: one {@code key=value} line per key, keys sorted alphabetically, preceded by one {@code #} comment line
 * that labels the tool as generated and not executed. Keys:
 * <ul>
 *   <li>{@code transfers}, {@code concurrency}, {@code mode}, {@code accounts}, {@code amount_minor}, {@code seed},
 *       {@code key_prefix}, {@code endpoint}: the configuration echoed (concurrency is the requested value).</li>
 *   <li>{@code committed} (HTTP 201), {@code replayed} (HTTP 200), {@code insufficient} (422 with error
 *       insufficient_funds), {@code try_again} (503 with error try_again), {@code db_busy} (503 with error db_busy),
 *       {@code deadline} (any 504), {@code other} (everything else: any other status or error code, timeouts,
 *       connection errors). The seven keys partition the transfers.</li>
 *   <li>{@code errors_by_code}: every NON-success outcome by error code, sorted, e.g.
 *       {@code insufficient_funds=3,try_again=1}; a response without a parsable error code is counted as
 *       {@code http_<status>}, and no response as {@code timeout} or {@code connection_error}; {@code none} when
 *       there were no failures.</li>
 *   <li>{@code attempts_total}, {@code attempts_max}: sum and maximum of the response field {@code attempts} over
 *       COMMITTED (201) transfers only (replays and failures carry no attempt count); 0 when nothing committed.</li>
 *   <li>{@code elapsed_ms}: see start gate.</li>
 *   <li>{@code total_balance_minor}, {@code accounts_listed}: the sum of every {@code balanceMinor} and the number of
 *       accounts found in {@code GET /accounts} after the run ({@code unavailable} and 0 when that call failed or
 *       listed nothing).</li>
 *   <li>With {@code --expected-total}: {@code total_expected_minor} and {@code total_ok=true|false}
 *       ({@code false} when the total is unavailable).</li>
 * </ul>
 *
 * <p>Exit status: 0 when the run completed (even with business rejections or a failed total read), 2 on usage errors
 * (including a refused non-loopback target), 3 when {@code --expected-total} was given and {@code total_ok=false}.
 *
 * <p>Known limitations: a transfer that timed out client-side may still have committed on the server (the key is
 * unique per transfer, so this tool does not retry; the total read afterwards is the truth); the total is read once,
 * right after the last response, so late server-side work is not awaited; the tool does not itself prove the other
 * invariants (use {@code GET /audit/reconciliation}).
 */
public final class TransferClient {

    private static final String DEFAULT_BASE = "http://127.0.0.1:20301";
    private static final String BANNER = "# GENERATED / NOT EXECUTED tool; numbers appear only after you run it";
    // prefix + "-" + 5 digits must be 8..64 characters, so the prefix is 2..58 (the default prefix stays <= 40).
    private static final Pattern KEY_PREFIX = Pattern.compile("[A-Za-z0-9_-]{2,58}");
    private static final Pattern LAB_FIELD = Pattern.compile(
            "\"([A-Za-z][A-Za-z0-9]{0,31})\"\\s*:\\s*(?:\"[A-Za-z0-9_.-]{0,64}\"|-?\\d{1,9}|true|false)");
    private static final Set<String> RESERVED_FIELDS = Set.of("from", "to", "amountMinor");
    private static final Pattern BALANCE = Pattern.compile("\"balanceMinor\"\\s*:\\s*(-?\\d{1,15})");
    private static final int MAX_BODY_CHARS = 8_192;
    private static final int MAX_ACCOUNT_LIST_CHARS = 1 << 20;
    private static final int STATUS_TIMEOUT = -2;
    private static final int STATUS_CONNECTION_ERROR = -1;
    private static final int STATUS_INTERRUPTED = -3;

    private static final String[] USAGE = {
        "usage: TransferClient [--base URL] [--transfers 1..2000] [--concurrency 1..100]",
        "       [--mode same-direction|opposite|mixed|hot-account|random-pairs] [--accounts 2..20]",
        "       [--amount 1..100000000] [--lab-json '{\"strategy\":\"OPTIMISTIC\",\"gapMs\":200}']",
        "       [--seed N] [--key-prefix TEXT] [--timeout-ms 100..120000] [--expected-total MINOR]",
        "       --base defaults to " + DEFAULT_BASE + " and must be http://127.0.0.1:PORT, http://localhost:PORT",
        "       or http://[::1]:PORT. --lab-json sends to /lab/transfers (server needs lab mode).",
        "       exit status: 0 completed, 2 usage error, 3 --expected-total given and total_ok=false"
    };

    private record Config(String origin, int transfers, int concurrency, String mode, int accounts, long amount,
                          String labFields, long seed, String keyPrefix, long timeoutMs, boolean hasExpected,
                          long expectedTotal) {
    }

    /** One finished HTTP exchange; status is negative when no response arrived. */
    private record Outcome(int status, String body) {
    }

    private TransferClient() {
    }

    public static void main(String[] args) throws InterruptedException {
        if (Cli.wantsHelp(args)) {
            for (String line : USAGE) {
                System.out.println(line);
            }
            return;
        }
        Config config;
        try {
            config = parseConfig(args);
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            for (String line : USAGE) {
                System.err.println(line);
            }
            System.exit(2);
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

    // ------------------------------------------------------------------------------------------ configuration

    private static Config parseConfig(String[] args) {
        Cli cli = Cli.parse(args,
                Set.of("base", "transfers", "concurrency", "mode", "accounts", "amount", "lab-json", "seed",
                        "key-prefix", "timeout-ms", "expected-total"),
                Set.of());
        String origin = LoadGenerator.requireLoopback(cli.string("base", DEFAULT_BASE));
        int transfers = cli.integer("transfers", 100, 1, 2_000);
        int concurrency = cli.integer("concurrency", 10, 1, 100);
        String mode = cli.choice("mode", "same-direction",
                "same-direction", "opposite", "mixed", "hot-account", "random-pairs");
        int accounts = cli.integer("accounts", 2, 2, 20);
        long amount = cli.longValue("amount", 50_000L, 1L, 100_000_000L);
        String labFields = cli.has("lab-json") ? normaliseLabJson(cli.required("lab-json")) : null;
        long seed = cli.longValue("seed", 1L, Long.MIN_VALUE, Long.MAX_VALUE);
        String keyPrefix = cli.string("key-prefix", "tc-" + seed + "-" + Long.toHexString(System.nanoTime()));
        if (!KEY_PREFIX.matcher(keyPrefix).matches()) {
            throw new IllegalArgumentException("--key-prefix must be 2..58 characters of letters, digits, _ and -");
        }
        long timeoutMs = cli.integer("timeout-ms", 15_000, 100, 120_000);
        boolean hasExpected = cli.has("expected-total");
        long expectedTotal = cli.longValue("expected-total", 0L, 0L, 1_000_000_000_000L);
        return new Config(origin, transfers, concurrency, mode, accounts, amount, labFields, seed, keyPrefix,
                timeoutMs, hasExpected, expectedTotal);
    }

    /**
     * Validates {@code --lab-json} and returns the fields without surrounding braces. Deliberately strict because the
     * text is pasted into the request body without a JSON library: a flat list of {@code "name":value} pairs
     * (value = short string of {@code [A-Za-z0-9_.-]}, small integer, true or false), no nesting, no duplicate names, and
     * none of the names the tool sets itself ({@code from}, {@code to}, {@code amountMinor}). Rejected text is never echoed.
     */
    static String normaliseLabJson(String text) {
        String fields = text.strip();
        if (fields.startsWith("{") && fields.endsWith("}")) {
            fields = fields.substring(1, fields.length() - 1).strip();
        }
        if (fields.isEmpty()) {
            throw new IllegalArgumentException("--lab-json must contain at least one \"name\":value field");
        }
        Matcher matcher = LAB_FIELD.matcher(fields);
        Set<String> seen = new HashSet<>();
        int pos = 0;
        while (true) {
            matcher.region(pos, fields.length());
            if (!matcher.lookingAt()) {
                throw new IllegalArgumentException("--lab-json must be a flat list of \"name\":value fields"
                        + " (strings of letters, digits, _ . -, small integers, true or false)");
            }
            String name = matcher.group(1);
            if (RESERVED_FIELDS.contains(name)) {
                throw new IllegalArgumentException("--lab-json must not set from, to or amountMinor");
            }
            if (!seen.add(name)) {
                throw new IllegalArgumentException("--lab-json repeats a field name");
            }
            pos = matcher.end();
            while (pos < fields.length() && Character.isWhitespace(fields.charAt(pos))) {
                pos++;
            }
            if (pos == fields.length()) {
                break;
            }
            if (fields.charAt(pos) != ',') {
                throw new IllegalArgumentException("--lab-json fields must be separated by commas");
            }
            pos++;
            while (pos < fields.length() && Character.isWhitespace(fields.charAt(pos))) {
                pos++;
            }
            if (pos == fields.length()) {
                throw new IllegalArgumentException("--lab-json ends with a comma");
            }
        }
        return fields;
    }

    // ----------------------------------------------------------------------------------------------- the plan

    private static String accountId(int index) {
        return "ACC-" + (char) ('A' + index);
    }

    /** The (from, to) pair of every transfer, from {@code Random(seed)} only; computed before any thread starts. */
    private static String[][] plan(Config config) {
        Random random = new Random(config.seed());
        String[][] plan = new String[config.transfers()][2];
        for (int i = 0; i < plan.length; i++) {
            String from;
            String to;
            switch (config.mode()) {
                case "same-direction" -> {
                    from = accountId(0);
                    to = accountId(1);
                }
                case "opposite" -> {
                    boolean forward = i % 2 == 0;
                    from = accountId(forward ? 0 : 1);
                    to = accountId(forward ? 1 : 0);
                }
                case "mixed" -> {
                    boolean forward = random.nextBoolean();
                    from = accountId(forward ? 0 : 1);
                    to = accountId(forward ? 1 : 0);
                }
                case "hot-account" -> {
                    from = accountId(1 + random.nextInt(config.accounts() - 1));
                    to = accountId(0);
                }
                default -> {
                    // random-pairs: draw the target among the other accounts so the pair is always distinct.
                    int source = random.nextInt(config.accounts());
                    int target = random.nextInt(config.accounts() - 1);
                    if (target >= source) {
                        target++;
                    }
                    from = accountId(source);
                    to = accountId(target);
                }
            }
            plan[i][0] = from;
            plan[i][1] = to;
        }
        return plan;
    }

    // ------------------------------------------------------------------------------------------------ the run

    private static int run(Config config, HttpClient client) throws InterruptedException {
        String[][] plan = plan(config);
        int total = config.transfers();
        Outcome[] outcomes = new Outcome[total];
        int workers = Math.min(config.concurrency(), total);
        AtomicInteger next = new AtomicInteger();
        AtomicBoolean interrupted = new AtomicBoolean();
        CountDownLatch ready = new CountDownLatch(workers);
        CountDownLatch go = new CountDownLatch(1);
        Thread[] threads = new Thread[workers];
        long startNanos = 0L;
        try {
            for (int w = 0; w < workers; w++) {
                threads[w] = new Thread(() -> {
                    ready.countDown();
                    try {
                        go.await();
                        while (!interrupted.get()) {
                            int index = next.getAndIncrement();
                            if (index >= total) {
                                return;
                            }
                            // Each index is written by exactly one worker; Thread.join below makes the writes visible.
                            outcomes[index] = send(client,
                                    transferRequest(config, index, plan[index][0], plan[index][1]));
                        }
                    } catch (InterruptedException e) {
                        interrupted.set(true);
                        Thread.currentThread().interrupt();
                    }
                }, "transfer-worker-" + w);
                // Daemon: a worker stuck in a request can never keep the JVM alive after main has failed or finished.
                threads[w].setDaemon(true);
                threads[w].start();
            }
            if (!ready.await(30, TimeUnit.SECONDS)) {
                System.err.println("warning: not every worker reached the start gate within 30 s; releasing anyway");
            }
        } finally {
            // Always open the gate, even when a thread failed to start or the wait was interrupted: started workers wait on it.
            startNanos = System.nanoTime();
            go.countDown();
        }
        for (Thread thread : threads) {
            thread.join();
        }
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L;

        // Tally.
        int committed = 0;
        int replayed = 0;
        int insufficient = 0;
        int tryAgain = 0;
        int dbBusy = 0;
        int deadline = 0;
        int other = 0;
        long attemptsTotal = 0;
        long attemptsMax = 0;
        Map<String, Integer> errorsByCode = new TreeMap<>();
        for (Outcome outcome : outcomes) {
            if (outcome == null) {
                other++;
                errorsByCode.merge("not_sent", 1, Integer::sum);
                continue;
            }
            int status = outcome.status();
            if (status == 201) {
                committed++;
                String attempts = jsonNumber(outcome.body(), "attempts");
                if (attempts != null) {
                    long value = Long.parseLong(attempts);
                    attemptsTotal += value;
                    attemptsMax = Math.max(attemptsMax, value);
                }
                continue;
            }
            if (status == 200) {
                replayed++;
                continue;
            }
            String error = jsonString(outcome.body(), "error");
            String code;
            if (status == STATUS_TIMEOUT) {
                code = "timeout";
            } else if (status == STATUS_CONNECTION_ERROR) {
                code = "connection_error";
            } else if (status == STATUS_INTERRUPTED) {
                code = "interrupted";
            } else {
                code = error != null ? error : "http_" + status;
            }
            errorsByCode.merge(code, 1, Integer::sum);
            if (status == 422 && "insufficient_funds".equals(error)) {
                insufficient++;
            } else if (status == 503 && "try_again".equals(error)) {
                tryAgain++;
            } else if (status == 503 && "db_busy".equals(error)) {
                dbBusy++;
            } else if (status == 504) {
                deadline++;
            } else {
                other++;
            }
        }

        Long totalBalance = null;
        int accountsListed = 0;
        Outcome listing = send(client, accountsRequest(config));
        if (listing.status() == 200) {
            Matcher matcher = BALANCE.matcher(listing.body());
            long sum = 0;
            while (matcher.find()) {
                sum += Long.parseLong(matcher.group(1));
                accountsListed++;
            }
            if (accountsListed > 0) {
                totalBalance = sum;
            }
        }

        // Output: sorted keys, stable names.
        Map<String, String> out = new TreeMap<>();
        out.put("transfers", Integer.toString(total));
        out.put("concurrency", Integer.toString(config.concurrency()));
        out.put("mode", config.mode());
        out.put("accounts", Integer.toString(config.accounts()));
        out.put("amount_minor", Long.toString(config.amount()));
        out.put("seed", Long.toString(config.seed()));
        out.put("key_prefix", config.keyPrefix());
        out.put("endpoint", endpoint(config));
        out.put("committed", Integer.toString(committed));
        out.put("replayed", Integer.toString(replayed));
        out.put("insufficient", Integer.toString(insufficient));
        out.put("try_again", Integer.toString(tryAgain));
        out.put("db_busy", Integer.toString(dbBusy));
        out.put("deadline", Integer.toString(deadline));
        out.put("other", Integer.toString(other));
        out.put("errors_by_code", joinCodes(errorsByCode));
        out.put("attempts_total", Long.toString(attemptsTotal));
        out.put("attempts_max", Long.toString(attemptsMax));
        out.put("elapsed_ms", Long.toString(elapsedMs));
        out.put("total_balance_minor", totalBalance == null ? "unavailable" : Long.toString(totalBalance));
        out.put("accounts_listed", Integer.toString(accountsListed));
        boolean totalOk = true;
        if (config.hasExpected()) {
            totalOk = totalBalance != null && totalBalance == config.expectedTotal();
            out.put("total_expected_minor", Long.toString(config.expectedTotal()));
            out.put("total_ok", Boolean.toString(totalOk));
        }
        System.out.println(BANNER);
        for (Map.Entry<String, String> entry : out.entrySet()) {
            System.out.println(entry.getKey() + "=" + entry.getValue());
        }
        return totalOk ? 0 : 3;
    }

    private static String joinCodes(Map<String, Integer> errorsByCode) {
        if (errorsByCode.isEmpty()) {
            return "none";
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : errorsByCode.entrySet()) {
            parts.add(entry.getKey() + "=" + entry.getValue());
        }
        return String.join(",", parts);
    }

    // ---------------------------------------------------------------------------------------------- requests

    private static String endpoint(Config config) {
        return config.labFields() == null ? "/transfers" : "/lab/transfers";
    }

    /** Key = prefix + "-" + 5-digit index: 8..64 characters of [A-Za-z0-9_-] for every legal prefix (2..58). */
    private static String keyFor(Config config, int index) {
        return config.keyPrefix() + "-" + String.format(Locale.ROOT, "%05d", index);
    }

    private static HttpRequest transferRequest(Config config, int index, String from, String to) {
        StringBuilder body = new StringBuilder(128)
                .append("{\"from\":\"").append(from)
                .append("\",\"to\":\"").append(to)
                .append("\",\"amountMinor\":").append(config.amount());
        if (config.labFields() != null) {
            body.append(',').append(config.labFields());
        }
        body.append('}');
        return HttpRequest.newBuilder(URI.create(config.origin() + endpoint(config)))
                .timeout(Duration.ofMillis(config.timeoutMs()))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("Idempotency-Key", keyFor(config, index))
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();
    }

    private static HttpRequest accountsRequest(Config config) {
        return HttpRequest.newBuilder(URI.create(config.origin() + "/accounts"))
                .timeout(Duration.ofMillis(config.timeoutMs()))
                .header("Accept", "application/json")
                .GET()
                .build();
    }

    /** Sends one request; throws only for interruption. No response means a negative status. */
    private static Outcome send(HttpClient client, HttpRequest request) throws InterruptedException {
        try {
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String body = response.body();
            if (body == null) {
                body = "";
            } else if (body.length() > MAX_ACCOUNT_LIST_CHARS) {
                body = body.substring(0, MAX_ACCOUNT_LIST_CHARS);
            }
            // Transfer responses are tiny; keep the cap tight for them (the account list may be longer).
            if (!"GET".equals(request.method()) && body.length() > MAX_BODY_CHARS) {
                body = body.substring(0, MAX_BODY_CHARS);
            }
            return new Outcome(response.statusCode(), body);
        } catch (HttpTimeoutException e) {
            return new Outcome(STATUS_TIMEOUT, "");
        } catch (IOException | RuntimeException e) {
            return new Outcome(STATUS_CONNECTION_ERROR, "");
        }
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

    /** Digits of {@code "key":123} (optionally negative), or null. */
    private static String jsonNumber(String body, String key) {
        return extract(body, key, "(-?\\d{1,18})");
    }
}
