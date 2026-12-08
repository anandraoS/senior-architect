package com.senior.booknest.lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Controlled OutOfMemoryError drill for a DISPOSABLE JVM (scenario S01-08). Run it only with a small explicit
 * heap, for example {@code java -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=.run/oom-drill ...}.
 *
 * <p>Default mode retains 256 KiB blocks until the JVM throws OutOfMemoryError, catches it, releases everything
 * and reports. The block size is deliberately below half of the smallest G1 region (1 MiB), so the blocks are
 * ordinary objects, not "humongous" allocations that each occupy whole regions and make the retained total depend
 * on region layout. {@code --guard} demonstrates the fix: a memory budget (a quarter of the max heap) is checked
 * before each allocation, so the program stops cleanly and never throws. {@code --limit-mib} is a safety stop
 * (default 4096) so that a mistakenly large -Xmx cannot make the drill consume the host: the drill prints
 * {@code safety_cap_reached=true} and stops before exhausting memory.
 */
public final class OomDrill {

    private static final int MIB = 1024 * 1024;
    private static final int BLOCK_BYTES = 256 * 1024;
    private static final int BLOCKS_PER_MIB = MIB / BLOCK_BYTES;

    private OomDrill() {
    }

    public static void main(String[] args) {
        Cli cli;
        try {
            cli = Cli.parse(args, Set.of("limit-mib"), Set.of("guard"));
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: OomDrill [--guard] [--limit-mib 1..8192]");
            System.exit(2);
            return;
        }
        int limitBlocks = cli.integer("limit-mib", 4096, 1, 8192) * BLOCKS_PER_MIB;
        long maxHeapMib = Runtime.getRuntime().maxMemory() / MIB;
        System.out.println("max_heap_mib=" + maxHeapMib);
        List<byte[]> held = new ArrayList<>();
        if (cli.flag("guard")) {
            long budgetBlocks = Math.min(limitBlocks, maxHeapMib / 4 * BLOCKS_PER_MIB);
            int retained = 0;
            while (retained < budgetBlocks) {
                held.add(new byte[BLOCK_BYTES]);
                retained++;
            }
            System.out.println("guard_budget_mib=" + (budgetBlocks / BLOCKS_PER_MIB));
            System.out.println("guard_stopped=true");
            System.out.println("retained_mib=" + (retained / BLOCKS_PER_MIB));
            System.out.println("oom_caught=false");
            return;
        }
        int retained = 0;
        try {
            while (retained < limitBlocks) {
                held.add(new byte[BLOCK_BYTES]);
                retained++;
            }
            held.clear();
            System.out.println("safety_cap_reached=true");
            System.out.println("retained_mib=" + (retained / BLOCKS_PER_MIB));
            System.out.println("oom_caught=false");
        } catch (OutOfMemoryError e) {
            held.clear();
            held = null;
            System.out.println("oom_caught=true");
            System.out.println("retained_mib=" + (retained / BLOCKS_PER_MIB));
            System.out.println("jvm_alive_after_oom=true");
        }
    }
}
