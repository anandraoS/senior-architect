package com.senior.pocketbank.lab;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import java.util.regex.Pattern;

/**
 * Small, bounded HTTP load generator that only targets loopback addresses (Week 03 scenarios S03-02, S03-07, S03-10).
 * GENERATED / NOT EXECUTED: no number it prints exists until you run it.
 *
 * <p>Command line (all options take a value except where noted; {@code --help} prints this summary and exits 0):
 * <pre>
 *   --base URL            default http://127.0.0.1:20301, origin only (127.0.0.1, localhost or [::1]; http only)
 *   --path /accounts      required, must start with '/'; {n} is replaced by the request sequence number
 *   --method GET|POST|PUT        default GET
 *   --header Name=Value          repeatable; {n} allowed in the value (e.g. Idempotency-Key=load-run7-{n})
 *   --body TEXT                  optional (POST/PUT only); {n} allowed
 *   --content-type TYPE          only with --body; default application/json (a --header Content-Type=... also works)
 *   --token-env NAME             name of an environment variable holding the admin token; sent as X-Admin-Token.
 *                                The token itself is NEVER accepted as an argument and is never printed.
 *   --users N (1..200)           closed model          --rate R (1..2000) open model; give at most one of the two
 *   --max-inflight N (1..1024)   open model only, default 256
 *   --duration SECONDS (1..120)  default 10            --warmup SECONDS (0..60) default 2 (0 when --requests is given)
 *   --requests N (1..1000000)    optional: stop after N requests
 *   --timeout-ms N (100..60000)  default 5000          --label TEXT      printed as label=
 *   --expect-statuses 200,503    optional list of acceptable HTTP statuses
 * </pre>
 * With neither {@code --users} nor {@code --rate} the closed model with 4 users runs.
 *
 * <p>PocketBank notes. A transfer needs {@code --method POST}, a JSON body and an {@code Idempotency-Key} header of
 * 8..64 characters of {@code [A-Za-z0-9_-]}; {@code {n}} restarts at 0 on every run, so put a run-unique token in the
 * key ({@code Idempotency-Key=load-<runid>-{n}}) or a second run replays the first run's transfers (HTTP 200) instead
 * of moving money. A key such as {@code load-{n}} is too short for the first ten requests (400). For transfers with a
 * chosen direction mix prefer {@link TransferClient}, which builds the keys and bodies itself.
 *
 * <p>Two arrival models, because they answer different questions:
 * <ul>
 *   <li><b>closed</b> ({@code --users N}): N virtual users each send the next request as soon as the previous one
 *       finishes. Offered load falls when the server slows down, so this model can hide overload
 *       ("coordinated omission" by construction). Latency is measured from the ACTUAL send of each request (there
 *       is no earlier "intended" time in this model); that is the model's definition, not something this tool can
 *       repair, so use {@code --rate} to see an overload shape.</li>
 *   <li><b>open</b> ({@code --rate R}): requests are scheduled at R per second whatever the server does. Each latency
 *       is measured from the INTENDED send time, so queueing delay inside the generator is counted, not hidden. When
 *       more than {@code --max-inflight} requests are still outstanding, further arrivals are DROPPED and counted
 *       in {@code dropped} (the generator refuses to build an unbounded backlog).</li>
 * </ul>
 *
 * <p>{@code --requests N}: closed model stops after N requests have been SENT; open model stops after N ARRIVALS
 * (dropped arrivals count). Warm-up requests count towards N, which is why the warm-up defaults to 0 then.
 * {@code --duration} remains a safety cap in both cases.
 *
 * <p>Output is one {@code key=value} line per key (numbers formatted with {@code Locale.ROOT}). What each key counts:
 * <ul>
 *   <li>{@code label}, {@code model} (closed|open), {@code users} (closed) or {@code rate} and {@code max_inflight}
 *       (open), {@code duration_s}, {@code warmup_s}: the configuration echoed back.</li>
 *   <li>{@code sent}: every request actually issued, INCLUDING warm-up (the only key that includes warm-up).
 *       Dropped arrivals are not sent.</li>
 *   <li>{@code measured_completed}: requests issued inside the measured window (intended send time at or after the
 *       end of warm-up) that received ANY HTTP response, whatever the status. Timeouts and connection errors are
 *       not included.</li>
 *   <li>{@code measured_seconds}: wall time from the end of warm-up to the end of the run (includes the tail while
 *       in-flight requests finish). {@code throughput_rps} = {@code measured_completed / measured_seconds}; any HTTP
 *       status counts, so a fast stream of 503 responses is high "throughput".</li>
 *   <li>{@code status_<code>}: responses per HTTP status in the measured window only, sorted by code, printed only
 *       for statuses that occurred.</li>
 *   <li>{@code timeouts}: measured-window requests that hit {@code --timeout-ms} (connect or response timeout).</li>
 *   <li>{@code connection_errors}: measured-window requests that failed with any other I/O error (refused, reset,
 *       ...) or an unexpected runtime exception.</li>
 *   <li>{@code dropped}: open-model arrivals refused because {@code --max-inflight} was reached (whole run, all
 *       windows; they have no latency sample).</li>
 *   <li>{@code unexpected}: measured-window RESPONSES whose status is not in {@code --expect-statuses}. Always 0
 *       when the option is absent (then {@code expect_statuses=none}). Timeouts, connection errors and drops are not
 *       responses and are reported by their own keys.</li>
 *   <li>{@code p50_ms}, {@code p95_ms}, {@code p99_ms}, {@code max_ms}: nearest-rank percentiles over measured
 *       completed responses (any status), from the send time (closed) or intended send time (open) to full response
 *       headers and body discard. Timeouts are NOT in these four keys, so under overload they are optimistic.</li>
 *   <li>{@code p95_incl_timeouts_ms}, {@code p99_incl_timeouts_ms}: the same nearest-rank percentiles with every
 *       measured TIMEOUT added as a sample whose latency is the time until the timeout fired (a lower bound of the
 *       real latency: the server never answered). Equal to {@code p95_ms}/{@code p99_ms} when {@code timeouts=0}.
 *       Connection errors stay excluded (they fail fast and say nothing about service latency; read
 *       {@code connection_errors}). Dropped arrivals have no sample either.</li>
 *   <li>{@code generator_max_lag_ms}: worst delay between a request's intended time and its dispatch (open model); a
 *       large value means the generator, not the server, was the bottleneck.</li>
 *   <li>{@code percentiles_optimistic=true}: printed ONLY when {@code dropped > 0}, or {@code timeouts +
 *       connection_errors > 0}, or latency samples had to be discarded ({@code latency_samples_discarded}), because
 *       those requests have no (or only a censored) latency sample and the percentiles therefore look better than
 *       reality.</li>
 * </ul>
 *
 * <p>Known limitations (documented, not fixed): the closed model understates overload (see above); the measured
 * window is decided by the intended or actual SEND time, so a request sent just before the window ends but
 * answered after it still counts; {@code measured_seconds} includes the drain tail; a single JDK
 * {@link HttpClient} is shared by all workers, so its own connection handling is part of what is measured.
 *
 * <p>Security: only loopback targets (the host is resolved and every address must be a loopback address), no
 * redirects, no proxy, admin token only from the environment, at most 200 closed-model workers, at most 1024
 * in-flight open-model requests, at most 120 s of load, at most 5,000,000 latency samples.
 */
