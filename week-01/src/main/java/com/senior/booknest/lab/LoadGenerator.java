package com.senior.booknest.lab;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;

/**
 * Small, bounded HTTP load generator that only targets loopback addresses (scenarios S01-01 .. S01-10).
 *
 * <p>Two arrival models, because they answer different questions (docs/11, docs/19):
 * <ul>
 *   <li><b>closed</b> ({@code --users N}): N virtual users each send the next request as soon as the previous one
 *       finishes. Offered load falls when the server slows down, so this model can hide overload
 *       ("coordinated omission" by construction).</li>
 *   <li><b>open</b> ({@code --mode open --rate R}): requests are scheduled at R per second whatever the server
 *       does. Each latency is measured from the INTENDED send time, so queueing delay inside the generator is
 *       counted, not hidden. When more than {@code --max-inflight} requests are still outstanding, further
 *       arrivals are DROPPED and counted as errors (the generator refuses to build an unbounded backlog).</li>
 * </ul>
 *
 * <p>{@code --requests N} (closed mode only) stops after N requests have been SENT; warm-up requests count
 * towards N, which is why the warm-up defaults to 0 in that mode; {@code --duration} remains a safety cap.
 * URL placeholders: {@code {n}} is the request sequence number, {@code {c}} a customer id 1..100.
 *
 * <p>Output is key=value lines. {@code sent} counts every request including warm-up; every other count (statuses, errors, timeouts,
 * percentiles) covers the measured window only. Percentiles cover COMPLETED requests only; when {@code dropped > 0} or any
 * timeout or connection error occurred, the line {@code percentiles_optimistic=true} is printed because those
 * requests have no latency sample.
 * {@code generator_max_lag_ms} (open mode) is the worst delay between a request's intended time and the moment the
 * generator actually dispatched it: a large value means the generator, not the server, was the bottleneck.
 */
public final class LoadGenerator {

    private static final Set<String> LOOPBACK_HOSTS = Set.of("127.0.0.1", "localhost", "[::1]");

    private final HttpClient client;
    private final String urlTemplate;
    private final long timeoutMs;
    private final LatencyRecorder recorder = new LatencyRecorder();
    private final AtomicLong sent = new AtomicLong();
    private final AtomicLong timeouts = new AtomicLong();
    private final AtomicLong connectionErrors = new AtomicLong();
    private final AtomicLong dropped = new AtomicLong();
    private final Map<Integer, AtomicLong> statuses = new java.util.concurrent.ConcurrentHashMap<>();

