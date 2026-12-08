# ADR-014: Idempotent courier events keyed by a client-chosen eventId, with a strict status transition rule

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. The unit and API tests are PREDICTED to pass, not run. Limits: 17 section 8 items 1, 3 and 12 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-002](ADR-002-in-memory-store-no-database.md), [ADR-006](ADR-006-keyset-cursor-pagination.md), [ADR-007](ADR-007-uniform-error-model-and-input-validation.md), [ADR-013](ADR-013-loopback-token-and-lab-endpoints.md).

## Context

### Business context

A courier's handheld scans a parcel in a van with an unreliable mobile network. The app posts "IN_TRANSIT at Aster Hub", the request times out, and the app cannot know whether the server saw it. It must be able to repeat the same request safely: the parcel history must not show two scans, and the parcel must not move to a wrong status. The same applies to a retry layer in front of the service (Week 12).

### Functional requirements

- `POST /api/v1/parcels/{id}/events` with `{"eventId","status","location","note"}`; `eventId` is chosen by the client, `^[A-Za-z0-9._-]{8,64}$`.
- A new event is 201 with `replayed: false`; the same `eventId` with the same content (status, location and note) is 200 with `replayed: true` and nothing is appended; the same `eventId` with different content is 409 `event_id_reused`.
- Transition rule (`ParcelStatus.canBeFollowedBy`): CREATED to IN_TRANSIT; IN_TRANSIT to IN_TRANSIT or DELIVERED; DELIVERED to nothing. CREATED can never be posted (a valid name that may not follow is 409 `invalid_transition`; an unknown name is 400 `invalid_status`).
- Accepting an event updates the parcel status, the event count, the last event and the estimated delivery (null once DELIVERED).
- A replay of an old event still works after the parcel was delivered; a rejected `eventId` may be reused with a valid transition (no record is kept for a rejected event).
- Event ids are scoped per parcel.

### Non-functional requirements

- Atomicity: the idempotency check, the transition check and the append are one step under the parcel lock; two concurrent posts of the same `eventId` append exactly once.
- Time and order agree: the timestamp is taken under the lock, `seq` is `events.size() + 1`, so `seq` order equals time order.
- A replay must compare the stored content: a null `note` is stored as an empty string, so a replay with a null note matches.

### Constraints

- State is in memory (ADR-002), so idempotency keys are forgotten at a restart (item 1). One shared token authenticates all couriers (item 3).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Client-chosen `eventId` stored per parcel; replay returns the stored event; conflicting reuse is a 409 (chosen) | Yes | The client can retry without knowing the outcome; the server stays stateless between calls except for the map. |
| B. Server-generated ids, no client key | Yes | Simpler contract; a retry after a timeout creates a duplicate scan. |
| C. `Idempotency-Key` header (as in payment APIs) | Yes | Separates transport retry from business content and covers any POST; here the courier's scan id is also a business identifier, so a body field is natural. Reasonable alternative. |
| D. Deduplicate by content only (status, location, time window) | Yes | No client key; two real consecutive scans at the same hub within the window would be swallowed. |
| E. Make the endpoint a PUT on `/events/{eventId}` | Yes | Idempotent by HTTP semantics; changes the URL design and the 201/200 convention, and the id is still client-chosen. A strong alternative. |
| F. Exactly-once through a message queue | Yes | Heavier; a later week. |

Selection criteria, in order: (1) a retry never duplicates, (2) the outcome of a retry is distinguishable (`replayed`), (3) a wrong reuse is detected, not silently accepted, (4) simple to verify with plain assertions.

## Decision

Option A.

- [TrackingService.addEvent](../../backend/core/src/main/java/com/senior/parcelpath/core/service/TrackingService.java) validates in this order: parcel id and existence (400, then 404), body present, `eventId` rule, status present, status name (`invalid_status`), location rule, note rule (length 200, no control characters), then the locked step. In `ParcelState.append`: look up `eventIds`; if present, compare status, location and note: equal gives `Appended(previous, true)`, different gives 409 `event_id_reused`; otherwise check the transition (409 `invalid_transition`), take the timestamp, append, record the id, update the parcel (estimated delivery cleared when DELIVERED).
- [CourierEventController](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/CourierEventController.java): 201 for a new event, 200 for a replay; parsing is strict (ADR-003, ADR-007); the first-field checks (token, id, media type, syntax) run before the service.
- Worked examples: (1) PP-000050 is IN_TRANSIT; posting `eventId=scan-0001`, IN_TRANSIT, `Aster Hub` gives 201 and `seq` 46; repeating it exactly gives 200 and no new event (count stays 46). (2) Posting `eventId=scan-0001` again with `Birch Depot` gives 409 `event_id_reused`. (3) Posting `DELIVERED` on a CREATED parcel gives 409 `invalid_transition` and nothing is appended (S04-04 uses PP-000030, a CREATED parcel, for the first event and its replay, PP-000100 for a refused event after delivery, and PP-000031 for IN_TRANSIT to DELIVERED and then a refused IN_TRANSIT).
- Ids are scoped per parcel (`eventIdsAreScopedPerParcel`), which keeps the map small per lock and avoids cross-parcel leakage.

