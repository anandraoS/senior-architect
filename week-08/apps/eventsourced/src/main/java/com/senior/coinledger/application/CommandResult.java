package com.senior.coinledger.application;

import com.senior.coinledger.application.port.StoredEvent;

/**
 * Application result: the outcome of a successful command.
 *
 * @param replay       true when the command id had already been applied (nothing was appended; HTTP 200 and the header
 *                     {@code Idempotent-Replay: true}), false for a new event (HTTP 201)
 * @param event        the stored event (the new one, or the original one on a replay)
 * @param balanceAfter the balance right after that event (on a replay the balance AT that version, not the current one)
 */
public record CommandResult(boolean replay, StoredEvent event, long balanceAfter) {
}
