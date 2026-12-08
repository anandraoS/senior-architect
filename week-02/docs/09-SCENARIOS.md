# 09 - Scenarios (S02-01 .. S02-10)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled or run: no Maven, no JVM, no Docker, no PostgreSQL, no script. Every number below is labelled PREDICTED (derived from stated assumptions), ILLUSTRATIVE (worked example) or ESTIMATE.
Measured-result tables are blank on purpose. Commands that depend on macOS, Docker Desktop, PostgreSQL behaviour, JDK output formats or Spring Boot 4 / Spring 7 / Jackson 3 behaviour are marked "verify on the Mac" and tied to a check id in
[17-VERIFICATION.md](17-VERIFICATION.md) section 4. Defects found by reading the code are listed in [17-VERIFICATION.md](17-VERIFICATION.md) section 8 and cited here as "17 section 8 item N". Money is simulated, data is fictional, no command here carries a secret.

Related documents: [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md),
[20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md).

## 1. How the scenarios are built

Every scenario is a self-contained bash script in `scenarios/S02-NN.sh`. It starts its own application instance(s) through `scripts/start.sh` (which first makes sure the Compose database is up), drives a bounded workload on loopback, prints evidence, evaluates
assertions and exits 0 (PASS) or non-zero (FAIL) with a final line `scenario_result=PASS|FAIL assertions=N failed=M`. Each script stops what it started through an `EXIT` trap placed INSIDE the `tee` group (item 12, FIXED static). The database container keeps running
between scenarios. A PASS means "the scripted assertions held on that run on that machine"; it is never a performance claim. The assertions are correctness and safety properties (exact counts, invariants, "never more than the pool size", "never `admission_rejected` for a checkout");
speed, throughput and latency are REPORTED, never asserted, except where a generous physical bound is used (successful holds per second under 1.5 times the Little's Law ceiling).

The failure-first workflow (spec 7A.A) used by the scenarios:

```mermaid
flowchart LR
    A["Known state: secure defaults, fixture PHONE-001 stock 3, shoppers S001..S010"] --> B["Baseline: correct implementation under the workload"]
    B --> C["Fault injection: flawed baseline, tiny pool, slow SQL, overload (lab mode, bounded, loopback)"]
    C --> D["Observation: client counters, /admin/stats, pg_stat_activity, db.sh invariants, thread dump, JFR"]
    D --> E["Hypotheses and the evidence that separates them"]
    E --> F["Root cause, fix, retest under the same workload"]
    F --> G["Rollback and cleanup: stop apps, optional reset.sh --yes"]
```

The system under test (simulated infrastructure, one laptop, everything on 127.0.0.1):

```mermaid
flowchart LR
    L["load generator or curl (simulated shoppers)"] --> T["Tomcat request thread (platform, or virtual with --vthreads)"]
    T --> F["RequestContextFilter: request id, X-Deadline-Ms"]
    F --> G1["checkout lane: 4 permits, queue 8, wait 500 ms"]
    F --> G2["read lane: 4 permits, queue 8, wait 500 ms"]
    G1 --> P["HikariCP pool: 10 connections, acquire timeout 1000 ms"]
    G2 --> P
    P --> D[("PostgreSQL 16 container phonerush-w02-db: inventory, reservations, stock_events")]
    W["ExpiryWorker (outside the lanes)"] --> P
    A["admin endpoints (outside the lanes)"] --> P
```

| ID | Title | Script | Flawed baseline | Corrected / control | Instances | Tools needed | Duration (ESTIMATE) |
|---|---|---|---|---|---|---|---|
| S02-01 | Healthy flash sale: ten shoppers, three phones | `scenarios/S02-01.sh` | none (verification of intended behaviour) | atomic checkout | 1 (20201) | java, curl, docker | 20-40 s |
| S02-02 | Duplicate idempotency key: one decrement only | `scenarios/S02-02.sh` | none (verification) | key lookup + unique constraint | 1 | java, curl, docker | 20-40 s |
| S02-03 | Unsafe read-modify-write versus atomic conditional UPDATE | `scenarios/S02-03.sh` | `UnsafeCheckoutStrategy` on 20203, schema `baseline` | `AtomicCheckoutStrategy` on 20201 | 2 | java, curl, docker | 40-70 s |
| S02-04 | Reservation expiry: one unit back; confirm versus expire | `scenarios/S02-04.sh` | none (verification) | guarded updates | 1 (TTL 6 s, worker off) | java, curl, docker | about 30-45 s (two 6-second TTL waits) |
| S02-05 | Platform versus virtual threads, pool size 2 | `scenarios/S02-05.sh` | the claim "virtual threads add capacity" (physical bound demonstration) | pool/hold bound | 1, twice (platform, virtual) | java, curl, docker | about 1.5 min |
| S02-06 | HikariCP pool size sweep 2, 5, 10 | `scenarios/S02-06.sh` | pool too small (demonstration) | pool sized to demand | 1, three times | java, curl, docker | about 2 min |
| S02-07 | Bounded versus unbounded admission under overload | `scenarios/S02-07.sh` | unbounded lanes (lab only) | bounded lanes | 1, twice | java, curl, docker | about 1.5 min |
| S02-08 | Slow SQL and pool timeout | `scenarios/S02-08.sh` | slow SQL plus a tiny pool as the fault | recovery and protected checkout | 1 (pool 2) | java, curl, docker | about 1 min |
| S02-09 | `synchronized` pinning versus `ReentrantLock` on Java 21 | `scenarios/S02-09.sh` | `/lab/pin` | `/lab/nopin` | 1 (virtual threads, 2 carriers, JFR) | java, curl, jcmd, jfr | about 1 min |
| S02-10 | Context propagation and cancellation | `scenarios/S02-10.sh` | naive executor hand-off; client disconnect without a deadline | `RequestContext.wrap`; a deadline that reaches the database | 1 (lab) | java, curl, docker | about 1 min |

List and run:

```bash
# working directory: week-02
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S02-01
bash scripts/run-scenario.sh all
```

Output of one scenario is saved under `.run/results/S02-NN-<timestamp>.txt` (`result_file`). Only one scenario may run at a time: all use port 20201 (S02-03 also 20203) and the one database. `run-scenario.sh all` runs S02-01 .. S02-10 in order and prints a PASS/FAIL table.

Common prerequisites for every scenario: Java 21 on `PATH` (`require_java21` stops with a message otherwise; it never reads or changes `JAVA_HOME`), `curl`, Docker with the Compose plugin and enough memory (check C-18), ports 20201, 20202 and 20203 free of foreign programs
(check C-08; 20202 may already be this project's own container), Maven plus internet access for the first build (`ensure_classes` builds with `-Dmaven.test.skip=true`, which also skips test compilation, BEFORE the timed window: item 8). See [02-SETUP.md](02-SETUP.md).

Things every scenario does and every reader should know:

- **Warm-up.** S02-01, S02-02 and S02-03 run a throwaway shopper `S900` (cart, reserve, confirm) and then reset the fixture, because the first concurrent burst on a cold JVM can take longer than the default 500 ms admission wait and would be reported as a misleading 503 (item 9).
  They also start with `--checkout-max-wait-ms 5000`; the lane stays bounded, it only gets time. S02-05 .. S02-08 warm up too and add the cart of `S001` BEFORE the load starts: cart writes use the READ lane (together with `/products`, `/inventory` and `GET /reservations/{id}`),
  so during a read overload a cart add could itself be shed; checkout and confirm use the separate CHECKOUT lane.
- **`.env` leakage.** `PHONERUSH_POOL_SIZE`, `PHONERUSH_TOMCAT_THREADS`, `PHONERUSH_TTL_SECONDS` from the environment or `.env` apply to scenarios that do not pass the flag; `start.sh` prints one line per tunable with the effective value and its source (item 19). Delete `.env` before runs.
- **Admin token.** Fixture resets and sweeps use the token in `.run/admin-token`, sent through curl's stdin configuration, never on a command line. Manual equivalent used in this document:

```bash
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST 'http://127.0.0.1:20201/admin/expire'
```

- **Cart and reserve by hand.**

```bash
curl -sS -X PUT -H 'Content-Type: application/json' -d '{"qty":1}' http://127.0.0.1:20201/carts/S001/items/PHONE-001
curl -sS -i -X POST -H 'Idempotency-Key: demo-key-0001' http://127.0.0.1:20201/checkout/S001/reserve
```

- **Assertion helpers** (`scripts/lib.sh`): `assert_eq`, `assert_ne`, `assert_ge`, `assert_le`, `assert_float_le`, `assert_one_of`, `assert_contains`, `assert_file_contains`; each prints `PASS` or `FAIL` and `finish_assertions` prints the totals.
- **Reading `load.sh` output** (key=value lines): `sent` counts every request including warm-up; `measured_completed`, the `status_NNN` lines, `timeouts`, `connection_errors`, `dropped`, `unexpected` and the percentiles cover the measured window only (requests that START after the warm-up).
  `throughput_rps` counts every completed measured response whatever its status, so a 503 counts. `percentiles_optimistic=true` is printed when requests have no latency sample (item 46). In the closed model (`--users N`) latency runs from the actual send time; in the open model (`--rate R`) from the intended send time.
- **`db.sh` evidence.** `bash scripts/db.sh invariants [schema]` prints `schema`, `inv_stock_ok`, `total`, `available`, `reserved`, `confirmed`, `reservations_active`, `oversold`; `bash scripts/db.sh activity` prints the sessions of database `phonerush` and `app_connections`, `active_sessions`, `pg_sleep_sessions`.
- **Pass criteria vocabulary.** "Asserted" means a line in the script's assertion list; "reported" means printed for you to read.

Scenario independence: scenarios S02-01..S02-04 use the correct code; S02-05..S02-08 need lab mode only for the `/lab/hold` endpoint; S02-03 is the only one that uses the flawed strategy and it runs it in a separate instance with a separate schema (`baseline`), so the correct data is never touched.

## 2. S02-01 Healthy flash sale: ten shoppers, three phones

Business impact: three phones meet ten simultaneous buyers. The shop must sell exactly three, answer the other seven with a clean "out of stock", and never promise a phone it does not have. Prerequisites: section 1. Working directory: `week-02`.
Configuration key to change: `phonerush.fixture.stock` (reset to N with `bash scripts/seed.sh --stock N`); `phonerush.reservation.mode=atomic`. Flawed baseline: none, because this scenario verifies the intended behaviour; the flawed counterpart is S02-03.

### 2.1 Startup and readiness

```bash
bash scripts/start.sh --checkout-max-wait-ms 5000
bash scripts/health.sh
# PREDICTED: health=UP and database_container=true
```

### 2.2 Baseline command (the sale)

```bash
bash scripts/seed.sh --stock 3
for n in 1 2 3 4 5 6 7 8 9 10; do
  curl -sS -o /dev/null -w "S0$n cart %{http_code}\n" -X PUT -H 'Content-Type: application/json' -d '{"qty":1}' "http://127.0.0.1:20201/carts/S$(printf '%03d' "$n")/items/PHONE-001"
done
curl -sS http://127.0.0.1:20201/inventory/PHONE-001
# PREDICTED: ten times 200; available still 3 (a cart never reserves stock, ADR-005)
java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 10 --stock-check --key-mode unique
```

### 2.3 Fault injection

None: this is the healthy path. The scenario's "fault" is concurrency itself: ten buyers contend for one inventory row, which PostgreSQL serialises with a row lock inside the conditional `UPDATE`.

### 2.4 Observation commands

```bash
curl -sS http://127.0.0.1:20201/inventory/PHONE-001
bash scripts/db.sh invariants
bash scripts/db.sh psql -- -c "select reason, count(*), sum(delta) from stock_events group by reason"
```

### 2.5 Expected symptoms (PREDICTED, not measured)

| Observation | PREDICTED value |
|---|---|
| `carts_ok` | 10; `available` stays 3 until checkout |
| client `reserved` / `out_of_stock` / `other` | 3 / 7 / 0 |
| inventory | `total=3 available=0 reserved=3 confirmed=0 reconciled=true` |
| `db.sh invariants` | `inv_stock_ok=true oversold=false reserved=3 available=0` |
| `stock_events` | three `RESERVE` rows with delta -1 (sum -3) |
| late reserve by `S010` with a new key | 409 `out_of_stock` or `already_reserved` |

### 2.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| `reserved > 3` | the decrement is not atomic (wrong strategy configured, or the SQL changed) | `db.sh invariants` `oversold=true`; `/actuator/health` plus the log line of the chosen strategy; `stock_events.reason` is `UNSAFE_RESERVE` |
| `reserved < 3`, `other > 0` | valid buyers were rejected: lane too small, pool exhausted, cold-start timeout | client `rejected_503`, `deadline_504`, `other_status_*`; `/admin/stats` lane counters (`rejectedWaitTimeout`) |
| `carts_ok < 10` | database or connection trouble before checkout | `/actuator/health`, application log |

### 2.7 Root cause, fix, retest

Root cause (if it fails): see the table above. Fix: the conditional update `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty` plus the reservation insert in one transaction (ADR-003); the checkout wait for a cold JVM (item 9).
Retest: `bash scripts/run-scenario.sh S02-01`.

### 2.8 Rollback and cleanup

`bash scripts/seed.sh --stock 3` resets the fixture; the scenario stops the app by trap; `bash scripts/reset.sh --yes` removes the containers, volume and `.run/` (destructive, explicit).

### 2.9 Automated assertions and pass/fail criteria

18 assertions (PASS requires all): ten cart adds are 200; cart adds did not touch stock (`available` still 3); the client exits 0; client `carts_ok` 10, `reserved` 3, `out_of_stock` 7, `other` 0; inventory `total` 3, `available` 0, `reserved` 3, `confirmed` 0, `reconciled` true;
SQL `inv_stock_ok` true, `oversold` false, `reserved` 3, `available` 0; a late reserve by `S010` is 409 with error `out_of_stock` or `already_reserved`.

### 2.10 Production adaptation

Put the same conditional `UPDATE` behind an idempotency key, shed load at the edge, reconcile `available + reserved + confirmed = total` with a scheduled job and alert on any drift. A queue or database lock does not promise FIFO fairness; fairness is a separate design (Week 15).

### 2.11 Blank result table

| Field | Value |
|---|---|
| Date, machine, versions | |
| `carts_ok`, `reserved`, `out_of_stock`, `other` | |
| inventory (total, available, reserved, confirmed, reconciled) | |
| `inv_stock_ok`, `oversold` | |
| `scenario_result` and assertions | |

## 3. S02-02 Duplicate idempotency key: one decrement only

Business impact: a shopper double-clicks "Reserve" or a mobile client retries after a timeout. Without a key the retry takes a second phone; with one the retry returns the SAME reservation and stock moves once. Re-using one key for a DIFFERENT shopper must be refused, never replayed.
Configuration key to change: the `Idempotency-Key` header (8-64 characters of `[A-Za-z0-9_-]`); the UNIQUE constraint on `reservations.idempotency_key` (ADR-004). Flawed baseline: none; the flawed duplicate-key behaviour of the baseline is shown by `UnsafeCheckoutTest` 5 and S02-03.

### 3.1 Startup and readiness

```bash
bash scripts/start.sh --checkout-max-wait-ms 5000
bash scripts/seed.sh --stock 3
```

### 3.2 Baseline command (sequential duplicate, key re-use)

```bash
curl -sS -X PUT -H 'Content-Type: application/json' -d '{"qty":1}' http://127.0.0.1:20201/carts/S001/items/PHONE-001
curl -sS -X PUT -H 'Content-Type: application/json' -d '{"qty":1}' http://127.0.0.1:20201/carts/S002/items/PHONE-001
curl -sS -i -X POST -H 'Idempotency-Key: s0202-key-s001' http://127.0.0.1:20201/checkout/S001/reserve   # twice
curl -sS -i -X POST -H 'Idempotency-Key: s0202-key-s001' http://127.0.0.1:20201/checkout/S002/reserve   # key of S001 used by S002
```

### 3.3 Fault injection command (concurrent duplicates)

Six concurrent POSTs for `S002` with ONE key (a retry storm in miniature), then five shoppers sharing one key through the client:

```bash
for i in 1 2 3 4 5 6; do
  curl -sS -o /dev/null -w '%{http_code}\n' -X POST -H 'Idempotency-Key: s0202-dup-s002' http://127.0.0.1:20201/checkout/S002/reserve &
done; wait
bash scripts/seed.sh --stock 3
java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 5 --key-mode same --stock-check
```

### 3.4 Observation commands

```bash
curl -sS http://127.0.0.1:20201/inventory/PHONE-001
bash scripts/db.sh invariants
bash scripts/db.sh psql -- -c "select idempotency_key, shopper_id, status from reservations order by created_at"
```

### 3.5 Expected symptoms (PREDICTED)

| Step | PREDICTED outcome |
|---|---|
| A: first call | 201, `"replayed":false`, available 3 to 2 |
| A: second call, same key and shopper | 200, `"replayed":true`, the same `reservationId`, available still 2 |
| B: `S002` with the key of `S001` | 422 `idempotency_key_reused`, stock unchanged (2) |
| C: six concurrent duplicates for `S002` | exactly one 201, the rest 200 (replays) (a 409 is tolerated by the script but not predicted), one more decrement (available 1), one reservation id |
| D: five shoppers, one shared key, after a reset | `reserved=1`, `key_reused=4`, reserved quantity 1 |

How the concurrent case works: all six requests find no row for the key; each decrements under the row lock one after the other; the first insert wins; the other five hit the unique index, their transactions roll back (returning the unit), and the winner's row is re-read and replayed (ADR-004, item 2). A request that arrives when the last unit was just taken re-reads the key after the failed decrement, so it replays instead of reporting `out_of_stock`.

### 3.6 Hypotheses and evidence

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| a second decrement | lookup and insert are not covered by the unique constraint, or the duplicate violation was not rolled back | `available` after the replay; `stock_events` sum; `reservations` row count |
| 500 or 503 on the concurrent duplicate | the duplicate-key violation was not mapped to a replay | application log line (exception class), status codes of the six calls |
| 409 `out_of_stock` for a retry | the item 2 regression (no re-read after a failed decrement) | status mix; `AtomicCheckoutTest` 5 |

### 3.7 Root cause, fix, retest

Root cause: a check-then-act on the key. Fix: the UNIQUE constraint is the arbiter, the transaction rolls back the decrement, the key is re-read. Retest: rerun the scenario and `AtomicCheckoutTest` 4-7.

### 3.8 Rollback and cleanup

`bash scripts/seed.sh --stock 3`; the trap stops the app.

### 3.9 Automated assertions and pass/fail criteria

22 assertions: carts added (2); A: first 201 and not a replay, second 200 and a replay, same reservation id, available 2; B: 422, error `idempotency_key_reused`, available still 2; C: no outcome other than 200, 201 or 409, exactly one 201, one distinct reservation id, available 1, INV-STOCK holds, two active reservations;
D: client exit 0, `reserved` 1, `key_reused` 4, INV-STOCK holds, reserved quantity 1.

### 3.10 Production adaptation

Expire stored keys after a retention window, scope keys per tenant, store a hash of the request so that a key re-used with a different body is also detected, and return the stored response byte for byte. A key whose reservation has EXPIRED replays as 200 with status EXPIRED (item 24): clients must read `status`.

### 3.11 Blank result table

| Field | Value |
|---|---|
| A: codes and `replayed` | |
| B: code and error | |
| C: counts of 201, 200, 409, other; distinct ids | |
| D: `reserved`, `key_reused` | |
| final `available` and `inv_stock_ok` | |

## 4. S02-03 Unsafe read-modify-write versus atomic conditional UPDATE

Business impact: "read the stock, check it, write stock minus one" looks right in a single-user test and silently oversells under concurrency (a lost update): three phones, five or ten promises. The atomic statement does the check and the decrement in one step.
Configuration keys: `phonerush.reservation.mode` (`atomic` | `unsafe`; `unsafe` needs `phonerush.lab.enabled=true` or startup is refused), `phonerush.lab.unsafe-gap-ms` (an AMPLIFIER of the race window: the race exists without it). The flawed baseline runs as a SEPARATE instance on 20203 in schema `baseline`; the correct instance is on 20201 in schema `phonerush`.

### 4.1 Startup and readiness

```bash
bash scripts/start.sh --checkout-max-wait-ms 5000                         # atomic, 20201
bash scripts/start.sh --baseline --gap-ms 50 --checkout-max-wait-ms 5000  # FLAWED, 20203, lab on, unsafe strategy
bash scripts/health.sh && bash scripts/health.sh --baseline
```

### 4.2 Baseline command (the correct instance)

```bash
bash scripts/seed.sh --stock 3
java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 10 --stock-check --key-mode unique --base http://127.0.0.1:20201
bash scripts/db.sh invariants phonerush
```

### 4.3 Fault injection command (the flawed instance)

```bash
bash scripts/seed.sh --baseline --stock 3
java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 10 --stock-check --key-mode unique --base http://127.0.0.1:20203
bash scripts/db.sh invariants baseline
```

### 4.4 Observation commands

```bash
curl -sS http://127.0.0.1:20203/inventory/PHONE-001
bash scripts/db.sh psql --schema baseline -- -c "select reason, count(*), sum(delta) from stock_events group by reason"
bash scripts/db.sh psql --schema baseline -- -c "select status, count(*) from reservations group by status"
```

### 4.5 Expected symptoms (PREDICTED)

| Instance | PREDICTED |
|---|---|
| atomic (20201) | `reserved=3`, `out_of_stock=7`, `inv_stock_ok=true`, `oversold=false` |
| flawed (20203), gap 50 ms | the ten buyers read `available=3` almost together, each passes the check `read >= 1` and writes the ABSOLUTE value `read - 1 = 2`: `reserved` well above 3 (up to 10), `available` 2 (or similar), `inv_stock_ok=false`, `oversold=true`; the CHECK constraints stay silent because every written value is legal; `stock_events` rows have reason `UNSAFE_RESERVE` and their sum does not match the stock row |

A race is PROBABILISTIC: the script prints `baseline_race_observed=true|false` and does NOT fail when it is not observed. If it is `false`, widen the window (`bash scripts/start.sh --baseline --gap-ms 200`, repeat the commands above) or rely on the deterministic proof in `UnsafeCheckoutTest` 1-5 (barriers, 10 section 4.3, item 25).

### 4.6 Hypotheses and evidence

| Hypothesis | Evidence |
|---|---|
| lost update (read-modify-write without a lock) | `reserved > total`, `inv_stock_ok=false`, many reservations with the same read value; `stock_events` UNSAFE_RESERVE rows |
| missing CHECK constraint | the CHECKs exist and did not fire (`UnsafeCheckoutTest` 2): constraints cannot catch a lost update that writes a legal value |
| retry duplicates | with `--key-mode same` one shopper key duplicates double-decrement in the baseline (`UnsafeCheckoutTest` 5) |

### 4.7 Root cause, fix, retest

Root cause: the check and the write are separate statements and the write is absolute, so two writers overwrite each other. Fix: `AtomicCheckoutStrategy` (conditional `UPDATE`; alternatives `SELECT ... FOR UPDATE` or optimistic locking with a version column and bounded retry, ADR-003). Retest: the same `FlashSaleClient` run against 20201; the atomic schema must be unaffected by the baseline run.

### 4.8 Rollback and cleanup

Restart without `--baseline`; the baseline schema is only reset, never shared with the normal one. `bash scripts/stop.sh` stops both instances.

### 4.9 Automated assertions and pass/fail criteria

14 assertions: atomic: client exit 0, `reserved` 3, `out_of_stock` 7, SQL reserved 3, INV-STOCK holds, not oversold, schema unaffected after the baseline run (INV-STOCK, reserved 3); baseline: its mode is `unsafe`, it listens on 20203, the client completed, ten carts were added, the invariant query read schema `baseline`, fixture total is 3.
The race itself is reported, not asserted.

### 4.10 Production adaptation

Prefer one conditional `UPDATE`, or `SELECT ... FOR UPDATE`, or optimistic locking with a version column and a bounded retry; add a reconciliation job; never rely on a CHECK constraint alone to catch lost updates; never ship a flawed mode switch (here it is refused without lab mode).

### 4.11 Blank result table

| Field | Atomic (20201) | Flawed (20203) |
|---|---|---|
| `reserved`, `out_of_stock`, `other` | | |
| `available`, `reserved`, `confirmed` in SQL | | |
| `inv_stock_ok`, `oversold` | | |
| `baseline_race_observed` | n/a | |
| gap used (ms) | n/a | |

## 5. S02-04 Reservation expiry: one unit back, confirm versus expire is mutually exclusive

Business impact: a shopper who reserves and walks away must not hold a phone forever, or the shop sells out to ghosts. The sweep must give back exactly the reserved unit (once), a late payment must be refused after expiry, and a payment that races with the sweep must end in exactly one of CONFIRMED or EXPIRED.
Configuration keys: `phonerush.reservation.ttl-seconds` (`start.sh --ttl-seconds N`), `phonerush.expiry.worker-enabled` (`start.sh --no-worker`), `phonerush.expiry.interval-ms`, `phonerush.expiry.batch`. Time comes from the injected `Clock` (ADR-006). Flawed baseline: none; failure demonstrated: double release and confirm-and-expire are the failures this scenario would show if the guarded updates were wrong.

### 5.1 Startup and readiness

```bash
bash scripts/start.sh --ttl-seconds 6 --no-worker    # the worker is off: the scenario sweeps with POST /admin/expire
bash scripts/seed.sh --stock 3
```

### 5.2 Baseline command (before the TTL)

```bash
# S001 and S002 reserve; S002 confirms; an early sweep expires nothing
curl -sS -X POST -H 'Content-Type: application/json' -d '{"paymentMethod":"SIMULATED_OK"}' "http://127.0.0.1:20201/reservations/<reservationId-of-S002>/confirm"
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST http://127.0.0.1:20201/admin/expire
```

### 5.3 Fault injection command (time passes, and a race)

After the 6 s TTL the sweep runs, a late confirm is attempted, then a second sweep. Part C repeats with five reservations (stock 5) and fires confirms and a sweep together around the deadline:

```bash
sleep 7
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST http://127.0.0.1:20201/admin/expire
curl -sS -i -X POST -H 'Content-Type: application/json' -d '{"paymentMethod":"SIMULATED_OK"}' "http://127.0.0.1:20201/reservations/<reservationId-of-S001>/confirm"
```

### 5.4 Observation commands

```bash
curl -sS "http://127.0.0.1:20201/reservations/<id>"
curl -sS http://127.0.0.1:20201/inventory/PHONE-001
bash scripts/db.sh invariants
bash scripts/db.sh psql -- -c "select reason, count(*), sum(delta) from stock_events group by reason"
```

### 5.5 Expected symptoms (PREDICTED)

| Step | PREDICTED |
|---|---|
| sweep before the TTL | `{"expired":0}` |
| `S002` confirm before the TTL | 200, status CONFIRMED, payment reference `SIM-xxxxxxxx` |
| available before expiry | 1 (3 minus two reserved) |
| sweep after the TTL | `{"expired":1}` (only `S001`; `S002` is CONFIRMED), available 2 |
| late confirm of `S001` | 409 `reservation_expired` |
| second sweep | `{"expired":0}`, available still 2 |
| race (five reservations around the deadline) | every reservation ends CONFIRMED (confirm 200) or EXPIRED (confirm 409), never both; the 200 count equals the CONFIRMED count; `available = 5 - confirmed`; INV-STOCK holds; which side wins near the boundary is timing dependent and is only REPORTED |

### 5.6 Hypotheses and evidence

| Hypothesis | Evidence |
|---|---|
| double release (stock above total) means the sweep is not guarded by status | `available > total` is impossible by the CHECK; instead look for two `EXPIRE` events for one reservation id |
| a CONFIRMED and EXPIRED row for one reservation means confirm and expire are not mutually exclusive | `GET /reservations/{id}` status versus the confirm status code; `db.sh invariants` `confirmed` count |
| clock confusion (application clock versus database `now()`) | the response `expiresAt` versus `date -u`; ADR-006 and item 27 |

### 5.7 Root cause, fix, retest

Fix: the two guarded `UPDATE` statements, confirm `WHERE status='RESERVED' AND expires_at > :now` and expiry `WHERE status='RESERVED' AND expires_at <= :now ... RETURNING sku, qty`; the unit is returned in the same transaction that wins the expiry update. Retest: `ExpiryTest` (frozen clock, deterministic) and this scenario.
Known hazard outside the scenario: a payment authorised by the simulator before the guarded confirm refuses (item 34) and a lock-order deadlock between the sweep and a re-checkout (item 18, runbook RB-07).

### 5.8 Rollback and cleanup

`bash scripts/seed.sh --stock 3`; the trap stops the app.

### 5.9 Automated assertions and pass/fail criteria

23 assertions: reserve S001 and S002 are 201; confirm S002 is 200 and CONFIRMED; the early sweep answers 200 and expires 0; available 1 before expiry; the sweep after the TTL expires exactly 1; available 2; a late confirm is 409 `reservation_expired`; a second sweep expires 0 and available stays 2;
INV-STOCK holds and one unit is CONFIRMED; race: all five reservations were created, every confirm answered 200 or 409 and matched the final status, none is left RESERVED, confirm-200 count equals CONFIRMED count, INV-STOCK holds, reserved quantity 0, confirmed equals the CONFIRMED count, available equals 5 minus confirmed.

### 5.10 Production adaptation

Sweep in small batches with `SKIP LOCKED`, expose the age of the oldest due reservation as a metric, take time from one clock source (here the injected `Clock`; skew between replicas is the ADR-006 trade-off), and compensate payments that are authorised for reservations that expired (later weeks).

### 5.11 Blank result table

| Field | Value |
|---|---|
| early sweep, TTL sweep, second sweep (`expired`) | |
| `available` at each point | |
| late confirm status | |
| race: CONFIRMED count, EXPIRED count, bad answers | |
| `inv_stock_ok` | |

## 6. S02-05 Platform threads versus virtual threads on a database-bound read workload (pool size 2)

Business impact: "switch on virtual threads and the service scales" is a popular claim. When the bottleneck is a small connection pool, more threads only mean more requests WAITING. The database capacity stays pool size divided by hold time.
Configuration keys: `spring.threads.virtual.enabled` (`start.sh --vthreads`), `spring.datasource.hikari.maximum-pool-size` (`start.sh --pool 2`, which also sets `minimum-idle`), the hold time through `/lab/hold?ms=` (0..5000 capped), the read lane (4 permits, queue 8, wait 500 ms).
Flawed baseline: the claim itself; the "flaw" is a design assumption, shown by the physical bound. Two phases on one scenario run: platform threads, then virtual threads.

### 6.1 Startup and readiness

```bash
bash scripts/start.sh --lab --pool 2              # phase 1: platform threads
bash scripts/health.sh
# later: bash scripts/stop.sh && bash scripts/start.sh --lab --pool 2 --vthreads
```

### 6.2 Baseline command (the bound)

```bash
java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool 2 --hold-ms 200
# ILLUSTRATIVE: ideal_max_tps=10.00 (2 / 0.2 s); this is an upper bound before overhead, not a measurement
```

Little's Law: L = lambda x W. With a pool of N connections each held W seconds per request, at most N / W requests per second can complete (here 2 / 0.2 = 10 per second) whatever the number of threads. Virtual threads make waiting cheap; they do not add connections.

### 6.3 Fault injection command (the load)

```bash
bash scripts/load.sh --name s0205-platform -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 50 --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label s0205-platform
```

### 6.4 Observation commands

```bash
bash scripts/db.sh activity                                  # sampled during the load: app_connections never above 2
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20201/admin/stats
curl -sS -i -X POST -H 'Idempotency-Key: s0205-probe-0001' http://127.0.0.1:20201/checkout/S001/reserve   # during the load, after a cart add
```

### 6.5 Expected symptoms (PREDICTED, ILLUSTRATIVE)

`/lab/hold` keeps one connection for 200 ms. With pool 2 at most 10 successful holds per second, whichever thread model serves the requests (about 150 in the 15 s window). The 50 virtual users are mostly answered 503 quickly: 4 permits and 8 waiting places in the read lane, so about 38 of 50 users are shed at once with
`admission_rejected`; those admitted wait for one of two connections (up to 1000 ms) and some get `db_busy`. The virtual-thread phase is NOT predicted to beat the platform phase by a meaningful factor; differences are within noise or come from cheaper waiting. The checkout, which has its own lane, is attempted during the saturation:
it either succeeds (201) or is refused cleanly (503/504) but NEVER with `admission_rejected`. `/admin/stats` reports `virtualThreads=false` then `true` (item 50). Item 42: the Tomcat thread limit is never the bottleneck in either phase.

Worked example (ILLUSTRATIVE): 50 users, all admitted with no lane, pool 2, hold 200 ms: queue wait for a connection is about (50 / 2 - 1) x 0.2 s = 4.8 s, far above the 1 s connection timeout, so most requests would fail with `db_busy` after 1 s; the lane turns that into a millisecond rejection.

### 6.6 Hypotheses and evidence

| Hypothesis | Evidence |
|---|---|
| database-bound (the pool) | DB sessions never exceed the pool size; successful holds per second stay at or below the bound; `pool.pending` above 0 |
| thread-bound (Tomcat) | Tomcat threads busy at the maximum (thread dump); not predicted here (200 threads, 50 users) |
| CPU-bound | high `process.cpu.usage`; not predicted (the work is `pg_sleep` inside PostgreSQL) |

### 6.7 Root cause, fix, retest

Root cause: a small connection pool held by slow statements. Fix (none for the physics): size the pool from the database, shed load early (bounded admission), shorten the transaction, and measure queue wait (`hikaricp.connections.pending`, `.usage`) instead of thread count. Retest: repeat both phases with `--pool 5` and compare to S02-06.

### 6.8 Rollback and cleanup

Restart without `--vthreads` and `--pool` (defaults: platform threads, pool 10). The trap stops the app; `.run/` keeps result files.

### 6.9 Automated assertions and pass/fail criteria

Per phase, 12 assertions plus one conditional: the generator completed requests; at least one hold succeeded; no response outside {200, 503}; the generator reports no unexpected status; no connection errors; successful holds per second stay under 1.5 times the Little's Law ceiling (15 per second);
DB sampling produced data; DB sessions of the application never exceed the pool size (2); `/admin/stats` reports the expected `virtualThreads`; the checkout during saturation is 201, 503 or 504; (conditional) a refused checkout is never `admission_rejected`; INV-STOCK holds and not oversold.
The comparison is printed as a REPORTED direction, not asserted.

### 6.10 Production adaptation

Size pools from the database's capacity, not from the thread count; keep timeouts and admission limits in front of the pool; measure queue wait rather than thread count; remember the total across replicas (11 section 2).

### 6.11 Blank result table

| Field | Platform | Virtual |
|---|---|---|
| `measured_completed`, `status_200`, `status_503` | | |
| successful holds per second (`status_200 / measured_seconds`) | | |
| p50, p95, p99 (ms), `timeouts`, `connection_errors` | | |
| max `app_connections` sampled | | |
| `rejectedQueueFull`, `rejectedWaitTimeout` (read lane) | | |
| checkout status during the load | | |

## 7. S02-06 HikariCP pool size sweep (2, 5, 10) under the same hold time

Business impact: pool size sets how many requests the database works on at once. Too small: the service queues and rejects while the database is idle. Too big: the database drowns in sessions (and across replicas in connections). The number comes from measurement and arithmetic, not habit.
Configuration keys: `spring.datasource.hikari.maximum-pool-size` (`start.sh --pool N`), `connection-timeout` (1000 ms), hold time via `/lab/hold?ms=`. `--unbounded` switches the lanes off so that ONLY the pool limits concurrency (with the default read lane of 4 permits, pools of 5 and 10 could never be used by `/lab/hold`: itself a lesson in layered limits).

### 7.1 Startup and readiness

```bash
bash scripts/start.sh --lab --unbounded --pool 2     # then 5, then 10
```

### 7.2 Baseline command (the bounds)

```bash
for n in 2 5 10; do java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool "$n" --hold-ms 200; done
# ILLUSTRATIVE ideal_max_tps: 10, 25, 50
```

### 7.3 Fault injection command

```bash
bash scripts/load.sh --name s0206-pool2 -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 50 --duration 12 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label s0206-pool2
```

### 7.4 Observation commands

```bash
bash scripts/db.sh activity
curl -sS 'http://127.0.0.1:20201/actuator/metrics/hikaricp.connections.pending?tag=pool:phonerush'     # name UNVERIFIED, check C-05
```

### 7.5 Expected symptoms (PREDICTED, ILLUSTRATIVE)

| Pool | Ceiling (successful holds/s) | Wait for a connection with 50 users (ILLUSTRATIVE) | PREDICTED outcome |
|---|---|---|---|
| 2 | 10 | (50/2 - 1) x 0.2 = 4.8 s, above the 1 s timeout | most requests end 503 `db_busy` after 1 s; successes near 10/s |
| 5 | 25 | (50/5 - 1) x 0.2 = 1.8 s, above 1 s | many `db_busy`; successes near 25/s |
| 10 | 50 | (50/10 - 1) x 0.2 = 0.8 s, below 1 s | few or no `db_busy`; successes near 50/s |

Measured throughput rises with the pool and stays at or below each ceiling; the 503 share falls; DB sessions of the application equal the pool size at most. Only the safety properties are asserted. A bigger pool is NOT a free win: the hold time here is `pg_sleep`, which consumes no CPU in PostgreSQL;
with real queries the hold time grows with the number of concurrent sessions (contention), the curve flattens and then falls.

### 7.6 Hypotheses and evidence

| Hypothesis | Evidence |
|---|---|
| pool too small (requests wait for a connection) | `pool.pending > 0`, `db_busy` 503 share, sessions equal to the pool size |
| database slow (statement time grows with the pool) | the same sessions but longer `query_start` ages in `pg_stat_activity`; not predicted with `pg_sleep` |

### 7.7 Root cause, fix, retest

Fix: size the pool to the database (a small multiple of the core count, then measure), keep the connection wait bounded, and put admission in front. Retest: rerun the phase with the next size and compare against the ceiling.

### 7.8 Rollback and cleanup

Restart without `--pool` (default 10) and without `--unbounded`.

### 7.9 Automated assertions and pass/fail criteria

Per pool size, 8 assertions: the generator completed requests; at least one hold succeeded; no response outside {200, 503}; no unexpected status; no connection errors; successful holds per second under 1.5 times the ceiling (15, 37.5, 75); DB sampling produced data; DB sessions never exceed the pool size.

### 7.10 Production adaptation

Total connections = replicas x pool must stay under `max_connections` (here 100, about 97 usable, item 39) with head-room for migrations and monitoring; put a pooler (PgBouncer) in front before adding replicas ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)).

