> **Shared local PostgreSQL 16** — Use `bash scripts/db-up.sh`. Week 02 hosts `phonerush` at `127.0.0.1:20202`.
> Each week uses its own schemas and login. Start Week 02 first when using sparse clones on a new machine.
> Older standalone database ports and volume instructions below are superseded. Stop the shared server only after all apps stop.
> Weeks 02 and 03 reset only their own PostgreSQL schemas. Week 03 MongoDB data is retained.
> JDBC tests in Weeks 06 and 08 can erase their own lab data.

# Week 08 - CoinLedger Event-Sourced Loyalty Wallet Lab: immutable events, CQRS, a projector with a checkpoint, and a deliberately flawed CRUD ledger

Verified locally on Apple Silicon with Java 21 and PostgreSQL 16. All 480 Maven tests passed with database coverage enabled, and all 12 lab scenarios passed with 688 assertions. Some sections retain the original predictions and estimates.

Part of the Senior Architect Masterclass. Repository-wide files live in `../00-foundation/` ([README](../00-foundation/README.md), [ROADMAP](../00-foundation/ROADMAP.md), [PROGRESS](../00-foundation/PROGRESS.md), [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md),
[CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md), [CLOUD_EQUIVALENCE](../00-foundation/CLOUD_EQUIVALENCE.md), [ARCHITECTURE_CATALOG](../00-foundation/ARCHITECTURE_CATALOG.md), [TECHNOLOGY_DECISION_MATRIX](../00-foundation/TECHNOLOGY_DECISION_MATRIX.md),
[repository SCENARIO_COVERAGE](../00-foundation/SCENARIO_COVERAGE.md)). The Week 08 scenario map is [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md). The design contract of this week is [GENERATION_BRIEF.md](GENERATION_BRIEF.md). The previous week (a modular monolith, an in-process event bus and idempotent consumers) starts at [../week-07/README.md](../week-07/README.md); this week never reads a file of another week at run time.

## 1. What this lab is

CoinLedger is a small, fictional loyalty wallet. A member earns and redeems points; support views the history; a projection worker builds the read model. The lab implements the SAME HTTP contract twice, as two independent Spring Boot applications that share nothing at run time:

1. an **event-sourced, CQRS application** (`apps/eventsourced`): immutable events with a per-member aggregate version are the source of truth; a pull-based projector with a checkpoint builds the read model asynchronously; snapshots shorten the loading of an aggregate; old event schemas are upcast on read; the past can be queried (`asOfVersion`); the event store is a port with an in-memory adapter (default) and a PostgreSQL 16 adapter where unique constraints and one advisory lock decide the races;
2. a plain **CRUD ledger baseline** (`apps/crud`): one mutable balance and one mutable transaction list per member, deliberately flawed in five pinned ways (no idempotency, no version check, mutable history, no time travel, and a balance updated in place with no history that could prove it), kept as the counter-example.

The lesson is **event sourcing and CQRS as a mechanism, written by hand** (no Axon, no framework): commands versus events, the aggregate version, optimistic concurrency with `expectedVersion` and a bounded retry, idempotent commands by `commandId`, a strongly consistent `/wallet` against eventually consistent `/balance` and `/history` that SAY when they are stale, the pull-based projector and its checkpoint, duplicate and out-of-order delivery (held events), rebuild and reconciliation, snapshots as an optimisation that is never a source of truth, schema evolution with upcasters on read, time travel, and WHEN NOT to use event sourcing. It is not a throughput contest: no document claims that event sourcing is faster, simpler or better than the CRUD ledger without stating the criterion, and the event-sourced app does MORE work per command (an event append plus an asynchronous projection): a PREDICTED direction with a blank measurement table in [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md).

The business story (fictional): member `M1` earns 100 points (command `c-0001`), which is event `EV-000001`, aggregate version 1, balance 100; then redeems 30 (`c-0002`), event `EV-000002`, version 2, balance 70. Replaying the stream gives balance 70 at version 2; the read model catches up to balance 70 with `asOfVersion` 2 and `stale` false. Event ids are `EV-` plus six digits of the GLOBAL position (the CRUD baseline uses `TX-` plus six digits; the shared contract checks `^(EV|TX)-[0-9]{6}$`); versions are per member and contiguous from 1. Every member, command and balance is invented; points are `long` integers, never money.

| Question | Where the lab answers it | Scenario |
|---|---|---|
| Is the balance 70 after replay, and does the read model catch up? | the story on both apps; `/wallet` (strong), `/balance` and `/history` (read model), time travel | S08-01 |
| Do both apps refuse a bad request the same way? | one contract suite (`LedgerContract`, 43 tests) run in both apps; a 38-case table | S08-02 |
| Is a duplicate command ignored? | `commandId`, `Idempotent-Replay: true`, one stored event; the baseline earns twice | S08-03 |
| Is a stale writer rejected and a race safe? | `expectedVersion`, `version_conflict`, bounded retry, 12 parallel redeems | S08-04 |
| Is a delayed projection visibly stale and does it catch up? | pause, write, `stale` true, resume, `stale` false; manual mode with `step` | S08-05 |
| Does the projector tolerate duplicate and out-of-order events? | `inject`: held, applied, drained, duplicate ignored | S08-06 |
| Can a damaged read model be found and healed? | `corrupt`, `reconcile`, `rebuild`; the baseline's edit drift | S08-07 |
| Is a snapshot only an optimisation? | interval, deletion without effect, a corrupted snapshot flagged and healed | S08-08 |
| Can an event schema evolve without losing history? | legacy v1 events upcast on read, stored rows unchanged across a rebuild | S08-09 |
| Does it work on a real database and survive a restart? | PostgreSQL 16 adapter, unique constraints, advisory lock, checkpoint | S08-10 |
| What does event sourcing buy and what does it cost? | the comparison table with numbers read from both apps | S08-11 |
| Does it start safely? | startup refusals that name the property, lab off by default, lab guard | S08-02, S08-12 |

