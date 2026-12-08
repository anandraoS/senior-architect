package com.senior.coinledger.application;

/**
 * Result type of {@link ProjectionService#rebuild}: how much of the event store a full replay covered.
 *
 * @param replayed number of stored events read and delivered
 * @param members  number of distinct members among them
 */
public record RebuildResult(long replayed, int members) {
}
