package com.senior.pocketbank.port;

/** Deterministic fixture used at startup (when empty) and by the guarded admin reset. */
public interface FixtureEngine {

    /** True when no account exists yet. */
    boolean isEmpty();

    /**
     * Truncates the ledger and transfers of THIS schema or database only, then upserts ACC-A, ACC-B, ACC-C, ... (up to
     * {@code accounts}) with {@code balanceMinor} as balance and opening balance, version 0, and removes any account beyond
     * that count. Holders are fixed fictional names ("Asha Rao", "Bala Iyer", then "Holder C", "Holder D", ...).
     */
    void reset(long balanceMinor, int accounts);
}
