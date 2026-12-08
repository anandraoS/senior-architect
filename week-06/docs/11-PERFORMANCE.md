# 11 - Performance

Status: GENERATED / NOT EXECUTED. Nothing in this document was measured: no variant was built, started or timed, no database was started, no test was run. Every number is labelled PREDICTED (a direction or an order of magnitude derived from reading the code), ILLUSTRATIVE (arithmetic with invented inputs, to teach a formula), ESTIMATE, ASSUMPTION or UNVERIFIED. Every result table is BLANK on purpose: fill it only from a run on your own Mac, together with the machine notes of section 14. Commands that depend on macOS, Docker, PostgreSQL 16, Maven resolution, ArchUnit 1.4.1 or the behaviour of Spring Boot 4, Spring 7, Tomcat 11, Jackson 3 and HikariCP are marked "verify on the Mac". No sentence here claims that one architecture style is faster, slower, simpler or better than another: the only claims are about what the laboratory can and cannot show, which direction the reasoning predicts for THIS code, and which result would contradict the prediction.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md) (S06-07, S06-09, S06-12), [10-TESTING.md](10-TESTING.md), [12-SECURITY.md](12-SECURITY.md), [17-VERIFICATION.md](17-VERIFICATION.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md), [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md), [adr/ADR-016-choosing-an-architecture-decision-framework.md](adr/ADR-016-choosing-an-architecture-decision-framework.md). Known defects are cited only as "17 section 8 item N".

## 1. Purpose and what is deliberately not claimed

Week 06 builds the SAME account-transfer use case four times (layered, clean, hexagonal, onion) behind ONE HTTP contract. The lesson is the comparison of coupling, testability and transaction placement. It is NOT a throughput comparison, and this document exists to say why, to name the costs that structure really has, and to give you a way to find out for yourself without fooling yourself.

What the experiments of this document can show:

- how long one transfer takes on one machine for each variant and each persistence mode, as a sample of your own runs (section 9, P-02);
- whether the four variants behave the same under a burst on the one hot account pair of the fixture (P-03), which is what the shared lock order predicts;
- the growth of the memory adapter's snapshot cost with the amount of stored history (P-04), which is a real cost of the design (17 section 8 item 2);
- how many PostgreSQL connections a variant holds under a burst (P-05);
- start-up time, resident memory and class count per variant (P-01);
- the feedback-loop cost of a plain test against a Spring-context test (P-07), which is where the styles differ most in daily life;
- whether the measured direction matches the prediction written BEFORE the run.

What they cannot show, and what this document refuses to claim:

- production capacity: one Mac, one JDK, one PostgreSQL container, the load generator and all four JVMs share one CPU and one memory (see [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) and [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md));
- that any style is "faster": the four variants share the lock order, the SQL shape, the JSON strictness, the web stack and the data model (section 4), so a difference would come from configuration, warm-up, noise or a small code difference, not from the style;
- any percentile of a few dozen samples: the lab prints no histogram, and `curl -w` prints one number per request;
- anything about Spring Boot 4.0.0, Tomcat 11, Jackson 3, HikariCP defaults or PostgreSQL 16 behaviour that was not run (checks C-01 to C-20 of [17-VERIFICATION.md](17-VERIFICATION.md); the ones that matter here are C-04, C-05, C-07, C-11, C-12, C-17 and C-19);
- anything about money correctness under load beyond what S06-07 asserts (Week 03 owns the real isolation and concurrency work behind the same transfer).

Tests ([10-TESTING.md](10-TESTING.md)) never assert throughput or latency. The only timing-flavoured tests are concurrency correctness tests (for example `twentyParallelOppositeTransfersAllSucceedAndKeepTheBooksBalanced` of the onion memory adapter tests and `twentyParallelOppositeTransfersLoseNoMoneyAndNeverDeadlock` of the hexagonal memory adapter test), and they assert outcomes (no money lost, no deadlock, no 5xx), never speed. This document is the only place where numbers are meant to be read, and only after they exist.

## 2. What is and is not measured

| Quantity | Measured by the lab? | Where | Note |
|---|---|---|---|
| Correctness under parallel load: 20 opposite transfers, no 5xx, audit `balanced`, final balances 100000 each | yes (pass or fail, 56 assertions) | scenario S06-07 (`bash scripts/run-scenario.sh S06-07`, PostgreSQL needed for all four variants) | asserts outcomes, prints no timing |
| Wall time of one request | by you | `curl -s -o /dev/null -w '%{time_total}\n' ...` (verify on the Mac: `time_total` includes connection set-up on a fresh connection) | the application keeps no latency recorder; `management.endpoints.web.exposure.include=health` exposes no metrics endpoint |
| Wall time of a burst | by you | the shell `time` builtin around `xargs -P` (section 9, P-03) | closed burst of a fixed size, not a rate |
| Start-up time | by you | the Spring line `Started PocketBankApplication in N seconds` in `.run/<variant>.log` after `start.sh`, and `start.sh`'s own wait (at most 60 s until `/actuator/health` is UP) | the log wording is UNVERIFIED for Boot 4 (verify on the Mac) |
| Resident memory, heap | by you | `ps -o rss= -p "$(cat .run/<variant>.pid)"` and `jcmd <pid> GC.heap_info` (verify on the Mac) | JFR files and heap dumps contain the environment of the JVM, which holds `PB_DB_PASSWORD` for jdbc runs: never record or dump a lab JVM and share the file (see [12-SECURITY.md](12-SECURITY.md)) |
| PostgreSQL connections held | by you | `pg_stat_activity` through `docker exec` (section 9, P-05) | needs the database; no password on a host command line |
| Class and line counts of the four code bases | yes (static text scan) | `bash scripts/compare.sh` keys `main_files`, `main_lines`, `main_packages`, `inner_files`, `ports_or_interfaces`, `test_files`, `test_methods` | indicative: counts text and import lines (17 section 8 item 14); not a performance measurement |
| Test counts and test run time | counts: yes; time: by you | `bash scripts/test.sh all` prints `tests_run`, `failures`, `errors`, `skipped` per variant; the time is the shell `time` of that command | skipped numbers are not predictable (17 section 8 item 15) |
| Throughput, p50, p95, p99 | NO | no load generator with a percentile report ships in this week | any rate you compute from section 9 is a closed burst, not capacity |
| CPU profile, allocation profile, GC pauses | NO (by you with care) | none shipped | do not attach a profiler recording to a bug report: it can contain the environment |
| Behaviour over hours, memory growth | NO | | idempotency keys, transfers and ledger lines are never evicted (17 section 8 items 2 and 4) |
| Cost of one method call, one mapping, one proxy hop | NO | no JMH | sections 5.1 and 5.2 give ESTIMATE values by reading the code |

What the lab can therefore answer: "does the architecture style change what the application computes, and what does it cost to learn, change and test". What it cannot answer: "how many transfers per second can it take".

## 3. Workload assumptions

