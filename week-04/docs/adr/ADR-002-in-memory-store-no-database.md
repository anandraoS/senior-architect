# ADR-002: In-memory state with a deterministic fixture and no database

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. The concurrency tests of `TrackingService` and the restart behaviour (S04-12) are PREDICTED to pass, not run. Limits: 17 section 8 items 1, 10 and 22 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md), [ADR-006](ADR-006-keyset-cursor-pagination.md), [ADR-014](ADR-014-idempotent-courier-events-by-event-id.md), [ADR-016](ADR-016-multi-module-maven-and-script-driven-runtime-modes.md).

## Context

### Business context

The business story of Week 04 is the network path of a tracking request, not storage. Week 03 already taught a real PostgreSQL; here a database would add a pool, a schema and a container that hide the effects the week wants to show (connection reuse, TLS, deadlines, thread models). The service still needs believable data: 100 parcels with histories, one parcel with 45 events so that pagination has three pages, and a way to append courier events.

### Functional requirements

- Deterministic fixture created at construction and by `reset()`: parcels `PP-000001..PP-000100`, statuses 1-30 CREATED, 31-70 IN_TRANSIT, 71-100 DELIVERED, 383 events (30 + 203 + 150), `PP-000050` with 45 events ([Fixture.java](../../backend/core/src/main/java/com/senior/parcelpath/core/service/Fixture.java)).
- Thread-safe appends with strictly increasing `seq` and consistent reads (status, event count and last event belong together).
- A restart re-creates the fixture and forgets every courier event; `POST /lab/reset` (lab mode) does the same without a restart.

### Non-functional requirements

- No installation, no Docker, no external service (offline-capable lab).
- Reads must not block each other across parcels; no global lock.
- Every timestamp is a UTC ISO-8601 string with seconds; the fixture uses fixed times, new events use the injected `Clock` truncated to seconds.

### Constraints

- Multiple instances, durability and cross-process consistency are explicitly out of scope (17 section 8 item 1).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. In-memory state: one `ParcelState` per parcel guarded by its own `ReentrantLock`, the array swapped atomically on `reset()` (chosen) | Yes | Zero setup, deterministic, lets the lab isolate the network effects; per-parcel lock keeps unrelated parcels independent. |
| B. One global lock or `synchronized` service | Yes | Simpler; every ETA-adjacent read would queue behind every append and a slow reader would show a lock artefact in the thread-model comparison. |
| C. `ConcurrentHashMap` plus copy-on-write lists | Yes | Lock-free reads; snapshot consistency between status, count and last event needs extra versioning for little teaching value. |
| D. Embedded database (H2, SQLite) | Yes | Persistence and SQL for free; adds a pool, a driver and SQL dialect differences that are Week 02 and 03 topics. |
| E. Real PostgreSQL | Yes | The production answer and already built in Week 03; needs Docker, which this week deliberately does not use. |
| F. Event-sourced log on disk | Yes | A good Week 08 or later topic; file handling is noise here. |

Selection criteria, in order: (1) no infrastructure besides the JVM, (2) deterministic data for exact assertions, (3) correct under concurrent appends, (4) the limitation is written down.

## Decision

Option A.

- [TrackingService](../../backend/core/src/main/java/com/senior/parcelpath/core/service/TrackingService.java) keeps `private volatile ParcelState[] states`; `reset()` builds a fresh array and publishes it through the volatile field, so calls already running continue on the old states and new calls see the new fixture.
- `ParcelState` owns a `ReentrantLock`; `snapshot()`, `slice()` and `append()` take it. `append()` does the idempotency check, the transition check and the append as one atomic step and takes the timestamp under the lock so that `seq` order and time order agree (ADR-014).
- `list()` reads each parcel snapshot separately (no global snapshot): a list page is consistent per parcel, not across parcels, which is acceptable because parcel ids never change (17 section 8 item 10).
- `parcelCount()` and `eventCount()` back `POST /lab/reset` (`{"status":"reset","parcels":100,"events":383}`).
- The lab-only reset is the only way to restore the fixture without a restart; `scripts/seed.sh` calls it when lab mode is on and otherwise explains that a restart does it.

## Rejected alternatives and reasons

- B: a global lock would couple unrelated requests and add noise to S04-10.
- C: no extra teaching value, more code to prove consistent.
- D and E: persistence belongs to Weeks 02 and 03; this week must run with only the JVM.
- F: a later topic.

## Consequences

### Positive

- Exact, repeatable assertions: counts 30/40/30, 383 events, 45 events on `PP-000050` pages of 20, 20 and 5.
- Startup in seconds, no cleanup between scenarios beyond `/lab/reset` or a restart.
- The restart behaviour is itself a lesson: S04-12 asserts that an event added before a restart is gone.

### Negative

- No durability: a restart loses courier events (item 1). No multi-instance story: two instances would diverge.
- `HttpContractSuite` assumes a fresh fixture and fails after other writes unless `/lab/reset` or a restart came first (item 22).
- Memory is bounded only by the number of events posted; there is no cap per parcel (a 16384-byte body limit bounds one request, not the total).

## Risks and failure modes

- A new method that touches `events` without the lock breaks the consistency guarantee; `concurrentAppendsGiveContiguousUniqueSequenceNumbers` and `concurrentPostsOfTheSameEventIdAppendExactlyOnce` guard the two write paths.
- `reset()` during traffic is safe for memory visibility but a client may see a history change between pages (the cursor then refers to a shorter or different list); acceptable for a lab reset.
- Someone treats the in-memory fixture as the reference design for production: the production answer is a durable store with unguessable tracking numbers and rate limits (items 1 and 2).

## Operational burden

None beyond restarting: `bash scripts/start.sh` re-creates the fixture; `bash scripts/seed.sh` does it in lab mode without a restart.

## Reversibility

HIGH: `TrackingService` is the only place that touches the state, behind plain method signatures; replacing the internals with a repository does not change the controllers, the gRPC service or the tests of the HTTP contract.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `FixtureTest` (11, including `hasThreeHundredEightyThreeEventsSplitThirtyTwoHundredThreeOneHundredFifty`, `buildIsDeterministic`), `TrackingServiceTest` (`resetRestoresTheFixtureAndForgetsEventIds`, `concurrentAppendsGiveContiguousUniqueSequenceNumbers`, `concurrentPostsOfTheSameEventIdAppendExactlyOnce`, `anEventAppendedBetweenPagesIsNeitherDuplicatedNorSkipped`), `RequestStatsTest.theFixtureResetRestoresTheOriginalState`.
- Scenarios: S04-12 (application restart re-creates the fixture), S04-04 (uses reset), S04-03 (append between pages).
- No measurement of memory or lock contention exists; none is claimed.

## Migration trigger

Reconsider if: the lab needs persistence across restarts (move to the Week 03 pattern); a scenario needs two instances (then state must be external); a later week needs history larger than memory allows; contention on one parcel becomes the subject of a scenario (a hot-parcel exercise would add a per-parcel write rate limit).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-01 datastore), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 22](../17-VERIFICATION.md)
