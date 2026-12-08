package com.senior.coinledger.application;

/**
 * Result type of one projector pass ({@link ProjectionService#step}); the counts are for THIS pass only.
 *
 * @param applied          events written to the read model in this pass (including held events drained by it)
 * @param heldOutOfOrder   events that were put on hold in this pass
 * @param duplicatesIgnored events ignored in this pass because the read model already had them
 * @param checkpoint       the projector checkpoint after the pass
 * @param headPosition     the event store head position when the pass finished
 */
public record StepResult(long applied, long heldOutOfOrder, long duplicatesIgnored,
                         long checkpoint, long headPosition) {
}
