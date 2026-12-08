# 22 - Decision Defense (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. Nothing was compiled, tested, started or measured when this was written. All numbers are PREDICTED, ILLUSTRATIVE, ASSUMPTION or ESTIMATE; line counts are `wc -l` counts of the generated files and may be off by one for files without a trailing newline. Measurement tables are blank. No claim is made that a technology is universally best, and no claim is made that anything passed.

Purpose: a senior architect is paid to make decisions that survive hostile questions. This document prepares the defence of each Week 02 decision: the stakeholder question, the 30-second answer, the quantified trade-off, the competing proposal and why it lost for now, the cost in code and complexity, the evidence status, and the measurable condition that would reverse the decision. The decisions themselves are recorded in [adr/README.md](adr/README.md) and ADR-001 to ADR-016; this file is the rehearsal room, not the record.

Related: [13-QUESTIONS.md](13-QUESTIONS.md) (defence questions D1 to D5), [15-LEADERSHIP.md](15-LEADERSHIP.md) (how to run a defence), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 to C-20 in section 4, known defects and limitations in section 8), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

## 1. Decision register

| ADR | Decision | Status of evidence | Cheapest alternative that lost | Reversal cost (ESTIMATE) |
|---|---|---|---|---|
| [001](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md) | Java 21 and Spring Boot 4.0.0 with Spring MVC | Builds UNVERIFIED (C-01, C-14); 17 section 8 item 29 | Boot 3.5.x with MVC | Medium: one POM parent line and a few framework APIs |
| [002](adr/ADR-002-real-postgresql-not-h2.md) | Real PostgreSQL in tests and runtime, never H2 | Design; container start UNVERIFIED (C-02, C-03) | H2 in PostgreSQL mode | Low to switch tools, high in lost meaning |
| [003](adr/ADR-003-atomic-conditional-update.md) | Atomic conditional UPDATE, with an unsafe baseline kept for the lab | Tests written, NOT EXECUTED; S02-03 not run | `SELECT FOR UPDATE` or a version column | Medium: one strategy class and its tests |
| [004](adr/ADR-004-idempotency-key-with-unique-constraint.md) | Idempotency key stored in `reservations` with a UNIQUE constraint | Tests written, NOT EXECUTED; S02-02 not run | Application-level check or a separate key table | Medium: schema and replay rules |
| [005](adr/ADR-005-cart-does-not-reserve-checkout-does.md) | Cart does not reserve; checkout does | Design; `PhoneRushApiTest` NOT EXECUTED | Reserve on add-to-cart | Medium: new expiry semantics for carts |
| [006](adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md) | Expiry by guarded UPDATEs with an injected `Clock` | `ExpiryTest` NOT EXECUTED; S02-04 not run | `now()` in SQL or `SELECT FOR UPDATE SKIP LOCKED` workers | Low: parameter source at the call sites |
| [007](adr/ADR-007-jdbcclient-and-explicit-sql.md) | `JdbcClient` and explicit SQL, no JPA | Item 1 shows a real overload trap; UNVERIFIED (C-01, C-14) | JPA or jOOQ | High: every repository |
| [008](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md) | Pool 10 fixed size, 1000 ms connection timeout, bounded query and transaction timeouts | S02-06, S02-08 NOT EXECUTED; metric names UNVERIFIED (C-05, C-13) | A larger default pool | Very low: properties |
| [009](adr/ADR-009-platform-threads-default-virtual-threads-switch.md) | Platform threads by default, virtual threads as a switch | S02-05, S02-09 NOT EXECUTED (C-06, C-11) | Virtual threads on by default | Very low: one property |
| [010](adr/ADR-010-bounded-admission-lanes.md) | Two bounded admission lanes (bulkhead) | `AdmissionGateTest` and `ReadLaneSheddingTest` NOT EXECUTED; S02-07 not run | No admission, or one shared lane | Low: `AdmissionGate` behind `Admission` |
| [011](adr/ADR-011-deadlines-and-cancellation.md) | Cooperative deadline header and server-side cancellation | `DeadlineCancellationTest` NOT EXECUTED (C-12); S02-10 not run | No deadlines, client timeouts only | Low to medium |
| [012](adr/ADR-012-compose-postgresql-with-tests-against-it.md) | Compose-managed PostgreSQL with tests against it | Scripts NOT EXECUTED (C-09, C-16) | Testcontainers | Medium: test base class and scripts |
| [013](adr/ADR-013-loopback-token-admin-lab-endpoints.md) | Loopback binding, token admin, lab-only endpoints | `SecureDefaultsTest`, `AdminApiTest` NOT EXECUTED (C-17, C-19) | Separate admin service with identity | Medium: a new component |
| [014](adr/ADR-014-per-run-random-database-passwords.md) | Per-run random database passwords through the environment | Scripts NOT EXECUTED (C-09, C-17) | Fixed lab password in an env file | Low |
| [015](adr/ADR-015-payment-simulated-outside-the-transaction.md) | Payment simulated outside the transaction | Design; tests NOT EXECUTED; payment gap is item 31 | Payment call inside the transaction | Medium: confirm protocol and a payments table |
| [016](adr/ADR-016-schema-sql-initialisation-vs-flyway.md) | `schema.sql` initialisation, not Flyway | C-15 UNVERIFIED | Flyway from day one | Medium: versioned migration set |

## 2. Shared numbers used in the defences

All values derive from reading the code or from stated ASSUMPTIONS. They are not measurements; each carries the assumption that produced it, and a measured value must replace it before any decision uses it.

