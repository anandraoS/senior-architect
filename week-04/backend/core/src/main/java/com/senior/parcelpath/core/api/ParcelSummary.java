package com.senior.parcelpath.core.api;

/**
 * One row of the parcel list.
 *
 * @param parcelId    the tracking number
 * @param status      current status
 * @param origin      origin city
 * @param destination destination city
 */
public record ParcelSummary(String parcelId, String status, String origin, String destination) {
}
