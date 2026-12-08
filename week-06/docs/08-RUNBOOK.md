# 08 - Runbook (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. Every command below was written from the scripts, the four applications and the scenarios; none was run. Every "expected" output is PREDICTED or ILLUSTRATIVE (the exact wording of log lines and of message texts is the code's, and the code was never started). Anything that depends on macOS, Docker, PostgreSQL, Maven resolution, ArchUnit 1.4.1 or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour is marked "verify on the Mac" and points at a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)). Timings and sizes are not predicted: the tables for them are BLANK.

This runbook says HOW to operate the lab. It does not rank the four architectures and makes no claim about speed: the drills show what each style does with the same request, and the scenarios assert the same observable behaviour. Related: [02-SETUP.md](02-SETUP.md) (first install), [07-CONFIGURATION.md](07-CONFIGURATION.md) (every key, flag and variable), [09-SCENARIOS.md](09-SCENARIOS.md) (what each scenario proves), [10-TESTING.md](10-TESTING.md) (the test suites), [12-SECURITY.md](12-SECURITY.md) (why the lab is loopback-only), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) (failure stories), foundation background [LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).
"Known defect N" means "[17 section 8](17-VERIFICATION.md) item N".

Contents: 1 Conventions, 2 Bootstrap, 3 Build, start, readiness and stop, 4 Running all four side by side, 5 The database up and down, 6 Lab mode, 7 Failure-injection drill, 8 Reading /lab/info, 9 A normal transfer and a replay by hand, 10 Running the scenarios, 11 Running the tests and the Compare tool, 12 What resets what, 13 Troubleshooting, 14 Routine procedures, 15 BLANK evidence tables.

---

## 1. Conventions

- The project root is `week-06`. Every command says its working directory. The parent folder of the whole curriculum contains a space (`senior -architect`): quote any path you type yourself. The scripts compute their own location, so `bash scripts/x.sh` works from `week-06` only (that is the documented way; verify on the Mac that it also works from elsewhere with an absolute path).
- Scripts are always invoked as `bash scripts/<name>.sh` (the exec bit is not relied on: a ZIP loses it). They are written for macOS bash 3.2 and are not expected to work under Windows Git Bash (known defect 21).
- Ports (all on 127.0.0.1): layered 20601, clean 20602, hexagonal 20603, onion 20604, PostgreSQL 16 20605 (Compose project `pocketbank-w06`, container `pocketbank-w06-db`).
- Fixture: ACC-A "Asha Rao" and ACC-B "Bala Iyer", 100000 minor units each (INR 1,000.00); the standard transfer is 10000 (INR 100.00), result 90000 / 110000, total 200000. All people and money are fictional.
- Secrets: the database password is generated into `.run/db-password` and travels only through the environment variable `PB_DB_PASSWORD`. Nothing in this runbook asks you to type, print or paste it. Do not run `docker inspect` and paste the output (it contains both passwords).
- Shorthand used in the examples: replace `20602` by the port of the variant you are working with.
- Labels: PREDICTED = derived from the code, never run; ILLUSTRATIVE = shape only, values will differ; BLANK = for you to fill from a real run.

A one-line state check that you can run at any time (no secret is printed):

```bash
# working directory: week-06
bash scripts/health.sh all
```

PREDICTED shape when nothing is running (exit status 2, nothing selected is running; the last line goes to standard error):

```text
variant=layered port=20601 app=DOWN persistence=none lab=none
variant=clean port=20602 app=DOWN persistence=none lab=none
variant=hexagonal port=20603 app=DOWN persistence=none lab=none
variant=onion port=20604 app=DOWN persistence=none lab=none
database=closed port=20605
not running (start one with: bash scripts/start.sh --variant <name> --lab)
```

When every started variant answers UP the script ends with the line `HEALTHY` (exit 0); when a started one does not, with `UNHEALTHY: N started variant(s) do not answer UP (logs: .run/<variant>.log)` on standard error (exit 1). Every informational line of the scripts (`log`) starts with `[pocketbank] ` and goes to standard error; the result lines (`started ...`, `variant=...`) go to standard output, so you can capture them separately.

---

## 2. Bootstrap

First time only (the long version, with prerequisites and the first-run checklist, is [02-SETUP.md](02-SETUP.md)).

```bash
# working directory: week-06
bash scripts/build.sh all
bash scripts/db-up.sh
bash scripts/start.sh --variant clean --lab
bash scripts/health.sh clean
bash scripts/stop.sh all
```

| Step | What it does | PREDICTED outcome |
|---|---|---|
| `build.sh all` | four independent Maven builds, tests neither compiled nor run (`-Dmaven.test.skip=true`) | four jars `variants/<V>/target/pocketbank-<V>.jar`; exit 0. The first run downloads dependencies: it needs the network (checks C-01 .. C-03). A build failure of one variant does not stop the others |
| `db-up.sh` | generates `.run/db-password` and `.run/db-admin-password` (48 hex characters each, mode 600) when missing, starts the container, waits for the health check (at most 90 s), proves the application role can log in and the four schemas exist | last line `database ready: 127.0.0.1:20605 database pocketbank (container pocketbank-w06-db, role pocketbank_app, schemas pb_layered pb_clean pb_hexagonal pb_onion; secrets in .run/, never printed)`; exit 0 (C-10) |
| `start.sh --variant clean --lab` | memory persistence (the default of clean), lab endpoints on | `started variant=clean persistence=memory lab=true url=http://127.0.0.1:20602`; exit 0 |
| `health.sh clean` | GET `/actuator/health` | `variant=clean port=20602 app=UP persistence=memory lab=true`; exit 0 |
| `stop.sh all` | SIGTERM, bounded wait, SIGKILL of the recorded pid tree only | exit 0 always; removes the pid, persistence and lab files |

If any step fails, go to section 13 before trying again.

---

## 3. Build, start, readiness and stop

### 3.1 Build

```bash
# working directory: week-06
bash scripts/build.sh                # all four (the default)
bash scripts/build.sh hexagonal      # one variant
```

`start.sh` builds a variant itself when its jar is missing or older than any source file or the pom, so an explicit build is only needed to see build errors on their own. After a build the jars are touched so an unchanged tree is not rebuilt. Test sources are not compiled here: a broken test never blocks the lab jars (known defect 21); run the tests with `bash scripts/test.sh` (section 11).

### 3.2 Start recipes

Defaults: persistence `memory`, except layered which is `jdbc` only; lab endpoints OFF; heap `256m` (`PB_HEAP` in `.env` or the environment, or `--heap`).