| ID | Quantity | Derivation | Label |
|---|---|---|---|
| N1 | Checkout transaction length | Five statements (key lookup, cart read, conditional decrement, reservation insert, stock event insert) plus a commit | counted from `AtomicCheckoutStrategy.doReserve` |
| N2 | Checkout hold time W | 6 round trips x 0.5 ms = 3 ms | ASSUMPTION (loopback, warm) |
| N3 | Hot-row lock hold after the UPDATE | 3 more statements plus commit = 4 round trips x 0.5 ms = 2 ms | ASSUMPTION |
| N4 | Single-SKU ceiling | 1 / 0.002 s = 500 transactions per second | ILLUSTRATIVE |
| N5 | Pool ceilings for checkout alone | Pool 10: 10 / 0.003 = 3,333 per second; pool 4: 1,333 per second | ILLUSTRATIVE |
| N6 | Lab pool ceilings at hold 200 ms | Pool 2: 10 per second; pool 5: 25; pool 10: 50; pool 2 at 1,500 ms: 1.33 | ILLUSTRATIVE (S02-05, S02-06, S02-08) |
| N7 | Optimistic attempts, k contenders on one row, one winner per round | k(k+1)/2: k = 10 gives 55 attempts for 10 successes; k = 100 gives 5,050 | ILLUSTRATIVE |
| N8 | Pessimistic lock hold | One extra round trip before the UPDATE: 2.5 ms against 2 ms, so 400 against 500 per second on one SKU | ILLUSTRATIVE (+25 percent) |
| N9 | Connection budget | `max_connections=100` (`compose.yaml`), 3 reserved, about 7 for admin and monitoring: about 90 for applications; 9 replicas at pool 10 | ILLUSTRATIVE (PostgreSQL defaults, verify) |
| N10 | Virtual threads queuing for the pool | 10,000 virtual threads, 10 connections, 3 ms hold: about 3,333 get a connection within the 1,000 ms timeout; about 6,667 receive `db_busy` | ILLUSTRATIVE |
| N11 | Admission arithmetic, read lane | 4 permits + 8 queue slots = at most 12 requests in or waiting for the lane; 100 simultaneous users shed at least 88 immediately | ILLUSTRATIVE |
| N12 | Little's Law with and without a lane | Offered 200 per second; W = 0.05 s gives L = 10; W = 2 s gives L = 400 in flight | ILLUSTRATIVE |
| N13 | Pinning | 2 carriers, 20 requests x 300 ms, pinned: 20 x 0.3 / 2 = 3 s; unpinned: about 0.3 to 0.6 s | PREDICTED (S02-09) |
| N14 | Billion per minute | 1,000,000,000 / 60 = 16.7 million per second; at 1 KB about 133 gigabits per second; at 2 ms per write 33,000 connections | ILLUSTRATIVE |
| N15 | Serializable retries | Under REPEATABLE READ or SERIALIZABLE one of k concurrent writers of a hot row commits per round, the others abort with 40001: k = 10 gives 9 aborts in the first round | ILLUSTRATIVE (PostgreSQL behaviour, verify) |
| N16 | Code sizes (lines) | `AtomicCheckoutStrategy` 123, `UnsafeCheckoutStrategy` 102, `AdmissionGate` 127, `ExpiryService` 74, `ConfirmService` 57, `InventoryRepository` 100, `ReservationRepository` 132, `ApiExceptionHandler` 95, `RequestContext` 119, `LabController` 218, `schema.sql` 56, `LoadGenerator` 577, `FlashSaleClient` 421, `scripts/lib.sh` 747; 50 main Java files, 30 of which import Spring; 22 test files with 118 `@Test` methods in 14 classes | counted |

Example consequence of N3 and N4: the hot row, not the pool and not the thread model, sets the ceiling for one SKU; every proposal below is judged against that.

## 3. Competing proposals

The seven proposals a sceptical reviewer will bring. Each entry follows the same shape: who proposes it and why it is attractive, the 30-second answer, the quantified trade-off, cost and complexity, evidence status, and what would reverse the decision.

### 3.1 Pessimistic locking: `SELECT ... FOR UPDATE`

Stakeholder question: "Lock the row, check, decrement. It is the textbook way, and everyone understands it."

30-second answer: it is correct and it is the right tool when a decision needs several rows or external input between read and write. Here the rule is a single-row inequality, so the check belongs in the statement: one round trip fewer inside the lock, and sold-out requests do not take the lock at all.

Quantified trade-off (ILLUSTRATIVE, ASSUMPTION 0.5 ms round trip):
- Lock hold: 2.5 ms against 2 ms (N8), 400 against 500 transactions per second on one SKU.
- Sold-out behaviour: `SELECT ... FOR UPDATE` takes the lock whether or not stock remains, so rejections queue behind buyers, each waiting its turn to hear "no". The conditional UPDATE whose current row version fails the predicate matches nothing and (PostgreSQL behaviour, verify with `bash scripts/db.sh locks`) does not wait for the lock. With 10,000 rejected attempts per second after sell-out, the pessimistic version is queued behind a 400-per-second lock; the atomic version answers from the predicate.
- Deadlock risk: grows with the number of rows locked and with inconsistent order (17 section 8 item 18 already has one lock-order risk).

Cost and complexity: two statements instead of one, a decision in Java between them, and a correctness rule ("always lock first") that every future writer must follow. The atomic statement carries the rule in the SQL.
Evidence status: S02-03 compares unsafe against atomic only; no pessimistic variant exists in the repository. This is an argument from the model, not from a run.
Reversal condition: a rule spanning several rows (a per-shopper limit across SKUs), or a decision that needs an external check between read and write. Action: add a pessimistic strategy behind `CheckoutStrategy` and compare under S02-01 conditions.

### 3.2 Optimistic locking: a version column

Stakeholder question: "No locks, no blocking, just retry on conflict. Scales better."

30-second answer: optimistic concurrency wins when conflicts are rare. A flash sale on one SKU is a conflict by construction: every buyer wants the same row at the same moment.

Quantified trade-off (N7): ten contenders and one winner per round cost 55 attempts for 10 outcomes, and 100 contenders cost 5,050; with a 3 ms attempt that is wasted database work growing with the square of the crowd, exactly when the database is most loaded. Retries add load to a saturated pool and need a bounded retry loop with jitter. It also does not remove the check: `WHERE version = :seen` fails for the winners' neighbours even when stock remains, so a buyer can be refused while units are still available unless the code retries until it sees zero stock.

Cost and complexity: a `version` column, a retry loop, a mapping of "stale" to a result, and tests of the retry bound. The atomic statement needs none.
Evidence status: argument from the model; no variant in the repository.
Reversal condition: low-contention data (many SKUs, each rarely contended, such as editing a product description), or a read-modify-write that cannot be expressed as one statement.

### 3.3 Redis counter in front

Stakeholder question: "Decrement in Redis, it does a hundred thousand operations a second. The database should not see the stampede."

30-second answer: a cache counter is a fast hint, not an authority. Use it to shed reads once stock is zero; keep the conditional UPDATE as the arbiter.

Quantified trade-off (ILLUSTRATIVE):
- Throughput: a Redis `DECR` does not hit a row lock, so it can sustain far more than the 500 per second of N4 (the ceiling that matters only while stock remains).
- Consistency: after a failover, eviction or lost write, the counter and the database can disagree; you still need the database write for the reservation, so the work is added, not replaced, and you need reconciliation. A decrement in Redis followed by a failed insert leaves the counter wrong unless you compensate; the chance is small per request and certain over enough requests.
- Failure behaviour: if Redis is down, either the sale stops or the system bypasses the counter and the database absorbs the stampede, which is the case it was meant to avoid.
- For 3 units and 10 buyers the counter saves nothing: the database sees ten attempts.

Cost and complexity: a new dependency (Weeks 13 and 16 host caches and locks), a client library, timeouts, a failover story, a reconciliation job, and a test environment. A Redis lock or counter is a hint, never correctness authority ([../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) entry 4.6).
Evidence status: none in this repository; Week 13 and Week 16 are the planned homes.
Reversal condition: sustained reserve or read attempts above about 60 percent of the measured single-row ceiling for the SKU with stock still remaining, or a measured database overload from sold-out reads. Action: a sold-out flag in the cache first (read shedding), then a counter only if the writes themselves saturate.

### 3.4 Kafka queue in front

Stakeholder question: "Put the requests on a queue and process them in order. Fair, durable, absorbs spikes."

30-second answer: a queue changes the product from a synchronous answer to "we received your request" and needs notification, idempotent consumers and an outbox; it does not remove the single-row serialisation downstream. It is the right tool when the write rate exceeds the hot-row ceiling or when decoupling is a requirement, and Weeks 11 and 15 build it.