| ID | Assumption | Value | Where it comes from |
|---|---|---|---|
| A-01 | Data set | two accounts: `ACC-A` "Asha Rao" and `ACC-B` "Bala Iyer", 100000 minor units each (INR 1,000.00), total 200000 | fixture (`Fixture` / `DemoAccounts` in each variant), `POST /lab/reset` |
| A-02 | Hot write path | `POST /api/v1/transfers` with a distinct `Idempotency-Key` (8 to 64 characters of `[A-Za-z0-9._-]`), `ACC-A` to `ACC-B`, amount 1 minor unit (so the funds never run out during a run; the standard story transfer is 10000) | HTTP contract, [01-REQUIREMENTS.md](01-REQUIREMENTS.md) |
| A-03 | One hot pair | every transfer of the fixture touches the same two rows; there is no other account pair, so ALL transfers serialise on those two rows (section 5.4) | fixture: exactly two accounts; a transfer between two unknown ids is 404 |
| A-04 | Persistence modes | `memory` (clean, hexagonal, onion; default) and `jdbc` (all four; layered only jdbc) | `pocketbank.persistence`, `scripts/start.sh` |
| A-05 | Request threads | the Spring Boot default embedded Tomcat pool: ASSUMED 200 platform threads; none of the four `application.properties` files sets a `server.tomcat.*` or virtual-thread property (UNVERIFIED for Boot 4 and Tomcat 11: verify on the Mac) | `application.properties` |
| A-06 | Connection pool | HikariCP with its defaults: ASSUMED maximum pool size 10 and a connection timeout of 30 seconds; none of the four `application.properties` files sets a `spring.datasource.hikari.*` value (UNVERIFIED for Boot 4: verify on the Mac) | `application.properties`; the datasource keys are `spring.datasource.url`, `.username`, `.password` only |
| A-07 | Heap | `-Xmx256m` unless `--heap` or `PB_HEAP` says otherwise | `scripts/start.sh`, `env.example` |
| A-08 | Host | one Apple-silicon Mac (assumed M1 class, 16 GB), power connected, nothing else heavy running; Docker Desktop runs PostgreSQL in a Linux VM | ASSUMPTION; record the real one in section 14 |
| A-09 | Network | none: every caller, every variant and the database are on 127.0.0.1; Docker's port publishing adds a hop for the database | `server.address=127.0.0.1`, `compose.yaml` |
| A-10 | Database | PostgreSQL 16, default READ COMMITTED, one database `pocketbank`, four schemas, role `pocketbank_app`; the container has `mem_limit: 512m` and `shm_size: 128m`; default durability settings (every commit waits for a WAL flush) | `compose.yaml`; the durability default is an ASSUMPTION (verify on the Mac) |

The application code does no CPU-heavy work: a transfer is a handful of comparisons, one SHA-256 of a short string, two balance updates and three inserts. Any time you see is almost entirely HTTP parsing, JSON, the framework's request handling, and (for jdbc) database round trips and the commit flush.

## 4. Why the architecture style is not a throughput lever here

The four variants are four ways to arrange the same code, not four algorithms. What is identical, read from the code, and therefore cannot explain a speed difference:

| Shared element | Evidence |
|---|---|
| lock order: both account rows in ascending id order; jdbc `SELECT ... WHERE id IN (?, ?) ORDER BY id COLLATE "C" FOR UPDATE` (one statement); memory: ONE global `ReentrantLock` around the whole unit | `JdbcAccountGateway.lockForUpdate` (clean) and the equivalent in each variant, `MemoryStore.inUnit` (clean) / `atomically` (hexagonal), ADR-008 |
| SQL shape: the same four statement kinds per transfer (key lookup, account lock, balance updates, `nextval`, transfer insert, two ledger inserts) | the four jdbc adapters, schema `src/main/resources/db/schema.sql` |
| transaction mechanism for jdbc: Spring's `DataSourceTransactionManager` with the JDBC connection held for the whole unit; layered uses the annotation, clean/hexagonal/onion use a `TransactionTemplate` in the outer ring | `TransferService` (`@Transactional`), `SpringTransactionBoundary` (clean), `SpringTransactionExecutor` (hexagonal), `SpringUnitOfWork` (onion), ADR-007 |
| web stack: Spring MVC on embedded Tomcat, the body read by hand and parsed by one strict Jackson 3 mapper into a `JsonNode`, the reply written as a pre-built JSON string | `StrictBodyReader` (layered), `RequestBodies` (clean), `TransferRequestParser` (hexagonal), `BodyReader` (onion) |
| the data model: `long` minor units, three tables, the same indexes (primary keys, one unique key on `idempotency_key`) | `schema.sql` |
| the JVM, the heap default, the logging level, the port numbering rule | `scripts/start.sh`, `application.properties` |

A throughput claim about a style needs a mechanism: something the style changes that sits on the critical path. In this code base the critical path of a transfer (jdbc) is: HTTP parse and JSON (microseconds to a millisecond), transaction begin, about eight or nine statements (each a network round trip to PostgreSQL, tens to hundreds of microseconds on loopback, ESTIMATE), a commit flush (about a millisecond or more, ESTIMATE, the dominant term when durability is on), HTTP reply. The style rearranges the CALLS between the first and the last step (a method call, an interface dispatch, a record copy: nanoseconds each). A nanosecond-scale change on a millisecond-scale path cannot be seen by `curl -w`, and the noise of a laptop (section 11) is several orders larger.

PREDICTED (reasoning, not a measurement): for the same persistence mode the four variants will show per-request times within the noise of one another; the persistence mode (memory against jdbc) will show a large difference, because it removes the round trips and the commit flush; the order of magnitude of the whole request will be set by the HTTP stack and, for jdbc, by the database. Would be wrong when: one variant is consistently slower or faster by more than about a factor of two after warm-up with the same heap and persistence. That would NOT be evidence for a style; it would be a reason to look for a configuration or code difference (a missing `COLLATE`, an extra statement, a different pool, a debug log line, a proxy that does not apply). The next paragraph lists the small real code differences that do exist.

Small real differences, read from the code, none of them architectural in intent (each is documented so that nobody mistakes it for a style effect):

| Difference | Where | Direction of the effect (PREDICTED, tiny) |
|---|---|---|
| statements per successful jdbc transfer: layered 9 (lookup, lock, second lookup under the lock, two updates, `nextval`, transfer insert, two ledger inserts), clean 8 (it locks FIRST and looks the key up once), hexagonal 9, onion 9 (ESTIMATE from `TransferService`, `TransferMoneyInteractor.applyOnce`, `TransferMoneyService.transfer`, `TransferApplicationService.applyOrReplay`; the adapters may issue more) | the use-case classes | one statement is one loopback round trip, about a tenth to a few tenths of a millisecond (ESTIMATE): inside the noise of a sequential run |
| replay path takes locks in clean, not in the others: clean runs `lockForUpdate` before the key lookup, so even a replay waits for the row locks; layered, hexagonal and onion look the key up first and answer a replay without touching the account rows | `TransferMoneyInteractor.applyOnce` against `TransferService.transfer`, `TransferMoneyService.transfer`, `TransferApplicationService.applyOrReplay` | under a burst on the hot pair a replay in clean queues behind the transfers; elsewhere it does not (experiment P-08) |
| transaction timeout: hexagonal's `SpringTransactionExecutor` sets a 10-second timeout on both templates; the other three set none | `SpringTransactionExecutor` (`TIMEOUT_SECONDS = 10`) | irrelevant while transactions are short; under a pile-up it changes how an overloaded variant fails (a timeout error after 10 s against waiting for the pool, 30 s by the Hikari default, ASSUMPTION A-06) |
| maximum request body: layered and clean read at most 16 KiB, hexagonal and onion 4096 bytes | `MAX_BODY_BYTES` of each reader | none for a 150-byte transfer request |
| layered adds a `Location` header on 201 | `TransferController` (layered) | a few bytes |
| audit read isolation: layered, hexagonal and onion read the audit in a read-only REPEATABLE READ transaction; clean reads inside one unit at READ COMMITTED on jdbc (17 section 8 item 19) | `AuditService`, `SpringTransactionExecutor`, `SpringUnitOfWork` | not on the transfer path |

## 5. The real costs of structure

Structure has costs. They are small per request and large per developer-day, and none of them is a throughput lever at this scale. Each subsection says what the cost is, reads it from the code, gives an ESTIMATE, and says when the estimate is wrong.

### 5.1 Indirection (interfaces, decorators, proxies)

