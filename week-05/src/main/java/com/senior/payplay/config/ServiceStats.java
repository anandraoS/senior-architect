package com.senior.payplay.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

import org.springframework.stereotype.Component;

import com.senior.payplay.core.view.WebhookResult;

/**
 * Thread-safe HTTP-level counters behind {@code GET /lab/stats}: the request counters (written by the stats filter) and the
 * webhook and replay counters (written by the controllers and the in-process webhook emitter). The payment, bus, provider and
 * receipt numbers come from their own owners; the lab controller assembles the whole document.
 *
 * <p>Counters use {@link LongAdder} and concurrent collections, so recording never blocks a request. The request total is
 * published LAST (after the status counter and the in-flight gauge), so a reader that polls {@code requests.total} and then
 * reads the rest never sees a half-updated request.
 */
@Component
public class ServiceStats {

    private final LongAdder requestsTotal = new LongAdder();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger maxInFlight = new AtomicInteger();
    private final ConcurrentHashMap<Integer, LongAdder> byStatus = new ConcurrentHashMap<>();

    private final LongAdder replays = new LongAdder();
    private final LongAdder webhooksApplied = new LongAdder();
    private final LongAdder webhooksDuplicate = new LongAdder();
    private final LongAdder webhooksIgnored = new LongAdder();
    private final LongAdder webhooksRejected = new LongAdder();

    /** A counted request entered the filter chain. */
    public void requestStarted() {
        int now = inFlight.incrementAndGet();
        maxInFlight.accumulateAndGet(now, Math::max);
    }

    /** The counted request finished with this HTTP status. */
    public void requestFinished(int status) {
        byStatus.computeIfAbsent(status, k -> new LongAdder()).increment();
        inFlight.decrementAndGet();
        requestsTotal.increment(); // last
    }

    /** A request was answered as an idempotent replay (payment or refund). */
    public void replay() {
        replays.increment();
    }

    /** Counts a webhook that the engine answered with 200: applied, duplicate or ignored (any other text is not counted). */
    public void webhookResult(WebhookResult result) {
        if (result == null || result.result() == null) {
            return;
        }
        switch (result.result()) {
            case "applied" -> webhooksApplied.increment();
            case "duplicate" -> webhooksDuplicate.increment();
            case "ignored" -> webhooksIgnored.increment();
            default -> {
                // an unknown result text is not a counter of the contract
            }
        }
    }

    /** Counts a webhook that was answered 400, 401 or 404. */
    public void webhookRejected() {
        webhooksRejected.increment();
    }

    /** Number of replays counted since the last reset. */
    public long replays() {
        return replays.sum();
    }

    /** Clears every counter; the live in-flight gauge is kept and becomes the new maximum. */
    public void reset() {
        requestsTotal.reset();
        byStatus.clear();
        maxInFlight.set(inFlight.get());
        resetDomainCounters();
    }

    /** Clears the replay and webhook counters only (they belong to the payment state that {@code /lab/reset} forgets). */
    public void resetDomainCounters() {
        replays.reset();
        webhooksApplied.reset();
        webhooksDuplicate.reset();
        webhooksIgnored.reset();
        webhooksRejected.reset();
    }

    /** The {@code requests} block: total, byStatus (200 always present), inFlight, maxInFlight. */
    public Map<String, Object> requests() {
        Map<String, Object> requests = new LinkedHashMap<>();
        requests.put("total", requestsTotal.sum());
        requests.put("inFlight", (long) inFlight.get());
        requests.put("maxInFlight", (long) maxInFlight.get());
        TreeMap<Integer, Long> statuses = new TreeMap<>();
        byStatus.forEach((k, v) -> statuses.put(k, v.sum()));
        statuses.putIfAbsent(200, 0L);
        Map<String, Object> statusMap = new LinkedHashMap<>();
        statuses.forEach((k, v) -> statusMap.put(Integer.toString(k), v));
        requests.put("byStatus", statusMap);
        return requests;
    }

    /** The {@code webhooks} block: applied, duplicate, ignored, rejected. */
    public Map<String, Object> webhooks() {
        Map<String, Object> webhooks = new LinkedHashMap<>();
        webhooks.put("applied", webhooksApplied.sum());
        webhooks.put("duplicate", webhooksDuplicate.sum());
        webhooks.put("ignored", webhooksIgnored.sum());
        webhooks.put("rejected", webhooksRejected.sum());
        return webhooks;
    }

    /**
     * Renders a nested map as {@code path=value} lines sorted by path, one per number, boolean or string; a null value is the
     * empty string, a list is its elements joined by commas. Nested maps are flattened with the key appended
     * ({@code requests.byStatus.200=3}).
     *
     * @param root the nested document
     * @return the lines, each ended by a line feed
     */
    public static String flat(Map<String, Object> root) {
        TreeMap<String, String> lines = new TreeMap<>();
        flatten("", root, lines);
        StringBuilder out = new StringBuilder();
        lines.forEach((k, v) -> out.append(k).append('=').append(v).append('\n'));
        return out.toString();
    }

    @SuppressWarnings("unchecked")
    private static void flatten(String prefix, Map<String, Object> map, Map<String, String> out) {
        for (Map.Entry<String, Object> e : map.entrySet()) {
            String path = prefix.isEmpty() ? e.getKey() : prefix + "." + e.getKey();
            Object value = e.getValue();
            if (value instanceof Map<?, ?> nested) {
                flatten(path, (Map<String, Object>) nested, out);
            } else if (value instanceof Iterable<?> list) {
                StringBuilder joined = new StringBuilder();
                for (Object element : list) {
                    if (joined.length() > 0) {
                        joined.append(',');
                    }
                    joined.append(element);
                }
                out.put(path, joined.toString());
            } else {
                out.put(path, value == null ? "" : value.toString());
            }
        }
    }
}
