# 06 - Code Walkthrough (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. This walkthrough was written by reading every file listed in section 1. Nothing was compiled,
started, tested or measured; every statement about run-time behaviour is a reading of the code (PREDICTED), and every statement
about Spring Boot 4.0.0, Spring Framework 7, Jackson 3, HikariCP, `JdbcClient` or PostgreSQL behaviour is UNVERIFIED until the
checks C-01 .. C-20 of [17-VERIFICATION.md](17-VERIFICATION.md) run on the Mac. Numbers labelled ESTIMATE come from stated
assumptions.

Full source text is not repeated here. The generated listing volumes contain every file verbatim:

| Volume | Content |
|---|---|
| [06a-SOURCE-LISTING-MAIN.md](06a-SOURCE-LISTING-MAIN.md) | build, configuration, SQL, Compose and init files, and every file under `src/main` |
| [06b-SOURCE-LISTING-TEST.md](06b-SOURCE-LISTING-TEST.md) | every file under `src/test/java` |
| [06c-SOURCE-LISTING-SCRIPTS.md](06c-SOURCE-LISTING-SCRIPTS.md) | every file under `scripts/` and `scenarios/` |

Use this document to understand what the code does and why; use the volumes to read the exact text. The listing volumes are
produced by a tool and may lag behind the sources after a review round: where they differ, the code wins. Line numbers are NOT
quoted for source code in this document (only whole-file line counts in section 1); look code up by file, class and method name.

Contents:

1. Complete tree
2. Dependencies and package structure
3. Build, configuration and infrastructure files
4. Main code by package: `config`, `domain`, `repo`, `service`, `admission`, `api`, `admin`, `lab`
5. Annotation reference
6. Runtime call flows
7. Concurrency: locks, transactions, shared state
8. Exception handling
9. Scripts
10. Scenarios
11. Tests (support classes, the 14 test classes and every test)
12. Design decisions
13. Review observations
14. Extension recipes and reading order

---

## 1. Complete tree

Line counts are a plain count of newline characters (`wc -l`) of the files as they are now (the documents in `docs/` are not
counted). Totals: main Java 50 files, 3,658 lines; test Java 22 files, 3,110 lines; scripts 14 files plus one stray file, 1,868
lines (1,817 without the stray file); scenarios 10 files, 1,441 lines.

```
week-02/
  pom.xml                                          67   Maven build (Boot 4.0.0 parent, webmvc, jdbc, actuator, postgresql, test)
  compose.yaml                                     61   PostgreSQL 16 service, project phonerush-w02, loopback port 20202
  env.example                                      24   template for .env (five non-secret keys)
  .gitignore                                       10   .run/ target/ .env *.hprof *.jfr *.log IDE files
  .gitattributes                                    9   LF endings for scripts, SQL, YAML, Java, Markdown
  GENERATION_BRIEF.md                             245   design contract (not part of the product)
  README.md, SCENARIO_COVERAGE.md                       (written by other authors)
  db/init/
    10-roles-and-schemas.sh                         69   first-start init: role phonerush_app, 3 schemas, extension, grants
  src/main/resources/
    application.properties                          51   40 keys, secure defaults
    db/schema.sql                                   56   5 tables, 2 indexes, idempotent
  src/main/java/com/senior/phonerush/
    PhoneRushApplication.java                       20   @SpringBootApplication + scanning + scheduling
    config/
      ClockConfig.java                              20   singleton Clock.systemUTC()
      PhoneRushProperties.java                      47   typed phonerush.* record tree
      StrategyConfig.java                           52   chooses checkout strategy, validates ttl/expiry settings
    domain/
      CartLine.java                                  5   record
      Product.java                                   5   record
      Reservation.java                              31   record
      ReservationStatus.java                         8   enum RESERVED, CONFIRMED, EXPIRED
      StockView.java                                14   record with INV-STOCK flag
    repo/
      CartRepository.java                           50   carts SQL
      FixtureRepository.java                        51   seed and reset SQL
      InventoryRepository.java                     100   products/inventory SQL, atomic decrement, baseline read/write
      ReservationRepository.java                   132   reservation SQL, guarded confirm and expire
      Sql.java                                      23   Instant <-> OffsetDateTime helpers
      StockEventRepository.java                     48   audit rows
    service/
      AtomicCheckoutStrategy.java                  123   correct reservation (one transaction)
      CartService.java                              49   cart operations on the read lane
      CheckoutService.java                          27   checkout lane + deadline + strategy
      CheckoutStrategy.java                         14   interface
      ConfirmService.java                           57   payment outside, guarded confirm
      ExpiryService.java                            74   sweep, one transaction per reservation
      ExpiryWorker.java                             47   @Scheduled caller of the sweep
      FixtureService.java                           85   startup seed, destructive reset
      InventoryService.java                         28   reconciliation read
      ProductService.java                           64   uncached product read, lab holdMs
      ReserveCommand.java                            8   record
      ReserveOutcome.java                            7   record
      SimulatedPayment.java                         30   pure function
      UnsafeCheckoutStrategy.java                  102   flawed baseline (lab only)
    admission/
      Admission.java                                44   the two lanes
      AdmissionGate.java                           127   one lane (Semaphore + bounded waiting room)
    api/
      ApiError.java                                 11   error body record
      ApiException.java                             37   client-visible exception
      ApiExceptionHandler.java                      95   exception to HTTP mapping
      CartController.java                           53   PUT/GET cart
      CheckoutController.java                       32   POST reserve
      Ids.java                                      45   strict identifier validation
      InventoryController.java                      24   GET inventory
      ProductController.java                        26   GET product
      RequestContext.java                          119   ThreadLocal request id + deadline
      RequestContextFilter.java                     58   binds the context, echoes X-Request-Id
      ReservationController.java                    50   confirm and read a reservation
      ReservationResponse.java                      24   JSON view of a reservation
    admin/
      AdminAuth.java                                35   token check
      AdminController.java                         123   expire, reset, stats
    lab/
      Cli.java                                     154   strict argument parser of the tools
      FlashSaleClient.java                         421   10-shopper flow over HTTP (tool)
      LabController.java                           218   /lab/* endpoints (lab mode only)
      LittleLaw.java                                64   pool arithmetic (tool)
      LoadGenerator.java                           577   closed/open HTTP load (tool)
  src/test/java/com/senior/phonerush/
    AdminApiTest.java                              172   8 tests
    AdminDisabledApiTest.java                       62   3 tests
    AtomicCheckoutTest.java                        245   14 tests
    DeadlineCancellationTest.java                   95   5 tests
    ExpiryTest.java                                242   10 tests
    LabEndpointsTest.java                          109   5 tests
    PhoneRushApiTest.java                          380   23 tests
    PoolExhaustionTest.java                        146   3 tests
    ReadLaneSheddingTest.java                      130   3 tests
    SchemaConstraintsTest.java                     152   11 tests
    SecureDefaultsTest.java                        139   9 tests
    UnsafeCheckoutTest.java                        269   6 tests
    admission/AdmissionGateTest.java               255   10 tests (no Spring)
    api/RequestContextTest.java                    150   8 tests (no Spring)
    support/
      AbstractPhoneRushTest.java                   135   shared @SpringBootTest base
      Concurrent.java                               84   run tasks together behind a latch
      DbTestSupport.java                            96   finds the real PostgreSQL, fails loudly
      HttpSupport.java                              91   java.net.http client
      JsonText.java                                 39   regex readers for flat JSON
      MutableClock.java                             50   controllable Clock
      TestClockConfig.java                          25   @Primary MutableClock bean
      Waits.java                                    44   bounded polling and latch waits
  scripts/
    _mvn.sh                                         21   Maven or ./mvnw
    db-up.sh                                       100   passwords, compose up, wait healthy, login check
    db.sh                                          156   psql, activity, invariants, plan, locks
    health.sh                                       42   health and sample reads
    jfr.sh                                          99   JFR start, dump, pinned, summary
    lib.sh                                         747   shared helpers (sourced)
    load.sh                                         38   wrapper over LoadGenerator
    reset.sh                                        51   DESTRUCTIVE reset (--yes)
    reset.sh.x                                      51   STRAY duplicate of reset.sh (see O-33)
    run-scenario.sh                                 65   list, run one, run all
    seed.sh                                         44   POST /admin/fixture/reset
    start.sh                                       248   start app or baseline instance
    stop.sh                                         89   stop instances (and optionally the database)
    test.sh                                         35   database + Maven tests
    thread-dump.sh                                  82   jcmd Thread.print
  scenarios/
    S02-01.sh 102   S02-02.sh 148   S02-03.sh 110   S02-04.sh 180   S02-05.sh 147
    S02-06.sh 131   S02-07.sh 172   S02-08.sh 174   S02-09.sh 156   S02-10.sh 121
  docs/                                                  (the 22 documents, 06a/06b/06c, adr/)
```

Runtime-only directories (never committed): `.run/` (secrets, pids, logs, results, dumps, JFR files) and `target/`.

---

## 2. Dependencies and package structure

### 2.1 Build dependencies (from `pom.xml`)

| Artifact | Scope | Why |
|---|---|---|
| `spring-boot-starter-parent` 4.0.0 (UNVERIFIED, C-01) | parent | version management; Java 21 (`java.version` 21), UTF-8 |
| `spring-boot-starter-webmvc` | compile | Spring MVC on Tomcat (not WebFlux; ADR-001) |
| `spring-boot-starter-jdbc` | compile | `JdbcClient`, HikariCP, transactions, `spring.sql.init` |
| `spring-boot-starter-actuator` | compile | `/actuator/health` and `/actuator/metrics` only |
| `org.postgresql:postgresql` | runtime | the driver; version managed by the parent |
| `spring-boot-starter-test` | test | JUnit and Spring test support (no TestRestTemplate or MockMvc: tests use `java.net.http`) |
| `spring-boot-maven-plugin` | build | executable jar `target/phonerush.jar` (`finalName` phonerush) |

Absent on purpose: JPA/Hibernate, Flyway, H2, Testcontainers, Jackson annotations, any JSON test library (ADR-002, 007, 012, 016).

### 2.2 Package dependency graph (observed from imports, solid = real import of project classes)

```mermaid
flowchart LR
    app["PhoneRushApplication"] --> config
    config["config"] -->|"4 imports"| repo["repo"]
    config -->|"3 imports"| service["service"]
    service -->|"19 imports"| repo
    service -->|"12 imports"| domain["domain"]
    service -->|"5 imports"| admission["admission"]
    service -->|"13 imports: ApiException, RequestContext"| api["api"]
    service -->|"3 imports"| config
    repo -->|"5 imports"| domain
    admission -->|"1 import: ApiException"| api
    admission -->|"1 import"| config
    api -->|"8 imports"| service
    api -->|"4 imports"| domain
    api -->|"1 import"| repo
    api -->|"1 import"| admission
    admin["admin"] -->|"2"| admission
    admin -->|"2"| api
    admin -->|"2"| service
    admin -->|"1"| config
    lab["lab"] -->|"1"| admission
    lab -->|"2"| api
    lab -->|"1"| repo
```

Reading the graph: `domain` and `repo` are leaves (repo depends only on domain). `service` is the centre. Three package cycles exist
(`api` and `service`, `api` and `admission`, `config` and `service`); they are small and caused by `ApiException` and
`RequestContext` living in `api` while services and the gate throw or read them (O-34). The `lab` package holds one Spring
controller (`LabController`) plus four command-line tools that have their own `main` and no Spring dependency (`Cli`,
`LoadGenerator`, `FlashSaleClient`, `LittleLaw`); the tools import nothing from the rest of the application and run from
`target/classes`.

### 2.3 Layers and rules this code follows

1. Controllers validate input (`Ids`, quantity range) and delegate; they hold no SQL and no business rules, with one exception:
   `ReservationController.get` calls the repository inside the read lane directly.
2. Services own the lane, deadline and transaction decisions; strategies own the reservation algorithm.
3. Repositories hold ALL SQL (text blocks, named parameters, no string concatenation of values). The only concatenated SQL is the
   constant column list in `ReservationRepository` and the integer `deadlineMs` in `LabController.runSlow` (an `int` already
   range-checked 0..5000).
4. Every `int` bound by name is boxed with `Integer.valueOf` (item 1).
5. Every failure that a client may see is an `ApiException` or a Spring data-access exception translated by `ApiExceptionHandler`.
6. Time is read only from the injected `Clock` (production code never calls SQL `now()`; `db.sh plan` does, for plans only).
7. Money is never a floating-point value: `priceMinor` is a `long`.

---

## 3. Build, configuration and infrastructure files

### 3.1 `pom.xml` (67 lines)

Single module `com.senior:phonerush:1.0.0`, parent `spring-boot-starter-parent` 4.0.0 with `<relativePath/>`, properties
`java.version=21` and UTF-8, the dependencies of section 2.1. The header comment states that Boot 4.0.0 was never resolved here
and that no Maven Wrapper is committed (generate it on the Mac). `scripts/lib.sh` builds with `-Dmaven.test.skip=true` so a
broken test source cannot block a start or a scenario; `scripts/test.sh` runs plain `mvn test`.

### 3.2 `application.properties` (51 lines, 40 keys)

Documented key by key in [07-CONFIGURATION.md](07-CONFIGURATION.md) section 3. Shape: loopback binding and Tomcat limits;
`spring.threads.virtual.enabled=false`; datasource with the password taken from `${PHONERUSH_DB_PASSWORD:}` and the URL from
`${PHONERUSH_DB_URL:...}`; fixed-size Hikari pool (10, minimum idle 10, connection timeout 1000 ms, initialization-fail-timeout
10000 ms); `spring.jdbc.template.query-timeout=2s`; `spring.sql.init.mode=always` with `db/schema.sql`; actuator exposure
`health,metrics` with `show-details=never`; the `phonerush.*` application keys.

### 3.3 `db/schema.sql` (56 lines)

Executed at every start (`spring.sql.init.mode=always`) in the schema chosen by the JDBC URL (`currentSchema`); every statement
is `IF NOT EXISTS`, so a restart never recreates or resets anything.

| Object | Definition | Constraint that matters |
|---|---|---|
| `products` | `sku text PK`, `name`, `price_minor bigint CHECK (> 0)`, `currency` | positive price |
| `inventory` | `sku text PK -> products`, `total integer CHECK (>= 0)`, `available integer CHECK (>= 0)`, `CHECK (available <= total)` | no negative stock, no stock above total |
| `carts` | PK `(shopper_id, sku)`, `qty CHECK (BETWEEN 1 AND 2)`, `updated_at timestamptz` | one line per shopper and SKU, qty 1 or 2 |
| `reservations` | `id uuid PK`, `idempotency_key text NOT NULL UNIQUE`, `shopper_id`, `sku -> products`, `qty CHECK (> 0)`, `status CHECK IN (RESERVED, CONFIRMED, EXPIRED)`, `payment_ref`, `created_at`, `expires_at`, `updated_at` | unique key = idempotency |
| `reservations_one_active_per_shopper` | UNIQUE index `(shopper_id, sku) WHERE status IN ('RESERVED','CONFIRMED')` | one live reservation per shopper and SKU; EXPIRED rows do not block |
| `reservations_expiry` | index `(expires_at) WHERE status = 'RESERVED'` | the sweep scans only RESERVED rows by deadline |
| `stock_events` | `id bigserial PK`, `sku`, `delta integer`, `reason CHECK IN (RESERVE, EXPIRE, RESET, UNSAFE_RESERVE)`, `reservation_id uuid`, `at timestamptz` | append-only audit; no foreign key on purpose (RESET rows have no reservation) |