## 2. The two applications, the database and their ports

| Component | Folder | Artefact (after `build.sh`) | Port (127.0.0.1, cleartext HTTP) | Root package | Lab flag |
|---|---|---|---|---|---|
| event-sourced app | `apps/eventsourced` | `coinledger-eventsourced.jar` | 20801 | `com.senior.coinledger` (main class `CoinLedgerApplication`) | `coinledger.lab.enabled` |
| CRUD baseline | `apps/crud` | `coinledger-crud.jar` | 20802 | `com.senior.coinledger.crud` (main class `CrudApplication`) | `coinledger.lab.enabled` |
| PostgreSQL 16 | `compose.yaml`, `db/init/` | container `coinledger-w08-db` (Compose project `coinledger-w08`) | 20805 | database `coinledger`, roles `coinledger_admin` (image and init script only) and `coinledger_app`, one schema `coinledger` | none |

The ports follow the rule `20000 + week * 100 + n` and are fixed: `start.sh` has no `--port` and refuses one. Both apps bind `127.0.0.1` only (`server.address=127.0.0.1`; a different value is refused at startup). The database is used ONLY by the event-sourced app and only in storage mode `jdbc` (property `coinledger.storage` = `memory` | `jdbc`, default `memory`); the CRUD baseline is memory only and has no database driver. The apps may run together (two JVMs at `-Xmx256m` by default, about 0.5 GB of heap limits, ESTIMATE, not a measurement); the PostgreSQL container is capped at 512 MB by Compose. The Spring tests start their OWN servers on random ports and need no running app and no database. The two Maven builds are independent (own `pom.xml`, own `target/`, no parent POM shared, no aggregation).

```mermaid
flowchart LR
    Client["curl, scenarios, contract suites (SIMULATED clients on this Mac)"] -->|"HTTP /api/v1 on 127.0.0.1:20801"| ES["event-sourced app :20801 (commands, strong wallet, read model, projector)"]
    Client -->|"HTTP /api/v1 on 127.0.0.1:20802"| CR["CRUD ledger baseline :20802 (mutable balance and list, memory only)"]
    ES -->|"storage memory: in-process adapters (default)"| Mem["in-memory event, snapshot, read-model and checkpoint stores"]
    ES -.->|"storage jdbc only: JDBC on 127.0.0.1:20805 (SIMULATED production database)"| PG["PostgreSQL 16 container coinledger-w08-db (schema coinledger)"]
    Contract["contract/ shared test sources"] -.->|"compiled into each app by build-helper-maven-plugin (UNVERIFIED, C-02)"| ES
    Contract -.-> CR
```

Nothing in the diagram is a real loyalty programme, bank or database service: the PostgreSQL container is a local stand-in and every call stays on this machine.

## 3. Architecture summary

The event-sourced app is organised as a hexagon-ish layering, and a plain test (`DependencyRulePlainTest`, no ArchUnit) enforces the dependency rule: `domain` is pure Java (no Spring, no Jackson, no jdbc: the `WalletState` aggregate, `WalletRules`, the sealed `WalletEvent`); `application` holds the use cases and the ports (`EventStore`, `SnapshotStore`, `ReadModelStore`, `CheckpointStore`) and may use Jackson only in `EventSerde`; `adapter.memory` and `adapter.jdbc` implement the ports; `web` holds the controllers, the strict JSON reader, the error handler and the lab guard; `config` wires everything by hand and holds `StartupChecks`.

```mermaid
flowchart TD
    C["client"] -->|"POST earn or redeem (commandId, points, optional expectedVersion)"| H["WalletCommandHandler: load state, decide, append"]
    H -->|"append(member, expectedVersion, event): Appended, Duplicate or Conflict"| E[("EventStore port: the source of truth")]
    E --> S["SnapshotService: every N events, best effort"]
    P["ProjectionWorker (daemon thread, auto mode) or POST /lab/projection/step"] -->|"readAfter(checkpoint, batch)"| E
    P --> PS["ProjectionService: idempotent per (member, version), held events, one lock"]
    PS --> R[("ReadModelStore: wallet_view and history_view")]
    PS --> K[("CheckpointStore: wallet-projection")]
    C -->|"GET /wallet: snapshot plus tail events (strong)"| Q["WalletQueryService"]
    Q --> E
    C -->|"GET /balance and /history (eventually consistent, stale flag)"| R
    RC["GET /lab/reconcile: FULL replay versus projection versus snapshot"] --> E
    RC --> R
```

Two consistency worlds meet in one API. The write side decides against the aggregate rebuilt from its events, so the answer to a command and `/wallet` are strongly consistent; the append is atomic per member, and the store (a lock and unique constraints in jdbc mode) is the last word on a race. The read side is derived: the projector pulls events after its checkpoint, applies each to the read model idempotently, and the read model is allowed to lag, which is why every read-model answer carries `asOfVersion`, `headVersion` and `stale`. Everything derived (read model, checkpoint, snapshots) can be thrown away and rebuilt from the events; nothing can rebuild a lost event. The detailed design is in [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md); the decisions are the 16 ADRs in section 12.

## 4. Interfaces

### 4.1 REST of both apps (base path `/api/v1`; bodies must be `application/json`)

| Method and path | Event-sourced app (20801) | CRUD baseline (20802) |
|---|---|---|
| `POST /members/{id}/earn`, `POST /members/{id}/redeem` | body `{"commandId","points","reason","expectedVersion"}` (`commandId` and `points` required): 201 `{"memberId","eventId","version","type","points","balance"}`; a replay answers 200 with the same body and `Idempotent-Replay: true`; 409 `command_conflict`, 409 `version_conflict`; 422 `insufficient_points`, 422 `invalid_points`; 404 `member_not_found` (redeem) | the same shape and codes where the check exists; `commandId` and `expectedVersion` are validated and IGNORED (pinned flaws), so no replay and no `version_conflict` |
| `GET /members` | 200 `{"members":[...]}` | the same |
| `GET /members/{id}/wallet` | strongly consistent `{"memberId","balance","version"}` from snapshot plus tail events | the balance row |
| `GET /members/{id}/wallet?asOfVersion=N` | time travel; 404 `version_not_found` above the head; 400 for a non-integer | 501 `not_supported` |
| `GET /members/{id}/balance`, `GET /members/{id}/history` | the READ MODEL: `asOfVersion`, `headVersion`, `stale` | always consistent, `stale` false |
| `GET /actuator/health` | `{"status":"UP"}` (never depends on the database) | `{"status":"UP"}` |

