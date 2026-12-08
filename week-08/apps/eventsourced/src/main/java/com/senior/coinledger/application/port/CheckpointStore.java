package com.senior.coinledger.application.port;

/**
 * Port: storage of named projector checkpoints (the global position up to which a projector has delivered events).
 * The wallet projector uses the name {@link #WALLET_PROJECTION}. Every method may throw {@link StoreException}.
 */
public interface CheckpointStore {

    /** The checkpoint name of the wallet projector. */
    String WALLET_PROJECTION = "wallet-projection";

    /**
     * Reads a checkpoint.
     *
     * @param name the projector name
     * @return the position, 0 when unknown
     */
    long get(String name);

    /**
     * Writes a checkpoint.
     *
     * @param name     the projector name
     * @param position the position
     */
    void set(String name, long position);

    /** Removes every checkpoint (lab reset). */
    void reset();
}