## Rejected alternatives and reasons

- B and D: duplicates or swallowed real events.
- C and E: valid designs; the body field was chosen because the scan id is meaningful to the courier and appears in the stored event; either alternative would be right for a general POST-heavy API.
- F: heavier than the lesson needs.

## Consequences

### Positive

- A retry is safe: `aValidEventIsCreatedThenReplayedWithoutAppending`, `theSameEventIdWithTheSameContentIsAReplay`; two concurrent posts append once (`concurrentPostsOfTheSameEventIdAppendExactlyOnce`).
- A replay after delivery still answers 200 (`aReplayStillWorksAfterTheParcelWasDelivered`), because the idempotency check precedes the transition check.
- The history stays consistent with the pagination design: new events only add higher `seq` (ADR-006).

### Negative

- The idempotency map is in memory and unbounded per parcel; a restart forgets it (item 1), so a retry after a restart is evaluated against the re-created fixture as a new event (it may be appended again as new, or fail the transition rule) instead of replaying.
- No expiry of event ids; in a database a unique constraint `(parcel_id, event_id)` would play the same role (the Week 03 pattern).
- A courier that reuses an id for a different scan receives 409, which is the intended signal but needs a client that understands it.
- Strict body parsing rejects unknown properties (item 12).

## Risks and failure modes

- A client generates a low-entropy `eventId` (a counter reset on app reinstall) and collides with an earlier scan: 409 `event_id_reused` or an accidental replay; the 8-character minimum and the content comparison limit but do not remove this.
- Replay compares status, location and note but not time; a replay is never a new timestamp (by design).
- One shared token means any courier can post for any parcel (item 3).
- A parcel delivered in error cannot be corrected (no reverse transition); a correction process is out of scope.

## Operational burden

Low: counters appear in `/lab/stats` (`requests.byStatus` 200 versus 201 versus 409); `POST /lab/reset` restores the fixture.

## Reversibility

MEDIUM: the response convention (201 versus 200 with `replayed`) is visible to clients; the server-side map is internal.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `TrackingServiceTest` (`theSameEventIdWithDifferentContentIsRejected`, `invalidTransitionsAreRejectedAndNothingIsAppended`, `aRejectedEventIdCanBeUsedAgainWithAValidTransition`, `aReplayWithANullNoteMatchesTheStoredEmptyNote`, `eventIdsAreScopedPerParcel`, `concurrentAppendsGiveContiguousUniqueSequenceNumbers`), `CourierEventApiTest` (`aValidEventIsCreatedThenReplayedWithoutAppending`, `theSameEventIdWithDifferentContentIs409EventIdReused`, `aDeliveredParcelRefusesFurtherEvents`, `createdCannotBePostedAsAnEvent`), `ReactiveValidationTest` (`aValidEventIsCreatedThenReplayedWithoutAppending`, `statusNamesAndTransitionsAreChecked`).
- Scenarios: S04-04 (201, replay 200 with unchanged count, reuse 409, DELIVERED then IN_TRANSIT 409, wrong token 401), S04-03 (an event appended between history pages), S04-12 (restart forgets events).

## Migration trigger

Reconsider if: events must survive restarts (a unique constraint or an outbox with the eventId as key); many couriers need isolation (per-courier credentials and per-courier id scopes); corrections are needed (add a compensating event type); the API gains other POSTs (move to an `Idempotency-Key` header for all of them).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 invariants under concurrent writers, D-18), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../13-QUESTIONS.md](../13-QUESTIONS.md)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 3](../17-VERIFICATION.md), [item 12](../17-VERIFICATION.md)
