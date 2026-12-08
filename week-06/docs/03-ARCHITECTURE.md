# 03 - Architecture (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. The diagrams and tables describe the architecture read from the generated code and tests; nothing was compiled, started, tested or
measured. Numbers are PREDICTED, ILLUSTRATIVE, ESTIMATE or ASSUMPTION. Anything that depends on Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3, on ArchUnit 1.4.1,
on Maven resolution, on Docker or on PostgreSQL behaviour is UNVERIFIED or "verify on the Mac", with a check ID from [17 Verification](17-VERIFICATION.md). Every component
named "SIMULATED" stands for something that would be separate in production. Where the code and the generation brief disagree, this document describes the code and says so.
Message texts of errors are variant specific; only the HTTP status and the `error` code are contractual (17 section 8 item 6).

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [02 Setup](02-SETUP.md) | [04 Concepts](04-CONCEPTS.md) | [05 Notes](05-NOTES.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [07 Configuration](07-CONFIGURATION.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) |
[12 Security](12-SECURITY.md) | [14 Cloud mapping](14-CLOUD-MAPPING.md) | [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) |
[21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) | [22 Decision defense](22-DECISION-DEFENSE.md) | [ADR index](adr/README.md) | foundation:
[ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md),
[CLOUD_EQUIVALENCE](../../00-foundation/CLOUD_EQUIVALENCE.md), [TECHNOLOGY_DECISION_MATRIX](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)

Contents: 1 Drivers, 2 System context, 3 Containers and deployment, 4 The shared contract (HTTP, order of checks, error mapping, lab, fault seam, idempotency,
locking, money), 5 Layered, 6 Clean, 7 Hexagonal, 8 Onion, 9 Comparison (coupling, testability, transaction placement, persistence swap, size, order of checks and
writes), 10 The memory adapter: snapshot rollback and ordered locking, 11 The contract, the lab and the audit as design, 12 Honest trade-offs and when each variant is
the wrong choice, 13 Predictions and when they would be wrong, 14 Pattern-to-class mapping, 15 Where each architecture question is answered.

---

## 1. Architectural drivers

The week has one use case, built four times. The drivers are therefore about comparison, not about a business.

| Driver | Consequence for the design |
|---|---|
| The comparison must be fair | One use case (transfer money between two accounts), one HTTP contract, one shared black-box suite (`ContractSuite`, 48 declared tests), one fixture (`ACC-A` and `ACC-B`, 100000 minor units each), one lock order, one SQL shape (ADR-001, ADR-010) |
| Structure, not speed, is the lesson | No throughput or latency claim between variants anywhere; the four share the lock order and the SQL shape, so a difference would come from configuration, not architecture; every number in doc 11 is blank until measured (brief section 8) |
| Coupling must be countable | `tools/Compare.java` counts framework imports inside the inner rings, the places where a transaction is opened, interfaces, files and tests (ADR-015); it gives no verdict |
| A rule must be able to fail | ArchUnit rules live in an `ArchitectureRules` helper; each rule runs against production classes (must pass) and against a deliberately violating probe class (must fail) (ADR-009) |
| The transaction is the hardest placement question | Four different homes: a framework annotation in the service layer, a port owned by the use-case ring, a decorator in the composition root, a unit of work owned by the domain ring (ADR-007) |
| A rollback must be demonstrable, not claimed | A `FaultPoint` seam at two injection points (`AFTER_DEBIT`, `AFTER_CREDIT`) driven by `/lab/failure`; rollback is proven on memory (snapshot) and on PostgreSQL (real transaction) (ADR-011) |
| A replay must never move money twice | `Idempotency-Key` plus a SHA-256 fingerprint of the text from, to and amount joined by vertical bars; the lookup is repeated after the account locks (ADR-012) |
| Persistence must be swappable without touching the inside | `pocketbank.persistence` = `memory` or `jdbc` in clean, hexagonal, onion; layered is jdbc only on purpose (ADR-003, ADR-008) |
| Money must be exact | `long` minor units, INR only, `bigint` in PostgreSQL (ADR-002) |
| Safe by default | Loopback only, strict JSON, no secret in any file, `/lab/**` answers 404 unless `pocketbank.lab.enabled=true` (ADR-013, ADR-014) |

Quality attribute ranking for this week: changeability and testability of the business rules first, then correctness of the shared behaviour (the contract), then
operability of the lab, then speed (explicitly not measured).

---

## 2. System context (C4 level 1)

```mermaid
flowchart TB
    LEARNER["Learner (you) with curl, the scripts and the scenarios"]
    SUITE["Contract suite: ContractSuite run by JUnit inside each variant build (JDK HttpClient, no Spring)"]
    COMPARE["Compare tool: java tools/Compare.java (reads source text, writes nothing)"]
    subgraph BANK["PocketBank Architecture Lab (four independent Spring Boot applications, same HTTP contract)"]
        L["layered :20601"]
        C["clean :20602"]
        H["hexagonal :20603"]
        O["onion :20604"]
    end
    PG["PostgreSQL 16 (SIMULATED production database: one local container, four schemas)"]
    LEARNER -->|"HTTP /api/v1 and /lab (127.0.0.1 only)"| BANK
    SUITE -->|"the same 48 tests against each variant"| BANK
    COMPARE -->|"counts imports, interfaces, transaction sites"| BANK
    L -->|"jdbc only"| PG
    C -->|"jdbc or memory"| PG
    H -->|"jdbc or memory"| PG
    O -->|"jdbc or memory"| PG
```

The four applications never call each other. The only things they share are the contract (an HTTP specification, executable in `ContractSuite`), the schema text
(four copies of `db/schema.sql`, one per variant), and the PostgreSQL instance. The shared contract sources are compiled into each variant through the
`build-helper-maven-plugin` (UNVERIFIED, C-03; 17 section 8 item 8): the builds are independent but that source folder is a coupling point.

Actors and what they do:

| Actor | Role in the lab | Simulated by |
|---|---|---|
| Account holder Asha Rao (`ACC-A`) | Sends INR 100.00 (10000 minor units) to Bala Iyer | `curl` and `scripts/lib.sh` helpers |
| Account holder Bala Iyer (`ACC-B`) | Receives the money, can send money back | `curl` and the scenarios |
| Auditor | Reads `GET /audit/summary` and checks `balanced` | `curl` |
| Lab operator | Resets state, arms a failure point, reads `/lab/info` (only with `--lab`) | `scripts/reset.sh`, `scripts/start.sh --lab`, `curl` |
| Reviewer | Compares coupling, testability and transaction placement | `tools/Compare.java`, ArchUnit tests, this document |

---

## 3. Containers and deployment (C4 level 2)

```mermaid
flowchart TB
    subgraph MAC["One developer machine (macOS, Apple Silicon, ASSUMPTION): everything on 127.0.0.1"]
        subgraph JVM1["JVM 1: pocketbank-layered.jar :20601 (Spring MVC, JdbcClient, @Transactional)"]
            A1["layers: web, service, repository, model, config"]
        end
        subgraph JVM2["JVM 2: pocketbank-clean.jar :20602"]
            A2["rings: entity, usecase, adapter, framework"]
            M2["memory adapter (default): maps, global lock, snapshot"]
        end
        subgraph JVM3["JVM 3: pocketbank-hexagonal.jar :20603"]
            A3["hexagon: domain, application, adapters, bootstrap"]
            M3["memory adapter (default)"]
        end
        subgraph JVM4["JVM 4: pocketbank-onion.jar :20604"]
            A4["onion: core, application, infrastructure"]
            M4["memory adapter (default)"]
        end
        subgraph DOCKER["Docker Compose project pocketbank-w06 (SIMULATED production database)"]
            PG["PostgreSQL 16 :20605, database pocketbank, role pocketbank_app, schemas pb_layered, pb_clean, pb_hexagonal, pb_onion"]
        end
    end
    A1 -->|"jdbc, currentSchema=pb_layered"| PG
    A2 -.->|"pocketbank.persistence=jdbc"| PG
    A3 -.->|"pocketbank.persistence=jdbc"| PG
    A4 -.->|"pocketbank.persistence=jdbc"| PG
```

Deployment facts (code and compose file as written; behaviour UNVERIFIED until run, C-04, C-10):

| Item | Value |
|---|---|
| Ports | 20601 layered, 20602 clean, 20603 hexagonal, 20604 onion, 20605 PostgreSQL (rule `20000 + week*100 + n`, loopback only) |
| Artefacts | `variants/<name>/target/pocketbank-<name>.jar`, built by `bash scripts/build.sh` (four independent Maven builds, no parent POM, no aggregation) |
| Database | One database `pocketbank`, application role `pocketbank_app` (not a superuser, owner of the four schemas), the schema is chosen by the JDBC URL parameter `currentSchema` |
| Secrets | The role password is generated per `db-up.sh` into `.run/db-password` (mode 600) and passed only through the environment variable `PB_DB_PASSWORD`; never on a command line, in a URL, in a file of the repository or in a log |
| Persistence default | memory for clean, hexagonal, onion; jdbc for layered (the only value it accepts) |
| Lab | `pocketbank.lab.enabled=true` (`start.sh --lab`) exposes `/lab/**`; otherwise those paths answer 404 `not_found` |
| Start order | `bash scripts/db-up.sh` first (only when a jdbc run is needed), then `bash scripts/start.sh --variant V [--persistence jdbc or memory] [--lab]` |

The memory adapter is part of the JVM (no network, no persistence between restarts). That is why three of the four variants can run, be tested and be compared with
no database at all, and why layered cannot (it has no memory adapter): ADR-003.

---

## 4. The shared contract

Everything in this section is identical in all four variants. `ContractSuite` is its executable definition (48 declared tests, run once per variant through each
variant's `VariantContractTest`; see [10 Testing](10-TESTING.md)); the written definition is in [01 Requirements](01-REQUIREMENTS.md).

### 4.1 Endpoints and statuses

| Method and path | Success | Failures (status `error` code) |
|---|---|---|
| `GET /api/v1/accounts` | 200 `{"accounts":[{"id","holder","currency":"INR","balanceMinor"}]}` ordered by id | |
| `GET /api/v1/accounts/{id}` | 200 one account | 400 `invalid_account_id`, 404 `account_not_found` |
| `GET /api/v1/accounts/{id}/ledger` | 200 `{"accountId","entries":[{"transferId","direction","amountMinor","balanceAfterMinor"}]}` oldest first | 400 `invalid_account_id`, 404 `account_not_found` |
| `POST /api/v1/transfers` with header `Idempotency-Key` | 201 `{"transferId","fromAccount","toAccount","amountMinor","status":"COMPLETED","fromBalanceMinor","toBalanceMinor","createdAt"}`; a replay answers 200 with the SAME stored body and the header `Idempotent-Replay: true` | 400 `idempotency_key_required`, 400 `invalid_idempotency_key`, 400 `invalid_request`, 415 `unsupported_media_type`, 422 `invalid_amount`, 422 `same_account`, 404 `account_not_found`, 422 `insufficient_funds`, 422 `idempotency_key_reused`, 500 `transfer_failed` |
| `GET /api/v1/transfers/{id}` | 200 the transfer object | 404 `transfer_not_found` (also for an ill-formed id) |
| `GET /api/v1/audit/summary` | 200 `{"accounts","totalMinor","openingTotalMinor","balanced","transfers","ledgerEntries"}` | |
| `GET /actuator/health` | 200 `{"status":"UP"}` | |
| unknown path or method | | 404 `not_found`, 405 `method_not_allowed` |
| `POST /lab/reset`, `POST /lab/failure?at=` with NONE, AFTER_DEBIT or AFTER_CREDIT, `GET /lab/info` | 200 (only with `pocketbank.lab.enabled=true`) | 404 `not_found` when lab mode is off; 400 `invalid_request` for another `at` value |

Every error body is exactly `{"status":N,"error":"code","message":"text"}` in that field order. Success bodies list fields in the order above; the suite asserts the order on the raw
response text. The `transferId` is `TRF-` plus six digits (`^TRF-[0-9]{6}$`), the first after a reset is `TRF-000001`, `createdAt` is UTC ISO-8601 with seconds and `Z`.

### 4.2 Order of checks for `POST /api/v1/transfers`

```mermaid
flowchart TB
    S1["1 media type application/json, charset UTF-8 only (else 415)"]
    S2["2 strict JSON shape: object, exactly three known properties, no duplicate, amountMinor an integer in long range (else 400 invalid_request)"]
    S3["3 header Idempotency-Key present (else 400 idempotency_key_required), then valid 8..64 of A-Za-z0-9._- (else 400 invalid_idempotency_key)"]
    S4["4 amount in 1..100000000 (else 422 invalid_amount)"]
    S5["5 from differs from to (else 422 same_account)"]
    subgraph TX["inside the transaction"]
        S6["6 idempotency lookup: replay (200) or reuse (422 idempotency_key_reused)"]
        S7["7 accounts exist: from first, then to (else 404 account_not_found)"]
        S8["8 funds: balance >= amount, exactly the balance is allowed (else 422 insufficient_funds)"]
        S9["9 apply: debit, credit, transfer row, two ledger lines, fault points"]
    end
    S1 --> S2 --> S3 --> S4 --> S5 --> S6 --> S7 --> S8 --> S9
```

A malformed body is judged BEFORE the header: a request with a bad key and a bad body answers `invalid_request`. The suite proves the order with
`checksRunInTheDocumentedOrder` and `malformedBodyIsJudgedBeforeTheIdempotencyKey`. How strictly each variant sticks to the numbering inside the transaction differs in
three details (where the lock is taken, where the key format is judged, the order of the writes); section 9.6 lists them.

### 4.3 Error mapping

| Situation | Status | `error` | Raised by (layered) | Raised by (clean) | Raised by (hexagonal) | Raised by (onion) |
|---|---|---|---|---|---|---|
| Wrong media type | 415 | `unsupported_media_type` | `StrictBodyReader` | `RequestBodies` | `TransferRequestParser` | `BodyReader` |
| Bad JSON | 400 | `invalid_request` | `StrictBodyReader` | `RequestBodies` | `TransferRequestParser` | `BodyReader` |
| Key missing | 400 | `idempotency_key_required` | `TransferController.checkKey` | `TransferController` | `TransferPolicy.requireIdempotencyKey` | `TransferApplicationService.requireValidKey` |
| Key malformed | 400 | `invalid_idempotency_key` | `TransferController.checkKey` | `TransferRules.checkIdempotencyKey` | `TransferPolicy.requireIdempotencyKey` | `TransferApplicationService.requireValidKey` |
| Amount out of range | 422 | `invalid_amount` | `TransferService.validate` | `TransferRules.checkAmount` | `TransferPolicy.requireAmountInRange` | `TransferDomainService.validateRequest` |
| Same account | 422 | `same_account` | `TransferService.validate` | `TransferRules.checkDistinct` | `TransferPolicy.requireDistinctAccounts` | `TransferDomainService.validateRequest` |
| Unknown account | 404 | `account_not_found` | `TransferService.pick` or the id regex check | `TransferMoneyInteractor.pick` | `TransferMoneyService` (null from the map) | `TransferApplicationService.pick` |
| Insufficient funds | 422 | `insufficient_funds` | `TransferService.transfer` | `Account.debit` via `TransferRules.plan` | `TransferPolicy.requireFunds` | `TransferDomainService.plan` |
| Key reused | 422 | `idempotency_key_reused` | `TransferService.resolveKnown` | `TransferMoneyInteractor.applyOnce` | `TransferMoneyService.earlierResult` | `TransferApplicationService.outcomeOfExistingKey` |
| Anything unexpected | 500 | `transfer_failed` | `TransferController.guarded` wraps into `TransferFailedException` | `FailureKind.of` returns `TRANSFER_FAILED`, `TransferPresenter` answers | the web adapter's error mapping (17 section 8 item 20) | `TransferApplicationService.transfer` wraps into `TransferFailedException` |

The body of a 500 never shows an exception class or a stack; the suite asserts that the text contains neither `Exception` nor `at com.`.

### 4.4 Lab endpoints (design)

| Endpoint | Effect | Why it is in the design |
|---|---|---|
| `POST /lab/reset` | Restores `ACC-A` and `ACC-B` to 100000, deletes all transfers, ledger lines and stored keys, restarts the transfer sequence at 1, disarms the failure point; answers `{"status":"reset","accounts":2}` | Every contract test starts from the same fixture without restarting a JVM |
| `POST /lab/failure?at=` | Arms `AFTER_DEBIT`, `AFTER_CREDIT` or disarms with `NONE`; answers `{"failureAt":"..."}`; any other value is 400 `invalid_request` and leaves the point alone | Makes a mid-transfer failure reproducible, so a rollback can be asserted instead of imagined |
| `GET /lab/info` | `{"variant","persistence","transactionPlacement","failureAt","labEnabled"}` | The variant states its own transaction placement; the contract compares that text (see 5.5, 6.5, 7.5, 8.5) |

The lab endpoints exist only with `pocketbank.lab.enabled=true`; with the flag off, `/lab/**` answers 404 `not_found` in the contract error body (a small
`LabDisabledController` in layered, hexagonal and onion, the framework's own 404 path in clean; scenario S06-11 checks the behaviour, not the mechanism). They have no token:
loopback binding enforced by `StartupChecks` and the flag are the only protection (17 section 8 item 5, [12 Security](12-SECURITY.md), ADR-014).

### 4.5 The fault seam

One tiny abstraction exists in every variant with the same shape, and each variant puts it in its own inner ring (ADR-011):

| Variant | Seam type | Lives in | Implemented by | Exception thrown |
|---|---|---|---|---|
| layered | `service.FaultPoint` (`void reach(FailurePoint point)`) | service layer | `config.LabFaultPoint` | `model.InjectedFailureException` (a `TransferFailedException`) |
| clean | `usecase.FaultPoint` | use-case ring | `framework.config.LabFaultPoint` | `framework.config.InjectedFailureException` |
| hexagonal | `application.port.out.FaultPort` (output port) | application core | `adapter.out.fault.LabFaultAdapter` | `domain.InjectedFailureException` |
| onion | `core.repository.FaultPoint` | domain-services ring | `infrastructure.config.LabFaultPoint` | `infrastructure.config.InjectedFailureException` |

The transfer code calls `reach(AFTER_DEBIT)` after the debit side was applied and before the credit side, and `reach(AFTER_CREDIT)` after both sides and both ledger lines
were applied but before the transaction commits. While a point is armed EVERY transfer that passes validation reaches it, answers 500 `transfer_failed`, and nothing
is persisted (balances, ledger, transfer row and idempotency key are rolled back, so a retry of the same key after `NONE` succeeds). The seam is an interface with a
no-op default (disarmed), so production code carries no `if (lab)` branch. A replay returns before the injection point (17 section 8 item 20).

### 4.6 Idempotency

The key is the client's `Idempotency-Key`; the fingerprint is the lower-case hex SHA-256 of the text `from|to|amount` (`IdempotencyHasher` in layered and onion,
`RequestFingerprint` in clean, `TransferPolicy.requestHash` in hexagonal). Two requests with the same meaning have the same fingerprint whatever the JSON text looked
like (`replayIsDecidedByTheRequestNotByItsText`). Same key and same fingerprint: 200 and the stored body, no money moves. Same key and another fingerprint: 422
`idempotency_key_reused`. A failed transfer stores no key. The lookup runs inside the transaction and is repeated after the account locks in all four variants (layered,
hexagonal and onion: lookup, lock, lookup; clean: lock, lookup), so a duplicate that waited for the lock finds the committed transfer and is a replay, not
`insufficient_funds` (17 section 8 item 24). The unique constraint on `transfers.idempotency_key` is the last arbiter; a violation is translated into a variant-owned
race exception and answered by re-reading the winner in a NEW transaction (the old one is aborted):

| Variant | Race exception | Translated in | Recovery done by |
|---|---|---|---|
| layered | `model.IdempotencyRaceException` | `TransferRepository.insert` (`UniqueViolations`) | `TransferController.executeWithRaceRecovery` calls `TransferService.replayAfterRace` through the proxy (a declarative transaction can only be restarted from outside the proxy) |
| clean | `usecase.DuplicateIdempotencyKeyException` | `JdbcTransferGateway.insert` (SQLSTATE 23505) | `TransferMoneyInteractor.attempt` runs the unit once more |
| hexagonal | `application.port.out.IdempotencyRaceException` | `JdbcTransferStoreAdapter` | `TransactionalTransferUseCase.transfer` runs the delegate once more |
| onion | `core.repository.DuplicateIdempotencyKeyException` | `JdbcTransferRepository` | `TransferApplicationService.execute` runs `replayAfterRace` in a fresh unit of work |

This is a first, small example of the week's theme: the same behaviour sits in a different class depending on where the transaction lives. Layered must recover in the
web layer because the transaction ended when the exception left the proxy.

### 4.7 Locking, money, time

- Locking: every adapter locks the two accounts of a transfer in ASCENDING id order, so opposite transfers cannot deadlock. jdbc: ONE statement
  `SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE`; memory: one global `ReentrantLock` around the whole unit. Section 10 has the detail and one observation.
- Money: `long` minor units (1 INR = 100), currency constant `INR`, valid amount 1..100000000 (INR 1,000,000.00), `bigint` in PostgreSQL, a JSON number in the API,
  never `double` (ADR-002). The fixture total is always 200000.
- Time: a `Clock` bean (`Clock.systemUTC()`) is handed to the transfer code; `createdAt` is truncated to seconds, so the body can be compared byte for byte on a replay.
- Isolation: PostgreSQL default READ COMMITTED with row locks; no serialization-failure retry (17 section 8 item 10; Week 03 has the real isolation work).

---

## 5. The layered variant (`variants/layered`, port 20601, jdbc only)

Classic n-tier with downward dependencies. The point of the variant: business logic sits in the service layer and uses the data layer's CONCRETE classes; the transaction is a
framework annotation; there is no inner circle that is free of Spring or JDBC. It is deliberately the "before" picture, not a straw man: it is the shape most Spring tutorials
produce, and it is perfectly serviceable at this size (17 section 8 item 1).

### 5.1 Package map

| Package | Files | Role | Notable classes |
|---|---|---|---|
| `com.senior.pocketbank` | 1 | Root | `PocketBankApplication` |
| `web` | 11 | HTTP | `TransferController`, `AccountController`, `AuditController`, `LabController`, `LabDisabledController`, `StrictBodyReader`, `ApiExceptionHandler`, `ApiError`, `ApiException`, `Responses`, `TransferRequest` |
| `service` | 7 | Business logic and orchestration | `TransferService` (`@Service`, `@Transactional`), `AccountService`, `AuditService`, `IdempotencyHasher`, `FaultPoint`, `FailurePoint`, `StartupChecks` |
| `repository` | 5 | Data access, concrete classes, NO interfaces | `AccountRepository`, `TransferRepository`, `LedgerRepository` (all `@Repository` over `JdbcClient`), `SchemaInitializer`, `UniqueViolations` |
| `model` | 19 | Passive data and business exceptions | `Account`, `TransferRecord`, `LedgerEntry` (records), `Ids`, `PocketBankException` and its subclasses, `InjectedFailureException` |
| `config` | 3 | Wiring | `AppConfig` (clock, strict `JsonMapper`), `LabFaultPoint`, `PocketBankProperties` |

46 main files. The package map in the brief lists the same packages; the code adds `web.StrictBodyReader`, `web.LabDisabledController`, `repository.UniqueViolations`,
`service.AuditService` and `model.IdempotencyRaceException` (support classes).

### 5.2 Dependency direction

```mermaid
flowchart TB
    WEB["web (controllers, StrictBodyReader, ApiExceptionHandler)"]
    SERVICE["service (TransferService @Transactional, AccountService, AuditService, FaultPoint, StartupChecks)"]
    REPO["repository (AccountRepository, TransferRepository, LedgerRepository: concrete, JdbcClient)"]
    MODEL["model (records, Ids, exceptions)"]
    CONFIG["config (AppConfig, LabFaultPoint, PocketBankProperties)"]
    SPRING["org.springframework: tx, jdbc, stereotype, web"]
    WEB -->|"calls"| SERVICE
    SERVICE -->|"uses the concrete classes"| REPO
    WEB --> MODEL
    SERVICE --> MODEL
    REPO --> MODEL
    CONFIG -->|"LabFaultPoint implements service.FaultPoint"| SERVICE
    WEB -->|"LabController reads LabFaultPoint and properties"| CONFIG
    SERVICE ==>|"10 Spring imports in 4 service files (PREDICTED Compare count)"| SPRING
    REPO ==> SPRING
    WEB ==> SPRING
```

Every arrow points down or to the side; nothing points up. Look at the thick arrows: the business layer (`service`) imports Spring directly, and it holds three concrete data
classes. ArchUnit enforces the downward direction, not the absence of Spring in `service`: that absence of a rule is the finding of the week.

### 5.3 The transfer flow: where the transaction opens and closes

```mermaid
sequenceDiagram
    autonumber
    participant Client as Client (curl)
    participant TC as TransferController (web)
    participant Proxy as Spring transaction proxy of TransferService
    participant TS as TransferService.transfer (service)
    participant AR as AccountRepository
    participant TR as TransferRepository
    participant LR as LedgerRepository
    participant FP as LabFaultPoint
    participant DB as PostgreSQL 16 (SIMULATED)
    Client->>TC: POST /api/v1/transfers, Idempotency-Key, body
    TC->>TC: media type, strict JSON, key present and valid
    TC->>Proxy: transfers.transfer(command)
    Note over Proxy,DB: BEGIN declared by @Transactional on transfer (default propagation, rollback on RuntimeException)
    Proxy->>TS: transfer(command)
    TS->>TS: validate amount range, then same account (static, plain Java)
    TS->>TR: findByKey(key) FIRST idempotency lookup
    alt key known
        TR-->>TS: stored transfer
        TS-->>Proxy: replay, or IdempotencyKeyReusedException if the hash differs
    else key new
        TS->>AR: lockForUpdate(from, to) one statement, ORDER BY id, FOR UPDATE
        AR->>DB: SELECT ... WHERE id IN (a, b) ORDER BY id FOR UPDATE
        TS->>TR: findByKey(key) SECOND lookup under the locks
        TS->>TS: funds check, compute new balances
        TS->>AR: updateBalance(source)
        TS->>FP: reach(AFTER_DEBIT) FAILURE POINT 1
        TS->>AR: updateBalance(target)
        TS->>TR: nextId() then insert(record) (unique key on idempotency_key)
        TS->>LR: insert DEBIT line, insert CREDIT line
        TS->>FP: reach(AFTER_CREDIT) FAILURE POINT 2
        TS-->>Proxy: TransferResult(record, replayed=false)
    end
    alt returned normally
        Note over Proxy,DB: COMMIT
        Proxy-->>TC: result
        TC-->>Client: 201 (or 200 with Idempotent-Replay: true)
    else any RuntimeException left the method
        Note over Proxy,DB: ROLLBACK (balances, transfer row, ledger lines, idempotency key)
        Proxy-->>TC: exception
        TC-->>Client: 500 transfer_failed (an unexpected exception is wrapped by guarded), or the business status
    end
```

Reading notes. The transaction is invisible in `TransferService` except for one annotation. The idempotency check is the first read after validation and again right after the
locks. The failure points sit between the writes, so a throw at point 1 leaves the debit applied inside an open transaction, and the rollback is what undoes it. On a unique
violation (`IdempotencyRaceException`) the transaction is already rolled back when the exception reaches the controller, which then calls `replayAfterRace` through the proxy.

### 5.4 ArchUnit rules and probes (`ArchitectureRules`, `ArchitectureTest` 7 tests, `ArchitectureViolationProbeTest` 5 tests)

| Rule | What it says | Probe class (test-only) that must fail it |
|---|---|---|
| `layeredDependenciesPointDownward` | `layeredArchitecture()` with optional layers Web, Service, Repository, Model, Config; Web accessed by nobody, Config only by Web, Service only by Web and Config, Repository only by Service, Model by Web, Service, Repository, Config | `service.probe.ServiceUsesWebProbe` (imported together with the accessed `web.ApiError`: the rule judges the accessed side, 17 section 8 item 17) |
| `webMustNotDependOnRepository` | no class in `web..` depends on `repository..` | `web.probe.WebUsesRepositoryProbe` |
| `repositoryAndModelMustNotDependOnWeb` | no class in `repository..` or `model..` depends on `web..` | `repository.probe.RepositoryUsesWebProbe` |
| `layerPackagesAreFreeOfCycles` | `slices().matching("com.senior.pocketbank.(*)..")` free of cycles | `service.probe.CycleServiceProbe` and `repository.probe.CycleRepositoryProbe` (both ends imported) |
| `modelMustNotDependOnSpring` | no class in `model..` depends on `org.springframework..` | `model.probe.ModelUsesSpringProbe` |

`ArchitectureTest` adds two guard tests (the production classes are really imported, the probes are not) to the five rules. What the rules do NOT say is the point: nothing forbids `service`
from importing Spring or from holding a concrete repository.

### 5.5 Transaction placement

`/lab/info` says `declarative @Transactional on the service layer`. The annotation is on `TransferService.transfer` (read-write), on `TransferService.replayAfterRace` and `find`
(read only), on the four public methods of `AccountService`, and on `AuditService.summary` (read only, `REPEATABLE READ`). The Compare tool is predicted to list eight uses in
three files (`TransferService`, `AccountService`, `AuditService`; section 9.5). Consequence: rollback is tied to the JDBC transaction manager, which is exactly why a memory adapter
does not fit (its state is not part of any Spring transaction): `StartupChecks` refuses `pocketbank.persistence=memory` with an explanatory message (check C-16; ADR-003, ADR-007).

### 5.6 What this variant costs and gives

Gives: the fewest classes (46 main files, one interface), the shortest path from controller to SQL, nothing to wire by hand (component scanning), and a transaction that is one
annotation. Costs: `TransferService` cannot be built without a `JdbcClient` behind three concrete repositories, so its rules (lock order, funds, replay, rollback) are exercised only
through the contract suite and `TransferServiceJdbcAdapterTest` against a real PostgreSQL (skipped without `PB_DB_PASSWORD`); only the static pieces (`validate`, `IdempotencyHasher`,
`Ids`) are plain. Swapping the persistence means rewriting the repositories AND touching the service. The race recovery had to move into the controller.

---

## 6. The clean variant (`variants/clean`, port 20602, jdbc and memory)

Concentric circles: entities, use cases, interface adapters, frameworks and drivers. The dependency rule: source code dependencies point inward only. The use case owns two
kinds of boundary: an INPUT boundary (`TransferMoney`) that the controller calls and an OUTPUT boundary (`TransferOutputBoundary`) that the interactor calls and the web presenter implements.

### 6.1 Package map

| Package (ring) | Files | Role | Notable classes |
|---|---|---|---|
| `com.senior.pocketbank` | 1 | Root | `PocketBankApplication` |
| `entity` (innermost) | 17 | Pure Java business objects and rules | `Account` (immutable, `debit`/`credit`, never negative), `TransferRecord`, `LedgerEntry`, `TransferRules`, `RequestFingerprint`, `Identifiers`, `Fixture`, `DomainException` and its subclasses |
| `usecase` | 23 | Application rules, boundaries | input boundary `TransferMoney`, interactor `TransferMoneyInteractor`, `TransferOutputBoundary`, `GetAccounts`, `GetAccount`, `GetLedger`, `GetTransfer`, `GetAuditSummary`, gateways `AccountGateway`, `TransferGateway`, `LedgerGateway`, `FixtureGateway`, `TransactionBoundary`, `FaultPoint`, `FailurePoint`, `FailureKind`, request and response models |
| `adapter.web` | 13 | Interface adapter, HTTP | `TransferController`, `TransferPresenter implements TransferOutputBoundary`, `AccountController`, `AuditController`, `RequestBodies`, `ApiErrors`, `ApiExceptionHandler`, `Views`, `WebReply`, `WebJson`, `Responses` |
| `adapter.persistence.jdbc` | 5 | Interface adapter, PostgreSQL | `JdbcAccountGateway`, `JdbcTransferGateway`, `JdbcLedgerGateway`, `JdbcFixtureGateway`, `SchemaInitializer` |
| `adapter.persistence.memory` | 7 | Interface adapter, in-process | `MemoryStore` (lock and snapshot), `MemoryState`, `MemoryAccountGateway`, `MemoryTransferGateway`, `MemoryLedgerGateway`, `MemoryFixtureGateway`, `MemoryTransactionBoundary` |
| `framework.config` (outermost, composition root) | 7 | Wiring, lab, startup | `WiringConfig`, `SpringTransactionBoundary`, `LabController`, `LabFaultPoint`, `StartupChecks`, `PocketBankProperties`, `InjectedFailureException` |

73 main files, 8 interfaces (`TransferMoney`, `TransferOutputBoundary`, `TransactionBoundary`, `AccountGateway`, `TransferGateway`, `LedgerGateway`, `FixtureGateway`, `FaultPoint`).
The brief's package map names `adapter.web`, `adapter.persistence.jdbc|memory` and `framework`; the code puts the framework ring in the sub-package `framework.config`.

### 6.2 Dependency direction

```mermaid
flowchart TB
    FW["framework.config: WiringConfig, SpringTransactionBoundary, LabController, StartupChecks (composition root)"]
    WEB["adapter.web: TransferController, TransferPresenter, ApiErrors"]
    JDBC["adapter.persistence.jdbc: Jdbc*Gateway, SchemaInitializer"]
    MEM["adapter.persistence.memory: Memory*Gateway, MemoryStore, MemoryTransactionBoundary"]
    UC["usecase: TransferMoneyInteractor, TransferMoney, TransferOutputBoundary, gateways, TransactionBoundary, FaultPoint"]
    ENT["entity: Account, TransferRules, RequestFingerprint, exceptions (java.* only)"]
    FW -->|"creates and wires"| WEB
    FW --> JDBC
    FW --> MEM
    FW --> UC
    WEB -->|"calls the input boundary, implements the output boundary"| UC
    JDBC -->|"implements the gateways"| UC
    MEM -->|"implements the gateways and TransactionBoundary"| UC
    UC --> ENT
    WEB --> ENT
    JDBC --> ENT
    MEM --> ENT
```

No arrow leaves the `usecase` and `entity` boxes towards an outer ring. The web adapter and the two persistence adapters do not point at each other, and the jdbc and memory adapters are
independent alternatives. Spring, Jackson and the servlet API appear only in the four outer boxes.

### 6.3 The transfer flow: where the transaction opens and closes

```mermaid
sequenceDiagram
    autonumber
    participant Client as Client (curl)
    participant TC as TransferController (adapter.web)
    participant TP as TransferPresenter (adapter.web)
    participant TMI as TransferMoneyInteractor (usecase)
    participant TB as TransactionBoundary (SpringTransactionBoundary or MemoryTransactionBoundary)
    participant AG as AccountGateway
    participant TG as TransferGateway
    participant LG as LedgerGateway
    participant FP as FaultPoint (LabFaultPoint)
    Client->>TC: POST /api/v1/transfers
    TC->>TC: media type, strict JSON, key header present
    TC->>TMI: execute(request, new TransferPresenter)
    TMI->>TMI: TransferRules: key format, amount range, distinct accounts (BEFORE any transaction)
    TMI->>TB: execute(() -> applyOnce(request))
    Note over TB,LG: BEGIN (TransactionTemplate on jdbc, global lock plus snapshot on memory)
    TB->>TMI: work.get() runs applyOnce
    TMI->>AG: lockForUpdate(from, to) FIRST in the unit, ascending id order
    TMI->>TG: findByIdempotencyKey(key) IDEMPOTENCY CHECK (once, after the lock)
    alt key known
        TG-->>TMI: stored transfer (replay, or IdempotencyKeyReusedException)
    else key new
        TMI->>TMI: TransferRules.plan(from, to, amount) funds rule in Account.debit
        TMI->>AG: save(debited)
        TMI->>FP: reach(AFTER_DEBIT) FAILURE POINT 1
        TMI->>AG: save(credited)
        TMI->>TG: nextId(), insert(record)
        TMI->>LG: append(debit), append(credit)
        TMI->>FP: reach(AFTER_CREDIT) FAILURE POINT 2
    end
    alt work returned
        Note over TB,LG: COMMIT
        TB-->>TMI: Outcome
        TMI->>TP: presentSuccess or presentReplay
    else any RuntimeException
        Note over TB,LG: ROLLBACK (jdbc rollback, or the snapshot is swapped back)
        TB-->>TMI: the same exception, unchanged
        TMI->>TP: presentFailure(FailureKind.of(e)) so a storage or injected failure is TRANSFER_FAILED
    end
    TC->>TP: reply()
    TC-->>Client: 201, or 200 plus Idempotent-Replay, or the error body
```

Reading notes. The interactor opens and closes the scope by calling a port it owns, so the transaction is visible in the use case as one line, `transactions.execute(() -> applyOnce(request))`,
and invisible as a technology. The idempotency lookup happens exactly once per run, after the lock (that is why the second-lookup step the other variants need is absent). The use case never throws
to the controller for a business or storage failure: it reports to the output boundary. A duplicate-key race (`DuplicateIdempotencyKeyException` from the jdbc gateway) makes the interactor run the whole unit once more.

### 6.4 ArchUnit rules and probes (`ArchitectureTest` 10 tests, `ArchitectureViolationProbeTest` 15 tests)

| Rule | What it says | Probe(s) that must fail it |
|---|---|---|
| R1 `entityDependsOnlyOnJava` | entity depends only on `java..` and itself | `entity.probe.usecasedep.EntityDependsOnUsecaseProbe`, `entity.probe.jakartause.EntityUsesJakartaProbe` |
| R2 `usecaseDependsOnlyOnEntityAndJava` | usecase depends only on entity, usecase, `java..` | `usecase.probe.adapterdep.UsecaseDependsOnAdapterProbe`, `usecase.probe.springuse.UsecaseUsesSpringProbe` |
| R3 `adaptersDependInwardOrOnLibraries` | adapter depends on adapter, usecase, entity, `java..`, `javax..`, `jakarta..`, Spring, slf4j, Jackson only | `adapter.web.probe.applicationdep.WebDependsOnApplicationProbe` (names the root application class) |
| R4a `webDoesNotDependOnPersistence` | `adapter.web` does not use `adapter.persistence` | `adapter.web.probe.persistencedep.WebDependsOnPersistenceProbe` |
| R4b `persistenceDoesNotDependOnWeb` | the reverse | `adapter.persistence.memory.probe.webdep.PersistenceDependsOnWebProbe` |
| R4c `jdbcDoesNotDependOnMemory` | jdbc adapter does not use memory adapter | `adapter.persistence.jdbc.probe.memorydep.JdbcDependsOnMemoryProbe` |
| R4d `memoryDoesNotDependOnJdbc` | memory adapter does not use jdbc adapter | `adapter.persistence.memory.probe.jdbcdep.MemoryDependsOnJdbcProbe` |
| R5 `frameworkIsReferencedOnlyFromFrameworkAndRoot` | nothing outside `framework` and the root class depends on `framework` | `adapter.web.probe.frameworkdep.WebUsesFrameworkProbe` |
| R6 `innerRingsHaveNoFrameworkImports` | no `org.springframework`, `jakarta`, `java.sql`, `javax.sql` in entity and usecase | `usecase.probe.springuse.UsecaseUsesSpringProbe`, `usecase.probe.sqluse.UsecaseUsesJavaSqlProbe`, `entity.probe.jakartause.EntityUsesJakartaProbe` |

One probe test documents why R6 exists next to R2: `r2AcceptsTheJavaSqlProbeBecauseOnlyR6CatchesIt` (`java.sql` lives under `java..`, so R2 lets it through). Another proves that the probe
packages are absent from a `DoNotIncludeTests` import. `ArchitectureTest` has a guard (`somethingWasImported`, more than 50 production classes) and nine rule tests.

### 6.5 Transaction placement

`/lab/info` says `use case calls the TransactionBoundary port (owned by the use-case ring)`. The interface `usecase.TransactionBoundary` is `<T> T execute(Supplier<T> work)`. The scope is decided
by the interactor (the lookup, locks and apply steps) and by `GetAuditSummary` (the reads). The mechanism is decided by the outer rings: `framework.config.SpringTransactionBoundary`
(a `TransactionTemplate`, default propagation, database default isolation) for jdbc and `adapter.persistence.memory.MemoryTransactionBoundary` for memory. The Compare tool is predicted to find
`TransactionTemplate` in exactly one file, `SpringTransactionBoundary` (two lines: the field and the constructor).

### 6.6 What this variant costs and gives

Gives: the use case is a plain class with constructor-injected ports; `TransferMoneyInteractorPlainTest` (29 tests) runs the whole rule set including rollback against a hand-written `FakeBank`
without Spring or a database; the entities enforce their own invariants (`Account` refuses a negative balance and `debit` raises `InsufficientFundsException`); swapping memory for jdbc changes no line in
`entity`, `usecase` or `adapter.web` (C-15). Costs: the most files of the four (73), eight interfaces, the presenter ceremony (a per-request object that collects the reply and a three-method
output boundary for what a controller could do with a return value), a `FailureKind` enum that exists only to keep HTTP out of the use case, and a deviation from the brief's sketch: `execute` returns void and takes the
presenter per call (17 section 8 item 16).

---

## 7. The hexagonal variant (`variants/hexagonal`, port 20603, jdbc and memory)

Ports and adapters. The application core (domain model plus application services) is isolated. Driving adapters call input ports; driven adapters implement output ports. The transaction is
NOT in the core: a decorator on the input port, applied in the composition root, wraps the plain service.

### 7.1 Package map

| Package | Files | Role | Notable classes |
|---|---|---|---|
| `com.senior.pocketbank` | 1 | Root | `PocketBankApplication` |
| `domain` | 7 | The model and the static rules | `Account`, `Transfer`, `LedgerEntry`, `TransferPolicy` (static rules, request hash), `DomainException`, `InjectedFailureException`, `Fixture` |
| `application.port.in` | 5 | Input ports (driving side) | `TransferMoneyUseCase` (with `Command` and `Result` records), `QueryAccountsUseCase`, `QueryTransferUseCase`, `AuditUseCase`, `TransferView` |
| `application.port.out` | 8 | Output ports (driven side), NO transaction port | `LoadAccountsPort`, `SaveAccountsPort`, `TransferStorePort`, `LedgerPort`, `FixturePort`, `FaultPort`, `FailurePoint`, `IdempotencyRaceException` |
| `application.service` | 5 | Plain application services, no annotation | `TransferMoneyService implements TransferMoneyUseCase`, `QueryAccountsService`, `QueryTransferService`, `AuditService`, `Views` |
| `adapter.in.web` | 9 | Driving adapter | `TransferController`, `AccountController`, `AuditController`, `TransferRequestParser`, `StrictJsonMapper`, `ApiExceptionHandler`, `ApiError`, `ApiException`, `JsonResponses` |
| `adapter.out.persistence.jdbc` | 5 | Driven adapter, PostgreSQL | `JdbcAccountAdapter`, `JdbcTransferStoreAdapter`, `JdbcLedgerAdapter`, `JdbcFixtureAdapter`, `SchemaInitializer` |
| `adapter.out.persistence.memory` | 6 | Driven adapter, in-process | `MemoryStore`, `MemoryState`, `MemoryAccountAdapter`, `MemoryTransferStoreAdapter`, `MemoryLedgerAdapter`, `MemoryFixtureAdapter` |
| `adapter.out.fault` | 1 | Driven adapter, failure seam | `LabFaultAdapter implements FaultPort` |
| `bootstrap` (composition root) | 12 | Wiring, decorators, lab, startup | `UseCaseConfig`, `PersistenceConfig`, `TransactionalTransferUseCase`, `TransactionalAuditUseCase`, `TransactionExecutor`, `SpringTransactionExecutor`, `MemoryTransactionExecutor`, `LabController`, `LabDisabledController`, `StartupChecks`, `PocketBankProperties`, `WebConfig` |

59 main files, 11 interfaces (4 input ports, 6 output ports, plus `TransactionExecutor` in `bootstrap`, which is a mechanism of the composition root, not a port of the core). The `application.port.out`
package holds `FailurePoint` and `IdempotencyRaceException` beside the ports because they are part of the port contracts.

### 7.2 Dependency direction

```mermaid
flowchart TB
    BOOT["bootstrap: UseCaseConfig, PersistenceConfig, decorators, executors, LabController (composition root)"]
    IN["adapter.in.web: controllers, TransferRequestParser, ApiExceptionHandler"]
    PIN["application.port.in: TransferMoneyUseCase, QueryAccountsUseCase, ..."]
    SVC["application.service: TransferMoneyService (plain class)"]
    POUT["application.port.out: LoadAccountsPort, SaveAccountsPort, TransferStorePort, LedgerPort, FaultPort"]
    DOM["domain: Account, Transfer, TransferPolicy (java.* only)"]
    OUTP["adapter.out.persistence.jdbc and .memory"]
    OUTF["adapter.out.fault: LabFaultAdapter"]
    BOOT -->|"wires and decorates"| SVC
    BOOT --> IN
    BOOT --> OUTP
    BOOT --> OUTF
    IN -->|"calls"| PIN
    SVC -->|"implements"| PIN
    SVC -->|"uses"| POUT
    SVC --> DOM
    OUTP -->|"implements"| POUT
    OUTF -->|"implements"| POUT
    OUTP --> DOM
    OUTF --> DOM
    PIN --> DOM
    POUT --> DOM
```

The hexagon is `domain` plus `application`. A driving adapter sees only `application.port.in` (and the domain exceptions); a driven adapter sees only `application.port.out` and the domain. The
application core never imports an adapter, Spring or JDBC. `bootstrap` is the only place that knows everything.

### 7.3 The transfer flow: where the transaction opens and closes

```mermaid
sequenceDiagram
    autonumber
    participant Client as Client (curl)
    participant TC as TransferController (adapter.in.web)
    participant DEC as TransactionalTransferUseCase (bootstrap decorator)
    participant EX as TransactionExecutor (Spring or Memory)
    participant SVC as TransferMoneyService (application.service)
    participant TS as TransferStorePort
    participant LA as LoadAccountsPort and SaveAccountsPort
    participant LP as LedgerPort
    participant FP as FaultPort (LabFaultAdapter)
    Client->>TC: POST /api/v1/transfers
    TC->>TC: media type, strict JSON shape (key is NOT judged here)
    TC->>DEC: transfer(command) through the input port
    DEC->>EX: inTransaction(() -> delegate.transfer(command))
    Note over EX,LP: BEGIN opened by the decorator (outside the core), BEFORE any rule runs
    EX->>SVC: transfer(command)
    SVC->>SVC: TransferPolicy: key present and valid, amount, distinct accounts
    SVC->>TS: findByIdempotencyKey(key) FIRST idempotency lookup
    alt key known
        TS-->>SVC: stored transfer (replay, or IdempotencyKeyReused)
    else key new
        SVC->>LA: loadPairForUpdate(from, to) ascending id order
        SVC->>TS: findByIdempotencyKey(key) SECOND lookup under the locks
        SVC->>SVC: both accounts present, TransferPolicy.requireFunds, debit and credit values
        SVC->>TS: nextTransferId(), saveTransfer(transfer) transfer row FIRST
        SVC->>LA: saveAccount(debited)
        SVC->>FP: reach(AFTER_DEBIT) FAILURE POINT 1
        SVC->>LA: saveAccount(credited)
        SVC->>LP: append(debit), append(credit)
        SVC->>FP: reach(AFTER_CREDIT) FAILURE POINT 2
    end
    alt returned
        Note over EX,LP: COMMIT
        EX-->>DEC: Result
        DEC-->>TC: Result
        TC-->>Client: 201 or 200 plus Idempotent-Replay
    else RuntimeException
        Note over EX,LP: ROLLBACK, and for IdempotencyRaceException the decorator runs the delegate once more in a new transaction
        EX-->>DEC: exception, unchanged
        DEC-->>TC: exception
        TC-->>Client: mapped by ApiExceptionHandler (business status, or 500 transfer_failed)
    end
```

Reading notes. The service contains no transaction code and no `try`: it simply throws. The decorator is four lines (`executor.inTransaction(() -> delegate.transfer(command))`, plus the one retry on
`IdempotencyRaceException`). The write order differs from layered and clean: the transfer row goes first, so a concurrent duplicate key fails before any balance was touched. The first lookup happens
BEFORE the account lock (a replay never needs the lock), and the second lookup after it.

### 7.4 ArchUnit rules and probes (`ArchitectureTest` 11 tests, `ArchitectureViolationProbeTest` 15 tests)

| Rule | What it says | Probe(s) |
|---|---|---|
| R1 `domainDependsOnlyOnJava` | `classes().that().resideInAPackage("..domain..").should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..domain..")` | `domain.probe.DomainUsesApplication` |
| R2 `applicationDependsOnlyOnDomainAndJava` | application depends only on `java..`, domain, application | `application.probe.ApplicationUsesAdapter` |
| R3 `coreHasNoFrameworkJakartaOrSqlImports` | no Spring, jakarta, `java.sql`, `javax.sql` in domain and application | `domain.probe.DomainUsesSql`, `application.probe.ApplicationUsesSpring` |
| R4 `inputAdaptersUseOnlyInputPorts` | `adapter.in` does not depend on `application.port.out`, `application.service`, `adapter.out`, `bootstrap` (a deny list) | `adapter.in.web.probe.WebUsesOutputPort`, `WebUsesService`, `WebUsesPersistenceAdapter`, `WebUsesBootstrap` |
| R5 `outputAdaptersDependOnlyOnOutputPortsAndDomain` | `adapter.out` depends only on `java..`, `javax..`, Spring, domain, `application.port.out`, `adapter.out` | `adapter.out.persistence.jdbc.probe.JdbcUsesService` |
| R6a `jdbcAdaptersDoNotUseMemoryAdapters` | jdbc does not use memory | `...jdbc.probe.JdbcUsesMemory` |
| R6b `memoryAdaptersDoNotUseJdbcAdapters` | memory does not use jdbc | `...memory.probe.MemoryUsesJdbc` |
| R7 `faultAdapterIsIndependent` | `adapter.out.fault` does not use persistence adapters, `adapter.in`, `bootstrap` | `adapter.out.fault.probe.FaultUsesPersistence` |
| R8 `persistenceAdaptersDoNotUseOtherAdapters` | persistence adapters do not use the fault adapter, `adapter.in`, `bootstrap` | `...memory.probe.PersistenceUsesFault` |
| R9 `onlyBootstrapDependsOnBootstrap` | nothing outside `bootstrap` and the root depends on `bootstrap` | `adapter.out.fault.probe.FaultUsesBootstrap` |
| R10 `noCyclesBetweenTopLevelPackages` | `slices().matching("com.senior.pocketbank.(*)..")` free of cycles | `domain.probe.CycleDomainSide` with `application.probe.CycleApplicationSide` (both ends imported) |

The probe test asserts that the violation report names the probe class (it also rules out a rule that fails for an unrelated reason such as an empty selection), except for the cycle rule, which only asserts
that it fails. R4 is a deny list: it names what a driving adapter may not touch; "uses only the input ports" is the intent, not a positive whitelist (R5 is a whitelist).

### 7.5 Transaction placement

`/lab/info` says `decorator on the input port, applied in the composition root`. `bootstrap.UseCaseConfig.transferMoneyUseCase` builds `new TransferMoneyService(...)` and returns it wrapped in
`new TransactionalTransferUseCase(plain, executor)`; the audit port is wrapped the same way in `TransactionalAuditUseCase` (read-only, `REPEATABLE READ` on jdbc). The `TransactionExecutor` interface
and its two implementations (`SpringTransactionExecutor` with two `TransactionTemplate`s, `MemoryTransactionExecutor` over the store) live in `bootstrap`, beside the decorators. There is NO transaction
port in `application.port.out`: the core is not aware that a transaction exists. The Compare tool is predicted to find `TransactionTemplate` in one file, `SpringTransactionExecutor` (four lines).

### 7.6 What this variant costs and gives

Gives: the cleanest separation of the transaction from the rules (the service can be tested with a call-logging fake, and the decorator separately with a counting executor,
`TransactionalDecoratorPlainTest`); a very explicit map of what enters and leaves the core (4 input ports, 6 output ports); persistence swapped by one nested configuration in `PersistenceConfig`.
Costs: a wiring class that must be kept in step (the application services carry no annotation, so Spring cannot find them by scanning: forgetting a decorator silently removes the transaction, and
only a test or an ArchUnit rule about wiring would notice; ArchUnit cannot see it, 17 section 8 item 7); validation runs INSIDE the transaction (the decorator opens it before the service judges the request),
so a request rejected for amount or same account opens and rolls back an empty transaction; and the idempotency key is judged by the core (`TransferPolicy.requireIdempotencyKey`), so the web adapter hands a null key through.

---

## 8. The onion variant (`variants/onion`, port 20604, jdbc and memory)

Onion architecture: the domain model in the centre, domain services around it (repository INTERFACES and the transfer rules), application services next, then infrastructure and UI at the outside.
Like clean and hexagonal, dependencies point inward only; unlike them, the repository interfaces and the unit of work belong to the DOMAIN ring, not to a use-case ring.

### 8.1 Package map

| Package (ring) | Files | Role | Notable classes |
|---|---|---|---|
| `com.senior.pocketbank` | 1 | Root | `PocketBankApplication` |
| `core.model` (centre) | 8 | Domain model and rule exceptions | `Account`, `Transfer`, `LedgerEntry`, `DemoAccounts`, `DomainException`, `InvalidAmountException`, `SameAccountException`, `InsufficientFundsException` |
| `core.repository` (domain services, interfaces) | 8 | What the domain needs from the outside | `AccountRepository`, `TransferRepository`, `LedgerRepository`, `FixtureRepository`, `UnitOfWork`, `FaultPoint`, `FailurePoint`, `DuplicateIdempotencyKeyException` |
| `core.service` (domain services) | 2 | The transfer rules | `TransferDomainService`, `IdempotencyHasher` |
| `application` (application services) | 20 | Orchestration, DTOs, application errors | `TransferApplicationService`, `AccountApplicationService`, `AuditApplicationService`, `LabApplicationService`, `FaultSwitch`, `TransferCommand`, `TransferResult`, `TransferView`, `ApplicationException` and subclasses (`InvalidInputException`, `NotFoundException`, `RuleViolationException`, `TransferFailedException`) |
| `infrastructure.web` | 11 | UI adapter | `TransferController`, `AccountController`, `AuditController`, `LabController`, `LabDisabledController`, `BodyReader`, `ApiExceptionHandler`, `ApiError`, `ApiException`, `Responses`, `WebMapperConfig` |
| `infrastructure.persistence.jdbc` | 6 | Persistence adapter | `JdbcAccountRepository`, `JdbcTransferRepository`, `JdbcLedgerRepository`, `JdbcFixtureRepository`, `JdbcSql`, `SchemaInitializer` |
| `infrastructure.persistence.memory` | 7 | Persistence adapter | `MemoryStore`, `MemoryState`, `MemoryAccountRepository`, `MemoryTransferRepository`, `MemoryLedgerRepository`, `MemoryFixtureRepository`, `MemoryUnitOfWork` |
| `infrastructure.config` | 6 | Composition root and startup | `AppConfig`, `SpringUnitOfWork`, `LabFaultPoint`, `StartupChecks`, `PocketBankProperties`, `InjectedFailureException` |

69 main files, 7 interfaces. Notice that `core.repository` also holds two things that are not repositories (`UnitOfWork`, `FaultPoint`): in this style "the domain services ring" is where the
domain declares everything it needs from outside, so the package name understates its content.

### 8.2 Dependency direction

```mermaid
flowchart TB
    CFG["infrastructure.config: AppConfig, SpringUnitOfWork, LabFaultPoint, StartupChecks (composition root)"]
    WEB["infrastructure.web: controllers, BodyReader, ApiExceptionHandler"]
    JDBC["infrastructure.persistence.jdbc: Jdbc*Repository, JdbcSql"]
    MEM["infrastructure.persistence.memory: Memory*Repository, MemoryStore, MemoryUnitOfWork"]
    APP["application: TransferApplicationService, DTOs, ApplicationException"]
    DSV["core.service: TransferDomainService, IdempotencyHasher"]
    DRP["core.repository: AccountRepository, TransferRepository, LedgerRepository, UnitOfWork, FaultPoint (interfaces)"]
    MOD["core.model: Account, Transfer, LedgerEntry, exceptions (java.* only)"]
    CFG -->|"creates the services, hands them interfaces only"| APP
    CFG --> DSV
    WEB -->|"calls"| APP
    APP --> DSV
    APP -->|"uses the interfaces"| DRP
    DSV --> MOD
    DRP --> MOD
    APP --> MOD
    JDBC -->|"implements"| DRP
    MEM -->|"implements"| DRP
    JDBC --> MOD
    MEM --> MOD
```

Adapters (web, jdbc, memory, config) may use every inner ring but never each other; that is why `AppConfig` never names a JDBC or memory class: each persistence adapter registers itself under
`@ConditionalOnProperty(pocketbank.persistence=...)` and `AppConfig` only sees the interfaces (the one exception, `SpringUnitOfWork`, belongs to the config adapter itself).

### 8.3 The transfer flow: where the transaction opens and closes

```mermaid
sequenceDiagram
    autonumber
    participant Client as Client (curl)
    participant TC as TransferController (infrastructure.web)
    participant TAS as TransferApplicationService (application)
    participant DS as TransferDomainService (core.service)
    participant UOW as UnitOfWork (SpringUnitOfWork or MemoryUnitOfWork)
    participant AR as AccountRepository
    participant TR as TransferRepository
    participant LR as LedgerRepository
    participant FP as FaultPoint (LabFaultPoint)
    Client->>TC: POST /api/v1/transfers
    TC->>TC: media type, strict JSON shape
    TC->>TAS: transfer(command) key may be null
    TAS->>TAS: requireValidKey, then domain.validateRequest, then the fingerprint (BEFORE the unit of work)
    TAS->>UOW: inTransaction(() -> applyOrReplay(command, key, hash))
    Note over UOW,LR: BEGIN opened by the application service through the domain-owned interface
    UOW->>TAS: work.get() runs applyOrReplay
    TAS->>TR: findByIdempotencyKey(key) FIRST idempotency lookup
    alt key known
        TR-->>TAS: stored transfer (replay, or RuleViolationException for a reuse)
    else key new
        TAS->>AR: lockForTransfer(from, to) ascending id order
        TAS->>TR: findByIdempotencyKey(key) SECOND lookup under the locks
        TAS->>DS: plan(source, target, amount) funds rule
        TAS->>TR: nextTransferId(), save(transfer) transfer row first
        TAS->>AR: save(source)
        TAS->>LR: append(debit entry)
        TAS->>FP: reach(AFTER_DEBIT) FAILURE POINT 1
        TAS->>AR: save(target)
        TAS->>LR: append(credit entry)
        TAS->>FP: reach(AFTER_CREDIT) FAILURE POINT 2
    end
    alt returned
        Note over UOW,LR: COMMIT
        UOW-->>TAS: TransferResult
        TAS-->>TC: result
        TC-->>Client: 201 or 200 plus Idempotent-Replay
    else exception
        Note over UOW,LR: ROLLBACK, DuplicateIdempotencyKeyException is answered by replayAfterRace in a NEW unit of work
        UOW-->>TAS: exception, unchanged
        TAS-->>TC: ApplicationException (a DomainException is translated, anything else becomes TransferFailedException)
        TC-->>Client: mapped by ApiExceptionHandler
    end
```

Reading notes. The application service is the transaction owner (one `inTransaction` call, no annotation), the domain service holds the rules and builds the value objects, the repositories only read and write.
Unlike hexagonal, validation happens before the transaction (a rejected request opens no unit of work). The ledger DEBIT line is written before `AFTER_DEBIT` fires, so a throw at point 1 leaves a debit
side and its ledger line applied inside the open unit, and the rollback undoes both.

### 8.4 ArchUnit rules and probes (`ArchitectureTest` 5 tests, `ArchitectureViolationProbeTest` 6 tests)

| Rule | What it says | Probe (test-only) |
|---|---|---|
| `onionRings` | `Architectures.onionArchitecture()` with `domainModels("..core.model..")`, `domainServices("..core.repository..", "..core.service..")`, `applicationServices("..application..")`, adapters `web`, `jdbc`, `memory`, `config`, optional layers on | `core.model.probe.ModelUsesServiceProbe`, `core.service.probe.ServiceUsesApplicationProbe`, `application.probe.ApplicationUsesInfrastructureProbe` |
| `innerRingsAreFrameworkFree` | no `org.springframework`, `jakarta`, `java.sql`, `javax.sql` in `core..` and `application..` | `core.repository.probe.RepositoryUsesSpringProbe`, `application.probe.ApplicationUsesJdbcApiProbe` |
| `modelIsSelfContained` | `core.model` depends only on `java..` and itself | `core.model.probe.ModelUsesServiceProbe` |
| `noRingCycles` | `slices().matching("com.senior.pocketbank.(*)..")` free of cycles | NONE (see the doubt below) |

`ArchitectureTest` has the four rules plus `everyRingOfTheProductionCodeIsPopulated` (all eight rings contain production classes, so the optional-layer rule is not vacuous). The probe test imports ALL
production classes plus the probe package under test, because the onion rule is evaluated from the accessed side (17 section 8 item 17), and asserts that the violation report contains the probe package name.
Doubt (not in 17 section 8): `noRingCycles` has no violation probe, so the sentence "every rule is proven able to fail" is true for layered, clean and hexagonal and one rule short for onion (6 probe tests for 4 rules, none
for the cycle rule). Behaviour of the onion rule on a mostly empty import and the exact violation text are UNVERIFIED (C-02).

### 8.5 Transaction placement

`/lab/info` says `application service uses the UnitOfWork interface owned by the domain ring`. `core.repository.UnitOfWork` has two methods, `inTransaction` and `inReadOnlyTransaction`
(different names on purpose: two overloads taking lambdas of the same shape would be ambiguous). `TransferApplicationService.execute` opens the unit around the whole use case. The mechanism is
`infrastructure.config.SpringUnitOfWork` for jdbc (two `TransactionTemplate`s, the read one `REPEATABLE READ`, created in `AppConfig.JdbcTransactionConfig` over a `DataSourceTransactionManager`) and
`infrastructure.persistence.memory.MemoryUnitOfWork` for memory. The Compare tool is predicted to find `TransactionTemplate` in one file, `SpringUnitOfWork` (four lines).

### 8.6 What this variant costs and gives

Gives: the same testability as clean and hexagonal (`FakeWorld` builds fakes of every repository interface plus a snapshotting, counting unit of work; 68 plain tests) with a clear home for the rules that
need no storage (`TransferDomainService`); a domain that declares its own needs (`UnitOfWork`, `FaultPoint`, repositories). Costs: 69 files, a domain-services ring that is easy to mis-fill (a rule can end up in the
application service because that is where the data is), DTOs and exceptions duplicated at the application ring (`TransferView`, `ApplicationException` hierarchy) so that the model never leaks to HTTP, the
persistence adapters carry Spring annotations (`@Component`, `@ConditionalOnProperty`), which is acceptable in the outermost ring and is exactly what the rules permit, and a rule library (`onionArchitecture()`)
whose adapter rule forbids the configuration adapter from naming other adapters, which forced the self-registering adapters.

---

## 9. Comparison

Everything in this section describes structure that can be read from the code. Directions are PREDICTED, never measured; no row claims a speed difference.

### 9.1 Coupling: what the inner ring imports

| Question | Layered | Clean | Hexagonal | Onion |
|---|---|---|---|---|
| Inner rings as the Compare tool defines them | `service`, `model` | `entity`, `usecase` | `domain`, `application` | `core`, `application` |
| Files in the inner rings (`inner_files`, PREDICTED, recount of the reviewers) | 26 | 40 | 25 | 38 |
| `org.springframework` import lines in inner files (`inner_spring_imports`, PREDICTED) | 10 (in `TransferService` 2, `AccountService` 2, `AuditService` 3, `StartupChecks` 3) | 0 | 0 | 0 |
| JDBC-flavoured imports in inner files (`inner_jdbc_imports`, PREDICTED) | 0 as defined, but see the note below | 0 | 0 | 0 |
| Does the business class hold concrete data classes? | yes: `TransferService` holds `AccountRepository`, `TransferRepository`, `LedgerRepository` | no, only gateway interfaces | no, only output ports | no, only repository interfaces |
| Can the inner ring be compiled with no Spring jar on the classpath? | no | yes (PREDICTED) | yes (PREDICTED) | yes (PREDICTED) |
| Is the "inner ring is free of the framework" statement enforced by a rule? | only for `model` (`modelMustNotDependOnSpring`) | yes (R6) | yes (R3) | yes (`innerRingsAreFrameworkFree`) |
| Where does a framework type appear first when walking inward from the controller? | the service layer (`@Service`, `@Transactional`) | the framework ring only, plus adapters | `bootstrap` and adapters only | `infrastructure` only |

Note on the metric: layered's `repository` package is not in the Compare tool's inner ring, so its `JdbcClient` imports are not counted as inner. That makes the layered row look better than the dependency
really is: the service layer reaches `JdbcClient` through three concrete classes it constructs against. The honest reading is the row "does the business class hold concrete data classes".

### 9.2 Testability: what can be tested without Spring

"Plain" means a test file with no `org.springframework` import and no Spring context; the class under test may still sit next to Spring on the classpath. Counts are the author's static count of `@Test` lines
(reviewers' counts in brief section 9 and the common instructions differ for hexagonal and onion, see section 13); none was executed.

| Question | Layered | Clean | Hexagonal | Onion |
|---|---|---|---|---|
| Can the transfer rules (funds, replay, lock order, rollback) be exercised with no Spring and no database? | NO: `TransferService` needs a `JdbcClient` behind three concrete classes | yes: `TransferMoneyInteractorPlainTest` (29 tests) over `FakeBank` | yes: `TransferMoneyServicePlainTest` (15) over `FakePorts` | yes: `TransferApplicationServicePlainTest` (23) over `FakeWorld` |
| What is plain instead? | `validate`, `IdempotencyHasher`, `Ids`, request records, `PocketBankProperties` binding, `StartupChecks`, `StrictBodyReader` parsing, `ApiError` | entities, `TransferRules`, `RequestFingerprint`, query interactors, presenter, `RequestBodies`, `StartupChecks`, `FailureKind` | `TransferPolicy`, both services, the decorators with a counting executor, parser, fault adapter, schema statements, `StartupChecks` | model, `TransferDomainService`, `IdempotencyHasher`, both application services, `WebJson`, `StartupChecks`-style checks (`StartupChecksTest` imports Spring, so it is not named PlainTest) |
| Plain test methods (static count) | 57 in 8 classes | 100 in 9 classes | 75 in 8 classes | 68 in 6 classes |
| Where is the rollback proven? | contract suite and `TransferServiceJdbcAdapterTest` against PostgreSQL only | plain (fake snapshot), memory adapter tests, contract suite, jdbc adapter test | plain (fake), memory adapter tests, contract suite, jdbc adapter test | plain (fake unit of work), memory adapter tests, contract suite, jdbc adapter test |
| Which test classes start a Spring context? | `VariantContractTest`, `TransferServiceJdbcAdapterTest`, `JdbcAdapterTest` (all database dependent) | `VariantContractTest` only (memory) | `VariantContractTest` only (memory) | `VariantContractTest` only (memory) |
| Can the contract suite run offline? | no: it is skipped unless `PB_DB_PASSWORD` is set (and then needs the database) | yes (memory) | yes (memory) | yes (memory) |
| Time the plain tests are predicted to take | n/a for the rules | milliseconds per test, no context to start (ESTIMATE) | same (ESTIMATE) | same (ESTIMATE) |

The testability finding is structural: it is not "layered is badly tested" (the contract suite and the database tests cover the same rules) but "layered's rules cannot be tested in isolation, so the feedback
loop for a rule change needs a database". The comparison would be wrong if someone introduced interfaces in layered's repositories (then it would become a different variant, section 9.4).

### 9.3 Transaction placement

| Question | Layered | Clean | Hexagonal | Onion |
|---|---|---|---|---|
| `/lab/info` text | `declarative @Transactional on the service layer` | `use case calls the TransactionBoundary port (owned by the use-case ring)` | `decorator on the input port, applied in the composition root` | `application service uses the UnitOfWork interface owned by the domain ring` |
| Who decides the scope? | the annotation on each public service method | the interactor, by calling the port | the composition root, by choosing which port to decorate | the application service, by calling the interface |
| Who decides the mechanism? | Spring's annotation interceptor (a proxy) | `SpringTransactionBoundary` or `MemoryTransactionBoundary`, chosen in `WiringConfig` | `SpringTransactionExecutor` or `MemoryTransactionExecutor`, chosen in `PersistenceConfig` | `SpringUnitOfWork` (in `AppConfig`) or `MemoryUnitOfWork` (self-registered), chosen by property |
| Who owns the abstraction? | none: the annotation is the framework's | the use-case ring (`TransactionBoundary`) | the composition root (`TransactionExecutor`, NOT a port of the core) | the domain ring (`UnitOfWork` in `core.repository`) |
| Is the core aware that a transaction exists? | yes: annotation in the service layer | yes: it calls a port | NO | yes: it calls an interface |
| Compare `transactional_sites` (PREDICTED) | `8:` three files in `service` (`TransferService` 3 uses, `AccountService` 4, `AuditService` 1) | `2:` `framework/config/SpringTransactionBoundary.java` | `4:` `bootstrap/SpringTransactionExecutor.java` | `4:` `infrastructure/config/SpringUnitOfWork.java` |
| Does a request rejected by validation open a transaction? | yes (validation is inside `transfer`; only the key is judged earlier, in the controller) | no (validation precedes `execute`) | yes (the decorator opens it first) | no (validation precedes `inTransaction`) |
| Read model of the audit | `@Transactional(readOnly = true, isolation = REPEATABLE_READ)` | one unit via `TransactionBoundary.execute`, jdbc READ COMMITTED (17 section 8 item 19) | read-only decorator, `REPEATABLE READ` template | `inReadOnlyTransaction`, `REPEATABLE READ` template |
| Where is the idempotency race recovered? | web layer (`TransferController`) | interactor | decorator | application service |
| Does it work with the memory adapter? | no, by design (`StartupChecks` refuse) | yes, snapshot behind the same port | yes, snapshot behind the executor | yes, snapshot behind the interface |

### 9.4 Persistence swap cost

Two senses of "swap": changing the value of `pocketbank.persistence` for the existing adapters, and writing a third adapter (for example a file store or another database).

| Question | Layered | Clean | Hexagonal | Onion |
|---|---|---|---|---|
| Existing swap by property | not available (`memory` refused at startup) | yes (C-15) | yes (C-15) | yes (C-15) |
| How the property selects the adapter | `@ConditionalOnProperty` only on `SchemaInitializer` | nested `@Configuration` classes `MemoryPersistence` (default) and `JdbcPersistence` in `WiringConfig` | nested `MemoryPersistence` (any value except `jdbc`) and `JdbcPersistence` in `PersistenceConfig` | `@ConditionalOnProperty` on each adapter class (memory is `matchIfMissing`) plus `JdbcTransactionConfig` |
| Lines changed in the inner rings for the existing swap | not applicable | 0 | 0 | 0 |
| New adapter: what must be written (ESTIMATE) | not possible without first extracting interfaces from 3 repositories and changing 3 services (about 6 existing files plus 3 new interfaces, then the adapter) | 4 gateway implementations, 1 `TransactionBoundary`, 1 nested configuration, one entry in the known-values set of `StartupChecks` (about 6 new files, 2 changed) | 4 port implementations, 1 `TransactionExecutor`, 1 nested configuration, `StartupChecks` set (about 6 new files, 2 changed) | 4 repository implementations, 1 `UnitOfWork`, annotations on each class, `StartupChecks` set (about 5 new files, 1 changed) |
| New adapter: what must NOT change | n/a | `entity`, `usecase`, `adapter.web` | `domain`, `application`, `adapter.in` | `core`, `application`, `infrastructure.web` |
| What would still need a decision | n/a | does the new store support a global or row lock and an atomic unit? | the same | the same |

The "about N files" values are ESTIMATE from counting the existing adapters (4 persistence classes plus the transaction class per variant); they are not a measurement of effort.

### 9.5 Number of classes and interfaces (PREDICTED from the Compare tool; measured table blank)

`java tools/Compare.java --variants variants` (or `bash scripts/compare.sh`) is the instrument; the values below are the author's STATIC counts (file listing, `wc -l`, grep of import and `@Test` lines)
taken by reading, not the output of the tool. Lines are raw line counts (the tool also uses raw lines for `main_lines`; `wc -l` can undercount a file whose last line has no newline, so allow a difference of
up to one line per file). `framework_imports_total` counts import lines that start with `org.springframework.`, `jakarta.`, `tools.jackson.` or `com.fasterxml.jackson.`; the tool strips comments and string literals first, so
a few lines can differ. Compare's numbers are indicative (17 section 8 item 14).

| Key | Layered (PREDICTED) | Clean (PREDICTED) | Hexagonal (PREDICTED) | Onion (PREDICTED) |
|---|---|---|---|---|
| `main_files` (classes, interfaces, records, enums: one per file) | 46 | 73 | 59 | 69 |
| `main_lines` | 2429 | 3460 | 3153 | 3279 |
| `main_packages` | 6 | 7 | 10 | 9 |
| `inner_files` | 26 | 40 | 25 | 38 |
| `inner_spring_imports` | 10 | 0 | 0 | 0 |
| `inner_jdbc_imports` | 0 | 0 | 0 | 0 |
| `framework_imports_total` | 84 | 74 | 85 | 106 |
| `transactional_sites` | `8:` 3 files under `com/senior/pocketbank/service/` | `2:` `com/senior/pocketbank/framework/config/SpringTransactionBoundary.java` | `4:` `com/senior/pocketbank/bootstrap/SpringTransactionExecutor.java` | `4:` `com/senior/pocketbank/infrastructure/config/SpringUnitOfWork.java` |
| `ports_or_interfaces` | 1 | 8 | 11 | 7 |
| `test_files` (every `.java` under `src/test/java`, helpers and probes included) | 20 | 33 | 31 | 22 |
| `test_methods` (`@Test` lines) | 92 | 161 | 132 | 112 |
| `tests_with_spring` (test files that import Spring; a probe that names a Spring type counts) | 4 | 3 | 3 | 4 |
| `tests_plain` | 16 | 30 | 28 | 18 |

Predicted direction (ratio to layered, ESTIMATE): main files clean 1.6x, onion 1.5x, hexagonal 1.3x; main lines 1.4x, 1.3x, 1.3x. Reading: the three inner-ring variants carry about 30 to 60 percent more files for the
same behaviour. That is the price side of the ledger; the benefit side is rows 9.1 and 9.2 (Spring in the inner ring, rules testable in isolation). The lines of the memory adapter (an extra persistence option that layered
does not have) account for part of the difference, so the ratio overstates the pure cost of the style. Measured values (blank until `bash scripts/compare.sh --format table` has been run on the Mac):

| Key | Layered (MEASURED) | Clean (MEASURED) | Hexagonal (MEASURED) | Onion (MEASURED) |
|---|---|---|---|---|
| `main_files` | | | | |
| `main_lines` | | | | |
| `main_packages` | | | | |
| `inner_files` | | | | |
| `inner_spring_imports` | | | | |
| `inner_jdbc_imports` | | | | |
| `framework_imports_total` | | | | |
| `transactional_sites` | | | | |
| `ports_or_interfaces` | | | | |
| `test_files` | | | | |
| `test_methods` | | | | |
| `tests_with_spring` | | | | |
| `tests_plain` | | | | |

### 9.6 Where the four variants differ inside the same contract

The contract fixes the outcomes, not the path. These are the structural differences a reader will meet when moving from one transfer service to another (all read from the code; the contract suite does not
distinguish them, 17 section 8 item 20 lists the ones that are visible at the HTTP edge):

| Aspect | Layered | Clean | Hexagonal | Onion |
|---|---|---|---|---|
| Idempotency key presence and format judged by | controller (`checkKey`) | presence in the controller, format in `TransferRules.checkIdempotencyKey` (use-case ring) | `TransferPolicy.requireIdempotencyKey` in the core (presence and format) | `TransferApplicationService.requireValidKey` (presence and format) |
| Amount range and same account judged by | `TransferService.validate` (static, inside the transaction) | `TransferRules` called by the interactor before the unit | `TransferPolicy` called by the service (inside the decorator's transaction) | `TransferDomainService.validateRequest` before the unit |
| Idempotency lookups per run | 2 (before and after the lock) | 1 (after the lock) | 2 | 2 |
| Order of lock and first lookup | lookup, then lock | lock, then lookup | lookup, then lock | lookup, then lock |
| Write order | debit row, `AFTER_DEBIT`, credit row, transfer row, 2 ledger lines, `AFTER_CREDIT` | debit row, `AFTER_DEBIT`, credit row, transfer row, 2 ledger lines, `AFTER_CREDIT` | transfer row, debit row, `AFTER_DEBIT`, credit row, 2 ledger lines, `AFTER_CREDIT` | transfer row, debit row, debit ledger line, `AFTER_DEBIT`, credit row, credit ledger line, `AFTER_CREDIT` |
| Who classifies an unexpected failure as `transfer_failed` | `TransferController.guarded` | `FailureKind.of` (default branch) | the web adapter's error mapping | `TransferApplicationService.transfer` (catch of `RuntimeException`) |
| Who writes the HTTP body of a business error | `ApiExceptionHandler` maps the model's `PocketBankException` subclasses | `ApiErrors.forKind` via `TransferPresenter` (transfer) and the handler (other endpoints) | `ApiExceptionHandler` maps `DomainException` subclasses | `ApiExceptionHandler` maps `ApplicationException` subclasses |
| Account id regex | `Ids.isAccountId` (model) | `Identifiers` (entity) | `TransferPolicy.isValidAccountId` (domain) | `Account.isValidId` (core.model) |
| Account order in the jdbc lock statement | `ORDER BY id COLLATE "C"` | `ORDER BY id COLLATE "C"` | `ORDER BY id COLLATE "C"` | `ORDER BY id COLLATE "C"` |
| `Location` header on 201 | yes (layered only, 17 section 8 item 20) | no | no | no |

Why the differences exist: each variant put the same check where its structure says that check belongs. None of them changes a status or a code, which is what the 48 contract tests and scenario S06-04 (419
assertions) compare.

---

## 10. The memory adapter: snapshot rollback and ordered locking

### 10.1 The snapshot unit of work

Clean, hexagonal and onion each have their own memory adapter (brief section 4.5); layered has none. The three are written independently, with the same semantics:

| Aspect | Clean `MemoryStore` | Hexagonal `MemoryStore` | Onion `MemoryStore` plus `MemoryUnitOfWork` |
|---|---|---|---|
| State holder | `MemoryState`: `TreeMap` of accounts, `LinkedHashMap` of transfers by id, `HashMap` by idempotency key, `ArrayList` ledger, `long sequence` | same shape | same shape |
| Lock | one `ReentrantLock` | one `ReentrantLock` | one `ReentrantLock` |
| Unit of work | `inUnit(Supplier)` | `atomically(Supplier)` | `MemoryUnitOfWork.inTransaction` calls `enterUnitOfWork`, `snapshot`, runs, `restore` on failure, `leaveUnitOfWork` |
| Read-only unit | reads take the lock briefly through `locked(...)`; the audit runs inside `inUnit` | `consistently(Supplier)`: lock, run, unlock, no snapshot | `inReadOnlyTransaction`: enter, run, leave, no snapshot |
| Failure handling | the catch block for `RuntimeException` and `Error` swaps `state = snapshot`, then rethrows | same | same (`store.restore(snapshot)`) |
| Nested unit | `IllegalStateException("nested units of work are not supported")` | same | same (`enterUnitOfWork`) |
| Write outside a unit | not checked | refused by `requireUnitOfWork()` (a write would escape the rollback) | not checked |
| What the transaction class is | `MemoryTransactionBoundary` delegates to `inUnit` | `MemoryTransactionExecutor` delegates to `atomically` and `consistently` | `MemoryUnitOfWork` is the whole mechanism |

```mermaid
sequenceDiagram
    autonumber
    participant Caller as Use case (through the transaction class)
    participant Store as MemoryStore
    participant State as MemoryState (live)
    participant Snap as MemoryState (snapshot)
    Caller->>Store: run the unit
    Store->>Store: lock.lock() (a nested call by the same thread is refused)
    Store->>State: copy() all maps and the ledger and the sequence
    State-->>Snap: independent containers, same immutable records
    Store->>State: work.get() reads and writes the live state
    alt work returns
        Store->>Store: lock.unlock() (the live state stays)
        Store-->>Caller: result
    else RuntimeException or Error
        Store->>Store: state = snapshot (a reference swap, the half-changed state is dropped)
        Store->>Store: lock.unlock() in the finally block
        Store-->>Caller: the SAME exception, unchanged
    end
```

Consequences, each stated as a design fact and a limit:

- The snapshot includes the id sequence, so a rolled-back transfer gives its id back; PostgreSQL's `nextval` is not transactional, so a rolled-back jdbc transfer leaves a gap (17 section 8 item 18). The contract
  suite never asserts the next id after a rollback; the lab asserts only that a retry succeeds.
- The records inside the state are immutable, so copying the containers is a deep copy of everything mutable; the cost is O(state) per unit under one global lock (17 section 8 item 2). Fine for a lab with two accounts, wrong for
  load; nothing here makes a performance claim.
- One global lock is the memory equivalent of the ordered row locks: units never interleave, so two opposite transfers cannot deadlock. Reads take the same lock briefly, so no reader sees a half-applied transfer.
- `Error` is also caught and restored, so even an `OutOfMemoryError` inside the work leaves a consistent state (if the JVM survives it).

### 10.2 Ordered locking on PostgreSQL

| Variant | Statement (as in the code) |
|---|---|
| layered | `SELECT id, holder, balance_minor, opening_minor FROM accounts WHERE id IN (:a, :b) ORDER BY id COLLATE "C" FOR UPDATE` |
| clean | `SELECT id, holder, balance_minor, opening_minor FROM accounts WHERE id IN (:a, :b) ORDER BY id COLLATE "C" FOR UPDATE` |
| hexagonal | the account columns, `WHERE id IN (:first, :second) ORDER BY id COLLATE "C" FOR UPDATE` |
| onion | `SELECT id, holder, balance_minor, opening_minor FROM accounts WHERE id IN (:first, :second) ORDER BY id COLLATE "C" FOR UPDATE` (constant `ACCOUNTS_LOCK_ORDERED` in `JdbcSql`) |

Why one statement with an order: take transfer 1 from `ACC-A` to `ACC-B` and transfer 2 from `ACC-B` to `ACC-A` at the same time. If each transaction locked its source first, T1 would hold A and wait for B while T2 held B
and waited for A: a deadlock that PostgreSQL would break by aborting one of them (a 500 for that client). With one statement ordered by id both transactions ask for `ACC-A` first, the second waits for the first to
commit, and nobody holds a lock the other needs. PostgreSQL takes row locks in the order the plan returns the rows; that is the premise of the technique and it is UNVERIFIED here (verify on the Mac, C-12, scenario S06-07
and the concurrency tests `twentyParallelOppositeTransfersKeepTheTotalAndBalance` of the contract suite and `twoThreadsTransferringInOppositeDirectionsLockInTheSameOrderAndNeverDeadlock` of layered).

`COLLATE "C"` makes the byte order independent of the database locale, so the SQL order equals Java's `String.compareTo` for the ASCII account ids the regex allows; that keeps the jdbc lock order and the memory
adapter's returned order identical (`MemoryAccountGateway.lockForUpdate` returns the rows ascending by `compareTo`). All four variants use the same clause.

What the ordered lock does not give: it does not serialise readers (the audit reads inside a snapshot: `REPEATABLE READ` read-only in layered, hexagonal and onion; READ COMMITTED in clean, 17 section 8 item 19), it does
not retry a serialization failure (17 section 8 item 10, Week 03), and it does not protect the ledger against an update by someone with database access (17 section 8 item 12).

---

## 11. The contract, the lab and the audit as design

### 11.1 The shared black-box contract suite

`ContractSuite` (abstract, `contract/src/test/java/com/senior/pocketbank/contract/`) is the one executable definition of the HTTP contract. It talks to a server only through `ContractClient` (JDK `java.net.http`,
no Spring import) and reads JSON with `Json` (Jackson 3 `tools.jackson`). A variant supplies the server through two methods, `baseUrl()` and `expectedVariant()`. `@BeforeEach` calls `POST /lab/reset` and asserts the
failure point is `NONE`; `@AfterEach` disarms the failure, so every test starts from the fixture. Failures are compared by status and `error` code (and the three-field body shape), never by message text. Field order is
asserted on the raw response text because the contract fixes it.

| Group | Tests | What they pin down |
|---|---|---|
| Reads | 6 | account list in id order, one account, invalid account id 400, unknown account 404, empty ledger, ledger DEBIT/CREDIT with balance after, oldest first |
| Transfers | 5 | exact 201 body and balances, ids `TRF-000001`, `TRF-000002` and UTC seconds `createdAt`, read back by id, unknown id 404, ill-formed ids 404 |
| Idempotency | 7 | replay is 200 with the stored body and the replay header, replay decided by meaning not text, replay wins over later insufficient funds, key reuse 422, missing key 400, invalid key 400, 8 and 64 character keys |
| Request validation | 12 | malformed JSON, trailing tokens, unknown and duplicate properties, wrong types (strings, fractions, exponents, beyond `long`, booleans, null, arrays), missing fields, empty and non-object bodies, body judged before the key, amount range, amount boundaries, same account, the documented order of checks |
| Business failures | 4 | unknown from, unknown to, insufficient funds leaves everything untouched (and the key unused), a transfer of exactly the balance |
| HTTP level | 5 | error body shape on ten kinds of failure, 415 for non-JSON media types and non-UTF-8 charsets, unknown path 404 `not_found`, wrong method 405 `method_not_allowed`, health UP |
| Audit | 2 | initial summary and field order, balanced after several transfers, a rejection and a replay |
| Rollback | 4 | `AFTER_DEBIT` and `AFTER_CREDIT` roll everything back and a retry of the same key succeeds, an armed failure does not mask validation errors, the failure endpoint refuses an unknown value |
| Lab | 2 | `/lab/info` fields and the exact `transactionPlacement` text per variant, `/lab/reset` restores the fixture and restarts the sequence |
| Concurrency | 1 | 20 parallel transfers in opposite directions (10 each way, 1000), all 201, balances back at 100000 each, audit balanced with 20 transfers |
| Total | 48 | run once per variant (192 executions in four variants, ESTIMATE, if every class runs) |

Each variant's `VariantContractTest extends ContractSuite` with `@SpringBootTest(webEnvironment = RANDOM_PORT)`, `pocketbank.lab.enabled=true` and, for clean, hexagonal and onion, `pocketbank.persistence=memory`.
Layered runs it with `pocketbank.persistence=jdbc` and only when `PB_DB_PASSWORD` is set (and then it needs the database; without a database but with the variable set it fails at context start instead of skipping,
17 section 8 item 15). The suite is compiled into each variant's test sources through the `build-helper-maven-plugin` (UNVERIFIED, C-03): there is no shared module and no shared class with the code under test.
What the suite deliberately does not test: message texts (17 section 8 item 6), the `Location` header, the status of framework 4xx other than 404, 405, 415 (item 20), the next id after a rollback (item 18).

### 11.2 The lab as design

The lab controller is tooling, not a use case, so each variant puts it in its outermost ring where it may know everything:

| Variant | Lab controller | What it drives | Placement text comes from |
|---|---|---|---|
| layered | `web.LabController` (`@ConditionalOnProperty`) | `AccountService.resetFixture()` (a `@Transactional` method) and `LabFaultPoint` | a constant in the controller |
| clean | `framework.config.LabController` | `FixtureGateway.reset()` inside a `TransactionBoundary` unit, and `LabFaultPoint` | a constant in the controller |
| hexagonal | `bootstrap.LabController` | the fixture port and `LabFaultAdapter` | a constant in the controller |
| onion | `infrastructure.web.LabController` calling `application.LabApplicationService` | `FixtureRepository.reset()` in a unit of work, and `FaultSwitch` | `LabApplicationService.TRANSACTION_PLACEMENT` (in the application ring) |

Onion is the only variant in which the lab has an application service of its own; the others put the lab logic directly in a controller that sits in the outermost layer. That is a small honest difference in how
much structure each style wants for tooling.

### 11.3 The audit as design

`balanced` is `totalMinor == openingTotalMinor` AND `ledgerEntries == 2 * transfers` AND for every account `opening + credits - debits == balance`. It is the invariant the lab uses to prove that no money was created or
destroyed by a rollback, a replay or a parallel burst. The audit is a read of several tables, so it needs one consistent view: layered, hexagonal and onion read it in a read-only `REPEATABLE READ` transaction
(memory: under the global lock); clean reads it inside one `TransactionBoundary` unit at the database default (READ COMMITTED), so a transfer committing mid-read could make `balanced` flicker (17 section 8 item 19).
The summary is therefore trusted between runs in every variant and during runs in three of them (PREDICTED; verify on the Mac, C-12).

### 11.4 Scripts and scenarios in the architecture

| Piece | Role | Notes |
|---|---|---|
| `scripts/build.sh` | four independent builds, `-Dmaven.test.skip=true` (a broken test source cannot block the lab jars; 17 section 8 item 21) | needs JDK 21 and Maven, internet on the first run (C-01, C-02) |
| `scripts/start.sh`, `stop.sh`, `health.sh`, `reset.sh` | one variant per call, fixed ports, JVM environment scrubbed, the DB password only through `PB_DB_PASSWORD` | layered with `--persistence memory` is refused |
| `scripts/db-up.sh`, `db-down.sh` | Compose project `pocketbank-w06`, passwords generated into `.run/` | needs Docker (verify on the Mac, C-10) |
| `scripts/test.sh` | `mvn test` per variant, summary parsed from fresh surefire reports; offline by default (`PB_DB_PASSWORD` removed), `--with-db` enables the database tests | skipped numbers are not predictable (17 section 8 item 15) |
| `scripts/compare.sh`, `tool.sh` | run `tools/Compare.java` | prints keys, never a verdict |
| `scripts/run-scenario.sh` | list, one, or all twelve scenarios; `all` never starts a variant or the database | exit 2 counts as FAIL in `all` |
| `scenarios/S06-01.sh` to `S06-12.sh` | 915 scripted assertions in total (58, 88, 55, 419, 72, 15, 56, 40, 25, 30, 40, 17) | each prints PASS or FAIL lines and ends with `finish_assertions`; layered needs PostgreSQL for S06-01..07 and S06-10 (17 section 8 item 23) |

The scenario layer mirrors the architecture comparison: S06-01 to S06-04 prove that four different structures give one behaviour, S06-05 to S06-07 prove that the persistence adapters and the lock order do the same on a real
database, S06-08 to S06-10 and S06-12 report the structural facts (rules, plain tests, placement), S06-11 proves that misconfiguration is refused. Details in [09 Scenarios](09-SCENARIOS.md) and [10 Testing](10-TESTING.md).

---

## 12. Honest trade-offs and when each variant is the wrong choice

The week measures nothing about speed, so the criteria below are about change and test. At this size (two accounts, one use case) every extra ring costs more than it gives; the lab shows the SHAPE of each style, not that one is best
(17 section 8 item 1).

| Variant | What you get (criterion) | What it costs | The wrong choice when |
|---|---|---|---|
| Layered | Fewest files and the shortest path to SQL (criterion: lines and files to read); nothing to wire by hand; the transaction is one annotation (criterion: places that open a transaction in a request, here one per service method) | The service holds concrete data classes and Spring; the rules need a database to be tested; no persistence swap without a rewrite; recovery from the idempotency race leaks into the controller | the business rules are the part that changes most and must be tested fast and in isolation; persistence or the transaction manager may change; several teams will work on the same code base and need a rule that stops a controller reaching a table |
| Clean | The use case is a plain class that can be tested with fakes; the framework is optional (criterion: Spring import lines in the inner rings); two boundaries make the direction of every dependency explicit | The most files and the most ceremony (presenter, output boundary, `FailureKind`, response models, gateway per aggregate); easy to over-apply to a trivial use case | the application is mostly CRUD with little logic (the boundaries only pass data); the team does not agree on what belongs in an entity and what in an interactor (the layers blur); there is only one delivery mechanism and one store for the life of the product |
| Hexagonal | A visible, countable list of what enters and leaves the core (4 input ports, 6 output ports); a decorator keeps the transaction out of the core entirely | A composition root that must stay correct by hand: a service without its decorator silently runs without a transaction, and no ArchUnit rule can see it (17 section 8 item 7); validation runs inside the transaction; ports can multiply | there is a single driving adapter and a single driven adapter and no plan for more (the ports then add indirection only); the team cannot protect the composition root with a test (the failure is silent); a framework that already provides the transaction boundary declaratively is accepted as part of the model |
| Onion | The domain declares everything it needs (repositories, unit of work, fault seam) in one ring, with a separate home for rules that need no storage (`TransferDomainService`); a ready-made ArchUnit rule (`onionArchitecture()`) | A domain-services ring that is easy to mis-fill; the application ring repeats DTOs and exceptions; adapters must register themselves because the config adapter may not name other adapters; the library rule is strict about adapters | the model is thin (an anaemic domain makes the domain-service ring a pass-through); the team already lives with ports and adapters and the extra ring adds a second vocabulary for the same inward rule; the ArchUnit onion rule's adapter restrictions would force awkward wiring |

All four share limits that no structure here addresses: they are single-process monoliths (module boundaries inside one deployable are Week 07), the transaction isolation and serialization-failure handling are the PostgreSQL
default (Week 03), there is no authentication (17 section 8 item 5), idempotency keys never expire (item 4), and ArchUnit sees only static class-file dependencies (item 7). An architecture does not buy any of these.

---

## 13. Predictions and when they would be wrong

Every row is a PREDICTED direction with its reasoning and the criterion; none was measured. Nothing in this table claims a throughput or latency difference: the four variants share the lock order and the SQL shape, so any measured difference
would point at configuration (heap, pool size, logging, warm-up), not at architecture ([11 Performance](11-PERFORMANCE.md), blank until measured).

| # | Prediction | Reasoning | Criterion | It would be wrong if |
|---|---|---|---|---|
| 1 | `inner_spring_imports` is 10 for layered and 0 for clean, hexagonal and onion | `TransferService`, `AccountService`, `AuditService` and `StartupChecks` import Spring in `service`; the other inner rings are protected by a rule | Compare, `inner_spring_imports` | a later edit adds a Spring import to an inner ring (then the ArchUnit rule fails first), or the tool's string and comment stripping miscounts |
| 2 | `inner_files` is 26, 40, 25, 38 | counted from the package lists in sections 5 to 8 | Compare, `inner_files` | the inner-ring definition in the tool changes |
| 3 | The three inner-ring variants have about 1.3 to 1.6 times the main files of layered | each adds boundaries, adapters and a memory persistence option | Compare, `main_files`, `main_lines` | the reviewers count differently (records and enums counted as files), or layered grows a memory adapter |
| 4 | `transactional_sites` lists `service` files only in layered and one outer-ring file in the others | the annotation is in the service layer; the others use a `TransactionTemplate` in an outer ring | Compare, `transactional_sites`; scenario S06-10 | `SpringTransactionBoundary`, `SpringTransactionExecutor` or `SpringUnitOfWork` is renamed (the scenario matches on the class names) |
| 5 | Every ArchUnit rule passes on production code and fails on its probe | rules and probes were read together | `ArchitectureTest` and `ArchitectureViolationProbeTest` (S06-08), C-13 | ArchUnit 1.4.1 behaves differently on empty selections, optional layers or the import options (C-02), or a probe does not import the accessed side (17 section 8 item 17) |
| 6 | The plain tests of clean, hexagonal and onion run with no Spring context | no test file of those groups imports Spring (the scenario and C-14 check the file names) | `-Dtest='*PlainTest'`, S06-09 | a plain test class starts using a Spring helper class by accident |
| 7 | Swapping `memory` for `jdbc` needs no change in any inner ring (clean, hexagonal, onion) | the property only selects configuration and adapter classes | C-15, S06-06 | a business rule starts to depend on a behaviour that only one adapter has (for example the id gap after a rollback, 17 section 8 item 18) |
| 8 | Layered refuses `memory` with a clear message and exit status | `StartupChecks.check` | C-16, S06-06 | the refusal is moved later than bean creation and a lower-level error appears first |
| 9 | Opposite parallel transfers never deadlock on any variant | one ordered `FOR UPDATE` statement per transfer, or one global lock | C-12, S06-07, the concurrency test of the contract suite | PostgreSQL does not lock in the plan's order for this statement, or the pool is too small for 20 concurrent requests (a configuration, not an architecture, effect) |
| 10 | The rollback leaves balances, transfer row, ledger and key unchanged at both failure points on all four variants | snapshot swap on memory, transaction rollback on jdbc | the rollback group of the contract suite, S06-02, S06-05, C-07 | an exception is swallowed inside a unit (the units rethrow unchanged), or a failure point is placed after the commit |

Recount table of the own test methods (the author's static count of `@Test` lines per variant, compared with the numbers quoted in the common instructions; none executed):

| Variant | Author's count | Common instructions | Difference |
|---|---|---|---|
| layered | 92 (57 plain in 8 classes, `ArchitectureTest` 7, probe test 5, `JdbcAdapterTest` 9, `TransferServiceJdbcAdapterTest` 14) | 92 | none |
| clean | 161 (100 plain, `ArchitectureTest` 10, probe test 15, memory adapter tests 23, `SchemaScriptAdapterTest` 7, `JdbcAdapterTest` 6) | 161 | none |
| hexagonal | 132 (75 plain, `MemoryAdapterTest` 19, `JdbcAdapterTest` 12, `ArchitectureTest` 11, probe test 15) | 122 | +10: the listed parts add up to 132, not 122 |
| onion | 112 (68 plain, `StartupChecksTest` 5, memory adapter tests 19, `JdbcAdapterTest` 9, `ArchitectureTest` 5, probe test 6) | 124 | -12: the listed parts add up to 112, not 124 |
| Own total | 497 | 499 | -2 |
| Plus the shared `ContractSuite` | 48 declared, executed once per variant through each `VariantContractTest` (a total of 192 contract executions if all four run, ESTIMATE) | 48 | none |

The detailed per-class counts and the skipped-count analysis belong to [10 Testing](10-TESTING.md) and [17 Verification](17-VERIFICATION.md); they must be recounted there.

---

## 14. Pattern-to-class mapping (check C-20)

| Pattern or principle | Layered | Clean | Hexagonal | Onion |
|---|---|---|---|---|
| Dependency inversion (inner ring declares, outer ring implements) | only `FaultPoint` (`service` declares, `config.LabFaultPoint` implements) | gateways, `TransactionBoundary`, `FaultPoint`, `TransferOutputBoundary` in `usecase`; implemented in `adapter` and `framework` | output ports in `application.port.out` | repository interfaces, `UnitOfWork`, `FaultPoint` in `core.repository` |
| Input boundary or input port | none (the controller calls the concrete `TransferService`) | `TransferMoney` | `TransferMoneyUseCase` and three more | none (the controller calls the concrete `TransferApplicationService`) |
| Output boundary or presenter | none | `TransferOutputBoundary` implemented by `TransferPresenter` | none (the result is a return value) | none (the result is a return value) |
| Repository or gateway or output port | concrete `AccountRepository`, `TransferRepository`, `LedgerRepository` | `AccountGateway`, `TransferGateway`, `LedgerGateway`, `FixtureGateway` | `LoadAccountsPort`, `SaveAccountsPort`, `TransferStorePort`, `LedgerPort`, `FixturePort` | `AccountRepository`, `TransferRepository`, `LedgerRepository`, `FixtureRepository` (interfaces) |
| Adapter | none named | `Jdbc*Gateway`, `Memory*Gateway`, `adapter.web` | `adapter.in.web`, `adapter.out.persistence.*`, `adapter.out.fault` | `infrastructure.persistence.*`, `infrastructure.web` |
| Unit of work or transaction abstraction | the Spring annotation | `TransactionBoundary` | `TransactionExecutor` (composition root) | `UnitOfWork` |
| Decorator | none | none | `TransactionalTransferUseCase`, `TransactionalAuditUseCase` | none |
| Interactor or application service | `TransferService` (business logic and orchestration together) | `TransferMoneyInteractor` | `TransferMoneyService` | `TransferApplicationService` |
| Domain service or policy | none (logic in the service) | `TransferRules` (entity ring) | `TransferPolicy` (domain) | `TransferDomainService` |
| Composition root | component scanning plus `AppConfig` | `WiringConfig` | `UseCaseConfig` and `PersistenceConfig` | `AppConfig` plus self-registering adapters |
| Memento (snapshot and restore) | none | `MemoryState.copy` and `MemoryStore.inUnit` | `MemoryState.copy` and `MemoryStore.atomically` | `MemoryStore.snapshot` and `restore` |
| Null-object style seam (disarmed by default) | `LabFaultPoint` | `LabFaultPoint` | `LabFaultAdapter` | `LabFaultPoint` |
| Fitness function | `ArchitectureRules` (5 rules) | `ArchitectureRules` (9 rules) | `ArchitectureRules` (10 rules) | `ArchitectureRules` (4 rules) |
| Test double | none for the rules (database tests) | `FakeBank`, `ScriptedFaultPoint`, `RecordingTransferOutput` | `FakePorts`, counting and failing executors | `FakeWorld` |

---

## 15. Where each architecture question is answered

| Question | Where |
|---|---|
| What is the dependency rule and how is it checked? | sections 5.4, 6.4, 7.4, 8.4 of this document; [04 Concepts](04-CONCEPTS.md); ADR-009 in [adr/README.md](adr/README.md) |
| Where does the transaction live, and why? | sections 5.5, 6.5, 7.5, 8.5 and 9.3; [adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md) |
| What does layered cost, honestly? | sections 5.6, 9.1, 9.2; [adr/ADR-003-layered-variant-and-its-honest-weaknesses.md](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md) |
| How is persistence swapped? | sections 9.4 and 10; [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md) |
| How are the four compared fairly? | sections 4, 9, 11.1; [adr/ADR-010-shared-black-box-contract-suite.md](adr/ADR-010-shared-black-box-contract-suite.md), [adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md) |
| How do I choose between them for a real project? | section 12; [adr/ADR-016-choosing-an-architecture-decision-framework.md](adr/ADR-016-choosing-an-architecture-decision-framework.md); [22 Decision defense](22-DECISION-DEFENSE.md) |
| How would the style evolve (modules, services)? | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md); Week 03 for the real isolation work and Week 07 for module boundaries inside one deployable |
| Which class implements which pattern? | section 14 and [06 Code walkthrough](06-CODE-WALKTHROUGH.md) |
| Which numbers are blank and why? | sections 9.5 and 13; [11 Performance](11-PERFORMANCE.md); [17 Verification](17-VERIFICATION.md) |
