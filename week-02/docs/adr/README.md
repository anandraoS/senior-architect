# Week 02 architecture decision records (PhoneRush)

Status of this folder: GENERATED / NOT EXECUTED. Every record is a design decision whose evidence is still pending: nothing was compiled, started, tested or measured, and no scenario, check or test cited here has been run. Evidence IDs refer to the scenarios S02-01 .. S02-10 ([../09-SCENARIOS.md](../09-SCENARIOS.md)), the checks C-01 .. C-20 ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 4) and the known-limitations list ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 8, cited as "17 section 8 item N"). Numbers in the records are labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. No record claims a technology is universally best: each states the conditions under which the opposite choice is right.

Decision date of all sixteen records: 2026-12-07 (generation date).

## 1. Index

| ID | Title | Status | Evidence scenario, check or test | Reversibility |
|---|---|---|---|---|
| [ADR-001](ADR-001-java-21-and-boot-4-with-spring-mvc.md) | Java 21 and Spring Boot 4 with Spring MVC (blocking JDBC) | Accepted; Boot 4 UNVERIFIED | C-01, C-04, C-06, C-14; PhoneRushApiTest | Medium |
| [ADR-002](ADR-002-real-postgresql-not-h2.md) | A real PostgreSQL 16, not H2 or another embedded database | Accepted; evidence NOT EXECUTED | C-02, C-03, C-15; SchemaConstraintsTest; S02-01, S02-03 | High (tests), low (design) |
| [ADR-003](ADR-003-atomic-conditional-update.md) | Atomic conditional UPDATE versus unsafe read-modify-write (optimistic and pessimistic locking compared) | Accepted; concurrency PREDICTED | S02-01, S02-03; AtomicCheckoutTest, UnsafeCheckoutTest | High |
| [ADR-004](ADR-004-idempotency-key-with-unique-constraint.md) | Idempotency key with a unique constraint and replay semantics | Accepted; items 2 and 24 documented | S02-02; AtomicCheckoutTest, SchemaConstraintsTest | Medium |
| [ADR-005](ADR-005-cart-does-not-reserve-checkout-does.md) | The cart does not reserve stock; checkout does | Accepted | S02-01; AtomicCheckoutTest, SchemaConstraintsTest | Medium-high |
| [ADR-006](ADR-006-expiry-by-guarded-updates-with-injected-clock.md) | Expiry and confirm by guarded UPDATEs with an injected Clock | Accepted; items 18 and 27 OPEN | S02-04; ExpiryTest | High |
| [ADR-007](ADR-007-jdbcclient-and-explicit-sql.md) | JdbcClient and explicit SQL, no JPA | Accepted; overload pitfall (item 1) | C-01, C-12; all repository-backed tests | Medium-high |
| [ADR-008](ADR-008-hikaricp-sizing-and-bounded-timeouts.md) | HikariCP sizing and bounded timeouts | Accepted; item 28 OPEN; all numbers ASSUMPTION | S02-05, S02-06, S02-08; C-05, C-07, C-13; PoolExhaustionTest | High |
| [ADR-009](ADR-009-platform-threads-default-virtual-threads-switch.md) | Platform threads by default, virtual threads as a switch | Accepted; pinning JDK-dependent | S02-05, S02-09; C-06, C-11, C-20 | High |
| [ADR-010](ADR-010-bounded-admission-lanes.md) | Bounded admission lanes (bulkhead) versus unbounded | Accepted; items 17 and 26 OPEN | S02-07; AdmissionGateTest, ReadLaneSheddingTest | High |
| [ADR-011](ADR-011-deadlines-and-cancellation.md) | Deadlines and cancellation | Accepted; items 3 and 7 FIXED unverified | S02-10; C-07, C-12, C-13; DeadlineCancellationTest | High |
| [ADR-012](ADR-012-compose-postgresql-with-tests-against-it.md) | Compose-managed PostgreSQL with tests against it, versus Testcontainers | Accepted; item 30 OPEN | C-14, C-09; the whole suite (118 `@Test`) | High |
| [ADR-013](ADR-013-loopback-token-admin-lab-endpoints.md) | Loopback binding, token admin, lab endpoints | Accepted; item 17 OPEN; exposure UNVERIFIED | C-17, C-19; AdminApiTest, SecureDefaultsTest | High |
| [ADR-014](ADR-014-per-run-random-database-passwords.md) | Per-run random database passwords through the environment | Accepted; items 14 FIXED, 32 OPEN | C-03, C-09, C-17 | High |
| [ADR-015](ADR-015-payment-simulated-outside-the-transaction.md) | Payment simulated outside the transaction | Accepted; payment is a stand-in | S02-04; PhoneRushApiTest, ExpiryTest | High |
| [ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md) | schema.sql initialisation versus Flyway | Accepted as temporary | C-15, C-03; SchemaConstraintsTest | High |

