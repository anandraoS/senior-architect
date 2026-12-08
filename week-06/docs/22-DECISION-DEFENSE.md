# 22 - Decision defense (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. Nothing was compiled, tested, started or measured when this was written. All numbers are PREDICTED, ILLUSTRATIVE, ASSUMPTION, ESTIMATE or counted by reading; line and file counts come from reading the generated files and may be off by one for files without a trailing newline. Measurement tables are blank. No claim is made that a style, a library or a persistence technology is universally better, and no sentence claims a throughput or latency difference between the four variants: where a direction is stated it is PREDICTED, with its reasoning and the circumstances in which it would be wrong. Nothing here says that anything passed. Everything is fictional and simulated.

Purpose: a senior architect is paid to make decisions that survive hostile questions, and to say plainly where a decision is weak. This document prepares the defence of each Week 06 decision and of the known defects: the stakeholder question, the 30-second answer, the quantified trade-off, the competing proposal and why it lost for now, the cost in code and complexity, the evidence status, and the measurable condition that would reverse it. The decisions themselves are recorded in [adr/README.md](adr/README.md) and ADR-001 to ADR-016; this file is the rehearsal room, not the record. Counts used throughout: 24 known items in 17 section 8, of which 1 is FIXED (item 24, a bundle of static review fixes) and 23 are OPEN (items 1 to 23).

Related: [13-QUESTIONS.md](13-QUESTIONS.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (how to run a defence, rules versus conventions), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 to C-20 in the checks section, known defects in the section that lists items 1 to 24), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [12-SECURITY.md](12-SECURITY.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decisions D-03 JDBC or JPA, D-04 protecting an invariant, D-05 isolation, D-13 in-process structure, D-14 deployment unit, D-24 migration style), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md).

## 1. Decision register

The "Reversibility" column repeats the label each ADR gives itself in its own Reversibility section; there HIGH means the decision is cheap to reverse, not that it is costly.

| ADR | Decision | Status of evidence | Cheapest alternative that lost | Reversibility (ADR label) |
|---|---|---|---|---|
| [001](adr/ADR-001-four-independent-builds-and-shared-contract-sources.md) | Four independent Maven builds; only the contract test sources are shared, added as an extra test source root with the build-helper plugin | Builds UNVERIFIED (C-01, C-03); 17 section 8 items 8, 13, 15, 21 | one reactor with a parent POM and a contract test-jar | HIGH (a parent POM and a modules list; collapsing to one variant is the costly direction) |
| [002](adr/ADR-002-money-as-long-minor-units-inr-only.md) | Money as `long` minor units, INR only, amounts 1..100000000, database `CHECK` constraints | plain tests of the rules in all four variants; none executed; item 11 | `BigDecimal` with a currency object | MEDIUM (every record, port and test in four variants) |
| [003](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md) | Layered variant: `@Service` and `@Transactional`, concrete repositories, no memory adapter, jdbc only | `StartupChecksPlainTest`, 92 declared own tests, 23 of them database-backed; items 1, 3, 15, 23 | repository interfaces in the service layer | MEDIUM-HIGH |
| [004](adr/ADR-004-clean-architecture-variant.md) | Clean variant: entities, use cases with input and output boundaries, gateways, a framework ring | 161 declared own tests; ArchUnit rules R1 to R6 plus probes; items 1, 7, 16, 19, 20 | return the response instead of an output boundary | MEDIUM |
| [005](adr/ADR-005-hexagonal-variant-ports-and-adapters.md) | Hexagonal variant: input and output ports, adapters, transaction as a decorator on the input port in the composition root | 132 declared own tests; rules R1 to R10 plus probes; item 1 | a `TransactionPort` called by the service | MEDIUM-HIGH |
| [006](adr/ADR-006-onion-variant.md) | Onion variant: model, domain services, application services, infrastructure; `UnitOfWork` owned by the domain ring | 112 declared own tests; `onionArchitecture()` plus a population guard | merge application services into the domain services | MEDIUM |
| [007](adr/ADR-007-transaction-placement-per-variant.md) | One transaction placement per style, reported by `/lab/info` | S06-02, S06-05, S06-10 NOT EXECUTED; items 10, 19, 20 | the same placement in all four | HIGH per variant |
| [008](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md) | `memory` and `jdbc` adapters per variant; pessimistic row locks taken in ascending id order | S06-06, S06-07 NOT EXECUTED; items 2, 9, 10, 12, 18 | optimistic locking with retries; JPA | HIGH |
| [009](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md) | ArchUnit core library, a rule helper per variant, a probe for every rule | S06-08 NOT EXECUTED; C-02 UNVERIFIED; item 7, item 17 | `archunit-junit5`, or a text scan | HIGH |
| [010](adr/ADR-010-shared-black-box-contract-suite.md) | One black-box HTTP `ContractSuite` (48 declared tests), run per variant as `VariantContractTest` | NOT EXECUTED; items 6, 8, 20 | a copy of the tests per variant | HIGH |
| [011](adr/ADR-011-fault-point-seam-for-failure-injection.md) | A fault point called inside the transaction (`AFTER_DEBIT`, `AFTER_CREDIT`), switched by a lab endpoint | S06-02, S06-05 NOT EXECUTED; item 20 | a chaos tool or database trigger | HIGH |
| [012](adr/ADR-012-idempotency-fingerprint-and-replay.md) | Fingerprint SHA-256 of `from|to|amount`; replay answers 200; re-check after the locks | contract tests, S06-03, S06-07 NOT EXECUTED; items 4, 24 | a separate idempotency table with a TTL | MEDIUM-HIGH |
| [013](adr/ADR-013-error-mapping-parity-and-strict-json.md) | One error body (status, error, message) and a hand-written strict JSON reader per variant | S06-04 NOT EXECUTED; items 6, 20, 22 | annotations and Jackson defaults; problem+json | HIGH |
| [014](adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md) | Loopback binding, lab endpoints only with the flag, database password only through `PB_DB_PASSWORD` generated into `.run/db-password` | S06-11 NOT EXECUTED; items 5, 21 | a token on lab endpoints; a secret manager | HIGH for lab endpoints, MEDIUM for the secret path |
| [015](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md) | A Compare tool with 13 text-based keys for coupling and testability | S06-09, S06-10 NOT EXECUTED; item 14 | bytecode analysis with `jdeps`; no metric | HIGH |
| [016](adr/ADR-016-choosing-an-architecture-decision-framework.md) | Five criteria, archetypes and a five-question procedure to choose a style | PREDICTED directions only; ESTIMATE labels | "always use clean" or "always layered" | MEDIUM-HIGH between ring styles, MEDIUM from layered |

## 2. Shared numbers used in the defences

All values derive from reading the code or from stated ASSUMPTIONS. They are not measurements; a measured value must replace each before a decision uses it. Other documents of this week may quote the same numbers; if a value there differs, the derivation here is the reference for this file, and the difference is reported.

