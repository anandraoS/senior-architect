package com.senior.pocketbank.domain;

/** An account as stored. All amounts are minor units (paise) of INR. */
public record Account(String id, String holder, String currency, long balanceMinor, long openingMinor, long version) {
}
