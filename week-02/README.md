> **Shared local PostgreSQL 16** — Use `bash scripts/db-up.sh`. Week 02 hosts `phonerush` at `127.0.0.1:20202`.
> Each week uses its own schemas and login. Start Week 02 first when using sparse clones on a new machine.
> Older standalone database ports and volume instructions below are superseded. Stop the shared server only after all apps stop.
> Weeks 02 and 03 reset only their own PostgreSQL schemas. Week 03 MongoDB data is retained.
> JDBC tests in Weeks 06 and 08 can erase their own lab data.

# Week 02 - PhoneRush: a flash-sale reservation laboratory on a real PostgreSQL

Verified locally on Apple Silicon with Java 21 and PostgreSQL 16. All 118 Maven tests and all 10 lab scenarios passed.
Capacity estimates and predicted results elsewhere in this guide are labeled as such.

Part of the Senior Architect Masterclass. Repository-wide files live in `../00-foundation/`
([README](../00-foundation/README.md), [ROADMAP](../00-foundation/ROADMAP.md), [PROGRESS](../00-foundation/PROGRESS.md),
[LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md), [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md),
[CLOUD_EQUIVALENCE](../00-foundation/CLOUD_EQUIVALENCE.md), [ARCHITECTURE_CATALOG](../00-foundation/ARCHITECTURE_CATALOG.md),
[TECHNOLOGY_DECISION_MATRIX](../00-foundation/TECHNOLOGY_DECISION_MATRIX.md),
[repository SCENARIO_COVERAGE](../00-foundation/SCENARIO_COVERAGE.md)). The Week 02 scenario map is
[SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md). Previous week: [Week 01 BookNest](../week-01/README.md).

## 1. The business story (fictional)

PhoneRush is an invented online shop that sells one limited smartphone, the PhoneRush X1 (SKU `PHONE-001`, price 4,999,900
minor units of INR, simulated money), in a flash sale. Three phones exist. Ten shoppers (`S001` .. `S010`) open the shop at the
same moment, each puts the phone in a cart, and each presses "Reserve" at once. Shoppers who reserve have 120 seconds to pay;
a background worker releases unpaid reservations so that the phone can be sold again.

The business promise is simple and unforgiving: **exactly three shoppers get a reservation, the other seven are told "out of
stock" politely and immediately, and no phone is ever promised that does not exist.** A shopper whose phone double-clicks the
button or whose mobile app retries after a timeout must not take a second phone.

The three phones and ten shoppers are the whole business logic. The rest of the week is the engineering underneath it: what a
database does when ten transactions want the same row, what a connection pool does when requests arrive faster than
connections free up, and why "just switch on virtual threads" does not make a database-bound service faster.

| Symptom the business would notice | Planted cause (or property) in the lab | What the lab teaches |
|---|---|---|
| "We sold five phones and only had three" | The flawed baseline reads the stock, decides in Java, then writes an absolute value (lost update) | Read-modify-write races, atomic conditional `UPDATE`, why CHECK constraints do not save you |
| "A retry took a second phone" | Idempotency key lookup, decrement and insert not made all-or-nothing | Idempotency keys, a unique constraint as the final arbiter, rollback of a duplicate |
| "Phones disappear and never come back" | Reservations never expire, or expire twice | Guarded updates, confirm-versus-expire mutual exclusion, an injected clock |
| "The shop is slow, but the CPU is idle" | A small connection pool held by slow statements | HikariCP, Little's Law, `db_busy`, `pg_stat_activity` evidence |
| "We switched to virtual threads and nothing improved" | The bottleneck is the pool and the database, not threads | Platform versus virtual threads, why threads do not add database capacity |
| "One slow report took the whole site down" | One shared queue for browsing and paying | Bounded admission lanes (bulkhead), load shedding, protected checkout capacity |
| "Virtual threads made some requests freeze" | A blocking call inside `synchronized` pins the carrier thread on Java 21 | Pinning, JFR `jdk.VirtualThreadPinned`, `ReentrantLock` |
| "The log lines of one request cannot be correlated" | A `ThreadLocal` request id does not follow work to another thread | Context propagation, deadlines, cancellation, what a client disconnect does not cancel |

Everything is simulated: money is integer minor units of an invented currency, names are invented, payment is a pure
function (`SIMULATED_OK` or `SIMULATED_DECLINE`), and no external system is called.

## 2. Architecture summary

