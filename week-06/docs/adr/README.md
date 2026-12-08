# Week 06 architecture decision records (PocketBank Architecture Lab)

Status of this folder: GENERATED / NOT EXECUTED. Every record is a design decision whose evidence is still pending: nothing was compiled, started, tested or measured, and no scenario, check or test cited here has been run. Evidence IDs refer to the scenarios S06-01 .. S06-12 ([../09-SCENARIOS.md](../09-SCENARIOS.md)), the checks C-01 .. C-20 ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 4) and the known-limitations list ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 8, cited as "17 section 8 item N"; 24 items, 23 OPEN = 1-23 and 1 FIXED = 24). Test counts are declared `@Test` methods, never executions: the author of ADR-001 to ADR-008 recounted the own tests file by file as layered 92, clean 161, hexagonal 132, onion 112 (total 497) plus the shared `ContractSuite` with 48 declared tests that every variant runs once ([../10-TESTING.md](../10-TESTING.md) recounts them again; the earlier review summary's 122, 124 and 499 were arithmetic slips, see ADR-001 Evidence). Executions are PREDICTED, never observed. Numbers in the records are labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. No record claims that one architecture is better, faster or simpler than another before it was measured, and none claims a throughput or latency difference between the four variants (the four share the lock order and the SQL shape, so a difference would come from configuration, not architecture): each record states the criterion, a PREDICTED direction, the reasoning and when the prediction would be wrong. Item 1 applies to every record about a variant: the four variants are small by design, so the extra layers cost more than they give; the lab shows the shape of each style, not that one is best.

Everything is simulated: PocketBank is an invented bank, `ACC-A` "Asha Rao" and `ACC-B` "Bala Iyer" and every amount are fictional, nothing leaves the machine (all ports bind 127.0.0.1: 20601 layered, 20602 clean, 20603 hexagonal, 20604 onion, 20605 PostgreSQL 16), and the database password is generated per run and travels only through the environment variable `PB_DB_PASSWORD`.

Decision date of all sixteen records: 2026-12-08 (generation date).

## 1. Index

| ID | Title | Status | Decision in one line | Main evidence (tests, scenarios, items) | Reversibility |
|---|---|---|---|---|---|
| [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md) | Four independent builds and shared contract sources | Accepted; Boot 4.0.0 and build-helper UNVERIFIED (C-01, C-03) | Four standalone POMs (no shared parent in the repository) whose only common input is `contract/src/test/java`, added as a test source root by `build-helper-maven-plugin`, so the contract is defined once and compiled four times. | `VariantContractTest` x4, `ContractSuite`; S06-01, S06-12; items 8, 13, 15, 21 | High |
| [ADR-002](ADR-002-money-as-long-minor-units-inr-only.md) | Money as `long` minor units, INR only | Accepted; item 11 OPEN | Amounts are `long` minor units with the constant currency INR in every variant, range 1..100000000, JSON integer only, `bigint` with CHECK constraints; money is the one thing the four variants must not differ in. | `ContractSuite.amountBoundariesAreInclusive`, per-variant rule and parser tests; S06-01, S06-04; items 11, 18 | Medium |
| [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md) | The layered variant and its honest weaknesses | Accepted; items 3, 23 OPEN | Classic layered code with concrete repositories and a declarative `@Transactional` service, kept honest: no memory adapter, the service needs a `JdbcClient`, and the race recovery lives in the controller. | `ArchitectureTest` 7, `TransferServiceJdbcAdapterTest` 14; S06-06, S06-09; items 1, 3, 7, 15, 20, 23 | Medium-high |
| [ADR-004](ADR-004-clean-architecture-variant.md) | The clean architecture variant | Accepted; item 16 OPEN | Entities, use cases with input boundary `TransferMoney` and output boundary `TransferOutputBoundary`, gateways and a `TransactionBoundary` owned by the use-case ring, adapters, and a framework ring as composition root. | `TransferMoneyInteractorPlainTest` 29, ArchUnit R1 to R6 with 15 probes; S06-08, S06-09; items 1, 7, 16, 19, 20 | Medium |
| [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md) | The hexagonal variant: ports and adapters | Accepted; item 20 OPEN | A core of `domain` and plain application services behind input and output ports, adapters on both sides, and the transaction applied as a decorator on the input port in `bootstrap`. | `TransferMoneyServicePlainTest` 15, `TransactionalDecoratorPlainTest` 8, ArchUnit R1 to R10 with 15 probes; S06-08, S06-10; items 1, 2, 7, 10, 20 | Medium-high |
| [ADR-006](ADR-006-onion-variant.md) | The onion variant | Accepted; items 11, 17 OPEN | Domain model, domain services (repository interfaces plus `TransferDomainService`), application services and infrastructure, checked by ArchUnit's `onionArchitecture()`, with self-registering persistence adapters and a `UnitOfWork` owned by the domain ring. | `TransferApplicationServicePlainTest` 23, `ArchitectureTest` 5, 6 probes; S06-08, S06-09; items 1, 2, 7, 11, 17 | Medium |
| [ADR-007](ADR-007-transaction-placement-per-variant.md) | Transaction placement per variant | Accepted; items 3, 10, 18, 19 OPEN | Four placements, one per style: declarative annotation (layered), use-case port (clean), decorator in the composition root (hexagonal), unit of work owned by the domain ring (onion); all roll back to the same observable result. | `ContractSuite.failureAfter*RollsEverythingBack`, per-variant rollback tests; S06-02, S06-05, S06-10; items 2, 3, 10, 18, 19, 20 | High |
| [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md) | Persistence adapters, memory and JDBC, with ordered locking | Accepted; items 2, 9, 10, 15, 18 OPEN | Two adapters per ring variant behind the same ports (a snapshot-and-restore memory store under one global lock, and PostgreSQL with one `ORDER BY id COLLATE "C" FOR UPDATE` statement, the same in all four variants), so opposite transfers cannot deadlock and the property swaps them. | `MemoryRollbackAdapterTest`, `JdbcAdapterTest` x4; S06-05, S06-06, S06-07; items 2, 4, 9, 10, 12, 15, 18 | High |
| [ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md) | ArchUnit core library: rules and violation probes | Accepted; ArchUnit 1.4.1 UNVERIFIED (C-02); items 7, 14, 17 OPEN | The dependency rule is an executable fitness function: ArchUnit's core library called from plain JUnit, one `ArchitectureRules` factory per variant, and a test-only probe class per rule that proves the rule can fail. | `ArchitectureTest` 33 and `ArchitectureViolationProbeTest` 41 declared across the variants; S06-08; C-02; items 7, 14, 17 | High |
| [ADR-010](ADR-010-shared-black-box-contract-suite.md) | The shared black-box contract suite | Accepted; items 6, 8, 15, 18, 20 OPEN | One HTTP-only `ContractSuite` (48 declared tests, no Spring import) is compiled into every variant and run through its `VariantContractTest`, so "the four answer alike" is proved by one definition. | `ContractSuite`, `VariantContractTest` x4; S06-01 to S06-04; C-05, C-09; items 6, 8, 15, 20 | High |
| [ADR-011](ADR-011-fault-point-seam-for-failure-injection.md) | The fault-point seam for failure injection | Accepted; items 2, 18, 20 OPEN | A framework-free `FaultPoint.reach(FailurePoint)` seam, called at `AFTER_DEBIT` and `AFTER_CREDIT` and implemented by a lab bean in the outer ring, lets every variant be failed in the middle of a transfer the same way. | `ContractSuite.failureAfterDebitRollsEverythingBack`, per-variant fault tests; S06-02; C-07; item 20 | High |
| [ADR-012](ADR-012-idempotency-fingerprint-and-replay.md) | Idempotency fingerprint and replay | Accepted; items 4, 10, 18, 20 OPEN; lock re-check is item 24 FIXED | An `Idempotency-Key` plus a SHA-256 fingerprint of `from\|to\|amount` makes a repeated request a 200 replay with `Idempotent-Replay: true`, and another request under the same key 422 `idempotency_key_reused`; the key is looked up again after the account locks. | `ContractSuite.replayAnswers200WithTheStoredBodyAndMovesNoMoney`, per-variant replay tests; S06-03; C-08; items 4, 20 | Medium |
| [ADR-013](ADR-013-error-mapping-parity-and-strict-json.md) | Error mapping parity and strict JSON | Accepted; items 6, 20, 22 OPEN | Every failure uses the three-field body `{status, error, message}`, the order of checks is fixed, JSON is read strictly, and only status and code are contractual (message texts differ on purpose). | `ContractSuite.everyErrorBodyHasExactlyStatusErrorMessageInOrder`, strict-reader tests; S06-04; C-09; items 6, 20, 22 | High |
| [ADR-014](ADR-014-lab-endpoints-loopback-and-db-secret-handling.md) | Lab endpoints, loopback and database secret handling | Accepted; items 5, 9, 21 OPEN | `/lab/**` answers 404 unless `pocketbank.lab.enabled=true`, everything binds 127.0.0.1, and the database password is generated per run and passed only through `PB_DB_PASSWORD`, never on a command line, in a URL or in a log. | `StartupChecks` tests in each variant; S06-11; C-10, C-18; items 5, 21 | High |
| [ADR-015](ADR-015-compare-tool-metrics-for-coupling-and-testability.md) | The Compare tool and its metrics | Accepted; item 14 OPEN | A single-file JDK program counts files, imports, interfaces, transaction sites and tests per variant (no verdict, no throughput), so coupling and testability are shown as numbers with their limits. | `tools/Compare.java`; S06-09, S06-10; C-17; item 14 | High |
| [ADR-016](ADR-016-choosing-an-architecture-decision-framework.md) | Choosing an architecture: a decision framework | Accepted; items 1, 7, 11, 14 OPEN | Choose the in-process structure by stated criteria (domain complexity, adapter count, test speed, team convention, change cost), with the decision matrix D-13 as the entry point, never by a throughput claim. | S06-01 to S06-12 as a whole, [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md); item 1 | High |

The "Main evidence" and item cells of ADR-009 to ADR-016 summarise the design contract; each record's own Evidence section is authoritative. Status vocabulary: ACCEPTED (decided for Week 06), PROPOSED, SUPERSEDED BY ADR-nnn, DEPRECATED. All sixteen records are ACCEPTED at generation time, with the evidence status "generated / not executed". "FIXED" in an evidence cell means fixed in the files by the static review round (17 section 8 item 24), not compiled and not run.

## 2. How to read these records

1. Start with ADR-001 and ADR-002: how the four applications are built and the one unit of money explain every later record.
2. Read the four variants in the order of their dependency story: ADR-003 (layered, with its honest weaknesses), ADR-004 (clean), ADR-005 (hexagonal), ADR-006 (onion). Each has a package map with real class names, its ArchUnit rules and probes, and where the style is over-engineering at this size (item 1).
3. Read ADR-007 and ADR-008 next, as one story about where atomicity and persistence live: four transaction placements (007), then two persistence adapters with ordered locking (008).
4. Read ADR-009 to ADR-011 as the machinery that keeps the comparison honest: ArchUnit rules and probes (009), the shared black-box contract (010), the fault-point seam (011).
5. Read ADR-012 to ADR-014 as the observable-behaviour chain: idempotent replay (012), error and JSON parity (013), lab endpoints, loopback and secrets (014).
6. Read ADR-015 and ADR-016 last: what the Compare tool can and cannot show, and how to choose an architecture from the evidence.
7. For each record, the sections run in the same order (section 3). The Status section tells you what is decided and what is only generated; the Evidence section names the tests and scenarios, with "PREDICTED" wherever nothing ran.

Records by architecture or concept, for readers who start from a name:

| Style or concept | Records |
|---|---|
| Layered (n-tier) | ADR-003, ADR-007, ADR-008 |
| Clean architecture (entities, use cases, input and output boundaries) | ADR-004, ADR-007 |
| Hexagonal (ports and adapters, driving and driven adapters, decorator) | ADR-005, ADR-007 |
| Onion (domain model, domain services, application services, `UnitOfWork`) | ADR-006, ADR-007 |
| The dependency rule and fitness functions | ADR-009, ADR-004, ADR-005, ADR-006 |
| Transaction placement and rollback | ADR-007, ADR-008, ADR-011 |
| Persistence adapter swap, ordered locking | ADR-008, ADR-001 |
| Testing the domain without Spring, shared contract | ADR-010, ADR-009, ADR-003 to ADR-006 |
| Idempotency, errors, strict JSON | ADR-012, ADR-013, ADR-002 |
| Security posture of the lab | ADR-014 |
| Metrics for coupling and testability | ADR-015 |
| How to choose | ADR-016, ADR-003 to ADR-006 |

## 3. Template used by every record

Every record has the same sections, in this order (the finished Week 05 records in the same folder of the earlier week are the model):

1. Title.
2. Status: decision status, evidence status (GENERATED / NOT EXECUTED), date, related records.
3. Context: business context, functional requirements, non-functional requirements, constraints.
4. Options considered: a table with at least two viable options, honest trade-offs and the selection criteria.
5. Decision, including the real class names that implement it.
6. Rejected alternatives and reasons (and the condition under which each would be right).
7. Consequences: positive and negative.
8. Risks and failure modes.
9. Operational burden.
10. Reversibility.
11. Evidence and verification: tests and scenarios of this repository that exercise the decision (class and method names), pending checks with their IDs, and what is UNVERIFIED or PREDICTED.
12. Migration trigger: what would change the decision.
13. Links: foundation files (`../../../00-foundation/...`), sibling documents (`../NN-NAME.md`), source files, and known limitations ("17 section 8 item N").

## 4. Decision map

An arrow means "constrains or is relied on by". Dashed arrows mean "is exercised by". All nodes are decisions about a simulated, local laboratory; no node is a real bank.

```mermaid
flowchart LR
    A1["ADR-001 Four independent builds, shared contract sources"] --> A10["ADR-010 Shared black-box contract suite"]
    A1 --> A9["ADR-009 ArchUnit rules and violation probes"]
    A1 --> A15["ADR-015 Compare tool metrics"]
    A2["ADR-002 Money as long minor units"] --> A3["ADR-003 Layered variant"]
    A2 --> A4["ADR-004 Clean variant"]
    A2 --> A5["ADR-005 Hexagonal variant"]
    A2 --> A6["ADR-006 Onion variant"]
    A3 --> A7["ADR-007 Transaction placement per variant"]
    A4 --> A7
    A5 --> A7
    A6 --> A7
    A7 --> A8["ADR-008 Persistence adapters, ordered locking"]
    A11["ADR-011 Fault-point seam"] --> A7
    A12["ADR-012 Idempotency fingerprint and replay"] --> A8
    A9 --> A4
    A9 --> A5
    A9 --> A6
    A10 --> A13["ADR-013 Error mapping parity, strict JSON"]
    A10 --> A12
    A14["ADR-014 Lab endpoints, loopback, DB secrets"] --> A8
    A14 --> A11
    A15 --> A16["ADR-016 Choosing an architecture"]
    A9 --> A16
    A7 --> A16
    A3 -.-> T3["TransferServiceJdbcAdapterTest, S06-06"]
    A4 -.-> T4["TransferMoneyInteractorPlainTest, S06-09"]
    A5 -.-> T5["TransactionalDecoratorPlainTest, S06-10"]
    A6 -.-> T6["TransferApplicationServicePlainTest, S06-08"]
    A7 -.-> T7["failureAfterDebitRollsEverythingBack, S06-02, S06-05"]
    A8 -.-> T8["JdbcAdapterTest x4, MemoryRollbackAdapterTest, S06-07"]
    A9 -.-> T9["ArchitectureViolationProbeTest x4, S06-08"]
    A10 -.-> T10["ContractSuite x4 (VariantContractTest), S06-01 to S06-04"]
    A14 -.-> T14["StartupChecks tests, S06-11"]
    A15 -.-> T15["tools/Compare.java, S06-09, S06-10"]
```

## 5. How the records map to the scenarios and the other documents

| Topic | ADR | Scenario | Notes |
|---|---|---|---|
| The standard transfer on all four variants | ADR-001, ADR-002, ADR-003 to ADR-006 | S06-01 | before 100000/100000, after 90000/110000, total 200000, audit balanced; layered needs PostgreSQL |
| Rollback on an injected failure | ADR-007, ADR-011, ADR-008 | S06-02 | `AFTER_DEBIT` and `AFTER_CREDIT`: 500 `transfer_failed`, balances unchanged, retry of the same key succeeds |
| Idempotency parity | ADR-012, ADR-010 | S06-03 | replay 200 with `Idempotent-Replay: true`, reuse 422, same codes across variants |
| Validation and error parity | ADR-013, ADR-002 | S06-04 | the table of invalid requests answers the same status and `error` everywhere; three-field error body |
| PostgreSQL run | ADR-008, ADR-007, ADR-014 | S06-05 | real database rollback, restart keeps the data, balanced audit |
| Persistence swap | ADR-008, ADR-003, ADR-004 to ADR-006 | S06-06 | clean, hexagonal, onion: identical results on `memory` and `jdbc`; layered refuses `memory` |
| Concurrency | ADR-008, ADR-007 | S06-07 | 20 parallel opposite transfers: no 5xx, `balanced`, 100000 each; no throughput claim |
| Architecture rules and probes | ADR-009, ADR-004 to ADR-006 | S06-08 | `ArchitectureTest` passes, each probe makes its rule fail |
| Domain without Spring | ADR-004 to ADR-006, ADR-003, ADR-015 | S06-09 | `*PlainTest` runs; `inner_spring_imports` 0 for clean, hexagonal, onion and above 0 for layered (PREDICTED 10) |
| Transaction placement report | ADR-007, ADR-015 | S06-10 | `/lab/info` texts and the Compare `transactional_sites` per variant |
| Startup refusal and lab gating | ADR-014, ADR-008, ADR-003 | S06-11 | unknown persistence value, `jdbc` without a password, lab off gives 404, loopback bind |
| The offline unit suite | ADR-001, ADR-009, ADR-010 | S06-12 | totals per variant and skipped counts (layered and every `JdbcAdapterTest` need a database) |

Foundation references: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-03 JDBC or JPA, D-04 invariants under concurrent writers, D-05 isolation level, D-13 in-process structure: layered, clean, hexagonal or onion, D-14 deployment unit), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (layered, clean, hexagonal and onion styles), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md).

