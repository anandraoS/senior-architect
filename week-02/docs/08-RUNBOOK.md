# 08 - Runbook (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. This is the operating procedure for the laboratory on a Mac. Nothing in it was run. Every
output block is PREDICTED from the script and controller sources, every response body is PREDICTED (field order follows the Java
record declaration; null handling and key order depend on Jackson 3 and are UNVERIFIED), and every command that depends on macOS,
Docker Desktop, PostgreSQL 16, the JDK's output format or Spring Boot 4.0.0 / Spring 7 / Jackson 3 behaviour is marked
"verify on the Mac". Fill the "observed" columns only from a real run; they are blank here.

Conventions: the working directory is `week-02` unless a block says otherwise (the path of a checkout may contain a space, so quote
paths). Ports: 20201 application, 20202 PostgreSQL, 20203 flawed baseline instance; Compose project `phonerush-w02`; everything is
bound to `127.0.0.1`. No secret is ever typed on a command line: the database passwords and the admin token are generated into
`.run/` and travel only through environment variables and curl's standard input.

Contents:

1. Quick reference
2. Clean-machine bootstrap
3. Start order: database, application, seed
4. Readiness and health
5. Sample requests with predicted responses
6. Logs
7. Observing the database, threads and JFR
8. Running the scenarios and the tests
9. Stop, restart and reset
10. Backup and restore of the PostgreSQL volume
11. Troubleshooting decision tree and symptom table
12. Cleanup
13. Daily checklist

---

## 1. Quick reference

| Task | Command (working directory `week-02`) |
|---|---|
| Start database only | `bash scripts/db-up.sh` |
| Start the application (starts the database first) | `bash scripts/start.sh` |
| Start the flawed baseline instance next to it | `bash scripts/start.sh --baseline` |
| Reset the fixture to 3 phones (instance must run) | `bash scripts/seed.sh --stock 3` |
| Health and sample reads | `bash scripts/health.sh` |
| Database activity, invariants, locks | `bash scripts/db.sh activity`, `bash scripts/db.sh invariants`, `bash scripts/db.sh locks` |
| Run one scenario / all | `bash scripts/run-scenario.sh S02-01` / `bash scripts/run-scenario.sh all` |
| Run the tests | `bash scripts/test.sh` |
| Stop the applications (database keeps running) | `bash scripts/stop.sh` |
| Stop everything including the database (data kept) | `bash scripts/stop.sh --with-db` |
| DESTROY database volume and all generated files | `bash scripts/reset.sh --yes` (opt-in, irreversible) |

Fixed facts: SKU `PHONE-001`, ten fixture shoppers `S001`..`S010`, default stock 3, admin header `X-Admin-Token`, reset confirmation
value `RESET-PHONERUSH`.

---

## 2. Clean-machine bootstrap

This section assumes nothing is installed. Install steps and version choices live in [02-SETUP.md](02-SETUP.md); this is the
checklist and the order. The generation environment installed nothing and ran nothing: every check below happens on your Mac.

### 2.1 Prerequisites (verify on the Mac)

| Need | Check | Expected (PREDICTED) | Observed |
|---|---|---|---|
| macOS shell with bash 3.2 or newer | `bash --version` | 3.2.x or later (the scripts avoid bash 4 features) | |
| Java 21 on `PATH` (no `JAVA_HOME` needed; the scripts never read it) | `java -version 2>&1 \| head -n 1` | a line containing `version "21` | |
| Maven 3.9.x on Java 21, or a generated wrapper | `mvn -v` | Maven 3.9.x, Java version 21 | |
| Docker Desktop running, Compose v2 | `docker compose version` and `docker info` | a version line; `docker info` prints server details | |
| `curl` | `curl --version` | present on macOS | |
| `openssl` (optional; `od` is the fallback) | `command -v openssl` | a path | |
| `jcmd` and `jfr` (only for the thread-dump and JFR helpers) | `command -v jcmd jfr` | paths inside the JDK | |
| Free ports | section 2.3 | no output | |
| Docker Desktop memory | Docker Desktop, Settings, Resources | at least about 2 GB (ASSUMPTION) | |

### 2.2 First-time steps

```bash
# working directory: week-02 (quote the path if it contains a space)
cd "<path to week-02>"

# 1. Optional: generate the Maven Wrapper once (no wrapper is committed). Needs network. Verify on the Mac.
mvn -N wrapper:wrapper -Dmaven=3.9.9

# 2. Optional: the dotted template name for local defaults (no secrets belong in it)
cp env.example .env

# 3. Prove the build and the tests (starts PostgreSQL, downloads dependencies on the first run; needs network)
bash scripts/test.sh
```

Step 3 is where the first real facts appear: whether Boot 4.0.0 resolves, whether the sources compile, whether the 118 tests pass
(checks C-01, C-04, C-05, C-12 and others in [17-VERIFICATION.md](17-VERIFICATION.md)). If a step fails, stop and follow
section 11; do not edit the sources to "make it work" without recording the change in 17-VERIFICATION.md.

Predicted tail of a healthy `test.sh` (shape only; the counts are not measured):

```
== Surefire summary (from .run/results/test-<stamp>.txt) ==
[INFO] Tests run: 118, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
maven_exit_status=0
```

### 2.3 Port check (read-only; verify on the Mac)

