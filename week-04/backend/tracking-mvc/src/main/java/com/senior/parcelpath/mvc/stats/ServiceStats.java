package com.senior.parcelpath.mvc.stats;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;

import org.springframework.stereotype.Component;

import com.senior.parcelpath.mvc.config.ParcelPathProperties;
import com.senior.parcelpath.mvc.config.RuntimeInfo;

import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Thread-safe counters behind {@code GET /lab/stats} (brief 3.7). Written by the request filter (REST), the gRPC service and the
 * courier client; read by the lab controller. Counters use {@link LongAdder} and concurrent collections, so recording never
 * blocks a request.
 *
 * <p>What is counted: REST requests under {@code /api/v1/} and gRPC calls share the in-flight gauge and the handler-thread sets;
 * {@code requests.total} and {@code requests.byStatus} are REST only, {@code grpc.calls} and {@code grpc.byCode} are gRPC only.
 * The sets of remote ports and thread names are capped, so a long virtual-thread run (one new thread per request) cannot grow
 * memory without bound.
 */
@Component
public class ServiceStats {

    /** Upper bound of each distinct-value set (ports are bounded by 65535 anyway). */
    private static final int SET_CAP = 100_000;

    private final RuntimeInfo runtime;
    private final ParcelPathProperties props;

    private final LongAdder requestsTotal = new LongAdder();
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger maxInFlight = new AtomicInteger();
    private final ConcurrentHashMap<Integer, LongAdder> byStatus = new ConcurrentHashMap<>();
    private final Set<Integer> remotePorts = ConcurrentHashMap.newKeySet();
    private final Set<String> handlerThreads = ConcurrentHashMap.newKeySet();
    private final Set<String> virtualHandlerThreads = ConcurrentHashMap.newKeySet();

    private final LongAdder courierCalls = new LongAdder();
    private final LongAdder courierOk = new LongAdder();
    private final LongAdder courierTimeouts = new LongAdder();
    private final LongAdder courierUnavailable = new LongAdder();
    private final LongAdder courierCancelled = new LongAdder();

    private final LongAdder grpcCalls = new LongAdder();
    private final ConcurrentHashMap<String, LongAdder> grpcByCode = new ConcurrentHashMap<>();

    /**
     * Creates the counters.
     *
     * @param runtime mode, thread flag and Tomcat size for the {@code runtime} block
     * @param props   deadline default and the unbounded-courier flag for the {@code runtime} block
     */
    public ServiceStats(RuntimeInfo runtime, ParcelPathProperties props) {
        this.runtime = runtime;
        this.props = props;
    }

    // ---- REST (RequestStatsFilter) ----

    /** A REST request under /api/v1 entered the handler chain on the current thread. */
    public void requestStarted(int remotePort) {
        enter();
        if (remotePort > 0 && remotePorts.size() < SET_CAP) {
            remotePorts.add(remotePort);
        }
    }

    /** The REST request finished with this HTTP status (after the response was produced). */
    public void requestFinished(int status) {
        // Order matters for readers that poll "requests.total" and then read the rest: the total is published LAST, so a
        // reader that sees the new total also sees the status counter and the in-flight gauge of the same request.
        byStatus.computeIfAbsent(status, k -> new LongAdder()).increment();
        inFlight.decrementAndGet();
        requestsTotal.increment();
    }

    // ---- gRPC (ParcelTrackingGrpcService) ----

    /** A gRPC call entered its handler on the current thread. */
    public void grpcStarted() {
        enter();
    }

    /** The gRPC call ended with this status code name (for example OK, NOT_FOUND, CANCELLED). */
    public void grpcFinished(String codeName) {
        // Same rule as requestFinished: the call total is published last.
        grpcByCode.computeIfAbsent(codeName, k -> new LongAdder()).increment();
        inFlight.decrementAndGet();
        grpcCalls.increment();
    }

    // ---- courier client ----

    /** A courier call was started. */
    public void courierCall() {
        courierCalls.increment();
    }

    /** The courier answered with a valid ETA. */
    public void courierOk() {
        courierOk.increment();
    }

    /** The courier call ran out of time. */
    public void courierTimeout() {
        courierTimeouts.increment();
    }

    /** The courier was unreachable, answered with a bad status or sent an unusable body. */
    public void courierUnavailable() {
        courierUnavailable.increment();
    }

    /** The courier call was cancelled on purpose because the caller went away (counted by whoever cancels). */
    public void courierCancelled() {
        courierCancelled.increment();
    }

    // ---- lab ----

    /** Clears counters, remote ports and thread sets; the live in-flight gauge is kept and becomes the new maximum. */
    public void reset() {
        requestsTotal.reset();
        byStatus.clear();
        remotePorts.clear();
        handlerThreads.clear();
        virtualHandlerThreads.clear();
        courierCalls.reset();
        courierOk.reset();
        courierTimeouts.reset();
        courierUnavailable.reset();
        courierCancelled.reset();
        grpcCalls.reset();
        grpcByCode.clear();
        maxInFlight.set(inFlight.get());
    }