INV-STOCK: `available + sum(qty RESERVED) + sum(qty CONFIRMED) = total` and `0 <= available <= total`. The CHECK constraints cover
only the second half; the first half is checked by `InventoryRepository.view` (flag `reconciled`) and by `scripts/db.sh invariants`.

### 3.4 `compose.yaml` (61 lines)

`name: phonerush-w02`; one service `db`: image `postgres:16`, container `phonerush-w02-db`, `restart: "no"`, port
`127.0.0.1:20202:5432`; environment `POSTGRES_DB=phonerush`, `POSTGRES_USER=phonerush_admin`, `POSTGRES_PASSWORD` and
`PHONERUSH_DB_PASSWORD` both required through the `:?` form (a missing value aborts with "run scripts/db-up.sh", so no password
literal can ever default); volumes `phonerush-w02-pgdata` for the data and `./db/init` read-only as the init directory;
healthcheck `pg_isready -h 127.0.0.1 -p 5432 -U phonerush_admin -d phonerush` every 3 s (timeout 3 s, 20 retries, 5 s start
period; the TCP form matters because during first-start initialisation PostgreSQL listens only on a Unix socket, so a socket
check would report healthy too early); `mem_limit: 512m`, `shm_size: 128m`; server settings through the command line
(`max_connections=100`, `shared_preload_libraries=pg_stat_statements`, `log_min_duration_statement=250`,
`track_activity_query_size=2048`). The named volume has an explicit `name:` so it is not prefixed by the project name.

### 3.5 `db/init/10-roles-and-schemas.sh` (69 lines)

