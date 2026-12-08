package com.senior.coinledger.domain;

/**
 * Domain event: the member redeemed points (subtracts from the balance).
 *
 * @param points the points redeemed
 * @param reason the business reason
 */
public record PointsRedeemed(long points, String reason) implements WalletEvent {
}
