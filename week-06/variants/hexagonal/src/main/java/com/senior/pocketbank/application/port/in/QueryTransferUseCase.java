package com.senior.pocketbank.application.port.in;

/** Input port (driving side): read one stored transfer. */
public interface QueryTransferUseCase {

    /**
     * One transfer.
     *
     * @param id the transfer id as sent by the client (an id of the wrong format is simply not found)
     * @return the transfer
     * @throws com.senior.pocketbank.domain.DomainException.TransferNotFound when no such transfer exists
     */
    TransferView getTransfer(String id);
}