One Spring Boot 4.0.0 (pinned, UNVERIFIED) application on Java 21, Spring MVC on platform threads by default (`--vthreads`
switches to virtual threads), plain `JdbcClient` SQL over HikariCP, talking to a PostgreSQL 16 container started by Docker
Compose. Everything is bound to `127.0.0.1`: application 20201, PostgreSQL 20202, flawed-baseline instance 20203.

```mermaid
flowchart LR
    S["Shopper client (curl, FlashSaleClient, LoadGenerator)"] -->|"HTTP"| F["RequestContextFilter: request id and deadline"]
    A["Administrator (curl with X-Admin-Token)"] -->|"HTTP"| ADM["AdminController and AdminAuth"]
    F --> C["Controllers: product, cart, checkout, reservation, inventory"]
    C --> AG["Admission: checkout lane and read lane (bounded semaphores)"]
    AG --> SV["Services: Checkout, Confirm, Cart, Product, Inventory"]
    SV --> ST["CheckoutStrategy: atomic (default) or unsafe (lab only)"]
    SV --> R["Repositories (JdbcClient, explicit SQL)"]
    ST --> R
    ADM --> EX["ExpiryService (also driven by ExpiryWorker)"]
    EX --> R
    R --> P["HikariCP pool (10 connections by default)"]
    P --> DB[("PostgreSQL 16 in Docker Compose, schemas phonerush, baseline, phonerush_test")]
    L["Lab endpoints /lab/* (only with phonerush.lab.enabled=true)"] --> AG
    O["Operator tools: db.sh, jcmd, jfr, scripts/*.sh"] -.->|"observe"| DB
```

The design ideas the week hangs on:

1. **The database decides, in one statement.** The correct checkout runs
   `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty` inside a transaction together with
   the reservation insert. Affected rows 1 means a unit was taken; 0 means 409 `out_of_stock`. The row lock serialises the
   ten buyers and the `WHERE` clause is re-evaluated against the committed value (ADR-003).
2. **Idempotency is a constraint, not a hope.** `reservations.idempotency_key` is `UNIQUE`; a repeated key replays the original
   reservation; a duplicate that loses a race rolls its whole transaction back, which returns the unit it had taken
   (ADR-004).
3. **Carts do not reserve, checkout does.** All ten shoppers fill their carts; no stock moves until checkout (ADR-005).
4. **Every wait is bounded.** Two admission lanes (`checkout`, `read`) with a permit count, a queue bound and a maximum wait; a
   HikariCP connection timeout of 1000 ms; a 2 s statement timeout; a 5 s transaction timeout; an optional `X-Deadline-Ms`
   request deadline (ADR-008, ADR-010, ADR-011).
5. **A flaw and its fix side by side.** `UnsafeCheckoutStrategy` and the unbounded admission mode are intentional flawed
   baselines, reachable only with `phonerush.lab.enabled=true`; the application refuses to start with them otherwise
   (ADR-003, ADR-010).
6. **Payment never holds a connection.** `SimulatedPayment` runs between two short database calls, never inside a transaction
   (ADR-015).

Full detail: [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md); concepts: [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md).

## 3. Endpoints

| Method and path | Purpose | Notes |
|---|---|---|
| `GET /products/{sku}` | Product with live availability (uncached on purpose) | Read lane; 404 `unknown_sku`; `holdMs=0..5000` only in lab mode (400 `lab_only` otherwise) |
| `PUT /carts/{shopperId}/items/{sku}` | Upsert a cart line, body `{"qty":1}` | `qty` 1 or 2; never touches stock; read lane |
| `GET /carts/{shopperId}` | Read a cart | Read lane |
| `POST /checkout/{shopperId}/reserve` | Reserve the cart line | Header `Idempotency-Key` (8-64 chars `[A-Za-z0-9_-]`); 201 new, 200 replay; checkout lane |
| `POST /reservations/{id}/confirm` | Pay (simulated) and confirm | Body `{"paymentMethod":"SIMULATED_OK"}`; 402 `payment_declined`; 409 `reservation_expired`; checkout lane |
| `GET /reservations/{id}` | Read a reservation | Read lane |
| `GET /inventory/{sku}` | Reconciliation: `total`, `available`, `reserved`, `confirmed`, `reconciled` | Read lane; no token needed |
| `POST /admin/expire` | Run one expiry sweep now | Header `X-Admin-Token`; 503 `admin_disabled` without a configured token; 401 wrong token |
| `POST /admin/fixture/reset?stock=N&confirm=RESET-PHONERUSH` | Reset carts, reservations, stock events and stock of THIS schema | Token; `stock` 0..1000 |
| `GET /admin/stats` | Admission lane counters, pool gauges, `virtualThreads`, expiry counters | Token |
| `GET /lab/hold`, `/lab/slow`, `/lab/pin`, `/lab/nopin`, `/lab/context` | Controlled slow SQL, deadline, pinning, context experiments | Exist only with `phonerush.lab.enabled=true`, otherwise 404; `ms` capped at 5000 |
| `GET /actuator/health`, `/actuator/metrics` | Health and metrics | Nothing else is exposed |