| ID | Quantity | Derivation | Label |
|---|---|---|---|
| N1 | Fixture and transfer | `ACC-A` "Asha Rao" and `ACC-B` "Bala Iyer", 100000 minor units each (INR 1,000.00); standard transfer 10000; result 90000 and 110000; total 200000 never changes | counted from the brief |
| N2 | Ports and storage | layered 20601, clean 20602, hexagonal 20603, onion 20604, PostgreSQL 16 on 20605; schemas `pb_layered`, `pb_clean`, `pb_hexagonal`, `pb_onion`; role `pocketbank_app`; Compose project `pocketbank-w06` | read from the brief and `compose.yaml` |
| N3 | Own declared tests | 92 layered, 161 clean, 132 hexagonal, 112 onion = 497; the layered 92 include 23 database-backed (`JdbcAdapterTest` 9 and `TransferServiceJdbcAdapterTest` 14) | counted by reading (layered recount by search) |
| N4 | Contract tests | 48 declared in `ContractSuite`, run once per variant as `VariantContractTest`; 4 x 48 = 192; 497 + 192 = 689 declared in total | counted |
| N5 | Offline test run (no database) | about 591 execute and about 98 are skipped (Reading B; Surefire may instead report 597 run with 6 skipped, see [10-TESTING.md](10-TESTING.md)); the skipped are the layered contract 48 plus the database-backed classes 50; the skipped number is not predictable (item 15) | ESTIMATE, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |
| N6 | Architecture test methods | layered 7 (2 guards and 5 rules), clean 10 (1 guard and 9 rules), hexagonal 11 rules and no guard method, onion 5 (4 rules and 1 population guard); declared in [ADR-009](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md) | read from ADR-009 and the test files |
| N7 | Size of the variants (Compare keys, indicative) | main files: layered 46, clean 73, hexagonal 59, onion 69; interfaces: layered 1, clean 8, hexagonal 11, onion 7 | read from ADR-016, UNVERIFIED until `compare.sh` runs |
| N8 | Framework coupling of the business code | inner Spring imports: layered 10 (`AccountService` 2, `AuditService` 3, `StartupChecks` 3, `TransferService` 2), clean 0, hexagonal 0, onion 0 | counted by reading and ADR-016 |
| N9 | Transaction sites | layered: 8 annotation lines in 3 service classes; the other three: only in the composition root or the outer ring (`/lab/info` states the placement text) | read from ADR-016 and ADR-007 |
| N10 | Size of the layered core class | `TransferService` 193 lines, `AccountService` 84, `AuditService` 77, `StartupChecks` 86, `IdempotencyHasher` 46 | counted by `wc -l` |
| N11 | Change cost of one new rule (a daily limit) | about 5 / 8 / 7 / 8 files for layered / clean / hexagonal / onion | ILLUSTRATIVE, [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) |
| N12 | Change-cost model in minutes | layered 141, clean 206, hexagonal 181, onion 206 per rule change; break-even about 45.1 cycles against clean and onion and about 30.9 against hexagonal | ILLUSTRATIVE, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |
| N13 | Test-time model | about 147.7 s for the four variants' suites with their assumed per-class times | ILLUSTRATIVE, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |
| N14 | Lock statement | `SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE`; `COLLATE "C"` in all four (layered `AccountRepository` lines 29 and 43, clean `JdbcAccountGateway` line 51, hexagonal `JdbcAccountAdapter` line 54, onion `JdbcSql` lines 19 and 33) | read from the four adapters |
| N15 | Memory adapter | one global `ReentrantLock`, a snapshot of the state before each transfer, restore on any exception: O(state) per transfer | read from `MemoryStore` and `MemoryUnitOfWork` |
| N16 | Contract limits | amount 1..100000000; idempotency key format as in the brief; error body exactly status, error, message; key reuse and insufficient funds both 422 | read from the brief and `ApiError` |
| N17 | Concurrency scenario | S06-07: 20 parallel transfers, 10 A to B and 10 B to A, amount 1000 each, on every variant over jdbc; final balances 100000 each | read from the brief |
| N18 | Checks and scenarios | checks C-01 to C-20 (defined in 17); scenarios S06-01 to S06-12 (S06-05, S06-07 need PostgreSQL; S06-01 on layered too) | read from the brief |

Example consequence of N6 and N14: the claim "the dependency rules are enforced" rests on 33 test methods that were never run, and the claim "opposite transfers cannot deadlock" rests on one ordered lock statement copied four times and never run against a database; every defence below says which of these two kinds of evidence it leans on.

---

## 3. Competing proposals

The proposals a sceptical reviewer will bring. Each entry has the same shape: the stakeholder question, the 30-second answer, the quantified trade-off, the cost and complexity, the evidence status and the measurable reversal condition. Where an alternative is the better choice for a different context, the entry says so; a defence that cannot concede anything is not credible.

### 3.1 "Pick one style and delete the other three"

Stakeholder question: "Four implementations of one transfer is a waste. Pick the best and ship it."

30-second answer: the lab is a comparison instrument, not a product. The question it answers is where a rule, a transaction and a dependency live under each style, with the same behaviour checked by one contract, so that the reader can see what each style costs. A product team should indeed pick one, and [adr/ADR-016-choosing-an-architecture-decision-framework.md](adr/ADR-016-choosing-an-architecture-decision-framework.md) gives the five criteria and the procedure for that choice.
Quantified trade-off (N7, N11, N12): the four builds together are 46 + 73 + 59 + 69 = 247 main files (counted from ADR-016, UNVERIFIED) for one use case; per rule change the ILLUSTRATIVE model costs about 141 minutes in layered against 206, 181 and 206 in the others, with a break-even after about 31 to 45 rule changes, so at this size the layered style is PREDICTED cheaper and the ring styles pay only when rule changes or store changes are frequent.
Cost and complexity: four POMs, four rule helpers, one shared contract; the comparison is the product.
Evidence status: design and counts by reading; nothing was run.
Reversal condition: a team that chooses one variant for production keeps its placement, deletes the other three and keeps the contract suite ([adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md) reversal section). Measure first: the Compare keys and the change-cost table with real numbers.

### 3.2 "Use Maven modules so the compiler enforces the rings, not ArchUnit"

Stakeholder question: "A rule you can disable by deleting a test is not a rule. Make each ring a module."

30-second answer: for a production system with several developers, that is the stronger control and the migration file names it as the step after the rules ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) section on modules, and [adr/ADR-009-archunit-core-library-rules-and-violation-probes.md](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md) reconsider conditions). In the lab, ArchUnit was chosen because the dependency rule is the thing under study and a probe class that violates it can be shown failing; a module boundary would make the violation unrepresentable, which hides the lesson.
Quantified trade-off (N6): 33 declared architecture test methods across four variants; each rule has a probe that violates it, so a rule that checks nothing shows itself ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-06). Cost of modules: one POM per ring and a reactor, which conflicts with the independence of the four builds (ADR-001).
Cost and complexity: ArchUnit adds a test dependency and a probe per rule; modules add build structure.
Evidence status: ArchUnit 1.4.1 API names UNVERIFIED (C-02); the behaviour on an empty selection is UNVERIFIED, which is why guards and probes exist (item 17).
Reversal condition: a second team consumes an inner ring, or a rule is relaxed twice in review (ADR-009). Action: promote the ring to a module.

### 3.3 "Use JPA or Spring Data, not `JdbcClient`"

Stakeholder question: "Hand-written SQL in four copies. Use Spring Data and delete half of it."

