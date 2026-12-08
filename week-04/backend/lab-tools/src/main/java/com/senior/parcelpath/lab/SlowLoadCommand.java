package com.senior.parcelpath.lab;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * {@code slowload}: closed-model load against the ETA endpoint, which depends on the slow courier. GENERATED / NOT
 * EXECUTED.
 *
 * <p>Closed model: {@code concurrency} worker threads share an {@link AtomicInteger} holding the number of requests
 * still to send; each worker sends the next request only after the previous one finished, so at most
 * {@code concurrency} requests are in flight. All workers wait on a start latch so that they begin together. Each
 * request is {@code GET /api/v1/parcels/<parcel>/eta}, with {@code X-Deadline-Ms} when {@code --deadline-ms} is given,
 * through one shared JDK HttpClient with a per-request timeout ({@code --client-timeout-ms}).
 *
 * <p>Classification: 200 {@code ok_200}, 504 {@code deadline_504}, 502 {@code unavailable_502}, 503 {@code busy_503},
 * any other status {@code other}; an exception counts in {@code errors} (and in {@code client_timeouts} when it is a
 * {@link HttpTimeoutException}). Latencies of every request that got an answer feed the percentiles; {@code elapsed_ms}
 * is the wall time of the whole run. Workers are joined with a bound derived from the client timeout, then
 * interrupted, so the tool cannot hang.
 */
final class SlowLoadCommand {

    private SlowLoadCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv,
                Set.of("base", "requests", "concurrency", "deadline-ms", "parcel", "client-timeout-ms"), Set.of());
        Loopback.Base base = Loopback.base("--base", args.required("base"));
        int requests = args.integer("requests", 100, 1, 100_000);
        int concurrency = args.integer("concurrency", 10, 1, 2000);
        long deadlineMs = args.longValue("deadline-ms", -1, 0, 3_600_000);
        String parcel = args.parcel("parcel", "PP-000050");
        long clientTimeoutMs = args.longValue("client-timeout-ms", 8000, 1, 600_000);
        boolean sendDeadline = args.has("deadline-ms");

        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        URI uri = URI.create(base.url() + "/api/v1/parcels/" + parcel + "/eta");

        AtomicInteger remaining = new AtomicInteger(requests);
        AtomicInteger recorded = new AtomicInteger();
        AtomicInteger ok200 = new AtomicInteger();
        AtomicInteger deadline504 = new AtomicInteger();
        AtomicInteger unavailable502 = new AtomicInteger();
        AtomicInteger busy503 = new AtomicInteger();
        AtomicInteger other = new AtomicInteger();
        AtomicInteger errors = new AtomicInteger();
        AtomicInteger clientTimeouts = new AtomicInteger();
        long[] latencies = new long[requests];
        CountDownLatch start = new CountDownLatch(1);

        Runnable worker = () -> {
            try {
                start.await();
                while (remaining.getAndDecrement() > 0) {
                    HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                            .timeout(Duration.ofMillis(clientTimeoutMs))
                            .header("Accept", "application/json")
                            .GET();
                    if (sendDeadline) {
                        builder.header("X-Deadline-Ms", Long.toString(deadlineMs));
                    }
                    long begin = System.nanoTime();
                    try {
                        HttpResponse<Void> response = client.send(builder.build(), HttpResponse.BodyHandlers.discarding());
                        latencies[recorded.getAndIncrement()] = System.nanoTime() - begin;
                        switch (response.statusCode()) {
                            case 200 -> ok200.incrementAndGet();
                            case 504 -> deadline504.incrementAndGet();
                            case 502 -> unavailable502.incrementAndGet();
                            case 503 -> busy503.incrementAndGet();
                            default -> other.incrementAndGet();
                        }
                    } catch (IOException | RuntimeException e) {
                        errors.incrementAndGet();
                        if (isTimeout(e)) {
                            clientTimeouts.incrementAndGet();
                        }
                    }
                }
            } catch (InterruptedException e) {
                errors.incrementAndGet();
                Thread.currentThread().interrupt();
            }
        };

        Thread[] threads = new Thread[concurrency];
        for (int i = 0; i < concurrency; i++) {
            threads[i] = new Thread(worker, "slowload-" + i);
            threads[i].start();
        }
        // Upper bound for the whole run: every worker needs at most ceil(requests/concurrency) requests of at most one
        // client timeout each, plus slack.
        long waves = (requests + concurrency - 1L) / concurrency + 1;
        long budgetMs = waves * (clientTimeoutMs + 100) + 10_000;
        long wallStart = System.nanoTime();
        start.countDown();
        long limit = wallStart + budgetMs * 1_000_000L;
        try {
            for (Thread thread : threads) {
                long leftMs = Math.max(1, (limit - System.nanoTime()) / 1_000_000L);
                thread.join(leftMs);
            }
        } finally {
            boolean interrupted = false;
            for (Thread thread : threads) {
                if (thread.isAlive()) {
                    interrupted = true;
                    thread.interrupt();
                    thread.join(2000);
                }
            }
            if (interrupted) {
                err.println("slowload: workers were interrupted after the time budget");
            }
            client.close();
        }
        long wallNanos = System.nanoTime() - wallStart;

        long[] completed = Arrays.copyOf(latencies, Math.min(recorded.get(), requests));
        out.println("requests=" + requests);
        out.println("ok_200=" + ok200.get());
        out.println("deadline_504=" + deadline504.get());
        out.println("unavailable_502=" + unavailable502.get());
        out.println("busy_503=" + busy503.get());
        out.println("other=" + other.get());
        out.println("errors=" + errors.get());
        out.println("client_timeouts=" + clientTimeouts.get());
        Percentiles.print(out, completed);
        out.println("max_ms=" + Percentiles.format(Percentiles.maxMs(completed)));
        out.println("elapsed_ms=" + wallNanos / 1_000_000);
        return 0;
    }

    /** True when the exception or one of its causes is a request or connect timeout. */
    static boolean isTimeout(Throwable error) {
        Throwable current = error;
        for (int depth = 0; current != null && depth < 10; depth++) {
            if (current instanceof HttpTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
