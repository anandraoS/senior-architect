# 08 - Runbook (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Every command was written by reading the scripts; every response, log line and number below is PREDICTED (read from the code) or ILLUSTRATIVE (an invented example value such as a UUID, a pid or a timestamp).
Nothing was started, so nothing here has been observed. Commands that depend on macOS, Docker Desktop, PostgreSQL 16, MongoDB 7, JDK output formats or Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 behaviour are marked "verify on the Mac"
and name a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)). The whole MongoDB variant is UNVERIFIED wherever it appears. All data is fictional and all money is simulated.

Related: configuration keys and flags are in [07-CONFIGURATION.md](07-CONFIGURATION.md), the code behind each response in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), the formulas behind the timeouts in [05-NOTES.md](05-NOTES.md),
the scenarios in [09-SCENARIOS.md](09-SCENARIOS.md), the test strategy in [10-TESTING.md](10-TESTING.md), the first-time setup in [02-SETUP.md](02-SETUP.md) and the incident write-ups in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

Contents: 1 Conventions, 2 Bootstrap, 3 Start order and readiness, 4 Sample requests with predicted responses, 5 Logs, 6 Database tools (db.sh), 7 Scenarios and tests, 8 Load, thread dumps and JFR,
9 Stop and reset, 10 Backup and restore (verify on the Mac), 11 Troubleshooting tree, 12 Symptom table, 13 Daily checklist.

---

## 1. Conventions

- Working directory is `week-03` unless a block says otherwise. The folder name of the curriculum contains a space, so quote it:

```bash
# working directory: anywhere (adjust to where the folder was copied)
cd "$HOME/Downloads/senior -architect/senior-architect/week-03"
```

- Scripts are invoked as `bash scripts/<name>.sh` (no execute bit needed). Everything is bound to `127.0.0.1`: application 20301, PostgreSQL 20302, MongoDB 20303 (Compose profile `mongo`, UNVERIFIED). One application instance at a time.
- Money is a `long` of minor units of INR: `1000000` = INR 10,000.00; the standard transfer `50000` = INR 500.00; the two-account fixture totals `2000000`.
- Base URL in every example: `http://127.0.0.1:20301`. If you started with `--port N`, replace the port (the scripts read `.run/port` by themselves).
- The admin token is NEVER put on a command line. The only pattern used here is curl's stdin configuration, the same as `curl_with_token` in `scripts/lib.sh`:

```bash
# working directory: week-03
TOKEN="$(cat .run/admin-token)"
printf 'header = "X-Admin-Token: %s"\n' "$TOKEN" | curl -sS -K - http://127.0.0.1:20301/admin/stats
unset TOKEN
```

  `printf` is a shell builtin, so the token is in no process argument list that `ps` can show (verify on the Mac, check C-17). Never echo `$TOKEN`, never paste it into a ticket or a chat.
- Idempotency keys in the examples (`rb-demo-0001` and so on) must be 8 to 64 characters of `[A-Za-z0-9_-]` and are valid only once per fixture reset: a key stays in `transfers` until the fixture is reset (17 section 8 item 18).
- "PREDICTED" means read from the code, not observed. Replace the prediction by what you see and record any difference in [17-VERIFICATION.md](17-VERIFICATION.md).

---

## 2. Bootstrap

First-time preparation is in [02-SETUP.md](02-SETUP.md). The short form, each line with its expected result:

```bash
# working directory: week-03
java -version 2>&1 | sed -n '1p'      # the first line must show version "21..." (the scripts parse the major version and refuse anything else)
mvn -v | sed -n '1p'                  # Maven 3.9.x on Java 21 (only needed to build and test; no wrapper is committed)
docker version --format '{{.Server.Version}}'     # Docker Desktop must be running
docker compose version                # the Compose v2 plugin is required
command -v curl openssl               # curl is required; openssl is optional (the token falls back to /dev/urandom)
```

Optional, once: generate the Maven wrapper so builds are reproducible (verify on the Mac; needs internet):

```bash
# working directory: week-03
mvn -N wrapper:wrapper -Dmaven=3.9.9
```

Optional: `cp env.example .env` to set `POCKETBANK_PORT`, `POCKETBANK_HEAP`, `POCKETBANK_POOL_SIZE` (section "The .env file" in [07-CONFIGURATION.md](07-CONFIGURATION.md)). `.env` never holds a secret.

Make sure the environment is clean before running Maven yourself (the scripts scrub it, a direct `mvn` does not):

```bash
# working directory: week-03
env | grep -E '^(POCKETBANK_|SERVER_|SPRING_|MANAGEMENT_|PB_)' || echo "clean"
```

PREDICTED: prints `clean`. The first build and the first test run need internet access for Maven (dependency download); the Docker images `postgres:16` (and `mongo:7` for the Mongo variant) are pulled at the first `db-up.sh`.

---

## 3. Start order and readiness

The order is always: database, application, (optional) fixture reset. `start.sh` runs `db-up.sh` itself, so one command is enough; the three steps are shown separately to explain what each does.

### 3.1 db-up.sh (database container)

```bash
# working directory: week-03
bash scripts/db-up.sh
```

PREDICTED stderr lines (pass or fail with a clear message; first run also pulls the image):

```text
[pocketbank] generated db-admin-password (mode 600; never printed)
[pocketbank] generated db-app-password (mode 600; never printed)
[pocketbank] starting the database: docker compose -p pocketbank-w03 up -d db
[pocketbank] database ready: 127.0.0.1:20302 database pocketbank (container pocketbank-w03-db, schemas pocketbank, pocketbank_test)
```

