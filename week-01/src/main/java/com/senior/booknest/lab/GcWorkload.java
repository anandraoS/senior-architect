package com.senior.booknest.lab;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Standalone allocation workload for comparing garbage collectors on a bounded heap (scenario S01-03).
 *
 * <p>It builds a live set of {@code --live-mb} MiB (64 KiB blocks), then {@code --threads} workers allocate
 * short-lived 16 KiB blocks for {@code --seconds}; roughly one operation in 1,000 replaces a block of the live
 * set so objects are promoted and old blocks die (a realistic generational pattern). Each operation's wall time is
 * recorded in a power-of-two microsecond histogram; the maximum and an approximate p99 show pause-induced stalls.
 *
 * <p>Output is key=value lines. {@code gc_pause_*} sums only collector beans that report stop-the-world work
 * (beans whose name contains "Cycles" or "Concurrent" are excluded, because their time overlaps with the
 * application and is not comparable between collectors). Bean names differ between collectors and JDK builds,
 * so every name is printed in {@code gc_beans}; the GC log (-Xlog:gc*) is the authoritative record.
 *
 * <p>Run with a bounded heap, for example
 * {@code java -Xms512m -Xmx512m -XX:+UseG1GC -cp target/classes com.senior.booknest.lab.GcWorkload --seconds 20}.
 */
public final class GcWorkload {

    private static final int BLOCK_BYTES = 64 * 1024;
    private static final int TEMP_BYTES = 16 * 1024;
    private static final int BUCKETS = 40;

    private GcWorkload() {
    }

    public static void main(String[] args) throws InterruptedException {
        Cli cli;
        try {
            cli = Cli.parse(args, Set.of("seconds", "live-mb", "threads"), Set.of());
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: GcWorkload [--seconds 1..600] [--live-mb 0..2048] [--threads 1..8]");
            System.exit(2);
            return;
        }
        int seconds = cli.integer("seconds", 20, 1, 600);
        int liveMb = cli.integer("live-mb", 128, 0, 2048);
        int threads = cli.integer("threads", 2, 1, 8);
        long maxHeapMb = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        if (liveMb > maxHeapMb * 8 / 10) {
            System.err.println("error: --live-mb " + liveMb + " is more than 80% of the max heap (" + maxHeapMb
                    + " MiB); lower it or raise -Xmx");
            System.exit(2);
            return;
        }

        int blocks = (int) ((long) liveMb * 1024 * 1024 / BLOCK_BYTES);
        List<byte[]> live = new ArrayList<>(blocks);
        for (int i = 0; i < blocks; i++) {
            live.add(new byte[BLOCK_BYTES]);
        }
        final Object[] liveArray = live.toArray();
        live = null; // the array is now the only owner of the live set, so replaced blocks really die

        AtomicLong ops = new AtomicLong();
        AtomicLong sink = new AtomicLong();
        long[][] histograms = new long[threads][BUCKETS];
        long deadline = System.nanoTime() + seconds * 1_000_000_000L;
        Thread[] workers = new Thread[threads];
        long startNanos = System.nanoTime();
        for (int t = 0; t < threads; t++) {
            final long[] histogram = histograms[t];
            workers[t] = new Thread(() -> {
                ThreadLocalRandom random = ThreadLocalRandom.current();
                long localOps = 0;
                long localSink = 0;
                while (System.nanoTime() < deadline) {
                    long begin = System.nanoTime();
                    byte[] temp = new byte[TEMP_BYTES];
                    temp[0] = (byte) localOps;
                    temp[TEMP_BYTES - 1] = (byte) (localOps >> 8);
                    localSink += temp[0] + temp[TEMP_BYTES - 1];
                    if (blocks > 0 && random.nextInt(1000) == 0) {
                        synchronized (liveArray) {
                            liveArray[random.nextInt(blocks)] = new byte[BLOCK_BYTES];
                        }
                    }
                    long micros = Math.max(1, (System.nanoTime() - begin) / 1000);
                    histogram[Math.min(BUCKETS - 1, 63 - Long.numberOfLeadingZeros(micros))]++;
                    localOps++;
                }
                ops.addAndGet(localOps);
                sink.addAndGet(localSink);
            }, "gc-workload-" + t);
            workers[t].start();
        }
        for (Thread worker : workers) {
            worker.join();
        }
        double elapsedSeconds = (System.nanoTime() - startNanos) / 1e9;

        long[] merged = new long[BUCKETS];
        long total = 0;
        int highest = 0;
        for (long[] histogram : histograms) {
            for (int b = 0; b < BUCKETS; b++) {
                merged[b] += histogram[b];
                total += histogram[b];
                if (histogram[b] > 0) {
                    highest = Math.max(highest, b);
                }
            }
        }
        long cumulative = 0;
        int p99Bucket = 0;
        for (int b = 0; b < BUCKETS; b++) {
            cumulative += merged[b];
            if (cumulative >= Math.ceil(total * 0.99)) {
                p99Bucket = b;
                break;
            }
        }

        List<String> names = new ArrayList<>();
        long pauseCount = 0;
        long pauseMillis = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            names.add(bean.getName());
            if (!bean.getName().contains("Cycles") && !bean.getName().contains("Concurrent")) {
                pauseCount += Math.max(0, bean.getCollectionCount());
                pauseMillis += Math.max(0, bean.getCollectionTime());
            }
        }
        System.out.println("seconds=" + seconds + " live_mb=" + liveMb + " threads=" + threads + " max_heap_mb=" + maxHeapMb);
        System.out.println("gc_beans=" + String.join("|", names));
        System.out.println("ops=" + ops.get());
        System.out.printf(Locale.ROOT, "ops_per_sec=%.0f%n", ops.get() / elapsedSeconds);
        System.out.println("op_latency_p99_upper_bound_us=" + (1L << (p99Bucket + 1)));
        System.out.println("op_latency_max_upper_bound_us=" + (1L << (highest + 1)));
        System.out.println("gc_pause_count=" + pauseCount);
        System.out.println("gc_pause_total_ms=" + pauseMillis);
        System.out.println("checksum=" + sink.get());
    }
}
