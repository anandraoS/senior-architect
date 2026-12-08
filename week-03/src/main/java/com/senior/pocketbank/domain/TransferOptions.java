package com.senior.pocketbank.domain;

/**
 * Per-request knobs. The production endpoint always uses {@link #defaults(Strategy, Isolation, LockOrder)} built from the
 * application properties; only the lab endpoint can set the other fields.
 *
 * @param gapMs         pause between the first and the second write or lock (0..2000), an amplifier for races
 * @param transactional false only for the MongoDB variant (two independent writes, no session)
 */
public record TransferOptions(
        Strategy strategy, Isolation isolation, LockOrder lockOrder, int gapMs, FailAt failAt, boolean transactional) {

    public static TransferOptions defaults(Strategy strategy, Isolation isolation, LockOrder lockOrder) {
        return new TransferOptions(strategy, isolation, lockOrder, 0, FailAt.NONE, true);
    }
}
