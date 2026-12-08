package com.senior.coinledger.application.port;

/**
 * Port value: a snapshot, the folded state of a member at one version. An optimisation only: the events stay the
 * source of truth and a snapshot can be deleted at any time without changing any answer.
 *
 * @param memberId the member id
 * @param version  the version the balance is valid for
 * @param balance  the balance after that version
 */
public record Snapshot(String memberId, int version, long balance) {
}
