package com.senior.coinledger.web;

import com.senior.coinledger.application.EventSerde;
import com.senior.coinledger.application.WalletQueryService;
import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.WalletState;

/**
 * Web layer (lab): appends a SCHEMA v1 (legacy) event through the NORMAL append path, which is what makes the schema-evolution
 * lesson honest: the legacy row is subject to the version check and to the unique constraints like any other event, and it is
 * stored exactly as an old writer would have stored it (the upcast happens on READ only). Its {@code commandId} is
 * {@code legacy-} plus the global position the event is expected to get. The invariant holds for history written through the lab
 * too: a legacy redemption larger than the balance is refused.
 */
final class LegacyAppender {

    private static final int MAX_ATTEMPTS = 3;

    private final EventStore events;
    private final WalletQueryService query;
    private final EventSerde serde;

    LegacyAppender(EventStore events, WalletQueryService query, EventSerde serde) {
        this.events = events;
        this.query = query;
        this.serde = serde;
    }

    /**
     * Appends one legacy event.
     *
     * @param memberId a valid member id
     * @param type     {@code PointsEarned} or {@code PointsRedeemed}
     * @param amount   points, already range-checked
     * @return the stored event
     * @throws ApiException 422 {@code insufficient_points} for a too large redemption; 409 {@code version_conflict} when
     *                      concurrent appends win {@value #MAX_ATTEMPTS} times
     */
    StoredEvent append(String memberId, String type, long amount) {
        boolean redeem = "PointsRedeemed".equals(type);
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            WalletState state = query.currentState(memberId);
            if (redeem && amount > state.balance()) {
                throw new ApiException(422, "insufficient_points");
            }
            String commandId = "legacy-" + (events.headPosition() + 1);
            AppendOutcome outcome = events.append(memberId, state.version(), serde.legacy(type, amount, commandId));
            switch (outcome) {
                case AppendOutcome.Appended appended -> {
                    return appended.event();
                }
                case AppendOutcome.Duplicate duplicate -> {
                    // the guessed command id was taken: guess again from the new head
                }
                case AppendOutcome.Conflict conflict -> {
                    // another writer got in between: reload the state and decide again
                }
            }
        }
        throw new ApiException(409, "version_conflict", ApiJson.versionConflictMessage(events.currentVersion(memberId)));
    }
}
