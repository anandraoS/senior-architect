package com.senior.pocketbank.model;

/** The amount is outside the allowed range; maps to 422 {@code invalid_amount}. */
public class InvalidAmountException extends PocketBankException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param minMinor smallest allowed amount in minor units
     * @param maxMinor largest allowed amount in minor units
     */
    public InvalidAmountException(long minMinor, long maxMinor) {
        super("amountMinor must be between " + minMinor + " and " + maxMinor);
    }
}