Every failure body has the same shape: `{"status":409,"error":"out_of_stock","message":"..."}`. Optional request headers:
`X-Request-Id` (1-64 chars, otherwise a UUID is generated) and `X-Deadline-Ms` (1..30000).

## 4. Prerequisites

Target machine: Apple Silicon MacBook Air (M1, 16 GB RAM, 256 GB SSD), macOS, system bash 3.2, Docker Desktop. Week 02 is the
first week that needs a container runtime (see [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md) section 3). The
step-by-step installation, Docker Desktop settings and verification is [docs/02-SETUP.md](docs/02-SETUP.md).

| Tool | Version | Purpose | Check |
|---|---|---|---|
| Java JDK | 21 (LTS), already installed from Week 01 | Build and run; supplies `jcmd` and `jfr` | `java -version` |
| Maven | 3.9.x, already installed from Week 01 | Build, test | `mvn -v` |
| curl | any recent | Requests and scripted assertions | `curl --version` |
| bash | 3.2 or newer | All scripts (bash 3.2 compatible) | `bash --version` |
| Docker Desktop with Compose v2 | a current release (UNVERIFIED which) | Runs PostgreSQL 16 | `docker version`, `docker compose version` |
| `jcmd`, `jfr` | from the same JDK 21 | Thread dumps, JFR (S02-09) | `jcmd -h`, `jfr help` |
| `psql` on the host | optional | Not needed: `scripts/db.sh psql` runs psql inside the container | `psql --version` |

Resources (ESTIMATE, not measured): the database container is capped at 512 MiB (`mem_limit: 512m`, `shm_size: 128m`); each
application JVM uses a 512 MiB heap by default; the flawed baseline instance is a second JVM, so scenario S02-03 runs two. Give
Docker Desktop about 3-4 GiB of memory. Allow a few hundred MiB of disk for the PostgreSQL image, the data volume, `.run/`
and the Maven download on the first build.

## 5. Quick start

All commands run from the `week-02` folder. The parent folder name contains a space, so quote the path; replace the
placeholder with the place where you copied the repository.

```bash
cd "/path/to/senior -architect/senior-architect/week-02"
```

Docker Desktop must be running first. Every script addresses Docker only with `-p phonerush-w02` or the container name
`phonerush-w02-db`; nothing here prunes, stops or removes anything else.

### 5.1 Check the tools

```bash
java -version
mvn -v
docker version
docker compose version
curl --version
jcmd -h
jfr help
```

Predicted: `java -version` reports `21.x`; `mvn -v` shows Maven 3.9.x running on Java 21; `docker compose version` prints a
Compose v2 version. The scripts never read or set `JAVA_HOME`; they require `java` on `PATH` to be version 21.

### 5.2 Start the database

```bash
bash scripts/db-up.sh
```

Predicted output on the very first run (PREDICTED; the two passwords are generated, never printed):

```text
[phonerush] generated db-admin-password (mode 600; never printed)
[phonerush] generated db-app-password (mode 600; never printed)
[phonerush] starting the database: docker compose -p phonerush-w02 up -d db
[phonerush] database ready: 127.0.0.1:20202 database phonerush (container phonerush-w02-db, schemas phonerush, baseline, phonerush_test)
```

The first run builds the database image from `postgres:16` (needs internet), creates the volume `phonerush-w02-pgdata`, runs
`db/init/10-roles-and-schemas.sh` once (roles `phonerush_admin` and `phonerush_app`, three schemas) and waits for the health
check. Rerunning is harmless. `start.sh` and `test.sh` call this script themselves.

### 5.3 Run the tests (needs the database, not a running application)

```bash
bash scripts/test.sh
```

The first run needs internet access so Maven can download the pinned dependencies. Expected tail (PREDICTED, not measured):

```text
[INFO] Tests run: 118, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
maven_exit_status=0
```

