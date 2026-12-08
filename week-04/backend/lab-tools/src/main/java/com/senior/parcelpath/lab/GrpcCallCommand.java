package com.senior.parcelpath.lab;

import com.senior.parcelpath.grpc.v1.EtaRequest;
import com.senior.parcelpath.grpc.v1.HistoryRequest;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import io.grpc.CallOptions;
import io.grpc.ClientCall;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.ClientCalls;
import io.grpc.stub.StreamObserver;

import java.io.PrintStream;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/**
 * {@code grpc-call}: one gRPC call on a plaintext loopback channel, reported as key=value lines. GENERATED / NOT
 * EXECUTED.
 *
 * <p>Options: {@code --target HOST:PORT --method GetTracking|ListHistory|GetEta --parcel ID [--limit N] [--cursor C]
 * [--deadline-ms D] [--cancel-after-ms X]}. Output: {@code grpc_status} (the {@link Status.Code} name),
 * {@code error_code} (the {@code error-code} trailer or empty) and {@code body} (one-line JSON in the REST shape for an
 * OK reply, see {@link GrpcSupport}; empty otherwise). The exit status is 0 for every completed call: the status of the
 * call is data, the scenario decides.
 *
 * <p>Deadline: {@code --deadline-ms} becomes the call deadline. Without it a 30 s safety deadline applies so the tool
 * cannot hang (the server side bounds an ETA call by 5 s anyway). Cancellation: with {@code --cancel-after-ms} the call
 * is made through the asynchronous API ({@code ClientCalls.asyncUnaryCall} on {@code channel.newCall}) and a scheduler
 * calls {@code ClientCall.cancel} after that delay; the tool then waits at most 10 s for the call to finish. A call
 * cancelled by the client ends with {@code CANCELLED}.
 */
final class GrpcCallCommand {

    private static final long SAFETY_DEADLINE_MS = 30_000;
    private static final long WAIT_SECONDS = 10;

    private GrpcCallCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv,
                Set.of("target", "method", "parcel", "limit", "cursor", "deadline-ms", "cancel-after-ms"), Set.of());
        Loopback.Target target = Loopback.target("--target", args.required("target"));
        String method = args.requiredChoice("method", "GetTracking", "ListHistory", "GetEta");
        // not Args.parcel: scenario S04-02 sends the malformed id PP-12 on purpose and expects the SERVER to reject it
        String parcel = args.identifier("parcel");
        int limit = args.integer("limit", 0, 0, 1000);
        String cursor = args.string("cursor", "");
        long deadlineMs = args.longValue("deadline-ms", SAFETY_DEADLINE_MS, 1, 3_600_000);
        int cancelAfterMs = args.integer("cancel-after-ms", 0, 1, 600_000);

        ManagedChannel channel = GrpcSupport.open(target);
        try {
            // connect first: the deadline and the cancel timer of the call must not be spent on JVM, Netty and TCP start-up
            GrpcSupport.connect(channel, 3_000);
            switch (method) {
                case "GetTracking":
                    execute(out, channel, ParcelTrackingGrpc.getGetTrackingMethod(),
                            TrackingRequest.newBuilder().setParcelId(parcel).build(),
                            GrpcSupport::trackingBody, deadlineMs, cancelAfterMs);
                    break;
                case "ListHistory":
                    execute(out, channel, ParcelTrackingGrpc.getListHistoryMethod(),
                            HistoryRequest.newBuilder().setParcelId(parcel).setLimit(limit).setCursor(cursor).build(),
                            GrpcSupport::historyBody, deadlineMs, cancelAfterMs);
                    break;
                case "GetEta":
                    execute(out, channel, ParcelTrackingGrpc.getGetEtaMethod(),
                            EtaRequest.newBuilder().setParcelId(parcel).build(),
                            GrpcSupport::etaBody, deadlineMs, cancelAfterMs);
                    break;
                default:
                    throw new IllegalStateException("unhandled method " + method);
            }
        } finally {
            GrpcSupport.close(channel);
        }
        return 0;
    }

    /** Runs one call (blocking, or asynchronous with a scheduled cancel) and prints the three result lines. */
    private static <Q, R> void execute(PrintStream out, ManagedChannel channel, MethodDescriptor<Q, R> method,
                                       Q request, Function<R, Map<String, Object>> toBody, long deadlineMs,
                                       int cancelAfterMs) throws InterruptedException {
        CallOptions options = CallOptions.DEFAULT.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS);
        if (cancelAfterMs <= 0) {
            try {
                R reply = ClientCalls.blockingUnaryCall(channel, method, options, request);
                printOk(out, toBody.apply(reply));
            } catch (StatusRuntimeException e) {
                printFailure(out, e.getStatus(), e.getTrailers());
            }
            return;
        }

        ClientCall<Q, R> call = channel.newCall(method, options);
        CountDownLatch finished = new CountDownLatch(1);
        AtomicReference<R> reply = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        StreamObserver<R> observer = new StreamObserver<R>() {
            @Override
            public void onNext(R value) {
                reply.set(value);
            }

            @Override
            public void onError(Throwable error) {
                failure.set(error);
                finished.countDown();
            }

            @Override
            public void onCompleted() {
                finished.countDown();
            }
        };
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        try {
            ClientCalls.asyncUnaryCall(call, request, observer);
            scheduler.schedule(() -> call.cancel("cancelled by the lab tool", null), cancelAfterMs,
                    TimeUnit.MILLISECONDS);
            if (!finished.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
                // never hang: force the end of the call and give it a moment to report
                call.cancel("lab tool wait limit", null);
                finished.await(2, TimeUnit.SECONDS);
            }
        } finally {
            scheduler.shutdownNow();
        }
        Throwable error = failure.get();
        if (error != null) {
            printFailure(out, Status.fromThrowable(error), Status.trailersFromThrowable(error));
        } else if (reply.get() != null) {
            printOk(out, toBody.apply(reply.get()));
        } else {
            printFailure(out, Status.CANCELLED, null);
        }
    }

    private static void printOk(PrintStream out, Map<String, Object> body) {
        out.println("grpc_status=" + Status.Code.OK.name());
        out.println("error_code=");
        out.println("body=" + Json.write(body));
    }

    private static void printFailure(PrintStream out, Status status, Metadata trailers) {
        String errorCode = trailers == null ? null : trailers.get(GrpcSupport.ERROR_CODE);
        out.println("grpc_status=" + status.getCode().name());
        out.println("error_code=" + (errorCode == null ? "" : Json.oneToken(errorCode, 64)));
        out.println("body=");
    }
}
