# ADR-013: Time travel is a strongly consistent replay of the first N events of one member, addressed by aggregate version (`?asOfVersion=N`), not by wall-clock time

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Check C-06 (balance 70 after replay and the read model catches up) is open (UNVERIFIED). Spring MVC request-parameter handling under Boot 4.0.0 and Spring 7 is UNVERIFIED (C-01): verify on the Mac.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 6, 15 and 25 (OPEN).
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [ADR-010](ADR-010-event-schema-evolution-with-upcasters.md), [ADR-001](ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md), [ADR-016](ADR-016-when-not-to-use-event-sourcing.md).

## Context

### Business context

Support gets a question every ledger gets: "I was told I had 100 points after my first purchase; what was my balance then?". A CRUD ledger that updates one balance in place has overwritten the answer (its history rows are mutable and nothing links them to the balance; the pinned flaw 4 of the baseline). An event-sourced ledger keeps every fact, so the past is a calculation: fold the first N events and stop. Think of a photo album versus a single mirror: the mirror shows only now; the album lets you turn to any page, and the pages are never repainted.

The fixture story gives the three pages: version 0 (balance 0), version 1 (balance 100 after `earn` 100), version 2 (balance 70 after `redeem` 30).

### Functional requirements (brief section 3.2)

- `GET /api/v1/members/{id}/wallet?asOfVersion=N` answers 200 `{"memberId","balance","version"}` as of version N: the replay of the first N events; N = 0 gives balance 0 and version 0 for a member that exists.
- It is STRONGLY consistent: it reads the event store (snapshot plus tail or full replay), never the read model, so a client that just wrote can immediately ask for its own version.
- Errors: `asOfVersion` that is not a non-negative integer is 400 `invalid_request`; N greater than the current version is 404 `version_not_found`; no events (or an id that does not match the member pattern) is 404 `member_not_found`.
- The CRUD baseline answers 501 `not_supported` for the same request.
- The answer is for one member and one aggregate version; it is not a statement about the whole ledger at one moment.

### Non-functional requirements and constraints

- A snapshot may speed up the replay only when its version is not above the requested version, otherwise a later snapshot would leak into an earlier answer (ADR-009).
- Legacy rows are upcast during the replay (ADR-010), so history written under schema v1 is part of every past answer.
- No new storage: the feature is a query over the log that already exists.

## Alternatives considered

The safest default for CORRECTNESS is A (the answer comes from the facts themselves, strongly consistent). Trade-off stated: the cost is a replay on every call and the lack of a wall-clock question.

| Option | Viable? | Posture and cost |
|---|---|---|
| A. `asOfVersion=N`, replay of the first N events of one member from the event store, optional snapshot at or below N, strongly consistent (chosen) | Yes | Exact and repeatable (see Consequences). Cost: O(N) events folded without a usable snapshot; versions are per member, so an answer cannot be compared across members. |
| B. Wall-clock time (`asOf=2026-12-08T10:00:00Z`) | Yes | What users say; but `recordedAt` is the application's wall clock at append time, truncated to seconds, informational, and no rule depends on it (item 15). Clock skew and equal seconds make the version ambiguous. Not built; would need a defined mapping time to version. |
| C. Read the past balance from the history read model (`balanceAfter` per entry) | Yes | Already available (`/history`); cheap; but eventually consistent (it can lag or, after corruption, be wrong until reconcile). A complement for display, not a substitute for the strong answer. |
| D. Store the balance in each event row | Yes | O(1) as-of; duplicates a derived value inside the source of truth, which then needs its own validation and rebuild path. Rejected: events hold facts only. |
| E. Bitemporal modelling (when it was true versus when we recorded it) | Yes | The proper answer when facts are corrected retroactively; much more model than the lab needs. Not built. |
| F. A global `asOfPosition` over the whole log | Yes | A consistent picture of the whole ledger at one position (useful for reporting); not built, the read model's checkpoint and `/lab/events` positions show the ingredients. |
| G. Clamp N above the head to the head | No | Hides a client error and returns a balance for a version that does not exist; the explicit 404 `version_not_found` keeps "I asked for the future" visible. |

## Decision

Option A. The logic is split between the controller (parameter and ordering) and `WalletQueryService.stateAsOf` (the replay).

### The order of checks (`QueryController.wallet`)