Quantified trade-off (ILLUSTRATIVE): a queue per SKU with one consumer processes at most about 1 / (2 ms) = 500 reserves per second (N4), the same ceiling as the direct path, but it absorbs a spike of any length at the cost of latency: a backlog of 50,000 requests drains in 100 seconds at 500 per second (50,000 / 500), longer than the 120-second reservation TTL scale buyers expect, and the early buyers' answers arrive while the later ones still wait. Ordering is per partition, not global; arrival order at the broker is not arrival order at the edge, so "fair" is still not a guarantee (Q18).

Cost and complexity: a broker (a sizable container on the laptop), producer and consumer configuration, partition-key design (a hot SKU is a hot partition), a status endpoint or push channel so the buyer learns the result, an outbox for exactly-once effects, a poison-message policy, and more failure modes.
Evidence status: none in this repository.
Reversal condition: sustained arrivals above the measured single-row ceiling for longer than the business accepts as queueing delay; or a requirement to accept orders while the database is down. Action: a bounded queue with an explicit admission policy and visible status.

### 3.5 A bigger pool

Stakeholder question: "We saw `db_busy`. Raise the pool to 100."

30-second answer: pool size sets how many statements run at once; past the database's useful concurrency it adds queueing inside the database. If the cause is a slow statement or a hot row, a larger pool makes more requests wait on the same bottleneck.

Quantified trade-off:
- A pool of 100 on one replica consumes all of `max_connections=100` (N9): nothing is left for admin, the expiry worker, a second replica, or `docker exec` psql.
- Little's Law (N12): the ceiling is N / W; if W rises with N because the work is serialised, the ceiling does not rise with N. At pool 2 and 200 ms: 10 per second; at pool 10: 50 (N6) only while the database scales with concurrency.
- Each added PostgreSQL backend is a process with memory and scheduling cost; on the lab's 512 MB container limit (`mem_limit: 512m`) a large number of sessions risks memory pressure.
- The admission lanes (4 permits each) would still bound concurrent work, so a pool above 8 is unused unless the lanes are widened too.

Cost and complexity: one property, but the consequence is a retuned connection budget and a changed failure mode.
Evidence status: S02-06 shows the too-small side; the too-large side cannot be shown honestly on a laptop where the generator, JVM and database share cores.
Reversal condition: measured pool `pending` above 0 with database CPU and lock waits low, and `lambda * W` demanding more connections than configured. Action: raise by the computed amount, re-run the load, watch database CPU.

### 3.6 Virtual threads everywhere

Stakeholder question: "Turn virtual threads on by default; it is the Java 21 way and it removes thread limits."

30-second answer: it removes the cost of waiting, not the wait. The bottleneck of this service is the database connection pool, whose ceiling is N / W under any thread model; virtual threads let many more requests queue for it, and on Java 21 any blocking inside `synchronized` pins the carrier.

Quantified trade-off:
- N10: 10,000 virtual threads in front of 10 connections at 3 ms hold: only about 3,333 of them are served within the 1,000 ms timeout; about 6,667 time out with `db_busy`. With platform threads the Tomcat limit (200) and the lanes would have throttled earlier; the bound is gone unless the lanes remain in front.
- N13: pinning with two carriers turns 300 ms waits into 3 s total for 20 requests instead of 0.3 to 0.6 s; library code with `synchronized` around I/O is not visible in a code review of this repository (check the JDBC driver version, C-01).
- Benefits where they exist: many slow outbound calls holding no scarce resource (a gateway fan-out), and simpler blocking code.

Cost and complexity: zero code (`spring.threads.virtual.enabled`); the cost is review effort for pinning, memory growth from thread-locals multiplied by the number of virtual threads, and the loss of an implicit concurrency limit.
Evidence status: S02-05 and S02-09 NOT EXECUTED; the property and the JFR event are UNVERIFIED (C-06, C-11).
Reversal condition: measurements show equal or better p99 and error rate with virtual threads on the same load, no pinned events above the threshold in a JFR recording, and the lanes remain in place. Action: switch the default through the property and keep the lanes.

### 3.7 Serializable isolation everywhere

Stakeholder question: "Make every transaction SERIALIZABLE and stop reasoning about races."

30-second answer: serializable turns races into aborts that the application must retry; it does not make the hot row faster. For a single-row inequality the atomic statement under READ COMMITTED is both correct and cheaper.

Quantified trade-off (N15): under SERIALIZABLE (or REPEATABLE READ) ten concurrent writers of one row produce one commit and nine 40001 aborts in the first round; every aborted transaction repeats its statements, so the work is the 55-attempt pattern of N7 with extra predicate-lock bookkeeping memory. The idempotency code relies on seeing a concurrent winner's commit in a second statement (READ COMMITTED), which a snapshot isolation level would hide until the transaction ends. The default 5-second transaction timeout and the pool's 1,000 ms wait interact badly with retry storms.

Cost and complexity: a retry loop with jitter and a bound around every transaction; mapping of 40001 (it lands in the lock-failure exception family and then 503 `db_busy` in `ApiExceptionHandler`, verify), and tests for each.
Evidence status: argument from the model; no tests at other isolation levels.
Reversal condition: a business rule that spans rows and cannot be written as one statement (for example "at most two units per shopper across all SKUs"). Action: SERIALIZABLE for that transaction only, with a bounded retry loop.

## 4. ADR-by-ADR defence

### 4.1 ADR-001: Java 21 and Spring Boot 4.0.0 with Spring MVC ([ADR-001-java-21-and-boot-4-with-spring-mvc.md](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md))

Stakeholder questions: "Why a framework version nobody here has verified?" and "Why not reactive?"
30-second answer: the curriculum targets Boot 4.x with the version pinned in `pom.xml`; the first-build risks are listed as checks (C-01 artifacts, C-04 JSON shape, C-05 metric names, C-12 and C-13 exception mapping, C-14 test discovery). JDBC is blocking, so a reactive stack would still block on the driver; MVC keeps stack traces and thread dumps readable, which Week 02 depends on.
Quantified trade-off: Spring coupling: 30 of 50 main files import Spring (N16); the domain records, `AdmissionGate` and the lab tools are plain Java and keep a framework surprise contained. WebFlux would change every controller and bring no benefit while the driver blocks.
Competing proposal: pin Boot 3.5.x. Case for: lower first-build risk. Case against: later weeks assume 4.x. Mitigation: verify first; fall back to the newest stable line and record it.
Cost and complexity: one POM line; the web layer is the `api` package of small controllers plus one exception handler (95 lines).
Evidence status: UNVERIFIED; the largest single unknown of the week (17 section 8 item 29).
Reversal condition: C-01 fails, or a library the lab needs drops Java 21.

### 4.2 ADR-002: real PostgreSQL, not H2 ([ADR-002-real-postgresql-not-h2.md](adr/ADR-002-real-postgresql-not-h2.md))

