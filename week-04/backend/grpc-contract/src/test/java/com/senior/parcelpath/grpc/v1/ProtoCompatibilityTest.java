package com.senior.parcelpath.grpc.v1;

import com.google.protobuf.CodedOutputStream;
import com.google.protobuf.Descriptors;
import com.google.protobuf.UnknownFieldSet;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves the additive evolution rules of the proto file (ADR-012) with the generated classes: an old (v1.0) payload is
 * read by the new code with defaults, unknown fields and unknown enum numbers survive, and the field numbers match the
 * table in the proto comments. Nothing here needs a network or a server.
 */
class ProtoCompatibilityTest {

    private static TrackingReply v11Reply() {
        return TrackingReply.newBuilder()
                .setParcelId("PP-000050")
                .setStatus(ParcelStatus.PARCEL_STATUS_IN_TRANSIT)
                .setOrigin("Southgate")
                .setDestination("Lakeside")
                .setWeightGrams(2050)
                .setEventCount(45)
                .setLastEvent(TrackingEvent.newBuilder()
                        .setSeq(45)
                        .setStatus(ParcelStatus.PARCEL_STATUS_IN_TRANSIT)
                        .setLocation("Aster Hub")
                        .setNote("Scanned at hub")
                        .setOccurredAt("2026-01-03T23:00:00Z"))
                .setCourierId("CR-01")
                .setEstimatedDelivery("2026-01-06T01:00:00Z")
                .build();
    }

    /** What a v1.0 server wrote: fields 1..7 only (courier_id and estimated_delivery cleared). */
    private static byte[] v10Bytes() {
        return v11Reply().toBuilder().clearCourierId().clearEstimatedDelivery().build().toByteArray();
    }

    private static void assertField(Descriptors.Descriptor message, String name, int number) {
        Descriptors.FieldDescriptor field = message.findFieldByName(name);
        assertNotNull(field, message.getName() + "." + name + " must exist");
        assertEquals(number, field.getNumber(), message.getName() + "." + name);
    }

    @Test
    void aV10PayloadParsesWithDefaultsForTheV11Fields() throws Exception {
        byte[] v10 = v10Bytes();
        TrackingReply parsed = TrackingReply.parseFrom(v10);
        assertEquals("PP-000050", parsed.getParcelId());
        assertEquals(ParcelStatus.PARCEL_STATUS_IN_TRANSIT, parsed.getStatus());
        assertEquals("Southgate", parsed.getOrigin());
        assertEquals("Lakeside", parsed.getDestination());
        assertEquals(2050, parsed.getWeightGrams());
        assertEquals(45, parsed.getEventCount());
        assertTrue(parsed.hasLastEvent());
        assertEquals(45, parsed.getLastEvent().getSeq());
        assertEquals("", parsed.getCourierId());
        assertEquals("", parsed.getEstimatedDelivery());
        assertTrue(parsed.getUnknownFields().asMap().isEmpty());
    }

    @Test
    void aV10ReaderSeesTheV11FieldsAsUnknownFieldsEightAndNine() throws Exception {
        // UnknownFieldSet.parseFrom reads the bytes without any schema, which is what a v1.0 client effectively does.
        UnknownFieldSet schemaless = UnknownFieldSet.parseFrom(v11Reply().toByteArray());
        assertTrue(schemaless.hasField(8));
        assertTrue(schemaless.hasField(9));
        assertEquals("CR-01", schemaless.getField(8).getLengthDelimitedList().get(0).toStringUtf8());
        assertEquals("2026-01-06T01:00:00Z", schemaless.getField(9).getLengthDelimitedList().get(0).toStringUtf8());
        // fields 1..7 keep their numbers and wire types, so an old reader still finds them
        for (int number = 1; number <= 7; number++) {
            assertTrue(schemaless.hasField(number), "field " + number);
        }
    }

    @Test
    void anUnknownFieldNumberIsKeptAndSurvivesAReserialization() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(v10Bytes());
        CodedOutputStream extra = CodedOutputStream.newInstance(out);
        extra.writeInt32(99, 7);
        extra.writeString(98, "from-the-future");
        extra.flush();

        TrackingReply parsed = TrackingReply.parseFrom(out.toByteArray());
        assertEquals("PP-000050", parsed.getParcelId());
        assertEquals(45, parsed.getEventCount());
        assertTrue(parsed.getUnknownFields().hasField(99));
        assertTrue(parsed.getUnknownFields().hasField(98));
        assertEquals(List.of(7L), parsed.getUnknownFields().getField(99).getVarintList());