Every error body has exactly three fields in this order: `{"status":422,"error":"insufficient_points","message":"..."}`. Order of checks for a command: media type 415, JSON shape 400 `invalid_request`, points 422 `invalid_points`, redeem for a member without events 404 `member_not_found`, replay (200) or `command_conflict` (409), `expectedVersion` 409 `version_conflict`, domain rule 422 `insufficient_points`. Without `expectedVersion` the event-sourced app re-reads and re-decides up to 3 attempts IN TOTAL on a concurrent append; with it, no retry. JSON is read strictly (unknown or duplicate properties, wrong types, trailing tokens, bodies over 16 KiB are 400). Unknown path 404 `not_found`, wrong method 405 `method_not_allowed`, anything unexpected 500 `internal_error`.

### 4.2 Lab endpoints (only with the lab flag on; otherwise 404 `not_found` for every method on `/lab/**`)

The lab guard (decision order, part of the contract): flag off gives 404 `not_found` for every method BEFORE the guard; then the `Host` header must be `127.0.0.1:<port>` or `localhost:<port>` (else 403 `forbidden_host`); every POST must carry `X-CoinLedger-Lab: 1` (else 400 `lab_header_required`). POST bodies are empty. The guard is a speed bump against browser attacks, not authentication (known defect 5).

| App | Endpoints |
|---|---|
| event-sourced | `POST /lab/reset`, `GET /lab/info`, `GET /lab/events[?member=]`, `POST /lab/append-legacy?member=&type=&amount=`, `POST /lab/projection/pause`, `/resume`, `/step?max=`, `GET /lab/projection/status`, `POST /lab/projection/inject?eventId=`, `/rebuild`, `/corrupt?member=&balance=`, `GET /lab/snapshot?member=`, `POST /lab/snapshot/take?member=`, `/corrupt?member=&balance=`, `/delete?member=` (an id or `all`), `GET /lab/reconcile` |
| CRUD baseline | `POST /lab/reset`, `GET /lab/info`, `POST /lab/edit-transaction?member=&version=&points=`, `GET /lab/consistency` |

Exact parameters, answers and failure codes are in [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) section 7. Event schema v1 (`PointsEarned {"points"}`, `PointsRedeemed {"amount"}`) is written ONLY through `append-legacy`; schema v2 (`points`, `reason`) is written by commands; v1 is upcast to v2 on READ only (reason `LEGACY`), stored rows are never rewritten.

## 5. Prerequisites

Nothing is installed by this repository and nothing needs `sudo`. Details, versions, the JDK-by-path rule and the Boot 4 caveats are in [docs/02-SETUP.md](docs/02-SETUP.md).

| Need | For | Note |
|---|---|---|
| macOS on Apple Silicon (the scripts use `ps -p`, `lsof`, `/dev/tcp`, bash 3.2) | everything | not expected to work under Windows Git Bash (known defect 16) |
| JDK 21 EXACTLY on `PATH` | build, test, start | `require_java21` refuses another major (exit 1); every scenario calls `require_java_major 21` (exit 2, nothing asserted); `JAVA_HOME` is never read or changed by the scripts, but Maven prefers it, so make `java` and `mvn` agree |
| Maven 3.9.x, curl, bash | build, test, requests | no Maven wrapper; no Mockito, JPA, Spring Data, ArchUnit or event-sourcing framework in either pom |
| Internet | first build and first test run | Boot 4.0.0, starters, `build-helper-maven-plugin` 3.6.0, the PostgreSQL driver (UNVERIFIED, C-01, C-02, C-03) |
| Docker with Compose v2 | ONLY the PostgreSQL lab (S08-10, `--storage jdbc`, the 30 database-gated tests) | everything else works without it |

## 6. Quick start

All commands run from `week-08` (the folder above it contains a space: quote the path when you `cd`). Every output is PREDICTED, never observed.

### 6.1 Check the tools, build, run the tests

```bash
java -version                 # must report 21.x
mvn -v                        # must report Java version 21.x
bash scripts/build.sh all     # two jars; the first run downloads dependencies
bash scripts/test.sh all      # no running app and no database needed
```

PREDICTED: `build complete: eventsourced crud`; then a per-app line `app=eventsourced tests_run=N failures=0 errors=0 skipped=S` and one for `crud`, and `total ...`. Declared executions are 389 for `eventsourced` and 91 for `crud` (about 480 in total); about 30 are PostgreSQL-gated and skipped without a database (a class-level skip may be counted differently by Surefire; verify on the Mac). Only the plain tests: `bash scripts/test.sh eventsourced --tests '*PlainTest'`.

### 6.2 Start the apps

```bash
bash scripts/start.sh --app eventsourced --lab
bash scripts/start.sh --app crud --lab
bash scripts/health.sh
```

PREDICTED: `started app=eventsourced storage=memory lab=true url=http://127.0.0.1:20801`, the same for `crud` on 20802, then two `status=UP` lines and `HEALTHY`. Without `--lab` every `/lab/**` request answers 404. Options of the event-sourced app: `--storage memory|jdbc`, `--projection auto|manual`, `--snapshot-every N`, `--heap 256m`; all are validated before anything starts ([docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md)).

### 6.3 The story on the event-sourced app

