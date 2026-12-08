# Week 02 generation brief: PhoneRush design contract and documentation template

This file is BOTH the design contract that code, test, script and scenario authors follow AND the brief for the documentation
authors. The documentation rules (22 documents, ADR template, honesty labels, link depths) are exactly those of
[../week-01/GENERATION_BRIEF.md](../week-01/GENERATION_BRIEF.md) sections 0, 2 (replace the check IDs with section 6 below) and 3;
read that file too. Authority: [../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md](../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md)
(sections 4A Week 02, 5, 7, 7A.A-E, flash-sale design detail, 7A.C row 02, 7A.D items 1, 2, 3, 7).

Status of everything in this folder: GENERATED / NOT EXECUTED. Nothing was compiled, started, tested or measured. Never claim a
pass. Label numbers PREDICTED, ILLUSTRATIVE, ESTIMATE or UNVERIFIED. Fictional data only. No secrets anywhere.

Layout rule (user, standing): everything for this week lives in `week-02/`; repository-wide files live in `00-foundation/`;
nothing is created directly in `senior-architect/`. Links from `week-02/docs/*.md` to foundation files use
`../../00-foundation/X.md`; from `week-02/README.md` use `../00-foundation/X.md`; from `week-02/docs/adr/*.md` use
`../../../00-foundation/X.md`. The parent folder name contains a space: quote paths.

## 1. Project facts

- Fictional smartphone flash sale. Ten shoppers add phones to a cart; checkout reserves stock; an expiry worker releases unpaid
  reservations. Fixture: SKU `PHONE-001` ("PhoneRush X1", priceMinor 4999900, currency INR, simulated), stock 3, shoppers
  `S001`..`S010`. Healthy outcome: all ten cart adds succeed (no stock reserved), exactly three reservations succeed, seven get
  409 `out_of_stock`.
- Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED), Spring MVC, `JdbcClient` over HikariCP, PostgreSQL 16 in Docker Compose
  (real database; never H2), Maven (no wrapper), no JPA, no Flyway, no ORM. Platform threads by default; `--vthreads` switch
  (`spring.threads.virtual.enabled`).
- Ports (rule `20000 + week*100 + n`): app 20201, PostgreSQL 20202, flawed-baseline app instance 20203. All bound to 127.0.0.1.
  Compose project name `phonerush-w02`, volume `phonerush-w02-pgdata`, container name `phonerush-w02-db`.
- Database `phonerush`, three schemas: `phonerush` (normal), `baseline` (flawed instance on 20203), `phonerush_test` (tests).
  Roles: `phonerush_admin` (Postgres superuser created by the image, password from `PHONERUSH_DB_ADMIN_PASSWORD`) and
  `phonerush_app` (owner of the three schemas, no superuser, password from `PHONERUSH_DB_PASSWORD`). Both passwords are generated
  randomly by `scripts/start.sh` into `.run/db-admin-password` and `.run/db-app-password` (mode 600) and reused until `reset.sh`;
  they are only passed through environment variables, never argv, never committed, never in `env.example`. The container
  environment and `docker inspect` expose them locally; say so.
- Admin token: `.run/admin-token`, header `X-Admin-Token`, 503 `admin_disabled` while `phonerush.admin.token` is empty, 401 when
  wrong, constant-time compare. Sent via `curl -K -` stdin config, never argv (same helpers as Week 01).

## 2. Package and file map (`src/main/java/com/senior/phonerush`)

- `PhoneRushApplication`
- `config/`: `PhoneRushProperties` (typed `phonerush.*` properties), `ClockConfig` (singleton `Clock` bean = `Clock.systemUTC()`),
  `StrategyConfig` (chooses atomic or unsafe checkout and bounded or unbounded admission; the unsafe and unbounded choices are
  refused with `IllegalStateException` unless `phonerush.lab.enabled=true`).
