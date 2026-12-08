package com.senior.pocketbank.model;

/**
 * The validated-by-shape input of a transfer (architectural role: data carried from the web layer to the service layer).
 *
 * @param idempotencyKey a key that already matches {@link Ids#isIdempotencyKey(String)}
 * @param fromAccount    debited account id (any text; the service answers 404 for an unknown or ill-formed id)
 * @param toAccount      credited account id
 * @param amountMinor    amount in minor units (the service checks the range)
 */
public record TransferCommand(String idempotencyKey, String fromAccount, String toAccount, long amountMinor) {
}
