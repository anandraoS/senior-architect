package com.senior.booknest.lab;

import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.booknest.api.ApiException;

/**
 * LAB-ONLY endpoints. The bean exists only when {@code booknest.lab.enabled=true}; otherwise these paths answer
 * 404. Every endpoint is capped so one request cannot exhaust the JVM, and the server is bound to 127.0.0.1.
 */
@RestController
@ConditionalOnProperty(name = "booknest.lab.enabled", havingValue = "true")
public class LabController {

    private static final Object LOCK = new Object();
    private static volatile long sink;

    /**
     * Allocates {@code count} short-lived arrays of {@code kb} KiB each (allocation-pressure scenario).
     * Caps: kb 1..1024, count 1..10000, kb x count at most 65536 KiB per call.
     */
    @GetMapping("/lab/allocate")
    public Map<String, Object> allocate(
            @RequestParam(name = "kb", defaultValue = "64") int kb,
            @RequestParam(name = "count", defaultValue = "100") int count) {
        if (kb < 1 || kb > 1024 || count < 1 || count > 10_000 || (long) kb * count > 65_536) {
            throw new ApiException(400, "invalid_parameter",
                    "kb must be 1..1024, count 1..10000 and kb x count at most 65536");
        }
        long checksum = 0;
        for (int i = 0; i < count; i++) {
            byte[] block = new byte[kb * 1024];
            block[0] = (byte) i;
            block[block.length - 1] = (byte) (i >> 8);
            checksum += block[0] + block[block.length - 1];
        }
        sink = checksum;
        return Map.of("allocatedKiB", (long) kb * count, "checksum", checksum);
    }

    /** Burns CPU with naive Fibonacci (CPU-hotspot scenario). n is capped at 40. */
    @GetMapping("/lab/cpu")
    public Map<String, Object> cpu(@RequestParam(name = "n", defaultValue = "30") int n) {
        if (n < 1 || n > 40) {
            throw new ApiException(400, "invalid_parameter", "n must be 1..40");
        }
        long value = HotspotMath.fib(n);
        sink = value;
        return Map.of("n", n, "fib", value);
    }

    /**
     * Holds one shared monitor for {@code holdMs} milliseconds (thread-dump scenario: concurrent callers show
     * as BLOCKED on the monitor). holdMs is capped at 200.
     */
    @GetMapping("/lab/contend")
    public Map<String, Object> contend(@RequestParam(name = "holdMs", defaultValue = "50") int holdMs) {
        if (holdMs < 0 || holdMs > 200) {
            throw new ApiException(400, "invalid_parameter", "holdMs must be 0..200");
        }
        synchronized (LOCK) {
            try {
                Thread.sleep(holdMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ApiException(503, "interrupted", "request interrupted");
            }
        }
        return Map.of("heldMs", holdMs);
    }
}
