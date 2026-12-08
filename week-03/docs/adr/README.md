# Week 03 architecture decision records (PocketBank)

Status of this folder: GENERATED / NOT EXECUTED. Every record is a design decision whose evidence is still pending: nothing was compiled, started, tested or measured, and no scenario, check or test cited here has been run. Evidence IDs refer to the scenarios S03-01 .. S03-12 ([../09-SCENARIOS.md](../09-SCENARIOS.md)), the checks C-01 .. C-20 ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 4) and the known-limitations list ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 8, cited as "17 section 8 item N"). Numbers in the records are labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. The whole MongoDB variant is UNVERIFIED and is labelled so wherever it appears; no record claims that MongoDB lacks ACID or transactions (the comparison is about transaction scope, retry behaviour and modelling cost). No record claims a technology is universally best: each states the conditions under which the opposite choice is right.

Decision date of all sixteen records: 2026-12-07 (generation date).

## 1. Index

| ID | Title | Status | Evidence scenario, check or test | Reversibility |
|---|---|---|---|---|
| [ADR-001](ADR-001-java-21-and-boot-4-with-spring-mvc.md) | Java 21 and Spring Boot 4 with Spring MVC (blocking JDBC on platform threads) | Accepted; Boot 4 UNVERIFIED | C-01, C-04, C-05, C-06, C-12, C-14; items 22, 57, 58, 59 | Medium |
| [ADR-002](ADR-002-real-postgresql-not-h2.md) | A real PostgreSQL 16, not H2 or another embedded database | Accepted; evidence NOT EXECUTED | C-02, C-03, C-07, C-11; SchemaConstraintsTest, UnsafeAndIsolationTest; S03-03, S03-06, S03-08 | High (tests), low (design) |
| [ADR-003](ADR-003-money-as-integer-minor-units.md) | Money as integer minor units (long and bigint), INR only | Accepted; Jackson 3 number handling UNVERIFIED | C-04; TransferContractTest, SchemaConstraintsTest; S03-01, S03-02 | Low once data exists |
| [ADR-004](ADR-004-immutable-ledger-with-balance-projection.md) | Immutable ledger with the balance as a projection | Accepted; items 11 and 12 OPEN | C-11; SchemaConstraintsTest, ReconciliationTest; S03-01, S03-03, S03-05 | Medium |
| [ADR-005](ADR-005-conditional-update-and-ordered-locks-by-default.md) | Conditional UPDATE and ordered locks by default | Accepted; concurrency PREDICTED | C-05, C-07; UnsafeAndIsolationTest, DeadlockAndRetryTest; S03-02, S03-04, S03-06 | High |
| [ADR-006](ADR-006-optimistic-versus-pessimistic-locking.md) | Optimistic versus pessimistic locking | Accepted; item 13 OPEN | C-12; TransferContractTest, DeadlockAndRetryTest; S03-07 | High |
| [ADR-007](ADR-007-isolation-level-and-retry.md) | Isolation level (READ COMMITTED default) and retry on 40001 | Accepted; items 14, 15, 63 OPEN | C-05, C-06; UnsafeAndIsolationTest, RetryExhaustionTest; S03-03, S03-08 | High |
| [ADR-008](ADR-008-deadlock-avoidance-and-bounded-retry.md) | Deadlock avoidance and bounded full-jitter retry | Accepted; items 24, 54 OPEN | C-06, C-07, C-20; RetryPolicyTest, SqlStatesTest, DeadlockAndRetryTest; S03-06, S03-10 | High |
| [ADR-009](ADR-009-idempotency-key-with-unique-constraint.md) | Idempotency key with a unique constraint, never expiring | Accepted; item 18 OPEN, item 25 FIXED unverified | C-04, C-06; TransferContractTest, SchemaConstraintsTest; S03-01 | Medium |
| [ADR-010](ADR-010-jdbc-primary-jpa-comparison-variant.md) | JDBC primary, JPA comparison variant | Accepted; items 58, 59 OPEN | C-05, C-12; JdbcTransferContractTest, JpaTransferContractTest; S03-11 | High |
| [ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md) | MongoDB single-node replica-set transfer variant | Accepted as comparison only; whole variant UNVERIFIED | C-13, C-14, C-18; MongoTransferContractTest (skipped without Mongo); S03-12 | High |
| [ADR-012](ADR-012-reconciliation-as-a-first-class-audit.md) | Reconciliation as a first-class audit in one snapshot | Accepted; limits of what it detects stated | C-04, C-05; ReconciliationTest; S03-01, S03-03, S03-12 | High |
| [ADR-013](ADR-013-compose-postgresql-with-tests-against-it.md) | Compose-managed PostgreSQL with tests against it, versus Testcontainers | Accepted; items 23, 49 | C-09, C-15, C-18; the whole suite (161 declared `@Test`, 203 executions PREDICTED) | High |
| [ADR-014](ADR-014-loopback-token-admin-and-lab-endpoints.md) | Loopback binding, token admin, lab endpoints (404 when lab mode is off) | Accepted; items 20, 21 OPEN | C-17, C-19; AdminApiTest, AdminDisabledApiTest, SecureDefaultsTest | High |
| [ADR-015](ADR-015-per-run-random-credentials.md) | Per-run random credentials through the environment | Accepted; item 62 OPEN (exposure accepted for a lab; file-based secrets recommended next) | C-03, C-09, C-13, C-17, C-19 | High |
| [ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md) | schema.sql initialisation versus Flyway | Accepted as temporary | C-03, C-11; SchemaConstraintsTest | High |