        TrackingReply again = TrackingReply.parseFrom(parsed.toByteArray());
        assertTrue(again.getUnknownFields().hasField(99));
        assertTrue(again.getUnknownFields().hasField(98));
        assertEquals(parsed, again);
    }

    @Test
    void anUnknownEnumNumberParsesAsUnrecognizedWithoutAnException() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CodedOutputStream writer = CodedOutputStream.newInstance(out);
        writer.writeString(1, "PP-000001");
        writer.writeEnum(2, 42);
        writer.flush();

        TrackingReply parsed = TrackingReply.parseFrom(out.toByteArray());
        assertEquals("PP-000001", parsed.getParcelId());
        assertEquals(ParcelStatus.UNRECOGNIZED, parsed.getStatus());
        assertEquals(42, parsed.getStatusValue());

        TrackingReply again = TrackingReply.parseFrom(parsed.toByteArray());
        assertEquals(42, again.getStatusValue());
    }

    @Test
    void enumNumbersAreStableAndZeroIsUnspecified() {
        assertEquals(0, ParcelStatus.PARCEL_STATUS_UNSPECIFIED.getNumber());
        assertEquals(1, ParcelStatus.PARCEL_STATUS_CREATED.getNumber());
        assertEquals(2, ParcelStatus.PARCEL_STATUS_IN_TRANSIT.getNumber());
        assertEquals(3, ParcelStatus.PARCEL_STATUS_DELIVERED.getNumber());
        assertEquals(ParcelStatus.PARCEL_STATUS_UNSPECIFIED, TrackingReply.getDefaultInstance().getStatus());
    }

    @Test
    void trackingReplyFieldNumbersMatchTheDocumentedTable() {
        Descriptors.Descriptor d = TrackingReply.getDescriptor();
        assertField(d, "parcel_id", 1);
        assertField(d, "status", 2);
        assertField(d, "origin", 3);
        assertField(d, "destination", 4);
        assertField(d, "weight_grams", 5);
        assertField(d, "event_count", 6);
        assertField(d, "last_event", 7);
        assertField(d, "courier_id", 8);
        assertField(d, "estimated_delivery", 9);
        assertEquals(9, d.getFields().size(), "no field may be added without updating this test and the proto comments");
    }

    @Test
    void theOtherMessagesKeepTheirFieldNumbers() {
        Descriptors.Descriptor history = HistoryRequest.getDescriptor();
        assertField(history, "parcel_id", 1);
        assertField(history, "limit", 2);
        assertField(history, "cursor", 3);
        assertEquals(3, history.getFields().size());

        Descriptors.Descriptor event = TrackingEvent.getDescriptor();
        assertField(event, "seq", 1);
        assertField(event, "status", 2);
        assertField(event, "location", 3);
        assertField(event, "note", 4);
        assertField(event, "occurred_at", 5);

        assertField(TrackingRequest.getDescriptor(), "parcel_id", 1);

        Descriptors.Descriptor historyReply = HistoryReply.getDescriptor();
        assertField(historyReply, "parcel_id", 1);
        assertField(historyReply, "items", 2);
        assertField(historyReply, "next_cursor", 3);
        assertField(historyReply, "limit", 4);

        assertField(EtaRequest.getDescriptor(), "parcel_id", 1);
        Descriptors.Descriptor eta = EtaReply.getDescriptor();
        assertField(eta, "parcel_id", 1);
        assertField(eta, "courier_id", 2);
        assertField(eta, "eta_minutes", 3);
        assertField(eta, "source", 4);
    }

    @Test
    void theServiceHasExactlyTheThreeDocumentedMethods() {
        Descriptors.ServiceDescriptor service = ParcelTrackingProto.getDescriptor().findServiceByName("ParcelTracking");
        assertNotNull(service);
        assertEquals(3, service.getMethods().size());
        Set<String> names = new HashSet<>();
        for (Descriptors.MethodDescriptor method : service.getMethods()) {
            names.add(method.getName());
        }
        assertEquals(Set.of("GetTracking", "ListHistory", "GetEta"), names);
        assertEquals("parcelpath.v1.ParcelTracking", ParcelTrackingGrpc.SERVICE_NAME);

        Descriptors.MethodDescriptor getTracking = service.findMethodByName("GetTracking");
        assertEquals("TrackingRequest", getTracking.getInputType().getName());
        assertEquals("TrackingReply", getTracking.getOutputType().getName());
        Descriptors.MethodDescriptor listHistory = service.findMethodByName("ListHistory");
        assertEquals("HistoryRequest", listHistory.getInputType().getName());
        assertEquals("HistoryReply", listHistory.getOutputType().getName());
        Descriptors.MethodDescriptor getEta = service.findMethodByName("GetEta");
        assertEquals("EtaRequest", getEta.getInputType().getName());
        assertEquals("EtaReply", getEta.getOutputType().getName());
    }
}