1. `asOfVersion`, when present, must match `^[0-9]{1,18}$` (digits only, at most 18, so it fits a `long`): otherwise 400 `invalid_request`. This is judged BEFORE the member lookup, so a malformed value on an unknown member is 400, not 404.
2. The member must match `^M[0-9]{1,6}$` and have at least one event: otherwise 404 `member_not_found`.
3. N greater than `events.currentVersion(member)`: 404 `version_not_found`.
4. `stateAsOf(member, N)`: N = 0 is the empty state; otherwise the start state is the snapshot only if `1 <= snapshot.version <= min(head, N)`, else empty; the events after the start are loaded, those with version above N are dropped, the tail is checked to be contiguous, each event is upcast and folded.
5. The body is `memberId`, `balance`, `version` in that field order (the contract compares the raw text order).

### What it relies on

- Immutability: events of version 1..N never change, so for a given N the answer is the same every time as long as the upcasters are unchanged (a PREDICTED property, see below).
- `WalletState.apply` never validates, so replay reproduces history exactly as it was written, even for facts that today's rules would refuse.
- Per-member contiguous versions (ADR-002 and ADR-012): version N is a meaningful address.

### Worked examples (ILLUSTRATIVE; values from the contract suite and S08-01 and S08-09)

1. The story. M1 earns 100 (`c-0001`) and redeems 30 (`c-0002`). `asOfVersion=0` answers `{"memberId":"M1","balance":0,"version":0}`; `asOfVersion=1` gives balance 100, version 1; `asOfVersion=2` gives balance 70, version 2 and its body equals the plain `/wallet` body. `asOfVersion=3` is 404 `version_not_found`. The baseline answers 501 `not_supported`.
2. A snapshot must not leak. After `POST /lab/snapshot/take?member=M1` (version 2, balance 70), `asOfVersion=0` and `asOfVersion=1` still answer 0 and 100 (the snapshot is above the requested version, so it is ignored). After one more `earn` of 5 (version 3), `asOfVersion=2` gives 70 and `asOfVersion=3` gives 75 (the snapshot at version 2 plus one tail event).
3. Bad input. `asOfVersion=abc`, `-1` and `1.5` are 400 `invalid_request`; member `M7` with no events is 404 `member_not_found` even with `asOfVersion=0`; the ill-formed id `m1` is 404 `member_not_found`.
4. Legacy history. After two current events and two legacy events (S08-09: earn 100, redeem 30, legacy earn 50, legacy redeem 25), `asOfVersion=3` gives 120 and the head gives 95: the rename of `amount` to `points` happens during the replay.
5. Two ways to see a past balance. `/history` shows `balanceAfter` 100 and 70 from the read model (cheap, may be stale); `asOfVersion=1` shows 100 from the log (always current). When they disagree, reconcile (ADR-008) says which side is wrong, and the log wins.

## Consequences

### Positive

- The past is answerable at any version without extra storage, and the answer reads facts, not a derived table.
- Strong consistency: the client that wrote version 3 can immediately read as of version 3.
- Deterministic and repeatable: no clock input, no randomness; the same N gives the same body.
- The contrast with the baseline is concrete and testable (200 versus 501).
- Time travel doubles as a debugging and audit tool: any `balanceAfter` in the read model can be re-derived.

### Negative

- Cost grows with N; only a snapshot at or below N shortens it, and ADR-009's snapshot can be wrong. No caching exists, although answers for N at or below the head are immutable and would be cacheable.
- Addressed by version, not by time: "what was the balance last Tuesday?" needs a mapping the lab does not provide (item 15, `recordedAt` is informational).
- Per member only; there is no cross-member picture at one moment.
- A purely numeric `asOfVersion` of 19 or more digits answers 400 `invalid_request` instead of 404 `version_not_found` (item 25); no test in the files read pins it.
- Immutability is a double-edged sword: every past state stays reconstructible, which conflicts with a right-to-erasure request; deleting rows is not available and crypto-shredding or a redaction event is not built (item 6). No regulatory outcome is claimed here.
- Corrections are new compensating events, so time travel returns what the ledger believed at that version, including mistakes later corrected; that is useful for audit and surprising for a user who expects the corrected value.

## PREDICTED effects

All PREDICTED; no measurement exists and the table is BLANK.