30-second answer: the lab depends on exactly what the database does: a row lock order, a unique key as the idempotency tiebreak, a sequence that is not transactional. `JdbcClient` makes each of those a visible statement; an ORM would add a persistence context and a flush order between the code and the lock, which is a separate lesson (Week 02 in the series, and D-03 in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)).
Quantified trade-off (N14, [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) CMP-02): the lock statement is one line per variant; with JPA the same intent is a lock mode on a query, and the order of two locks is whatever the query returns unless the query orders it. No direction of speed is claimed; the PREDICTED direction is fewer lines with JPA for plain reads and writes, and the flip is when the locking and key-collision behaviour must be proven rather than assumed.
Cost and complexity: four copies of similar SQL (the drift between copies is itself a risk, see section 8.1).
Evidence status: S06-05 and S06-07 would run the SQL against PostgreSQL 16; NOT EXECUTED.
Reversal condition: more than a few entities, or the team already runs JPA well (a product requirement and a skills fact, not a measurement). Action: keep the ports; replace the adapters one at a time under the same contract.

### 3.4 "Mockito instead of hand-written fakes"

Stakeholder question: "Hand-written `FakeBank` and `FakePorts` classes are boilerplate. Mock the ports."

30-second answer: a fake behaves like the thing it replaces (it keeps balances and a ledger), so a test asserts outcomes (balances after a rollback), where a mock asserts calls (that `save` was invoked), which breaks on every refactoring and proves nothing about money. The lab also has a memory adapter that is a fake with a contract; the same contract suite runs against it.
Quantified trade-off (N3): the plain tests are the part that runs in milliseconds; ADR-016 gives the ESTIMATE of plain against Spring-context tests as 16/4 layered, 30/3 clean, 28/3 hexagonal and 18/4 onion. A mock-based suite is PREDICTED to have the same count with more lines of setup per test, and a different failure mode: a mock cannot disagree with the code about how the port behaves.
Cost and complexity: a fake per port, which is code to maintain; the fakes themselves need tests (hexagonal's `FakePorts` is used by the service tests).
Evidence status: not executed.
Reversal condition: a port with a large interface that a test uses once (a mock saves lines there). Action: allow a mock for that port only.

### 3.5 "Testcontainers instead of Compose and an in-memory adapter"

Stakeholder question: "Run the real database in every test with Testcontainers; delete the memory adapter."

30-second answer: the real database is the right test for locking and for rollback, and the lab uses it for exactly those (S06-05, S06-07, the `JdbcAdapterTest` classes). The memory adapter exists to make the port swap visible and to give the other tests a fast double; it is not a replacement for the real database, and its differences are documented (item 18, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-04). Testcontainers needs a Docker socket from the test JVM and image pulls in CI; the lab's Compose file is run by the scripts instead and its result is reachable by a plain `psql`.
Quantified trade-off ([18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) CMP-05): the PREDICTED direction is that real-database tests are slower per test and prove more; the flip is when the database suite fits the CI budget and rules rarely change, in which case the memory adapter is not needed for speed (ADR-016 criterion 4).
Cost and complexity: the memory adapter is O(state) per transfer under a global lock (N15, item 2), so it must never be used for load.
Evidence status: not executed; the database-backed classes are guarded only by an environment variable (item 15).
Reversal condition: a second store never materialises and the database suite is fast. Action: delete the memory adapter and run everything against PostgreSQL.

### 3.6 "Share one domain module across the variants"

Stakeholder question: "The amount rule is copied into four classes. Extract a shared module."

30-second answer: because the point of the comparison is where the rule lives and what it depends on. A shared module would be exactly the coupling the lab measures, and it would make the four numbers (main files, inner imports) not comparable ([adr/ADR-001-four-independent-builds-and-shared-contract-sources.md](adr/ADR-001-four-independent-builds-and-shared-contract-sources.md)). The duplication is a stated cost: change a range constant and you change four places and the contract (ADR-002 migration trigger).
Quantified trade-off (N11): one rule change touches about 5 to 8 files, a number that would be lower with a shared rule class and that the lab chose to leave visible.
Cost and complexity: drift between copies (the sequence-gap difference between the variants, section 8.1, is an example of drift that the contract cannot see).
Evidence status: design.
Reversal condition: the four copies drift more than the contract can see (ADR-008, ADR-013 reconsider lines). Action: extract a shared module and accept the coupling.

### 3.7 "Use `@Transactional` everywhere"

Stakeholder question: "Spring already has a transaction annotation. Why do three variants invent their own boundary?"

30-second answer: because where the boundary lives is the lesson. Layered uses the annotation, which is the right default for a layered service; clean and onion hold an interface in an inner ring so that the use case can say "this step is atomic"; hexagonal puts a decorator in the composition root so that the core contains no transaction code at all ([adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md)). Putting the annotation on the inner classes would make Spring an inner dependency and violate the framework-free rules (clean R2 and R6; hexagonal R3).
Quantified trade-off (N8, N9): inner Spring imports 10 in layered against 0 in the other three; 8 annotation lines in 3 classes against none. Cost: a programmatic boundary is more code and a risk of forgetting to apply it ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-03). No speed difference is claimed.
Cost and complexity: an executor or boundary class and its wiring per variant.
Evidence status: S06-10 reads `/lab/info` and the Compare `transactional_sites`; NOT EXECUTED.
Reversal condition: a second transactional cross-cutting concern appears, or one variant is chosen for production (ADR-007). Action: keep that variant's placement and delete the others.

### 3.8 "Take optimistic locking or one conditional UPDATE, not ordered row locks"

Stakeholder question: "Pessimistic locks on two rows per transfer will not scale. Use a version column, or `UPDATE ... WHERE balance >= ?`."

30-second answer: for a hot account both are better, and [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md) says so in its reconsider line. The lab takes the two rows in ascending id order with `FOR UPDATE` because the lesson is that the order is what prevents a deadlock between opposite transfers, and because the use case reads both accounts, applies a pure policy, then writes; a conditional update would move the funds rule into SQL, which defeats the point of the inner ring (D-04 in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) compares the options).
Quantified trade-off (N14, N17): S06-07 runs 20 parallel transfers in opposite directions and asserts no 5xx, `balanced` true and equal final balances; it asserts no time and no rate. The PREDICTED direction is that the locks serialise transfers that touch the same account and that optimistic locking would turn the same contention into retries; which is cheaper depends on the conflict rate and was not measured.
Cost and complexity: the lock order is an invariant the adapter must keep: the same statement in four copies, kept equal by review only (section 8.1).
Evidence status: S06-07 NOT EXECUTED; the isolation level is READ COMMITTED and serialization failures are not retried (item 10).
Reversal condition: contention on a few hot accounts, measured. Action: atomic conditional update or optimistic locking with retries, behind the same port.

### 3.9 "Store keys in their own table with a TTL"

Stakeholder question: "Idempotency keys that live forever in the transfer row are a memory leak."

30-second answer: correct for a service (item 4). In the lab the key and its request fingerprint live with the transfer row because that gives the replay one unique key and one transaction, which is the whole point of the tiebreak: two requests with the same key cannot both insert. A separate table with expiry needs a decision about what a replay after expiry means, a job to purge, and scoping by caller, none of which the lab has a caller for ([adr/ADR-012-idempotency-fingerprint-and-replay.md](adr/ADR-012-idempotency-fingerprint-and-replay.md)).
Quantified trade-off: no bound on the number of keys; each key costs a row that is also a business record, so there is no extra storage over the transfer itself. The PREDICTED cost of the alternative is one more table, one more lookup per request and a purge job.
Cost and complexity: the retry-after-race logic exists four times (layered controller, clean interactor, hexagonal decorator, onion application service), which ADR-012 names as a copy to reconsider.
Evidence status: the contract tests and S06-03 and S06-07 NOT EXECUTED; item 24 records the post-lock re-check fix, also unexecuted.
Reversal condition: callers become several, or retention matters. Action: own table with TTL and caller scope; keep the fingerprint function.