```bash
# working directory: any
lsof -nP -iTCP:20201 -sTCP:LISTEN
lsof -nP -iTCP:20202 -sTCP:LISTEN
lsof -nP -iTCP:20203 -sTCP:LISTEN
```

No output means the port is free. A listener on 20202 other than this project's container blocks `db-up.sh` (it says so); a listener
on 20201 or 20203 blocks `start.sh`. Free the port or pass `--port N` to the application (the database port is fixed).

---

## 3. Start order

The order is always: database, application, seed. `start.sh` performs the first step itself, so in practice two commands.

### 3.1 Database (`db-up.sh`, idempotent)

```bash
# working directory: week-02
bash scripts/db-up.sh
```

What it does (from the script): checks `docker compose`; creates `.run/db-admin-password` and `.run/db-app-password` once (32
random characters each, mode 600, never printed); refuses when 20202 is held by something that is not the project container; runs
`docker compose -p phonerush-w02 up -d db`; waits up to 90 s for the container health status `healthy`; proves the application
role can log in over TCP (`SELECT 1`, abandoned after 30 s). On the first start with an empty volume PostgreSQL also runs
`db/init/10-roles-and-schemas.sh` (role, three schemas, extension, grants).

Predicted output on a first start (PREDICTED; Compose and Docker messages vary; verify on the Mac):

```
[phonerush] generated db-admin-password (mode 600; never printed)
[phonerush] generated db-app-password (mode 600; never printed)
[phonerush] starting the database: docker compose -p phonerush-w02 up -d db
[phonerush] database ready: 127.0.0.1:20202 database phonerush (container phonerush-w02-db, schemas phonerush, baseline, phonerush_test)
```

On a later start the two `generated` lines are absent. The first start pulls `postgres:16` (needs network, size not measured).

### 3.2 Application (`start.sh`)

```bash
# working directory: week-02
bash scripts/start.sh
```

Defaults: heap 512m, platform threads, bounded lanes, atomic strategy, worker on, pool 10, lab OFF, loopback. The flags and what
each sets are in [07-CONFIGURATION.md](07-CONFIGURATION.md) section 5. Frequently used forms:

```bash
# working directory: week-02
bash scripts/start.sh --lab                      # adds the /lab/* endpoints (no token; loopback only)
bash scripts/start.sh --lab --pool 2             # saturation experiments
bash scripts/start.sh --vthreads                 # Java 21 virtual threads for request handling
bash scripts/start.sh --baseline                 # second, flawed instance on 20203 (schema "baseline")
bash scripts/start.sh --port 20211               # another port; recorded in .run/port for the other scripts
```

Predicted output (PREDICTED, from the script; the pid and log name vary):

```
[phonerush] effective hikari pool size       = 10  (source: application default, application.properties)
[phonerush] effective tomcat threads max     = 200  (source: application default, application.properties)
[phonerush] effective reservation ttl (s)    = 120  (source: application default, application.properties)
[phonerush] effective checkout max wait (ms) = 500  (source: application default, application.properties)
[phonerush] starting app: heap=512m vthreads=false carriers=default lab=false admission=bounded reservation=atomic pool=default tomcat-threads=default ttl=default checkout-wait-ms=default worker=on port=20201
[phonerush] ready: http://127.0.0.1:20201  (app, pid 12345, log .run/logs/phonerush.log)
[phonerush] admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)
```

The first start after a source change runs Maven (`package`, tests skipped) before the JVM; the first Maven run needs network. The
JVM then opens the pool, runs `db/schema.sql`, creates the fixture (SKU `PHONE-001`, stock 3, only if the row is missing) and
starts the expiry worker.

### 3.3 Seed

```bash
# working directory: week-02
bash scripts/seed.sh --stock 3
```

Resets the fixture of the running instance: deletes that schema's carts, reservations and stock events and sets stock to N (0..1000).
It is destructive for that schema only and needs the exact confirmation value, which the script supplies. Predicted output:

```
seed_instance=app
seed_url=http://127.0.0.1:20201
seed_stock=3
{"sku":"PHONE-001","stock":3,"shoppers":10}
```

A restart never resets stock (the fixture insert is `ON CONFLICT DO NOTHING`), so seed whenever you want a known starting point.
For the baseline instance: `bash scripts/seed.sh --baseline --stock 3`.

---

## 4. Readiness and health

| Signal | Command | Healthy (PREDICTED) | Meaning |
|---|---|---|---|
| database container health | `docker inspect --format '{{.State.Health.Status}}' phonerush-w02-db` | `healthy` | PostgreSQL accepts TCP connections |
| application health | `curl -sS http://127.0.0.1:20201/actuator/health` | `{"status":"UP"}` | the JVM runs and the database check passed (details hidden by `show-details=never`) |
| combined | `bash scripts/health.sh` | ends with `HEALTHY`, exit 0 | health, product read, inventory read, admin stats |
| pool and lanes | `bash scripts/health.sh` (last JSON) | `pool.active` 0, `pool.total` 10 | see section 5.8 |
| invariant | `bash scripts/db.sh invariants` | `inv_stock_ok=true`, `oversold=false` | INV-STOCK holds |

Predicted `health.sh` output (the stats line is long; fields are listed in section 5.8):

