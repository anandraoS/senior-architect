package com.senior.parcelpath.lab;

import com.senior.parcelpath.grpc.v1.EtaReply;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.ParcelStatus;
import com.senior.parcelpath.grpc.v1.TrackingEvent;
import com.senior.parcelpath.grpc.v1.TrackingReply;
import io.grpc.ConnectivityState;
import io.grpc.Grpc;
import io.grpc.InsecureChannelCredentials;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * gRPC helpers shared by the lab tools: plaintext channels, orderly shutdown and the conversion of proto replies into
 * the REST shape. GENERATED / NOT EXECUTED.
 *
 * <p>The proto enum {@code parcelpath.v1.ParcelStatus} (generated as
 * {@code com.senior.parcelpath.grpc.v1.ParcelStatus}) is the only {@code ParcelStatus} used in this package; the core
 * enum of the same simple name is never imported by the lab tools.
 *
 * <p>The REST shape rules (brief 3.2, same-result rule): the status is the enum name without the
 * {@code PARCEL_STATUS_} prefix, an empty string for {@code estimated_delivery} or {@code next_cursor} becomes
 * {@code null}, snake_case field names become the camelCase names of the REST DTOs, and the property order is the
 * record component order of the REST DTOs.
 */
final class GrpcSupport {

    /** Trailer key that carries the REST error code (brief 3.2). */
    static final Metadata.Key<String> ERROR_CODE =
            Metadata.Key.of("error-code", Metadata.ASCII_STRING_MARSHALLER);

    private static final String STATUS_PREFIX = "PARCEL_STATUS_";

    private GrpcSupport() {
    }

    /** Opens a plaintext channel to a validated loopback target. The caller must {@link #close} it. */
    static ManagedChannel open(Loopback.Target target) {
        return Grpc.newChannelBuilder(target.text(), InsecureChannelCredentials.create()).build();
    }

    /**
     * Starts the connection and waits until the channel is READY, fails (TRANSIENT_FAILURE) or {@code maxMs} have passed. It never
     * throws for a server that is down: the call that follows reports UNAVAILABLE itself.
     */
    static void connect(ManagedChannel channel, long maxMs) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(maxMs);
        ConnectivityState state = channel.getState(true);
        while (state != ConnectivityState.READY && state != ConnectivityState.TRANSIENT_FAILURE
                && System.nanoTime() < end) {
            Thread.sleep(10);
            state = channel.getState(true);
        }
    }

    /** Shuts a channel down and waits at most 2 s (then forces it), so the JVM never hangs on a channel. */
    static void close(ManagedChannel channel) {
        channel.shutdown();
        try {
            if (!channel.awaitTermination(2, TimeUnit.SECONDS)) {
                channel.shutdownNow();
                channel.awaitTermination(1, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            channel.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /** The REST status string of a proto status: the enum name without the {@code PARCEL_STATUS_} prefix. */
    static String statusName(ParcelStatus status) {
        String name = status.name();
        return name.startsWith(STATUS_PREFIX) ? name.substring(STATUS_PREFIX.length()) : name;
    }

    private static String emptyToNull(String text) {
        return text.isEmpty() ? null : text;
    }

    /** One event in the REST {@code EventView} shape. */
    static Map<String, Object> eventBody(TrackingEvent event) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("seq", event.getSeq());
        body.put("status", statusName(event.getStatus()));
        body.put("location", event.getLocation());
        body.put("note", event.getNote());
        body.put("occurredAt", event.getOccurredAt());
        return body;
    }

    /** A tracking reply in the REST {@code TrackingView} shape. */
    static Map<String, Object> trackingBody(TrackingReply reply) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parcelId", reply.getParcelId());
        body.put("status", statusName(reply.getStatus()));
        body.put("origin", reply.getOrigin());
        body.put("destination", reply.getDestination());
        body.put("weightGrams", reply.getWeightGrams());
        body.put("eventCount", reply.getEventCount());
        body.put("lastEvent", reply.hasLastEvent() ? eventBody(reply.getLastEvent()) : null);
        body.put("courierId", reply.getCourierId());
        body.put("estimatedDelivery", emptyToNull(reply.getEstimatedDelivery()));
        return body;
    }

    /** A history reply in the REST {@code HistoryPage} shape. */
    static Map<String, Object> historyBody(HistoryReply reply) {
        List<Object> items = new ArrayList<>();
        for (TrackingEvent event : reply.getItemsList()) {
            items.add(eventBody(event));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parcelId", reply.getParcelId());
        body.put("items", items);
        body.put("nextCursor", emptyToNull(reply.getNextCursor()));
        body.put("limit", reply.getLimit());
        return body;
    }

    /** An ETA reply in the REST {@code EtaView} shape. */
    static Map<String, Object> etaBody(EtaReply reply) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("parcelId", reply.getParcelId());
        body.put("courierId", reply.getCourierId());
        body.put("etaMinutes", reply.getEtaMinutes());
        body.put("source", reply.getSource());
        return body;
    }
}