Predicted per-class counts (recounted from the source): `SchemaConstraintsTest` 11, `AtomicCheckoutTest` 14,
`UnsafeCheckoutTest` 6, `ExpiryTest` 10, `PhoneRushApiTest` 23, `AdminApiTest` 8, `AdminDisabledApiTest` 3,
`PoolExhaustionTest` 3, `ReadLaneSheddingTest` 3, `DeadlineCancellationTest` 5, `SecureDefaultsTest` 9, `LabEndpointsTest` 5,
`AdmissionGateTest` 10, `RequestContextTest` 8 (14 classes, total 118). If the total differs, that is verification check
C-14 in [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md). An unreachable database makes the tests FAIL loudly, never skip.
Output is also saved under `.run/results/`.

### 5.4 Start the application

For the first flash sale use the longer checkout wait (the first burst of ten concurrent checkouts runs on a cold JVM and could
otherwise exceed the default 500 ms lane wait and be shed with 503; this is [17 section 8](docs/17-VERIFICATION.md) item 9):

```bash
bash scripts/start.sh --checkout-max-wait-ms 5000
```

Predicted output (the build line appears only when `target/phonerush.jar` is missing; whitespace and the process id will
differ):

```text
[phonerush] target/phonerush.jar is missing or stale: building it (needs Maven and, on the first run, internet access)
[phonerush] effective hikari pool size = 10  (source: application default, application.properties)
[phonerush] effective tomcat threads max = 200  (source: application default, application.properties)
[phonerush] effective reservation ttl (s) = 120  (source: application default, application.properties)
[phonerush] effective checkout max wait (ms) = 5000  (source: flag --checkout-max-wait-ms)
[phonerush] starting app: heap=512m vthreads=false carriers=default lab=false admission=bounded reservation=atomic pool=default tomcat-threads=default ttl=default checkout-wait-ms=5000 worker=on port=20201
[phonerush] ready: http://127.0.0.1:20201  (app, pid 12345, log .run/logs/phonerush.log)
[phonerush] admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)
```

A random admin token is generated for every run into `.run/admin-token` and handed to the JVM only through the environment
variable `PHONERUSH_ADMIN_TOKEN`; the database password reaches it only through `PHONERUSH_DB_PASSWORD`. Neither is on a command
line and neither is printed.

```bash
bash scripts/health.sh
```

Predicted: `health=UP`, then `GET /products/PHONE-001 -> {"sku":"PHONE-001","name":"PhoneRush X1","priceMinor":4999900,"currency":"INR","available":3}`
(Jackson 3 key order UNVERIFIED), an inventory line with `"reconciled":true`, an `/admin/stats` line, and the final line
`HEALTHY`.

### 5.5 Seed the fixture

```bash
bash scripts/seed.sh --stock 3
```

Predicted:

```text
seed_instance=app
seed_url=http://127.0.0.1:20201
seed_stock=3
{"sku":"PHONE-001","stock":3,"shoppers":10}
```

The call is `POST /admin/fixture/reset?stock=3&confirm=RESET-PHONERUSH`; it deletes the carts, reservations and stock events of
this schema (`phonerush`) only. The token is read from `.run/admin-token` and sent through curl's stdin configuration.

### 5.6 The flash sale: ten shoppers, three phones

```bash
java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 10 --stock-check --key-mode unique
```

(The compiled lab tools live in `target/classes`; `start.sh` has already built them through the jar build. If the folder is
missing, run `bash scripts/_mvn.sh -q -Dmaven.test.skip=true compile` first.) The tool puts the phone in the ten carts one
shopper at a time, then releases ten concurrent `POST /checkout/S0nn/reserve` requests together and tallies. Predicted output
(PREDICTED; which three shoppers win is not deterministic and the UUIDs differ):

```text
base=http://127.0.0.1:20201
shoppers=10
sku=PHONE-001
qty=1
key_mode=unique
run_id=run1
repeat_same_key=1
sequential=false
carts_ok=10
carts_failed=0
reserve_requests=10
reserved=3
replayed=0
out_of_stock=7
already_reserved=0
key_reused=0
rejected_503=0
deadline_504=0
other=0
distinct_reservation_ids=3
reservation_id=<uuid-1> shopper=S00x
reservation_id=<uuid-2> shopper=S00y
reservation_id=<uuid-3> shopper=S00z
inventory_total=3
inventory_available=0
inventory_reserved=3
inventory_confirmed=0
inventory_reconciled=true
```

Then ask the database itself, with the invariant computed in SQL:

```bash
bash scripts/db.sh invariants
```

Predicted:

```text
schema=phonerush
inv_stock_ok=true
total=3
available=0
reserved=3
confirmed=0
reservations_active=3
oversold=false
```

Try one by hand (key and shopper are arbitrary; this works only while the fixture is reset and the shopper has a cart):

```bash
curl -s -X PUT -H 'Content-Type: application/json' --data '{"qty":1}' "http://127.0.0.1:20201/carts/S001/items/PHONE-001"
curl -s -X POST -H 'Idempotency-Key: demo-key-0001' "http://127.0.0.1:20201/checkout/S001/reserve"
curl -s -X POST -H 'Idempotency-Key: demo-key-0001' "http://127.0.0.1:20201/checkout/S001/reserve"
```

Predicted: cart `{"shopperId":"S001","sku":"PHONE-001","qty":1}`; first reserve HTTP 201 with `"status":"RESERVED"` and
`"replayed":false`; the identical second call HTTP 200 with the same `reservationId` and `"replayed":true`, and `GET /inventory/PHONE-001`
shows `available` decreased once.

### 5.7 Stop

```bash
bash scripts/stop.sh
```

Predicted:

```text
[phonerush] app: stopping pid 12345 (SIGTERM)
[phonerush] app: stopped
[phonerush] baseline: not running (no pid file)
```

The script is idempotent; it signals only the pid recorded in `.run/phonerush.pid` after confirming the process is a
`phonerush.jar`, waits at most 25 seconds, then sends SIGKILL; it never uses `pkill`. The database container keeps running
(and keeps its data). To stop it too: `bash scripts/stop.sh --with-db` (data is kept in the volume).

## 6. Scenarios

Ten scripted scenarios, each starting and stopping its own application instance(s), bounded in time. A scenario exits 0 for
PASS and non-zero for FAIL and prints a final line `scenario_result=PASS|FAIL assertions=N failed=M`. A PASS means the
scripted assertions (correctness and safety properties) held on that run on that machine; it is never a performance claim.

```bash
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S02-01
bash scripts/run-scenario.sh all
```

`list` is predicted to print ten lines, `S02-nn` followed by the title taken from the script header:

| ID | Title (from the scenario script header) | Needs |
|---|---|---|
| S02-01 | Healthy flash sale - ten shoppers, three phones | database, app |
| S02-02 | Duplicate idempotency key - one decrement only | database, app |
| S02-03 | Unsafe read-modify-write baseline versus atomic conditional UPDATE | database, two apps (20201 and 20203), ports 20201-20203 free |
| S02-04 | Reservation expiry - the sweep returns exactly one unit; confirm versus expire is mutually exclusive | database, app, about 30 s |
| S02-05 | Platform threads versus virtual threads on a database-bound read workload (pool size 2) | lab mode, `LoadGenerator`, about 1.5 min |
| S02-06 | HikariCP pool size sweep (2, 5, 10) under the same hold time | lab mode, about 2 min |
| S02-07 | Bounded versus unbounded admission under overload - rejection, tail latency, protected checkout | lab mode, about 1.5 min |
| S02-08 | Slow SQL and pool timeout - the pool saturates, db_busy, pg_stat_activity evidence, recovery | lab mode, about 1 min |
| S02-09 | synchronized pinning of virtual threads on Java 21 versus ReentrantLock (small carrier pool) | lab mode, `jcmd`, `jfr`, about 1 min |
| S02-10 | Context propagation and cancellation - lost request id, deadline cancels a query, a disconnect does not | lab mode |

Run them one at a time at first and only after `bash scripts/test.sh` passes. `run-scenario.sh all` stops the application after
each scenario and prints a PASS/FAIL table (predicted last line: `failed=0`, which is a prediction, not a result). Output is
saved under `.run/results/`. Details, fault injection, expected evidence, recovery and cleanup:
[docs/09-SCENARIOS.md](docs/09-SCENARIOS.md).

Individual tools, for experiments outside the scenarios (lab mode needed for the `/lab/*` paths):

```bash
bash scripts/start.sh --lab --pool 2
bash scripts/load.sh --name reads -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 50 --duration 15 --warmup 2
java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool 5 --hold-ms 200
bash scripts/db.sh activity
bash scripts/thread-dump.sh
```

