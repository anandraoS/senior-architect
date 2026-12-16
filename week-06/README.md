> **Shared local PostgreSQL 16** — Use `bash scripts/db-up.sh`. Week 02 hosts `phonerush` at `127.0.0.1:20202`.
> Each week uses its own schemas and login. Start Week 02 first when using sparse clones on a new machine.
> Older standalone database ports and volume instructions below are superseded. Stop the shared server only after all apps stop.
> Weeks 02 and 03 reset only their own PostgreSQL schemas. Week 03 MongoDB data is retained.
> JDBC tests in Weeks 06 and 08 can erase their own lab data.

# Week 06 - PocketBank Architecture Lab: one transfer, four architectures (layered, clean, hexagonal, onion)

Verified locally on Apple Silicon with Java 21 and PostgreSQL 16. All 689 tests passed with `bash scripts/test.sh all --with-db`, with no skips. All 12 lab scenarios passed, including the offline test scenario, which skipped 98 database-backed tests as expected. Some sections retain the original predictions and estimates.

Part of the Senior Architect Masterclass. Repository-wide files live in `../00-foundation/` ([README](../00-foundation/README.md), [ROADMAP](../00-foundation/ROADMAP.md), [PROGRESS](../00-foundation/PROGRESS.md), [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md),
[CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md), [CLOUD_EQUIVALENCE](../00-foundation/CLOUD_EQUIVALENCE.md), [ARCHITECTURE_CATALOG](../00-foundation/ARCHITECTURE_CATALOG.md), [TECHNOLOGY_DECISION_MATRIX](../00-foundation/TECHNOLOGY_DECISION_MATRIX.md),
[repository SCENARIO_COVERAGE](../00-foundation/SCENARIO_COVERAGE.md)). The Week 06 scenario map is [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md). The design contract of this week is [GENERATION_BRIEF.md](GENERATION_BRIEF.md).

## 1. What this lab is

PocketBank Architecture Lab implements ONE business use case, an account-to-account money transfer, four times. The four implementations are four independent Spring Boot applications (layered, clean, hexagonal, onion), each with its own Maven build, its own jar and its own port,
all behind ONE identical HTTP contract and ONE shared black-box contract test suite. The lesson is the comparison of **coupling, testability and transaction placement** (and, honestly, of complexity). It is not a throughput contest: the four variants use the same lock order and the same SQL shape, and this project makes no claim that one of them is faster.
Every account, holder and amount is invented and simulated; no secret is stored in any file.

The business story (fictional): Asha Rao (`ACC-A`) transfers INR 100.00 to Bala Iyer (`ACC-B`). Each account starts with INR 1,000.00. After the transfer the balances are INR 900.00 and INR 1,100.00; the bank total stays INR 2,000.00. A failure injected in the middle of a transfer must leave both balances unchanged (rollback).
Money is a `long` in minor units (1 INR = 100 minor units), currency constant `INR`: `ACC-A` 100000, `ACC-B` 100000, standard transfer 10000, result 90000 and 110000, total 200000 ([ADR-002](docs/adr/ADR-002-money-as-long-minor-units-inr-only.md)).

What each architecture is about, in one line each (the reasoning is in [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md) and [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md)):

| Variant | Port | Persistence | Idea | Where the transaction lives (the exact `transactionPlacement` text of `GET /lab/info`) |
|---|---|---|---|---|
| layered | 20601 | `jdbc` only | classic n-tier, dependencies point down: web, service, repository; the service uses concrete repository classes; no inner ring is free of Spring | `declarative @Transactional on the service layer` |
| clean | 20602 | `memory` (default) or `jdbc` | concentric circles: entities, use cases, interface adapters, frameworks; source dependencies point inward only | `use case calls the TransactionBoundary port (owned by the use-case ring)` |
| hexagonal | 20603 | `memory` (default) or `jdbc` | ports and adapters: an application core with input ports (driving) and output ports (driven); adapters on both sides | `decorator on the input port, applied in the composition root` |
| onion | 20604 | `memory` (default) or `jdbc` | domain model in the centre, domain services around it (repository interfaces and rules), application services, infrastructure and UI outside | `application service uses the UnitOfWork interface owned by the domain ring` |

The shared HTTP contract (full table in [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md) and [GENERATION_BRIEF.md](GENERATION_BRIEF.md) section 3) is identical in all four variants and is proved by the shared suite: base path `/api/v1`, error body `{"status":422,"error":"insufficient_funds","message":"..."}` (exactly these three fields in this order), money in `long` minor units,
transfer ids `TRF-000001`, strict JSON, idempotency by `Idempotency-Key` and a SHA-256 request fingerprint, replay answered `200` with `Idempotent-Replay: true`. Only status and error code are contractual; message texts differ on purpose (known defect 6).

```mermaid
flowchart LR
    Client["curl, scenarios, contract suite"] -->|"HTTP on 127.0.0.1"| L["layered :20601"]
    Client --> C["clean :20602"]
    Client --> H["hexagonal :20603"]
    Client --> O["onion :20604"]
    L -->|"jdbc only, schema pb_layered"| PG[("SIMULATED INFRASTRUCTURE: PostgreSQL 16 in Docker, 127.0.0.1:20605, database pocketbank")]
    C -->|"jdbc, schema pb_clean"| PG
    H -->|"jdbc, schema pb_hexagonal"| PG
    O -->|"jdbc, schema pb_onion"| PG
    C -.->|"memory: maps with snapshot rollback"| M1["in-process store"]
    H -.->|"memory"| M2["in-process store"]
    O -.->|"memory"| M3["in-process store"]
    Contract["contract/ shared test sources"] -.->|"compiled into each variant by build-helper-maven-plugin (UNVERIFIED, C-03)"| L
    Contract -.-> C
    Contract -.-> H
    Contract -.-> O
```

The lesson, shown from five sides:

