package com.senior.coinledger.application.port;

/**
 * Read model row: the projected wallet of one member (eventually consistent with the event store).
 *
 * @param memberId    the member id
 * @param balance     the projected balance
 * @param lastVersion the last event version that was projected
 */
public record WalletView(String memberId, long balance, int lastVersion) {
}
