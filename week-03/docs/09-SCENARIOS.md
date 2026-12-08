# 09 - Scenarios (S03-01 .. S03-12)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled or run: no Maven, no JVM, no Docker, no PostgreSQL, no MongoDB, no script. Every number below is labelled PREDICTED (derived from stated assumptions and from reading the scripts), ILLUSTRATIVE (worked example) or ESTIMATE.
Measured-result tables are blank on purpose. Commands that depend on macOS, Docker Desktop, PostgreSQL or MongoDB behaviour, JDK output formats or Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 behaviour are marked "verify on the Mac" and tied to a check id in
[17-VERIFICATION.md](17-VERIFICATION.md) section 4. Defects found by reading the code are listed in [17-VERIFICATION.md](17-VERIFICATION.md) section 8 and cited here as "17 section 8 item N". Money is simulated (INR, minor units = paise), data is fictional, no command here carries a secret.
The MongoDB variant (S03-12 and everything that touches `pocketbank-w03-mongo`) is UNVERIFIED throughout; nothing here claims that MongoDB lacks ACID or transactions.

Related documents: [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md),
[20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md).

## 1. How the scenarios are built

Every scenario is a self-contained bash script in `scenarios/S03-NN.sh`. It drives a bounded workload on loopback against the application on port 20301, prints evidence, evaluates assertions printed as `PASS` or `FAIL`, and ends with the line
`scenario_result=PASS|FAIL assertions=N failed=M` (exit 0 for PASS, non-zero for FAIL; S03-12 can end `scenario_result=SKIPPED assertions=0 failed=0` with exit 0). Output is saved under `.run/results/S03-NN-<timestamp>.txt` (`result_file`), and `run-scenario.sh` also keeps `.run/results/last-S03-NN.txt`.
Each script puts its cleanup trap INSIDE the `tee` group (item 6, FIXED static). A PASS means "the scripted assertions held on that run on that machine"; it is never a performance claim. The assertions are correctness and safety properties (balances, ledger counts, invariants, error codes);
elapsed times, retry counters and 503/504 mixes are REPORTED, never asserted against numeric limits.

The scenarios fall into three kinds, which decides what you must do before a single run (`run-scenario.sh all` prepares each one itself):

| Kind | Scenarios | Behaviour | Exit 2 (precondition not met) |
|---|---|---|---|
| default-mode dependent | S03-01, S03-02, S03-04 | use the application that is ALREADY running (lab mode is fine too) | application unreachable: prints `bash scripts/start.sh` |
| lab-mode dependent | S03-05, S03-07, S03-08, S03-09 | need `bash scripts/start.sh --lab` (they call `GET /lab/persistence` and exit 2 on any answer but 200); S03-07 needs jdbc or jpa, S03-08 needs jdbc, S03-09 needs jdbc or jpa | application unreachable, lab off, or wrong adapter |
| self-restarting | S03-03, S03-06, S03-10, S03-11, S03-12 | stop and start the application themselves from any state (`restart_app`), and restore the DEFAULT mode (jdbc, no lab) at the end, also on failure or Ctrl-C (the trap restarts it in a subshell, item 41) | none; S03-12 is SKIPPED instead when the Mongo container is down |

Exit status 2 means "nothing was asserted": `run-scenario.sh` prints a hint, and `all` lists it as `FAIL (precondition not met)`.

The failure-first workflow (spec 7A.A) used by the scenarios:

```mermaid
flowchart LR
    A["Known state: secure defaults, fixture ACC-A and ACC-B at INR 10,000.00 each (1000000 minor units), total 2000000"] --> B["Baseline: correct default strategy under the workload"]
    B --> C["Fault injection: UNSAFE read-modify-write, opposite lock order with a gap, failAt, gapMs 2000, pool of 3 (lab mode, bounded, loopback)"]
    C --> D["Observation: client counters, GET /admin/stats, GET /audit/reconciliation, db.sh invariants and locks, EXPLAIN"]
    D --> E["Hypotheses and the evidence that separates them"]
    E --> F["Root cause, fix, retest under the same workload"]
    F --> G["Rollback and cleanup: fixture reset, default mode restored, optional reset.sh --yes"]
```

The system under test (simulated infrastructure, one laptop, everything on 127.0.0.1):

```mermaid
flowchart LR
    L["TransferClient or curl (simulated customers, platform threads)"] --> T["Tomcat request thread (platform threads, max 200)"]
    T --> F["RequestContextFilter: request id"]
    F --> S["TransferService: validation, bounded retry with full jitter, counters"]
    S --> E["TransferEngine adapter: jdbc (default), jpa, mongo (UNVERIFIED)"]
    E --> P["HikariCP pool: 10 connections, acquire timeout 1000 ms"]
    P --> D[("PostgreSQL 16 container pocketbank-w03-db: accounts, transfers, ledger_entries; lock_timeout 3 s, statement_timeout 5 s, deadlock_timeout 500 ms")]
    E -.-> M[("MongoDB 7 single-node replica set rs0, container pocketbank-w03-mongo (UNVERIFIED)")]
    A["admin endpoints (token) and lab endpoints (lab mode)"] --> E
```

| ID | Title | Script | Fault or flawed baseline | Corrected or control | Mode (kind) | Asserted | Duration (ESTIMATE) |
|---|---|---|---|---|---|---|---|
| S03-01 | Healthy transfer, replay, reconciliation | `scenarios/S03-01.sh` | none (verification of intended behaviour) | conditional UPDATE, idempotency key | default (dependent) | 25 | about 10 s |
| S03-02 | 200 concurrent mixed transfers preserve the total | `scenarios/S03-02.sh` | none (concurrency is the stress) | default strategy, ordered locks | default (dependent) | 11 | about 20 s |
| S03-03 | Lost update baseline versus isolation and the default | `scenarios/S03-03.sh` | `UNSAFE_READ_MODIFY_WRITE` at READ COMMITTED, `gapMs` 150 | REPEATABLE_READ and SERIALIZABLE with retry, CONDITIONAL_UPDATE | lab (self-restarting) | 16 | 2-4 min |
| S03-04 | Insufficient funds: 30 transfers, 10 at a time | `scenarios/S03-04.sh` | none | one atomic conditional UPDATE | default (dependent) | 15 | about 15 s |
| S03-05 | Injected failure rolls back both legs | `scenarios/S03-05.sh` | `failAt` AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER | one transaction, same key retried | lab (dependent) | 25 | about 10 s |
| S03-06 | Opposite lock order: deadlock, retry, exhaustion | `scenarios/S03-06.sh` | `lockOrder` REQUEST with `gapMs` 200 | `lockOrder` ID; bounded retry; same key | lab (self-restarting, restarts twice) | 17 fixed + 2 or 11 conditional | 2-4 min |
| S03-07 | Strategies under low and high contention | `scenarios/S03-07.sh` | optimistic locking on a hot account (retry storm) | CONDITIONAL_UPDATE, PESSIMISTIC | lab (dependent) | 20 | 1-3 min |
| S03-08 | Isolation levels: non-repeatable read, write skew | `scenarios/S03-08.sh` | READ COMMITTED and REPEATABLE_READ anomalies | SERIALIZABLE aborts with 40001 | lab (dependent, jdbc required by the script) | 10 | about 15 s |
| S03-09 | Query plans: Seq Scan versus Index Scan | `scenarios/S03-09.sh` | unindexed statement query | index `(account_id, id desc)` | lab (dependent, jdbc or jpa) | 8 + 1 soft | about 20 s |
| S03-10 | Lock wait and a saturated pool of 3 | `scenarios/S03-10.sh` | `gapMs` 2000 holder, 8 transfers on 3 connections | timeouts and load shedding, recovery | lab (self-restarting, restarts twice) | 17 | 2-4 min |
| S03-11 | JDBC versus JPA, same contract | `scenarios/S03-11.sh` | none (comparison, report only) | both adapters pass the same checks | lab (self-restarting, restarts twice) | 45 | 3-6 min |
| S03-12 | PostgreSQL versus MongoDB replica set (UNVERIFIED) | `scenarios/S03-12.sh` | `transactional=false` with `failAt` AFTER_DEBIT | transactional run (`ClientSession`) | lab, mongo adapter (self-restarting) | 22, or SKIPPED | 2-4 min, or 1 s skipped |

Assertion counts above were counted by reading the assertion lines of every script and agree with the header of each script (231 fixed assertions in total, plus the conditional ones of S03-06 and the soft check of S03-09).

List and run:

```bash
# working directory: week-03
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S03-01
bash scripts/run-scenario.sh all
```

Only one scenario may run at a time: all use port 20301, one database and one shared fixture (`fixture_reset` truncates the ledger and transfers). `run-scenario.sh all` runs S03-01 .. S03-12 in file order and prints a PASS / FAIL / SKIPPED table and `failed=N skipped=M`; a SKIPPED scenario never counts as PASS and does not make `all` fail.

Common prerequisites for every scenario: Java 21 on `PATH` (`require_java21` stops with a message otherwise; it never reads or changes `JAVA_HOME`), `curl`, Docker with the Compose plugin (check C-18), ports 20301 and 20302 free of foreign programs (20303 for S03-12; check C-08), Maven plus internet access for the first build
(`ensure_jar` and `ensure_classes` build with `-Dmaven.test.skip=true` BEFORE any timed window, item 6). See [02-SETUP.md](02-SETUP.md).

Things every scenario does and every reader should know:

- **Warm-up.** Scenarios that fire a concurrent burst first send throwaway transfers (class loading, first connections, JIT, Hibernate metadata) and then call the fixture reset again, so the first burst is not distorted by a cold JVM: S03-02 (5 transfers of 100), S03-03 (a 6-transfer client run), S03-04 (5 of 10), S03-05 (one lab transfer), S03-06 and S03-10 (one lab transfer per restart), S03-07 (50 random-pair transfers), S03-11 (3 per adapter), S03-12 (3).
  The 1-second Hikari connection timeout is NOT raised for scenarios (unlike Week 02): a cold start could therefore show up as `503 db_busy` if requests queue for the pool; S03-02 and S03-04 avoid the problem by sending 10 requests at a time, the pool size (17 section 8 items 79 and 71, both FIXED by reading, not run).