```bash
curl -s -i -X POST http://127.0.0.1:20801/api/v1/members/M1/earn   -H 'Content-Type: application/json' -d '{"commandId":"c-0001","points":100}'
curl -s -i -X POST http://127.0.0.1:20801/api/v1/members/M1/redeem -H 'Content-Type: application/json' -d '{"commandId":"c-0002","points":30}'
curl -s http://127.0.0.1:20801/api/v1/members/M1/wallet
curl -s http://127.0.0.1:20801/api/v1/members/M1/balance
curl -s http://127.0.0.1:20801/api/v1/members/M1/history
curl -s "http://127.0.0.1:20801/api/v1/members/M1/wallet?asOfVersion=1"
```

PREDICTED: `201` `{"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100}`, then `201` `EV-000002` version 2 `PointsRedeemed` 30 balance 70; wallet `{"memberId":"M1","balance":70,"version":2}`; balance `{"memberId":"M1","balance":70,"asOfVersion":2,"headVersion":2,"stale":false}` once the projector caught up (right after the write it may still be `stale` true: poll); history with two entries whose `balanceAfter` are 100 and 70; the wallet as of version 1 is `{"memberId":"M1","balance":100,"version":1}`. Send the first command again: `200`, the same body, header `Idempotent-Replay: true`, still ONE event. The same story on the baseline (port 20802) gives the same balance; the replay earns twice and `asOfVersion` answers `501` `not_supported`.

### 6.4 See the read side lag, break it and heal it (event-sourced app, lab mode)

```bash
curl -s -X POST -H 'X-CoinLedger-Lab: 1' http://127.0.0.1:20801/lab/projection/pause
curl -s -X POST http://127.0.0.1:20801/api/v1/members/M1/earn -H 'Content-Type: application/json' -d '{"commandId":"c-0003","points":20}'
curl -s http://127.0.0.1:20801/api/v1/members/M1/wallet        # already 90 (strong)
curl -s http://127.0.0.1:20801/api/v1/members/M1/balance       # still 70, "stale":true
curl -s -X POST -H 'X-CoinLedger-Lab: 1' http://127.0.0.1:20801/lab/projection/resume
# wait until /balance answers "stale":false (balance 90), then:
curl -s -X POST -H 'X-CoinLedger-Lab: 1' "http://127.0.0.1:20801/lab/projection/corrupt?member=M1&balance=999"
curl -s http://127.0.0.1:20801/lab/reconcile                  # M1 "ok":false
curl -s -X POST -H 'X-CoinLedger-Lab: 1' http://127.0.0.1:20801/lab/projection/rebuild
curl -s http://127.0.0.1:20801/lab/reconcile                  # "consistent":true
```

Stuck projector, corrupted snapshot and the other recoveries are procedures in [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) section 9.

### 6.5 With PostgreSQL (Docker)

```bash
bash scripts/db-up.sh                                              # generates the passwords into .run/ (mode 600), starts the container, proves the login
bash scripts/start.sh --app eventsourced --storage jdbc --lab
bash scripts/run-scenario.sh S08-10
bash scripts/stop.sh eventsourced
bash scripts/db-down.sh                                            # keeps the data volume; add --volumes to delete the data
bash scripts/test.sh eventsourced --with-db --tests '*AdapterTest,*JdbcBehaviourTest'
```

The passwords are generated by `db-up.sh` and handed over ONLY through the environment variables `CL_DB_PASSWORD` and `CL_DB_ADMIN_PASSWORD` for the single command that needs them; they are never on a command line, in a URL or in a log, and never in a file of the repository. The container environment shows them to anyone who can run `docker inspect` on this Mac (known defect 17): a throw-away lab database, wrong for production.

### 6.6 Scenarios, stop

```bash
bash scripts/run-scenario.sh list          # the 12 titles
bash scripts/run-scenario.sh S08-01        # one scenario (starts and stops the apps it needs)
bash scripts/run-scenario.sh all           # all 12 in order, then a table
bash scripts/stop.sh all                   # stop both apps (idempotent)
```

## 7. Scenarios

Each scenario script has the full header (purpose, preconditions, commands, assertion count, PREDICTED outcome, hypotheses, fix, rollback, cleanup, runtime ESTIMATE); the narrative is in [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md). Assertion counts are from the scenario headers. Exit status of a scenario: 0 pass (or skipped), 1 an assertion failed, 2 a precondition is missing (nothing asserted: a tool, a jar, Java 21, or the database).

| ID | Title | Needs (built jars; the scenario starts the apps itself) | Assertions | What it proves |
|---|---|---|---|---|
| S08-01 | The story on both apps | both | 38 | M1 earn 100, redeem 30: wallet 70 at version 2, history `balanceAfter` 100 and 70, `/balance` catches up; event-sourced: two v2 events, time travel 100 and 0; baseline: same balance, 501 for time travel |
| S08-02 | Invalid requests refused the same way, lab guard | both | 284 | the same status and `error` for every invalid request on both apps, three-field error body, guard answers (Host, header) |
| S08-03 | Duplicate command | both | 26 | 201 then 200 with `Idempotent-Replay: true`, one event; 409 `command_conflict`; the baseline earns twice (pinned flaw) |
| S08-04 | Stale version and parallel redeems | both | 22 | `expectedVersion` 5 on version 2 gives 409; 12 parallel redeems never overdraw, versions contiguous; the baseline accepts a stale writer |
| S08-05 | Delayed projection | event-sourced | 43 | paused: `/wallet` new, `/balance` old, `stale` true, lag above 0; resume catches up; the same in manual mode with `step` |
| S08-06 | Duplicate and out-of-order delivery | event-sourced | 31 | injection 3, 1, 2, 1: held, applied, applied plus drain, duplicate ignored; counters; equals the replay |
| S08-07 | Corrupt, reconcile, rebuild | both | 31 | reconcile flags a corrupted read model, rebuild heals it, history unchanged; the baseline's edit drift cannot say which side is right |
| S08-08 | Snapshots | event-sourced | 37 | snapshot at version 5, deleting all changes nothing, a corrupted one is flagged and healed |
| S08-09 | Schema evolution | event-sourced | 30 | legacy v1 events upcast on read (`LEGACY`), raw rows unchanged, a rebuild includes them |
| S08-10 | PostgreSQL parity and durability | event-sourced and the DATABASE | 51 | the same story on jdbc, durable across a restart, the constraints decide parallel commands, reset empties the tables |
| S08-11 | The comparison table | both and the source folders | 23 | five questions answered by both apps, main lines of code per app (PREDICTED direction only) |
| S08-12 | Startup safety and the lab guard | both | 72 | refusals that name the property and never a value, lab off 404, guard 403 and 400, no password in the process list or log |

