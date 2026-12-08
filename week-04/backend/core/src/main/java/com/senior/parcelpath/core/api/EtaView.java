package com.senior.parcelpath.core.api;

/**
 * Wire view of the ETA resource {@code GET /api/v1/parcels/{id}/eta}, answered with data from the courier service.
 *
 * @param parcelId   the tracking number
 * @param courierId  the courier that answered
 * @param etaMinutes estimated minutes until delivery
 * @param source     always {@code "courier"}
 */
public record EtaView(String parcelId, String courierId, int etaMinutes, String source) {
}
