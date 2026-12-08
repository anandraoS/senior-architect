package com.senior.pocketbank.core.model;

/** Domain model (centre ring): the source balance is below the amount (a transfer of exactly the balance is allowed). */
public final class InsufficientFundsException extends DomainException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param accountId    the account that cannot cover the amount
     * @param balanceMinor its balance
     * @param amountMinor the requested amount
     */
    public InsufficientFundsException(String accountId, long balanceMinor, long amountMinor) {
        super("account " + accountId + " holds " + balanceMinor + " and cannot cover " + amountMinor);
    }
}