### 7.11 Blank result table

| Pool | `status_200` per second | `status_503` share | p95 (ms) | max `app_connections` | pending (max seen) |
|---|---|---|---|---|---|
| 2 | | | | | |
| 5 | | | | | |
| 10 | | | | | |

## 8. S02-07 Bounded versus unbounded admission under overload

Business impact: during a flash sale the product page is hammered by browsers and bots. If every request may queue for the database, latency explodes for everybody INCLUDING the few people trying to pay. A bounded lane rejects the excess in milliseconds ("503, retry in 1 s") and keeps capacity for checkout.
Configuration keys: `phonerush.admission.mode` (`bounded` | `unbounded`; unbounded needs lab mode), `phonerush.admission.read.max-concurrent` / `max-queue` / `max-wait-ms`, `spring.datasource.hikari.maximum-pool-size`, `connection-timeout`. Flawed baseline: unbounded lanes (lab only).

### 8.1 Startup and readiness

```bash
bash scripts/start.sh --lab --pool 10                  # phase 1: bounded lanes (4 permits, queue 8, wait 500 ms)
# later: bash scripts/stop.sh && bash scripts/start.sh --lab --pool 10 --unbounded
```

### 8.2 Baseline command (bounded)

```bash
bash scripts/load.sh --name s0207-bounded -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 100 --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label s0207-bounded
```

