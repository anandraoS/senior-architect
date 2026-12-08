package com.senior.pocketbank.application;

/**
 * Application ring DTO: one ledger line (component order = contract field order).
 *
 * @param transferId        the transfer that wrote the line
 * @param direction         {@code DEBIT} or {@code CREDIT}
 * @param amountMinor       amount in minor units
 * @param balanceAfterMinor account balance after the line
 */
public record LedgerEntryView(String transferId, String direction, long amountMinor, long balanceAfterMinor) {
}
