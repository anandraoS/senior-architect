package com.senior.pocketbank.entity;

/**
 * Entity ring: the business rules of one transfer, as pure functions. No storage, no clock, no framework: a rule can be
 * tested with plain JUnit by building two {@link Account} values.
 *
 * <p>The ORDER in which an outer ring applies them is the use case's decision (key, amount, distinct accounts, then
 * funds); this class only owns what each rule means.
 */
public final class TransferRules {

    /** Smallest transferable amount in minor units. */
    public static final long MIN_AMOUNT_MINOR = 1L;

    /** Largest transferable amount in minor units (INR 1,000,000.00). */
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;

    private TransferRules() {
    }

    /**
     * The two accounts after a transfer.
     *
     * @param from the source after the debit
     * @param to   the destination after the credit
     */
    public record Plan(Account from, Account to) {
    }

    /**
     * Rule: the idempotency key has the allowed format.
     *
     * @param key the key from the request
     * @throws InvalidIdempotencyKeyException when the format is wrong
     */
    public static void checkIdempotencyKey(String key) {
        if (!Identifiers.isIdempotencyKey(key)) {
            throw new InvalidIdempotencyKeyException();
        }
    }

    /**
     * Rule: the amount is between {@link #MIN_AMOUNT_MINOR} and {@link #MAX_AMOUNT_MINOR}, both inclusive.
     *
     * @param amountMinor the amount from the request
     * @throws InvalidAmountException when outside the range
     */
    public static void checkAmount(long amountMinor) {
        if (amountMinor < MIN_AMOUNT_MINOR || amountMinor > MAX_AMOUNT_MINOR) {
            throw new InvalidAmountException();
        }
    }

    /**
     * Rule: a transfer needs two different accounts.
     *
     * @param fromAccount source id
     * @param toAccount   destination id
     * @throws SameAccountException when both ids are equal
     */
    public static void checkDistinct(String fromAccount, String toAccount) {
        if (fromAccount.equals(toAccount)) {
            throw new SameAccountException();
        }
    }

    /**
     * Rule: the source must hold at least the amount (an amount equal to the balance is allowed); computes both new states.
     *
     * @param from        the source as loaded
     * @param to          the destination as loaded
     * @param amountMinor a valid amount
     * @return the two accounts after the transfer; the inputs are not changed
     * @throws InsufficientFundsException when the source balance is below the amount
     */
    public static Plan plan(Account from, Account to, long amountMinor) {
        Account debited = from.debit(amountMinor);
        Account credited = to.credit(amountMinor);
        return new Plan(debited, credited);
    }
}