```
kind=app
base_url=http://127.0.0.1:20201
database_container=true
GET /actuator/health -> {"status":"UP"}
health=UP
GET /products/PHONE-001 -> {"sku":"PHONE-001","name":"PhoneRush X1","priceMinor":4999900,"currency":"INR","available":3}
GET /inventory/PHONE-001 -> {"sku":"PHONE-001","total":3,"available":3,"reserved":0,"confirmed":0,"reconciled":true}
GET /admin/stats -> {"admission":{...},"pool":{...},"virtualThreads":false,"expiry":{...}}
HEALTHY
```

Readiness means: container healthy, `/actuator/health` UP, the product read returns the fixture. A 200 on health alone does not
prove the schema and fixture exist; `health.sh` also reads the product. `health.sh` exits 1 with `UNHEALTHY: ...` when either part
fails; `--baseline` checks the second instance.

---

## 5. Sample requests with predicted responses

All bodies below are PREDICTED (UNVERIFIED: Jackson 3 default null inclusion and property order; verify on the Mac). Error bodies
always have the shape `{"status":N,"error":"code","message":"..."}`. Replace the UUID and timestamps with what you receive.
Request ids: every response carries `X-Request-Id`; send your own with `-H 'X-Request-Id: my-id-001'` (letters, digits, `_`, `-`, up
to 64).

### 5.1 Product and inventory (no token)

```bash
# working directory: any
curl -sS -i http://127.0.0.1:20201/products/PHONE-001
curl -sS http://127.0.0.1:20201/inventory/PHONE-001
```

```
HTTP/1.1 200
X-Request-Id: <generated uuid>
Content-Type: application/json

{"sku":"PHONE-001","name":"PhoneRush X1","priceMinor":4999900,"currency":"INR","available":3}
{"sku":"PHONE-001","total":3,"available":3,"reserved":0,"confirmed":0,"reconciled":true}
```

`priceMinor` 4999900 is 49,999.00 in INR minor units (simulated money). `reconciled:true` means
`available + reserved + confirmed = total` held in one snapshot.

### 5.2 Cart (never reserves stock)

```bash
# working directory: any
curl -sS -X PUT http://127.0.0.1:20201/carts/S001/items/PHONE-001 -H 'Content-Type: application/json' --data '{"qty":1}'
curl -sS http://127.0.0.1:20201/carts/S001
```

```
{"shopperId":"S001","sku":"PHONE-001","qty":1}
{"shopperId":"S001","lines":[{"sku":"PHONE-001","qty":1}]}
```

Errors: `qty` 0, 3, missing or not a number gives 400 `invalid_request`; an unknown SKU gives 404 `unknown_sku`; a shopper id
outside `[A-Za-z0-9_-]{1,32}` gives 400.

### 5.3 Reserve (idempotent)

The `Idempotency-Key` header is required: 8 to 64 characters from `[A-Za-z0-9_-]`.

```bash
# working directory: any
curl -sS -i -X POST http://127.0.0.1:20201/checkout/S001/reserve -H 'Idempotency-Key: demo-key-0001'
```

First call (cart has one line, stock available):

```
HTTP/1.1 201
{"reservationId":"<uuid>","shopperId":"S001","sku":"PHONE-001","qty":1,"status":"RESERVED","expiresAt":"<now + 120 s, ISO-8601 UTC>","paymentRef":null,"replayed":false}
```

Same call again (same key, same shopper):

```
HTTP/1.1 200
{"reservationId":"<same uuid>","shopperId":"S001","sku":"PHONE-001","qty":1,"status":"RESERVED","expiresAt":"<same>","paymentRef":null,"replayed":true}
```

Other outcomes (each PREDICTED from the code):

| Situation | Status | `error` |
|---|---|---|
| no `Idempotency-Key` header, or a malformed one | 400 | `invalid_request` |
| empty cart | 404 | `cart_empty` |
| stock exhausted (the other nine shoppers after three succeed) | 409 | `out_of_stock` |
| same shopper, a NEW key, while a RESERVED or CONFIRMED reservation exists | 409 | `already_reserved` |
| same key used by ANOTHER shopper | 422 | `idempotency_key_reused` |
| lane queue full or wait timeout | 503 with `Retry-After: 1` | `admission_rejected` |
| no connection within about 1 s | 503 with `Retry-After: 1` | `db_busy` |
| `X-Deadline-Ms` spent | 504 | `deadline_exceeded` |

### 5.4 Confirm (simulated payment)

```bash
# working directory: any
curl -sS -X POST http://127.0.0.1:20201/reservations/<reservationId>/confirm -H 'Content-Type: application/json' --data '{"paymentMethod":"SIMULATED_OK"}'
```

```
{"reservationId":"<uuid>","shopperId":"S001","sku":"PHONE-001","qty":1,"status":"CONFIRMED","expiresAt":"<...>","paymentRef":"SIM-<first 8 characters of the id>","replayed":false}
```

A second identical confirm returns 200 with `"replayed":true`. `{"paymentMethod":"SIMULATED_DECLINE"}` gives 402 `payment_declined`
and leaves the reservation RESERVED. After the deadline: 409 `reservation_expired` (with the worker on, a sweep within about a
second turns the row EXPIRED and returns the unit; without the worker, call `/admin/expire`, section 5.7). Reading: `curl -sS
http://127.0.0.1:20201/reservations/<id>` gives the same JSON shape (200) or 404 `reservation_not_found`.