`LittleLaw --pool 5 --hold-ms 200` is predicted to print `ILLUSTRATIVE: Little's Law upper bound from arithmetic, not a
measurement`, `pool=5`, `hold_ms=200`, `ideal_max_tps=25.00` and a note: five connections held 200 ms each is at most 25
transactions per second, the specification's worked example. The load generator refuses any target that is not loopback and
never runs more than 200 closed-model users; start at 10, 50 and 100.

## 7. Safe handling of artefacts and the destructive reset

`.run/` holds the generated database passwords, the admin token, logs, JFR recordings and thread dumps. JFR recordings and heap
dumps may contain the process environment, and therefore the token and the database password; `docker inspect phonerush-w02-db`
shows both database passwords to anyone who can run Docker on the machine (acceptable for a local laboratory, wrong for
production: [docs/12-SECURITY.md](docs/12-SECURITY.md), ADR-014). Treat `.run/` as sensitive.

The reset is destructive and opt-in:

```bash
bash scripts/reset.sh --yes
```

It stops both application instances, runs `docker compose -p phonerush-w02 down -v` (removes this project's containers, network
and the volume `phonerush-w02-pgdata`), and then deletes only `<project>/.run`. If `down -v` fails nothing is deleted, because the
volume would otherwise outlive the passwords. Sources and `target/` are untouched. A failed first initialisation leaves a
non-empty data volume that makes PostgreSQL skip the init scripts on the next start; the remedy is this same command
([17 section 8](docs/17-VERIFICATION.md) item 32).

## 8. Folder layout

```text
week-02/
  README.md                      this file
  SCENARIO_COVERAGE.md           requirement to scenario to test map for this week
  GENERATION_BRIEF.md            design contract and known-defects list for the generation tools and authors
  pom.xml                        single-module Maven build (Spring Boot 4.0.0 parent, Java 21; no JPA, no Flyway, no H2)
  compose.yaml                   PostgreSQL 16 only, project phonerush-w02, loopback port 20202
  env.example                    template for .env (no secrets); the spec name ".env.example" could not be written
  db/init/10-roles-and-schemas.sh  roles and schemas, runs once on an empty data volume
  src/main/java/com/senior/phonerush/
    PhoneRushApplication.java
    config/    PhoneRushProperties, ClockConfig, StrategyConfig
    domain/    Reservation, ReservationStatus, CartLine, StockView, Product
    repo/      InventoryRepository, CartRepository, ReservationRepository, StockEventRepository, FixtureRepository, Sql
    service/   CheckoutStrategy, AtomicCheckoutStrategy, UnsafeCheckoutStrategy, CheckoutService, ConfirmService,
               ExpiryService, ExpiryWorker, CartService, ProductService, InventoryService, FixtureService,
               SimulatedPayment, ReserveCommand, ReserveOutcome
    admission/ AdmissionGate, Admission
    api/       controllers, ApiError, ApiException, ApiExceptionHandler, RequestContext, RequestContextFilter, Ids,
               ReservationResponse
    admin/     AdminAuth, AdminController
    lab/       LabController, Cli, LoadGenerator, FlashSaleClient, LittleLaw
  src/main/resources/application.properties, db/schema.sql
  src/test/java/...              14 test classes, 118 @Test methods, plus support/ helpers
  scripts/                       lib, _mvn, db-up, start, stop, health, seed, test, run-scenario, load, db, thread-dump,
                                 jfr, reset
  scenarios/                     S02-01.sh .. S02-10.sh
  docs/                          22 documents (06a-06c are tool-generated listings) and adr/
  .run/                          created at run time: secrets, logs, pid files, results, dumps, JFR (git-ignored)
```

## 9. Documentation map

