package com.senior.pocketbank.web;

/**
 * The parsed body of {@code POST /api/v1/transfers} (architectural role: request record of the web layer). It is built by
 * {@link StrictBodyReader}, never by Spring's message converter, so its strictness does not depend on a framework default.
 *
 * @param fromAccount debited account id (any text; the service answers 404 for an unknown or ill-formed id)
 * @param toAccount   credited account id
 * @param amountMinor amount in minor units (a JSON integer that fits a long)
 */
public record TransferRequest(String fromAccount, String toAccount, long amountMinor) {
}
