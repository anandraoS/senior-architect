# ADR-004: Immutable catalogue snapshot published through one volatile reference (copy-on-write)

## Status

- Decision status: ACCEPTED for Week 01.
- Evidence status: GENERATED / NOT EXECUTED. No concurrency test exercises a read during an import; that is a pending experiment (see Evidence).
- Decided: 2026-12-07 (generation date).
- Related: [ADR-003](ADR-003-in-memory-catalogue-no-database.md), [ADR-005](ADR-005-inverted-index-vs-linear-scan.md), [ADR-006](ADR-006-bounded-lru-cache-with-leaky-baseline.md).

## Context

### Business context

Customers search continuously; an administrator imports a catalogue file occasionally (a few times a day at most). A customer must never see a half-applied import, and a read must never wait for an import. Concurrency is also a Week 01 teaching topic: the Java Memory Model's safe publication through `volatile`, and the contrast with lock contention shown in S01-05.

### Functional requirements

- Readers obtain a complete, internally consistent view (books in id order, id map, SKU set, inverted index, next id) in one step.
- Import appends accepted rows, assigns ids from the snapshot's `nextId`, rejects duplicate SKUs (so re-sending the same file is harmless), and increments the catalogue version only when at least one row was accepted.
- Recommendation cache keys include the catalogue version so a stale list cannot be served after an import.

### Non-functional requirements

- Reads are lock-free and never block on writers (target: p99 read latency independent of import activity; UNVERIFIED).
- Writers are serialised and cannot lose each other's updates.
- Correctness by construction (immutability) rather than by test luck.

### Constraints

- All data lives on the heap (ADR-003); there is no database to provide transactions.
- Single JVM. Catalogue ceiling 200,000 books, import at most 50,000 rows per request.
- Java 21 memory model semantics (ADR-001).

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Immutable `CatalogSnapshot`, one `volatile` reference in `CatalogStore`, writers `synchronized`, whole snapshot rebuilt per import | Yes (chosen) | Safe publication through the volatile happens-before edge; readers never lock; atomic visibility of an import; trivially explainable. |
| B. Mutable `ConcurrentHashMap` and index updated in place | Yes | Rejected: a multi-structure update (list, id map, SKU set, index, version) is not atomic; a reader could see a book in the id map but not in the index, which breaks the "identical results for both engines" requirement. |
| C. `ReentrantReadWriteLock` around mutable structures | Yes | Rejected: readers would contend on the read lock counter and would block while an import holds the write lock for the whole rebuild; a poor model for the "read never waits" requirement. |
| D. `StampedLock` optimistic reads | Yes | Rejected: more intricate retry logic for no gain at this scale; harder to reason about for a learner. |
| E. Persistent (structure-sharing) collections | Yes | Rejected: third-party dependency; structural sharing hides the very copying cost the lab wants to expose. |
| F. `synchronized` on every read and write | Yes | Rejected: readers would serialise; a deliberately bad design of the kind S01-05 demonstrates. |

## Decision

`CatalogStore` holds `private volatile CatalogSnapshot snapshot`. `snapshot()` is a single volatile read. `importCsv(String)` is `synchronized`: it parses against the current snapshot, builds a complete new `CatalogSnapshot(version + 1, all books)` (new list, id map, SKU set and inverted index) and publishes it with one volatile write. Book instances are shared between old and new snapshots; derived structures are rebuilt. Readers that already hold the old snapshot finish on it. Recommendation cache keys embed `snapshot.version()`.

## Consequences

### Benefits

- Lock-free reads; no torn view across structures; no `ConcurrentModificationException` class of bug.
- An import is atomic from the reader's point of view.
- Version number gives cheap cache invalidation and a reconciliation handle (the `catalogVersion` field of `GET /books`).

### Costs

- Every import costs O(N) time and allocates a new index even for one new book (ESTIMATE: tens of milliseconds at 10,000 books, below one second at 200,000; UNVERIFIED).
- Transient memory is roughly two snapshots' derived structures plus the parsed CSV (ESTIMATE, see [19-CAPACITY-PLANNING.md](../19-CAPACITY-PLANNING.md) section 6.2).
- Imports are serialised on the store monitor; two simultaneous imports run one after the other.

### Risks

- A second contributor may add a mutable field to `CatalogSnapshot` and silently break the safe-publication guarantee. The class is `final` with private final fields and unmodifiable views, but no automated test enforces immutability (pending; see [10-TESTING.md](../10-TESTING.md)).
- Old-version cache entries are not purged on import; with the bounded cache they age out, with the leaky baseline they stay forever.

### Failure modes

- `OutOfMemoryError` while building the next snapshot: the volatile write never happens, so readers keep the old snapshot; the process may still be degraded.
- Import larger than the ceiling: rejected with `IllegalArgumentException`, surfaced as HTTP 400 `invalid_csv`; the published snapshot is unchanged.
- Lost import on restart (ADR-003).

### Operational burden

Low. The only operational signal is import duration and the `catalogVersion` field. Import should be scheduled away from peak because it allocates in bulk.

## Reversibility and migration trigger

- Reversibility: HIGH. Consumers depend on `snapshot()` and the `CatalogSnapshot` accessors only.
- Migration triggers: import frequency high enough that O(N) rebuild cost dominates (rule of thumb: import time multiplied by imports per hour exceeding about 5 percent of wall time, ASSUMPTION); incremental updates of single books; catalogue beyond the heap's comfort; a requirement for multi-replica consistency. Candidate replacement: incremental index (Lucene-style segments) or a database with read replicas (Weeks 13 and 14).
- Path details: [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 5 (paths M-C and M-E).

## Evidence or pending experiment

- Existing: `BookNestApiTest` (an imported book is searchable after import), `CsvImporterTest` (15 tests on parsing and validation), scenario S01-10 (idempotent re-import, `totalBooks` stays 10004). PREDICTED to pass; not run.
- Pending experiment E-004: read availability during an import. Runnable form is the migration drill M-01 in [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 11: a closed-model read load runs while `scripts/seed.sh --import` publishes version 2; expected zero errors and unchanged status codes (PREDICTED).
- Pending test: a dedicated concurrency test (reader threads versus an import) is not among the 68 tests; listed as a pending test in [10-TESTING.md](../10-TESTING.md).
