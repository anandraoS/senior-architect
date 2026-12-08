package com.senior.booknest.lab;

/** Deliberately CPU-bound arithmetic for the profiling lab. */
public final class HotspotMath {

    private HotspotMath() {
    }

    /** Naive exponential-time Fibonacci. The call tree is the hotspot a CPU profile shows. Caller bounds n. */
    public static long fib(int n) {
        return n < 2 ? n : fib(n - 1) + fib(n - 2);
    }
}
