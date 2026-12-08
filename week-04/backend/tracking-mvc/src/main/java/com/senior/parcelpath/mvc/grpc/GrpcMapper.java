package com.senior.parcelpath.mvc.grpc;

import com.senior.parcelpath.core.api.EtaView;
import com.senior.parcelpath.core.api.EventView;
import com.senior.parcelpath.core.api.HistoryPage;
import com.senior.parcelpath.core.api.TrackingView;
import com.senior.parcelpath.grpc.v1.EtaReply;
import com.senior.parcelpath.grpc.v1.HistoryReply;
import com.senior.parcelpath.grpc.v1.ParcelStatus;
import com.senior.parcelpath.grpc.v1.TrackingEvent;
import com.senior.parcelpath.grpc.v1.TrackingReply;

/**
 * Converts the core DTOs (the REST view) to protobuf messages, following the same-result rule of brief 3.2: the status string
 * becomes the enum, an absent value (null) becomes the empty string, and every value is otherwise copied unchanged.
 * Protobuf builders reject null, so every string goes through {@link #nz(String)}.
 */
final class GrpcMapper {

    private GrpcMapper() {
    }

    static TrackingReply toProto(TrackingView v) {
        TrackingReply.Builder b = TrackingReply.newBuilder()
                .setParcelId(nz(v.parcelId()))
                .setStatus(toStatus(v.status()))
                .setOrigin(nz(v.origin()))
                .setDestination(nz(v.destination()))
                .setWeightGrams(v.weightGrams())
                .setEventCount(v.eventCount())
                .setCourierId(nz(v.courierId()))
                .setEstimatedDelivery(nz(v.estimatedDelivery()));
        if (v.lastEvent() != null) {
            b.setLastEvent(toProto(v.lastEvent()));
        }
        return b.build();
    }

    static HistoryReply toProto(HistoryPage page) {
        HistoryReply.Builder b = HistoryReply.newBuilder()
                .setParcelId(nz(page.parcelId()))
                .setNextCursor(nz(page.nextCursor()))
                .setLimit(page.limit());
        for (EventView e : page.items()) {
            b.addItems(toProto(e));
        }
        return b.build();
    }

    static EtaReply toProto(EtaView v) {
        return EtaReply.newBuilder()
                .setParcelId(nz(v.parcelId()))
                .setCourierId(nz(v.courierId()))
                .setEtaMinutes(v.etaMinutes())
                .setSource(nz(v.source()))
                .build();
    }

    static TrackingEvent toProto(EventView e) {
        return TrackingEvent.newBuilder()
                .setSeq(e.seq())
                .setStatus(toStatus(e.status()))
                .setLocation(nz(e.location()))
                .setNote(nz(e.note()))
                .setOccurredAt(nz(e.occurredAt()))
                .build();
    }

    /** REST status string to the proto enum; an unknown or null string is UNSPECIFIED (never happens for core data). */
    static ParcelStatus toStatus(String status) {
        if (status == null) {
            return ParcelStatus.PARCEL_STATUS_UNSPECIFIED;
        }
        return switch (status) {
            case "CREATED" -> ParcelStatus.PARCEL_STATUS_CREATED;
            case "IN_TRANSIT" -> ParcelStatus.PARCEL_STATUS_IN_TRANSIT;
            case "DELIVERED" -> ParcelStatus.PARCEL_STATUS_DELIVERED;
            default -> ParcelStatus.PARCEL_STATUS_UNSPECIFIED;
        };
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