### 8.3 Fault injection command (unbounded)

Same load against the instance started with `--unbounded`.

### 8.4 Observation commands

```bash
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20201/admin/stats    # twice during the load
bash scripts/db.sh activity
curl -sS -i -X POST -H 'Idempotency-Key: s0207-probe-0001' http://127.0.0.1:20201/checkout/S001/reserve                 # during the load, after a cart add
```

### 8.5 Expected symptoms (PREDICTED, ILLUSTRATIVE)

| Aspect | Bounded | Unbounded |
|---|---|---|
| read admission | at most 4 holds at a time, 8 waiting, the rest shed in milliseconds with 503 `admission_rejected` and `Retry-After: 1` | everybody enters |
| successful holds per second (ceiling) | 4 / 0.2 s = 20 (the LANE is below the pool of 10) | 10 / 0.2 s = 50 (the pool) |
| 503 mix | mostly `admission_rejected`, fast | `db_busy` after waiting the full 1000 ms connection timeout (100 users: wait about (100/10 - 1) x 0.2 = 1.8 s, above 1 s) |
| tail latency (p95) | low (rejections are quick, admitted work waits at most 500 ms for a permit) | high (about the connection timeout for failures) |
| checkout during the load | 201: reads use at most 4 of the 10 connections and the checkout lane is separate, so connections remain for payment | competes for the same pool: slower, or 503 `db_busy` after 1 s |
| queue growth | `peakWaiting` of the read lane at most 8 | queues inside Hikari (`pending` near 90) |