| Document | Contents |
|---|---|
| [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md) | Actors, use cases, FR/NFR/INV/AC identifiers, acceptance matrix, assumptions, scope and exclusions, spec trace |
| [docs/02-SETUP.md](docs/02-SETUP.md) | Office generation versus personal execution, exact software, Docker Desktop settings, Apple Silicon commands, ports, troubleshooting |
| [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md) | C4 views, deployment, ten sequence diagrams, data flow, ER diagram, transaction boundaries, scaling evolution, alternatives |
| [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md) | Transactions, isolation, MVCC, constraints, idempotency, locking, JDBC and HikariCP, Little's Law, virtual threads, admission control, deadlines, memory model |
| [docs/05-NOTES.md](docs/05-NOTES.md) | Study notes, formulas, mental models, production checklist, anti-patterns, glossary |
| [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md) | File-by-file and method-by-method explanation |
| [docs/06a-SOURCE-LISTING-MAIN.md](docs/06a-SOURCE-LISTING-MAIN.md) | Generated full listing of the main sources and resources |
| [docs/06b-SOURCE-LISTING-TEST.md](docs/06b-SOURCE-LISTING-TEST.md) | Generated full listing of the tests |
| [docs/06c-SOURCE-LISTING-SCRIPTS.md](docs/06c-SOURCE-LISTING-SCRIPTS.md) | Generated full listing of scripts, scenarios, compose and init files |
| [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md) | Every property, environment variable and script option |
| [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) | Bootstrap, start order, readiness, logs, stop, reset, troubleshooting tree |
| [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) | S02-01 .. S02-10 in full |
| [docs/10-TESTING.md](docs/10-TESTING.md) | Every test class and test, determinism, limitations, pending tests |
| [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) | Workload assumptions, Little's Law, open versus closed load, load profiles, blank result templates |
| [docs/12-SECURITY.md](docs/12-SECURITY.md) | Threat model, trust boundaries, abuse cases, lab-only shortcuts, residual risks |
| [docs/13-QUESTIONS.md](docs/13-QUESTIONS.md) | Interview questions with answers and five senior-architect defence questions |
| [docs/14-CLOUD-MAPPING.md](docs/14-CLOUD-MAPPING.md) | Production cloud services versus local substitutes |
| [docs/15-LEADERSHIP.md](docs/15-LEADERSHIP.md) | Stakeholders, ADR defence, delegation, risk register, estimation, incident communication |
| [docs/16-DAILY-LESSONS.md](docs/16-DAILY-LESSONS.md) | Six daily sessions, optional revision day, mastery rubric |
| [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) | Checks C-01 .. C-20, known defects and limitations (section 8), results template |
| [docs/18-TECHNOLOGY-COMPARISONS.md](docs/18-TECHNOLOGY-COMPARISONS.md) | Atomic versus unsafe, platform versus virtual threads, pool sizes, bounded versus unbounded, locking strategies |
| [docs/19-CAPACITY-PLANNING.md](docs/19-CAPACITY-PLANNING.md) | Traffic model, connection budget arithmetic, scaling stages; see also [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md) |
| [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) | Scenario runbooks, decision trees, blameless postmortems |
| [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md) | Triggers to evolve, rollout, rollback, one executable drill |
| [docs/22-DECISION-DEFENSE.md](docs/22-DECISION-DEFENSE.md) | Stakeholder challenges, competing proposals, reversal conditions |

Architecture decision records ([index](docs/adr/README.md)):

| ADR | Decision |
|---|---|
| [ADR-001](docs/adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md) | Java 21 and Spring Boot 4 with Spring MVC |
| [ADR-002](docs/adr/ADR-002-real-postgresql-not-h2.md) | Real PostgreSQL, not H2 |
| [ADR-003](docs/adr/ADR-003-atomic-conditional-update.md) | Atomic conditional UPDATE versus unsafe read-modify-write (and optimistic and pessimistic locking) |
| [ADR-004](docs/adr/ADR-004-idempotency-key-with-unique-constraint.md) | Idempotency key with a unique constraint |
| [ADR-005](docs/adr/ADR-005-cart-does-not-reserve-checkout-does.md) | The cart does not reserve stock, checkout does |
| [ADR-006](docs/adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md) | Expiry by guarded updates with an injected clock |
| [ADR-007](docs/adr/ADR-007-jdbcclient-and-explicit-sql.md) | `JdbcClient` and explicit SQL, no JPA |
| [ADR-008](docs/adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md) | HikariCP sizing and bounded timeouts |
| [ADR-009](docs/adr/ADR-009-platform-threads-default-virtual-threads-switch.md) | Platform threads by default, virtual threads as a switch |
| [ADR-010](docs/adr/ADR-010-bounded-admission-lanes.md) | Bounded admission lanes (bulkhead) versus unbounded |
| [ADR-011](docs/adr/ADR-011-deadlines-and-cancellation.md) | Deadlines and cancellation |
| [ADR-012](docs/adr/ADR-012-compose-postgresql-with-tests-against-it.md) | Compose-managed PostgreSQL with tests against it |
| [ADR-013](docs/adr/ADR-013-loopback-token-admin-lab-endpoints.md) | Loopback binding, token admin, lab endpoints |
| [ADR-014](docs/adr/ADR-014-per-run-random-database-passwords.md) | Per-run random database passwords through the environment |
| [ADR-015](docs/adr/ADR-015-payment-simulated-outside-the-transaction.md) | Payment simulated outside the transaction |
| [ADR-016](docs/adr/ADR-016-schema-sql-initialisation-vs-flyway.md) | `schema.sql` initialisation versus Flyway |

