package com.senior.pocketbank.domain;

/** Reconciliation of one account: expected = opening + credits - debits, ok when it equals the stored balance. */
public record AccountRecon(
        String id, long balanceMinor, long openingMinor, long creditsMinor, long debitsMinor, long expectedMinor, boolean ok) {
}