| Question | Where the lab answers it | Scenario |
|---|---|---|
| Do four different structures give the same behaviour? | one contract suite (48 declared tests) run once per variant; the same HTTP scripts against four JVMs | S06-01, S06-03, S06-04 |
| Where does the transaction boundary live, and what does a failure in the middle leave behind? | `/lab/info` texts, the Compare tool's `transactional_sites`, failure injection through the `FaultPoint` seam, memory snapshot rollback and real PostgreSQL rollback | S06-02, S06-05, S06-10 |
| Can the persistence adapter be swapped without touching the inner rings? | `pocketbank.persistence=memory|jdbc` in clean, hexagonal and onion; layered refuses `memory` at startup (its finding, [ADR-003](docs/adr/ADR-003-layered-variant-and-its-honest-weaknesses.md)) | S06-06 |
| Can a forbidden dependency be caught by a machine? | ArchUnit rules in `ArchitectureTest`, plus violation probes that prove every rule fails on a deliberately violating class | S06-08 |
| Can the business rules be tested without Spring? | `*PlainTest` classes (no `org.springframework` import) and the Compare tool's `inner_spring_imports` | S06-09, S06-12 |

## 2. Architecture summary

Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01), Spring MVC on Tomcat, Jackson 3 (`tools.jackson`), `spring-boot-starter-jdbc` and the PostgreSQL driver for the jdbc adapters, ArchUnit core library `com.tngtech.archunit:archunit:1.4.1` (UNVERIFIED, check C-02; the core library only, rules are called from plain JUnit tests, not `archunit-junit5`),
Maven without a wrapper, no Mockito, no Spring Data, no JPA, JUnit 5 through the Boot test starter. Four builds, no parent POM shared, no module aggregation ([ADR-001](docs/adr/ADR-001-four-independent-builds-and-shared-contract-sources.md)).

Package maps (root package `com.senior.pocketbank`; `PocketBankApplication` is the only class in the root of every variant):

| Variant | Packages |
|---|---|
| layered | `web` (controllers, `ApiExceptionHandler`, `ApiError`, `LabController`, `Responses`, `StrictBodyReader`), `service` (`TransferService` with `@Transactional`, `AccountService`, `AuditService`, `FaultPoint`, `FailurePoint`, `StartupChecks`, `IdempotencyHasher`), `repository` (concrete `AccountRepository`, `TransferRepository`, `LedgerRepository`, `SchemaInitializer`, `UniqueViolations`; no interfaces), `model` (records and exceptions), `config` (`PocketBankProperties`, `LabFaultPoint`, `AppConfig`) |
| clean | `entity`, `usecase` (input boundary `TransferMoney`, interactors, gateways `AccountGateway` / `TransferGateway` / `LedgerGateway` / `FixtureGateway`, `TransactionBoundary`, output boundary `TransferOutputBoundary`, `FaultPoint`, `FailurePoint`), `adapter.web`, `adapter.persistence.jdbc`, `adapter.persistence.memory`, `framework.config` (`PocketBankProperties`, `WiringConfig`, `SpringTransactionBoundary`, `LabFaultPoint`, `LabController`, `StartupChecks`) |
| hexagonal | `domain`, `application.port.in`, `application.port.out`, `application.service`, `adapter.in.web`, `adapter.out.persistence.jdbc`, `adapter.out.persistence.memory`, `adapter.out.fault`, `bootstrap` (`UseCaseConfig`, `PersistenceConfig`, `TransactionalTransferUseCase` decorator, `SpringTransactionExecutor`, `MemoryTransactionExecutor`, `StartupChecks`, `LabController`) |
| onion | `core.model`, `core.repository` (repository interfaces, `UnitOfWork`, `FaultPoint`, `FailurePoint`), `core.service` (`TransferDomainService`, `IdempotencyHasher`), `application` (application services, DTOs, `LabApplicationService`), `infrastructure.persistence.jdbc`, `infrastructure.persistence.memory`, `infrastructure.web`, `infrastructure.config` (`AppConfig`, `SpringUnitOfWork`, `LabFaultPoint`, `StartupChecks`) |

The same transfer, as the layered variant runs it (the other three differ in where the arrows point and who owns the transaction; sequence diagrams of all four are in [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md)):

```mermaid
sequenceDiagram
    participant C as curl or contract suite
    participant W as web: TransferController
    participant S as service: TransferService (@Transactional)
    participant R as repository: concrete JdbcClient classes
    participant DB as SIMULATED INFRASTRUCTURE: PostgreSQL schema pb_layered
    C->>W: POST /api/v1/transfers, Idempotency-Key, body
    W->>S: transfer(command) after media type, JSON and key checks
    S->>R: idempotency lookup, then lock ACC-A and ACC-B in ascending id order
    R->>DB: SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE
    S->>S: funds check, debit, credit, FaultPoint.reach(AFTER_DEBIT), reach(AFTER_CREDIT)
    S->>R: save accounts, transfer row, two ledger entries
    S-->>W: result (commit on return, rollback on RuntimeException)
    W-->>C: 201 body with 90000 and 110000, or 500 transfer_failed after a full rollback
```

Dependency direction of the four styles (what ArchUnit enforces is in the table after the diagram):

```mermaid
flowchart TB
    subgraph LAY["layered: arrows point down; service uses concrete repositories and Spring"]
        lw["web"] --> ls["service"] --> lr["repository"]
        lw --> lm["model"]
        ls --> lm
        lr --> lm
    end
    subgraph CLN["clean: arrows point inward; ports are owned by the inner ring"]
        cf["framework.config"] --> ca["adapter.web, adapter.persistence.*"] --> cu["usecase"] --> ce["entity"]
    end
    subgraph HEX["hexagonal: adapters depend on ports, the core depends on nothing outside"]
        hin["adapter.in.web"] --> hpi["application.port.in"]
        hsv["application.service"] --> hpi
        hsv --> hpo["application.port.out"]
        hout["adapter.out.*"] --> hpo
        hsv --> hd["domain"]
        hb["bootstrap"] --> hsv
    end
    subgraph ONI["onion: arrows point to the centre"]
        oi["infrastructure.*"] --> oa["application"] --> os["core.service and core.repository"] --> om["core.model"]
    end
```

