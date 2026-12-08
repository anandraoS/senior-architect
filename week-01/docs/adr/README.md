# Week 01 architecture decision records (BookNest)

Status of this folder: GENERATED / NOT EXECUTED. Every record is a design decision with its evidence still pending: no scenario, check or test cited here has been run. Evidence IDs refer to the scenarios S01-01 .. S01-10 ([../09-SCENARIOS.md](../09-SCENARIOS.md)), the checks C-01 .. C-20 ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 4) and the comparisons CMP-01 .. CMP-06 ([../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md)).

## 1. Index

| ID | Title | Status | Evidence scenario or check | Reversibility |
|---|---|---|---|---|
| [ADR-001](ADR-001-java-21-lts.md) | Java 21 (LTS) as the language and runtime level | Accepted; evidence NOT EXECUTED | C-04, C-16, C-18; S01-03 | Medium-high |
| [ADR-002](ADR-002-spring-boot-4-spring-mvc.md) | Spring Boot 4.0.0 with Spring MVC on platform threads | Accepted; Boot 4 UNVERIFIED | C-01, C-03, C-06, C-10, C-15, C-16, C-19; CMP-06 | High |
| [ADR-003](ADR-003-in-memory-catalogue-no-database.md) | In-memory catalogue generated at start-up, no database | Accepted; evidence NOT EXECUTED | S01-10; SyntheticDataTest, CsvImporterTest | Medium |
| [ADR-004](ADR-004-immutable-snapshot-copy-on-write.md) | Immutable snapshot published through one volatile reference (copy-on-write) | Accepted; concurrency experiment pending | S01-10; migration drill M-01 (experiment E-004) | High |
| [ADR-005](ADR-005-inverted-index-vs-linear-scan.md) | Inverted index for production search, linear scan as lab-only baseline | Accepted; speed-up PREDICTED | S01-04, S01-07; C-05; CMP-03 | High |
| [ADR-006](ADR-006-bounded-lru-cache-with-leaky-baseline.md) | Bounded LRU recommendation cache with an intentionally leaky baseline | Accepted; heap figures PREDICTED | S01-01; C-06, C-10; CMP-04 | High |
| [ADR-007](ADR-007-g1-default-with-zgc-comparison.md) | G1 default, generational ZGC as a measured comparison | Accepted; no winner asserted | S01-03; C-04; CMP-02 | High |
| [ADR-008](ADR-008-jfr-as-the-profiler.md) | JFR as the profiler for CPU and allocation analysis | Accepted; print layout UNVERIFIED | S01-04, S01-06; C-05, C-13, C-18, C-20; CMP-05 | High |
| [ADR-009](ADR-009-hand-written-timing-harness-vs-jmh.md) | Hand-written timing harness instead of JMH | Accepted; results INDICATIVE only | S01-09; CMP-01 | High |
| [ADR-010](ADR-010-custom-load-generator-vs-k6-jmeter.md) | Custom JDK-only load generator instead of k6 or JMeter | Accepted for Week 01 only | S01-01, S01-02, S01-04, S01-05, S01-06; C-14 | High |
| [ADR-011](ADR-011-loopback-binding-token-admin-lab-endpoints.md) | Loopback binding, token admin, lab endpoints off by default | Accepted; token exposure UNVERIFIED | S01-10; C-13, C-19; SecureDefaultsApiTest | High |
| [ADR-012](ADR-012-shell-scripts-maven-wrapper-bootstrap.md) | Bash scripts and Maven wrapper generated on the Mac | Accepted; bash 3.2 UNVERIFIED | C-03, C-07, C-08, C-09 | High |
| [ADR-013](ADR-013-no-containers-in-week-01.md) | No containers in Week 01 | Accepted; superseded in intent from Week 02 | Reading of the scenario scripts; Week 17 experiment pending | High |

Status vocabulary: Accepted (decided for Week 01), Proposed, Superseded by ADR-nnn, Deprecated. All thirteen records are Accepted at generation time. "Evidence NOT EXECUTED" means the decision is reasoned and testable, but no run exists; the final decision records must be revisited after the scenarios are executed ([../17-VERIFICATION.md](../17-VERIFICATION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)).

## 2. Template used by every record

Every record has the same sections, in this order:

1. Status (decision status, evidence status, date, related records).
2. Context: business context, functional requirements, non-functional requirements, constraints.
3. Options considered: a table with at least two viable options, the chosen one marked, and the rejected alternatives with reasons.
4. Decision.
5. Consequences: benefits, costs, risks, failure modes, operational burden.
6. Reversibility and migration trigger.
7. Evidence or pending experiment (scenario, check, test, comparison and experiment IDs).

## 3. Relationship graph

An arrow means "constrains or is relied on by". Dashed arrows mean "is measured or exercised by".

```mermaid
flowchart LR
    A1["ADR-001 Java 21 LTS"] --> A2["ADR-002 Spring Boot 4 + MVC"]
    A1 --> A7["ADR-007 G1 default, ZGC comparison"]
    A1 --> A8["ADR-008 JFR profiler"]
    A2 --> A11["ADR-011 Loopback, token admin, lab flag"]
    A3["ADR-003 In-memory catalogue"] --> A4["ADR-004 Immutable snapshot, copy-on-write"]
    A4 --> A5["ADR-005 Inverted index vs linear scan"]
    A4 --> A6["ADR-006 Bounded LRU cache, leaky baseline"]
    A11 --> A6
    A11 --> A5
    A6 --> A7
    A5 -.-> A8
    A6 -.-> A8
    A7 -.-> A8
    A5 -.-> A9["ADR-009 Hand-written harness vs JMH"]
    A9 -.-> A8
    A10["ADR-010 Custom load generator"] -.-> A5
    A10 -.-> A6
    A10 -.-> A7
    A11 --> A12["ADR-012 Bash scripts, Maven wrapper"]
    A12 --> A10
    A12 --> A13["ADR-013 No containers"]
    A3 --> A13
```

## 4. How the records map to the comparisons and the other documents

| Topic | ADR | Comparison | Capacity and migration references |
|---|---|---|---|
| Data structure for lookup | ADR-009 (method), ADR-003 | CMP-01 | 19 section 6.2 (memory), 21 path M-E |
| Garbage collector | ADR-007 | CMP-02 | 21 path M-F |
| Search algorithm | ADR-005 | CMP-03 | 19 sections 6.1 and 7, 21 path M-C |
| Cache retention | ADR-006 | CMP-04 | 19 section 6.2, 21 path M-D |
| Profiling method | ADR-008 | CMP-05 | 21 path M-A |
| Threading model | ADR-002 | CMP-06 | 21 path M-H |
| Load method | ADR-010 | all | 19 section 5, 21 section 6 |

Foundation references: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decision guidance across the curriculum, Week 01 rows read "pending: not executed"), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md).

## 5. Rules for changing a record

- Do not edit an accepted record to change its decision; add a new record that supersedes it and update the Status line of the old one.
- When a scenario is executed, add the result reference to the Evidence section of the affected record and keep the original prediction visible beside it.
- If a measurement contradicts a record's reasoning, state the contradiction in [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md).
