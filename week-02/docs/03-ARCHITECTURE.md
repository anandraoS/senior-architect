# 03 - Architecture (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. The architecture below is read from the generated code, `compose.yaml`, `db/schema.sql` and
`application.properties`; nothing was run. Behaviour that depends on PostgreSQL, HikariCP, pgjdbc or Spring Boot 4 internals is
marked UNVERIFIED. All infrastructure in the diagrams is SIMULATED locally (a Docker Compose container stands in for a managed
database service). All numbers are PREDICTED, ILLUSTRATIVE, ESTIMATE or ASSUMPTION.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [04 Concepts](04-CONCEPTS.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [09 Scenarios](09-SCENARIOS.md) | [19 Capacity planning](19-CAPACITY-PLANNING.md) |
[21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) | [ADR index](adr/README.md) | repository files:
[ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md),
[CLOUD_EQUIVALENCE](../../00-foundation/CLOUD_EQUIVALENCE.md), [TECHNOLOGY_DECISION_MATRIX](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)

## 1. What this document covers

C4 levels 1 to 3 as Mermaid flowcharts, the deployment view, ten sequence diagrams (healthy reserve, out of stock, duplicate
key replay, concurrent duplicate key rollback, confirm, expiry sweep, confirm versus expiry race, pool exhaustion `db_busy`,
admission shedding, deadline cancellation), data flow, the schema as an ER diagram with its constraints and partial indexes,
transaction boundaries, the concurrency and consistency view, synchronous versus asynchronous choices, trust boundaries,
failure modes, observability, the scaling evolution (single service, replicas with a global connection budget, read replica,
sharding, queue-based admission), alternatives and trade-offs, and the decision map. Source paths are relative to
`src/main/java/com/senior/phonerush/` unless stated.

## 2. Architectural drivers

| Driver | Consequence in the design |
|---|---|
| Inventory correctness beats everything: exactly three of ten, never an oversell | The database arbitrates: one conditional `UPDATE` under the row lock, inside one transaction with the reservation insert (ADR-003) |
| Retries and double clicks are normal | Idempotency key with a `UNIQUE` constraint as final arbiter; a losing duplicate rolls back and replays (ADR-004) |
| The database is the scarce resource | Small bounded connection pool, bounded admission lanes in front, short transactions, no payment inside a transaction (ADR-008, ADR-010, ADR-015) |
| Browsing must not starve paying | Two separate admission lanes (bulkhead), so read overload cannot take checkout permits (ADR-010) |
| Every wait must have an end | Lane wait, queue bound, Hikari acquisition timeout, query timeout, transaction timeout, request deadline (ADR-008, ADR-011) |
| Teach by contrast | Flawed baselines (unsafe read-modify-write, unbounded admission) exist, isolated and lab-gated, next to the correct implementations (ADR-003, ADR-010) |
| Real database semantics | PostgreSQL 16 in Compose, tests against it, no H2 (ADR-002, ADR-012) |
| Safe by default on a laptop | Loopback only, admin disabled until a token exists, lab endpoints off, per-run random passwords (ADR-013, ADR-014) |
| Testable time | An injected `Clock`, not SQL `now()` (ADR-006) |
| Simplicity | One module, plain SQL through `JdbcClient`, no JPA, no Flyway, no broker (ADR-007, ADR-016) |

## 3. C4 level 1: system context

```mermaid
flowchart TB
    SH["Shopper (S001 to S010, untrusted client)"]
    AD["Administrator (trusted, holds the per-run admin token)"]
    LO["Lab operator (the learner, same machine)"]
    subgraph SYS["PhoneRush flash-sale system (one Spring Boot application, SIMULATED shop)"]
        APP["PhoneRush application (cart, reserve, confirm, expire)"]
    end
    DB[("PostgreSQL 16 (SIMULATES a managed relational database service)")]
    PAY["Payment provider (SIMULATED: a pure Java function, no network)"]
    SH -->|"HTTP on 127.0.0.1:20201"| APP
    AD -->|"HTTP with X-Admin-Token"| APP
    LO -->|"scripts, lab tools, jcmd, jfr, psql in the container"| APP
    LO -->|"db.sh psql, activity, locks, invariants"| DB
    APP -->|"JDBC over HikariCP, 127.0.0.1:20202"| DB
    APP -.->|"in-process call, outside any transaction"| PAY
```

There is no external system. The payment provider is a function inside the JVM, the database is a container on the same machine,
and nothing is called over a network except loopback.

## 4. C4 level 2: containers

```mermaid
flowchart LR
    subgraph MAC["Apple Silicon Mac (all ports bound to 127.0.0.1)"]
        subgraph JVM1["JVM 1: normal instance, port 20201, schema phonerush"]
            APP1["PhoneRush (Spring MVC, Tomcat, atomic strategy, bounded lanes)"]
            POOL1["HikariCP pool, 10 connections"]
        end
        subgraph JVM2["JVM 2: FLAWED baseline instance, port 20203, schema baseline, lab only"]
            APP2["PhoneRush (unsafe strategy, optional gap)"]
            POOL2["HikariCP pool, 10 connections"]
        end
        subgraph TOOLS["Operator tools (bash 3.2 scripts and plain Java mains)"]
            SCR["scripts/*.sh and scenarios/*.sh"]
            CLI["FlashSaleClient, LoadGenerator, LittleLaw (target/classes)"]
            JDK["jcmd and jfr from the JDK"]
        end
        subgraph DOCKER["Docker Desktop VM (SIMULATED infrastructure)"]
            PG[("Container phonerush-w02-db: PostgreSQL 16, database phonerush, schemas phonerush, baseline, phonerush_test, volume phonerush-w02-pgdata")]
        end
    end
    CLI -->|"HTTP"| APP1
    CLI -->|"HTTP"| APP2
    SCR -->|"start, stop, health, seed"| APP1
    SCR -->|"docker compose -p phonerush-w02 exec, sh -c psql"| PG
    JDK -.->|"attach"| APP1
    APP1 --> POOL1
    APP2 --> POOL2
    POOL1 -->|"TCP 127.0.0.1:20202, role phonerush_app"| PG
    POOL2 -->|"TCP 127.0.0.1:20202, role phonerush_app"| PG
```

| Container | Technology | Responsibility | Notes |
|---|---|---|---|
| Normal instance | Spring Boot 4.0.0 (UNVERIFIED), Java 21, Spring MVC on Tomcat, platform threads (`--vthreads` for virtual threads) | The correct shop | Port 20201, schema `phonerush` |
| Baseline instance | The same jar with `phonerush.reservation.mode=unsafe`, `phonerush.lab.enabled=true`, `PHONERUSH_DB_URL` with `currentSchema=baseline` | The flawed read-modify-write, for contrast | Port 20203; started only by `start.sh --baseline`; its own pid, port and log files |
| PostgreSQL | `postgres:16` container, `max_connections=100`, `pg_stat_statements`, `log_min_duration_statement=250`, 512 MiB, health check over TCP | Real locking, MVCC, constraints | Roles `phonerush_admin` (superuser from the image) and `phonerush_app` (owner of three schemas, `pg_monitor` for `db.sh`) |
| Operator tools | Bash 3.2 scripts, `java -cp target/classes` mains, `jcmd`, `jfr` | Start, stop, seed, load, observe | Passwords and token via environment and curl stdin config only |

Isolation of the two instances: both use the same database and the same role but different schemas (`currentSchema`), so the
baseline's oversell can never touch the correct instance's data, and the tests use a third schema, `phonerush_test`.

## 5. C4 level 3: components of the application JVM

```mermaid
flowchart TB
    subgraph WEB["api package"]
        FLT["RequestContextFilter (OncePerRequestFilter): request id, deadline header"]
        CTRL["Controllers: Product, Cart, Checkout, Reservation, Inventory"]
        IDS["Ids: strict identifier validation"]
        EXH["ApiExceptionHandler: ApiException, db_busy 503, deadline 504, shape of every error"]
        RC["RequestContext: ThreadLocal id and deadline, wrap, wrapSupplier"]
    end
    subgraph ADM["admin package"]
        AA["AdminAuth: empty token means 503, wrong token 401, constant-time compare"]
        AC["AdminController: expire, fixture reset, stats"]
    end
    subgraph LAB["lab package (lab mode only)"]
        LC["LabController: hold, slow, pin, nopin, context"]
    end
    subgraph ADMISSION["admission package"]
        ADMN["Admission: owns the checkout lane and the read lane"]
        GATE["AdmissionGate: fair Semaphore, bounded waiting room, counters"]
    end
    subgraph SVC["service package"]
        CS["CheckoutService"]
        CF["ConfirmService"]
        CA["CartService, ProductService, InventoryService"]
        STR["CheckoutStrategy: AtomicCheckoutStrategy or UnsafeCheckoutStrategy"]
        EXP["ExpiryService and ExpiryWorker (@Scheduled)"]
        FX["FixtureService: idempotent startup seed, explicit reset"]
        SP["SimulatedPayment: pure function"]
    end
    subgraph REPO["repo package (JdbcClient, named parameters, explicit SQL)"]
        IR["InventoryRepository"]
        CR["CartRepository"]
        RR["ReservationRepository"]
        SE["StockEventRepository"]
        FR["FixtureRepository"]
    end
    CFG["config package: PhoneRushProperties, StrategyConfig (refuses unsafe or unbounded without lab), ClockConfig (Clock bean)"]
    DS[("DataSource: HikariCP, then PostgreSQL")]
    FLT --> RC
    FLT --> CTRL
    CTRL --> IDS
    CTRL --> CS
    CTRL --> CF
    CTRL --> CA
    AC --> AA
    AC --> EXP
    AC --> FX
    LC --> ADMN
    CS --> ADMN
    CF --> ADMN
    CA --> ADMN
    ADMN --> GATE
    CS --> STR
    CF --> SP
    CF --> RR
    STR --> IR
    STR --> CR
    STR --> RR
    STR --> SE
    EXP --> RR
    EXP --> IR
    EXP --> SE
    CA --> IR
    CA --> CR
    FX --> FR
    FX --> RR
    FX --> SE
    CFG -.-> STR
    CFG -.-> ADMN
    IR --> DS
    CR --> DS
    RR --> DS
    SE --> DS
    FR --> DS
    EXH -.-> CTRL
```

Component responsibilities, concurrency and transaction notes:

| Component | Responsibility | Concurrency and transaction notes |
|---|---|---|
| `RequestContextFilter` | Binds a `RequestContext` (request id, optional `X-Deadline-Ms` 1..30000) to the serving thread, echoes `X-Request-Id`, clears in `finally` | `ThreadLocal`; a bad deadline header is a 400 before any work |
| `Ids` | Strict patterns for shopper, SKU, key and reservation id | Pure static functions; invalid input never reaches SQL or a log line |
| Controllers | Thin: validate, call one service, shape the response | No state |
| `Admission` / `AdmissionGate` | Two lanes `checkout` and `read`: fair `Semaphore` permits, `AtomicInteger waiting` for the bounded waiting room, `LongAdder` counters | Thread-safe by construction; the gate holds no database connection, it limits how many requests may try to use one |
| `CheckoutService` | `RequestContext.requireTime()`, then `admission.checkout().execute(remainingMs, () -> strategy.reserve(cmd))` | The permit is held for the whole transaction |
| `AtomicCheckoutStrategy` | The correct reservation (section 7.1) | One `TransactionTemplate` transaction, timeout 5 s, default isolation (READ COMMITTED), one connection |
| `UnsafeCheckoutStrategy` | Lab-only flawed baseline: plain read, optional gap, absolute write, insert; each statement in its own auto-commit | No transaction at all, by design |
| `ConfirmService` | Find, simulate payment, guarded confirm `UPDATE`, re-read | No transaction; each call is its own statement; payment holds no connection |
| `ExpiryService` | `findDueIds`, then one short transaction per reservation (guarded `UPDATE ... RETURNING`, stock increment, event) | `AtomicLong expiredTotal`, `volatile Instant lastRunAt`; safe with two concurrent sweepers |
| `ExpiryWorker` | `@Scheduled(fixedDelay = interval-ms)` calls `expireDue(clock.instant(), batch)` when `worker-enabled` | Takes pool connections outside the lanes (known defect 26); logs and continues on failure |
| `FixtureService` | `@EventListener(ApplicationReadyEvent)` seeds only what is missing; `reset(stock)` is the destructive reset of THIS schema | One transaction for the reset |
| Repositories | SQL with named parameters, ints boxed with `Integer.valueOf` (known defect 1) | Stateless; participate in a surrounding transaction when one is bound to the thread |
| `ApiExceptionHandler` | One error body shape; maps `CannotGetJdbcConnectionException` and relatives to 503 `db_busy`, `QueryTimeoutException` and 57014 to 504, lock failures to 503 | No SQL, no class names in responses |
| `StrategyConfig`, `Admission` constructor | Refuse `unsafe` or `unbounded` unless `phonerush.lab.enabled=true`; validate TTL, batch and interval | Fail at startup, not at request time |
| `LabController` | `/lab/hold`, `/lab/slow`, `/lab/pin`, `/lab/nopin`, `/lab/context` | Exists only with `phonerush.lab.enabled=true`; `pin` and `nopin` do not use a lane or the database |

## 6. Deployment view

```mermaid
flowchart TB
    subgraph HOST["Personal Mac, macOS, loopback 127.0.0.1 only"]
        subgraph P1["Process: java -jar target/phonerush.jar --server.port=20201 (heap 512m, G1)"]
            T1["Tomcat: up to 200 platform threads, or virtual threads with --vthreads"]
            H1["HikariCP phonerush: max 10, min idle 10, connection timeout 1000 ms"]
        end
        subgraph P2["Process: second JVM, port 20203, schema baseline (only S02-03, lab only)"]
            H2["HikariCP phonerush: max 10"]
        end
        subgraph DD["Docker Desktop (Linux VM, about 4 GiB, SIMULATED infrastructure)"]
            subgraph CMP["Compose project phonerush-w02"]
                C1[("Container phonerush-w02-db, postgres:16, mem_limit 512m, shm_size 128m, max_connections 100")]
                V1[["Named volume phonerush-w02-pgdata"]]
                M1[["Init script packaged in /docker-entrypoint-initdb.d"]]
            end
        end
        RUN[".run/ (mode 700): db passwords, admin token, pid files, logs, results"]
    end
    H1 -->|"127.0.0.1:20202 to 5432"| C1
    H2 -->|"127.0.0.1:20202 to 5432"| C1
    C1 --- V1
    C1 --- M1
    RUN -.->|"environment variables only"| P1
    RUN -.->|"environment variables only"| C1
```

| Aspect | Value |
|---|---|
| Host ports | 20201 application, 20202 PostgreSQL (`127.0.0.1:20202:5432` published), 20203 baseline instance |
| Network exposure | Nothing is reachable from outside the machine; the database is published on loopback only |
| Compose | Project `phonerush-w02`, one service `db`, `restart: "no"`, health check `pg_isready -h 127.0.0.1` (a TCP check, so it cannot pass during the unix-socket-only init phase) |
| Secrets | Two random 32-character passwords generated into `.run/` (mode 600), passed through the environment to Compose (`${...:?}` refuses to start without them) and to the JVM (`PHONERUSH_DB_PASSWORD`); the admin token through `PHONERUSH_ADMIN_TOKEN` |
| Initialisation | `db/init/10-roles-and-schemas.sh` runs once on an EMPTY volume: role `phonerush_app` (no superuser), three schemas, `pg_stat_statements` extension, `pg_monitor` grant; a failure leaves a non-empty volume that skips init next time (known defect 32) |
| Schema DDL | `schema.sql` runs at every application start (`spring.sql.init.mode=always`), idempotent (`IF NOT EXISTS`) |
| Failure domain | One machine, one database: there is no high availability. This is a laboratory, not a design for resilience |

## 7. Sequence diagrams

Common to all: `RequestContextFilter` has already bound the request id and deadline; controllers have validated identifiers
with `Ids`; "gate" is the `AdmissionGate` of the named lane; "pool" is HikariCP; PostgreSQL runs at the default READ COMMITTED
level.

### 7.1 Healthy reserve (ten shoppers, stock 3: one of the winners)

```mermaid
sequenceDiagram
    autonumber
    participant C as Shopper client
    participant F as RequestContextFilter
    participant K as CheckoutController
    participant S as CheckoutService
    participant G as Gate checkout lane
    participant T as AtomicCheckoutStrategy
    participant P as HikariCP pool
    participant D as PostgreSQL
    C->>F: POST /checkout/S001/reserve with Idempotency-Key
    F->>K: request id bound, deadline none
    K->>S: reserve(S001, key) after Ids validation
    S->>G: execute(remaining ms, work)
    G->>G: tryAcquire gives a permit at once
    G->>T: work.get()
    T->>P: begin transaction (timeout 5 s)
    P-->>T: connection borrowed
    T->>D: SELECT reservation by idempotency_key
    D-->>T: no row
    T->>D: SELECT cart lines of S001
    D-->>T: PHONE-001 qty 1
    T->>D: UPDATE inventory SET available = available - 1 WHERE sku AND available at least 1
    Note over D: row lock on the inventory row is taken here and held until commit
    D-->>T: 1 row changed
    T->>D: INSERT reservation RESERVED with expires_at = now plus 120 s
    T->>D: INSERT stock_events RESERVE delta -1
    T->>D: COMMIT
    Note over D: row lock released, next waiting buyer proceeds
    D-->>T: committed
    T->>P: connection returned
    T-->>G: ReserveOutcome replayed false
    G->>G: release permit
    G-->>C: 201 RESERVED with reservationId, expiresAt, replayed false
```

### 7.2 Out of stock (the fourth to tenth buyer)

```mermaid
sequenceDiagram
    autonumber
    participant C as Shopper client S007
    participant G as Gate checkout lane
    participant T as AtomicCheckoutStrategy
    participant D as PostgreSQL
    participant H as ApiExceptionHandler
    C->>G: POST reserve via controller and service
    G->>T: permit granted
    T->>D: BEGIN then SELECT reservation by key
    D-->>T: no row
    T->>D: SELECT cart lines
    D-->>T: PHONE-001 qty 1
    T->>D: UPDATE inventory SET available = available - 1 WHERE available at least 1
    Note over D: waits for the row lock if an earlier buyer is still in its transaction
    Note over D: after that buyer commits the WHERE clause is evaluated again on the newest committed row version
    D-->>T: 0 rows changed because available is now 0
    T->>D: SELECT reservation by key (is it a concurrent duplicate?)
    D-->>T: no row
    T-->>T: throw ApiException 409 out_of_stock
    T->>D: ROLLBACK (nothing to undo, lock released)
    T-->>H: ApiException
    H-->>C: 409 with status, error out_of_stock, message
```

### 7.3 Duplicate key replay (retry after a lost response)

```mermaid
sequenceDiagram
    autonumber
    participant C as Shopper client S001
    participant T as AtomicCheckoutStrategy
    participant D as PostgreSQL
    Note over C,D: the first request already committed a reservation with this key
    C->>T: POST reserve again with the same Idempotency-Key
    T->>D: BEGIN then SELECT reservation by key
    D-->>T: existing row owned by S001
    alt same shopper
        T-->>C: 200 with the original reservationId and replayed true
        Note over D: no decrement, no insert, no event: stock moved exactly once
    else another shopper presents the key
        T-->>C: 422 idempotency_key_reused, nothing changes
    end
    T->>D: COMMIT (no writes)
```

A replay of a reservation that has since EXPIRED also returns 200 with `replayed:true` and status `EXPIRED` (documented design
choice, ADR-004, known defect 24); the client must read `status`.

### 7.4 Concurrent duplicate key: the loser rolls back

Two requests with the same key arrive together (a double click). Both pass the first key lookup because neither has committed.

```mermaid
sequenceDiagram
    autonumber
    participant A as Request A same key
    participant B as Request B same key
    participant D as PostgreSQL
    A->>D: BEGIN, SELECT by key finds nothing
    B->>D: BEGIN, SELECT by key finds nothing
    A->>D: UPDATE inventory available - 1 (takes the row lock)
    B->>D: UPDATE inventory available - 1
    Note over B,D: B waits for A to finish, the row is locked
    A->>D: INSERT reservation with the key
    A->>D: INSERT stock_events
    A->>D: COMMIT
    D-->>A: committed, 201 to the client
    Note over D: B resumes: the WHERE clause is re-evaluated on A's committed row and still holds when stock remains
    D-->>B: 1 row changed, available decremented a second time inside B's open transaction
    B->>D: INSERT reservation with the same key
    D-->>B: unique violation on idempotency_key, SQLSTATE 23505
    Note over B,D: the transaction is aborted and rolled back, so the second decrement disappears
    B->>D: SELECT by key in a new statement after the rollback
    D-->>B: A's committed row, same shopper
    B-->>B: replayOrConflict gives a replay
    Note over B: 200 with replayed true and A's reservationId
```

Variant when A took the last unit: B's `UPDATE` finds `available = 0`, changes 0 rows, and the code re-reads the key before
answering `out_of_stock`; it finds A's row and replays instead of rejecting (known defect 2, FIXED statically). If the unique
violation was the partial index `reservations_one_active_per_shopper` rather than the key (same shopper, NEW key), the key
lookup finds nothing and the answer is 409 `already_reserved`.

### 7.5 Confirm (simulated payment outside any transaction)

```mermaid
sequenceDiagram
    autonumber
    participant C as Shopper client
    participant G as Gate checkout lane
    participant F as ConfirmService
    participant Y as SimulatedPayment
    participant D as PostgreSQL
    C->>G: POST /reservations/ID/confirm SIMULATED_OK
    G->>F: permit granted, doConfirm
    F->>D: SELECT reservation by id (own statement, connection returned at once)
    D-->>F: RESERVED
    F->>Y: authorise(method, id)
    Note over F,Y: no connection is held, no transaction is open, nothing blocks the pool
    Y-->>F: payment reference SIM-xxxxxxxx
    F->>D: UPDATE reservations SET CONFIRMED WHERE id AND status RESERVED AND expires_at after now
    alt one row changed
        D-->>F: 1
        F->>D: SELECT reservation by id
        F-->>C: 200 CONFIRMED with paymentRef, replayed false
    else zero rows changed
        D-->>F: 0
        F->>D: SELECT reservation by id
        alt already CONFIRMED
            F-->>C: 200 replayed true
        else EXPIRED or past its deadline
            F-->>C: 409 reservation_expired
        end
    end
    Note over Y: SIMULATED_DECLINE throws 402 payment_declined before any UPDATE, state unchanged
```

### 7.6 Expiry sweep

```mermaid
sequenceDiagram
    autonumber
    participant W as ExpiryWorker or POST /admin/expire
    participant E as ExpiryService
    participant D as PostgreSQL
    W->>E: expireDue(clock.instant(), batch 50)
    E->>D: SELECT id FROM reservations WHERE status RESERVED AND expires_at at or before now ORDER BY expires_at LIMIT 50
    D-->>E: due ids (a hint, not a lock)
    loop each due id, its own transaction (timeout 5 s)
        E->>D: BEGIN
        E->>D: UPDATE reservations SET EXPIRED WHERE id AND status RESERVED AND expires_at at or before now RETURNING sku, qty
        alt a row came back (this sweeper won)
            D-->>E: sku and qty
            E->>D: UPDATE inventory SET available = available + qty
            E->>D: INSERT stock_events EXPIRE delta +qty
            E->>D: COMMIT
        else nothing came back (a confirm or another sweeper got there first)
            D-->>E: no row
            E->>D: COMMIT (no writes)
        end
    end
    E-->>W: number of reservations this call really released
    Note over E: counters: AtomicLong expiredTotal, volatile lastRunAt, both shown in /admin/stats
```

The worker runs on its own scheduler thread, outside the admission lanes; the admin call runs on a request thread and is also
outside the lanes (known defect 26).

### 7.7 Confirm versus expiry race (the two guards are complementary)

```mermaid
sequenceDiagram
    autonumber
    participant K as Confirm request
    participant R as reservations row R
    participant S as Expiry sweep
    Note over K,S: both operate on the same reservation R, status RESERVED, expires_at = E
    par confirm path
        K->>R: UPDATE SET CONFIRMED WHERE status RESERVED AND expires_at after tc
    and sweep path
        S->>R: UPDATE SET EXPIRED WHERE status RESERVED AND expires_at at or before ts
    end
    Note over R: the row lock serialises the two UPDATEs, whoever locks first changes the row
    alt confirm locks first and tc is before E
        R-->>K: 1 row, status CONFIRMED
        R-->>S: re-evaluated on the new row version, status is no longer RESERVED, 0 rows
        Note over S: nothing is released, stock stays held by a paid reservation
    else sweep locks first and ts is at or after E
        R-->>S: 1 row, status EXPIRED, unit returned in the same transaction
        R-->>K: re-evaluated, status is no longer RESERVED, 0 rows
        Note over K: the code reads the row, sees EXPIRED, answers 409 reservation_expired
    else both clocks are at or after E
        R-->>K: 0 rows because expires_at after tc is false
        Note over K: 409, and the sweep releases the unit
    else both clocks are before E
        R-->>S: 0 rows because expires_at at or before ts is false
        Note over S: nothing due yet
    end
    Note over R: at the exact instant now equals E, expiry wins: confirm needs expires_at strictly after now
```

No lock is taken explicitly and no `SELECT ... FOR UPDATE` is used: the status guard in each `WHERE` clause, re-evaluated by
PostgreSQL after the row lock is released (READ COMMITTED), makes the two operations mutually exclusive (INV-CONFIRM-XOR-EXPIRE).
Which side wins near the boundary is timing dependent; only the exclusivity is asserted.

### 7.8 Pool exhaustion: 503 `db_busy`

```mermaid
sequenceDiagram
    autonumber
    participant H1 as Hold request 1 (lab)
    participant H2 as Hold request 2 (lab)
    participant R as Read request 3
    participant G as Gate read lane
    participant P as HikariCP pool of 2
    participant D as PostgreSQL
    participant X as ApiExceptionHandler
    H1->>P: borrow connection 1, begin read-only transaction
    H1->>D: SELECT pg_sleep(1.5)
    H2->>P: borrow connection 2, begin read-only transaction
    H2->>D: SELECT pg_sleep(1.5)
    Note over P: both connections are in use, active 2, idle 0
    R->>G: GET /products/PHONE-001, permit available because the lane allows more concurrency than the pool
    G->>P: getConnection(), nothing free
    Note over P: the request thread waits as pending, visible as pending in /admin/stats
    P-->>G: no connection within connection-timeout (1000 ms by default), SQLTransientConnectionException
    G-->>X: CannotGetJdbcConnectionException (UNVERIFIED mapping, check C-13)
    X-->>R: 503 db_busy with Retry-After 1
    D-->>H1: pg_sleep ends, commit, connection returned
    D-->>H2: pg_sleep ends, commit, connection returned
    Note over P: idle again, the next read succeeds: recovery needs no restart
```

### 7.9 Admission shedding on the read lane (the checkout lane stays free)

```mermaid
sequenceDiagram
    autonumber
    participant R1 as Read requests 1 to 4
    participant R2 as Read requests 5 to 12
    participant R3 as Read request 13
    participant GR as Gate read lane 4 permits, queue 8, wait 500 ms
    participant GC as Gate checkout lane 4 permits
    participant CK as Checkout request
    R1->>GR: tryAcquire succeeds, 4 permits taken, inflight 4
    R2->>GR: tryAcquire fails, waiting 1 to 8 within the queue bound
    Note over GR: each waiter blocks up to min(500 ms, remaining deadline) on a fair semaphore
    R3->>GR: tryAcquire fails, waiting would be 9 which is more than maxQueue 8
    GR-->>R3: shed at once, 503 admission_rejected, Retry-After 1, rejectedQueueFull plus 1
    GR-->>R2: a waiter that gets no permit in 500 ms is shed, 503 admission_rejected, rejectedWaitTimeout plus 1
    CK->>GC: POST reserve while the read lane is saturated
    GC-->>CK: permit available, separate semaphore, the transaction runs
    Note over GC: the lanes are independent gates, but both feed the SAME database pool: a checkout can still get db_busy
```

The waiting room count is incremented first and the request is rejected when the incremented value exceeds `maxQueue`
(`AtomicInteger.incrementAndGet`, a single atomic step: no check-then-act race). Queued requests occupy a Tomcat thread while
they wait (at most 500 ms by default).

### 7.10 Deadline cancellation, and a disconnect that cancels nothing

```mermaid
sequenceDiagram
    autonumber
    participant C as Client (lab)
    participant F as RequestContextFilter
    participant L as LabController slow
    participant G as Gate read lane
    participant D as PostgreSQL
    C->>F: GET /lab/slow?ms=3000&deadlineMs=300 with X-Deadline-Ms 400
    F->>L: context bound, deadline at now plus 400 ms
    L->>G: execute(remaining about 400 ms, runSlow)
    Note over G: the deadline also caps any wait for a permit at the remaining time
    G->>D: getConnection, BEGIN, SET LOCAL statement_timeout = 300
    G->>D: SELECT pg_sleep(3)
    Note over D: PostgreSQL cancels the statement itself after 300 ms
    D-->>G: ERROR SQLSTATE 57014 query_canceled
    G->>D: ROLLBACK, connection returned to the pool
    G-->>C: 504 deadline_exceeded after about 0.3 s instead of 3 s
    Note over C,D: second case, a client that gives up
    C->>L: GET /lab/slow?ms=3000 then the client closes the connection after 1 s
    L->>D: SELECT pg_sleep(3) keeps running
    Note over L,D: nothing cancels the statement, the Tomcat thread and the connection stay busy until pg_sleep ends
    D-->>L: result after 3 s, the write to the closed socket fails and is logged
```

Outside lab endpoints the deadline is cooperative: `RequestContext.requireTime()` is called between steps and the admission
wait is capped by the remaining time, but an in-flight statement is stopped only by the JDBC query timeout (2 s default, applied
by pgjdbc through a cancel request, outside a transaction) or by the remaining transaction time (5 s inside the reserve and
expiry transactions; Spring applies it as the statement timeout). Hence the checked-between-steps wording in
[04 Concepts](04-CONCEPTS.md) section 13.

## 8. Data flow

```mermaid
flowchart LR
    IN["Request: shopperId, sku, qty, Idempotency-Key, X-Request-Id, X-Deadline-Ms"] --> V["Validation: Ids patterns, qty 1 or 2, deadline 1..30000"]
    V --> ADMIT["Admission lane: permit or 503"]
    ADMIT --> CART[("carts: one line per shopper and SKU, intent only")]
    ADMIT --> INV[("inventory: total, available (the contended row)")]
    CART --> TX["Reserve transaction"]
    INV --> TX
    TX --> RES[("reservations: id, key UNIQUE, status, expires_at")]
    TX --> EVT[("stock_events: append-only delta log")]
    RES --> CONF["Confirm: guarded UPDATE after simulated payment"]
    RES --> SWEEP["Expiry sweep: guarded UPDATE, give the unit back"]
    SWEEP --> INV
    SWEEP --> EVT
    INV --> VIEW["Reconciliation: available + reserved + confirmed = total"]
    RES --> VIEW
```

| Data | Written by | Read by | Notes |
|---|---|---|---|
| `products` | `FixtureService` (insert if missing) | `InventoryRepository.findProduct` | Static after the seed |
| `inventory` | Atomic decrement (reserve), increment (expiry), `setStock` (reset), `writeAvailable` (unsafe) | Product read, reconciliation, the unsafe `readAvailable` | The one hot row; every checkout and every expiry touches it |
| `carts` | `CartRepository.upsert` | Checkout (inside the transaction), cart read | Never changes stock |
| `reservations` | Reserve (insert), confirm and expire (guarded updates), reset (delete) | Replay lookup, confirm, sweep, reconciliation | The idempotency key lives here |
| `stock_events` | Reserve, expire, reset, unsafe reserve | Audit and tests (`netDelta`) | Append-only; no foreign keys by design (it must survive any reservation row) |
| Admission counters, pool gauges, expiry counters | `AdmissionGate`, HikariCP, `ExpiryService` | `GET /admin/stats` | In memory, lost on restart |

## 9. Schema

### 9.1 Entity-relationship diagram

```mermaid
erDiagram
    products ||--|| inventory : "one stock row per SKU (FK)"
    products ||--o{ carts : "is carted (FK)"
    products ||--o{ reservations : "is reserved (FK)"
    products ||..o{ stock_events : "logical link only, no FK"
    reservations ||..o{ stock_events : "explained by, no FK"
    products {
        text sku PK
        text name "NOT NULL"
        bigint price_minor "NOT NULL, CHECK greater than 0, simulated INR minor units"
        text currency "NOT NULL"
    }
    inventory {
        text sku PK "also FK to products"
        integer total "NOT NULL, CHECK at least 0"
        integer available "NOT NULL, CHECK at least 0, CHECK available at most total"
    }
    carts {
        text shopper_id PK "composite key with sku"
        text sku PK "also FK to products"
        integer qty "NOT NULL, CHECK between 1 and 2"
        timestamptz updated_at "NOT NULL"
    }
    reservations {
        uuid id PK
        text idempotency_key UK "NOT NULL, UNIQUE"
        text shopper_id "NOT NULL"
        text sku FK "NOT NULL"
        integer qty "NOT NULL, CHECK greater than 0"
        text status "NOT NULL, CHECK RESERVED or CONFIRMED or EXPIRED"
        text payment_ref "NULL until confirmed"
        timestamptz created_at "NOT NULL"
        timestamptz expires_at "NOT NULL"
        timestamptz updated_at "NOT NULL"
    }
    stock_events {
        bigserial id PK
        text sku "NOT NULL"
        integer delta "NOT NULL"
        text reason "NOT NULL, CHECK RESERVE or EXPIRE or RESET or UNSAFE_RESERVE"
        uuid reservation_id "NULL, no FK"
        timestamptz at "NOT NULL"
    }
```

### 9.2 Constraints and what each one protects

| Constraint | Table | Protects | Tested by |
|---|---|---|---|
| `PRIMARY KEY (sku)` | `products`, `inventory` | One product and one stock row per SKU | `SchemaConstraintsTest` (foreign key and checks) |
| `CHECK (price_minor > 0)` | `products` | Positive prices | `SchemaConstraintsTest#reservationStatusQuantityAndProductPriceAreChecked` |
| `CHECK (total >= 0)`, `CHECK (available >= 0)` | `inventory` | Non-negative stock: the last line of defence against an oversell by subtraction | `SchemaConstraintsTest#negativeStockIsRejectedByTheCheckConstraint` |
| `CHECK (available <= total)` | `inventory` | Never more available units than exist | `SchemaConstraintsTest#availableAboveTotalIsRejected` |
| `PRIMARY KEY (shopper_id, sku)`, `CHECK (qty BETWEEN 1 AND 2)` | `carts` | One line per shopper and SKU; quantity 1 or 2 | `SchemaConstraintsTest#cartQuantityZeroIsRejected`, `#cartQuantityThreeIsRejectedButOneAndTwoAreAccepted` |
| `UNIQUE (idempotency_key)` | `reservations` | The final arbiter of idempotency: a duplicate key cannot create a second row, even under a race | `SchemaConstraintsTest#duplicateIdempotencyKeyIsRejectedAsDuplicateKey` |
| `CHECK (qty > 0)`, `CHECK (status IN (...))` | `reservations` | Valid quantity and lifecycle values | `SchemaConstraintsTest#reservationStatusQuantityAndProductPriceAreChecked` |
| `REFERENCES products (sku)` | `inventory`, `carts`, `reservations` | No stock, cart or reservation for an unknown SKU | `SchemaConstraintsTest#reservationForAnUnknownSkuIsRejectedByTheForeignKey` |
| `CHECK (reason IN (...))` | `stock_events` | Only the four known movement reasons | `SchemaConstraintsTest#stockEventReasonMustBeOneOfTheFourKnownValues` |
| Partial unique index `reservations_one_active_per_shopper` | `reservations` | One live reservation per shopper and SKU (section 9.3) | `SchemaConstraintsTest#secondActiveReservationForTheSameShopperAndSkuIsRejectedByThePartialIndex`, `#aConfirmedReservationAlsoBlocksANewActiveOne`, `#anExpiredReservationDoesNotBlockANewReservedOne` |
| Partial index `reservations_expiry` | `reservations` | Not a constraint: makes the sweep query cheap (section 9.3) | None (plan inspection with `db.sh plan`) |

Note the CHECK constraints cannot enforce INV-STOCK's equality `available + reserved + confirmed = total` (it spans two
tables) and cannot stop the lost update of the flawed baseline: writing an absolute value that is still between 0 and `total`
satisfies every CHECK. That is why the correct design makes the decrement conditional and atomic instead of relying on the
constraints (`UnsafeCheckoutTest#theCheckConstraintsDidNotStopTheOversell`).

