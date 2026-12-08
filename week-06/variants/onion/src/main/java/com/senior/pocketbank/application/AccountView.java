package com.senior.pocketbank.application;

/**
 * Application ring DTO: an account as the outside world sees it (component order = contract field order).
 *
 * @param id           account id
 * @param holder       holder name
 * @param currency     always {@code INR}
 * @param balanceMinor balance in minor units
 */
public record AccountView(String id, String holder, String currency, long balanceMinor) {
}