Honest reading: bounded admission does NOT raise read throughput here (its ceiling of 20 per second is below the unbounded 50); its value is predictable latency, cheap rejection and protected checkout. An operator who sets the lane larger than the pool (or removes it) gets the unbounded behaviour. Items 35 and 44: the admin endpoints, the expiry worker and `/lab/pin`, `/lab/nopin`, `/lab/context` bypass the lanes.

### 8.6 Hypotheses and evidence

| Hypothesis | Evidence |
|---|---|
| queueing in front of the pool (unbounded) | `pool.pending` high, failures after about 1000 ms, p95 near the timeout |
| slow database | sessions `active` with long `query_start` ages; not predicted (`pg_sleep`) |
| lane too small for legitimate traffic | high `rejectedQueueFull` with an idle pool: raise `max-concurrent` toward the pool size |

### 8.7 Root cause, fix, retest

Fix: bounded lanes (a bulkhead) with a short wait, `Retry-After` on rejection, separate lanes for checkout and reads (ADR-010). Retest: repeat both phases after changing the lane size to 8 and compare with 11 section 12.

### 8.8 Rollback and cleanup

Restart without `--unbounded` (bounded is the default; the unbounded choice is refused without lab mode: `SecureDefaultsTest` 6).

### 8.9 Automated assertions and pass/fail criteria