- `domain/`: `Reservation` (record), `ReservationStatus` (RESERVED, CONFIRMED, EXPIRED), `CartLine`, `StockView`, `Product`.
- `repo/`: `InventoryRepository`, `CartRepository`, `ReservationRepository`, `StockEventRepository` (all `JdbcClient`, SQL in the
  class, named parameters), `FixtureRepository`.
- `service/`: `CheckoutStrategy` (interface `Reservation reserve(ReserveCommand)`), `AtomicCheckoutStrategy` (correct),
  `UnsafeCheckoutStrategy` (flawed, lab only), `CheckoutService` (admission lane + deadline + strategy + replay mapping),
  `ConfirmService`, `ExpiryService` (`int expireDue(Instant now, int batch)`), `ExpiryWorker` (`@Scheduled`), `CartService`,
  `ProductService`, `InventoryService` (reconciliation), `FixtureService` (idempotent startup seed and admin reset),
  `SimulatedPayment` (pure function, outside any transaction).
- `admission/`: `AdmissionGate` (lane with permits, bounded wait queue, max wait, counters), `AdmissionRejected`, `Admission`
  (holds the `checkout` and `read` lanes).
- `api/`: `ApiError(status, error, message)`, `ApiException(status, code, message[, retryAfterSeconds])`, `ApiExceptionHandler`,
  `RequestContext` + `RequestContextFilter` (request id, deadline from `X-Deadline-Ms`), controllers `ProductController`,
  `CartController`, `CheckoutController`, `ReservationController`, `InventoryController`.
- `admin/`: `AdminAuth`, `AdminController`.
- `lab/` (all endpoints exist only with `phonerush.lab.enabled=true`, else 404): `LabController` (`/lab/hold`, `/lab/slow`,
  `/lab/pin`, `/lab/nopin`, `/lab/context`), plus command-line tools (own `main`, no Spring): `Cli`, `LoadGenerator`,
  `FlashSaleClient`, `LittleLaw`.
- Resources: `application.properties`, `db/schema.sql`.
- Other: `compose.yaml`, `db/init/10-roles-and-schemas.sh` (mounted into `/docker-entrypoint-initdb.d`), `env.example`.

## 3. Database schema (`db/schema.sql`, executed by `spring.sql.init.mode=always`, idempotent)

```
products(sku text primary key, name text not null, price_minor bigint not null check (price_minor > 0), currency text not null)
inventory(sku text primary key references products(sku), total integer not null check (total >= 0),
          available integer not null check (available >= 0), check (available <= total))
carts(shopper_id text not null, sku text not null references products(sku), qty integer not null check (qty between 1 and 2),
      updated_at timestamptz not null, primary key (shopper_id, sku))
reservations(id uuid primary key, idempotency_key text not null unique, shopper_id text not null, sku text not null references products(sku),
             qty integer not null check (qty > 0), status text not null check (status in ('RESERVED','CONFIRMED','EXPIRED')),
             payment_ref text, created_at timestamptz not null, expires_at timestamptz not null, updated_at timestamptz not null)
create unique index reservations_one_active_per_shopper on reservations (shopper_id, sku) where status in ('RESERVED','CONFIRMED')
create index reservations_expiry on reservations (expires_at) where status = 'RESERVED'
stock_events(id bigserial primary key, sku text not null, delta integer not null, reason text not null
             check (reason in ('RESERVE','EXPIRE','RESET','UNSAFE_RESERVE')), reservation_id uuid, at timestamptz not null)
```
Invariant `INV-STOCK`: `available + sum(qty of RESERVED) + sum(qty of CONFIRMED) = total` and `0 <= available <= total`.

## 4. Behaviour contract

Error body for every failure: `{"status":409,"error":"out_of_stock","message":"..."}` (field names `status`, `error`, `message`).