### 9.3 The two partial indexes

```sql
CREATE UNIQUE INDEX reservations_one_active_per_shopper
    ON reservations (shopper_id, sku) WHERE status IN ('RESERVED', 'CONFIRMED');
CREATE INDEX reservations_expiry
    ON reservations (expires_at) WHERE status = 'RESERVED';
```

- **`reservations_one_active_per_shopper`** is a UNIQUE partial index. A partial index contains only rows that satisfy the
  `WHERE` predicate, and uniqueness applies only among those rows. So a shopper may have any number of `EXPIRED` rows for a SKU
  but at most one `RESERVED` or `CONFIRMED` one. When a reservation expires its row leaves the index (its status no longer
  matches), which is exactly what lets the shopper reserve again; when it is confirmed it stays in the index, so a paid
  shopper cannot buy a second unit. A plain unique constraint on `(shopper_id, sku)` could not express "except expired rows".
  The cost: the predicate is part of the contract, and any code that inserts with a status outside the two live states
  bypasses it.
- **`reservations_expiry`** indexes only `RESERVED` rows by deadline. The sweep query
  `WHERE status = 'RESERVED' AND expires_at <= :now ORDER BY expires_at LIMIT :batch` matches the predicate and the order, so
  PostgreSQL can walk the index from the oldest deadline and stop after `batch` rows. The index stays tiny: confirmed and
  expired rows (the vast majority once the sale is over) are not in it, and rows leave it when they stop being `RESERVED`.
  With ten rows PostgreSQL will use a sequential scan anyway (a plan on a handful of rows is not informative: `db.sh plan`
  says so); the index matters only on a larger data set.
