package com.senior.parcelpath.core.api;

/**
 * Wire view of the tracking resource {@code GET /api/v1/parcels/{id}/tracking}.
 *
 * <p>{@code courierId}, {@code estimatedDelivery} and {@code weightGrams} are the additive v1.1 fields; the v1 consumer
 * contract does not depend on them. {@code estimatedDelivery} is {@code null} (property kept) for a delivered parcel.</p>
 *
 * @param parcelId          the tracking number
 * @param status            current status
 * @param origin            origin city
 * @param destination       destination city
 * @param weightGrams       parcel weight in grams
 * @param eventCount        number of events in the history
 * @param lastEvent         the most recent event
 * @param courierId         id of the courier assigned to the parcel
 * @param estimatedDelivery UTC ISO-8601 instant or {@code null} when delivered
 */
public record TrackingView(String parcelId, String status, String origin, String destination, int weightGrams,
                           int eventCount, EventView lastEvent, String courierId, String estimatedDelivery) {
}
