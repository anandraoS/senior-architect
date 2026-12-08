package com.senior.pocketbank.application;

/**
 * Application ring DTO: the answer of arming a failure point.
 *
 * @param failureAt the failure point now armed ({@code NONE}, {@code AFTER_DEBIT} or {@code AFTER_CREDIT})
 */
public record FailureView(String failureAt) {
}
