package com.senior.pocketbank.application.port.in;

/**
 * Result model of the input ports: a transfer as the outside world sees it (the stored idempotency key and request
 * fingerprint are internal and not part of it). The component order is the field order of the HTTP contract.
 *
 * @param transferId       transfer id
 * @param fromAccount      debited account
 * @param toAccount        credited account
 * @param amountMinor      amount in minor units
 * @param status           always {@code COMPLETED} (a failed transfer leaves no trace)
 * @param fromBalanceMinor balance of the debited account after the transfer
 * @param toBalanceMinor   balance of the credited account after the transfer
 * @param createdAt        UTC ISO-8601 timestamp with seconds
 */
public record TransferView(String transferId, String fromAccount, String toAccount, long amountMinor, String status,
                           long fromBalanceMinor, long toBalanceMinor, String createdAt) {
}