| Endpoint | Success | Failures |
|---|---|---|
| `GET /products/{sku}` | 200 `{"sku","name","priceMinor","currency","available"}`; read lane | 404 `unknown_sku`; `holdMs=0..5000` lab only (400 `lab_only` otherwise) |
| `PUT /carts/{shopperId}/items/{sku}` body `{"qty":1}` | 200 `{"shopperId","sku","qty"}`; upsert; never touches stock | 400 `invalid_request` (qty not 1..2, bad id); 404 `unknown_sku` |
| `GET /carts/{shopperId}` | 200 `{"shopperId","lines":[{"sku","qty"}]}` | 400 bad id |
| `POST /checkout/{shopperId}/reserve`, header `Idempotency-Key` (8-64 chars `[A-Za-z0-9_-]`) | 201 `{"reservationId","shopperId","sku","qty","status":"RESERVED","expiresAt","paymentRef","replayed":false}`; 200 with `replayed:true` for a known key from the same shopper | 400 `invalid_request`; 404 `cart_empty`; 409 `out_of_stock`; 409 `already_reserved`; 422 `idempotency_key_reused` (same key, different shopper); 503 `admission_rejected`; 503 `db_busy`; 504 `deadline_exceeded` |
| `POST /reservations/{id}/confirm` body `{"paymentMethod":"SIMULATED_OK"}` | 200 status CONFIRMED, `replayed` true when already confirmed | 400 unknown method; 402 `payment_declined` (`SIMULATED_DECLINE`, state unchanged); 404; 409 `reservation_expired` |
| `GET /reservations/{id}` | 200 reservation | 404 |
| `GET /inventory/{sku}` | 200 `{"sku","total","available","reserved","confirmed","reconciled"}` | 404 |
| `POST /admin/expire` (token) | 200 `{"expired":N}` using the injected `Clock` | 401/503 |
| `POST /admin/fixture/reset?stock=3&confirm=RESET-PHONERUSH` (token) | 200 `{"sku","stock","shoppers":10}`; deletes carts, reservations, stock_events of THIS schema only; sets total and available to stock (0..1000) | 400 without the exact confirm value; 401/503 |
| `GET /admin/stats` (token) | 200 admission lanes, pool (active, idle, pending, total, max), `virtualThreads`, expiry counters | 401/503 |

Checkout (atomic strategy), one transaction through `TransactionTemplate`: (1) find reservation by key: same shopper
returns a replay, otherwise 422; (2) read the cart line (404 `cart_empty`); (3) `UPDATE inventory SET available = available - :qty
WHERE sku = :sku AND available >= :qty`, affected rows 0 means 409 `out_of_stock`; (4) insert the reservation (duplicate key
violation: the whole transaction rolls back, which returns the unit, then the existing row is re-read as a replay; violation of
`reservations_one_active_per_shopper`: 409 `already_reserved`); (5) insert a `stock_events` row. Payment is simulated by
`SimulatedPayment` OUTSIDE any transaction so no connection is held during it.

Unsafe strategy (flawed baseline, lab only, mode `phonerush.reservation.mode=unsafe`): read `available`, optionally sleep
`phonerush.lab.unsafe-gap-ms` (amplifier only; the race exists without it), then write the ABSOLUTE value `read - qty`
(lost update; the CHECK constraints do not stop it). Stock events use reason `UNSAFE_RESERVE`.

Expiry: `UPDATE reservations SET status='EXPIRED', updated_at=:now WHERE id=:id AND status='RESERVED' AND expires_at <= :now
RETURNING sku, qty`; one row returns the unit with `UPDATE inventory SET available = available + :qty`; each reservation in its
own transaction. Confirm: `UPDATE reservations SET status='CONFIRMED', payment_ref=:ref, updated_at=:now WHERE id=:id AND
status='RESERVED' AND expires_at > :now`; the two guarded updates make confirm and expiry mutually exclusive. The worker runs
every `phonerush.expiry.interval-ms` when `phonerush.expiry.worker-enabled=true`; scenarios call `/admin/expire` for determinism.
Time comes from the injected `Clock` (not `now()` in SQL) so tests can control it; the trade-off (clock skew across replicas)
belongs in an ADR.