### 5.5 A deadline header

```bash
# working directory: any
curl -sS -i http://127.0.0.1:20201/products/PHONE-001 -H 'X-Deadline-Ms: 2000'
```

Valid range 1..30000 milliseconds; anything else gives 400 `invalid_request` ("X-Deadline-Ms must be 1..30000"). The deadline is
checked between steps and before waiting for a lane permit; it does not cancel a statement already running outside `/lab/slow`.

### 5.6 Lab endpoints (only after `start.sh --lab`; no token; loopback)

| Request | Predicted answer |
|---|---|
| `GET /lab/hold?ms=200` | 200 `{"heldMs":200}` after about 200 ms; holds one pooled connection |
| `GET /lab/slow?ms=3000&deadlineMs=300` | 504 `deadline_exceeded` after about 300 ms (SQLSTATE 57014 mapped; no `pg_sleep` session left) |
| `GET /lab/pin?ms=300` / `GET /lab/nopin?ms=300` | 200 `{"variant":"synchronized","ms":300,"virtualThread":<bool>}` / `{"variant":"reentrantlock",...}` |
| `GET /lab/context` | 200 listing the request id seen on five threads; `none` marks a thread the id did not reach |
| `GET /products/PHONE-001?holdMs=100` | 200 after about 100 ms; without lab mode 400 `lab_only` |

Without `--lab` every `/lab/*` path answers 404.

### 5.7 Admin endpoints (token required)

The token must never be on a command line. The documented pattern gives it to curl through standard input; `printf` is a shell
builtin, so the token is not in any process argument list:

```bash
# working directory: week-02 (the file .run/admin-token exists after start.sh)
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -K - -sS http://127.0.0.1:20201/admin/stats
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -K - -sS -X POST http://127.0.0.1:20201/admin/expire
```

Prefer the scripts (`health.sh`, `seed.sh`) which do the same internally. Predicted answers:

| Request | Answer |
|---|---|
| `POST /admin/expire` | 200 `{"expired":N}` (at most `batch`, 50, per call) |
| `POST /admin/fixture/reset?stock=3&confirm=RESET-PHONERUSH` | 200 `{"sku":"PHONE-001","stock":3,"shoppers":10}`; without the exact confirm value 400; stock outside 0..1000 or not a number 400 |
| `GET /admin/stats` | 200, see 5.8 |
| any admin call with a wrong or missing token | 401 `unauthorized` |
| any admin call when the token is empty (not started through `start.sh`) | 503 `admin_disabled` |

### 5.8 Reading `/admin/stats`

```
{"admission":{"checkout":{"lane":"checkout","mode":"bounded","maxConcurrent":4,"maxQueue":8,"maxWaitMs":500,"inflight":0,"waiting":0,"peakWaiting":0,"admitted":0,"rejectedQueueFull":0,"rejectedWaitTimeout":0},"read":{"lane":"read",...}},"pool":{"active":0,"idle":10,"pending":0,"total":10,"max":10},"virtualThreads":false,"expiry":{"expiredTotal":0,"lastRunAt":null,"workerEnabled":true}}
```

| Field | Healthy | Warning sign |
|---|---|---|
| `pool.active` / `pool.max` | below max | equal to max for seconds: exhaustion (`db_busy` will follow) |
| `pool.pending` | 0 | above 0: threads are waiting for a connection |
| `pool.total` = -1 | never | the pool has not started or the data source is not Hikari |
| lane `inflight` | at most `maxConcurrent` | pinned at `maxConcurrent` with `waiting` above 0: the lane is the bottleneck |
| lane `peakWaiting` | small | at `maxQueue`: shedding began |
| lane `rejectedQueueFull`, `rejectedWaitTimeout` | 0 | growing: admitted load exceeds capacity (503 `admission_rejected`) |
| `virtualThreads` | `false` unless `--vthreads` | |
| `expiry.expiredTotal`, `lastRunAt` | grows after TTLs pass; `lastRunAt` null until the first release | `workerEnabled:false` with RESERVED rows past their time: nothing sweeps them |

---

## 6. Logs

| What | Where | Command |
|---|---|---|
| application (stdout and stderr of the JVM) | `.run/logs/phonerush.log` (baseline: `.run/logs/baseline.log`) | `tail -n 100 .run/logs/phonerush.log`, `tail -f .run/logs/phonerush.log` |
| database server | the container's output | `docker logs --tail 100 phonerush-w02-db` |
| scenario and tool output | `.run/results/` | `ls -lt .run/results \| head` |
| thread dumps | `.run/dumps/` | `ls -lt .run/dumps` |

The log file is appended across runs; delete it (or `reset.sh --yes`) to start clean. Useful patterns:

```bash
# working directory: week-02
grep -n 'SEVERE\|ERROR\|Exception' .run/logs/phonerush.log | tail -n 30
grep -n 'admin expire\|admin fixture reset\|expiry' .run/logs/phonerush.log | tail -n 20
```