Status vocabulary: ACCEPTED (decided for Week 03), PROPOSED, SUPERSEDED BY ADR-nnn, DEPRECATED. All sixteen records are ACCEPTED at generation time, with the evidence status "generated / not executed". "FIXED" in an evidence cell means fixed in the files by the static review round, not compiled and not run.

## 2. Template used by every record

Every record has the same sections, in this order:

1. Title.
2. Status: decision status, evidence status (GENERATED / NOT EXECUTED), date, related records.
3. Context: business context, functional requirements, non-functional requirements, constraints.
4. Options considered: a table with at least two viable options, honest trade-offs and the selection criteria.
5. Decision.
6. Rejected alternatives and reasons.
7. Consequences: positive and negative.
8. Risks and failure modes.
9. Operational burden.
10. Reversibility.
11. Evidence: tests and scenarios of this repository that exercise the decision (file and method names), pending checks with their IDs, and the verification status.
12. Migration trigger: what would make us reverse the decision.
13. Links: foundation files (`../../../00-foundation/...`), sibling documents (`../NN-NAME.md`) and known limitations ("17 section 8 item N").

## 3. Decision map

An arrow means "constrains or is relied on by". Dashed arrows mean "is exercised by". All nodes are decisions about a simulated, local laboratory.

```mermaid
flowchart LR
    A1["ADR-001 Java 21, Boot 4, MVC"] --> A10["ADR-010 JDBC primary, JPA variant"]
    A1 --> A11["ADR-011 MongoDB replica-set variant (UNVERIFIED)"]
    A2["ADR-002 Real PostgreSQL"] --> A5["ADR-005 Conditional UPDATE, ordered locks"]
    A2 --> A7["ADR-007 Isolation and retry"]
    A2 --> A13["ADR-013 Compose DB and tests"]
    A2 --> A16["ADR-016 schema.sql vs Flyway"]
    A3["ADR-003 Money as minor units"] --> A4["ADR-004 Immutable ledger, balance projection"]
    A3 --> A5
    A4 --> A12["ADR-012 Reconciliation audit"]
    A4 --> A16
    A5 --> A6["ADR-006 Optimistic vs pessimistic"]
    A5 --> A8["ADR-008 Deadlock avoidance, bounded retry"]
    A6 --> A8
    A7 --> A8
    A8 --> A9["ADR-009 Idempotency key, unique constraint"]
    A9 --> A4
    A10 --> A6
    A11 --> A12
    A13 --> A15["ADR-015 Per-run random credentials"]
    A15 --> A14["ADR-014 Loopback, token admin, lab endpoints"]
    A14 --> A12
    A16 --> A13
    A5 -.-> T1["UnsafeAndIsolationTest, DeadlockAndRetryTest, S03-02, S03-04, S03-06"]
    A6 -.-> T2["TransferContractTest strategies, S03-07"]
    A7 -.-> T3["UnsafeAndIsolationTest, S03-03, S03-08"]
    A8 -.-> T4["RetryPolicyTest, RetryExhaustionTest, S03-06, S03-10"]
    A9 -.-> T5["TransferContractTest duplicate-key tests, S03-01"]
    A12 -.-> T6["ReconciliationTest, S03-03, S03-12"]
    A10 -.-> T7["JdbcTransferContractTest, JpaTransferContractTest, S03-11"]
    A11 -.-> T8["MongoTransferContractTest (opt-in), S03-12"]
```