| Variant | Hops between the controller and the first account statement, read from the code | ESTIMATE per hop (warm) |
|---|---|---|
| layered | controller, CGLIB proxy of `TransferService` (Spring's transaction interceptor: begins and commits around `transfer`), `TransferService`, concrete `AccountRepository` (a class, no interface) | a proxy hop with transaction interception is the only non-trivial one: a few microseconds plus the transaction begin and commit themselves |
| clean | controller, `TransferMoney` (interface, one implementation `TransferMoneyInteractor`), `TransactionBoundary.execute(Supplier)` (interface, `SpringTransactionBoundary` or `MemoryTransactionBoundary`), a lambda, `AccountGateway` (interface) | interface calls with one loaded implementation are monomorphic and are normally inlined by the JIT (nanoseconds, UNVERIFIED: no JMH here); one lambda allocation per unit |
| hexagonal | controller, `TransferMoneyUseCase` (the bean is `TransactionalTransferUseCase`, the decorator), `TransactionExecutor.inTransaction(Supplier)`, a lambda, the plain `TransferMoneyService`, the output ports (`LoadAccountsPort`, `SaveAccountsPort`, `TransferStorePort`, `LedgerPort`, `FaultPort`) | same: nanoseconds per interface call; one extra decorator object per use case (created once in `UseCaseConfig`) |
| onion | controller, `TransferApplicationService` (a final class), `UnitOfWork.inTransaction(Supplier)`, a lambda, `TransferDomainService`, repository interfaces | same |

The `FaultPoint` seam is one more interface call at two points of every transfer in every variant; while no failure is armed the lab bean returns immediately (`LabFaultPoint`).

PREDICTED: the sum of all interface hops of one transfer is below a microsecond once the JIT has compiled the path; the transaction interceptor of layered costs about the same as the lambda plus `TransactionTemplate` of the others, because both end in the same `DataSourceTransactionManager`. Would be wrong when: the JIT has not warmed up (the first hundred requests after a start are interpreted or lightly compiled, ESTIMATE tens to hundreds of milliseconds for the very first request because of class loading), when a second implementation of an interface is loaded (the clean, hexagonal and onion jars load exactly one persistence set per run, selected by `@ConditionalOnProperty`, so call sites stay monomorphic), or when a profiler or a debug logger is attached. The honest summary: indirection is a COGNITIVE cost (more files to open, see section 5.6) long before it is a CPU cost.

### 5.2 Object mapping between rings

Every ring boundary that has its own data type needs a copy from one type to the next. The chain for one successful `POST /transfers`, from the HTTP body to the JSON reply, read from the code:

| Variant | Types the request and the result pass through | Mapping steps (ESTIMATE) |
|---|---|---|
| layered | `TransferRequest` (web record) -> `TransferCommand` (model) -> `TransferRecord` (model, built in the service) -> `TransferResult` -> `Responses.TransferView` -> JSON text | 3 copies; the model record is used all the way down to the repository |
| clean | `RequestBodies.TransferBody` -> `TransferRequest` (use case) -> `TransferRecord` (entity) with `TransferRules.Plan` and two `LedgerEntry` -> private `Outcome` -> `TransferResponse` -> `Views.transfer` (web view) -> `WebReply` (via the `TransferPresenter`, the output boundary) -> JSON text | 5 copies plus one presenter object per request |
| hexagonal | parser output `TransferMoneyUseCase.Command` -> `Transfer` (domain) with two debited and credited `Account` copies and two `LedgerEntry` -> `Views.transfer` -> `TransferView` (the application result, serialised directly) -> JSON text | 2 to 3 copies; the application DTO doubles as the wire shape |
| onion | `TransferCommand` (application) -> `Transfer` (core model, built by `TransferDomainService.transferOf`) with a `Plan` -> `TransferView` -> `TransferResult` -> JSON text | 3 copies; the application DTO doubles as the wire shape |

Each copy of a small record is tens of bytes and tens of nanoseconds (ESTIMATE); a request allocates a few hundred bytes in the mapping chain, against kilobytes for the HTTP request, the `JsonNode` tree and the reply string. The mapping cost scales with the number of FIELDS and with the number of rows returned by read endpoints (`GET /accounts/{id}/ledger` maps every ledger entry once or twice), not with the number of transfers per second. At two accounts and a ledger that grows by two lines per transfer, the ledger read is the one place where mapping can grow noticeably: a ledger of 20000 entries is mapped on every call (ILLUSTRATIVE, 10000 transfers). The ledger endpoint returns the whole history, with no pagination.

The price of the mapping is paid back by independence: in clean the web view can change without touching the use case, in hexagonal and onion the application DTO is the JSON contract, so a field rename in the DTO changes the API (a coupling that the mapping steps of clean exist to prevent). That trade-off is a design topic, see [03-ARCHITECTURE.md](03-ARCHITECTURE.md) and [adr/ADR-004-clean-architecture-variant.md](adr/ADR-004-clean-architecture-variant.md).

### 5.3 Memory snapshot rollback is O(state) (17 section 8 item 2)

What the code does, in `MemoryStore.inUnit` (clean), `atomically` (hexagonal) and the onion `MemoryStore`: every write unit takes the single global `ReentrantLock`, calls `state.copy()`, runs the work, and on any exception swaps the snapshot back in. The copy happens BEFORE the work, so a successful transfer pays it too, not only a failed one. `MemoryState.copy()` copies the accounts map, the transfers-by-id map, the key index map and the ledger list (the stored values are immutable records, so copying the containers is a complete copy). With N stored transfers the containers hold about 2 accounts, N transfers, N keys and 2N ledger lines, so one snapshot copies about 4N + 2 elements.

ILLUSTRATIVE arithmetic (the per-element cost of 20 ns is an ASSUMPTION for a `HashMap.putAll` or `ArrayList.addAll` of small objects on a warm JVM; the real number is yours to measure in P-04):

| Stored transfers N | Elements copied per transfer (4N + 2) | Copy time per transfer at 20 ns per element | Ceiling while holding the global lock (1 / copy time) | Total elements copied to reach N (about 2 N squared) |
|---|---|---|---|---|
| 100 | 402 | about 8 microseconds | about 125000 per second | about 20 thousand |
| 1000 | 4002 | about 80 microseconds | about 12500 per second | about 2 million |
| 10000 | 40002 | about 0.8 millisecond | about 1250 per second | about 200 million |
| 100000 | 400002 | about 8 milliseconds | about 125 per second | about 20 billion |

The same snapshot cost applies to a lab reset only once (a reset replaces the state without a snapshot). The read endpoints under `consistently` or `locked` take the lock but do not copy.

PREDICTED: on the memory adapters the time of one transfer grows with the stored history, slowly at first (N below a few thousand: invisible next to HTTP handling) and then linearly; the global lock serialises all memory transfers anyway, so memory mode is single-writer by construction. It is the right design for a deterministic lab (the snapshot IS the rollback, no database needed) and the wrong design for load, which is why the layered variant is jdbc only and why 17 section 8 item 2 stays OPEN. Would be wrong when: the measured time per transfer is flat across N from 100 to 100000 (the copy is cheaper than assumed or the JIT eliminated it, which would contradict the reading of `copy()`: then re-read the class), or grows much faster than linearly (garbage collection of the dropped snapshots dominates: a 256 MB heap with a 100000-transfer history holds several snapshots' worth of references, ESTIMATE; look at `jcmd <pid> GC.heap_info`).

### 5.4 Row locking in id order, and the one hot pair

Every jdbc adapter locks both account rows with ONE statement ordered by id (ADR-008). That removes the deadlock that opposite transfers would otherwise cause (T1 locks A then B, T2 locks B then A), at the price of full serialisation per account pair: a second transfer touching the same two rows waits until the first commits. In the fixture there is exactly ONE pair (A-03), so every transfer of every client queues on the same two rows, in every variant, whatever the style. Little's law (L = lambda x W) gives the ceiling, with the hold time W being the duration of the transaction from the lock to the commit:

| Case (ILLUSTRATIVE; all W values are ASSUMPTIONS) | W (lock hold, from the lock to the commit) | Ceiling for the hot pair (1 / W) | Reading |
|---|---|---|---|
| jdbc, fast commit | 4 ms | 250 transfers per second | at most one transfer commits per 4 ms, however many threads or JVMs ask |
| jdbc, commit flush dominated | 10 ms | 100 transfers per second | the figure to expect on a Docker VM with default durability, ASSUMPTION |
| jdbc, slow disk or loaded VM | 25 ms | 40 transfers per second | the queue, not the CPU, is the constraint |
| memory | the snapshot copy plus a few microseconds (section 5.3) | tens of thousands per second while N is small | the global lock is the same constraint in a smaller unit |

The burst of S06-07 (10 transfers A to B and 10 B to A) therefore takes about 20 x W in total (ILLUSTRATIVE: 20 x 10 ms = 0.2 s), and the order of completion is the order in which PostgreSQL grants the lock. A real system avoids the hot pair by having many independent account pairs (the lock is per row, so unrelated pairs proceed in parallel) and by keeping the transaction short, which is why the use cases do their validation BEFORE the transaction and do nothing slow inside it. Week 03 covers the real concurrency and isolation work; Week 07 covers module boundaries inside one deployable.

PREDICTED: the elapsed time of the same burst is about the same for the four variants, set by W and by the number of statements; clean's single lookup saves one round trip. Would be wrong when: the elapsed time grows faster than linearly with the burst size (the pool is exhausted, section 5.5) or one variant shows deadlock errors in its log (a 500 `transfer_failed` with a `deadlock detected` message in `.run/<variant>.log` would mean the lock order is not ascending: S06-07 diagnostic hypotheses).

### 5.5 Connection use per transfer

One jdbc transfer holds ONE connection from the moment the transaction begins until it commits or rolls back, because `JdbcClient` joins the connection bound to the transaction. A request that waits for the row locks therefore HOLDS a connection while it waits. With the ASSUMED Hikari default of 10 connections (A-06) and the single hot pair of A-03:

- the first request holds the locks; up to nine more hold connections and wait for the lock; the eleventh and later requests wait for a free CONNECTION (a different queue, in the pool, bounded by the connection timeout, ASSUMED 30 seconds, after which the request fails with a pool timeout and the contract answers 500 `transfer_failed` or `internal_error` depending on the point of failure);
- Little's law for the pool: connections needed L = lambda x W. At 100 transfers per second and W = 10 ms, L = 1 for the transactions that make progress, but the waiting transactions add their wait to W (a transaction that waited 90 ms for the lock held its connection for 100 ms), so under saturation L grows to the pool size and stays there: the pool is full of waiters, and a request arriving later waits for a connection, not a lock;
- the 20 parallel requests of S06-07 are therefore enough to fill the default pool twice over (ASSUMPTION): the scenario still passes by correctness, because requests queue instead of failing while the total wait stays below the connection timeout; the elapsed time is what suffers.

What each variant adds: nothing in the pool dimension; all four use the same datasource and the same transaction manager. Layered's read-only service methods (`AccountService`, `AuditService`) and the read-only templates of the other three each take a connection for the duration of the read, one per request. Memory mode holds no connection at all (and Hikari connects lazily, so a memory run never opens one: the comment in the clean `application.properties`; layered has no memory mode). The hexagonal 10-second transaction timeout (section 4) applies from the transaction start, so a request that waited too long for the row lock fails with a timeout error instead of waiting out the pool timeout; whether Spring's timeout interrupts a statement blocked on a row lock or only applies at the next statement is UNVERIFIED (verify on the Mac).

PREDICTED: `pg_stat_activity` shows at most 10 sessions of role `pocketbank_app` per running variant under a burst of 20 (A-06), and most of them `idle in transaction` or waiting on a lock event while the burst runs. Would be wrong when: more than 10 sessions appear for one variant (the pool maximum is not the Hikari default of Boot 4: check `spring.datasource.hikari.maximum-pool-size` in the effective configuration) or only one session appears (requests did not overlap: the client was sequential).

### 5.6 Start-up time and class count

Static counts by this author's own `find` and `wc` over `src/main/java` (the Compare tool's `main_files` and `main_lines` should agree in substance; its numbers are the ones to cite once run, 17 section 8 item 14):

| Variant | Main files | Main lines (raw) | Test files (all `.java` under `src/test/java`, probes included) |
|---|---|---|---|
| layered | 46 | 2429 | 20 |
| clean | 73 | 3460 | 33 |
| hexagonal | 59 | 3153 | 31 |
| onion | 69 | 3279 | 22 |

The extra files in clean, hexagonal and onion are the rings and ports: interfaces for gateways, a boundary and a presenter (clean), ports in and out and a decorator (hexagonal), repository interfaces and a unit of work (onion), plus two persistence adapter sets (memory and jdbc) that layered does not have. The files mean more classes to load, but a Spring Boot application of this size loads thousands of framework classes at start; a difference of tens of application classes is about a millisecond (ESTIMATE: class loading from a jar costs on the order of tens of microseconds per class).

Where start-up time really goes (ESTIMATE, UNVERIFIED): the JVM and Spring Boot itself (a plain Boot web application starts in roughly one to three seconds on an Apple-silicon laptop), component scanning and auto-configuration, the Hikari pool object (created lazily: no connection in memory mode), and for jdbc the first connection plus the variant's own `SchemaInitializer` running `schema.sql` (idempotent `CREATE TABLE IF NOT EXISTS` statements) before the gateway beans exist (`@DependsOn("schemaInitializer")` in the clean wiring). Layered creates its beans by component scan with annotations and creates CGLIB proxies for the `@Transactional` services; clean, hexagonal and onion create their use cases in `@Bean` methods of a composition root (`WiringConfig`, `UseCaseConfig`, `AppConfig`), which is more explicit and not measurably different.

PREDICTED: start-up time to a UP health check is within about one second between the four variants in the same persistence mode, and jdbc adds the connection and schema steps (some hundred milliseconds to a second or two, ESTIMATE) over memory. Would be wrong when: one variant takes a multiple of the others' time in the same mode (look for a failing health check retry in `start.sh`'s 60-second wait, a slow DNS lookup, or a cold Maven jar; not a style effect).