(The `effective ...` lines are printed by `start.sh` to the terminal, not into the application log; they are in your terminal
scrollback and, for scenarios, in the scenario result file, because the scenarios capture `start.sh` output inside their `tee`
group.) The application never logs the token, a password or a request body;
log lines contain shopper ids, request ids and exception class names. The database logs statements slower than 250 ms
(`log_min_duration_statement`) and, for the extended protocol, may show bind values (fictional ids). The database log of the very
first start can show the initialisation messages; the `CREATE ROLE` statement text is suppressed for that session (check C-03:
after a first start, read `docker logs phonerush-w02-db` and confirm that no `CREATE ROLE ... PASSWORD` statement text appears;
verify on the Mac, and never paste that log anywhere before checking it).

---

## 7. Observing the database, threads and JFR

```bash
# working directory: week-02
bash scripts/db.sh activity               # sessions, wait events, and app_connections / active_sessions / pg_sleep_sessions
bash scripts/db.sh locks                  # pg_locks joined with pg_stat_activity
bash scripts/db.sh invariants             # INV-STOCK for schema phonerush (or: ... invariants baseline)
bash scripts/db.sh plan                   # EXPLAIN (ANALYZE, BUFFERS) of the checkout UPDATE and the sweep queries, rolled back
bash scripts/db.sh psql                   # interactive psql as phonerush_app on database phonerush (search_path phonerush)
bash scripts/db.sh psql --schema baseline -- -c 'SELECT total, available FROM inventory'
```

All of them run `psql` INSIDE the container through `docker compose exec`, over TCP, with the password taken from the container's own
environment; none puts a password on a command line. Predicted `invariants` output:

```
schema=phonerush
inv_stock_ok=true
total=3
available=3
reserved=0
confirmed=0
reservations_active=0
oversold=false
```

On the baseline instance after a flash sale `oversold=true` and `inv_stock_ok=false` are the expected lesson (S02-03; probabilistic
without `--gap-ms`). `pg_stat_statements` lives in schema `public`, and the `db.sh psql` search path is only the chosen schema, so
query it as `public.pg_stat_statements` (verify on the Mac):

```bash
# working directory: week-02
bash scripts/db.sh psql -- -c 'SELECT calls, round(mean_exec_time::numeric, 2) AS mean_ms, left(query, 60) AS query FROM public.pg_stat_statements ORDER BY calls DESC LIMIT 10'
```

Thread dumps and JFR (need `jcmd` and `jfr` from the JDK; the formats are JDK-version dependent: verify on the Mac):

```bash
# working directory: week-02
bash scripts/thread-dump.sh                       # .run/dumps/threads-<stamp>.txt and counts of BLOCKED, RUNNABLE, WAITING
bash scripts/thread-dump.sh --json                # also the JSON dump that lists virtual threads
bash scripts/jfr.sh start .run/sample.jfr         # on a running JVM (this recording does NOT disable the environment event)
bash scripts/jfr.sh dump .run/sample.jfr
bash scripts/jfr.sh summary .run/sample.jfr
bash scripts/jfr.sh pinned .run/sample.jfr        # needs --vthreads at start; count and top stacks of jdk.VirtualThreadPinned
```

Treat every `.jfr` file as secret material (it can contain the JVM environment, therefore the token and the database password).
Prefer `start.sh --jfr .run/NAME.jfr --vthreads`, which switches that event off (option syntax UNVERIFIED, checks C-17 and C-20).

---

## 8. Running the scenarios and the tests

```bash
# working directory: week-02
bash scripts/run-scenario.sh list         # id and title of S02-01 .. S02-10
bash scripts/run-scenario.sh S02-01       # one scenario
bash scripts/run-scenario.sh all          # all ten in order, a PASS/FAIL table at the end
bash scripts/test.sh                      # 118 tests against the real PostgreSQL schema phonerush_test
bash scripts/load.sh --name reads -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 50 --duration 15 --warmup 2
bash scripts/load.sh --name open  -- --base http://127.0.0.1:20201 --path /products/PHONE-001 --rate 50 --duration 15
```

Each scenario starts and stops what it needs, prints an `== Assertions ==` block and ends with
`scenario_result=PASS|FAIL assertions=N failed=M`; its full output is saved under `.run/results/S02-NN-<stamp>.txt`. A scenario
FAIL on the first run is information, not necessarily a bug in the project: read the output, then
[17-VERIFICATION.md](17-VERIFICATION.md) and [09-SCENARIOS.md](09-SCENARIOS.md). Do not run `test.sh` and a scenario at the same
time (both reset fixtures, though in different schemas, and both load the machine, which distorts timings).

Never run more than 200 load users on a laptop. Scenario timings are ESTIMATES until measured; the measurement tables in
[11-PERFORMANCE.md](11-PERFORMANCE.md) are blank.

---

## 9. Stop, restart and reset

### 9.1 Stop (safe)

```bash
# working directory: week-02
bash scripts/stop.sh                  # both application instances; the database keeps running
bash scripts/stop.sh --only baseline  # only the flawed instance
bash scripts/stop.sh --with-db        # also stops the database container; the volume and its data are kept
```

Each instance gets SIGTERM, a bounded wait of 25 s and then SIGKILL, and only after the recorded pid is confirmed to be a
`phonerush.jar` process. The script never uses `pkill` or `killall` and never prunes anything.

### 9.2 Restart

```bash
# working directory: week-02
bash scripts/stop.sh
bash scripts/start.sh
```

Data survives a restart (stock is not reset; reservations stay; the expiry worker will release due ones within about a second of
the start). A new admin token is generated at each start unless the other instance is running. Restart after any property, flag,
`.env` or code change (07 section 14).