| Quantity | Predicted direction and reasoning | Would be wrong if |
|---|---|---|
| Time-travel latency against `/wallet` | Same order for N near the head; grows linearly with N for old versions without a snapshot (each event is read and parsed) | a snapshot at or below N is present (then it is bounded by the tail) |
| Stability of an answer for fixed N | Never changes after version N exists, unless an upcaster is changed | an upcaster or a stored row is altered |
| Read cost against `/history` | Higher (replay against a table read) | the stream is short enough that both are dominated by HTTP overhead |

| Member stream length | N asked | Snapshot at or below N | Latency p50 / p95 | Result |
|---|---|---|---|---|
| (blank) | (blank) | (blank) | (blank) | (blank) |

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| Replay as of a version (21 tests in the class): `stateAsOfZeroIsEmptyForAnExistingMember`, `stateAsOfEachVersionIsTheFoldOfThoseEvents`, `stateAsOfAboveTheHeadAnswersTheHeadSoTheCallerCanSeeTheGap`, `stateAsOfRefusesANegativeVersion`, `stateAsOfIgnoresASnapshotAboveTheRequestedVersion`, `stateAsOfUsesASnapshotAtOrBelowTheRequestedVersion`, `stateAsOfStopsAtTheRequestedVersionEvenWhenTheTailIsLonger`, `legacyEventsAreUpcastDuringTheReplay`, `aStreamWithAGapIsAStoreFailureNotASilentWrongBalance` | [WalletQueryServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletQueryServicePlainTest.java) | C-06, C-18 |
| The fold is pure: `applyNeverValidatesSoHistoryCanBeReplayedAsItWas`, `rehydrateFromASnapshotStateAddsOnlyTheTail`, `theStoryGivesBalance70AtVersion2` | [WalletStatePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/domain/WalletStatePlainTest.java) | C-06, C-18 |
| On the real stack: behaviour test `timeTravelAnswersFromTheReplayOfTheFirstNEvents`; contract tests `timeTravelAnswersTheWalletAsOfEveryVersion` (with the snapshot case) and `asOfVersionRejectsBadValuesAndUnknownMembers`; the shared `asOfVersionIsSupportedByTheEventSourcedAppAndNotSupportedByTheBaseline` | [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [LedgerContract](../../contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java) | C-05, C-06 |
| The baseline cannot: `flaw4TimeTravelIsNotSupported` | [CrudFlawTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/CrudFlawTest.java) | C-16 |
| Scenario S08-01: 38 assertions (time travel to version 1 gives 100 and to version 0 gives 0 on the event-sourced app; 501 on the baseline); S08-09: balance 120 as of version 3 with legacy rows; S08-11: time-travel row of the comparison table | [S08-01](../../scenarios/S08-01.sh), [S08-09](../../scenarios/S08-09.sh), [S08-11](../../scenarios/S08-11.sh) | C-06, C-13, C-16 |

What would make the prediction wrong: a time-travel body that differs from the plain wallet body at the head, a version-1 answer that changes after a snapshot at version 2 exists (a snapshot leaked), 200 for `asOfVersion=3` on a stream of two events, or 404 `member_not_found` for `asOfVersion=abc` on an unknown member (the check order of the controller changed).

## Reversibility

HIGH. It is one request parameter, one controller branch and one query-service method; removing it leaves the log untouched. The error codes and the 400-before-404 order are part of the HTTP contract and are cited by the contract tests, so changing them is a contract change.

## Migration trigger

Reconsider when users need "as of a date" (define the mapping from time to version first and decide which clock is authoritative: item 15), when answers for old versions are requested often enough to cache (they are immutable for N at or below the head), when a corrected fact must be shown both ways (bitemporal modelling, option E), when a whole-ledger point-in-time report is needed (option F, an `asOfPosition`), or when erasure rules require removing facts (item 6: crypto-shredding or redaction events change what a replay can return).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md)
- Source: [QueryController](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/QueryController.java), [WalletQueryService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletQueryService.java), [WalletState](../../apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletState.java), [crud LedgerController](../../apps/crud/src/main/java/com/senior/coinledger/crud/web/LedgerController.java)
- Known limitations: 17 section 8 [item 6](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md), [item 25](../17-VERIFICATION.md)
