package com.senior.parcelpath.reactive.stats;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

import org.springframework.stereotype.Component;

import com.senior.parcelpath.reactive.config.ReactiveProperties;

import tools.jackson.databind.json.JsonMapper;

/**
 * Counters behind {@code GET /lab/stats} (brief 3.7): request totals, the in-flight gauge and its maximum, a status histogram,
 * the distinct client TCP ports (a proxy for connections, known defect 8), the distinct request handler thread
 * names, and the courier call outcomes. Everything is lock free; {@link #reset()} clears the counters but never the in-flight
 * gauge (requests that are running now still finish). The reactive runtime has no gRPC and no virtual threads, so those
 * sections are constants (grpc.calls 0, grpc.byCode {"OK":0} as in tracking-mvc, virtualHandlerThreads 0, tomcatMaxThreads null).
 *
 * <p>A request that ends without a response (the client disconnected, the subscription was cancelled) is counted under the
 * pseudo status 499 so that the histogram always adds up to the total once nothing is in flight.
 */
@Component
public class ReactiveStats {

    /** Mode string of this runtime in {@code runtime.mode}. */
    public static final String MODE = "reactive";

    private final ReactiveProperties props;
    private final JsonMapper mapper;

    private final LongAdder total = new LongAdder();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger maxInFlight = new AtomicInteger();
    private final ConcurrentHashMap<Integer, LongAdder> byStatus = new ConcurrentHashMap<>();
    private final Set<Integer> remotePorts = ConcurrentHashMap.newKeySet();
    private final Set<String> handlerThreads = ConcurrentHashMap.newKeySet();
    private final LongAdder courierCalls = new LongAdder();
    private final LongAdder courierOk = new LongAdder();
    private final LongAdder courierTimeouts = new LongAdder();
    private final LongAdder courierUnavailable = new LongAdder();
    private final LongAdder courierCancelled = new LongAdder();

    public ReactiveStats(ReactiveProperties props, JsonMapper mapper) {
        this.props = props;
        this.mapper = mapper;
    }

    /** A counted request started: total and gauge go up, the maximum follows. */
    public void requestStarted() {
        total.increment();
        int now = inFlight.incrementAndGet();
        maxInFlight.accumulateAndGet(now, Math::max);
    }

    /** The request left the system (any outcome): the gauge goes down. */
    public void requestFinished() {
        inFlight.decrementAndGet();
    }

    /** Status of one request (the real response status, or 499 when the client went away first). */
    public void statusRecorded(int status) {
        byStatus.computeIfAbsent(status, key -> new LongAdder()).increment();
    }

    /** Client TCP port of a request (distinct values approximate the number of client connections). */
    public void remotePort(int port) {
        remotePorts.add(port);
    }

    /** Name of the thread that accepted the request. */
    public void handlerThread(String name) {
        handlerThreads.add(name);
    }

    /** One courier call was started. */
    public void courierCall() {
        courierCalls.increment();
    }

    /** The courier answered with a valid body. */
    public void courierOk() {
        courierOk.increment();
    }

    /** The courier call hit its timeout (504). */
    public void courierTimeout() {
        courierTimeouts.increment();
    }

    /** The courier call failed: refused, reset, non-2xx or an unusable body (502). */
    public void courierUnavailable() {
        courierUnavailable.increment();
    }

    /** The courier call was cancelled because the client of the REST request disconnected (check C-12). */
    public void courierCancelled() {
        courierCancelled.increment();
    }

    /** Clears counters, ports and thread names (POST /lab/stats/reset); the in-flight gauge keeps its live value. */
    public void reset() {
        total.reset();
        maxInFlight.set(inFlight.get());
        byStatus.clear();
        remotePorts.clear();
        handlerThreads.clear();
        courierCalls.reset();
        courierOk.reset();
        courierTimeouts.reset();
        courierUnavailable.reset();
        courierCancelled.reset();
    }

    /** Value of the distinct handler thread names (tests and scripts read it through the flat format). */
    public int distinctHandlerThreads() {
        return handlerThreads.size();
    }

    /** The document of brief 3.7 as an ordered tree (null values stay null). */
    public Map<String, Object> snapshot() {
        Map<String, Object> runtime = new LinkedHashMap<>();
        runtime.put("mode", MODE);
        runtime.put("virtualThreads", false);
        runtime.put("tomcatMaxThreads", null);
        runtime.put("deadlineDefaultMs", props.deadline().defaultMs());
        runtime.put("unboundedCourier", props.lab().unboundedCourier());

        TreeMap<Integer, Long> statuses = new TreeMap<>();
        byStatus.forEach((status, count) -> statuses.put(status, count.sum()));
        statuses.putIfAbsent(200, 0L);
        Map<String, Object> statusTree = new LinkedHashMap<>();
        statuses.forEach((status, count) -> statusTree.put(Integer.toString(status), count));
        Map<String, Object> requests = new LinkedHashMap<>();
        requests.put("total", total.sum());
        requests.put("inFlight", inFlight.get());
        requests.put("maxInFlight", maxInFlight.get());
        requests.put("byStatus", statusTree);

        Map<String, Object> connections = new LinkedHashMap<>();
        connections.put("distinctRemotePorts", remotePorts.size());

        Map<String, Object> threads = new LinkedHashMap<>();
        threads.put("distinctHandlerThreads", handlerThreads.size());
        threads.put("virtualHandlerThreads", 0);

        Map<String, Object> courier = new LinkedHashMap<>();
        courier.put("calls", courierCalls.sum());
        courier.put("ok", courierOk.sum());
        courier.put("timeouts", courierTimeouts.sum());
        courier.put("unavailable", courierUnavailable.sum());
        courier.put("cancelled", courierCancelled.sum());

        // No gRPC here: the same keys as tracking-mvc with zero values (grpc.byCode.OK=0), so scripts can read them.
        Map<String, Object> grpcCodes = new LinkedHashMap<>();
        grpcCodes.put("OK", 0L);
        Map<String, Object> grpc = new LinkedHashMap<>();
        grpc.put("calls", 0L);
        grpc.put("byCode", grpcCodes);

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("runtime", runtime);
        root.put("requests", requests);
        root.put("connections", connections);
        root.put("threads", threads);
        root.put("courier", courier);
        root.put("grpc", grpc);
        return root;
    }

    /** {@code /lab/stats} as JSON. */
    public String json() {
        return mapper.writeValueAsString(snapshot());
    }

    /**
     * {@code /lab/stats?format=flat}: one {@code path=value} line per number or string (for example
     * {@code requests.byStatus.200=7}), sorted by path exactly like tracking-mvc; a null value is written as the empty string.
     */
    public String flat() {
        TreeMap<String, String> lines = new TreeMap<>();
        flatten("", snapshot(), lines);
        StringBuilder out = new StringBuilder();
        lines.forEach((path, value) -> out.append(path).append('=').append(value).append('\n'));
        return out.toString();
    }

    @SuppressWarnings("unchecked")
    private static void flatten(String prefix, Map<String, Object> tree, Map<String, String> out) {
        for (Map.Entry<String, Object> entry : tree.entrySet()) {
            String path = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            Object value = entry.getValue();
            if (value instanceof Map<?, ?> nested) {
                flatten(path, (Map<String, Object>) nested, out);
            } else {
                out.put(path, value == null ? "" : value.toString());
            }
        }
    }
}