| Variant | ArchUnit rules of `ArchitectureTest` (declared test names; the full rule text is in [docs/10-TESTING.md](docs/10-TESTING.md) and [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md)) | Probes |
|---|---|---|
| layered | `layersDependDownwardOnly`, `webDoesNotDependOnRepository`, `repositoryAndModelDoNotDependOnWeb`, `layerPackagesHaveNoCycles`, `modelDoesNotDependOnSpring`, plus two guards about what was imported | 5 in `ArchitectureViolationProbeTest` |
| clean | `entityDependsOnlyOnJava`, `usecaseDependsOnlyOnEntityAndJava`, `adaptersDependInwardOrOnLibraries`, `webDoesNotDependOnPersistence`, `persistenceDoesNotDependOnWeb`, `jdbcDoesNotDependOnMemory`, `memoryDoesNotDependOnJdbc`, `frameworkIsReferencedOnlyFromFrameworkAndRoot`, `innerRingsHaveNoFrameworkImports`, plus `somethingWasImported` | 15 |
| hexagonal | `r1` to `r10`: domain only Java; application only domain and Java; no framework, jakarta or SQL in the core; input adapters use only input ports; output adapters depend only on output ports and domain; jdbc and memory adapters independent; fault adapter independent; persistence adapters use no other adapter; only bootstrap depends on bootstrap; no cycles between top-level packages | 15 |
| onion | `onionRingsHold` (`Architectures.onionArchitecture()` with the domain model, domain services, application services and four adapters), `innerRingsAreFrameworkFree`, `modelIsSelfContained`, `ringsFormNoCycle`, `everyRingOfTheProductionCodeIsPopulated` | 6 |

## 3. Ports and runtime modes

| Port (all 127.0.0.1, cleartext HTTP) | What | When |
|---|---|---|
| 20601 | layered: `/api/v1/**`, `/actuator/health`, `/lab/**` in lab mode | while started; needs PostgreSQL |
| 20602 | clean: the same endpoints | while started |
| 20603 | hexagonal: the same endpoints | while started |
| 20604 | onion: the same endpoints | while started |
| 20605 | PostgreSQL 16 in Docker (Compose project `pocketbank-w06`, container `pocketbank-w06-db`, volume `pocketbank-w06-pgdata`, database `pocketbank`, four schemas, role `pocketbank_app`) | after `bash scripts/db-up.sh` |

The four applications may run at the same time (about four JVMs at `-Xmx256m` by default plus one 512 MB container: ESTIMATE, see [docs/02-SETUP.md](docs/02-SETUP.md) and [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md)). The Spring tests start their OWN servers on random ports and need no running variant.
Start-time choices (all through `bash scripts/start.sh`, details in [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md)):

| Choice | Values | Default | Note |
|---|---|---|---|
| `--variant` | `layered`, `clean`, `hexagonal`, `onion` | required | one JVM per call; each call stops an old instance of the SAME variant first |
| `--persistence` | `jdbc`, `memory` | `memory`, except layered: `jdbc` | layered with `memory` is refused by the script and, as a second line of defence, by `StartupChecks` in the jar |
| `--lab` | flag | off | enables `/lab/**` (reset, failure injection, info); without it every `/lab/**` request answers 404 `not_found` |
| `--heap` | `256m`, `2g` ... | `256m` or `PB_HEAP` | `-Xmx` of the JVM |
| `--port` | not offered | fixed ports | `--port` is refused by the script |

## 4. Interfaces

### 4.1 REST (identical in all four variants; `Content-Type: application/json` required on bodies)

| Method and path | Success | Failures (status `error`) |
|---|---|---|
| `GET /api/v1/accounts` | 200 `{"accounts":[{"id","holder","currency","balanceMinor"}]}` ordered by id | |
| `GET /api/v1/accounts/{id}` | 200 one account | 400 `invalid_account_id`, 404 `account_not_found` |
| `GET /api/v1/accounts/{id}/ledger` | 200 `{"accountId","entries":[{"transferId","direction","amountMinor","balanceAfterMinor"}]}` oldest first | 400 `invalid_account_id`, 404 `account_not_found` |
| `POST /api/v1/transfers` with header `Idempotency-Key` and body `{"fromAccount","toAccount","amountMinor"}` | 201 `{"transferId","fromAccount","toAccount","amountMinor","status":"COMPLETED","fromBalanceMinor","toBalanceMinor","createdAt"}`; a replay (same key AND same request) answers 200 with the stored body and `Idempotent-Replay: true` | 400 `idempotency_key_required`, 400 `invalid_idempotency_key`, 400 `invalid_request`, 415 `unsupported_media_type`, 422 `invalid_amount`, 422 `same_account`, 404 `account_not_found`, 422 `insufficient_funds`, 422 `idempotency_key_reused`, 500 `transfer_failed` |
| `GET /api/v1/transfers/{id}` | 200 the transfer object | 404 `transfer_not_found` |
| `GET /api/v1/audit/summary` | 200 `{"accounts","totalMinor","openingTotalMinor","balanced","transfers","ledgerEntries"}` | |
| `GET /actuator/health` | 200 `{"status":"UP"}` (health only, no database dependency) | |
| unknown path, wrong method | | 404 `not_found`, 405 `method_not_allowed` |

Order of checks for `POST /transfers` (identical everywhere): media type, JSON shape, header `Idempotency-Key` present then valid, amount range, same account, then inside the transaction idempotency lookup (replay or reuse), account existence (from first, then to), funds, apply. A malformed body is judged before the header.

### 4.2 Lab endpoints (only with `--lab`, loopback, no token; otherwise 404 `not_found` for every method)

| Endpoint | Effect |
|---|---|
| `POST /lab/reset` | 200 `{"status":"reset","accounts":2}`: both accounts back to 100000, all transfers, ledger entries and stored idempotency keys deleted, transfer sequence restarts at 1, failure point `NONE` |
| `POST /lab/failure?at=NONE\|AFTER_DEBIT\|AFTER_CREDIT` | 200 `{"failureAt":"..."}`; every transfer that passes validation then reaches the injected failure and answers 500 `transfer_failed` after a full rollback (400 `invalid_request` for another value) |
| `GET /lab/info` | 200 `{"variant","persistence","transactionPlacement","failureAt","labEnabled"}` |

### 4.3 Tools