Admission: two lanes, `checkout` and `read`, each `maxConcurrent`, `maxQueue`, `maxWaitMs`. Bounded mode: a request that cannot
get a permit waits at most `maxWaitMs` (also capped by the remaining request deadline) and only if fewer than `maxQueue` are
already waiting; otherwise 503 `admission_rejected` with `Retry-After: 1`. Unbounded mode (lab) does not limit. HikariCP then
bounds database connections independently: when no connection is free within `connection-timeout` the request gets 503
`db_busy`; a statement exceeding the configured timeout gets 504 `deadline_exceeded` (Postgres cancels the query, SQLSTATE
57014). The lanes give checkout protected capacity: reads cannot consume checkout permits.

Defaults (`application.properties`): `server.address=127.0.0.1`, `server.port=20201`, Hikari `maximum-pool-size=10`,
`minimum-idle=10`, `connection-timeout=1000`, `pool-name=phonerush`, `spring.jdbc.template.query-timeout=2s`,
checkout lane 4/8/500 ms, read lane 4/8/500 ms, reservation TTL 120 s, expiry worker enabled at 1000 ms, batch 50,
`phonerush.reservation.mode=atomic`, `phonerush.admission.mode=bounded`, `phonerush.lab.enabled=false`,
`phonerush.admin.token=` (empty), `phonerush.lab.unsafe-gap-ms=0`, datasource URL
`jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush` (env `PHONERUSH_DB_URL`, user `phonerush_app`, password
`${PHONERUSH_DB_PASSWORD:}`), actuator exposes only `health` and `metrics`. Properties map from environment variables by relaxed
binding (`PHONERUSH_ADMIN_TOKEN`, ...); scripts also use `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE` and
`SERVER_TOMCAT_THREADS_MAX` for the `--pool` and `--tomcat-threads` flags.

Lab endpoints (lab mode only): `GET /lab/hold?ms=` (holds one connection inside a transaction with `pg_sleep`, read lane),
`GET /lab/slow?ms=&deadlineMs=` (statement with its own query timeout; cancellation evidence), `GET /lab/pin?ms=` (sleep inside
`synchronized`, pins a virtual thread on Java 21), `GET /lab/nopin?ms=` (the same wait with `ReentrantLock`, no pinning),
`GET /lab/context` (request id observed on the request thread, on a naively spawned executor thread and on a thread that used
`RequestContext.wrap`). `ms` is capped at 5000.

## 5. Scripts, scenarios, tools

Scripts (`scripts/`, bash 3.2 compatible, invoked as `bash scripts/x.sh`): `lib.sh`, `_mvn.sh`, `db-up.sh` (generate passwords, compose
up, wait healthy), `start.sh` (flags `--vthreads`, `--lab`, `--pool N`, `--tomcat-threads N`, `--heap`, `--baseline` for the flawed
instance on 20203 in schema `baseline`, `--unbounded`, `--gap-ms N`, `--ttl-seconds N`), `stop.sh`, `health.sh`, `seed.sh`
(fixture reset), `test.sh`, `run-scenario.sh`, `load.sh`, `db.sh` (subcommands `psql`, `activity`, `invariants`, `plan`, `locks`),
`thread-dump.sh`, `jfr.sh`, `reset.sh` (destructive, explicit `--yes`, removes containers, volume, `.run` secrets).
Scenarios `S02-01`..`S02-10` in `scenarios/`:

- S02-01 healthy flash sale: ten carts, ten concurrent reserves, exactly 3 reserved and 7 `out_of_stock`, INV-STOCK holds.
- S02-02 duplicate idempotency key, sequential and concurrent: one decrement only; key reuse for another shopper is 422.
- S02-03 unsafe read-modify-write baseline (instance on 20203) versus atomic (20201): the baseline oversells or loses updates, the
  atomic version does not (`FlashSaleClient` plus `db.sh invariants`).