Stakeholder questions: "H2 is faster and needs no Docker. Why a real database?"
30-second answer: the behaviour under test is PostgreSQL's: row-lock re-evaluation, partial unique indexes, `UPDATE ... RETURNING`, SQLSTATE 57014 and 40P01, `pg_sleep`, `pg_stat_activity`. H2 reproduces syntax, not concurrency semantics.
Quantified trade-off: cost is a container (512 MB limit in `compose.yaml`) and a few seconds of start-up; benefit is that 118 tests mean something. A test suite that passes on H2 and a service that runs on PostgreSQL is the worst combination.
Competing proposal: H2 for speed with a PostgreSQL smoke test. Rejected: the smoke test would not cover the races that matter.
Cost and complexity: tests fail loudly when the database is down (by design), so Docker is a prerequisite.
Evidence status: design; `SchemaConstraintsTest` depends on it; container start UNVERIFIED (C-02, C-03).
Reversal condition: none for locking tests. Pure unit tests (`AdmissionGateTest`, `RequestContextTest`) already run without a database.

### 4.3 ADR-003: atomic conditional UPDATE ([ADR-003-atomic-conditional-update.md](adr/ADR-003-atomic-conditional-update.md))

Stakeholder questions: "Why not `FOR UPDATE`, a version column, or a Redis counter?" and "Why ship the broken version?"
30-second answer: one statement enforces a single-row inequality at the smallest lock hold; see sections 3.1 to 3.3. The unsafe strategy exists as a controlled baseline, fenced by the lab flag, a separate instance and schema, and a distinct stock-event reason (D2 in [13-QUESTIONS.md](13-QUESTIONS.md)).
Quantified trade-off: about 500 reserves per second per SKU at the ASSUMED 2 ms lock hold (N4), against 400 for pessimistic (N8) and with 55 attempts for 10 successes for optimistic (N7).
Cost and complexity: `AtomicCheckoutStrategy` 123 lines plus `UnsafeCheckoutStrategy` 102 lines kept only for the lab.
Evidence status: `AtomicCheckoutTest` (14) and `UnsafeCheckoutTest` (6) NOT EXECUTED; S02-03 reports the race rather than asserting it (17 section 8 item 25).
Reversal condition: a multi-row rule, or one SKU above about 60 percent of the measured single-row ceiling.

### 4.4 ADR-004: idempotency key with a unique constraint ([ADR-004-idempotency-key-with-unique-constraint.md](adr/ADR-004-idempotency-key-with-unique-constraint.md))

Stakeholder questions: "Why store the key in the reservation row?" and "Why do rejections not replay?"
30-second answer: the unique constraint is the arbiter under concurrency; storing the key with the business row makes the key and the effect atomic. Rejections are not stored so that a retry after `out_of_stock` or 503 is a fresh attempt that may succeed after an expiry returns a unit.
Quantified trade-off: one unique index on `idempotency_key` (about one extra index write per reserve); no separate key table, no cleanup job; cost: key lifetime equals row lifetime, replay of an expired reservation answers 200 with status EXPIRED (item 24), and no request fingerprint is compared.
Competing proposal: a separate idempotency table that stores the full response (replays everything including errors). Better for payments; more code and storage. Reversal: payment-grade requirements.
Cost and complexity: three replay rules in 20 lines (`replayOrConflict`, the duplicate-key catch, the re-read after a failed decrement, item 2).
Evidence status: tests NOT EXECUTED (`AtomicCheckoutTest.sameKeySubmittedBySixThreadsOfTheSameShopperCreatesOneReservationAndFiveReplays`).
Reversal condition: need to replay rejections or detect payload changes.

### 4.5 ADR-005: cart does not reserve, checkout does ([ADR-005-cart-does-not-reserve-checkout-does.md](adr/ADR-005-cart-does-not-reserve-checkout-does.md))

Stakeholder questions: "Customers will think the phone is theirs when it is in the cart."
30-second answer: browsing and intending must not consume scarce stock; ten shoppers can all have a cart for three phones (S02-01 shows `available` stays 3 until checkout). A reservation is a commitment with a timer.
Quantified trade-off: reserve-on-add would hold units for abandoned carts; with a 120 s TTL and ten browsers all three units could be held by non-buyers; the product must show honest wording ("not reserved until checkout").
Cost and complexity: none; cart writes share the read lane (an implementation detail).
Evidence status: `PhoneRushApiTest.tenShoppersFillCartsThenExactlyThreeReservationsSucceedAndSevenAreOutOfStock` NOT EXECUTED.
Reversal condition: product wants held carts; then carts get their own expiry and a cap per shopper.

### 4.6 ADR-006: expiry by guarded updates, injected clock ([ADR-006-expiry-by-guarded-updates-with-injected-clock.md](adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md))

Stakeholder questions: "Why not a lock? Why not the database clock?"
30-second answer: guarded UPDATEs make confirm and sweep mutually exclusive without locks; an injected clock makes the boundary testable without sleeps (Q17).
Quantified trade-off: per-reservation transactions of one statement plus one increment (about 4 round trips, 2 ms ASSUMPTION), safe with any number of sweepers; the price is skew risk between replicas (item 27): a 2 s skew on a 120 s TTL changes the effective TTL by under 2 percent but can pick the wrong winner at the boundary.
Competing proposal: `now()` in SQL; leader-elected sweeper. Fair for production; tests then need clock tricks.
Cost and complexity: `ExpiryService` 74 lines, `ClockConfig`, `MutableClock` in tests.
Evidence status: `ExpiryTest` (10) NOT EXECUTED; S02-04 not run; the lock-order risk is item 18.
Reversal condition: a second replica with measurable skew, or boundary disputes.

### 4.7 ADR-007: `JdbcClient` and explicit SQL ([ADR-007-jdbcclient-and-explicit-sql.md](adr/ADR-007-jdbcclient-and-explicit-sql.md))

Stakeholder questions: "Why hand-written SQL in 2026?" and "Did it not cause bugs?"
30-second answer: the hot statements are the design; an ORM hides lock scope, statement count and hold time, the quantities this week studies. The first review found that a named `int` parameter binds to the positional overload (item 1), fixed by boxing; that is the honest cost.
Quantified trade-off: about 400 lines across six repository files (counted) against a mapped model; every statement visible in `bash scripts/db.sh plan`; the price is repetition and the overload trap.
Competing proposal: JPA with `@Version` (optimistic) or `@Lock(PESSIMISTIC_WRITE)`. Lower typing, hidden statements, lazy-loading surprises; fine for CRUD.
Cost and complexity: `JdbcClient` signatures UNVERIFIED for Spring 7 (C-14, item 29).
Evidence status: static only.
Reversal condition: a large CRUD surface where SQL repeats, or a team that needs it.

### 4.8 ADR-008: HikariCP sizing and bounded timeouts ([ADR-008-hikaricp-sizing-and-bounded-timeouts.md](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md))

Stakeholder questions: "Why only 10, and why fail after one second?"
30-second answer: size comes from `lambda * W` (N2, N5) and the database's useful concurrency, not from habit; a short wait turns overload into a fast, honest 503 instead of a long queue; bounded query (2 s) and transaction (5 s, read-only 10 s) timeouts cap hold time.
Quantified trade-off: pool 10 and 3 ms gives 3,333 per second for checkout (N5), far above ten buyers; pool 100 would take all 100 connections (N9). A fixed-size pool (`minimum-idle` equal to maximum) avoids resizing under load; with `--pool 2` Hikari caps the minimum idle, and `start.sh --pool` sets both (item 28).
Competing proposal: bigger default pool (section 3.5).
Cost and complexity: properties plus the discipline of labelled ASSUMPTIONS.
Evidence status: S02-06, S02-08, `PoolExhaustionTest` NOT EXECUTED; metric names UNVERIFIED (C-05, C-13).
Reversal condition: measured headroom or a connection budget that forces a pooler.