On the first start with an empty volume the image runs `db/init/10-roles-and-schemas.sh` (role `pocketbank_app`, schemas `pocketbank` and `pocketbank_test`). The script then proves the application role can log in over TCP to the service name `db`
(verify on the Mac, check C-02). The passwords live in `.run/` until `bash scripts/reset.sh --yes` (17 section 8 item 73).

MongoDB variant (UNVERIFIED, checks C-13 and C-14): `bash scripts/db-up.sh --mongo` additionally generates the Mongo secrets, starts the `mongo` profile and waits up to 150 s until replica set `rs0` reports PRIMARY.

### 3.2 start.sh (application)

```bash
# working directory: week-03
bash scripts/start.sh                      # default mode: secure defaults, lab off
bash scripts/start.sh --lab                # lab mode: /lab/** and the flawed lab options exist
bash scripts/start.sh --persistence jpa    # comparison adapter (lab optional)
```

The script builds `target/pocketbank.jar` when it is missing or older than `src/main` or `pom.xml` (needs Maven; verify on the Mac, check C-01), prints the effective settings with their sources (section "Effective-value log lines" in
[07-CONFIGURATION.md](07-CONFIGURATION.md)), starts the JVM in the background with a NEW admin token, and waits up to 90 s for `/actuator/health`.
PREDICTED last lines: `ready: http://127.0.0.1:20301  (pid <pid>, log .run/logs/pocketbank.log)` and `admin token file: .run/admin-token (mode 600; never printed; ...)`.
On failure it prints the last 25 log lines and stops the half-started JVM.

### 3.3 Seeding

The application seeds the fixture itself at start-up ONLY when the `accounts` table is empty (log line `fixture seeded: accounts=2 ...`): ACC-A "Asha Rao" and ACC-B "Bala Iyer", 1000000 each. A restart never resets balances
(log line `fixture already present, left unchanged`). To return to a known state between experiments:

```bash
# working directory: week-03
bash scripts/seed.sh                                  # 2 accounts, 1000000 each (defaults)
bash scripts/seed.sh --accounts 5 --balance 2000000   # ACC-A..ACC-E at INR 20,000.00 each
```

PREDICTED output of the default call:

```text
seed_url=http://127.0.0.1:20301
seed_accounts=2
seed_balance_minor=1000000
seed_total_minor=2000000
{"accounts":2,"balanceMinor":1000000,"totalMinor":2000000}
```

`seed.sh` truncates the ledger and the transfers of THIS schema, which also frees every idempotency key. It needs the running application (admin token from `.run/admin-token`, sent over stdin).

### 3.4 Readiness

```bash
# working directory: week-03
bash scripts/health.sh
```

PREDICTED output:

```text
base_url=http://127.0.0.1:20301
database_container=true
GET /actuator/health -> {"status":"UP"}
health=UP
GET /accounts -> [{"id":"ACC-A","holder":"Asha Rao","currency":"INR","balanceMinor":1000000,"version":0},{"id":"ACC-B","holder":"Bala Iyer","currency":"INR","balanceMinor":1000000,"version":0}]
GET /audit/reconciliation -> {"ok":true,"totalBalanceMinor":2000000,"totalOpeningMinor":2000000,"totalOk":true,"ledgerEntries":0,"unpairedTransfers":0,"accounts":[{"id":"ACC-A","balanceMinor":1000000,"openingMinor":1000000,"creditsMinor":0,"debitsMinor":0,"expectedMinor":1000000,"ok":true},{"id":"ACC-B","balanceMinor":1000000,"openingMinor":1000000,"creditsMinor":0,"debitsMinor":0,"expectedMinor":1000000,"ok":true}]}
GET /admin/stats -> {"persistence":"jdbc","pool":{"active":0,"idle":10,"pending":0,"total":10,"max":10},"transfers":{"attempts":0,"committed":0,"replayed":0,"retries":0,"insufficientFunds":0,"serializationFailures":0,"deadlocks":0,"versionConflicts":0,"lockTimeouts":0,"mongoTransient":0,"exhausted":0,"injectedFailures":0}}
HEALTHY
```

Exit status 0 means HEALTHY, 1 means UNHEALTHY with a hint. The pool figures (`idle` 10, `total` 10) assume the fixed-size pool of 10 has warmed up (minimum idle equals the maximum); a pool that is still filling shows smaller numbers (verify on the Mac, Hikari 7).

Readiness is three facts, not one: the JVM answers `/actuator/health` UP; the database container is `true`; the account list contains an account. The health endpoint can answer UP slightly before the start-up seeding listener has run on a brand-new empty database
(observation O-82 in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), UNVERIFIED ordering): if the very first `GET /accounts` returns an empty list or a 404, wait a second and repeat, or run `bash scripts/seed.sh`.

---

## 4. Sample requests with predicted responses

Run these against a freshly seeded default instance. Replace the example keys when you repeat a step after a reset. Status lines and bodies are PREDICTED; UUIDs and timestamps are ILLUSTRATIVE. The error body is always
`{"status":N,"error":"<code>","message":"<text>"}`; the tests assert status and code, not the message text, except where the text is quoted below because it is fixed in code.

### 4.1 Reads

```bash
# working directory: week-03
curl -sS http://127.0.0.1:20301/actuator/health
curl -sS http://127.0.0.1:20301/accounts
curl -sS http://127.0.0.1:20301/accounts/ACC-A
curl -sS "http://127.0.0.1:20301/accounts/ACC-A/ledger?limit=5"
curl -sS http://127.0.0.1:20301/audit/reconciliation
```

