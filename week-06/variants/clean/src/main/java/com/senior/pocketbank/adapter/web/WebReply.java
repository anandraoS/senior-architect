package com.senior.pocketbank.adapter.web;

/**
 * Interface adapter (web): the framework-free result of a presenter, a status, a JSON text and the replay flag. The
 * controller turns it into a {@code ResponseEntity}; keeping Spring out of this type lets the presenter be tested with
 * plain JUnit.
 *
 * @param status HTTP status
 * @param body   JSON text
 * @param replay true when the reply answers a replayed idempotency key
 */
public record WebReply(int status, String body, boolean replay) {
}
