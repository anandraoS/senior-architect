package com.senior.parcelpath.lab;

import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * {@code grpcbench}: sequential {@code GetTracking} calls with one reused channel ({@code reuse}) or a brand-new channel
 * per call ({@code new-channel}: build, call, shutdown and await termination, at most 2 s). GENERATED / NOT EXECUTED.
 *
 * <p>Parcels cycle through {@code PP-000001..PP-000100}. Ten warm-up calls come first and are not measured. A call that
 * returns a reply counts as {@code ok}; a {@link StatusRuntimeException} counts as an error. Every call has a 5 s
 * deadline so the tool cannot hang. Simple timed loop, not JMH (known limitation 9).
 */
final class GrpcBenchCommand {

    private static final int WARMUP = 10;
    private static final long CALL_DEADLINE_SECONDS = 5;

    private GrpcBenchCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("target", "mode", "requests"), Set.of());
        Loopback.Target target = Loopback.target("--target", args.required("target"));
        String mode = args.requiredChoice("mode", "reuse", "new-channel");
        int requests = args.integer("requests", 200, 1, 100_000);
        boolean reuse = mode.equals("reuse");

        ManagedChannel shared = reuse ? GrpcSupport.open(target) : null;
        try {
            for (int i = 0; i < WARMUP; i++) {
                try {
                    callOnce(target, shared, i);
                } catch (StatusRuntimeException e) {
                    // warm-up failures are not measured
                }
            }
            long[] latencies = new long[requests];
            int measured = 0;
            int ok = 0;
            int errors = 0;
            boolean reportedFailure = false;
            long wallStart = System.nanoTime();
            for (int i = 0; i < requests; i++) {
                long start = System.nanoTime();
                try {
                    callOnce(target, shared, i);
                    latencies[measured++] = System.nanoTime() - start;
                    ok++;
                } catch (StatusRuntimeException e) {
                    errors++;
                    if (!reportedFailure) {
                        reportedFailure = true;
                        err.println("first failure: " + e.getStatus().getCode());
                    }
                }
            }
            long wallNanos = System.nanoTime() - wallStart;

            out.println("mode=" + mode);
            out.println("requests=" + requests);
            out.println("ok=" + ok);
            out.println("errors=" + errors);
            out.println("elapsed_ms=" + wallNanos / 1_000_000);
            Percentiles.print(out, Arrays.copyOf(latencies, measured));
            out.println("throughput_per_s=" + Percentiles.throughputPerSecond(requests, wallNanos));
        } finally {
            if (shared != null) {
                GrpcSupport.close(shared);
            }
        }
        return 0;
    }

    /** One GetTracking call; with {@code shared == null} the channel is created and torn down around the call. */
    private static void callOnce(Loopback.Target target, ManagedChannel shared, int index) {
        String parcel = String.format(Locale.ROOT, "PP-%06d", (index % 100) + 1);
        TrackingRequest request = TrackingRequest.newBuilder().setParcelId(parcel).build();
        if (shared != null) {
            ParcelTrackingGrpc.newBlockingStub(shared)
                    .withDeadlineAfter(CALL_DEADLINE_SECONDS, TimeUnit.SECONDS)
                    .getTracking(request);
            return;
        }
        ManagedChannel channel = GrpcSupport.open(target);
        try {
            ParcelTrackingGrpc.newBlockingStub(channel)
                    .withDeadlineAfter(CALL_DEADLINE_SECONDS, TimeUnit.SECONDS)
                    .getTracking(request);
        } finally {
            GrpcSupport.close(channel); // shutdown + awaitTermination (max 2 s) is part of the measured cost
        }
    }
}
