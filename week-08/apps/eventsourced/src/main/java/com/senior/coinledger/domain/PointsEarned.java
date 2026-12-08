package com.senior.coinledger.domain;

/**
 * Domain event: the member earned points (adds to the balance).
 *
 * @param points the points earned
 * @param reason the business reason
 */
public record PointsEarned(long points, String reason) implements WalletEvent {
}