### 3.10 "Go modular now" (Spring Modulith, one module per capability)

Stakeholder question: "Skip the rings. Package by capability and let Modulith verify it."

30-second answer: that is Week 07 and the right next step for a growing system ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) section on modules); PocketBank has one use case, so there are no capabilities to cut yet. The rings inside one capability are the seams a module boundary will need; doing them first costs files now and saves the cut later, doing them never saves files and costs the cut later. Spring Modulith behaviour with Boot 4 is UNVERIFIED here.
Quantified trade-off: none can be given for a thing that was not built; the decision framework ([adr/ADR-016-choosing-an-architecture-decision-framework.md](adr/ADR-016-choosing-an-architecture-decision-framework.md)) lists a modular monolith as a style that would change the options.
Cost and complexity: not applicable.
Evidence status: design only.
Reversal condition: a second capability with its own data appears. Action: package by capability, rings inside.

### 3.11 "Add authentication before anything else"

Stakeholder question: "Anyone can move money. This is not a bank."

30-second answer: correct, and the item says it first (item 5). The lab is a loopback teaching tool over fictional accounts ("Asha Rao" and "Bala Iyer"); the controls are loopback binding, a flag that is off by default for the lab endpoints, and a database password that exists only in `PB_DB_PASSWORD` and a generated file under `.run/` ([adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md](adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md), [12-SECURITY.md](12-SECURITY.md)). Authentication would add a subject to every use case and an authorisation rule to the transfer, which is a different week's lesson.
Quantified trade-off: none; the risk is stated, not measured. The safest default is: no deployment beyond loopback, no lab flag in any shared environment (INC-08 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)).
Cost and complexity: none now; later a principal, an authorisation check at the use case and tests for each.
Evidence status: S06-11 (lab gating) NOT EXECUTED; it does not cover the layered variant with the lab off, and no Java test covers the lab-off 404 (section 8.1).
Reversal condition: any non-loopback exposure. Action: authenticate the API and either add a token to `/lab/**` or delete it.

### 3.12 "A bytecode metric, or no metric"

Stakeholder question: "Counting imports by text is not a coupling metric."

30-second answer: agreed; it is an indicative count with a stated method, and ADR-015 says that a decision must not rest on it ([adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md), item 14). It strips comments, string literals and text blocks before counting, and `main_lines` uses raw lines. A bytecode count would be better and needs a build; the Compare tool runs on the source tree with plain `java`.
Quantified trade-off (N7): inner Spring imports 10 against 0 are not subtle; the small differences between 46, 59, 69 and 73 files are subtle and should not be read as a ranking.
Cost and complexity: one Java file (`tools/Compare.java`); keys consumed by S06-09, S06-10 and the documents, so a rename breaks them.
Evidence status: the tool was not run; its counts are read by hand in these documents and labelled UNVERIFIED.
Reversal condition: a decision starts to rest on the numbers. Action: add a bytecode column and a self-test of the tool.

---

## 4. ADR-by-ADR defence

For each ADR: the decision in one line, the objections a reviewer will raise with the answers, the honest weakness, and the item numbers of 17 section 8 that apply. The records are in [adr/README.md](adr/README.md). "Answer" is what you say; "Evidence" is what supports it and whether it was executed (nothing was).

### 4.1 ADR-001: four independent builds and shared contract sources

Record: [ADR-001](adr/ADR-001-four-independent-builds-and-shared-contract-sources.md).

- Objection: "Four near-identical POMs is a maintenance cost." Answer: yes; the benefit is that one failing build does not hide the other three and that the build files diff down to names and ports. A parent POM is the remedy once the variants stop being a comparison.
- Objection: "A build-helper source root is a coupling." Answer: it is the one declared coupling (item 8): the contract folder is compiled four times. It is a test-only coupling, and the suite imports no Spring.
- Objection: "Boot 4.0.0 is not verified." Answer: stated in item 13 and check C-01; the generation machine had no Maven access, so nothing was resolved.
- Weakness: UNVERIFIED plugin resolution (C-03). Items 8, 13, 15, 21. Reversal: section 7.

### 4.2 ADR-002: money as `long` minor units, INR only

Record: [ADR-002](adr/ADR-002-money-as-long-minor-units-inr-only.md).

- Objection: "`long` loses the currency." Answer: true; one currency is a scope cut, the currency is a constant, and amounts are bounded 1..100000000 in code and by `CHECK` constraints in the database, which is the last guard against a negative balance (item 11 records the thin model).
- Objection: "Why does the lab pass `Long.MIN_VALUE` to the rule?" Answer: so that an out-of-range number answers 422 `invalid_amount`, not 400; the strict readers accept any integral number that fits a `long` and leave the range to the rule.
- Objection: "The range constant is repeated in four classes." Answer: intended by ADR-001; the cost is a four-place change.
- Weakness: no value object beyond what is needed. Evidence: plain tests in each variant, not executed. Item 11.

### 4.3 ADR-003: the layered variant and its honest weaknesses

Record: [ADR-003](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md).

- Objection: "The layered variant is a straw man." Answer: it is the design most teams start with and the lab implements it normally: thin controller, `@Service` with `@Transactional`, concrete `@Repository` classes; the weaknesses (no memory adapter, tests that need the database, a controller that holds the race recovery) are what the code shows, not what was added to make it look bad.
- Objection: "Why does it refuse `memory`?" Answer: its service is tied to the JDBC transaction manager and its repositories are classes over `JdbcClient`; there is nothing to swap, and `StartupChecks` says so with a clear message.
- Objection: "Layered needs a database for its scenarios." Answer: yes (item 23); that is the finding, and the scenarios say so.
- Weakness: the main scenarios cannot run without `bash scripts/db-up.sh`; the database-backed tests are guarded only by an environment variable (item 15). Items 1, 3, 15, 23.

### 4.4 ADR-004: the clean architecture variant

Record: [ADR-004](adr/ADR-004-clean-architecture-variant.md).

- Objection: "`void execute(request, output)` is odd; return the response." Answer: the output boundary is what distinguishes clean architecture from a service with a return value; the deviation from the brief's first sketch is recorded (item 16). A return value is the pragmatic form and the reversal is local.
- Objection: "Most files of the four." Answer: 73 main files by the Compare count (UNVERIFIED); the extra files are entities, gateways, a presenter and a framework ring. At this size they cost more than they give (item 1).
- Objection: "The read use cases are pure forwards." Answer: true (`GetAccount`, `GetLedger`); the ADR lists it as a reconsider condition.
- Weakness: audit reads inside one unit at READ COMMITTED on jdbc, so `balanced` could flicker during a commit (item 19). Items 1, 7, 16, 19, 20.

### 4.5 ADR-005: the hexagonal variant

Record: [ADR-005](adr/ADR-005-hexagonal-variant-ports-and-adapters.md).

- Objection: "The decorator can be bypassed." Answer: the web adapter calls the decorated port and the plain service is created in the composition root with `new`; the ADR lists "bypassed once in review" as a reconsider trigger (make the services package-private to `bootstrap`).
- Objection: "The transaction covers the whole call, validation included." Answer: yes; that is a documented difference from clean and onion, which validate before the transaction.
- Objection: "Where is the guard that the rules checked something?" Answer: the hexagonal rules have no dedicated non-empty guard method; each probe test proves its rule bites once (section 8.1).
- Weakness: no dedicated non-empty guard test (section 8.1), and a decorator that owns both the transaction and the race retry, so a second concern needs a chain. Item 1.