Runs once, inside the container, on the first start with an EMPTY data volume (the image skips the directory when the volume
already holds a cluster; item 32). The body is wrapped in a subshell `( set -eu ... )` because the image entrypoint SOURCES
non-executable `*.sh` files and `set -eu` must not leak into it; a failing `psql` makes the subshell, and so the entrypoint, abort
loudly. One `psql -v ON_ERROR_STOP=1` here-document: `\getenv app_password PHONERUSH_DB_PASSWORD` (psql 15+), a guarded
`SELECT 1 / 0` when the variable is missing, then the statement-logging suppression for this session only (`log_statement=none`,
`log_min_duration_statement=-1`, `log_min_error_statement=panic`, and `pg_stat_statements.track=none` inside a tolerant `DO` block;
item 14), `CREATE ROLE phonerush_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'app_password'`, three
`CREATE SCHEMA ... AUTHORIZATION phonerush_app` (`phonerush`, `baseline`, `phonerush_test`), `CREATE EXTENSION IF NOT EXISTS
pg_stat_statements` (superuser only), `REVOKE ALL ON DATABASE phonerush FROM PUBLIC`, `GRANT CONNECT ... TO phonerush_app`, and
`GRANT pg_monitor TO phonerush_app` (so `db.sh` can read other sessions' SQL; the stated trade-off is that the application role can
then see every session's query text).

### 3.6 `env.example` (24 lines), `.gitignore` (10), `.gitattributes` (9)

`env.example` holds five non-secret keys (`PHONERUSH_PORT`, `PHONERUSH_HEAP`, `PHONERUSH_POOL_SIZE`, `PHONERUSH_TOMCAT_THREADS`,
`PHONERUSH_TTL_SECONDS`); it is named without a leading dot because the generation tool cannot write `.env*` paths, and the
header says secrets are ignored if added. `.gitignore` excludes `.run/`, `target/`, `.env`, heap dumps, JFR files, logs and IDE
files. `.gitattributes` forces LF line endings for scripts, SQL, YAML, properties, Java, Markdown, XML and `env.example` (a
CRLF script would fail inside the Postgres container and on macOS).

---

## 4. Main code by package

### 4.1 `PhoneRushApplication` (20 lines, package `com.senior.phonerush`)

`@SpringBootApplication` (component scan of `com.senior.phonerush.**`), `@ConfigurationPropertiesScan` (finds
`PhoneRushProperties`) and `@EnableScheduling` (activates `@Scheduled` on `ExpiryWorker`). `main` calls
`SpringApplication.run`. Nothing else.

### 4.2 Package `config`

**`ClockConfig`** (`@Configuration`, 20 lines). One bean `Clock clock()` returning `Clock.systemUTC()`. Every class that needs
"now" injects `Clock` (never `Instant.now()`), which is what lets tests replace it. Trade-off recorded in ADR-006 and item 27.

**`PhoneRushProperties`** (record, `@ConfigurationProperties(prefix = "phonerush")`, 47 lines). Immutable constructor-bound tree:
`Fixture(sku, stock)`, `Reservation(ttlSeconds, mode)`, `Expiry(workerEnabled, intervalMs, batch)`,
`Admission(mode, Lane checkout, Lane read)` with `Lane(maxConcurrent, maxQueue, maxWaitMs)`, `Admin(token)`,
`Lab(enabled, unsafeGapMs)`. Defaults live in `application.properties`, not in the records; the records only describe the shape.
Validation of values is NOT here but in `StrategyConfig`, `Admission` and `AdmissionGate`.

**`StrategyConfig`** (`@Configuration`, 52 lines). One bean method `checkoutStrategy(props, inventory, carts, reservations,
events, txManager, clock)`. Method steps: (1) `ttlSeconds < 1` throws `IllegalStateException`; (2) `expiry.batch < 1` or
`expiry.intervalMs < 50` throws (item 6: prevents `LIMIT 0` and a hot loop); (3) builds the `Duration` TTL; (4) switches on
`reservation.mode` lower-cased with `Locale.ROOT`: `atomic` creates `AtomicCheckoutStrategy` (with the transaction manager),
`unsafe` throws unless `lab.enabled` and otherwise creates `UnsafeCheckoutStrategy` with `max(0, unsafeGapMs)`, anything else
throws "must be atomic or unsafe". An `IllegalStateException` during bean creation stops the application at start-up
(fail fast). The `UnsafeCheckoutStrategy` takes NO transaction manager: its statements are autocommit on purpose.

### 4.3 Package `domain`

`CartLine(sku, qty)`; `Product(sku, name, priceMinor, currency, available)`; `Reservation(id UUID, idempotencyKey, shopperId,
sku, qty, status, paymentRef, createdAt, expiresAt, updatedAt)` with `Instant` times; `ReservationStatus {RESERVED, CONFIRMED,
EXPIRED}` (RESERVED holds stock, CONFIRMED keeps it, EXPIRED returned it); `StockView(sku, total, available, reserved,
confirmed, reconciled)`. All are records or enums without logic.

### 4.4 Package `repo` (all SQL; `JdbcClient`, named parameters)

**`Sql`** (package-private final, 23 lines). `ts(Instant)` converts to `OffsetDateTime` at UTC (the PostgreSQL driver binds
`OffsetDateTime`, not `Instant`); `instant(ResultSet, column)` reads `OffsetDateTime` and converts back, null-safe.

**`CartRepository`** (`@Repository`, 50 lines).

| Method | SQL | Notes |
|---|---|---|
| `upsert(shopper, sku, qty, now)` | `INSERT INTO carts ... ON CONFLICT (shopper_id, sku) DO UPDATE SET qty = EXCLUDED.qty, updated_at = EXCLUDED.updated_at` | idempotent by construction; `qty` boxed |
| `find(shopper, sku)` | `SELECT sku, qty FROM carts WHERE shopper_id = :shopper AND sku = :sku` | `Optional`; not called by main code (O-39) |
| `lines(shopper)` | `SELECT sku, qty FROM carts WHERE shopper_id = :shopper ORDER BY sku` | list |

**`InventoryRepository`** (`@Repository`, 100 lines).

| Method | SQL | Notes |
|---|---|---|
| `findProduct(sku)` | `SELECT p.sku, p.name, p.price_minor, p.currency, i.available FROM products p JOIN inventory i ...` | `Optional<Product>`; the uncached read |
| `sleep(seconds)` | `SELECT pg_sleep(:s)` consumed with `query().listOfRows()` | lab only; holds the connection inside PostgreSQL |
| `tryDecrement(sku, qty)` | `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty` | true iff exactly one row changed; THE atomic step |
| `increment(sku, qty)` | `UPDATE inventory SET available = available + :qty WHERE sku = :sku` | expiry gives units back; no upper bound check (the CHECK `available <= total` is the guard) |
| `readAvailable(sku)` | `SELECT available FROM inventory WHERE sku = :sku` | baseline step 1: no lock |
| `writeAvailable(sku, value)` | `UPDATE inventory SET available = :value WHERE sku = :sku` | baseline step 2: absolute value (lost update) |
| `view(sku)` | one SELECT with two scalar sub-selects `COALESCE(sum(qty),0)` for RESERVED and CONFIRMED | one statement means one snapshot; computes `reconciled` in Java |

**`ReservationRepository`** (`@Repository`, 132 lines). Constant `COLUMNS`, a shared `RowMapper<Reservation>` (`rs.getObject("id",
UUID.class)`, `ReservationStatus.valueOf`, `Sql.instant`), and a nested record `Released(sku, qty)`.

| Method | SQL | Notes |
|---|---|---|
| `findByKey(key)` | `SELECT cols FROM reservations WHERE idempotency_key = :key` | the replay lookup |
| `findById(id)` | `... WHERE id = :id` | |
| `insert(r)` | `INSERT INTO reservations (...) VALUES (...)` | `DuplicateKeyException` means the key OR the one-active index was violated; the caller re-reads the key to tell them apart |
| `confirm(id, ref, now)` | `UPDATE ... SET status='CONFIRMED', payment_ref=:ref, updated_at=:now WHERE id=:id AND status='RESERVED' AND expires_at > :now` | returns 0 or 1 |
| `findDueIds(now, batch)` | `SELECT id ... WHERE status='RESERVED' AND expires_at <= :now ORDER BY expires_at LIMIT :batch` | a hint; every id is re-guarded |
| `expireOne(id, now)` | `UPDATE ... SET status='EXPIRED', updated_at=:now WHERE id=:id AND status='RESERVED' AND expires_at <= :now RETURNING sku, qty` | empty when someone else won |
| `deleteAll()` | `DELETE FROM reservations` | reset only |
| `count()` | `SELECT count(*)` | used by tests |

**`StockEventRepository`** (`@Repository`, 48 lines). `append(sku, delta, reason, reservationId, now)` (INSERT; reason must satisfy
the CHECK), `netDelta(sku)` (`COALESCE(sum(delta), 0)`), `count()`, `deleteAll()`. Events are written in the SAME transaction as
the stock movement they describe.

**`FixtureRepository`** (`@Repository`, 51 lines). `ensureProduct` and `ensureInventory` use `INSERT ... ON CONFLICT DO NOTHING`
(so a restart never resets stock); `setStock(sku, stock)` updates `total` and `available`; `deleteCarts()`.

### 4.5 Package `service`

**`CheckoutStrategy`** (interface, 14 lines): `ReserveOutcome reserve(ReserveCommand)`; documented failures 404 `cart_empty`, 409
`out_of_stock`, 409 `already_reserved`, 422 `idempotency_key_reused`. **`ReserveCommand(shopperId, idempotencyKey)`** and
**`ReserveOutcome(reservation, replayed)`** are records.

**`AtomicCheckoutStrategy`** (public class, 123 lines). Fields: the four repositories, a `TransactionTemplate tx` with
`setTimeout(5)` (seconds), the `Clock`, the TTL.

| Member | What it does |
|---|---|
| `reserve(command)` | `tx.execute(status -> doReserve(command))`; catches `DuplicateKeyException` (the template has already rolled the transaction back, so the decrement is undone), re-reads the key OUTSIDE the transaction: found means `replayOrConflict`, not found means the one-active index fired, so 409 `already_reserved` |
| `doReserve(command)` | (1) `findByKey`: known key returns `replayOrConflict`. (2) `CartLines.single(carts.lines(shopper))` (404 `cart_empty`, 400 for more than one line). (3) `inventory.tryDecrement`; on false it re-reads the key once more (item 2: a concurrent same-key request may have taken the last unit and committed; READ COMMITTED lets this new statement see it) and replays, else 409 `out_of_stock`. (4) `Instant now = clock.instant()`, builds the `Reservation` with `UUID.randomUUID()`, status RESERVED, `expiresAt = now + ttl`, `reservations.insert`. (5) `events.append(sku, -qty, "RESERVE", id, now)`. Returns `new ReserveOutcome(reservation, false)` |
| `replayOrConflict(existing, command)` | same shopper: `new ReserveOutcome(existing, true)`; other shopper: 422 `idempotency_key_reused`. Package-private static, shared with the baseline |
| nested `CartLines.single(lines)` | empty gives 404 `cart_empty`; more than one line gives 400 `invalid_request`; else the line |

Transaction effect: steps 1-5 commit together or not at all; the inventory row lock is taken at step 3 and held until the commit
after step 5. The replay of a key whose reservation has since EXPIRED returns 200 with status EXPIRED (item 24).

**`UnsafeCheckoutStrategy`** (public class, 102 lines, INTENTIONALLY FLAWED, lab only). `reserve`: `findByKey` (replay as above),
cart line, `readAvailable` (404 `unknown_sku` if absent), `available < qty` gives 409 `out_of_stock`, `pauseForGap()` (sleeps
`gapMs`; interrupted gives 503 code `interrupted`), `writeAvailable(sku, available - qty)` (absolute value, autocommit),
`insert` (a `DuplicateKeyException` is caught but the stock was ALREADY written: the flaw), then `append(... "UNSAFE_RESERVE")`.
No transaction anywhere. The class comment explains why the double decrement on a duplicate key appears only for some
interleavings (item 25).

**`CheckoutService`** (`@Service`, 27 lines). `reserve(command)`: `RequestContext.requireTime()` (504 when the deadline is already
spent), then `admission.checkout().execute(RequestContext.remainingMs(), () -> strategy.reserve(command))`.

**`ConfirmService`** (`@Service`, 57 lines). `confirm(id, method)`: `requireTime`, then the CHECKOUT lane around `doConfirm`.
`doConfirm`: `findById` (404 `reservation_not_found`), `SimulatedPayment.authorise(method, id)` (pure; 402 or 400 happen BEFORE any
write, so a declined payment leaves the state unchanged), `clock.instant()`, `reservations.confirm(id, ref, now)`: 1 row means
re-read and return `ReserveOutcome(reservation, false)`; otherwise re-read: CONFIRMED means `ReserveOutcome(latest, true)` (replay),
else 409 `reservation_expired` ("has expired" when status EXPIRED, "is past its deadline" otherwise). Three short autocommit
statements, no transaction, so no connection is held during the payment. Note that confirm uses the checkout lane (O-35).

**`ExpiryService`** (`@Service`, 74 lines). `expireDue(now, batch)`: `findDueIds` (autocommit), then for each id one
`tx.execute` (timeout 5 s): `expireOne` empty returns FALSE; otherwise `inventory.increment(sku, qty)` and `events.append(...,
"EXPIRE", id, now)` and TRUE; counts `expired`, adds to the `AtomicLong expiredTotal`, sets the volatile `lastRunAt`, returns the
count. Counters `expiredTotal()` and `lastRunAt()` feed `/admin/stats`. Two sweepers at once are safe: the guarded UPDATE lets each
reservation be released once.

**`ExpiryWorker`** (`@Component`, 47 lines). `sweep()` is `@Scheduled(fixedDelayString="${phonerush.expiry.interval-ms:1000}",
initialDelayString=same)`; it returns at once when `props.expiry().workerEnabled()` is false, otherwise calls
`service.expireDue(clock.instant(), batch)`, logs an INFO line when anything was released, and logs a WARNING (class name only)
on a `RuntimeException`. The scheduler thread takes pool connections outside the admission lanes (item 26). The method still fires
every interval when disabled (it just returns).

**`FixtureService`** (`@Service`, 85 lines). Constants: name "PhoneRush X1", price 4,999,900 minor units, currency "INR",
`MAX_STOCK` 1000, `SHOPPERS` 10. `ensureFixture()` is an `@EventListener(ApplicationReadyEvent.class)`: in one transaction
`ensureProduct` and `ensureInventory(sku, props.fixture().stock())`; a restart never resets stock. `reset(stock)` validates 0..1000
(400 `invalid_request`), then in ONE transaction: ensure rows, `events.deleteAll`, `reservations.deleteAll`, `fixture.deleteCarts`,
`setStock`, `events.append(sku, 0, "RESET", null, now)`; returns the stock. It deletes this schema's rows only (the schema is the
connection's `currentSchema`). `sku()` exposes the fixture SKU.

**`InventoryService`** (`@Service`, 28 lines). `view(sku)`: `requireTime`, read lane, `inventory.view(sku)` or 404 `unknown_sku`.

**`ProductService`** (`@Service`, 64 lines). `get(sku, holdMs)`: `holdMs != 0` outside lab mode gives 400 `lab_only`; `holdMs` outside
0..5000 gives 400 `invalid_request`; `requireTime`; read lane; `holdMs == 0` is the plain `findProduct` (autocommit, 2 s query
timeout); otherwise a read-only `TransactionTemplate` (timeout 10 s, item 3) runs `inventory.sleep(holdMs / 1000.0)` then
`findProduct`. 404 `unknown_sku` when absent.

**`CartService`** (`@Service`, 49 lines). `put(shopper, sku, qty)`: `requireTime`, read lane; unknown product gives 404 `unknown_sku`;
`carts.upsert(shopper, sku, qty, clock.instant())`; returns the `CartLine`. `lines(shopper)`: read lane. Cart work never touches
stock (ADR-005).

**`SimulatedPayment`** (final class, 30 lines). `authorise(method, reservationId)`: `SIMULATED_OK` returns `"SIM-" + first 8
characters of the UUID`; `SIMULATED_DECLINE` throws 402 `payment_declined`; anything else 400 `invalid_request`. No I/O, no clock.

### 4.6 Package `admission`

**`Admission`** (`@Component`, 44 lines). Constructor reads `phonerush.admission.mode` (bounded or unbounded, case-insensitive,
else `IllegalStateException`), refuses UNBOUNDED unless lab mode is on, and builds two `AdmissionGate`s, `checkout` and `read`, from
the two `Lane` records. Accessors `checkout()` and `read()`.

**`AdmissionGate`** (final class, 127 lines). State: `lane`, `mode`, `maxConcurrent`, `maxQueue`, `maxWaitMs`, a FAIR
`Semaphore(maxConcurrent, true)`, `AtomicInteger waiting, inflight, peakWaiting`, `LongAdder admitted, rejectedQueueFull,
rejectedWaitTimeout`. Constructor validates `maxConcurrent >= 1`, `maxQueue >= 0`, `maxWaitMs >= 0` (else
`IllegalArgumentException`, which also stops application start-up).

| Method | Behaviour |
|---|---|
| `execute(remainingDeadlineMs, work)` | `remaining <= 0` gives 504 `deadline_exceeded` and the work never runs. UNBOUNDED: count admitted, run counted. BOUNDED: `permits.tryAcquire()`; on failure `awaitPermit`; then `try { admitted++ ; runCounted } finally { permits.release() }` (the permit is released when the work throws) |
| `awaitPermit(remaining)` | `queued = waiting.incrementAndGet()`; `queued > maxQueue` gives `rejectedQueueFull++` and 503 `admission_rejected` ("queue full on lane X", Retry-After 1); else records `peakWaiting`, waits `tryAcquire(min(maxWaitMs, remaining), ms)`; interrupt gives 503 and restores the interrupt flag; not acquired gives `rejectedWaitTimeout++` and 503 ("wait timed out on lane X"); the `finally` always decrements `waiting` |
| `runCounted(work)` | `inflight++`, `work.get()`, `inflight--` in a finally |
| `stats()` | immutable `Stats(lane, mode, maxConcurrent, maxQueue, maxWaitMs, inflight, waiting, peakWaiting, admitted, rejectedQueueFull, rejectedWaitTimeout)` |

The gate holds no database connection. A permit is not a connection; Hikari bounds connections independently.

### 4.7 Package `api`

**`ApiError(status, error, message)`** (record): the single error body. **`ApiException`** (final, extends `RuntimeException`):
`status`, `code`, message, optional `retryAfterSeconds` (positive becomes a `Retry-After` header).

**`ApiExceptionHandler`** (`@RestControllerAdvice`, extends `ResponseEntityExceptionHandler`, 95 lines): see section 8.

**`Ids`** (final, 45 lines). Patterns: shopper `[A-Za-z0-9_-]{1,32}`, SKU `[A-Za-z0-9-]{1,32}`, key `[A-Za-z0-9_-]{8,64}`. `shopper`, `sku`,
`idempotencyKey` (null gives 400 "the Idempotency-Key header is required"), `reservationId` (`UUID.fromString` failure gives 400),
and a private `require`. Validation happens before any value reaches SQL or a log line.

**`RequestContext`** (final, 119 lines). A `ThreadLocal<RequestContext> CURRENT` holding `requestId`, `deadlineNanos`,
`hasDeadline`. `of(id, deadlineMs)` (`<= 0` means no deadline; otherwise `System.nanoTime() + ms`); package-private `set` and
`clear`; `current()`, `currentRequestId()` (`"none"` when unbound), `remainingMs()` (`Long.MAX_VALUE` when none; never below 0),
`requireTime()` (504 when a deadline exists and `remainingMs() == 0`), `wrap(Runnable)` and `wrapSupplier(Supplier)` (capture the
caller's context, bind it on the running thread, restore the previous binding in a finally). `wrapSupplier` has its own name
because a method reference such as `RequestContext::currentRequestId` fits both functional interfaces and an overload would be
ambiguous.

**`RequestContextFilter`** (`@Component`, `OncePerRequestFilter`, 58 lines). Takes `X-Request-Id` when it matches
`[A-Za-z0-9_-]{1,64}`, otherwise generates a UUID (no log forging). `X-Deadline-Ms` is optional: non-numeric or outside 1..30000
makes the filter write a 400 JSON body itself (`invalid_request`, "X-Deadline-Ms must be 1..30000") and return, before any
controller runs. Otherwise it sets the response header `X-Request-Id`, binds the context, and clears it in a finally.

**Controllers** (all `@RestController`):

| Controller | Endpoint | Steps |
|---|---|---|
| `ProductController` | `GET /products/{sku}?holdMs=` | `Ids.sku`, `products.get(sku, holdMs)` |
| `CartController` | `PUT /carts/{shopperId}/items/{sku}`; `GET /carts/{shopperId}` | validate ids; body record `CartItemRequest(Integer qty)` (boxed so a missing field is detected); null, below 1 or above 2 gives 400; `carts.put`; response records `CartItemResponse`, `CartResponse` |
| `CheckoutController` | `POST /checkout/{shopperId}/reserve` | header `Idempotency-Key` (`required=false` so the validator, not Spring, produces the 400); `checkout.reserve(new ReserveCommand(...))`; status 201, or 200 when `replayed` |
| `ReservationController` | `POST /reservations/{id}/confirm`; `GET /reservations/{id}` | confirm: `Ids.reservationId`, body `ConfirmRequest(paymentMethod)` null gives 400, `confirm.confirm`. get: `requireTime`, READ lane, `reservations.findById` or 404 `reservation_not_found` (item 5) |
| `InventoryController` | `GET /inventory/{sku}` | `inventory.view(Ids.sku(sku))`; no token needed (no personal data, no secrets) |

**`ReservationResponse`** (record): `reservationId`, `shopperId`, `sku`, `qty`, `status`, `expiresAt` (ISO-8601 string),
`paymentRef`, `replayed`; factories `of(ReserveOutcome)` and `of(Reservation)` (replayed false).

### 4.8 Package `admin`

**`AdminAuth`** (`@Component`, 35 lines). The token is read with `@Value("${phonerush.admin.token:}")` into a byte array.
`require(presented)`: empty token gives 503 `admin_disabled` (even to a caller who presents one); null or different gives 401
`unauthorized` using `MessageDigest.isEqual` (constant time). Nothing is logged.

**`AdminController`** (`@RestController`, 123 lines). All three methods start with `auth.require(token)` from the header
`X-Admin-Token`.

| Method | Endpoint | Behaviour |
|---|---|---|
| `expire` | `POST /admin/expire` | `expiry.expireDue(clock.instant(), props.expiry().batch())`; logs; `{"expired":N}` (at most `batch` per call) |
| `reset` | `POST /admin/fixture/reset?stock=&confirm=` | requires `confirm=RESET-PHONERUSH` exactly (else 400); `fixture.reset(stock)` (default stock 3, 0..1000); `{"sku","stock","shoppers":10}` |
| `stats` | `GET /admin/stats` | `StatsResponse(admission map {checkout, read}, PoolStats, virtualThreads, ExpiryStats)`; `virtualThreads` is `Thread.currentThread().isVirtual()` of the serving thread; `poolStats()` reads `HikariPoolMXBean` (active, idle, pending, total) and `getMaximumPoolSize()`, or -1 values when the pool has not started or the data source is not Hikari |

### 4.9 Package `lab`

**`LabController`** (`@RestController` + `@ConditionalOnProperty(prefix="phonerush.lab", name="enabled", havingValue="true")`, 218
lines). Without lab mode the bean does not exist and every path answers 404. State: 64 striped monitors and 64 `ReentrantLock`s with
an `AtomicInteger stripe`, a 2-thread daemon platform pool, a virtual-thread-per-task executor, a read-only `TransactionTemplate`
(timeout 10 s), the `DataSource`; `@PreDestroy shutdown()` stops both executors. Every `ms` must be 1..5000 (`checkMs`).

| Endpoint | Behaviour |
|---|---|
| `GET /lab/hold?ms=` | read lane, read-only transaction, `inventory.sleep(ms / 1000.0)`; holds one pooled connection; `{"heldMs":N}` |
| `GET /lab/slow?ms=&deadlineMs=` | validates; read lane; `runSlow`: manual connection from the `DataSource`, `setAutoCommit(false)`, optional `SET LOCAL statement_timeout = deadlineMs`, `SELECT pg_sleep(?)`, commit; SQLSTATE 57014 gives 504 `deadline_exceeded`, other SQL errors 503 `db_busy`, no connection 503 `db_busy`; `{"sleptMs","deadlineMs"}` |
| `GET /lab/pin?ms=` | `Thread.sleep(ms)` inside `synchronized (monitors[stripe])`: pins a virtual thread on Java 21; bypasses the lanes; `{"variant":"synchronized","ms","virtualThread"}` |
| `GET /lab/nopin?ms=` | the same wait under `ReentrantLock.lockInterruptibly()`: no pinning; `{"variant":"reentrantlock",...}` |
| `GET /lab/context` | request id as seen on the request thread, on a naive platform thread, on a wrapped platform thread, on a naive virtual thread, on a wrapped virtual thread (`CompletableFuture.supplyAsync`, each awaited 2 s, else 504); `none` marks a thread the context did not reach |

**`Cli`** (package-private final, 154 lines). Strict parser shared by the tools: three declared option kinds (value options at most
once, flags at most once, repeatable options up to 50 times), every argument must start with `--`, a value must exist and must not
start with `--`, `--key=value` is NOT supported, unknown options fail, and error messages never echo a rejected value (so a secret
passed by mistake is not printed). API: `parse` (two overloads), `has`, `string`, `required`, `integer(key, default, min, max)`,
`flag`, `all`.

**`LittleLaw`** (final, 64 lines). `--pool 1..10000`, `--hold-ms 1..3600000`, optional `--concurrency 1..1000000`. Prints
`ILLUSTRATIVE: ...`, `pool`, `hold_ms`, `ideal_max_tps = pool / (hold_ms / 1000)` and, with concurrency, `expected_wait_ms`,
`worst_wait_ms`, `last_completion_ms` (waves of `pool` requests, each taking `hold_ms`), and a `note` that virtual threads do not
change the bound. Usage error exits 2.

**`LoadGenerator`** (final, 577 lines; the tool behind `scripts/load.sh`). Loopback-only target (the host is resolved and every
address must be a loopback address; http only; no redirects, no proxy). Closed model (`--users` 1..200, default 4 when neither
model is given) or open model (`--rate` 1..2000, `--max-inflight` 1..1024, arrivals beyond it are DROPPED and counted).
Options: `--base`, `--path` (with `{n}` replaced by the request number), `--method`, repeatable `--header Name=Value`, `--body`,
`--content-type`, `--token-env NAME` (the token comes only from the named environment variable, sent as `X-Admin-Token`, never
printed), `--duration` 1..120 (default 10), `--warmup` 0..60 (default 2; 0 with `--requests`), `--requests` 1..1,000,000,
`--timeout-ms` 100..60000 (default 5000), `--label`, `--expect-statuses`. Key methods: `parseConfig`, `parseStatuses`,
`validateRequest`, `requireLoopback`, `expand`, `buildRequest`, `runClosed`, `runOpen` (latency measured from the INTENDED send
time), `execute` (one request; statistics only for requests in the measured window), `report`, `percentile` (nearest rank), and
the inner `LatencyRecorder` (at most 5,000,000 samples). Output is `key=value` lines: `label model users|rate max_inflight
duration_s warmup_s sent measured_completed measured_seconds throughput_rps status_<code>... timeouts connection_errors dropped
unexpected expect_statuses p50_ms p95_ms p99_ms max_ms generator_max_lag_ms` and, only when relevant,
`latency_samples_discarded` and `percentiles_optimistic=true`. Exit 0 after a run (even when `unexpected > 0`; the scenarios
assert on the output), 2 on a usage error.

**`FlashSaleClient`** (final, 421 lines). `--base` (default `http://127.0.0.1:20201`, loopback only), `--shoppers` 1..200 (10),
`--sku`, `--qty` 1..10, `--key-mode unique|same|per-shopper`, `--run-id`, `--repeat-same-key` 1..10, `--sequential`,
`--stock-check`, `--timeout-ms`. `run`: step 1 sequential cart `PUT`s; step 2 all reserve requests created first, held on a
`CountDownLatch` start gate and released together, each on its own virtual thread (or one after another with `--sequential`);
step 3 tally by HTTP status plus the `error` code (regex extraction, not a JSON parser). Output keys: `base shoppers sku qty
key_mode run_id repeat_same_key sequential carts_ok carts_failed reserve_requests reserved replayed out_of_stock
already_reserved key_reused rejected_503 deadline_504 other [other_status_*] distinct_reservation_ids reservation_id=... shopper=...`
and with `--stock-check` `inventory_total inventory_available inventory_reserved inventory_confirmed inventory_reconciled`
(or `inventory_check=failed`). Exit 0 after a completed run, 1 when every cart failed, 2 on a usage error.

---

## 5. Annotation reference

| Annotation | Where | Effect |
|---|---|---|
| `@SpringBootApplication` | `PhoneRushApplication` | configuration, auto-configuration, component scan |
| `@ConfigurationPropertiesScan`, `@ConfigurationProperties(prefix="phonerush")` | application, `PhoneRushProperties` | binds the `phonerush.*` tree into records |
| `@EnableScheduling`, `@Scheduled(fixedDelayString, initialDelayString)` | application, `ExpiryWorker.sweep` | periodic sweep, placeholder with default 1000 ms |
| `@Configuration`, `@Bean` | `ClockConfig`, `StrategyConfig` | beans `clock`, `checkoutStrategy` |
| `@Component`, `@Service`, `@Repository` | admission, services, repositories, filter, `AdminAuth` | scanned beans (no proxies needed; no `@Transactional` is used) |
| `@RestController`, `@GetMapping`, `@PostMapping`, `@PutMapping` | controllers | JSON endpoints |
| `@PathVariable`, `@RequestParam`, `@RequestBody`, `@RequestHeader(required=false)` | controllers | binding; headers made optional so the project's validators answer |
| `@RestControllerAdvice`, `@ExceptionHandler` | `ApiExceptionHandler` | global mapping |
| `@ConditionalOnProperty(... havingValue="true")` | `LabController` | lab endpoints exist only in lab mode |
| `@EventListener(ApplicationReadyEvent.class)` | `FixtureService.ensureFixture` | seeds after start-up |
| `@Value("${phonerush.admin.token:}")` | `AdminAuth` | token from the environment (relaxed names for placeholders: check C-19) |
| `@PreDestroy` | `LabController.shutdown` | stops the lab executors |
| Test: `@SpringBootTest`, `@Import`, `@DynamicPropertySource`, `@DirtiesContext(AFTER_CLASS)`, `@Timeout`, `@TestConfiguration`, `@Primary` | tests | see section 11 |

There is no `@Transactional` anywhere: transactions are explicit `TransactionTemplate` blocks so their scope is visible in the
code and so that the payment and the replay re-reads can be placed deliberately outside them.

---

## 6. Runtime call flows

### 6.1 Start-up

```mermaid
sequenceDiagram
    participant S as scripts/start.sh
    participant D as scripts/db-up.sh
    participant J as JVM phonerush.jar
    participant P as PostgreSQL 16 (Compose, simulated infrastructure)
    S->>D: run (passwords, compose up, wait healthy, login check)
    D->>P: docker compose up -d db, SELECT 1 as phonerush_app
    S->>S: ensure_jar (mvn package only when stale)
    S->>J: exec java with env PHONERUSH_ADMIN_TOKEN and PHONERUSH_DB_PASSWORD
    J->>P: Hikari opens pool (initialization-fail-timeout 10 s)
    J->>P: spring.sql.init runs db/schema.sql in currentSchema
    J->>J: StrategyConfig and Admission validate settings
    J->>P: FixtureService.ensureFixture on ApplicationReadyEvent
    J->>J: ExpiryWorker scheduled
    S->>J: poll GET /actuator/health until UP (bounded 90 s)
```

If the database refuses the login or is unreachable, Hikari fails initialisation after 10 s and the JVM exits; `wait_ready`
notices the dead process and `start.sh` prints the last 25 log lines and stops.

### 6.2 `POST /checkout/S001/reserve` (success, atomic strategy)

```mermaid
sequenceDiagram
    participant C as Client
    participant F as RequestContextFilter
    participant K as CheckoutController
    participant V as CheckoutService
    participant G as AdmissionGate checkout
    participant A as AtomicCheckoutStrategy
    participant DB as PostgreSQL
    C->>F: POST with Idempotency-Key
    F->>F: bind request id and optional deadline
    F->>K: chain
    K->>K: Ids.shopper and Ids.idempotencyKey
    K->>V: reserve
    V->>V: requireTime
    V->>G: execute with remaining deadline
    G->>A: permit acquired, strategy.reserve
    A->>DB: BEGIN, SELECT by key (none)
    A->>DB: SELECT cart lines
    A->>DB: UPDATE inventory SET available = available - qty WHERE available >= qty
    A->>DB: INSERT reservation
    A->>DB: INSERT stock event, COMMIT
    A-->>G: ReserveOutcome new
    G-->>K: permit released
    K-->>C: 201 RESERVED, replayed false
```

### 6.3 Same key arriving twice at once (the loser becomes a replay)

```mermaid
flowchart TD
    A["Two requests, same key, same shopper"] --> B["both findByKey: nothing yet"]
    B --> C["both read the cart"]
    C --> D["request 1: UPDATE inventory takes the row lock"]
    C --> E["request 2: UPDATE waits for the row lock"]
    D --> F["request 1: INSERT reservation, event, COMMIT"]
    F --> G["request 2: lock granted, WHERE re-checked on the new row version"]
    G --> H{"stock left?"}
    H -->|"yes: decrement"| I["request 2: INSERT reservation: unique key violated (waits for request 1 commit first)"]
    I --> J["DuplicateKeyException: transaction rolls back, the unit returns"]
    H -->|"no: 0 rows"| K["re-read key: found"]
    J --> L["re-read key outside the transaction: found"]
    K --> M["replayOrConflict: same shopper = 200 replayed true"]
    L --> M
```

### 6.4 Out of stock, already reserved, key reuse

```mermaid
flowchart TD
    S["doReserve"] --> K{"key known?"}
    K -->|"same shopper"| R["200 replay"]
    K -->|"other shopper"| X["422 idempotency_key_reused"]
    K -->|"no"| C{"cart line?"}
    C -->|"none"| N["404 cart_empty"]
    C -->|"yes"| D{"UPDATE changed 1 row?"}
    D -->|"no"| K2{"key known now?"}
    K2 -->|"yes"| R
    K2 -->|"no"| O["409 out_of_stock"]
    D -->|"yes"| I{"INSERT ok?"}
    I -->|"no: key duplicate"| W["rollback, re-read key: replay"]
    I -->|"no: one-active index"| AR["rollback: 409 already_reserved"]
    I -->|"yes"| OK["201 RESERVED"]
```

### 6.5 Confirm and expiry (mutually exclusive)

```mermaid
flowchart TD
    subgraph Confirm["POST /reservations/{id}/confirm (checkout lane)"]
        c1["findById (404 if none)"] --> c2["SimulatedPayment.authorise (402 or 400 here, nothing written)"]
        c2 --> c3["UPDATE ... WHERE status RESERVED AND expires_at > now"]
        c3 -->|"1 row"| c4["200 CONFIRMED"]
        c3 -->|"0 rows"| c5["re-read: CONFIRMED = 200 replay, else 409 reservation_expired"]
    end
    subgraph Sweep["ExpiryService.expireDue (worker or POST /admin/expire)"]
        e1["SELECT due ids (status RESERVED, expires_at <= now)"] --> e2["per id: one transaction"]
        e2 --> e3["UPDATE ... SET EXPIRED WHERE status RESERVED AND expires_at <= now RETURNING sku, qty"]
        e3 -->|"row"| e4["UPDATE inventory available + qty, INSERT EXPIRE event, COMMIT"]
        e3 -->|"none"| e5["someone else won: nothing"]
    end
```

### 6.6 Admission decision (`AdmissionGate.execute`)

```mermaid
flowchart TD
    A["execute(remainingMs, work)"] --> B{"remainingMs <= 0?"}
    B -->|"yes"| E504["504 deadline_exceeded, work not run"]
    B -->|"no"| M{"mode"}
    M -->|"UNBOUNDED (lab)"| U["admitted++, run counted"]
    M -->|"BOUNDED"| T{"tryAcquire()?"}
    T -->|"yes"| RUN["admitted++, run counted, release in finally"]
    T -->|"no"| Q{"waiting > maxQueue?"}
    Q -->|"yes"| R1["rejectedQueueFull++ then 503 admission_rejected, Retry-After 1"]
    Q -->|"no"| W{"tryAcquire(min(maxWaitMs, remaining))?"}
    W -->|"yes"| RUN
    W -->|"no"| R2["rejectedWaitTimeout++ then 503 admission_rejected, Retry-After 1"]
```

### 6.7 Error handling flow

```mermaid
flowchart TD
    X["exception"] --> F{"where?"}
    F -->|"RequestContextFilter"| F1["400 body written by the filter"]
    F -->|"controller or service"| H["ApiExceptionHandler"]
    H --> T{"type"}
    T -->|"ApiException"| A1["its status and code, Retry-After if set"]
    T -->|"no connection types"| A2["503 db_busy, Retry-After 1"]
    T -->|"QueryTimeout, TransactionTimedOut"| A3["504 deadline_exceeded"]
    T -->|"PessimisticLockingFailure"| A4["503 db_busy, Retry-After 1"]
    T -->|"other DataAccessException"| A5{"SQLSTATE 57014 in cause chain?"}
    A5 -->|"yes"| A3
    A5 -->|"no"| A6["500 internal_error"]
    T -->|"framework MVC exception"| A7["handleExceptionInternal: 400 invalid_request, others request_error"]
    T -->|"anything else"| A6
```

### 6.8 Script and scenario flow

```mermaid
flowchart LR
    RS["run-scenario.sh S02-NN"] --> SC["scenarios/S02-NN.sh"]
    SC --> ST["start.sh"]
    ST --> DU["db-up.sh"]
    ST --> JAR["ensure_jar (Maven when stale)"]
    SC --> WU["warm_up (S900 then reset)"]
    SC --> CL["FlashSaleClient or load.sh LoadGenerator"]
    SC --> DBS["db.sh invariants and activity"]
    SC --> AS["assert_* then finish_assertions"]
    SC --> STP["stop.sh (trap)"]
    SC --> RES[".run/results (tee)"]
```

---

## 7. Concurrency: locks, transactions, shared state

### 7.1 Which locks exist

| Lock or mechanism | Kind | Where | Protects | Held for | Effect under contention |
|---|---|---|---|---|---|
| `inventory` row lock | PostgreSQL row-level exclusive | `tryDecrement`, `increment`, `writeAvailable`, `setStock` | the stock counter | until the surrounding transaction commits (checkout: through the reservation and event INSERTs; expiry: through the event INSERT; baseline and reset statements: autocommit or the reset transaction) | reservations of one SKU run one after another; waiters hold a pool connection while waiting |
| `reservations` row lock | PostgreSQL row-level | `confirm` (autocommit), `expireOne` (inside the expiry transaction) | the status transition | statement or transaction | the loser of a confirm-versus-expire race sees 0 rows |
| unique index waits | PostgreSQL | `idempotency_key` unique and `reservations_one_active_per_shopper` | duplicate creation | until the competing transaction ends | a second inserter blocks until the first commits (then fails) or rolls back (then proceeds) |
| `carts` row lock | PostgreSQL | `upsert` | one cart line | autocommit | negligible |
| bulk locks of the reset | PostgreSQL | `FixtureService.reset` (DELETE of three tables, UPDATE inventory) | the fixture | one transaction | concurrent traffic waits; the test for it is pending (item 30) |
| `AdmissionGate.permits` | `Semaphore(maxConcurrent, true)` fair | admission | concurrency per lane | the duration of the work | waiters queue up to `maxQueue` for up to `maxWaitMs` |
| `waiting`, `inflight`, `peakWaiting` | `AtomicInteger` | gate | counters (and the queue bound) | n/a | lock-free |
| `admitted`, `rejectedQueueFull`, `rejectedWaitTimeout` | `LongAdder` | gate | statistics | n/a | lock-free |
| `RequestContext.CURRENT` | `ThreadLocal` | filter, services, lab | per-request id and deadline | one request on one thread | not inherited by other threads; the lab shows the loss and `wrap` |
| Spring transaction state | `ThreadLocal` (`TransactionSynchronizationManager`) | every `TransactionTemplate` | the connection of the transaction | one `execute` | all statements of a transaction must run on the same thread (they do) |
| `ExpiryService.expiredTotal` / `lastRunAt` | `AtomicLong` / `volatile` | expiry | counters for `/admin/stats` | n/a | lock-free |
| HikariCP | pool internals | datasource | connections | per borrow | `connection-timeout` 1000 ms, then `db_busy` |
| `LabController.monitors[64]` | `synchronized` | `/lab/pin` | nothing (intentional) | the sleep | pins a virtual thread on Java 21 |
| `LabController.locks[64]` | `ReentrantLock` | `/lab/nopin` | nothing (intentional) | the sleep | does not pin |
| Tomcat | thread pool 200 platform threads, or one virtual thread per request with `--vthreads` | serving | request threads | one request | platform: queue in accept-count 100; virtual: no thread limit |
| `@Scheduled` | single scheduler thread (Boot default; UNVERIFIED) | `ExpiryWorker` | sweeps do not overlap (`fixedDelay`) | one sweep | an `/admin/expire` call may overlap a worker sweep: safe |
| Tests: `AtomicReference<Instant>` | `MutableClock` | tests | the clock | n/a | lock-free |

### 7.2 Transaction boundaries

| Operation | Boundary | Timeout | Statements |
|---|---|---|---|
| Reserve (atomic) | one `TransactionTemplate` (REQUIRED, isolation = PostgreSQL default READ COMMITTED) | 5 s | `findByKey`, `carts.lines`, `tryDecrement` (+ possible re-read), `insert`, `append`; the re-read after `DuplicateKeyException` is OUTSIDE |
| Reserve (unsafe baseline) | none, every statement autocommit | 2 s per statement | `findByKey`, `lines`, `readAvailable`, `writeAvailable`, `insert`, `append` |
| Confirm | none; three autocommit statements with the payment between | 2 s per statement | `findById`, payment (no I/O), `confirm` UPDATE, `findById` |
| Expiry sweep | `findDueIds` autocommit, then ONE transaction per reservation | 5 s | `expireOne`, `increment`, `append` |
| Fixture ensure (start-up) | one transaction, no explicit timeout | statement 2 s | `ensureProduct`, `ensureInventory` |
| Fixture reset | one transaction, no explicit timeout | statement 2 s | `ensure*`, three `DELETE`s, `setStock`, `append RESET` |
| Product read, `holdMs = 0` | none | 2 s | `findProduct` |
| Product read with hold; `/lab/hold` | read-only transaction | 10 s | `pg_sleep`, `findProduct` |
| `/lab/slow` | manual `Connection`, `setAutoCommit(false)`, commit or rollback | `statement_timeout` = `deadlineMs` if given | `SET LOCAL`, `pg_sleep` |
| Cart upsert, inventory view, reservation read | none | 2 s | one statement each (the cart PUT does the product check first, then the upsert, two autocommit statements) |

Inside a transaction Spring applies the REMAINING transaction time as the statement timeout, which replaces
`spring.jdbc.template.query-timeout` (item 3; UNVERIFIED, C-07, C-12). Hence the read-only transaction timeout of 10 s so that
`holdMs` up to 5000 works.

### 7.3 Lock order and the open deadlock risk (item 18)

The checkout takes the inventory row lock first and then the reservation unique-index entries; the expiry sweep takes the
reservation row first and then the inventory row. A shopper whose reservation is being expired while the same shopper checks out
again can make the two wait for each other (the new INSERT waits for the expiring row's transaction, which waits for the inventory
row held by the new checkout). PostgreSQL aborts one side after about `deadlock_timeout` (1 s by default), the handler maps it to
503 `db_busy` with `Retry-After`, and a retry succeeds. It is mapped, not prevented (OPEN). The prevention would be a single lock
order (for example always lock inventory first, in the sweep as well).

### 7.4 Races and their outcomes

| Race | Outcome | Evidence |
|---|---|---|
| ten buyers for three units | three commit, seven `out_of_stock` | `AtomicCheckoutTest`, S02-01 |
| same key, same shopper, concurrent | one 201, the rest replays, one decrement | `AtomicCheckoutTest` (six threads), S02-02 part C |
| same key, two shoppers | one wins, the other 422 | `AtomicCheckoutTest` |
| confirm versus expire at the boundary | tie goes to expiry; before the boundary confirm wins; never both | `ExpiryTest`, S02-04 part C |
| two sweepers | each reservation released once | `ExpiryTest` |
| unsafe read-modify-write | oversell, lost updates, broken INV-STOCK | `UnsafeCheckoutTest`, S02-03 |
| read flood versus checkout | checkout lane unaffected (the read lane sheds) | `ReadLaneSheddingTest`, S02-07, S02-08 |
| pool exhausted | `db_busy` within about the connection timeout, recovery afterwards | `PoolExhaustionTest`, S02-08 |

### 7.5 Virtual threads and `synchronized` (Java 21)

`spring.threads.virtual.enabled=true` (flag `--vthreads`) makes Tomcat serve each request on a virtual thread. JDBC calls park the
virtual thread (it unmounts), so the carriers stay free while a request waits for the database, but the database capacity is
unchanged. `/lab/pin` blocks inside `synchronized`, which on Java 21 pins the virtual thread to its carrier; with
`--carriers 2` twenty such 300 ms waits need about 3 s instead of about 0.3 s (PREDICTED, S02-09). The PostgreSQL driver and
HikariCP use `synchronized` and locks internally; whether they pin in 4.0.0-era versions is UNVERIFIED and is why the lab uses its
own controlled example.

### 7.6 What is deliberately absent

No `@Transactional`; no optimistic locking or version column; no `SELECT ... FOR UPDATE`; no advisory locks; no distributed lock;
no `SKIP LOCKED` in the sweep (S02-04 names it as a production adaptation); no retry loop inside the server for deadlock victims.

---

## 8. Exception handling

Principles: the error body is always `{"status":N,"error":"code","message":"..."}`; it never contains a stack trace, SQL, a
constraint name or a class name (a test scans for `Exception`, `org.`, `SQL`, `com.senior`); details are logged server-side (the
JUL logger of the handler logs the exception class name for expected database trouble and the full stack only for unexpected
errors); `Retry-After: 1` accompanies every 503 that a retry can fix.

| Exception (origin) | HTTP status | `error` code | Headers | Notes |
|---|---|---|---|---|
| `ApiException` (anywhere) | its own | its own | `Retry-After` when `retryAfterSeconds > 0` | catalogue below |
| `CannotGetJdbcConnectionException`, `CannotCreateTransactionException`, `DataAccessResourceFailureException` | 503 | `db_busy` | `Retry-After: 1` | Hikari `connection-timeout` expiry, or the database is down (same message) |
| `QueryTimeoutException`, `TransactionTimedOutException` | 504 | `deadline_exceeded` | none | statement or transaction timeout |
| `PessimisticLockingFailureException` (lock wait, deadlock victim) | 503 | `db_busy` | `Retry-After: 1` | item 7; the work did not happen |
| other `DataAccessException`, SQLSTATE 57014 in the cause chain | 504 | `deadline_exceeded` | none | cancelled statement not translated by Spring (item 7) |
| other `DataAccessException` | 500 | `internal_error` | none | full stack logged at SEVERE |
| any other `Exception` | 500 | `internal_error` | none | full stack logged at SEVERE |
| Spring MVC exceptions through `handleExceptionInternal` (unreadable body, type mismatch, missing parameter, unknown path, wrong method, unsupported media type) | the framework's | `invalid_request` for 400, otherwise `request_error` | framework headers | message is the HTTP reason phrase (item 4) |
| bad `X-Deadline-Ms` (`RequestContextFilter`) | 400 | `invalid_request` | none | written by the filter before routing; no `X-Request-Id` header on that response |
| `IllegalStateException` (`StrategyConfig`, `Admission`), `IllegalArgumentException` (`AdmissionGate` constructor) | none (start-up fails) | n/a | n/a | invalid or unsafe configuration stops the application |
| `DuplicateKeyException` inside `AtomicCheckoutStrategy.reserve` | caught | replay or `already_reserved` | n/a | never reaches the handler |
| `InterruptedException` in `AdmissionGate.awaitPermit` | 503 | `admission_rejected` | `Retry-After: 1` | interrupt flag restored |
| `InterruptedException` in `UnsafeCheckoutStrategy.pauseForGap` | 503 | `interrupted` | none | lab only; code outside the documented list (O-37) |

`ApiException` catalogue (status, code, where):

| Status | Code | Raised by |
|---|---|---|
| 400 | `invalid_request` | `Ids`, `CartController` (qty), `ReservationController` (paymentMethod), `ProductService` (holdMs range), `LabController` (ms, deadlineMs), `SimulatedPayment` (unknown method), `FixtureService.reset` and `AdminController.reset` (stock, confirm), `CartLines.single` (more than one line), filter (deadline) |
| 400 | `lab_only` | `ProductService` (holdMs outside lab mode) |
| 401 | `unauthorized` | `AdminAuth` |
| 402 | `payment_declined` | `SimulatedPayment` (decline) |
| 404 | `unknown_sku` | `ProductService`, `CartService`, `InventoryService`, `UnsafeCheckoutStrategy` |
| 404 | `cart_empty` | `CartLines.single` |
| 404 | `reservation_not_found` | `ConfirmService`, `ReservationController.get` |
| 409 | `out_of_stock` | both strategies |
| 409 | `already_reserved` | both strategies (one-active index) |
| 409 | `reservation_expired` | `ConfirmService` |
| 422 | `idempotency_key_reused` | `replayOrConflict` |
| 503 | `admission_rejected` | `AdmissionGate` (queue full, wait timeout, interrupt) |
| 503 | `db_busy` | `LabController` (`runSlow` SQL or connection failure), the handler for the exception types above |
| 503 | `admin_disabled` | `AdminAuth` |
| 503 | `interrupted` | `UnsafeCheckoutStrategy` |
| 504 | `deadline_exceeded` | `AdmissionGate` (spent deadline), `RequestContext.requireTime`, `LabController` (57014, helper timeout), the handler |

Where exceptions are caught: controllers do not catch; `AtomicCheckoutStrategy` and `UnsafeCheckoutStrategy` catch
`DuplicateKeyException`; `ExpiryWorker` catches `RuntimeException` (the worker must survive a failed sweep);
`LabController.runSlow` catches `SQLException`; everything else propagates to `ApiExceptionHandler`.

Start-up failures: invalid `ttl-seconds`, `batch`, `interval-ms`, `reservation.mode`, `admission.mode`, lane values, or unsafe/unbounded
choices without lab mode abort the application with a message that names the property. A missing or wrong database password
makes Hikari fail after `initialization-fail-timeout` (10 s).

Tools and scripts: tools exit 2 on usage errors with a message that never echoes the rejected value; scripts `die` with a clear
message and a remedy (see section 9); scenarios exit non-zero when an assertion fails.

---

## 9. Scripts

All scripts are bash 3.2 compatible (no associative arrays, no `${var,,}`, no `mapfile`), run from `week-02` as `bash scripts/x.sh`,
create files with `umask 077`, never put a secret on a command line and address Docker only with `-p phonerush-w02`.

### 9.1 `lib.sh` (sourced, 747 lines)

Guard variable `PHONERUSH_LIB_LOADED`; `LIB_DIR`, `PROJECT_DIR`, `RUN_DIR`; `umask 077` and `chmod 700 .run`; constants
`COMPOSE_PROJECT`, `DB_CONTAINER`, `DB_PORT`, `SKU`; counters `PASS_COUNT`, `FAIL_COUNT`; result variables `HTTP_CODE`,
`HTTP_BODY`, `HTTP_TIME`. Function groups:

| Group | Functions | Purpose |
|---|---|---|
| basics | `log`, `die`, `note`, `need_cmd`, `is_int`, `is_uint`, `is_port`, `is_num`, `shopper_id`, `read_first_line` | messages (to stderr, prefix `[phonerush]`), strict validators (at most 18 digits), `S001` formatting |
| `.env` | `ENV_KEYS`, `ENV_FROM_FILE`, `load_env_file` | parses only five keys line by line (never sourced), values restricted to letters, digits, `.`, `_`, `-`; an exported variable wins |
| instances | `pid_file`, `port_file`, `mode_file`, `log_file`, `kind_port`, `url_of`, `refresh_urls` | files for `app` and `baseline` kinds; port from `PHONERUSH_PORT`, else `.run/port`, else 20201 (baseline: `.run/baseline.port`, else 20203); sets `BASE_URL` and `BASELINE_URL` |
| Java | `require_java21` | parses `java -version`, refuses any major version other than 21; never reads `JAVA_HOME` |
| process | `app_pid`, `port_in_use`, `kill_tree`, `kill_background_jobs`, `descendants_of` | pid trusted only when alive AND the command line contains `phonerush.jar` (item 15); `/dev/tcp` port probe; descendants through `ps -A -o pid= -o ppid=` (no `pkill`) |
| tokens and HTTP | `admin_token`, `curl_with_token`, `http_status`, `wait_ready`, `api_get`, `_http_parse`, `http_call`, `http_call_token`, `admin_call`, `admin_get` | the header goes to curl through `-K -` stdin configuration; `http_call` sets the three result variables and always returns 0; `wait_ready` polls `/actuator/health` for `"status":"UP"` and stops at once when the JVM died |
| extraction | `json_num`, `json_val`, `json_val_any`, `kv`, `kv_or_zero`, `uuids`, `rate_of`, `load_unexpected_statuses` | awk-based extraction (flat JSON, no escapes) and `key=value` reading |
| assertions | `pass`, `fail`, `assert_eq`, `assert_ne`, `assert_ge`, `assert_le`, `assert_lt`, `assert_float_ge`, `assert_float_le`, `assert_one_of`, `assert_contains`, `assert_not_contains`, `assert_file_contains`, `assert_status`, `finish_assertions` | every helper returns 0 so `set -e` never aborts half way; an EMPTY actual value is always a failure; `finish_assertions` prints `scenario_result=PASS|FAIL assertions=N failed=M` |
| results | `result_file` | `.run/results/<name>-<timestamp>.txt`, name restricted to `[A-Za-z0-9_-]` |
| building | `is_stale`, `warn_if_stale`, `ensure_jar`, `ensure_classes`, `run_tool`, `run_load`, `run_client` | staleness compares only `src/main` (and `pom.xml` when asked) with the artefact, then `touch`es it (item 8); builds use `-Dmaven.test.skip=true` (item 15); tools run from `target/classes` |
| database | `dc`, `need_docker`, `load_db_passwords`, `load_db_passwords_for_teardown`, `db_container_running`, `dc_exec_psql`, `sample_db_max`, `wait_no_pg_sleep` | `dc` is `docker compose -p phonerush-w02 -f compose.yaml`; passwords are exported only as the two variables compose requires (a non-secret placeholder is used for stop and down when the files are gone); `dc_exec_psql` runs `sh -c` INSIDE the container and sets `PGPASSWORD` from the container's own variable and `PGOPTIONS=-csearch_path=<validated schema>` (item 11); `sample_db_max` and `wait_no_pg_sleep` poll `db.sh activity` with bounded counts |
| scenario helpers | `fixture_reset`, `warm_up`, `wait_load_running`, `prop_default`, `cart_put`, `reserve_as`, `confirm_as`, `db_invariants`, `load_ok` | `warm_up` uses throwaway shopper S900 (cart, reserve, confirm) and then resets the fixture (item 9); `wait_load_running` polls `/admin/stats` until `pool.active >= 1` |

### 9.2 The other scripts

| Script | Lines | What it does (steps) | Safety |
|---|---|---|---|
| `_mvn.sh` | 21 | `cd` to the project, `exec bash ./mvnw` when it exists, else `mvn`; prints which one | never fabricates a wrapper |
| `db-up.sh` | 100 | needs docker and compose; `ensure_secret_file` creates `.run/db-admin-password` and `.run/db-app-password` (32 characters of `A-Za-z0-9` from `/dev/urandom`, mode 600) only when missing; `load_db_passwords`; refuses when port 20202 is held by something that is not this container; `dc up -d db`; waits up to 90 s for the health status `healthy`; then `login_check` (background `SELECT 1` as `phonerush_app` through `dc_exec_psql`, abandoned after 30 s) | passwords never printed; remedy for a stale volume is `reset.sh --yes` |
| `start.sh` | 248 | parse flags, validate ranges, `require_java21`, refuse a running instance of the same kind and a port in use, `db-up.sh`, `ensure_jar`, generate or reuse the admin token (`openssl rand -hex 24` or `od`), build JVM options, print the `effective ...` lines, start the JVM in a subshell with the environment, write pid, port and mode files, `wait_ready 90`; on failure print the last 25 log lines and call `stop.sh --only KIND` | token and password only in the JVM's environment; JFR event `jdk.InitialEnvironmentVariable` disabled for `--jfr`; flags and effective values in [07-CONFIGURATION.md](07-CONFIGURATION.md) |
| `stop.sh` | 89 | `stop_one` per kind: no pid file or stale pid just clears files; a pid whose command line is not `phonerush.jar` is never signalled; SIGTERM, wait up to 25 s, then SIGKILL; `--with-db` also `docker compose stop` (data kept) | no `pkill`, no `killall`, no prune |
| `health.sh` | 42 | prints `kind`, `base_url`, `database_container`, `GET /actuator/health`, `health=UP|DOWN`, a product read, an inventory read, `/admin/stats` when a token file exists, and `HEALTHY` | exit 1 when not healthy |
| `seed.sh` | 44 | `--stock N` (0..1000), `--baseline`, `--port N`; checks the app answers; `admin_call POST .../admin/fixture/reset?stock=N&confirm=RESET-PHONERUSH`; verifies the echoed stock; prints `seed_instance`, `seed_url`, `seed_stock` and the body | token via stdin config |
| `test.sh` | 35 | `require_java21`, `db-up.sh`, unset EVERY `PHONERUSH_*`, `SERVER_*` and `SPRING_*` variable, export the fixed `PHONERUSH_TEST_JDBC_URL` and `PHONERUSH_DB_PASSWORD`, run `mvn test` through `_mvn.sh`, tee to `.run/results/test-*.txt`, print the Surefire summary and `maven_exit_status` | exit status is Maven's |
| `run-scenario.sh` | 65 | `list` (id and the `# Title` header), one id (validated `S02-01..S02-10`), or `all` (each scenario, then `stop.sh`, and a PASS/FAIL table) | one scenario at a time |
| `load.sh` | 38 | optional `--name`, optional `--`, validates, `run_load` piped through `tee` into `.run/results/load-<name>-*.txt`, prints `load_result_file=` | loopback only (the tool enforces it) |
| `db.sh` | 156 | subcommands `psql [--schema S] [-- args]`, `activity`, `invariants [SCHEMA]`, `plan [SCHEMA]`, `locks`; schema whitelisted (`phonerush`, `baseline`, `phonerush_test`); `invariants` prints `schema inv_stock_ok total available reserved confirmed reservations_active oversold`; `plan` runs three `EXPLAIN (ANALYZE, BUFFERS)` statements each inside `BEGIN ... ROLLBACK` | no password on any command line; needs the `pg_monitor` grant |
| `thread-dump.sh` | 82 | `jcmd PID Thread.print` into `.run/dumps/threads-<stamp>.txt`; `--json` adds `Thread.dump_to_file -format=json` (only for the recorded pid); counts BLOCKED, RUNNABLE, WAITING | a pid must be a recorded `phonerush.jar` process unless `--any-pid` (item 23, OPEN) |
| `jfr.sh` | 99 | `start FILE`, `dump FILE`, `pinned FILE`, `summary FILE`; FILE must be `.run/...jfr`; `pinned` parses `jfr print --stack-depth 64 --events jdk.VirtualThreadPinned` with awk into the top ten three-frame signatures | recordings may contain the environment (see 07 section 11) |
| `reset.sh` | 51 | DESTRUCTIVE and opt-in: without `--yes` it prints the header and exits 1; refuses a symlinked `.run`; `stop.sh --with-db`; `dc down -v` (container, network, volume); if that FAILS it aborts WITHOUT deleting `.run` (item 13); resolves `.run` with `pwd -P`, requires it to equal `<project>/.run`, then `rm -rf` | never prunes; never touches another project |
| `reset.sh.x` | 51 | a duplicate of `reset.sh` whose only difference is the `sed` range of the usage message; not executable by name, not referenced by anything | stray file (O-33) |

---

## 10. Scenarios

All ten scenarios have the same skeleton: a header comment block (ID, title, business impact, prerequisites, commands, key to change,
predicted outcome, diagnostic hypotheses, fix, rollback, cleanup, production adaptation), `set -euo pipefail`, `cd` to the project,
source `lib.sh`, a `{ ... } 2>&1 | tee "$OUT" || status=$?` group whose cleanup trap lives inside the group (items 12 and 22), an
`== Assertions ==` block ending with `finish_assertions`. They are documented in depth in [09-SCENARIOS.md](09-SCENARIOS.md); the
table gives what each script really does. "Assert sites" is a static count of `assert_*` lines (a site inside `run_phase` runs once
per phase).

| ID | Starts | Steps | Assert sites | Reports only (never fails) |
|---|---|---|---|---|
| S02-01 | `start.sh --checkout-max-wait-ms 5000` | warm-up (S900), reset to 3, ten cart PUTs (stock must stay 3), `FlashSaleClient --shoppers 10 --stock-check --key-mode unique`, `db.sh invariants`, one late reserve by S010 | 18 | none |
| S02-02 | the same | part A sequential duplicate; B key reuse by S002 (422); C six concurrent curls with one key (background files in `.run/results/`); D reset then `FlashSaleClient --shoppers 5 --key-mode same` | 22 | the count of 409 among the six |
| S02-03 | normal instance and `start.sh --baseline --gap-ms 50` (port 20203, schema `baseline`) | warm-up both, `FlashSaleClient` against each, invariants of each schema, atomic schema unaffected by the baseline | 14 | `baseline_race_observed` (probabilistic, item 25) |
| S02-04 | `start.sh --ttl-seconds 6 --no-worker` | A two reservations, confirm one, early sweep (0); B sleep past TTL, sweep (1), late confirm (409), second sweep (0); C five reservations, staggered confirms 5.0 to 6.6 s against a sweeper calling `/admin/expire` every 0.1 s | 23 | `race_boundary_mixed` (timing dependent) |
| S02-05 | `start.sh --lab --pool 2`, then again with `--vthreads` | `LittleLaw`, `load.sh` 50 users on `/lab/hold?ms=200`, DB sessions sampled, one checkout during the load, `/admin/stats`, invariants | 13 per phase | `predicted_vt_adds_no_database_capacity` |
| S02-06 | `start.sh --lab --unbounded --pool N` for N in 2, 5, 10 | `LittleLaw`, 50 users on `/lab/hold?ms=200`, DB sampling | 8 per pool | direction of throughput versus pool |
| S02-07 | `start.sh --lab --pool 10` and `... --unbounded` | 100 users on `/lab/hold?ms=200`, a checkout and two `/admin/stats` reads during the load, recovery read, invariants | 13 per phase | tail-latency comparison; bounded phase asserts the checkout succeeds (201) |
| S02-08 | `start.sh --lab --pool 2` | 8 users on `/lab/hold?ms=1500`, six probe reads and a checkout during the load, `db.sh activity` samples and `db.sh locks`, recovery polling, post-recovery checkout | 16 | none; saturation IS asserted (item 10) |
| S02-09 | `start.sh --lab --vthreads --carriers 2 --unbounded --jfr .run/s0209.jfr --trace-pinned` | warm-up, 20 requests on `/lab/nopin?ms=300`, 20 on `/lab/pin?ms=300`, evidence load, `thread-dump.sh --json`, `jfr.sh dump`, `jfr.sh pinned` | 14 | timings and the pinned-event count (item 21, OPEN) |
| S02-10 | `start.sh --lab` | `/lab/context` (request id on five threads), `/lab/slow?ms=3000&deadlineMs=300` (504 and no `pg_sleep` session left), `curl --max-time 1 /lab/slow?ms=3000` (client gives up; exit status 28), `db.sh activity` | 14 | "still active after the disconnect" is a soft check |

---

## 11. Tests

### 11.1 How the suite is built

- 118 `@Test` methods in 14 classes (recounted from the sources: the figure matches the brief). No `@ParameterizedTest`, `@Disabled`
  or `@Nested`.
- Every Spring test runs against the REAL PostgreSQL schema `phonerush_test` (ADR-002, ADR-012). All classes share the same
  tables, so they MUST run sequentially (the Surefire default; do not enable parallel execution).
- `AbstractPhoneRushTest` carries one `@SpringBootTest(webEnvironment = RANDOM_PORT, properties = {token "test-token-not-a-secret",
  worker off, lab off, checkout max-wait 5000 ms})` plus `@Import(TestClockConfig)`. Subclasses that do not declare their own
  annotation share ONE cached context and one pool of 10. Classes that need other properties declare their own `@SpringBootTest` and
  `@DirtiesContext(AFTER_CLASS)` so at most two pools exist at once.
- `@BeforeAll` calls `DbTestSupport.requireDatabase()` (an unreachable database or a missing `PHONERUSH_DB_PASSWORD` throws an
  `AssertionError`: tests FAIL loudly, never skip). `@BeforeEach` resets the clock to 2031-01-01T00:00:00Z, calls
  `fixture.reset(3)` and creates the `HttpSupport`.
- Determinism: latches and `CyclicBarrier`s (`Concurrent.runTogether`), bounded polls (`Waits.until`, 20 ms step), the mutable clock;
  no fixed sleeps except tiny polling steps. No JSON library: substring and regex checks.
- Never executed: all counts and claims below are reading of the source (item 30).

### 11.2 Support classes (`src/test/java/com/senior/phonerush/support`)

| Class | Role |
|---|---|
| `AbstractPhoneRushTest` | shared base, autowired repositories and services, helpers `shopper(n)`, `putCart`, `fillCarts`, `stock()`, `countEvents(reason)` |
| `Concurrent` | `runTogether(List<Callable<T>>)`: one thread per task, a ready latch and a go latch, 60 s limits, returns `Outcome(value, error)` with `apiCode()` and `apiStatus()` |
| `DbTestSupport` | URL from `PHONERUSH_TEST_JDBC_URL` (default the Compose database, schema `phonerush_test`), user `phonerush_app`, password only from `PHONERUSH_DB_PASSWORD`; `requireDatabase()` opens one connection with 5 s limits and remembers success; messages never contain the password or the URL query |
| `HttpSupport` | blocking `java.net.http` client, HTTP/1.1, loopback, 30 s default timeout, `get/put/post/send`, `Response(status, body, headers)` with `header(name)` and `bodyContains` |
| `JsonText` | `intField`, `intFieldInSection`, `stringField` regex readers for flat JSON |
| `MutableClock` | `Clock` over an `AtomicReference<Instant>`: `setInstant`, `advance`; always UTC |
| `TestClockConfig` | `@TestConfiguration` with `@Primary MutableClock` bean starting at `2031-01-01T00:00:00Z` |
| `Waits` | `until(limit, condition, failure)` and `await(latch)` (15 s) |

### 11.3 What every test asserts

**`SchemaConstraintsTest`** (11): the database itself refuses impossible states.

| Test | Asserts |
|---|---|
| `negativeStockIsRejectedByTheCheckConstraint` | `available = -1` and `total = -1` updates raise a plain constraint violation (not a duplicate key); stock unchanged, reconciled, available 3 |
| `availableAboveTotalIsRejected` | `available = total + 1` rejected; available stays 3 |
| `cartQuantityZeroIsRejected` | cart qty 0 rejected; no cart line stored |
| `cartQuantityThreeIsRejectedButOneAndTwoAreAccepted` | qty 3 rejected; 1 and 2 accepted and read back |
| `duplicateIdempotencyKeyIsRejectedAsDuplicateKey` | second insert with the same key throws `DuplicateKeyException`; one row |
| `secondActiveReservationForTheSameShopperAndSkuIsRejectedByThePartialIndex` | same shopper and SKU with a new key and RESERVED throws `DuplicateKeyException` |
| `aConfirmedReservationAlsoBlocksANewActiveOne` | a CONFIRMED row blocks a new RESERVED one; another shopper is fine (2 rows) |
| `anExpiredReservationDoesNotBlockANewReservedOne` | two EXPIRED rows plus one RESERVED for the same shopper all insert (3 rows) |
| `reservationForAnUnknownSkuIsRejectedByTheForeignKey` | reservation and cart line for `NO-SUCH-SKU` rejected; zero reservations |
| `stockEventReasonMustBeOneOfTheFourKnownValues` | reason `BOGUS` rejected; the four valid reasons insert (count + 4) |
| `reservationStatusQuantityAndProductPriceAreChecked` | status `BOGUS`, qty 0 and price 0 each rejected; no reservation stored |

**`AtomicCheckoutTest`** (14, `@Timeout(120)`): the strategy and services called directly from threads released by a latch.

| Test | Asserts |
|---|---|
| `tenShoppersAndStockThreeGiveExactlyThreeReservationsAndSevenOutOfStock` | 3 new reservations, 7 `out_of_stock` (409), 10 outcomes |
| `afterTheRushStockReconcilesAndStockEventsSumToMinusThree` | available 0, reserved 3, confirmed 0, total 3, reconciled; event net -3; three RESERVE events |
| `theThreeWinnersAreThreeDifferentShoppersEachHoldingOneReservedRow` | 3 distinct winners, all RESERVED, 3 rows |
| `sameKeyReplayedSequentiallyReturnsTheOriginalAndDecrementsOnce` | first not replayed, second replayed, same id; available 2; one row; one event; reconciled |
| `sameKeySubmittedBySixThreadsOfTheSameShopperCreatesOneReservationAndFiveReplays` | all six succeed; one new, five replays; one id; available 2; net -1; one RESERVE event |
| `sameKeyFromADifferentShopperIsRejectedWith422AndDoesNotChangeStock` | 422 `idempotency_key_reused`; available 2; one row |
| `sameKeyFromTwoShoppersAtTheSameTimeLetsOneWinAndGivesTheOther422` | exactly one success and one 422; available 2; one row |
| `secondReserveByTheSameShopperWithANewKeyGives409AlreadyReservedAndStockIsUnchanged` | 409 `already_reserved`; the rollback returned the unit (available 2, one event, net -1) |
| `anEmptyCartGives404CartEmptyAndTouchesNothing` | 404 `cart_empty`; stock 3; no rows or events |
| `aCartLineOfTwoWhenOnlyOneUnitExistsGivesOutOfStockAndStockStaysOne` | 409 `out_of_stock`; available and total 1; reconciled; no row |
| `tenShoppersWithQuantityTwoCartsShareStockThreeAsOneReservationOfTwoUnits` | 1 reservation, 9 `out_of_stock`; available 1, reserved 2; net -2 |
| `stockResetToZeroGivesOutOfStockToEveryone` | all 10 `out_of_stock`; total and available 0; reconciled |
| `invalidStockValuesAreRejectedByTheFixtureResetWith400` | -1, 1001, `Integer.MAX_VALUE`, `Integer.MIN_VALUE` give 400 `invalid_request`; total stays 3 |
| `stockBoundariesZeroAndOneThousandAreAccepted` | 1000 and 0 accepted; reconciled |

**`UnsafeCheckoutTest`** (6, `@Timeout(120)`): the baseline built by hand with a 150 ms gap, interleavings forced by barriers in
thin repository subclasses (`AllHaveReadInventory`, `GatedInventory`, `GatedReservations`).

| Test | Asserts |
|---|---|
| `theBaselineOversellsMoreReservationsThanStockAndBreaksReconciliation` | more than 3, exactly 10 reservations; not reconciled; reserved 10 of total 3 |
| `theCheckConstraintsDidNotStopTheOversell` | all ten outcomes succeed; `0 <= available <= total` still holds; INV-STOCK broken; reserved above total |
| `theBaselineLosesUpdatesAndTheAuditTrailDisagreesWithTheStockRow` | available 2 (nine decrements lost); event net -10; ten `UNSAFE_RESERVE` events |
| `withoutConcurrencyTheBaselineLooksCorrectSoTheFlawIsARace` | sequentially three succeed, the fourth `out_of_stock`, available 0, reconciled |
| `aDuplicateKeyDecrementsTheStockTwiceInTheBaselineButOnlyOnceInTheAtomicStrategy` | forced order: both callers succeed (second is a replay), one row, available 1 (two units gone for one reservation), not reconciled, net -1 |
| `theAtomicStrategyLeavesTwoUnitsWhenTheSameKeyArrivesTwiceAtOnce` | both succeed, one replay, one row, available 2, reconciled, net -1 |

**`ExpiryTest`** (10, `@Timeout(120)`): controllable clock, worker off, sweeps are explicit calls.

| Test | Asserts |
|---|---|
| `afterTheTtlOneSweepReleasesExactlyOneUnitAndRecordsAnExpireEvent` | sweep returns 1; EXPIRED; available 3, reserved 0, reconciled; one EXPIRE and one RESERVE event; net 0 |
| `aSecondSweepReleasesNothingSoNothingIsRestoredTwice` | 1 then 0; available 3; one EXPIRE event |
| `aReservationBeforeItsDeadlineIsNotExpired` | clock TTL minus 1 s: sweep 0; RESERVED; available 2; no EXPIRE |
| `confirmAfterTheSweepGives409ReservationExpired` | 409 `reservation_expired`; EXPIRED; available 3 |
| `confirmAfterTheDeadlineButBeforeAnySweepAlsoGives409AndALaterSweepStillRestoresExactlyOneUnit` | confirm 409; state still RESERVED; sweep 1 then 0; available 3; reconciled |
| `confirmBeforeTheDeadlineSucceedsAndALaterSweepDoesNotReleaseIt` | CONFIRMED, not replayed, `paymentRef` starts `SIM-`; later sweep 0; available 2, confirmed 1; no EXPIRE |
| `anExpiredReservationFreesTheShopperToReserveAgain` | after expiry the same shopper reserves with a new key; available 2 |
| `confirmAndExpiryReleasedTogetherAtExactlyTheDeadlineAlwaysEndExpired` | 20 rounds, both calls released together at `expires_at`: always EXPIRED, confirm 409, sweep returns 1, available 3, reconciled |
| `confirmAndExpiryReleasedTogetherJustBeforeTheDeadlineAlwaysEndConfirmed` | 20 rounds at `expires_at` minus 1 ms: confirm succeeds, sweep returns 0, CONFIRMED, available 2 |
| `twoConcurrentSweepersOverThreeDueReservationsReleaseEachExactlyOnce` | the two sweep counts add up to 3; available 3; reserved 0; reconciled; three EXPIRE events |

**`PhoneRushApiTest`** (23, `@Timeout(120)`): HTTP end to end on a random loopback port, lab off. A `@BeforeEach` warm-up reserves for
`S999` and expects 404 `cart_empty`.

| Test | Asserts |
|---|---|
| `tenShoppersFillCartsThenExactlyThreeReservationsSucceedAndSevenAreOutOfStock` | ten cart PUTs 200; ten concurrent reserves: 3 are 201, 7 are 409 `out_of_stock` |
| `afterTheFlashSaleTheInventoryShowsZeroAvailableAndIsReconciled` | inventory `available:0`, `reconciled:true`, `total:3`, `reserved:3`, `confirmed:0` |
| `aReservationResponseCarriesIdStatusAndExpiryFromTheInjectedClock` | 201; UUID id; status RESERVED; shopper, sku, qty 1; `replayed:false`; `expiresAt` is `2031-01-01T00:02:00Z` |
| `replayingTheSameKeyReturns200WithReplayedTrueAndTheSameReservation` | 201 then 200 with `replayed:true`; same id; available 2 |
| `theSameKeyForAnotherShopperGives422IdempotencyKeyReused` | 422 with the code; available 2 |
| `aSecondReservationWithANewKeyGives409AlreadyReserved` | 409 `already_reserved`; available 2 |
| `aMissingIdempotencyKeyGives400` | 400 `invalid_request`; available 3 |
| `malformedIdempotencyKeysGive400` | `short`, dots, spaces, 65 characters, semicolon give 400; a 64-character key gives 201 |
| `anUnknownShopperWithoutACartGets404CartEmpty` | 404 `cart_empty` |
| `badShopperIdsGive400OnCartAndCheckoutPaths` | encoded space and 33 characters give 400 on reserve, cart PUT, cart GET |
| `cartQuantityZeroThreeOrMissingGives400AndAValidCartLineIsReadBack` | qty 0, 3, missing, -1 and a string give 400; empty cart shows `"lines":[]`; qty 2 stored and read back with shopper and sku |
| `addingToACartForAnUnknownSkuGives404UnknownSku` | 404 `unknown_sku` |
| `theProductEndpointReturnsThePriceAndCurrency` | sku, name "PhoneRush X1", `priceMinor:4999900`, INR, available 3; unknown SKU 404 |
| `holdMsWithoutLabModeGives400LabOnly` | `holdMs=100` gives 400 `lab_only`; `holdMs=0` gives 200 |
| `confirmingWithSimulatedOkGives200ConfirmedAndAReplayIsMarkedReplayed` | CONFIRMED, `replayed:false`, `paymentRef` starts `SIM-`; second confirm 200 `replayed:true`; inventory confirmed 1, reconciled |
| `aDeclinedPaymentGives402AndLeavesTheReservationUnchanged` | 402 `payment_declined`; reservation still RESERVED; available 2, reserved 1 |
| `confirmWithAnUnknownMethodOrNoMethodGives400` | `BITCOIN` and `{}` give 400; still RESERVED |
| `confirmingARandomUuidGives404AndANonUuidGives400` | 404 `reservation_not_found`; 400 for `not-a-uuid` |
| `aReservationCanBeReadByIdAndAnUnknownIdGives404` | 200 with id and RESERVED; unknown id 404; malformed 400 |
| `aValidRequestIdIsEchoedAndAnInvalidOneIsReplacedByAGeneratedUuid` | valid id echoed in `X-Request-Id`; log-forging or 65-character ids replaced by a UUID; none sent gives a UUID |
| `anInvalidDeadlineHeaderGives400AndAValidOneIsAccepted` | `abc`, 0, 99999, -1, 30001 give 400; 5000 and 30000 give 200 |
| `anUnknownPathAndAWrongMethodUseTheApiErrorBodyShape` | 404 and 405 bodies contain `status`, `error`, `message` |
| `errorBodiesNeverContainExceptionNamesPackagesOrSql` | 17 error responses are 4xx or 5xx but never 500, contain `"error"`, and none contains `Exception`, `org.`, `SQL` or `com.senior` |

**`AdminApiTest`** (8, `@Timeout(120)`): token `test-token-not-a-secret` (fake).

| Test | Asserts |
|---|---|
| `aWrongTokenGives401AndAMissingTokenGives401` | stats, expire and reset refuse wrong or missing tokens with 401 `unauthorized`; nothing changed |
| `theCorrectTokenGives200` | stats and expire give 200 |
| `resetWithoutTheConfirmationValueGives400AndChangesNothing` | missing, `yes`, wrong-case or absent `confirm` give 400; total 3; the cart line survives |
| `resetWithConfirmAndStockFiveSetsTotalAndAvailableAndEmptiesReservationsAndCarts` | 200 with sku, stock 5, shoppers 10; inventory total and available 5, reconciled; no reservations or carts; exactly one stock event, the RESET marker |
| `stockAboveOneThousandOrNegativeOrNotANumberGives400` | 1001, -1, 999999999999, `abc` give 400; 1000 and 0 give 200 |
| `expireReturnsTheNumberOfReleasedReservationsUsingTheInjectedClock` | `{"expired":0}`; two reservations; not yet 0; clock +121 s gives 2; available 3; again 0 |
| `statsListTheAdmissionLanesThePoolAndTheExpiryCounters` | JSON has `admission`, `checkout`, `read`, `pool`, `virtualThreads:false`, `expiry`, `workerEnabled:false`; pool max 10; lane `maxConcurrent` 4 and read `maxQueue` 8; mode `bounded` |
| `theTokenIsNeverEchoedInAnyResponseBodyOrHeader` | eight responses contain neither the valid nor the wrong token in body or headers |

**`AdminDisabledApiTest`** (3, own context with empty token, `@DirtiesContext`).

| Test | Asserts |
|---|---|
| `statsGives503AdminDisabledWithoutAToken` | 503 `admin_disabled` |
| `everyAdminEndpointStaysClosedEvenWhenATokenIsPresented` | stats, expire, reset all 503 `admin_disabled`; the presented token is not echoed; total still 3 |
| `publicEndpointsStillWorkWhileAdminIsDisabled` | product and inventory give 200 |

**`PoolExhaustionTest`** (3; own context: lab on, pool 2, minimum idle 2, connection timeout 300 ms, read lane 8 permits).

| Test | Asserts |
|---|---|
| `aThirdReadGets503DbBusyWithinAboutTheConnectionTimeoutWhileTwoHoldsPinTheWholePool` | with two 1500 ms holds showing `pool.active == 2`, a product read is 503 `db_busy`, `Retry-After: 1`, no `Exception` text, in under 2500 ms; the holds finish 200 |
| `afterTheHoldsFinishTheProductReadSucceedsAgainAndThePoolIsIdle` | read 200 with the price; `pool.active` returns to 0; pool max 2 |
| `aReserveWhileThePoolIsExhaustedGets503DbBusyLeavesStockUntouchedAndWorksAfterwards` | reserve during exhaustion 503 `db_busy`; available 3 and no rows; the same key afterwards gives 201 and available 2 |

**`ReadLaneSheddingTest`** (3; own context: lab on, read lane 1 permit, queue 0, wait 500 ms).

| Test | Asserts |
|---|---|
| `aReadWhileTheReadLaneIsFullIsShedWith503AdmissionRejectedAndRetryAfter` | while `/lab/hold` shows `read.inflight == 1`, a product read gets 503 `admission_rejected` with `Retry-After: 1`; the hold finishes 200 |
| `theCheckoutLaneStillServesAReserveWhileTheReadLaneIsSaturated` | inventory read shed with 503; a reserve at the same time gets 201 RESERVED |
| `afterTheHoldEndsReadsWorkAgainAndTheStatsCountedTheShedRequest` | read 200 again; `read.rejectedQueueFull >= 1`; `read.inflight == 0`; `checkout.rejectedQueueFull == 0` |

**`DeadlineCancellationTest`** (5; own context, lab on).

| Test | Asserts |
|---|---|
| `aStatementWithAShortDeadlineIsCancelledAndAnswered504QuicklyInsteadOfRunningFor3Seconds` | `/lab/slow?ms=3000&deadlineMs=300` gives 504 `deadline_exceeded`, no `Exception` text, in under 2500 ms |
| `afterTheCancellationTheConnectionIsBackInThePoolAndReadsWork` | a product read is 200 and `pool.active` returns to 0 |
| `moreCancellationsThanThePoolSizeNeverLeakAConnection` | pool max + 2 cancelled calls all 504; product and inventory reads 200; `pool.active` returns to 0 |
| `aStatementThatFinishesBeforeItsDeadlineSucceeds` | `ms=100&deadlineMs=2000` gives 200 with `sleptMs:100`; without a deadline `deadlineMs:0` |
| `outOfRangeSlowParametersGive400` | `ms=0`, `ms=5001`, `deadlineMs=-1`, `deadlineMs=5001` give 400 |

**`SecureDefaultsTest`** (9; shared context, lab off).

| Test | Asserts |
|---|---|
| `labEndpointsDoNotExistWhenLabModeIsOff` | the five `/lab/*` paths give 404; no `LabController` bean |
| `healthIsExposedAndReportsUp` | `/actuator/health` 200 with `"status":"UP"` |
| `metricsAreExposed` | `/actuator/metrics` 200 with `names` |
| `sensitiveActuatorEndpointsAreNotExposed` | `env`, `beans`, `heapdump`, `threaddump`, `mappings`, `configprops`, `loggers`, `shutdown` give 404 |
| `theServerIsBoundToTheLoopbackAddress` | the property `server.address` is `127.0.0.1` (the resolved property, not the listening socket) |
| `unboundedAdmissionIsRefusedWithoutLabModeButAcceptedWithIt` | `unbounded` and `UNBOUNDED` without lab throw `IllegalStateException` naming `phonerush.lab.enabled=true`; accepted with lab; bounded lane reports 4 permits |
| `theUnsafeCheckoutIsRefusedWithoutLabModeButAcceptedWithIt` | the same for `unsafe`; instance types `UnsafeCheckoutStrategy` and `AtomicCheckoutStrategy` |
| `unknownModesAndAnInvalidTtlAreRefused` | `bogus` reservation mode ("atomic or unsafe"), `bogus` admission mode ("bounded or unbounded") and TTL 0 ("ttl-seconds") throw |
| `theRunningApplicationUsesTheAtomicStrategyByDefault` | the autowired `CheckoutStrategy` is `AtomicCheckoutStrategy` |

**`LabEndpointsTest`** (5; own context, lab on, platform threads).

| Test | Asserts |
|---|---|
| `contextEndpointShowsTheRequestIdSurvivingOnlyOnThreadsThatUsedWrap` | request and wrapped threads show `ctx-test-12345`; naive platform and naive virtual show `none`; header echoed |
| `contextEndpointUsesTheGeneratedIdWhenNoneIsSent` | generated UUID on the request thread and both wrapped threads; `none` on both naive threads; header equals the id |
| `pinAndNopinReturnTheirVariantNamesAndAVirtualThreadFlag` | variants `synchronized` and `reentrantlock`, `ms:20`, `virtualThread:false` (platform default) |
| `msOutOfRangeOrNotANumberGives400` | `ms` 0, 5001, -1, `abc`, missing give 400; the range error code is `invalid_request` |
| `holdAndTheProductHoldKnobWorkInLabModeAndAreRangeChecked` | `/lab/hold?ms=50` 200 `heldMs:50`; `holdMs=50` product 200; -1 and 5001 give 400 |

**`AdmissionGateTest`** (10; no Spring, no database).

| Test | Asserts |
|---|---|
| `maxConcurrencyIsNeverExceededUnderSixteenThreads` | 3 permits, queue 100: with 16 threads exactly 3 run and 13 wait; maximum observed 3; admitted 16; no rejection; counters return to 0 |
| `aFullWaitingRoomGivesAdmissionRejected503WithRetryAfterOne` | permit held, queue 1 occupied: next call 503 `admission_rejected`, retry-after 1, `rejectedQueueFull` 1; the waiter then succeeds |
| `waitingLongerThanTheMaxWaitGivesAdmissionRejected` | wait 50 ms: 503; `rejectedWaitTimeout` 1 |
| `anAlreadySpentDeadlineGives504DeadlineExceededAndTheWorkNeverRuns` | remaining 0 and -5 give 504 `deadline_exceeded`; the work did not run; admitted 0 |
| `aRemainingDeadlineSmallerThanTheMaxWaitCapsTheWait` | max wait 30 s but remaining 60 ms: rejected quickly (under 10 s guard); timeout counter 1 |
| `thePermitIsReleasedWhenTheWorkThrows` | work throws `IllegalStateException`; the next call on a 1-permit gate succeeds; inflight 0; admitted 2 |
| `unboundedModeAdmitsMoreThanMaxConcurrentAtTheSameTime` | unbounded with `maxConcurrent` 2: six inside at once; mode `unbounded`; no rejection |
| `statsCountersAreConsistentAfterTimeoutsAndAdmissions` | two wait timeouts, two admissions; every counter and the `Stats` fields as expected (`peakWaiting` 1) |
| `anUncontendedCallReturnsTheWorkResultWithoutQueueing` | result returned; `peakWaiting` 0; admitted 1 |
| `invalidConstructorArgumentsAreRejected` | `maxConcurrent` 0 or -1, `maxQueue` -1, `maxWaitMs` -1 throw `IllegalArgumentException`; (1, 0, 0) is valid |

**`RequestContextTest`** (8; no Spring).

| Test | Asserts |
|---|---|
| `wrapPropagatesTheRequestIdToAnotherThread` | the wrapped task sees the caller's id |
| `anUnwrappedTaskOnAnotherThreadSeesNone` | the plain task sees `none`; the caller still has its id |
| `wrapSupplierReturnsTheValueComputedUnderTheCapturedContext` | the wrapped supplier returns the id, the naive one `none` |
| `wrapRestoresTheContextThatWasBoundOnTheRunningThread` | inside the wrapped task the captured id is visible; afterwards the worker's own binding is restored; the caller's binding is untouched |
| `aTinyDeadlineEventuallyMakesRequireTimeThrow504` | a 20 ms deadline makes `requireTime` throw 504 `deadline_exceeded` within a 2 s guard; `remainingMs` is 0 |
| `remainingMsIsBoundedByTheDeadlineAndDecreasesNeverBelowZero` | 0 < remaining <= 5000 and never grows |
| `aContextWithoutADeadlineHasUnlimitedTime` | `Long.MAX_VALUE` for deadline 0 and -3; `requireTime` never throws |
| `clearingLeavesNoContextBehind` | after `clear`: no context, id `none`, unlimited time |

Pending tests (not written, item 30): a non-lab statement timeout mapped from SQLSTATE 57014, deadlock mapping to 503, the expiry
worker's scheduling, a JSON body size cap, a concurrent admin reset against live traffic, and the connection count when several
contexts are open.

---

## 12. Design decisions

| Decision | Choice | Rejected alternative | ADR | Consequence |
|---|---|---|---|---|
| Language and framework | Java 21, Spring Boot 4.0.0, Spring MVC | WebFlux, Java 17 | [ADR-001](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md) | virtual threads are a switch; Boot 4 details UNVERIFIED |
| Database in tests and labs | real PostgreSQL 16 | H2 or another in-memory database | [ADR-002](adr/ADR-002-real-postgresql-not-h2.md) | locking, constraints, SQLSTATEs and `pg_stat_activity` are the real ones; the tests need Docker |
| Stock decrement | atomic conditional UPDATE | read-modify-write, `FOR UPDATE`, optimistic version, SERIALIZABLE | [ADR-003](adr/ADR-003-atomic-conditional-update.md) | correct under READ COMMITTED; hot-row ceiling |
| Retry safety | idempotency key with a unique constraint | check-then-insert, a separate key table | [ADR-004](adr/ADR-004-idempotency-key-with-unique-constraint.md) | replay for the same shopper, 422 otherwise; an EXPIRED replay is returned as such (item 24) |
| When stock is held | cart does not reserve, checkout does | reserving at add-to-cart | [ADR-005](adr/ADR-005-cart-does-not-reserve-checkout-does.md) | all ten carts succeed; holds are short |
| Expiry | guarded UPDATEs with an injected clock | `now()` in SQL, an unguarded sweep | [ADR-006](adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md) | exact boundary tests; clock skew across replicas (item 27) |
| Data access | `JdbcClient` with explicit SQL | JPA/Hibernate | [ADR-007](adr/ADR-007-jdbcclient-and-explicit-sql.md) | every statement visible and reviewable; overload pitfalls (item 1) |
| Pool | fixed-size Hikari pool, 1000 ms connection timeout, 2 s query timeout | large pool, long timeouts | [ADR-008](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md) | `db_busy` is fast and retryable |
| Threads | platform threads by default, `--vthreads` switch | virtual threads always | [ADR-009](adr/ADR-009-platform-threads-default-virtual-threads-switch.md) | the lab can compare; pinning is visible |
| Overload | bounded admission lanes (bulkhead) | unbounded queues | [ADR-010](adr/ADR-010-bounded-admission-lanes.md) | fast 503 with `Retry-After`; checkout lane separate from reads |
| Time budget | `X-Deadline-Ms`, `RequestContext`, server-side statement timeouts | none, or client timeouts only | [ADR-011](adr/ADR-011-deadlines-and-cancellation.md) | deadlines checked between steps; disconnect still does not cancel |
| Test infrastructure | Compose PostgreSQL, tests against it | Testcontainers | [ADR-012](adr/ADR-012-compose-postgresql-with-tests-against-it.md) | one database for scenarios and tests; no Docker API from the JVM |
| Exposure | loopback binding, token admin, lab endpoints behind a flag | open endpoints | [ADR-013](adr/ADR-013-loopback-token-admin-lab-endpoints.md) | secure defaults; lab endpoints have no token (item 17) |
| Credentials | per-run random database passwords through the environment | fixed passwords in files | [ADR-014](adr/ADR-014-per-run-random-database-passwords.md) | `docker inspect` can read them locally; never on a command line |
| Payment | simulated, outside the transaction | inside the transaction | [ADR-015](adr/ADR-015-payment-simulated-outside-the-transaction.md) | short holds; confirm is three statements |
| Schema | `schema.sql` at start-up, idempotent | Flyway | [ADR-016](adr/ADR-016-schema-sql-initialisation-vs-flyway.md) | no version history (lab shortcut) |
| Error contract | one `ApiError` body, stable codes, no internals | framework default error pages | (this document, section 8) | clients and scripts parse one shape |
| Identifier validation | strict regexes before any use | trusting path variables | (this document, 4.7) | no SQL or log injection through ids |

---

## 13. Review observations

Found by reading; none was reproduced by running (nothing was run). Status FIXED means the CURRENT sources contain the fix (re-read
for this document); it is static and NOT compiled or run, so it needs the check on the Mac. OPEN means still true of the current
code. The "17 section 8 item" column is the number in the master list of [17-VERIFICATION.md](17-VERIFICATION.md) section 8
(reproduced from the generation brief, section 9); O-numbers are local to this document. O-01 .. O-32 map one to one to items 1 ..
32; O-33 .. O-40 were found while writing this document: O-33 is item 37, O-36 is item 51 and O-34, O-35 and O-37 .. O-40 are summarised in item 52 of the master list.
Severity: High (wrong results or security), Medium (a scenario or script likely fails or misleads), Low, Info.

| ID | Sev. | Status | 17 section 8 item | Where | Observation | Fix or action |
|---|---|---|---|---|---|---|
| O-01 | Medium | FIXED (static; check C-01 pending) | 1 | all repositories | `JdbcClient.param("name", <int>)` binds to the positional `param(Object, int sqlType)` overload and mixes named and positional parameters | every `int` argument is boxed with `Integer.valueOf` (present in `CartRepository`, `FixtureRepository`, `InventoryRepository`, `ReservationRepository`, `StockEventRepository`) |
| O-02 | Medium | FIXED (static) | 2 | `AtomicCheckoutStrategy.doReserve` | a concurrent retry with the same key arriving when the last unit was just taken answered 409 instead of replaying | after a failed decrement the key is re-read and replayed if found |
| O-03 | Medium | FIXED (static; C-07, C-12 pending) | 3 | `ProductService`, `LabController` | a transaction timeout overrides `query-timeout`; a 2 s cap would have cut `holdMs` | read-only transaction timeout is 10 s; comments corrected |
| O-04 | Low | FIXED (static) | 4 | `ApiExceptionHandler.handleExceptionInternal` | malformed JSON gave `request_error` | any framework 400 now gives `invalid_request` |
| O-05 | Low | FIXED (static) | 5 | `ReservationController.get` | bypassed admission and deadline checks | now `requireTime` plus the read lane |
| O-06 | Medium | FIXED (static) | 6 | `StrategyConfig` | `expiry.batch` and `interval-ms` unvalidated (`LIMIT 0`, hot loop) | validated at start-up (`batch >= 1`, `interval-ms >= 50`) |
| O-07 | Medium | FIXED (static; C-12 pending) | 7 | `ApiExceptionHandler` | SQLSTATE 57014 might not be translated; lock failures became 500 | cause-chain check gives 504; `PessimisticLockingFailureException` gives 503 `db_busy` |
| O-08 | Low | FIXED (static) | 8 | `lib.sh` `is_stale`, `ensure_jar` | staleness compared tests and never marked the build current, so Maven re-ran on every tool call | restricted to `src/main` and `pom.xml`, artefact `touch`ed, scenarios build before the timed window |
| O-09 | Medium | FIXED (static) | 9 | S02-01, S02-02, S02-03 and `start.sh` | the first concurrent burst ran on a cold JVM and could exceed the 500 ms lane wait | `warm_up` plus `start.sh --checkout-max-wait-ms` (scenarios pass 5000) |
| O-10 | Medium | FIXED (static) | 10 | S02-08 | the headline claim (saturation, `db_busy`) was only printed | `assert_ge ... SATURATION_COUNT` and the `pg_sleep` session assertion are present |
| O-11 | Medium | FIXED (static; C-09 pending) | 11 | `lib.sh` `dc_exec_psql`, `db.sh`, `db-up.sh` | `docker compose exec -e PGPASSWORD` may not resolve the value from the host | psql runs through `sh -c` using the variable already inside the container |
| O-12 | Low | FIXED (static) | 12 | scenarios | cleanup traps outside the `tee` group killed nothing | traps live inside the group in the scenarios that start background jobs (S02-02, 04 to 10); S02-01 and S02-03 start none |
| O-13 | Medium | FIXED (static) | 13 | `reset.sh` | `.run` was deleted even when `down -v` failed | aborts with exit 1 before deleting |
| O-14 | Medium | FIXED (static; C-03 pending) | 14 | `db/init/10-roles-and-schemas.sh` | the cleartext password is in the `CREATE ROLE` text and could reach the server log | statement logging disabled for that session |
| O-15 | Low | FIXED (static) | 15 | `lib.sh`, `thread-dump.sh` | umask, `app_pid` trusting a reused pid, `-DskipTests` builds, any pid accepted | `umask 077`, command-line check, `-Dmaven.test.skip=true`, recorded-pid rule |
| O-16 | Low | OPEN | 16 | `application.properties` | JSON bodies are not size-capped (only form posts) | add a filter or a servlet limit; loopback only |
| O-17 | Low | OPEN | 17 | `AdminController`, `LabController` | no rate limit on admin token guesses; lab endpoints have no token; a lab request can hold a Tomcat thread for up to 5 s | acceptable for loopback; document |
| O-18 | Medium | OPEN | 18 | `ExpiryService`, `AtomicCheckoutStrategy` | possible lock-order deadlock between the sweep (reservation row, then inventory row) and a re-checkout by the same shopper (inventory row, then the unique index); PostgreSQL aborts one side after about 1 s; mapped to 503 | one lock order; pending test |
| O-19 | Low | OPEN | 19 | `lib.sh`, `start.sh` | `.env` defaults leak into scenarios that do not pass the flag | `start.sh` prints effective values and their source |
| O-20 | Low | OPEN | 20 | S02-05 to S02-08 | fixed sleep offsets from the background load start can fall outside the window on a slow machine | reduced by polling where simple |
| O-21 | Low | OPEN | 21 | S02-09 | pinning evidence is reported, not asserted | assert `jdk.VirtualThreadPinned` count when JFR is verified |
| O-22 | Low | OPEN | 22 | scenarios | `{ ... } \| tee \|\| status=$?` disables `set -e` inside the group | explicit guards compensate |
| O-23 | Low | OPEN | 23 | `thread-dump.sh` | `--any-pid` dumps an unrelated JVM | refused unless the flag is given; warning printed |
| O-24 | Info | OPEN | 24 | `AtomicCheckoutStrategy` | replaying a key whose reservation EXPIRED returns 200 `replayed:true` with status EXPIRED | documented design choice (ADR-004); clients must use a new key |
| O-25 | Info | OPEN | 25 | `UnsafeCheckoutStrategy` | the baseline race is probabilistic without the gap | `--gap-ms`; tests force the interleaving |
| O-26 | Low | OPEN | 26 | `ExpiryWorker` | the worker takes pool connections outside the admission lanes | small batch; visible at pool 1 or 2 |
| O-27 | Info | OPEN | 27 | `ClockConfig` | application clock trades exactness for testability; skew across replicas | ADR-006 |
| O-28 | Low | OPEN | 28 | `application.properties`, `start.sh` | `minimum-idle=10` above `maximum-pool-size` for pool 2 relies on Hikari capping | `start.sh --pool` sets both; tests set both |
| O-29 | Medium | OPEN (UNVERIFIED) | 29 | whole project | Boot 4.0.0, Spring 7, Jackson 3, JUnit 6, Hikari 7, `JdbcClient` overloads, metric names, `ResponseEntityExceptionHandler` signatures are assumptions | checks C-01, C-04, C-05, C-12, C-13, C-14 |
| O-30 | Medium | OPEN | 30 | tests | never compiled or run; pending tests listed in section 11.3 | run `scripts/test.sh` on the Mac |
| O-31 | Info | OPEN | 31 | scope | one SKU, one cart line per shopper, qty 1 or 2, no payments table, no outbox | later weeks |
| O-32 | Low | OPEN | 32 | `compose.yaml`, init script | a failed init leaves a non-empty volume that skips the init scripts next time | `bash scripts/reset.sh --yes` |
| O-33 | Low | OPEN | item 37 | `scripts/reset.sh.x` | a stray duplicate of `reset.sh` (only the `sed` usage range differs); referenced by nothing and not listed in the brief | delete it, or confirm which copy is intended |
| O-34 | Info | OPEN | item 52 | `api`, `service`, `admission`, `config` | package cycles through `ApiException` and `RequestContext` living in `api` | move both to a neutral package (`common`) |
| O-35 | Info | OPEN | item 52 | `ConfirmService` | confirm uses the checkout lane, so a flood of confirms can take checkout permits; arguably intended (money path) | document, or give confirm its own lane |
| O-36 | Medium | OPEN | item 51 | `scripts/start.sh` | the JVM inherits every exported `PHONERUSH_*`, `SPRING_*` and `SERVER_*` variable that no flag overrides (for example `PHONERUSH_LAB_ENABLED=true`, `PHONERUSH_EXPIRY_INTERVAL_MS`, `SPRING_DATASOURCE_USERNAME`); `test.sh` scrubs them, `start.sh` does not, and the `effective ...` lines cover only four tunables | scrub like `test.sh`, or print the inherited names |
| O-37 | Low | OPEN | item 52 | `LabController.runSlow`, `UnsafeCheckoutStrategy.pauseForGap` | the lab 503 `db_busy` has no `Retry-After` (the handler's version has); the interrupted baseline answers a code `interrupted` outside the documented list | align, or document |
| O-38 | Low | OPEN | item 52 | `FlashSaleClient` versus `Ids.sku` | the client accepts SKUs with `_` and up to 64 characters, the server only `[A-Za-z0-9-]` up to 32 (a client SKU with an underscore gets 400, counted under `other`/`carts_failed`) | align the patterns |
| O-39 | Info | OPEN | item 52 | `CartRepository.find`, `ReservationRepository.count`, `StockEventRepository.count` and `netDelta` | not called by main code (the last three are test helpers living in main) | keep as test support, or move |
| O-40 | Info | OPEN (UNVERIFIED) | item 52 | `scripts/lib.sh` `dc_exec_psql`, `init` script | the psql session `search_path` is only the chosen schema, so the `pg_stat_statements` view (installed by the superuser in schema `public`) must be written `public.pg_stat_statements` in ad-hoc queries | documented in [08-RUNBOOK.md](08-RUNBOOK.md); verify on the Mac |

---

## 14. Extension recipes and reading order

Reading order for a first pass (about two hours, ESTIMATE): `schema.sql`, `InventoryRepository.tryDecrement`, `AtomicCheckoutStrategy`,
`UnsafeCheckoutStrategy` and `UnsafeCheckoutTest`, `AdmissionGate` and `AdmissionGateTest`, `ConfirmService` and `ExpiryService`,
`ApiExceptionHandler`, `RequestContext`, `LabController`, then `start.sh`, `lib.sh` and one scenario (S02-05).

Recipes (each needs a rebuild and a restart; tests must be extended in the same change):

| Goal | Change | Watch out for |
|---|---|---|
| A second SKU | `FixtureService` seeds two products; remove the single-line rule in `CartLines.single`; the partial unique index is already per `(shopper_id, sku)` | `db.sh invariants` and the scripts hard-code `PHONE-001` |
| A longer or shorter hold | `phonerush.reservation.ttl-seconds` or `start.sh --ttl-seconds` | scenario S02-04 uses 6 s on purpose |
| A different lane size | `phonerush.admission.<lane>.*` | keep permits at or below the pool, or `db_busy` replaces `admission_rejected` |
| Lock-order fix (item 18) | in `ExpiryService` take the inventory row first (`SELECT ... FOR UPDATE` on inventory, then guard the reservation) | add a deterministic deadlock test |
| JSON body cap (item 16) | a filter that rejects `Content-Length` above a limit with 413, plus `server.tomcat.max-swallow-size` | test with an oversized body |
| Derive the statement timeout from the deadline (ADR-011) | `SET LOCAL statement_timeout` from `RequestContext.remainingMs()` in the transaction | the 5 s transaction timeout still applies |
| Flyway instead of `schema.sql` (ADR-016) | add the dependency, move the DDL to `db/migration/V1__init.sql`, set `spring.sql.init.mode=never` | baseline existing schemas |
| A new lab endpoint | add it to `LabController`, cap every duration, add a test in `LabEndpointsTest` | the controller exists only in lab mode |