| Tool | What |
|---|---|
| `bash scripts/compare.sh [--format flat\|table]` | runs `java tools/Compare.java --variants variants`: per variant `main_files`, `main_lines`, `main_packages`, `inner_files`, `inner_spring_imports`, `inner_jdbc_imports`, `framework_imports_total`, `transactional_sites` (`<uses>:<file>;<file>` or `0:none`), `ports_or_interfaces`, `test_files`, `test_methods`, `tests_with_spring`, `tests_plain`; counts text and import lines, never writes a file, makes no verdict (known defect 14) |
| `bash scripts/tool.sh --variants variants` | the same tool with your own arguments |

## 5. Prerequisites

| Need | Version | Why | Check |
|---|---|---|---|
| macOS on Apple Silicon (the scripts target macOS and bash 3.2; they are not expected to work under Windows Git Bash, known defect 21) | any supported release (ESTIMATE: 13 or later) | target machine | `uname -m` prints `arm64` |
| JDK | 21 (the scripts accept major version 21 only) | build, tests, runtime, Compare tool | `java -version` |
| Maven | 3.9.x | four independent builds; no wrapper | `mvn -v` |
| curl | any | requests, health, scenarios | `curl --version` |
| Docker Desktop with the `docker compose` v2 plugin | any current release | PostgreSQL 16 (needed for layered, for S06-01..07, S06-10 and for the `jdbc` adapters); `postgres:16` has an ARM64 image (verify on the Mac) | `docker compose version` |
| `lsof` or `netstat` | part of macOS | S06-11 reads the listening address; `lsof` also prints a hint when a port is busy | `lsof -v` |
| Internet access on the first build and test run | | Maven downloads the pinned dependencies (Spring Boot 4.0.0, ArchUnit 1.4.1; UNVERIFIED, C-01, C-02) and Docker pulls `postgres:16` | |

Nothing is installed by any script. Details, versions, disk and memory: [docs/02-SETUP.md](docs/02-SETUP.md).

## 6. Quick start

All commands run from `week-06` (the folder of this README; the parent folder name contains a space, so quote paths in your own shell). Output shown is PREDICTED.

### 6.1 Check the tools, build, run the offline tests

```bash
# working directory: week-06
java -version
mvn -v
bash scripts/build.sh all
bash scripts/test.sh all
```

PREDICTED: `build.sh` prints `build complete: layered clean hexagonal onion` after four Maven builds and exits 0 (tests are not compiled by the build, `-Dmaven.test.skip=true`, known defect 21). `test.sh all` runs the suites OFFLINE (no database, no secret) and ends with `total tests_run=N failures=0 errors=0 skipped=M`;
the declared and estimated numbers are in section 12 and [docs/10-TESTING.md](docs/10-TESTING.md). The numbers are blank until you run it.

### 6.2 Start the database and the four variants

```bash
# working directory: week-06
bash scripts/db-up.sh
bash scripts/start.sh --variant layered --lab
bash scripts/start.sh --variant clean --lab
bash scripts/start.sh --variant hexagonal --lab
bash scripts/start.sh --variant onion --lab
bash scripts/health.sh
```

PREDICTED `health.sh` output (the last four values come from the files `start.sh` wrote under `.run/`):

```text
variant=layered port=20601 app=UP persistence=jdbc lab=true
variant=clean port=20602 app=UP persistence=memory lab=true
variant=hexagonal port=20603 app=UP persistence=memory lab=true
variant=onion port=20604 app=UP persistence=memory lab=true
database=listening port=20605
HEALTHY
```

To run a clean, hexagonal or onion variant on PostgreSQL instead, add `--persistence jdbc` (the password is read from `.run/db-password` and handed to the JVM through the environment variable `PB_DB_PASSWORD` only).

### 6.3 The same transfer on every variant

```bash
# working directory: week-06
for p in 20601 20602 20603 20604; do
  curl -sS -i -X POST "http://127.0.0.1:$p/api/v1/transfers" \
    -H 'Content-Type: application/json' -H 'Idempotency-Key: readme-demo-0001' \
    -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
  echo
done
```

PREDICTED for each port: status `201`, body `{"transferId":"TRF-000001","fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000,"status":"COMPLETED","fromBalanceMinor":90000,"toBalanceMinor":110000,"createdAt":"<UTC time with Z>"}` (the timestamp is ILLUSTRATIVE).
Run the same loop again: PREDICTED `200`, header `Idempotent-Replay: true`, the same body, no money moved. Read the placement and the persistence of each variant:

```bash
# working directory: week-06
for p in 20601 20602 20603 20604; do curl -sS "http://127.0.0.1:$p/lab/info"; echo; done
```

PREDICTED: four JSON lines whose `transactionPlacement` are the four texts of section 1 and whose `persistence` is `jdbc`, `memory`, `memory`, `memory`.

### 6.4 Compare the four, break one, stop

```bash
# working directory: week-06
bash scripts/compare.sh --format table
bash scripts/reset.sh all
curl -sS -X POST "http://127.0.0.1:20603/lab/failure?at=AFTER_CREDIT"; echo
curl -sS -i -X POST http://127.0.0.1:20603/api/v1/transfers -H 'Content-Type: application/json' -H 'Idempotency-Key: readme-demo-0002' -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
curl -sS http://127.0.0.1:20603/api/v1/accounts; echo
bash scripts/stop.sh all
bash scripts/db-down.sh
```

PREDICTED: the Compare table (blank until run; the predicted directions are in section 8 and [docs/18-TECHNOLOGY-COMPARISONS.md](docs/18-TECHNOLOGY-COMPARISONS.md)); `reset=ok` for each running variant; `{"failureAt":"AFTER_CREDIT"}`; the transfer answers `500` with `"error":"transfer_failed"` and no exception class or stack in the body; both balances stay `100000`
because the unit of work rolled back (memory snapshot restore in hexagonal on `memory`; a real database rollback on `jdbc`). `stop.sh all` prints one `stopped` line per variant; `db-down.sh` keeps the data volume (add `--volumes` to delete it).

### 6.5 Scenarios

```bash
# working directory: week-06
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S06-09
bash scripts/run-scenario.sh all
```

Most scenarios start and stop the variants they need themselves; the database scenarios need `bash scripts/db-up.sh` first (see section 7). `all` never starts a variant or the database by itself and counts exit status 2 as FAIL (known defect 21).

## 7. Scenarios

