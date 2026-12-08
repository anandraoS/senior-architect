# 11 - Performance

Status: GENERATED / NOT EXECUTED. Nothing in this document was measured: no application was built, started or timed, no test was run, no request was sent, no database was started. Every number is labelled PREDICTED (a direction or an order of magnitude derived from reading the code), ILLUSTRATIVE (arithmetic with invented inputs, to teach a formula), ESTIMATE, ASSUMPTION or UNVERIFIED. Every result table is BLANK on purpose: fill it only from a run on your own Mac, together with the machine notes of the last section. Commands that depend on macOS, Maven resolution, build-helper-maven-plugin, the PostgreSQL driver, Docker, or the behaviour of Spring Boot 4.0.0, Spring 7, Tomcat 11 and Jackson 3 are marked "verify on the Mac". No sentence here claims that event sourcing is faster, slower, simpler or better than the CRUD ledger, and none claims a throughput or latency difference between the two applications: the event-sourced app does MORE WORK PER COMMAND (an event append, plus an asynchronous projection into the read model, plus a replay of the stream tail to decide), and this document states that as a PREDICTED direction with the reasoning, the criterion, the result that would contradict it, and a blank table.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md) (S08-04, S08-05, S08-06, S08-07, S08-08, S08-10, S08-11), [10-TESTING.md](10-TESTING.md), [12-SECURITY.md](12-SECURITY.md), [17-VERIFICATION.md](17-VERIFICATION.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [06a-SOURCE-LISTING-MAIN.md](06a-SOURCE-LISTING-MAIN.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md](adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [adr/ADR-006-pull-based-projector-with-checkpoint.md](adr/ADR-006-pull-based-projector-with-checkpoint.md), [adr/ADR-008-projection-rebuild-and-reconciliation.md](adr/ADR-008-projection-rebuild-and-reconciliation.md), [adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), [adr/ADR-016-when-not-to-use-event-sourcing.md](adr/ADR-016-when-not-to-use-event-sourcing.md). Known defects are cited only as "17 section 8 item N".

## 1. Purpose and what is deliberately not claimed

Week 08 builds the SAME loyalty wallet twice behind ONE HTTP contract: an EVENT-SOURCED, CQRS application (`apps/eventsourced`, port 20801; immutable events with a per-member aggregate version are the source of truth, a pull-based projector builds the read model, snapshots shorten the replay, old schemas are upcast on read) and a deliberately flawed CRUD LEDGER BASELINE (`apps/crud`, port 20802; one mutable balance and one mutable transaction list per member). The event-sourced app runs on an in-memory store (default) or on PostgreSQL 16 (127.0.0.1:20805, storage mode `jdbc`). The lesson is the mechanism: what you gain (history, replay, idempotency, version checks, rebuild, time travel) and what each one costs. This document names the costs that the event-sourced structure really has, reads them from the code, and gives you a way to find out for yourself without fooling yourself.

What the experiments of this document can show:

- how long one command takes on one machine for the event-sourced app in memory, the CRUD baseline and the event-sourced app on PostgreSQL, as a sample of your own runs (section 9, P-02), without a verdict;
- how stale the read model is after a write, and how fast a backlog drains (P-04, P-05): the cost the CQRS split adds and the cost the `stale` flag makes visible;
- how the cost of loading an aggregate grows with the length of its stream, and what a snapshot interval does to it (P-06): the central cost of event sourcing;
- what time travel, reconciliation and rebuild cost, and how a rebuild stalls the projector lock (P-07, P-08);
- what contention on ONE stream does to commands (409 `version_conflict` after the bounded retry) compared with the same load spread over many members (P-09);
- on PostgreSQL: what idle polling costs the database, what the advisory lock allows, and how large the tables get (P-10, P-11);
- start-up time, resident memory and class count (P-01), and the feedback-loop cost of plain, architecture, Spring and database-gated tests (P-12);
- whether the measured direction matches the prediction written BEFORE the run.

What they cannot show, and what this document refuses to claim:

- production capacity: one Mac, one JDK, one container runtime, the load generator and the shell share one CPU and one memory (see [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), especially the section on why laptop numbers diverge from production, and [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md));
- that the event-sourced app is "faster" or "slower" than the CRUD baseline: both use the same web stack, strict JSON reading (each with its own copy of the helper) and error mapping; the event-sourced app does more work per command by construction, but whether that is visible next to HTTP handling is exactly what P-02 measures, and "visible" is not "better" or "worse" without a stated criterion;
- any percentile of a few dozen samples: the lab prints no histogram, and `curl -w` prints one number per request;
- anything about Spring Boot 4.0.0, Tomcat 11, Jackson 3, the PostgreSQL driver, HikariCP or PostgreSQL 16 behaviour that was not run (checks C-01 to C-20 of [17-VERIFICATION.md](17-VERIFICATION.md); the ones that matter here are C-03, C-04, C-06, C-09, C-11, C-12, C-14, C-15 and C-19);
- anything about a production event store (partitioned tables, a dedicated event database, a message broker, change-data-capture): the projector here POLLS (17 section 8 item 4) and the jdbc append takes one advisory lock for ALL members (17 section 8 item 3); both are deliberate lab simplifications;
- anything about the volume of a real loyalty programme: the lab is one operator, a handful of members and a few thousand events.

Tests ([10-TESTING.md](10-TESTING.md)) never assert throughput or latency. The only timing-flavoured assertions are bounds that prove a mechanism: `LedgerContract.awaitProjection` polls `/balance` for at most 5 seconds in 25 ms steps (a failed wait is a test failure that prints the last body), and the worker tests wait for "the loop ran again" through an iteration hook instead of sleeping. This document is the only place where numbers are meant to be read, and only after they exist.

## 2. What is and is not measured

| Quantity | Measured by the lab? | Where | Note |
|---|---|---|---|
| Correctness under parallel load: parallel redeems never overdraw, versions are contiguous, one winner per expected version, one stored event per duplicated command | yes (pass or fail) | scenario S08-04 (22 assertions per its header, see [09-SCENARIOS.md](09-SCENARIOS.md)), S08-10 on PostgreSQL (51), `EventSourcingContract` (`parallelRedeemsWithoutExpectedVersionKeepTheInvariantAndContiguousVersionsInTheStore`, `parallelDuplicateCommandsAppendExactlyOneEvent`, `parallelWritersWithTheSameExpectedVersionLetExactlyOneWin`) | asserts outcomes, prints no timing |
| Projection catch-up | yes (pass or fail, bounded wait) | S08-05, `LedgerContract.awaitProjection` (5 s bound) | proves it catches up, not how fast |
| Lag in events | yes, as a number | `GET /lab/projection/status`: `lagEvents` = `headPosition - checkpoint`, never below 0 | an instantaneous value, not a history |
| Staleness of one read | yes, as a flag | `GET /balance` and `GET /history`: `asOfVersion`, `headVersion`, `stale` | per member, per read |
| Wall time of one request | by you | `curl -s -o /dev/null -w '%{http_code} %{time_total}\n' ...` (verify on the Mac: `time_total` includes connection set-up on a fresh connection) | the applications keep no latency recorder; `management.endpoints.web.exposure.include=health` exposes no metrics endpoint |
| Wall time of a burst | by you | the shell `time` builtin around `xargs -P` (section 9, P-09) | closed burst of a fixed size, not a rate |
| Time of one projector pass | by you | `time_total` of `POST /lab/projection/step?max=N` in `--projection manual` mode (P-05) | the numbers in the body are for that pass only |
| Start-up time | by you | the Spring line `Started CoinLedgerApplication in N seconds` in `.run/eventsourced.log` after `start.sh`, and the wait of `start.sh` itself (at most 60 s until `/actuator/health` is UP) | log wording UNVERIFIED for Boot 4 (verify on the Mac) |
| Resident memory | by you | `ps -o rss= -p "$(cat .run/eventsourced.pid)"` (kilobytes on macOS; verify on the Mac) | the pid file is written by `start.sh`; heap is `-Xmx256m` unless `--heap` or `CL_HEAP` says otherwise |
| Table sizes | by you | `pg_total_relation_size` through `docker exec` into the database container (P-11) | jdbc mode only |
| Lines of main code per app | yes (static text scan) | `bash scripts/run-scenario.sh S08-11` (`wc -l` of the main sources) | a PREDICTED direction only, not a performance figure |
| Test counts and run time | counts: yes; time: by you | `bash scripts/test.sh all` prints `tests_run`, `failures`, `errors`, `skipped` per app; the time is the shell `time` of that command | 30 PostgreSQL-gated tests count as skipped without the database |
| Throughput, p50, p95, p99 | NO | no load generator with a percentile report ships in this week | any rate you compute from section 9 is a closed burst driven by `curl`, not capacity |
| CPU profile, allocation profile, GC pauses | NO (by you, with care) | none shipped | a JFR file or a heap dump of a JVM in jdbc mode contains its environment, which holds the database password (section 11) |
| Behaviour over hours, memory growth | NO (a short growth probe: P-11) | | events, snapshots and read-model rows are never evicted; only `/lab/events` is capped at the last 1000 |
| Cost of one lock acquisition, one JSON parse, one SQL statement | NO | no JMH | section 5 gives ESTIMATE values by reading the code |

What the lab can therefore answer: "what does each event-sourcing mechanism cost, how does the cost grow, and where does the structure add a failure mode". What it cannot answer: "how many commands per second can it take".

## 3. Workload assumptions

| ID | Assumption | Value | Where it comes from |
|---|---|---|---|
| A-01 | Data set | members `M1`, `M2`, ... matching `^M[0-9]{1,6}$`; no pre-created members (the first `earn` creates the stream); points are integers 1..1000000 per command; the story is M1 earns 100 (`c-0001`) then redeems 30 (`c-0002`): `EV-000001` version 1, `EV-000002` version 2, balance 70 | brief section 1; `WalletRules` |
| A-02 | Standard command | `POST /api/v1/members/{id}/earn` with body `{"commandId":"...","points":1}`; each command makes one event (about 40 bytes of JSON payload: `{"points":1,"reason":"UNSPECIFIED"}`), and, once projected, one history row and one wallet-row update | `WalletCommandHandler`, `ProjectionService.applyLocked` |
| A-03 | Work per command (read from the code) | LOAD the aggregate (version, optional snapshot, tail events: `WalletQueryService.currentState`); LOOK UP the command id (`findByCommand`); DECIDE (pure); APPEND (`EventStore.append`); after the append maybe SNAPSHOT (`version % snapshotEvery == 0`); then PROJECT asynchronously (one history row, one wallet update, one checkpoint move per pass); the reply parses the stored payload again (`CommandController.respond`) | `WalletCommandHandler.handle`, `CommandController` |
| A-04 | Work per command in the CRUD baseline | one `synchronized` block per member: check, in-place balance update, append one `TransactionRecord`; no lookup, no replay, no projection, no second copy | `LedgerService`, `MemberAccount` (brief section 5) |
| A-05 | Read paths | `/wallet`: replay (snapshot plus tail), O(tail); `/balance`: one wallet-row read plus one `currentVersion`; `/history`: ALL history rows of the member, no pagination, O(entries); `/members`: every member id; `/lab/events`: the last 1000 events | `QueryController`, `LabController` |
| A-06 | Snapshot interval | `coinledger.snapshot.every` default 5 (0 turns snapshots off, range 0..1000); `start.sh --snapshot-every N` | `application.properties`, `StartupChecks` |
| A-07 | Projector | `auto` mode: one daemon thread `coinledger-projection`; loop: if not paused run one pass of at most `batch` events (default 100), then ALWAYS sleep `poll-ms` (default 100, range 10..5000), even when more events are waiting; `manual` mode: no thread, only `POST /lab/projection/step` projects. `start.sh` exposes `--projection` and `--snapshot-every` only; `poll-ms` and `batch` can be changed only by starting the jar directly with `--coinledger.projection.poll-ms=N` (memory mode; never put a secret on that command line) | `ProjectionWorker.loop`, `ProjectionService.step`, `start.sh` |
| A-08 | Request threads | the Spring Boot default embedded Tomcat pool: ASSUMED 200 platform threads; no property of `application.properties` sets a `server.tomcat.*` or virtual-thread value (UNVERIFIED for Boot 4 and Tomcat 11: verify on the Mac) | `application.properties` |
| A-09 | Heap | `-Xmx256m` unless `--heap` or `CL_HEAP` (the only key of `env.example`) says otherwise | `scripts/start.sh`, `env.example` |
| A-10 | PostgreSQL | postgres:16 in a container with `mem_limit` 512m and `shm_size` 128m, published on 127.0.0.1:20805 only; one pool of at most 10 connections with `connectionTimeout` 3000 ms; the append takes `pg_advisory_xact_lock(8008)`; Docker Desktop on the Mac runs the container in a Linux virtual machine, so disk and `fsync` behaviour is not the behaviour of a server (UNVERIFIED) | `compose.yaml`, `JdbcWiring`, `JdbcEventStore` |
| A-11 | Host | one Apple-silicon Mac (assumed M1 class, 16 GB), power connected, nothing else heavy running | ASSUMPTION; record the real one in section 14 |
| A-12 | Network | loopback only (127.0.0.1), cleartext HTTP, no proxy, `curl` opens a new connection per request | scripts, `StartupChecks` |
| A-13 | Per-statement cost on PostgreSQL | ASSUMED 0.2 to 0.5 ms for a small indexed statement over loopback from a warm pooled connection; ASSUMED 1 to 5 ms for a commit that waits for a flush inside Docker on a Mac | ASSUMPTION; only P-02 (configuration C), P-05 and P-10 can replace it |

The application code does little CPU work per command: one strict JSON parse of a body under 1 KiB, a few small record copies, one JSON parse of a stored payload per replayed event, one JSON write. Any time you see in memory mode is almost entirely HTTP parsing, JSON and the framework's request handling; in jdbc mode the SQL round trips and the commit join them.

## 4. Why the two applications are not a throughput comparison

The event-sourced app and the CRUD baseline answer the same HTTP contract with different internals; they are not two algorithms for one job. What is identical, read from the code, and therefore cannot explain a speed difference:

| Shared element | Evidence |
|---|---|
| the web stack: Spring MVC on embedded Tomcat, the body read by hand (at most 16 KiB, one extra byte read to detect an excess), media type checked by hand, parsed by one strict Jackson 3 mapper into a tree, the reply written as a pre-built JSON `String` | `CommandController.parse`, `ApiJson.readBody`, `ApiJson.parseObject`, `ApiJson.write` (event-sourced); the baseline's own `web.ApiJson` copy |
| the validation order of the contract and the pure rules (points range, member, balance) | `WalletRules`, `WalletCommandHandler.handle`; `LedgerService` |
| the error mapping to the three-field body and the generic 500 | `ApiExceptionHandler` in both apps |
| the JVM, the default heap, the port rule | `scripts/start.sh`, the two `application.properties` files |

A throughput claim about a style needs a mechanism: something the style changes that sits on the critical path. Here there IS one, and it is stated plainly: the event-sourced app does more work per command. Read from the code:

| Step of one `earn` (member already has events) | Event-sourced, memory | Event-sourced, jdbc | CRUD baseline |
|---|---|---|---|
| load the aggregate | `currentVersion`, snapshot lookup, `loadStream` of the tail, one JSON decode per tail event, a fold | 3 statements (`MAX(version)`, snapshot by member, tail by `(member_id, version)`) plus one decode per tail event | the balance field of `MemberAccount` |
| look up the command id | one map lookup under the store lock | 1 statement | none (the flaw: no idempotency) |
| decide | pure, microseconds | same | compare and add |
| append | one lock, a list add and three map puts | ONE transaction: advisory lock, command lookup, version lookup, `nextval`, `INSERT` (5 statements) and one commit | the in-place update |
| maybe snapshot (every N-th version) | a map put | 1 statement | none |
| reply | one JSON decode of the stored payload, one JSON write | same | one JSON write |
| project later (asynchronous, not on the request thread) | one history row, one wallet update, a checkpoint move per pass, under the projector lock | per event: 2 reads, then ONE transaction with 2 `INSERT` statements and one commit; per pass: 3 reads, plus 1 checkpoint write when events were delivered | none: the balance is already the answer |

ILLUSTRATIVE statement count for one `earn` on PostgreSQL with a non-empty stream: 3 (load) + 1 (command lookup) + 5 (append, one commit) = 9 statements on the request path, plus on the projector thread 4 statements and one commit per event, so about 13 statements and 2 commits per command end to end (the first command of a member skips the snapshot and tail reads: 7 plus the projection). The CRUD baseline has no database at all, so a comparison of "event-sourced on PostgreSQL" with "CRUD in memory" would compare a database with a hash map, not two styles; the fair pairs are (event-sourced, memory) with (CRUD, memory) and (event-sourced, memory) with (event-sourced, jdbc).

PREDICTED (reasoning, not a measurement): in memory mode both applications answer a command in a time set by Tomcat, `curl` and JSON (ESTIMATE: 1 to 5 ms per request on loopback with a new connection each time); the extra event-sourcing work is tens of microseconds, below the run-to-run noise, so no difference beyond noise is predicted between (event-sourced, memory) and (CRUD, memory) for a short stream. In jdbc mode the request path gains about 9 statements and one commit (ASSUMPTION A-13: roughly 3 to 8 ms), a visible step against memory mode. For a LONG stream with snapshots off the event-sourced command time grows with the stream length (section 5.2), which the CRUD baseline never does. Would be wrong when: (event-sourced, memory) is consistently slower than (CRUD, memory) by more than the spread of repeated runs for a short stream (look for a configuration or logging difference first, then for a lock held longer than section 5.1 says), or when the jdbc step is below one millisecond (the statements are cheaper than A-13) or above tens of milliseconds (the commit or the Docker disk dominates: a property of the laptop, not of the design). A difference smaller than the spread of your own repeated runs is noise.

## 5. The real costs of the event-sourced structure

Each subsection says what the cost is, reads it from the code, gives an ESTIMATE or an ILLUSTRATIVE calculation, and says when the estimate is wrong. None of these is a verdict on the style: they are the price list, and ADR-016 says when the price is not worth paying.

### 5.1 Append: where the locks are, read from the code

```mermaid
flowchart TD
  A["HTTP request thread (Tomcat, ASSUMED pool of 200)"] --> B["Parse and shape-check the body: no lock"]
  B --> C["WalletCommandHandler.handle: points range, load state (snapshot plus tail), command lookup, decide: no store lock held between steps"]
  C --> D["EventStore.append(member, expectedVersion = loaded version): THE serialisation point"]
  D --> E["memory: one monitor over the whole store; jdbc: pg_advisory_xact_lock(8008) inside ONE transaction, then unique constraints"]
  E --> F["Appended / Duplicate / Conflict"]
  F --> G["Appended: maybeSnapshot (every N-th version), reply 201"]
  F --> H["Conflict: reload and decide again, up to 3 attempts in total without expectedVersion; with expectedVersion: 409 at once"]
  E -.-> I["Projector thread (daemon, SIMULATED consumer in the same JVM): readAfter(checkpoint), per event one read-model transaction, then the checkpoint, all under the ONE projector lock"]
```

Facts read from `InMemoryEventStore`, `JdbcEventStore`, `WalletCommandHandler` and `ProjectionService`:

- The memory store has ONE monitor for every operation (`append`, `loadStream`, `readAfter`, `currentVersion`, ...). `append` checks the duplicate command first, then the version, then adds to four structures; the hold time is a few map operations. Readers wait for writers and the reverse, for microseconds.
- The jdbc `append` runs in ONE transaction that first takes `pg_advisory_xact_lock(8008)`: every appender of every member queues on the same lock (17 section 8 item 3). That is correct and simple (it makes the order of commits equal the order of positions, so a polling projector cannot skip a late commit) and it is a throughput ceiling: the whole system appends one event at a time. The unique constraints `(member_id, version)` and `(member_id, command_id)` remain the authoritative guards if the lock were removed (ADR-012).
- Between "load state" and "append" no lock is held: two requests for the same member can both decide on version 5, and the store lets exactly one of them append version 6. That is optimistic concurrency, and its cost is the re-load of the loser (section 5.6).
- The projector takes its own `ReentrantLock` for `step`, `deliver`, `rebuild`, `status` and `resetAll`. Commands never take it. `GET /balance`, `/history` and `/wallet` never take it. A rebuild therefore pauses projection and the lab status call, not commands or reads (17 section 8 item 12).

Little's law with one server (the append lock): the ceiling for appends per second is 1 / W, where W is the time the lock is held per event. All W values are ASSUMPTIONS or ESTIMATES chosen to make the proportions visible.

| Case (ILLUSTRATIVE) | W (append hold per event) | Ceiling from the lock alone (1 / W) | Reading |
|---|---|---|---|
| memory | ASSUMED 2 to 20 microseconds (a few map operations and a small record) | about 50000 to 500000 appends per second | far above what one JVM serves over HTTP on a laptop; the monitor is not the first limit |
| jdbc, commit does not wait long | 5 statements at ASSUMED 0.3 ms plus a commit of ASSUMED 1 ms, about 2.5 ms | about 400 appends per second | the lock now sets a ceiling of the same order as an HTTP load generator |
| jdbc, slow commit (Docker disk, ASSUMED 5 ms) | about 6.5 ms | about 150 appends per second | the commit dominates, the lock multiplies it by the number of waiting writers |

PREDICTED: in memory mode the store lock does not limit the lab; in jdbc mode the advisory lock plus the commit is the first limit of the write path (a few hundred commands per second at most, ESTIMATE), long before CPU. Would be wrong when: a parallel burst in memory mode completes in about N times the sequential time of one command (the monitor is held longer than the code says: look for a slow log line or a handler that does more than read), or when the jdbc ceiling is far above the ESTIMATE (the advisory lock is not serialising: C-14 and C-15 would be the place to look).

What the lock buys in return: a deterministic order of positions, a projector that never has to look back, and a constraint story that is simple to explain. A real system pays for that with a per-stream or per-partition ordering instead of one global lock; this lab chooses the simplest correct design and documents the ceiling.

### 5.2 Loading the aggregate: replay length and the snapshot interval

`WalletQueryService.currentState` reads the head version (`currentVersion`), loads the member's single snapshot when it exists and its version is between 1 and the head, and folds the tail events on top; with no usable snapshot it replays the whole stream. The snapshot is saved AFTER an append when `version % snapshotEvery == 0`, so at the moment a command loads the stream of version v, the latest snapshot is at version `floor(v / N) * N` and the tail is `v mod N` events. `GET /wallet` costs the same load. `GET /wallet?asOfVersion=k` uses the snapshot only when its version is not above k; because there is ONE snapshot per member (it replaces itself), a time-travel read below the snapshot version replays from version 1 up to k.

| Stream length v | Events replayed per command, snapshots OFF (`every` 0) | `every` 5 (default) | `every` 1000 | `/wallet?asOfVersion=v/2` with `every` 5 and v a multiple of 10 |
|---|---|---|---|---|
| 10 | 10 | 0 | 10 | 5 (from version 1, the snapshot is at 10) |
| 100 | 100 | 0 to 4 | 100 | 50 |
| 1000 | 1000 | 0 to 4 (here 0) | 0 | 500 |
| 3000 | 3000 | 0 to 4 | 0 to 999 | 1500 |

The cost model (ESTIMATE, to be replaced by P-06): one decode of one stored event is a JSON tree parse of about 40 bytes, ASSUMED 2 to 5 microseconds in memory; in jdbc mode each tail event is also a row transferred from PostgreSQL, ASSUMED a few microseconds each inside one statement, plus the statement itself (A-13). Without snapshots the cost of ONE command grows linearly with v, and the cost of BUILDING a stream of n events grows with n squared: ILLUSTRATIVE, n = 3000 means about 3000 x 3000 / 2 = 4.5 million event decodes, 9 to 22 seconds of pure decoding in memory (ASSUMED 2 to 5 microseconds each), and several minutes in jdbc mode because those events are 4.5 million rows moved over the connection. With `every` 5 the tail is at most 4 events, so the cost is flat in v: that is what a snapshot is for.

What a snapshot costs: one extra upsert every N-th event (a write amplification of 1/N on the snapshot table, at most one row per member), one more read per load (the snapshot lookup, a miss when none exists), and a correctness risk that the replay never had: the snapshot is validated only by its version against the head, not by its balance (17 section 8 items 10 and 19); reconciliation is the check (`/lab/reconcile` replays in full and compares). Break-even, ILLUSTRATIVE: a snapshot every N events saves about (v - v mod N) event decodes per command at the price of 1/N extra writes per command; for a member with v = 100 and N = 5 that is about 100 decodes saved per command against 0.2 writes added, so snapshots pay for themselves almost at once for a long stream and are noise for a stream of three events. For this domain (a loyalty wallet whose members rarely exceed hundreds of events) the default of 5 is more aggressive than a real system would choose (ESTIMATE: tens to hundreds); it is small here so that the lab shows the interval in a handful of requests (S08-08).

PREDICTED: with `--snapshot-every 0` the time of `GET /wallet` and of one `earn` grows roughly linearly with the stream length; with `--snapshot-every 5` both stay flat; `/wallet?asOfVersion=k` grows with k at every setting because only one snapshot exists. Would be wrong when: the curve is flat with snapshots off at v = 3000 (the decode is cheaper than 1 microsecond, or the JIT hoisted it: compare v = 10 against v = 3000 after warm-up), or the curve with `every` 5 still grows (the snapshot is not used: check `GET /lab/snapshot?member=M1` and that the version printed is within 4 of the head).

### 5.3 Projection lag: the cost of the CQRS split

The read model is built by a PULL loop (ADR-006): the worker thread runs one pass, then sleeps `poll-ms` (default 100), then repeats. A write that lands just after a pass waits for the next one: the staleness window of the read model seen by a client that just wrote is about uniformly distributed over 0 to (`poll-ms` + pass time). `/balance` and `/history` expose the window as `stale` (`asOfVersion < headVersion`); `/wallet` has no window because it never reads the read model.

| Quantity | Formula | ILLUSTRATIVE value |
|---|---|---|
| mean staleness after one isolated write | `poll-ms` / 2 + pass time | 50 ms + a pass of about 1 ms in memory (ASSUMED), about 5 to 10 ms in jdbc (3 reads, 4 statements and a commit for the one event) |
| worst case staleness of an isolated write | `poll-ms` + pass time | about 100 ms in memory, 105 to 110 ms in jdbc |
| worker ceiling (events per second) | batch / (`poll-ms` + pass time), because the worker ALWAYS sleeps after a pass, also when more events wait | 100 / 0.1 s = about 1000 events per second at defaults, if a pass of 100 events takes much less than 100 ms |
| projector service rate in jdbc | 1 / (per-event cost): 4 statements and a commit per event | ASSUMED 2.2 to 4.2 ms per event, so about 240 to 450 events per second: a LOWER ceiling than the worker's batch ceiling |

The two ceilings meet in jdbc mode: the append lock allows about 150 to 400 events per second (section 5.1) and the projector can apply about 240 to 450 per second (above), so the projector is NOT automatically faster than the writer; if the writer sustains more than the projector can apply, the lag grows without bound until the load stops (a queue with utilisation above 1: section 5.4 gives the drain arithmetic). This is the honest cost of "eventually consistent": it is eventual only while the consumer keeps up.

PREDICTED: in memory mode the distribution of catch-up times measured with `curl` is dominated by the measurement itself (a `curl` process start of 5 to 15 ms and a 25 ms poll step), with a median near 50 ms plus that overhead and a maximum near 100 ms plus overhead; in jdbc mode the distribution shifts right by the per-pass cost. `lagEvents` returns to 0 after the load stops. Would be wrong when: the catch-up time does not depend on `poll-ms` (the worker is not what runs: check `GET /lab/info` for `projectionMode` `auto`, and `projectionPaused` false), or when catch-up under a steady write rate keeps growing at a rate below 1000 events per second in memory (a pass is slower than assumed, or the projector lock is contended by a rebuild or a lab call).

### 5.4 Backlog drain: when the projector falls behind

If events arrive at lambda per second and the projector applies at mu per second with lambda below mu, the lag stays near the staleness window of section 5.3. If a backlog B builds (a paused projector, a slow database, a long rebuild), the drain time is B / (mu - lambda); with lambda at or above mu it never drains. ILLUSTRATIVE (every input is an ASSUMPTION):

| Case | B | lambda | mu | Drain time | Reading |
|---|---|---|---|---|---|
| memory, defaults, backlog after a pause | 10000 events | 0 | 1000 per second (batch 100 per 100 ms) | about 10 s (100 passes of 100 ms, plus pass time) | the sleep after every pass, not the CPU, is the limit; `poll-ms` 10 would make it about 1 s |
| memory, writes continue | 10000 events | 400 per second | 1000 per second | about 17 s | |
| jdbc, backlog after a pause | 10000 events | 0 | 300 per second (ASSUMED 3.3 ms per event) | about 33 s | the per-event transaction is the limit |
| jdbc, writer faster than projector | any | 350 per second | 300 per second | never (rho = 1.17) | `lagEvents` grows by about 50 per second; `stale` stays true |
| any, `manual` mode | B | n/a | up to 1000 events per `POST /lab/projection/step?max=1000` | one call per 1000 events | nothing projects until a step runs (S08-05, S08-06) |

Utilisation of the projector: rho = lambda / mu. As with any single-server queue, the mean wait in front of the server grows sharply as rho approaches 1 (about rho / (1 - rho) times the service time for random arrivals and service times: ILLUSTRATIVE shape, not a forecast): 0.5 gives 1, 0.9 gives 9, 0.95 gives 19 service times. The lab can never reach these loads with `curl`, but a pause (`POST /lab/projection/pause`) builds a backlog on purpose, which is why P-05 measures the drain.

PREDICTED: after a pause with B events written, `time_total` of the first `/balance` read that says `stale: false` after `resume` is about B / 1000 s in memory at defaults and about B / 300 s in jdbc (ASSUMPTION A-13); `POST /lab/projection/step?max=1000` in `manual` mode applies up to 1000 events in one call whose time is the per-event cost times 1000. Would be wrong when: the drain time does not scale with B (a fixed overhead dominates), or does not respond to `poll-ms` in memory mode (the worker is not the bottleneck: look at the projector lock).

### 5.5 Rebuild, reconciliation, time travel and the unbounded reads

Three operations are O(total events) by construction, and a fourth read is O(entries):

| Operation | What it does (read from the code) | Cost shape | Locks |
|---|---|---|---|
| `POST /lab/projection/rebuild` | `ProjectionService.rebuild`: clears the read model and the checkpoint, then replays the WHOLE event store in position order in batches of `coinledger.projection.batch`, one `deliverLocked` per event | O(E) events; in memory E map operations and decodes; in jdbc per event 2 reads, then one transaction with 2 `INSERT` statements and its own commit (so O(E) commits), plus one `readAfter` per batch | holds the projector lock for the whole replay: `step`, `status`, `deliver` and `reset` wait; commands, `/wallet`, `/balance` and `/history` do not (17 section 8 item 12) |
| `GET /lab/reconcile` | `ReconciliationService.reconcile`: for EVERY member loads the wallet row, the history rows, the snapshot and the FULL stream, decodes every event and compares | O(E) decodes plus 4 reads per member; every call (17 section 8 item 13) | no projector lock; reads only |
| `GET /wallet?asOfVersion=k` | `stateAsOf`: replays from version 1 to k (or from the snapshot when its version is not above k) | O(k), O(tail) when a snapshot qualifies | none beyond the store's reads |
| `GET /history` | all history rows of the member, ordered by version, no pagination | O(entries) rows read and written as JSON | none |
| `GET /members` | every distinct member id of the event store (jdbc: `SELECT DISTINCT member_id FROM events`), sorted in Java | O(members) after an index or table scan | none |
| `GET /lab/events` | the last 1000 events, oldest first | bounded at 1000 rows | none |

ILLUSTRATIVE rebuild arithmetic with the A-13 costs: memory, E events at ASSUMED 5 to 20 microseconds each (decode, a wallet read, a history append, a map put under the lab's one lock): 100000 events take about 0.5 to 2 s. jdbc, per event 4 statements at 0.2 to 0.5 ms plus a commit of 1 to 5 ms, so about 1.8 to 7 ms per event: 100000 events take about 3 to 12 minutes and a million events about 30 to 120 minutes, during which the projector lock is held. A real system would rebuild into a NEW table or a new projection in the background and switch over; the lab rebuilds in place because the point is to show that the read model is disposable (ADR-008), not to show a zero-downtime rebuild. The checkpoint is written once at the end of the rebuild (and in the `finally` block if a delivery throws), not per batch: an interrupted rebuild restarts from position 0 (the code clears the checkpoint first).

PREDICTED: rebuild time grows linearly with the number of events (doubling E doubles the time, ESTIMATE within a factor of 1.5); a `GET /lab/projection/status` issued during a long rebuild returns only after the rebuild ends (its `time_total` is about the remaining rebuild time), while `GET /balance` issued at the same moment returns in its normal time. Would be wrong when: the status call returns at once during the rebuild (the lock is not held for the whole replay: contradicts the Javadoc of `rebuild`), or the rebuild time is flat in E (the replay is not O(E)).

### 5.6 Optimistic concurrency: what a conflict costs

A command loads the state, decides and appends with `expectedVersion` = the loaded version. If another command for the same member appended in between, the store answers `Conflict(actualVersion)`. Without a client `expectedVersion` the handler loops: reload (snapshot, tail), look up the command again, decide again, append again, at most 3 attempts IN TOTAL (`WalletCommandHandler.MAX_ATTEMPTS`), with NO back-off and no sleep; the third conflict is 409 `version_conflict` (the message names the last conflicting version). With a client `expectedVersion` there is no retry: the conflict goes straight back as 409.

| Quantity | Reading | ILLUSTRATIVE value |
|---|---|---|
| cost of a lost attempt | one load (3 statements in jdbc), one command lookup, one append attempt that ends in `Conflict` inside the advisory lock (up to 5 statements, one commit of nothing) | about 9 statements in jdbc, microseconds in memory |
| attempts per command | 1 when nobody else writes the same stream; up to 3 under contention | at most 3 times the single-command work: the retry is bounded by design, so the amplification is bounded |
| who can answer 409 without an `expectedVersion` | a command that loses three rounds in a row; each lost round means another append for the SAME member happened in that window | with k simultaneous commands on ONE member and no other arrivals, a command can lose at most k - 1 rounds: with k up to 3 nobody can answer 409, with k of 4 or more the unlucky ones can |
| who is never affected | commands for DIFFERENT members: the store lock (memory) or the advisory lock (jdbc) serialises the append itself, but a conflict needs the SAME member | 50 parallel commands on 50 members: no conflict is predicted, only lock waiting |
| business outcome of a retry | the retry RE-DECIDES on fresh state, so a redeem that no longer fits becomes 422 `insufficient_points`, never a negative balance | S08-04: 12 parallel redeems of 30 from 100, at most 3 succeed, the others 422 or 409 |

The hot-member case is the structural cost of "one stream per aggregate": every command for one member serialises on that member's version, whatever the storage. A loyalty wallet has few simultaneous writers per member, so the cost is small here; a stream with hundreds of writers per second (a shared counter, a global inventory) would answer mostly 409 and is a modelling error, not a tuning problem (ADR-003, ADR-016).

PREDICTED: parallel commands on distinct members all answer 201 (no 409); parallel commands on ONE member without `expectedVersion` answer mostly 201 with a few 409 once k exceeds 3, and the number of 409 grows with k and with how tightly the requests overlap (not predicted exactly: `curl` start-up jitter spreads them); k parallel commands that all carry the SAME `expectedVersion` give exactly one 201 and k - 1 409 (asserted by `parallelWritersWithTheSameExpectedVersionLetExactlyOneWin`). The balance is never negative and the versions are contiguous in every case. Would be wrong when: any version repeats or skips, or the balance goes below 0 (a lost update: a real defect in the append guard, stop and report it), or distinct members produce 409.

### 5.7 PostgreSQL: the pool, the advisory lock and a failure mode that memory does not have

In jdbc mode every request thread that reaches `append` holds a pooled connection while it waits for the advisory lock. The pool has at most 10 connections and `connectionTimeout` 3000 ms (`JdbcWiring`); the projector thread needs connections too. A request that cannot get a connection within 3 s fails with an infrastructure exception that `JdbcSupport` turns into a `StoreException`, which the web layer answers as 500 `internal_error` (the message never names the cause). When does that happen? ILLUSTRATIVE: if W is the append hold time and q requests are in flight beyond the 10 connections, the last waits about (q + 10) x W for the lock path; with Tomcat's ASSUMED 200 threads at most 200 requests are in flight, so the longest queue is about 200 x W. The 3000 ms pool timeout is reachable only when W is above 3000 / 200 = 15 ms (at W = 6.5 ms the worst wait is about 1.3 s). So under the lab's load the pool timeout should stay unreachable, and under a slow commit (Docker disk, W above 15 ms) a burst of 200 requests can produce 500 answers. This is the kind of failure the memory store can never show.

Two more costs only the database adds: a unique violation is translated AFTER the transaction rolled back, with fresh reads (`resolveViolation`), so a violating append costs the failed transaction plus up to two reads; and `reset` takes the append lock, truncates five tables and restarts the sequence in one transaction (lab only).

PREDICTED: with 10 to 50 parallel `curl` commands on distinct members in jdbc mode, every answer is 201 and the burst takes longer than the same burst in memory mode by roughly (number of commands x W), because the appends serialise; no 500 appears at W below 15 ms. Would be wrong when: a 500 appears with a burst of 50 (the pool or the lock is more constrained than read here: check `.run/eventsourced.log` for the SQLSTATE in the `StoreException` message, which never contains the password), or the burst time does not grow with the command count (the advisory lock is not serialising).

### 5.8 Memory footprint and storage growth

Nothing is evicted. In memory mode `InMemoryEventStore` keeps every event in four structures (the global list, the per-member list, the per-member command map, the event-id map), and `InMemoryReadModelStore` keeps one history row per event; snapshots are one row per member; held events are rare and small. ESTIMATE: a stored event with its strings and four references is about 600 to 800 bytes, a history row about 250 to 350, so about 1 KB per command; with the default `-Xmx256m` the heap is exhausted at roughly 150000 to 250000 events (ILLUSTRATIVE; the JVM needs headroom, and garbage-collection pauses grow before the limit), after which the application fails with `OutOfMemoryError`. The lab cannot reach that in normal use; a loop of `curl` can in minutes, which is why P-11 stops at a stated size.

In jdbc mode the rows live in PostgreSQL: an `events` row is about 150 bytes of tuple plus four B-tree entries (the primary key on `position`, the unique `event_id`, the unique `(member_id, version)` and the unique `(member_id, command_id)`), about 100 to 130 bytes more (ESTIMATE), so roughly 250 to 300 bytes per event, about 250 to 300 MB for a million events, plus the history rows. The container has `mem_limit` 512m (ASSUMED enough for the working set of the lab, not for a million events). The unbounded read model and the unique command index grow for ever: the dedupe key is kept for ever (17 section 8 item 14), and no archive or truncation exists for events. An event-sourced store only grows; "delete old data" is a design question the lab does not answer (and a privacy one: 17 section 8 item 6).

PREDICTED: resident memory after 20000 commands in memory mode is higher than after start by an amount proportional to the event count (about 20 MB for the data, ESTIMATE, plus heap slack), and the `pg_total_relation_size` of `coinledger.events` after the same load in jdbc mode is in the range of 5 to 8 MB. Would be wrong when: memory grows much faster than 1 KB per command (an unexpected retention, for example the in-memory held map or a captured request body), or the table is several times larger than the estimate (check for a bloated index or an unexpected default fill factor).

### 5.9 Idle cost of the pull-based projector

An idle worker still runs: every `poll-ms` it calls `ProjectionService.step`, which reads the checkpoint, reads the events after it and reads the head position (the head is part of the result), so THREE reads per pass even when nothing changed, and no write (the checkpoint is written only when events were delivered). In memory mode that is three lock acquisitions per 100 ms: nothing. In jdbc mode it is about 3 statements per (`poll-ms` + pass time), so ESTIMATE 25 to 30 statements per second against an idle database, each in autocommit mode, which is its own transaction. That is the price of polling instead of push (17 section 8 item 4): simple and robust, wasteful when idle, and bounded below by `poll-ms` for latency. The alternatives (a database `LISTEN/NOTIFY`, the transactional outbox, change-data-capture) are not built (Week 10 covers the outbox).

PREDICTED: over a 10-second idle window the commit counter of the `coinledger` database (`pg_stat_database.xact_commit`) rises by about 300 in `auto` mode at defaults (30 per second, plus the two statements of the measurement itself) and by close to 0 in `manual` mode. Would be wrong when: the rise is near 0 in `auto` mode (the worker is paused or not running) or much higher than 300 (the poll interval is shorter than 100 ms, or another client is connected: check `GET /lab/info`).

### 5.10 The replay answer and the cost of idempotency

Every command pays one extra read for the idempotency check (`findByCommand`: a map lookup in memory, a statement in jdbc). A REPLAY (the same command id again) does not append and is never projected: it loads the state, finds the earlier event, decodes it, and computes the balance at the ORIGINAL version through `stateAsOf` (a snapshot when its version is not above the original version, otherwise a replay from version 1), so the replay answer is exactly the first answer. PREDICTED: a replay is cheaper than a new command in writes (no event, no snapshot, no history row, no projection) and about as expensive in reads, more expensive for an old command on a long stream when snapshots are off (the as-of replay is O(original version)). Would be wrong when: a replay is slower than the first answer by more than the as-of replay explains (an unexpected write on the replay path: the contract test `aDuplicateCommandReplaysWith200TheSameBodyAndTheReplayHeader` asserts one stored event after two calls, so a duplicate row would be a defect).

## 6. The compile and test feedback loop (where the structure differs in daily life)

How much of the logic can be tested without Spring decides the loop time. All time figures are ESTIMATE; counts come from the brief and are recounted by [10-TESTING.md](10-TESTING.md) (all PREDICTED to pass, none executed).

| Item | Event-sourced app | CRUD baseline | Reading |
|---|---|---|---|
| own declared test methods (brief count) | 314 (plus the shared 43 `LedgerContract` tests and 32 `EventSourcingContract` tests run through `EventSourcedContractTest`) | 48 (plus the same 43 through `CrudContractTest`) | the event-sourced app has more tests because it has more parts with their own rules (a replay, a projector, a serde, two adapters) |
| plain tests (no `org.springframework` import, no socket, no database) | 243: domain 27, application 142, memory adapters 22, web 26, config 11, architecture 15 | 34 of its 48 (`LedgerServicePlainTest`, `StartupChecksPlainTest`, `LabGuardPlainTest`, `ApiJsonPlainTest`) | the aggregate, the handler, the projector, the serde and the stores run against in-memory fakes in milliseconds each |
| PostgreSQL-gated tests | 30 (25 adapter tests plus 5 `EventSourcedJdbcBehaviourTest`), skipped without `CL_DB_PASSWORD` and an open 127.0.0.1:20805 | none | `bash scripts/test.sh eventsourced --with-db` runs them |
| Spring-context test classes | `EventSourcedBehaviourTest`, `EventSourcedLabOffTest`, `EventSourcedContractTest`, `EventSourcedJdbcBehaviourTest` (a server on a random port each) | `CrudContractTest`, `CrudFlawTest`, `CrudLabOffTest` | each context start is seconds (ESTIMATE 3 to 8 s: Boot start, Tomcat on a random port), then HTTP round trips at milliseconds each |
| architecture test | `DependencyRulePlainTest` (15 tests): reads the source files, no ArchUnit, no class loading | none | a text scan of one source tree: ESTIMATE well under a second per test class |

The ratio is the point: a developer who changes the decision rule or the retry in `WalletCommandHandler` gets a verdict from a plain given-when-then test over the in-memory store in about the time Maven needs to compile and start surefire (ESTIMATE: well under a minute, mostly Maven), while the same rule in the baseline is mostly checked through the contract suite with a Spring context. Structure here buys a faster and more local feedback loop for the rules that live in the domain, the handler and the projector; it does not buy a faster request. The database-gated tests are the slowest and the most environment-dependent (a container, a pool, real commits).

PREDICTED: `bash scripts/test.sh eventsourced --tests '*PlainTest'` is much faster in test time than the full run (an order of magnitude or more of surefire-reported test time, not of Maven start-up); a Spring-context class dominates the remaining time; the `--with-db` run adds seconds per database test class. Would be wrong when: the plain subset is not much faster in surefire-reported time (compare that figure, not the wall time of Maven) or a `*PlainTest` starts Spring (it would be a defect of the test: `DependencyRulePlainTest` and the naming rule exist to prevent it).

## 7. Metrics and where each is read

| Metric | Source | Command or key | Notes |
|---|---|---|---|
| time of one request | client | `curl -s -o /dev/null -w '%{http_code} %{time_total}\n' ...` | status next to time: a 5xx is a failure to investigate, not a performance result (verify on the Mac: `-w` variables) |
| burst elapsed | client | the slowest `time_total` of the burst, and the shell `time` builtin around `xargs -P` | the status histogram printed with the burst must show only the expected statuses |
| read model lag | server | `GET /lab/projection/status`: `checkpoint`, `headPosition`, `lagEvents`, `applied`, `duplicatesIgnored`, `outOfOrderHeld`, `heldNow`, `rebuilds` | cumulative counters since the last reset; `applied` also counts rebuilt events (17 section 8 item 20); the status does NOT show worker failures |
| staleness of one read | server | `stale`, `asOfVersion`, `headVersion` of `/balance` and `/history` | per member |
| catch-up time | client | the loop `catchup` of section 9 (poll `/balance` until `"stale":false`, millisecond clock from `perl`) | resolution limited by `curl` start-up and the 25 ms step |
| one projector pass | client | `time_total` of `POST /lab/projection/step?max=N` (the numbers in the body are for that pass only) | `manual` mode isolates it |
| snapshot state | server | `GET /lab/snapshot?member=M1` (404 `snapshot_not_found` when none) | one snapshot per member |
| mode and interval | server | `GET /lab/info`: `storage`, `projectionMode`, `projectionPaused`, `snapshotEvery`, `schemaVersion` | check before every experiment |
| consistency after a run | server | `GET /lab/reconcile`: `consistent`, per member `ok` and `lagging` | after a load, expect `consistent` true once `lagEvents` is 0 |
| start-up time | server log | `grep "Started CoinLedgerApplication" .run/eventsourced.log` | wording UNVERIFIED (Boot 4): verify on the Mac |
| resident memory | OS | `ps -o rss= -p "$(cat .run/eventsourced.pid)"` (kilobytes on macOS; verify) | the pid file is written by `start.sh` |
| loaded classes | JVM | `jcmd <pid> PerfCounter.print` and the line `java.cls.loadedClasses` (verify on the Mac; no heap dump, no JFR) | for P-01 only |
| database commits and size | PostgreSQL | `pg_stat_database.xact_commit`, `pg_total_relation_size('coinledger.events')` through `docker exec` into `coinledger-w08-db` (section 9, P-10 and P-11) | the password stays inside the container; never on a host command line |
| code size | static | `bash scripts/run-scenario.sh S08-11` | a PREDICTED direction only |
| test counts and time | Maven and surefire | `bash scripts/test.sh APP` with the shell `time` | 30 gated tests count as skipped without the database |

Quote paths with spaces. Working directory for every command in this document: `week-08`. The measuring commands touch only 127.0.0.1, send no secret (the apps in memory mode have none; in jdbc mode the password travels only inside `start.sh` and the container) and the only header they add is the lab header on `/lab` POSTs.

## 8. Capacity reasoning at a glance (ILLUSTRATIVE; see the CAPACITY_MODEL for the method)

The method of [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) applies at small scale too: choose the resource, estimate the hold time or service time, compute utilisation, look where the queue forms. This week has three single servers in a row, and every input below is an ASSUMPTION.

| Server | Service time per event | Ceiling (1 / service time) | Where the queue forms |
|---|---|---|---|
| the append lock (memory monitor, or `pg_advisory_xact_lock(8008)` plus the commit in jdbc) | memory: about 10 microseconds; jdbc: about 2.5 to 6.5 ms | memory: far above HTTP; jdbc: about 150 to 400 per second | in front of the lock: request threads (memory) or request threads holding pooled connections (jdbc) |
| the projector (one thread, one lock) | memory: about 10 microseconds plus the sleep between passes; jdbc: about 2.2 to 4.2 ms | memory: batch / (`poll-ms` + pass) = about 1000 per second at defaults; jdbc: about 240 to 450 per second | in the event table, as `lagEvents` |
| the aggregate load (replay) | per command, proportional to the tail length | with snapshots every 5: flat; with snapshots off: falls as 1 / v | inside each request, as latency, not as a queue |

Worked examples with invented inputs (ASSUMPTION for every lambda and every service time):

| Case | lambda (commands per second) | Append W | Projector mu | rho of the projector | Reading |
|---|---|---|---|---|---|
| memory, a few operators | 5 | 10 microseconds | 1000 per second | 0.005 | the projector is idle 99.5 percent of the time; staleness is the sleep, about 50 ms on average |
| memory, a loop of `curl` on distinct members | 150 | 10 microseconds | 1000 per second | 0.15 | no backlog; the HTTP path is the limit |
| jdbc, moderate | 100 | 3 ms | 300 per second | 0.33 | lag stays near the staleness window plus 5 to 10 ms |
| jdbc, a burst | 350 | 3 ms (lambda x W = 1.05: the lock is saturated, so the arrival rate cannot actually exceed about 330) | 300 per second | above 1 when the writer reaches 330 | the lag grows at about 30 events per second; `stale` stays true until the burst ends |
| memory, `poll-ms` 5000 (the largest allowed) | 5 | 10 microseconds | batch 100 per 5 s = 20 per second | 0.25 | still stable, but every read is stale for up to 5 s: the sleep is a latency floor |

The same arithmetic for the other resources: the Tomcat pool (ASSUMED 200 threads) holds L = lambda x W_request requests in flight, and a request blocked on the append lock counts its wait in W_request, so the threads fill exactly when the lock saturates; the heap (256 MB default) fills with events only at hundreds of thousands of commands (section 5.8); the pool of 10 connections fills with appenders that wait for the advisory lock (section 5.7). See [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) for this week's planning arithmetic and [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) for what a laptop can never validate.

## 9. Benchmark plan: experiments with BLANK tables

Method for every experiment: write the PREDICTION in your notes BEFORE the run, run, fill the table, then read the "would be wrong when" paragraph. A result that contradicts the prediction is the useful outcome: check the diagnostic hypotheses of the scenario headers ([09-SCENARIOS.md](09-SCENARIOS.md)) before changing anything. Start from a fresh runtime (`bash scripts/stop.sh all`, then the start command shown), reset between batches (`POST /lab/reset`), discard the first 25 requests after a start (class loading and the JIT make them slow: ESTIMATE tens to hundreds of milliseconds for the first few), repeat each measurement at least three times and compare medians, not maxima. Close other heavy applications, keep the laptop on power, run ONE experiment at a time. All experiments are LOOPBACK ONLY and use the fictional fixture only. Check `GET /lab/info` before every experiment: it must show the `storage`, `projectionMode` and `snapshotEvery` the experiment names.

Build once, then paste the helpers once per terminal (bash 3.2 compatible; no secret is involved; the lab header is needed only for `/lab` POSTs; `perl` is used for a millisecond clock because the macOS `date` has no `%N`: verify on the Mac that `perl -MTime::HiRes` works):

```bash
# working directory: week-08  (verify on the Mac: Maven resolution, Boot 4, Tomcat 11, Docker, the PostgreSQL driver, perl)
bash scripts/build.sh all
umask 077 ; mkdir -p .run/perf

earn()     { curl -s -o /dev/null -w '%{http_code} %{time_total}\n' -X POST "http://127.0.0.1:$1/api/v1/members/$2/earn" \
               -H 'Content-Type: application/json' -d "{\"commandId\":\"$3\",\"points\":1}"; }          # PORT MEMBER COMMANDID
get()      { curl -s -o /dev/null -w '%{http_code} %{time_total}\n' "http://127.0.0.1:$1$2"; }          # PORT PATH
labpost()  { curl -s -X POST -H 'X-CoinLedger-Lab: 1' "http://127.0.0.1:$1$2" ; echo ; }                # PORT PATH_AND_QUERY
labget()   { curl -s "http://127.0.0.1:$1$2" ; echo ; }                                                 # PORT PATH_AND_QUERY
labtime()  { curl -s -o /dev/null -w '%{http_code} %{time_total}\n' -X POST -H 'X-CoinLedger-Lab: 1' "http://127.0.0.1:$1$2"; }
grow()     { i=$3; while [ "$i" -le "$4" ]; do earn "$1" "$2" "g-$i" > /dev/null; i=$((i+1)); done; }   # PORT MEMBER FROM TO (earns 1 point each)
ms()       { perl -MTime::HiRes=time -e 'printf "%d\n", time()*1000'; }
catchup()  { local t0 i=0; t0="$(ms)"; while [ "$i" -lt 400 ]; do                                         # PORT MEMBER: ms until "stale":false (bounded 10 s)
               if curl -s "http://127.0.0.1:$1/api/v1/members/$2/balance" | grep -q '"stale":false'; then echo $(( $(ms) - t0 )); return 0; fi
               i=$((i+1)); sleep 0.025; done; echo timeout; return 1; }
burst()    { seq 1 "$3" | xargs -P "$3" -I@ curl -s -o /dev/null -w '%{http_code} %{time_total}\n' --max-time 60 \
               -X POST "http://127.0.0.1:$1/api/v1/members/$2/earn" -H 'Content-Type: application/json' \
               -d '{"commandId":"'"$4"'-@","points":1}'; }                                              # PORT MEMBER COUNT RUNTAG ; MEMBER is M1 (one stream) or M@ (a different member per request)
burstv()   { seq 1 "$3" | xargs -P "$3" -I@ curl -s -o /dev/null -w '%{http_code} %{time_total}\n' --max-time 60 \
               -X POST "http://127.0.0.1:$1/api/v1/members/$2/earn" -H 'Content-Type: application/json' \
               -d '{"commandId":"'"$4"'-@","points":1,"expectedVersion":0}'; }                         # every writer claims version 0
stats()    { awk -v ok="${1:-201}" '$1==ok {print $2}' | sort -n | awk '{a[NR]=$1} END {if (NR==0) print "no answers with the expected status"; else printf "n=%d median=%s max=%s\n", NR, a[int((NR+1)/2)], a[NR]}'; }   # argument: expected status
dbsql()    { printf '%s\n' "$1" | docker exec -i coinledger-w08-db sh -c 'PGPASSWORD="$CL_DB_PASSWORD" psql -h db -U coinledger_app -d coinledger -At -v ON_ERROR_STOP=1 -f -'; }   # jdbc only: the password is read INSIDE the container, never on this command line
```

The `xargs -I@` form is used because the `curl` format contains `%`. `burst` sends the commands at the same moment as far as `xargs -P` can, but `curl` start-up jitters them by milliseconds: the result is a closed burst, not a rate. For the jdbc experiments start the database first (`bash scripts/db-up.sh`, which generates the passwords into `.run/` and never prints them) and start the app with `bash scripts/start.sh --app eventsourced --storage jdbc --lab`. Never put a password on a command line, in a note or in a file of your own.

### P-01 Start-up time, resident memory and loaded classes

Question: how long do the three configurations take to start and how large are they in memory? Related: section 5.8.

```bash
# working directory: week-08 ; one configuration at a time, nothing else running (jdbc needs: bash scripts/db-up.sh first)
bash scripts/stop.sh all
for CFG in "eventsourced" "crud" "eventsourced --storage jdbc"; do
  bash scripts/stop.sh all
  bash scripts/start.sh --app $CFG                          # no --lab: the default posture
  APP="${CFG%% *}"
  grep -m1 "Started" ".run/$APP.log"                        # wording UNVERIFIED (Boot 4)
  ps -o rss= -p "$(cat ".run/$APP.pid")"                    # kilobytes on macOS (verify)
  jcmd "$(cat ".run/$APP.pid")" PerfCounter.print | grep loadedClasses      # verify on the Mac
done
bash scripts/stop.sh all
```

PREDICTED: the in-memory event-sourced app and the CRUD baseline start within about a second of one another (more beans in the event-sourced app: four stores, the services, the worker and its lifecycle, the guard filter and three controllers; the difference is tens of milliseconds, ESTIMATE); the jdbc configuration starts slower by the pool creation and the schema script (a connection, five `CREATE ... IF NOT EXISTS`), ESTIMATE a few hundred milliseconds to a second, and fails within about 3 s when the database is down (`connectionTimeout`); resident memory after start is of the same order for all three (tens to a couple of hundred megabytes, bounded by the 256 MB heap plus JVM overhead). Would be wrong when: one start takes a multiple of the others (look at the 60-second wait of `start.sh`, a cold Maven jar, or the database container not healthy), or the class counts differ by thousands (the jdbc starter and the PostgreSQL driver add hundreds of classes, not thousands, ESTIMATE).

| Configuration | "Started in" seconds, run 1 | run 2 | run 3 | RSS KB | `loadedClasses` | Notes |
|---|---|---|---|---|---|---|
| eventsourced, memory | | | | | | |
| crud | | | | | | |
| eventsourced, jdbc | | | | | | |

### P-02 One command at a time: latency per configuration

Question: how long does one `earn` take in each configuration, as a sample of your own runs? Related: sections 4 and 5.1. This experiment makes NO claim of a difference between the two apps; it records the samples. Members cycle over M1..M10, so every stream stays short and the snapshot interval keeps the tail at most 4 events.

```bash
# working directory: week-08 ; 325 sequential commands per configuration, the first 25 discarded
sample() { : > "$3"; i=0; while [ "$i" -lt "$2" ]; do i=$((i+1)); earn "$1" "M$(( i % 10 + 1 ))" "s-$i" >> "$3"; done; }   # PORT COUNT OUTFILE

bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --lab                    # configuration A
labpost 20801 /lab/reset ; sample 20801 325 .run/perf/p02-A.txt ; tail -n +26 .run/perf/p02-A.txt | stats

bash scripts/stop.sh all ; bash scripts/start.sh --app crud --lab                            # configuration B
labpost 20802 /lab/reset ; sample 20802 325 .run/perf/p02-B.txt ; tail -n +26 .run/perf/p02-B.txt | stats

bash scripts/db-up.sh                                                                         # configuration C (verify on the Mac: Docker)
bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --storage jdbc --lab
labpost 20801 /lab/reset ; sample 20801 325 .run/perf/p02-C.txt ; tail -n +26 .run/perf/p02-C.txt | stats
labget 20801 /lab/projection/status                                                           # lagEvents should be back to 0 shortly after the loop
bash scripts/stop.sh all
```

PREDICTED: A and B have medians within the run-to-run variation of one configuration (ESTIMATE: about 1 to 5 ms per command on loopback with `curl` opening a new connection each time); C is higher than A by roughly the cost of the extra statements and the commit (ESTIMATE: about 3 to 8 ms, ASSUMPTION A-13) with a larger spread because of the database. Would be wrong when: the medians of A and B differ by more than the spread of the repeated runs of either one, consistently over three runs (compare the effective configuration, the heap and any logging before blaming a style), or C is not higher than A (the app did not use the database: `GET /lab/info` must say `"storage":"jdbc"`).

| Configuration | Median seconds, run 1 | run 2 | run 3 | Max (run 1) | n of 201 | Notes |
|---|---|---|---|---|---|---|
| A event-sourced, memory | | | | | | |
| B CRUD, memory | | | | | | |
| C event-sourced, PostgreSQL | | | | | | |

### P-03 The read endpoints

Question: what do the four reads cost on a warm app, for a short stream and a long one? Related: section 5.5 (`/history` is unbounded, `/balance` is two reads, `/wallet` is a replay of the tail).

```bash
# working directory: week-08 ; seed M1 with 10 events and M2 with 1000 events, wait for the projector, then 100 samples per path
bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --lab
labpost 20801 /lab/reset ; grow 20801 M1 1 10 ; grow 20801 M2 1 1000 ; catchup 20801 M2
for P in /api/v1/members/M1/wallet /api/v1/members/M1/balance /api/v1/members/M1/history \
         /api/v1/members/M2/wallet /api/v1/members/M2/balance /api/v1/members/M2/history /api/v1/members ; do
  : > .run/perf/p03.txt ; i=0 ; while [ "$i" -lt 125 ]; do i=$((i+1)); get 20801 "$P" >> .run/perf/p03.txt ; done
  printf '%s  ' "$P" ; tail -n +26 .run/perf/p03.txt | stats 200
done
bash scripts/stop.sh all           # repeat with: bash scripts/start.sh --app crud --lab (no /wallet?asOfVersion), and with --storage jdbc
```

PREDICTED: `/wallet` and `/balance` of M1 and M2 are within noise of one another with snapshots on (the tail is at most 4 events); `/history` of M2 (1000 entries) is slower than `/history` of M1 (10 entries) in proportion to the entries (JSON of 1000 objects, ESTIMATE a few milliseconds more), and its response size is about 100 times larger; `/members` is flat for two members. Would be wrong when: `/history` time is flat in the number of entries (the list is cached or paginated: contradicts the code) or `/wallet` of M2 is slower than of M1 with snapshots on (the snapshot is not used).

| Path | M1 median s | M2 median s | Response bytes M1 / M2 (the `wc -c` of the body) | Notes |
|---|---|---|---|---|
| `/wallet` | | | | |
| `/balance` | | | | |
| `/history` | | | | |
| `/members` | | (none) | | |

### P-04 Projection lag: how stale is the read model after a write

Question: how long after a command has returned does `/balance` stop saying `stale: true`? Related: section 5.3; scenario S08-05 asserts only that it catches up within a bound.

```bash
# working directory: week-08 ; 200 write-then-wait rounds per configuration (the catch-up numbers are milliseconds)
bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --lab
labpost 20801 /lab/reset
: > .run/perf/p04-memory.txt ; i=0
while [ "$i" -lt 200 ]; do i=$((i+1)); earn 20801 M1 "l-$i" > /dev/null; catchup 20801 M1 >> .run/perf/p04-memory.txt; done
sort -n .run/perf/p04-memory.txt | awk '{a[NR]=$1} END {print "n=" NR, "median=" a[int((NR+1)/2)], "p90=" a[int(NR*0.9)], "max=" a[NR]}'
labget 20801 /lab/projection/status           # lagEvents 0, applied 200
bash scripts/stop.sh all
# repeat with --storage jdbc (after bash scripts/db-up.sh) into p04-jdbc.txt.
# Optional, memory only, a shorter sleep between passes (start.sh offers no poll-ms flag; this bypasses start.sh and puts NO secret anywhere):
java -Xmx256m -jar apps/eventsourced/target/coinledger-eventsourced.jar --server.port=20801 --server.address=127.0.0.1 \
     --coinledger.lab.enabled=true --coinledger.projection.poll-ms=20 > .run/perf/p04-poll20.log 2>&1 &
PID20="$!" ; sleep 15      # then repeat the loop above into p04-poll20.txt, and stop it with: kill "$PID20"
```

PREDICTED: in memory mode the median catch-up time is about half the poll interval plus the measurement overhead (a `curl` start-up and the 25 ms step: median ESTIMATE 50 to 80 ms), the 90th percentile and the maximum about the poll interval plus that overhead (ESTIMATE 100 to 150 ms); with `poll-ms` 20 the distribution shifts left by about 40 ms (dominated by the overhead then); in jdbc mode it shifts right by the pass cost (ESTIMATE 5 to 10 ms). The measurement cannot resolve differences below about 25 ms. Would be wrong when: the catch-up time does not move with `poll-ms` (the worker is not what projects: check `GET /lab/info`), or a `timeout` line appears (the projector failed silently: worker failures are counted but not shown, 17 section 8 item 20; check `.run/eventsourced.log` and `GET /lab/projection/status` for a checkpoint that does not move).

| Configuration | Median ms | p90 ms | Max ms | `timeout` lines | Notes |
|---|---|---|---|---|---|
| memory, `poll-ms` 100 (default) | | | | | |
| memory, `poll-ms` 20 | | | | | |
| jdbc, `poll-ms` 100 | | | | | |

### P-05 Backlog drain: one pass, and the whole drain

Question: how long does one projector pass of N events take, and how long does a backlog of B events take to drain in `auto` mode? Related: section 5.4.

```bash
# working directory: week-08 ; manual mode: nothing projects until a step runs
bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --lab --projection manual
labpost 20801 /lab/reset
m=1 ; while [ "$m" -le 10 ]; do grow 20801 "M$m" 1 100 ; m=$((m+1)); done          # 1000 events
labget 20801 /lab/projection/status            # lagEvents 1000, applied 0
labtime 20801 '/lab/projection/step?max=100'   # time of a pass of 100 events
labtime 20801 '/lab/projection/step?max=1000'  # time of a pass of the remaining 900 events
labget 20801 /lab/projection/status            # lagEvents 0, applied 1000
bash scripts/stop.sh all
# Auto-mode drain: pause, write B = 5000 events (50 members x 100), resume, wait
bash scripts/start.sh --app eventsourced --lab
labpost 20801 /lab/reset ; labpost 20801 /lab/projection/pause
m=1 ; while [ "$m" -le 50 ]; do grow 20801 "M$m" 1 100 ; m=$((m+1)); done
labget 20801 /lab/projection/status            # lagEvents 5000
labpost 20801 /lab/projection/resume ; catchup 20801 M50      # M50 is the member of the LAST event written: it is stale until the whole backlog is applied
labget 20801 /lab/projection/status            # lagEvents 0
bash scripts/stop.sh all                       # repeat the whole block with --storage jdbc
```

Note for the jdbc repetition: `catchup` gives up after 10 s (400 polls of 25 ms), shorter than the predicted jdbc drain, so raise the 400 in the helper first or poll `labget 20801 /lab/projection/status` for `lagEvents` 0 instead.

PREDICTED: the time of a pass is proportional to the number of events it applies (the per-event cost is the figure to derive: time divided by `applied`); in memory mode a pass of 1000 events takes tens of milliseconds at most (ESTIMATE), in jdbc mode about 1000 x (2 to 4 ms) = 2 to 4 s (ASSUMPTION A-13); the auto-mode drain of 5000 events takes about 5 s in memory mode (50 passes of 100 events and 100 ms of sleep: the sleep is the limit) and about 5000 x 3 ms = 15 s in jdbc mode. Would be wrong when: the memory drain is much faster than 5 s (the worker does not sleep between passes while a backlog exists: contradicts `ProjectionWorker.loop`), or the jdbc per-event cost is not constant (a growing cost per event would point at a query that scans: look at the statements for `lastVersion` and the wallet read).

| Configuration | Events in the pass | `time_total` of the pass | Per-event cost (s / events) | Auto drain of 5000 (s) | Notes |
|---|---|---|---|---|---|
| memory, manual, `max` 100 | 100 | | | | |
| memory, manual, `max` 1000 | 900 | | | | |
| memory, auto | n/a | n/a | n/a | | |
| jdbc, manual, `max` 100 | 100 | | | | |
| jdbc, manual, `max` 1000 | 900 | | | | |
| jdbc, auto | n/a | n/a | n/a | | |

### P-06 Replay length and the snapshot interval

Question: how does the time of `GET /wallet` and of one `earn` grow with the stream length, with snapshots off, at the default and at 1000? Related: section 5.2. Building the stream with snapshots off is quadratic: the 3000-event build performs about 4.5 million event decodes (ESTIMATE: 10 to 60 s in memory; in jdbc mode limit N to 1000).

```bash
# working directory: week-08 ; for each snapshot interval: grow one stream in steps, sample /wallet at each step, then one new command
for EVERY in 0 5 1000 ; do
  bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --lab --snapshot-every "$EVERY"
  labpost 20801 /lab/reset > /dev/null
  from=1
  for N in 10 100 1000 3000 ; do
    grow 20801 M1 "$from" "$N" ; from=$((N+1))
    : > ".run/perf/p06-$EVERY-$N.txt" ; i=0 ; while [ "$i" -lt 60 ]; do i=$((i+1)); get 20801 /api/v1/members/M1/wallet >> ".run/perf/p06-$EVERY-$N.txt" ; done
    printf 'every=%s v=%s wallet ' "$EVERY" "$N" ; tail -n +11 ".run/perf/p06-$EVERY-$N.txt" | stats 200
    printf 'every=%s v=%s earn   ' "$EVERY" "$N" ; earn 20801 M1 "t-$EVERY-$N"
    printf 'every=%s v=%s asOf   ' "$EVERY" "$N" ; get 20801 "/api/v1/members/M1/wallet?asOfVersion=$((N/2))"
    labget 20801 '/lab/snapshot?member=M1'
  done
done
bash scripts/stop.sh all
```

PREDICTED: with `every` 0 the median `/wallet` time and the `earn` time grow roughly linearly with v (from the HTTP floor at v = 10 to a visible multiple of it at v = 3000: ESTIMATE 2 to 5 microseconds per replayed event, so about 6 to 15 ms of replay at v = 3000 on top of the floor); with `every` 5 both stay at the floor for every v and the printed snapshot version is within 4 of v; with `every` 1000 they are at the floor for v = 10 and 100 (no snapshot exists yet: those are full replays of a short stream), at the floor for v = 1000 and 3000 (a snapshot at 1000, 2000, 3000 exists); the `asOf` read at v / 2 grows with v at every setting because only one snapshot per member exists and it is above v / 2. Would be wrong when: the curve with `every` 0 is flat (the decode is faster than assumed, the replay is not where the time goes), or `every` 5 still grows (the snapshot is not used).

| `every` | v | `/wallet` median s | `earn` s (one sample) | `asOfVersion=v/2` s (one sample) | Snapshot version printed | Notes |
|---|---|---|---|---|---|---|
| 0 | 10 | | | | none | |
| 0 | 100 | | | | none | |
| 0 | 1000 | | | | none | |
| 0 | 3000 | | | | none | |
| 5 | 10 | | | | | |
| 5 | 100 | | | | | |
| 5 | 1000 | | | | | |
| 5 | 3000 | | | | | |
| 1000 | 10 | | | | none | |
| 1000 | 100 | | | | none | |
| 1000 | 1000 | | | | | |
| 1000 | 3000 | | | | | |

### P-07 Reconciliation and the cost of a full replay

Question: how does `GET /lab/reconcile` grow with the number of events and members? Related: section 5.5 (17 section 8 item 13).

```bash
# working directory: week-08 ; three data sizes (events = members x 100), each after the projector caught up
bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --lab
for MEMBERS in 1 10 100 ; do
  labpost 20801 /lab/reset > /dev/null
  m=1 ; while [ "$m" -le "$MEMBERS" ]; do grow 20801 "M$m" 1 100 ; m=$((m+1)); done
  catchup 20801 "M$MEMBERS" > /dev/null
  printf 'members=%s events=%s reconcile ' "$MEMBERS" "$((MEMBERS*100))" ; get 20801 /lab/reconcile
  labget 20801 /lab/reconcile | head -c 60 ; echo        # starts with {"consistent":true when every member is ok
done
bash scripts/stop.sh all                                  # repeat with --storage jdbc
```

PREDICTED: the reconcile time grows roughly linearly with the number of events (about 10 times from 1 to 10 members and again to 100, ESTIMATE within a factor of 2), and `consistent` is true once `lagEvents` is 0; in jdbc mode the same growth with a larger constant (4 reads per member plus the stream transfer). Would be wrong when: the time is flat (the service does not replay the whole stream: contradicts its Javadoc) or `consistent` is false after a clean catch-up (a projection defect: stop and report it).

| Members x events | Events | Reconcile `time_total` memory | Reconcile `time_total` jdbc | `consistent` | Notes |
|---|---|---|---|---|---|
| 1 x 100 | 100 | | | | |
| 10 x 100 | 1000 | | | | |
| 100 x 100 | 10000 | | | | |

### P-08 Rebuild and the projector lock

Question: how long does a rebuild take as E grows, and does it stall the lab status call while commands and reads stay fast? Related: section 5.5. The data set is 200 members x 100 events = 20000 events (the build takes minutes: ESTIMATE 2 to 5 minutes with `curl`).

```bash
# working directory: week-08 ; memory first, then jdbc
bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --lab
labpost 20801 /lab/reset > /dev/null
m=1 ; while [ "$m" -le 200 ]; do grow 20801 "M$m" 1 100 ; m=$((m+1)); done ; catchup 20801 M200
labtime 20801 /lab/projection/rebuild                                  # time of a full rebuild of 20000 events: the first number to record
( labtime 20801 /lab/projection/rebuild > .run/perf/p08-rebuild.txt & ) ; sleep 0.02
labtime 20801 /lab/projection/status                                   # waits for the lock while the rebuild runs
get 20801 /api/v1/members/M1/balance                                   # takes no projector lock
earn 20801 M1 "during-rebuild"                                         # takes no projector lock
sleep 5 ; cat .run/perf/p08-rebuild.txt
labget 20801 /lab/reconcile | head -c 80 ; echo                        # consistent true after the rebuild (once lagEvents is 0)
bash scripts/stop.sh all                                               # repeat with --storage jdbc and, for the E scaling, with 100 and 50 members
```

PREDICTED: memory rebuild of 20000 events takes about 0.1 to 0.5 s (ESTIMATE; in that case the stall is too short to observe: use a larger E or jdbc), jdbc rebuild about 20000 x (2 to 7 ms) = 40 to 140 s (ASSUMPTION A-13); the `status` call issued during the rebuild returns after about the remaining rebuild time, while `/balance` and the `earn` return at their normal times; the `earn` made during the rebuild is projected after the rebuild ends. Would be wrong when: the status call returns at once while the rebuild runs, or the `earn` stalls until the rebuild ends (a command takes a lock it should not, contradicting section 5.1).

| Configuration | Events | Rebuild `time_total` | `status` time during rebuild | `/balance` time during rebuild | `earn` time during rebuild | Notes |
|---|---|---|---|---|---|---|
| memory | 20000 | | | | | |
| memory | 10000 | | | | | |
| jdbc | 20000 | | | | | |
| jdbc | 10000 | | | | | |

### P-09 Contention on one stream against many streams

Question: what does the bounded retry do to a burst on ONE member, compared with the same burst on many members, and does a shared `expectedVersion` allow exactly one winner? Related: section 5.6; correctness is asserted by S08-04 and `EventSourcingContract`.

```bash
# working directory: week-08 ; 50 parallel commands per burst; memory first, then jdbc (and repeat each burst 5 times)
bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --lab
labpost 20801 /lab/reset > /dev/null
burst 20801 M1 50 a1 | cut -d' ' -f1 | sort | uniq -c            # one stream, no expectedVersion: statuses 201 and 409 expected
labget 20801 '/lab/events?member=M1' | head -c 100 ; echo         # versions contiguous from 1
labpost 20801 /lab/reset > /dev/null
burst 20801 'M@' 50 b1 | cut -d' ' -f1 | sort | uniq -c           # 50 members: only 201 predicted
labpost 20801 /lab/reset > /dev/null
burstv 20801 M1 20 c1 | cut -d' ' -f1 | sort | uniq -c            # 20 writers claiming version 0: exactly one 201, nineteen 409
catchup 20801 M1 ; labget 20801 /lab/reconcile | head -c 60 ; echo
bash scripts/stop.sh all
```

PREDICTED: the burst on `M1` answers 201 for most commands and 409 `version_conflict` for some, because with 50 near-simultaneous writers some command can lose three rounds in a row (section 5.6; the exact number depends on how tightly `curl` releases the requests, so it is not predicted, only that it is not 0 on a loaded machine and not 50); the burst on 50 members answers 201 for all; the `burstv` burst answers exactly one 201 and nineteen 409; every case ends with contiguous versions, a non-negative balance and `consistent` true. In jdbc mode the same statuses, with a burst time longer by roughly the command count times the append hold time. Would be wrong when: a version repeats or skips (a lost update, a real defect: stop and report it), the 50-member burst contains a 409 (a conflict across members: the guard is coarser than read), or `burstv` yields more than one 201 (the version check is not atomic with the append).

| Burst | Configuration | Statuses (`uniq -c`) | Slowest `time_total` | Versions contiguous | `consistent` | Notes |
|---|---|---|---|---|---|---|
| 50 on one member | memory | | | | | |
| 50 on 50 members | memory | | | | | |
| 20 with `expectedVersion` 0 | memory | | | | | |
| 50 on one member | jdbc | | | | | |
| 50 on 50 members | jdbc | | | | | |
| 20 with `expectedVersion` 0 | jdbc | | | | | |

### P-10 PostgreSQL: the idle cost of polling

Question: how many transactions does an idle, polling application cost the database? Related: section 5.9.

```bash
# working directory: week-08 ; jdbc only (verify on the Mac: Docker, container name coinledger-w08-db)
bash scripts/db-up.sh
for MODE in auto manual ; do
  bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --storage jdbc --lab --projection "$MODE"
  sleep 5
  B="$(dbsql "SELECT xact_commit FROM pg_stat_database WHERE datname = 'coinledger'")"
  sleep 10
  A="$(dbsql "SELECT xact_commit FROM pg_stat_database WHERE datname = 'coinledger'")"
  echo "mode=$MODE commits in 10 s: $((A - B))"
done
bash scripts/stop.sh all
```

PREDICTED: about 300 in `auto` mode (three reads per pass at about 10 passes per second) and close to 0 in `manual` mode, each plus the two statements of the measurement itself. Would be wrong when: `auto` shows about 0 (the worker is not polling: check `GET /lab/info`) or an order of magnitude more (another client, or a polling interval shorter than the default).

| Mode | Commits in 10 s | Statements per second (commits / 10) | Notes |
|---|---|---|---|
| auto | | | |
| manual | | | |

### P-11 Growth: memory and table size

Question: how much memory and disk does a given number of commands use? Related: section 5.8. Stop at 20000 events: a loop of `curl` can exhaust the 256 MB heap in memory mode at a few hundred thousand.

```bash
# working directory: week-08 ; 20000 events (200 members x 100) per configuration
bash scripts/stop.sh all ; bash scripts/start.sh --app eventsourced --lab
ps -o rss= -p "$(cat .run/eventsourced.pid)"                       # RSS before, kilobytes
m=1 ; while [ "$m" -le 200 ]; do grow 20801 "M$m" 1 100 ; m=$((m+1)); done ; catchup 20801 M200
ps -o rss= -p "$(cat .run/eventsourced.pid)"                       # RSS after
bash scripts/stop.sh all
# jdbc: the same load, then the table sizes (the password stays inside the container)
bash scripts/start.sh --app eventsourced --storage jdbc --lab ; labpost 20801 /lab/reset > /dev/null
m=1 ; while [ "$m" -le 200 ]; do grow 20801 "M$m" 1 100 ; m=$((m+1)); done ; catchup 20801 M200
dbsql "SELECT 'events', pg_size_pretty(pg_total_relation_size('coinledger.events')), count(*) FROM coinledger.events"
dbsql "SELECT 'history_view', pg_size_pretty(pg_total_relation_size('coinledger.history_view')) FROM coinledger.history_view LIMIT 1"
dbsql "SELECT 'wallet_view', pg_size_pretty(pg_total_relation_size('coinledger.wallet_view')), 'snapshots', pg_size_pretty(pg_total_relation_size('coinledger.snapshots'))"
bash scripts/stop.sh all
```

PREDICTED: memory-mode RSS grows by tens of megabytes (data about 20 MB plus heap slack, ESTIMATE); the `events` table with its four indexes is about 5 to 8 MB for 20000 rows, the history view of the same order or smaller (ESTIMATE). Would be wrong when: memory grows by hundreds of megabytes for 20000 commands (an unexpected retention) or the table is several times the estimate (bloat, or a larger default row width than assumed).

| Configuration | RSS KB before | RSS KB after | `events` size | `history_view` size | `wallet_view` + `snapshots` size | Notes |
|---|---|---|---|---|---|---|
| memory | | | n/a | n/a | n/a | |
| jdbc | | | | | | |

### P-12 The feedback loop: plain, architecture, Spring and database-gated tests

Question: how do the test classes of the event-sourced app differ in time? Related: section 6.

```bash
# working directory: week-08 ; offline only when every dependency is already in ~/.m2 (add --offline then); each command prints tests_run per app
time bash scripts/test.sh eventsourced --tests '*PlainTest'
time bash scripts/test.sh eventsourced --tests DependencyRulePlainTest
time bash scripts/test.sh eventsourced --tests EventSourcedContractTest
time bash scripts/test.sh eventsourced
time bash scripts/test.sh crud
bash scripts/db-up.sh ; time bash scripts/test.sh eventsourced --with-db        # the 30 gated tests run
```

PREDICTED: the plain subset and the architecture class need a few seconds of test time after Maven has compiled; each Spring-context class costs seconds more; the `--with-db` run adds seconds per database class and reports `skipped` 0 for the gated tests (without `--with-db` they count as skipped). Would be wrong when: the plain subset is not much faster than the full run in surefire-reported time, or the gated tests still count as skipped with the database up (the gate reads `CL_DB_PASSWORD` and the open port: check that the password file exists and that 127.0.0.1:20805 accepts connections).

| Command | `tests_run` | Wall seconds (`real`), run 1 | run 2 | run 3 | Surefire-reported test time | `skipped` | Notes |
|---|---|---|---|---|---|---|---|
| `--tests '*PlainTest'` (eventsourced) | | | | | | | |
| `--tests DependencyRulePlainTest` | | | | | | | |
| `--tests EventSourcedContractTest` | | | | | | | |
| all eventsourced tests | | | | | | | |
| all crud tests | | | | | | | |
| all eventsourced tests, `--with-db` | | | | | | | |

## 10. The million-user note (brief section 10)

Week 08 is not a million-user week. The lesson is structural: the WRITE side is a single-stream append (for one member, one writer wins a version and the others retry or fail), and the READ side scales separately and lags. Do not read any number of this document as a capacity figure. The pointers instead:

- Week 07 built the in-process event bus and the idempotent consumers this week builds on; here the log becomes the source of truth instead of a bounded diagnostic list, and the projector is an idempotent consumer with a checkpoint (see [../../week-07/README.md](../../week-07/README.md));
- the step that turns a stored event into a PUBLISHED one (the transactional outbox, change-data-capture, a saga that reacts to events) belongs to Week 10, and real brokers (partitions, consumer groups, redelivery, ordering per key) belong to Week 11; this week's projector polls the event table itself (17 section 8 item 4);
- what a million users would change first, in order, ASSUMED for a real programme and unmeasurable here: the single global advisory lock (it becomes an append per stream or per partition, with the unique `(member_id, version)` constraint kept as the guard: 17 section 8 item 3); the polling projector (it becomes a push or a log consumer with one checkpoint per consumer, several consumers building several read models); the read store (a separate, replicated store for the read model, which tolerates lag by design: ADR-005); unbounded reads (`/history` needs pagination); the snapshot interval (tuned to the real stream lengths, not the lab's 5); retention and privacy (events are never deleted, 17 section 8 item 6; the dedupe key lives for ever, 17 section 8 item 14); hot streams (a stream with many writers is a modelling error); and horizontal scaling of the application (the lab keeps the projector's held events and counters in one JVM, so a second instance would be a different lab);
- the two applications share their web stack and rules, so any measured difference between them should be traced to configuration (heap, logging, warm-up, the database) or to the extra work of section 4 before it is attributed to a style. The honest way to compare the two styles is the criterion list of ADR-001 and ADR-016: what each can answer (the balance as of a version, a duplicate command, a stale writer, proof that history equals balance: S08-11), what each costs in code, and only then speed, with the blank tables above.

When NOT to use event sourcing, in performance terms (the decision belongs to ADR-016 and [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)): when the domain is a balance with no need for history, replay, audit or temporal queries (the CRUD ledger is simpler and cheaper per command: 17 section 8 item 1), when readers cannot tolerate a stale read and cannot be pointed at the strong query, when streams are long and hot, or when the team cannot operate a projector and a rebuild. The lab shows the price in one sentence: every command now also feeds a second copy of the data through a loop that can fall behind.

## 11. Laptop limits, warm-up, GC and clocks

- One machine runs the JVM(s), the shell, the load generator and, for jdbc experiments, a container runtime with a Linux virtual machine. CPU time, the thermal state and background tasks move results by tens of percent between runs (ESTIMATE). Compare medians of at least three runs; ignore a single maximum.
- Docker Desktop on the Mac stores the volume inside a virtual machine: `fsync`, file-system caching and the 512 MB `mem_limit` of the database container behave differently from a server. A commit that is fast on your Mac and slow on another (or the reverse) says nothing about the design (A-10).
- Warm-up: the first requests after a start run interpreted or lightly compiled code and load classes (the JSON mapper, the JDBC driver, the Hikari pool); discard at least 25 and, for a careful measurement, 500.
- Garbage collection: the default heap is 256 MB (`CL_HEAP`); the in-memory stores and the read model keep everything, so heap use grows with the event count (section 5.8). A larger heap changes the pauses, not the design: change one thing at a time (`--heap 512m`) and record it.
- Clocks: `curl -w '%{time_total}'` is the client's wall clock including connection set-up on a fresh connection (a new connection per invocation: microseconds on loopback, ESTIMATE). A keep-alive load tool would not; do not compare numbers from different tools. The millisecond clock of `catchup` is `perl`'s, started after each `curl`, so the catch-up numbers include the `curl` start-up and the 25 ms poll step.
- Timer granularity: `Thread.sleep(pollMillis)` and the shell `sleep` are quantised by the operating system; a `poll-ms` of 20 will not give a staleness of exactly 10 ms on average.
- Run the apps one experiment at a time: when both apps, the database and the load generator run, they compete for the same CPU, and a burst is a competition test, not a style test.
- Do not record JFR files or take heap dumps of a JVM and share them: a JFR recording includes the initial environment variables of the process and a heap dump holds every string in memory, so in jdbc mode the environment of the JVM, and therefore the file, contains the database password (`CL_DB_PASSWORD`); `ps eww` of the same user shows it as well (17 section 8 item 17 describes the wider residual risk). The in-memory configurations have no secret, but the habit is the point; see [12-SECURITY.md](12-SECURITY.md).

## 12. Checklist before believing a number

1. The prediction was written before the run.
2. Exactly the apps the experiment names were running, with the stated storage, projection mode, snapshot interval and heap, and `--lab` only for the experiments that need a reset; `GET /lab/info` confirmed it.
3. The first 25 requests were discarded and the run was repeated at least three times.
4. Every answer in the sample had the stated status: the status histogram is part of the result, and `GET /lab/reconcile` says `consistent` true after the projector caught up.
5. The same tool, the same machine state (power, nothing else heavy) and the same data (after a reset) were used for every row of one table.
6. For a comparison between the two apps: the extra work of section 4 was considered, the effective configuration was the same, the pair compared was a fair one (memory with memory), and the difference exceeds the run-to-run variation of one app. Even then it says nothing about a style without a stated criterion.
7. For a jdbc measurement: `GET /lab/info` said `"storage":"jdbc"`, the database was healthy, and no `500` appeared in the sample (a 500 is a failure to investigate, with the SQLSTATE in `.run/eventsourced.log`).
8. For a lag measurement: `projectionMode` was `auto` and `projectionPaused` false.
9. The machine notes of section 14 are filled in.
10. No environment dump, heap dump, recording or log with a secret was copied into the notes.

## 13. Summary of predictions (all PREDICTED, none measured)

| ID | Prediction | Would be wrong when |
|---|---|---|
| P-01 | memory event-sourced and CRUD start within about a second of one another; jdbc adds a few hundred milliseconds to a second; resident memory of the same order | one start is a multiple of the others, or class counts differ by thousands |
| P-02 | (event-sourced, memory) and (CRUD, memory) medians agree within run-to-run noise; jdbc is higher by about 3 to 8 ms | A and B differ by more than their own spread over three runs, or C is not higher than A |
| P-03 | `/wallet` and `/balance` flat in stream length with snapshots on; `/history` grows with the entries; `/members` flat | `/history` flat in entries, or `/wallet` of the long stream slower than the short one |
| P-04 | median catch-up about half the poll interval plus the measurement overhead; maximum about the interval plus overhead; jdbc shifts right by the pass cost | catch-up does not move with `poll-ms`, or a `timeout` appears |
| P-05 | pass time proportional to events applied; memory drain of 5000 events about 5 s (limited by the sleep), jdbc about 15 s | memory drain far below 5 s, or a per-event cost that grows |
| P-06 | with snapshots off `/wallet` and `earn` grow about linearly with the stream length; with `every` 5 flat; `asOfVersion` grows with its version at every setting | flat curve with snapshots off, or a growing curve with `every` 5 |
| P-07 | reconcile time about linear in total events; `consistent` true after catch-up | flat time, or `consistent` false after a clean catch-up |
| P-08 | rebuild linear in events; the lab status call waits for the lock, commands and reads do not | status returns at once, or a command stalls behind the rebuild |
| P-09 | one stream: some 409 once writers exceed 3 and never a repeated version; many streams: all 201; shared `expectedVersion`: exactly one winner | a repeated or skipped version, a 409 across members, or two winners |
| P-10 | about 300 commits in 10 s in `auto` mode (30 per second), about 0 in `manual` | about 0 in `auto`, or an order of magnitude more |
| P-11 | tens of MB of heap per 20000 events in memory mode; 5 to 8 MB for the events table in jdbc mode | hundreds of MB, or several times the table estimate |
| P-12 | plain and architecture tests cost seconds; Spring classes dominate; the plain subset is an order of magnitude faster in test time; `--with-db` runs the 30 gated tests | the plain subset is not faster, or the gated tests stay skipped with the database up |

The headline, restated: event sourcing costs a replay on every load (flattened by snapshots), an append that serialises per stream (and, in this lab's jdbc mode, globally), a second copy of the data that lags (made visible by `stale`), and storage that only grows; it repays them in history, replay, idempotency, version checks, rebuild and time travel. At this scale none of it is predicted to move the request time in memory mode; the configurations with a predicted visible cost are the database (extra statements and a commit per command) and a long stream with snapshots off.

## 14. Machine notes and results log (BLANK: fill from your own runs)

| Item | Value |
|---|---|
| Date | |
| Mac model, chip, RAM | |
| macOS version | |
| JDK (`java -version`) | |
| Maven (`mvn -v`) | |
| Docker and Compose versions, PostgreSQL image digest | |
| Heap (`CL_HEAP` or `--heap`) | |
| Power, other applications running | |
| Effective Tomcat thread settings seen (A-08) | |
| Which apps ran together in each experiment | |
| Storage, projection mode and snapshot interval per experiment (from `GET /lab/info`) | |
| Experiments run (P-01 .. P-12) and anything that deviated | |
| Prediction that was wrong and the hypothesis that explained it | |