    private LoadGenerator(String urlTemplate, long timeoutMs) {
        this.urlTemplate = urlTemplate;
        this.timeoutMs = timeoutMs;
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(Math.min(timeoutMs, 5_000)))
                .build();
    }

    public static void main(String[] args) throws Exception {
        Cli cli;
        try {
            cli = Cli.parse(args,
                    Set.of("url", "mode", "users", "rate", "duration", "warmup", "requests", "timeout-ms",
                            "max-inflight"),
                    Set.of());
        } catch (IllegalArgumentException e) {
            usage(e.getMessage());
            return;
        }
        String url = cli.string("url", null);
        String mode = cli.string("mode", "closed");
        try {
            if (url == null) {
                throw new IllegalArgumentException("--url is required");
            }
            if (!mode.equals("closed") && !mode.equals("open")) {
                throw new IllegalArgumentException("--mode must be closed or open");
            }
            requireLoopback(url);
            int users = cli.integer("users", 4, 1, 64);
            int rate = cli.integer("rate", 50, 1, 2_000);
            int duration = cli.integer("duration", 10, 1, 300);
            boolean byRequests = cli.string("requests", null) != null;
            int requests = cli.integer("requests", 0, 1, 1_000_000);
            if (byRequests && mode.equals("open")) {
                throw new IllegalArgumentException("--requests is supported in closed mode only");
            }
            int warmup = cli.integer("warmup", byRequests ? 0 : 2, 0, 60);
            long timeoutMs = cli.integer("timeout-ms", 5_000, 100, 60_000);
            int maxInflight = cli.integer("max-inflight", 256, 1, 1_024);

            LoadGenerator generator = new LoadGenerator(url, timeoutMs);
            long t0 = System.nanoTime();
            long measureStart = t0 + warmup * 1_000_000_000L;
            long deadline = t0 + (warmup + duration) * 1_000_000_000L;
            long end;
            double maxLagMs = 0;
            if (mode.equals("closed")) {
                generator.runClosed(users, byRequests ? requests : -1, measureStart, deadline);
                end = System.nanoTime();
            } else {
                maxLagMs = generator.runOpen(rate, maxInflight, t0, measureStart, deadline);
                end = System.nanoTime();
            }
            generator.report(mode, mode.equals("closed") ? users : rate, warmup, Math.max(1, end - measureStart), maxLagMs);
        } catch (IllegalArgumentException e) {
            usage(e.getMessage());
        }
    }

    private static void usage(String message) {
        System.err.println("error: " + message);
        System.err.println("usage: LoadGenerator --url URL [--mode closed|open] [--users 1..64] [--rate 1..2000]");
        System.err.println("       [--duration 1..300] [--warmup 0..60] [--requests 1..1000000 (closed only)]");
        System.err.println("       [--timeout-ms 100..60000] [--max-inflight 1..1024]   target must be 127.0.0.1, localhost or [::1]");
        System.exit(2);
    }

    /** Refuses any target that is not loopback, whatever the placeholders expand to. */
    static void requireLoopback(String urlTemplate) {
        URI uri;
        try {
            uri = URI.create(expand(urlTemplate, 0));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("--url is not a valid URL: " + e.getMessage());
        }
        if (!"http".equals(uri.getScheme())) {
            throw new IllegalArgumentException("--url must use http (loopback targets only)");
        }
        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException("--url must not contain credentials");
        }
        if (uri.getHost() == null || !LOOPBACK_HOSTS.contains(uri.getHost())) {
            throw new IllegalArgumentException("refusing non-loopback target: " + uri.getHost());
        }
    }

    static String expand(String template, long n) {
        return template.replace("{n}", Long.toString(n)).replace("{c}", Long.toString(1 + (n % 100)));
    }

    // -------------------------------------------------------------------------------------------- closed model

    private void runClosed(int users, int requestLimit, long measureStart, long deadline) throws InterruptedException {
        AtomicLong sequence = new AtomicLong();
        Thread[] threads = new Thread[users];
        for (int i = 0; i < users; i++) {
            threads[i] = new Thread(() -> {
                while (System.nanoTime() < deadline) {
                    long n = sequence.getAndIncrement();
                    if (requestLimit >= 0 && n >= requestLimit) {
                        return;
                    }
                    long begin = System.nanoTime();
                    if (!execute(n, begin, begin >= measureStart)) {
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

    private double runOpen(int rate, int maxInflight, long t0, long measureStart, long deadline)
            throws InterruptedException {
        Semaphore inflight = new Semaphore(maxInflight);
        long intervalNanos = 1_000_000_000L / rate;
        long maxLagNanos = 0;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            long n = 0;
            while (true) {
                long intended = t0 + n * intervalNanos;
                if (intended >= deadline) {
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
                final boolean measured = intended >= measureStart;
                executor.execute(() -> {
                    try {
                        execute(sequence, intended, measured);
                    } finally {
                        inflight.release();
                    }
                });
            }
            executor.shutdown();
            executor.awaitTermination(timeoutMs + 5_000, TimeUnit.MILLISECONDS);
        }
        return maxLagNanos / 1e6;
    }

    // ------------------------------------------------------------------------------------------ one request

    /**
     * Sends one request and records the outcome. Latency runs from {@code startNanos} to completion (in the open
     * model startNanos is the intended send time). Returns false when the thread was interrupted.
     */
    private boolean execute(long n, long startNanos, boolean measured) {
        sent.incrementAndGet();
        HttpRequest request = HttpRequest.newBuilder(URI.create(expand(urlTemplate, n)))
                .timeout(Duration.ofMillis(timeoutMs))
                .GET()
                .build();
        int status;
        try {
            status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (HttpTimeoutException e) {
            if (measured) {
                timeouts.incrementAndGet();
                statuses.computeIfAbsent(-2, key -> new AtomicLong()).incrementAndGet();
            }
            return true;
        } catch (IOException e) {
            if (measured) {
                connectionErrors.incrementAndGet();
                statuses.computeIfAbsent(-1, key -> new AtomicLong()).incrementAndGet();
            }
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
        long latency = System.nanoTime() - startNanos;
        if (measured) {
            statuses.computeIfAbsent(status, key -> new AtomicLong()).incrementAndGet();
            recorder.add(latency);
        }
        return true;
    }

    // -------------------------------------------------------------------------------------------------- report

    private void report(String mode, int level, int warmup, long measuredNanos, double maxLagMs) {
        long[] latencies = recorder.sortedCopy();
        long completedOk = 0;
        long nonSuccess = 0;
        for (Map.Entry<Integer, AtomicLong> entry : new TreeMap<>(statuses).entrySet()) {
            if (entry.getKey() >= 200 && entry.getKey() < 300) {
                completedOk += entry.getValue().get();
            } else {
                nonSuccess += entry.getValue().get();
            }
        }
        long errors = nonSuccess + dropped.get();
        double seconds = measuredNanos / 1e9;
        System.out.println("mode=" + mode + (mode.equals("closed") ? " users=" : " rate_per_sec=") + level
                + " warmup_s=" + warmup);
        System.out.println("sent=" + sent.get());
        System.out.println("measured_completed=" + latencies.length);
        System.out.println("success_2xx=" + completedOk);
        System.out.println("errors=" + errors);
        System.out.println("dropped=" + dropped.get());
        System.out.println("timeouts=" + timeouts.get());
        System.out.println("connection_errors=" + connectionErrors.get());
        System.out.printf(Locale.ROOT, "measured_seconds=%.2f%n", seconds);
        System.out.printf(Locale.ROOT, "throughput_rps=%.1f%n", latencies.length / seconds);
        System.out.printf(Locale.ROOT, "p50_ms=%.3f%n", percentile(latencies, 50));
        System.out.printf(Locale.ROOT, "p95_ms=%.3f%n", percentile(latencies, 95));
        System.out.printf(Locale.ROOT, "p99_ms=%.3f%n", percentile(latencies, 99));
        System.out.printf(Locale.ROOT, "max_ms=%.3f%n", latencies.length == 0 ? 0.0 : latencies[latencies.length - 1] / 1e6);
        System.out.printf(Locale.ROOT, "generator_max_lag_ms=%.3f%n", maxLagMs);
        if (dropped.get() > 0 || timeouts.get() + connectionErrors.get() > 0) {
            System.out.println("percentiles_optimistic=true");
        }
        for (Map.Entry<Integer, AtomicLong> entry : new TreeMap<>(statuses).entrySet()) {
            String name = entry.getKey() == -1 ? "status_connection_error"
                    : entry.getKey() == -2 ? "status_timeout" : "status_" + entry.getKey();
            System.out.println(name + "=" + entry.getValue().get());
        }
    }

    private static double percentile(long[] sortedNanos, double p) {
        if (sortedNanos.length == 0) {
            return 0.0;
        }
        int index = (int) Math.ceil(p / 100.0 * sortedNanos.length) - 1;
        return sortedNanos[Math.max(0, Math.min(sortedNanos.length - 1, index))] / 1e6;
    }

    /** Append-only, thread-safe growable array of latency samples (bounded by the run length). */
    private static final class LatencyRecorder {
        private long[] data = new long[1 << 12];
        private int size;

        synchronized void add(long nanos) {
            if (size == data.length) {
                data = Arrays.copyOf(data, data.length * 2);
            }
            data[size++] = nanos;
        }

        synchronized long[] sortedCopy() {
            long[] copy = Arrays.copyOf(data, size);
            Arrays.sort(copy);
            return copy;
        }
    }
}
