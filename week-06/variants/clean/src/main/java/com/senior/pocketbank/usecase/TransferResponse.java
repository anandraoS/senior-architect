package com.senior.pocketbank.usecase;

import java.time.Instant;

import com.senior.pocketbank.entity.TransferRecord;

/**
 * Use-case ring, response model of a completed transfer (used by {@link TransferMoney} and {@link GetTransfer}). Plain
 * data: the presenter in the web adapter decides how the time is written and which status text is shown.
 *
 * @param transferId       transfer id
 * @param fromAccount      source account id
 * @param toAccount        destination account id
 * @param amountMinor      amount in minor units
 * @param fromBalanceMinor source balance after the transfer
 * @param toBalanceMinor   destination balance after the transfer
 * @param createdAt        creation time, truncated to seconds
 */
public record TransferResponse(String transferId, String fromAccount, String toAccount, long amountMinor,
                               long fromBalanceMinor, long toBalanceMinor, Instant createdAt) {

    /**
     * Maps a stored transfer to its response model.
     *
     * @param record the stored transfer
     * @return the response model
     */
    public static TransferResponse from(TransferRecord record) {
        return new TransferResponse(record.id(), record.fromAccount(), record.toAccount(), record.amountMinor(),
                record.fromBalanceMinor(), record.toBalanceMinor(), record.createdAt());
    }
}