PREDICTED (fresh fixture): `{"status":"UP"}`; the two-account list shown in section 3.4; `{"id":"ACC-A","holder":"Asha Rao","currency":"INR","balanceMinor":1000000,"version":0}`; `[]` for the ledger (no entries yet);
and reconciliation `{"ok":true,"totalBalanceMinor":2000000,"totalOpeningMinor":2000000,"totalOk":true,"ledgerEntries":0,"unpairedTransfers":0,"accounts":[{"id":"ACC-A","balanceMinor":1000000,"openingMinor":1000000,"creditsMinor":0,"debitsMinor":0,"expectedMinor":1000000,"ok":true},{"id":"ACC-B","balanceMinor":1000000,"openingMinor":1000000,"creditsMinor":0,"debitsMinor":0,"expectedMinor":1000000,"ok":true}]}`.

### 4.2 A healthy transfer, then a replay

```bash
# working directory: week-03
curl -sS -i -X POST http://127.0.0.1:20301/transfers \
  -H 'Idempotency-Key: rb-demo-0001' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
```

PREDICTED: `HTTP/1.1 201` and

```json
{"transferId":"3f2b8c1e-5d4a-4e7b-9a10-0c6d2e8f4b11","from":"ACC-A","to":"ACC-B","amountMinor":50000,"fromBalanceMinor":950000,"toBalanceMinor":1050000,"replayed":false,"attempts":1}
```

Run the same command again (same key, same body). PREDICTED: `HTTP/1.1 200` with the same `transferId`, `"replayed":true`, balances unchanged (950000 and 1050000), and no new ledger lines. A replay is not counted as a new commit in `/admin/stats` (counter `replayed`).

Ledger of the source account after the first call (ids ILLUSTRATIVE; the DEBIT line is inserted before the CREDIT line, so its id is smaller):

```bash
# working directory: week-03
curl -sS "http://127.0.0.1:20301/accounts/ACC-A/ledger?limit=5"
```

```json
[{"id":1,"transferId":"3f2b8c1e-5d4a-4e7b-9a10-0c6d2e8f4b11","accountId":"ACC-A","direction":"DEBIT","amountMinor":50000,"balanceAfterMinor":950000,"createdAt":"2026-12-07T09:00:00.123456Z"}]
```

Reconciliation afterwards: `ok` true, `ledgerEntries` 2, `unpairedTransfers` 0, ACC-A `debitsMinor` 50000 and `expectedMinor` 950000, ACC-B `creditsMinor` 50000 and `expectedMinor` 1050000, totals 2000000.

### 4.3 Business and validation errors

| Request (all `POST /transfers` with the headers above unless noted) | PREDICTED status and `error` | Meaning |
|---|---|---|
| same key `rb-demo-0001`, body amount `60000` | 422 `idempotency_key_reused` | the key is bound to another body; nothing moved |
| new key, `"amountMinor":5000000` from ACC-A | 422 `insufficient_funds`, message `the source account does not hold enough money; nothing was moved` | nothing is stored, so a repeat is evaluated again |
| new key, `"from":"ACC-Z"` | 404 `unknown_account`, message `the account does not exist` | checked before any write |
| no `Idempotency-Key` header | 400 `invalid_request`, message `the Idempotency-Key header is required` | |
| key `short` (5 characters) | 400 `invalid_request`, message `Idempotency-Key must be 8-64 characters of A-Z a-z 0-9 _ -` | |
| `"amountMinor":0` or `-5` or `100000001` | 400 `invalid_request` | amount range is 1..100000000 |
| `"amountMinor":12.5` or `"500"` or `1e3` | 400 `invalid_request`, message `amountMinor must be an integer number of minor units` | strict integer (relies on Jackson 3 number types: verify on the Mac, C-04) |
| `"from":"ACC-A","to":"ACC-A"` | 400 `invalid_request`, message `from and to must be different accounts` | |
| empty body | 400 `invalid_request` | |
| `GET /transfers` | 405 `method_not_allowed` | standard error shape |
| `GET /nope` | 404 `not_found` | no whitelabel page |
| `GET /lab/persistence` (lab mode off) | 404 `not_found` | `/lab/**` does not exist in default mode |
| `GET /accounts/ACC-A/ledger?limit=0` or `?limit=` | 400 `invalid_request` | limit is 1..200 (default 20) |

### 4.4 Admin endpoints (token over stdin)

```bash
# working directory: week-03
TOKEN="$(cat .run/admin-token)"
printf 'header = "X-Admin-Token: %s"\n' "$TOKEN" | curl -sS -K - http://127.0.0.1:20301/admin/stats
printf 'header = "X-Admin-Token: %s"\n' "$TOKEN" | curl -sS -K - -X POST http://127.0.0.1:20301/admin/stats/reset
printf 'header = "X-Admin-Token: %s"\n' "$TOKEN" | curl -sS -K - -X POST \
  "http://127.0.0.1:20301/admin/fixture/reset?balanceMinor=1000000&accounts=2&confirm=RESET-POCKETBANK"
unset TOKEN
```

PREDICTED: `/admin/stats` returns

```json
{"persistence":"jdbc","pool":{"active":0,"idle":10,"pending":0,"total":10,"max":10},"transfers":{"attempts":2,"committed":1,"replayed":1,"retries":0,"insufficientFunds":0,"serializationFailures":0,"deadlocks":0,"versionConflicts":0,"lockTimeouts":0,"mongoTransient":0,"exhausted":0,"injectedFailures":0}}
```

(after the two calls of section 4.2; the counters count from the last reset or restart). The stats reset returns `{"reset":true}`. The fixture reset returns `{"accounts":2,"balanceMinor":1000000,"totalMinor":2000000}`; `confirm` must be exactly `RESET-POCKETBANK`
(otherwise 400 `invalid_request`), and the reset empties the ledger and the transfers of this schema.

Authentication outcomes (PREDICTED): no token or a wrong token gives 401 `unauthorized` (message `missing or invalid admin token`), and an application started with an empty token gives 503 `admin_disabled` to everyone,
even to a caller that presents a token. Authentication is checked before any parameter, so a malformed number cannot produce a 400 before the 401.

