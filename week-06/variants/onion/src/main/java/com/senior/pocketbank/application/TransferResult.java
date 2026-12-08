package com.senior.pocketbank.application;

/**
 * Application ring DTO: what a transfer request produced.
 *
 * @param transfer the transfer (new or the stored one of a replay)
 * @param replayed true when the key was already used for the same request and no money moved this time
 */
public record TransferResult(TransferView transfer, boolean replayed) {
}