Related Week 06 documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../12-SECURITY.md](../12-SECURITY.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md). Week 03 holds the real concurrency and isolation work behind the same transfer, and Week 07 the module boundaries inside one deployable; both are later or earlier labs, not prerequisites of these records.

## 6. How to add or change an ADR

1. Take the next free number (ADR-017, ...) and a file name `ADR-NNN-short-kebab-title.md` in this folder; one decision per record.
2. Copy the section list of section 3 and keep the order. Write the status line as `GENERATED / NOT EXECUTED` until a check has run; put the date and the related records in the Status section.
3. List at least two viable options with honest trade-offs, including the option you reject and the condition under which it would be right. State the selection criteria in order.
4. Cite evidence by class and method name and by scenario and check ID. If nothing exercises the decision yet, name the pending check or experiment instead of implying coverage. Never write that something passed, ran or was measured unless a result is recorded in [../17-VERIFICATION.md](../17-VERIFICATION.md).
5. Label every number PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. Mark anything that depends on macOS, Docker, PostgreSQL, Maven resolution, ArchUnit 1.4.1, or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour as "verify on the Mac".
6. Keep every link valid: foundation files as `../../../00-foundation/X.md`, sibling documents as `../NN-NAME.md`, source files by a relative path that exists. Do not hard-code section numbers of other documents except "17 section 8 item N" and the check IDs.
7. Add a row to the index in section 1 and a node and arrows to the decision map in section 4.
8. Do not edit an accepted record to change its decision: add a new record that supersedes it and update the Status line of the old one (`SUPERSEDED BY ADR-nnn`). When a scenario, check or test is executed, add the result reference to the Evidence section and keep the original prediction visible beside it. If a measurement contradicts a record's reasoning, state the contradiction in [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md).
9. Security decisions: when the safest option and the convenient option differ, name both, label the safest, explain the trade-off and state which one the code implements (see ADR-014). No secret, token or credential appears in an example: the database password is generated per run into `.run/db-password` and passed only through the environment variable `PB_DB_PASSWORD`.