| Recipe | Command (working directory `week-06`) | Needs | Use for |
|---|---|---|---|
| layered (always jdbc) | `bash scripts/start.sh --variant layered --lab` | database up | the baseline; the weakness is visible in its Compare numbers, not in a failure |
| clean on memory | `bash scripts/start.sh --variant clean --lab` | nothing else | fastest way to try the API |
| clean on PostgreSQL | `bash scripts/start.sh --variant clean --persistence jdbc --lab` | database up | the persistence swap: nothing in the inner rings changes |
| hexagonal on memory / PostgreSQL | `bash scripts/start.sh --variant hexagonal --lab` and `... --persistence jdbc --lab` | database for jdbc | |
| onion on memory / PostgreSQL | `bash scripts/start.sh --variant onion --lab` and `... --persistence jdbc --lab` | database for jdbc | |
| any variant WITHOUT lab endpoints | the same command without `--lab` | | to see `/lab/**` answer 404 `not_found` (section 6) |
| a different heap | `bash scripts/start.sh --variant clean --lab --heap 512m` | | memory questions (section 15) |
| layered on memory | `bash scripts/start.sh --variant layered --persistence memory` | | REFUSED on purpose (ADR-003): the script prints why and exits 1 |

`start.sh` replaces a running instance of the SAME variant (it stops it first) and refuses to start when the port is held by a process that is not ours. It never touches another variant.

PREDICTED output of a jdbc start (every line except the last is a `[pocketbank] ` line on standard error; the last line is the one on standard output; verify on the Mac):

```text
[pocketbank] effective variant         = clean
[pocketbank] effective persistence     = jdbc (flag --persistence)
[pocketbank] effective lab endpoints   = true
[pocketbank] effective heap            = 256m  (source: script default)
[pocketbank] effective port            = 20602 (127.0.0.1 only, cleartext HTTP)
[pocketbank] database password         = from .run/db-password, handed to the JVM as environment variable PB_DB_PASSWORD only (never printed)
[pocketbank] ignored inherited variables: none
[pocketbank] pid <pid>, log .run/clean.log (stop with: bash scripts/stop.sh clean)
started variant=clean persistence=jdbc lab=true url=http://127.0.0.1:20602
```

### 3.3 Readiness

`start.sh` waits at most 60 seconds for `GET /actuator/health` to contain `"status":"UP"` and exits 1 (printing the last 30 log lines and stopping what it started) when that does not happen. Health is intentionally independent of the database (`management.health.db.enabled=false`): UP means the application context is up, NOT that PostgreSQL is reachable. To check the database side use `GET /api/v1/accounts` on a jdbc variant (a failing connection shows as a 500 and in the log) or `bash scripts/health.sh all` (its `database=listening` line is a TCP check only).

```bash
# working directory: week-06
bash scripts/health.sh clean
curl -s http://127.0.0.1:20602/actuator/health
curl -s http://127.0.0.1:20602/api/v1/accounts
```

PREDICTED (ILLUSTRATIVE field values: the fixture, right after a start or a lab reset):

```text
variant=clean port=20602 app=UP persistence=memory lab=true
{"status":"UP"}
{"accounts":[{"id":"ACC-A","holder":"Asha Rao","currency":"INR","balanceMinor":100000},{"id":"ACC-B","holder":"Bala Iyer","currency":"INR","balanceMinor":100000}]}
```

(Whitespace and the Jackson 3 rendering of the JSON may differ: C-01.)

### 3.4 Stop

```bash
# working directory: week-06
bash scripts/stop.sh clean       # one variant
bash scripts/stop.sh all         # every variant that has a pid file (the default)
```

Each process gets SIGTERM, then a bounded wait of 10 seconds, then SIGKILL of that pid tree only, and only after checking that its command line contains `pocketbank-<variant>.jar` (a reused pid is never killed). It never uses `pkill` or `killall`. The logs and the secret files stay; the database container keeps running (section 5). A JVM started by hand has no pid file: stop it in the terminal that started it.

---

## 4. Running all four side by side

The four variants use different ports and, on jdbc, different schemas of the one database, so they can run together. Memory variants hold their own state: nothing is shared between them.

```bash
# working directory: week-06
bash scripts/db-up.sh
bash scripts/start.sh --variant layered --lab
bash scripts/start.sh --variant clean --lab
bash scripts/start.sh --variant hexagonal --lab
bash scripts/start.sh --variant onion --lab
bash scripts/health.sh all
```

PREDICTED `health.sh all` (exit 0):

```text
variant=layered port=20601 app=UP persistence=jdbc lab=true
variant=clean port=20602 app=UP persistence=memory lab=true
variant=hexagonal port=20603 app=UP persistence=memory lab=true
variant=onion port=20604 app=UP persistence=memory lab=true
database=listening port=20605
```

To run the three swappable variants on PostgreSQL as well, start each with `--persistence jdbc`; each then talks to its own schema (`pb_clean`, `pb_hexagonal`, `pb_onion`), so they do not see one another's rows. The same transfer, sent to each port, should give the same status code and the same `error` code or body fields (that is what S06-01 and the contract suite assert; a difference is a defect to report):

```bash
# working directory: week-06
for p in 20601 20602 20603 20604; do
  curl -s -o /dev/null -w "port $p -> HTTP %{http_code}\n" -X POST "http://127.0.0.1:$p/lab/reset"
done
```

PREDICTED: four lines `HTTP 200`.

Notes for running four at once:

- Memory: four JVMs with `-Xmx256m` plus the database container (limit 512 MB) is a small fraction of an M1 laptop's memory (an ASSUMPTION; the real figures are BLANK in section 15). Close other heavy applications before judging a start time.
- Four jdbc variants open up to four connection pools against the one database (section 17.4 of [07-CONFIGURATION.md](07-CONFIGURATION.md) is the BLANK table for the count).
- The scenarios start and stop variants themselves and use the same ports: a variant you started by hand is replaced (stopped and restarted) by a scenario that needs it and is stopped when that scenario ends (section 10). Stop your own variants before running scenarios, or expect them gone afterwards.
- Do not compare the four start times or the four memory figures as evidence about the architectures: different persistence defaults, JIT warm-up and run order dominate (known defect 1).

---

## 5. The database up and down

```bash
# working directory: week-06
bash scripts/db-up.sh                      # start (idempotent), generate secrets on first use, wait, prove the login
bash scripts/db-down.sh                    # stop and remove the container, KEEP the data volume
bash scripts/db-down.sh --volumes          # also remove the data volume: all lab data is lost
```