Per phase, 11 assertions plus up to 2 conditional: the generator completed requests; at least one hold succeeded; no response outside {200, 503}; no unexpected status; no connection errors; DB sampling produced data; DB sessions never exceed 10; the checkout is 201, 503 or 504;
the service recovers after the load (`GET /products/PHONE-001` is 200); INV-STOCK holds; not oversold; (conditional) a refused checkout is never `admission_rejected`; (conditional, bounded phase only) the checkout is 201 (a PREDICTED design guarantee).

### 8.10 Production adaptation

Put the same limits at the gateway as well, export rejected and queued counters, alert on queue wait, keep the reject path cheaper than the work it protects, and give checkout its own protected capacity.

### 8.11 Blank result table

| Field | Bounded | Unbounded |
|---|---|---|
| `status_200`, `status_503` per second | | |
| 503 split (`admission_rejected` / `db_busy`) from the server log or `/admin/stats` | | |
| p50, p95, p99 (ms) | | |
| max `pool.pending`, `peakWaiting` | | |
| checkout status and time | | |
| recovery `GET /products` | | |

## 9. S02-08 Slow SQL and pool timeout: pool saturates, `db_busy`, `pg_stat_activity` evidence, recovery

Business impact: one slow query pattern (a report, a missing index, a lock wait) holds connections for seconds. With a small pool every connection ends up held, new requests wait, give up after the connection timeout, and the user sees "service busy". The POOL, not the CPU, runs out, and the evidence is in the database.
Configuration keys: `spring.datasource.hikari.maximum-pool-size` (`--pool 2`), `connection-timeout` (1000 ms), `spring.jdbc.template.query-timeout` (2 s outside transactions; the lab holds run inside a 10 s transaction timeout, items 3 and 41), hold time via `/lab/hold?ms=`.
Flawed baseline: slow SQL plus a tiny pool is the fault.

