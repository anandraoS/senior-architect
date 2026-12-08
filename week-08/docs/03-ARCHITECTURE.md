# 03 - Architecture (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. The diagrams and tables describe the architecture read from the generated code, tests, SQL, scripts and Compose file; nothing was compiled, started, tested or
measured. Numbers are PREDICTED, ILLUSTRATIVE, ESTIMATE or ASSUMPTION. Anything that depends on Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3, on `build-helper-maven-plugin` 3.6.0, on the
PostgreSQL JDBC driver, on Docker or on Maven resolution is UNVERIFIED or "verify on the Mac", with a check ID from [17 Verification](17-VERIFICATION.md). Every component marked SIMULATED stands for
something that would be a separate system in production. Where the code and the generation brief disagree, this document describes the code and says so. Message texts of errors are free; only the
HTTP status and the `error` code are contractual (the contract suites compare nothing else). Nothing here claims that event sourcing is better, faster or simpler than the CRUD baseline: where a
direction is stated it is PREDICTED, with its criterion and the condition under which it would be wrong (section 15).

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [02 Setup](02-SETUP.md) | [04 Concepts](04-CONCEPTS.md) | [05 Notes](05-NOTES.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [07 Configuration](07-CONFIGURATION.md) | [08 Runbook](08-RUNBOOK.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) |
[11 Performance](11-PERFORMANCE.md) | [12 Security](12-SECURITY.md) | [14 Cloud mapping](14-CLOUD-MAPPING.md) | [17 Verification](17-VERIFICATION.md) |
[18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) | [19 Capacity planning](19-CAPACITY-PLANNING.md) | [20 Incidents and RCA](20-INCIDENTS-AND-RCA.md) |
[21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) | [22 Decision defense](22-DECISION-DEFENSE.md) | [ADR index](adr/README.md) | foundation:
[ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md),
[CLOUD_EQUIVALENCE](../../00-foundation/CLOUD_EQUIVALENCE.md), [TECHNOLOGY_DECISION_MATRIX](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md),
[LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md)

Contents: 1 Drivers, 2 System context, 3 Containers and deployment, 4 Layers and the dependency rule, 5 Components, 6 The event model (events, versions, positions, schemas),
7 The command path, 8 The query paths (strong and eventually consistent), 9 Event store, projector, read model and snapshot flow, 10 The two storage modes,
11 PostgreSQL schema and constraints, 12 The CRUD baseline's architecture, 13 Trust boundaries and the lab guard, 14 Failure modes, 15 Scaling direction (PREDICTED) and honest trade-offs,
16 Where each architecture question is answered.

---

## 1. Architectural drivers

The week has one business story (a member earns 100 points, redeems 30, the balance is 70) built twice behind one HTTP contract: as an event-sourced, CQRS application and as a deliberately
flawed CRUD baseline. The drivers are therefore about history, concurrency and derived data, not about a business.

| Driver | Consequence for the design |
|---|---|
| The history must be the truth, not a by-product | An append-only `events` log with an immutable record per fact (`PointsEarned`, `PointsRedeemed`), a per-member aggregate `version` (contiguous from 1) and a global `position`; the balance is a fold of the events and is never stored as a source of truth (ADR-002) |
| Two writers must not both win the same version | Optimistic concurrency: the append carries the version that was loaded; the store answers `Conflict`; the client's `expectedVersion` turns a stale belief into 409 `version_conflict`; without it the handler re-reads and re-decides, 3 attempts in total (ADR-003) |
| A retried command must not apply twice | `(member_id, command_id)` is unique in the event store; the same command again is a 200 replay with `Idempotent-Replay: true` and the body of the first answer; a different command under the same id is 409 `command_conflict` (ADR-004) |
| Reading and writing scale and fail differently | CQRS: `/wallet` is strongly consistent (snapshot plus tail events, never the read model); `/balance` and `/history` come from a read model that a projector fills asynchronously and that says so with `asOfVersion`, `headVersion` and `stale` (ADR-005) |
| The projector must survive redelivery and restarts | Pull-based polling with a checkpoint (`wallet-projection`), per-member per-version idempotent delivery, out-of-order events held until their predecessors arrive, a rebuild that clears and replays, reconciliation against a full replay (ADR-006, ADR-007, ADR-008) |
| Loading must not grow with the history for ever | Snapshots every N events (default 5), best effort, never a source of truth, validated only by the version check and by reconciliation (ADR-009) |
| Old events must stay readable | Schema version per stored row; upcast on READ (v1 to v2), rows never rewritten (ADR-010) |
| The storage must be replaceable | Four ports (`EventStore`, `SnapshotStore`, `ReadModelStore`, `CheckpointStore`) with a memory and a PostgreSQL adapter chosen by `coinledger.storage`; in PostgreSQL the unique constraints are the authoritative guards (ADR-011, ADR-012) |
| The past must be answerable | `GET /wallet?asOfVersion=N` replays the first N events (ADR-013); the baseline cannot and answers 501 `not_supported` |
| The comparison must be fair | Both apps answer the same HTTP contract (`LedgerContract`, 43 declared tests, run once against each); the event-sourcing behaviour has its own suite (`EventSourcingContract`, 32 declared tests, event-sourced app only) |
| Event-sourced code must be testable without a framework | Domain and application services are plain classes (no Spring annotation), wired by hand in `config`; given-when-then tests over fakes; a plain-JUnit dependency-rule test instead of ArchUnit (ADR-015) |
| Safe by default | Loopback only, lab flag default off, Host and custom-header lab guard, strict JSON with a 16 KiB cap, refusing startup checks, password only through `CL_DB_PASSWORD`, no secret in any file (ADR-014) |
| Honesty about fit | The domain is tiny: event sourcing costs more structure than a CRUD ledger needs here (17 section 8 item 1, ADR-016) |

Quality attribute ranking for this week: correctness of history and invariants first (no lost write, no duplicate application, balance never below zero, history equals balance), then
explainability and recoverability of the derived data (stale flag, reconciliation, rebuild), then operability of the lab, then speed (explicitly not measured: brief section 10). Nothing in this
document claims a throughput or latency difference between the two apps.

---

## 2. System context (C4 level 1)

```mermaid
flowchart TB
    LEARNER["Learner (you) with curl, bash scripts and scenarios (SIMULATED members)"]
    SUITES["Contract suites run by JUnit inside each build: LedgerContract (43 tests, both apps) and EventSourcingContract (32 tests, event-sourced app only), JDK HttpClient, no Spring"]
    subgraph SHOP["CoinLedger (two independent Spring Boot applications, both bound to 127.0.0.1)"]
        ES["eventsourced :20801 (events, CQRS, snapshots, upcasting, lab)"]
        CRUD["crud :20802 (same HTTP contract, one mutable balance, deliberately flawed)"]
    end
    DB[("PostgreSQL 16 :20805 (SIMULATED production database: a local Docker container, project coinledger-w08)")]
    LEARNER -->|"HTTP /api/v1 and /lab (Host 127.0.0.1 or localhost)"| ES
    LEARNER -->|"HTTP /api/v1 and /lab"| CRUD
    SUITES -->|"the same 43 shared tests, plus 32 event-sourcing tests"| ES
    SUITES -->|"the same 43 shared tests"| CRUD
    ES -.->|"only when coinledger.storage=jdbc: JDBC as role coinledger_app, password from CL_DB_PASSWORD"| DB
    LEARNER -.->|"scripts/db-up.sh, db-down.sh: Compose project coinledger-w08"| DB
```

There is no broker, no cache and no other service this week. The two applications never call each other. What they share is the HTTP contract (executable as `LedgerContract`) and the contract
test sources, which are compiled into each build through `build-helper-maven-plugin` (UNVERIFIED, C-02; 17 section 8 item 8): the builds are independent, but that source folder is a coupling point.
The database is used only by the event-sourced app in storage mode `jdbc`; the CRUD baseline is memory only and has no driver on its class path.

| Actor | Role in the lab | Simulated by |
|---|---|---|
| Member `M1` | Earns 100 points (command `c-0001`), redeems 30 (`c-0002`) | `curl` and the `earn` and `redeem` helpers of `scripts/lib.sh` |
| Support agent | Reads the history and the balance (`/history`, `/balance`) | the read model, via `curl` |
| Projection worker | Builds the read model from the events, asynchronously | the `coinledger-projection` daemon thread (`ProjectionWorker`), or `POST /lab/projection/step` in manual mode |
| Lab operator | Resets state, pauses the projector, injects a duplicate or out-of-order event, corrupts the read model or a snapshot, appends a legacy-schema event, reconciles, rebuilds | `/lab/**` with the lab flag, the Host rule and the `X-CoinLedger-Lab: 1` header |
| Downstream publisher (Week 10) | The step that would turn a stored event into a published one (transactional outbox) | NOT BUILT; Week 10 (outbox and saga) and Week 11 (brokers) |
| Architect-reviewer | Compares the two apps, reads the constraints, runs the dependency-rule test | `DependencyRulePlainTest`, scenario S08-11, this document |

---

## 3. Containers and deployment (C4 level 2)

```mermaid
flowchart TB
    subgraph MAC["One developer machine (macOS, Apple Silicon, ASSUMPTION): everything on 127.0.0.1"]
        subgraph JVM1["JVM 1: coinledger-eventsourced.jar :20801 (Spring MVC, Jackson 3)"]
            direction TB
            WEB["web: CommandController, QueryController, LabController (only with the lab flag), ApiJson, ApiExceptionHandler, LabGuardFilter"]
            APP["application: WalletCommandHandler, WalletQueryService, SnapshotService, ProjectionService, ReconciliationService, EventSerde"]
            PORTS["application.port: EventStore, SnapshotStore, ReadModelStore, CheckpointStore"]
            ADP["adapters: adapter.memory (default) or adapter.jdbc (storage jdbc), exactly one set"]
            WORKER["ProjectionWorker: daemon thread coinledger-projection (mode auto only)"]
            WEB --> APP
            APP --> PORTS
            PORTS --> ADP
            WORKER --> APP
        end
        subgraph JVM2["JVM 2: coinledger-crud.jar :20802 (layers: web, service, repository, config)"]
            FLAT["LedgerController, LedgerService, LedgerRepository, MemberAccount (mutable balance and mutable transaction list)"]
        end
        subgraph DOCKER["Docker container coinledger-w08-db (image postgres:16, 512 MB limit) 127.0.0.1:20805"]
            PG[("database coinledger, schema coinledger, roles coinledger_admin (init only) and coinledger_app")]
        end
    end
    ADP -.->|"jdbc mode only: HikariCP, at most 10 connections, connectionTimeout 3000 ms"| PG
```

Deployment facts (the code, scripts and Compose file as written; behaviour UNVERIFIED until run, C-04, C-14):

| Item | Value |
|---|---|
| Ports | 20801 event-sourced app, 20802 CRUD baseline, 20805 PostgreSQL (rule `20000 + week*100 + n`, all bound to 127.0.0.1) |
| Artefacts | `apps/eventsourced/target/coinledger-eventsourced.jar` and `apps/crud/target/coinledger-crud.jar`, built by `bash scripts/build.sh` (two independent Maven builds, no parent POM, no aggregation) |
| Root packages | `com.senior.coinledger` (main class `CoinLedgerApplication`) and `com.senior.coinledger.crud` (main class `CrudApplication`) |
| Main sources | event-sourced: 64 `.java` files by a hand count of the file list (domain 8, application 17, application.port 11, adapter.memory 4, adapter.jdbc 6, web 10, config 7, root 1); CRUD: 14 files (root 6, web 6, config 2) |
| State | event-sourced, storage `memory` (default): volatile, a restart or `POST /lab/reset` empties it. Storage `jdbc`: events, snapshots, read model and checkpoint survive a restart in the named volume `coinledger-w08-pgdata`. CRUD: memory only (17 section 8 item 2) |
| Storage selection | property `coinledger.storage = memory` (default) or `jdbc`; exactly one adapter set is instantiated (`MemoryWiring` or `JdbcWiring`, `@ConditionalOnProperty`) |
| Projection mode | `coinledger.projection.mode = auto` (default: a worker thread polls every `poll-ms`, default 100) or `manual` (no thread; only `POST /lab/projection/step` projects) |
| Lab | `coinledger.lab.enabled=true` exposes `/lab/**` behind the guard; default false: every `/lab/**` request is 404 `not_found` before the guard |
| Secrets | none in any file. The database password is generated per run into `.run/db-password` (mode 600) and `.run/db-admin-password`, and travels only as the environment variables `CL_DB_PASSWORD` and `CL_DB_ADMIN_PASSWORD` to the one process that needs it |
| Start order | the apps start alone in memory mode; for `--storage jdbc` run `bash scripts/db-up.sh` first (the app refuses to start when the pool cannot connect: `connectionTimeout` 3000 ms) |

The memory mode keeps the whole week runnable, testable and comparable without a database; the jdbc mode exists to show that the event store is a port and that the unique constraints, not the
application code, are the last line of defence against a lost update and a double application (section 11).

---

## 4. Layers and the dependency rule

The event-sourced app is "hexagonal-ish": a pure domain in the middle, use cases and ports around it, adapters and the web layer on the outside, and one composition root (`config`) that is the only place
that knows which adapter runs. It is hexagonal-ish, not textbook hexagonal, because the application layer is allowed to know one serialisation library (Jackson, in `EventSerde` only) and the ports live
inside the `application` package tree.

```mermaid
flowchart LR
    subgraph OUT["Outside (may depend inward)"]
        WEBL["web: controllers, strict JSON, error handler, lab guard (Spring web)"]
        CFG["config: properties, StartupChecks, wiring, clock (may import everything)"]
        MEM["adapter.memory: four in-memory stores"]
        JDB["adapter.jdbc: four JDBC stores, JdbcSchema, JdbcSupport"]
    end
    subgraph MID["Use cases and ports"]
        APPL["application: handler, query service, projector, worker, snapshot, reconciliation, EventSerde"]
        PRT["application.port: EventStore, SnapshotStore, ReadModelStore, CheckpointStore and their value types"]
    end
    DOM["domain: WalletEvent, PointsEarned, PointsRedeemed, WalletState, WalletRules, exceptions (JDK only)"]
    WEBL --> APPL
    WEBL --> PRT
    WEBL --> DOM
    CFG --> WEBL
    CFG --> APPL
    CFG --> MEM
    CFG --> JDB
    MEM -->|"implements"| PRT
    JDB -->|"implements"| PRT
    MEM --> DOM
    JDB --> DOM
    APPL --> PRT
    APPL --> DOM
    PRT --> DOM
```

The rule as `DependencyRulePlainTest` enforces it (read from `allowedPrefixes` and `allowed`; the test reads the SOURCE files of `src/main/java`, blanks comments and string literals, judges import lines and
fully qualified names, and has self-tests that prove the checker flags each kind of violation; no ArchUnit, no Spring, no class loading):

| Layer (directory) | May reference | Everything else is a violation | Check method |
|---|---|---|---|
| `domain` | `java.*` and `domain` itself | any Spring, Jackson, JDBC, `application`, `adapter`, `web`, `config` name; the word `jdbc` and SQL text | `domainImportsNothingOutsideTheJdkAndItself` |
| `application` (classes) | `java.*`, `domain`, `application`; plus `tools.jackson.*` and `com.fasterxml.jackson.annotation.*` in `EventSerde.java` ONLY | `org.springframework.*`, adapters, web, config | `applicationImportsOnlyTheDomainItsPortsAndTheJdkWithJacksonOnlyInEventSerde` |
| `application.port` | `java.*`, `domain`, `application` | Spring, JDBC, adapters, web, config | the same method, port layer |
| `adapter.memory` | `java.*`, `domain`, `application.port`, `adapter.memory` | Spring, Jackson, JDBC, other adapters | `memoryAdaptersImportOnlyPortsDomainAndTheJdk` |
| `adapter.jdbc` | `java.*`, `domain`, `application.port`, `adapter.jdbc`, plus `javax.sql.` and the Spring packages `jdbc.`, `transaction.`, `dao.`, `core.io.`, `lang.` and `beans.factory.` | other Spring packages, web, config, the memory adapters | `jdbcAdaptersImportOnlyPortsDomainTheJdkAndSpringJdbcSupport` |
| `web` and the root class | anything except an `adapter` package | `adapter.*` | `noClassOutsideConfigAndTheAdaptersReferencesAnAdapter` |
| `config` | everything | nothing | the only layer that may reference an adapter class |
| inner layers toward outer | `domain`, `application`, adapters must not import `web` or `config` | | `webAndConfigAreNotImportedByTheInnerLayers` |

Two guard tests make the rule non-vacuous: `guardTheTreeHoldsEveryLayerAndTheOneJacksonClass` (every layer is non-empty and `EventSerde` exists) and
`everyFileLivesInAKnownPackageAndDeclaresThePackageOfItsDirectory`. Differences between the brief and the code, documented here because the code is the truth: (1) the brief says `web` and `config` "may import
everything"; the test forbids `web` and the root class from referencing any adapter, only `config` may. (2) The brief whitelists `org.springframework.beans.factory.InitializingBean` for `JdbcSchema` only; the
test tolerates the whole `beans.factory.` and `lang.` Spring packages for every JDBC adapter (a wider whitelist than the sentence in the brief; listed again in the observations of
[06 Code walkthrough](06-CODE-WALKTHROUGH.md)). (3) Ports may reference `application` types (the test allows the `application.` prefix for the port layer); the brief says ports import domain only.
(4) For `domain`, `application` and `application.port` the test also forbids `java.sql` and `javax.sql` and the word `jdbc` anywhere in the code outside comments and string literals.

The composition root. No service carries a Spring annotation. `ServiceWiring` creates `EventSerde`, `WalletQueryService`, `SnapshotService`, `WalletCommandHandler`, `ProjectionService`,
`ProjectionWorker` and `ReconciliationService` as beans with constructor calls, each in its own `@Bean` method, so a changed constructor is a one-line change. The four ports come from `MemoryWiring`
(`@ConditionalOnProperty(name = "coinledger.storage", havingValue = "memory", matchIfMissing = true)`) or from `JdbcWiring` (`havingValue = "jdbc"`). `ProjectionWorkerLifecycle` (a `SmartLifecycle`)
starts the thread only in mode `auto` and stops it with a bounded join on shutdown. `CoinLedgerApplication` excludes the `DataSource` auto-configuration (Boot 4 and Boot 3 class names; the Boot 3 names are inert
under Boot 4, 17 section 8 item 27), so in memory mode no pool and no password exist at all. `StartupChecks` is a `BeanFactoryPostProcessor` and `EnvironmentAware`: it runs before any other singleton exists, so
a bad `coinledger.storage` produces a refusal that names the property instead of an anonymous "no qualifying bean" error from the wiring (refusals in section 13).

---

## 5. Components (C4 level 3) of the event-sourced app

```mermaid
flowchart LR
    CLIENT["HTTP client"]
    subgraph WEBP["web"]
        CC["CommandController: POST earn, POST redeem"]
        QC["QueryController: members, wallet, balance, history"]
        LC["LabController (bean only when coinledger.lab.enabled=true) with ProjectionFacade and LegacyAppender"]
        GF["LabGuardFilter + LabGuard (every /lab/** request)"]
        EH["ApiExceptionHandler (one contract error body)"]
        AJ["ApiJson (strict reading, ordered writing, 16 KiB cap)"]
    end
    subgraph APPP["application"]
        CH["WalletCommandHandler (write side)"]
        QS["WalletQueryService (strong reads: snapshot + tail, as-of)"]
        SS["SnapshotService (interval, best effort, take)"]
        PS["ProjectionService (one lock: step, deliver, held events, rebuild, status)"]
        PW["ProjectionWorker (poll loop, pause, resume)"]
        RS["ReconciliationService (full replay versus read model versus snapshot)"]
        SE["EventSerde (write v2, upcast v1 to v2 on read)"]
    end
    subgraph DOMP["domain"]
        WR["WalletRules (decide: pure functions)"]
        WS["WalletState (fold: apply, rehydrate)"]
        EV["WalletEvent: PointsEarned, PointsRedeemed"]
    end
    subgraph PRTP["application.port"]
        ESP["EventStore"]
        SNP["SnapshotStore"]
        RMP["ReadModelStore"]
        CKP["CheckpointStore"]
    end
    CLIENT --> GF
    GF --> LC
    CLIENT --> CC
    CLIENT --> QC
    CC --> AJ
    CC --> CH
    QC --> QS
    QC --> ESP
    QC --> RMP
    LC --> PS
    LC --> PW
    LC --> RS
    LC --> SS
    LC --> QS
    CH --> QS
    CH --> SS
    CH --> SE
    CH --> WR
    CH --> ESP
    QS --> SE
    QS --> WS
    QS --> ESP
    QS --> SNP
    SS --> SNP
    SS --> QS
    PW --> PS
    PS --> SE
    PS --> ESP
    PS --> RMP
    PS --> CKP
    RS --> ESP
    RS --> RMP
    RS --> SNP
    RS --> SE
    RS --> WS
    WR --> EV
    WS --> EV
    CC -.->|"failures"| EH
    QC -.->|"failures"| EH
```

Responsibilities in one sentence each: the controllers are thin adapters (media type, strict JSON shape, ids, one call); the command handler owns the order of the business checks and the retry loop; the
query service rebuilds an aggregate state from the log; the projector is the only writer of the read model and of the checkpoint; the reconciliation service is the only class that compares all three views
(log, read model, snapshot); `EventSerde` is the only class that knows the stored JSON and the only class where schema evolution lives; the domain decides and folds and knows nothing else.

Decide versus apply. `WalletRules.decideEarn` and `decideRedeem` take a state and a request and either return the event that now happens or throw (`InvalidPointsException`, `InsufficientPointsException`);
`WalletState.apply` only records what happened and NEVER validates. That split is what lets history written under older rules (or through the lab) be replayed without being rejected, and what makes
given-when-then tests trivial (ADR-015). Both are pure: no I/O, no clock, no id generation (ids and `recordedAt` are assigned by the store).

---

## 6. The event model: events, versions, positions, schemas

An event is an immutable fact in the past tense, stored once and never updated or deleted. The same fact has four different "addresses", and each answers a different question:

| Address | Scope | Assigned by | Answers | Example |
|---|---|---|---|---|
| `position` | global, from 1, ascending (jdbc: gaps possible after a rolled-back transaction) | the store at append (`log.size() + 1` in memory, `nextval('event_position_seq')` in PostgreSQL) | "where is the projector in the whole log?" (the checkpoint is a position) | 2 |
| `eventId` | global, `EV-` plus six digits of the position | `StoredEvent.eventIdFor` rules, both stores | "which fact is this?" (lab inject, history rows) | `EV-000002` |
| `version` | per member, contiguous from 1 | the store: `expectedVersion + 1` | "how many facts does this member's stream hold?", optimistic concurrency, time travel (`asOfVersion`) | 2 |
| `commandId` | per member (the pair is unique) | the client | "did this command already happen?" (idempotency) | `c-0002` |

`StoredEvent` carries `position, eventId, memberId, version, schemaVersion, type, payload (the raw stored JSON text), commandId, recordedAt`. `recordedAt` is the wall-clock instant of the append, from the
injected `java.time.Clock`, truncated to seconds, `DateTimeFormatter.ISO_INSTANT` (informational: no rule depends on it, 17 section 8 item 15). `NewEvent` is what the handler gives the store
(`type, schemaVersion, payload, commandId`); the store adds position, id, version and time.

Schema versions and upcasting (ADR-010):

| Schema | Written by | `PointsEarned` payload | `PointsRedeemed` payload | Read as |
|---|---|---|---|---|
| 1 (legacy) | ONLY `POST /lab/append-legacy` (`EventSerde.legacy`) | `{"points":N}` | `{"amount":N}` | upcast: `reason` becomes `LEGACY`; for a redemption `amount` becomes `points` |
| 2 (current, `EventSerde.CURRENT_SCHEMA`) | every command (`EventSerde.toNew`) | `{"points":N,"reason":"..."}` | `{"points":N,"reason":"..."}` | as stored |

```mermaid
flowchart LR
    subgraph WRITE["Write path (always the current schema)"]
        CMD["command: points, reason"] --> DEC["WalletRules.decide: PointsEarned or PointsRedeemed (points, reason)"]
        DEC --> TONEW["EventSerde.toNew: schemaVersion 2, payload with fixed field order points, reason"]
        TONEW --> ROW["events row, never rewritten"]
    end
    subgraph LABW["Lab only"]
        LEG["POST /lab/append-legacy"] --> LEGN["EventSerde.legacy: schemaVersion 1, payload points or amount"]
        LEGN --> ROW
    end
    subgraph READ["Read path (every reader goes through toDomain)"]
        ROW --> TD["EventSerde.toDomain"]
        TD -->|"schemaVersion 1"| UP["upcast v1 to v2: reason LEGACY, amount renamed to points"]
        TD -->|"schemaVersion 2"| V2["read v2 exactly"]
        UP --> DOMEV["domain event (current shape only)"]
        V2 --> DOMEV
        TD -->|"unknown type, schema below 1 or above 2, bad payload"| REFUSE["UnknownEventException (the read fails loudly)"]
    end
    DOMEV --> USERS["handler, query service, projector, reconciliation, controller response"]
```

Reading is strict on purpose: exactly the fields of the schema (no missing, no unknown), an integral number that fits a `long`, points within 1..1000000, a `reason` that matches the reason pattern for v2,
no duplicate property, no trailing token. Guessing at an unreadable fact would corrupt every balance computed from it, so the replay fails loudly (`UnknownEventException`; reconciliation reports it as a
problem instead of failing the whole report). Adding a schema 3 means adding one step to the chain in `EventSerde.toDomain` (the code carries a comment at that spot); only one step (1 to 2) exists and is
tested (17 section 8 item 11).

---

## 7. The command path

A command is a request to change state (`earn`, `redeem`); an event is the fact that results from an accepted command. A rejected command stores nothing and is not remembered, so its `commandId` can be used again.

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant CC as CommandController
    participant H as WalletCommandHandler
    participant Q as WalletQueryService
    participant ES as EventStore (memory or PostgreSQL adapter)
    participant SS as SnapshotStore
    participant SN as SnapshotService
    C->>CC: POST /api/v1/members/M1/earn with body commandId c-0001 points 100
    Note over CC: 415 media type, 400 shape and patterns, all BEFORE the handler
    CC->>H: earn(M1, c-0001, 100, UNSPECIFIED, expectedVersion null)
    Note over H: requirePointsInRange gives 422 invalid_points
    loop up to 3 attempts IN TOTAL (a Conflict is retried only when expectedVersion is absent)
        H->>Q: currentState(M1)
        Q->>ES: currentVersion(M1)
        Q->>SS: find(M1) (only when head is above 0)
        Q->>ES: loadStream(M1, snapshot version) then upcast and fold
        Q-->>H: WalletState (balance, version)
        Note over H: redeem and version 0 gives 404 member_not_found
        H->>ES: findByCommand(M1, c-0001)
        alt a stored event exists for this command id
            Note over H: same type and points is a REPLAY (200), else 409 command_conflict
        else no stored event
            Note over H: expectedVersion present and different gives 409 version_conflict
            Note over H: WalletRules.decideEarn or decideRedeem (422 insufficient_points)
            H->>ES: append(M1, state.version, NewEvent v2 payload)
            alt Appended
                ES-->>H: StoredEvent (position, EV id, version)
                H->>SN: maybeSnapshot(state after the event)
                SN->>SS: save (best effort, failure swallowed and counted)
                H-->>CC: CommandResult(replay false, event, balance after)
            else Duplicate (another request with this command id won)
                ES-->>H: Duplicate(existing) then replay or command_conflict
            else Conflict (another writer appended first)
                ES-->>H: Conflict(actual version)
                Note over H: with expectedVersion: 409 at once. Without: next attempt, reload and decide again
            end
        end
    end
    Note over H: three Conflicts in a row give 409 version_conflict naming the last version seen
    CC-->>C: 201 with memberId, eventId, version, type, points, balance (a replay is 200 plus Idempotent-Replay true)
```

The order of the checks is part of the HTTP contract, and the code implements it in two places (the web layer judges the HTTP shape, the handler judges the business):

| Step | Where | Failure | Status and `error` |
|---|---|---|---|
| 1 | `ApiJson.requireJsonUtf8` | media type is not `application/json`, or a charset other than UTF-8 | 415 `unsupported_media_type` |
| 2 | `ApiJson.parseObject` / `readBody` | empty body, more than 16 KiB (at most 16 KiB plus one byte are read), bad UTF-8, malformed JSON, trailing token, duplicate property, not an object | 400 `invalid_request` |
| 3 | `ApiJson.requireOnlyFields`, `requiredText`, `requiredLong`, `optionalText`, `optionalNonNegativeInt`, `WalletRules.valid*` | unknown field, missing `commandId` or `points`, wrong type (a string `"100"`), non-integral or out-of-long-range number, `commandId` or `reason` or member id not matching its pattern, `expectedVersion` not a non-negative integer that fits an int | 400 `invalid_request` |
| 4 | `WalletCommandHandler.handle` | `points` outside 1..1000000 | 422 `invalid_points` |
| 5 | handler, inside the attempt loop | `redeem` and the stream is empty | 404 `member_not_found` |
| 6 | handler, `events.findByCommand` | a stored event for `(member, commandId)`: same type and same points is a replay, otherwise | 200 replay with `Idempotent-Replay: true`; 409 `command_conflict` |
| 7 | handler | `expectedVersion` present and different from the loaded version (past or future) | 409 `version_conflict` (the message names the current version) |
| 8 | `WalletRules.decideRedeem` | `points` greater than the balance | 422 `insufficient_points` |
| 9 | `EventStore.append` | `Duplicate` (race lost on the command id), `Conflict` (race lost on the version) | replay or `command_conflict`; with `expectedVersion` 409 `version_conflict`, without it a retry |

Consequences worth knowing:

- The replay check (step 6) comes before the version check (step 7), so a retried command whose first attempt succeeded is answered as a replay even when the client's `expectedVersion` is now stale
  (`WalletCommandHandlerPlainTest.aReplayStillWorksWithAStaleExpectedVersionBecauseTheReplayCheckComesFirst`). The store applies the same order inside `append` (a `Duplicate` is answered before a `Conflict`), so a
  retried command is never reported as a conflict with its own first attempt.
- A replay answers the balance AT THE ORIGINAL VERSION, not today's balance: `replayOrConflict` calls `WalletQueryService.stateAsOf(member, existing.version())`, and the controller rebuilds the body from the
  stored event (version, id, points upcast from the stored payload). The replay is therefore byte-for-byte the first answer, even after later events. The as-of replay may start from a snapshot, so a corrupted
  snapshot could reach a replay answer (17 section 8 item 19).
- Without `expectedVersion` a conflict is retried by RELOADING and DECIDING AGAIN, never by re-appending the old decision: a redeem that raced another redeem is re-judged against the fresh balance, so the
  balance never goes negative (`aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative`). With `expectedVersion` the client's belief is stale by definition, so the conflict goes back to the client with no retry.
  The retry is bounded at `WalletCommandHandler.MAX_ATTEMPTS = 3` attempts IN TOTAL; under heavy contention a command without `expectedVersion` can still answer 409 and the client retries.
- The snapshot is asked for AFTER the durable append and any failure is swallowed (counted in `SnapshotService.failures`), so a broken snapshot store can never turn a stored command into a client error.

Worked example (ILLUSTRATIVE, the fixture; every value is the one the contract and scenarios assert, none observed): `M1` has no events. `earn` 100 `c-0001`: the loaded state is version 0 balance 0, no stored
event for `c-0001`, `decideEarn` gives `PointsEarned(100, "UNSPECIFIED")`, `append(M1, 0, ...)` stores position 1, `EV-000001`, version 1; the answer is 201
`{"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100}`. `redeem` 30 `c-0002`: loaded version 1 balance 100, `decideRedeem` gives `PointsRedeemed(30, ...)`,
`append(M1, 1, ...)` stores position 2, `EV-000002`, version 2; the answer is 201 with `"version":2`, `"type":"PointsRedeemed"`, `"points":30`, `"balance":70`. Sending `c-0001` with 100 again answers 200 with the
`EV-000001` body (balance 100, not 70) and the header `Idempotent-Replay: true`; sending `c-0001` with 200 answers 409 `command_conflict`; sending `expectedVersion` 1 on the next command answers 409
`version_conflict` because the stream is at version 2.

How the two stores keep the same promises (the handler's loop is storage-agnostic):

| Race | Memory store | PostgreSQL store |
|---|---|---|
| Two appends at the same version | one object lock (`synchronized (lock)`) makes check-then-append atomic; the loser sees the new version and gets `Conflict(actual)` | `pg_advisory_xact_lock(8008)` serialises appenders; the loser reads the new version inside its transaction and gets `Conflict`; the unique constraint `(member_id, version)` would reject it even without the lock |
| Same command id twice at once | the second append finds the command in the dedupe map and gets `Duplicate` | the second append finds the row after the lock and gets `Duplicate`; the unique constraint `(member_id, command_id)` is the backstop |
| Order of positions equals order of commits | one lock, `log.size() + 1` | the advisory lock: otherwise a projector polling `position > checkpoint` could skip an event whose transaction commits late |

---

## 8. The query paths: strong and eventually consistent

There are two read paths on purpose. One rebuilds state from the event log (strongly consistent, costs a replay); the other reads a pre-computed table that a projector fills later (cheap, stale by design,
and it says how stale).

| Request | Source | Consistency | Body (field order) | Failures (in the order the code checks them) |
|---|---|---|---|---|
| `GET /api/v1/members` | `EventStore.memberIds()` (every member with at least one event) | the log | `{"members":[...]}` sorted by numeric id, then text | none |
| `GET /api/v1/members/{id}/wallet` | `WalletQueryService.currentState`: snapshot (if usable) plus the tail events, or a full replay | STRONG (read-your-writes) | `memberId, balance, version` | 404 `member_not_found` (id does not match `^M[0-9]{1,6}$`, or no events) |
| `GET .../wallet?asOfVersion=N` | `WalletQueryService.stateAsOf(member, N)`: replay of the first N events (a snapshot only when its version is at most N) | STRONG, time travel | `memberId, balance, version` as of N | 400 `invalid_request` unless `N` matches `^[0-9]{1,18}$` (judged BEFORE the member lookup), 404 `member_not_found`, 404 `version_not_found` when N is above the current version; N = 0 gives balance 0, version 0 for an existing member |
| `GET .../balance` | `ReadModelStore.wallet` plus `EventStore.currentVersion` | EVENTUAL | `memberId, balance, asOfVersion, headVersion, stale` | 404 `member_not_found` |
| `GET .../history` | `ReadModelStore.history` plus `EventStore.currentVersion` | EVENTUAL | `memberId, asOfVersion, headVersion, stale, entries[version, eventId, type, points, reason, recordedAt, balanceAfter]` | 404 `member_not_found` |

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant QC as QueryController
    participant Q as WalletQueryService
    participant ES as EventStore
    participant SS as SnapshotStore
    participant RM as ReadModelStore
    C->>QC: GET /members/M1/wallet
    QC->>Q: exists(M1) then currentState(M1)
    Q->>ES: currentVersion(M1)
    Q->>SS: find(M1), used only when the snapshot version is between 1 and the head
    Q->>ES: loadStream(M1, snapshot version)
    Q-->>QC: WalletState (fold of the events, upcast on read)
    QC-->>C: 200 memberId, balance, version (never stale)
    C->>QC: GET /members/M1/wallet?asOfVersion=1
    QC->>ES: currentVersion(M1) to reject N above head with 404 version_not_found
    QC->>Q: stateAsOf(M1, 1)
    Q-->>QC: balance 100, version 1
    C->>QC: GET /members/M1/balance
    QC->>RM: wallet(M1) FIRST
    QC->>ES: currentVersion(M1) AFTER (the head only grows)
    QC-->>C: 200 balance, asOfVersion, headVersion, stale = asOfVersion below headVersion
```

Details that make the read side honest:

- `/balance` reads the projection first and the head afterwards, so `asOfVersion` can never exceed `headVersion` (the head only grows between the two reads). A member with events but nothing projected yet
  answers balance 0, `asOfVersion` 0, `stale` true. A member without events is 404 for every query (existence comes from the log, not from the read model).
- `/history` takes `asOfVersion` from the last row it returned, so the entries and the number describe the same state; `stale` is `asOfVersion < headVersion` as for `/balance`.
- A client that needs its own write uses `/wallet` or polls `/balance` until `stale` is false (the contract suites poll with a bound: 5 s, 25 ms steps). Reading `/balance` right after a write may show the old
  balance by design (17 section 8 item 18).
- The strong read is not free: its cost grows with the events since the last usable snapshot. The snapshot interval bounds that tail to fewer than `coinledger.snapshot.every` events when every snapshot
  save succeeded (PREDICTED reasoning, not measured; section 15).
- A snapshot is trusted by the version check only. `WalletQueryService.currentState` uses it when its version is between 1 and the head, so a snapshot with a wrong balance at a plausible version gives a wrong
  `/wallet` until reconciliation notices it (`aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay`; 17 section 8 items 10 and 19).
- The baseline answers the same shapes from one mutable row: `asOfVersion` equals `headVersion`, `stale` is always false, and `asOfVersion` on `/wallet` is 501 `not_supported` (after the 404 for an unknown member).

---

## 9. Event store, projector, read model and snapshot flow

```mermaid
flowchart TB
    subgraph WRITESIDE["Write side (synchronous, inside the request)"]
        CMD["command"] --> HANDLER["WalletCommandHandler: load, decide, append"]
        HANDLER -->|"append(member, expectedVersion, event)"| LOG[("events (source of truth): position, version, schemaVersion, payload, commandId")]
        HANDLER -->|"after the append: maybeSnapshot"| SNAP[("snapshots: member, version, balance (optimisation only)")]
    end
    subgraph READSIDE["Read side (asynchronous, pull based)"]
        WORKER["ProjectionWorker thread: if not paused, step(batch), then sleep poll-ms"] --> STEP["ProjectionService.step under ONE lock"]
        LABSTEP["POST /lab/projection/step (any mode, also while paused)"] --> STEP
        STEP -->|"readAfter(checkpoint, max)"| LOG
        STEP -->|"deliver each event in order"| DELIVER["deliver: duplicate, apply, or hold"]
        DELIVER -->|"append history row and set wallet row, ONE atomic step"| VIEW[("wallet_view and history_view: the read model")]
        STEP -->|"checkpoint = position of the last event delivered"| CKPT[("projector_checkpoint: wallet-projection")]
    end
    subgraph TRUTHCHECK["Proof and repair"]
        REC["GET /lab/reconcile: FULL replay of every stream versus read model versus snapshot"]
        REB["POST /lab/projection/rebuild: clear read model and checkpoint, replay the whole log"]
    end
    LOG --> REC
    VIEW --> REC
    SNAP --> REC
    REB -->|"clears"| VIEW
    REB -->|"resets"| CKPT
    REB -->|"replays"| LOG
    QSTRONG["GET /wallet: snapshot plus tail, or full replay"] --> LOG
    QSTRONG --> SNAP
    QWEAK["GET /balance, /history"] --> VIEW
    QWEAK --> LOG
```

The projector's delivery rule is per member and per version, which makes redelivery harmless (ADR-006, ADR-007):

```mermaid
flowchart TB
    START["deliver(event): lastVersion = readModel.lastVersion(member)"] --> Q1{"event.version at most lastVersion ?"}
    Q1 -->|"yes"| DUP["DUPLICATE_IGNORED (counter duplicatesIgnored)"]
    Q1 -->|"no"| Q2{"event.version == lastVersion + 1 ?"}
    Q2 -->|"yes"| APPLY["upcast, balanceAfter = previous projected balance plus or minus points, readModel.append, APPLIED (counter applied), then drainHeld(member)"]
    Q2 -->|"no: the version skips ahead"| Q3{"already held for this member and version ?"}
    Q3 -->|"yes"| DUP
    Q3 -->|"no"| HOLD["keep in the in-memory held map, HELD_OUT_OF_ORDER (counter outOfOrderHeld)"]
    APPLY --> DRAIN["drainHeld: drop held events at or below the new last version, apply the held event at lastVersion + 1 while one exists"]
```

How the pieces behave, as the code does it:

| Concern | Behaviour | Where |
|---|---|---|
| Pull, not push | the projector asks for "everything after my checkpoint"; nothing is pushed to it; the read model lags by up to `poll-ms` plus processing time (17 section 8 item 4) | `ProjectionService.step`, `ProjectionWorker.loop` |
| The projector never reads beyond what it was given | `balanceAfter` = the previous projected balance (the wallet row) plus or minus the event's points; it never replays the stream | `ProjectionService.applyLocked` |
| Atomic read-model write | `ReadModelStore.append` inserts the history row and sets the wallet row in one step; a second row for the same `(member, version)` is refused with `StoreException`, never overwritten: the primary key `(member_id, version)` is the last line of defence | memory: one lock and a duplicate check; jdbc: one transaction, `DuplicateKeyException` translated after the rollback |
| Checkpoint | stored under the name `wallet-projection`; set in a `finally` to the position of the last event delivered (so a failing event keeps the delivered prefix covered); `deliver` (inject) does NOT move it | `ProjectionService.step`, `CheckpointStore.WALLET_PROJECTION` |
| Injected events and the checkpoint | an injected event is applied or held but the checkpoint stays; a later `step` re-reads it and counts it as `DUPLICATE_IGNORED` (known; the tests and scenario S08-06 account for it) | `ProjectionService.deliver` |
| Held events | in memory only; after a restart they are re-read from the log through the checkpoint (correct for the poller, not for events that were only injected; a rebuild drops them because it re-reads everything) | `held` map (17 section 8 item 12) |
| Rebuild | under the projector lock: `readModel.clear()`, checkpoint 0, held cleared, replay in batches of `coinledger.projection.batch` by position, checkpoint set to the last position; counts one rebuild and increments `applied` per event, so `applied` is not a count of distinct events (item 20); while it runs readers of `/balance` see an empty read model (`stale` true) and the worker waits for the lock | `ProjectionService.rebuild` |
| One lock | `ReentrantLock` serialises `step`, `deliver`, `rebuild`, `status`, `reset` and `resetAll`; the lock order is projector lock, then a store's own lock; no store ever takes the projector lock, so there is no deadlock | `ProjectionService` |
| Pause is exact | `ProjectionWorker.pause()` sets the flag and then waits (at most 2000 ms) for the pass lock, so once it returns no pass runs and none can start; a write that follows the pause is never projected by a pass that had already checked the flag | `ProjectionWorker.passLock` |
| Failures are silent | a worker pass that throws is counted in `ProjectionWorker.failures` and swallowed (the loop polls again); the count is not exposed in the lab status (item 20). A poison event (an unreadable stored payload) therefore stops the checkpoint in front of it for every member until it is fixed or the read model is rebuilt; this is not a numbered defect, see the observations in [06 Code walkthrough](06-CODE-WALKTHROUGH.md) | `ProjectionWorker.runOnce` |
| Reset | `POST /lab/reset` pauses the worker, runs the four store resets and clears held events and counters inside ONE projector critical section, then resumes; it does not block concurrent commands (item 21) | `LabController.reset`, `ProjectionService.resetAll` |

A delayed projection, step by step (scenario S08-05, PREDICTED values, nothing executed):

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant L as Lab endpoints
    participant H as Command side
    participant W as ProjectionWorker
    participant RM as Read model
    C->>L: POST /lab/projection/pause
    Note over W: paused flag true, pause() waited for a running pass
    C->>H: POST earn M1 c-0001 100
    H-->>C: 201 version 1 balance 100
    C->>H: GET /wallet gives balance 100 version 1 (strong)
    C->>RM: GET /balance gives balance 0 asOfVersion 0 headVersion 1 stale true
    C->>L: GET /lab/projection/status gives lagEvents 1
    C->>L: POST /lab/projection/resume
    W->>RM: next pass: readAfter(0), deliver EV-000001, checkpoint 1
    C->>RM: GET /balance polled with a bound gives balance 100 asOfVersion 1 stale false
```

### Snapshots (ADR-009)

```mermaid
flowchart LR
    APPENDED["event appended: state after = state.apply(event)"] --> CHK{"snapshotEvery above 0 and version modulo snapshotEvery = 0 ?"}
    CHK -->|"no"| NOTHING["no snapshot"]
    CHK -->|"yes"| SAVE["SnapshotStore.save(member, version, balance): replaces the previous one. A failure is swallowed and counted"]
    LOAD["WalletQueryService.currentState / stateAsOf"] --> USE{"snapshot present and its version between 1 and the limit (head, or the requested version) ?"}
    USE -->|"yes"| TAIL["start from the snapshot, fold only the tail events"]
    USE -->|"no, missing, unreadable or implausible"| FULL["full replay from version 1"]
    TAKE["POST /lab/snapshot/take: SnapshotService.take"] --> FR["WalletQueryService.fullReplay (never through a snapshot)"] --> SAVE2["save at the current version, failures NOT swallowed"]
    RECON["GET /lab/reconcile"] --> CMP["compare the snapshot balance with the replay balance AT the snapshot version, and flag a version above the head"]
```

The automatic snapshot is built from the state the handler just computed, and that state may itself have started from a snapshot: a snapshot corrupted through the lab can therefore be copied forward at the
next interval until reconciliation (which always replays in full) or a delete notices it (17 section 8 item 19). The explicit `take` replays in full and so replaces a corrupted snapshot with a correct one.
Deleting every snapshot must not change any answer (`EventSourcingContract.takingAndDeletingSnapshotsChangesNoAnswer`, scenario S08-08); that is the operational definition of "an optimisation, never a source of truth".

### Reconciliation (ADR-008)

For every member that has events, in numeric order, `ReconciliationService.reconcile` reads the derived data BEFORE the stream (so, with a projector running concurrently, the projection can only be behind
the replay, never ahead, and a live system gives no false alarm), then replays the whole stream and compares:

| Check | Problem text (adds one entry and sets `ok` false) | Not a problem |
|---|---|---|
| projection at the head version but a different balance than the replay | "projection balance X differs from the replay balance Y at head version H" | a projection BEHIND the head: `lagging` true, `ok` unaffected |
| projection version above the head | "projection version P is ahead of the event store head H" | |
| history rows (up to the wallet row's version) do not add up to the wallet balance | "history rows add up to S but the projection balance is B" | rows above the wallet version (a concurrent pass) are ignored |
| snapshot balance differs from the replay balance at the snapshot's own version | "snapshot balance ... differs from the replay balance ... at snapshot version V" | |
| snapshot version above the head, or not checkable | "snapshot version V is greater than the head version H" | |
| the stream cannot be replayed (unknown event, bad payload) | "stream cannot be replayed at version V (ExceptionClass)" | the report still completes for the other members |

`consistent` is true when every member is `ok`. The cost is O(total events) per call, which is fine for a lab and wrong for load (17 section 8 item 13).

---

## 10. The two storage modes

The four ports are the seam. Everything above them (domain, handler, query service, projector, reconciliation, controllers) is identical in both modes and never learns which adapter runs; `config`
chooses with `coinledger.storage` and instantiates exactly one set (ADR-011).

```mermaid
flowchart TB
    PROP{"coinledger.storage"}
    PROP -->|"memory (default, also when absent)"| MW["MemoryWiring"]
    PROP -->|"jdbc"| JW["JdbcWiring"]
    PROP -->|"anything else"| REFUSE["StartupChecks refuses: coinledger.storage must be memory or jdbc"]
    MW --> M1["InMemoryEventStore(Clock)"]
    MW --> M2["InMemorySnapshotStore"]
    MW --> M3["InMemoryReadModelStore"]
    MW --> M4["InMemoryCheckpointStore"]
    JW --> POOL["HikariDataSource: URL, user, password from CL_DB_PASSWORD, max 10, connectionTimeout 3000 ms"]
    POOL --> CLIENT["JdbcClient + TransactionTemplate over the SAME pool"]
    CLIENT --> SCHEMA["JdbcSchema: coinledger-schema.sql, idempotent, once at startup"]
    SCHEMA --> J1["JdbcEventStore(JdbcClient, TransactionTemplate, Clock)"]
    SCHEMA --> J2["JdbcSnapshotStore(JdbcClient)"]
    SCHEMA --> J3["JdbcReadModelStore(JdbcClient, TransactionTemplate)"]
    SCHEMA --> J4["JdbcCheckpointStore(JdbcClient)"]
    M1 --> SERV["ServiceWiring: the same services on either set"]
    J1 --> SERV
```

| Aspect | `memory` | `jdbc` (PostgreSQL 16) |
|---|---|---|
| Event store atomicity | one `synchronized (lock)` over the whole store (log list, per-member streams, dedupe map, event-id map) | one transaction per append with `pg_advisory_xact_lock(8008)`; unique constraints as the backstop |
| Positions | `log.size() + 1`: no gaps, restart at 1 after `reset` | `nextval('event_position_seq')`: gaps possible when an insert fails after the value was taken (17 section 8 item 3); `reset` runs `setval('event_position_seq', 1, false)` |
| Dedupe index | `Map<member, Map<commandId, StoredEvent>>` | `UNIQUE (member_id, command_id)` |
| Version guard | stream length compared with `expectedVersion` | `SELECT COALESCE(MAX(version), 0)` compared with `expectedVersion`; `UNIQUE (member_id, version)` |
| Read model write | one lock; refuses a second `(member, version)` row with `StoreException` | one transaction: `INSERT` into `history_view` then upsert into `wallet_view`; primary key violation rolls both back and is reported as `StoreException` |
| Checkpoint and snapshots | maps behind a lock | upserts (`ON CONFLICT ... DO UPDATE`) in `projector_checkpoint` and `snapshots` |
| Durability | none: a restart empties everything | events, snapshots, read model and checkpoint survive a restart; the in-memory counters and held events of the new process start at zero (scenario S08-10 asserts `applied` 0 and `duplicatesIgnored` 0 after a restart) |
| Errors | no infrastructure failure possible | every Spring data or transaction exception becomes `StoreException` whose message holds only the operation, the exception class name and the five-character SQLSTATE, never the original message (it can carry SQL text or connection details); the web layer answers 500 `internal_error` |
| Startup | nothing to connect | the pool connects at creation, so an unreachable database refuses the start within about 3 s; `StartupChecks` also requires a non-empty `CL_DB_PASSWORD` and a loopback `coinledger.db.url` without credentials |
| Health | `UP` | `UP` (`management.health.db.enabled=false`: health does not depend on the database) |
| Tests that exercise it | every plain and Spring test (`EventSourcedBehaviourTest`, `EventSourcedContractTest`, the fakes) | 30 PostgreSQL-gated tests (`JdbcEventStoreAdapterTest` 11, `JdbcReadModelStoreAdapterTest` 7, `JdbcSnapshotAndCheckpointAdapterTest` 7, `EventSourcedJdbcBehaviourTest` 5), skipped without `CL_DB_PASSWORD` and an open 127.0.0.1:20805; scenario S08-10 |

What is NOT the same, and is documented rather than hidden: the lab `append-legacy` builds its `commandId` as `legacy-` plus the head position plus one, which differs from the real position when a gap
exists (memory matches exactly; 17 section 8 item 24); the jdbc runtime behaviour was only read, never executed (items 9 and 22); the contract suites run against the memory store, so PostgreSQL parity rests on the
gated tests and on S08-10.

---

## 11. PostgreSQL schema and constraints

The schema (`coinledger-schema.sql`, applied statement by statement by `JdbcSchema`, every statement `CREATE ... IF NOT EXISTS`) lives in the schema `coinledger`, owned by the role `coinledger_app` and selected
with the JDBC URL parameter `currentSchema=coinledger`. The event table is the source of truth; the other four tables are derived or bookkeeping and can be rebuilt from it or discarded.

```mermaid
erDiagram
    events {
        bigint position PK "from event_position_seq, gaps possible"
        text event_id UK "EV- plus six digits of the position"
        text member_id "aggregate id, not a foreign key"
        integer version "per member, contiguous from 1, CHECK at least 1"
        integer schema_version "CHECK at least 1, never rewritten"
        text type "PointsEarned or PointsRedeemed"
        text payload "raw JSON text"
        text command_id "client idempotency key"
        text recorded_at "UTC ISO-8601 seconds"
    }
    snapshots {
        text member_id PK
        integer version
        bigint balance
    }
    wallet_view {
        text member_id PK
        bigint balance
        integer last_version
    }
    history_view {
        text member_id PK "part of the primary key"
        integer version PK "part of the primary key"
        text event_id
        text type
        bigint points
        text reason
        text recorded_at
        bigint balance_after
    }
    projector_checkpoint {
        text name PK "wallet-projection"
        bigint position
    }
    events ||--o| snapshots : "derived, optional"
    events ||--o{ history_view : "projected, rebuildable"
    events ||--o| wallet_view : "projected, rebuildable"
    events ||--o| projector_checkpoint : "position reached"
```

The relationship lines are logical (a member's events produce the derived rows); there is NO foreign key between the tables, on purpose: the derived tables must be clearable, corruptible and rebuildable
without touching the log, which is exactly what `/lab/projection/corrupt`, `/lab/snapshot/corrupt` and `/lab/projection/rebuild` do.

| Object | Definition | What it guards or serves | Who relies on it |
|---|---|---|---|
| `event_position_seq` | `START WITH 1 INCREMENT BY 1` | the global order of events; `nextval` is taken inside the append transaction | `JdbcEventStore.appendInTransaction`; `reset` restarts it with `setval(..., false)` |
| `events` PK `position` | `bigint PRIMARY KEY` (not an identity column: the application takes the value) | uniqueness of a position; `readAfter(position)` and `recent` order and range scans | the projector's poll `WHERE position > :position ORDER BY position LIMIT :limit` |
| `events.event_id` | `text NOT NULL UNIQUE` | lab inject lookup by id | `findByEventId` |
| `events_member_version_key` | `UNIQUE (member_id, version)` | OPTIMISTIC CONCURRENCY, authoritative: two events at the same version of one stream cannot both exist | translated to `Conflict` after the rollback; also serves `loadStream` and `MAX(version)` |
| `events_member_command_key` | `UNIQUE (member_id, command_id)` | IDEMPOTENCY, authoritative: a command id is applied at most once per member; the same id on two members is two commands (17 section 8 item 14) | translated to `Duplicate`; also serves `findByCommand` |
| `CHECK (version >= 1)`, `CHECK (schema_version >= 1)` | on `events` | rejects a nonsensical row at the database (the application never produces one) | defence in depth (not in the brief; added by the schema author) |
| `snapshots` PK `member_id` | one row per member, replaced by upsert | at most one snapshot per member | `JdbcSnapshotStore.save` |
| `wallet_view` PK `member_id` | one wallet row per member | the projected balance and last version | `JdbcReadModelStore.append`, `lastVersion` |
| `history_view` PK `(member_id, version)` | one history row per member and version | the LAST LINE OF DEFENCE against a version being projected twice | a duplicate insert raises `DuplicateKeyException`, the transaction rolls back (the wallet row keeps its old value), `StoreException` is thrown |
| `projector_checkpoint` PK `name` | one row per projector name | resume after a restart without projecting an event twice | `JdbcCheckpointStore` |

The append transaction (ADR-012), as `JdbcEventStore.append` runs it:

```mermaid
sequenceDiagram
    autonumber
    participant H as WalletCommandHandler
    participant J as JdbcEventStore
    participant PG as PostgreSQL 16 (SIMULATED production database)
    H->>J: append(M1, expectedVersion, NewEvent)
    J->>PG: BEGIN (TransactionTemplate over the pool)
    J->>PG: SELECT pg_advisory_xact_lock(8008) (waits for any other appender)
    J->>PG: SELECT the event of (M1, commandId)
    alt a row exists
        PG-->>J: the stored event
        J-->>H: Duplicate(existing) after COMMIT
    else no row
        J->>PG: SELECT COALESCE(MAX(version), 0) FROM events WHERE member_id = M1
        alt actual differs from expectedVersion
            J-->>H: Conflict(actual) after COMMIT
        else equal
            J->>PG: SELECT nextval of event_position_seq
            J->>PG: INSERT INTO events (position, event_id, M1, actual + 1, schema_version, type, payload, command_id, recorded_at)
            PG-->>J: ok (a unique violation here would abort the transaction)
            J->>PG: COMMIT (the advisory lock is released with the transaction)
            J-->>H: Appended(stored)
        end
    end
    Note over J,PG: a DuplicateKeyException escapes the aborted transaction. Only OUTSIDE it does the store read again (findByCommand, currentVersion) and answers Duplicate or Conflict, or a StoreException when no read can explain the violation
```

Why the advisory lock when the constraints already decide every race? Because the projector polls `position > checkpoint`. Without serialisation, transaction A could take position 7 but commit after
transaction B took position 8 and committed; a projector that read position 8 and set its checkpoint to 8 would skip position 7 for ever. One lock for all appenders makes commit order equal position order. The price
is a throughput ceiling: all members share one writer at a time (17 section 8 item 3); the alternatives (a per-member lock key, an outbox with a monotonic commit marker, logical decoding) are the subject of
[21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) and Week 10. The unique constraints stay in force even if the lock were removed (the version race and the command race are still decided by the
database), which is what the gated tests `theUniqueConstraintOnMemberAndVersionIsTheLastLineOfDefence` and `concurrentAppendsAtTheSameVersionHaveExactlyOneWinnerAndTheRestConflict` set out to show.

Reading of the transaction semantics (ASSUMPTION, UNVERIFIED until C-14 and C-15 run): the code sets no isolation level, so the PostgreSQL default READ COMMITTED applies; after `pg_advisory_xact_lock` returns, the
following statements see the rows committed by the previous holder, which is what lets the in-transaction `MAX(version)` be trusted. The projector's poll and the strong read are plain reads outside any explicit
transaction.

Roles, schema creation and secrets (files: [compose.yaml](../compose.yaml), [db/init/10-roles-and-schemas.sh](../db/init/10-roles-and-schemas.sh)):

| Item | Fact |
|---|---|
| Container | Compose project `coinledger-w08`, service `db`, container `coinledger-w08-db`, image `postgres:16`, `127.0.0.1:20805:5432`, named volume `coinledger-w08-pgdata`, `mem_limit` 512m, TCP health check |
| Roles | `coinledger_admin` is the superuser created by the image (`POSTGRES_USER`) and used by the image and the init script only; `coinledger_app` is `LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE`, owns the one schema `coinledger`, and is the only other role allowed to connect (`REVOKE ALL ON DATABASE coinledger FROM PUBLIC`) |
| First start only | the init script runs once on an empty volume; it creates the role and the schema, with the application password read inside the container from `CL_DB_PASSWORD` (psql `\getenv`, never on a command line, statement logging switched off for that session) |
| Tables | created by the application at every start (`JdbcSchema`), not by the init script; the owner of the schema may create them |
| Secrets | both passwords are generated per lab by `scripts/db-up.sh` into `.run/` (mode 600) and handed over as `CL_DB_ADMIN_PASSWORD` and `CL_DB_PASSWORD` for the single command that needs them; Compose refuses to start without them (`:?`); no value appears in any document or file. Anyone who can run `docker inspect` on the container can read them: acceptable for a local lab, wrong for production (17 section 8 item 17) |
| Reset | `JdbcEventStore.reset` takes the advisory lock, then `TRUNCATE TABLE events, snapshots, history_view, wallet_view, projector_checkpoint` (history before wallet, the order `JdbcReadModelStore.append` touches them, so a running projector transaction cannot deadlock with it) and restarts the sequence |
| Index use | the unique constraints create the indexes that the queries use (`(member_id, version)` for `loadStream` and the version lookup, `(member_id, command_id)` for `findByCommand`, the primary key for `readAfter`); this is a reading of the DDL and the SQL text, not a query plan (ASSUMPTION) |

---

## 12. The CRUD baseline's architecture

```mermaid
flowchart LR
    CLIENT["HTTP client"] --> GF["LabGuardFilter + LabGuard"]
    GF --> LABC["LabController: reset, info, edit-transaction, consistency"]
    CLIENT --> LCTL["LedgerController: earn, redeem, members, wallet, balance, history"]
    LCTL --> AJ["web.ApiJson (own copy: strict reading, ordered writing)"]
    LCTL --> SVC["LedgerService: order of checks, receipt"]
    LABC --> SVC
    SVC --> REPO["LedgerRepository: ConcurrentHashMap of member to MemberAccount, global TX counter"]
    REPO --> ACC["MemberAccount: ONE mutable balance, ONE mutable list of TransactionRecord (mutable points)"]
    SVC -->|"synchronized (account) around every read and write"| ACC
    LCTL -.->|"failures"| EH["web.ApiExceptionHandler (LedgerException carries status and code)"]
```

The baseline is a four-layer CRUD application with no events, no read model, no projector, no snapshot and no schema. It re-implements the shared HTTP contract with its own `ApiJson`, `LabGuard`,
`LabGuardFilter` and `ApiExceptionHandler` (two independent builds, no shared main code: duplication is the price of independence, and the shared contract suite is what keeps the two in step). Its flaws are
pinned by `CrudFlawTest` (10 tests) and must never be "fixed", because they are what the comparison is for (brief section 5, 17 section 8 item 2):

| # | Flaw | Where it lives | Pinned by (`CrudFlawTest`) | What the event-sourced app does instead |
|---|---|---|---|---|
| 1 | No idempotency: `commandId` is validated and ignored; the same command twice earns twice; `Idempotent-Replay` never appears | `LedgerService.earn` / `redeem` ignore the parameter | `flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays`, `flaw1TheSameCommandIdWithOtherPointsIsNotAConflictEither` | 200 replay of the first answer, or 409 `command_conflict` |
| 2 | No version check: `expectedVersion` is validated and ignored; a stale or future value is accepted | the same methods | `flaw2AStaleOrFutureExpectedVersionIsAccepted` | 409 `version_conflict` naming the current version |
| 3 | Mutable history: `POST /lab/edit-transaction` rewrites a row's points and leaves the balance alone; `GET /lab/consistency` exposes the drift but nothing can say which side is right | `MemberAccount.transactions()` returns the live list; `TransactionRecord.setPoints` | `flaw3AnEditedHistoryRowLeavesTheBalanceAloneAndTheConsistencyCheckFlagsTheDrift`, `flaw3TheLabEditRefusesUnknownMembersVersionsAndPoints` | immutable events; reconcile finds a bad derived value, rebuild heals it from the truth |
| 4 | No time travel: only the present is stored; `asOfVersion` is 501 `not_supported` (after 404 for an unknown member) | `LedgerController.wallet` | `flaw4TimeTravelIsNotSupported` | replay of the first N events |
| 5 | The balance is updated in place (`balance = balance + points`) under a per-member `synchronized (account)` block: in memory there is NO lost update, the weakness is the missing history and idempotency, not a data race. A database CRUD ledger without a lock or a version column WOULD lose updates | `LedgerService.append` | `flaw5TheBalanceIsUpdatedInPlaceSoThereIsNoProjectionAndNothingIsEverStale`, `flaw5ParallelEarnsLoseNoUpdateInMemoryBecauseOfTheLockNotBecauseOfTheDesign` | optimistic concurrency by version, authoritative in the database constraints |

The baseline's lab is smaller on purpose: `reset`, `info`, `edit-transaction`, `consistency`; every other `/lab/**` path (events, projection, snapshot, append-legacy, reconcile) is unmapped and answers 404
`not_found` (`theEventSourcingLabEndpointsDoNotExistInTheBaseline`). Its `/lab/info` answers `projectionMode` `none`, `snapshotEvery` 0, `schemaVersion` 0. Transaction ids are `TX-` plus six digits from a global counter
(the shared contract pattern is `^(EV|TX)-[0-9]{6}$`). `StartupChecks` is an `InitializingBean` here (the only rule is `server.address`); the event-sourced app needs a `BeanFactoryPostProcessor` because it has
wiring whose failure could hide the refusal. The baseline is simpler than the event-sourced app for the same contract by a wide margin in code (the main sources are 14 files and about 1.8 thousand lines including Javadoc
against 64 files and about 5.8 thousand lines for the event-sourced app, a hand count with `wc -l` of the main folders including resources, ESTIMATE; scenario S08-11 prints the numbers it reads), and that is part of
the honest answer to "when not to use event sourcing" (section 15, ADR-016).

---

## 13. Trust boundaries and the lab guard

The system holds fictional data and one secret (the generated database password, only in jdbc mode). The boundaries below are about what can reach the lab (which can reset state, corrupt derived data and append
rows) and what the application trusts. Authentication does not exist (17 section 8 item 5): the guard raises the bar against browser-borne attacks, it is not authentication, and any local process can write events.

```mermaid
flowchart TB
    NET["Network peer (another machine)"]
    PAGE["Web page in the user's browser (cross-origin POST, DNS rebinding)"]
    PROC["Another local process or user"]
    CURL["Learner with curl, scripts, scenarios"]
    subgraph LOOP["Loopback boundary: server.address=127.0.0.1, StartupChecks refuses anything else"]
        subgraph APP["event-sourced app :20801 (the CRUD baseline :20802 follows the same rules)"]
            API["/api/v1/** and /actuator/health: strict JSON, 16 KiB body cap, no authentication, SIMULATED data"]
            FILTER["LabGuardFilter on /lab/**: 1 flag off gives 404, 2 Host must be 127.0.0.1:port or localhost:port else 403 forbidden_host, 3 POST needs X-CoinLedger-Lab: 1 else 400 lab_header_required"]
            LAB["LabController (a bean only when coinledger.lab.enabled=true)"]
            POOL["HikariCP pool (jdbc mode only): URL loopback only, no credentials in the URL, password from CL_DB_PASSWORD"]
        end
        subgraph DBB["Database boundary (SIMULATED production database)"]
            PG[("PostgreSQL 16 :20805, role coinledger_app (not a superuser), one schema")]
        end
    end
    ENV["Environment variable CL_DB_PASSWORD for the JVM, set by scripts/start.sh from .run/db-password (mode 600)"]
    NET -.->|"no route: the socket is bound to 127.0.0.1, and the container port is published on 127.0.0.1 only"| APP
    PAGE -->|"a simple POST lacks the custom header, a custom header forces a preflight that nothing answers, a foreign Host is refused"| FILTER
    PROC -->|"can connect: residual risk, no authentication"| API
    CURL --> API
    CURL --> FILTER
    FILTER --> LAB
    ENV --> POOL
    POOL --> PG
```

The guard's order is part of the contract (`LabGuard.check`, applied by `LabGuardFilter` before any controller runs): select lab paths, flag, Host, header, controller.

```mermaid
flowchart LR
    REQ["request"] --> SEL{"LabGuard.isLabPath(raw URI) ?"}
    SEL -->|"no"| NORMAL["normal API handling"]
    SEL -->|"yes"| FLAG{"coinledger.lab.enabled ?"}
    FLAG -->|"false"| R404["404 not_found for EVERY method and every /lab/** path, also unknown ones"]
    FLAG -->|"true"| HOST{"Host = 127.0.0.1:PORT or localhost:PORT ? (PORT is the connection's own port)"}
    HOST -->|"no"| R403["403 forbidden_host"]
    HOST -->|"yes"| METH{"method is POST ?"}
    METH -->|"no (GET)"| CTRL["LabController"]
    METH -->|"yes"| HDR{"X-CoinLedger-Lab = 1 ?"}
    HDR -->|"no"| R400["400 lab_header_required"]
    HDR -->|"yes"| CTRL
```

| Threat or abuse case | Control (class) | Order of the checks | Residual risk |
|---|---|---|---|
| Reaching the app from another machine | `StartupChecks` refuses any `server.address` other than `127.0.0.1` (a missing value too, which would bind every interface); the database port is published on `127.0.0.1` only | before any bean exists (`BeanFactoryPostProcessor`) | another local process or user can still connect (item 5) |
| Discovering that a lab exists | flag off: `LabGuardFilter` answers 404 `not_found` for every method and every path under `/lab`, before the guard | flag, then Host, then header | none for the flag-off default; an unusual flag value such as `yes` leaves the controller absent but the guard passing, so every lab path answers 404 (item 26) |
| Cross-origin simple POST to `/lab/reset` (a page the user visits) | `X-CoinLedger-Lab: 1` on every lab POST (400 `lab_header_required`); a custom header forces a CORS preflight and no CORS configuration exists anywhere | Host first, then header | a page that sets the header needs a preflight to succeed, which nothing answers |
| DNS rebinding to the lab | `Host` must equal `127.0.0.1:<port>` (exact) or `localhost:<port>` (case-insensitive), where the port is the connection's own port (`getLocalPort`), never a header value; otherwise 403 | before the header check | the Host check covers `/lab/**` ONLY: a rebinding page could read and write fictional wallets through `/api/v1/**`; no authentication (item 5) |
| A disguised lab path (`/lab;x=y`, percent-encoded letters, `//lab`, `/./lab`, `/a/../lab`, other letter case) | `LabGuard.isLabPath` normalises the way a router might, errs toward matching, and counts an undecodable URI as a lab path | at filter selection | the behaviour of Tomcat 11's own normalisation is UNVERIFIED |
| Hostile request body | strict reading: media type first, 16 KiB cap (read as limit plus one byte), strict UTF-8, duplicate property and trailing token refused, only the known fields, ids and reason matching their patterns, `points` and `expectedVersion` integral; `points` 1..1000000 | 415, then 400, then the business checks | no rate limit |
| Hostile or damaged stored event | `EventSerde.toDomain` refuses an unknown type, a schema outside 1..2, a payload that does not match its schema, points out of range | on every read of the row | a poison row makes the member's strong reads and commands fail with 500 and stops the projector's checkpoint in front of it (section 14) |
| Information leak in an error | one handler (`ApiExceptionHandler`) writes the three-field body; any unexpected exception is `500 internal_error` with a generic message, details only in the server log; `JdbcSupport` builds `StoreException` messages from the operation, the exception class and the SQLSTATE only | at the handler | the server log carries the exception (and so the stack) for 500s; a log is not a secret store |
| The database password | environment variable only (`coinledger.db.password=${CL_DB_PASSWORD:}`), `CoinLedgerProperties.Db.toString()` prints `password=<hidden>`, `StartupChecks` messages name the variable and never a value, no password on a command line, in a URL, a log or a document; the JDBC URL may not carry credentials | at startup | `docker inspect` shows the container's environment (item 17); a process that can read the JVM's environment can read it |
| The lab can destroy the ledger | `/lab/reset` truncates every table in jdbc mode; it is behind the flag, the Host rule and the header; the database-gated tests also empty the tables of the schema `coinledger` | guard order above | do not run the gated tests or a lab reset against a database whose data you care about |
| Unbounded growth | `/lab/events` shows at most the last 1000 events; the events table is append-only with no retention window and the dedupe key is kept for ever (item 14) | n/a | not a load-tested bound |
| Right to erasure | events are immutable and never deleted; a deletion request cannot be met by deleting rows; crypto-shredding or a redaction event is NOT built (item 6) | n/a | no compliance outcome is claimed: the design makes a complete, ordered history possible, it does not make it compliant |
| Secrets in code, config, logs, tests or examples | none; property files and scripts carry no credential; the fake password marker in `StartupChecksPlainTest` is a per-run random value that never leaves the file | n/a | none introduced |

`StartupChecks` refusals of the event-sourced app, in the order the code evaluates them (the first violation throws `IllegalStateException`; Boot exits non-zero; the message names the property and never a value):
(1) `coinledger.storage` not `memory` or `jdbc`; (2) `coinledger.projection.mode` not `auto` or `manual`; (3) `coinledger.projection.poll-ms` not a plain decimal integer in 10..5000; (4) `coinledger.projection.batch`
not in 1..1000; (5) `coinledger.snapshot.every` not in 0..1000; (6) `server.address` not exactly `127.0.0.1`; (7) only in jdbc mode: an empty or blank database password (the message names `CL_DB_PASSWORD`);
(8) only in jdbc mode: a URL that is not `jdbc:postgresql://127.0.0.1:<port>/<db>[?...]` or `jdbc:postgresql://localhost:<port>/<db>[?...]` (a port 1..65535, a simple database name, no user info, no fragment, no `user` or
`password` query parameter, no comma-separated multi-host form). The CRUD baseline has the single rule (6). Details and the full threat model: [12 Security](12-SECURITY.md) and [07 Configuration](07-CONFIGURATION.md); the decision is ADR-014.

---

## 14. Failure modes

| # | Failure | What the code does | What the client or operator sees | Recovery | Related |
|---|---|---|---|---|---|
| 1 | Two commands for the same member race, no `expectedVersion` | the loser gets `Conflict`, reloads and decides again, up to 3 attempts in total | 201 on a later attempt, or 409 `version_conflict` after the third conflict | the client retries | ADR-003 |
| 2 | Client acts on a stale belief (`expectedVersion` differs from the stream) | no retry: 409 naming the current version, nothing stored | 409 `version_conflict` | re-read `/wallet`, decide, resend with the new version | ADR-003 |
| 3 | The same command is sent twice (a timeout and a retry) | lookup by `(member, commandId)` before the append; `Duplicate` from the store covers the race | 200 plus `Idempotent-Replay: true`, the first body, one event | none needed | ADR-004 |
| 4 | The same command id is reused for a different command | same lookup, type or points differ | 409 `command_conflict` | use a new command id | ADR-004 |
| 5 | The projector is paused, slow or stopped | events keep being appended; the read model does not move | `/balance` and `/history` answer `stale` true with `lagEvents` above 0 in the lab status; `/wallet` stays correct | resume, or `POST /lab/projection/step`; the worker catches up from the checkpoint | ADR-005, ADR-006 |
| 6 | An event is delivered twice, or version 3 arrives before version 2 | per member and version: at or below the last projected version is ignored (counted), a gap is held in memory and applied when its predecessors arrive; the read-model primary key refuses a second row | counters `duplicatesIgnored` and `outOfOrderHeld` in the lab status; the read model equals the replay | none needed | ADR-007 |
| 7 | The read model is wrong (a bug, a hand edit, `/lab/projection/corrupt`) | nothing detects it on a normal read; `/lab/reconcile` replays every stream and flags the member | `consistent` false with a problem text per member | `POST /lab/projection/rebuild` (clear, replay, checkpoint) | ADR-008 |
| 8 | A snapshot is wrong (`/lab/snapshot/corrupt`) | trusted by the version check only; a plausible version with a wrong balance gives a wrong `/wallet` and can be copied forward at the next interval | reconcile flags it | delete it (`/lab/snapshot/delete`) or `take` a new one (full replay) | ADR-009; items 10, 19 |
| 9 | A snapshot cannot be saved | `maybeSnapshot` swallows and counts the failure after the durable append | the command still answers 201 | none: the next interval tries again | ADR-009 |
| 10 | A snapshot cannot be read | `WalletQueryService` ignores it and replays the stream | slower, correct | none | ADR-009 |
| 11 | A stored event cannot be read (unknown type, schema above 2, bad payload) | `UnknownEventException` from the replay: a command or strong read for that member answers 500 `internal_error`; the projector pass fails, is counted and swallowed, and the checkpoint stays in front of the row for every member; reconcile reports it for that member only | 500 on that member, `stale` true for everyone behind the poison row | fix or remove the row (a manual operation, not built), then rebuild | ADR-010; item 20 |
| 12 | The database is unreachable or a statement fails (jdbc) | `StoreException` with operation, class and SQLSTATE only; the web layer answers 500; the pool waits at most 3000 ms for a connection; health stays `UP` (the database health indicator is off); at startup the pool refuses the start | 500 `internal_error`, nothing about the cause in the body | restore the database; the app needs no restart if the pool recovers (UNVERIFIED) | items 9, 22 |
| 13 | A concurrent appender stalls while holding the advisory lock | the other appenders wait on `pg_advisory_xact_lock`; the code sets no lock or statement timeout, and the pool's 3000 ms bounds obtaining a connection, not waiting for the lock (a reading of the code, UNVERIFIED) | requests hang | terminate the holder in the database; add a lock timeout (not built) | item 3 |
| 14 | The application restarts | memory mode: everything is gone. Jdbc mode: events, read model, snapshots and checkpoint survive; held events and counters are lost and the held events are re-read through the checkpoint | S08-10 asserts that nothing is projected twice and that the history has no duplicate | none | items 12, 22 |
| 15 | A lab reset races a command | the reset is one projector critical section but does not block commands; a command may land on either side of it | one command may disappear or survive unpredictably | one operator at a time | item 21 |
| 16 | A rebuild runs while traffic continues | the projector lock is held; the read model is empty at the start and fills in position order | `/balance` shows `stale` true and a growing balance until the rebuild ends | wait | ADR-008; item 12 |
| 17 | The poll thread ends | `runOnce` catches `RuntimeException` and the loop survives; an `Error` is not caught (a reading of the code: the thread would end silently) | the read model stops moving; `stale` true | restart the application | item 20 |
| 18 | A stream has a gap in its versions | `WalletQueryService.replayFrom` throws `StoreException` ("not contiguous") instead of folding a wrong balance | 500 `internal_error` | investigate the store | ADR-002 |
| 19 | A unique violation that no read can explain | `StoreException` | 500 | investigate | ADR-012 |
| 20 | The lab flag has an unusual value | the controller bean is absent, the guard filter reads the flag through the Boolean binder | every `/lab/**` path answers 404 | use exactly `true` or `false` | item 26 |

---

## 15. Scaling direction (PREDICTED) and honest trade-offs

Nothing below was measured. Each row is a PREDICTED direction with the reasoning that produces it and the condition under which it would be wrong. The lesson of this week is structural, not a benchmark: the
write side is a single-stream append (one writer per member wins a version), and the read side scales separately and lags. It builds on Week 07 (the in-process event bus and idempotent consumers; see the
[Week 07 README](../../week-07/README.md)); the step that turns a stored event into a published one (the transactional outbox and the saga) is Week 10 and brokers are Week 11, none of which is built here.
The two apps are NOT compared on throughput or latency anywhere in this project.

| Prediction (PREDICTED, nothing executed) | Reasoning | Would be wrong if |
|---|---|---|
| Per command, the event-sourced app does MORE work than the CRUD baseline: load state (a replay of the tail, or of the whole stream), an event append, a snapshot save every N events, and later an asynchronous projection of the same event; the baseline does one in-place update under a lock | the code paths in sections 7 and 9 against `LedgerService.append` | the JVM, the lock or HTTP parsing dominates so strongly that the extra steps vanish in the noise at this size (then the direction holds but is invisible), or the measured baseline has a hidden cost the reading missed |
| A command for a member whose stream has no usable snapshot costs time proportional to the length of that stream; with snapshots it is bounded by fewer than `coinledger.snapshot.every` tail events plus one snapshot read | `WalletQueryService.currentState` replays from the snapshot version | snapshots keep failing to save (the failure is swallowed, so the tail grows silently), or every member's stream stays shorter than the interval |
| Two commands for DIFFERENT members do not conflict logically; two commands for the SAME member contend, and a hot member produces `Conflict` outcomes, retries and eventually 409 after 3 attempts | the version guard is per stream | the workload is spread over so many members that no stream sees two concurrent writers (then retries never happen) |
| In jdbc mode every append, whatever the member, passes through one advisory lock, so append throughput is bounded by a single serial section (lookup, version read, sequence, insert, commit) | `pg_advisory_xact_lock(8008)` | the serial section is so short compared with the HTTP and JVM overhead that the lock is never the bottleneck at the sizes this lab reaches; at larger sizes the direction would still hold |
| The read model lags the log by up to the poll interval plus processing time (about 100 ms plus a batch at the defaults when idle) and the lag grows when the projector is paused, slow, or behind a large backlog | pull loop with `poll-ms` default 100 and `batch` default 100 | a very small `poll-ms` with an idle log (the lag is then the processing time only), or a backlog larger than `batch` per pass (the lag grows by whole passes) |
| Reads scale separately from writes: the read model could be served from a replica or a different store without touching the command path, at the price of the lag above | the read side shares only the log and the checkpoint; the controllers read through `ReadModelStore` | a client needs read-your-writes on every read (then it must use `/wallet`, which replays, and the read side buys nothing) |
| Rebuild time and reconciliation time grow linearly with the total number of events; rebuild pauses projection (the lock is held) | `ProjectionService.rebuild` replays the whole log in batches; `ReconciliationService` replays every stream in full | the log is partitioned or the replay is parallelised (neither is built) |
| The event table grows without bound (no retention, no archival); the dedupe key is kept for ever | append-only design (17 section 8 items 6 and 14) | an archival or compaction policy is added later (it would have to respect the idempotency window and the right to erasure) |

Measurement table (BLANK: to be filled only by a run on the Mac; every cell is empty on purpose, and no value may be written here without the run that produced it):

| Metric | Conditions to record | Memory store | PostgreSQL store | CRUD baseline |
|---|---|---|---|---|
| Latency of one `earn` (client side) | JVM heap, request count, concurrency 1 | | | |
| Latency of one `earn` under 12 parallel redeems of one member | same | | | |
| Share of commands that ended in 409 `version_conflict` | members, concurrency, attempts | | | not applicable |
| Projection lag (command answered until `/balance` not stale) | `poll-ms`, `batch`, idle versus backlog | | | not applicable |
| Strong read `/wallet` after 4, 5, 100 and 1000 events | snapshot interval 5 versus 0 | | | not applicable |
| `rebuild` of 1000 and 10000 events | batch size | | | not applicable |
| `reconcile` of 10 members of 1000 events | | | | not applicable |
| Appends per second in jdbc mode with 1, 4 and 16 writers on different members | the advisory lock | not applicable | | not applicable |

Evolution path, in order of the pressure that would trigger each step (direction only; see [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md), [19 Capacity planning](19-CAPACITY-PLANNING.md) and
[CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md)): (1) a snapshot interval tuned to the stream lengths seen; (2) a lock key per member (or per partition) instead of one global key, which needs another way to
keep commit order equal to position order for the poller; (3) a transactional outbox or change data capture so that a stored event is published without a poll (Week 10), and a broker for fan-out (Week 11);
(4) a read model in its own store, rebuilt from the log; (5) archival of old streams behind a snapshot; (6) crypto-shredding or redaction events if erasure becomes a requirement (not built).

### Honest trade-offs and when this design is the wrong choice

| Choice | What it buys | What it costs | When it is the wrong choice |
|---|---|---|---|
| Events as the source of truth | complete, ordered history; time travel; any derived view can be rebuilt; reconciliation has something to prove against | much more structure than a CRUD ledger for the same contract (64 main files against 14, ESTIMATE, item 1); every read of state is a fold | a small domain with no need for history, audit or the past: a CRUD table with a version column is cheaper (ADR-016) |
| Optimistic concurrency with `expectedVersion` and a bounded retry | no lock held across a client's think time; a stale writer is told | clients must handle 409; heavy contention on one member still answers 409 after 3 attempts | a workload where one hot aggregate takes most writes: partition the aggregate differently or serialise the writes |
| CQRS with an asynchronous read model | reads scale and fail separately; a derived view can be rebuilt | eventual consistency visible to clients (`stale`), a projector to operate, a checkpoint, duplicate and ordering handling | when every read must see the latest write: use the strong read, or do not split |
| Pull-based projector with a checkpoint | simple, restartable, no broker | polling lag, a silent failure mode (item 20), a poison event blocks the checkpoint | when events must reach consumers in milliseconds or must not be polled: outbox or change data capture (Week 10) |
| Snapshots every N events | bounds the replay tail | one more thing that can be wrong (items 10, 19); a save that fails silently | streams that stay short: snapshots only add risk |
| Upcast on read | old rows are never rewritten; history is byte-for-byte stable | every reader pays the conversion; only one step is built and tested (item 11) | a breaking change that needs a new event type, or a consumer that cannot upcast: a new type and a downcast (not built) |
| One advisory lock for every append | commit order equals position order, so a polling projector cannot skip an event | a global serial section (item 3) | high write volume across many members: another ordering mechanism |
| Memory and PostgreSQL adapters behind ports | the mechanism is shown without a database, and the constraints are shown with one | two implementations to keep in step (item 22, only gated tests and S08-10 cover jdbc) | when only one store will ever exist: the port is cheap, the second adapter is overhead |
| No authentication, loopback lab | a runnable lab with no credential to manage | any local process can write events (item 5) | any deployment beyond a developer machine |

Criteria used for the word "better" anywhere in this week's documents: what the system can answer (the past, a duplicate, a stale writer, whether history equals balance), whether a repair path exists
(a rebuild from the log, against a guess in the baseline), and a stated cost. Where a criterion is not measured the direction is PREDICTED and the measurement table is blank.

---

## 16. Where each architecture question is answered

| Question | Where |
|---|---|
| Why a CRUD baseline next to the event-sourced ledger | [ADR-001](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md), section 12 |
| Why events are the truth and what the aggregate version is | [ADR-002](adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), section 6 |
| Optimistic concurrency, `expectedVersion`, bounded retry | [ADR-003](adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), section 7 |
| Idempotent commands | [ADR-004](adr/ADR-004-idempotent-commands-by-command-id.md), section 7 |
| CQRS and the staleness contract | [ADR-005](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), section 8 |
| The pull-based projector and its checkpoint | [ADR-006](adr/ADR-006-pull-based-projector-with-checkpoint.md), section 9 |
| Duplicate and out-of-order events | [ADR-007](adr/ADR-007-duplicate-and-out-of-order-events-at-the-projector.md), section 9 |
| Rebuild and reconciliation | [ADR-008](adr/ADR-008-projection-rebuild-and-reconciliation.md), section 9 |
| Snapshots | [ADR-009](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), section 9 |
| Event schema evolution | [ADR-010](adr/ADR-010-event-schema-evolution-with-upcasters.md), section 6 |
| Ports and the two adapters | [ADR-011](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md), section 10 |
| PostgreSQL constraints and serialised appends | [ADR-012](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), section 11 |
| Time travel | [ADR-013](adr/ADR-013-time-travel-queries-as-of-version.md), section 8 |
| The lab guard | [ADR-014](adr/ADR-014-lab-guard-host-header-and-custom-header.md), section 13 |
| Testing event-sourced code | [ADR-015](adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md), [10 Testing](10-TESTING.md) |
| When NOT to use event sourcing | [ADR-016](adr/ADR-016-when-not-to-use-event-sourcing.md), section 15 |
| Which class implements which pattern, and the request traces | [06 Code walkthrough](06-CODE-WALKTHROUGH.md) |
| The executable form of each behaviour | [09 Scenarios](09-SCENARIOS.md), [10 Testing](10-TESTING.md) |
| Every property and environment variable | [07 Configuration](07-CONFIGURATION.md) |
| Threat model and secrets | [12 Security](12-SECURITY.md) |
| Cloud equivalents (managed event store, stream, outbox) | [14 Cloud mapping](14-CLOUD-MAPPING.md), [CLOUD_EQUIVALENCE](../../00-foundation/CLOUD_EQUIVALENCE.md) |
| Sizing and the serial-append ceiling | [19 Capacity planning](19-CAPACITY-PLANNING.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) |
| Failure stories and root causes | [20 Incidents and RCA](20-INCIDENTS-AND-RCA.md) |
| What to do next (outbox, partitioned locks, erasure) | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md), [22 Decision defense](22-DECISION-DEFENSE.md), [ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [TECHNOLOGY_DECISION_MATRIX](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) |
| What was verified and what was not (check IDs, all 41 known defects) | [17 Verification](17-VERIFICATION.md) |

Source files named in this document, for orientation: [WalletCommandHandler](../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletCommandHandler.java),
[WalletQueryService](../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletQueryService.java),
[ProjectionService](../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java),
[ProjectionWorker](../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionWorker.java),
[EventSerde](../apps/eventsourced/src/main/java/com/senior/coinledger/application/EventSerde.java),
[EventStore](../apps/eventsourced/src/main/java/com/senior/coinledger/application/port/EventStore.java),
[JdbcEventStore](../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcEventStore.java),
[InMemoryEventStore](../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryEventStore.java),
[coinledger-schema.sql](../apps/eventsourced/src/main/resources/coinledger-schema.sql),
[LabGuard](../apps/eventsourced/src/main/java/com/senior/coinledger/web/LabGuard.java),
[StartupChecks](../apps/eventsourced/src/main/java/com/senior/coinledger/config/StartupChecks.java),
[DependencyRulePlainTest](../apps/eventsourced/src/test/java/com/senior/coinledger/architecture/DependencyRulePlainTest.java),
[LedgerService (CRUD)](../apps/crud/src/main/java/com/senior/coinledger/crud/LedgerService.java),
[LedgerContract](../contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java),
[EventSourcingContract](../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java).
