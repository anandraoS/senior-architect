package com.senior.coinledger.application;

import java.util.Optional;

import com.senior.coinledger.application.port.AppendOutcome;
import com.senior.coinledger.application.port.EventStore;
import com.senior.coinledger.application.port.StoredEvent;
import com.senior.coinledger.domain.WalletEvent;
import com.senior.coinledger.domain.WalletRules;
import com.senior.coinledger.domain.WalletState;

/**
 * Application service on the WRITE side (command handler): load the aggregate, decide, append the resulting event.
 *
 * <p>The order of the checks is part of the HTTP contract and is the same for both commands: points range
 * ({@code invalid_points}); redeem for a member without events ({@code member_not_found}); replay of the command id
 * (same type and points: the original answer again, nothing appended; otherwise {@code command_conflict}); the
 * caller's {@code expectedVersion} ({@code version_conflict}); the domain rule ({@code insufficient_points}).
 *
 * <p>Concurrency is optimistic: the append carries the version that was loaded, and the store refuses it if another
 * writer got there first. Without an {@code expectedVersion} the handler simply reloads and decides again, at most
 * {@value #MAX_ATTEMPTS} attempts in total (a bounded retry, never a loop without end); with an {@code expectedVersion} the
 * client's belief is stale, so the conflict goes back to the client. Retrying re-DECIDES against fresh state, so the
 * balance invariant holds even when two redeems race.
 */
public final class WalletCommandHandler {

    /** Attempts in total (the first try plus retries) when no expected version was given. */
    public static final int MAX_ATTEMPTS = 3;

    private final EventStore events;
    private final EventSerde serde;
    private final WalletQueryService query;
    private final SnapshotService snapshots;

    /**
     * Creates the handler.
     *
     * @param events    the event store port
     * @param serde     the event serde
     * @param query     the query service (loads the aggregate state)
     * @param snapshots the snapshot service (asked after each successful append)
     */
    public WalletCommandHandler(EventStore events, EventSerde serde, WalletQueryService query, SnapshotService snapshots) {
        this.events = events;
        this.serde = serde;
        this.query = query;
        this.snapshots = snapshots;
    }

    /**
     * Handles an earn command.
     *
     * @param memberId        the member id (already validated by the web layer)
     * @param commandId       the idempotency key
     * @param points          the points
     * @param reason          the reason, or null for the default
     * @param expectedVersion the version the client believes the stream is at, or null for "any"
     * @return the result (a replay or a new event)
     * @throws com.senior.coinledger.domain.InvalidPointsException when the points are out of range
     * @throws CommandConflictException                            when the command id was used for a different command
     * @throws VersionConflictException                            when the expected version is stale or retries ran out
     */
    public CommandResult earn(String memberId, String commandId, long points, String reason, Integer expectedVersion) {
        return handle(true, memberId, commandId, points, reason, expectedVersion);
    }

    /**
     * Handles a redeem command.
     *
     * @param memberId        the member id (already validated by the web layer)
     * @param commandId       the idempotency key
     * @param points          the points
     * @param reason          the reason, or null for the default
     * @param expectedVersion the version the client believes the stream is at, or null for "any"
     * @return the result (a replay or a new event)
     * @throws com.senior.coinledger.domain.InvalidPointsException      when the points are out of range
     * @throws MemberNotFoundException                                  when the member has no events
     * @throws CommandConflictException                                 when the command id was used for a different command
     * @throws VersionConflictException                                 when the expected version is stale or retries ran out
     * @throws com.senior.coinledger.domain.InsufficientPointsException when the points exceed the balance
     */
    public CommandResult redeem(String memberId, String commandId, long points, String reason, Integer expectedVersion) {
        return handle(false, memberId, commandId, points, reason, expectedVersion);
    }

    private CommandResult handle(boolean earn, String memberId, String commandId, long points, String reason,
                                 Integer expectedVersion) {
        WalletRules.requirePointsInRange(points);
        String type = earn ? EventSerde.TYPE_EARNED : EventSerde.TYPE_REDEEMED;
        int lastConflictVersion = 0;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            WalletState state = query.currentState(memberId);
            if (!earn && state.version() == 0) {
                throw new MemberNotFoundException(memberId);
            }
            Optional<StoredEvent> earlier = events.findByCommand(memberId, commandId);
            if (earlier.isPresent()) {
                return replayOrConflict(earlier.get(), type, points);
            }
            if (expectedVersion != null && expectedVersion != state.version()) {
                throw new VersionConflictException(state.version());
            }
            WalletEvent decided = earn
                    ? WalletRules.decideEarn(state, points, reason)
                    : WalletRules.decideRedeem(state, points, reason);
            AppendOutcome outcome = events.append(memberId, state.version(), serde.toNew(decided, commandId));
            switch (outcome) {
                case AppendOutcome.Appended appended -> {
                    WalletState after = state.apply(decided);
                    // After the durable append: a snapshot failure must never fail the command (see SnapshotService).
                    snapshots.maybeSnapshot(after);
                    return new CommandResult(false, appended.event(), after.balance());
                }
                case AppendOutcome.Duplicate duplicate -> {
                    // Another request with the same command id won the race between our lookup and our append.
                    return replayOrConflict(duplicate.existing(), type, points);
                }
                case AppendOutcome.Conflict conflict -> {
                    lastConflictVersion = conflict.actualVersion();
                    if (expectedVersion != null) {
                        throw new VersionConflictException(lastConflictVersion);
                    }
                    // No expected version: loop, reload the stream and decide again on fresh state.
                }
            }
        }
        throw new VersionConflictException(lastConflictVersion);
    }

    /** A stored event for the same command id: the same command is a replay, a different one is a conflict. */
    private CommandResult replayOrConflict(StoredEvent existing, String type, long points) {
        WalletEvent original = serde.toDomain(existing);
        if (!existing.type().equals(type) || original.points() != points) {
            throw new CommandConflictException(existing.memberId(), existing.commandId());
        }
        // The balance AT the original version, not today's balance: the replay answers exactly what the first call answered.
        long balanceThen = query.stateAsOf(existing.memberId(), existing.version()).balance();
        return new CommandResult(true, existing, balanceThen);
    }
}
