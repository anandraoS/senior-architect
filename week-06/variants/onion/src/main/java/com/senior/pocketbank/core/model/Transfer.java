package com.senior.pocketbank.core.model;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Domain model (centre ring): a completed money transfer between two accounts, as it is stored and replayed.
 *
 * <p>{@code idempotencyKey} and {@code requestHash} live with the transfer: the key makes a retry find the stored
 * transfer, the hash tells a true replay from a reuse of the key for a different request.
 *
 * @param id                transfer id {@code TRF-} plus six digits
 * @param idempotencyKey    the client's key, unique over all transfers
 * @param requestHash       SHA-256 fingerprint of {@code from|to|amount}
 * @param fromAccount       debited account id
 * @param toAccount         credited account id
 * @param amountMinor       moved amount in minor units, positive
 * @param fromBalanceMinor  balance of the debited account after the transfer
 * @param toBalanceMinor    balance of the credited account after the transfer
 * @param createdAt         UTC ISO-8601 instant with seconds, for example {@code 2026-01-01T10:00:00Z}
 */
public record Transfer(String id, String idempotencyKey, String requestHash, String fromAccount, String toAccount,
                       long amountMinor, long fromBalanceMinor, long toBalanceMinor, String createdAt) {

    private static final Pattern ID_PATTERN = Pattern.compile("^TRF-[0-9]{6}$");

    /**
     * Formats a sequence number as a transfer id.
     *
     * @param sequence the number, from 1
     * @return {@code TRF-000001} for 1
     */
    public static String idFor(long sequence) {
        return String.format(Locale.ROOT, "TRF-%06d", sequence);
    }

    /**
     * Tells whether a text is a well-formed transfer id.
     *
     * @param candidate any text, may be null
     * @return true when it matches {@code ^TRF-[0-9]{6}$}
     */
    public static boolean isValidId(String candidate) {
        return candidate != null && ID_PATTERN.matcher(candidate).matches();
    }
}