### 4.9 ADR-009: platform threads by default, virtual threads as a switch ([ADR-009-platform-threads-default-virtual-threads-switch.md](adr/ADR-009-platform-threads-default-virtual-threads-switch.md))

Stakeholder questions: "Why is the new feature off?"
30-second answer: the bottleneck is the pool; virtual threads add waiters, not capacity (section 3.6); the switch and the evidence are in the lab so the claim is tested, not assumed.
Quantified trade-off: N10 and N13.
Competing proposal: virtual threads default (section 3.6).
Cost and complexity: one property, one script flag (`--vthreads`, `--carriers`), the lab pin endpoints.
Evidence status: S02-05, S02-09 NOT EXECUTED; the pinning evidence is reported, not asserted (item 21).
Reversal condition: measured gain with no pinning and lanes in place.

### 4.10 ADR-010: bounded admission lanes ([ADR-010-bounded-admission-lanes.md](adr/ADR-010-bounded-admission-lanes.md))

Stakeholder questions: "Why refuse customers?" (D4 in [13-QUESTIONS.md](13-QUESTIONS.md)) and "Why two lanes?"
30-second answer: explicit early rejection beats implicit late failure (N11, N12); separate lanes keep checkout capacity when reads are flooded (`ReadLaneSheddingTest.theCheckoutLaneStillServesAReserveWhileTheReadLaneIsSaturated`).
Quantified trade-off: 100 simultaneous readers shed at least 88 at once (N11); L stays near 10 instead of 400 (N12). Costs: some legitimate readers see 503; lane permits are per replica; permits are held during a real payment call.
Competing proposal: no admission, or one shared lane. The first loses the tail latency; the second loses the protected path.
Cost and complexity: `AdmissionGate` 127 lines, `Admission` 44 lines, two properties blocks.
Evidence status: `AdmissionGateTest` (10), `ReadLaneSheddingTest` (3) NOT EXECUTED; S02-07 not run; the expiry worker is outside the lanes (item 26).
Reversal condition: lane rejections below the measured database capacity (limits too low), or a gateway providing the same protection.

### 4.11 ADR-011: deadlines and cancellation ([ADR-011-deadlines-and-cancellation.md](adr/ADR-011-deadlines-and-cancellation.md))

Stakeholder questions: "Does a client timeout stop the work?" and "Why not a deadline on every statement?"
30-second answer: a client timeout stops nothing; the deadline header bounds waiting cooperatively and server-side `statement_timeout` cancels for real (shown by `/lab/slow`). The transaction timeout is applied by Spring as the statement timeout inside a transaction (item 3).
Quantified trade-off: ordinary endpoints do not push the remaining budget into `statement_timeout`; the default bound is 2 s outside a transaction, 5 s in checkout and expiry, 10 s for read-only lab holds. A 300 ms deadline cancels a 3 s `pg_sleep` after about 0.3 s (PREDICTED, S02-10).
Cost and complexity: `RequestContext` 119 lines, a filter, one cause-chain check (item 7).
Evidence status: `DeadlineCancellationTest` (5), `RequestContextTest` (8) NOT EXECUTED; a non-lab 57014 test is pending (item 30).
Reversal condition: need per-statement budget propagation everywhere: `SET LOCAL statement_timeout` from the header in every transaction.

### 4.12 ADR-012: Compose-managed PostgreSQL with tests against it ([ADR-012-compose-postgresql-with-tests-against-it.md](adr/ADR-012-compose-postgresql-with-tests-against-it.md))

Stakeholder questions: "Why not Testcontainers?" (Q26)
30-second answer: one stack for tests and scenarios, visible to the learner, no extra Java dependency. Isolation by schema (`phonerush_test`).
Quantified trade-off: Compose pays the container start once per many runs; Testcontainers pays per run for isolation; schema pollution between test classes is the failure mode (shared database), and a failed first init leaves a volume that skips init scripts (item 32).
Competing proposal: Testcontainers. Better in CI with parallel jobs.
Cost and complexity: `scripts/test.sh` 35 lines and `scripts/db-up.sh` 100 lines; tests need Docker.
Evidence status: scripts NOT EXECUTED (C-09, C-16).
Reversal condition: CI with parallel jobs, or schema pollution producing flaky tests.

### 4.13 ADR-013: loopback binding, token admin, lab endpoints ([ADR-013-loopback-token-admin-lab-endpoints.md](adr/ADR-013-loopback-token-admin-lab-endpoints.md))

Stakeholder questions: "Is a static token and an open lab acceptable?" (D5)
30-second answer: for a loopback-only teaching lab with stated limits; not for anything else. Controls: 127.0.0.1 binding, per-run random token in a mode-600 file, constant-time compare, 503 `admin_disabled` until configured, exact confirmation string for reset, lab controller absent unless enabled, actuator limited to health and metrics.
Quantified trade-off: lab and admin code share the process: the cost is an attack surface that is zero while loopback holds and unacceptable if it does not; no rate limit on token guesses (item 17); JSON bodies not size-capped (item 16).
Competing proposal: a separate admin deployable with identity. Right for production.
Cost and complexity: `AdminAuth`, `AdminController`, `LabController` (218 lines).
Evidence status: `SecureDefaultsTest` (9), `AdminApiTest` (8), `AdminDisabledApiTest` (3) NOT EXECUTED (C-17, C-19).
Reversal condition: any non-loopback exposure.

### 4.14 ADR-014: per-run random database passwords ([ADR-014-per-run-random-database-passwords.md](adr/ADR-014-per-run-random-database-passwords.md))

Stakeholder questions: "Why not a fixed lab password in `env.example`?"
30-second answer: no password exists in any committed file or command line; two passwords generated per run into mode-600 files and passed through environment variables; `compose.yaml` refuses to start without them (the `:?` form).
Quantified trade-off: the container environment and `docker inspect` still expose them locally (stated); `ps eww` on macOS may show environment values (C-17); rotation equals `bash scripts/reset.sh --yes` (destructive, loses data); the init script keeps the cleartext out of server logs by switching statement logging off for its session (item 14).
Competing proposal: fixed password in an env file; easier, trains a bad habit and leaks into commits.
Cost and complexity: generation logic in `db-up.sh`, the `\getenv` use in the init script, `load_db_passwords` in `lib.sh`.
Evidence status: NOT EXECUTED; psql 15+ `\getenv` assumed from the postgres:16 image (verify, C-03).
Reversal condition: shared machine or deployment: a secret store ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)).

### 4.15 ADR-015: payment simulated outside the transaction ([ADR-015-payment-simulated-outside-the-transaction.md](adr/ADR-015-payment-simulated-outside-the-transaction.md))

