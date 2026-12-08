package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.grpc.v1.EtaReply;
import com.senior.parcelpath.grpc.v1.EtaRequest;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.HistoryRequest;
import com.senior.parcelpath.grpc.v1.ParcelStatus;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc.ParcelTrackingBlockingStub;
import com.senior.parcelpath.grpc.v1.TrackingEvent;
import com.senior.parcelpath.grpc.v1.TrackingReply;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.FakeCourier;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * The gRPC API (brief 3.2) through a real channel to the real, ephemeral gRPC port: happy paths, every status mapping with
 * the {@code error-code} trailer, history pages, the limit rules and the ETA call against the fake courier. Shared
 * application context.
 */
@Timeout(120)
class GrpcApiTest extends AbstractMvcTest {

    private static TrackingRequest trackingRequest(String parcelId) {
        return TrackingRequest.newBuilder().setParcelId(parcelId).build();
    }

    private static HistoryRequest historyRequest(String parcelId, int limit, String cursor) {
        return HistoryRequest.newBuilder().setParcelId(parcelId).setLimit(limit).setCursor(cursor).build();
    }

    private static EtaRequest etaRequest(String parcelId) {
        return EtaRequest.newBuilder().setParcelId(parcelId).build();
    }

    private static List<Integer> seqs(HistoryReply reply) {
        List<Integer> seqs = new ArrayList<>();
        for (TrackingEvent event : reply.getItemsList()) {
            seqs.add(event.getSeq());
        }
        return seqs;
    }

    private static List<Integer> range(int from, int toInclusive) {
        List<Integer> values = new ArrayList<>();
        for (int i = from; i <= toInclusive; i++) {
            values.add(i);
        }
        return values;
    }

    private static void assertFailure(StatusRuntimeException failure, Status.Code code, String errorCode) {
        assertEquals(code, failure.getStatus().getCode(), "gRPC status: " + failure);
        assertEquals(errorCode, errorCode(failure), "error-code trailer: " + failure);
        String description = String.valueOf(failure.getStatus().getDescription());
        for (String forbidden : List.of("Exception", "\tat ", "org.", "java.", "SQL")) {
            assertFalse(description.contains(forbidden), "the description leaks '" + forbidden + "': " + description);
        }
    }

    @Test
    void getTrackingReturnsTheFixtureValues() {
        // Proves: GetTracking of PP-000050: every field of TrackingReply incl. the v1.1 additions courier_id and estimated_delivery.
        TrackingReply reply = blockingStub().getTracking(trackingRequest("PP-000050"));
        assertEquals("PP-000050", reply.getParcelId());
        assertEquals(ParcelStatus.PARCEL_STATUS_IN_TRANSIT, reply.getStatus());
        assertEquals("Southgate", reply.getOrigin());
        assertEquals("Lakeside", reply.getDestination());
        assertEquals(2050, reply.getWeightGrams());
        assertEquals(45, reply.getEventCount());
        assertEquals("CR-01", reply.getCourierId());
        assertEquals("2026-01-06T01:00:00Z", reply.getEstimatedDelivery());
        assertTrue(reply.hasLastEvent());
        assertEquals(45, reply.getLastEvent().getSeq());
        assertEquals(ParcelStatus.PARCEL_STATUS_IN_TRANSIT, reply.getLastEvent().getStatus());
        assertEquals("Scanned at hub", reply.getLastEvent().getNote());
        assertEquals("2026-01-03T23:00:00Z", reply.getLastEvent().getOccurredAt());
    }

    @Test
    void aDeliveredParcelHasAnEmptyEstimatedDelivery() {
        // Proves: the REST null becomes the empty string; DELIVERED maps to PARCEL_STATUS_DELIVERED.
        TrackingReply reply = blockingStub().getTracking(trackingRequest("PP-000100"));
        assertEquals(ParcelStatus.PARCEL_STATUS_DELIVERED, reply.getStatus());
        assertEquals("", reply.getEstimatedDelivery());
        assertEquals("CR-01", reply.getCourierId());
        assertEquals(3, reply.getEventCount());
        assertEquals("Riverton", reply.getLastEvent().getLocation());
        assertEquals("Delivered to recipient", reply.getLastEvent().getNote());
    }