    /**
     * Renders the stats as JSON in exactly the shape of brief 3.7 (property order as documented, nulls kept).
     *
     * @param mapper the shared mapper
     * @return the JSON text
     */
    public String toJson(JsonMapper mapper) {
        return mapper.writeValueAsString(toNode(mapper, snapshot()));
    }

    /**
     * Renders the stats as {@code path=value} lines, sorted by key, one per number or string; a null value is the empty string.
     * Maps are flattened with the key appended ({@code requests.byStatus.200=3}).
     *
     * @return the lines, each ended by a line feed
     */
    public String toFlat() {
        TreeMap<String, String> lines = new TreeMap<>();
        flatten("", snapshot(), lines);
        StringBuilder out = new StringBuilder();
        lines.forEach((k, v) -> out.append(k).append('=').append(v).append('\n'));
        return out.toString();
    }

    // ---- internals ----

    private void enter() {
        int now = inFlight.incrementAndGet();
        maxInFlight.accumulateAndGet(now, Math::max);
        Thread t = Thread.currentThread();
        String name = t.getName().isEmpty() ? "virtual-" + t.threadId() : t.getName();
        if (handlerThreads.size() < SET_CAP) {
            handlerThreads.add(name);
        }
        if (t.isVirtual() && virtualHandlerThreads.size() < SET_CAP) {
            virtualHandlerThreads.add(name);
        }
    }

    /** Consistent-enough view: every group is read once; the shape is a nested map in document order. */
    private Map<String, Object> snapshot() {
        Map<String, Object> root = new LinkedHashMap<>();

        Map<String, Object> rt = new LinkedHashMap<>();
        rt.put("mode", runtime.mode());
        rt.put("virtualThreads", runtime.virtualThreads());
        rt.put("tomcatMaxThreads", runtime.tomcatMaxThreads());
        rt.put("deadlineDefaultMs", props.deadline().defaultMs());
        rt.put("unboundedCourier", props.lab().unboundedCourier());
        root.put("runtime", rt);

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
        root.put("requests", requests);

        Map<String, Object> connections = new LinkedHashMap<>();
        connections.put("distinctRemotePorts", (long) remotePorts.size());
        root.put("connections", connections);

        Map<String, Object> threads = new LinkedHashMap<>();
        threads.put("distinctHandlerThreads", (long) handlerThreads.size());
        threads.put("virtualHandlerThreads", (long) virtualHandlerThreads.size());
        root.put("threads", threads);

        Map<String, Object> courier = new LinkedHashMap<>();
        courier.put("calls", courierCalls.sum());
        courier.put("ok", courierOk.sum());
        courier.put("timeouts", courierTimeouts.sum());
        courier.put("unavailable", courierUnavailable.sum());
        courier.put("cancelled", courierCancelled.sum());
        root.put("courier", courier);

        Map<String, Object> grpc = new LinkedHashMap<>();
        grpc.put("calls", grpcCalls.sum());
        TreeMap<String, Long> codes = new TreeMap<>();
        grpcByCode.forEach((k, v) -> codes.put(k, v.sum()));
        codes.putIfAbsent("OK", 0L);
        Map<String, Object> codeMap = new LinkedHashMap<>();
        codes.forEach(codeMap::put);
        grpc.put("byCode", codeMap);
        root.put("grpc", grpc);

        return root;
    }

    @SuppressWarnings("unchecked")
    private static ObjectNode toNode(JsonMapper mapper, Map<String, Object> map) {
        ObjectNode node = mapper.createObjectNode(); // ObjectNode keeps insertion order
        for (Map.Entry<String, Object> e : map.entrySet()) {
            String key = e.getKey();
            Object value = e.getValue();
            if (value == null) {
                node.putNull(key);
            } else if (value instanceof Map<?, ?> nested) {
                node.set(key, toNode(mapper, (Map<String, Object>) nested));
            } else if (value instanceof Long l) {
                node.put(key, l.longValue());
            } else if (value instanceof Integer i) {
                node.put(key, i.intValue());
            } else if (value instanceof Boolean b) {
                node.put(key, b.booleanValue());
            } else {
                node.put(key, value.toString());
            }
        }
        return node;
    }

    @SuppressWarnings("unchecked")
    private static void flatten(String prefix, Map<String, Object> map, Map<String, String> out) {
        for (Map.Entry<String, Object> e : map.entrySet()) {
            String path = prefix.isEmpty() ? e.getKey() : prefix + "." + e.getKey();
            Object value = e.getValue();
            if (value instanceof Map<?, ?> nested) {
                flatten(path, (Map<String, Object>) nested, out);
            } else {
                out.put(path, value == null ? "" : value.toString());
            }
        }
    }
}