### 4.6 ADR-006: the onion variant

Record: [ADR-006](adr/ADR-006-onion-variant.md).

- Objection: "Onion is clean architecture with other names." Answer: they enforce the same inward rule; the lab shows the vocabulary differs (repository interfaces in the domain ring, a `UnitOfWork` owned by the domain). If a team cannot tell them apart in review, pick one and delete the other vocabulary (ADR-006 reconsider line, and ADR-016 criterion 3).
- Objection: "`onionArchitecture()` is a black box." Answer: it is ArchUnit's own rule, with a population guard that the rings exist; an empty selection is the failure to guard against (item 17).
- Weakness: the wiring file needs a looser rule to see the adapters; a unit of work opened by the application service ties it to the domain's transaction interface. Items 1, 17.

### 4.7 ADR-007: transaction placement per variant

Record: [ADR-007](adr/ADR-007-transaction-placement-per-variant.md).

- Objection: "Four placements means you cannot compare." Answer: that is the experiment; the contract proves the behaviour is identical (S06-02, S06-05 on failure, S06-07 under concurrency) so the difference is where the boundary is written, which `/lab/info` and the Compare `transactional_sites` report.
- Objection: "The unexpected-failure mapping differs per variant." Answer: yes: a controller `guarded` call in layered, the interactor and presenter in clean, a URI check in the exception handler in hexagonal, the application service in onion; same 500 `transfer_failed` (item 20).
- Objection: "Where does the race recovery live?" Answer: in the controller in layered (it must start a new transaction from outside the proxy), in the use case in clean and onion, in the decorator in hexagonal ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), the section on moving the transaction boundary).
- Weakness: isolation is the default READ COMMITTED with ordered row locks and no retry (item 10); the audit isolation differs (item 19).

### 4.8 ADR-008: persistence adapters with ordered locking

Record: [ADR-008](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md).

- Objection: "Memory under a global lock is not a database." Answer: it is not meant to be: O(state) per transfer, volatile, single process (item 2); it exists to make the port swap visible and to give fast tests.
- Objection: "Ids differ after a rollback between modes." Answer: yes (item 18): a PostgreSQL sequence is not transactional, the memory adapter restores its counter; the contract deliberately never asserts the next id ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-04).
- Objection: "One PostgreSQL for four schemas is not isolation." Answer: item 9; it is a lab economy, and the `currentSchema` URL parameter is the risk.
- Weakness: the ledger is not immutable at database level (item 12). Items 2, 9, 10, 12, 18.

### 4.9 ADR-009: ArchUnit core library rules and violation probes

Record: [ADR-009](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md).

- Objection: "Probes are test code that violates your own rules." Answer: that is their job: a rule you have never seen fail may check nothing; each probe sits in a sub-package beside a ring and the tests import it deliberately, with `DoNotIncludeTests` for the production import.
- Objection: "ArchUnit only sees class files." Answer: item 7: reflection, wiring by name, SQL text and proxies are invisible; that is why the transaction behaviour is checked by scenarios, not by a rule.
- Objection: "A layered rule needs both ends imported." Answer: item 17: the layered and onion rules judge the accessed side, so a probe must import the violating class and the accessed production class; the onion probes were fixed for this (item 24).
- Weakness: ArchUnit 1.4.1 names and the empty-selection behaviour are UNVERIFIED (C-02). Items 7, 17, 24.

### 4.10 ADR-010: the shared black-box contract suite

Record: [ADR-010](adr/ADR-010-shared-black-box-contract-suite.md).

- Objection: "A suite that only talks HTTP cannot see the transaction." Answer: it does not need to: the lab endpoints arm a failure and then the suite reads balances, so the rollback is observable at the edge.
- Objection: "48 tests, and the contract does not cover everything." Answer: item 20 and item 6 list what it does not test (a `Location` header, message texts, statuses beyond the table).
- Objection: "It is compiled four times." Answer: yes, through the build-helper source root (item 8).
- Weakness: the suite runs only with the lab flag on, so it cannot cover lab-off behaviour (section 8.1). Items 6, 8, 20.

### 4.11 ADR-011: the fault-point seam

Record: [ADR-011](adr/ADR-011-fault-point-seam-for-failure-injection.md).

- Objection: "Test seams in production code." Answer: the seam is two calls and an interface, active only with the lab flag; removal is cheap (ADR reversibility HIGH). A chaos tool cannot stop between two statements of one method.
- Objection: "A replay returns before the injection point." Answer: stated in item 20; it follows from the order of the steps.
- Weakness: the seam is a production-code risk if the flag leaks (INC-08).

### 4.12 ADR-012: idempotency fingerprint and replay

Record: [ADR-012](adr/ADR-012-idempotency-fingerprint-and-replay.md).

- Objection: "Why is reuse with another body 422, not 409?" Answer: the contract says 422 `idempotency_key_reused`; the status is a contract fact and is the same in all four variants (S06-03).
- Objection: "Why re-check the key after the locks?" Answer: a same-key duplicate that waited on the account lock must see the first request's result and answer a replay, not `insufficient_funds` on a drained balance; layered and clean did it from the start, hexagonal and onion were fixed (item 24; INC-05).
- Objection: "No expiry, no caller scope." Answer: item 4.
- Weakness: the drained-balance same-key race against a real database is covered by no scenario (section 8.1). Items 4, 24.

### 4.13 ADR-013: error mapping parity and strict JSON

Record: [ADR-013](adr/ADR-013-error-mapping-parity-and-strict-json.md).

- Objection: "Four hand-written JSON readers." Answer: each variant keeps its web adapter independent (ADR-001); the readers share a behaviour table in the contract (S06-04). The risk is drift (item 20).
- Objection: "Only status and code are contractual." Answer: yes (item 6): message texts differ on purpose.
- Weakness: hexagonal answers `invalid_request` for other framework 4xx statuses where the others answer `not_acceptable` or `request_error`; S06-04 sends raw header values an HTTP stack could reject (item 22). Items 6, 20, 22.

### 4.14 ADR-014: lab endpoints, loopback and database secret handling

Record: [ADR-014](adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md).

- Objection: "Lab endpoints that reset a bank." Answer: loopback plus a flag off by default; they are for teaching and are gated at startup (S06-11 and `StartupChecks`).
- Objection: "Where is the password?" Answer: only in `PB_DB_PASSWORD`, generated into `.run/db-password`; never in a committed file, never in a log; the scripts read it, the applications read the environment.
- Weakness: no token on lab endpoints (item 5); the psql 15+ features of the init script and the Compose volume and stdin behaviour are unexecuted (item 21, C-10).

### 4.15 ADR-015: the Compare tool

Record: [ADR-015](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md).

- Objection: "Text counts are not metrics." Answer: section 3.12.
- Objection: "Why 13 keys?" Answer: each key answers one question of the framework: size (`main_files`, `main_lines`, `main_packages`), inner coupling (`inner_files`, `inner_spring_imports`, `inner_jdbc_imports`, `framework_imports_total`), transaction sites (`transactional_sites`), seams (`ports_or_interfaces`), tests (`test_files`, `test_methods`, `tests_with_spring`, `tests_plain`).
- Weakness: indicative counts, never run (item 14).