Stakeholder questions: "Why not make payment and confirmation atomic?"
30-second answer: a slow provider must not hold a database connection: at 0.8 s per call a pool of 10 supports 12.5 per second instead of 3,333 (N5). The cost is the loss of atomicity, which a protocol (authorise, guarded confirm, void or capture) must replace.
Quantified trade-off: the known gap: payment is authorised before the guarded update, so a lost race leaves an authorisation with no void (item 31, [13-QUESTIONS.md](13-QUESTIONS.md) Q30).
Competing proposal: payment inside the transaction. Simple, wrong under any real latency.
Cost and complexity: none in the lab (a pure function); a payments table, a void call and reconciliation in a real system.
Evidence status: design; `PhoneRushApiTest.aDeclinedPaymentGives402AndLeavesTheReservationUnchanged` NOT EXECUTED.
Reversal condition: a payment protocol that requires atomicity: use an outbox and saga (Week 10).

### 4.16 ADR-016: `schema.sql` initialisation versus Flyway ([ADR-016-schema-sql-initialisation-vs-flyway.md](adr/ADR-016-schema-sql-initialisation-vs-flyway.md))

Stakeholder questions: "How will you migrate production?"
30-second answer: you will not with this mechanism: idempotent `CREATE ... IF NOT EXISTS` at every start is enough for a disposable lab; the first deployment or schema change on live data needs versioned migrations.
Quantified trade-off: zero extra dependency and 56 lines of DDL against Flyway's history table, checksums and tooling; `spring.sql.init.mode=always` with `currentSchema` selecting one of three schemas is UNVERIFIED (C-15).
Competing proposal: Flyway from day one. Better habit; more setup for a lab that resets its schema.
Cost and complexity: none now; a migration set later (Week 21 covers evolution).
Evidence status: not executed.
Reversal condition: first deployment, or any change on existing data.

## 5. Stakeholder question bank

Short answers to the questions people actually ask. Each points to where the full answer lives.

