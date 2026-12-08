package com.senior.pocketbank.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Domain policy: the static, side-effect-free rules of a transfer (amount range, distinct accounts, funds, the debit and
 * the credit, identifier formats and the request fingerprint). Static methods on purpose: the rules need no state and no
 * collaborator, so the plain tests call them directly. The application service decides WHEN a rule runs (the order of
 * checks of the HTTP contract); this class decides WHAT the rule is.
 */
public final class TransferPolicy {

    /** Smallest valid amount in minor units. */
    public static final long MIN_AMOUNT_MINOR = 1L;
    /** Largest valid amount in minor units (INR 1,000,000.00). */
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;
    /** The only currency. */
    public static final String CURRENCY = "INR";

    private static final Pattern ACCOUNT_ID = Pattern.compile("[A-Za-z0-9-]{1,32}");
    private static final Pattern TRANSFER_ID = Pattern.compile("TRF-[0-9]{6}");
    private static final Pattern IDEMPOTENCY_KEY = Pattern.compile("[A-Za-z0-9._-]{8,64}");

    private TransferPolicy() {
    }

    /**
     * Tells whether an account id has the valid format.
     *
     * @param id the candidate, may be null
     * @return true for {@code ^[A-Za-z0-9-]{1,32}$}
     */
    public static boolean isValidAccountId(String id) {
        return id != null && ACCOUNT_ID.matcher(id).matches();
    }

    /**
     * Tells whether a transfer id has the valid format.
     *
     * @param id the candidate, may be null
     * @return true for {@code ^TRF-[0-9]{6}$}
     */
    public static boolean isValidTransferId(String id) {
        return id != null && TRANSFER_ID.matcher(id).matches();
    }

    /**
     * Formats the n-th transfer id.
     *
     * @param sequence the sequence number, from 1
     * @return {@code TRF-} plus the number padded to six digits
     */
    public static String formatTransferId(long sequence) {
        return String.format("TRF-%06d", sequence);
    }

    /**
     * Requires an account id of valid format.
     *
     * @param id the candidate
     * @throws DomainException.InvalidAccountId when the format is wrong
     */
    public static void requireValidAccountId(String id) {
        if (!isValidAccountId(id)) {
            throw new DomainException.InvalidAccountId();
        }
    }

    /**
     * Requires a present and well-formed idempotency key.
     *
     * @param key the header value, null when the header is missing
     * @throws DomainException.IdempotencyKeyRequired  when the key is null
     * @throws DomainException.InvalidIdempotencyKey   when the key is malformed
     */
    public static void requireIdempotencyKey(String key) {
        if (key == null) {
            throw new DomainException.IdempotencyKeyRequired();
        }
        if (!IDEMPOTENCY_KEY.matcher(key).matches()) {
            throw new DomainException.InvalidIdempotencyKey();
        }
    }

    /**
     * Requires an amount in the valid range.
     *
     * @param amountMinor the amount
     * @throws DomainException.InvalidAmount when it is below 1 or above 100000000
     */
    public static void requireAmountInRange(long amountMinor) {
        if (amountMinor < MIN_AMOUNT_MINOR || amountMinor > MAX_AMOUNT_MINOR) {
            throw new DomainException.InvalidAmount();
        }
    }

    /**
     * Requires two different accounts.
     *
     * @param from source account id
     * @param to   target account id
     * @throws DomainException.SameAccount when both ids are equal
     */
    public static void requireDistinctAccounts(String from, String to) {
        if (from.equals(to)) {
            throw new DomainException.SameAccount();
        }
    }

    /**
     * Requires that the source account can pay; a transfer of EXACTLY the balance is allowed.
     *
     * @param from        the source account
     * @param amountMinor the amount
     * @throws DomainException.InsufficientFunds when the balance is below the amount
     */
    public static void requireFunds(Account from, long amountMinor) {
        if (from.balanceMinor() < amountMinor) {
            throw new DomainException.InsufficientFunds();
        }
    }

    /**
     * Produces the source account after the debit.
     *
     * @param from        the source account (funds already checked)
     * @param amountMinor the amount
     * @return the debited copy
     */
    public static Account debit(Account from, long amountMinor) {
        return from.withBalance(Math.subtractExact(from.balanceMinor(), amountMinor));
    }

    /**
     * Produces the target account after the credit.
     *
     * @param to          the target account
     * @param amountMinor the amount
     * @return the credited copy
     */
    public static Account credit(Account to, long amountMinor) {
        return to.withBalance(Math.addExact(to.balanceMinor(), amountMinor));
    }

    /**
     * The fingerprint of a request: lower-case hex SHA-256 of {@code from|to|amount}. Two requests with the same meaning
     * have the same fingerprint whatever the JSON text looked like.
     *
     * @param from        source account id
     * @param to          target account id
     * @param amountMinor amount
     * @return 64 hex characters
     */
    public static String requestHash(String from, String to, long amountMinor) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((from + "|" + to + "|" + amountMinor).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required by the Java platform", e);
        }
    }
}
