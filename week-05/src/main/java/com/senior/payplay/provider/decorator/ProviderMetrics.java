package com.senior.payplay.provider.decorator;

import com.senior.payplay.port.ProviderResult;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe provider counters (what {@code /lab/stats} shows under {@code providers}).
 *
 * <p>Per provider: {@code calls}, {@code approved}, {@code declined}, {@code pending}, {@code notProcessed},
 * {@code unknown}, {@code charges}, {@code refunds}, {@code queries}. Consistency rule: {@code record} increments the
 * outcome and operation counters first and {@code calls} LAST, and {@code snapshot} reads {@code calls} FIRST, so a
 * reader never sees more calls than outcomes.</p>
 */
public final class ProviderMetrics {

    public static final String OP_CHARGE = "charge";
    public static final String OP_REFUND = "refund";
    public static final String OP_QUERY = "query";

    private static final class Counters {
        final AtomicLong calls = new AtomicLong();
        final AtomicLong approved = new AtomicLong();
        final AtomicLong declined = new AtomicLong();
        final AtomicLong pending = new AtomicLong();
        final AtomicLong notProcessed = new AtomicLong();
        final AtomicLong unknown = new AtomicLong();
        final AtomicLong charges = new AtomicLong();
        final AtomicLong refunds = new AtomicLong();
        final AtomicLong queries = new AtomicLong();
    }

    private final ConcurrentHashMap<String, Counters> byProvider = new ConcurrentHashMap<>();

    public ProviderMetrics() {
    }

    /**
     * Records one finished call.
     *
     * @param operation {@link #OP_CHARGE}, {@link #OP_REFUND} or {@link #OP_QUERY} (another value only counts the
     *                  call and its outcome)
     * @param nanos     the call's duration; accepted for the decorator contract, not aggregated (no latency
     *                  histogram is built in this project)
     */
    public void record(String provider, String operation, ProviderResult.Outcome outcome, long nanos) {
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(outcome, "outcome");
        Counters c = byProvider.computeIfAbsent(provider, key -> new Counters());
        switch (operation) {
            case OP_CHARGE -> c.charges.incrementAndGet();
            case OP_REFUND -> c.refunds.incrementAndGet();
            case OP_QUERY -> c.queries.incrementAndGet();
            default -> { }
        }
        switch (outcome) {
            case APPROVED -> c.approved.incrementAndGet();
            case DECLINED -> c.declined.incrementAndGet();
            case ACCEPTED_PENDING -> c.pending.incrementAndGet();
            case NOT_PROCESSED -> c.notProcessed.incrementAndGet();
            case UNKNOWN -> c.unknown.incrementAndGet();
        }
        c.calls.incrementAndGet(); // the total last
    }

    /** provider (ascending) -> counter name -> value. */
    public Map<String, Map<String, Long>> snapshot() {
        Map<String, Map<String, Long>> out = new TreeMap<>();
        for (Map.Entry<String, Counters> entry : byProvider.entrySet()) {
            Counters c = entry.getValue();
            Map<String, Long> values = new LinkedHashMap<>();
            values.put("calls", c.calls.get()); // read first
            values.put("approved", c.approved.get());
            values.put("declined", c.declined.get());
            values.put("pending", c.pending.get());
            values.put("notProcessed", c.notProcessed.get());
            values.put("unknown", c.unknown.get());
            values.put("charges", c.charges.get());
            values.put("refunds", c.refunds.get());
            values.put("queries", c.queries.get());
            out.put(entry.getKey(), Collections.unmodifiableMap(values));
        }
        return Collections.unmodifiableMap(out);
    }

    public void reset() {
        byProvider.clear();
    }
}
