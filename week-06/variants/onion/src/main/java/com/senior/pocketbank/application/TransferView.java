package com.senior.pocketbank.application;

/**
 * Application ring DTO: a transfer as the outside world sees it. The component ORDER is the field order of the HTTP
 * contract (the web adapter serialises records in declaration order).
 *
 * @param transferId       {@code TRF-} plus six digits
 * @param fromAccount      debited account id
 * @param toAccount        credited account id
 * @param amountMinor      amount in minor units
 * @param status           always {@code COMPLETED}
 * @param fromBalanceMinor balance of the debited account after the transfer
 * @param toBalanceMinor   balance of the credited account after the transfer
 * @param createdAt        UTC ISO-8601 instant with seconds
 */
public record TransferView(String transferId, String fromAccount, String toAccount, long amountMinor, String status,
                           long fromBalanceMinor, long toBalanceMinor, String createdAt) {
}
