package com.senior.parcelpath.lab;

import com.senior.parcelpath.core.api.EventView;
import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.domain.Cursor;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.ParcelStatus;
import com.senior.parcelpath.grpc.v1.TrackingEvent;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPOutputStream;

/**
 * {@code serbench}: payload size and serialisation cost of one history page as JSON (Jackson 3) and as protobuf.
 * GENERATED / NOT EXECUTED.
 *
 * <p>The same page is built twice, once as the core {@link HistoryPage} record (parcel {@code PP-000050}, EventView
 * items) and once as the proto {@code HistoryReply}. Sizes are the byte lengths of the serialised forms, plain and
 * gzip-compressed. Cost is {@code iterations} serialisations timed after a warm-up of the same size; the lengths are
 * summed into a value that is reported on standard error so the JIT cannot drop the work. This is a simple timed loop,
 * NOT JMH (known limitation 9): the numbers are indicative only.
 *
 * <p>Only the proto {@code ParcelStatus} is imported here; the core enum of the same simple name is not needed because
 * {@link EventView} carries the status as a string.
 */
final class SerBenchCommand {

    private static final String[] HUBS = {"Aster Hub", "Birch Depot", "Cedar Hub", "Dune Depot", "Elm Hub", "Fern Depot"};
    private static final Instant BASE = Instant.parse("2026-01-01T00:00:00Z");

    private SerBenchCommand() {
    }

    static int run(String[] argv, PrintStream out, PrintStream err) throws Exception {
        Args args = Args.parse(argv, Set.of("events", "iterations"), Set.of());
        int events = args.integer("events", 20, 1, 1000);
        int iterations = args.integer("iterations", 20_000, 1, 5_000_000);

        HistoryPage page = buildPage(events);
        HistoryReply reply = buildReply(events);

        byte[] jsonBytes = Json.bytes(page);
        byte[] protoBytes = reply.toByteArray();
        int jsonGzip = gzipLength(jsonBytes);
        int protoGzip = gzipLength(protoBytes);

        long sink = 0;
        // warm-up of the same size, then the timed loops; results are consumed (summed) so they cannot be eliminated
        for (int i = 0; i < iterations; i++) {
            sink += Json.bytes(page).length;
            sink += reply.toByteArray().length;
        }
        long jsonStart = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            sink += Json.bytes(page).length;
        }
        long jsonNanos = System.nanoTime() - jsonStart;
        long protoStart = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            sink += reply.toByteArray().length;
        }
        long protoNanos = System.nanoTime() - protoStart;
        err.println("serbench checksum " + sink);

        out.println("events=" + events);
        out.println("json_bytes=" + jsonBytes.length);
        out.println("protobuf_bytes=" + protoBytes.length);
        out.println("json_gzip_bytes=" + jsonGzip);
        out.println("protobuf_gzip_bytes=" + protoGzip);
        out.println("json_ns_per_op=" + jsonNanos / iterations);
        out.println("protobuf_ns_per_op=" + protoNanos / iterations);
        out.println("iterations=" + iterations);
        out.println("note=microbenchmark_not_JMH_indicative_only");
        return 0;
    }

    private static String stamp(int index) {
        return DateTimeFormatter.ISO_INSTANT.format(BASE.plus(30L * (index - 1), ChronoUnit.MINUTES));
    }

    /** The core record: event 1 CREATED, the others IN_TRANSIT, 30 minutes apart; the cursor points after the last one. */
    static HistoryPage buildPage(int events) {
        List<EventView> items = new ArrayList<>(events);
        for (int seq = 1; seq <= events; seq++) {
            items.add(seq == 1
                    ? new EventView(seq, "CREATED", "Northvale", "Label created", stamp(seq))
                    : new EventView(seq, "IN_TRANSIT", HUBS[seq % HUBS.length], "Scanned at hub", stamp(seq)));
        }
        return new HistoryPage("PP-000050", items, Cursor.encodeSeq(events), events);
    }

    /** The equivalent proto message with exactly the same values. */
    static HistoryReply buildReply(int events) {
        HistoryReply.Builder builder = HistoryReply.newBuilder()
                .setParcelId("PP-000050")
                .setNextCursor(Cursor.encodeSeq(events))
                .setLimit(events);
        for (int seq = 1; seq <= events; seq++) {
            TrackingEvent.Builder event = TrackingEvent.newBuilder().setSeq(seq).setOccurredAt(stamp(seq));
            if (seq == 1) {
                event.setStatus(ParcelStatus.PARCEL_STATUS_CREATED).setLocation("Northvale").setNote("Label created");
            } else {
                event.setStatus(ParcelStatus.PARCEL_STATUS_IN_TRANSIT)
                        .setLocation(HUBS[seq % HUBS.length]).setNote("Scanned at hub");
            }
            builder.addItems(event);
        }
        return builder.build();
    }

    private static int gzipLength(byte[] payload) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(buffer)) {
            gzip.write(payload);
        }
        return buffer.size();
    }
}