- **Interaction with the sweep:** moving a row to `EXPIRED` or `CONFIRMED` is an update that removes its entry from both
  partial indexes' scope; the unique index entry of an expiring reservation disappears when the expiring transaction commits.
  A re-checkout by the same shopper that inserts a new `RESERVED` row while the expiring transaction is still open must wait
  for it (the existing index entry is not yet dead). That wait is half of the lock-order cycle in known defect 18 (section 11).

## 10. Transaction boundaries

All transactions use the PostgreSQL default isolation level READ COMMITTED (no code sets another) and Spring's default
propagation (`REQUIRED`). `TransactionTemplate` timeouts become the statement timeout inside the transaction, overriding
`spring.jdbc.template.query-timeout` (known defect 3).

| Operation | Transaction | Statements in it | Timeout | Connection held for | Notes |
|---|---|---|---|---|---|
| Reserve, atomic | One `TransactionTemplate` | find key, read cart lines, conditional `UPDATE inventory`, `INSERT reservations`, `INSERT stock_events` | 5 s | The whole transaction (a few milliseconds, ASSUMPTION) | The row lock on `inventory` is held from the `UPDATE` to the commit: the serialisation point of the whole sale |
| Reserve, duplicate-key catch | None | `SELECT` by key after the rollback | query timeout 2 s | One statement | The transaction has already rolled back |
| Reserve, unsafe | None (auto-commit) | read, optional sleep, absolute write, insert, event | query timeout 2 s per statement | One statement at a time | Not atomic by design |
| Confirm | None | find, `SimulatedPayment` (no database), guarded `UPDATE`, find | query timeout 2 s per statement | One short statement at a time | The guarded `UPDATE` is atomic by itself |
| Expire, per reservation | One `TransactionTemplate` each | guarded `UPDATE ... RETURNING`, `UPDATE inventory + qty`, `INSERT stock_events` | 5 s | The transaction | `findDueIds` runs before, in auto-commit |
| Fixture seed | One `TransactionTemplate` | `INSERT ... ON CONFLICT DO NOTHING` x2 | none set | The transaction | At `ApplicationReadyEvent` |
| Fixture reset | One `TransactionTemplate` | `DELETE` events, reservations, carts; `UPDATE` stock; `INSERT` event | none set (query timeout applies per statement) | The transaction | Of THIS schema only |
| Product read | None | one `SELECT` join | 2 s | One statement | `holdMs` (lab): read-only transaction, 10 s |
| Cart upsert | None | `SELECT` product, `INSERT ... ON CONFLICT DO UPDATE` | 2 s | Two separate statements | Idempotent by construction |
| Reconciliation | None | one `SELECT` with two subqueries | 2 s | One statement | One snapshot, so the three numbers are consistent with each other |
| `/lab/hold` | Read-only `TransactionTemplate` | `SELECT pg_sleep` | 10 s | The hold time | Deliberately holds a connection |
| `/lab/slow` | Manual JDBC, `setAutoCommit(false)` | `SET LOCAL statement_timeout`, `SELECT pg_sleep` | the requested `deadlineMs` | The statement | Shows real cancellation |

