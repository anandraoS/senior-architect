# 19 - Capacity planning (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. Nothing here was measured. Every number is ESTIMATE (a reasoned guess), ASSUMPTION (an input chosen by the author), ILLUSTRATIVE (a worked example built from stated assumptions), PREDICTED (derived by arithmetic from constants or counts read from the code) or COUNTED BY READING (a file, line or statement count taken by reading the generated sources with `find`, `wc` and `grep`; indicative, line counts include comments and blank lines). None of it is a benchmark, a price, a staffing recommendation or a service level that any team or system achieved. The loyalty programme, the members and the team are fictional. Result tables are BLANK. Where a figure depends on Spring Boot 4.0.0, Tomcat 11, the JDK, Maven, PostgreSQL 16 or the hardware it is UNVERIFIED and "verify on the Mac". This document makes NO claim that the event-sourced app is faster or slower than the CRUD baseline: neither was measured; the event-sourced app does more work per command (a read of the stream, an append in a transaction that first takes an advisory lock, and later an asynchronous projection of the same event), which is stated as a PREDICTED direction with its reasoning in section 3. Its subject is (1) the work one command and one read cost, counted in SQL statements; (2) the serialisation points the code makes derivable, above all the one advisory lock that serialises every append; (3) the projector as a queue consumer (lag, drain time, rebuild time); (4) the growth of a table that is never deleted from; and (5) the people and concept cost of the structure. Known defects are cited as "17 section 8 item N".