The total is 688 assertions (38 + 284 + 26 + 22 + 43 + 31 + 31 + 37 + 30 + 51 + 23 + 72). The scenario map by requirement is [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md). The five scenarios of spec 4A for this week are: balance 70 after replay (S08-01), duplicate event ignored (S08-03 and S08-06), stale version rejected (S08-04), delayed projection visibly stale then catches up (S08-05), rebuild the projection and evolve the event schema without losing history (S08-07 and S08-09).

## 8. Tests in one table

Own declared `@Test` methods, counted by reading the files while writing this README (the recount belongs to [docs/10-TESTING.md](docs/10-TESTING.md); all PREDICTED to pass, none executed).

| Suite | Own declared tests | Notes |
|---|---|---|
| eventsourced: domain | 27 | `WalletStatePlainTest` 11, `WalletRulesPlainTest` 16 |
| eventsourced: application | 142 | `EventSerdePlainTest` 25, `WalletCommandHandlerPlainTest` 31, `WalletQueryServicePlainTest` 21, `SnapshotServicePlainTest` 14, `ProjectionServicePlainTest` 23, `ProjectionWorkerPlainTest` 13, `ReconciliationServicePlainTest` 15 |
| eventsourced: memory adapters | 22 | `InMemoryEventStorePlainTest` 10, `InMemoryReadModelStorePlainTest` 7, `InMemoryStoresMiscPlainTest` 5 |
| eventsourced: jdbc adapters (PostgreSQL-gated) | 25 | `JdbcEventStoreAdapterTest` 11, `JdbcReadModelStoreAdapterTest` 7, `JdbcSnapshotAndCheckpointAdapterTest` 7; skipped without `CL_DB_PASSWORD` and an open 127.0.0.1:20805 |
| eventsourced: web, config, architecture | 26 + 11 + 15 | `ApiJsonPlainTest` 13, `LabGuardPlainTest` 7, `ApiExceptionHandlerPlainTest` 6; `StartupChecksPlainTest` 11; `DependencyRulePlainTest` 15 |
| eventsourced: Spring tests | 46 | `EventSourcedBehaviourTest` 36, `EventSourcedLabOffTest` 5, `EventSourcedJdbcBehaviourTest` 5 (PostgreSQL-gated); `EventSourcedContractTest` has 0 own tests (it extends the shared suite) |
| eventsourced total (own) | 314 | the 30 PostgreSQL-gated tests are the 25 jdbc adapter tests plus the 5 of `EventSourcedJdbcBehaviourTest` |
| crud | 48 | `LedgerServicePlainTest` 16, `StartupChecksPlainTest` 2, `LabGuardPlainTest` 7, `ApiJsonPlainTest` 9, `CrudFlawTest` 10, `CrudLabOffTest` 4; `CrudContractTest` has 0 own tests; the flaw tests PIN behaviour that must never be copied |
| shared `LedgerContract` | 43 | lives once under `contract/`, compiled into each app by `build-helper-maven-plugin` (UNVERIFIED, C-02), run in BOTH apps |
| shared `EventSourcingContract` | 32 | run in the event-sourced app only |
| Own total / executions | 362 own; 75 contract tests declared once; 437 distinct declared; 480 declared executions (eventsourced 314 + 75 = 389; crud 48 + 43 = 91) | PREDICTED, UNVERIFIED; `test.sh all` prints the real total; 30 tests are PostgreSQL-gated (25 adapter tests plus 5 `EventSourcedJdbcBehaviourTest`) |

## 9. How to read the documents and the results

Reading order for a learner: this README, then [01 Requirements](docs/01-REQUIREMENTS.md) (what must be true), [04 Concepts](docs/04-CONCEPTS.md) (the ideas, with analogies and worked examples), [03 Architecture](docs/03-ARCHITECTURE.md) (how the pieces fit), [06 Code walkthrough](docs/06-CODE-WALKTHROUGH.md) (class by class), then run [02 Setup](docs/02-SETUP.md) and [09 Scenarios](docs/09-SCENARIOS.md) on the Mac. For an operator: [07 Configuration](docs/07-CONFIGURATION.md), [08 Runbook](docs/08-RUNBOOK.md), [20 Incidents and RCA](docs/20-INCIDENTS-AND-RCA.md). For a reviewer: [10 Testing](docs/10-TESTING.md), [17 Verification](docs/17-VERIFICATION.md) (check IDs C-01 .. C-20 and the 41 known defects). For the interview: [13 Questions](docs/13-QUESTIONS.md), [15 Leadership](docs/15-LEADERSHIP.md), [22 Decision defence](docs/22-DECISION-DEFENSE.md) and, above all, ADR-016 on when NOT to use event sourcing.