## 6. The compile and test feedback loop (where the styles differ in daily life)

This is the cost that structure actually moves. The four variants differ greatly in how much of their logic can be tested without Spring, and a plain JUnit test and a Spring-context test sit orders of magnitude apart in time. All figures are ESTIMATE; the counts are recounted from the files (all PREDICTED to pass, none executed).

| Variant | Own tests (recount) | Plain tests of the inner rings (no Spring on the test's classpath path) | Spring-context tests | Reading |
|---|---|---|---|---|
| layered | 92 | 57 in 8 `*PlainTest` classes (helpers, hasher, validators, readers, properties, `StartupChecks`); `TransferService` itself CANNOT be built without a `JdbcClient` | `VariantContractTest` (needs `PB_DB_PASSWORD` and a database), `JdbcAdapterTest` 9, `TransferServiceJdbcAdapterTest` 14 | the business rules are reached only through a Spring context and a real database, so the fast loop does not include the transfer rules |
| clean | 161 | 100 in `*PlainTest` classes, among them `TransferMoneyInteractorPlainTest` (29 declared methods by this author's count: the whole order of checks, rollback through a fake bank, replay, race) | `VariantContractTest` (memory) | the entire use case runs against in-memory fakes in milliseconds |
| hexagonal | 132 | 75 (`TransferMoneyServicePlainTest`, `TransferPolicyPlainTest`, `TransactionalDecoratorPlainTest`, query services, parser, fault adapter, `StartupChecks`) | `VariantContractTest` (memory); `JdbcAdapterTest` 12 needs the database | same |
| onion | 112 | 68 (`TransferApplicationServicePlainTest`, `TransferDomainServicePlainTest`, `AccountModelPlainTest`, query services, web JSON) | `VariantContractTest` (memory); `JdbcAdapterTest` 9 needs the database | same |

Cost model for the loop (ESTIMATE; all values are yours to measure in P-07):

| Step | What it costs | Why |
|---|---|---|
| compile one variant's main and test sources with Maven | seconds (about 10 to 40 s on a warm repository, ESTIMATE); the first run downloads dependencies and needs internet access (UNVERIFIED, C-01 to C-03) | `mvn -f variants/V/pom.xml test`; `build.sh` skips test compilation (`-Dmaven.test.skip=true`, 17 section 8 item 21) |
| a plain JUnit test method | microseconds to a few milliseconds each; the class load and JUnit start-up dominate: all plain tests of a variant run in about a second after the build (ESTIMATE) | no container, no sockets, no framework start |
| an ArchUnit test class | one to a few seconds per class (the class-file import of the whole root package; ESTIMATE; whether the import is repeated per test method is a detail of `ArchitectureTest` to check) | `ClassFileImporter` over `com.senior.pocketbank` |
| the Spring-context contract test of one variant | the first context start takes several seconds (ESTIMATE 3 to 8 s: Boot start, Tomcat on a random port), then the 48 contract methods are HTTP round trips on loopback at milliseconds each; the context is cached across test classes of the same configuration | `VariantContractTest extends ContractSuite`, `@SpringBootTest(webEnvironment = RANDOM_PORT)`, surefire `forkCount` 1 and `reuseForks` true |
| a database-backed test | adds the connection, the schema script and real commits; skipped offline | needs `PB_DB_PASSWORD` and a database on 127.0.0.1:20605 (17 section 8 item 15) |

The ratio is the point: a developer who changes the transfer rule in clean, hexagonal or onion gets a verdict from plain tests in about the time Maven needs to compile and start surefire (ESTIMATE: well under a minute, most of it Maven), while the same change in layered is checked only by the contract suite with a database, which means starting PostgreSQL, a Spring context and 48 HTTP round trips (ESTIMATE: tens of seconds to minutes, plus the setup effort). Structure here buys a faster and more local feedback loop; it does not buy a faster request. The cost on the other side is the extra files of section 5.6 and the discipline of keeping the rules honest, which the ArchUnit tests and the probes enforce (S06-08).

PREDICTED: `bash scripts/test.sh clean -- -Dtest='*PlainTest'` (S06-09) is dramatically faster than the full test run of the same variant (an order of magnitude or more of test time, not of Maven start-up), and the layered plain subset is much smaller (57 methods) and tells you nothing about the transfer rules. Would be wrong when: the plain subset is not much faster than the whole run (Maven's own start-up and compile dominate and hide the difference: compare the surefire-reported test time, not the wall time of Maven) or when the plain tests start Spring (a `*PlainTest` that imports `org.springframework` would be a defect of the test, and the Compare keys `tests_with_spring` and `tests_plain` would show it).

## 7. Metrics and where each is read

| Metric | Source | Command or key | Notes |
|---|---|---|---|
| time of one request | client | `curl -s -o /dev/null -w '%{http_code} %{time_total}\n' ...` | status next to time: a 5xx is a failure to investigate, not a performance result (verify on the Mac: `-w` variables) |
| burst elapsed | client | the shell `time` builtin around an `xargs -P` burst | the status histogram printed by the burst command (sorted and counted) must show only 201 |
| books balanced after a run | server | `curl -s http://127.0.0.1:<port>/api/v1/audit/summary` keys `balanced`, `transfers`, `ledgerEntries` | after N successful transfers expect `transfers` N, `ledgerEntries` 2N, `balanced` true |
| start-up time | server log | `grep "Started PocketBankApplication" .run/<variant>.log` | wording UNVERIFIED (Boot 4): verify on the Mac |
| resident memory | OS | `ps -o rss= -p "$(cat .run/<variant>.pid)"` (kilobytes on macOS; verify) | the pid file is written by `start.sh` |
| loaded classes | JVM | `jcmd <pid> PerfCounter.print` and the line `java.cls.loadedClasses` (verify on the Mac; no heap dump, no JFR) | for P-01 only |
| database sessions | PostgreSQL | `pg_stat_activity` through `docker exec` (section 9, P-05) | run ONE variant at a time so the sessions can be attributed |
| code size | static | `bash scripts/compare.sh` | indicative (17 section 8 item 14) |
| test counts and time | Maven and surefire | `bash scripts/test.sh V` with the shell `time` | `skipped` is not predictable (17 section 8 item 15) |

Quote paths with spaces. Working directory for every command in this document: `week-06`. The measuring commands touch only 127.0.0.1 and send no secret; the database password is read by `start.sh` from `.run/db-password` and handed to the JVM through the environment only.

## 8. Where the time of one transfer goes (ILLUSTRATIVE budget)

A budget, not a measurement: every term is an ASSUMPTION or ESTIMATE chosen to make the proportions visible. Use it to decide what to measure and to recognise a surprise.

| Step of one successful transfer | Memory mode (ILLUSTRATIVE) | jdbc mode (ILLUSTRATIVE) | Same in all variants? |
|---|---|---|---|
| Tomcat accepts and parses the request, finds the controller | 0.1 to 0.3 ms | 0.1 to 0.3 ms | yes |
| controller reads the body, strict JSON parse into a `JsonNode`, shape checks | 0.05 to 0.2 ms | 0.05 to 0.2 ms | yes (four readers, one rule set) |
| request validation (key regex, amount range, same account) | microseconds | microseconds | yes |
| SHA-256 of the text "from, to and amount joined by a vertical bar" | a few microseconds | a few microseconds | yes |
| transaction begin | the global lock (microseconds) plus the snapshot copy (section 5.3: microseconds while N is small) | connection from the pool (a lock-free hand-off when one is idle) plus `BEGIN` | structure differs, effect is not visible |
| account lock | in the same lock | one statement, about 0.1 to 0.3 ms plus the wait behind other transfers (section 5.4) | one statement in all four |
| key lookups (one in clean, two elsewhere), `nextval`, two updates, three inserts | map operations, microseconds | 7 or 8 statements at 0.1 to 0.3 ms each: about 1 to 2.5 ms | the same SQL shape |
| commit | restore nothing, release the lock | WAL flush: about 1 to 5 ms on a Docker VM with default durability (ASSUMPTION) | yes |
| write the reply | 0.05 ms | 0.05 ms | yes |
| TOTAL (ILLUSTRATIVE) | about 1 to 2 ms | about 4 to 12 ms | |

Reading: the interface hops, the mapping copies and the decorator of section 5 are a few microseconds in a total of milliseconds, below one percent of the request (ILLUSTRATIVE), and well inside the variance of one measurement. The persistence mode and the commit flush set the order of magnitude. The style shows up in the lines of code and in the feedback loop (section 6), not in this table.

## 9. Benchmark plan: experiments with BLANK tables

Method for every experiment: write the PREDICTION in your notes BEFORE the run, run, fill the table, then read the "would be wrong when" paragraph. A result that contradicts the prediction is the useful outcome: check the diagnostic hypotheses of the scenario headers ([09-SCENARIOS.md](09-SCENARIOS.md)) before changing anything. Start from a fresh runtime (`bash scripts/stop.sh all`, then the start command shown), reset between runs (`bash scripts/reset.sh <variant>`; the variant must run with `--lab`), discard the first 50 requests after a start (class loading and the JIT make them slow: ESTIMATE tens to hundreds of milliseconds each for the first few), repeat each measurement at least three times and compare medians, not maxima. Close other heavy applications, keep the laptop on power. All experiments are LOOPBACK ONLY and use the fictional fixture only. Never paste `.run/db-password` or any environment dump into your notes.

Build once and start the database for the jdbc experiments:

```bash
# working directory: week-06  (verify on the Mac: Docker, Maven resolution, Boot 4, ArchUnit 1.4.1)
bash scripts/build.sh all
bash scripts/db-up.sh          # layered needs it; the jdbc runs of the others need it; generates .run/db-password (mode 600)
```

Shared shell helpers (bash 3.2 compatible; paste once per terminal; the idempotency keys are 8 to 64 characters of `[A-Za-z0-9._-]`; no secret is involved):

```bash
# working directory: week-06
port_for() { case "$1" in layered) echo 20601;; clean) echo 20602;; hexagonal) echo 20603;; onion) echo 20604;; esac; }
xfer() {  # usage: xfer VARIANT KEY [AMOUNT]   prints: HTTP_CODE SECONDS   (ACC-A to ACC-B, default amount 1 minor unit)
  curl -s -o /dev/null -w '%{http_code} %{time_total}\n' -X POST "http://127.0.0.1:$(port_for "$1")/api/v1/transfers" \
    -H 'Content-Type: application/json' -H "Idempotency-Key: $2" \
    -d "{\"fromAccount\":\"ACC-A\",\"toAccount\":\"ACC-B\",\"amountMinor\":${3:-1}}"
}
stats() {  # reads "CODE SECONDS" lines on stdin, skips the first 50, prints n, median and max of the 201 answers
  tail -n +51 | awk '$1==201 {print $2}' | sort -n | awk '{a[NR]=$1} END {if (NR>0) printf "n=%d median=%s max=%s\n", NR, a[int((NR+1)/2)], a[NR]; else print "no 201 answers"}'
}
audit() { curl -s "http://127.0.0.1:$(port_for "$1")/api/v1/audit/summary"; echo; }
mkdir -p .run/perf
RUN="$(date +%H%M%S)"
```

### P-01 Start-up time, resident memory and loaded classes per variant

Question: does the number of classes and the wiring style change start-up time or footprint in a way you can see? Related: section 5.6.

```bash
# working directory: week-06 ; one variant at a time, memory persistence for clean, hexagonal and onion
for V in clean hexagonal onion; do
  bash scripts/stop.sh all
  bash scripts/start.sh --variant "$V" --persistence memory --lab
  grep "Started PocketBankApplication" ".run/$V.log"
  echo "rss_kb=$(ps -o rss= -p "$(cat ".run/$V.pid")")"
  jcmd "$(cat ".run/$V.pid")" PerfCounter.print | grep java.cls.loadedClasses
done
# the jdbc start (all four); the database must be up:
for V in layered clean hexagonal onion; do
  bash scripts/stop.sh all
  bash scripts/start.sh --variant "$V" --persistence jdbc --lab
  grep "Started PocketBankApplication" ".run/$V.log"
done
bash scripts/stop.sh all
```

PREDICTED: the four variants start within about a second of each other in the same persistence mode, jdbc takes longer than memory (connection and schema steps), loaded-class counts differ by tens to a few hundred in a total of several thousand (the framework dominates), and resident memory differs by a few megabytes at most at the same heap. Would be wrong when: one variant is a multiple of the others (look for a failure inside the 60-second wait of `start.sh`, an unusually cold start, or a different JVM) or the class counts differ by thousands (a different set of auto-configured classes, for instance because a dependency is on one classpath only).

| Variant | Persistence | `Started ... in` seconds, run 1 | run 2 | run 3 | RSS (KB) | `java.cls.loadedClasses` | Notes |
|---|---|---|---|---|---|---|---|
| layered | jdbc | | | | | | |
| clean | memory | | | | | | |
| clean | jdbc | | | | | | |
| hexagonal | memory | | | | | | |
| hexagonal | jdbc | | | | | | |
| onion | memory | | | | | | |
| onion | jdbc | | | | | | |

### P-02 One request at a time: latency per variant and per persistence mode

Question: is the per-request time of the four variants the same within noise, and how large is the step from memory to jdbc? Related: sections 4 and 8.

```bash
# working directory: week-06 ; sequential, 300 requests per run; repeat the block per variant and per mode (layered: jdbc only)
V=clean ; MODE=memory                      # change V and MODE (memory|jdbc) per run
bash scripts/stop.sh all
bash scripts/start.sh --variant "$V" --persistence "$MODE" --lab
bash scripts/reset.sh "$V"
i=0 ; while [ "$i" -lt 300 ]; do i=$((i+1)); xfer "$V" "p02-$V-$MODE-$RUN-$i"; done > ".run/perf/p02-$V-$MODE.txt"
stats < ".run/perf/p02-$V-$MODE.txt"
audit "$V"                                 # expect transfers=300 ledgerEntries=600 balanced=true
```

PREDICTED: for the same mode the medians of the four variants lie within the run-to-run variation of one variant (ESTIMATE: memory about 1 to 3 ms, jdbc about 4 to 15 ms per request on loopback with a Docker database); jdbc is several times slower than memory in every variant that supports both. Would be wrong when: the medians of two variants in the same mode differ by more than the spread of the repeated runs of either one, consistently over three runs (then compare the effective configuration, the heap, the number of statements in the log with SQL logging OFF, and the pool, before blaming a style).

| Variant | Mode | Median seconds, run 1 | run 2 | run 3 | Max (run 1) | `audit` result | Notes |
|---|---|---|---|---|---|---|---|
| layered | jdbc | | | | | | |
| clean | memory | | | | | | |
| clean | jdbc | | | | | | |
| hexagonal | memory | | | | | | |
| hexagonal | jdbc | | | | | | |
| onion | memory | | | | | | |
| onion | jdbc | | | | | | |

### P-03 A burst on the hot pair: elapsed time and correctness per variant

Question: does a burst of parallel transfers on the one hot account pair take about the same time in all four variants, and does it stay correct? Related: sections 5.4 and 5.5, scenario S06-07 (correctness, with opposite directions; this experiment adds timing).

```bash
# working directory: week-06 ; jdbc for all four (layered needs it); repeat per variant; 200 requests, 20 at a time
V=clean
bash scripts/stop.sh all
bash scripts/start.sh --variant "$V" --persistence jdbc --lab
bash scripts/reset.sh "$V"
PORT="$(port_for "$V")"
time ( seq 1 200 | xargs -P 20 -I% curl -s -o /dev/null -w '%{http_code}\n' -X POST "http://127.0.0.1:$PORT/api/v1/transfers" \
         -H 'Content-Type: application/json' -H "Idempotency-Key: p03-$V-$RUN-%" \
         -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":1}' | sort | uniq -c )
audit "$V"                                 # expect transfers=200 ledgerEntries=400 balanced=true
```

PREDICTED: every answer is 201 (no 5xx, no deadlock), `balanced` is true, and the elapsed time is about 200 x W where W is the transaction time from the lock to the commit (ILLUSTRATIVE: 200 x 10 ms = 2 s); the four variants land within the noise of each other, clean perhaps slightly ahead by its one saved statement. Would be wrong when: any answer is not 201 (a pool timeout, a transaction timeout or a deadlock: the log in `.run/<variant>.log` and the S06-07 diagnostics say which), `balanced` is false (a lost update: a real defect, stop and report it), or the elapsed time of one variant is a multiple of the others (look at the pool and at the log, not at the style).

| Variant | 201 count | Other statuses | Elapsed (`real`), run 1 | run 2 | run 3 | `audit` balanced / transfers / ledgerEntries | Notes |
|---|---|---|---|---|---|---|---|
| layered | | | | | | | |
| clean | | | | | | | |
| hexagonal | | | | | | | |
| onion | | | | | | | |

### P-04 The memory snapshot grows with the history

Question: does the time per transfer on the memory adapters grow with the number of stored transfers, as section 5.3 reads `copy()`? Related: 17 section 8 item 2.

```bash
# working directory: week-06 ; memory adapters only (clean, hexagonal, onion); 10 batches of 1000 sequential transfers each
V=clean
bash scripts/stop.sh all
bash scripts/start.sh --variant "$V" --persistence memory --lab
bash scripts/reset.sh "$V"
b=0 ; while [ "$b" -lt 10 ]; do
  b=$((b+1)) ; i=0
  while [ "$i" -lt 1000 ]; do i=$((i+1)); xfer "$V" "p04-$V-$RUN-$b-$i"; done > ".run/perf/p04-$V-batch$b.txt"
  echo "batch $b (stored transfers before it: $(( (b-1)*1000 ))): $(tail -n 100 ".run/perf/p04-$V-batch$b.txt" | awk '$1==201 {print $2}' | sort -n | awk '{a[NR]=$1} END {print "median_of_last_100=" a[int((NR+1)/2)]}')"
done
audit "$V"                                 # expect transfers=10000 ledgerEntries=20000 balanced=true
```

PREDICTED: the median of the last 100 requests of each batch rises with the batch number (the snapshot copies about 4N elements per transfer), visibly so only toward the later batches; the first batches show no trend inside the noise. Ten thousand transfers consume 10000 of the 100000 minor units, so the funds suffice. Would be wrong when: the medians are flat from the first batch to the tenth (the copy is cheaper than assumed or the elements are not what `copy()` shows: re-read `MemoryState.copy`), or jump abruptly (a garbage-collection effect on a small heap: compare with `--heap 512m` and look at `jcmd <pid> GC.heap_info`).

| Batch | Stored transfers before the batch | clean: median of last 100 (s) | hexagonal | onion | Notes |
|---|---|---|---|---|---|
| 1 | 0 | | | | |
| 2 | 1000 | | | | |
| 3 | 2000 | | | | |
| 4 | 3000 | | | | |
| 5 | 4000 | | | | |
| 6 | 5000 | | | | |
| 7 | 6000 | | | | |
| 8 | 7000 | | | | |
| 9 | 8000 | | | | |
| 10 | 9000 | | | | |

### P-05 Database sessions held during a burst

Question: how many PostgreSQL sessions does one variant hold under a burst of 20 parallel requests, and in which state? Related: section 5.5, ASSUMPTION A-06.

Run ONE variant at a time (all four use the same role `pocketbank_app`, so their sessions cannot be told apart). The password is read INSIDE the container from its own environment, so nothing secret is on a host command line (the same technique as `scripts/db-up.sh`; the query goes in through standard input; verify on the Mac that `docker exec -i` and `psql -At` behave as written).

```bash
# working directory: week-06 ; terminal 1: start one variant on jdbc and fire a long burst in the background
V=clean
bash scripts/stop.sh all
bash scripts/start.sh --variant "$V" --persistence jdbc --lab
bash scripts/reset.sh "$V"
PORT="$(port_for "$V")"
( seq 1 400 | xargs -P 20 -I% curl -s -o /dev/null -X POST "http://127.0.0.1:$PORT/api/v1/transfers" \
    -H 'Content-Type: application/json' -H "Idempotency-Key: p05-$V-$RUN-%" \
    -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":1}' ) &

# terminal 2 (or the same terminal right after): sample the sessions a few times while the burst runs
docker exec -i pocketbank-w06-db sh -c 'PGPASSWORD="$PB_DB_PASSWORD" psql -h 127.0.0.1 -U pocketbank_app -d pocketbank -At' <<'SQL'
select state, coalesce(wait_event_type, '-') as wait_type, count(*) from pg_stat_activity where usename = 'pocketbank_app' group by 1, 2 order by 3 desc;
SQL
wait
```

PREDICTED: at most 10 sessions (the assumed Hikari maximum), most of them `active` with `Lock` as the wait event type while the burst runs, because ten transactions hold connections and wait for the two hot rows (section 5.5). Would be wrong when: more than 10 sessions appear (the pool is larger than assumed: read the effective Boot 4 default), or only one or two sessions appear (the requests did not overlap: the burst ran too short or the machine too slow to overlap them), or the burst shows connection timeout errors in `.run/<variant>.log` (the queue exceeded the 30-second connection timeout, which would be a finding about the hot pair and the pool, not about the style).

| Variant | Samples taken | Max sessions seen | States and wait types seen | Errors in the log | Notes |
|---|---|---|---|---|---|
| layered | | | | | |
| clean | | | | | |
| hexagonal | | | | | |
| onion | | | | | |

### P-06 The static cost proxies from the Compare tool

Question: what do the four code bases cost in files, lines and interfaces, and where is the framework inside the inner rings? These are static facts, not performance, and they are the numbers that the cost of structure of section 5 shows up in. Related: [adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md).

```bash
# working directory: week-06 ; needs only a JDK 21 (verify on the Mac)
bash scripts/compare.sh
```

PREDICTED values stated by the reviewers before any run (the review recount; UNVERIFIED until the tool runs; this author's own counts of section 5.6 are the other column; the verification record is [17-VERIFICATION.md](17-VERIFICATION.md)): `inner_spring_imports` layered 10, clean 0, hexagonal 0, onion 0; `inner_files` layered 26, clean 40, hexagonal 25, onion 38 (recount). Would be wrong when: the layered `inner_spring_imports` is 0 (the inner rings of layered are `service` and `model`, and `service` uses `@Service` and `@Transactional`, so zero would mean the tool does not see those imports: a tool defect to report) or any of the others is above 0 (a framework import in an inner ring: the ArchUnit rules should have failed first, which would be a rule defect).

| Key | layered | clean | hexagonal | onion | Notes |
|---|---|---|---|---|---|
| `main_files` (author's `find`: 46 / 73 / 59 / 69) | | | | | |
| `main_lines` (author's `wc`: 2429 / 3460 / 3153 / 3279) | | | | | |
| `main_packages` | | | | | |
| `inner_files` (PREDICTED 26 / 40 / 25 / 38) | | | | | |
| `inner_spring_imports` (PREDICTED 10 / 0 / 0 / 0) | | | | | |
| `inner_jdbc_imports` | | | | | |
| `framework_imports_total` | | | | | |
| `transactional_sites` (`<uses>:<file>;<file>` or `0:none`) | | | | | |
| `ports_or_interfaces` | | | | | |
| `test_files` | | | | | |
| `test_methods` (own tests recounted from the files: 92 / 161 / 132 / 112) | | | | | |
| `tests_with_spring` | | | | | |
| `tests_plain` | | | | | |

### P-07 The feedback loop: plain tests against Spring-context tests

Question: how much faster is a plain-test run than a full run, per variant? Related: section 6, scenarios S06-09 and S06-12.

```bash
# working directory: week-06 ; offline by default: PB_DB_PASSWORD is removed by test.sh, so database tests are skipped
time bash scripts/test.sh clean -- -Dtest='*PlainTest'
time bash scripts/test.sh clean
time bash scripts/test.sh layered -- -Dtest='*PlainTest'
time bash scripts/test.sh layered
time bash scripts/test.sh all -- -Dtest='Architecture*Test'
# with the database (generates and uses .run/db-password; the database must be up):
time bash scripts/test.sh all --with-db
```

PREDICTED: the plain subset of clean, hexagonal and onion runs in a small fraction of the full run's TEST time (an order of magnitude or more, ESTIMATE; the wall time of the Maven command shrinks less because Maven's own start-up and compile are the same); layered's plain subset is smaller (57 methods) and does not include the transfer rules; the full layered run offline skips the database-backed classes (the skipped count is not predictable, 17 section 8 item 15). Would be wrong when: the plain subset takes as long as the full run (Spring started in a plain test, or the Maven overhead hides the difference: compare the `Time elapsed` of the surefire report files, not the wall time) or a plain test fails because it needs a network or a database (a defect in the test).

| Command | Variant | `tests_run` | `skipped` | Maven wall time (`real`) | Surefire time (sum of the reports) | Notes |
|---|---|---|---|---|---|---|
| plain subset | clean | | | | | |
| full offline | clean | | | | | |
| plain subset | layered | | | | | |
| full offline | layered | | | | | |
| plain subset | hexagonal | | | | | |
| full offline | hexagonal | | | | | |
| plain subset | onion | | | | | |
| full offline | onion | | | | | |
| `Architecture*Test` | all four | | | | | |

### P-08 A replay during a burst: clean takes locks first, the others do not

Question: does a replay of an already stored request answer at once while other transfers are queueing, and does that differ between clean and the other three? Related: section 4, the table of small real differences.

```bash
# working directory: week-06 ; jdbc ; repeat per variant
V=clean
bash scripts/stop.sh all
bash scripts/start.sh --variant "$V" --persistence jdbc --lab
bash scripts/reset.sh "$V"
PORT="$(port_for "$V")"
xfer "$V" "p08-first-$RUN"                                   # the original request: 201
# a background burst keeps the hot pair busy
( seq 1 300 | xargs -P 20 -I% curl -s -o /dev/null -X POST "http://127.0.0.1:$PORT/api/v1/transfers" \
    -H 'Content-Type: application/json' -H "Idempotency-Key: p08-$V-$RUN-%" \
    -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":1}' ) &
# meanwhile replay the original request ten times: same key, same request; expect 200 each time
i=0 ; while [ "$i" -lt 10 ]; do i=$((i+1)); xfer "$V" "p08-first-$RUN"; done
wait
```

PREDICTED: every replay answers 200 in all variants; in layered, hexagonal and onion the replay is read without locking the accounts, so its time stays near the idle median of P-02, while in clean the replay first waits for the row locks (`lockForUpdate` precedes the key lookup in `TransferMoneyInteractor.applyOnce`), so its time during the burst rises toward the queue time of section 5.4. Would be wrong when: clean's replays are as fast as the others (the lock queue was short, or the burst finished before the replays started: lengthen the burst), or the other variants' replays are as slow as clean's (their first lookup is not outside the lock: re-read the code; a key lookup under READ COMMITTED does not wait for row locks, so this would surprise). This is a code difference, not a style: it would be equally possible to write clean's interactor with the lookup first, and each ordering has a reason (clean serialises same-key duplicates through the lock; the others re-check the key after taking the locks for the same purpose).

| Variant | Replay answers (status 200 count) | Median replay seconds during the burst | Median replay seconds, idle (P-02) | Notes |
|---|---|---|---|---|
| layered | | | | |
| clean | | | | |
| hexagonal | | | | |
| onion | | | | |

## 10. The million-user note (brief section 8)

Week 06 is not a million-user week. The lesson is structural: architecture is chosen to keep change cheap and testing fast. Do not read any number of this document as a capacity figure. The pointers instead:

- the real concurrency and isolation work behind the same transfer (retry on serialisation failure, isolation levels, an immutable ledger) belongs to Week 03; 17 section 8 items 10 and 12 say what this week leaves out;
- module boundaries inside one deployable, which is the next structural step after a clean internal architecture, belong to Week 07;
- a real transfer path avoids the hot pair of section 5.4 by partitioning accounts (many independent rows), keeps transactions short, bounds the connection pool and the queue, and measures with a real load tool and an open model (arrivals independent of completions). The closed bursts of this document hide coordinated omission (a slow reply delays the next request of a closed loop, so the slowness is under-counted): treat them as shape checks only. See [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) for the planning method and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) for this week's arithmetic;
- because the four variants share the lock order and the SQL shape, any measured difference between them should be traced to configuration (heap, pool, logging, warm-up) or to one of the small code differences of section 4 before it is attributed to a style.

## 11. Laptop limits, warm-up, GC and clocks

- One machine runs the JVM(s), PostgreSQL in a Docker VM and the load generator. CPU time, the VM's disk cache and thermal throttling move results by tens of percent between runs (ESTIMATE). Compare medians of at least three runs; ignore a single maximum.
- Warm-up: the first requests after a start run interpreted or lightly compiled code and load classes; discard at least 50 (the `stats` helper does) and, for a careful measurement, 500.
- Garbage collection: the default heap here is 256 MB (`PB_HEAP`); the memory adapters allocate a snapshot per transfer (section 5.3), so a long run on memory creates garbage in proportion to the history. A larger heap changes the pauses, not the design: change one thing at a time (`--heap 512m`) and record it.
- Clocks: `curl -w '%{time_total}'` is the client's wall clock including connection set-up on a fresh connection (it opens a new connection per invocation, so each sample includes TCP set-up on loopback: microseconds, ESTIMATE). A keep-alive load tool would not; do not compare numbers from different tools.
- Docker Desktop on macOS runs PostgreSQL inside a Linux VM: commit flush time depends on the VM's virtual disk and on fsync handling, and is the largest single source of variance for jdbc experiments (ASSUMPTION; verify on the Mac).
- Four JVMs may run at once, but run ONE variant at a time for any timing experiment, otherwise they compete for the same CPU and the same database.
- Do not record JFR files or take heap dumps of a lab JVM that connected to the database and share them: the environment of the process, including `PB_DB_PASSWORD`, can be part of the dump.

## 12. Checklist before believing a number

1. The prediction was written before the run.
2. Exactly one variant was running, with the stated persistence and heap, and `--lab` only for the experiments that need a reset.
3. The first 50 requests were discarded and the run was repeated at least three times.
4. Every answer in the sample was 201 (or the stated status): the status histogram is part of the result, and `audit` says `balanced` true after the run.
5. The same tool, the same machine state (power, nothing else heavy) and the same data (after `reset.sh`) were used for every row of one table.
6. For a comparison between variants: the code differences of section 4 were considered, the effective configuration was the same, and the difference exceeds the run-to-run variation of one variant.
7. For a memory against jdbc comparison: the database was healthy (`bash scripts/db-up.sh` finished), and the container was not shared with another heavy task.
8. The machine notes of section 14 are filled in.
9. No secret, no environment dump and no `.run/db-password` content was copied into the notes.

## 13. Summary of predictions (all PREDICTED, none measured)

| ID | Prediction | Would be wrong when |
|---|---|---|
| P-01 | the four variants start within about a second of each other per mode; jdbc is slower than memory; class counts differ by tens to hundreds | one variant is a multiple of the others, or class counts differ by thousands |
| P-02 | per-request medians of the four variants agree within run-to-run noise per mode; jdbc is several times slower than memory | two variants differ by more than their own spread over three runs |
| P-03 | the hot-pair burst gives only 201, `balanced` true and an elapsed time of about burst size times the transaction time, equal across variants within noise | any non-201, `balanced` false, or one variant a multiple of the others |
| P-04 | memory time per transfer rises with stored history (about 4N elements copied), visible toward the later batches | flat across all batches, or an abrupt jump |
| P-05 | at most 10 sessions per variant (assumed Hikari default), mostly active and waiting on a lock | more than 10 sessions, or a single session |
| P-06 | `inner_spring_imports` layered 10, others 0; `inner_files` 26 / 40 / 25 / 38 | layered 0 or another variant above 0 |
| P-07 | plain subset is an order of magnitude or more faster in test time than the full run for clean, hexagonal, onion; layered's plain subset omits the transfer rules | plain subset not faster, or a plain test needs infrastructure |
| P-08 | replays stay fast in layered, hexagonal, onion during a burst and slow in clean (locks first) | clean's replays equally fast, or the others equally slow |

The headline, restated: structure costs lines, files and discipline, and repays them in the feedback loop and in the cost of change; it does not move the request time at this scale.

## 14. Machine notes and results log (BLANK: fill from your own runs)

| Item | Value |
|---|---|
| Date | |
| Mac model, chip, RAM | |
| macOS version | |
| JDK (`java -version`) | |
| Maven (`mvn -v`) | |
| Docker Desktop version, VM memory and CPUs | |
| PostgreSQL image digest or version (`postgres:16`) | |
| Heap (`PB_HEAP` or `--heap`) | |
| Power, other applications running | |
| Effective Tomcat thread and Hikari pool settings seen (A-05, A-06) | |
| Experiments run (P-01 .. P-08) and anything that deviated | |
| Prediction that was wrong and the hypothesis that explained it | |