### 4.5 Lab endpoints (start with `--lab`)

```bash
# working directory: week-03
bash scripts/stop.sh && bash scripts/start.sh --lab
curl -sS http://127.0.0.1:20301/lab/persistence
curl -sS -i -X POST http://127.0.0.1:20301/lab/transfers \
  -H 'Idempotency-Key: rb-lab-0001' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"strategy":"PESSIMISTIC","isolation":"READ_COMMITTED","lockOrder":"ID"}'
curl -sS -i -X POST http://127.0.0.1:20301/lab/transfers \
  -H 'Idempotency-Key: rb-lab-0002' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"failAt":"AFTER_DEBIT"}'
```

PREDICTED: `/lab/persistence` returns `{"persistence":"jdbc","supportedStrategies":["CONDITIONAL_UPDATE","PESSIMISTIC","OPTIMISTIC","UNSAFE_READ_MODIFY_WRITE"],"supportsNonTransactional":false}`.
The second call returns 201 with the transfer fields plus `"strategy":"PESSIMISTIC","isolation":"READ_COMMITTED","lockOrder":"ID"`. The third returns 500 `injected_failure` with message `injected failure; all legs rolled back`; afterwards both balances are unchanged
(the debit was rolled back) and no ledger line exists for `rb-lab-0002`.

Isolation probe (needs pool size 3 or more; each non-repeatable-read run leaves a one-unit transfer behind, 17 section 8 item 63):

```bash
# working directory: week-03
curl -sS "http://127.0.0.1:20301/lab/isolation-probe?scenario=non-repeatable-read&isolation=READ_COMMITTED"
curl -sS "http://127.0.0.1:20301/lab/isolation-probe?scenario=non-repeatable-read&isolation=REPEATABLE_READ"
curl -sS "http://127.0.0.1:20301/lab/isolation-probe?scenario=write-skew&isolation=READ_COMMITTED"
curl -sS "http://127.0.0.1:20301/lab/isolation-probe?scenario=write-skew&isolation=SERIALIZABLE"
```

PREDICTED fields of each answer: `scenario`, `isolation`, `observations` (an object), `anomalyObserved`, `secondTransaction`. Read committed non-repeatable read: `anomalyObserved` true with `firstRead` and `secondRead` differing by 1 (invented balances, for example 1000000 then 1000001).
Repeatable read: `anomalyObserved` false with equal reads. Write skew at READ_COMMITTED (and at REPEATABLE_READ): both transactions commit, `anomalyObserved` true, `finalSum` -100 (J1 = J2 = 100, each subtracts 150 after reading the sum 200).
Write skew at SERIALIZABLE: `anomalyObserved` false, `secondTransaction` `aborted_40001`, `finalSum` 50. Verify on the Mac (PostgreSQL behaviour). Errors: 400 `probe_needs_pool` with a pool below 3, 400 `invalid_request` for an unknown scenario or isolation.

Statement timing (needs `bash scripts/seed-plan-lab.sh` first, section 6):

```bash
# working directory: week-03
curl -sS "http://127.0.0.1:20301/lab/statement?account=PL-0007&variant=unindexed&limit=20"
curl -sS "http://127.0.0.1:20301/lab/statement?account=PL-0007&variant=indexed&limit=20"
```

PREDICTED shape: `{"variant":"unindexed","account":"PL-0007","rows":20,"serverNanos":<number>}`; both variants return 20 rows (100 rows per account); `serverNanos` includes the JDBC round trip and is NOT predicted here
(record it in the blank table of [11-PERFORMANCE.md](11-PERFORMANCE.md)). Without the plan tables: 404 `plan_lab_not_seeded`.

---

## 5. Logs

The JVM writes stdout and stderr to `.run/logs/pocketbank.log` (appended across starts, never rotated: delete it with `reset.sh --yes`). Each script's own messages go to the terminal (stderr) with the prefix `[pocketbank]`.

```bash
# working directory: week-03
tail -n 50 .run/logs/pocketbank.log                      # recent lines
grep 'effective settings' .run/logs/pocketbank.log       # what the JVM bound (proof for relaxed binding, check C-19)
grep -E 'exhausted|unavailable|timed out|cancelled' .run/logs/pocketbank.log    # the WARNING lines of section 5.1
grep -c 'unexpected error' .run/logs/pocketbank.log      # SEVERE lines: the only ones with a stack trace
docker logs --tail 50 pocketbank-w03-db                  # PostgreSQL server log (verify on the Mac)
```

### 5.1 Lines worth knowing

| Line (text fixed in code) | Level | Client saw |
|---|---|---|
| `effective settings: persistence=jdbc strategy=CONDITIONAL_UPDATE isolation=READ_COMMITTED lockOrder=ID lab=false maxAttempts=5 txTimeoutSeconds=5` | INFO | n/a (start-up) |
| `fixture seeded: accounts=...` or `fixture already present, left unchanged` | INFO | n/a |
| `transfer attempts exhausted after 5 attempts, last cause: DEADLOCK` (or SERIALIZATION, VERSION_CONFLICT, LOCK_TIMEOUT, MONGO_TRANSIENT) | WARNING | 503 `try_again` |
| `request <id>: retry attempts exhausted, kind=...` | WARNING | the same event with the request id |
| `database connection unavailable: <ExceptionName>` | WARNING | 503 `db_busy` |
| `statement or transaction timed out: <ExceptionName>` or `statement cancelled (57014)` | WARNING | 504 `deadline_exceeded` |
| `retryable database failure outside the retry loop: <KIND>` | WARNING | 503 `db_busy` |
| `unexpected error, request <id>` + stack trace | SEVERE | 500 `internal_error` (no detail in the body) |