### 4.16 ADR-016: the decision framework

Record: [ADR-016](adr/ADR-016-choosing-an-architecture-decision-framework.md).

- Objection: "Criteria without weights." Answer: deliberate: weights are a team fact; the record gives the indicator, the PREDICTED direction and the flip condition for each criterion, and a five-question order.
- Objection: "The recommendation by archetype is opinion." Answer: it is labelled PREDICTED, and each row says when it would be wrong.
- Weakness: no measured data behind any criterion; the ESTIMATE labels need replacing ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) templates). Items 1, 14.

---

## 5. Stakeholder question bank

Short answers to the questions people actually ask. Each points to where the full answer lives. Nothing was run, so every "what happens" is what the code and the tests declare, not an observation.

| # | Question | Short answer | Where |
|---|---|---|---|
| 1 | Which of the four is best? | None, without a criterion: all four are PREDICTED to pass the same contract; the lab shows cost and coupling, and ADR-016 gives the criteria and the flip conditions | 3.1, ADR-016 |
| 2 | Why is layered cheaper to change here? | Fewer files per rule (about 5 against 7 to 8, ILLUSTRATIVE); it pays less at this size and more when rules or stores change often | [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |
| 3 | Which variant is fastest? | Not measured and not claimed; S06-07 asserts no time or rate | ADR-007, [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| 4 | I clicked twice. Was I charged twice? | No: the same key returns the same answer (200 with `Idempotent-Replay: true`); a different body under the same key is 422 `idempotency_key_reused` | ADR-012, S06-03 |
| 5 | Two people sent the same key at once. What happens? | One wins the unique key; the other is answered as a replay after the first commits; in hexagonal and onion the key is re-checked after the account locks (item 24) | ADR-012, INC-05 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) |
| 6 | Where does the transaction start and end? | `/lab/info` states the placement; four different places, one behaviour | ADR-007, S06-10 |
| 7 | What if the process dies between the debit and the credit? | Both are in one transaction; a failure after either rolls both back (S06-02 on memory, S06-05 on PostgreSQL) | ADR-011, S06-02, S06-05 |
| 8 | Two opposite transfers at once: deadlock? | Both lock the two rows in ascending id order, so they queue instead; PREDICTED, not run | ADR-008, S06-07 |
| 9 | Why does the next transfer id differ after a rollback? | A PostgreSQL sequence is not transactional; memory restores the counter | item 18, INC-04 |
| 10 | Is the audit total always exact? | Only while no transfer is running; the clean variant reads at READ COMMITTED | item 19 |
| 11 | Can I run layered without PostgreSQL? | No: it has no memory adapter by design | ADR-003, item 23 |
| 12 | What stops someone importing the repository from a controller? | A layered rule and a probe that violates it; it does not stop a reflection call or SQL text | ADR-009, item 7 |
| 13 | How do you know a rule is not checking nothing? | Guards on the import (layered 2, clean 1, onion 1; hexagonal none) and a probe per rule | ADR-009, INC-06, item 17 |
| 14 | Why four error readers? | Independence of the builds; parity is checked by one table in the contract | ADR-013, S06-04 |
| 15 | Is the lab safe to leave on? | No: lab endpoints have no token; loopback and a flag that is off by default are the only controls | ADR-014, item 5, INC-08 |
| 16 | Where is the database password? | Only in `PB_DB_PASSWORD`, generated into `.run/db-password`; never committed | ADR-014, [12-SECURITY.md](12-SECURITY.md) |
| 17 | Why a memory adapter at all? | To make the port visible and to give tests a fast double; not for load (O(state) per transfer) | ADR-008, item 2 |
| 18 | How do I move my layered service towards ports and adapters? | Contract and rollback checks first, then rules with a baseline, then the use case, the ports, a plain service beside the old one, the transaction in the composition root; never shadow-write money | [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) |
| 19 | How do you know it works? | Statically reviewed; nothing was run; the checks C-01 to C-20 decide it | [17-VERIFICATION.md](17-VERIFICATION.md) |
| 20 | What is the first thing to look at when a transfer misbehaves? | `GET /lab/info`, the audit summary and the ledger in lab mode, then the logs; the helpers are in the observability inventory | [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [08-RUNBOOK.md](08-RUNBOOK.md) |

## 6. Cost and complexity summary

Counts are the Compare numbers read from ADR-016 and the files (N7 to N10) where a number is given; where it is not, the cost is named without a number rather than guessed.

| Decision | New code | New concepts a newcomer must learn | Operational burden |
|---|---|---|---|
| Four independent builds (ADR-001) | four POMs, a build-helper block each | the shared contract folder is compiled four times | a plugin that was not resolved (C-03) |
| Money as long (ADR-002) | range constants in four classes, `CHECK` constraints | minor units, the range rule | one currency |
| Layered (ADR-003) | 46 main files, `TransferService` 193 lines | which layer owns what | needs PostgreSQL for everything |
| Clean (ADR-004) | 73 main files, a presenter, gateways | output boundary, rings | most files and mapping |
| Hexagonal (ADR-005) | 59 main files, 11 interfaces, a decorator | driving and driven ports | the decorator must wrap every use case that needs a transaction |
| Onion (ADR-006) | 69 main files, 7 interfaces, a unit of work | model, domain services, application services | vocabulary overlaps with clean |
| Transaction placement (ADR-007) | an executor or boundary class per variant | four placements | reading `/lab/info` and `transactional_sites` |
| Persistence adapters (ADR-008) | a jdbc and a memory adapter per variant | the lock order, the snapshot | memory is volatile and O(state) |
| ArchUnit and probes (ADR-009) | 33 declared test methods, a probe per rule | rules judging the accessed side need both ends imported | ArchUnit 1.4.1 compatibility (C-02) |
| Contract suite (ADR-010) | 48 declared tests, run four times | black-box HTTP only | lab flag must be on |
| Fault seam (ADR-011) | an interface, an enum, two calls, a lab endpoint | the two injection points | the flag must stay off outside the lab |
| Idempotency (ADR-012) | a fingerprint function, a re-check, a race retry in four places | key, fingerprint, replay, reuse | no expiry |
| Error mapping (ADR-013) | a reader and a handler per variant | the three-field error body | parity drift |
| Lab and secrets (ADR-014) | startup checks, a gated controller, a generated password file | loopback, flag, `PB_DB_PASSWORD` | the lab flag in shared environments |
| Compare tool (ADR-015) | one Java file, 13 keys | text counts are indicative | key names are consumed by scenarios |
| Framework (ADR-016) | a document | five criteria, five questions | none |
| Tests (all) | 497 own declared methods plus 4 x 48 contract | fakes, probes, plain against Spring tests | about 98 skipped offline (ESTIMATE) |

## 7. Reversal conditions (measurable)

A decision is only defended if you can say what would end it. Thresholds are ILLUSTRATIVE; set the real value from measurements.

| ADR | Decision | Reverse when | Measure | Action |
|---|---|---|---|---|
| 001 | Independent builds, shared contract folder | the POMs drift, or one variant is chosen | POM diff size; a decision | A parent POM, or collapse to one module and keep the contract |
| 002 | long minor units, INR | a second currency, a fee or a rounding rule | product requirement | A `Money` type with currency, in the innermost ring |
| 003 | Layered as built | a second store or a rule needing fast tests | share of rule tests needing the database; rule-change cycle time | Extract repository interfaces, then consider ADR-006 |
| 004 | Clean with an output boundary | one caller for a year | caller count | Return the response |
| 005 | Hexagonal decorator | a smaller transaction scope is needed, or a second transactional concern | requirement; concern count | A transaction port, or a decorator chain |
| 006 | Onion | the team cannot tell it from clean | review feedback | Pick one vocabulary |
| 007 | Four placements | a use case needs two transactions or an outbox | requirement | Decide the boundary per step |
| 008 | Ordered pessimistic locks, memory snapshot | contention on hot accounts; memory wanted for load | lock wait share from the database | Conditional update or optimistic locking; finer memory structures |
| 009 | ArchUnit core library and probes | a rule is relaxed twice in review; a second team consumes a ring | review log | Frozen violations or Maven modules |
| 010 | Shared contract suite | broken builds from the shared source root more than once a month | build failure count | A published test-jar |
| 011 | Fault seam | more than two injection points | requirement | A fault catalogue and gateway decorators |
| 012 | Key in the transfer row | several callers; retention | requirement | Own table with TTL and caller scope |
| 013 | Hand readers and a three-field error body | external clients | requirement | problem+json, versioned |
| 014 | Loopback and the lab flag | any non-loopback exposure | deployment plan | Token or removal; a secret manager |
| 015 | Text-based Compare | a decision rests on the numbers | review | A bytecode column and a self-test |
| 016 | The framework | the outcome differs from the PREDICTED fit | a recorded case | Update the flip conditions |

---

## 8. Honest gaps: where the defence is thin

One row per known item of [17-VERIFICATION.md](17-VERIFICATION.md) (the list of `GENERATION_BRIEF.md` section 9; referred to elsewhere as 17 section 8 item N). "FIXED" means fixed in the files by a static review round and NOT compiled or run, so it stays unverified until the Mac checks pass. The list has 24 items: 1 FIXED (item 24) and 23 OPEN (items 1 to 23). Re-check 17 for items appended after this document was written.

| 17 s8 item | Where | Summary | Status | Defence, alternative and what would change it |
|---|---|---|---|---|
| 1 | whole project | The variants are small by design: the structural differences are real, but at this size the extra layers cost more than they give; the lab shows the shape of each style, not that one is best | OPEN | Defence: the lab is a comparison instrument (3.1). Alternative: one style. Changes when a team chooses one for production (ADR-016) |
| 2 | persistence | `memory` is volatile and single-process; its snapshot rollback copies all state under one global lock, O(state) per transfer | OPEN | Defence: a double that makes the port visible (ADR-008). Alternative: finer structures, or no memory mode (3.5). Changes if memory is wanted for load |
| 3 | layered | No memory adapter; the service cannot run without a `JdbcClient`; its rules are exercised only against PostgreSQL or through plain helpers | OPEN | Defence: this is the finding, not a bug (ADR-003). Alternative: repository interfaces. Changes with a second store or a need for fast rule tests |
| 4 | idempotency | Keys and request hashes live with the transfer row or map: no expiry, no size bound, no scoping by caller | OPEN | Defence: one unique key and one transaction (3.9). Alternative: own table with TTL. Changes with several callers or a retention need |
| 5 | security | No authentication or authorisation on the API; lab endpoints have no token (loopback and flag only) | OPEN | Defence: loopback teaching tool over fictional accounts (3.11, ADR-014). Alternative: authenticate and add a token. Changes with any non-loopback exposure |
| 6 | contract | Message texts differ between variants on purpose; only status and error code are contractual | OPEN | Defence: texts are not an API (ADR-013). Alternative: contract the texts. Changes if a client parses messages |
| 7 | architecture tests | ArchUnit sees static class-file dependencies only: reflection, Spring wiring by name, SQL text and runtime proxies are invisible | OPEN | Defence: scenarios check what rules cannot (ADR-009). Alternative: a Spring context test or a grep check. Changes when a rule must see wiring |
| 8 | build | The shared contract sources are compiled into each variant through a build-helper plugin (UNVERIFIED, C-03); the shared folder is a coupling point | OPEN | Defence: the one declared coupling (ADR-001). Alternative: a test-jar behind an aggregator. Changes if it breaks builds monthly |
| 9 | DB | One PostgreSQL instance hosts four schemas, not four databases; a schema-level mistake in one variant's SQL is possible (`currentSchema`) | OPEN | Defence: lab economy (ADR-008). Alternative: separate databases or roles. Changes with real tenants |
| 10 | transactions | Isolation is PostgreSQL's default READ COMMITTED with row locks ordered by id; no retry of serialization failures | OPEN | Defence: ordered locks need no retry for the transfer (3.8). Alternative: SERIALIZABLE with retries (Week 03). Changes with a read replica or a need for stricter isolation |
| 11 | domain model | Money is a bare `long`; the model is richer in clean, hexagonal and onion than in layered but still thin | OPEN | Defence: scope (ADR-002). Alternative: value objects. Changes with a second currency |
| 12 | ledger | The ledger is not protected against updates at database level this week; `balanced` detects tampering after the fact | OPEN | Defence: Week 03 owns the trigger. Alternative: revoke UPDATE or add a trigger ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) stage L1). Changes with the first audit requirement |
| 13 | build | Spring Boot 4.0.0 (pinned) could not be resolved or verified on the generation machine | OPEN | Defence: stated pin and check C-01. Alternative: pin the version found locally. Changes if C-01 fails |
| 14 | tools | The Compare tool counts by text and import lines (after stripping comments, string literals and text blocks); numbers are indicative; `main_lines` uses raw lines | OPEN | Defence: indicative by design (3.12, ADR-015). Alternative: bytecode analysis. Changes if a decision rests on the numbers |
| 15 | tests | The database-backed classes are guarded only by the environment variable `PB_DB_PASSWORD`: set but no database on 127.0.0.1:20605 means failure at context start, not skip; skipped counts of `test.sh` and S06-12 are not predictable | OPEN | Defence: a clear failure is better than a silent skip. Alternative: a TCP-check `ExecutionCondition`. Changes if CI runs without a database |
| 16 | clean variant | `TransferMoney.execute(TransferRequest, TransferOutputBoundary)` returns void and takes the presenter per call, not the brief's `TransferResponse execute(TransferRequest)` | OPEN | Defence: the output boundary is the point (ADR-004). Alternative: return the response. Changes if one caller uses it for a year |
| 17 | architecture tests | Rules judging the ACCESSED side (`layeredArchitecture`, `onionArchitecture`) only see imported classes, so a probe must import both ends; ArchUnit 1.4.1 behaviour on empty layers or an empty selection is UNVERIFIED (C-02) | OPEN | Defence: guards and probes (ADR-009, INC-06). Alternative: `archunit-junit5` with frozen violations. Changes if a rule is found checking nothing |
| 18 | jdbc | Transfer ids can have gaps after a rolled-back transfer on jdbc while memory restores its sequence; the contract never asserts the next id after a rollback | OPEN | Defence: ids are labels, not counters (ADR-008, INC-04). Alternative: a gapless counter row. Changes if auditors need gapless numbers |
| 19 | audit | `GET /audit/summary` is exact only while no transfer is running; clean reads at READ COMMITTED on jdbc so `balanced` could flicker | OPEN | Defence: a lab report, not a ledger control (ADR-007). Alternative: a read-only REPEATABLE READ boundary in clean. Changes if the number drives an alert |
| 20 | parity | Differences the contract does not test: a `Location` header on 201 in layered; hexagonal's `invalid_request` for other framework 4xx statuses; the URI check for unexpected errors in hexagonal; a replay returns before an armed failure | OPEN | Defence: parity is on status and code for the contract table (ADR-013). Alternative: extend the contract. Changes if a client depends on a difference |
| 21 | scripts | `build.sh` skips test compilation; `run-scenario.sh all` never starts a variant or the database and counts exit 2 as FAIL; scripts target macOS and not Git Bash; psql 15+ features and Compose volume and stdin behaviour are unexecuted (C-10) | OPEN | Defence: the lab is for the Mac (ADR-014). Alternative: portable scripts. Changes if run elsewhere |
| 22 | scenarios | S06-11 only greps the startup output for "persistence" and "password"; S06-08, S06-09 and S06-12 assert conservative minimum test counts; S06-04 sends raw header values an HTTP stack could reject | OPEN | Defence: the exit status is the real gate. Alternative: exact counts. Changes if a count regresses silently |
| 23 | layered | Layered needs PostgreSQL for the contract run and for S06-01 to S06-07 and S06-10, so the main scenarios cannot run without `bash scripts/db-up.sh` | OPEN | Defence: ADR-003. Alternative: a memory mode. Changes with a need to demo without Docker |
| 24 | review fix | Static review fixes (onion probes import accessed classes; hexagonal and onion re-check the key after the locks; onion startup refusal order; Compare `transactional_sites` format and stripping; `Json.num` and `bool` sentinel; S06-10 and S06-11 corrections; `Locale.ROOT`; a `Thread.yield()` in a hexagonal audit test; a dead layered property removed; `ContractSuite` lifecycle methods `protected`) | FIXED | Fix is static: not compiled or run. Check by running the affected scenarios and tests on the Mac |