Rule of the design: no transaction spans anything slow or remote. The transaction holds a connection and a row lock for
milliseconds, and the only place slow things happen (payment) is outside it (ADR-015). Little's Law turns that into capacity:
a pool of `N` connections each held `W` seconds sustains at most `N / W` transactions per second
([04 Concepts](04-CONCEPTS.md) section 8).

## 11. Concurrency and consistency view

| Concern | Mechanism | Where |
|---|---|---|
| Two buyers, one unit | Conditional `UPDATE` under the row lock; the second `UPDATE` waits, then re-evaluates `available >= qty` on the committed row (READ COMMITTED re-check) | `InventoryRepository#tryDecrement` |
| Retry and double click | `UNIQUE (idempotency_key)`; a duplicate that loses rolls back and replays | `AtomicCheckoutStrategy#reserve` |
| Confirm versus sweep | Complementary guarded updates on the status and the deadline | `ReservationRepository#confirm`, `#expireOne` |
| Two sweepers | The guarded `UPDATE ... RETURNING` releases each reservation once; the counter sums only real releases | `ExpiryService#expireDue` |
| Bounded concurrency in front of the pool | Fair `Semaphore` plus an atomic waiting-room counter | `AdmissionGate` |
| Request context across threads | `ThreadLocal`; explicit `wrap` for hand-offs | `RequestContext` |
| Statistics | `AtomicInteger`, `LongAdder` (a `sum()` is not an atomic snapshot: approximate), `AtomicLong`, `volatile Instant` | `AdmissionGate`, `ExpiryService` |
| Hot row | Every checkout and every expiry updates the one `inventory` row, so they serialise; throughput on one SKU is bounded by the row-lock hold time, not by the pool | [04 Concepts](04-CONCEPTS.md) section 2 |