### 9.3 Resets, from mild to destructive

| Level | Command | Removes | Keeps | Reversible |
|---|---|---|---|---|
| fixture only | `bash scripts/seed.sh --stock 3` | carts, reservations, stock events of ONE schema; stock restored | everything else | no (data of that schema gone) |
| containers stop | `bash scripts/stop.sh --with-db` | nothing | volume, `.run/` | yes |
| FULL RESET (destructive, opt-in) | `bash scripts/reset.sh --yes` | project containers, network, volume `phonerush-w02-pgdata` (ALL schemas), and the whole `.run/` folder (passwords, token, logs, results, dumps, JFR files) | `target/`, the sources | NO |

`reset.sh` does nothing without `--yes`. It stops both instances, runs `docker compose -p phonerush-w02 down -v`, and only if that
succeeded deletes `.run/` (the path is resolved with `pwd -P` and must equal `<project>/.run`; a symbolic link is refused). If
`down -v` fails the script exits 1 and leaves `.run/` untouched, because deleting the passwords while the volume survives would lock
you out of the database. It never touches another project's containers, images, volumes or networks.

When a full reset is the right answer: the init script failed on the first start (an empty-looking but initialised volume skips the
init scripts on the next start; item 32), the passwords no longer match the volume, a secret leaked into a log, or you simply want a
clean slate. When it is the wrong answer: stock needs resetting (use `seed.sh`), or you want to keep data (take a backup first,
section 10).

---

## 10. Backup and restore of the PostgreSQL volume

The data lives in the Docker named volume `phonerush-w02-pgdata`. This laboratory holds fictional data, so backups are practice for
production habits (consistent snapshot, tested restore, access control), not a need. Both procedures are GENERATED / NOT
EXECUTED: verify on the Mac before relying on them (Docker Desktop, PostgreSQL 16 and `pg_dump` behaviour). There is no WAL
archiving here, so point-in-time recovery is out of scope (see [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)).

Security: a dump contains reservations and cart rows (fictional shopper ids) and must be treated as internal; a volume archive
also contains the password verifiers of the roles. Backups are written under `.run/backups/` (inside the mode-700 `.run/` folder,
files mode 600 through `umask 077`, git-ignored) and deleted by `reset.sh --yes`.

### 10.1 Logical backup with `pg_dump` (recommended)

