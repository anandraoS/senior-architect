package com.senior.booknest.lab;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.senior.booknest.catalog.Book;
import com.senior.booknest.catalog.SyntheticData;

/**
 * ArrayList vs HashMap lookup comparison (hand-written timing harness, deliberately not JMH: see ADR-009).
 *
 * <p>Three access patterns are timed on the same synthetic books:
 * <ul>
 *   <li>{@code arraylist_scan}: find a book by SKU with a linear scan of an ArrayList, O(N);</li>
 *   <li>{@code hashmap_get}: find a book by SKU in a HashMap, expected O(1);</li>
 *   <li>{@code arraylist_index}: fetch a book by position from an ArrayList, O(1) (the pattern where an
 *       ArrayList is the right structure).</li>
 * </ul>
 * One warm-up round is discarded, then {@code --rounds} measured rounds are reported as nanoseconds per lookup.
 * The numbers are INDICATIVE only: a hand-written harness cannot rule out every JIT and cache effect, which is
 * exactly what docs/18 explains. The printed checksum prevents dead-code elimination.
 *
 * <p>Usage: {@code java -cp target/classes com.senior.booknest.lab.LookupBenchmark --size 10000 --lookups 2000}
 */
public final class LookupBenchmark {

    private LookupBenchmark() {
    }

    public static void main(String[] args) {
        Cli cli;
        try {
            cli = Cli.parse(args, Set.of("size", "lookups", "rounds"), Set.of());
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: LookupBenchmark [--size 100..2000000] [--lookups 1..1000000] [--rounds 1..20]");
            System.exit(2);
            return;
        }
        int size = cli.integer("size", 10_000, 100, 2_000_000);
        int lookups = cli.integer("lookups", 2_000, 1, 1_000_000);
        int rounds = cli.integer("rounds", 5, 1, 20);

        List<Book> list = new ArrayList<>(SyntheticData.books(size));
        Map<String, Book> map = new HashMap<>(size * 2);
        for (Book book : list) {
            map.put(book.sku(), book);
        }
        String[] keys = new String[lookups];
        int[] positions = new int[lookups];
        for (int i = 0; i < lookups; i++) {
            positions[i] = (int) (((long) i * 7919L) % size);
            keys[i] = list.get(positions[i]).sku();
        }

        long checksum = 0;
        long[] scan = new long[rounds];
        long[] hash = new long[rounds];
        long[] index = new long[rounds];
        for (int round = -1; round < rounds; round++) {
            long t0 = System.nanoTime();
            long a = 0;
            for (String key : keys) {
                for (Book book : list) {
                    if (book.sku().equals(key)) {
                        a += book.id();
                        break;
                    }
                }
            }
            long t1 = System.nanoTime();
            long b = 0;
            for (String key : keys) {
                b += map.get(key).id();
            }
            long t2 = System.nanoTime();
            long c = 0;
            for (int position : positions) {
                c += list.get(position).id();
            }
            long t3 = System.nanoTime();
            checksum += a + b + c;
            if (round >= 0) {
                scan[round] = (t1 - t0) / lookups;
                hash[round] = (t2 - t1) / lookups;
                index[round] = (t3 - t2) / lookups;
            }
        }
        System.out.println("size=" + size + " lookups=" + lookups + " rounds=" + rounds);
        report("arraylist_scan", scan);
        report("hashmap_get", hash);
        report("arraylist_index", index);
        System.out.println("checksum=" + checksum);
        System.out.println("note=indicative only; hand-written harness, not JMH");
    }

    private static void report(String name, long[] nanosPerLookup) {
        long min = Long.MAX_VALUE;
        long max = 0;
        long sum = 0;
        for (long value : nanosPerLookup) {
            min = Math.min(min, value);
            max = Math.max(max, value);
            sum += value;
        }
        System.out.println(name + "_ns_per_lookup_min=" + min);
        System.out.println(name + "_ns_per_lookup_mean=" + (sum / nanosPerLookup.length));
        System.out.println(name + "_ns_per_lookup_max=" + max);
    }
}