Counts at the time of writing: 24 items, 1 FIXED (item 24, unverified until the Mac checks pass) and 23 OPEN (items 1 to 23).

### 8.1 Defects found while writing this week's documents (not in the list above)

These are observations from reading the code and the scenarios. They are not in the brief's section 9, so the coordinator decides whether they become appended items. None was reproduced.

1. Hexagonal has no non-empty guard test: its `ArchitectureTest` (in `src/test/java/com/senior/pocketbank/architecture/`) has 11 rules and no guard method, while layered has 2 guards, clean 1 and onion 1. Each hexagonal probe proves its own rule bites once, but a rule whose selection later becomes empty would pass silently (extends item 17; the gap is stated in ADR-009, not in 17).
2. The gap in transfer ids after a rolled-back transfer on jdbc differs between the variants, because each variant reads the next id at a different point of its flow; item 18 states the memory-against-jdbc difference only. The contract asserts none of it ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-04).
3. No Java test covers the lab-off 404, because the contract suite runs with the lab flag on; S06-11 covers lab-off for clean, hexagonal and onion only, and its header says the layered check needs a database (extends items 22 and 23).
4. The drained-balance same-key race that item 24 fixed has plain tests but no scenario that reproduces it against a database; S06-07 sends opposite transfers, not a same-key burst on a drained account (extends item 24; [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) INC-05).
5. The probe location in the brief (`probe/<rule>`) differs from the code: probes live in a `probe` sub-package beside each ring (for example `domain/probe`, `application/probe`, `adapter/in/web/probe` in hexagonal). Documents written from the brief wording need the code's convention.
6. The layered `TransferController.executeWithRaceRecovery` (about lines 88 to 92) holds business recovery, because a catch outside the transactional proxy is the only way to start a new transaction; a second caller of `TransferService.transfer` would not get the recovery. ADR-003 and ADR-007 say so; 17 section 8 does not list it.
7. The Compare tool's `transactional_sites` may count an import line of the annotation, depending on the stripping rule; item 24 says the format was fixed statically, but the tool was never run (extends item 14; UNVERIFIED).
8. In hexagonal, a second idempotency race in the decorator is not retried and propagates ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) quotes the decorator Javadoc); the status the client then sees was not traced in any test (UNVERIFIED).