Status vocabulary: ACCEPTED (decided for Week 02), PROPOSED, SUPERSEDED BY ADR-nnn, DEPRECATED. All sixteen records are ACCEPTED at generation time, with the status line "generated / not executed". "FIXED" in the evidence column means fixed in the files by the static review round, not compiled and not run.

## 2. Template used by every record

Every record has the same sections, in this order, and is 80 to 120 lines:

1. Title.
2. Status: decision status, evidence status (GENERATED / NOT EXECUTED), date, related records.
3. Context: business context, functional requirements, non-functional requirements, constraints.
4. Options considered: a table with at least two viable options and the selection criteria.
5. Decision.
6. Rejected alternatives and reasons.
7. Consequences: positive and negative.
8. Risks and failure modes.
9. Operational burden.
10. Reversibility.
11. Evidence: existing tests and scenarios that exercise the decision, or the pending experiment with its check ID.
12. Migration trigger: what would make us reverse the decision.
13. Links: foundation files (`../../../00-foundation/...`), sibling documents (`../NN-NAME.md`) and known limitations ("17 section 8 item N").

## 3. Relationship graph

An arrow means "constrains or is relied on by". Dashed arrows mean "is measured or exercised by". All nodes are decisions about a simulated, local laboratory.

```mermaid
flowchart LR
    A1["ADR-001 Java 21, Boot 4, MVC"] --> A7["ADR-007 JdbcClient, explicit SQL"]
    A1 --> A9["ADR-009 Platform threads, vthreads switch"]
    A2["ADR-002 Real PostgreSQL"] --> A3["ADR-003 Atomic conditional UPDATE"]
    A2 --> A12["ADR-012 Compose DB and tests"]
    A2 --> A16["ADR-016 schema.sql vs Flyway"]
    A7 --> A3
    A5["ADR-005 Cart does not reserve"] --> A3
    A3 --> A4["ADR-004 Idempotency key"]
    A3 --> A6["ADR-006 Guarded expiry, injected Clock"]
    A4 --> A6
    A5 --> A6
    A15["ADR-015 Payment outside the transaction"] --> A8["ADR-008 HikariCP sizing, timeouts"]
    A15 --> A6
    A9 --> A8
    A8 --> A10["ADR-010 Bounded admission lanes"]
    A9 --> A10
    A10 --> A11["ADR-011 Deadlines, cancellation"]
    A8 --> A11
    A12 --> A14["ADR-014 Per-run DB passwords"]
    A14 --> A13["ADR-013 Loopback, token admin, lab"]
    A13 --> A10
    A16 --> A12
    A3 -.-> T1["AtomicCheckoutTest, UnsafeCheckoutTest, S02-01, S02-03"]
    A4 -.-> T2["AtomicCheckoutTest, S02-02"]
    A6 -.-> T3["ExpiryTest, S02-04"]
    A8 -.-> T4["PoolExhaustionTest, S02-06, S02-08"]
    A9 -.-> T5["S02-05, S02-09 (simulated load)"]
    A10 -.-> T6["AdmissionGateTest, S02-07"]
    A11 -.-> T7["DeadlineCancellationTest, S02-10"]
```

## 4. How the records map to the scenarios and the other documents

| Topic | ADR | Scenario | Notes |
|---|---|---|---|
| Stock correctness under concurrency | ADR-003, ADR-005 | S02-01, S02-03 | Atomic update versus baseline on port 20203 |
| Duplicate and replayed requests | ADR-004 | S02-02 | Items 2 and 24 |
| Expiry, confirm race, clock | ADR-006, ADR-015 | S02-04 | Items 18 and 27 |
| Threads versus database capacity | ADR-009, ADR-008 | S02-05, S02-06, S02-09 | L = lambda * W; pool bound N / W |
| Overload and protected checkout | ADR-010, ADR-008 | S02-07, S02-08 | Items 17 and 26 |
| Cancellation and context | ADR-011 | S02-10 | Items 3 and 7 |
| Data access and schema | ADR-007, ADR-016, ADR-002 | all | Item 1 |
| Tests and environment | ADR-012, ADR-014, ADR-013 | all | Items 14, 30, 32 |

Foundation references: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decision guidance D-03 data access, D-04 invariants, D-07 threading, D-18 resilience, D-19 admission, D-22 local orchestration, D-24 migration style), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (Little's Law section 3, connection budget section 4), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md).

Related Week 02 documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md).

## 5. Rules for changing a record

- Do not edit an accepted record to change its decision; add a new record that supersedes it and update the Status line of the old one.
- When a scenario, check or test is executed, add the result reference to the Evidence section of the affected record and keep the original prediction visible beside it.
- If a measurement contradicts a record's reasoning, state the contradiction in [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md).
- ADR text that depends on Boot 4, Spring 7, Hikari 7, JDK output formats, PostgreSQL behaviour or macOS must be marked "verify on the Mac" until the matching check in [../17-VERIFICATION.md](../17-VERIFICATION.md) has run.