The database must be running. The commands run in a subshell so the exported passwords disappear afterwards; `pg_dump` runs INSIDE
the container as the application role, which owns the schema, using the same pattern as the scripts (password from the
container's own environment, no password on any command line). Verify on the Mac.

```bash
# working directory: week-02
( . scripts/lib.sh
  load_db_passwords
  mkdir -p .run/backups
  STAMP="$(date +%Y%m%d-%H%M%S)"
  dc exec -T db sh -c 'PGPASSWORD="$PHONERUSH_DB_PASSWORD" exec pg_dump -h 127.0.0.1 -U phonerush_app -d phonerush --schema=phonerush --clean --if-exists --no-owner' > ".run/backups/phonerush-$STAMP.sql"
  echo "backup_file=.run/backups/phonerush-$STAMP.sql" )
```

Check it (read-only; the counts are PREDICTED: five tables, two partial indexes):

```bash
# working directory: week-02
ls -l .run/backups
grep -c '^CREATE TABLE' .run/backups/phonerush-<stamp>.sql
grep -c '^CREATE .*INDEX' .run/backups/phonerush-<stamp>.sql
tail -n 3 .run/backups/phonerush-<stamp>.sql
```

Expected: file size above zero, five `CREATE TABLE`, the dump ending with the PostgreSQL "dump complete" comment. An empty file or an
`error:` line in the terminal means the dump failed: do not trust the file. To back up the baseline schema use `--schema=baseline`
and a different file name. The dump covers one schema at a time and does NOT include roles, the extension or the other schemas;
the `phonerush_test` schema is recreated by the tests and needs no backup.

### 10.2 Restore of the logical backup (destructive for the schema)

Restoring replaces the tables of schema `phonerush` (the dump was taken with `--clean --if-exists`). Stop the application first so
nothing writes while the tables are dropped, and take a fresh backup of the current state if you may want it back.

```bash
# working directory: week-02
bash scripts/stop.sh
bash scripts/db-up.sh
bash scripts/db.sh psql -- -q < ".run/backups/phonerush-<stamp>.sql"
bash scripts/db.sh invariants phonerush
bash scripts/start.sh
bash scripts/health.sh
```

`db.sh psql` is non-interactive when its input is redirected, so psql reads the dump from standard input with `ON_ERROR_STOP=1`;
the first error aborts the restore (a partly restored schema is then possible: repeat the restore, or `seed.sh` after start). After
a successful restore `inv_stock_ok=true` is required; a dump taken from the baseline schema restored into `phonerush` would
legitimately show `false`. The sequence of `stock_events` is restored with the dump (`setval` in the file; verify on the Mac).
Schema-qualified names in the dump make the search path irrelevant.

### 10.3 Volume-level copy (alternative, offline)

This copies the whole data directory of the stopped database, including all schemas, roles and extensions. It starts a small helper
container from a public image (network access for the first pull; image choice and behaviour: verify on the Mac), so use 10.1
unless you need the whole cluster.

```bash
# working directory: week-02
bash scripts/stop.sh --with-db
mkdir -p .run/backups
docker run --rm -v phonerush-w02-pgdata:/data:ro -v "$PWD/.run/backups":/backup alpine:3 tar czf /backup/pgdata-<stamp>.tar.gz -C /data .
bash scripts/db-up.sh
```

Restore is the reverse and replaces the whole cluster: stop with `--with-db`, then (DESTRUCTIVE: empties the data volume, double-check
the volume name) `docker run --rm -v phonerush-w02-pgdata:/data -v "$PWD/.run/backups":/backup alpine:3 sh -c 'find /data -mindepth 1 -delete && tar xzf /backup/pgdata-<stamp>.tar.gz -C /data'`, then `bash scripts/db-up.sh`. The restored cluster
carries the passwords of the time of the backup: keep the matching `.run/db-*-password` files (a backup is useless without the
password files it was taken under unless the volume is rebuilt with `reset.sh --yes`). The helper container name is not reused
and `--rm` removes it; no other container or volume is touched.

### 10.4 Restore test (the part people skip)

| Step | Check | Expected (PREDICTED) | Observed |
|---|---|---|---|
| backup taken | file exists, size above zero | five tables | |
| seed a known state | `bash scripts/seed.sh --stock 3`, reserve once | available 2, reserved 1 | |
| backup again, then `seed.sh --stock 3` | available 3, reserved 0 | | |
| restore the second backup | `db.sh invariants` | available 2, reserved 1, `inv_stock_ok=true` | |
| application sees it | `GET /inventory/PHONE-001` | `"available":2,"reserved":1` | |

---

## 11. Troubleshooting

### 11.1 Decision tree

```mermaid
flowchart TD
    A["Symptom"] --> B{"Does docker info answer?"}
    B -->|"no"| B1["Start Docker Desktop and wait, then retry the command"]
    B -->|"yes"| C{"Container phonerush-w02-db healthy?"}
    C -->|"no, absent"| C1["bash scripts/db-up.sh"]
    C -->|"no, exited or unhealthy"| C2["docker logs --tail 50 phonerush-w02-db"]
    C2 --> C3{"Init script error or password mismatch?"}
    C3 -->|"yes"| C4["bash scripts/reset.sh --yes (destroys the volume), then db-up.sh"]
    C3 -->|"no, port 20202 busy"| C5["find the owner with lsof, free it, db-up.sh"]
    C -->|"yes"| D{"curl /actuator/health UP on the app port?"}
    D -->|"no response"| D1{"Is the JVM running? bash scripts/health.sh"}
    D1 -->|"not running"| D2["tail -n 50 .run/logs/phonerush.log then start.sh"]
    D1 -->|"running"| D3["check the port in .run/port or PHONERUSH_PORT"]
    D -->|"UP"| E{"Which HTTP status?"}
    E -->|"503 db_busy"| F["pool exhausted or database down: pool.active in /admin/stats and db.sh activity"]
    E -->|"503 admission_rejected"| G["lane full: lane stats; wait or lower the load"]
    E -->|"504 deadline_exceeded"| H["deadline or statement timeout: db.sh locks, db.sh activity"]
    E -->|"409 out_of_stock"| I["expected after stock is gone: seed.sh --stock 3"]
    E -->|"401 or 503 admin_disabled"| J["wrong token, or instance not started by start.sh"]
    E -->|"404 on /lab"| K["start with --lab"]
    E -->|"500 internal_error"| L["grep SEVERE in the log; keep the request id from X-Request-Id"]
    E -->|"other 4xx"| M["read the error code in the body; section 5 tables"]
```

### 11.2 Symptom table

| Symptom | Likely cause | Check | Fix |
|---|---|---|---|
| `start.sh`: "Java 21 is required but found major version N" | wrong JDK on `PATH` | `java -version` | select a Java 21 JDK ([02-SETUP.md](02-SETUP.md)); the scripts never use `JAVA_HOME` |
| `start.sh`: "port N on 127.0.0.1 is already in use" | another process, or a stale instance | `lsof -nP -iTCP:N -sTCP:LISTEN` | `bash scripts/stop.sh`, or `--port` |
| `db-up.sh`: "docker compose up failed" | Docker Desktop not running | `docker info` | start Docker Desktop |
| `db-up.sh`: "port 20202 ... not the container" | local PostgreSQL on 20202 | `lsof` | stop it; the port is fixed |
| `db-up.sh`: "database is healthy but the application role could not log in" | init script failed on first start, or stale volume with older passwords | `docker logs phonerush-w02-db` | `bash scripts/reset.sh --yes`, then start again |
| `db-up.sh`: "did not become healthy within 90 seconds" | slow first start, low Docker memory, or crash | `docker logs --tail 50 phonerush-w02-db` | raise Docker memory; retry |
| application exits within 10 s of start; log shows authentication or connection failure | password mismatch or database down | `docker inspect --format '{{.State.Health.Status}}' phonerush-w02-db` | start the database; reset if the volume is stale |
| application exits at start naming a property | invalid value (`ttl-seconds`, `interval-ms`, `batch`, modes, lane values) or `unsafe`/`unbounded` without lab mode | the first ERROR lines of the log | correct the value or add `--lab` |
| `start.sh`: "did not become ready within 90 seconds" | slow machine, port clash after the check, bad option | last 25 log lines (printed) | fix the cause; first Maven build may be slow |
| the build fails (`start.sh` runs Maven) | Boot 4.0.0 or Spring 7 API assumption wrong (O-29), no network | the Maven error | record it in [17-VERIFICATION.md](17-VERIFICATION.md); do not patch silently |
| `/admin/*` answers 401 | wrong token file (a second `start.sh` regenerated it) | `ls -l .run/admin-token` and restart order | use the scripts; restart the instance |
| `/admin/*` answers 503 `admin_disabled` | token empty | how it was started | start through `start.sh` |
| 503 `db_busy` under load | pool exhausted (`pool.active` equals `pool.max`, `pool.pending` above 0), or database stopped | `/admin/stats`, `db.sh activity` | reduce load, raise the pool within the database limit, shorten holds; for lab runs it is the expected result (S02-08) |
| 503 `admission_rejected` | lane queue full or wait above `max-wait-ms` | lane `rejectedQueueFull` / `rejectedWaitTimeout` | expected shedding; a cold first burst needs `--checkout-max-wait-ms 5000` (item 9) |
| 504 `deadline_exceeded` | `X-Deadline-Ms` or statement timeout | request headers; `db.sh locks` | raise the deadline; look for a lock wait |
| occasional 503 `db_busy` with `Retry-After` right after a checkout of the same shopper and an expiry | lock-order deadlock victim (item 18, OPEN) | `docker logs phonerush-w02-db` for "deadlock detected" (about 1 s) | retry; known limitation |
| `409 out_of_stock` for everyone | stock is 0 | `db.sh invariants` | `bash scripts/seed.sh --stock 3` |
| `409 reservation_expired` on confirm | TTL passed | `GET /reservations/<id>` status | reserve again with a new key (an old key replays the EXPIRED row, item 24) |
| `inv_stock_ok=false` on the normal instance | a real defect, or the baseline schema was inspected | `db.sh invariants phonerush` vs `baseline` | on the baseline it is expected; on the normal instance record it as an incident ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)) |
| a scenario behaves like a different pool or TTL | a value in `.env` or the shell leaked (item 19) | the `effective ...` lines | remove or override it |
| tests fail loudly: "database ... not reachable" | database stopped, wrong password variable | `bash scripts/db-up.sh`; run through `test.sh` | use `test.sh` (it sets the variables) |
| `reset.sh` exits 1 after `down -v` failed | Docker not running | the message | start Docker Desktop and run it again; `.run/` was intentionally kept |
| JFR or `jfr.sh pinned` output differs from the documented shape | JDK output format | `jfr print` by hand | adjust by hand; checks C-06, C-20 |
| stray file `scripts/reset.sh.x` | generation leftover (O-33) | `ls scripts` | ignore; it is not executed by anything |