### 9.1 Startup and readiness

```bash
bash scripts/start.sh --lab --pool 2
```

### 9.2 Baseline command (a healthy read and checkout)

```bash
curl -sS http://127.0.0.1:20201/products/PHONE-001
```

### 9.3 Fault injection command

```bash
bash scripts/load.sh --name s0208 -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=1500' --users 8 --duration 12 --warmup 1 --timeout-ms 10000 --expect-statuses 200,503 --label s0208
# during the load: six GET /products/PHONE-001 probes and one POST /checkout/S001/reserve
```

### 9.4 Observation commands

```bash
bash scripts/db.sh activity     # state active, wait_event PgSleep, query text pg_sleep; app_connections never above 2
bash scripts/db.sh locks
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20201/admin/stats    # pool.active, pool.pending
```

### 9.5 Expected symptoms (PREDICTED)

Two connections are held by `/lab/hold` (1.5 s each). The read lane admits 4: two hold connections, two wait up to 1 s for one and get 503 `db_busy`; the rest wait up to 500 ms for a permit or find the lane's 8 places full and get 503 `admission_rejected` (the probe reads therefore answer 200, `db_busy` or `admission_rejected` only).
`pg_stat_activity` shows 1-2 active sessions running `pg_sleep` and never more than 2 application sessions. A checkout during the saturation either succeeds (201) or is refused cleanly with 503 `db_busy` (it needs a connection and waits up to 1 s), but NEVER with `admission_rejected` (its lane is separate from the read lane).
After the load everything recovers: `GET /products` is 200, no `pg_sleep` session remains, a checkout is 201. A connection LEAK would not recover: that is how a slow query is distinguished from a leak. Item 40: a stopped database would give the same `db_busy` to clients; only the log and health tell them apart.