`<id>` is the `X-Request-Id`: send your own (`[A-Za-z0-9_-]{1,64}`) with `-H 'X-Request-Id: rb-trace-001'` and find the same id in the log line and in the response header. The application never logs SQL text, constraint names, the admin token or a password.

### 5.2 PostgreSQL log lines (verify on the Mac, check C-07)

With `log_lock_waits=on` and `deadlock_timeout=500ms` the database logs `process N still waiting for ShareLock on transaction M after 500.xxx ms` for every lock wait longer than 500 ms, and
`deadlock detected` with `Process A waits for ... blocked by process B` for a victim (SQLSTATE 40P01). These lines are the evidence for S03-06 and S03-10; no scenario collects them automatically (17 section 8 item 54).

---

## 6. Database tools (db.sh)

All subcommands run `psql` or `mongosh` INSIDE the project's own containers; no database password is on a host command line (the wrapper `dc_exec_psql` reads it from the container's own environment). Schemas are whitelisted: `pocketbank`, `pocketbank_test`.

```bash
# working directory: week-03
bash scripts/db.sh psql                                   # interactive psql (needs a terminal), search_path pocketbank
bash scripts/db.sh psql -- -c 'SELECT id, balance_minor, version FROM accounts ORDER BY id'
bash scripts/db.sh psql --schema pocketbank_test -- -c 'SELECT count(*) FROM transfers'
bash scripts/db.sh activity
bash scripts/db.sh invariants
bash scripts/db.sh locks
bash scripts/seed-plan-lab.sh
bash scripts/db.sh plan
bash scripts/db.sh mongo -- 'printjson(db.accounts.find().toArray())'      # UNVERIFIED (C-13)
```