| Situation | What happens | What to do |
|---|---|---|
| first `db-up.sh` | pulls `postgres:16` (needs the network; an ARM64 variant is expected: verify with `docker manifest inspect postgres:16`), creates the volume, runs the init script once (role `pocketbank_app`, schemas `pb_layered`, `pb_clean`, `pb_hexagonal`, `pb_onion`) | wait; PREDICTED 20 to 90 seconds on the first run (ESTIMATE; BLANK in section 15) |
| `db-up.sh` again while it is running | recreates nothing, re-runs the readiness and login checks | none |
| `db-down.sh` then `db-up.sh` | same data (the volume), same passwords (`.run/`), the variants' rows still there | a jdbc variant that was running keeps its pool: restart it (`start.sh`) so the pool reconnects |
| `db-down.sh --volumes` then `db-up.sh` | empty database, the init script runs again with the password in `.run/db-password` | restart every jdbc variant; each recreates its tables and fixture at start |
| port 20605 taken by something else | `db-up.sh` refuses (`port 20605 on 127.0.0.1 is already in use by something that is not the pocketbank-w06-db container ...`) | stop the other PostgreSQL; the lab never kills it |
| Docker not running | `docker compose up failed (see the message above; is Docker running?)` | start Docker Desktop, retry |
| restart of the Mac or of Docker | the container does NOT come back (`restart: "no"`) | `bash scripts/db-up.sh` |
| jdbc variants running when the database goes down | their next request fails (500 or connection errors in `.run/<V>.log`); `/actuator/health` still answers UP | `db-up.sh`, then restart the variants if the pool does not recover (Hikari normally reconnects: verify on the Mac) |

Look inside the database WITHOUT putting a password on a host command line: the SQL goes through standard input and `PGPASSWORD` is set inside the container from the container's own environment (the same technique as the login check of `db-up.sh`; verify on the Mac, C-10):

```bash
# working directory: week-06 (needs the database up)
printf '%s\n' "SELECT id, holder, balance_minor FROM pb_clean.accounts ORDER BY id;" \
  | docker exec -i pocketbank-w06-db sh -c 'PGPASSWORD="$PB_DB_PASSWORD" psql -h db -U pocketbank_app -d pocketbank -At -v ON_ERROR_STOP=1 -f -'
```

PREDICTED after a lab reset of the clean variant on jdbc (a variant that never ran on jdbc has no table yet and the query fails with `relation "pb_clean.accounts" does not exist`):

```text
ACC-A|Asha Rao|100000
ACC-B|Bala Iyer|100000
```

Other useful read-only queries (change the schema name for another variant): `SELECT count(*) FROM pb_clean.transfers;`, `SELECT transfer_id, account_id, direction, amount_minor, balance_after_minor FROM pb_clean.ledger_entries ORDER BY id;`, `SELECT last_value, is_called FROM pb_clean.transfer_seq;`. Do not modify rows by hand: the audit summary (`balanced`) and the scenarios assume only the application writes.

---

## 6. Lab mode

Lab mode is `--lab` on `start.sh` (property `pocketbank.lab.enabled=true`). It registers three endpoints and nothing else changes. Without it the same three paths answer 404 `not_found` in the contract error body, for every method.

| Endpoint | What it does | Success | Failure |
|---|---|---|---|
| `POST /lab/reset` | restores ACC-A and ACC-B to 100000, deletes transfers, ledger entries and stored idempotency keys, restarts the transfer sequence at 1, disarms the failure point | 200 `{"status":"reset","accounts":2}` | 404 `not_found` without `--lab` |
| `POST /lab/failure?at=NONE\|AFTER_DEBIT\|AFTER_CREDIT` | arms (or disarms) the injected failure; stays armed until changed, reset or restart | 200 `{"failureAt":"<point>"}` | 400 `invalid_request` for any other value (the point is unchanged); 404 without `--lab` |
| `GET /lab/info` | tells what this JVM runs with (section 8) | 200 | 404 without `--lab` |

```bash
# working directory: week-06 (a variant started with --lab on port 20602)
curl -s -X POST http://127.0.0.1:20602/lab/reset
curl -s -X POST "http://127.0.0.1:20602/lab/failure?at=NONE"
curl -s http://127.0.0.1:20602/lab/info
bash scripts/reset.sh all
```

PREDICTED (ILLUSTRATIVE for the info body; keys in this order):

```text
{"status":"reset","accounts":2}
{"failureAt":"NONE"}
{"variant":"clean","persistence":"memory","transactionPlacement":"use case calls the TransactionBoundary port (owned by the use-case ring)","failureAt":"NONE","labEnabled":true}
variant=clean reset=ok
variant=layered reset=skipped (not running)
variant=hexagonal reset=skipped (not running)
variant=onion reset=skipped (not running)
```

Lab mode without the flag, to see the gating:

```bash
# working directory: week-06
bash scripts/start.sh --variant clean
curl -s -i http://127.0.0.1:20602/lab/info
```