## 9. Reversal cost ordering

From cheapest to most expensive to reverse (ESTIMATE, using the ADRs' own reversibility labels where they exist): ADR-015 (one tool file), ADR-011 (delete two calls, an interface and an endpoint), ADR-013 (one web adapter at a time), ADR-010 (move the suite), ADR-009 (the rules are public API; the probes keep their form), ADR-001 (a parent POM and a modules list), ADR-014 (delete the controllers and the flag; the secret path is medium), ADR-008 (a fifth adapter, or delete the memory package), ADR-007 (local to one or two classes per variant), ADR-012 (a table and the transaction code in each variant), ADR-005 (a transaction port in place of the decorator), ADR-003 (extract interfaces, then it is another variant), ADR-004 and ADR-006 (the output boundary or the vocabulary; local changes with rule changes), ADR-016 (the framework itself), ADR-002 (every record, port and test in four variants). Decisions at the start should be changed quickly on evidence; decisions at the end deserve more design time before they are made.

## 10. Hostile question rehearsal

Practise aloud, 60 seconds each; the pointer shows where the material is.

1. "You have not run any of this. Why should I believe it?" You should not believe it yet; it is reviewed statically, the checks C-01 to C-20 decide it, and 17 section 8 lists 24 items of which 23 are OPEN.
2. "Which architecture won?" None; sections 3.1 and 5 (question 1): the lab shows costs and flip conditions, and no speed claim is made.
3. "Your layered variant is rigged." Section 4.3: it is the common design written normally; its weaknesses are the ones its code shows.
4. "Hexagonal has no transaction code. Where is it?" ADR-007 and 21: a decorator in the composition root; the cost is that something must apply it.
5. "Your rules could be checking nothing." Guards and probes (INC-06, item 17), with the honest gap that hexagonal has no guard (section 8.1 item 1).
6. "Two requests with the same key at once?" ADR-012: the unique key decides; the loser is a replay; item 24 and INC-05; no scenario reproduces the drained-balance case (8.1 item 4).
7. "Opposite transfers will deadlock." Ordered locks in all four adapters; S06-07 asserts no 5xx; not run.
8. "Why not JPA, or optimistic locking?" Sections 3.3 and 3.8: the lab needs the lock order and the key tiebreak visible; the flips are measured contention or a team that runs JPA well.
9. "No authentication on a bank." Item 5, section 3.11: loopback teaching tool, fictional accounts, nothing beyond 127.0.0.1.
10. "What is your throughput?" None is measured; 19 is ILLUSTRATIVE and result tables are blank on purpose.
11. "Memory mode is a toy." Yes: O(state) per transfer under a global lock (item 2); it exists for the port and for fast tests.
12. "What would make you throw this design away?" Section 7 and the reversal conditions: one variant chosen for production, a second capability, a need for several transactions per request.

## 11. Preparing your own defence

1. Pick the decision, write the question a hostile reviewer would ask, and answer it in 30 seconds.
2. Compute one number with its label (an N-style row) and say which assumption it hangs on.
3. Name the competing proposal in its strongest form and the condition under which it wins.
4. List what you have not run and the item numbers in 17 section 8 that apply.
5. State the measurable reversal condition and the action.
6. Rehearse with a partner who has read only the ADR; every question they ask that you cannot answer is a missing line in the ADR or a missing experiment.