Each scenario script has the full header (business impact, prerequisites, commands, assertions, PREDICTED outcome, hypotheses, fix, rollback, cleanup, runtime ESTIMATE, production adaptation); the narrative is in [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md).
Assertion counts are from the scenario headers; none was run. Exit status of a scenario: 0 pass (or skipped), 1 an assertion failed, 2 a precondition is missing (nothing asserted).

| ID | Title | Needs | Assertions | What it proves |
|---|---|---|---|---|
| S06-01 | The standard transfer in all four architectures | database (starts the four variants itself; layered on jdbc, the others on memory) | 58 | before 100000/100000, after 90000/110000, total 200000, audit balanced, ledger with one DEBIT and one CREDIT |
| S06-02 | A failure in the middle of a transfer leaves no trace | database (starts the four variants) | 88 | `AFTER_DEBIT` and `AFTER_CREDIT` give 500 `transfer_failed`, balances unchanged, no transfer row, a retry with the same key after `NONE` succeeds |
| S06-03 | Idempotency parity | database (starts the four variants) | 55 | replay answers 200 with the same body and `Idempotent-Replay: true`, reuse answers 422 `idempotency_key_reused`, identical across variants |
| S06-04 | Invalid requests are refused the same way | database (starts the four variants) | 419 | 34 invalid requests per variant give the same status and error code everywhere, error body with exactly three fields |
| S06-05 | A real PostgreSQL transaction rolls back | database (starts one variant at a time on `jdbc`, restarts it once) | 72 | transfer, rollback on both failure points on a REAL database, restart keeps the data, balanced audit |
| S06-06 | Persistence swap and the layered refusal | database (the whole scenario exits 2 without it, although only the jdbc half needs it) | 15 | clean, hexagonal, onion give the same signature on memory and jdbc; layered with `memory` is refused with a clear message |
| S06-07 | Twenty parallel opposite transfers | database (one variant at a time on `jdbc`) | 56 | no 5xx, `balanced` true, balances back to 100000 each; ten parallel requests with ONE key give one 201 and nine replays |
| S06-08 | Architecture rules and violation probes | Maven, JDK (offline) | 40 | `ArchitectureTest` and `ArchitectureViolationProbeTest` green, not skipped, not empty, per variant |
| S06-09 | Domain without Spring | Maven, JDK (offline) | 25 | the plain tests run; `inner_spring_imports` is 0 for clean, hexagonal, onion and above 0 for layered |
| S06-10 | Where does the transaction live | database (starts the four variants) and JDK | 30 | the four `/lab/info` texts are all different; `transactional_sites` names the expected files |
| S06-11 | Startup refusal, lab gating, loopback | JDK, curl, `lsof` or `netstat`; builds jars if missing; no database | 40 | unknown persistence and jdbc without password are refused with a clear message; lab off gives 404; listener on 127.0.0.1 only |
| S06-12 | The full unit suite offline | Maven, JDK | 17 | totals per variant and the skipped count of the database tests |

The total is 915 assertions (58 + 88 + 55 + 419 + 72 + 15 + 56 + 40 + 25 + 30 + 40 + 17). Scenarios S06-01..07 and S06-10 need PostgreSQL because layered has no memory adapter by design (known defect 23).

## 8. How to read results

- A scenario PASS proves only what it asserts: a status, an error code, a count, an equality. It does not prove that the system is fast, safe or production ready. The contract suite and the scenarios compare BEHAVIOUR; no document claims a throughput or latency difference between the variants, and every such number is BLANK until measured.
- The Compare table is a measurement of coupling and size by counting text and import lines (known defect 14). PREDICTED directions with the criterion stated: `inner_spring_imports` is above 0 for layered (PREDICTED 10) and 0 for clean, hexagonal and onion; `inner_files` is PREDICTED 26 (layered), 40 (clean), 25 (hexagonal), 38 (onion);
  `transactional_sites` lists the service package for layered and only outer-ring files for the other three. The prediction would be wrong if an inner ring imported a framework type (ArchUnit and S06-09 name the file), and fewer files or lines are NOT evidence that a style is better (known defect 1).
- A scenario that exits 2 asserted nothing: read the one line it printed and start what it names (a variant with `--lab`, the database).
- When a result disagrees with a prediction, [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) says what to check first (the check IDs C-01 .. C-20) before blaming the code.

## 9. Safe handling of artefacts and secrets

`.run/` (folder mode 700, git-ignored together with `target/`, `.env`, `*.log`, `*.hprof`, `*.jfr`) holds the pid file, the log and the small state files of each variant (`<variant>.pid`, `.log`, `.persistence`, `.lab`), `results/`, and two generated secrets (mode 600): `.run/db-password` (the application role `pocketbank_app`)
and `.run/db-admin-password` (the container superuser `pocketbank_admin`, used only by Compose and the init script, never by an application). They are generated per lab by `bash scripts/db-up.sh` (48 hex characters each, only when missing), travel only through the environment variables `PB_DB_PASSWORD` (to Compose and to the JVM) and `PB_DB_ADMIN_PASSWORD` (to Compose),
and are never put on a command line, in a URL, in `env.example` or in a log. Anyone who can run `docker inspect pocketbank-w06-db` or `ps eww` as your user can read them: acceptable for a local laboratory, wrong for production ([ADR-014](docs/adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md), [docs/12-SECURITY.md](docs/12-SECURITY.md), known defect 5).
Never paste a password, the output of `ps eww`, `env`, `docker inspect`, or a copy of `.run/` into a ticket or a chat; the first-run checklist in [docs/02-SETUP.md](docs/02-SETUP.md) lists what is safe to share.
The API has no authentication at all (known defect 5): anyone who reaches `127.0.0.1` can move money between the fixture accounts, and the lab endpoints have no token (loopback and flag only). Never enable lab mode or change `server.address` on a shared host.

## 10. Repository map