### 9.6 Hypotheses and evidence

| Hypothesis | Evidence |
|---|---|
| slow SQL holding connections | `pg_stat_activity` state `active`, wait event `PgSleep`, query text; recovery once the holders finish |
| pool too small | `pool.pending > 0` with an otherwise idle database |
| connection leak | `pool.active` stays at the maximum after the load, sessions `idle in transaction`; none predicted here (`DeadlineCancellationTest` 9 guards the cancellation path) |

### 9.7 Root cause, fix, retest

Fix: find and fix the slow statement (index, query shape), shorten transactions, set statement timeouts, size the pool deliberately and keep a bounded wait. Retest: rerun with `--pool 10` (the same 8 users then fit) and with `holdMs` halved.

### 9.8 Rollback and cleanup

Restart without `--pool` (default 10); the trap stops the app.

### 9.9 Automated assertions and pass/fail criteria

15 assertions plus one conditional: the generator completed requests; no response outside {200, 503}; no unexpected status; no connection errors; DB sampling produced data; saturation was observed (503 during the load or `db_busy` in the probes: the headline claim, item 10); at least one `pg_sleep` session was seen;
app sessions never above 2; probe reads only 200 / `db_busy` / `admission_rejected`; the checkout during saturation is 201, 503 or 504; (conditional) a refused checkout is never `admission_rejected`; recovery read is 200; no `pg_sleep` session remains; a post-load checkout is 201; INV-STOCK holds; not oversold.

### 9.10 Production adaptation

Alert on `pool.pending > 0` for more than a few seconds, log slow statements (`log_min_duration_statement` is 250 ms in `compose.yaml`), use `pg_stat_statements` to rank them, set a statement timeout shorter than the request deadline, and set `lock_timeout` on the role.

### 9.11 Blank result table

| Field | Value |
|---|---|
| load: `status_200`, `status_503` | |
| probe reads (codes) | |
| checkout during saturation (code, error) | |
| `max_pg_sleep_sessions`, `max_app_connections` | |
| recovery: read, post-load checkout | |

## 10. S02-09 `synchronized` pinning of virtual threads on Java 21 versus `ReentrantLock`

Business impact: virtual threads are cheap only while they can unmount from their carrier when they block. On Java 21 a blocking call inside `synchronized` PINS the virtual thread: it keeps its carrier, and with a small carrier pool a handful of such requests stalls everything. The symptom is latency with idle CPU after "just turning on virtual threads".
Configuration keys: `spring.threads.virtual.enabled` (`--vthreads`), `-Djdk.virtualThreadScheduler.parallelism` and `maxPoolSize` (`--carriers N`), the endpoints `/lab/pin?ms=` (synchronized) and `/lab/nopin?ms=` (`ReentrantLock`). Flawed baseline: `/lab/pin`; control: `/lab/nopin`. Both bypass the lanes (items 35, 44).

### 10.1 Startup and readiness

```bash
bash scripts/start.sh --lab --vthreads --carriers 2 --unbounded --jfr .run/s0209.jfr --trace-pinned
bash scripts/health.sh
# PREDICTED: .run/mode records vthreads=true and carriers=2; /admin/stats shows "virtualThreads":true (verify on the Mac, C-06, C-11)
```

### 10.2 Baseline command (no pinning)

```bash
bash scripts/load.sh --name s0209-nopin -- --base http://127.0.0.1:20201 --path '/lab/nopin?ms=300' --users 20 --requests 20 --duration 30 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-nopin
```

### 10.3 Fault injection command (pinning)

```bash
bash scripts/load.sh --name s0209-pin -- --base http://127.0.0.1:20201 --path '/lab/pin?ms=300' --users 20 --requests 20 --duration 30 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-pin
```

### 10.4 Observation commands

```bash
bash scripts/thread-dump.sh --json          # while /lab/pin is loaded; the JSON dump also lists VIRTUAL threads
bash scripts/jfr.sh dump .run/s0209-dump.jfr
bash scripts/jfr.sh pinned .run/s0209-dump.jfr
```

### 10.5 Expected symptoms (PREDICTED, ILLUSTRATIVE)

With 2 carriers and 20 simultaneous requests that each wait 300 ms: `/lab/nopin` finishes in about 0.3 to 0.6 s in total (waiting virtual threads unmount; the carriers are free). `/lab/pin` needs about 20 x 0.3 s / 2 = 3 s (each waiting request keeps a carrier), so the run is roughly five to ten times slower and the CPU stays idle.
JFR shows `jdk.VirtualThreadPinned` events whose stack contains `LabController`; `--trace-pinned` prints short pinned-thread lines to the log; the thread dump shows carrier threads parked in `Thread.sleep` inside the pinned frame. All 20 requests still answer 200 in both runs. Timing is only REPORTED (item 21: the scenario can pass without showing pinning).
JDK 24 and later (JEP 491) remove monitor pinning; on JDK 21 the effect is expected.

### 10.6 Hypotheses and evidence

