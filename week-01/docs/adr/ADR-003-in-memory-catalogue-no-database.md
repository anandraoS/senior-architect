# ADR-003: In-memory catalogue generated at start-up, no database

## Status

- Decision status: ACCEPTED for Week 01.
- Evidence status: GENERATED / NOT EXECUTED. Memory figures are ESTIMATES derived from object-layout reasoning, not measurements.
- Decided: 2026-12-07 (generation date).
- Related: [ADR-004](ADR-004-immutable-snapshot-copy-on-write.md), [ADR-005](ADR-005-inverted-index-vs-linear-scan.md), [ADR-013](ADR-013-no-containers-in-week-01.md).

## Context

### Business context

The catalogue holds 10,000 fictional books and 100 customers (specification fixture). An administrator imports additional books from CSV. The commercial question the lab asks is not "how do we store books" but "what does the JVM do when a service holds a working set in memory and serves many readers": allocation, GC, cache growth, CPU in application code. Persistence is explicitly out of scope for Week 01; Weeks 03, 13, 14 and 21 own databases.

### Functional requirements

- Deterministic fixture: every field is a pure function of the book index (`SyntheticData`, no randomness), so two machines hold byte-identical data.
- Search, lookup by id, recommendations, CSV import with validation and duplicate-SKU rejection.
- Imported books become visible atomically and searchable immediately.

### Non-functional requirements

- No I/O in the request path, so CPU and GC effects are not masked by disk or network latency.
- Start-up in seconds with nothing else running; works offline after the first Maven download.
- Bounded memory: hard ceilings `CatalogStore.MAX_BOOKS = 200,000` and 10,000 customers; import limited to 50,000 rows and 5 MiB.
- Reset to a known state by restarting the process.

### Constraints

- No containers and nothing installed beyond the JDK and Maven (ADR-013, generate-do-not-install rule).
- Single JVM, single node, loopback only.
- The data model has no schema; the in-memory shape is the `Book` record plus derived structures inside `CatalogSnapshot` (list in id order, id map, SKU set, inverted index).

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. In-memory immutable snapshot built from `SyntheticData` at start-up | Yes (chosen) | Zero I/O, deterministic, trivially resettable, makes JVM behaviour the dominant signal. |
| B. Embedded relational database (H2, SQLite, HSQLDB) | Yes | Rejected: adds JDBC, a connection pool and query planning to every profile; the specification forbids using H2 as a stand-in for PostgreSQL semantics later, so introducing it now sets a bad precedent; no learning value for GC and CPU labs. |
| C. PostgreSQL container | Yes | Rejected for Week 01: requires containers (ADR-013), introduces network and disk latency, moves the bottleneck out of the JVM. Used from Week 02 onward. |
| D. Persisted file (CSV or serialized snapshot loaded at start) | Yes | Rejected: durability is a requirement the lab does not have, and file formats add validation and migration questions that belong to Week 21. Import remains replayable from the CSV that produced it. |
| E. Embedded key-value store (MapDB, RocksDB) | Yes | Rejected: native or off-heap storage hides the heap behaviour the lab is designed to expose. |

## Decision

Hold the catalogue entirely on the Java heap as an immutable `CatalogSnapshot`, created in the `CatalogStore` constructor from `SyntheticData.books(seedBooks)` and replaced on import (ADR-004). There is no database, no schema and no persistence. A restart returns the service to the seed fixture; imports are lost by design and must be replayed from their CSV source.

## Consequences

### Benefits

- Request handlers are pure CPU and allocation work, which is exactly what S01-04, S01-02 and S01-06 need.
- Determinism makes tests and scenario assertions exact (for example S01-10 expects `totalBooks=10004`).
- No operational dependencies: start, stop, reset are process operations.

### Costs

- No durability: an import is visible only until the process stops (RPO equals "everything since the last start"; see [19-CAPACITY-PLANNING.md](../19-CAPACITY-PLANNING.md) section 9).
- Memory scales with catalogue size: ESTIMATE about 4 MiB for 10,000 books and about 80 MiB at the 200,000 ceiling, transiently doubled while an import builds the next snapshot (ESTIMATE; measure with `jcmd GC.class_histogram`).
- Horizontal scaling duplicates the data in every replica and requires every import to reach every replica.

### Risks

- A hostile or mistaken large import approaches heap limits: mitigated by the row, byte and catalogue ceilings, but not eliminated at small `-Xmx` values.
- Learners may mistake the shortcut for a production pattern. The documents state plainly that it is not.

### Failure modes

- Import accepted, process restarts: the books disappear; no error is raised anywhere (silent data loss relative to the operator's expectation). Rehearsed as the rollback in the migration drill of [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 11.
- `OutOfMemoryError` during an import at a very small heap: the old snapshot stays published (the volatile write never happens), but the process may be unhealthy.

### Operational burden

Very low in the lab. In a real deployment the burden would be import replay, replica fan-out and heap sizing, which is why the decision is scoped to Week 01.

## Reversibility and migration trigger

- Reversibility: MEDIUM. The only consumers of the data are `CatalogStore`, the search engines and `RecommendationService`, all of which read `CatalogSnapshot`. A database-backed store can keep `CatalogSnapshot` as a read-through cache and swap its construction source.
- Migration triggers (any one): a requirement for durability or an RPO smaller than "last start"; more than one replica needing the same catalogue; catalogue growth beyond about 100,000 books with frequent small updates (full-rebuild cost, see ADR-004); an audit requirement for imports.
- Evolution path: [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 5 (path M-E) and the scaling stages in [19-CAPACITY-PLANNING.md](../19-CAPACITY-PLANNING.md) section 8. Database variants are compared in Weeks 03 and 13.

## Evidence or pending experiment

- Tests: `SyntheticDataTest` (7 tests: determinism and field ranges), `CsvImporterTest` (15 tests), `BookNestApiTest` (import visibility). All PREDICTED to pass, not run.
- Scenarios: S01-10 (import validation, idempotency, access control) and the rollback-by-restart step of the migration drill.
- Pending experiment: heap histogram of one snapshot before and after an import, to replace the ESTIMATE above (record in [11-PERFORMANCE.md](../11-PERFORMANCE.md) section 12). Not generated as a script; the command is `jcmd PID GC.class_histogram`.
