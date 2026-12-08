package com.senior.pocketbank.domain;

/**
 * Outcome of a committed (or replayed) transfer. {@code attempts} is filled in by the service (an engine returns 1).
 * {@code isolation} is the label actually used by the engine (MongoDB reports SNAPSHOT).
 */
public record TransferResult(
        String transferId, String from, String to, long amountMinor, long fromBalanceMinor, long toBalanceMinor,
        boolean replayed, int attempts, String isolation) {

    public TransferResult withAttempts(int newAttempts) {
        return new TransferResult(
                transferId, from, to, amountMinor, fromBalanceMinor, toBalanceMinor, replayed, newAttempts, isolation);
    }
}