- A scenario PASS proves only what it asserts: a status, an error code, a count, an equality. It does not prove that the system is fast, safe or production ready. The contract suites and scenarios compare BEHAVIOUR; no document claims a throughput or latency difference between the two apps, and every such number is BLANK until measured. PREDICTED direction: the event-sourced app does more work per command (an event append plus an asynchronous projection; in jdbc mode one advisory lock serialises all appenders); the prediction would be wrong if the measurement table of [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) shows no difference within its run-to-run noise.
- The line counts of S08-11 are a structural hint (the event-sourced app is PREDICTED to need more main code than the CRUD baseline for the same HTTP contract); more code is NOT evidence that it is worse, and the CRUD baseline's smaller code buys nothing it can prove (history, idempotency, a past balance).
- Event sourcing makes an audit trail POSSIBLE (every change is an immutable event with a version and a time) and makes erasure HARD (events are never deleted; crypto-shredding or a redaction event is not built, known defect 6). No regulatory compliance outcome is claimed.
- A scenario that exits 2 asserted nothing: read the one line it printed and start or build what it names. When a result disagrees with a prediction, [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) says what to check first before blaming the code.

## 10. Safe handling of artefacts

The ONLY secrets of this week are the two generated database passwords. `bash scripts/db-up.sh` writes them to `.run/db-password` (application role) and `.run/db-admin-password` (container superuser) with mode 600 in a folder of mode 700; they travel only through process environments (`CL_DB_PASSWORD`, `CL_DB_ADMIN_PASSWORD`), never through a file of the repository, an argument list, a URL or a log; `.run/` is git-ignored together with `target/`, `.env` and `*.log`. `env.example` has one non-secret key, `CL_HEAP`; copy it to `.env` only if you want a different heap (`.env` is parsed line by line for that one key and never sourced as shell code). `.run/` also holds the pid files, logs, small state files (`<app>.pid`, `.log`, `.lab`, `.storage`) and `results/`. Do not paste `.run/` password files, `docker inspect` output or a jdbc application log into a chat or ticket without checking it first. The API has no authentication at all (known defect 5): anyone who reaches `127.0.0.1` can write events, and the lab endpoints are guarded only by flag, Host and a custom header. Never enable lab mode or change `server.address` on a shared host: any `server.address` other than `127.0.0.1` is refused at startup on purpose.

## 11. Repository map

```text
week-08/
  README.md                       this file
  SCENARIO_COVERAGE.md            requirement to scenario to test map for this week
  GENERATION_BRIEF.md             design contract and known-defects list for the generation tools and authors
  env.example                     template for .env (CL_HEAP only; no secret)
  compose.yaml                    PostgreSQL 16, project coinledger-w08, container coinledger-w08-db, 127.0.0.1:20805
  db/init/10-roles-and-schemas.sh role coinledger_app and schema coinledger (first start with an empty volume only)
  .gitignore, .gitattributes
  contract/src/test/java/com/senior/coinledger/contract/
                                  LedgerContract (43 tests), EventSourcingContract (32), ContractClient, Json: shared black-box suites, no pom of its own
  apps/
    eventsourced/ pom.xml  src/main/java  src/main/resources  src/test/java   -> target/coinledger-eventsourced.jar (port 20801)
    crud/         pom.xml  src/main/java  src/main/resources  src/test/java   -> target/coinledger-crud.jar         (port 20802)
  scripts/                        lib, build, start, stop, health, test, reset, db-up, db-down, run-scenario (10 .sh files)
  scenarios/                      S08-01.sh .. S08-12.sh
  docs/                           22 documents (06a-06c are tool-generated listings) and adr/ (index plus ADR-001..016)
  .run/                           created at run time (git-ignored): <app>.pid/.log/.lab/.storage, db-password, db-admin-password, results/
```

Event-sourced package layout under `com.senior.coinledger`: `domain` (pure), `application` and `application.port` (use cases and ports), `adapter.memory`, `adapter.jdbc`, `web`, `config`. CRUD under `com.senior.coinledger.crud`: `LedgerService`, `MemberAccount`, `TransactionRecord`, `LedgerRepository`, `web`, `config`. Build products used by the scripts: `apps/<dir>/target/<jar>` (`java -jar`, the repackaged Spring Boot jar).

## 12. Documentation map

| Document | Contents |
|---|---|
| [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md) | Actors, use cases, functional requirements read from the HTTP contract and the code, quality attributes, invariants, acceptance criteria and matrix, assumptions, non-goals |
| [docs/02-SETUP.md](docs/02-SETUP.md) | macOS Apple Silicon setup (JDK 21 by path, Maven, Docker for the PostgreSQL lab), generated per-lab passwords, `build.sh`, Boot 4.0.0 and build-helper caveats, first-run checklist, troubleshooting |
| [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md) | Layers and the dependency rule, command and query paths, the projector, the ports and adapters, PostgreSQL schema, the baseline, diagrams |
| [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md) | Study guide: events versus commands, the aggregate version, optimistic concurrency, idempotency, CQRS, projection, snapshots, upcasting, time travel, kid-friendly analogies and worked examples |
| [docs/05-NOTES.md](docs/05-NOTES.md) | Study notes, mental models, production checklist, anti-patterns, glossary |
| [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md) | File-by-file and method-by-method explanation of both apps |
| [docs/06a-SOURCE-LISTING-MAIN.md](docs/06a-SOURCE-LISTING-MAIN.md) | Generated full listing of the main sources and resources |
| [docs/06b-SOURCE-LISTING-TEST.md](docs/06b-SOURCE-LISTING-TEST.md) | Generated full listing of the tests and the shared contract suites |
| [docs/06c-SOURCE-LISTING-SCRIPTS.md](docs/06c-SOURCE-LISTING-SCRIPTS.md) | Generated full listing of scripts, scenarios, compose file and init script |
| [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md) | Every property and environment variable of both apps and the scripts, defaults, startup refusals with their exact messages, script options, restart matrix |
| [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) | Start, stop, health, reset, db-up and db-down, scenarios, the lab endpoints with their exact guard rules, procedures for a stuck projector and a corrupted snapshot, troubleshooting |
| [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) | S08-01 .. S08-12 in full |
| [docs/10-TESTING.md](docs/10-TESTING.md) | Every test class and test, the recount, the contract suites, the database-gated tests, limitations |
| [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) | Why no throughput claim between the two apps is made, the PREDICTED cost of append plus projection, blank result templates |
| [docs/12-SECURITY.md](docs/12-SECURITY.md) | Threat model, trust boundaries, abuse cases, the lab guard, secrets handling, lab-only shortcuts, residual risks |
| [docs/13-QUESTIONS.md](docs/13-QUESTIONS.md) | Interview questions with answers and senior-architect defence questions |
| [docs/14-CLOUD-MAPPING.md](docs/14-CLOUD-MAPPING.md) | Production services versus local substitutes for the event store, the projector and the read model |
| [docs/15-LEADERSHIP.md](docs/15-LEADERSHIP.md) | Stakeholders, ADR defence, delegation, risk register, estimation, incident communication |
| [docs/16-DAILY-LESSONS.md](docs/16-DAILY-LESSONS.md) | Daily sessions, optional revision day, mastery rubric |
| [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) | Checks C-01 .. C-20, known defects and limitations (section 8, 41 items), results template |
| [docs/18-TECHNOLOGY-COMPARISONS.md](docs/18-TECHNOLOGY-COMPARISONS.md) | Event sourcing versus CRUD and the alternatives, with predicted directions and blank tables |
| [docs/19-CAPACITY-PLANNING.md](docs/19-CAPACITY-PLANNING.md) | Traffic model and budgets; see also [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md) |
| [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) | Scenario runbooks, decision trees, blameless postmortems |
| [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md) | From CRUD to events, schema evolution beyond one upcast, rollout, rollback, risks |
| [docs/22-DECISION-DEFENSE.md](docs/22-DECISION-DEFENSE.md) | Stakeholder challenges, competing proposals, reversal conditions |
| [docs/adr/README.md](docs/adr/README.md) | Index of the architecture decision records |
| [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md) | Requirement to scenario to test map for this week |