public final class LoadGenerator {

    private static final String DEFAULT_BASE = "http://127.0.0.1:20301";
    private static final Set<String> LOOPBACK_HOSTS = Set.of("127.0.0.1", "localhost", "[::1]");
    private static final Set<String> RESTRICTED_HEADERS =
            Set.of("host", "content-length", "connection", "expect", "upgrade", "transfer-encoding");
    private static final Pattern HEADER_NAME = Pattern.compile("[A-Za-z0-9-]{1,64}");
    private static final Pattern ENV_NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,63}");
    private static final Pattern LABEL = Pattern.compile("[A-Za-z0-9 _.:/=+@-]{1,80}");
    private static final int MAX_SAMPLES = 5_000_000;

    private static final String[] USAGE = {
        "usage: LoadGenerator --path /p [--base URL] [--method GET|POST|PUT] [--header Name=Value]...",
        "       [--body TEXT] [--content-type TYPE] [--token-env ENV_NAME]",
        "       [--users 1..200 | --rate 1..2000 [--max-inflight 1..1024]]",
        "       [--duration 1..120] [--warmup 0..60] [--requests 1..1000000] [--timeout-ms 100..60000]",
        "       [--label TEXT] [--expect-statuses 200,503]",
        "       {n} in --path, --body and header values is the request sequence number (starts at 0 every run).",
        "       --base defaults to " + DEFAULT_BASE + " and must be http://127.0.0.1:PORT, http://localhost:PORT",
        "       or http://[::1]:PORT. A transfer key needs 8..64 chars of [A-Za-z0-9_-]: use Idempotency-Key=load-RUNID-{n}."
    };

    /** Everything that identifies one request. The token must never be printed, so toString hides it. */
    private record Target(String origin, String pathTemplate, String method, List<String[]> headers,
                          String bodyTemplate, String token) {
        @Override
        public String toString() {
            return "Target[" + origin + pathTemplate + "]";
        }
    }

    private record Config(Target target, boolean open, int users, int rate, int maxInflight, int duration,
                          int warmup, int requestLimit, long timeoutMs, String label, Set<Integer> expected) {
    }

    private final HttpClient client;
    private final Config config;
    private final LatencyRecorder recorder = new LatencyRecorder();
    private final LatencyRecorder timeoutRecorder = new LatencyRecorder();
    private final AtomicLong sent = new AtomicLong();
    private final AtomicLong measuredCompleted = new AtomicLong();
    private final AtomicLong timeouts = new AtomicLong();
    private final AtomicLong connectionErrors = new AtomicLong();
    private final AtomicLong dropped = new AtomicLong();
    private final AtomicLong unexpected = new AtomicLong();
    private final Map<Integer, AtomicLong> statuses = new ConcurrentHashMap<>();

    private LoadGenerator(Config config) {
        this.config = config;
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .proxy(HttpClient.Builder.NO_PROXY)
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofMillis(Math.min(config.timeoutMs(), 5_000L)))
                .build();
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
            usage(e.getMessage());
            return;
        }
        LoadGenerator generator = new LoadGenerator(config);
        long t0 = System.nanoTime();
        long measureStart = t0 + config.warmup() * 1_000_000_000L;
        long deadline = t0 + (config.warmup() + config.duration()) * 1_000_000_000L;
        double maxLagMs = 0;
        if (config.open()) {
            maxLagMs = generator.runOpen(t0, measureStart, deadline);
        } else {
            generator.runClosed(measureStart, deadline);
        }
        long end = System.nanoTime();
        generator.report(Math.max(1L, end - measureStart), maxLagMs);
    }

    private static void usage(String message) {
        System.err.println("error: " + message);
        for (String line : USAGE) {
            System.err.println(line);
        }
        System.exit(2);
    }

    // ------------------------------------------------------------------------------------------ configuration

    private static Config parseConfig(String[] args) {
        Cli cli = Cli.parse(args,
                Set.of("base", "path", "method", "body", "content-type", "token-env", "users", "rate",
                        "max-inflight", "duration", "warmup", "requests", "timeout-ms", "label", "expect-statuses"),
                Set.of(),
                Set.of("header"));
        String origin = requireLoopback(cli.string("base", DEFAULT_BASE));
        String path = cli.required("path");
        if (!path.startsWith("/")) {
            throw new IllegalArgumentException("--path must start with /");
        }
        String method = cli.string("method", "GET");
        switch (method) {
            case "GET", "POST", "PUT" -> {
            }
            default -> throw new IllegalArgumentException("--method must be GET, POST or PUT");
        }

        if (cli.has("users") && cli.has("rate")) {
            throw new IllegalArgumentException("give --users (closed model) or --rate (open model), not both");
        }
        boolean open = cli.has("rate");
        if (cli.has("max-inflight") && !open) {
            throw new IllegalArgumentException("--max-inflight applies to --rate (open model) only");
        }
        int users = cli.integer("users", 4, 1, 200);
        int rate = cli.integer("rate", 50, 1, 2_000);
        int maxInflight = cli.integer("max-inflight", 256, 1, 1_024);
        int duration = cli.integer("duration", 10, 1, 120);
        int requestLimit = cli.has("requests") ? cli.integer("requests", 0, 1, 1_000_000) : -1;
        int warmup = cli.integer("warmup", requestLimit >= 0 ? 0 : 2, 0, 60);
        long timeoutMs = cli.integer("timeout-ms", 5_000, 100, 60_000);

        String label = cli.string("label", "unlabelled");
        if (!LABEL.matcher(label).matches()) {
            throw new IllegalArgumentException("--label must be 1..80 characters of letters, digits and _ . : / = + @ - or space");
        }
        Set<Integer> expected = cli.has("expect-statuses")
                ? parseStatuses(cli.required("expect-statuses")) : Set.of();

        List<String[]> headers = new ArrayList<>();
        boolean hasContentType = false;
        for (String header : cli.all("header")) {
            int eq = header.indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("--header must look like Name=Value");
            }
            String name = header.substring(0, eq).trim();
            String value = header.substring(eq + 1).trim();
            String lower = name.toLowerCase(Locale.ROOT);
            if (!HEADER_NAME.matcher(name).matches()) {
                throw new IllegalArgumentException("--header name must be 1..64 characters of letters, digits and -");
            }
            if (lower.equals("x-admin-token")) {
                throw new IllegalArgumentException("the admin token is never passed as an argument; use --token-env NAME");
            }
            if (RESTRICTED_HEADERS.contains(lower)) {
                throw new IllegalArgumentException("--header " + name + " is restricted by java.net.http and cannot be set");
            }
            if (lower.equals("content-type")) {
                hasContentType = true;
            }
            headers.add(new String[] {name, value});
        }

        String body = cli.string("body", null);
        String contentType = cli.string("content-type", null);
        if (body != null && method.equals("GET")) {
            throw new IllegalArgumentException("--body needs --method POST or PUT");
        }
        if (contentType != null && body == null) {
            throw new IllegalArgumentException("--content-type needs --body");
        }
        if (contentType != null && hasContentType) {
            throw new IllegalArgumentException("Content-Type given twice (--content-type and --header)");
        }
        if (body != null && !hasContentType) {
            headers.add(new String[] {"Content-Type", contentType != null ? contentType : "application/json"});
        }

        String token = null;
        String tokenEnv = cli.string("token-env", null);
        if (tokenEnv != null) {
            if (!ENV_NAME.matcher(tokenEnv).matches()) {
                throw new IllegalArgumentException("--token-env must be the NAME of an environment variable, never the token");
            }
            String fromEnv = System.getenv(tokenEnv);
            if (fromEnv == null || fromEnv.isBlank()) {
                // The name is deliberately not echoed: if someone pasted a token here by mistake it must not be logged.
                throw new IllegalArgumentException("the environment variable named by --token-env is not set or is empty");
            }
            token = fromEnv.strip();
        }

        Target target = new Target(origin, path, method, List.copyOf(headers), body, token);
        validateRequest(target, timeoutMs, origin);
        return new Config(target, open, users, rate, maxInflight, duration, warmup, requestLimit, timeoutMs, label,
                Set.copyOf(expected));
    }

    private static Set<Integer> parseStatuses(String text) {
        String[] parts = text.split(",", -1);
        if (parts.length > 50) {
            throw new IllegalArgumentException("--expect-statuses lists too many codes");
        }
        Set<Integer> codes = new HashSet<>();
        for (String part : parts) {
            int code;
            try {
                code = Integer.parseInt(part.trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("--expect-statuses must be a comma-separated list of HTTP status codes");
            }
            if (code < 100 || code > 599) {
                throw new IllegalArgumentException("--expect-statuses codes must be 100..599");
            }
            codes.add(code);
        }
        return codes;
    }

    /** Builds request 0 once at start-up so bad paths, headers or tokens fail as usage errors, never mid-run. */
    private static void validateRequest(Target target, long timeoutMs, String origin) {
        HttpRequest request;
        try {
            request = buildRequest(target, timeoutMs, 0);
        } catch (IllegalArgumentException e) {
            // java.net.http messages may quote header values; the token must not leak, so say nothing specific.
            throw new IllegalArgumentException("request rejected by java.net.http: illegal character in --path, --header,"
                    + " --body or the token (values not shown)");
        }
        String expectedHost = URI.create(origin).getHost();
        if (request.uri().getHost() == null || !request.uri().getHost().equalsIgnoreCase(expectedHost)) {
            throw new IllegalArgumentException("--path changed the target host; refused");
        }
    }

    /**
     * Refuses any target that is not loopback. The host must be 127.0.0.1, localhost or [::1] AND must resolve only to
     * loopback addresses. Returns the normalised origin {@code http://host[:port]} (no path, query or credentials).
     * Shared with {@link TransferClient}.
     */
    static String requireLoopback(String base) {
        URI uri;
        try {
            uri = URI.create(base.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("--base is not a valid URL");
        }
        if (!"http".equals(uri.getScheme())) {
            throw new IllegalArgumentException("--base must use http (loopback targets only)");
        }
        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException("--base must not contain credentials");
        }
        String rawPath = uri.getRawPath();
        if ((rawPath != null && !rawPath.isEmpty() && !rawPath.equals("/"))
                || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("--base must be an origin only (http://host:port); use --path for the path");
        }
        String host = uri.getHost();
        if (host == null) {
            throw new IllegalArgumentException("--base has no host");
        }
        host = host.toLowerCase(Locale.ROOT);
        if (!LOOPBACK_HOSTS.contains(host)) {
            throw new IllegalArgumentException("refusing non-loopback target: " + host);
        }
        String bare = host.startsWith("[") ? host.substring(1, host.length() - 1) : host;
        try {
            for (InetAddress address : InetAddress.getAllByName(bare)) {
                if (!address.isLoopbackAddress()) {
                    throw new IllegalArgumentException("refusing target: " + host + " does not resolve to a loopback address");
                }
            }
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("cannot resolve " + host);
        }
        return "http://" + host + (uri.getPort() < 0 ? "" : ":" + uri.getPort());
    }

    static String expand(String template, long n) {
        return template.replace("{n}", Long.toString(n));
    }

    private static HttpRequest buildRequest(Target target, long timeoutMs, long n) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(target.origin() + expand(target.pathTemplate(), n)))
                .timeout(Duration.ofMillis(timeoutMs));
        for (String[] header : target.headers()) {
            builder.header(header[0], expand(header[1], n));
        }
        if (target.token() != null) {
            builder.header("X-Admin-Token", target.token());
        }
        HttpRequest.BodyPublisher publisher = target.bodyTemplate() == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(expand(target.bodyTemplate(), n));
        return builder.method(target.method(), publisher).build();
    }

    // -------------------------------------------------------------------------------------------- closed model

    private void runClosed(long measureStart, long deadline) throws InterruptedException {
        int users = config.users();
        int requestLimit = config.requestLimit();
        AtomicLong sequence = new AtomicLong();
        Thread[] threads = new Thread[users];
        for (int i = 0; i < users; i++) {
            threads[i] = new Thread(() -> {
                while (deadline - System.nanoTime() > 0) {
                    long n = sequence.getAndIncrement();
                    if (requestLimit >= 0 && n >= requestLimit) {
                        return;
                    }
                    long begin = System.nanoTime();
                    if (!execute(n, begin, begin - measureStart >= 0)) {
                        return;
                    }
                }
            }, "load-user-" + i);
            threads[i].start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
    }

    // ---------------------------------------------------------------------------------------------- open model

    private double runOpen(long t0, long measureStart, long deadline) throws InterruptedException {
        int requestLimit = config.requestLimit();
        Semaphore inflight = new Semaphore(config.maxInflight());
        long intervalNanos = 1_000_000_000L / config.rate();
        long maxLagNanos = 0;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            long n = 0;
            while (true) {
                if (requestLimit >= 0 && n >= requestLimit) {
                    break;
                }
                long intended = t0 + n * intervalNanos;
                if (intended - deadline >= 0) {
                    break;
                }
                long wait = intended - System.nanoTime();
                if (wait > 0) {
                    LockSupport.parkNanos(wait);
                    continue;
                }
                maxLagNanos = Math.max(maxLagNanos, -wait);
                final long sequence = n++;
                if (!inflight.tryAcquire()) {
                    dropped.incrementAndGet();
                    continue;
                }
                final boolean measured = intended - measureStart >= 0;
                executor.execute(() -> {
                    try {
                        execute(sequence, intended, measured);
                    } finally {
                        inflight.release();
                    }
                });
            }
            executor.shutdown();
            executor.awaitTermination(config.timeoutMs() + 5_000L, TimeUnit.MILLISECONDS);
        }
        return maxLagNanos / 1e6;
    }

    // ------------------------------------------------------------------------------------------ one request

    /**
     * Sends one request and records the outcome. Latency runs from {@code startNanos} to completion (in the open
     * model startNanos is the intended send time). A timeout is recorded as a censored sample (time until the timeout
     * fired) in a separate recorder so the "incl_timeouts" percentiles can include it. Returns false when the thread
     * was interrupted.
     */
    private boolean execute(long n, long startNanos, boolean measured) {
        sent.incrementAndGet();
        int status;
        try {
            HttpRequest request = buildRequest(config.target(), config.timeoutMs(), n);
            status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (HttpTimeoutException e) {
            if (measured) {
                timeouts.incrementAndGet();
                timeoutRecorder.add(System.nanoTime() - startNanos);
            }
            return true;
        } catch (IOException | RuntimeException e) {
            if (measured) {
                connectionErrors.incrementAndGet();
            }
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
        long latency = System.nanoTime() - startNanos;
        if (measured) {
            measuredCompleted.incrementAndGet();
            statuses.computeIfAbsent(status, key -> new AtomicLong()).incrementAndGet();
            if (!config.expected().isEmpty() && !config.expected().contains(status)) {
                unexpected.incrementAndGet();
            }
            recorder.add(latency);
        }
        return true;
    }

    // -------------------------------------------------------------------------------------------------- report

    private void report(long measuredNanos, double maxLagMs) {
        long[] latencies = recorder.sortedCopy();
        long[] timeoutSamples = timeoutRecorder.sortedCopy();
        long[] withTimeouts = Arrays.copyOf(latencies, latencies.length + timeoutSamples.length);
        System.arraycopy(timeoutSamples, 0, withTimeouts, latencies.length, timeoutSamples.length);
        Arrays.sort(withTimeouts);
        long discarded = recorder.discarded() + timeoutRecorder.discarded();
        double seconds = measuredNanos / 1e9;
        long completed = measuredCompleted.get();
        System.out.println("label=" + config.label());
        System.out.println("model=" + (config.open() ? "open" : "closed"));
        if (config.open()) {
            System.out.println("rate=" + config.rate());
            System.out.println("max_inflight=" + config.maxInflight());
        } else {
            System.out.println("users=" + config.users());
        }
        System.out.println("duration_s=" + config.duration());
        System.out.println("warmup_s=" + config.warmup());
        System.out.println("sent=" + sent.get());
        System.out.println("measured_completed=" + completed);
        System.out.printf(Locale.ROOT, "measured_seconds=%.2f%n", seconds);
        System.out.printf(Locale.ROOT, "throughput_rps=%.1f%n", completed / seconds);
        for (Map.Entry<Integer, AtomicLong> entry : new TreeMap<>(statuses).entrySet()) {
            System.out.println("status_" + entry.getKey() + "=" + entry.getValue().get());
        }
        System.out.println("timeouts=" + timeouts.get());
        System.out.println("connection_errors=" + connectionErrors.get());
        System.out.println("dropped=" + dropped.get());
        System.out.println("unexpected=" + unexpected.get());
        if (config.expected().isEmpty()) {
            System.out.println("expect_statuses=none");
        } else {
            StringBuilder list = new StringBuilder();
            for (int code : new TreeSet<>(config.expected())) {
                if (list.length() > 0) {
                    list.append(',');
                }
                list.append(code);
            }
            System.out.println("expect_statuses=" + list);
        }
        System.out.printf(Locale.ROOT, "p50_ms=%.3f%n", percentile(latencies, 50));
        System.out.printf(Locale.ROOT, "p95_ms=%.3f%n", percentile(latencies, 95));
        System.out.printf(Locale.ROOT, "p99_ms=%.3f%n", percentile(latencies, 99));
        System.out.printf(Locale.ROOT, "max_ms=%.3f%n", latencies.length == 0 ? 0.0 : latencies[latencies.length - 1] / 1e6);
        System.out.printf(Locale.ROOT, "p95_incl_timeouts_ms=%.3f%n", percentile(withTimeouts, 95));
        System.out.printf(Locale.ROOT, "p99_incl_timeouts_ms=%.3f%n", percentile(withTimeouts, 99));
        System.out.printf(Locale.ROOT, "generator_max_lag_ms=%.3f%n", maxLagMs);
        if (discarded > 0) {
            System.out.println("latency_samples_discarded=" + discarded);
        }
        if (dropped.get() > 0 || timeouts.get() + connectionErrors.get() > 0 || discarded > 0) {
            System.out.println("percentiles_optimistic=true");
        }
    }

    private static double percentile(long[] sortedNanos, double p) {
        if (sortedNanos.length == 0) {
            return 0.0;
        }
        int index = (int) Math.ceil(p / 100.0 * sortedNanos.length) - 1;
        return sortedNanos[Math.max(0, Math.min(sortedNanos.length - 1, index))] / 1e6;
    }

    /** Append-only, thread-safe growable array of latency samples, hard-capped at {@link #MAX_SAMPLES}. */
    private static final class LatencyRecorder {
        private long[] data = new long[1 << 12];
        private int size;
        private long discarded;

        synchronized void add(long nanos) {
            if (size >= MAX_SAMPLES) {
                discarded++;
                return;
            }
            if (size == data.length) {
                data = Arrays.copyOf(data, Math.min(MAX_SAMPLES, data.length * 2));
            }
            data[size++] = nanos;
        }

        synchronized long discarded() {
            return discarded;
        }

        synchronized long[] sortedCopy() {
            long[] copy = Arrays.copyOf(data, size);
            Arrays.sort(copy);
            return copy;
        }
    }
}