Related: [10-TESTING.md](10-TESTING.md) (recounts the declared tests), [11-PERFORMANCE.md](11-PERFORMANCE.md) (load procedures and blank result tables), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md](adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [adr/ADR-006-pull-based-projector-with-checkpoint.md](adr/ADR-006-pull-based-projector-with-checkpoint.md), [adr/ADR-008-projection-rebuild-and-reconciliation.md](adr/ADR-008-projection-rebuild-and-reconciliation.md), [adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), and the foundation model [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), which Week 15 applies in full (named here in prose only).

## 1. Applicability of the capacity model

[../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) is the reusable model (headings "Little's Law", "Connection budget across replicas, workers and administrative headroom", "Cache hit ratio and read/write mix", "Queue growth and drain time", "Sensitivity analysis", "Why laptop numbers diverge from production", "Blank measured-results templates"). Week 08 uses these parts:

| Model part | Used for in Week 08 |
|---|---|
| Little's Law (work in the system = arrival rate times time in the system) and the two bounds (pool bound, resource bound) | the append transaction as a single server behind the advisory lock (section 6); busy connections (section 4); retries on a version conflict |
| Connection budget across replicas, workers and administrative headroom | the fixed pool of 10 per application instance against `max_connections` (section 9) |
| Queue growth and drain time | the projector as a consumer of the event table: lag, drain after a pause, rebuild time (section 7) |
| Storage formula (records per day x bytes per record x overhead factor x retention) | the events table that is never deleted from, and the read model that duplicates it (section 10) |
| Sensitivity analysis (change one input at a time) | poll interval, batch, commit time, stream length, snapshot interval (sections 6 to 8) |
| Retry amplification | conflicts on a hot member and client retries (section 6.3) |
| Why laptop numbers diverge from production | every latency in this document is a one-machine guess; the memory mode has no I/O at all |
| Blank measured-results templates | section 13 |

Not used: cache hit ratio (the lab has no cache), checkout conversion and write fan-out, shards and replicas of a stock hot row (Week 14 and Week 15 hold those), and the graceful-degradation priorities of Week 12 and Week 15. Week 08 runs no load test and contains no load tool; scenario S08-04 checks correctness under 12 parallel redeems and asserts no rate. The procedure for any load test and the blank result tables are in [11-PERFORMANCE.md](11-PERFORMANCE.md).

## 2. What event sourcing changes in capacity terms

```mermaid
flowchart TD
  A["One earn or redeem command (jdbc mode, SIMULATED capacity picture)"] --> B["Load state: current version, snapshot lookup, stream tail: 3 statements"]
  B --> C["Command lookup by (member, commandId): 1 statement"]
  C --> D["Append transaction: advisory lock, command lookup, version check, next position, insert: 5 statements in one transaction"]
  D --> E["Snapshot upsert every k events: about 1/k statements"]
  D --> F["Later, on the projector thread: per event 4 statements plus a per-pass overhead of 3 to 4"]
  G["One read: /wallet 4 statements, /balance 3, /history 3"] --> H["Reads: the event table is touched by every request"]
```

The CRUD baseline does one in-memory update under a per-member lock per command and no SQL at all (memory only, known defect 2); a database CRUD ledger would do one `UPDATE` plus, if it keeps history, one `INSERT`. So the work per command differs by structure: the event-sourced app reads the stream, appends in a serialised transaction and projects afterwards. PREDICTED direction, reasoned: the event-sourced app does MORE database work per command than a database CRUD ledger with the same contract, roughly 13 statements per event (9 for the command plus 4 for the projection) against 2 to 3, and spreads it over two threads of control with a visible lag. That prediction would be wrong if the baseline's per-statement cost were so much higher than the event-sourced statements' that it flipped the sum (for example a CRUD ledger with a pessimistic lock held across a remote call), or if the statements of the event-sourced app are dominated by cheap index probes while the baseline's single update waits on a contended row. The measurement is blank (section 13). Runtime capacity (commands per second) is NOT decided by the choice between the two apps in this lab, because they run in different storage regimes (the baseline has no database); what this document derives is the shape of the limits of the event-sourced app: the one lock, the fixed pool, the single projector.

## 3. Counted inputs (COUNTED BY READING with `find`, `wc` and `grep`; indicative)

| Quantity | event-sourced app | CRUD baseline | shared contract |
|---|---|---|---|
| main source files (`*.java` under `src/main/java`) | 64 | 14 | 4 files (test sources) |
| main source lines (all lines, with comments and blank lines) | 5,674 | 1,777 | 2,230 |
| main resource lines (`application.properties`, schema script) | 95 (39 properties file, 56 schema script) | 20 | not applicable |
| test source files (including helpers and fakes) | 33 | 7 | not applicable |
| own declared `@Test` methods (as declared in the common brief; [10-TESTING.md](10-TESTING.md) recounts, all PREDICTED to pass, none executed) | 314 | 48 | `LedgerContract` 43 (both apps), `EventSourcingContract` 32 (event-sourced only) |
| tests run including the shared contract suites | 389 | 91 | counted once: 75 |
| plain tests (no Spring, no database) | 243 (domain 27, application 142, memory adapters 22, web 26, config 11, architecture 15) | 34 | not applicable |
| Spring-context tests among the own tests | 46 (`EventSourcedBehaviourTest` 36, `EventSourcedLabOffTest` 5, `EventSourcedJdbcBehaviourTest` 5, the last PostgreSQL-gated) plus the 75 contract tests inherited by `EventSourcedContractTest` | 14 (`CrudFlawTest` 10, `CrudLabOffTest` 4) plus the 43 inherited by `CrudContractTest` | not applicable |
| PostgreSQL-gated tests (skipped without `CL_DB_PASSWORD` and an open 127.0.0.1:20805) | 30 (25 adapter tests, 5 behaviour tests) | 0 | 0 |
| scenarios and declared assertions | 12 scenarios, 688 assertions in total (S08-02 has 284, S08-12 has 72) | shared | not applicable |
| database objects | 5 tables, 1 sequence, 8 indexes (`events`: primary key, unique `event_id`, unique `(member_id, version)`, unique `(member_id, command_id)`; one primary key each for `snapshots`, `wallet_view`, `history_view`, `projector_checkpoint`) | none | not applicable |

Main lines of the event-sourced app by package (COUNTED BY READING): `domain` 320, `application` 1,499, `application.port` 398, `adapter.memory` 393, `adapter.jdbc` 699, `web` 1,583, `config` 744, root class 38. Baseline: root package 777 (6 files), `web` 924 (6 files), `config` 76 (2 files). The event-sourced app is 3.2 times the lines and 4.6 times the files of the baseline for the same HTTP contract; the extra code is mechanism (stores, projector, retry, snapshots, upcasting, reconciliation) and a larger lab surface (`LabController` has 395 lines against 130 in the baseline). Structure costs more than it saves at this size (17 section 8 item 1).

### 3.1 SQL statements per request (COUNTED BY READING from the handler, the query service, the controllers and the jdbc adapters; jdbc mode; one statement is one round trip; the `JdbcClient` calls outside a transaction template run in autocommit)

| Path | Statements | Breakdown |
|---|---|---|
| `earn` or `redeem`, member with events, no conflict, no replay | 9 | state load 3 (current version, snapshot lookup, stream tail); command lookup 1; append transaction 5 (advisory lock, command lookup, current version, `nextval`, insert); plus 1 snapshot upsert on every k-th event |
| first `earn` of a new member | 7 | current version 1 (head 0, no snapshot lookup, no tail); command lookup 1; append transaction 5 |
| `redeem` for a member without events | 1 | current version, then 404 `member_not_found` |
| replay of an applied command (200, `Idempotent-Replay: true`) | 7 | state load 3; command lookup 1; the balance at the original version 3 (current version, snapshot lookup, stream tail); nothing appended |
| a conflicting attempt (the store answers `Conflict`) | 7 per attempt | state load 3; command lookup 1; the append transaction stops after 3 statements (lock, command lookup, current version) and returns `Conflict`; up to 3 attempts in total without `expectedVersion` |
| `GET /wallet` | 4 | existence 1; current version 1; snapshot lookup 1; stream tail 1 |
| `GET /wallet?asOfVersion=N`, N at least 1 | 5 | existence 1; head version for the range check 1; current version 1; snapshot lookup 1; stream tail up to N 1 (N = 0 costs 2) |
| `GET /balance` | 3 | existence 1 (events); wallet row 1 (`wallet_view`); head version 1 (events) |
| `GET /history` | 3 | existence 1 (events); history rows 1 (`history_view`); head version 1 (events) |
| `GET /members` | 1 | `SELECT DISTINCT member_id FROM events` (reads the whole table's member column: O(events), not for load) |
| projector pass with no new events | 3 | checkpoint read; range read after the checkpoint; head position |
| projector pass with n new events (n at least 1) | 4 + 4n | checkpoint read, range read, head position, checkpoint upsert, plus per event: last projected version 1, wallet row 1, read-model append transaction 2 (history insert, wallet upsert) |
| `GET /lab/reconcile` | 1 + 4M for M members | member list once, then per member wallet row, history rows, snapshot, full stream; reads every event and every history row (known defect 13) |

The memory mode has no statements: its stores are in-process maps behind one monitor per store, and every figure of sections 5 to 10 that mentions statements applies to jdbc mode only. Every read, including the two read-model reads, touches the `events` table (existence check and head version); see [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) comparison CMP-09. Total work per stored event is about 9 + 4 = 13 statements plus the pass overhead 4 / n spread over the n events of a pass (PREDICTED by counting), and a poller that has nothing to do still spends 3 statements per pass: at the default poll interval of 100 ms that is at most 30 idle statements per second (a pass takes time too, so slightly fewer; PREDICTED).

Where a count could be wrong: statements counted at the adapter level; the JDBC driver, the pool and the transaction template may add round trips (begin, commit) that are not counted here, and `JdbcClient` may issue none; verify on the Mac by comparing the transaction counter of PostgreSQL before and after a burst (section 13.6).

## 4. Workload model for a notional loyalty programme (ILLUSTRATIVE, ASSUMPTIONS)

The lab has no traffic. To make the capacity questions concrete, assume a fictional programme that the lab's structure could grow into. The member id pattern `^M[0-9]{1,6}$` allows 1,111,110 distinct ids, so one million members is the largest round number that fits the identifier space.

| ID | Quantity | Value | Label |
|---|---|---|---|
| W1 | Registered members | 1,000,000 | ASSUMPTION |
| W2 | Active members per day | 5 percent, 50,000 | ASSUMPTION |
| W3 | Commands per active member per day | 2 | ASSUMPTION |
| W4 | Share of commands that store an event (the rest are 4xx rejections or replays) | 97 percent | ASSUMPTION |
| W5 | Share of the day's commands in the busiest hour | 12 percent | ASSUMPTION |
| W6 | Peak-minute factor over the busiest-hour average | 3 | ASSUMPTION |
| W7 | Reads per command (mostly `/balance`, some `/history`, few `/wallet`): 5 balance, 2 history, 1 wallet | 8 | ASSUMPTION |
| W8 | Share of commands that are client retries of an applied command (replays) | 1 percent | ASSUMPTION |
| W9 | Mean events per member stream after three years | about 100 | ASSUMPTION |
| W10 | Longest stream (a heavy member) | 10,000 events | ASSUMPTION |

Derived (PREDICTED arithmetic): commands per day = 50,000 x 2 = 100,000; events per day = 100,000 x 0.97 = 97,000; events per year = 97,000 x 365 = 35.4 million; busiest-hour commands = 100,000 x 0.12 = 12,000, which is 12,000 / 3,600 = 3.33 commands per second; peak-minute rate = 3.33 x 3 = 10 commands per second, so lambda_peak = 10 commands per second and about 9.7 events per second. Reads at peak = 10 x 8 = 80 per second. Mean stream length check: 35.4 million events over 1 million members is 35 events per member per year, about 106 after three years (consistent with W9).

Busy connections at peak by Little's Law (L = lambda x W; ILLUSTRATIVE): statements per second at peak = commands 10 x 9 = 90, projection 9.7 x 4 = 39, idle and per-pass overhead at most 30, reads 80 x 3.125 = 250 (the mean of 5 balance reads of 3, 2 history reads of 3, 1 wallet read of 4: (15 + 6 + 4) / 8 = 3.125), total about 409 statements per second. With an assumed 0.5 ms per statement on loopback (ASSUMPTION; the commit of the append transaction is separate, section 6), the average number of busy connections is L = 409 x 0.0005 = 0.2. The pool of 10 is 50 times larger than the average demand at this load; the pool matters only when something holds connections for long (the advisory lock wait, section 5) or when load is far above the notional peak.

Identifier width (PREDICTED by reading): the event id is `EV-` plus the global position formatted with `%06d`, which pads to six digits but never truncates. The first 999,999 events fit six digits; at 97,000 events per day that is about 10 days, after which ids have seven or more digits, which no longer match the pattern `^(EV|TX)-[0-9]{6}$` of the shared contract and are rejected as 400 `invalid_request` by the lab's own `eventId` parameter check (see section 10).

## 5. Where the serialisation points are (READ FROM THE CODE)

| Point | Where | What it serialises | Held while |
|---|---|---|---|
| advisory lock `pg_advisory_xact_lock(8008)` (one constant key, database-wide) | `JdbcEventStore.append` and `reset` | every append of every member and of every application instance that uses the database, and the lab reset | the whole append transaction: the lock, the command lookup, the version read, `nextval`, the insert and the commit; waiting appenders hold a pool connection while they wait |
| per-member optimistic version | the version comparison in the append and the unique constraint `(member_id, version)` | two writers on the SAME member | the window between loading the state and appending (not a lock: the loser gets `Conflict`) |
| in-memory store monitors | `InMemoryEventStore`, `InMemorySnapshotStore`, `InMemoryReadModelStore`, `InMemoryCheckpointStore`: one `synchronized` lock object per store | every operation on that store | a few map operations, no I/O (memory mode only) |
| projector lock | `ProjectionService`: one `ReentrantLock` for `step`, `deliver`, `rebuild`, `status` and `resetAll` | every projector operation inside one JVM, also the lab status read | one pass (up to `batch` events) or the whole replay of a rebuild |
| worker pass lock | `ProjectionWorker`: `passLock`, held for the pause check plus one pass | a pass against `pause()`, which waits at most 2,000 ms for it | one pass |
| HikariCP pool | `JdbcWiring`: at most 10 connections (a constant, not a property), `connectionTimeout` 3,000 ms | every statement of every thread, commands, reads and the projector alike | one statement; the whole transaction for the append and the read-model append |
| Tomcat request threads | the servlet container (default pool size UNVERIFIED, commonly 200) | concurrent requests | the request duration |
| CRUD baseline per-member lock | `synchronized (account)` in `LedgerService` | two requests on the same member (no lost update in memory, known defect 2) | memory operations |

Reads (`/wallet`, `/balance`, `/history`, `/members`) never take the advisory lock or the projector lock in the paths read here; they take pool connections only. A read can therefore be slowed by write overload through the shared pool (there is no bulkhead between commands, reads and the projector), and `GET /lab/projection/status` blocks while a rebuild holds the projector lock (PREDICTED by reading `ProjectionService.status`; verify on the Mac).

## 6. The append ceiling and the advisory lock

### 6.1 The model

An append is one transaction of 5 statements behind one global lock, so the appends of the whole database form a single-server queue. Let t_stmt be the time of one statement (round trip plus execution), t_commit the time of the commit (a log flush), and H_append = 5 x t_stmt + t_commit the time the lock is held (the lock wait itself is queueing time, not service time). Then the maximum sustainable append rate of the database is 1 / H_append, the utilisation of the lock is rho = lambda_events x H_append (Little's Law for one server, [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) heading "Little's Law"), and the pool imposes a second bound: the connection hold time per command is about 4 x t_stmt (three statements of the state load and the command lookup) plus H_append, so the pool bound is 10 / (4 x t_stmt + H_append). Two bounds always apply and the lower one is the ceiling (heading "Little's Law", the two-bounds rule).

### 6.2 Worked table (ILLUSTRATIVE; every H is built from ASSUMPTIONS; lambda_events = 9.7 per second from section 4)

| Case (ASSUMPTION) | t_stmt (ms) | t_commit (ms) | H_append (ms) | Ceiling 1 / H (per second) | rho at 9.7 per second | Headroom (ceiling / 9.7) | Pool bound 10 / (4 x t_stmt + H) |
|---|---|---|---|---|---|---|---|
| loopback, fast local disk | 0.4 | 1 | 3.0 | 333 | 0.029 | 34 | 10 / 0.0046 = 2,174 |
| loopback, slower flush | 0.4 | 3 | 5.0 | 200 | 0.049 | 21 | 10 / 0.0066 = 1,515 |
| loopback, slow or networked storage | 0.4 | 8 | 10.0 | 100 | 0.097 | 10 | 10 / 0.0116 = 862 |
| database in another zone | 2.0 | 5 | 15.0 | 66.7 | 0.146 | 6.9 | 10 / 0.0230 = 435 |
| stressed database (contended disk, busy CPU) | 4.0 | 10 | 30.0 | 33.3 | 0.291 | 3.4 | 10 / 0.0460 = 217 |

Reading. In every row the lock bound is lower than the pool bound, so the lock is the ceiling: the advisory lock, not the pool, limits the appends (known defect 3), and it limits the whole database whatever the number of application replicas. At the notional peak the headroom is between 3.4 and 34 times; the lock is irrelevant at this load and decisive at a thousand times the load. The surprising term is t_commit: five statements are cheap, the log flush is not, and it is a property of the storage that a laptop (an SSD behind a virtualisation layer, [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) heading "Why laptop numbers diverge from production") reports unrepresentatively.

Million-user thought experiment (ILLUSTRATIVE, theoretical, never run; the structural lesson of brief section 10). Take the foundation's Case A shape: 1,000,000 active sessions each issuing one request every 20 seconds is 50,000 requests per second; say 95 percent are reads and 5 percent commands: 2,500 commands per second and 47,500 reads per second (ASSUMPTIONS). The per-member write contention is negligible (2,500 commands per second over a million streams is 0.0025 per member per second, section 6.3), but the global lock would have to serve 2,500 appends per second, which needs H_append of at most 0.4 ms: five statements and a flush in 0.4 ms is not credible, so the write side has to leave the global lock behind (a per-stream guard and a projector that does not depend on commit order, [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) comparison CMP-08). The reads would cost 47,500 x 3.125 = 148,000 statements per second, all on the same database in this design: the read side needs caching and replicas ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) headings "Cache hit ratio and read/write mix" and the replica estimate) and a read model whose `headVersion` does not come from the event table. The write side is a single-stream append, one writer per member wins; the read side scales separately and lags. The outbox and the saga that publish a stored event are Week 10, brokers are Week 11, and the in-process bus and idempotent consumers this week builds on are Week 07 (named in prose only).

### 6.3 Optimistic conflicts and the bounded retry

A conflict happens when another command on the SAME member is appended between this command's state load and its append. With lambda_m commands per second on one member and a load-to-append window W_la, the probability of a conflict per attempt is about p = lambda_m x W_la (ASSUMPTION: independent arrivals, small p). The handler without `expectedVersion` makes at most 3 attempts IN TOTAL, so the expected number of attempts is 1 + p + p squared and the probability that all three conflict (answer 409 `version_conflict`) is p cubed. With `expectedVersion` there is no retry: a stale belief is a 409 at once.

| Per-attempt conflict probability p | Expected attempts 1 + p + p^2 | Probability of a 409, p^3 | Situation (ASSUMPTION) |
|---|---|---|---|
| 0.0000001 | 1.0000001 | 1e-21 | a typical member: 2 commands per day (2.3e-5 per second) and W_la 5 ms give p of 1.2e-7 |
| 0.01 | 1.0101 | 1e-6 | a member that issues 2 commands per second |
| 0.10 | 1.11 | 0.001 | 20 commands per second on one member |
| 0.25 | 1.3125 | 0.0156 | 50 commands per second (a script or a bot) |
| 0.50 | 1.75 | 0.125 | 100 commands per second: one member saturates itself |

Reading. Contention is a per-member property, so for a population of members it is almost always negligible; what hurts is a single hot stream (a shared account, a bot). The window W_la grows with the stream tail that must be loaded (section 8), so a long stream without snapshots makes ITS OWN conflicts more likely. Retry amplification of the clients (the foundation's retry formula: with p and r retries the expected attempts are 1 + p + ... + p^r) multiplies on top, so clients that retry 409 must refresh their belief first (an `expectedVersion` retry with the same value can never succeed until the stream moves).

### 6.4 The overload shape

Above the ceiling the appenders queue at the lock, and each waiting appender holds one pool connection. With the ILLUSTRATIVE ceiling of 200 appends per second and a burst at 400 per second, the queue grows by 200 per second; ten waiters exhaust the pool of 10 after about 10 / 200 = 0.05 seconds. From then on every other statement (reads, the projector, state loads of new commands) waits for a connection for up to the 3,000 ms `connectionTimeout`, then fails with a pool timeout that surfaces as a store failure, 500 `internal_error` (PREDICTED by reading `JdbcWiring` and the exception mapping; verify on the Mac). The first failures therefore appear about 3 seconds after saturation, reads fail together with writes (no bulkhead), and clients that retry the failures raise the offered load exactly when capacity is gone. The controls are bounded admission in front of the app (a limit on concurrent commands below the pool size), a separate small pool or a separate instance for the projector, a lower connection timeout than the request timeout, retry budgets with jitter, and load shedding with an explicit 429 or 503 ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) headings "Retry amplification" in Little's Law and "Graceful degradation priorities"); none is built in Week 08.

### 6.5 Sensitivity (one input at a time, ILLUSTRATIVE, from the second row of 6.2: H 5.0 ms, ceiling 200 per second)

| Change | Effect |
|---|---|
| halve t_commit from 3 to 1.5 ms | H 3.5 ms, ceiling 286 per second (+43 percent) |
| double t_commit from 3 to 6 ms | H 8.0 ms, ceiling 125 per second (-37 percent) |
| double t_stmt from 0.4 to 0.8 ms | H 7.0 ms, ceiling 143 per second (-29 percent) |
| a second application replica | the ceiling does not move: the lock is in the database |
| remove the lock (design change, not built) | the ceiling becomes the pool and the database; the polling projector would need commit-order delivery (change-data-capture) to stay correct |

The dominant input is t_commit, then t_stmt; the number of replicas is irrelevant to this bound.

## 7. Projection lag (the projector as a consumer; formulas of the foundation heading "Queue growth and drain time")

### 7.1 The model

The worker thread loops: run one pass (if not paused), then sleep `poll-ms`, whether or not events remain. A pass takes T_pass(0) = 3 x t_stmt when there is nothing to do, and T_pass(n) = 4 x t_stmt + n x 4 x t_stmt for n new events (section 3.1). With t_stmt = 0.4 ms (ASSUMPTION): T_pass(0) = 1.2 ms and T_pass(n) = 1.6 + 1.6 n ms. One cycle is T_pass + poll-ms, so the maximum sustainable projection rate with p = `poll-ms` and b = `batch` is mu_p = b / (T_pass(b) + p) events per second. The projector is stable only while lambda_events < mu_p. The ranges accepted by `StartupChecks` are 10 to 5000 ms for `poll-ms` and 1 to 1000 for `batch`.

### 7.2 Worked table (ILLUSTRATIVE; lambda_events = 9.7 per second from section 4)

| poll-ms p | batch b | T_pass(b) (ms) | Cycle (ms) | mu_p (events per second) | rho_p = 9.7 / mu_p | Reading |
|---|---|---|---|---|---|---|
| 100 (default) | 100 (default) | 161.6 | 261.6 | 382 | 0.025 | comfortable |
| 10 | 100 | 161.6 | 171.6 | 583 | 0.017 | comfortable, at the price of about 89 idle passes per second (about 270 statements per second) |
| 1000 | 100 | 161.6 | 1,161.6 | 86 | 0.113 | comfortable; mean staleness 0.5 s |
| 5000 | 100 | 161.6 | 5,161.6 | 19.4 | 0.50 | the maximum interval halves the headroom: a 2x burst saturates it |
| 100 | 1 | 3.2 | 103.2 | 9.69 | 1.00 | at the limit: any burst grows a backlog that never drains |
| 100 | 10 | 17.6 | 117.6 | 85.0 | 0.114 | comfortable |
| 100 | 1000 | 1,601.6 | 1,701.6 | 588 | 0.017 | comfortable, but one pass holds the projector lock for 1.6 s |
| 10 | 1 | 3.2 | 13.2 | 75.8 | 0.128 | comfortable |
| 5000 | 1000 | 1,601.6 | 6,601.6 | 151 | 0.064 | comfortable, long staleness |

The sleep after every pass is the dominant structural cost: with a backlog the worker still sleeps `poll-ms` between passes, so a small batch with a long interval can fall behind a modest arrival rate (the row with p 100 and b 1 sits exactly at the notional peak). The configured defaults sit far from every edge at this workload; the table shows which two settings to change together if the workload grows.

### 7.3 Staleness window at light load (the interval a reader can see `stale` true; ILLUSTRATIVE)

With few events per pass, T is about 3.2 ms. The mean wait of an event for the next pass is half the sleep, so the mean staleness is about p / 2 + 3.2 ms and the maximum about p + 3.2 ms (plus a pass already in progress):

| poll-ms | Mean staleness (ms) | Maximum staleness (ms) |
|---|---|---|
| 10 | 8.2 | 13.2 |
| 100 (default) | 53.2 | 103.2 |
| 1,000 | 503.2 | 1,003.2 |
| 5,000 | 2,503.2 | 5,003.2 |

Replica lag, a cache or a client's polling interval add to these (see [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section "Consistency and staleness in the cloud"). Scenario S08-05 makes the staleness visible on purpose (pause, write, `/wallet` already right, `/balance` old with `stale` true, resume); the contract suites poll `/balance` every 25 ms for at most 5 seconds.

### 7.4 Drain time after a pause or an outage (ILLUSTRATIVE arithmetic with mu_p = 382 per second from the first row of 7.2)

Backlog B = lambda x t; drain time = B / (mu_p - lambda), the foundation's formula. A long outage uses the DAILY AVERAGE rate (97,000 events per day is 1.12 events per second), not the peak.

| Situation | Arrival rate | Backlog B | Drain time | `stale` true meanwhile for |
|---|---|---|---|---|
| projector paused 60 s at the peak | 9.7 per second | 582 events | 582 / (382 - 9.7) = 1.6 s | members with unprojected events |
| projector down 1 hour at the peak | 9.7 per second | 34,920 | 34,920 / 372.6 = 94 s | the same |
| projector down 24 hours at the daily average | 1.12 per second | 97,000 | 97,000 / 380.9 = 255 s | the same |
| the same 24 hours with poll 5000 ms, batch 100 (mu_p 19.4) | 1.12 per second | 97,000 | 97,000 / 18.3 = 5,300 s (88 minutes) | the same |

Reading. Catch-up is fast at the default settings and slow at the maximum poll interval, because the sleep after every pass is paid per batch. A worker that is alive but failing (it counts failures and swallows them, 17 section 8 item 20) produces the same backlog with no alarm unless `lagEvents` is watched.

### 7.5 Rebuild time (ILLUSTRATIVE; `POST /lab/projection/rebuild`)

A rebuild clears the read model and the checkpoint and replays the whole event table in position order in batches of `batch`, WITHOUT a sleep between batches, while holding the projector lock for the whole replay. Per event it costs 4 x t_stmt = 1.6 ms, per batch one range read of 0.4 ms: the rebuild rate is about 1 / (0.0016 + 0.0004 / 100) = 623 events per second, and it is a single thread using one connection at a time.

| Events replayed | Rebuild time (ILLUSTRATIVE) |
|---|---|
| 100,000 | 160 s (about 2.7 minutes) |
| 1,000,000 | 1,604 s (about 27 minutes) |
| 35.4 million (one year of the notional workload) | 56,800 s (about 15.8 hours) |
| 106 million (three years) | 170,000 s (about 47 hours) |

While it runs: the projector is paused (the lock is held), `/lab/projection/status` blocks, the read model is empty at the start and fills member by member, so `/balance` shows balance 0 with `stale` true for members not yet replayed (a member with events and nothing projected: balance 0, `asOfVersion` 0), commands and `/wallet` are unaffected, and the rebuild adds about 2,490 statements per second (623 x 4) to the database, four times the notional peak statement rate of section 4. A production rebuild needs a shadow read model built beside the live one and a switch at the end (not built, 17 section 8 item 12), or an incremental design.

### 7.6 Reconciliation cost (ILLUSTRATIVE)

`GET /lab/reconcile` replays EVERY stream in full on every call: 1 + 4M statements for M members and a read of every event and every history row (section 3.1, known defect 13). For one million members that is 4,000,001 statements, about 1,600 seconds at 0.4 ms each (27 minutes), plus reading 35.4 million events and as many history rows for one year of data. It is a lab tool and must never be a production health check; a production design samples members, reconciles incrementally from a watermark, or runs on a replica.

## 8. Snapshots and the cost of loading a stream

### 8.1 The model

Every command and every `/wallet` read loads the state: one statement for the current version, one for the snapshot, one for the stream tail. The tail is `v mod k` events when snapshots are on at interval k (at most k - 1, mean about (k - 1) / 2) and `v` events when they are off (`coinledger.snapshot.every=0`). With c_row = 5 microseconds per loaded event (ASSUMPTION: transfer, deserialisation, upcast and fold) and about 125 bytes per event (ASSUMPTION: the payload is 37 to 41 characters plus the other columns), the load costs about 1.2 ms (three statements) plus the tail times c_row. The state load is OUTSIDE the advisory-lock transaction, so a long tail does not lengthen the lock hold time; it lengthens the command's own latency and the window W_la of section 6.3.

### 8.2 Worked table (ILLUSTRATIVE)

| Stream length v | No snapshots | Interval 5 (default) | Interval 1000 |
|---|---|---|---|
| 1 (a new member) | 1 row, 0.005 ms | 1 row | 1 row |
| 100 (the notional mean) | 100 rows, 0.5 ms, 12.5 KB | at most 4 rows (0.02 ms) | 100 rows, 0.5 ms (no snapshot yet) |
| 1,000 | 1,000 rows, 5 ms, 125 KB | at most 4 rows | 0 to 999 rows, mean about 500 (2.5 ms) |
| 10,000 (the notional heaviest member) | 10,000 rows, 50 ms, 1.25 MB per command and per `/wallet` read | at most 4 rows | 0 to 999 rows, mean about 500 (2.5 ms) |

The interval-5 snapshot costs one upsert per 5 events (0.2 extra statements per command, about 0.08 ms) and one extra read per load; at 100 events the saving is 0.5 ms per command, at 10,000 events 50 ms per command. A heavy member without snapshots has a W_la near 50 ms, ten times the 5 ms of section 6.3, so ITS conflict probability is ten times higher. Snapshot storage is one row per member (ESTIMATE 60 bytes with overhead, 60 MB for one million members; a snapshot is replaced, not accumulated). The risks that come with a snapshot are not capacity: it is best effort (17 section 8 item 10) and a corrupted one can be copied forward (17 section 8 item 19).

## 9. Connection budget

### 9.1 The rule

Total connections = (instances x pool size) + administrative sessions + other tools, and it must stay below the database's limit minus the connections it reserves for superusers. In this lab the pool size is a CONSTANT of 10 per application instance (`JdbcWiring`, not configurable by a property) and `connectionTimeout` is 3,000 ms. Everything else below is an ASSUMPTION:

| Input | Symbol | Value (ASSUMPTION) | Note |
|---|---|---|---|
| database connection limit | M | 100 | the PostgreSQL default is commonly 100 (UNVERIFIED; the compose file read here sets no explicit limit) |
| connections reserved for superusers | S | 3 | commonly 3 (UNVERIFIED) |
| pool size per application instance | P | 10 | read from the code |
| administrative and monitoring sessions | A | 10 | a psql session, a dashboard, a backup job |
| other tools (migration runner, reporting, a second app) | B | 10 | the CRUD baseline counts here if it connects (UNVERIFIED; this document did not establish that it does) |

The budget is R x P + A + B <= M - S, so R <= (100 - 3 - 20) / 10 = 7.7: at most 7 application replicas.

### 9.2 Replica table (ILLUSTRATIVE)

| Replicas R | R x P | Total with A and B (R x P + 20) | Within 97? | Remaining |
|---|---|---|---|---|
| 1 (the lab) | 10 | 30 | yes | 67 |
| 3 | 30 | 50 | yes | 47 |
| 6 | 60 | 80 | yes | 17 |
| 7 | 70 | 90 | yes | 7 |
| 8 | 80 | 100 | NO | -3 |
| 10 | 100 | 120 | NO | -23 |

A rolling update starts new instances before it stops old ones: with a surge of one instance, R = 7 needs 8 x 10 + 20 = 100 connections and fails the budget; R = 6 with a surge of 1 needs 90 and passes. The failure mode of an exhausted database is an immediate connection refusal at start of the new instance, which a readiness check turns into a stuck rollout instead of an outage; a pooler in front of the database (a managed connection proxy or a transaction-mode pooler, [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section "Operations that move to you, and the event-sourcing ones that do not move at all") decouples P from M, with one caveat to verify first: the advisory lock in this design is a TRANSACTION-level lock (`pg_advisory_xact_lock`), which survives transaction-mode pooling, whereas session-level locks would not.

### 9.3 Why more replicas do not help the write ceiling

R replicas multiply the pool (R x 10 connections) and the request threads, not the append rate: every append of every replica still queues on the one advisory lock (section 6). Each replica also runs its OWN projector worker with its own in-process lock: the lock protects against two passes inside one JVM only. Two projectors on one database read the same checkpoint; duplicate versions are ignored (idempotent) and out-of-order ones are held, so the read model should stay correct, but the work is duplicated and the checkpoint is written by both (PREDICTED by reading `ProjectionService`; known defect, not in brief section 11 as a separate item; see the report for this document). The safe operating mode of this code is one application instance per database, or a deployment in which only one instance runs the projector (a flag that does not exist).

### 9.4 Idle cost of the projector

An idle pass issues 3 statements (section 3.1) and the worker sleeps `poll-ms` after it, so at the default `poll-ms` 100 there are about 10 passes per second: an idle application sends about 30 statements per second to the database and holds a connection for about 1.2 ms of every 101.2 ms (a busy fraction of about 1.2 percent, 0.012 connections on average). At `poll-ms` 10 that is about 89 passes and 270 statements per second and an average of 0.11 connections. Per replica. This is the price of polling, the opposite price to the sleep after every pass of section 7.2 ([18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) comparison CMP-05).

## 10. Storage

### 10.1 Formulas and the ESTIMATE per event

Storage grows with the history and is NEVER deleted by the application (an event store is append-only; there is no retention job, and erasure is known defect 6, not built).

| Table (schema `coinledger`) | Rows | Bytes per row incl. indexes (ESTIMATE) | Derivation |
|---|---|---|---|
| `events` | one per event | about 200 | payload 37 to 41 characters, identifiers and timestamps about 60 bytes, tuple header 24 bytes, primary key plus the two unique indexes about 75 bytes (ASSUMPTION) |
| `history_view` | one per event (when projected) | about 150 | the same facts with the running balance, plus its index |
| `wallet_view` | one per member | about 100 | member, balance, version, timestamps, primary key |
| `snapshots` | one per member (replaced) | about 60 | member, version, balance |
| `checkpoint` | 1 row | negligible | `wallet-projection` |

Per event, the store plus the read model cost about 350 bytes (200 + 150). Formula: bytes = events x 350 + members x (100 + 60).

### 10.2 Worked figures for the notional workload of section 4 (ESTIMATE, ILLUSTRATIVE)

| Horizon | Events (97,000 per day) | Event store plus history (x 350 B) | Wallet and snapshot rows for 1,000,000 members (x 160 B) | Total |
|---|---|---|---|---|
| one day | 97,000 | 34 MB | 160 MB | 194 MB |
| 30 days | 2.9 million | 1.0 GB | 160 MB | 1.2 GB |
| one year | 35.4 million | 12.4 GB | 160 MB | 12.6 GB |
| three years | 106 million | 37.1 GB | 160 MB | 37.3 GB |

The growth is linear and forever; the member rows are constant. Database storage is not the problem at these sizes. The problems are the ones that scale with the TOTAL history rather than with the load: the full rebuild (15.8 hours for one year, section 7.5), the reconciliation (section 7.6), backup and restore time, and the index depth of the global position sequence. The brief remedy is archiving old streams, snapshots as the new origin of a stream, and a rebuild that runs beside the live read model; none is built here ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) heading "Bandwidth, storage, replica and shard estimates", subsection "Storage").

### 10.3 The identifier width limit (PREDICTED by reading; also section 4)

The event identifier is `EV-` plus the global position padded to at least 6 digits. The lab controller's `eventId` check accepts only exactly six digits (`^EV-[0-9]{6}$`; the shared contract pattern also admits the `TX-` prefix of the baseline). Position 1,000,000 produces a seven-digit identifier that the format call does not truncate but the lab pattern would reject: at 97,000 events per day the limit is reached after about 10.3 days (999,999 / 97,000), at the lab's own 300-event loops it is never reached. This is a capacity limit in the strict sense (a width fixed at design time); it is reported as a doubt, not in brief section 11.

### 10.4 Measuring size (a template, NOT RUN; verify on the Mac)

The password is already inside the container as the environment variable `CL_DB_PASSWORD`; the command below expands it INSIDE the container, so no value appears on the host command line or in the shell history. Working directory: week-08, with the lab database up (`bash scripts/db-up.sh`).

```bash
docker exec coinledger-w08-db sh -c 'PGPASSWORD="$CL_DB_PASSWORD" psql -h 127.0.0.1 -U coinledger_app -d coinledger -c "select relname, n_live_tup, pg_size_pretty(pg_total_relation_size(relid)) from pg_stat_user_tables where schemaname = '"'"'coinledger'"'"' order by pg_total_relation_size(relid) desc"'
```

Verify on the Mac (Docker, PostgreSQL 16 image): whether `psql` inside the image accepts `-h 127.0.0.1` with this role, and whether the role may read `pg_stat_user_tables`. `n_live_tup` is an estimate maintained by the statistics collector, not an exact count.

## 11. Scaling stages

Stages are ordered by what breaks first (this document's own ordering of the findings above; ILLUSTRATIVE triggers use the assumed numbers of section 6.2 and are not measured):

| Stage | Shape | Trigger to move on (ILLUSTRATIVE) | What changes | What does NOT change |
|---|---|---|---|---|
| 0, this lab | one application instance, one database, 10 connections, polling projector, global lock | none: it is a teaching system | nothing | nothing |
| 1, tune | same shape; `poll-ms`, `batch`, snapshot interval, a request-concurrency limit below 10, retry with jitter | p95 append latency above its budget; `lagEvents` growing | configuration and admission control | the ceiling of section 6 |
| 2, separate the projector | the projector runs in one dedicated instance with its own small pool; the command instances do not run it | pool saturation from reads or from rebuilds; a duplicate-projector alarm | a start-up flag for the worker (not built) and a second deployment | the global lock |
| 3, scale the reads | cache in front of the read model; read replicas for `/balance` and `/history`; replica lag added to `stale` | read statements per second approaching the database's capacity (47,500 reads per second in the thought experiment of 6.2) | read path and staleness contract | the global lock, the write path |
| 4, scale the writes | replace the global lock by a per-stream guard; commit-order delivery by change-data-capture or an outbox; partition the event table by member | append rate at 50 percent of the ceiling | schema, projector and the publish path (Week 10 and Week 11 topics, named in prose only) | the aggregate version and the commandId contract |

Rule. Move one stage at a time and only after a measurement shows the trigger; the table of the previous sections says where to expect it, never when. Stages 3 and 4 are exactly where the extra cost of event sourcing (section 12) starts to pay for itself, if it ever does, and where a CRUD ledger would have to be re-engineered too (a unique command key and a version column cost the same lock-free design, [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) comparison CMP-04).

## 12. People capacity (what the extra design costs the team)

Counted by reading (section 3): the event-sourced application has 64 files and 5,674 lines of code against 14 files and 1,777 lines for the CRUD baseline: 3.2 times the code and 4.6 times the files for the same two endpoints plus the extra ones (time travel, replay, snapshots, projection, reconciliation). Part of that is the feature set the baseline deliberately lacks (17 section 8 and the baseline's known defects), not overhead, which is the honest reading of the ratio: it is the price of the CAPABILITIES, and the question of the section "Deciding whether to use event sourcing at all" of [15-LEADERSHIP.md](15-LEADERSHIP.md) is whether the programme needs them.

| Measure | Event-sourced | CRUD baseline | Basis |
|---|---|---|---|
| main files that mention the redeem operation, i.e. files a change to redeem touches (see [15-LEADERSHIP.md](15-LEADERSHIP.md) section "Delegation and estimation", subsection "Estimation") | 11 | 5 | COUNTED BY READING with `grep`; indicative, a proxy for files touched, not a measured change |
| concepts a new engineer must hold before the first change | event, aggregate version, upcaster, snapshot, projector and checkpoint, read model with `asOfVersion`, idempotent command, advisory lock, rebuild, reconciliation (10) | account, transaction row, per-member lock (3) | ASSUMPTION: a count of nouns in the docs, not measured |
| test files | 33 | 7 | section 3 |
| declared tests (plain and Spring, without the shared contract suites) | 314 | 48 | section 3 |
| time for the plain (non-Spring) test suite to run | UNMEASURED | UNMEASURED | blank on purpose; see section 13.9 |
| on-call knowledge | lag, rebuild, version conflicts, stuck projector | a data fix by SQL | ASSUMPTION |

Capacity consequence. A team of three that owns the event-sourced service owns about 5,700 lines, a projector, an upcaster chain and a rebuild procedure, and must keep the replay tests green for every schema change (event-schema governance, [15-LEADERSHIP.md](15-LEADERSHIP.md) section "Team topology, ownership and the governance of an event schema"). A rough review budget (ILLUSTRATIVE, ASSUMPTION): a change to an event schema costs about three times the review effort of a table migration because three artefacts change together (the event class, the upcaster and the replay fixtures). Never state that either design needs fewer people without the criterion: the criterion here is the number of files and concepts touched per change.

## 13. Blank templates for the day someone measures

Every table below is intentionally BLANK. Fill it only from a run of the stated command on the stated machine, and write the date, the commit, the machine and the mode in the header. Nothing in this document is a measurement.

### 13.1 Run header (copy once per measurement session)

| Field | Value |
|---|---|
| date | |
| commit or archive checksum | |
| machine, cores, RAM, disk type | |
| operating system | |
| Java version and heap (`--heap`) | |
| storage mode (`--storage`) and PostgreSQL version | |
| projection settings (`--projection`, poll-ms, batch) | |
| snapshot interval (`--snapshot-every`) | |
| anything else running on the machine | |

### 13.2 Append ceiling (section 6)

| Concurrency | Commands sent | Seconds | Appends per second | p50 ms | p95 ms | p99 ms | 409 count | 5xx count |
|---|---|---|---|---|---|---|---|---|
| 1 | | | | | | | | |
| 2 | | | | | | | | |
| 4 | | | | | | | | |
| 8 | | | | | | | | |
| 16 | | | | | | | | |
| 32 | | | | | | | | |

Use different members in each request to isolate the global lock from per-member conflicts, then repeat with ONE member to see section 6.3. Expected shape (PREDICTED, not a result): throughput rises and flattens at the lock's ceiling while latency climbs.

### 13.3 Projection lag (section 7)

| poll-ms | batch | Write rate | Mean lag (ms) | Max lag (ms) | `lagEvents` at end | Seconds to drain after a 60 s pause |
|---|---|---|---|---|---|---|
| 10 | 100 | | | | | |
| 100 | 100 | | | | | |
| 1000 | 100 | | | | | |
| 100 | 1 | | | | | |

### 13.4 Rebuild and reconciliation time (sections 7.5 and 7.6)

| Events in the store | Members | Rebuild seconds | Reconcile seconds | Statements per second observed |
|---|---|---|---|---|
| | | | | |
| | | | | |

### 13.5 Snapshot interval (section 8)

| Interval | Stream length | `/wallet` p50 ms | Command p50 ms | Rows loaded per command (counted) |
|---|---|---|---|---|
| 0 (off) | | | | |
| 5 | | | | |
| 1000 | | | | |

### 13.6 Transaction count per command (the check that section 3.1 asks for)

With the projector PAUSED (so that only command traffic is counted), read the transaction counter of the database before and after a known number of commands. Working directory: week-08, database up. Replace N by the number of commands you sent. Verify on the Mac.

```bash
docker exec coinledger-w08-db sh -c 'PGPASSWORD="$CL_DB_PASSWORD" psql -h 127.0.0.1 -U coinledger_app -d coinledger -At -c "select xact_commit + xact_rollback from pg_stat_database where datname = current_database()"'
```

| Measure | Value |
|---|---|
| counter before | |
| commands sent (N) | |
| counter after | |
| difference | |
| difference per command | |

PREDICTION to compare with, not a result: about 5 transactions per command for a member with events (three autocommit state-load statements, one autocommit command lookup, one append transaction), plus 0.2 for the snapshot upsert at interval 5; the counter also advances for other sessions and for statistics queries, so run it on an otherwise idle database and subtract a measured idle baseline. A difference per command that disagrees with 5 by more than the idle noise means the counting of section 3.1 is wrong, which is a finding worth reporting.

### 13.7 Before and after a change

| Change under test | Metric | Before | After | Same machine and mode? |
|---|---|---|---|---|
| | | | | |

### 13.8 Connection use

| Moment | Busy connections (`pg_stat_activity` count for the application role) | Waiting on a lock | Pool timeouts seen |
|---|---|---|---|
| idle | | | |
| at 50 percent of the measured ceiling | | | |
| at the measured ceiling | | | |

### 13.9 People measures

| Measure | Event-sourced | CRUD baseline |
|---|---|---|
| time to run the plain test suite (script `test.sh`, no database) | | |
| time to add one new field, from branch to green | | |
| files touched | | |
| defects found in review of that change | | |

## 14. Cost model structure (units only, no prices)

This document states NO prices and NO currency amounts; prices change, differ by region and contract, and this lab has no bill. The structure of a cost model for a production version of the design is a list of quantities that multiply a unit price which the reader must look up:

| Cost line | Quantity from this document | Unit to multiply by (price NOT given) |
|---|---|---|
| compute for the application | replicas R x hours (sections 9 and 11) | price per instance-hour |
| compute for the projector | 1 instance x hours (stage 2) | price per instance-hour |
| database instance | one primary, plus read replicas at stage 3 | price per instance-hour per size |
| database storage | GB from section 10.2 | price per GB-month |
| database I/O | statements per second from section 3.1 and 4 (about 6.4 million statements per day for the notional workload: commands 0.9 million, projection 0.39 million, reads 2.5 million, idle polling 2.6 million; ILLUSTRATIVE arithmetic from section 4) | price per million requests or per provisioned I/O unit, where the provider charges one |
| backup and snapshot storage | GB of the database times retention days | price per GB-month |
| data transfer between zones | bytes per request times requests, between application and database | price per GB |
| observability | metrics, logs and traces volume (the lag and version-conflict series) | price per ingested GB or per series |
| people | section 12: concepts, on-call knowledge | salary and on-call allowance, outside this document |

The comparative statement allowed here is structural: the event-sourced design adds the projector line, a larger storage line (about 350 bytes per event kept forever against the size of one mutable row) and the people line; it does not follow that it costs more or less in total, and no cost difference between the two applications is claimed. Idle cost is real: the polling projector sends about 30 statements per second per replica forever (section 9.4).

## 15. Assumption register and sensitivity ranks

Rank 1 is the assumption whose error changes the conclusions most. Every row is an ASSUMPTION or ESTIMATE; none is measured.

| Rank | Assumption | Used in | If wrong by 2x, what moves |
|---|---|---|---|
| 1 | t_commit (log flush time) 3 ms | section 6 ceiling | the append ceiling moves 30 to 40 percent in the 6.5 table |
| 2 | t_stmt 0.4 ms (loopback) | sections 6, 7, 8 | every ceiling, the lag, the rebuild time; rebuild of one year moves between 8 and 32 hours |
| 3 | statements per request from section 3.1 (counted at the adapter) | all statement-rate figures | a hidden begin or commit per transaction raises the statement rate; the transaction check 13.6 tests it |
| 4 | workload: 1,000,000 members, 97,000 events and 333,000 requests per day, peak factor 10 | sections 4, 6, 7, 10 | storage and rebuild scale linearly with events; the headroom ratios shrink by the factor |
| 5 | per-event storage 350 bytes | section 10 | storage scales linearly; the conclusion (storage is not the constraint) holds to 10x |
| 6 | per-row load cost 5 microseconds and 125 bytes | section 8 | the tail cost without snapshots; the default interval makes it irrelevant |
| 7 | database limit M 100 and reserved S 3 | section 9 | the maximum number of replicas (7) scales with M |
| 8 | independent arrivals for the conflict probability | section 6.3 | real traffic is bursty, so p is understated at the hot member |
| 9 | one hot member never exceeds a few commands per second | section 6.3 | a bot or a shared account changes the picture for that member only |
| 10 | managed-service behaviours of the cloud documents (UNVERIFIED) | [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) | no figure of this document depends on them |

Reading. The two inputs that deserve the first measurement are the commit time and the statement time (ranks 1 and 2), and the cheapest check that tests the counting itself is the transaction count of section 13.6.

STATUS: GENERATED / NOT EXECUTED. Nothing in this document was run, built or measured; every number is a count by reading, an ESTIMATE, an ASSUMPTION or ILLUSTRATIVE arithmetic.