Lock order and the known deadlock risk (known defect 18, OPEN). The reserve transaction locks the `inventory` row first and
then inserts a reservation (which may wait on a conflicting unique-index entry). The expiry transaction locks the
`reservations` row first (the guarded `UPDATE`) and then the `inventory` row (the increment). A sweep that is expiring
shopper S's reservation while S immediately re-checks out can therefore form a cycle: the sweep holds R and waits for the
inventory row; the checkout holds the inventory row and waits for the sweep's index entry to die. PostgreSQL detects the cycle
(`deadlock_timeout`, about 1 s by default) and aborts one side; the handler maps `PessimisticLockingFailureException` to 503
`db_busy` with `Retry-After`. The work did not happen, so a retry is safe, but the risk is mapped, not prevented. The fix is
a single lock order (always inventory first, or never lock the inventory row inside the sweep before the reservation row) and
is a candidate for Week 03's deadlock lab.

Memory visibility (Java Memory Model): the gate uses `Semaphore` release and acquire (a happens-before edge between releasing
and acquiring threads), atomics for counters, and `final` fields in `Admission` and `AdmissionGate` (safe publication through
Spring's singleton creation). See [04 Concepts](04-CONCEPTS.md) section 14.

## 12. Synchronous versus asynchronous choices

| Choice | Decision | Why | When to change |
|---|---|---|---|
| Reserve and confirm | Synchronous request and response | The client needs to know now whether it holds a phone | Queue-based admission (Week 15) turns the request into a ticket the client polls |
| Payment | Synchronous pure function outside any transaction | No connection is held; no provider exists | A real provider is slow and remote: asynchronous confirmation, webhooks, compensation (Weeks 05, 10) |
| Expiry | Asynchronous: `@Scheduled` worker, plus an admin trigger for determinism | Unpaid stock must return without any request | Many replicas: elect one sweeper or accept N guarded sweepers; a delayed message per reservation (Week 11) |
| Read-after-write | Strongly consistent: every read goes to the one database | No replica exists | Read replica brings lag (Week 14) |
| Inventory events | Appended in the same transaction | An audit that cannot disagree with the movement | An outbox relay publishes them (Week 08, 11) |
| Notification, email | None | Out of scope | Week 11 |
| Admission | Synchronous bounded wait, then shed | Short, explicit rejection beats an unbounded queue | A waiting room (Week 15) |

## 13. Boundaries and trust zones

| Zone | Contents | Trust | Rules |
|---|---|---|---|
| Public client zone | Shoppers, `LoadGenerator`, `FlashSaleClient`, curl | Untrusted input | Ids validated by pattern; error bodies carry no internals; admission and deadline bound the cost of a bad client |
| Admin zone | `/admin/*` with `X-Admin-Token` | Trusted holder of `.run/admin-token` | 503 while no token; 401 otherwise; constant-time compare; token via curl stdin config; no rate limit (known defect 17) |
| Lab zone | `/lab/*`, unsafe and unbounded modes, `--baseline` | Trusted learner on this machine | Exists only with `phonerush.lab.enabled=true` and loopback; no token (known defect 17); capped durations |
| Application zone | JVM, services, repositories | Trusted code | Parameterised SQL only (named parameters); no string-built SQL from input except the whitelisted schema name in scripts |
| Data zone | PostgreSQL container | Trusted; reachable only on `127.0.0.1:20202` | Application role `phonerush_app`: no superuser, owner of its schemas, `pg_monitor` for `db.sh`; superuser password used only by Compose and the image |
| Operator zone | `.run/`, scripts, `docker inspect` | Trusted human | `.run/` mode 700, secrets mode 600; anyone who can run Docker here can read the container environment |

Detail: [12 Security](12-SECURITY.md).

## 14. Failure modes and degradation

| Failure | Detection | Behaviour | Recovery |
|---|---|---|---|
| Connection pool exhausted | `/admin/stats` pool `pending` above 0, 503 `db_busy` rate, `pg_stat_activity` | Waiters give up after 1000 ms with 503 `db_busy`, `Retry-After: 1` | Self-heals when holders finish; shorten holds, shed earlier, size the pool from the database |
| Read lane saturated | `rejectedQueueFull`, `rejectedWaitTimeout` in `/admin/stats` | 503 `admission_rejected` for reads; checkout lane unaffected | Self-heals; raise lane limits only with evidence |
| Slow statement | `pg_stat_activity` (`state active`, `wait_event`, `running_for`), `log_min_duration_statement=250` | Cancelled at the query or transaction timeout, 504 `deadline_exceeded` | Fix the query, the index or the transaction scope |
| Deadlock between sweep and re-checkout | 503 `db_busy` plus a PostgreSQL log line `deadlock detected` | One side aborted, work not done, safe retry | Retry; fix lock order (known defect 18) |
| Unknown outcome (timeout after commit, lost response) | Client sees a 5xx or nothing | The idempotency key makes the retry safe: it replays the committed reservation | Client retries with the same key |
| Database down at start | Hikari `initialization-fail-timeout` 10 s, then the application exits | Application does not start | `bash scripts/db-up.sh`, then start |
| Database restarts while running | Connections fail, 503 `db_busy`, Hikari replaces connections | Requests fail until the database is back | Automatic after the database returns; stock is durable in the volume |
| Application crash mid-transaction | Process exit | PostgreSQL rolls the open transaction back; no partial reservation can exist | Restart; stock and reservations intact; expiry resumes |
| Expiry worker fails | Log warning `expiry sweep failed, will retry` | Skips this tick | Next tick; `POST /admin/expire` to force |
| Clock skew across replicas | Reservations expire early or late | Each replica applies its own `now` | Single clock source or database time (ADR-006, known defect 27) |
| Admin token empty | 503 `admin_disabled` | Admin and seed calls refused | Start with `scripts/start.sh` (it generates a token) |
| Failed first database initialisation | Login check fails in `db-up.sh` | Stale non-empty volume skips init | `bash scripts/reset.sh --yes` (known defect 32) |

Degradation priorities (graceful): browsing may be stale or rejected; checkout and confirm are protected and, when they fail,
fail closed with a retryable status; inventory correctness is never traded for availability.

## 15. Observability architecture

| Question | Where to look |
|---|---|
| Is the application up and is the database reachable? | `GET /actuator/health`, `bash scripts/health.sh` |
| How full are the lanes, how many were shed? | `GET /admin/stats`: per lane `inflight`, `waiting`, `peakWaiting`, `admitted`, `rejectedQueueFull`, `rejectedWaitTimeout` |
| How full is the pool? | `GET /admin/stats` pool `active`, `idle`, `pending`, `total`, `max`; actuator `hikaricp.*` metrics (names UNVERIFIED, check C-05) |
| Is it thread-per-request or virtual? | `/admin/stats` `virtualThreads` (the request thread's `isVirtual`), thread dump with `--json` for virtual threads |
| What is the database doing? | `bash scripts/db.sh activity` (`pg_stat_activity`: state, wait event, running time), `locks` (`pg_locks`), `plan` (`EXPLAIN ANALYZE` in a rolled-back transaction) |
| Is stock consistent? | `GET /inventory/PHONE-001` (`reconciled`), `bash scripts/db.sh invariants` (`inv_stock_ok`, `oversold`) |
| Why is something slow? | `log_min_duration_statement=250` in the PostgreSQL log, `pg_stat_statements`, thread dump, JFR (`jdk.VirtualThreadPinned`) |
| Which request was this? | `X-Request-Id` echoed in the response; the same id on threads that used `RequestContext.wrap` |

## 16. Scaling evolution

The lab stays at stage 0 on purpose. Each later stage names its trigger, what changes, what must still hold, and where the week
that implements it lives. Every number below is ILLUSTRATIVE or an ASSUMPTION; the full model is
[CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) and Week 15.

| Stage | Trigger | Change | What can break | Invariants that must still hold | Week |
|---|---|---|---|---|---|
| 0. Single service, one database (this lab) | none | One JVM, pool 10, lanes 4 and 8, expiry worker in-process | Pool exhaustion, a hot row, a single point of failure | All | 02 |
| 1. Replicas with a global connection budget | One JVM saturates CPU or the thread model; availability needs more than one instance | N replicas behind a router; each pool shrinks so that `N x pool + workers + admin headroom <= max_connections`; the guarded-update design already tolerates N concurrent sweepers | Pool sum above `max_connections`; clock skew; a rolling update doubles connections briefly; N replicas do not raise the hot-row bound | INV-IDEMP, INV-STOCK (database-enforced, replica-independent), INV-BOUNDED (now a global budget) | 13, 15 |
| 2. Read replica for reads | Read load exhausts the primary even with caches and admission | Product and cart reads go to a replica; checkout and confirm stay on the primary | Replication lag shows stale availability; read-your-writes violations for the shopper who just reserved | Reads are advisory: the primary decides stock; the reservation authority never reads a replica | 14 |
| 3. Sharding and hot-key handling | One database cannot hold the write rate or the data | Partition by SKU or region; for one hot SKU split the stock into several counters (buckets) with a routing rule | A global "exactly N" across buckets needs a reconciliation or a coordinator; a hot partition stays hot; cross-shard idempotency | INV-NOOVERSELL per bucket and in total; idempotency key routed consistently to one shard | 14, 15 |
| 4. Queue-based admission (virtual waiting room) | Demand exceeds capacity for long periods (a real flash sale) | A bounded queue or ticket system in front of checkout with an explicit fairness rule; asynchronous result delivery | A queue does not create capacity or a global FIFO guarantee; backlog drain time; duplicate delivery | Bounded queue and drain time; idempotent processing; INV-NOOVERSELL | 11, 15 |
| 5. Caches in front of reads | Reads dominate and are repetitive | A cache for product pages (Week 13), TTL jitter, request coalescing | Stampede, hot key, stale stock | A cache is never the reservation authority | 13 |

Connection-budget arithmetic for stage 1 (ILLUSTRATIVE; the formula is CAPACITY_MODEL section 4.1): with `max_connections = 100`
(this lab's value, an ASSUMPTION for a bigger system), 10 reserved for administration and monitoring, 10 for the expiry workers
and 5 for headroom, the application budget is `100 - 10 - 10 - 5 = 75`; with 3 replicas the steady pool is `floor(75 / 3) = 25`,
and during a rolling update with one surge instance `floor(75 / 4) = 18`, so a configured pool of 15 per replica is safe. Doubling
the replicas without shrinking the pool would ask for 150 connections against 100 allowed. This is arithmetic only; nothing here
was run.

What does not change across stages: the conditional `UPDATE` stays the single decision point per stock counter, the idempotency
key stays a database constraint, and expiry stays a guarded update. What changes is how many places share the arbiter.

## 17. Alternatives considered and trade-offs

| Decision | Chosen | Alternatives | Why chosen | Cost accepted / reversal condition |
|---|---|---|---|---|
| Stock decrement | Atomic conditional `UPDATE` (ADR-003) | `SELECT ... FOR UPDATE` then update; optimistic version column with retry; `SERIALIZABLE` with retry; advisory lock; Redis counter; a single-threaded queue | One statement, no read-modify-write window, no retry loop, no extra component; correct under READ COMMITTED | Row-lock hot spot on one SKU (bound by lock hold time). Move to bucketed counters or a queue when one SKU's rate exceeds it |
| Idempotency | Unique key in the reservation row plus rollback of the loser (ADR-004) | Check-then-insert in code; Redis `SETNX`; a separate idempotency table | The constraint is the arbiter even under races and survives restarts; atomic with the stock change | A duplicate takes and returns a unit inside a rolled-back transaction (wasted work); replay of an EXPIRED key returns 200 (known defect 24) |
| Cart semantics | Cart does not reserve (ADR-005) | Reserve on add to cart | Allows ten carts for three phones; ties stock to intent to pay | Stock is only guaranteed at checkout; a shopper can lose the race after filling the cart |
| Expiry | Guarded updates plus an injected clock (ADR-006) | Lazy expiry on read; database `now()`; `pg_cron`; delayed messages | Deterministic, testable, safe with N sweepers | Clock skew across replicas; a sweep latency of one interval |
| Data access | `JdbcClient` and explicit SQL (ADR-007) | JPA/Hibernate; jOOQ; Spring Data JDBC | The SQL is the lesson: locking and plans stay visible | More boilerplate; no entity lifecycle |
| Pool | HikariCP, fixed size 10, timeout 1000 ms (ADR-008) | Larger pool; unbounded timeout; pgbouncer | Small pools reproduce saturation; bounded timeout turns exhaustion into a fast 503 | Throughput ceiling `10 / W`; revisit with measurements and a connection budget |
| Threads | Platform threads default, virtual threads as a switch (ADR-009) | Virtual threads only; WebFlux and R2DBC | Makes the comparison possible and teaches that the pool bounds capacity | Virtual threads pin on `synchronized` in Java 21; WebFlux is Week 04 |
| Admission | Two bounded lanes, bounded wait, shed with `Retry-After` (ADR-010) | Tomcat thread limit only; one shared lane; unbounded queue; token bucket | Protected checkout capacity and short explicit rejections | Lane limits (4/8/500 ms) are assumptions to tune; a lane still shares the database pool |
| Deadlines | Header-carried deadline, admission cap, between-steps check, query and transaction timeouts (ADR-011) | Propagate to every statement via `statement_timeout`; cancel on disconnect | Cheap and explicit; shows exactly where cancellation is real | A statement outside lab endpoints is cut by the fixed 2 s and 5 s limits, not by the caller's deadline |
| Database for tests | Real PostgreSQL in Compose (ADR-002, ADR-012) | H2; Testcontainers | Real locking and constraint semantics; Testcontainers needs Docker control from tests | Tests need the container running; Testcontainers is a later option |
| Schema management | `schema.sql` with idempotent DDL (ADR-016) | Flyway; Liquibase | One small schema, no migration history needed yet | No versioned migrations: Week 21 |
| Payment | Simulated, outside the transaction (ADR-015) | Inside the transaction; a payment table | No connection held during payment | No compensation or reconciliation yet (later weeks) |
| Secrets | Per-run random passwords through the environment (ADR-014) | A fixed password in a file; a secret store | Nothing secret in the repository | Visible through `docker inspect` locally; production needs a secret store |

## 18. Illustrative budget (ESTIMATE)

| Resource | Allowance | Basis |
|---|---|---|
| Database container memory | 512 MiB (hard cap), 128 MiB shared memory | `compose.yaml` |
| Application heap | 512 MiB per JVM (`-Xms` equals `-Xmx`), about 150-250 MiB more for the JVM itself | ESTIMATE; S02-03 runs two JVMs |
| Docker Desktop VM | about 4 GiB allocated | [02 Setup](02-SETUP.md) section 10.1 |
| Database connections | 10 per instance, up to about 20 in S02-03, plus test pools (10 and 2) and a few `db.sh` sessions: well below `max_connections = 100` | `application.properties`, `compose.yaml` |
| Threads | Tomcat up to 200; admission permits 4 per lane; Hikari 10 | `application.properties` |
| Illustrative hold time | A few milliseconds per reserve transaction (ASSUMPTION), 200 ms for the lab hold | Little's Law bound `N / W`: pool 10 and 5 ms is at most 2,000 per second before overhead; the same pool and a 200 ms hold is 50 per second (ILLUSTRATIVE) |

## 19. Decision map

| Concern | ADR | Documents |
|---|---|---|
| Java 21 and Boot 4 with Spring MVC | [ADR-001](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md) | [02](02-SETUP.md), [07](07-CONFIGURATION.md) |
| Real PostgreSQL | [ADR-002](adr/ADR-002-real-postgresql-not-h2.md) | [10](10-TESTING.md) |
| Atomic conditional update and locking strategies | [ADR-003](adr/ADR-003-atomic-conditional-update.md) | [04](04-CONCEPTS.md), [18](18-TECHNOLOGY-COMPARISONS.md) |
| Idempotency key | [ADR-004](adr/ADR-004-idempotency-key-with-unique-constraint.md) | [04](04-CONCEPTS.md) |
| Cart does not reserve | [ADR-005](adr/ADR-005-cart-does-not-reserve-checkout-does.md) | [01](01-REQUIREMENTS.md) |
| Expiry and clock | [ADR-006](adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md) | [09](09-SCENARIOS.md) |
| `JdbcClient`, explicit SQL | [ADR-007](adr/ADR-007-jdbcclient-and-explicit-sql.md) | [06](06-CODE-WALKTHROUGH.md) |
| Pool sizing and timeouts | [ADR-008](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md) | [11](11-PERFORMANCE.md), [19](19-CAPACITY-PLANNING.md) |
| Threads | [ADR-009](adr/ADR-009-platform-threads-default-virtual-threads-switch.md) | [18](18-TECHNOLOGY-COMPARISONS.md) |
| Admission lanes | [ADR-010](adr/ADR-010-bounded-admission-lanes.md) | [11](11-PERFORMANCE.md) |
| Deadlines and cancellation | [ADR-011](adr/ADR-011-deadlines-and-cancellation.md) | [09](09-SCENARIOS.md) |
| Compose database and tests | [ADR-012](adr/ADR-012-compose-postgresql-with-tests-against-it.md) | [10](10-TESTING.md) |
| Loopback, token, lab endpoints | [ADR-013](adr/ADR-013-loopback-token-admin-lab-endpoints.md) | [12](12-SECURITY.md) |
| Per-run passwords | [ADR-014](adr/ADR-014-per-run-random-database-passwords.md) | [12](12-SECURITY.md) |
| Payment outside the transaction | [ADR-015](adr/ADR-015-payment-simulated-outside-the-transaction.md) | [04](04-CONCEPTS.md) |
| `schema.sql` versus Flyway | [ADR-016](adr/ADR-016-schema-sql-initialisation-vs-flyway.md) | [21](21-MIGRATION-AND-EVOLUTION.md) |