```text
week-06/
  README.md                       this file
  SCENARIO_COVERAGE.md            requirement to scenario to test map for this week
  GENERATION_BRIEF.md             design contract and known-defects list for the generation tools and authors
  MANIFEST.md                     generation manifest
  env.example                     template for .env (PB_HEAP only; no secret)
  compose.yaml                    PostgreSQL 16 for the jdbc adapters (project pocketbank-w06, 127.0.0.1:20605)
  .gitignore, .gitattributes
  contract/src/test/java/com/senior/pocketbank/contract/
                                  ContractSuite (48 declared tests), ContractClient, Json: the shared black-box suite, no pom of its own
  variants/
    layered/    pom.xml  src/main/java  src/main/resources  src/test/java      -> target/pocketbank-layered.jar
    clean/      pom.xml  src/main/java  src/main/resources  src/test/java      -> target/pocketbank-clean.jar
    hexagonal/  pom.xml  src/main/java  src/main/resources  src/test/java      -> target/pocketbank-hexagonal.jar
    onion/      pom.xml  src/main/java  src/main/resources  src/test/java      -> target/pocketbank-onion.jar
  db/init/10-roles-and-schemas.sh creates the role pocketbank_app and the four schemas (first start with an empty volume)
  tools/Compare.java              single-file JDK program: coupling and testability counts
  scripts/                        lib, build, start, stop, health, test, db-up, db-down, reset, compare, run-scenario, tool (12 .sh files)
  scenarios/                      S06-01.sh .. S06-12.sh
  docs/                           22 documents (06a-06c are tool-generated listings) and adr/
  .run/                           created at run time (git-ignored): <variant>.pid/.log/.persistence/.lab, db-password, db-admin-password, results/
```

Static size of the main sources, counted while writing this README by reading the file tree (indicative; the Compare tool is authoritative and counts raw lines the same way): layered 46 files and about 2,430 lines, clean 73 files and about 3,460 lines, hexagonal 59 files and about 3,150 lines, onion 69 files and about 3,280 lines. More files and lines for an inner-ring style is a cost of the style at this size (known defect 1), not a defect and not an advantage.
Build products used by the scripts: `variants/<name>/target/pocketbank-<name>.jar` (`java -jar`, the repackaged Spring Boot jar).

## 11. Documentation map

| Document | Contents |
|---|---|
| [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md) | Actors, use cases, FR/NFR/INV/AC identifiers, the HTTP contract rules, acceptance criteria incl. the mandatory scenarios of the specification, acceptance matrix, assumptions, scope and exclusions |
| [docs/02-SETUP.md](docs/02-SETUP.md) | macOS Apple Silicon setup (JDK 21, Maven, Docker), first build, first-run checklist and the evidence to paste back, every script with usage, the `.run/` layout, troubleshooting |
| [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md) | The four architectures, package maps, dependency rule, ports and adapters, transaction placement, sequence diagrams, memory and jdbc adapters |
| [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md) | Study guide: layered, clean, hexagonal and onion, the dependency rule, ports and adapters, unit of work, ArchUnit as a fitness function, kid-friendly analogies and worked examples |
| [docs/05-NOTES.md](docs/05-NOTES.md) | Study notes, mental models, production checklist, anti-patterns, glossary |
| [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md) | File-by-file and method-by-method explanation of all four variants |
| [docs/06a-SOURCE-LISTING-MAIN.md](docs/06a-SOURCE-LISTING-MAIN.md) | Generated full listing of the main sources and resources |
| [docs/06b-SOURCE-LISTING-TEST.md](docs/06b-SOURCE-LISTING-TEST.md) | Generated full listing of the tests and the shared contract suite |
| [docs/06c-SOURCE-LISTING-SCRIPTS.md](docs/06c-SOURCE-LISTING-SCRIPTS.md) | Generated full listing of scripts, scenarios, Compose and the tool |
| [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md) | Every property of the four `application.properties`, persistence modes, lab mode, startup refusals, `start.sh` flags, environment variables, `PB_DB_PASSWORD` handling, `compose.yaml` and the init script, restart matrix |
| [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) | Start and stop of the variants, all four side by side, database up and down, lab mode, the failure-injection drill, reading `/lab/info`, what resets what, troubleshooting table |
| [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) | S06-01 .. S06-12 in full |
| [docs/10-TESTING.md](docs/10-TESTING.md) | Every test class and test, recount, offline versus database runs, skipped counts, ArchUnit rules and probes, limitations |
| [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) | Why no throughput claim is made, workload assumptions, blank result templates |
| [docs/12-SECURITY.md](docs/12-SECURITY.md) | Threat model, trust boundaries, abuse cases, lab-only shortcuts, secret handling, residual risks |
| [docs/13-QUESTIONS.md](docs/13-QUESTIONS.md) | Interview questions with answers and senior-architect defence questions |
| [docs/14-CLOUD-MAPPING.md](docs/14-CLOUD-MAPPING.md) | Production cloud services versus local substitutes |
| [docs/15-LEADERSHIP.md](docs/15-LEADERSHIP.md) | Stakeholders, ADR defence, delegation, risk register, estimation, incident communication |
| [docs/16-DAILY-LESSONS.md](docs/16-DAILY-LESSONS.md) | Daily sessions, optional revision day, mastery rubric |
| [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) | Checks C-01 .. C-20, known defects and limitations (section 8), results template |
| [docs/18-TECHNOLOGY-COMPARISONS.md](docs/18-TECHNOLOGY-COMPARISONS.md) | Architecture and technology alternatives with predicted directions and blank tables |
| [docs/19-CAPACITY-PLANNING.md](docs/19-CAPACITY-PLANNING.md) | Traffic model, pool and connection budgets; see also [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md) |
| [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) | Scenario runbooks, decision trees, blameless postmortems |
| [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md) | Triggers to change architecture, migration between styles, rollout, rollback |
| [docs/22-DECISION-DEFENSE.md](docs/22-DECISION-DEFENSE.md) | Stakeholder challenges, competing proposals, reversal conditions |
| [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md) | Requirement to scenario to test map for this week |

Architecture decision records ([index](docs/adr/README.md)):