## 4. How the records map to the scenarios and the other documents

| Topic | ADR | Scenario | Notes |
|---|---|---|---|
| Atomic transfer and invariants under concurrency | ADR-003, ADR-004, ADR-005 | S03-01, S03-02, S03-04, S03-05 | Total 2000000 minor units; INV-TOTAL, INV-LEDGER, INV-PAIRED |
| Lost update and isolation levels | ADR-007 | S03-03, S03-08 | `UNSAFE_READ_MODIFY_WRITE` baseline, 40001 retries, probes; items 14, 15, 63 |
| Deadlock, lock order, retry | ADR-005, ADR-008 | S03-06, S03-10 | `LockOrder.ID` versus `REQUEST`; items 24, 50, 54 |
| Optimistic versus pessimistic, hot account | ADR-006, ADR-004 | S03-07 | L = lambda x W; pool bound N / W; hot-row ceiling 1 / lock hold; item 13 |
| Idempotency and replay | ADR-009 | S03-01, S03-02 | Items 18, 25, 27 |
| Reconciliation and audit | ADR-012, ADR-004 | S03-01, S03-03, S03-12 | What the audit cannot detect |
| JDBC versus JPA | ADR-010 | S03-11 | Items 54, 58, 59 |
| PostgreSQL versus MongoDB | ADR-011, ADR-002 | S03-12 | Whole variant UNVERIFIED; items 16, 17, 51 to 53 |
| Tests and environment | ADR-013, ADR-002, ADR-016 | all | Items 23, 49, 56 |
| Security posture | ADR-014, ADR-015 | all | Items 20, 21, 62 |
| Technology stack | ADR-001 | all | Items 22, 57 |

Foundation references: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decision guidance D-01 datastore, D-02 PostgreSQL or MongoDB, D-03 JDBC or JPA, D-04 invariants under concurrent writers, D-05 isolation level, D-18 resilience, D-20 authentication state, D-22 local orchestration, D-24 migration style), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (Little's Law section 3, connection budget section 4, hot SKU section 7.4), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md).

Related Week 03 documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md).

## 5. How to add or change an ADR

1. Take the next free number (ADR-017, ...) and a file name `ADR-NNN-short-kebab-title.md` in this folder; one decision per record.
2. Copy the section list of section 2 and keep the order. Write the status line as `GENERATED / NOT EXECUTED` until a check has run; put the date and the related records in the Status section.
3. List at least two viable options with honest trade-offs, including the option you reject and the condition under which it would be right. State the selection criteria in order.
4. Cite evidence by file and method name (`src/test/...`, `JdbcSql`, the engine method) and by scenario and check ID. If nothing exercises the decision yet, name the pending check or experiment instead of implying coverage. Never write that something passed, ran or was measured unless a result is recorded in [../17-VERIFICATION.md](../17-VERIFICATION.md).
5. Label every number PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. Mark anything that depends on macOS, Docker Desktop, PostgreSQL or MongoDB behaviour, JDK output or Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 as "verify on the Mac". Anything about the MongoDB variant is UNVERIFIED.
6. Keep every link valid: foundation files as `../../../00-foundation/X.md`, sibling documents as `../NN-NAME.md`, sources as `../../src/...`. Do not hard-code section numbers of other documents except "17 section 8 item N" and the check IDs.
7. Add a row to the index in section 1 and a node and arrows to the decision map in section 3.
8. Do not edit an accepted record to change its decision: add a new record that supersedes it and update the Status line of the old one (`SUPERSEDED BY ADR-nnn`). When a scenario, check or test is executed, add the result reference to the Evidence section and keep the original prediction visible beside it. If a measurement contradicts a record's reasoning, state the contradiction in [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md).
9. Security decisions: when the safest option and the convenient option differ, name both, label the safest, explain the trade-off and state which one the code implements (see ADR-015).
