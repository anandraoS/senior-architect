package com.senior.pocketbank.model;

/**
 * Outcome of a transfer request (architectural role: data returned from the service layer to the web layer).
 *
 * @param transfer the stored transfer
 * @param replayed true when the key was already used for the same request and nothing was executed this time
 */
public record TransferResult(TransferRecord transfer, boolean replayed) {
}
