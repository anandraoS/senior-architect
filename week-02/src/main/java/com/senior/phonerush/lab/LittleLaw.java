package com.senior.phonerush.lab;

import java.util.Locale;
import java.util.Set;

/**
 * Little's Law arithmetic for a connection pool (scenarios S02-05 and S02-06). Pure calculation, no network.
 *
 * <p>Command line: {@code --pool N} (1..10000, required) {@code --hold-ms M} (1..3600000, required)
 * {@code [--concurrency C]} (1..1000000).
 *
 * <p>Everything printed is ILLUSTRATIVE, an upper bound from arithmetic, not a measurement:
 * <ul>
 *   <li>{@code ideal_max_tps} = {@code N / (M / 1000)}: with N connections each held M milliseconds per request, at
 *       most this many requests per second can complete, assuming perfect packing and zero overhead.</li>
 *   <li>With {@code --concurrency C}: C requests arrive at the same instant and are served in waves of N, each wave
 *       taking M ms. {@code expected_wait_ms} is the AVERAGE time a request waits for a connection before its own hold
 *       starts (wave index times M, averaged over all C requests); {@code worst_wait_ms} is the wait of the last wave;
 *       {@code last_completion_ms} is when the final request finishes (waves times M).</li>
 * </ul>
 */
public final class LittleLaw {

    private LittleLaw() {
    }

    public static void main(String[] args) {
        try {
            Cli cli = Cli.parse(args, Set.of("pool", "hold-ms", "concurrency"), Set.of());
            if (!cli.has("pool") || !cli.has("hold-ms")) {
                throw new IllegalArgumentException("--pool and --hold-ms are required");
            }
            long pool = cli.integer("pool", 0, 1, 10_000);
            long holdMs = cli.integer("hold-ms", 0, 1, 3_600_000);
            boolean withConcurrency = cli.has("concurrency");
            long concurrency = cli.integer("concurrency", 0, 1, 1_000_000);

            System.out.println("ILLUSTRATIVE: Little's Law upper bound from arithmetic, not a measurement");
            System.out.println("pool=" + pool);
            System.out.println("hold_ms=" + holdMs);
            System.out.printf(Locale.ROOT, "ideal_max_tps=%.2f%n", pool / (holdMs / 1000.0));
            if (withConcurrency) {
                long fullWaves = concurrency / pool;
                long remainder = concurrency % pool;
                long waves = fullWaves + (remainder > 0 ? 1 : 0);
                // Requests in wave k (k = 0, 1, ...) wait k * holdMs. Waves 0..fullWaves-1 hold `pool` requests each,
                // the partial wave (index fullWaves) holds `remainder` requests.
                long waveIndexSum = pool * (fullWaves * (fullWaves - 1) / 2) + remainder * fullWaves;
                double averageWaitMs = (double) holdMs * waveIndexSum / concurrency;
                System.out.println("concurrency=" + concurrency);
                System.out.printf(Locale.ROOT, "expected_wait_ms=%.1f%n", averageWaitMs);
                System.out.println("worst_wait_ms=" + (waves - 1) * holdMs);
                System.out.println("last_completion_ms=" + waves * holdMs);
            }
            System.out.println("note=This is an upper bound before overhead (network, parsing, scheduling, lock waits)"
                    + " and perfect packing; virtual threads do not change it, they only let more requests wait"
                    + " cheaply while the same pool of connections is the bottleneck.");
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: LittleLaw --pool 1..10000 --hold-ms 1..3600000 [--concurrency 1..1000000]");
            System.exit(2);
        }
    }
}