### 11.3 What to collect for an incident (without leaking secrets)

1. the failing request: method, path, status, the `X-Request-Id` header, the error body;
2. `bash scripts/health.sh` output (it contains pool and lane gauges, no secrets);
3. `bash scripts/db.sh activity` and `bash scripts/db.sh locks`;
4. `bash scripts/thread-dump.sh` (the file is internal);
5. the last 100 lines of `.run/logs/phonerush.log` and `docker logs --tail 100 phonerush-w02-db`.

Do NOT collect or share: anything from `.run/` other than logs and results, `*.jfr`, heap dumps, `docker inspect` output (it contains
both database passwords). Write the findings into [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) style: timeline, impact,
cause, fix, prevention.

---

## 12. Cleanup

| Goal | Command | Notes |
|---|---|---|
| free ports and memory, keep data | `bash scripts/stop.sh --with-db` | data volume and `.run/` kept |
| remove generated state and the database | `bash scripts/reset.sh --yes` | destructive; deletes `.run/` including secrets and backups |
| remove build output | `rm -r target` (working directory `week-02`; or `mvn clean`) | the next `start.sh` rebuilds; the scripts never delete `target/` |
| remove the database image | `docker image rm postgres:16` | optional; only when no other project on the machine uses `postgres:16`; verify on the Mac with `docker ps -a` first |
| remove a stray local env file | `rm .env` | contains no secrets by design |
| confirm nothing of this project remains | `docker ps -a --filter name=phonerush-w02` and `docker volume ls --filter name=phonerush-w02` | both empty after a full reset (verify on the Mac) |

No script here runs `docker system prune`, `docker volume prune` or removes anything outside the `phonerush-w02` project.

---

## 13. Daily checklist

| When | Item | Command | Observed |
|---|---|---|---|
| start of session | Docker Desktop running | `docker info` | |
| | database healthy | `bash scripts/db-up.sh` | |
| | application up | `bash scripts/start.sh` (or `health.sh` if already running) | |
| | known state | `bash scripts/seed.sh --stock 3` | |
| | invariant holds | `bash scripts/db.sh invariants` | |
| during | check the `effective` lines after each start | terminal | |
| | no scenario and test run at once | | |
| end of session | stop | `bash scripts/stop.sh --with-db` | |
| | secrets: nothing copied out of `.run/` | | |
| when finished with the week | full cleanup | `bash scripts/reset.sh --yes` | |