| Hypothesis | Evidence |
|---|---|
| pinning (`synchronized` or a native frame) | `jdk.VirtualThreadPinned` events, `-Djdk.tracePinnedThreads` lines, carriers blocked in the dump |
| saturated downstream | the same latency with `/lab/nopin`; pool or database metrics high |
| too few carriers | `maxPoolSize` 2 in `.run/mode`; the effect disappears with `--carriers 8` |

### 10.7 Root cause, fix, retest

Fix: replace `synchronized` around blocking calls with `java.util.concurrent` locks, upgrade to a JDK without monitor pinning, never shrink the carrier pool to "protect" something. Retest: run `/lab/pin` again with default carriers (one per core: the effect shrinks if you have 8 or more cores and only 20 requests).

### 10.8 Rollback and cleanup

Restart without `--vthreads` and `--carriers`. Recordings can contain sensitive data: delete `.run/` with `bash scripts/reset.sh --yes`, and never share a `.jfr` file (12 section 8).

### 10.9 Automated assertions and pass/fail criteria

14 assertions: the instance really runs 2 carriers and virtual threads (mode file); `/admin/stats` reports `virtualThreads=true`; both load runs completed requests and answered all 20 with 200 with no unexpected status; `thread-dump.sh` exited 0 and the file contains `Full thread dump`; `jfr.sh dump` exited 0 and reported the file; `jfr.sh pinned` produced a count (0 is a valid count).
Pinning itself is reported, not asserted.

### 10.10 Production adaptation

Scan code for `synchronized` around I/O, watch `jdk.VirtualThreadPinned` in continuous JFR, alert on carrier starvation (low CPU, rising latency), and keep the default scheduler sizes unless you can prove a need.

### 10.11 Blank result table

| Field | `/lab/nopin` | `/lab/pin` |
|---|---|---|
| total run time (`measured_seconds`), p95 (ms) | | |
| `status_200` | | |
| `virtual_thread_pinned_events` | n/a | |
| top pinned stack (frame) | n/a | |

## 11. S02-10 Context propagation and cancellation

Business impact: three production surprises in one scenario. (1) A request id stored in a thread-local silently disappears when work moves to another thread, so the logs of that work cannot be correlated. (2) Without a deadline a slow query keeps its connection long after the caller lost interest; a deadline that reaches the database cancels it.
(3) A client that disconnects does NOT cancel the server-side query: the work and the connection continue until the statement ends.
Configuration keys: the `X-Deadline-Ms` header and the `deadlineMs` parameter, `spring.jdbc.template.query-timeout`, `RequestContext.wrap` for hand-offs; `/lab/slow?ms=` is capped at 5000. Flawed baseline: the naive executor hand-off and the abandoned request.

### 11.1 Startup and readiness

```bash
bash scripts/start.sh --lab
```

### 11.2 Baseline command (propagation)

```bash
curl -sS -H 'X-Request-Id: s0210-trace-0001' http://127.0.0.1:20201/lab/context
# PREDICTED: {"requestThread":"s0210-trace-0001","naivePlatform":"none","wrappedPlatform":"s0210-trace-0001","naiveVirtual":"none","wrappedVirtual":"s0210-trace-0001"}
```

### 11.3 Fault injection command (deadline and disconnect)

```bash
curl -sS -i 'http://127.0.0.1:20201/lab/slow?ms=3000&deadlineMs=300'      # deadline reaches PostgreSQL (SET LOCAL statement_timeout)
bash scripts/db.sh activity                                                # no pg_sleep session should remain
curl --max-time 1 'http://127.0.0.1:20201/lab/slow?ms=3000'               # the client gives up after 1 s, no deadline
bash scripts/db.sh activity                                                # the query may still be running
```

### 11.4 Observation commands

```bash
bash scripts/db.sh activity
bash scripts/db.sh psql -- -c "select pid, state, wait_event, now() - query_start as age, left(query,40) from pg_stat_activity where query like '%pg_sleep%' and pid <> pg_backend_pid()"
```

### 11.5 Expected symptoms (PREDICTED)

`/lab/context` shows the request id on the request thread, NOT on the naively spawned platform and virtual threads (`none`), and again on the threads that used `RequestContext.wrapSupplier`. The deadline call returns 504 `deadline_exceeded` after about 0.3 s (far below 3 s) and no `pg_sleep` session remains.
After the 1-second client disconnect (`curl` exit status 28) the server-side query is PREDICTED to be still active shortly afterwards (a disconnect does not cancel it) and to end by itself within seconds; that observation is a soft check because of timing. The service keeps answering (200) after the abandoned request.

### 11.6 Hypotheses and evidence

| Hypothesis | Evidence |
|---|---|
| thread-local lost on a hand-off | the three request ids in `/lab/context` |
| missing deadline or statement timeout | the 504 and its elapsed time; the `pg_sleep` session gone |
| disconnect not propagated to the database | `db.sh activity` still shows the session (`state active`, query text contains `pg_sleep`) before it ends by itself |

### 11.7 Root cause, fix, retest

Fix: propagate context explicitly (`wrap` executors; `ScopedValue` on newer Java), pass a deadline down to every blocking call and to the statement timeout, treat client disconnects as best-effort only, keep statement timeouts as a backstop. Known gap (item 33): `X-Deadline-Ms` bounds only the entry check and the admission wait; after admission checkout runs
under a fixed 5 s transaction timeout and ignores a shorter caller deadline (pending test P-13). Retest: `DeadlineCancellationTest` and `LabEndpointsTest` 10.

### 11.8 Rollback and cleanup

Restart without `--lab` (the lab endpoints disappear: 404).

### 11.9 Automated assertions and pass/fail criteria

14 assertions: `/lab/context` answers 200; the request id was extracted and is a real id; the naive platform thread does NOT see it; the platform thread with `wrapSupplier` sees the SAME id; the naive virtual thread does NOT see it; the virtual thread with `wrapSupplier` sees the SAME id; the deadline call is 504 with error `deadline_exceeded` and
returned within 2.5 s; no `pg_sleep` session remains after the deadline; `curl` exited 28 after the disconnect; the abandoned statement ends by itself (no session left at the end); the service still answers 200. The "still active shortly after the disconnect" observation is a soft check.

### 11.10 Production adaptation

Use the platform's context propagation (Micrometer context-propagation, OpenTelemetry), set `statement_timeout` and `lock_timeout` on the database role as a backstop, and test cancellation explicitly (including the gap of item 33).

### 11.11 Blank result table

| Field | Value |
|---|---|
| request ids on the five threads | |
| deadline call: status, elapsed (s) | |
| sleepers after the deadline | |
| sleepers 0.5 s after the disconnect; seconds until gone | |

## 12. Running order, time budget and dependencies

Recommended order for a first pass on the Mac (cheapest first, each leaves the database running): S02-01, S02-02, S02-03, S02-04, S02-10, S02-08, S02-06, S02-07, S02-05, S02-09; or `bash scripts/run-scenario.sh all`. Expected total (ESTIMATE): 10-15 minutes plus the first build and image pull.
Dependencies between scenarios: none at runtime (each resets its fixture); S02-05..S02-07 use the same `/lab/hold` workload so their tables are comparable ([11-PERFORMANCE.md](11-PERFORMANCE.md) section 12 experiments E-01 .. E-06). Failure handling: read the saved result file, then the application log `.run/logs/phonerush.log` (and `baseline.log`),
then [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) for the matching runbook (RB-01 .. RB-10). If a scenario fails to start the database: item 32 and `bash scripts/reset.sh --yes`.