Architecture decision records ([index](docs/adr/README.md)):

| ADR | Decision |
|---|---|
| [ADR-001](docs/adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md) | A CRUD ledger baseline versus an event-sourced ledger |
| [ADR-002](docs/adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md) | Events as the source of truth, and the aggregate version |
| [ADR-003](docs/adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md) | Optimistic concurrency: `expectedVersion` and a bounded retry |
| [ADR-004](docs/adr/ADR-004-idempotent-commands-by-command-id.md) | Idempotent commands by `commandId` |
| [ADR-005](docs/adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md) | CQRS: a separate read model and its staleness contract |
| [ADR-006](docs/adr/ADR-006-pull-based-projector-with-checkpoint.md) | A pull-based projector with a checkpoint |
| [ADR-007](docs/adr/ADR-007-duplicate-and-out-of-order-events-at-the-projector.md) | Duplicate and out-of-order events at the projector |
| [ADR-008](docs/adr/ADR-008-projection-rebuild-and-reconciliation.md) | Projection rebuild and reconciliation |
| [ADR-009](docs/adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md) | Snapshots as an optimisation, never a source of truth |
| [ADR-010](docs/adr/ADR-010-event-schema-evolution-with-upcasters.md) | Event schema evolution with upcasters |
| [ADR-011](docs/adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md) | Event-store ports with a memory and a PostgreSQL adapter |
| [ADR-012](docs/adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md) | PostgreSQL event table constraints and serialised appends |
| [ADR-013](docs/adr/ADR-013-time-travel-queries-as-of-version.md) | Time-travel queries as of a version |
| [ADR-014](docs/adr/ADR-014-lab-guard-host-header-and-custom-header.md) | The lab guard: Host header and custom header |
| [ADR-015](docs/adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md) | Testing event-sourced code: given-when-then and replay |
| [ADR-016](docs/adr/ADR-016-when-not-to-use-event-sourcing.md) | When NOT to use event sourcing |

The complete source, scripts, scenarios and tests are printed in the generated volumes 06a, 06b and 06c, linked from [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md). Week 07 (the in-process event bus and idempotent consumers this week builds on) is the neighbour before; Week 10 (the transactional outbox and saga: the step that turns a stored event into a published one) and Week 11 (brokers) come after; the order is in the [ROADMAP](../00-foundation/ROADMAP.md).

## 13. Honest status and limitations

What is verified: nothing was executed. The table separates what was only read from what only a run on the Mac can settle.

| Item | Status | Note |
|---|---|---|
| Source code of both apps (`apps/*/src/main`) | GENERATED / NOT EXECUTED | Never compiled. Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 API shapes are UNVERIFIED (checks C-01, C-04) |
| Tests: 314 eventsourced + 48 crud own declared methods, plus `LedgerContract` (43, run in both apps) and `EventSourcingContract` (32) | GENERATED / NOT EXECUTED | All PREDICTED to pass, none executed; 480 declared executions; [docs/10-TESTING.md](docs/10-TESTING.md) owns the recount |
| Scripts (bash 3.2 style) | GENERATED / NOT EXECUTED | Never run, not even syntax-checked by a shell (check C-04: each app builds and starts on its port). A review round added `require_java_major 21` to `scripts/lib.sh` and to every scenario (exit 2 on another Java major) |
| Scenarios S08-01 .. S08-12 (688 assertions) | GENERATED / NOT EXECUTED | All expectations are PREDICTIONS; S08-10 needs PostgreSQL (exit 2 without it) |
| Maven resolution (Spring Boot 4.0.0, starters, `build-helper-maven-plugin` 3.6.0 adding `contract/`, the PostgreSQL driver, HikariCP) | UNVERIFIED | Checks C-01, C-02, C-03; Boot 4.0.0 could not be resolved on the generation machine (known defects 7 and 27) |
| The PostgreSQL adapters (advisory lock, unique violations translated to Conflict and Duplicate, the position sequence, the schema script) | UNVERIFIED | Checks C-14, C-15; only read, never executed (known defects 9 and 22) |
| Docker, Compose, the `postgres:16` ARM64 image, the init script | UNVERIFIED | Check C-14 |
| Lab guard and startup refusals (Host, header, loopback-only URL, the property named and never the value) | UNVERIFIED | Check C-17 |
| Jackson 3 record field order of the lab bodies | UNVERIFIED | Known defect 23 |
| Performance numbers | None exist | Every measurement table is blank; no throughput or latency difference between the two apps is claimed ([docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md)) |
| Static review rounds | Done by reading only | Reviewers recounted tests and assertions and changed some files after the brief was written (the files are the truth where they differ from the brief); nothing was compiled or run after the changes |
| Not demonstrated | Out of scope | Authentication and authorisation, erasure, a transactional outbox or change-data-capture (Week 10), brokers (Week 11), several aggregates and sagas, multi-instance projection, an event-sourcing framework, any production deployment |
| Documents (22 plus ADRs) | GENERATED | Static consistency review only |
| `.executed` marker | Absent | Create it only after your own runs, see [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md) |

