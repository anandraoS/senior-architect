package com.senior.coinledger.application;

/**
 * Result type of {@link ProjectionService#status}: a snapshot of the projector for monitoring.
 *
 * <p>The counters are cumulative since the last {@link ProjectionService#reset()}. {@code mode} and
 * {@code paused} are not known to the service (they belong to the worker and the configuration), so the
 * caller passes them in.
 *
 * @param mode             "auto" or "manual"
 * @param paused           whether the worker is paused
 * @param checkpoint       position of the last event the poller delivered
 * @param headPosition     event store head position
 * @param lagEvents        {@code headPosition - checkpoint}, never below 0
 * @param applied          events written to the read model
 * @param duplicatesIgnored events ignored as duplicates
 * @param outOfOrderHeld   events that were ever put on hold
 * @param heldNow          events on hold right now
 * @param rebuilds         number of full rebuilds
 */
public record ProjectionStatus(String mode, boolean paused, long checkpoint, long headPosition,
                               long lagEvents, long applied, long duplicatesIgnored,
                               long outOfOrderHeld, int heldNow, long rebuilds) {
}