The complete source, scripts, scenarios and tests are printed in the generated volumes 06a, 06b and 06c, linked from
[docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md).

## 10. Honest status

| Item | Status | Note |
|---|---|---|
| Source code (`src/main/java`) | GENERATED / NOT EXECUTED | Never compiled. Spring Boot 4 / Spring 7 / Jackson 3 API shapes are UNVERIFIED (check C-01, [17 section 8](docs/17-VERIFICATION.md) item 29) |
| Tests (118 `@Test` in 14 classes) | GENERATED / NOT EXECUTED | The expected Surefire total of 118 is a PREDICTION; the tests were never compiled or run (item 30) |
| Scripts (bash 3.2 style) | GENERATED / NOT EXECUTED | Never run, not even syntax-checked by a shell (check C-16) |
| Scenarios S02-01 .. S02-10 | GENERATED / NOT EXECUTED | All thresholds are PREDICTIONS; none was ever observed |
| `compose.yaml`, `db/init/10-roles-and-schemas.sh` | GENERATED / NOT EXECUTED | `postgres:16` ARM64 variant, `\getenv` in psql 16, init order: checks C-02, C-03; infrastructure statically reviewed only |
| Spring Boot 4.0.0 and starter artifact names | UNVERIFIED | Pinned in `pom.xml`; check C-01 |
| JSON output shapes, key order | UNVERIFIED | Check C-04 (Jackson 3) |
| Hikari actuator metric names and pool MXBean values | UNVERIFIED | Check C-05 |
| `--vthreads` property effect, `jdk.VirtualThreadPinned` event | UNVERIFIED | Check C-06 |
| `spring.jdbc.template.query-timeout` accepted and effective | UNVERIFIED | Check C-07; a transaction timeout overrides it inside a transaction ([17 section 8](docs/17-VERIFICATION.md) item 3) |
| Ports 20201-20203 free, Compose project name | UNVERIFIED | Check C-08 |
| `docker compose exec` psql through `sh -c`, `pg_stat_activity` columns | UNVERIFIED | Checks C-09, C-10 |
| `jdk.virtualThreadScheduler.*` flags honoured | UNVERIFIED | Check C-11 |
| SQLSTATE 57014 maps to a timeout; Hikari timeout maps to a connection-unavailable exception | UNVERIFIED | Checks C-12, C-13 (defect 7 mapping by cause chain is static only) |
| `local.server.port`, test discovery count | UNVERIFIED | Check C-14 |
| `spring.sql.init` runs `schema.sql` with `currentSchema` | UNVERIFIED | Check C-15 |
| macOS exposure of token and password through `ps eww` | UNVERIFIED | Check C-17 |
| Docker Desktop memory is enough for the database container | UNVERIFIED | Check C-18 |
| Relaxed binding of `PHONERUSH_ADMIN_TOKEN` | UNVERIFIED | Check C-19 |
| `jcmd` and `jfr` on `PATH` from the same JDK | UNVERIFIED | Checks C-20 and C-06 |
| Review-round fixes (defects 1-15 in [17 section 8](docs/17-VERIFICATION.md)) | FIXED in the files, static reading only | Nothing was compiled or run after the fixes |
| Known OPEN limitations | OPEN | Items 16-32 of [17 section 8](docs/17-VERIFICATION.md): unbounded JSON body size, no rate limit on admin token guesses, possible lock-order deadlock between sweep and re-checkout (mapped to 503, not prevented), `.env` defaults leaking into scenarios, fixed sleep offsets in S02-05..08, pinning evidence reported not asserted, `--any-pid` thread dump, replay of an EXPIRED key returns 200, probabilistic baseline race, expiry worker outside the lanes, injected-clock skew, `minimum-idle` above `maximum-pool-size` for `--pool 2`, unverified framework versions, pending tests, one SKU and one cart line scope, failed init leaves a stale volume |
| Maven wrapper | Not generated | Generate on the Mac, see [docs/02-SETUP.md](docs/02-SETUP.md) |
| Performance numbers | None exist | Result tables are blank; see [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) |
| Documents (22 plus ADRs) | GENERATED | Static consistency review only |
| `.executed` marker | Absent | Create it only after your own runs, see [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md) section 6 |

Verification order and the results template: [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md).