PREDICTED: status line `HTTP/1.1 404` and a body of the form `{"status":404,"error":"not_found","message":"..."}` (the message text is the variant's own; the status and `error` code are the contract). `bash scripts/reset.sh clean` then prints `variant=clean reset=failed http=404` and exits 1.

Safety rules for lab mode: loopback only, no token (known defect 5): do not run a lab-mode variant on a machine where other people have shell access. `POST /lab/reset` on a jdbc variant DELETES that variant's rows (its own schema only). A reset or a restart disarms the failure point; an armed point affects EVERY transfer of that process until then.

---

## 7. Failure-injection drill

Goal: see, for a real running variant, that a failure between the debit and the credit leaves no trace, and where the transaction boundary that guarantees it lives. Two runs: clean on memory (snapshot rollback) and layered on PostgreSQL (a real database rollback). Repeat the first run for hexagonal and onion by changing only the port: the observable result must be identical, only the mechanism differs.

### 7.1 Clean on memory (port 20602)

```bash
# working directory: week-06
bash scripts/start.sh --variant clean --lab
curl -s -X POST http://127.0.0.1:20602/lab/reset
curl -s http://127.0.0.1:20602/api/v1/audit/summary
```

PREDICTED: `{"status":"reset","accounts":2}` then
`{"accounts":2,"totalMinor":200000,"openingTotalMinor":200000,"balanced":true,"transfers":0,"ledgerEntries":0}`.

Step 1: arm the failure after the debit and try the standard transfer.

```bash
# working directory: week-06
curl -s -X POST "http://127.0.0.1:20602/lab/failure?at=AFTER_DEBIT"
curl -s -i -X POST http://127.0.0.1:20602/api/v1/transfers \
  -H "Content-Type: application/json" -H "Idempotency-Key: drill-key-0001" \
  -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
```

PREDICTED: `{"failureAt":"AFTER_DEBIT"}`, then `HTTP/1.1 500` with a body `{"status":500,"error":"transfer_failed","message":"..."}`. The debit WAS applied inside the transaction scope and was undone when the scope failed.

Step 2: prove nothing was kept.

```bash
# working directory: week-06
curl -s http://127.0.0.1:20602/api/v1/accounts
curl -s -o /dev/null -w "transfer lookup -> HTTP %{http_code}\n" http://127.0.0.1:20602/api/v1/transfers/TRF-000001
curl -s http://127.0.0.1:20602/api/v1/accounts/ACC-A/ledger
curl -s http://127.0.0.1:20602/api/v1/audit/summary
```

PREDICTED: both balances still 100000; `transfer lookup -> HTTP 404` (the transfer row was rolled back); the ledger `{"accountId":"ACC-A","entries":[]}`; the audit summary unchanged and `"balanced":true`, `"transfers":0`, `"ledgerEntries":0`.

Step 3: the later failure point, after both sides and both ledger entries were applied, before commit.

```bash
# working directory: week-06
curl -s -X POST "http://127.0.0.1:20602/lab/failure?at=AFTER_CREDIT"
curl -s -o /dev/null -w "transfer -> HTTP %{http_code}\n" -X POST http://127.0.0.1:20602/api/v1/transfers \
  -H "Content-Type: application/json" -H "Idempotency-Key: drill-key-0001" \
  -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
curl -s http://127.0.0.1:20602/api/v1/audit/summary
```

PREDICTED: `transfer -> HTTP 500`; the audit summary identical to step 2 (the key `drill-key-0001` was NOT stored: the idempotency record is rolled back with everything else).

Step 4: disarm and retry with the SAME key: it must succeed, once.

```bash
# working directory: week-06
curl -s -X POST "http://127.0.0.1:20602/lab/failure?at=NONE"
curl -s -i -X POST http://127.0.0.1:20602/api/v1/transfers \
  -H "Content-Type: application/json" -H "Idempotency-Key: drill-key-0001" \
  -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
curl -s -i -X POST http://127.0.0.1:20602/api/v1/transfers \
  -H "Content-Type: application/json" -H "Idempotency-Key: drill-key-0001" \
  -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
curl -s http://127.0.0.1:20602/api/v1/accounts
```

PREDICTED: the first call answers `HTTP/1.1 201` with `"transferId":"TRF-000001"` (the memory adapter restores its counter on rollback), `"status":"COMPLETED"`, `"fromBalanceMinor":90000`, `"toBalanceMinor":110000` and a `createdAt` that is ILLUSTRATIVE; the second answers `HTTP/1.1 200` with the SAME body and the header `Idempotent-Replay: true`; the balances are 90000 and 110000 (the money moved once). Total stays 200000.

Step 5: reset and stop.

```bash
# working directory: week-06
bash scripts/reset.sh clean
bash scripts/stop.sh clean
```

### 7.2 Layered on PostgreSQL (port 20601): the same drill, a real rollback

```bash
# working directory: week-06
bash scripts/db-up.sh
bash scripts/start.sh --variant layered --lab
curl -s -X POST http://127.0.0.1:20601/lab/reset
curl -s -X POST "http://127.0.0.1:20601/lab/failure?at=AFTER_CREDIT"
curl -s -o /dev/null -w "transfer -> HTTP %{http_code}\n" -X POST http://127.0.0.1:20601/api/v1/transfers \
  -H "Content-Type: application/json" -H "Idempotency-Key: drill-key-0001" \
  -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
curl -s http://127.0.0.1:20601/api/v1/audit/summary
printf '%s\n' "SELECT (SELECT count(*) FROM pb_layered.transfers) AS transfers, (SELECT count(*) FROM pb_layered.ledger_entries) AS ledger_entries, (SELECT sum(balance_minor) FROM pb_layered.accounts) AS total;" \
  | docker exec -i pocketbank-w06-db sh -c 'PGPASSWORD="$PB_DB_PASSWORD" psql -h db -U pocketbank_app -d pocketbank -At -v ON_ERROR_STOP=1 -f -'
```

PREDICTED: `transfer -> HTTP 500`; the audit summary unchanged (`transfers` 0, `ledgerEntries` 0, `balanced` true); the SQL answers `0|0|200000` (nothing was committed: the rows written after the credit were rolled back by PostgreSQL when the `@Transactional` method threw). Then disarm and retry with the same key:

```bash
# working directory: week-06
curl -s -X POST "http://127.0.0.1:20601/lab/failure?at=NONE"
curl -s -X POST http://127.0.0.1:20601/api/v1/transfers \
  -H "Content-Type: application/json" -H "Idempotency-Key: drill-key-0001" \
  -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
```

PREDICTED: 201 and balances 90000/110000. The `transferId` may NOT be `TRF-000001`: the PostgreSQL sequence is not transactional, so the id consumed by the rolled-back attempt is not given back and the retry can get a later id (known defect 18; the memory variants restore their counter). A script or a test that expects `TRF-000001` after a rollback on jdbc is wrong, not the application.

What the drill shows (not a ranking): the observable result is the same in both runs; the guarantee comes from a different place in each variant: layered from the annotation on the service method, clean from the `TransactionBoundary` port called by the use case, hexagonal from a decorator wrapped around the input port in the composition root, onion from the `UnitOfWork` interface the domain ring owns ([ADR-007](adr/ADR-007-transaction-placement-per-variant.md)). S06-02 and S06-05 assert this for all four variants.

Cleanup: `bash scripts/reset.sh all` then `bash scripts/stop.sh all`.

---

## 8. Reading /lab/info

```bash
# working directory: week-06
for p in 20601 20602 20603 20604; do curl -s "http://127.0.0.1:$p/lab/info"; echo; done
```

| Field | Values | How to read it |
|---|---|---|
| `variant` | `layered`, `clean`, `hexagonal`, `onion` | a constant of the running class: proves which jar answers on this port |
| `persistence` | `jdbc`, `memory` | the effective `pocketbank.persistence` of THIS JVM (what `start.sh` recorded in `.run/<V>.persistence` should agree; if they differ, someone started the JVM by hand or the pid file is stale) |
| `transactionPlacement` | layered `declarative @Transactional on the service layer`; clean `use case calls the TransactionBoundary port (owned by the use-case ring)`; hexagonal `decorator on the input port, applied in the composition root`; onion `application service uses the UnitOfWork interface owned by the domain ring` | where the transaction scope is opened. The text is a constant; the Compare tool's `transactional_sites` is the independent check (section 11) |
| `failureAt` | `NONE`, `AFTER_DEBIT`, `AFTER_CREDIT` | the armed point; anything but `NONE` means every transfer of this process fails (a frequent reason for unexpected 500s) |
| `labEnabled` | `true` | always true here: the endpoint does not exist otherwise |

PREDICTED for the four variants started as in section 4 (ILLUSTRATIVE spacing):

```text
{"variant":"layered","persistence":"jdbc","transactionPlacement":"declarative @Transactional on the service layer","failureAt":"NONE","labEnabled":true}
{"variant":"clean","persistence":"memory","transactionPlacement":"use case calls the TransactionBoundary port (owned by the use-case ring)","failureAt":"NONE","labEnabled":true}
{"variant":"hexagonal","persistence":"memory","transactionPlacement":"decorator on the input port, applied in the composition root","failureAt":"NONE","labEnabled":true}
{"variant":"onion","persistence":"memory","transactionPlacement":"application service uses the UnitOfWork interface owned by the domain ring","failureAt":"NONE","labEnabled":true}
```

Decision table: `/lab/info` says what the process claims; `health.sh` says what the script recorded; the log says what the JVM did; `lsof -nP -iTCP:<port> -sTCP:LISTEN` says what is listening. Trust them in that order for configuration questions (the JVM's own answer first).

---

## 9. A normal transfer and a replay by hand

The same calls work on every variant: change only the port. A transfer needs an `Idempotency-Key` header (8 to 64 characters from letters, digits, dot, underscore and dash) and a strict JSON body (no unknown fields, `amountMinor` an integer from 1 to 100000000).

```bash
# working directory: week-06 (after: bash scripts/start.sh --variant onion --lab ; port 20604)
curl -s -X POST http://127.0.0.1:20604/lab/reset
curl -s -i -X POST http://127.0.0.1:20604/api/v1/transfers \
  -H "Content-Type: application/json" -H "Idempotency-Key: demo-key-0001" \
  -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
curl -s -i -X POST http://127.0.0.1:20604/api/v1/transfers \
  -H "Content-Type: application/json" -H "Idempotency-Key: demo-key-0001" \
  -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
curl -s -X POST http://127.0.0.1:20604/api/v1/transfers \
  -H "Content-Type: application/json" -H "Idempotency-Key: demo-key-0001" \
  -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":20000}'
curl -s http://127.0.0.1:20604/api/v1/audit/summary
```

| Call | PREDICTED answer |
|---|---|
| first transfer | 201, body fields in the order `transferId` (`TRF-000001`), `fromAccount`, `toAccount`, `amountMinor` 10000, `status` `COMPLETED`, `fromBalanceMinor` 90000, `toBalanceMinor` 110000, `createdAt` (ILLUSTRATIVE) |
| same key, same request | 200, the SAME body, header `Idempotent-Replay: true`, no money moved |
| same key, different amount | 422 `{"status":422,"error":"idempotency_key_reused","message":"..."}` (the SHA-256 of `from\|to\|amount` differs) |
| audit summary | `{"accounts":2,"totalMinor":200000,"openingTotalMinor":200000,"balanced":true,"transfers":1,"ledgerEntries":2}` |

Other predicted refusals worth trying (the same on all four variants; message texts differ, status and `error` do not): amount 100001 of a 100000 balance gives 422 `insufficient_funds`; amount 0 gives 422 `invalid_amount`; the same account twice gives 422 `same_account`; an unknown account gives 404 `account_not_found`; a missing `Idempotency-Key` header gives 400 `idempotency_key_required`; a JSON body with an extra field gives 400 `invalid_request`; `Content-Type: text/plain` gives 415 `unsupported_media_type`; `GET /api/v1/nothing` gives 404 `not_found`; `DELETE /api/v1/accounts` gives 405 `method_not_allowed`. S06-04 asserts 34 such requests per variant.

---

## 10. Running the scenarios

```bash
# working directory: week-06
bash scripts/run-scenario.sh list          # id and title of the twelve scenarios (the default with no argument)
bash scripts/run-scenario.sh S06-02        # one scenario
bash scripts/run-scenario.sh all           # S06-01 .. S06-12 in order, then a PASS / FAIL / SKIPPED table
```

A single run uses what is ALREADY there and starts what it needs itself. A missing precondition prints one explanatory line and exits 2 with nothing asserted. The last line of every run is `scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M`. A PASS means the scripted assertions held on that run on that machine: it is not a performance claim. Output is kept in `.run/results/last-<id>.txt` and `.run/results/<id>-<timestamp>.txt` (no secret in them).

| Id | What it proves (short) | Needs before | Starts and stops itself | Assertions (declared) |
|---|---|---|---|---|
| S06-01 | the standard transfer gives 90000 / 110000 (total 200000) in all four variants | jars, curl, database up (because of layered), ports 20601..20604 free | all four variants (`--lab`) | 58 |
| S06-02 | a failure after the debit or after the credit leaves no trace; a retry with the same key then succeeds | same as S06-01 | all four | 88 |
| S06-03 | idempotency (replay, key reuse, same key in parallel) is identical | same as S06-01 | all four | 55 |
| S06-04 | invalid requests are refused the same way (34 requests per variant) | same as S06-01 | all four | 419 |
| S06-05 | a real PostgreSQL transaction rolls back, and committed data survives a restart | database up | ONE variant at a time, jdbc, with one restart | 72 |
| S06-06 | swapping memory for PostgreSQL changes nothing for the caller; layered refuses memory | database up (the whole scenario) | one variant at a time | 15 |
| S06-07 | 20 parallel transfers in opposite directions never lose money or deadlock; 10 parallel with one key move money once | database up | one variant at a time, jdbc | 56 |
| S06-08 | every ArchUnit rule passes and every violation probe fails as intended (`ArchitectureTest`, `ArchitectureViolationProbeTest`) | Java 21 and Maven; no database | none (runs Maven) | 40 |
| S06-09 | the inner rings run without Spring in clean, hexagonal and onion (not in layered): plain tests green, no `org.springframework` import, Compare output | Java 21 and Maven; no database | none | 25 |
| S06-10 | each variant states its transaction placement; Compare lists the `transactional_sites` | database up (because of layered) | all four | 30 |
| S06-11 | misconfiguration is refused at startup, lab endpoints are off by default, the server listens on loopback only | jars (built if missing: needs Maven), `lsof` or `netstat`; no database | the refusal JVMs directly with `java -jar` (port 0, cleaned environment, no password), and one variant at a time WITHOUT `--lab` | 40 |
| S06-12 | the full unit suite of every variant runs offline and reports what it skipped | Java 21 and Maven; no database, no secret | none (runs Maven) | 17 |

(Total 915 declared assertions; the table is the declared number, not a result. Recount against `scenarios/` is in [17-VERIFICATION.md](17-VERIFICATION.md).) S06-11 does not cover the lab-off check of layered (it starts only on jdbc).

Rules for running scenarios:

1. Stop what you started by hand first (`bash scripts/stop.sh all`). A scenario replaces a running instance of a variant it needs (it calls `start.sh`, which stops the same variant first) and stops what it started when it ends (an EXIT trap, also on failure and Ctrl-C). Some scenarios stop only the variant in flight, others all they started: check the "Cleanup" line of the scenario header, or finish with `bash scripts/stop.sh all`.
2. Database scenarios (S06-01 .. S06-07 and S06-10) need `bash scripts/db-up.sh` first; the database keeps running afterwards (`bash scripts/db-down.sh` when finished).
3. `run-scenario.sh all` gives each scenario a clean slate (stops every variant before each and after the last), does NOT start the database and counts exit 2 as FAIL: without `db-up.sh` the database scenarios show as FAIL, not SKIPPED (known defect 21). It keeps going after a failure and prints `passed=N failed=M skipped=K total=12`; exit 1 when any scenario failed. A SKIPPED scenario is listed as SKIPPED, never as PASS.
4. The first run of S06-08, S06-09 and S06-12 runs Maven and needs the network for dependencies (checks C-01 .. C-03). Plan for several minutes (ESTIMATE: the header estimates sum to about 21 to 50 minutes for all twelve; BLANK in section 15).
5. A scenario that fails on a prediction is a finding: record it (section 14.3) rather than editing the script to match.

Recommended order for a first full pass (nothing started by hand):

```bash
# working directory: week-06
bash scripts/build.sh all
bash scripts/db-up.sh
bash scripts/run-scenario.sh all
bash scripts/stop.sh all
bash scripts/db-down.sh
```

---

## 11. Running the tests and the Compare tool

### 11.1 Tests

```bash
# working directory: week-06
bash scripts/test.sh                                 # all four variants, offline (database tests skipped)
bash scripts/test.sh clean                           # one variant
bash scripts/test.sh clean -- -Dtest='*PlainTest'    # only the plain inner-ring tests of clean
bash scripts/test.sh all -- -Dtest='ArchitectureTest,ArchitectureViolationProbeTest'
bash scripts/db-up.sh
bash scripts/test.sh all --with-db                   # also the database tests (PB_DB_PASSWORD handed over by environment only)
```

The summary lines are `variant=<V> tests_run=N failures=N errors=N skipped=N`, `variant=<V> maven_exit_status=N` and a `total ...` line; only surefire reports newer than the start of THIS run are counted. The Spring tests start their own server on a random port with the memory adapter, so they need no running variant and do not collide with ports 20601..20604.

Counts to compare with (PREDICTED, never run; the recount of own tests is 497: layered 92, clean 161, hexagonal 132, onion 112; the shared `ContractSuite` of 48 tests is executed once per variant through `VariantContractTest`; the declared executions are 689 and an offline run is predicted to execute about 591 with 98 skipped, ESTIMATE; layered's contract run is skipped without a database). If your offline `skipped` differs from the table in [02-SETUP.md](02-SETUP.md), read the cause in the report files under `variants/<V>/target/surefire-reports/`: a number that differs because a test class was skipped as a whole is a reporting detail of surefire (UNVERIFIED), not necessarily a defect.

`--with-db` changes data: the database tests reset the schema data of the variant they exercise. Do not run it while you are in the middle of an experiment on the same schemas.

### 11.2 Compare tool

```bash
# working directory: week-06
bash scripts/compare.sh                    # flat key=value lines (the default)
bash scripts/compare.sh --format table     # the same numbers as a table
bash scripts/tool.sh --variants variants --format table
```

It scans each variant's `src/main/java` and `src/test/java` and prints `variant.<name>.<key>` for: `main_files`, `main_lines`, `main_packages`, `inner_files`, `inner_spring_imports`, `inner_jdbc_imports`, `framework_imports_total`, `transactional_sites` (one token `<uses>:<file>;<file>` or `0:none`), `ports_or_interfaces`, `test_files`, `test_methods`, `tests_with_spring`, `tests_plain`. It counts text and import lines, so the numbers are indicative (known defect 14); it never writes a file and judges nothing. The inner ring is: layered `service` + `model`, clean `entity` + `usecase`, hexagonal `domain` + `application`, onion `core` + `application`.

PREDICTED (from counting files; run the tool to see the real values): `inner_spring_imports` layered 10, clean 0, hexagonal 0, onion 0; `inner_files` layered 26, clean 40, hexagonal 25, onion 38. Criterion: the number of framework imports inside the ring that holds the business rules (a lower number means the rules can be compiled and tested without the framework). The prediction would be wrong if a tool counting rule differs from the one assumed here; and it says nothing about speed or about which style is better for a product.

---

## 12. What resets what

| Action | Memory state of a variant | PostgreSQL rows of a variant | Transfer ids restart at 1 | Armed failure point | `.run/` files | Volume and role |
|---|---|---|---|---|---|---|
| `POST /lab/reset` or `bash scripts/reset.sh V` | restored to the fixture | that variant's schema rows deleted and the fixture restored (only when running on jdbc) | yes (memory counter reset; jdbc sequence restarted) | set to `NONE` | untouched | untouched |
| `bash scripts/stop.sh V` | lost (volatile) | kept | n/a | forgotten | removes `V.pid`, `V.persistence`, `V.lab` (log kept) | untouched |
| `bash scripts/start.sh ...` (same variant) | a fresh fixture (memory) | kept (jdbc: tables created if missing, fixture only if missing) | memory: yes; jdbc: continues the sequence | `NONE` | rewrites the four files, truncates `V.log` | untouched |
| switching `--persistence` | the memory state is a different state from the jdbc state; neither touches the other | kept for the next jdbc start | per state | `NONE` | rewritten | untouched |
| `bash scripts/db-down.sh` | untouched | kept (volume kept) | kept | untouched | secrets kept | container removed, volume kept |
| `bash scripts/db-down.sh --volumes` | untouched | ALL lost | jdbc sequences gone | untouched | secrets kept | volume removed: the init script runs again at the next `db-up.sh` |
| `bash scripts/db-up.sh` | untouched | kept | kept | untouched | creates the two secret files only when missing | creates the volume and runs the init script only on an empty volume |
| a scenario | each scenario resets what it uses | a scenario that touches jdbc deletes its variant's rows through `/lab/reset` | yes | ends `NONE` | writes `results/` | untouched |
| `bash scripts/test.sh --with-db` | n/a (the tests use their own contexts) | the database tests reset the schema data they exercise | per test | n/a | writes `results/` | untouched |
| deleting `.run/` by hand | untouched | untouched | | | everything gone, including the passwords: with a kept volume the next login check fails (section 13) | |
| `bash scripts/build.sh V` | n/a | n/a | n/a | n/a | n/a | n/a (replaces the jar of V; a running JVM keeps its old jar until restarted) |

---

## 13. Troubleshooting

Every cause in this table is derived from the code, the scripts or the configuration; none was observed. Start with the log of the variant (`tail -n 40 .run/<variant>.log`) and `bash scripts/health.sh all`.

| Symptom | Likely cause | Check | Fix |
|---|---|---|---|
| `build.sh` fails while resolving dependencies or plugins | no network, a corporate proxy or mirror, or Boot 4.0.0 / ArchUnit 1.4.1 / build-helper 3.6.0 not resolvable (UNVERIFIED C-01 .. C-03). Maven resolves test-scope artifacts and the build-helper plugin even with `-Dmaven.test.skip=true` | the first Maven error line; `mvn -v`; your `~/.m2/settings.xml` (outside this project) | fix the network or proxy; if a version does not exist, report it as a finding (C-01 .. C-03); do not edit a pom silently |
| `required command not found: ...` or a Java version message | the first `java` on `PATH` is not 21, `curl` or `mvn` missing | `java -version`; `command -v mvn curl` | put JDK 21 first on `PATH` (the scripts never read or set `JAVA_HOME`: [02-SETUP.md](02-SETUP.md)) |
| `start.sh`: `--variant is required` or `must be one of` | missing or misspelled variant | the usage text | `layered`, `clean`, `hexagonal` or `onion` |
| `start.sh`: `layered supports only --persistence jdbc ...` | layered cannot run on memory (ADR-003) | | `--persistence jdbc` with the database up, or another variant |
| `start.sh`: `persistence jdbc needs .run/db-password` | the database was never started, or `.run/` was deleted | `ls -l .run/` | `bash scripts/db-up.sh` |
| `start.sh`: `... needs the database on 127.0.0.1:20605, which does not answer` | the container is down or still starting | `bash scripts/health.sh all` (the `database=` line); `docker ps` | `bash scripts/db-up.sh` |
| `start.sh`: `ERROR: port 2060x is already in use by a process that is not ours` | another program, or a JVM started by hand, holds the port | `lsof -nP -iTCP:2060x -sTCP:LISTEN` (the script prints a hint) | stop that process; the lab never kills processes it did not start |
| `start.sh`: `did not become ready within 60 seconds (or exited)` and the last 30 log lines | the JVM exited (a `StartupChecks` refusal, a missing database for jdbc, a bad jar) or is slow | the printed log lines; section 6 of [07-CONFIGURATION.md](07-CONFIGURATION.md) lists the refusal messages | fix what the message says; on a slow machine edit the 60 s bound (ASSUMPTION; verify on the Mac) |
| JVM log: `pocketbank.persistence ... must be ...` or `needs the database password in the environment variable PB_DB_PASSWORD` | a hand-started JVM with a bad value, or jdbc without `PB_DB_PASSWORD` | the exact message | use `start.sh`; for a hand start see section 7.3 of [07-CONFIGURATION.md](07-CONFIGURATION.md) |
| JVM log: `server.address must be a loopback address` | `server.address` changed | `grep server.address variants/*/src/main/resources/application.properties` | restore `127.0.0.1`; there is no supported way to expose the lab |
| JVM log: `password authentication failed for user "pocketbank_app"` | the password file and the database role disagree: `.run/` was deleted or regenerated while the volume stayed (the init script runs once) | `db-up.sh` fails its login check with the same cause | `bash scripts/db-down.sh --volumes`, `bash scripts/db-up.sh`, restart the jdbc variants |
| JVM log: `relation "accounts" does not exist` or `schema "pb_clean" does not exist` | a schema was dropped by hand, or the volume was created by an older init script | `SELECT nspname FROM pg_namespace WHERE nspname LIKE 'pb_%'` (section 5 technique) | recreate: `bash scripts/db-down.sh --volumes`, `bash scripts/db-up.sh` |
| JVM log: `Connection to 127.0.0.1:20605 refused` | the database stopped after the variant started | `bash scripts/health.sh all` | `bash scripts/db-up.sh`; restart the variant if requests keep failing |
| `db-up.sh`: `docker compose up failed` | Docker Desktop not running, or the `docker compose` v2 plugin missing | `docker version`; `docker compose version` | start Docker Desktop (verify on the Mac, C-10) |
| `db-up.sh`: `port 20605 ... already in use by something that is not the pocketbank-w06-db container` | another PostgreSQL or program on 20605 | `lsof -nP -iTCP:20605 -sTCP:LISTEN` | stop it, or free the port |
| `db-up.sh`: `did not become healthy within 90 seconds` | first image pull still running, low disk or memory, init script failed | `docker logs --tail 40 pocketbank-w06-db` (contains no password) | wait and retry; if the log shows the init script failing, read it (C-10) |
| `db-up.sh`: `the application role could not log in ... or the four schemas are missing` | stale volume with other passwords (most likely), or the init script failed | `docker logs pocketbank-w06-db` | `bash scripts/db-down.sh --volumes`, then `bash scripts/db-up.sh` |
| `/lab/...` answers 404 `not_found` | the variant was started without `--lab` | `bash scripts/health.sh V` (the `lab=` field) | `bash scripts/start.sh --variant V --lab` |
| every transfer answers 500 `transfer_failed` | a failure point is armed | `curl -s http://127.0.0.1:<port>/lab/info` (`failureAt`) | `POST /lab/failure?at=NONE` or `bash scripts/reset.sh V` |
| a transfer gives 422 `insufficient_funds` right after a successful drill | the balances were changed by earlier transfers and not reset | `GET /api/v1/accounts` | `bash scripts/reset.sh V` |
| a replay does not answer 200, or `Idempotent-Replay` is missing | the key or the body differs (a different amount is 422 `idempotency_key_reused`), or the state was reset between calls | compare the two requests byte for byte | resend the identical request without a reset in between |
| 415 `unsupported_media_type` | no `Content-Type: application/json` (or a charset other than UTF-8) | the `-H` options | add the header |
| 400 `invalid_request` on a body that looks right | an unknown or duplicate property, a missing field, `amountMinor` not an integer | the JSON | send exactly `fromAccount`, `toAccount`, `amountMinor` |
| `curl: (7) Failed to connect` | the variant is not running or is on another port | `bash scripts/health.sh all`; `.run/V.log` | `bash scripts/start.sh ...` |
| `health.sh` says `app=DOWN` but a pid file exists | the JVM exited or is still starting | `tail -n 40 .run/V.log` | restart; read the log |
| `health.sh` shows `persistence=none lab=none` for a running JVM | started by hand (no recorded files) or `.run/` deleted | `/lab/info` (if lab) | trust `/lab/info`; stop the JVM from its own terminal |
| `stop.sh` leaves a JVM running | it was started by hand or `.run/V.pid` was deleted | `ps -A -o pid,command \| grep pocketbank-` | stop it from its terminal, or by the pid you read there |
| `reset.sh`: `reset=failed http=404` | the variant runs without `--lab` | | restart with `--lab` |
| `reset.sh` exits 2 | the named variant is not running | `bash scripts/health.sh all` | start it |
| `test.sh` reports many `skipped` | a default run is offline on purpose: the database tests are skipped (about 98 predicted, ESTIMATE) | `bash scripts/test.sh clean` output; section 11.1 | `bash scripts/db-up.sh` then `bash scripts/test.sh all --with-db` |
| `test.sh --with-db` fails on `.run/db-password` | the database was never started | | `bash scripts/db-up.sh` first |
| a scenario exits 2 with `precondition failed` | a jar, a tool (`curl`, `mvn`, `lsof`) or the database is missing | the explanatory line | provide what it names |
| `run-scenario.sh all` shows FAIL for S06-01 .. S06-07 and S06-10 and PASS for the rest | the database was not started: `all` never starts it and counts exit 2 as FAIL | the per-scenario `precondition failed` lines in `.run/results/last-<id>.txt` | `bash scripts/db-up.sh`, run again |
| a scenario fails with `start of <V> failed` | a port is held, a jar is missing, or the variant refused its configuration | `.run/<V>.log` | free the port, `bash scripts/build.sh all` |
| the variant you started by hand disappeared after a scenario | the scenario replaced it and stopped it at its end | | expected; restart it after the scenario |
| S06-08 reports skipped or empty architecture tests | the surefire pattern matched nothing, or the build failed before Maven ran the tests | `.run/results/last-S06-08.txt` | check C-02 and C-13 in [17-VERIFICATION.md](17-VERIFICATION.md); report, do not edit |
| `balanced` is `false` in the audit summary | rows were edited by hand in jdbc mode, or a defect | the SQL of section 5 | `bash scripts/reset.sh V`; if it recurs on a clean reset, report it with the request that caused it |
| a first start takes much longer than later ones | cold file cache, JIT, first Hikari connection | `.run/<V>.log` timestamps | none; do not use start times to compare architectures |
| nothing answers after the Mac slept | the JVMs or Docker were suspended | `bash scripts/health.sh all`; `docker ps` | restart what is down; the container does not auto-restart |

---

## 14. Routine procedures

### 14.1 Start of a session

```bash
# working directory: week-06
bash scripts/health.sh all
bash scripts/db-up.sh                               # only when you need jdbc or the database scenarios
bash scripts/start.sh --variant clean --lab
```

### 14.2 End of a session (leaves nothing running; keeps the data and the secrets)

```bash
# working directory: week-06
bash scripts/stop.sh all
bash scripts/db-down.sh
bash scripts/health.sh all
```

PREDICTED: the last command exits 2 with every line `app=DOWN` and `database=closed port=20605`. To discard ALL lab data and start from a pristine database next time, use `bash scripts/db-down.sh --volumes` instead (the secrets in `.run/` stay and are reused).

### 14.3 Recording a finding (what to paste, what never to paste)

| Paste | Never paste |
|---|---|
| the command and its exit status | `.run/db-password`, `.run/db-admin-password`, the output of `docker inspect` or `env` |
| the `scenario_result=` line and the failing assertion lines from `.run/results/last-<id>.txt` | any line containing a password, even partially |
| `tail -n 40 .run/<variant>.log` | a core dump or a heap dump |
| `bash scripts/health.sh all`, `GET /lab/info`, `java -version`, `mvn -v`, `docker version --format '{{.Server.Version}}'` | your shell history |
| the output of `bash scripts/compare.sh` | |

Record each finding under the check id it belongs to ([17-VERIFICATION.md](17-VERIFICATION.md)) and, if it contradicts a PREDICTED value in this runbook, write the observed value next to the prediction; do not edit the scripts to make a prediction true.

### 14.4 Clean rebuild

```bash
# working directory: week-06
bash scripts/stop.sh all
bash scripts/build.sh all
```

`build.sh` runs `package` (it does not run `clean`): if you suspect a stale `target/`, delete `variants/<V>/target/` by hand (it only contains build output, never data) and build again. The jar is also rebuilt by `start.sh` whenever a source file or the pom is newer than it.

### 14.5 Changing a default

Edit the key in `variants/<V>/src/main/resources/application.properties`, then `bash scripts/build.sh V`, then `bash scripts/start.sh --variant V ...`; the properties travel inside the jar. Ports are the exception: they are also in `scripts/lib.sh`, `compose.yaml`, the scenarios and the documents, so changing one is not a runbook operation. See the restart matrix in [07-CONFIGURATION.md](07-CONFIGURATION.md).

---

## 15. BLANK evidence tables

Fill these from a real run on the Mac. No value is predicted here; a filled row is evidence only for that machine, that day and that run order.

### 15.1 Timings and sizes

| What | Variant | Persistence | Measured | Notes |
|---|---|---|---|---|
| `build.sh` for one variant, first run (s) | layered | n/a | | |
| `build.sh` for one variant, first run (s) | clean | n/a | | |
| `build.sh` for one variant, first run (s) | hexagonal | n/a | | |
| `build.sh` for one variant, first run (s) | onion | n/a | | |
| `db-up.sh`, first run, image pull included (s) | n/a | n/a | | |
| `db-up.sh`, image present, volume present (s) | n/a | n/a | | |
| `start.sh` to `started ...` (s) | layered | jdbc | | |
| `start.sh` to `started ...` (s) | clean | memory | | |
| `start.sh` to `started ...` (s) | clean | jdbc | | |
| `start.sh` to `started ...` (s) | hexagonal | memory | | |
| `start.sh` to `started ...` (s) | onion | memory | | |
| jar size (MB) | each | n/a | | |
| `test.sh all` offline (s) | n/a | n/a | | |
| `test.sh all --with-db` (s) | n/a | n/a | | |
| `run-scenario.sh all` (s) | n/a | n/a | | |

### 15.2 Scenario results

| Scenario | Result (`scenario_result=`) | Assertions | Failed | Exit status | Date | Notes |
|---|---|---|---|---|---|---|
| S06-01 | | | | | | |
| S06-02 | | | | | | |
| S06-03 | | | | | | |
| S06-04 | | | | | | |
| S06-05 | | | | | | |
| S06-06 | | | | | | |
| S06-07 | | | | | | |
| S06-08 | | | | | | |
| S06-09 | | | | | | |
| S06-10 | | | | | | |
| S06-11 | | | | | | |
| S06-12 | | | | | | |

### 15.3 Drill outcomes (section 7)

| Variant | Persistence | AFTER_DEBIT: HTTP | AFTER_CREDIT: HTTP | Balances unchanged? | Transfer lookup | Retry id | Replay header present? |
|---|---|---|---|---|---|---|---|
| layered | jdbc | | | | | | |
| clean | memory | | | | | | |
| clean | jdbc | | | | | | |
| hexagonal | memory | | | | | | |
| onion | memory | | | | | | |

A row is not a ranking of the variants: the criterion of the drill is "no trace after a failed transfer", and the PREDICTED result is the same for all of them. A difference would be a contract defect to report.