- S02-04 reservation expiry: short TTL, sweep restores exactly one unit; confirm after expiry is 409; confirm versus expire race.
- S02-05 platform versus virtual threads, pool size 2, bounded waits, same slow-read workload: virtual threads do not add database
  capacity (Little's Law bound `pool / hold`).
- S02-06 HikariCP pool size sweep 2, 5, 10 under the same hold time.
- S02-07 bounded versus unbounded admission under overload: rejection rate, tail latency, queue growth, checkout protection.
- S02-08 slow SQL and pool timeout: `/lab/hold` saturates the pool, `db_busy`, `pg_stat_activity` evidence, recovery, checkout lane
  still served.
- S02-09 synchronized pinning on Java 21 with a small virtual-thread scheduler versus `ReentrantLock`; JFR `jdk.VirtualThreadPinned`.
- S02-10 context propagation and cancellation: request id lost on a naive executor thread, deadline cancels a query, a client that
  disconnects does not cancel the server-side query.

Tools in `lab/`: `LoadGenerator` (closed model with `--users`, open model with `--rate`, no `--mode` option, `--method`, `--header k=v` repeated, `--body`, `{n}` substitution in path
and body, latency from intended send time, loopback-only guard, measured-window accounting, `percentiles_optimistic`, `Locale.ROOT`),
`FlashSaleClient` (`--shoppers 10 --stock-check --key-mode unique|same|per-shopper --base URL`; no token option, no endpoint it calls needs one; prints
`carts_ok`, `reserved`, `out_of_stock`, `other`, and the reservation ids), `LittleLaw` (`--pool N --hold-ms M` prints the ideal
bound, labelled ILLUSTRATIVE).

Tests need a real PostgreSQL: `scripts/test.sh` starts the Compose database and runs Maven with
`PHONERUSH_TEST_JDBC_URL` (default `jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush_test`), user
`phonerush_app`, password from the environment. Tests use `java.net.http` and substring checks (no JSON test library), barriers
(`CountDownLatch`, `CyclicBarrier`) instead of sleeps, and a mutable test `Clock`. An unreachable database makes tests FAIL
loudly (never skip).

## 6. Check IDs (defined in `17-VERIFICATION.md` section 4; do not renumber)

C-01 Boot 4.0.0, `spring-boot-starter-jdbc` and PostgreSQL driver resolve; C-02 Postgres 16 image has an ARM64 variant and starts;
C-03 init script creates roles and schemas; C-04 JSON output shapes; C-05 Hikari metric names; C-06 `--vthreads` property and the
`jdk.VirtualThreadPinned` event; C-07 `spring.jdbc.template.query-timeout` accepted; C-08 ports free and Compose project name;
C-09 `docker compose exec` psql with `PGPASSWORD` from the environment; C-10 `pg_stat_activity` columns; C-11
`jdk.virtualThreadScheduler.*` flags honoured; C-12 query timeout maps to `QueryTimeoutException` (SQLSTATE 57014); C-13 Hikari
timeout maps to a connection-unavailable exception; C-14 `local.server.port` and test discovery count; C-15 `spring.sql.init`
runs `schema.sql` with `currentSchema`; C-16 bash 3.2 compatibility; C-17 macOS `ps eww` token and password exposure; C-18
Docker Desktop memory for the database container; C-19 relaxed binding of `PHONERUSH_ADMIN_TOKEN`; C-20 `jcmd` and `jfr` on `PATH`.
`17-VERIFICATION.md` section 8 is the numbered known-defects and limitations list with a Status column (OPEN / FIXED).

## 7. ADRs (numbered per week, `docs/adr/`)

001 Java 21 and Boot 4 with Spring MVC; 002 real PostgreSQL, not H2; 003 atomic conditional UPDATE versus unsafe
read-modify-write, optimistic and pessimistic locking; 004 idempotency key with a unique constraint; 005 cart does not reserve
stock, checkout does; 006 expiry by guarded updates with an injected Clock; 007 `JdbcClient` and explicit SQL, no JPA; 008 HikariCP
sizing and bounded timeouts; 009 platform threads by default, virtual threads as a switch; 010 bounded admission lanes
(bulkhead) versus unbounded; 011 deadlines and cancellation approach; 012 Compose-managed PostgreSQL with tests against it,
versus Testcontainers; 013 loopback binding, token admin, lab endpoints; 014 per-run random database passwords through the
environment; 015 payment simulated outside the transaction; 016 `schema.sql` initialisation versus Flyway.

## 8. Million-user lab (spec 7A.D) applicability for Week 02

Applies: items 1 (uncached reads exhaust connections; platform versus virtual threads, bottleneck stays the database), 2 (slow
query and hold time, transaction scope), 3 (bounded admission, deadlines, cancellation, pool sizing, load shedding, protected
checkout capacity), 7 (ten buyers and three phones, expiry, duplicate request), and the connection-budget part of 5 (total
connections across replicas, as arithmetic only). Not applicable here, with reasons, and hosted in later weeks: caches and
stampede (item 4, Week 13), read replicas and sharding (Week 14), brokers (Weeks 11, 15), full capacity model (Week 15). Load
profiles to define in `11-PERFORMANCE.md`: steady reads, sudden burst, hot SKU, mixed checkout, recovery; start at 10, 50, 100
virtual users; never above 200 locally; use small pools and delays instead of large load.

## 9. Known defects and limitations (initial numbering; `17-VERIFICATION.md` section 8 reproduces this list exactly; numbers are stable, new items are only appended)

FIXED means fixed in the files by the static review round: NOT compiled, NOT run, so it stays unverified until the Mac checks pass.

| # | Where | Summary | Status |
|---|---|---|---|
| 1 | all repositories | `JdbcClient.param("name", <int>)` binds to the positional `param(Object, int sqlType)` overload (exact primitive match), mixing named and positional parameters; fixed by boxing every int argument with `Integer.valueOf` | FIXED |
| 2 | `AtomicCheckoutStrategy` | a concurrent retry with the same key that arrives when the last unit was just taken returned 409 `out_of_stock` instead of replaying; now re-reads the key after a failed decrement | FIXED |
| 3 | `ProductService`, `LabController` | a transaction timeout overrides `spring.jdbc.template.query-timeout` inside the transaction; read-only transaction timeout raised to 10 s so `holdMs` up to 5000 works; comments corrected | FIXED |
| 4 | `ApiExceptionHandler` | malformed or unreadable JSON returned `request_error`; any framework 400 now returns `invalid_request` | FIXED |
| 5 | `ReservationController` | `GET /reservations/{id}` bypassed admission and deadline checks; now uses the read lane | FIXED |
| 6 | `StrategyConfig` | expiry `batch` and `interval-ms` were unvalidated (`LIMIT 0` or a hot loop); validated at startup | FIXED |
| 7 | `ApiExceptionHandler` | SQLSTATE 57014 (cancelled statement) might not be translated to `QueryTimeoutException`, and lock failures became 500; cause-chain check for 57014 gives 504, `PessimisticLockingFailureException` gives 503 `db_busy` | FIXED |
| 8 | `lib.sh` | staleness check compared against `src/test` and resources and never marked the build current, so Maven re-ran on every tool call and delayed background load; restricted and `touch`ed, and scenarios build before the timed window | FIXED |
| 9 | S02-01/02/03 | the first concurrent checkout burst ran on a cold JVM and could exceed the 500 ms lane wait; warm-up added and `start.sh --checkout-max-wait-ms` introduced | FIXED |
| 10 | S02-08 | the headline claim (pool saturation, `db_busy`) was only printed, never asserted; now asserted | FIXED |
| 11 | `lib.sh`, `db.sh`, `db-up.sh` | `docker compose exec -e PGPASSWORD` may not resolve the value from the host; psql now runs through `sh -c` using the password variable already in the container | FIXED |
| 12 | scenarios | cleanup traps ran outside the `tee` group and killed nothing; traps moved inside the group | FIXED |
| 13 | `reset.sh` | `.run` was deleted even when `docker compose down -v` failed; now aborts first | FIXED |
| 14 | `db/init/10-roles-and-schemas.sh` | the cleartext app password appears in the `CREATE ROLE` statement text and could be logged; statement logging disabled for the session | FIXED |
| 15 | `lib.sh`, `thread-dump.sh` | `.run` created with the user's umask; `app_pid` trusted a reused PID; builds used `-DskipTests`; thread dump accepted any PID; all four tightened | FIXED |
| 16 | `application.properties` | JSON request bodies are not size-capped (only form posts are); loopback only, but unbounded buffering is possible | OPEN |
| 17 | `AdminController`, `LabController` | no rate limit on admin token guesses; lab endpoints have no token (lab flag plus loopback only); a lab request can hold a Tomcat thread for up to 5 s | OPEN |
| 18 | `ExpiryService`, `AtomicCheckoutStrategy` | possible lock-order deadlock between the expiry sweep (reservation row, then inventory row) and a re-checkout by the same shopper (inventory row, then the unique index); PostgreSQL aborts one side after about 1 s; mapped to 503 retry, not prevented | OPEN |
| 19 | `lib.sh`, `start.sh` | `.env` defaults (`PHONERUSH_POOL_SIZE`, `..._TTL_SECONDS`, ...) leak into scenarios that do not pass the flag; `start.sh` prints the effective values and their source | OPEN |
| 20 | S02-05..S02-08 | fixed sleep offsets from the background load start can fall outside the load window on a slow machine (reduced by polling where simple) | OPEN |
| 21 | S02-09 | pinning evidence (slower, JFR event) is reported, not asserted, so the scenario can pass without showing pinning | OPEN |
| 22 | scenarios | the `{ ... } 2>&1 \| tee ... \|\| status=$?` pattern disables `set -e` inside the group; explicit guards compensate | OPEN |
| 23 | `thread-dump.sh` | `--any-pid` dumps threads of an unrelated JVM and may expose its data | OPEN |
| 24 | `AtomicCheckoutStrategy` | replaying a key whose reservation has since EXPIRED returns 200 with `replayed:true` and status EXPIRED (documented design choice, ADR-004) | OPEN |
| 25 | `UnsafeCheckoutStrategy` | the baseline race is probabilistic without the gap; a double decrement on a duplicate key appears only for some interleavings | OPEN |
| 26 | `ExpiryWorker` | the worker takes pool connections outside the admission lanes | OPEN |
| 27 | `ClockConfig` | the injected application clock trades exactness for testability; replicas with skewed clocks disagree about expiry (ADR-006) | OPEN |
| 28 | `application.properties`, `start.sh` | `minimum-idle=10` above `maximum-pool-size` (for `--pool 2`) relies on Hikari capping minimum idle; `start.sh --pool` sets both | OPEN |
| 29 | whole project | Spring Boot 4.0.0, Spring Framework 7, Jackson 3, JUnit 6, Hikari 7, `JdbcClient` overloads, actuator metric names and `ResponseEntityExceptionHandler` signatures are UNVERIFIED (checks C-01, C-04, C-05, C-12, C-13, C-14) | OPEN |
| 30 | tests | tests were never compiled or run; pending tests: non-lab statement timeout mapping (57014), deadlock mapping, expiry worker scheduling, JSON body size, concurrent admin reset, shared-context connection count | OPEN |
| 31 | scope | one SKU and one cart line per shopper; cart quantity 1 or 2; no payments table; no outbox, no notifications (later weeks) | OPEN |
| 32 | `compose.yaml`, init script | a failed init leaves a non-empty data volume that skips the init scripts on the next start; remedy is `reset.sh --yes` | OPEN |
