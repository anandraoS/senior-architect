package com.senior.parcelpath.mvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.HistoryRequest;
import com.senior.parcelpath.grpc.v1.ParcelTrackingGrpc.ParcelTrackingBlockingStub;
import com.senior.parcelpath.grpc.v1.TrackingEvent;
import com.senior.parcelpath.grpc.v1.TrackingReply;
import com.senior.parcelpath.grpc.v1.TrackingRequest;
import com.senior.parcelpath.mvc.support.AbstractMvcTest;
import com.senior.parcelpath.mvc.support.HttpSupport.Response;
import com.senior.parcelpath.mvc.support.Json;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import tools.jackson.databind.JsonNode;

/**
 * The same-result rule of brief 3.2: for every one of the 100 fixture parcels the REST JSON and the gRPC reply carry the same
 * values, field by field (status mapping, {@code estimatedDelivery} null versus empty string, {@code lastEvent}), and the
 * first history page equals on items, cursor and effective limit. The error mapping of both protocols agrees as well.
 * Shared application context.
 */
@Timeout(120)
class ProtocolParityTest extends AbstractMvcTest {

    private static String parcelId(int index) {
        return String.format("PP-%06d", index);
    }

    /** REST text status to the proto enum name: IN_TRANSIT to PARCEL_STATUS_IN_TRANSIT. */
    private static String protoStatus(String restStatus) {
        return "PARCEL_STATUS_" + restStatus;
    }

    /** REST null to proto empty string. */
    private static String emptyIfNull(String restValue) {
        return restValue == null ? "" : restValue;
    }

    private static void assertSameEvent(JsonNode rest, TrackingEvent grpc, String context) {
        assertEquals(Json.num(rest, "seq"), grpc.getSeq(), context + " seq");
        assertEquals(protoStatus(Json.str(rest, "status")), grpc.getStatus().name(), context + " status");
        assertEquals(Json.str(rest, "location"), grpc.getLocation(), context + " location");
        assertEquals(Json.str(rest, "note"), grpc.getNote(), context + " note");
        assertEquals(Json.str(rest, "occurredAt"), grpc.getOccurredAt(), context + " occurredAt");
    }

    private static void assertSameHistoryPage(JsonNode rest, HistoryReply grpc, String context) {
        assertEquals(Json.str(rest, "parcelId"), grpc.getParcelId(), context + " parcelId");
        JsonNode items = rest.path("items");
        assertEquals(items.size(), grpc.getItemsCount(), context + " item count");
        for (int i = 0; i < items.size(); i++) {
            assertSameEvent(items.get(i), grpc.getItems(i), context + " item " + i);
        }
        assertEquals(emptyIfNull(Json.str(rest, "nextCursor")), grpc.getNextCursor(), context + " nextCursor");
        assertEquals(Json.num(rest, "limit"), grpc.getLimit(), context + " limit");
    }

    @Test
    void trackingMatchesForAllHundredParcels() {
        // Proves: GetTracking equals REST tracking for PP-000001 .. PP-000100, field by field.
        ParcelTrackingBlockingStub stub = blockingStub();
        for (int i = 1; i <= 100; i++) {
            String id = parcelId(i);
            Response response = http.get(trackingPath(id));
            assertEquals(200, response.status(), id + " -> " + response.body());
            JsonNode rest = Json.tree(response.body());
            TrackingReply grpc = stub.getTracking(TrackingRequest.newBuilder().setParcelId(id).build());

            assertEquals(Json.str(rest, "parcelId"), grpc.getParcelId(), id + " parcelId");
            assertEquals(protoStatus(Json.str(rest, "status")), grpc.getStatus().name(), id + " status");
            assertEquals(Json.str(rest, "origin"), grpc.getOrigin(), id + " origin");
            assertEquals(Json.str(rest, "destination"), grpc.getDestination(), id + " destination");
            assertEquals(Json.num(rest, "weightGrams"), grpc.getWeightGrams(), id + " weightGrams");
            assertEquals(Json.num(rest, "eventCount"), grpc.getEventCount(), id + " eventCount");
            assertEquals(Json.str(rest, "courierId"), grpc.getCourierId(), id + " courierId");
            assertEquals(emptyIfNull(Json.str(rest, "estimatedDelivery")), grpc.getEstimatedDelivery(), id + " estimatedDelivery");
            assertTrue(grpc.hasLastEvent(), id + " has a last event");
            assertSameEvent(rest.path("lastEvent"), grpc.getLastEvent(), id + " lastEvent");
        }
    }

