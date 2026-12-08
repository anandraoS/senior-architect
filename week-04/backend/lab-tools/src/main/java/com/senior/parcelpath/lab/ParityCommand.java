package com.senior.parcelpath.lab;

import com.senior.parcelpath.grpc.v1.HistoryRequest;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * {@code parity}: proves that REST and gRPC return the same values (brief 3.2 same-result rule). GENERATED / NOT
 * EXECUTED.
 *
 * <p>For {@code PP-000001..PP-0000NN} the REST {@code tracking} body and the gRPC {@code GetTracking} reply are compared
 * field by field, and so are the first history page (limit 20) of REST and gRPC {@code ListHistory}. The gRPC reply is
 * first converted to the REST shape ({@link GrpcSupport}: status without prefix, empty string to null), then both
 * trees are compared recursively over the union of their property names, so a property that exists on one side only is
 * reported as well. Calls that fail are counted in {@code rest_errors} / {@code grpc_errors} and that parcel part is
 * skipped (an error is not a mismatch). Every call has its own timeout.
 *
 * <p>Output: {@code parcels_checked, tracking_mismatches, history_mismatches, rest_errors, grpc_errors, parity_ok}
 * then up to 100 lines {@code mismatch=<parcel>:<field>:<rest>:<grpc>} (whitespace in values becomes an underscore).
 * The exit status is 0 even when {@code parity_ok=false}: the scenario decides.
 */
final class ParityCommand {

    private static final int HISTORY_LIMIT = 20;
    private static final int MAX_MISMATCH_LINES = 100;
    private static final Duration REST_TIMEOUT = Duration.ofSeconds(5);
    private static final long GRPC_TIMEOUT_SECONDS = 5;

    private ParityCommand() {
    }

    /** Mutable counters of one run (single thread). */
    private static final class Tally {
        int trackingMismatches;
        int historyMismatches;
        int restErrors;
        int grpcErrors;
        final List<String> lines = new ArrayList<>();
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("rest", "grpc", "parcels"), Set.of());
        Loopback.Base rest = Loopback.base("--rest", args.required("rest"));
        Loopback.Target grpc = Loopback.target("--grpc", args.required("grpc"));
        int parcels = args.integer("parcels", 100, 1, 100);

        Tally tally = new Tally();
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        ManagedChannel channel = GrpcSupport.open(grpc);
        try {
            ParcelTrackingGrpc.ParcelTrackingBlockingStub stub = ParcelTrackingGrpc.newBlockingStub(channel);
            for (int i = 1; i <= parcels; i++) {
                String id = String.format(Locale.ROOT, "PP-%06d", i);
                compareTracking(id, http, rest, stub, tally, err);
                compareHistory(id, http, rest, stub, tally, err);
            }
        } finally {
            GrpcSupport.close(channel);
            http.close();
        }