Known limitations (the numbering is that of [17 section 8](docs/17-VERIFICATION.md), 41 items, all OPEN):

| # | Where | Limitation | Status |
|---|---|---|---|
| 1 | whole project | The domain is tiny (two event types, one aggregate): event sourcing costs more structure here than a CRUD ledger needs; the lab shows the mechanism, not that it is the right default | OPEN |
| 2 | baseline | The CRUD baseline is memory-only and `synchronized` per member; it shows the missing history, idempotency, version check and audit, not a database lost update (which a CRUD ledger on a database without a lock or version column would have) | OPEN |
| 3 | event store | The jdbc append is serialised by one advisory lock (all members, one writer at a time): correct, simple and a throughput ceiling; position gaps after a rolled-back transaction are harmless to the projector but visible in event ids | OPEN |
| 4 | projection | The projector is PULL based: the read model lags by up to the poll interval plus processing time; the transactional outbox or change-data-capture alternative is not built (Week 10) | OPEN |
| 5 | security | No authentication or authorisation on any endpoint; the lab guard raises the bar against browser attacks but is not authentication; any local process can write events | OPEN |
| 6 | privacy | Events are immutable and never deleted: a right-to-erasure request cannot be met by deleting rows; crypto-shredding or a redaction event is not built | OPEN |
| 7 | build | Spring Boot 4.0.0 (pinned) and the PostgreSQL driver managed by it could not be resolved or verified on the generation machine | OPEN |
| 8 | build | The shared contract sources are compiled into each app through a build-helper plugin (UNVERIFIED, C-02): the builds are independent but the shared source folder is a coupling point | OPEN |
| 9 | tests | The database-gated tests and S08-10 are skipped or exit 2 without PostgreSQL; the PostgreSQL behaviour is UNVERIFIED until C-14 and C-15 are run | OPEN |
| 10 | snapshots | Saving is best effort and failures are swallowed and counted; a snapshot is validated only by the version check and by reconciliation, not on every load | OPEN |
| 11 | schema evolution | Only one upcast step (v1 to v2) exists and is tested; a chain of several steps, a breaking change that needs a new event type, and a downcast for old readers are not built | OPEN |
| 12 | projection | Held out-of-order events live in memory only (after a restart they are re-read through the checkpoint, which is not right for events that were only injected); a rebuild takes the projector lock, so it pauses projection | OPEN |
| 13 | reconciliation | `/lab/reconcile` replays EVERY stream in full for every call: O(total events), fine for a lab, wrong for load | OPEN |
| 14 | commands | The dedupe key (member, `commandId`) is kept for ever in the event table (no retention window); the same `commandId` on two members is two commands | OPEN |
| 15 | time | `recordedAt` comes from the wall clock of the application at append time, not from the event itself; it is informational and no rule depends on it | OPEN |
| 16 | scripts | The scripts target macOS (`ps -p`, `lsof`, `/dev/tcp`), not Windows Git Bash; `build.sh` skips test compilation; `run-scenario.sh all` never starts anything itself | OPEN |
| 17 | secrets | The database password is generated per lab and visible to anyone who can run `docker inspect` on the container: acceptable for a local lab, wrong for production | OPEN |
| 18 | reads | A client that reads `/balance` right after a write may see the old balance (`stale` true) by design; use `/wallet` or poll | OPEN |
| 19 | snapshots | The snapshot writer builds the next snapshot from the current state, which trusts an existing snapshot: a corrupted one can be copied forward until reconciliation or a delete notices it | OPEN |
| 20 | projection | A worker pass that throws is counted and swallowed and the failure count is not exposed; `rebuild()` increments `applied`, so the counter is not a count of distinct events | OPEN |
| 21 | lab | `/lab/reset` is one projector critical section but does not block concurrent commands: a racing command may land on either side; the lab is meant for one operator | OPEN |
| 22 | PostgreSQL | The runtime behaviour of the jdbc adapters (sequence and column grammar, unique-violation translation, transaction and advisory-lock behaviour) was only read, never executed | OPEN |
| 23 | JSON | The field order of record-based response bodies (lab step, rebuild, status, reconcile) relies on Jackson 3 keeping record component order with alphabetical sorting disabled; never executed | OPEN |
| 24 | lab | `append-legacy` builds the `commandId` as `legacy-` plus the head position plus one; in jdbc mode a position gap makes that differ from the real position (the contract only checks the prefix) | OPEN |
| 25 | queries | `asOfVersion` accepts at most 18 digits: 19 or more digits answer 400 `invalid_request` instead of 404 `version_not_found` | OPEN |
| 26 | lab | The lab controller is conditional on the property string `true`, while the guard filter reads the flag through the Boolean binder: a value such as `yes` leaves the controller absent but the guard passing, so every lab path answers 404 | OPEN |
| 27 | build | The Boot 3 `DataSource` auto-configuration class names in `excludeName` are inert under Boot 4 (the Boot 4 names are excluded too); Boot 4.0.0 itself was not available to check, only 4.0.3 and 4.1.0 | OPEN |