    @Test
    void theFirstHistoryPageMatchesForAllHundredParcels() {
        // Proves: ListHistory (limit 0 = default) equals the REST history without parameters: items, next cursor, limit.
        ParcelTrackingBlockingStub stub = blockingStub();
        for (int i = 1; i <= 100; i++) {
            String id = parcelId(i);
            Response response = http.get(historyPath(id));
            assertEquals(200, response.status(), id + " -> " + response.body());
            HistoryReply grpc = stub.listHistory(HistoryRequest.newBuilder().setParcelId(id).setLimit(0).setCursor("").build());
            assertSameHistoryPage(Json.tree(response.body()), grpc, id);
        }
    }

    @Test
    void everyPageOfTheLongHistoryMatchesWithTheSameCursors() {
        // Proves: the opaque cursor is the same string on both protocols: walking PP-000050 with limit 20 yields equal pages.
        ParcelTrackingBlockingStub stub = blockingStub();
        String cursor = null;
        int pages = 0;
        do {
            String path = historyPath("PP-000050") + "?limit=20" + (cursor == null ? "" : "&cursor=" + cursor);
            JsonNode rest = Json.tree(http.get(path).body());
            HistoryReply grpc = stub.listHistory(HistoryRequest.newBuilder().setParcelId("PP-000050").setLimit(20)
                    .setCursor(cursor == null ? "" : cursor).build());
            assertSameHistoryPage(rest, grpc, "page " + (pages + 1));
            cursor = Json.str(rest, "nextCursor");
            pages++;
            assertTrue(pages <= 3, "PP-000050 has three pages at limit 20");
        } while (cursor != null);
        assertEquals(3, pages);
    }

    @Test
    void theErrorsOfBothProtocolsAgree() {
        // Proves: REST 400 invalid_* <-> INVALID_ARGUMENT and 404 <-> NOT_FOUND, with the REST code as the error-code trailer.
        ParcelTrackingBlockingStub stub = blockingStub();

        Response badId = http.get(trackingPath("PP-1"));
        StatusRuntimeException badIdFailure = assertThrows(StatusRuntimeException.class,
                () -> stub.getTracking(TrackingRequest.newBuilder().setParcelId("PP-1").build()));
        assertEquals(400, badId.status());
        assertEquals(Status.Code.INVALID_ARGUMENT, badIdFailure.getStatus().getCode());
        assertEquals(Json.str(Json.tree(badId.body()), "error"), errorCode(badIdFailure));

        Response missing = http.get(trackingPath("PP-000101"));
        StatusRuntimeException missingFailure = assertThrows(StatusRuntimeException.class,
                () -> stub.getTracking(TrackingRequest.newBuilder().setParcelId("PP-000101").build()));
        assertEquals(404, missing.status());
        assertEquals(Status.Code.NOT_FOUND, missingFailure.getStatus().getCode());
        assertEquals(Json.str(Json.tree(missing.body()), "error"), errorCode(missingFailure));

        Response badLimit = http.get(historyPath("PP-000050") + "?limit=101");
        StatusRuntimeException badLimitFailure = assertThrows(StatusRuntimeException.class,
                () -> stub.listHistory(HistoryRequest.newBuilder().setParcelId("PP-000050").setLimit(101).build()));
        assertEquals(400, badLimit.status());
        assertEquals(Status.Code.INVALID_ARGUMENT, badLimitFailure.getStatus().getCode());
        assertEquals(Json.str(Json.tree(badLimit.body()), "error"), errorCode(badLimitFailure));
        assertNotNull(errorCode(badLimitFailure));
    }
}
