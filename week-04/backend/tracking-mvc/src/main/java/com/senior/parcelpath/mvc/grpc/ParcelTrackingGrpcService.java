package com.senior.parcelpath.mvc.grpc;

import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.senior.parcelpath.core.api.EtaView;
import com.senior.parcelpath.core.api.Limits;
import com.senior.parcelpath.core.api.ParcelPathException;
import com.senior.parcelpath.core.api.RequestValidation;
import com.senior.parcelpath.core.deadline.DeadlineBudget;
import com.senior.parcelpath.core.service.TrackingService;
import com.senior.parcelpath.grpc.v1.EtaReply;
import com.senior.parcelpath.grpc.v1.EtaRequest;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.HistoryRequest;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc;
import com.senior.parcelpath.grpc.v1.TrackingReply;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import com.senior.parcelpath.mvc.config.ParcelPathProperties;
import com.senior.parcelpath.mvc.courier.CourierClient;
import com.senior.parcelpath.mvc.stats.ServiceStats;

import io.grpc.Context;
import io.grpc.Deadline;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;

/**
 * The gRPC face of the tracking service (brief 3.2). It reuses the same core rules, so {@code GetTracking} and
 * {@code ListHistory} return the same values as REST (see {@link GrpcMapper}) and errors map through {@link GrpcErrors}.
 *
 * <p>{@code GetEta} honours the client's deadline and cancellation (brief 3.4 and 3.5, C-10): the budget is the remaining
 * time of the call's {@link Context} deadline (at least 1 ms, at most the configured maximum), or the configured default when
 * the client set none. A listener on the call context cancels the in-flight courier future when the client cancels or the
 * deadline passes; the courier simulator then sees an aborted request. The handler thread blocks while it waits, like the REST
 * handler (platform thread in {@code mvc-platform}, virtual thread in {@code mvc-virtual}).
 */
@Component
public class ParcelTrackingGrpcService extends ParcelTrackingGrpc.ParcelTrackingImplBase {

    private static final Logger LOG = LoggerFactory.getLogger(ParcelTrackingGrpcService.class);

    /** Runs the cancellation listener on the thread that cancels the context; it only flips a future, never blocks. */
    private static final Executor DIRECT = Runnable::run;

    private final TrackingService trackingService;
    private final CourierClient courier;
    private final ServiceStats stats;
    private final ParcelPathProperties props;

    /**
     * Creates the service.
     *
     * @param trackingService the in-memory tracking service
     * @param courier         the courier client
     * @param stats           counters
     * @param props           deadline settings
     */
    public ParcelTrackingGrpcService(TrackingService trackingService, CourierClient courier, ServiceStats stats,
                                     ParcelPathProperties props) {
        this.trackingService = trackingService;
        this.courier = courier;
        this.stats = stats;
        this.props = props;
    }

    @Override
    public void getTracking(TrackingRequest request, StreamObserver<TrackingReply> observer) {
        serve(observer, () -> GrpcMapper.toProto(trackingService.tracking(request.getParcelId())));
    }

    @Override
    public void listHistory(HistoryRequest request, StreamObserver<HistoryReply> observer) {
        serve(observer, () -> {
            // 0 means "default"; a negative or too large value is invalid_limit (INVALID_ARGUMENT)
            int limit = request.getLimit() == 0 ? Limits.DEFAULT_LIMIT : RequestValidation.limit(Integer.toString(request.getLimit()));
            String cursor = request.getCursor().isEmpty() ? null : request.getCursor();
            return GrpcMapper.toProto(trackingService.history(request.getParcelId(), limit, cursor));
        });
    }

    @Override
    public void getEta(EtaRequest request, StreamObserver<EtaReply> observer) {
        serve(observer, () -> eta(request));
    }

    private EtaReply eta(EtaRequest request) {
        String id = RequestValidation.parcelId(request.getParcelId());
        Context context = Context.current();
        Deadline deadline = context.getDeadline();
        long budgetMs = deadline == null
                ? props.deadline().defaultMs()
                : Math.max(1, Math.min(props.deadline().maxMs(), deadline.timeRemaining(TimeUnit.MILLISECONDS)));
        DeadlineBudget budget = DeadlineBudget.ofMillis(budgetMs);
        String courierId = trackingService.courierFor(id); // 404 and 409 before any courier traffic

        CompletableFuture<EtaView> future = courier.etaAsync(courierId, id, budget, UUID.randomUUID().toString());
        // Client cancelled or deadline passed: cancel the courier call. Counted only if this cancel really stopped it.
        Context.CancellationListener listener = ctx -> {
            // cancel(true) also answers true for a future that is ALREADY cancelled, so a finished or cancelled future is
            // skipped first (no double count when the budget timeout and the context cancellation meet).
            if (!future.isDone() && future.cancel(true)) {
                stats.courierCancelled();
            }
        };
        context.addListener(listener, DIRECT);
        try {
            return GrpcMapper.toProto(courier.awaitEta(future, budget.courierTimeoutMs(courier.reserveMs())));
        } finally {
            // The context is also cancelled after a normal completion; removing the listener keeps that a no-op.
            context.removeListener(listener);
        }
    }

    /**
     * Runs one call: gauges and thread sets in, outcome counted by status code name out. A cancelled call (the client went
     * away, or its deadline passed and grpc closed the call) gets no reply: the stream is already closed.
     */
    private <T> void serve(StreamObserver<T> observer, Supplier<T> body) {
        stats.grpcStarted();
        String code = "OK";
        try {
            T reply = body.get();
            observer.onNext(reply);
            observer.onCompleted();
        } catch (CancellationException e) {
            Deadline deadline = Context.current().getDeadline();
            code = deadline != null && deadline.isExpired() ? "DEADLINE_EXCEEDED" : "CANCELLED";
        } catch (ParcelPathException e) {
            code = GrpcErrors.codeOf(e).name();
            safeError(observer, GrpcErrors.toException(e));
        } catch (StatusRuntimeException e) {
            // thrown by onNext/onCompleted when the call was cancelled meanwhile: nothing to send
            code = e.getStatus().getCode().name();
        } catch (RuntimeException e) {
            LOG.error("unexpected gRPC handler error", e);
            code = "INTERNAL";
            safeError(observer, GrpcErrors.internal());
        } finally {
            stats.grpcFinished(code);
        }
    }

    private static void safeError(StreamObserver<?> observer, StatusRuntimeException error) {
        try {
            observer.onError(error);
        } catch (RuntimeException ignored) {
            // the call was cancelled while we prepared the error; the client is gone
        }
    }
}