| ADR | Decision |
|---|---|
| [ADR-001](docs/adr/ADR-001-four-independent-builds-and-shared-contract-sources.md) | Four independent builds and shared contract sources |
| [ADR-002](docs/adr/ADR-002-money-as-long-minor-units-inr-only.md) | Money as `long` minor units, INR only |
| [ADR-003](docs/adr/ADR-003-layered-variant-and-its-honest-weaknesses.md) | The layered variant and its honest weaknesses |
| [ADR-004](docs/adr/ADR-004-clean-architecture-variant.md) | The clean architecture variant |
| [ADR-005](docs/adr/ADR-005-hexagonal-variant-ports-and-adapters.md) | The hexagonal variant: ports and adapters |
| [ADR-006](docs/adr/ADR-006-onion-variant.md) | The onion variant |
| [ADR-007](docs/adr/ADR-007-transaction-placement-per-variant.md) | Transaction placement per variant |
| [ADR-008](docs/adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md) | Persistence adapters (memory and jdbc) with ordered locking |
| [ADR-009](docs/adr/ADR-009-archunit-core-library-rules-and-violation-probes.md) | ArchUnit core library, rules and violation probes |
| [ADR-010](docs/adr/ADR-010-shared-black-box-contract-suite.md) | The shared black-box contract suite |
| [ADR-011](docs/adr/ADR-011-fault-point-seam-for-failure-injection.md) | The fault-point seam for failure injection |
| [ADR-012](docs/adr/ADR-012-idempotency-fingerprint-and-replay.md) | Idempotency fingerprint and replay |
| [ADR-013](docs/adr/ADR-013-error-mapping-parity-and-strict-json.md) | Error mapping parity and strict JSON |
| [ADR-014](docs/adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md) | Lab endpoints, loopback and database secret handling |
| [ADR-015](docs/adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md) | The Compare tool and its metrics for coupling and testability |
| [ADR-016](docs/adr/ADR-016-choosing-an-architecture-decision-framework.md) | Choosing an architecture: a decision framework |

The complete source, scripts, scenarios and tests are printed in the generated volumes 06a, 06b and 06c, linked from [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md). Where Week 03 (the real concurrency and isolation work behind the same transfer) and Week 07 (module boundaries inside one deployable) pick up this lesson is in [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md) and the [ROADMAP](../00-foundation/ROADMAP.md).

## 12. Honest status and limitations

What is verified: nothing was executed. The table separates what was only read from what only a run on the Mac can settle.