| # | Question | Short answer | Where |
|---|---|---|---|
| 1 | Can you guarantee nobody gets an error during the drop? | No: guarantee no oversell and no wrong error; seven of ten get `out_of_stock` | [13-QUESTIONS.md](13-QUESTIONS.md) Q27, [15-LEADERSHIP.md](15-LEADERSHIP.md) 2.1 |
| 2 | Is it first come, first served? | Roughly; not a promise | Q18 |
| 3 | What if a customer double-taps? | Same key replays; stock moves once | Q10, S02-02 |
| 4 | What if the phone is reserved but never paid? | It returns after the TTL (120 s default) | Q16, S02-04 |
| 5 | What if they pay after expiry? | 409; the money side has a known gap | Q30, item 31 |
| 6 | How many users can it take? | Unknown: nothing was measured; the arithmetic bound for one SKU is about 500 per second under ASSUMED values | N4, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |
| 7 | Why does it say "busy"? | A lane or the pool bounded demand; nothing was reserved or charged | Q15, Q2 |
| 8 | Will virtual threads make it faster? | Not the database part | Q3, section 3.6 |
| 9 | Why not just add replicas? | They add connections and waiters on the same row; the connection budget breaks first | Q31 |
| 10 | Can we cache the product page? | Yes for reads; stock shown is a hint | Q28 |
| 11 | Why not NoSQL? | The invariant is a transactional single-row rule; see Week 03 and Week 13 for comparisons | [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) |
| 12 | Is the admin API secure? | For loopback only; see ADR-013 and its limits | D5, [12-SECURITY.md](12-SECURITY.md) |
| 13 | What does the database cost at peak? | Structure only; no prices | [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section 8 |
| 14 | How do you know it works? | Statically reviewed; nothing was run; C-01 to C-20 decide it | [17-VERIFICATION.md](17-VERIFICATION.md) |
| 15 | What is the first thing to check at 3 a.m.? | `bash scripts/db.sh activity`, then `locks`, then `/admin/stats` | [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) |
| 16 | What breaks if a replica's clock is wrong? | Expiry boundary winners; never a double release | Q17, item 27 |
| 17 | Can an unpaid reservation block someone forever? | No: guarded sweep, one reservation per shopper and SKU only while active | Q16 |
| 18 | Will a deploy lose reservations? | State is in PostgreSQL; in-flight requests need retry with the same key | [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) |
| 19 | Why is there a deliberately broken class? | A controlled baseline, fenced | D2 |
| 20 | Why not just use a queue? | It changes the product and does not remove the hot row | section 3.4, D1 |

## 6. Cost and complexity summary

| Decision | New code (lines, counted) | New concepts a newcomer must learn | Operational burden |
|---|---|---|---|
| Atomic UPDATE (ADR-003) | `AtomicCheckoutStrategy` 123 | Row locks, affected-row semantics | Reconciliation query |
| Unsafe baseline (ADR-003) | `UnsafeCheckoutStrategy` 102 | Lost update | A second instance in the lab only |
| Idempotency (ADR-004) | inside the strategy, schema 1 index | Replay rules | Key retention |
| Expiry (ADR-006) | `ExpiryService` 74, `ExpiryWorker` 47 | Guarded updates, clock | Sweep lag alert |
| Admission lanes (ADR-010) | `AdmissionGate` 127, `Admission` 44 | Bulkhead, shedding, `Retry-After` | Rejection-rate alert, per-replica sizing |
| Deadlines (ADR-011) | `RequestContext` 119, filter | Cooperative versus real cancellation | `statement_timeout` policy |
| Pool and timeouts (ADR-008) | properties | `N / W` | Pool pending alert |
| Compose and scripts (ADR-012, 014) | 14 scripts, 1,817 lines (counted; `lib.sh` is 747 of them) | Compose, bash 3.2 | Reset procedure |
| Lab and admin (ADR-013) | `LabController` 218, `AdminController` 123 | Lab flag | Keep lab out of production |
| Tests | 22 test files, 118 `@Test` methods | Barriers, mutable clock, real PostgreSQL | Database must be running |

## 7. Reversal conditions (measurable)

A decision is only defended if you can say what would end it. Thresholds are ILLUSTRATIVE; set the real value from measurements.

| Decision | Reverse when | Measure | Action |
|---|---|---|---|
| Atomic UPDATE | Reserve attempts on one SKU above about 60 percent of the single-row ceiling while stock remains | Transactions per second against the lock-hold ceiling (N4), `db.sh locks` | Sold-out cache flag, then sharded counters or a queue |
| Idempotency by unique constraint | Need to replay rejections or detect changed payloads | Support cases, payment audits | Separate key table with a request fingerprint |
| Cart does not reserve | Product requires held carts | Business decision | Cart expiry and caps |
| Guarded expiry with application clock | A second replica with skew above a boundary tolerance | NTP offset, disputed boundaries | Database time or a skew margin |
| `JdbcClient` and SQL | More than about 30 percent of statements are plain CRUD | Statement inventory | Adopt an ORM for the CRUD part only |
| Pool 10, timeout 1000 ms | `pending` above 0 with low database CPU and low lock waits | Pool gauges, `pg_stat_activity` | Raise by the computed amount; re-test |
| Platform threads default | Equal or better p99 and errors with virtual threads, no pinned events, lanes in place | S02-05 and JFR | Flip the property |
| Bounded lanes | Rejections occur below measured database capacity | Rejection rate against capacity | Retune the permits |
| Deadlines cooperative | Orphaned statements after client timeouts exceed a threshold | Long-running statements without a client | `SET LOCAL statement_timeout` from the header everywhere |
| Compose for tests | Parallel CI jobs or flaky shared schema | Flake rate | Testcontainers |
| Loopback, token admin, lab | Any non-loopback exposure | Deployment plan | Split deployables, identity, remove lab |
| Per-run passwords | Shared machine or a deployment | Environment | Secret store, workload identity |
| Payment outside the transaction | An atomicity requirement with a provider | Provider contract | Outbox and saga |
| `schema.sql` | First deployment or migration on live data | Release plan | Flyway or Liquibase |

## 8. Honest gaps: where the defence is thin

Every item cites [17-VERIFICATION.md](17-VERIFICATION.md) section 8 by its number (the list in `GENERATION_BRIEF.md` section 9). "FIXED" means fixed in the files by the static review round and NOT compiled or run, so it stays unverified until the Mac checks pass.

| 17 s8 item | Where | Summary | Status | What it does to the defence, and what to say |
|---|---|---|---|---|
| 1 | all repositories | `JdbcClient.param(name, int)` binds to the positional overload; fixed by boxing | FIXED | The fix is static; any missed call site would fail on the first run. Say: "found in review, fixed by convention, not run" |
| 2 | `AtomicCheckoutStrategy` | Concurrent retry with the same key returned `out_of_stock` instead of replaying; re-read added | FIXED | Idempotency claim depends on the fix; test coverage of this exact ordering is partial |
| 3 | `ProductService`, `LabController` | Transaction timeout overrides the query timeout; read-only timeout raised to 10 s | FIXED | Timeout story must name which timeout applies where |
| 4 | `ApiExceptionHandler` | Malformed JSON returned `request_error`; framework 400 now `invalid_request` | FIXED | Error shape claim holds only after C-04 |
| 5 | `ReservationController` | `GET /reservations/{id}` bypassed admission and deadline | FIXED | Read lane protection claim now includes this route |
| 6 | `StrategyConfig` | Expiry batch and interval unvalidated; validated at startup | FIXED | Misconfiguration refused, not tested for every value |
| 7 | `ApiExceptionHandler` | 57014 might not translate; lock failures became 500; cause-chain check added | FIXED | Cancellation claims depend on the mapping (C-12); a non-lab test is pending (item 30) |
| 8 | `lib.sh` | Staleness check never marked the build current | FIXED | Scenario timing claims rest on the fix |
| 9 | S02-01/02/03 | First concurrent burst on a cold JVM could exceed the 500 ms lane wait; warm-up and `--checkout-max-wait-ms` added | FIXED | A manual run without warm-up can see `admission_rejected` for the first burst |
| 10 | S02-08 | Headline claim only printed, never asserted; now asserted | FIXED | The assertion is unverified |
| 11 | `lib.sh`, `db.sh`, `db-up.sh` | `docker compose exec -e PGPASSWORD` may not resolve; psql runs through `sh -c` in the container | FIXED | Depends on Compose behaviour (C-09) |
| 12 | scenarios | Cleanup traps ran outside the `tee` group; moved inside | FIXED | Leftover processes if a scenario aborts |
| 13 | `reset.sh` | `.run` deleted even when `down -v` failed; now aborts first | FIXED | Destructive script safety is unverified |
| 14 | `db/init/10-roles-and-schemas.sh` | Cleartext password in the `CREATE ROLE` text could be logged; statement logging disabled | FIXED | The claim "password never logged" depends on server behaviour (C-03) |
| 15 | `lib.sh`, `thread-dump.sh` | umask, PID reuse, `-DskipTests`, dump of any PID tightened | FIXED | Security hardening unverified |
| 16 | `application.properties` | JSON request bodies not size-capped | OPEN | Loopback only; unbounded buffering possible. Say it. |
| 17 | `AdminController`, `LabController` | No rate limit on admin token guesses; lab endpoints have no token; a lab request can hold a Tomcat thread up to 5 s | OPEN | The security defence is "loopback only" and nothing more |
| 18 | `ExpiryService`, `AtomicCheckoutStrategy` | Possible lock-order deadlock between sweep and re-checkout; mapped to 503, not prevented | OPEN | Weakens the claim "no deadlocks"; say "rare, mapped, retryable" |
| 19 | `lib.sh`, `start.sh` | `.env` defaults leak into scenarios that do not pass the flag | OPEN | Results can reflect unintended settings; read the printed effective values |
| 20 | S02-05..S02-08 | Fixed sleep offsets can fall outside the load window on a slow machine | OPEN | Scenario evidence can be empty on a slow machine; rerun |
| 21 | S02-09 | Pinning evidence reported, not asserted | OPEN | The pinning scenario can pass without showing pinning |
| 22 | scenarios | The `tee` pattern disables `set -e` inside the group; explicit guards compensate | OPEN | A missing guard hides a failure |
| 23 | `thread-dump.sh` | `--any-pid` dumps threads of an unrelated JVM | OPEN | Explicit opt-in; may expose that JVM's data |
| 24 | `AtomicCheckoutStrategy` | Replay of a key whose reservation is EXPIRED returns 200 `replayed:true` with status EXPIRED | OPEN | A documented design choice (ADR-004); alternatives in Q10 |
| 25 | `UnsafeCheckoutStrategy` | The baseline race is probabilistic; double decrement on a duplicate key appears only for some interleavings | OPEN | S02-03 reports the race, it does not assert it |
| 26 | `ExpiryWorker` | The worker takes pool connections outside the admission lanes | OPEN | Lane arithmetic (8 permits under a pool of 10) leaves two connections; not a guarantee |
| 27 | `ClockConfig` | Application clock trades exactness for testability; replicas with skew disagree | OPEN | D3; do not claim the production risk solved |
| 28 | `application.properties`, `start.sh` | `minimum-idle=10` above `maximum-pool-size` for `--pool 2` relies on Hikari capping; `start.sh --pool` sets both | OPEN | Pool experiments rely on `--pool`, not on the property file |
| 29 | whole project | Spring Boot 4.0.0, Spring 7, Jackson 3, JUnit 6, Hikari 7, `JdbcClient` overloads, metric names and handler signatures UNVERIFIED | OPEN | The largest unknown; every "predicted" output hangs on it |
| 30 | tests | Never compiled or run; pending: non-lab 57014 mapping, deadlock mapping, expiry worker scheduling, JSON body size, concurrent admin reset, shared-context connection count | OPEN | No claim that tests pass; the pending list is the honest test gap |
| 31 | scope | One SKU, one cart line, quantity 1 or 2; no payments table; no outbox or notifications | OPEN | The payment gap (Q30) and fairness gaps live here |
| 32 | `compose.yaml`, init script | A failed init leaves a non-empty data volume that skips init scripts; remedy `reset.sh --yes` | OPEN | A first-start failure can look like a missing role |

Items 33 to 52 were appended to the list in 17 section 8 after the initial 32 (found by later review passes of the other documents). The numbering is stable; the rows below summarise them for the defence.

| 17 s8 item | Where | Summary | Status | What it does to the defence, and what to say |
|---|---|---|---|---|
| 33 | `AtomicCheckoutStrategy`, `ExpiryService`, `CheckoutService` (ADR-011) | `X-Deadline-Ms` governs only the entry check and the admission wait; after admission the work is bounded by the 5 s transaction timeout, not the caller's deadline | OPEN | The deadline story is cooperative and partial for ordinary endpoints; only `/lab/slow` pushes a server-side timeout ([13-QUESTIONS.md](13-QUESTIONS.md) Q4) |
| 34 | `ConfirmService.doConfirm` (ADR-015) | Payment is authorised after an existence check, not a status check, so a simulated decline can win over 409 for an EXPIRED reservation, and an authorisation precedes a possibly lost guarded update | OPEN | The payment protocol gap; Q30 lists the options |
| 35 | admin endpoints, `ExpiryWorker`, `/lab/pin`, `/lab/nopin`, `/lab/context` (ADR-010) | These use pool connections or request threads outside the admission lanes | OPEN | "Protected capacity" applies to the lane-routed endpoints only |
| 36 | tests and scenarios | No test or scenario replays an EXPIRED key (item 24) or the authorised-but-expired hazard (item 34) | OPEN | Two design choices have no executable evidence |
| 37 | `scripts/reset.sh.x` | Stray copy of `reset.sh` left in `scripts/`; unreferenced; would ship in the ZIP | OPEN | A hygiene defect, not a design one; delete before packaging |
| 38 | `scenarios/S02-09.sh` | Two stray header fragments in the comment block | OPEN | Cosmetic |
| 39 | `scripts/start.sh`, `compose.yaml` | `--pool 100` is accepted but only about 97 connections are usable by applications | OPEN | Supports the connection-budget argument (section 3.5) |
| 40 | `ApiExceptionHandler` | A stopped or unreachable database also returns 503 `db_busy`, indistinguishable from pool exhaustion | OPEN | Say: use logs and `db.sh activity` to tell them apart |
| 41 | `AtomicCheckoutStrategy`, `ExpiryService` | The 5 s transaction timeout is the effective statement timeout in checkout and expiry, not the 2 s default | OPEN | The timeout table in ADR-008 and ADR-011 must say 5 s inside transactions |
| 42 | `application.properties`, `start.sh` | With `--vthreads` the Tomcat thread limit may not apply (UNVERIFIED for Boot 4); S02-05 cannot test a Tomcat-thread bound | OPEN | Weakens the platform-versus-virtual comparison; the pool and lanes are the bound |
| 43 | `SecureDefaultsTest` | The loopback test asserts the property value, not the bound socket address | OPEN | The loopback claim is partly asserted |
| 44 | `LabController` `pin`, `nopin` | Bypass the lanes and the deadline; each holds a request thread up to 5 s | OPEN | Extends items 17 and 35 |
| 45 | `application.properties` | Tomcat thread metrics are not predicted to exist; diagnostics use `/admin/stats`, `jcmd` | OPEN | Observability story names its sources |
| 46 | `lab/LoadGenerator.java` | The closed model measures latency from the actual send time; timeouts and connection errors are excluded from percentiles | OPEN | Never quote a closed-model p99 as user experience (coordinated omission) |
| 47 | `AbstractPhoneRushTest` | All classes share `phonerush_test` and reset before each test; tests must run sequentially | OPEN | The Compose-versus-Testcontainers trade-off in ADR-012 |
| 48 | `db/init/10-roles-and-schemas.sh` | `pg_monitor` lets the application role read the SQL text of every session (needed by `db.sh activity`) | OPEN | A deliberate least-privilege exception for a lab; remove in production |
| 49 | `compose.yaml`, `start.sh` | Passwords and the admin token are visible to the same OS user through `docker inspect` and `ps eww` | OPEN | Stated in ADR-014 and D5 |
| 50 | `AdminController.stats` | `virtualThreads` reports the serving thread of the admin request, not the configuration property | OPEN | Meaningful only for requests Tomcat serves with the same thread model |
| 51 | `scripts/start.sh` | The JVM inherits exported `PHONERUSH_*`, `SPRING_*` and `SERVER_*` variables that no flag overrides (for example `PHONERUSH_LAB_ENABLED=true`); `test.sh` scrubs them, `start.sh` does not | OPEN | Admit it: the secure default holds only for a clean shell; the fix is to scrub like `test.sh` or print the inherited names |
| 52 | various (minor) | Package cycles through `api`, confirm sharing the checkout lane, lab 503 without `Retry-After`, a broader client SKU pattern, test-only helpers in main, `public.pg_stat_statements` naming (06 section 13, O-34 .. O-40) | OPEN | Cosmetic or documented; none changes a decision in ADR-001..016 |

Counts from the list at the time of writing: 52 items, 15 FIXED (items 1 to 15, all unverified until the Mac checks pass) and 37 OPEN (items 16 to 52). Re-check [17-VERIFICATION.md](17-VERIFICATION.md) section 8 for items appended after this document was written.

## 9. Reversal cost ordering

From cheapest to most expensive to reverse (ESTIMATE): ADR-009 (property), ADR-008 (properties), ADR-014 (scripts), ADR-010 (behind `Admission`), ADR-011, ADR-006 (call sites), ADR-003 (one strategy), ADR-004 (schema and replay rules), ADR-012 (test base and scripts), ADR-013, ADR-015, ADR-016, ADR-005, ADR-001, ADR-007 (every repository), ADR-002 (cheap to swap tools, meaning lost). Decisions on the left of this list should be changed on evidence quickly; decisions on the right deserve more design time before they are made.

## 10. Hostile question rehearsal

Practise aloud, 60 seconds each; the pointer shows where the material is.
1. "You have not run any of this. Why should I believe it?" You should not believe it yet; it is reviewed statically, the checks C-01 to C-20 decide it, and 17 section 8 item 30 lists what is untested.
2. "Why is the atomic update safe? Show me." Section 3.1 and Q9: the row lock serialises and the predicate is re-checked; `AtomicCheckoutTest` is the evidence once it runs.
3. "A pool of 10 is tiny. Are you serious?" Section 3.5 and N5: 3,333 per second for a 3 ms hold; the number comes from arithmetic and an ASSUMPTION.
4. "Virtual threads are the modern way. Why off?" Section 3.6.
5. "Your admission control drops paying customers." D4, N11, N12.
6. "What if two replicas disagree about time?" D3, Q17.
7. "Your idempotency does not store failures." Q10: deliberate; the cost is named.
8. "Who refunds a customer who paid after expiry?" Q30 and item 31: unsolved in the lab; the options are listed in Q30.
9. "What is your p99?" None is measured; the result tables are blank on purpose.
10. "Why a deliberately wrong class?" D2.

## 11. Preparing your own defence

1. Pick the decision, write the question a hostile reviewer would ask, and answer it in 30 seconds.
2. Compute one number with its label (N-style), and say which assumption it hangs on.
3. Name the competing proposal in its strongest form and the condition under which it wins.
4. List what you have not run and the item numbers in 17 section 8 that apply.
5. State the measurable reversal condition and the action.
6. Rehearse with a partner who has read only the ADR; every question they ask that you cannot answer is a missing line in the ADR or a missing experiment.