        boolean ok = tally.trackingMismatches == 0 && tally.historyMismatches == 0
                && tally.restErrors == 0 && tally.grpcErrors == 0;
        out.println("parcels_checked=" + parcels);
        out.println("tracking_mismatches=" + tally.trackingMismatches);
        out.println("history_mismatches=" + tally.historyMismatches);
        out.println("rest_errors=" + tally.restErrors);
        out.println("grpc_errors=" + tally.grpcErrors);
        out.println("parity_ok=" + ok);
        int printed = Math.min(tally.lines.size(), MAX_MISMATCH_LINES);
        for (int i = 0; i < printed; i++) {
            out.println(tally.lines.get(i));
        }
        return 0;
    }

    private static void compareTracking(String id, HttpClient http, Loopback.Base rest,
                                        ParcelTrackingGrpc.ParcelTrackingBlockingStub stub, Tally tally,
                                        PrintStream err) throws InterruptedException {
        Map<String, Object> restBody = fetchRest(http, rest, "/api/v1/parcels/" + id + "/tracking", tally, err);
        Map<String, Object> grpcBody = null;
        try {
            // withDeadlineAfter is evaluated per call: the deadline starts now, not at stub creation
            grpcBody = GrpcSupport.trackingBody(stub.withDeadlineAfter(GRPC_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .getTracking(TrackingRequest.newBuilder().setParcelId(id).build()));
        } catch (StatusRuntimeException e) {
            tally.grpcErrors++;
            err.println("grpc GetTracking " + id + " failed: " + e.getStatus().getCode());
        }
        if (restBody != null && grpcBody != null) {
            tally.trackingMismatches += diffInto(id, restBody, grpcBody, tally.lines);
        }
    }

    private static void compareHistory(String id, HttpClient http, Loopback.Base rest,
                                       ParcelTrackingGrpc.ParcelTrackingBlockingStub stub, Tally tally,
                                       PrintStream err) throws InterruptedException {
        Map<String, Object> restBody = fetchRest(http, rest,
                "/api/v1/parcels/" + id + "/history?limit=" + HISTORY_LIMIT, tally, err);
        Map<String, Object> grpcBody = null;
        try {
            grpcBody = GrpcSupport.historyBody(stub.withDeadlineAfter(GRPC_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .listHistory(HistoryRequest.newBuilder().setParcelId(id).setLimit(HISTORY_LIMIT).build()));
        } catch (StatusRuntimeException e) {
            tally.grpcErrors++;
            err.println("grpc ListHistory " + id + " failed: " + e.getStatus().getCode());
        }
        if (restBody != null && grpcBody != null) {
            tally.historyMismatches += diffInto(id, restBody, grpcBody, tally.lines);
        }
    }

    /** GET on the REST base; returns the parsed object, or null (and counts a REST error) on any failure. */
    private static Map<String, Object> fetchRest(HttpClient http, Loopback.Base base, String path, Tally tally,
                                                 PrintStream err) throws InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(base.url() + path))
                .timeout(REST_TIMEOUT).header("Accept", "application/json").GET().build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                tally.restErrors++;
                err.println("rest " + path + " answered " + response.statusCode());
                return null;
            }
            return Json.parseObject(response.body());
        } catch (IOException | RuntimeException e) {
            tally.restErrors++;
            err.println("rest " + path + " failed: " + e.getClass().getSimpleName());
            return null;
        }
    }

    /** Compares both trees, appends one {@code mismatch=} line per difference and returns the number of differences. */
    private static int diffInto(String parcel, Map<String, Object> rest, Map<String, Object> grpc, List<String> lines) {
        List<String[]> differences = new ArrayList<>();
        diff("", rest, grpc, differences);
        for (String[] d : differences) {
            lines.add("mismatch=" + parcel + ":" + d[0] + ":" + Json.oneToken(d[1], 80) + ":" + Json.oneToken(d[2], 80));
        }
        return differences.size();
    }

    /** Recursive comparison of two parsed JSON trees; each difference is {@code {path, restText, grpcText}}. */
    static void diff(String path, Object rest, Object grpc, List<String[]> out) {
        if (rest instanceof Map<?, ?> restMap && grpc instanceof Map<?, ?> grpcMap) {
            Set<Object> keys = new LinkedHashSet<>(restMap.keySet());
            keys.addAll(grpcMap.keySet());
            for (Object key : keys) {
                String name = String.valueOf(key);
                diff(path.isEmpty() ? name : path + "." + name, restMap.get(key), grpcMap.get(key), out);
            }
        } else if (rest instanceof List<?> restList && grpc instanceof List<?> grpcList) {
            if (restList.size() != grpcList.size()) {
                out.add(new String[] {path + ".size", String.valueOf(restList.size()), String.valueOf(grpcList.size())});
            }
            int common = Math.min(restList.size(), grpcList.size());
            for (int i = 0; i < common; i++) {
                diff(path + "[" + i + "]", restList.get(i), grpcList.get(i), out);
            }
        } else if (!Objects.equals(leaf(rest), leaf(grpc))) {
            out.add(new String[] {path, leaf(rest), leaf(grpc)});
        }
    }

    /** Text form of a leaf for comparison and output: null stays null, numbers and strings by their text. */
    private static String leaf(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