    @Test
    void anUnknownParcelIsNotFound() {
        // Proves: parcel_not_found -> NOT_FOUND with the error-code trailer, on all three methods.
        ParcelTrackingBlockingStub stub = blockingStub();
        assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getTracking(trackingRequest("PP-000101"))),
                Status.Code.NOT_FOUND, "parcel_not_found");
        assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.listHistory(historyRequest("PP-000101", 0, ""))),
                Status.Code.NOT_FOUND, "parcel_not_found");
        assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest("PP-000101"))),
                Status.Code.NOT_FOUND, "parcel_not_found");
    }

    @Test
    void anInvalidParcelIdIsInvalidArgument() {
        // Proves: invalid_parcel_id -> INVALID_ARGUMENT with the error-code trailer; an empty id is invalid too.
        ParcelTrackingBlockingStub stub = blockingStub();
        for (String id : List.of("PP-1", "pp-000001", "", "PP-000001 ")) {
            assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getTracking(trackingRequest(id))),
                    Status.Code.INVALID_ARGUMENT, "invalid_parcel_id");
            assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.listHistory(historyRequest(id, 0, ""))),
                    Status.Code.INVALID_ARGUMENT, "invalid_parcel_id");
            assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest(id))),
                    Status.Code.INVALID_ARGUMENT, "invalid_parcel_id");
        }
        assertEquals(0, FAKE.requests(), "an invalid id never reaches the courier");
    }

    @Test
    void listHistoryWalksThreePagesOfTwentyTwentyAndFive() {
        // Proves: ListHistory pages like REST: 20, 20, 5 events, seq 1..45, next_cursor empty on the last page.
        ParcelTrackingBlockingStub stub = blockingStub();
        HistoryReply first = stub.listHistory(historyRequest("PP-000050", 20, ""));
        assertEquals(range(1, 20), seqs(first));
        assertFalse(first.getNextCursor().isEmpty());
        assertEquals(20, first.getLimit());
        HistoryReply second = stub.listHistory(historyRequest("PP-000050", 20, first.getNextCursor()));
        assertEquals(range(21, 40), seqs(second));
        assertFalse(second.getNextCursor().isEmpty());
        HistoryReply third = stub.listHistory(historyRequest("PP-000050", 20, second.getNextCursor()));
        assertEquals(range(41, 45), seqs(third));
        assertEquals("", third.getNextCursor(), "an empty next_cursor marks the last page");
        assertEquals("PP-000050", third.getParcelId());
    }

    @Test
    void aLimitOfZeroMeansTheDefaultOfTwenty() {
        // Proves: HistoryRequest.limit 0 -> default 20 (proto3 cannot tell "unset" from 0).
        HistoryReply reply = blockingStub().listHistory(historyRequest("PP-000050", 0, ""));
        assertEquals(20, reply.getItemsCount());
        assertEquals(20, reply.getLimit());
    }

    @Test
    void anInvalidLimitOrCursorIsInvalidArgument() {
        // Proves: limit above 100 or negative -> invalid_limit; a garbage cursor -> invalid_cursor; both INVALID_ARGUMENT.
        ParcelTrackingBlockingStub stub = blockingStub();
        for (int limit : List.of(101, -1, 1000)) {
            assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.listHistory(historyRequest("PP-000050", limit, ""))),
                    Status.Code.INVALID_ARGUMENT, "invalid_limit");
        }
        assertFailure(assertThrows(StatusRuntimeException.class,
                () -> stub.listHistory(historyRequest("PP-000050", 20, "garbage"))),
                Status.Code.INVALID_ARGUMENT, "invalid_cursor");
        assertEquals(100, stub.listHistory(historyRequest("PP-000050", 100, "")).getLimit(), "100 is the inclusive maximum");
    }

    @Test
    void getEtaAnswersTheFormulaMinutes() {
        // Proves: GetEta against the immediate fake courier: etaMinutes 15 + (50 * 7) % 165 = 35, courier CR-01, source courier.
        EtaReply reply = blockingStub().getEta(etaRequest("PP-000050"));
        assertEquals("PP-000050", reply.getParcelId());
        assertEquals("CR-01", reply.getCourierId());
        assertEquals(FakeCourier.expectedEtaMinutes("PP-000050"), reply.getEtaMinutes());
        assertEquals(35, reply.getEtaMinutes());
        assertEquals("courier", reply.getSource());
    }

    @Test
    void etaForADeliveredParcelIsFailedPrecondition() {
        // Proves: already_delivered -> FAILED_PRECONDITION, and the courier is not called.
        ParcelTrackingBlockingStub stub = blockingStub();
        assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest("PP-000100"))),
                Status.Code.FAILED_PRECONDITION, "already_delivered");
        assertEquals(0, FAKE.requests());
    }

    @Test
    void aFailingCourierIsUnavailable() {
        // Proves: courier_unavailable -> UNAVAILABLE when the courier answers 500.
        FAKE.mode(FakeCourier.Mode.HTTP_500);
        ParcelTrackingBlockingStub stub = blockingStub();
        assertFailure(assertThrows(StatusRuntimeException.class, () -> stub.getEta(etaRequest("PP-000050"))),
                Status.Code.UNAVAILABLE, "courier_unavailable");
    }

    @Test
    void anOversizedInboundMessageIsResourceExhausted() {
        // Proves: brief 3.2: the server accepts at most 65536 inbound bytes (grpc.max-inbound-message-bytes); a 70000-character
        // parcel id is refused by grpc-java itself with RESOURCE_EXHAUSTED (no error-code trailer is expected here).
        ParcelTrackingBlockingStub stub = blockingStub();
        StatusRuntimeException failure = assertThrows(StatusRuntimeException.class,
                () -> stub.getTracking(trackingRequest("P".repeat(70_000))));
        assertEquals(Status.Code.RESOURCE_EXHAUSTED, failure.getStatus().getCode(), failure.toString());
    }
}
