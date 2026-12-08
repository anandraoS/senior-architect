package com.senior.pocketbank.application.port.in;

/**
 * Input port (driving side): the use case "move money between two accounts". The web adapter calls it and nothing else of
 * the application core. The implementation in {@code application.service} is a plain class; the transaction around it is
 * added by a decorator in the composition root, not here and not in the service.
 */
public interface TransferMoneyUseCase {

    /**
     * Executes or replays a transfer.
     *
     * @param command the request; {@code idempotencyKey} is null when the header was missing (the use case rejects it)
     * @return the transfer and whether it is a replay of an earlier identical request
     */
    Result transfer(Command command);

    /**
     * Command model.
     *
     * @param idempotencyKey the client key, null when missing
     * @param fromAccount    source account id
     * @param toAccount      target account id
     * @param amountMinor    amount in minor units
     */
    record Command(String idempotencyKey, String fromAccount, String toAccount, long amountMinor) {
    }

    /**
     * Result model.
     *
     * @param transfer the stored transfer
     * @param replayed true when an earlier identical request had already created it (no money moved now)
     */
    record Result(TransferView transfer, boolean replayed) {
    }
}