| Item | Status | Note |
|---|---|---|
| Source code of the four variants (`variants/*/src/main`) | GENERATED / NOT EXECUTED | Never compiled. Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 API shapes are UNVERIFIED (checks C-01, C-04) |
| Tests: own declared `@Test` methods, counted by reading the files while writing this README: layered 92, clean 161, hexagonal 132, onion 112, total 497, plus the shared `ContractSuite` (48) run once per variant | GENERATED / NOT EXECUTED | All PREDICTED to pass, none executed. Counts are recounted from the files (the earlier review summary's 122, 124 and 499 were arithmetic slips); [docs/10-TESTING.md](docs/10-TESTING.md) owns the recount. ESTIMATE of executions: 497 + 4 x 48 = 689 declared with a database; offline the layered contract run (48), layered `JdbcAdapterTest` (9) and `TransferServiceJdbcAdapterTest` (14), clean `JdbcAdapterTest` (6), hexagonal `JdbcAdapterTest` (12) and onion `JdbcAdapterTest` (9) are skipped (98 declared), leaving about 591 executed (Reading B; Surefire may instead report 597 run with 6 skipped, see [docs/10-TESTING.md](docs/10-TESTING.md)); how surefire reports a class-level skip is not predictable (known defect 15) |
| Scripts (bash 3.2 style) | GENERATED / NOT EXECUTED | Never run, not even syntax-checked by a shell (checks C-04, C-10, C-18) |
| Scenarios S06-01 .. S06-12 (915 assertions) | GENERATED / NOT EXECUTED | All expectations are PREDICTIONS; S06-08, S06-09 and S06-12 assert conservative MINIMUM counts, not exact counts (known defect 22) |
| Maven resolution (Spring Boot 4.0.0, starters, ArchUnit 1.4.1, `build-helper-maven-plugin` 3.6.0 adding `contract/`) | UNVERIFIED | Checks C-01, C-02, C-03; Boot 4.0.0 could not be resolved on the generation machine (known defect 13) |
| ArchUnit API names (`layeredArchitecture`, `onionArchitecture`, `slices`, `noClasses`, `ImportOption.DoNotIncludeTests`) and their behaviour on Java 21 class files and on empty selections | UNVERIFIED | Check C-02, known defect 17 |
| PostgreSQL 16 in Compose, the init script (psql 15+ `\getenv` and `\if`), real rollback, row locks, 20 parallel transfers | UNVERIFIED | Checks C-10, C-11, C-12, C-07 |
| Persistence swap without a change in any inner ring; layered refusal of `memory` | UNVERIFIED | Checks C-15, C-16 |
| Compare tool output and the PREDICTED values `inner_spring_imports` 10 / 0 / 0 / 0 and `inner_files` 26 / 40 / 25 / 38 | UNVERIFIED | Check C-17 |
| Secrets handling (password only in environment and `.run/db-password`, never in argv, URLs or logs) | UNVERIFIED | Check C-18 |
| Performance numbers | None exist | Every measurement table is blank; no throughput or latency difference between the variants is claimed ([docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md)) |
| Static review rounds | Done by reading only | Reviewers recounted the declared tests and the scenario assertions, read every script, and applied the fixes of known defect 24; nothing was compiled or run after the fixes |
| Not demonstrated | Out of scope | Authentication and authorisation, a real multi-instance deployment, retries of serialization failures, an immutable ledger trigger, expiry of idempotency keys, a value-object domain model, module boundaries inside one deployable (Week 07), the real isolation and concurrency study (Week 03) |
| Documents (22 plus ADRs) | GENERATED | Static consistency review only |
| `.executed` marker | Absent | Create it only after your own runs, see [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md) |

Known limitations (the numbering is that of [17 section 8](docs/17-VERIFICATION.md); items 1 to 23 are OPEN, item 24 is FIXED in the files by static reading only):

| # | Where | Limitation | Status |
|---|---|---|---|
| 1 | whole project | The four variants are small by design: the structural differences are real, but at this size the extra layers cost more than they give; the lab shows the shape of each style, not that one is best | OPEN |
| 2 | persistence | `memory` is volatile and single-process; its snapshot rollback copies all state under one global lock (O(state) per transfer), fine for a lab, wrong for load | OPEN |
| 3 | layered | The layered variant has no memory adapter and its service cannot run without a `JdbcClient`; its rules are only exercised against PostgreSQL or through the plain helpers (this is the finding, not a bug, ADR-003) | OPEN |
| 4 | idempotency | Idempotency keys and request hashes live with the transfer row/map: no expiry, no size bound, no scoping by caller | OPEN |
| 5 | security | No authentication or authorisation on the API: anyone who reaches 127.0.0.1 can move money between the fixture accounts; lab endpoints have no token (loopback and flag only) | OPEN |
| 6 | contract | Message texts differ between variants on purpose; only status and error code are contractual | OPEN |
| 7 | architecture tests | ArchUnit checks static class-file dependencies only: reflection, Spring wiring by name, SQL text, and runtime proxies are invisible to it | OPEN |
| 8 | build | The shared contract sources are compiled into each variant through a build-helper plugin (UNVERIFIED, C-03): the four builds are independent but the shared source folder is a coupling point | OPEN |
| 9 | DB | One PostgreSQL instance hosts four schemas; this is not four independent databases, and a schema-level mistake in one variant's SQL is possible (`currentSchema` URL parameter) | OPEN |
| 10 | transactions | Isolation level is PostgreSQL's default (READ COMMITTED) with row locks ordered by id; the variants do not retry serialization failures (Week 03 covers that) | OPEN |
| 11 | domain model | Money is a bare `long`; in clean, hexagonal and onion the model is richer than in layered but still thin (no currency, no value objects beyond what is needed) | OPEN |
| 12 | ledger | The ledger is not protected against updates at database level in this week (Week 03 has the immutability trigger); `balanced` detects tampering only after the fact | OPEN |
| 13 | build | Spring Boot 4.0.0 (pinned) could not be resolved or verified on the generation machine; only the library names were checked against local 4.0.3 jars if present (C-01) | OPEN |
| 14 | tools | The Compare tool counts by text and import lines (after stripping comments, string literals and text blocks), so its numbers are indicative; `main_lines` uses raw lines | OPEN |
| 15 | tests | The database-backed test classes (`VariantContractTest` of layered, every `JdbcAdapterTest`, layered `TransferServiceJdbcAdapterTest`) are guarded only by the environment variable `PB_DB_PASSWORD`: when it is set but no database answers on 127.0.0.1:20605 they fail at context start instead of skipping; surefire reports a class-level skip as one skipped container (or per method, depending on its version), so the skipped numbers of `test.sh` and S06-12 are not predictable (a TCP-check `ExecutionCondition` would fix the first part) | OPEN |
| 16 | clean variant | `TransferMoney.execute(TransferRequest, TransferOutputBoundary)` returns void and takes the presenter per call, instead of the brief 4.2 wording `TransferResponse execute(TransferRequest)`: the output boundary is the way the result leaves the use case (documented in the interface Javadoc and ADR-004) | OPEN |
| 17 | architecture tests | ArchUnit rules that judge the ACCESSED side (`layeredArchitecture`, `onionArchitecture`) only see imported classes: a probe must import both the violating class and the accessed production class (the onion probes were fixed for this); behaviour of ArchUnit 1.4.1 on empty layers or an empty `that()` selection is UNVERIFIED (C-02) | OPEN |
| 18 | jdbc | Transfer ids can have gaps after a rolled-back transfer on jdbc (a PostgreSQL sequence is not transactional) while the memory adapter restores its sequence from the snapshot, so ids after a rollback differ between persistence modes; the contract suite never asserts the next id after a rollback | OPEN |
| 19 | audit | `GET /audit/summary` is exact only while no transfer is running: layered, hexagonal and onion read it in a read-only REPEATABLE READ transaction (memory: under the global lock), clean reads inside one unit at READ COMMITTED on jdbc; a transfer committing mid-read could make `balanced` flicker in clean | OPEN |
| 20 | parity | Differences the contract does not test: layered adds a `Location` header on 201; hexagonal answers `invalid_request` for other framework 4xx statuses (406, 413) where layered, clean and onion answer `not_acceptable`/`request_error`; unexpected errors on POST /transfers are mapped by a URI check in hexagonal and in the controller or presenter elsewhere (same 500 `transfer_failed`); with a failure armed a replay returns before the injection point | OPEN |
| 21 | scripts | `build.sh` skips test compilation (`-Dmaven.test.skip=true`, not `-DskipTests`) so a broken test source cannot block the lab jars; `run-scenario.sh all` never starts a variant or the database and counts exit 2 as FAIL, so the DB scenarios fail without `db-up.sh`; the scripts target macOS (`ps -p`, `lsof`, `/dev/tcp`) and are not expected to work under Windows Git Bash; the psql 15+ features (`\getenv`, `\if`) of the init script and the Compose volume and stdin behaviour are unexecuted (C-10) | OPEN |
| 22 | scenarios | S06-11 only greps the startup output for the words "persistence" and "password" (the exit status is the real gate); S06-08, S06-09 and S06-12 assert conservative MINIMUM test counts, not exact counts; S06-04 sends raw header values (spaces, 65 characters) that an HTTP stack could reject before the application sees them | OPEN |
| 23 | layered | Layered needs PostgreSQL for the contract run and for S06-01..07 and S06-10 (it has no memory adapter by design, ADR-003), so the main scenarios are not runnable without `bash scripts/db-up.sh` | OPEN |
| 24 | review fix | Static review fixes applied: onion ArchUnit probes import the accessed production classes; hexagonal and onion re-check the idempotency key after taking the account locks (a same-key duplicate waiting on the lock is a replay, not `insufficient_funds`; clean and layered already did); onion unknown-persistence refusal ordered before bean creation with `@DependsOn`; Compare `transactional_sites` format and comment/string stripping; `Json.num`/`bool` sentinel instead of a thrown exception; S06-10 and S06-11 corrections; `Locale.ROOT` in the clean transfer-id formatting; flaky hexagonal audit test given a `Thread.yield()`; layered dead property removed; `ContractSuite` lifecycle methods made `protected` | FIXED |

Verification order and the results template: [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md).