| Subcommand | What it shows | PREDICTED output keys and pitfalls |
|---|---|---|
| `psql [--schema S] [-- args]` | a session as role `pocketbank_app` over TCP to `db` inside the container (password verified) | the session does NOT get `statement_timeout` or `lock_timeout` (they are set by the application's pool); `-v ON_ERROR_STOP=1` is on; do not put a secret in the SQL text: it is visible in the container's process list |
| `activity` | `pg_stat_activity` of database `pocketbank`: pid, app, state, wait event, running time, first 80 characters of the query | trailing keys `app_connections=N` (the pool size once warm: 10 by default), `active_sessions=N`, `waiting_sessions=N` (sessions with `wait_event_type = 'Lock'`; NOT the same definition as in `locks`, 17 section 8 item 76) |
| `invariants [S]` | SQL checks of INV-TOTAL, INV-LEDGER, INV-PAIRED, INV-NONNEG | prints `schema=`, `accounts=`, `transfers=`, one `PASS` or `FAIL` line per invariant, then `inv_total_ok=`, `inv_ledger_ok=`, `inv_paired_ok=`, `inv_nonneg_ok=`; exit 1 when one fails; refuses an empty schema (`no accounts`) |
| `plan [S]` | `EXPLAIN (ANALYZE, BUFFERS)` of the statement query on `plan_entries_noidx` and `plan_entries_idx` | PREDICTED: `Seq Scan` for the table without an index, an `Index Scan`/`Index Only Scan`-style node for the indexed one; the planner's choice can vary (UNVERIFIED, check C-10); execution times are not predicted |
| `locks` | waiting sessions with `pg_blocking_pids`, then `pg_locks` joined with `pg_stat_activity` | trailing keys `waiting_sessions=N` (sessions blocked by another pid) and `blocking_pids=LIST`; the right tool for row-lock contention (`jfr.sh locks` is not, 17 section 8 item 77) |
| `mongo [-- JS]` | `mongosh` inside the Mongo container, authenticated from JavaScript with the container's own environment | UNVERIFIED (check C-13); at most one JavaScript string, quoted; no secret in it |

`invariants` is the authoritative cross-check of the reconciliation endpoint: it also compares each ledger line's account with the transfer's `from_account` and `to_account` (17 section 8 item 69), which the endpoint does not.
Run it after every scenario or load run:

```bash
# working directory: week-03
bash scripts/db.sh invariants && echo "books balance"
```

PREDICTED on a healthy state: four `PASS` lines, four `...=true` keys, exit status 0. After S03-03 part A (the deliberate lost update) `inv_ledger_ok=false` is the expected finding.

---

## 7. Scenarios and tests

### 7.1 Scenarios

```bash
# working directory: week-03
bash scripts/run-scenario.sh list                # id and title of S03-01 .. S03-12
bash scripts/start.sh && bash scripts/run-scenario.sh S03-01      # a dependent scenario needs the right running mode
bash scripts/run-scenario.sh S03-06              # a self-restarting scenario starts and restores the app itself
bash scripts/run-scenario.sh all                 # all twelve, prepared one by one, ends with a PASS / FAIL / SKIPPED table
```

| Kind | Scenarios | Preparation |
|---|---|---|
| dependent, default mode (lab also fine) | S03-01, S03-02, S03-04 | `bash scripts/start.sh` first |
| dependent, lab mode | S03-05, S03-07, S03-08, S03-09 | `bash scripts/start.sh --lab` first |
| self-restarting | S03-03, S03-06, S03-10, S03-11, S03-12 | none; they restart the app and restore default jdbc mode afterwards |

Exit status 2 means "precondition not met" (nothing asserted), 0 PASS or SKIPPED, 1 FAIL. S03-12 without the MongoDB container prints `scenario_result=SKIPPED assertions=0 failed=0` and is listed SKIPPED, never PASS (UNVERIFIED path: `bash scripts/db-up.sh --mongo` first, check C-13).
The final line of every scenario is `scenario_result=PASS|FAIL assertions=N failed=M`; PREDICTED total of fixed assertions across the twelve: 231 (S03-06 prints 17 fixed plus conditional ones). A PASS means the scripted assertions held on that run on that machine, not a performance claim.
Results are saved to `.run/results/last-S03-NN.txt`. Scenario S03-03 part A and the deadlock part of S03-06 are timing dependent (17 section 8 item 24): an observation that does not occur is printed as a finding, not asserted.

After a scenario that restarts the application, check that the default mode came back:

```bash
# working directory: week-03
cat .run/mode
bash scripts/health.sh
```

### 7.2 Tests

```bash
# working directory: week-03
bash scripts/test.sh              # PostgreSQL only
bash scripts/test.sh --mongo      # also the opt-in MongoDB contract class (UNVERIFIED, checks C-13, C-14)
```

PREDICTED: 161 declared test methods in 14 classes; 203 executions without Mongo (the Mongo class is SKIPPED, never counted as passed) and 247 with Mongo. Output is saved to `.run/results/test-<timestamp>.txt` and summarised by the Surefire lines;
the last line is `maven_exit_status=0` only when everything passed. The tests use the schema `pocketbank_test` of the same database, reset the fixture before each test, run sequentially in one JVM, and FAIL (never skip) when the database or its password is missing.
A first run needs internet for Maven. Compile errors surface here first (checks C-01, C-05, C-06, C-12; 17 section 8 items 22 and 57-59). The tests tolerate a 503 `db_busy` in the 40 to 60 thread cases (17 section 8 item 49).

---

## 8. Load, thread dumps and JFR

```bash
# working directory: week-03
bash scripts/load.sh --name reads -- --base http://127.0.0.1:20301 --path /accounts --users 50 --duration 15 --warmup 2
```

`load.sh` drives READ paths through the bounded `LoadGenerator` (loopback targets only, at most 200 users, duration 1..120 s) and saves the key=value output to `.run/results/load-reads-<timestamp>.txt`
(`sent`, `measured_completed`, `throughput_rps`, `status_<code>`, `p50_ms`, `p95_ms`, `p99_ms`, `timeouts`, ...). Transfers need a distinct key per request: use `TransferClient` (which generates them) through the scenarios or `run_client` from `lib.sh`.
Never send the admin token as an argument: the generator takes the NAME of an environment variable with `--token-env NAME`.

Thread dump of the running instance (diagnoses a stuck JVM; row-lock waits show as sessions in `db.sh locks`, not as blocked JVM threads):

```bash
# working directory: week-03
bash scripts/thread-dump.sh
```

PREDICTED output keys: `thread_dump_file=.run/dumps/threads-<timestamp>.txt`, `blocked_threads=N`, `runnable_threads=N`, `waiting_threads=N` (needs `jcmd` from the JDK 21; JDK output formats: verify on the Mac, check C-20).
Flight Recorder: `bash scripts/start.sh --jfr .run/pb.jfr` (environment event switched off) or `bash scripts/jfr.sh start .run/pb.jfr` on a running JVM (both switch the environment event off, 17 section 8 item 75, FIXED by reading, option syntax UNVERIFIED: still treat the file as sensitive),
then `bash scripts/jfr.sh dump .run/pb.jfr`, `bash scripts/jfr.sh summary .run/pb.jfr`, `bash scripts/jfr.sh locks .run/pb.jfr` (JVM monitors only). Treat every `.jfr` and every heap dump as sensitive; never share or commit one.

---

## 9. Stop and reset

| Goal | Command | Effect | Reversible |
|---|---|---|---|
| stop the application | `bash scripts/stop.sh` | SIGTERM, up to 25 s wait, SIGKILL only if needed, for the recorded `pocketbank.jar` pid only; database containers keep running | yes |
| stop everything | `bash scripts/stop.sh --with-db` | also `docker compose -p pocketbank-w03 --profile mongo stop`; volumes and data kept | yes (`db-up.sh`) |
| back to a known fixture | `bash scripts/seed.sh` | truncates ledger and transfers of the schema, re-creates the accounts | data in those tables is lost |
| wipe everything | `bash scripts/reset.sh --yes` | DESTRUCTIVE: stops the app and containers, removes the project's containers, network and the two named volumes, deletes `.run/` (passwords, token, logs, results, dumps, JFR files) | NO |

`reset.sh` is opt-in: without `--yes` it prints its header and refuses. It addresses Docker only with `-p pocketbank-w03` and the two volume names `pocketbank-w03-pgdata` and `pocketbank-w03-mongodata`; it never prunes anything else.
If `docker compose down -v` fails (for example Docker Desktop is not running) it stops with exit 1 and leaves `.run/` untouched, because deleting the passwords while the volume survives would lock you out (17 section 8 item 8).
Copy `.run/results/` elsewhere first if you want to keep measurements. `target/` and the sources are kept.

Typical sequences:

```bash
# working directory: week-03
bash scripts/stop.sh                          # end of the day: database stays up
bash scripts/stop.sh --with-db                # end of the week: free the memory of the containers
bash scripts/reset.sh --yes                   # start over completely (new passwords at the next db-up.sh)
```

---

## 10. Backup and restore (verify on the Mac)

The data is fictional, so a backup is a convenience for a long experiment, not a necessity. These commands are PREDICTED to work and have not been run: verify on the Mac (PostgreSQL 16, Docker Desktop). They use `docker exec` against the
named container, so no Compose interpolation is needed; the password is read from the container's own environment (`PB_DB_PASSWORD`) and is on no command line. The dump file contains the fictional accounts and ledger only; the files are created with `umask 077`.

Keep the dump OUTSIDE `.run/`: `reset.sh --yes` deletes that folder. The examples use `"$HOME/pocketbank-backup"` (choose any folder you control).

```bash
# working directory: week-03; the database container is running; stop the application first for a quiet dump
bash scripts/stop.sh
mkdir -p "$HOME/pocketbank-backup"
( umask 077; docker exec pocketbank-w03-db sh -c 'PGPASSWORD="$PB_DB_PASSWORD" exec pg_dump -h db -U pocketbank_app -d pocketbank --schema=pocketbank --no-owner --no-privileges' > "$HOME/pocketbank-backup/pocketbank.sql" )
wc -l "$HOME/pocketbank-backup/pocketbank.sql"
```

PREDICTED: a plain SQL file of a few hundred lines (tables, constraints, the append-only trigger functions, the data). `pg_dump` takes one consistent snapshot even while the application runs, but a quiet dump avoids a half-finished experiment.

Restore into an EMPTY schema only (otherwise the CREATE statements collide). The database passwords are regenerated by the reset, which is fine: the dump holds no password.

```bash
# working directory: week-03
bash scripts/reset.sh --yes                  # DESTRUCTIVE: empty volume, new passwords, .run/ deleted
bash scripts/db-up.sh                        # new volume, new passwords, init script runs again
docker exec -i pocketbank-w03-db sh -c 'PGPASSWORD="$PB_DB_PASSWORD" exec psql -h db -U pocketbank_app -d pocketbank -X' < "$HOME/pocketbank-backup/pocketbank.sql"
bash scripts/db.sh invariants
bash scripts/start.sh
```

PREDICTED: one error line `schema "pocketbank" already exists` (the init script created the schema; harmless, the rest continues because `ON_ERROR_STOP` is not set here), then the tables, data and triggers are created;
`invariants` prints four `PASS` lines; the application finds a non-empty `accounts` table, so it does not reseed (`fixture already present, left unchanged`). The restore does not bring back the Mongo variant: its data is disposable, recreate it with `bash scripts/seed.sh`
(UNVERIFIED path; there is no password-safe `mongodump` command in this project, and none is invented here).

---

## 11. Troubleshooting tree

```mermaid
flowchart TD
    S["Something is wrong"] --> Q1{"bash scripts/health.sh says HEALTHY?"}
    Q1 -->|"no: database_container is false or absent"| A1["Docker Desktop running? Run: bash scripts/db-up.sh"]
    Q1 -->|"no: health=DOWN"| Q2{"Is a JVM recorded? cat .run/pocketbank.pid and ps"}
    Q2 -->|"no JVM"| A2["Read the last lines of .run/logs/pocketbank.log, fix the cause, bash scripts/start.sh"]
    Q2 -->|"JVM alive but no answer"| A3["Wrong port? cat .run/port; bash scripts/thread-dump.sh; check the log for connection errors"]
    Q1 -->|"yes"| Q3{"What does the client see?"}
    Q3 -->|"503 db_busy"| Q4{"bash scripts/db.sh activity: app_connections equals pool and waiting_sessions above 0?"}
    Q4 -->|"yes"| A4["Pool or lock saturation: bash scripts/db.sh locks, look for a long gapMs request or a held lock, wait or restart"]
    Q4 -->|"no"| A5["Database unreachable or restarting: docker logs pocketbank-w03-db, bash scripts/db-up.sh"]
    Q3 -->|"503 try_again"| A6["Retry budget used up under contention: same Idempotency-Key is safe to retry; look for DEADLOCK or LOCK_TIMEOUT in the log"]
    Q3 -->|"504 deadline_exceeded"| A7["A statement or transaction exceeded 5 s: bash scripts/db.sh activity and locks; check for a held lock or an overloaded Docker VM"]
    Q3 -->|"422"| A8["Business outcome: insufficient_funds or idempotency_key_reused; not a fault"]
    Q3 -->|"401 or 503 admin_disabled"| A9["Token file stale or app started without the token: restart with bash scripts/start.sh and re-read .run/admin-token"]
    Q3 -->|"404 not_found on /lab"| A10["Lab mode is off: bash scripts/stop.sh then bash scripts/start.sh --lab"]
    Q3 -->|"500 internal_error"| A11["grep 'unexpected error' .run/logs/pocketbank.log for the stack trace with the request id"]
    Q3 -->|"numbers look wrong"| A12["bash scripts/db.sh invariants and GET /audit/reconciliation; compare ledger against balances"]
```

---

## 12. Symptom table

| Symptom | Likely cause | Diagnose | Fix |
|---|---|---|---|
| `start.sh`: `required command not found: java` or `Java 21 is required but found major version N` | wrong JDK on PATH | `java -version` | select a JDK 21 on PATH (the scripts never read or set `JAVA_HOME`) |
| `start.sh`: `port 20301 on 127.0.0.1 is already in use by something else` | another process on the port | `lsof -i :20301` (verify on the Mac) | stop it or `--port N` |
| `start.sh`: `the application is already running (pid N)` | an instance is recorded | `cat .run/mode` | `bash scripts/stop.sh` |
| `db-up.sh`: `port 20302 ... already in use by something that is not the pocketbank-w03-db container` | a local PostgreSQL on 20302 | `lsof -i :20302` | stop that service |
| `db-up.sh`: `the database is healthy but the application role could not log in` | volume initialised with older passwords (for example `.run/` deleted by hand) or the init script failed | `docker logs pocketbank-w03-db` | `bash scripts/reset.sh --yes`, then start again |
| `docker compose up failed` | Docker Desktop not running or compose v2 missing | `docker compose version` | start Docker Desktop |
| `could not translate host name "db"` in a psql helper | service name not resolvable (check C-02) | `bash scripts/db.sh psql -- -c 'select 1'` | see the comment in `lib.sh` `dc_exec_psql`; report on the Mac |
| JVM exits at start: `pocketbank.persistence must be one of jdbc, jpa, mongo` | bad value | log | use `--persistence jdbc|jpa|mongo` |
| JVM exits at start: `... retry.max-attempts must be 1..20` | `--max-attempts` 21..50 (17 section 8 item 72) | log | use 1..20 |
| JVM exits at start: `UNSAFE_READ_MODIFY_WRITE ... requires pocketbank.lab.enabled=true` | flawed default without lab | log | add `--lab` or change the strategy |
| JVM exits at start: `pocketbank.persistence=mongo needs the environment variable PB_MONGO_ROOT_PASSWORD` | Mongo started outside the script | log | use `bash scripts/start.sh --persistence mongo` (UNVERIFIED) |
| start-up hangs then fails (`initialization-fail-timeout` 10 s) | database not reachable or wrong password | `bash scripts/db.sh psql -- -c 'select 1'` | `bash scripts/db-up.sh`; if the login fails see above |
| `/accounts` returns `[]` right after the first start | start-up seeding not finished (O-82) or the table was emptied | repeat after 1 s | `bash scripts/seed.sh` |
| 503 `db_busy` under a burst | pool of 10 and 1 s connection timeout | `bash scripts/db.sh activity` | lower concurrency or run `--pool` larger; a bigger pool does not lift a hot-row ceiling ([05-NOTES.md](05-NOTES.md)) |
| 503 `try_again` | five attempts used up (deadlock, lock timeout, serialization or version conflict) | log line `transfer attempts exhausted ... last cause: KIND` | retry with the SAME key; reduce contention; in lab mode check `--lock-order` |
| 504 `deadline_exceeded` | a statement or transaction over 5 s | `db.sh locks`, `db.sh activity` | find the holder; wait or kill the holder session |
| a transfer takes about 3 s per attempt | waiting on a row lock held by another session | `db.sh locks` | end the holder (a psql session left open, a `gapMs` request) |
| 400 `probe_needs_pool` | pool smaller than 3 | `cat .run/mode` | restart with `--pool 3` or more |
| 401 `unauthorized` on an admin call | token read before a restart | `ls -l .run/admin-token` | re-read the file after every `start.sh` (a NEW token each start) |
| 503 `admin_disabled` | JVM started without the token variable (started by hand) | log | start through `bash scripts/start.sh` |
| `seed.sh`: `no PocketBank answers on ...` | application not running | `bash scripts/health.sh` | start it |
| `seed.sh`: `fixture reset ... failed: HTTP 400` | out-of-range option (accounts 2..20, balance 0..100000000) | message | correct the value |
| reconciliation `ok:false` after a scenario | expected after S03-03 part A or the S03-12 non-transactional run; unexpected otherwise | `db.sh invariants`, compare ledger and balances | `bash scripts/seed.sh`; if unexpected, report it (INV-LEDGER pinpoints the account) |
| `db.sh invariants`: `no accounts in schema` | empty schema | | start the app once or `bash scripts/seed.sh` |
| `db.sh plan`: `the plan query failed` | plan lab tables missing | | `bash scripts/seed-plan-lab.sh` |
| `/lab/statement`: 404 `plan_lab_not_seeded` | same | | same |
| `run-scenario.sh` exit 2 | wrong mode or no instance | the HINT lines | start the right mode, or use `all` |
| S03-12 `SKIPPED` | Mongo container not running | | `bash scripts/db-up.sh --mongo` (UNVERIFIED) |
| `test.sh` fails at once with a password or connection message | database not reachable or password file missing | | `bash scripts/db-up.sh` |
| Maven: `Could not resolve dependencies` | offline or a Boot 4.0.0 starter name wrong (check C-01) | the Maven output | go online; if a starter name is wrong, report it (C-01) |
| `target/pocketbank.jar` older than the sources warning | stale build | `start.sh` rebuilds | `bash scripts/_mvn.sh -q -Dmaven.test.skip=true package` |
| `stop.sh`: `pid N is not a pocketbank.jar process` | stale pid file after a reboot | | nothing: it removes the file and refuses to signal |
| `reset.sh`: `.run/ was NOT deleted` | `down -v` failed | Docker Desktop state | start Docker Desktop and run it again |
| many `Connection refused` after the Mac slept | container stopped (`restart: "no"`) | `docker ps -a` | `bash scripts/db-up.sh` |
| Docker Desktop slow or out of memory with Mongo | memory (check C-18) | Docker Desktop settings | stop Mongo: `bash scripts/stop.sh --with-db`, then `db-up.sh` without `--mongo` |

---

## 13. Daily checklist

Start of the day:

1. `cd` to `week-03` (quoted path); Docker Desktop running; `java -version` shows 21.
2. `bash scripts/db-up.sh` (or let `start.sh` do it); expect `database ready`.
3. `bash scripts/start.sh` (add `--lab` only for lab exercises); expect `ready: http://127.0.0.1:20301`.
4. `bash scripts/health.sh`: HEALTHY; `bash scripts/db.sh invariants`: four PASS lines.
5. `bash scripts/seed.sh` when you need a known fixture.

During work:

6. After every experiment: `bash scripts/db.sh invariants` and, when the numbers look odd, `bash scripts/db.sh locks`.
7. Copy interesting `.run/results/` files out before any reset; note observed values in the blank tables of [11-PERFORMANCE.md](11-PERFORMANCE.md) and [17-VERIFICATION.md](17-VERIFICATION.md) (replace predictions only with observations).
8. Keep one application instance; restart rather than stacking.

End of the day:

9. `bash scripts/stop.sh` (and `--with-db` to free memory); lab mode is never left on overnight.
10. Weekly or before sharing the folder: `bash scripts/reset.sh --yes` to delete `.run/` (passwords, token, logs, dumps, recordings). Never commit `.run/`, a `.jfr` or a heap dump.