- **Fixture reset.** `fixture_reset [balanceMinor] [accounts]` calls `POST /admin/fixture/reset?...&confirm=RESET-POCKETBANK` with the admin token from `.run/admin-token` (sent through curl's stdin configuration, never on a command line) and dies on any answer but 200. Defaults: `1000000` and `2`.
  Manual equivalent: `bash scripts/seed.sh` (options `--accounts N`, `--balance MINOR`); with the token yourself:

```bash
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - -X POST 'http://127.0.0.1:20301/admin/fixture/reset?balanceMinor=1000000&accounts=2&confirm=RESET-POCKETBANK'
# PREDICTED: {"accounts":2,"balanceMinor":1000000,"totalMinor":2000000}
```

- **Idempotency keys.** `idem_key <prefix> <n>` prints `<prefix>-<run id>-<n>` (prefix sanitised and cut to 24 characters, 8 to 64 characters in total); the run id is fixed per shell, so the same arguments give the same key within one script (that is how replays are produced). `TransferClient` builds `<prefix>-<5 digits>` itself.
- **Transfers by hand.**

```bash
curl -sS -i -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-key-0001' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-lab-0001' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"strategy":"OPTIMISTIC","isolation":"READ_COMMITTED","lockOrder":"ID","gapMs":0,"failAt":"NONE"}'
```

- **Assertion helpers** (`scripts/lib.sh`): `assert_eq`, `assert_ne`, `assert_ge`, `assert_le`, `assert_lt`, `assert_one_of`, `assert_contains`, `assert_not_contains`; each prints `PASS` or `FAIL`; `note` prints a `NOTE` line that never changes the verdict; `finish_assertions` prints the totals and fails when any assertion failed or none ran.
- **Reconciliation helpers.** `reconcile_state` prints `true`, `false` or `unavailable` (a failed request or a body without `"accounts":` is `unavailable`); `reconcile_ok` prints `true` only for state true. Assertions that PROVE broken books (S03-03 part A, S03-12 non-transactional run) require the state `false`, so an unavailable endpoint can never count as "reproduced" (item 42).
- **`TransferClient` output** (key=value lines, sorted): `committed` (201), `replayed` (200), `insufficient`, `try_again`, `db_busy`, `deadline`, `other` (these seven partition the transfers), `errors_by_code`, `attempts_total`, `attempts_max`, `elapsed_ms`, `total_balance_minor`, `total_expected_minor`, `total_ok`. It reports; the scenario asserts.
- **`stat <name>`** reads one counter of `GET /admin/stats` under `transfers` (and shadows `stat(1)`, item 60). Counters are in-process and reset by `POST /admin/stats/reset` (`stats_reset`) and by every restart.
- **`db.sh` evidence.** `bash scripts/db.sh invariants [schema]` prints `schema=`, `accounts=`, `transfers=`, one `PASS`/`FAIL` line each for INV-TOTAL, INV-LEDGER, INV-PAIRED, INV-NONNEG and the keys `inv_total_ok=`, `inv_ledger_ok=`, `inv_paired_ok=`, `inv_nonneg_ok=` (it needs the jdbc or jpa schema; not available for mongo);
  `bash scripts/db.sh locks` prints waiting sessions with `pg_blocking_pids`, `pg_locks` joined with `pg_stat_activity`, and the keys `waiting_sessions=N` and `blocking_pids=LIST`; `bash scripts/db.sh activity` prints the sessions of database `pocketbank` and `app_connections=`, `active_sessions=`, `waiting_sessions=` (this one counts `wait_event_type = 'Lock'`: a different definition from `locks`, 17 section 8 item 76).
- **Pass criteria vocabulary.** "Asserted" means a line in the script's assertion list; "reported" means printed for you to read; "conditional" means the assertion runs only when the run observed a timing-dependent event (S03-06).

Scenario independence: S03-01, S03-02 and S03-04 verify the intended behaviour; S03-03, S03-05, S03-06, S03-07, S03-08, S03-09 and S03-10 need lab mode (S03-03, S03-06 and S03-10 start it themselves); the flawed `UNSAFE_READ_MODIFY_WRITE` strategy runs in the same database and schema as the correct one (there is no second instance or schema in Week 03), which is safe only because each part resets the fixture first.

## 2. S03-01 Healthy transfer: INR 500.00 from Asha to Bala

Business impact: money leaves one account and arrives in the other, exactly once, with a ledger trail the auditor can read; a customer who taps "pay" twice, or whose phone retries after a dropped connection, must not be charged twice. If this fails nothing else in the week can be trusted.
Prerequisites: section 1; the application is already running in the default mode (lab is fine). Working directory: `week-03`. Configuration key to change: none (`pocketbank.transfer.strategy=CONDITIONAL_UPDATE`). Flawed baseline: none; the flawed counterpart is S03-03.

### 2.1 Startup and readiness

```bash
bash scripts/start.sh
bash scripts/health.sh
# PREDICTED: health=UP and the database container reported running
```

The scenario waits up to 10 seconds for readiness; if the application is unreachable it prints how to start it and exits with status 2 (nothing asserted).

### 2.2 Baseline command (the transfer, then the replay)

```bash
bash scripts/seed.sh
curl -sS -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-s0301-0001' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
curl -sS 'http://127.0.0.1:20301/accounts/ACC-A/ledger?limit=20'
curl -sS 'http://127.0.0.1:20301/accounts/ACC-B/ledger?limit=20'
curl -sS -i -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-s0301-0001' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
curl -sS http://127.0.0.1:20301/audit/reconciliation
```

### 2.3 Fault injection

None: this is the healthy path. The "fault" is a client that sends the same request twice, which the idempotency key (unique constraint `transfers_idempotency_key_key`) must absorb.

### 2.4 Observation commands

```bash
curl -sS http://127.0.0.1:20301/accounts
bash scripts/db.sh invariants
bash scripts/db.sh psql -- -c "select direction, account_id, amount_minor, balance_after_minor from ledger_entries order by id"
```

### 2.5 Expected symptoms (PREDICTED, not measured)

| Observation | PREDICTED value |
|---|---|
| first call | `201`, `"replayed":false`, `"attempts":1`, `"amountMinor":50000`, `"fromBalanceMinor":950000`, `"toBalanceMinor":1050000`, `transferId` a UUID |
| balances | ACC-A 950000 (INR 9,500.00), ACC-B 1050000 (INR 10,500.00) |
| ledger ACC-A | exactly one `DEBIT`, `amountMinor` 50000, `balanceAfterMinor` 950000, no `CREDIT` |
| ledger ACC-B | exactly one `CREDIT`, `balanceAfterMinor` 1050000, no `DEBIT` |
| replay | `200`, `"replayed":true`, the SAME `transferId`, balances unchanged |
| reconciliation | `"ok":true`, `ledgerEntries` 2, total 2000000 (INR 20,000.00) |

### 2.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| balances change again after the replay | the idempotency key is not unique-constrained, or the replay path re-executes (INV-ONCE) | `db.sh psql -- -c "select count(*) from transfers"` (more than 1); the second response says `replayed:false` |
| a `DEBIT` without its `CREDIT` (or the reverse) | the ledger insert is outside the transaction (INV-PAIRED) | reconciliation `unpairedTransfers` above 0; `inv_paired_ok=false` |
| total differs from 2000000 | one leg of the money movement was lost (INV-TOTAL) | `inv_total_ok=false`; compare the two balances with the opening amounts |
| a `500` | an unmapped exception; the JSON shape or the Jackson 3 binding differs (checks C-04, C-12) | the application log in `.run/logs/pocketbank.log` (the request id is in the response header `X-Request-Id`) |

### 2.7 Root cause, fix, retest

Nothing to fix when it passes. If it fails the defect is in the engine behind the `TransferEngine` port: the transfer, both ledger rows and the balance update must be ONE transaction, and the key lookup plus unique constraint decides replays. Retest: `bash scripts/run-scenario.sh S03-01`.

### 2.8 Rollback and cleanup

The scenario resets the fixture first; `bash scripts/seed.sh` resets it again at any time. No application restart; the trap kills no background jobs (none here). Full cleanup (destructive, explicit): `bash scripts/reset.sh --yes`.

### 2.9 Automated assertions and pass/fail criteria

25 fixed assertions (PASS requires all): both accounts open at 1000000 (counted as two `"balanceMinor":1000000`); the transfer answers 201; `replayed` false; `attempts` 1; `amountMinor` 50000; `fromBalanceMinor` 950000; `toBalanceMinor` 1050000; `transferId` is a UUID; ACC-A 950000 and ACC-B 1050000 through `GET /accounts/{id}`;
ACC-A ledger has one DEBIT, no CREDIT, DEBIT amount 50000, balance after 950000; ACC-B ledger has one CREDIT, no DEBIT, balance after 1050000; the replay answers 200 with `replayed` true and the same `transferId`; the replay moved no money (ACC-A 950000, ACC-B 1050000);
reconciliation ok; total balance 2000000; `ledgerEntries` exactly 2. No conditional assertions.

### 2.10 Production adaptation

Put the `Idempotency-Key` on every money-moving call, keep the key store durable and unique-constrained (and plan its growth: item 18), and run the reconciliation as a scheduled job that pages on any drift.

### 2.11 Results (blank)

| Run | Date | `scenario_result` | assertions / failed | Observed transfer body | Observed reconciliation body | Notes |
|---|---|---|---|---|---|---|
| 1 | | | | | | |

## 3. S03-02 200 concurrent mixed transfers preserve the total

Business impact: on a busy evening thousands of customers pay each other at once, in both directions between the same pair of accounts. The bank must never create or destroy money: the sum of all balances stays INR 20,000.00, no balance goes negative, every transfer has its DEBIT and CREDIT, and the auditor's reconciliation says ok.
Prerequisites: section 1; default mode running; the SQL-invariant assertions need the jdbc or jpa adapter. Configuration key to change: `pocketbank.transfer.strategy` (`start.sh --strategy`), Hikari pool size (`start.sh --pool N`), `pocketbank.retry.max-attempts` (`start.sh --max-attempts N`). Flawed baseline: none.

### 3.1 Startup and readiness

```bash
bash scripts/start.sh
bash scripts/health.sh
```

### 3.2 Baseline command

```bash
bash scripts/seed.sh
java -cp target/classes com.senior.pocketbank.lab.TransferClient --base http://127.0.0.1:20301 --transfers 200 --concurrency 10 \
  --mode mixed --accounts 2 --amount 50000 --seed 302 --key-prefix s0302-manual1 --expected-total 2000000
```

(`target/classes` exists after the first build; `lib.sh` compiles it with `-Dmaven.test.skip=true` when missing. A different `--key-prefix` per run avoids replaying the previous run.)

### 3.3 Fault injection

None. The stress is concurrency: 10 worker threads (the Hikari pool size, 17 section 8 item 79) released together by a start latch, sharing the 200 transfers in random direction between ACC-A and ACC-B (plan computed up front from `new Random(302)`), so both rows are contended in both directions. The default `LockOrder.ID` locks the smaller id first whatever the direction.

### 3.4 Observation commands

```bash
curl -sS http://127.0.0.1:20301/accounts
curl -sS http://127.0.0.1:20301/audit/reconciliation
bash scripts/db.sh invariants
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20301/admin/stats
```

### 3.5 Expected symptoms (PREDICTED, not measured)

| Observation | PREDICTED value |
|---|---|
| client counters | `committed` 200, `insufficient` 0, `try_again` 0, `db_busy` 0, `other` 0, `total_ok=true`, `total_balance_minor=2000000` (neither account can run dry: each transfer is 50000 against 1000000, and the two directions roughly cancel) |
| balances | both near 1000000, never negative; their sum exactly 2000000 |
| reconciliation | `"ok":true`, `ledgerEntries` = 2 x committed = 400, `unpairedTransfers` 0 |
| SQL invariants | `inv_total_ok=true inv_ledger_ok=true inv_paired_ok=true inv_nonneg_ok=true` |
| `/admin/stats` | `attempts` about 200 (plus the warm-up before the reset), `retries` 0 and `deadlocks` 0 (ID order), `versionConflicts` 0 |
| elapsed | well under a few seconds (hot-row ceiling about 167-500 per second on two rows, ILLUSTRATIVE, 11 section "Little's Law and the hot-account ceiling") |

### 3.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| total differs from 2000000 | a lost update: a non-atomic read-modify-write | `inv_total_ok=false`, `inv_ledger_ok=false`; the strategy shown by `GET /admin/stats` / `start.sh` effective settings |
| `ok=false` with the total intact | ledger and projection diverged (INV-LEDGER) | reconciliation per-account `expectedMinor` versus `balanceMinor` |
| tally below 200 (the `accounted` line) | `db_busy` (a connection failure; not pool queueing at concurrency 10), `deadline_exceeded` or another answer counted as `other` | client `db_busy`, `deadline`, `other`, `errors_by_code`; `GET /admin/stats` `pool.pending`; 17 section 8 item 79 |
| `deadlocks` above 0 | locks are not taken in id order | the `deadlocks` counter and the lock order printed at startup |

### 3.7 Root cause, fix, retest

If it fails: the correct implementation is the single conditional `UPDATE accounts SET balance_minor = balance_minor - :a ... WHERE id = :from AND balance_minor >= :a` plus the credit, in lock order `ID`. A tally shortfall caused by `db_busy` is a sizing result, not a money defect (the scenario already uses `--concurrency 10`, the pool size, so pool queueing should not occur): rerun once warm. Retest: `bash scripts/run-scenario.sh S03-02`.

### 3.8 Rollback and cleanup

The scenario resets the fixture at the start (and after the warm-up); `bash scripts/seed.sh` resets it again. No restart. Full cleanup: `bash scripts/reset.sh --yes`.

### 3.9 Automated assertions and pass/fail criteria

11 fixed assertions: client `total_ok` true; client `total_balance_minor` 2000000; `committed + insufficient + try_again` equals 200 (nothing lost, nothing duplicated; some `insufficient` or `try_again` are accepted by the sum, a `db_busy` or `other` is not); at least one transfer committed; `GET /accounts` total 2000000;
reconciliation ok; no `"balanceMinor":-` in the accounts; `ledgerEntries` equals 2 x `committed`; `unpairedTransfers` 0; the SQL invariants print at least one `_ok=true` and no `_ok=false` (two assertions). No conditional assertions.

### 3.10 Production adaptation

Run the same invariant continuously (sum of balances against the opening balances) and load-test with OPPOSITE-direction traffic, because that is where lock-ordering mistakes show up.

### 3.11 Results (blank)

| Run | Date | `scenario_result` | committed / insufficient / try_again / other | `elapsed_ms` | `retries` / `deadlocks` | Notes |
|---|---|---|---|---|---|---|
| 1 | | | | | | |

## 4. S03-03 Lost update baseline versus isolation levels and the default

Business impact: "read the balance, compute the new balance in the application, write it back" passes every single-user test. Under concurrency two transfers read the same balance and the second write silently overwrites the first: money appears or disappears and the ledger no longer explains the balances. The scenario shows the flaw and the ways it ends correctly.
Prerequisites: section 1. The scenario RESTARTS the application in lab mode itself (`stop.sh`, then `start.sh --lab`) and restarts it in the default mode at the end (also on failure or Ctrl-C). Configuration key to change: the request fields `strategy`, `isolation`, `gapMs` of `POST /lab/transfers`
(the defaults `pocketbank.transfer.strategy` and `pocketbank.transfer.isolation` refuse the unsafe strategy outside lab mode, item 9). Flawed baseline: `UNSAFE_READ_MODIFY_WRITE` (read both balances without locks, check funds in Java, optional gap, write ABSOLUTE values).

### 4.1 Startup and readiness

```bash
bash scripts/stop.sh
bash scripts/start.sh --lab
curl -sS http://127.0.0.1:20301/lab/persistence
# PREDICTED: {"persistence":"jdbc","supportedStrategies":["CONDITIONAL_UPDATE","PESSIMISTIC","OPTIMISTIC","UNSAFE_READ_MODIFY_WRITE"],"supportsNonTransactional":false}
```

The scenario waits up to 60 seconds for readiness after each restart.

### 4.2 Baseline command (the corrected default, part D)

```bash
bash scripts/seed.sh
java -cp target/classes com.senior.pocketbank.lab.TransferClient --base http://127.0.0.1:20301 --transfers 16 --concurrency 8 \
  --mode mixed --accounts 2 --amount 50000 --seed 7 --key-prefix s0303-manual-def --expected-total 2000000
bash scripts/db.sh invariants
```

### 4.3 Fault injection (parts A, B, C)

```bash
# part A: up to 5 rounds, fixture reset before each; stops at the first broken reconciliation
java -cp target/classes com.senior.pocketbank.lab.TransferClient --base http://127.0.0.1:20301 --transfers 16 --concurrency 8 \
  --mode mixed --accounts 2 --amount 50000 --seed 1 --key-prefix s0303-manual-u1 --expected-total 2000000 \
  --lab-json '"strategy":"UNSAFE_READ_MODIFY_WRITE","gapMs":150'
# parts B and C: the same load at REPEATABLE_READ and at SERIALIZABLE (seed 7)
java -cp target/classes com.senior.pocketbank.lab.TransferClient --base http://127.0.0.1:20301 --transfers 16 --concurrency 8 \
  --mode mixed --accounts 2 --amount 50000 --seed 7 --key-prefix s0303-manual-rr --expected-total 2000000 \
  --lab-json '"strategy":"UNSAFE_READ_MODIFY_WRITE","isolation":"REPEATABLE_READ","gapMs":150'
```

Why `gapMs` 150: the unsafe transaction reads both balances, sleeps, then writes. With 8 threads released together, several transactions read the same pre-state before any of them writes, which makes the overlap near certain (still PREDICTED: item 14).

### 4.4 Observation commands

```bash
curl -sS http://127.0.0.1:20301/audit/reconciliation
bash scripts/db.sh invariants
curl -sS http://127.0.0.1:20301/accounts
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20301/admin/stats
```

### 4.5 Expected symptoms (PREDICTED, not measured)

| Part | PREDICTED outcome |
|---|---|
| A: UNSAFE at READ COMMITTED, gap 150 ms | at least one pair of transfers overlaps in almost every round; the second writer waits for the first row lock, then overwrites with an absolute value computed from a stale read; `reconcile_state=false` (INV-LEDGER broken, often INV-TOTAL too); the scenario prints `lost_update_baseline=reproduced after N round(s)` and the broken reconciliation body |
| A: no overlap in 5 rounds | `lost_update_baseline=not reproduced after 5 round(s)` and a NOTE that the flaw is probabilistic (item 14): a finding, not a failure |
| A: reconciliation unavailable in a round and never `false` | `lost_update_baseline=inconclusive` (never reported as "not reproduced") |
| B: UNSAFE at REPEATABLE_READ | PostgreSQL aborts the second writer with SQLSTATE 40001; the service retries (kind `SERIALIZATION`); some requests may exhaust 5 attempts and answer 503 `try_again` (money NOT moved); the run ends consistent: `total_ok=true`, reconciliation ok, SQL invariants true |
| C: UNSAFE at SERIALIZABLE | the same shape as B (the serializable abort can also surface as 40001 at commit) |
| D: default CONDITIONAL_UPDATE at READ COMMITTED | all 16 accounted for (committed, insufficient, try_again), ledger entries = 2 x committed, consistent |
| application restart | default mode restored: `default mode restored` |

### 4.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| a broken B, C or D run (`total_ok=false`, `reconcile_ok=false` or an invariant false) | isolation did not reach PostgreSQL (check C-05), the 40001 mapping failed (check C-06) or the default strategy is not one atomic conditional UPDATE | client counters, `GET /audit/reconciliation`, `db.sh invariants`; `errors_by_code` showing `internal_error` |
| part A never reproduces | the gap is too short for the machine, or the threads did not start together | the `round N:` lines show `committed` and `total_balance`; rerun, or raise `gapMs` by hand (max 2000) |
| restart fails | the application did not become healthy (port still bound, build error) | `.run/logs/pocketbank.log`; start it yourself with `bash scripts/start.sh` |

### 4.7 Root cause, fix, retest

Root cause of part A: a write of an ABSOLUTE value computed from an unlocked read (a lost update). Fix: never write absolute values computed from an unlocked read; use the conditional `UPDATE ... balance_minor = balance_minor - :a WHERE ... balance_minor >= :a` (default), `SELECT ... FOR UPDATE` in id order, a version predicate with a bounded retry, or a stronger isolation level with a bounded retry on 40001.
Retest: `bash scripts/run-scenario.sh S03-03`; the correct runs must stay green every time, the baseline outcome varies.

### 4.8 Rollback and cleanup

`fixture_reset` runs before every round and part; `bash scripts/seed.sh` resets it again. The trap kills background jobs and restarts the application in the default mode (`restart_app` in a subshell, so a failed restart cannot abort the other cleanup: item 41). Full cleanup: `bash scripts/reset.sh --yes`.

### 4.9 Automated assertions and pass/fail criteria

16 fixed assertions: the lab endpoint lists `UNSAFE_READ_MODIFY_WRITE` (1); for each of the three CORRECT runs RR, SER and DEF: client `total_ok` true, reconciliation ok, SQL invariants with at least one `_ok=true`, and none `_ok=false` (3 x 4 = 12); for DEF additionally `committed + insufficient + try_again` equals 16 and ledger entries equal 2 x committed (2); the default mode was restored (1).
The unsafe READ COMMITTED run is NOT asserted: its outcome is a printed finding (`lost_update_baseline=reproduced|not reproduced|inconclusive`). No conditional assertions.

### 4.10 Production adaptation

Never ship a read-modify-write on money without a lock, a version check or a conditional UPDATE, and add the reconciliation as a continuous check so that a regression is caught the same day.

### 4.11 Results (blank)

| Part | Rounds run | `lost_update_baseline` | committed / try_again / other | `total_balance` | `reconcile_state` | Notes |
|---|---|---|---|---|---|---|
| A: UNSAFE, READ COMMITTED | | | | | | |
| B: UNSAFE, REPEATABLE_READ | | n/a | | | | |
| C: UNSAFE, SERIALIZABLE | | n/a | | | | |
| D: CONDITIONAL_UPDATE | | n/a | | | | |

## 5. S03-04 Insufficient funds: 30 transfers, 10 at a time, from an account holding 100000

Business impact: thirty payments arrive (ten in flight at a time, the pool size) against an account that can pay only two of them. The bank must pay exactly two, refuse the other 28 cleanly (422 `insufficient_funds`, nothing written) and never let the balance go below zero, even for a moment.
Prerequisites: section 1; default mode running; jdbc or jpa for the SQL invariants. Configuration key to change: the conditional UPDATE (`balance_minor >= :amount`) in the engine; Hikari pool size (`start.sh --pool N`). Flawed baseline: none (the defect would be a read followed by a write).

### 5.1 Startup and readiness

```bash
bash scripts/start.sh
bash scripts/health.sh
```

### 5.2 Baseline command

```bash
bash scripts/seed.sh --balance 100000
java -cp target/classes com.senior.pocketbank.lab.TransferClient --base http://127.0.0.1:20301 --transfers 30 --concurrency 10 \
  --mode same-direction --accounts 2 --amount 50000 --seed 304 --key-prefix s0304-manual1 --expected-total 200000
curl -sS -i -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-s0304-late' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
```

The fixture is INR 1,000.00 (100000 minor units) in each of the two accounts; the sum is 200000.

### 5.3 Fault injection

None: 30 debits of 50000 against 100000 are the fault. They are sent 10 at a time (`--concurrency 10`, equal to the Hikari pool size) so that no request can fail with `db_busy` because of pool queueing: a refusal can only be a business refusal (17 section 8 item 71, FIXED static; with 30 simultaneous threads the exact counts could flake on a pool timeout). The 30 transfers still contend for the same account row, 10 at a time, which is what the scenario is about.

### 5.4 Observation commands

```bash
curl -sS http://127.0.0.1:20301/accounts
curl -sS http://127.0.0.1:20301/audit/reconciliation
bash scripts/db.sh invariants
```

### 5.5 Expected symptoms (PREDICTED, not measured)

| Observation | PREDICTED value |
|---|---|
| client counters | `committed` 2, `insufficient` 28, `try_again` 0, `other` 0, `total_ok=true` (expected total 200000) |
| balances | ACC-A 0, ACC-B 200000; never below zero because the funds check and the debit are ONE conditional statement |
| ledger | `ledgerEntries` 4 (two committed transfers x two entries); refusals write nothing |
| late sequential transfer | `422` `insufficient_funds`, ACC-A still 0, ledger still 4 |
| reconciliation | `"ok":true`; SQL invariants all true |

### 5.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| `committed` above 2 | the funds check is separate from the debit (check-then-act race) | negative balance or `inv_nonneg_ok=false`; `inv_total_ok=false` |
| `committed` below 2 | a valid transfer was rejected: pool exhaustion shows as `db_busy` in the client counters, not as `insufficient` | client `db_busy`, `other`; `pool.pending` in `/admin/stats` |
| `insufficient` below 28 with `other` above 0 | answers other than 422 (503 `db_busy` or 504) | `errors_by_code` |
| ledger rows for refused transfers | a refusal wrote before failing (rollback problem) | `ledgerEntries` above 4 |

### 5.7 Root cause, fix, retest

Fix if it fails: make "enough money?" and "take the money" one atomic statement (or hold a lock across both) and map the refusal to the stable error code `insufficient_funds`. Retest: `bash scripts/run-scenario.sh S03-04`.

### 5.8 Rollback and cleanup

`bash scripts/seed.sh` resets the fixture to the default balances (the scenario ends with `100000` balances in the schema until you reset). No restart. Full cleanup: `bash scripts/reset.sh --yes`.

### 5.9 Automated assertions and pass/fail criteria

15 fixed assertions: `committed` 2; `insufficient` 28; `try_again` 0; client `total_ok` true (200000); ACC-A 0; ACC-B 200000; total balance 200000; `ledgerEntries` 4 after the burst; the late transfer answers 422; its error code is `insufficient_funds`; ACC-A still 0; `ledgerEntries` still 4; reconciliation ok; the SQL invariants print at least one `_ok=true` and no `_ok=false`.
The concurrency of 10 equals the pool size, so a pool timeout cannot distort the exact counts; a `503 db_busy` or any other answer would still break the first two assertions (counted as `other`). No conditional assertions.

### 5.10 Production adaptation

Always make "enough money?" and "take the money" one atomic statement or hold a lock across both, and map the refusal to a stable error code so clients show the right message and never retry it.

### 5.11 Results (blank)

| Run | Date | `scenario_result` | committed / insufficient / try_again / db_busy / other | ACC-A / ACC-B | ledger entries | Notes |
|---|---|---|---|---|---|---|
| 1 | | | | | | |

## 6. S03-05 Injected failure rolls back both legs

Business impact: a crash half way through a transfer (after the debit but before the credit, after both balances but before the ledger rows) must leave NO trace: no money gone, no half-written ledger. All legs must live in ONE transaction.
Prerequisites: section 1; the application is already running IN LAB MODE (`bash scripts/start.sh --lab`), because `failAt` exists only on `POST /lab/transfers`; the scenario exits 2 when `GET /lab/persistence` answers anything but 200. The SQL-invariant assertions need jdbc or jpa. Configuration key to change: the request field `failAt` (lab mode only). Flawed baseline: none.

### 6.1 Startup and readiness

```bash
bash scripts/start.sh --lab
curl -sS http://127.0.0.1:20301/lab/persistence
# PREDICTED: HTTP 200 with the persistence name; lab off would be 404 not_found
```

### 6.2 Baseline command (a normal lab transfer)

```bash
bash scripts/seed.sh
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-s0305-ok01' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":100,"gapMs":0}'
bash scripts/seed.sh
```

### 6.3 Fault injection

```bash
for p in AFTER_DEBIT AFTER_CREDIT AFTER_LEDGER; do
  curl -sS -w '\nHTTP %{http_code}\n' -X POST http://127.0.0.1:20301/lab/transfers -H "Idempotency-Key: demo-s0305-$p" \
    -H 'Content-Type: application/json' --data "{\"from\":\"ACC-A\",\"to\":\"ACC-B\",\"amountMinor\":50000,\"failAt\":\"$p\"}"
  curl -sS http://127.0.0.1:20301/accounts
  curl -sS http://127.0.0.1:20301/audit/reconciliation
done
```

Each injected failure throws `InjectedFailureException` INSIDE the transaction after the named step; it is not retryable, so the service does not retry it and the handler answers 500 `injected_failure`.

### 6.4 Observation commands

```bash
bash scripts/db.sh invariants
bash scripts/db.sh psql -- -c "select count(*) as transfers from transfers"
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20301/admin/stats
```

### 6.5 Expected symptoms (PREDICTED, not measured)

| Observation | PREDICTED value |
|---|---|
| each injected failure | `500`, error code `injected_failure`, message "injected failure; all legs rolled back" |
| after each failure | ACC-A 1000000, ACC-B 1000000, `ledgerEntries` 0 (the transfer row is rolled back too) |
| reconciliation after the three failures | `"ok":true` |
| `injectedFailures` counter | 3 (reset by `stats_reset` before the failures) |
| retry of the FIRST key without `failAt` | `201`, `"replayed":false` (the failed attempt did not consume the key), ACC-A 950000, ACC-B 1050000 |
| final | reconciliation ok, total 2000000, SQL invariants true |

### 6.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| a changed balance after a failure | the legs are not in one transaction (JDBC autocommit, or the JPA flush outside the transaction) | balances after the failure; `inv_total_ok=false` |
| ledger entries above 0 with unchanged balances | the ledger insert is outside the transaction | `ledgerEntries`, `inv_paired_ok` |
| `replayed:true` for the retried key | the `transfers` row survived the rollback | `select count(*) from transfers` above 0 after the failures |
| a `500` that is not `injected_failure` | an unmapped exception before the injection point | the application log and the request id |

### 6.7 Root cause, fix, retest

Fix if it fails: keep the debit, the credit, the `transfers` row and both ledger rows inside ONE `TransactionTemplate` callback (or `@Transactional` boundary) and roll back on any exception. Retest: `bash scripts/run-scenario.sh S03-05` (it needs the lab instance already running).

### 6.8 Rollback and cleanup

`bash scripts/seed.sh` resets the fixture. No restart; the trap kills no background jobs here. Full cleanup: `bash scripts/reset.sh --yes`.

### 6.9 Automated assertions and pass/fail criteria

25 fixed assertions: five per failure point (answers 500; error code `injected_failure`; ACC-A unchanged at 1000000; ACC-B unchanged at 1000000; ledger entries 0) x 3 = 15; `injectedFailures` is 3; reconciliation ok after the failures; the retry of the first key answers 201; its `replayed` is false;
ACC-A 950000 after the retry; ACC-B 1050000; final reconciliation ok; total balance 2000000; the SQL invariants print at least one `_ok=true` and no `_ok=false` (two). No conditional assertions.

### 6.10 Production adaptation

Add the same fault injection (feature flagged, never reachable from the public edge) to pre-production, and keep a reconciliation job: a failure path that was never tested is a failure path that will lose money.

### 6.11 Results (blank)

| Failure point | HTTP | error | ACC-A | ACC-B | ledger entries | Notes |
|---|---|---|---|---|---|---|
| AFTER_DEBIT | | | | | | |
| AFTER_CREDIT | | | | | | |
| AFTER_LEDGER | | | | | | |
| retry of the first key | | | | | | |

## 7. S03-06 Opposite lock order: deadlock detected and retried

Business impact: Asha pays Bala while Bala pays Asha. If each transfer locks "its own" account first and then the other one, the two requests wait for each other; the database must break the tie by killing one (a deadlock victim, SQLSTATE 40P01). Customers see random failures under load. The fix is not "more retries" but a global lock order: always the smaller account id first.
Prerequisites: section 1. The scenario RESTARTS the application in lab mode twice (`--lab`, then `--lab --max-attempts 1`) and restarts it in the default mode at the end. The database runs with `deadlock_timeout=500ms` (`compose.yaml`; PostgreSQL's default is 1 s), so a deadlock is detected about half a second after it forms (check C-07).
Configuration key to change: request fields `lockOrder` and `gapMs` (lab only), `pocketbank.retry.max-attempts` (`start.sh --max-attempts N`), `deadlock_timeout` in `compose.yaml`. Flawed baseline: `lockOrder` REQUEST (`from` first, then `to`) with a 200 ms gap.

### 7.1 Startup and readiness

```bash
bash scripts/stop.sh
bash scripts/start.sh --lab
bash scripts/db.sh psql -- -c 'show deadlock_timeout'
# PREDICTED: 500ms
```

### 7.2 Baseline command (part B, the control: ID order)

```bash
bash scripts/seed.sh
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-s0306-b1' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"lockOrder":"ID","gapMs":200}' &
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-s0306-b2' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-B","to":"ACC-A","amountMinor":50000,"lockOrder":"ID","gapMs":200}' &
wait
```

### 7.3 Fault injection (parts A and C)

```bash
# part A: both transfers lock their own source first, then wait 200 ms, then want the other row
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-s0306-a1' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"lockOrder":"REQUEST","gapMs":200}' &
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-s0306-a2' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-B","to":"ACC-A","amountMinor":50000,"lockOrder":"REQUEST","gapMs":200}' &
wait
# part C: restart with one attempt: bash scripts/stop.sh ; bash scripts/start.sh --lab --max-attempts 1 ; repeat part A
```

The outcome of A needs the two background `curl` processes to start inside the same 200 ms window: timing dependent (item 24).

### 7.4 Observation commands

```bash
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20301/admin/stats
curl -sS http://127.0.0.1:20301/audit/reconciliation
bash scripts/db.sh locks
docker logs pocketbank-w03-db 2>&1 | grep -E 'deadlock detected|still waiting for' | tail -n 5
```

`log_lock_waits=on` is set in `compose.yaml`; the scenario itself collects no log line (item 54), so the `docker logs` line is manual evidence.

### 7.5 Expected symptoms (PREDICTED, not measured)

| Part | PREDICTED outcome |
|---|---|
| A: REQUEST order, gap 200 ms | T1 locks ACC-A, T2 locks ACC-B, each waits 200 ms and then wants the other row; PostgreSQL kills one transaction with 40P01 after about 500 ms; the service retries it with jittered backoff and both commit: `deadlocks` at least 1, `retries` at least 1, one answer with `attempts` of 2 or more, both 200/201, balances back at 1000000 each (the two transfers cancel), `ledgerEntries` 4 |
| A: no overlap | NOTE "no deadlock was observed in part A": the deadlock assertions of part A are skipped, the invariants are still asserted; rerun |
| B: ID order, gap 200 ms | both transfers lock ACC-A first, the second simply waits; `deadlocks` is exactly 0 (deterministic by construction), both 200/201, balances 1000000, `ledgerEntries` 4 |
| C: `--max-attempts 1`, REQUEST order | with one attempt the victim's 40P01 is not retried: it answers 503 `try_again` with `Retry-After: 1` and the money NOT moved, `exhausted` at least 1; the other commits; the victim's same key retried later commits once (201, `replayed` false); final balances 1000000 each, `ledgerEntries` 4 |
| C: no deadlock this time | NOTE; only the weaker checks (both 200/201, invariants) run |
| restart | default mode restored |

### 7.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| `deadlocks` above 0 in part B | the ID ordering is not applied (the service locks in request order) | the `deadlocks` counter; the effective `lockOrder` in the lab response |
| the victim answers 500 | 40P01 is not mapped to a retryable condition (check C-06) | `errors_by_code`, the log line `retryable database failure outside the retry loop` or `unexpected error` |
| both committed but balances differ from 1000000 | a lost update (the unsafe strategy is configured) | `inv_ledger_ok=false` |
| no deadlock in A or C | the two requests did not overlap in the 200 ms gap | the `attempts` of both answers is 1; repeat |

### 7.7 Root cause, fix, retest

Root cause: two transactions acquire the same two row locks in opposite order (a cycle). Fix: acquire row locks in one global total order (smaller id first, `LockOrder.ID`, the default), keep transactions short, bound the retries and keep the SAME `Idempotency-Key` across them; log deadlock victims (the PostgreSQL line `deadlock detected` names processes and statements).
Retest: `bash scripts/run-scenario.sh S03-06`; part B must always give `deadlocks=0`.

### 7.8 Rollback and cleanup

`fixture_reset` at the start of every part; `bash scripts/seed.sh` resets it again. The trap kills the background `curl` processes and restarts the application in the default mode (`restart_app`, subshell). Full cleanup: `bash scripts/reset.sh --yes`.

### 7.9 Automated assertions and pass/fail criteria

17 fixed assertions plus conditional ones; the number of printed PASS lines therefore depends on timing: 19 (no deadlock in A or C) to 28 (a deadlock in both).
Part A (7 fixed): both end 200 or 201 (2), ACC-A and ACC-B back to 1000000 (2), reconciliation ok (1), total 2000000 (1), `ledgerEntries` 4 (1); plus 2 conditional when a deadlock was observed (`retries` at least 1; a victim made at least 2 attempts); `deadlocks >= 1` only decides whether these run and is printed as a NOTE when it fails, never asserted again.
Part B (7 fixed): both 200/201 (2), `deadlocks` exactly 0 (1), balances (2), reconciliation (1), `ledgerEntries` 4 (1).
Part C (2 fixed: reconciliation ok, total 2000000), plus 9 conditional when a deadlock was observed (exactly one 503; its error is `try_again`; the other is 200/201; `exhausted` at least 1; the retry of the victim's key answers 201; `replayed` false; both balances 1000000; `ledgerEntries` 4), otherwise 2 (both 200/201).
One more fixed assertion checks that the default mode was restored. Fixed total 7 + 7 + 2 + 1 = 17.

### 7.10 Production adaptation

Lock in a total order (id order), keep transactions short, retry on 40P01 and 40001 with jitter and a bound, and log deadlock victims; alert when the `deadlocks` counter is non-zero outside a drill.

### 7.11 Results (blank)

| Part | Answers (A to B / B to A) | `attempts` | `deadlocks` | `retries` | `exhausted` | Final balances | Notes |
|---|---|---|---|---|---|---|---|
| A: REQUEST, `--lab` | | | | | n/a | | |
| B: ID, `--lab` | | | | n/a | n/a | | |
| C: REQUEST, `--max-attempts 1` | | | | n/a | | | |

## 8. S03-07 Locking strategies under low and high contention

Business impact: "which locking style should the transfer use?" has no answer without the workload. Many customers paying many different accounts (low contention) hardly collide; one merchant account receiving every payment (high contention, a hot row) serialises everybody on that row and, with optimistic locking, turns conflicts into a retry storm. The scenario shows the shape of the difference as COUNTERS; it never claims a performance number.
Prerequisites: section 1; the application is running IN LAB MODE with the jdbc or jpa adapter (strategies are chosen per request through `POST /lab/transfers`); the scenario exits 2 when lab mode is off or the adapter is mongo (Mongo has no PESSIMISTIC strategy). Configuration key to change: the request field `strategy` (and `isolation`); `pocketbank.retry.max-attempts` (`start.sh --max-attempts N`) bounds the optimistic retry storm; Hikari pool size (`start.sh --pool N`).
Flawed baseline: OPTIMISTIC on the hot account. Control: CONDITIONAL_UPDATE and PESSIMISTIC.

### 8.1 Startup and readiness

```bash
bash scripts/start.sh --lab
curl -sS http://127.0.0.1:20301/lab/persistence
```

### 8.2 Baseline command (CONDITIONAL_UPDATE, low contention)

```bash
bash scripts/seed.sh --accounts 10
java -cp target/classes com.senior.pocketbank.lab.TransferClient --base http://127.0.0.1:20301 --transfers 200 --concurrency 20 \
  --mode random-pairs --accounts 10 --amount 1000 --seed 307 --key-prefix s0307-manual1 --expected-total 10000000 \
  --lab-json '"strategy":"CONDITIONAL_UPDATE"'
```

Ten accounts of 1000000 each: total 10000000.

### 8.3 Fault injection (high contention and the optimistic strategy)

```bash
bash scripts/seed.sh --accounts 10
java -cp target/classes com.senior.pocketbank.lab.TransferClient --base http://127.0.0.1:20301 --transfers 200 --concurrency 20 \
  --mode hot-account --accounts 10 --amount 1000 --seed 307 --key-prefix s0307-manual2 --expected-total 10000000 \
  --lab-json '"strategy":"OPTIMISTIC"'
```

`hot-account` sends every transfer TO `ACC-A` from a random other account: every transaction needs the `ACC-A` row (a lock, or a version it must win). 200 transfers of 1000 never exhaust a sender (each sender can send at most 200 x 1000 = 200000 of its 1000000).

### 8.4 Observation commands

```bash
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20301/admin/stats
bash scripts/db.sh invariants
bash scripts/db.sh activity
```

The scenario runs six combinations (three strategies x low and high) in this order: CONDITIONAL_UPDATE low, CONDITIONAL_UPDATE high, PESSIMISTIC low, PESSIMISTIC high, OPTIMISTIC low, OPTIMISTIC high, each after `stats_reset` and a fixture reset of 10 accounts, and prints a table `strategy load committed insuff try_again retries conflicts exhausted elapsed_ms`.

### 8.5 Expected symptoms (PREDICTED, not measured)

| Run | PREDICTED outcome |
|---|---|
| every run | `total_ok=true`, reconciliation ok, SQL invariants true (the only asserted facts) |
| CONDITIONAL_UPDATE and PESSIMISTIC, low and high | `versionConflicts` 0 and `deadlocks` 0 (id order); `retries` 0 or near 0; high contention is slower because the transfers serialise on the `ACC-A` lock: the hot-account ceiling is about 1 / lock hold time (item 13; ILLUSTRATIVE 167-500 per second for a 2-6 ms hold, ASSUMPTION) |
| OPTIMISTIC low | a few `versionConflicts` (two transfers that touch the same account at the same moment) and a few `retries`, `exhausted` 0 |
| OPTIMISTIC high | many `versionConflicts`: with 20 threads all reading `ACC-A` at version v, one commit wins per round and the rest retry; `retries` far above low contention; `exhausted` may be above 0 (503 `try_again`, money NOT moved); `committed` plus `try_again` equals 200 |
| `elapsed_ms` | printed for orientation; one laptop, one run, cold-ish JVM: no claim |

### 8.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| a false `total_ok` or reconciliation in ANY run | a real defect: a strategy that loses money under contention | `inv_*` lines; the strategy named in the run header |
| `versionConflicts` above 0 for CONDITIONAL_UPDATE or PESSIMISTIC | the strategy field did not reach the engine, or the adapter used OPTIMISTIC | the `strategy` echoed in a single lab response |
| a growing `exhausted` at high contention | the optimistic retry storm (expected), not a bug | `exhausted`, `retries`, `errors_by_code=try_again=...` |
| hot-account `insufficient` above 0 | the senders ran dry (fixture reset to a small balance) | `GET /accounts` |

### 8.7 Root cause, fix, retest

Root cause of the storm: optimistic locking detects conflicts only at the write, so under a hot row N concurrent readers cause N-1 wasted attempts per commit, and bounded retries then exhaust. Fix for hot rows: CONDITIONAL_UPDATE or PESSIMISTIC (a short lock), or remove the hot row (split balances, ledger-only append with an asynchronous balance projection, batching).
Retest: `bash scripts/run-scenario.sh S03-07` (the lab instance must already be running); compare the table, not a pass limit.

### 8.8 Rollback and cleanup

`fixture_reset` before every run; the scenario ends with a 10-account fixture in the schema: `bash scripts/seed.sh` returns to two accounts. No restart. Full cleanup: `bash scripts/reset.sh --yes`.

### 8.9 Automated assertions and pass/fail criteria

20 fixed assertions: the lab endpoint lists PESSIMISTIC and OPTIMISTIC as supported (2); for each of the 6 runs: client `total_ok` true (sum 10000000), reconciliation ok, and the SQL invariants with no `_ok=false` and at least one `_ok=true` (3 x 6 = 18). They are INVARIANTS only, never counters or times. No conditional assertions.

### 8.10 Production adaptation

Decide per access pattern: optimistic for rarely contended rows, a conditional UPDATE or a short pessimistic lock for hot rows; always bound the retries, use jitter, and watch the conflict counter as an alarm for a new hot spot.

### 8.11 Results (blank)

| Strategy | Load | committed | insufficient | try_again | retries | versionConflicts | exhausted | elapsed_ms |
|---|---|---|---|---|---|---|---|---|
| CONDITIONAL_UPDATE | low | | | | | | | |
| CONDITIONAL_UPDATE | high | | | | | | | |
| PESSIMISTIC | low | | | | | | | |
| PESSIMISTIC | high | | | | | | | |
| OPTIMISTIC | low | | | | | | | |
| OPTIMISTIC | high | | | | | | | |

## 9. S03-08 Isolation levels: non-repeatable read and write skew

Business impact: "the database is transactional" does not mean "nothing odd can happen". At READ COMMITTED a statement report can read the same balance twice and get two answers; at REPEATABLE READ (PostgreSQL snapshot isolation) two transactions that each check a shared rule ("the sum of the joint accounts must stay >= 0") and then each withdraw from a DIFFERENT row can both succeed and break the rule (write skew). Only SERIALIZABLE aborts one of them (SQLSTATE 40001) so the application can retry.
Prerequisites: section 1; the application is running IN LAB MODE with the jdbc adapter (the scenario insists on jdbc although the endpoint itself also runs under jpa, 17 section 8 items 15 and 65; the probe takes two pooled connections, so the pool must hold at least 3); the scenario exits 2 otherwise. Configuration key to change: the probe's `isolation` query parameter; the default `pocketbank.transfer.isolation` (`start.sh --isolation`, lab only for non-default risky values).
Flawed baseline: the anomaly at the weaker levels. Control: SERIALIZABLE.

### 9.1 Startup and readiness

```bash
bash scripts/start.sh --lab --persistence jdbc
curl -sS http://127.0.0.1:20301/lab/persistence
```

### 9.2 Baseline command (non-repeatable read, the protected level)

```bash
curl -sS 'http://127.0.0.1:20301/lab/isolation-probe?scenario=non-repeatable-read&isolation=REPEATABLE_READ'
# PREDICTED: "anomalyObserved":false
```

### 9.3 Fault injection (the four probes)

```bash
curl -sS 'http://127.0.0.1:20301/lab/isolation-probe?scenario=non-repeatable-read&isolation=READ_COMMITTED'
curl -sS 'http://127.0.0.1:20301/lab/isolation-probe?scenario=write-skew&isolation=REPEATABLE_READ'
curl -sS 'http://127.0.0.1:20301/lab/isolation-probe?scenario=write-skew&isolation=SERIALIZABLE'
```

The probe uses two threads and two connections coordinated by barriers (never sleeps for ordering). Non-repeatable read: T1 reads `ACC-A` twice, before and after T2 commits a transfer to it; the anomaly is "the two reads differ". Write skew: table `lab_joint` rows `J1` and `J2` with 100 each (reset by the probe); T1 and T2 each read both rows and each subtracts 150 from a DIFFERENT row if the sum minus 150 stays at or above 0; both commit; the anomaly is a final sum below 0.
Each non-repeatable-read run adds one permanent transfer of 1 minor unit between ACC-B and ACC-A (item 63; reconciliation stays ok).

### 9.4 Observation commands

```bash
bash scripts/db.sh psql -- -c 'select * from lab_joint order by id'
curl -sS http://127.0.0.1:20301/audit/reconciliation
```

### 9.5 Expected symptoms (PREDICTED, not measured)

| Probe | PREDICTED answer |
|---|---|
| non-repeatable-read at READ_COMMITTED | HTTP 200, `anomalyObserved` true (the second read sees T2's commit) |
| non-repeatable-read at REPEATABLE_READ | 200, `anomalyObserved` false (one snapshot for the whole transaction) |
| write-skew at REPEATABLE_READ | 200, `anomalyObserved` true (final sum -100: both withdrawals of 150 passed the check on a 200 snapshot), `secondTransaction` `committed` |
| write-skew at SERIALIZABLE | 200, `anomalyObserved` false, `secondTransaction` `aborted_40001` (the serializable dependency check detects the dangerous structure) |

The outcomes are deterministic by construction (barrier-ordered), still PREDICTED until the Mac run (check C-05).

### 9.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| no anomaly at READ_COMMITTED | the requested isolation did not reach PostgreSQL (check C-05: `SHOW transaction_isolation` inside the transaction) | the probe `observations` object; the SIReadLock drill of C-05 |
| an anomaly at SERIALIZABLE | the level was downgraded, or the probe's rule is not what PostgreSQL tracks | `secondTransaction` `committed` for both |
| 503 `db_busy` or 504 | the pool is smaller than 3 or a barrier timed out | the pool size at start; `GET /admin/stats` |
| 404 | lab mode is off | `GET /lab/persistence` |

### 9.7 Root cause, fix, retest

This is a demonstration; there is no defect. In real code: write the business rule down as an invariant, pick the weakest isolation level that preserves it, use SERIALIZABLE plus a bounded retry on 40001, or lock the rows the rule depends on. Retest: `bash scripts/run-scenario.sh S03-08`.

### 9.8 Rollback and cleanup

The probe resets its own `lab_joint` rows; the scenario ends with a `fixture_reset`. No restart. Full cleanup: `bash scripts/reset.sh --yes`.

### 9.9 Automated assertions and pass/fail criteria

10 fixed assertions: four HTTP 200 answers (one per probe), the four `anomalyObserved` values (true, false, true, false in the order above) and two `secondTransaction` values (`committed` for write skew at REPEATABLE_READ, `aborted_40001` at SERIALIZABLE). No conditional assertions.

### 9.10 Production adaptation

Write the business rule down as an invariant, choose the weakest isolation level that preserves it, and retry 40001 with jitter; do not rely on READ COMMITTED for rules that span several rows.

### 9.11 Results (blank)

| Probe | HTTP | `anomalyObserved` | `secondTransaction` | `observations` | Notes |
|---|---|---|---|---|---|
| non-repeatable-read, READ_COMMITTED | | | n/a | | |
| non-repeatable-read, REPEATABLE_READ | | | n/a | | |
| write-skew, REPEATABLE_READ | | | | | |
| write-skew, SERIALIZABLE | | | | | |

## 10. S03-09 Query plans: Seq Scan versus Index Scan

Business impact: a customer opens "my last 20 transactions". Without an index on the account column PostgreSQL reads the whole table for every request, burns CPU and buffer cache, and holds a pooled connection longer, so fewer requests fit into the connection budget (pool N / hold time W). "Seq Scan" on a big table for a selective predicate is the warning sign. The scenario seeds two identical tables (100000 rows, 1000 accounts `PL-0001`..`PL-1000`), one with the index.
Prerequisites: section 1; lab mode with the jdbc or jpa adapter (for `GET /lab/statement`); exits 2 otherwise. Configuration key to change: the index `plan_entries_idx_account` (`src/main/resources/db/lab/plan-lab.sql`), the row count in the generator, the `limit` parameter. Flawed baseline: the unindexed table. Control: the indexed table.

### 10.1 Startup and readiness

```bash
bash scripts/start.sh --lab
curl -sS http://127.0.0.1:20301/lab/persistence
```

### 10.2 Baseline command

```bash
bash scripts/seed-plan-lab.sh
bash scripts/db.sh plan
```

### 10.3 Fault injection

The "fault" is the missing index: the first table is read with no way to find one account's rows except scanning everything. `seed-plan-lab.sh` is idempotent (it can be run again) and the lab tables are separate from the bank tables (`fixture_reset` does not touch them).

### 10.4 Observation commands

```bash
curl -sS 'http://127.0.0.1:20301/lab/statement?account=PL-0007&variant=unindexed&limit=20'
curl -sS 'http://127.0.0.1:20301/lab/statement?account=PL-0007&variant=indexed&limit=20'
bash scripts/db.sh psql -- -c "select count(*) from plan_entries_noidx" -c "select count(*) from plan_entries_idx"
bash scripts/db.sh psql -- -c "select indexname from pg_indexes where tablename like 'plan_entries%'"
```

### 10.5 Expected symptoms (PREDICTED, not measured)

| Observation | PREDICTED value |
|---|---|
| plan for `plan_entries_noidx` | `Seq Scan on plan_entries_noidx` with a filter on `account_id` and a large `Rows Removed by Filter`; a top-N sort or the scan of everything for `ORDER BY id DESC LIMIT 20`; many buffers (every page of the table) |
| plan for `plan_entries_idx` | normally `Index Scan using plan_entries_idx_account` or a `Bitmap Heap Scan` on `plan_entries_idx_account` touching a handful of buffers (the index matches the predicate AND the order); the planner's choice is not guaranteed (check C-10) |
| `GET /lab/statement` | both variants answer 200 and return the same `rows` (the same account, the same limit, 20 rows); `serverNanos` printed for orientation only, no claim; the second (warm cache) calls are faster than the first |
| table sizes | 100000 rows each |

### 10.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| `Seq Scan` on the INDEXED table after `ANALYZE` | the planner judged the index not worth it (tiny table, stale statistics, a different query shape) | the plan text; `pg_stats` and `reltuples` for the table |
| 404 `plan_lab_not_seeded` | `seed-plan-lab.sh` did not create the tables in the application's schema | `\dt` in `db.sh psql`; the schema of the seed versus `currentSchema` |
| `db.sh plan` fails | the lab tables are missing | the error text "run: bash scripts/seed-plan-lab.sh" |
| different row counts | the two tables were not seeded identically | `count(*)` per table |

### 10.7 Root cause, fix, retest

Fix: create the index that matches the predicate and the ORDER BY (`account_id, id desc`) and run `ANALYZE`. Retest: `bash scripts/run-scenario.sh S03-09` (lab instance already running); to compare more, change the generator size in `plan-lab.sql` and rerun the seed.

### 10.8 Rollback and cleanup

The lab tables stay (they are separate and harmless); `bash scripts/seed-plan-lab.sh` is idempotent; `fixture_reset` is called once at the start. No restart. Full cleanup: `bash scripts/reset.sh --yes`.

### 10.9 Automated assertions and pass/fail criteria

8 fixed assertions: `seed-plan-lab.sh` exits 0; `db.sh plan` exits 0; the plan contains `Seq Scan on plan_entries_noidx`; `GET /lab/statement` answers 200 for the unindexed variant and for the indexed variant; each returns at least one row; both return the same row count. Plus ONE soft check on the indexed table that prints a `PASS` line when an index-based plan is found
(`Index Scan using plan_entries_idx_account`, an Index Only Scan, `Bitmap Index Scan on plan_entries_idx_account` or `Bitmap Heap Scan on plan_entries_idx`) and a `NOTE` otherwise (never a failure, UNVERIFIED planner choice). The soft PASS line counts in the `assertions=` total when printed: 8 or 9.

### 10.10 Production adaptation

Review plans of the top queries on production-sized data, index for the predicate AND the sort, watch buffers (not only time), and re-check after data growth, because the planner's choice flips with table size and statistics.

### 10.11 Results (blank)

| Table | Plan node | Rows removed by filter | Buffers (hit / read) | Execution time (ms) | `serverNanos` first / second | Notes |
|---|---|---|---|---|---|---|
| `plan_entries_noidx` | | | | | | |
| `plan_entries_idx` | | | | | | |

## 11. S03-10 Lock wait and a saturated pool of 3

Business impact: one slow transaction (a transfer that holds two row locks for two seconds) makes every other transfer touching the same accounts queue behind it, and while they queue they hold database connections. With a small pool the queue turns into "no connection available" answers. The bank must degrade by saying "busy, try again" (503) or "too slow" (504), never by losing or duplicating money.
Prerequisites: section 1. The scenario RESTARTS the application itself (first `--lab`, then `--lab --pool 3`) and restarts it in the default mode at the end. Configuration key to change: request field `gapMs`; `spring.datasource.hikari.maximum-pool-size` (`start.sh --pool N`) and `connection-timeout` (1000 ms); `lock_timeout` (3000 ms) and `statement_timeout` (5000 ms) via `connection-init-sql`; `pocketbank.transaction-timeout-seconds` (5).
Flawed baseline: a lab transfer with `gapMs` 2000 as a slow transaction. OUT OF SCOPE: filling a normal pool of 10 with slow requests (the pool of 3 reaches the same state with 8 requests).

### 11.1 Startup and readiness

```bash
bash scripts/stop.sh
bash scripts/start.sh --lab
bash scripts/db.sh psql -- -c 'show lock_timeout'
# PREDICTED for a psql session: 0 (the 3 s lock_timeout is set only on pooled application connections through connection-init-sql, check C-20)
```

### 11.2 Baseline command (a normal transfer)

```bash
bash scripts/seed.sh
curl -sS -w '\nHTTP %{http_code} time=%{time_total}\n' -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-s0310-n1' \
  -H 'Content-Type: application/json' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
# PREDICTED: 201, a few milliseconds
```

### 11.3 Fault injection

```bash
# part A: the holder takes the ACC-A row lock and keeps it for 2000 ms; the waiter starts right after
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-s0310-hold1' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"gapMs":2000}' &
sleep 0.5
curl -sS -w '\nHTTP %{http_code} time=%{time_total}\n' -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-s0310-wait1' \
  -H 'Content-Type: application/json' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"gapMs":0}'
wait
# part B: bash scripts/stop.sh ; bash scripts/start.sh --lab --pool 3 ; then 8 concurrent lab transfers with "gapMs":1500
```

The scripted version polls `GET /admin/stats` (no fixed sleep) until the pool reports an active connection before starting the waiter; the `sleep 0.5` above is a manual stand-in (item 24).

### 11.4 Observation commands

```bash
bash scripts/db.sh locks
bash scripts/db.sh activity
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20301/admin/stats
curl -sS http://127.0.0.1:20301/audit/reconciliation
```

Run `db.sh locks` repeatedly while the holder runs: the evidence is the key lines `waiting_sessions=N` with N at least 1 and `blocking_pids=<pid list>` (not the table header and not `waiting_sessions=0`: item 40, FIXED).

### 11.5 Expected symptoms (PREDICTED, not measured)

| Part | PREDICTED outcome |
|---|---|
| A: holder and waiter | the waiter queues on the ACC-A row lock for about 1.5 s (the holder keeps it for the 2000 ms gap), well below `lock_timeout` (3 s), then commits: both 200/201, ACC-A 900000, ACC-B 1100000, `ledgerEntries` 4; the `db.sh locks` snapshot taken during the wait ends with `waiting_sessions=1` and `blocking_pids=<pid>` (only a NOTE when not seen: timing dependent); if the waiter took under 1 s a NOTE says it probably did not queue |
| B: 8 transfers on a pool of 3, each holding for 1500 ms | three requests hold the only connections (and queue on the row lock); the others wait at most 1 s for a connection and answer 503 `db_busy`; later ones may hit the lock timeout (retried, then 503 `try_again`) or the 5 s transaction timeout (504 `deadline_exceeded`); whatever the mix, committed transfers move money exactly once and refused requests moved none |
| B: 504 | a run with zero 504 is the normal outcome (nothing is designed to exceed 5 s); 504 and 503 counts are REPORTED, not forced |
| B recovery | after the squeeze `pool.pending` returns to 0 within the 15 s poll and one normal transfer answers 201 |

ILLUSTRATIVE arithmetic for part B (ASSUMPTION: each holder transfer spends about 1.5 s inside its transaction, the row lock serialises them): at most one transfer commits per 1.5 s, so in the 1 s connection-wait window after the first three, at most the first holder finishes; the pool of 3 bounds throughput at 3 / 1.5 s = 2 per second even without the lock, and the lock bounds it at 1 / 1.5 s.

### 11.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| a 500 or a connection reset under saturation | a timeout is not mapped (checks C-06, C-20) | the answer codes in the `request N:` lines; the application log |
| balances do not match the number of committed transfers | a refused request still moved money (rollback problem) | `ACC-A = 1000000 - 50000 x committed`; `inv_total_ok` |
| a part A answer of 503 | the lock wait exceeded `lock_timeout` (3 s) | the answer body and the elapsed time |
| no 503 in part B | the 8 requests were absorbed by the pool and the row lock this time (timing dependent) | the NOTE `no 503 db_busy or try_again was observed` |

### 11.7 Root cause, fix, retest

Root cause: a long transaction holding row locks converts a lock queue into a connection queue. Fix: keep transactions short (never sleep or call out inside one: `gapMs` exists only for this lab), bound waits with `lock_timeout` and the connection timeout, size the pool as a budget (pool size / transaction time = transfers per second) and shed load with 503. Retest: `bash scripts/run-scenario.sh S03-10`.

### 11.8 Rollback and cleanup

`fixture_reset` at the start of every part; `bash scripts/seed.sh` resets it again. The trap kills the background `curl` processes and restarts the application in the default mode (it restores the default pool of 10). Full cleanup: `bash scripts/reset.sh --yes`.

### 11.9 Automated assertions and pass/fail criteria

17 fixed assertions. Part A (7): the holder ends 200/201; the waiter ends 200/201; ACC-A 900000; ACC-B 1100000; `ledgerEntries` 4; reconciliation ok; total 2000000.
Part B (7): `pool.max` reported by `/admin/stats` is 3; at least one transfer committed; no answer outside 200, 201, 503 and 504; ACC-A equals 1000000 - 50000 x committed; `ledgerEntries` equals 2 x committed; reconciliation ok; total 2000000.
Part B recovery (2): a normal transfer answers 201; `pool.pending` is 0. Restore of the default mode (1). 7 + 7 + 2 + 1 = 17.
REPORTED, not asserted: counts of 503 `db_busy`, 503 `try_again` and 504, the lock evidence and the elapsed times. No conditional assertions.

### 11.10 Production adaptation

Put the same three limits (connection timeout, lock timeout, statement or transaction timeout) in production, alert on `pool.pending` above 0, and watch `pg_locks` and `pg_stat_activity` for long transactions holding row locks.

### 11.11 Results (blank)

| Item | Observed |
|---|---|
| holder: HTTP, seconds | |
| waiter: HTTP, seconds | |
| `lock_wait_evidence` | |
| part B: committed (200/201), 503 `db_busy`, 503 `try_again`, 504, other | |
| stats after the squeeze (`pool`, counters) | |
| recovery transfer HTTP, `pool.pending` | |

## 12. S03-11 JDBC versus JPA, the same contract

Business impact: the team debates "plain SQL or an ORM for the money path?". The business rule does not care: a transfer must be atomic, idempotent, refuse overdrafts, roll back on failure and keep the books balanced, whichever adapter runs. The scenario runs the SAME checks against both adapters and prints their counters side by side, so the discussion is about evidence, not taste. No performance claim is made.
Prerequisites: section 1. The scenario RESTARTS the application twice in lab mode (`--lab --persistence jdbc`, then `--lab --persistence jpa`) and restarts it in the default mode (jdbc, no lab) at the end. Configuration key to change: `pocketbank.persistence` (`start.sh --persistence jdbc|jpa`); the strategy per request (lab mode). Flawed baseline: none.
`UNSAFE_READ_MODIFY_WRITE` is not offered by the JPA adapter (400 `unsupported_option`) and is not part of this scenario.

### 12.1 Startup and readiness

```bash
bash scripts/stop.sh
bash scripts/start.sh --lab --persistence jpa
curl -sS http://127.0.0.1:20301/lab/persistence
# PREDICTED: {"persistence":"jpa","supportedStrategies":["CONDITIONAL_UPDATE","PESSIMISTIC","OPTIMISTIC"],"supportsNonTransactional":false}
```

### 12.2 Baseline command (the contract subset, per adapter)

```bash
bash scripts/seed.sh
curl -sS -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-s0311-pay1' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
curl -sS -i -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-s0311-pay1' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
bash scripts/seed.sh --balance 100000
curl -sS -i -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-s0311-poor1' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":150000}'
```

### 12.3 Fault injection and workloads

```bash
bash scripts/seed.sh
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-s0311-fail1' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"failAt":"AFTER_LEDGER"}'
java -cp target/classes com.senior.pocketbank.lab.TransferClient --base http://127.0.0.1:20301 --transfers 100 --concurrency 10 \
  --mode mixed --accounts 2 --amount 50000 --seed 311 --key-prefix s0311-manual-mx --expected-total 2000000
bash scripts/seed.sh --accounts 10
java -cp target/classes com.senior.pocketbank.lab.TransferClient --base http://127.0.0.1:20301 --transfers 100 --concurrency 10 \
  --mode random-pairs --accounts 10 --amount 1000 --seed 311 --key-prefix s0311-manual-opt --expected-total 10000000 \
  --lab-json '"strategy":"OPTIMISTIC"'
```

Per adapter the scenario runs: a healthy transfer (201) and its replay (200, `replayed:true`); an overdraft attempt of 150000 from 100000 (422); an injected failure `AFTER_LEDGER` (500, rolled back); 100 concurrent mixed transfers with the default strategy; and the OPTIMISTIC and PESSIMISTIC workloads (random pairs over 10 accounts, 100 transfers, 10 threads); then `db.sh invariants`.

### 12.4 Observation commands

```bash
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20301/admin/stats
bash scripts/db.sh invariants
```

The final report prints, side by side for `jdbc` and `jpa`: `MIX_COMMITTED MIX_ELAPSED MIX_RETRIES OPT_COMMITTED OPT_RETRIES OPT_CONFLICTS OPT_EXHAUSTED OPT_ELAPSED PES_COMMITTED PES_RETRIES PES_CONFLICTS PES_EXHAUSTED PES_ELAPSED`. Statement counts are NOT collected (no `pg_stat_statements` in this container, 17 section 8 items 54 and 70):
to compare them, add `logging.level.org.hibernate.SQL=DEBUG` and `log_statement` by hand in a scratch session, never committed.

### 12.5 Expected symptoms (PREDICTED, not measured)

| Observation | PREDICTED value |
|---|---|
| both adapters | pass the same contract subset and every invariant check; counters differ in detail only (Hibernate flushes through its persistence context, `@Version` replaces the hand-written version predicate, `PESSIMISTIC_WRITE` replaces `SELECT ... FOR UPDATE`) |
| healthy transfer / replay / overdraft / injected failure | `201` with 950000 / 1050000; `200` `replayed:true`, ACC-A still 950000; `422 insufficient_funds`, ledger 0, ACC-A 100000; `500 injected_failure`, balances 1000000 each |
| mixed 100 | `total_ok=true`, reconciliation ok, `committed + insufficient + try_again` = 100 |
| OPTIMISTIC and PESSIMISTIC over 10 accounts | `total_ok=true`, reconciliation ok; OPTIMISTIC shows some `versionConflicts` on both adapters; PESSIMISTIC none |
| JPA specifics (UNVERIFIED, items 58, 59) | the native `UPDATE ... RETURNING` through `getResultList()` and the single `JpaTransactionManager` must work for the whole subset to pass |

### 12.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| a contract difference between adapters (a replay that is not a replay, a refusal that writes a row) | one adapter does not honour the `TransferEngine` port contract | the failing `[jpa]` or `[jdbc]` assertion label |
| a broken invariant only on jpa | a flush or transaction boundary problem (check C-12) | `inv_*` lines for the jpa run; the application log |
| `[jpa] the active adapter is jpa` fails | the restart did not select the adapter | `GET /lab/persistence` |
| jpa answers 500 everywhere | the Hibernate 7 native-query path fails (item 58) | the log line `unexpected error` with the exception class |

### 12.7 Root cause, fix, retest

A divergence is fixed in the adapter that deviates from the `TransferEngine` contract (the contract test `TransferContractTest` runs the same cases for both: [10-TESTING.md](10-TESTING.md)). Retest: `bash scripts/run-scenario.sh S03-11`.

### 12.8 Rollback and cleanup

`fixture_reset` before every sub-run; `bash scripts/seed.sh` resets it again. The trap restarts the application in the default mode (jdbc, no lab) and kills background jobs. Full cleanup: `bash scripts/reset.sh --yes`.

### 12.9 Automated assertions and pass/fail criteria

2 x 22 + 1 = 45 fixed assertions: 22 per adapter, the same list for both, the labels carry the adapter name; the last one checks that the default mode was restored.
The 22 per adapter: the active adapter is that adapter (1); healthy transfer answers 201, `replayed` false, ACC-A 950000, ACC-B 1050000 (4); replay answers 200, `replayed` true, no money moved (3); overdraft answers 422, error code `insufficient_funds`, wrote nothing (ledger 0, ACC-A 100000) (3);
injected failure answers 500, error code `injected_failure`, both balances rolled back, reconciliation ok (4); concurrent mixed: client `total_ok`, reconciliation ok, tally 100 (3); OPTIMISTIC workload `total_ok` and reconciliation ok (1); PESSIMISTIC workload the same (1); SQL invariants with at least one `_ok=true` and none false (2).
All assert correctness and invariants; none a counter or a time. No conditional assertions.

### 12.10 Production adaptation

Put the business contract in a test suite that runs against every adapter, keep money-moving SQL reviewable (one class), and compare adapters on correctness first, throughput second, on production-like data.

### 12.11 Results (blank)

| Metric | jdbc | jpa |
|---|---|---|
| MIX_COMMITTED / MIX_ELAPSED (ms) / MIX_RETRIES | | |
| OPT_COMMITTED / OPT_RETRIES / OPT_CONFLICTS / OPT_EXHAUSTED / OPT_ELAPSED | | |
| PES_COMMITTED / PES_RETRIES / PES_CONFLICTS / PES_EXHAUSTED / PES_ELAPSED | | |
| assertions passed (of 22) | | |

## 13. S03-12 PostgreSQL versus MongoDB replica set (UNVERIFIED)

Status: UNVERIFIED. Everything that touches MongoDB (image, keyfile, replica-set initialisation, driver, transaction behaviour, the transfer engine, the reconciliation) was generated and never executed (checks C-13, C-14; 17 section 8 items 16, 17, 51-53). No claim here that MongoDB lacks ACID: multi-document transactions work on a replica set.
Business impact: some teams ask "could the ledger live in a document database?". A document store can keep the same invariants when the debit, the credit, the transfer and the two ledger documents are written in ONE multi-document transaction. Without the transaction (`transactional=false`: independent writes) a crash between the debit and the credit leaves money missing and only the reconciliation notices.
Prerequisites: the MongoDB profile must be running: `bash scripts/db-up.sh --mongo` (generates the Mongo secrets under `.run/` and waits for the replica set). The scenario RESTARTS the application with the mongo adapter in lab mode and restarts it with `--persistence jdbc` at the end. Configuration key to change: `pocketbank.persistence=mongo` (`start.sh --persistence mongo`), `pocketbank.mongo.uri` and `pocketbank.mongo.database` (the password comes from the environment, never from the URI), the request field `transactional` (lab only).
Flawed baseline: `transactional=false` with `failAt` AFTER_DEBIT. Control: the transactional run.

### 13.1 Startup and readiness

```bash
bash scripts/db-up.sh --mongo
docker inspect --format '{{.State.Running}} {{.State.Health.Status}}' pocketbank-w03-mongo
bash scripts/stop.sh
bash scripts/start.sh --lab --persistence mongo
curl -sS http://127.0.0.1:20301/lab/persistence
# PREDICTED (UNVERIFIED): {"persistence":"mongo","supportedStrategies":["CONDITIONAL_UPDATE","OPTIMISTIC"],"supportsNonTransactional":true}
```

**The SKIPPED path.** The first thing the script does is `docker inspect --format '{{.State.Running}}' pocketbank-w03-mongo`. When the result is not `true` (container absent or stopped) it prints `SKIPPED: mongo profile not running`, explains how to run it, records that in its result file, prints NO `PASS` line, prints the final line
`scenario_result=SKIPPED assertions=0 failed=0` and exits with status 0 after about a second; no application is restarted. `run-scenario.sh all` lists it as `SKIPPED` (it greps the captured output for `scenario_result=SKIPPED`), counts it in `skipped=` and does not fail. SKIPPED is neither PASS nor FAIL: the Mongo variant stays UNVERIFIED.

### 13.2 Baseline command (healthy path, all through `POST /transfers`)

```bash
bash scripts/seed.sh
curl -sS -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-s0312-pay1' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
curl -sS -i -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-s0312-pay1' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
bash scripts/seed.sh --balance 100000
curl -sS -i -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: demo-s0312-poor1' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":150000}'
```

### 13.3 Fault injection

```bash
bash scripts/seed.sh
# transactional (default): the transaction aborts, nothing becomes visible
curl -sS -w '\nHTTP %{http_code}\n' -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-s0312-tx01' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"failAt":"AFTER_DEBIT"}'
bash scripts/seed.sh
# non-transactional: two independent writes, the failure is injected between them: the debit stays
curl -sS -w '\nHTTP %{http_code}\n' -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: demo-s0312-nontx' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"failAt":"AFTER_DEBIT","transactional":false}'
curl -sS http://127.0.0.1:20301/audit/reconciliation
bash scripts/seed.sh
```

The fixture reset at the end heals the books (it truncates and re-seeds); it is also what the script does before step 5.

### 13.4 Observation commands

```bash
bash scripts/db.sh mongo -- 'printjson(db.accounts.find().toArray())'
bash scripts/db.sh mongo -- 'printjson(db.ledger_entries.countDocuments({}))'
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20301/admin/stats
```

`db.sh mongo` takes at most one JavaScript string after `--` and authenticates inside the container from its own environment (items 43, 55; UNVERIFIED that `mongosh` exposes `process.env`). Never put a secret in the JavaScript text: it is visible on the container command line. `db.sh invariants` does not work for the mongo adapter; the reconciliation endpoint is the audit.

### 13.5 Expected symptoms (PREDICTED, UNVERIFIED)

| Observation | PREDICTED value |
|---|---|
| transactional failure `AFTER_DEBIT` | `500 injected_failure`; the transaction aborts; ACC-A 1000000, ACC-B 1000000; reconciliation ok |
| non-transactional failure `AFTER_DEBIT` | also `500 injected_failure`, but the debit is already written: ACC-A 950000, ACC-B 1000000, total 1950000, ledger empty; reconciliation `ok:false` (INV-TOTAL and INV-LEDGER broken). Deterministic BY CONSTRUCTION (two independent writes, the failure is injected between them), but unverified until the Mongo engine runs |
| healthy transfer, replay, overdraft | `201` 950000 / 1050000; `200` `replayed:true`; `422 insufficient_funds`, ACC-A 100000 |
| 100 concurrent mixed transfers | `mongoTransient` retries on the two hot accounts (WriteConflict inside snapshot transactions; the ledger id counter document is a global hot spot, item 51); `versionConflicts` stays 0 (item 52); some requests may exhaust their attempts (503 `try_again`, money not moved); `total_ok` and reconciliation ok |
| isolation reported | `SNAPSHOT` for transactional runs and `NONE` for non-transactional ones (item 53); `isolation` and `lockOrder` request fields are ignored by Mongo |

### 13.6 Hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| the application does not start | the replica set was not initialised, or the keyfile or credentials are wrong | `.run/logs/pocketbank.log`; `docker logs pocketbank-w03-mongo`; `bash scripts/db.sh mongo` |
| the transactional failure leaves the debit | the session was not used for all writes | balances after the call; `db.sh mongo` document counts |
| the non-transactional failure leaves the books balanced | the injection point is after the credit | the order of `failAt` in the engine |
| `unavailable` reconciliation state | the endpoint failed (the NOTE in the script says the assertion then FAILS instead of counting as reproduced) | the `reconcile_state=` value |
| a 503 `db_busy` | the Mongo server is unreachable or no node was selected in time (item 45) | the log line `mongodb unavailable` |

### 13.7 Root cause, fix, retest

Fix: keep every write of a transfer inside one `ClientSession.withTransaction` callback (readConcern `snapshot`, writeConcern `majority`), retry `TransientTransactionError`, and run the reconciliation as an audit job. The comparison with PostgreSQL is about transaction scope, retry behaviour and modelling cost (the ledger id counter hot spot, the missing `PESSIMISTIC` strategy), not about ACID.
Retest: `bash scripts/run-scenario.sh S03-12`.

### 13.8 Rollback and cleanup

The fixture reset at the end of the non-transactional part heals the books; `bash scripts/seed.sh` does the same. The trap restarts the application in the default mode (jdbc) and kills background jobs. The MongoDB container keeps running: `bash scripts/reset.sh --yes` removes it (and the volumes and `.run/` secrets).

### 13.9 Automated assertions and pass/fail criteria

22 fixed assertions (UNVERIFIED until executed): persistence is `mongo` and `supportsNonTransactional` is true (2); healthy transfer answers 201, `replayed` false, ACC-A 950000, ACC-B 1050000 (4); replay answers 200 and `replayed` true (2); overdraft answers 422, error code `insufficient_funds`, ACC-A still 100000 (3);
transactional injected failure answers 500, error code `injected_failure`, balances unchanged, reconciliation ok (4); non-transactional injected failure answers 500, the debit stayed (ACC-A 950000, ACC-B 1000000), the reconciliation state is false (a definite NOT ok, unavailable fails it), the total is no longer 2000000 (4);
concurrent run: reconciliation ok and client `total_ok` true (2); the jdbc adapter was restored (1). The concurrent run asserts invariants only; the `mongoTransient` counter and the tally are REPORTED. The overdraft reconciliation is computed but not asserted (17 section 8 item 78).
With the container down: SKIPPED as described in 13.1 (0 assertions).

### 13.10 Production adaptation

A document database can hold a ledger only with multi-document transactions (replica set), a dedicated least-privilege role (not root), an immutable append-only ledger enforced by permissions, and the same reconciliation job; weigh that against what a relational schema (constraints, triggers, a mature planner) gives for free.

### 13.11 Results (blank)

| Item | Observed |
|---|---|
| container state and health | |
| `GET /lab/persistence` | |
| transactional failure: HTTP, balances, reconciliation | |
| non-transactional failure: HTTP, balances, total, reconciliation state | |
| concurrent run: committed / insufficient / try_again, `mongoTransient`, `exhausted`, `elapsed_ms` | |
| `scenario_result` and assertions (or SKIPPED) | |

## 14. Running order, time budget and dependencies

Dependencies between scenarios: none by data (each resets the fixture), but all share the single application port and the single database, so they run one at a time. The dependent scenarios need the right instance already running; the self-restarting ones do not care what is running and leave the default mode behind.

Recommended order for a first run on the Mac (cheapest first; this is also the order in [17-VERIFICATION.md](17-VERIFICATION.md) section 5):

| Order | Scenario | Instance needed before | Instance after | Time (ESTIMATE) |
|---|---|---|---|---|
| 1 | S03-01 | `bash scripts/start.sh` | unchanged (default) | about 10 s |
| 2 | S03-02 | default (already running) | unchanged | about 20 s |
| 3 | S03-04 | default (already running) | unchanged | about 15 s |
| 4 | S03-05 | `bash scripts/stop.sh`, then `bash scripts/start.sh --lab` | lab | about 10 s |
| 5 | S03-08 | lab, jdbc (already running) | lab | about 15 s |
| 6 | S03-09 | lab (already running) | lab | about 20 s |
| 7 | S03-07 | lab (already running) | lab | 1-3 min |
| 8 | S03-03 | any (restarts itself) | default | 2-4 min |
| 9 | S03-06 | any (restarts itself twice) | default | 2-4 min |
| 10 | S03-10 | any (restarts itself twice) | default | 2-4 min |
| 11 | S03-11 | any (restarts itself twice) | default | 3-6 min |
| 12 | S03-12 | `bash scripts/db-up.sh --mongo` first, else SKIPPED | default (jdbc) | 2-4 min, or about 1 s skipped |

`bash scripts/run-scenario.sh all` runs them in file order S03-01 .. S03-12 instead: for a default-mode scenario it stops any running instance, runs `bash scripts/start.sh`, waits up to 90 s for health, runs the scenario and stops the instance; for a lab scenario the same with `--lab`; for a self-restarting scenario it just runs it; after every scenario it runs `stop.sh`.
The database container is started by `start.sh` (through `db-up.sh`) and left running. Total (ESTIMATE): about 14 to 27 minutes of scenario time plus seven application starts of about 20 to 60 seconds each in `all` mode (the first start also builds with Maven).
The summary prints one line per scenario (`PASS`, `FAIL`, `FAIL (precondition not met)`, `FAIL (application did not start)` or `SKIPPED`) and `failed=N skipped=M`; the exit status is non-zero only when `failed` is above 0.

Time budget by cost driver (ESTIMATE): application starts about 20-60 s each (S03-03: 2 starts including the restore, S03-06: 3, S03-10: 3, S03-11: 3, S03-12: 2); S03-06 and S03-10 add a few seconds of deliberate waiting; S03-09 seeds 200000 rows in a few seconds; S03-11 runs six workloads of 100 transfers.
Repeat timing-dependent scenarios (S03-03 part A, S03-06 parts A and C, S03-10 evidence lines) three times and record how often the timing-dependent event occurred: that frequency is itself a result.

Output files: `.run/results/S03-NN-<timestamp>.txt` (the scenario), `.run/results/last-S03-NN.txt` (the capture of `run-scenario.sh`), `.run/results/s0306-*` and `s0310-*` (the background `curl` results of S03-06 and S03-10). Contents contain account ids, amounts and idempotency keys, not secrets; delete with `bash scripts/reset.sh --yes`.
