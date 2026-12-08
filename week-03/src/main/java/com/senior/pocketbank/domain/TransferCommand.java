package com.senior.pocketbank.domain;

/** A validated transfer request. {@code idempotencyKey} is 8..64 characters of [A-Za-z0-9_-]. */
public record TransferCommand(String idempotencyKey, String from, String to, long amountMinor) {
}
