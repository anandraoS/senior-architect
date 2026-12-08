# 20 - Incidents and RCA

Status: GENERATED / NOT EXECUTED. The runbooks below were written from the code, the scripts and the scenarios; none was exercised on a running system, and the postmortems are FICTIONAL teaching narratives, not records of real events (all names, times and numbers in them are invented and labelled ILLUSTRATIVE).
Predicted symptoms are PREDICTIONS. Metric names marked UNVERIFIED depend on Spring Boot 4 / Micrometer behaviour. Commands that depend on macOS, Docker Desktop, PostgreSQL, MongoDB or Boot 4 are marked "verify on the Mac". Defects are cited as "17 section 8 item N". Everything about MongoDB (RB-08, RB-09, PM-08, PM-09) is UNVERIFIED: the variant was never run.

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the scripted forms of the incidents), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset), [10-TESTING.md](10-TESTING.md), [17-VERIFICATION.md](17-VERIFICATION.md), [15-LEADERSHIP.md](15-LEADERSHIP.md),
[19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [04-CONCEPTS.md](04-CONCEPTS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (graceful degradation priorities). The working directory for every command is `week-03`.
Money is simulated INR in minor units (1000000 = INR 10,000.00); the fixture total is 2000000.

## 1. Observability inventory (what a responder actually has)

| Source | How to read it | What it tells you | Limits |
|---|---|---|---|
| HTTP status and body | `curl -sS -i URL`; the body is `{"status":..,"error":"code","message":".."}` | the error CODE separates causes: `insufficient_funds` (422), `idempotency_key_reused` (422), `unknown_account` (404), `try_again` (503 + `Retry-After: 1`), `db_busy` (503 + `Retry-After: 1`), `deadline_exceeded` (504), `injected_failure` (500, lab), `unsupported_option` (400), `invalid_request` (400), `admin_disabled` (503), `unauthorized` (401), `internal_error` (500), `not_found` (404); the lab isolation probe adds `probe_needs_pool` (400) and `probe_failed` (500) (17 section 8 item 83) | `db_busy` is returned both for pool exhaustion and for a database or MongoDB that is down; a lock failure that escapes the retry loop is also `db_busy` (17 section 8 item 50) |
| `Retry-After: 1` | on 503 `try_again` and 503 `db_busy` | the server expects a retry to be safe (with the SAME Idempotency-Key) | clients must back off with jitter |
| `X-Request-Id` | echoed in every response (a valid client id of `[A-Za-z0-9_-]{1,64}`, else a UUID) | correlate a client report with one request | the id appears only in the log lines that include it (retry exhaustion and unexpected errors); there is no log pattern (backlog B-09) |
| application log | `.run/logs/pocketbank.log` | the warning lines listed below | JUL routed by Boot; format UNVERIFIED |
| `GET /admin/stats` (token) | `persistence`, `pool` (`active`, `idle`, `pending`, `total`, `max`), `transfers` (the 12 counters: `attempts`, `committed`, `replayed`, `retries`, `insufficientFunds`, `serializationFailures`, `deadlocks`, `versionConflicts`, `lockTimeouts`, `mongoTransient`, `exhausted`, `injectedFailures`) | the first dashboard in a lab: where requests wait and which failure kinds occur | in-process, reset on restart and by `POST /admin/stats/reset`; one instance only |
| `GET /audit/reconciliation` | `ok`, `totalOk`, `totalBalanceMinor`, `totalOpeningMinor`, `ledgerEntries`, `unpairedTransfers`, per-account `balanceMinor`, `expectedMinor`, `creditsMinor`, `debitsMinor`, `ok` | INV-TOTAL, INV-LEDGER, INV-PAIRED in one call | blind spots: a ledger line on the wrong account, a wrong `balance_after_minor`, a changed `opening_minor` (17 section 8 item 69); queries section below close them |
| `GET /actuator/health`, `/actuator/metrics` | `bash scripts/health.sh`; `curl http://127.0.0.1:20301/actuator/metrics` | liveness; JVM, Hikari (`hikaricp.connections.*`, UNVERIFIED), `http.server.requests` | health shows no details by design |
| `bash scripts/db.sh invariants` | `inv_total_ok`, `inv_ledger_ok`, `inv_paired_ok`, `inv_nonneg_ok` and a non-zero exit status on a failure | the four invariants computed in SQL, per schema | PostgreSQL adapters only |
| `bash scripts/db.sh activity`, `locks`, `plan` | sessions (`state`, wait event, running time), `waiting_sessions`, `blocking_pids`, `pg_locks` joined to sessions, `EXPLAIN (ANALYZE, BUFFERS)` | what PostgreSQL is doing; who blocks whom; plans | sampled; the two commands define `waiting_sessions` differently (17 section 8 item 76); reading other sessions' SQL needs `pg_monitor` |
| PostgreSQL log | `docker logs --tail 200 pocketbank-w03-db` | `log_lock_waits` lines (waits longer than `deadlock_timeout` 500 ms), `deadlock detected` reports, connection errors | no slow-statement log and no `pg_stat_statements` (17 section 8 items 54 and 68); the init script keeps the role password out of it |
| MongoDB (UNVERIFIED) | `bash scripts/db.sh mongo -- 'printjson(rs.status())'`; `docker logs --tail 200 pocketbank-w03-mongo` | replica-set member states, elections, auth failures | the JavaScript text is visible on the container command line: never put a secret in it |
| container | `docker stats --no-stream pocketbank-w03-db`, `docker inspect --format '{{.State.OOMKilled}}' pocketbank-w03-db` | memory against the 512 MiB limit, OOM kill | Docker Desktop VM in between |
| thread dump | `bash scripts/thread-dump.sh` (`blocked_threads`, `runnable_threads`, `waiting_threads`) | request threads parked in socket reads while waiting for PostgreSQL | a row-lock wait is a socket read, not a monitor wait |
| JFR | `bash scripts/jfr.sh dump|summary FILE` | allocation, GC, CPU, socket reads | `jfr.sh locks` sees JVM monitors only, never row locks (17 section 8 item 77); a recording may contain secrets (17 section 8 item 75; [12-SECURITY.md](12-SECURITY.md) heading "8. Sensitive artefacts") |
| load tool output | `bash scripts/load.sh`, `TransferClient` key=value lines | status mix, percentiles, `committed`, `try_again`, `db_busy`, `total_ok` | timeouts are censored samples (17 section 8 item 64) |
| traces | none | n/a | later weeks |

Log lines the application writes (JUL, warning level unless noted): `request <id>: retry attempts exhausted, kind=<DEADLOCK|SERIALIZATION|LOCK_TIMEOUT|VERSION_CONFLICT|MONGO_TRANSIENT>` (503 `try_again`), `database connection unavailable: <ExceptionClass>` (503 `db_busy`), `mongodb unavailable: MongoUnavailableException` (503 `db_busy`),
`statement or transaction timed out: <ExceptionClass>` and `statement cancelled (57014)` (504), `lock failure, caller may retry: <ExceptionClass>` and `retryable database failure outside the retry loop: <KIND>` (503 `db_busy`), `database connection failure` (503 `db_busy`), `unexpected data-access error, request <id>` and `unexpected error, request <id>` (severe, with a stack trace; 500 `internal_error`).

Useful diagnostic SQL (all read-only; run through `bash scripts/db.sh psql -- -c "..."`; the schema is `pocketbank`):

```sql
-- sessions by state (idle in transaction for long = a leak or a stuck client)
select state, count(*) from pg_stat_activity where datname = 'pocketbank' group by 1 order by 2 desc;
-- longest running statements
select pid, now() - query_start as age, state, wait_event_type, wait_event, left(query, 60) as q
  from pg_stat_activity where datname = 'pocketbank' and state <> 'idle' order by age desc limit 10;
-- who blocks whom
select pid, pg_blocking_pids(pid) as blockers, wait_event_type, wait_event, left(query, 60) as q
  from pg_stat_activity where datname = 'pocketbank' and cardinality(pg_blocking_pids(pid)) > 0;
-- deadlocks seen by the database since statistics reset
select deadlocks from pg_stat_database where datname = 'pocketbank';
-- headroom against max_connections
select count(*) as sessions, current_setting('max_connections') as max from pg_stat_activity;
-- INV-LEDGER per account: balance against opening + credits - debits (every row should have balance = expected)
select a.id, a.balance_minor, a.opening_minor
         + coalesce(sum(case when l.direction = 'CREDIT' then l.amount_minor else -l.amount_minor end), 0) as expected
  from accounts a left join ledger_entries l on l.account_id = a.id group by a.id, a.balance_minor, a.opening_minor order by a.id;
-- INV-PAIRED: transfers that do not have exactly two ledger entries (expected: no rows)
select t.id, count(l.id) as entries from transfers t left join ledger_entries l on l.transfer_id = t.id group by t.id having count(l.id) <> 2;
-- the blind spots of /audit/reconciliation (17 section 8 item 69): a ledger line on the wrong account, direction or amount (expected: no rows)
select l.id, l.account_id, l.direction, l.amount_minor, t.from_account, t.to_account, t.amount_minor as transfer_amount
  from ledger_entries l join transfers t on t.id = l.transfer_id
 where (l.direction = 'DEBIT' and l.account_id <> t.from_account) or (l.direction = 'CREDIT' and l.account_id <> t.to_account)
    or l.amount_minor <> t.amount_minor;
-- balance_after_minor against the running total of each account (PREDICTED to match for the CORRECT strategies, whose row locks fix the order; not for the unsafe baseline)
select l.id, l.account_id, l.balance_after_minor,
       a.opening_minor + sum(case when l.direction = 'CREDIT' then l.amount_minor else -l.amount_minor end)
                         over (partition by l.account_id order by l.id) as expected_after
  from ledger_entries l join accounts a on a.id = l.account_id order by l.id;
-- idempotency keys used more than once (impossible: the UNIQUE constraint; expected: no rows)
select idempotency_key, count(*) from transfers group by 1 having count(*) > 1;
```

## 2. Universal triage

First five minutes, in this order (each step is one command):

```bash
# working directory: week-03
bash scripts/health.sh                                   # 1. is the app up, is the database container running?
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20301/admin/stats   # 2. pool and the 12 counters (token via stdin, never on a command line)
curl -sS http://127.0.0.1:20301/audit/reconciliation     # 3. are the books right?
bash scripts/db.sh activity                              # 4. what PostgreSQL runs and how many app sessions exist
tail -n 100 .run/logs/pocketbank.log                     # 5. the warning lines of section 1
```

```mermaid
flowchart TD
    S["Symptom reported by a client or an alert"] --> H{"health.sh: health=UP?"}
    H -- "no" --> R11["RB-11 start-up and environment"]
    H -- "yes" --> I{"reconciliation ok? db.sh invariants all true?"}
    I -- "no" --> R7["RB-07 reconciliation mismatch (stop writes first; RB-01 if a lost update)"]
    I -- "yes" --> C{"dominant client status or error code"}
    C -- "503 try_again" --> T{"which counter rises: deadlocks, versionConflicts, lockTimeouts, serializationFailures, mongoTransient?"}
    T -- "deadlocks" --> R2["RB-02 deadlock storm"]
    T -- "versionConflicts or retries on one account" --> R5["RB-05 retry storm on a hot account"]
    T -- "lockTimeouts" --> R3["RB-03 long transaction holding locks"]
    T -- "mongoTransient (UNVERIFIED)" --> R9["RB-09 replica-set election, RB-05"]
    C -- "503 db_busy" --> D{"pool.pending above 0 and pool.active equals pool.max?"}
    D -- "yes, sessions waiting on locks" --> R3
    D -- "yes, sessions running slow statements" --> R4["RB-04 pool exhaustion"]
    D -- "no, log says connection unavailable and a container is down" --> R11
    D -- "no, log says mongodb unavailable (UNVERIFIED)" --> R9
    C -- "504 deadline_exceeded" --> R10["RB-10 slow statement and timeouts"]
    C -- "customer says charged twice, odd replays or 422 idempotency_key_reused" --> R6["RB-06 duplicate transfer after a timeout"]
    C -- "debit without credit after a lab failure on Mongo (UNVERIFIED)" --> R8["RB-08 Mongo partial failure"]
    C -- "401, admin_disabled, lab endpoints where they should not be" --> R12["RB-12 admin and lab misuse"]
```

Rules: (1) protect the invariant before the experience: if the reconciliation or `db.sh invariants` fails, stop writing (stop the app) before diagnosing; (2) do not restart first: a restart clears the counters, the pool state and the evidence; capture `/admin/stats`, `db.sh activity`, `db.sh locks`, the PostgreSQL log and a thread dump, then restart if needed;
(3) change one thing at a time; (4) record the timeline (section 7) as you go; (5) never paste a token, password, keyfile or JFR into a ticket; (6) the ledger is immutable: never "fix" a wrong balance with UPDATE or DELETE; corrections are new, explained entries (in this lab: `bash scripts/seed.sh` resets everything).

## 3. Runbooks

Format: signals, triage, decision table, mitigation, recovery, permanent fix. Scenario ids tell where the situation is reproduced safely.

### RB-01 Lost update: money created or destroyed (S03-03; `UnsafeAndIsolationTest` 1 to 4)

- Signals: reconciliation `ok:false`; `totalOk:false` (the sum of balances differs from the sum of opening balances) or an account `ok:false` with `balanceMinor` different from `expectedMinor`; `db.sh invariants` `inv_total_ok=false` or `inv_ledger_ok=false`. A lost update does not make a balance negative (the CHECK stays silent because every written value is legal): it makes the ledger and the balance disagree.
- Triage: the INV-LEDGER query of section 1; which strategy ran (the effective-value line printed by `start.sh`, `.run/mode`, `GET /lab/persistence` in lab mode); the request that was accepted (`POST /lab/transfers` with `"strategy":"UNSAFE_READ_MODIFY_WRITE"`); whether the application was changed to read the balance, compute in Java and write an absolute value.
- Decision: `balanceMinor` ABOVE `expectedMinor` on the source: a debit was lost (two transfers read the same balance, the later write overwrote the earlier); BELOW on the target: a credit was lost; the total off but every account consistent: an opening balance or a ledger line was changed by hand (blind spots of item 69: run the section 1 queries);
  only `totalOk` fine but both accounts `ok:false`: money moved between balances without ledger entries (`ReconciliationTest` 4).
- Mitigate: stop writing (`bash scripts/stop.sh`); copy the evidence (the three tables of the affected accounts, the reconciliation body); do NOT edit the ledger; decide per transfer whether to honour it and record compensating entries.
- Recover (lab): `bash scripts/seed.sh` resets the fixture; verify `inv_*_ok=true`.
- Fix: the funds check and the debit are ONE conditional `UPDATE accounts SET balance_minor = balance_minor - :amount ... WHERE id = :from AND balance_minor >= :amount` (ADR-005); or row locks held across read and write (PESSIMISTIC); or REPEATABLE READ or SERIALIZABLE with retry (S03-03 shows 40001 and a consistent end state); keep the flawed strategy impossible without lab mode (`SecureDefaultsTest` 3, 4, 5, 9); a periodic reconciliation job and alert.

### RB-02 Deadlock storm (S03-06; `DeadlockAndRetryTest` 1 to 5, `RetryExhaustionTest` 1)

- Signals: latency of affected transfers jumps by about `deadlock_timeout` (500 ms in Compose, 1 s by default) per victim; `deadlocks` and `retries` rising in `/admin/stats`; PostgreSQL log `deadlock detected` and `pg_stat_database.deadlocks` rising; 503 `try_again` with `Retry-After: 1` and the log line `retry attempts exhausted, kind=DEADLOCK` when a request used all 5 attempts.
- Triage: `/admin/stats` counters; the PostgreSQL log (`docker logs --tail 200 pocketbank-w03-db`: which two statements and rows); the lock order in force (`start.sh` printed `lock_order=`, or `.run/mode`); the traffic shape (opposite directions between the same accounts: `TransferClient --mode opposite`).
- Cause (PREDICTED from the code): lock order REQUEST (lab only): each transfer locks its SOURCE first, so A to B and B to A take the two rows in opposite orders and wait for each other; PostgreSQL aborts one side after `deadlock_timeout` (SQLSTATE 40P01), the service maps it to a retryable kind and retries with full-jitter backoff (ceilings 10, 20, 40, 80 ms). The same cycle appears if any code path locks account rows in a different order than the id order (a new endpoint, a batch job).
  Not a deadlock but a related finding: with lock order ID and a transfer whose source id is larger than its target id, the credit runs before the guarded debit, so a transfer that is later refused for insufficient funds has already held both row locks (17 section 8 item 67): longer holds, no cycle.
- Mitigate: restart with the default lock order (`bash scripts/stop.sh && bash scripts/start.sh`; the lab flag is not needed); lower client concurrency; clients retry 503 with the SAME key. Do not raise `--max-attempts` as the fix: it multiplies the waiting and the load.
- Recover: `deadlocks` stops rising; a pair of opposite transfers commits with `attempts` 1.
- Fix: ONE global lock order (smallest id first; `PESSIMISTIC` takes both rows in one ordered `SELECT ... FOR UPDATE`); never default to REQUEST outside lab mode (`SecureDefaultsTest` 4); a test that fails when a code path locks in another order (`DeadlockAndRetryTest` 4, 5 are the pattern); alert on `deadlocks` above 0 when the order is ID (section 5). Keep the 503 mapping: a retried deadlock is harmless but still a signal.

### RB-03 Long transaction holding row locks (S03-10 part A)

- Signals: transfers on SOME accounts are slow or fail while others are fast; `bash scripts/db.sh locks` shows `waiting_sessions` of 1 or more and `blocking_pids=<pid list>`; `log_lock_waits` lines in the PostgreSQL log (`process N still waiting for ShareLock on transaction M after 500 ms`); sessions `idle in transaction` with a growing age; `lockTimeouts` rising after 3 s waits; 503 `try_again` (retry budget exhausted) and, when the pool fills with waiters, 503 `db_busy` (RB-04); 504 when a statement passes 5 s.
- Triage: the blocking query of section 1 and `db.sh locks`; the state of the blocker (`active` running a slow statement, `idle in transaction` waiting for its client, or a lab transfer with a `gapMs`); the age of the blocker's transaction; which accounts (and therefore which rows).
- Decision table:

| Evidence | Cause | Next step |
|---|---|---|
| blocker `idle in transaction`, age growing | the application or a manual `psql` session opened a transaction and did not commit | find the code path or the session; terminate it after capturing the query text |
| blocker `active`, one slow statement | slow SQL inside the transaction (RB-10) | fix the statement; shorten the transaction |
| blocker is a lab transfer with `gapMs` (up to 2000 ms) | lab hold (S03-10, 17 section 8 item 74) | wait for it or restart without `--lab` |
| many waiters behind one blocker, pool full | the lock queue is eating the pool | RB-04 |

- Cause of the double timeout (PREDICTED): a waiter gives up after `lock_timeout` 3 s with SQLSTATE 55P03; the service retries (counted in `lockTimeouts`), up to 5 attempts, so one request can wait well over 10 s before it answers `try_again`; a client with a shorter timeout will have given up and may retry, which is safe only with the same key (RB-06).
- Mitigate: capture `db.sh locks` and the blocker's query; terminate the blocker (`bash scripts/db.sh psql -- -c "select pg_terminate_backend(<pid>)"`, same role only; its transaction rolls back and the caller gets an error); stop non-essential traffic.
- Recover: `waiting_sessions=0`, `pool.pending=0`, one normal transfer answers 201, `inv_*_ok=true`.
- Fix: keep transactions short and inside the database only (no HTTP call, no sleep, no user think-time between statements); `idle_in_transaction_session_timeout` as a backstop (not set here); keep `lock_timeout`; keep the lab gap out of shared environments.

### RB-04 Pool exhaustion: `db_busy` (S03-10 part B; `RetryExhaustionTest` is not it)

- Signals: 503 `db_busy` after about 1 s (Hikari `connection-timeout` 1000 ms), `pool.pending > 0`, `pool.active == pool.max` (10 by default, 3 in the scenario), rising p95; the log line `database connection unavailable: CannotGetJdbcConnectionException` (class name UNVERIFIED on Boot 4).
- Triage: `/admin/stats` (pool); `bash scripts/db.sh activity` (sessions `active` on a slow statement, `idle in transaction`, or waiting on a lock); `docker ps` (is the container up); the headroom query of section 1.
- Decision table:

| Evidence | Cause | Next step |
|---|---|---|
| sessions equal `pool.max`, state `active`, one slow query | slow SQL holding connections | RB-10; shorten the statement |
| sessions equal `pool.max`, waiting on locks (`waiting_sessions` high) | lock queue (hot account, long transaction) | RB-03 or RB-05; a bigger pool will not help |
| sessions equal `pool.max`, `idle in transaction` | a leak or a stuck transaction; the pool does not recover by itself | find the code path |
| `pool.max` small and a healthy database | pool too small for the offered load | arithmetic N / W ([11-PERFORMANCE.md](11-PERFORMANCE.md) heading "4. Little's Law and related laws"); raise N only with head-room |
| `pool.total` 0 or low, log says connection unavailable, container down | the database is down (shown as `db_busy`) | RB-11 |
| `pg_stat_activity` shows 90 or more sessions | connection budget exceeded (tests, a second instance, scripts) | stop the extra pools |

- Mitigate: stop non-essential load; reduce client concurrency; never raise `connection-timeout` to "fix" it (it lengthens queues and wastes work); `pg_terminate_backend` for a runaway session after capturing evidence. Week 03 has no admission lanes (Week 02 did): the 1 s timeout is the only shedding, so `db_busy` is the first and only symptom.
- Recover: holders finish or are terminated; `pool.active` returns to 0; verify with one transfer (201) and the reconciliation.
- Fix: shorter transactions, indexes, per-role `statement_timeout` and `lock_timeout`, a pool sized from the database and the arithmetic, an alert on `pool.pending`. S03-02 used to be able to show `db_busy` as an `other` answer on a cold machine and fail its tally (17 section 8 item 79, FIXED by reading: it now sends 10 requests at a time, the pool size).

### RB-05 Retry storm and lock queue on a hot account (S03-07; `DeadlockAndRetryTest` 6, `TransferContractTest` 36)

- Signals: `retries` far above `committed`, `versionConflicts` and `exhausted` rising (OPTIMISTIC), 503 `try_again`, `attempts_max` 5 in the client output, CPU busy with little progress; or, with CONDITIONAL_UPDATE and PESSIMISTIC, latency growing with concurrency and no retries (a lock queue on the row), then `db_busy`.
- Triage: the strategy in force; the hottest account: `bash scripts/db.sh psql -- -c "select to_account, count(*) from transfers where created_at > now() - interval '1 minute' group by 1 order by 2 desc limit 5"`; `db.sh locks`; the counters.
- Decision: OPTIMISTIC on a hot row: each commit invalidates every other reader (a retry storm: with k writers in lockstep and 5 attempts, about k + (k-1) + ... attempts for 5 commits, [11-PERFORMANCE.md](11-PERFORMANCE.md) heading "4. Little's Law and related laws"); CONDITIONAL_UPDATE or PESSIMISTIC: no storm but a ceiling of at most 1 / lock hold time on that row (125 to 333 per second under the labelled ASSUMPTION), so more concurrency only lengthens the queue.
- Mitigate: switch the default to CONDITIONAL_UPDATE (restart with `--strategy CONDITIONAL_UPDATE`); lower client concurrency; keep `max-attempts` at its default; clients retry with the same key and jitter.
- Fix (design text, brief section 8): remove the hot row: (a) split the balance into N sub-accounts and route by a key (reads sum them; reconciliation must sum them too); (b) ledger-only append with an ASYNCHRONOUS balance projection (the hot path inserts a ledger line without locking the balance; a projector updates balances in batches; the funds check then needs a reserved or approximate balance and an overdraft policy);
  (c) batch credits to the merchant account (one UPDATE per interval). Each trades immediate exactness for throughput; the ceiling formula tells how much each buys.

### RB-06 Duplicate transfer after a timeout (S03-01, S03-02; `TransferContractTest` 5, 6, 26, 27)

- Signals: a customer reports "charged twice"; two transfers with the same accounts and amount close together; `replayed` rising (clients re-sending keys); unexpected 422 `idempotency_key_reused`.
- Triage: `select from_account, to_account, amount_minor, idempotency_key, created_at from transfers order by created_at desc limit 20` (through `db.sh psql`); the duplicate-key query of section 1 (expected: no rows); the ledger entries of both transfers.
- Decision: two rows with DIFFERENT keys: the client generated a NEW key on its retry, so the server correctly executed two requests (a client contract bug, as in Week 02's near miss); two rows with the SAME key: impossible (`transfers_idempotency_key_key`), a regression of the constraint (`SchemaConstraintsTest` 6); a replay (200, `replayed:true`): the first attempt had committed, the retry was safe; 422: the same key was reused for another request.
  Why timeouts cause this: the service can still be working when the client gives up (worst case about 25 s plus connection waits, [11-PERFORMANCE.md](11-PERFORMANCE.md)), and a request that timed out client-side may still have committed.
- Mitigate: for a true duplicate (different keys) record a compensating transfer back (a new ledger pair; never delete); communicate the client contract: one key per user intent, reused on every retry.
- Fix: client SDK guidance (stable key per intent; a timeout longer than the server's worst case, or reconcile before retrying); production: store a request hash, scope keys per authenticated principal, expire stored keys (17 section 8 item 18).

### RB-07 Reconciliation mismatch (S03-03; `ReconciliationTest` 3, 4, 5, 6)

- Signals: `/audit/reconciliation` `ok:false`; `totalOk:false`; an account `ok:false`; `unpairedTransfers` above 0; `db.sh invariants` failing.
- Triage by field: (1) `unpairedTransfers > 0`: a transfer without exactly two ledger entries (INV-PAIRED; a failed partial write, a manual insert; PostgreSQL transactions make it impossible from the application, so suspect hand-written SQL or the Mongo non-transactional lab mode); (2) `totalOk:false` with every account `ok:true`: an opening balance was changed; (3) one account `ok:false`: its balance was altered or one of its ledger lines is missing or doubled
  (the lost update of RB-01 looks exactly like this); (4) both accounts of a pair `ok:false` with `totalOk:true`: money moved between balances without a ledger entry (`ReconciliationTest` 4); (5) everything `ok:true` but a customer disagrees: use the blind-spot queries of section 1 (wrong account, wrong amount, wrong `balance_after_minor`).
- Decision: compare `balanceMinor` with `expectedMinor` per account (`creditsMinor`, `debitsMinor`); list the ledger lines of the account; find the first line whose `balance_after_minor` breaks the running total (section 1 window query); check the PostgreSQL log and the application log around that transfer id.
- Mitigate: stop writes; preserve a copy of the three tables; do not UPDATE or DELETE ledger rows (the trigger raises P0001; the schema owner could bypass it: [12-SECURITY.md](12-SECURITY.md) AC-09, 17 section 8 item 11); a correction is a new transfer or adjustment with an explanation.
- Fix: find the code or procedure that wrote around the invariant; add the missing assertion; run the reconciliation continuously and alert on `ok:false`; extend the audit to check ledger lines against their transfers ([12-SECURITY.md](12-SECURITY.md) D-8).

### RB-08 MongoDB partial failure (UNVERIFIED; S03-12; `MongoTransferContractTest` 1)

- Signals: after a failed lab request with `"transactional":false` and `"failAt":"AFTER_DEBIT"` the source balance is lower and the target unchanged; `totalOk:false` in the reconciliation of the Mongo variant; 500 `injected_failure`; a replay of that key later answers 503 `try_again` (17 section 8 item 53).
- Triage: `bash scripts/db.sh mongo -- 'printjson(db.accounts.find().toArray())'` and the same for `transfers` and `ledger_entries`; the request that caused it (lab only: the production endpoint cannot ask for `transactional:false`).
- Decision: the lab flag was used on purpose (the documented demonstration: without a session the debit is not rolled back, only the audit notices); OR a transaction was not used for a real path (a code regression); OR a transaction commit result was UNKNOWN (`UnknownTransactionCommitResult`): the engine retries it as MONGO_TRANSIENT and the unique idempotency key turns the repeat into a replay.
- Mitigate: stop writes; reseed the lab (`bash scripts/seed.sh`); in a real system restore the missing credit through an explained compensating entry.
- Fix: every money-moving write in ONE multi-document transaction (`ClientSession`, snapshot read concern, majority write concern); no non-transactional path outside the lab; the unique key on the idempotency key; the reconciliation as the safety net. Note the comparison is about transaction scope and modelling cost, not about MongoDB lacking transactions: it has them on a replica set.

### RB-09 Replica-set election or primary unavailable (UNVERIFIED; S03-12)

- Signals: 503 `db_busy` within about 3 s (the driver's server-selection timeout, `MongoConfig`) with the log line `mongodb unavailable: MongoUnavailableException`; `mongoTransient` rising and 503 `try_again` (transient transaction error labels or an unknown commit result, retried up to 5 times with at most 150 ms of backoff in total); the container health check `unhealthy` (`init-replset.sh` prints PRIMARY only on the primary).
- Triage: `docker ps --filter name=pocketbank-w03-mongo`; `docker logs --tail 200 pocketbank-w03-mongo` (election and state-change lines; no secrets); `bash scripts/db.sh mongo -- 'printjson(rs.status().members.map(function (m) { return {name: m.name, state: m.stateStr}; }))'`.
- Decision: in the single-node lab set an election only follows a restart of the container: the node is briefly not primary, then elects itself (seconds, UNVERIFIED); during that window server selection fails (503 `db_busy`) and in-flight transactions abort with transient labels. In a real multi-node set a failover typically takes seconds, which is LONGER than the whole retry budget (at most 150 ms of backoff), so requests end as 503 `try_again`, which is the correct, retryable answer.
- Mitigate: wait for PRIMARY (the health check turns healthy); clients retry with the SAME key; do not restart the application (the driver rediscovers).
- Fix: for a real replica set use a seed list of members (NOT `directConnection=true`, which pins the driver to one host and would not follow a new primary), `retryWrites`, majority write concern (already used), and a retry budget that is sized against the election time or a circuit breaker; run an election drill; keep reconciliation as the audit.

### RB-10 Slow statement, unindexed query and timeouts: 504 (S03-09, S03-10)

- Signals: reads such as the account statement or the plan-lab statement get slower as data grows; `db.sh activity` shows one statement running long; 504 `deadline_exceeded` after 5 s with the log lines `statement cancelled (57014)` or `statement or transaction timed out: <class>`; connections held longer (RB-04).
- Triage: `bash scripts/db.sh plan` (after `bash scripts/seed-plan-lab.sh`) shows a `Seq Scan` for the unindexed table and an index access for the indexed one (planner choice UNVERIFIED); `EXPLAIN (ANALYZE, BUFFERS)` of the slow statement through `db.sh psql`; row counts; whether the statement uses `ledger_entries_account (account_id, id DESC)`.
- Decision: sequential scan on a large table: missing index; a 504 on a transfer: a lock wait that exceeded `statement_timeout` 5 s rather than `lock_timeout` 3 s is unlikely (the lock timeout fires first); a 504 on a read: the statement itself is slow; a 504 never retries (it is not retryable by design).
- Mitigate: kill the runaway session (`pg_terminate_backend`, same role) after capturing the plan; add the index (`CREATE INDEX CONCURRENTLY` in production); cap `limit` (the API accepts 1..200).
- Fix: index, rewrite, paginate, per-role timeouts; keep `statement_timeout` as a backstop.

### RB-11 Start-up and environment failures (found by reading; scenarios S03-03, S03-06, S03-10, S03-11 and S03-12 restart the application themselves)

| Symptom | Likely cause | Check and fix |
|---|---|---|
| `db-up.sh` fails or the container is `unhealthy` | the init script failed on a non-empty volume, or Docker Desktop has too little memory (check C-18) | `docker logs pocketbank-w03-db`; `bash scripts/reset.sh --yes`, then `bash scripts/db-up.sh` |
| "application role could not log in" | `.run/db-app-password` does not match the volume (the volume survived, `.run` was deleted) | `bash scripts/reset.sh --yes` removes both |
| start fails with "port in use" | 20301, 20302 or 20303 owned by another program | `lsof -nP -iTCP:20301 -sTCP:LISTEN`; stop it or use `--port` |
| `require_java21` stops | `java` is not 21 | put JDK 21 first on `PATH` for this shell only |
| Maven cannot resolve Boot 4.0.0 or an artifact | the version or a starter name differs (check C-01) | read the first error, adjust `pom.xml` |
| application starts then exits | an `IllegalStateException` from `EngineConfig`: unsafe strategy or lock order REQUEST without lab mode, invalid `pocketbank.persistence`, `pocketbank.retry.max-attempts` outside 1..20 (while `start.sh` accepts up to 50, 17 section 8 item 72), bad fixture values | the first log line; fix the flag or property |
| `start.sh` refuses a flag | `--strategy UNSAFE_READ_MODIFY_WRITE` or `--lock-order REQUEST` without `--lab`; a range check | the message names the rule |
| the isolation probe answers 400 `probe_needs_pool` | the pool is smaller than 3 (`--pool 1` or `2`; the application itself starts normally) | restart with a pool of 3 or more |
| the first request after a brand-new volume answers 404 `unknown_account` | the health check can be UP before the fixture seeding listener ran (17 section 8 item 82, UNVERIFIED ordering) | repeat the request, or `bash scripts/seed.sh` |
| scenarios use an unexpected pool size or retry limit | `.env` or the environment leaked a value | `start.sh` prints effective values and ignored variable NAMES; delete `.env` |
| tests fail loudly "database not reachable" | the Compose database is down or `PB_DB_PASSWORD` is missing | `bash scripts/test.sh` (it starts the database) |
| everything `db_busy` right after start | the pool could not connect (`initialization-fail-timeout` 10 s) | check the container, the password, the schema owner (check C-03) |
| Mongo variant will not start (UNVERIFIED) | image, keyfile mode, replica-set initiation (checks C-13, C-14) | `docker logs pocketbank-w03-mongo`; `bash scripts/db-up.sh --mongo` waits for PRIMARY |

### RB-12 Admin and lab misuse ([12-SECURITY.md](12-SECURITY.md) heading "5. Abuse cases and checklist", AC-13 to AC-17)

- Signals: 401 on admin calls from scripts, 503 `admin_disabled`, `/lab/*` answering 200 where it should be 404, an unexplained fixture reset (the ledger is empty), an instance started with `--lab` that nobody remembers, isolation-probe transfers in the ledger (17 section 8 item 63).
- Triage: `.run/mode` (flags of the running instance); `bash scripts/health.sh`; the admin log lines; `lsof -nP -iTCP:20301 -sTCP:LISTEN` (loopback only); `GET /lab/persistence` (200 means lab mode).
- Decision: 503 `admin_disabled` right after a start means the token did not bind (check C-19) or a manual start without the token; 401 means a stale `.run/admin-token` after a restart; a lab endpoint reachable means `--lab` (intended in scenarios, never in a shared environment); an empty ledger means the fixture reset ran (token plus `confirm=RESET-POCKETBANK`).
- Mitigate: `bash scripts/stop.sh`, restart without `--lab`; verify with the 404 check of [12-SECURITY.md](12-SECURITY.md) heading "13. How to verify the security claims on the Mac".
- Fix: keep lab mode out of any shared or long-running environment; rotate the token by restarting (a new token each start); the database passwords live until `bash scripts/reset.sh --yes` (17 section 8 item 73).

## 4. Mitigation catalogue (what each lever does and costs)

| Lever | Effect | Cost or risk | When |
|---|---|---|---|
| reduce client concurrency or shed at the edge | fewer waiting requests, shorter queues, fewer retries | lost or delayed traffic | pool or lock saturation (RB-03, RB-04, RB-05) |
| restart with lock order ID (default) | removes lock cycles | none in correctness; loses the lab experiment | RB-02 |
| restart with `--strategy CONDITIONAL_UPDATE` | removes the optimistic retry storm; the row lock queues instead | a ceiling of 1 / lock hold on a hot row | RB-05 |
| shorten transactions, add an index, fix a query | raises N / W by lowering W | needs a code or schema change | RB-03, RB-04, RB-10 |
| raise the pool (`--pool N`) | raises N | memory and connections; contention can lower throughput; useless for a hot row | the database has head-room and the arithmetic says so |
| lower `connection-timeout` | faster failure, shorter queues | more `db_busy` | queues too long |
| raise `connection-timeout` or `max-attempts` | fewer failures now | longer queues, more wasted work, more load, worse tails | almost never |
| `pg_terminate_backend(pid)` (same role) | ends a runaway or blocking session | the caller gets an error; its transaction rolls back | after capturing evidence |
| per-role `statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout` | backstop for slow, blocked or abandoned transactions | cancels legitimate long work | permanent fix |
| stop writing (`bash scripts/stop.sh`) | freezes the evidence and the damage | unavailability | RB-01, RB-07 |
| compensating transfer (a new ledger pair) | corrects a wrong outcome without touching history | needs a decision and an explanation | RB-06, RB-07 |
| `bash scripts/seed.sh [--accounts N] [--balance MINOR]` | resets the fixture of the running application (token and confirm value) | empties the ledger and transfers of that schema | lab only |
| restart the app | clears counters and the pool | loses evidence; the first requests are cold | last, after capture |
| `bash scripts/reset.sh --yes` | removes containers, volumes and `.run/` | destroys all lab data and secrets | a failed init (RB-11) |

## 5. Illustrative alert rules (not implemented in Week 03)

ILLUSTRATIVE, written in a PromQL-like notation; metric names are UNVERIFIED and no Prometheus exists until a later week. Thresholds are ASSUMPTIONS to be replaced by measured values.

| Alert | Condition (ILLUSTRATIVE) | Severity | Runbook |
|---|---|---|---|
| books do not balance | the reconciliation job reports `ok=false`, or `totalOk=false`, or `unpairedTransfers > 0` | page | RB-01, RB-07 |
| deadlocks under lock order ID | `pg_stat_database.deadlocks` increases, or the `deadlocks` counter above 0 | ticket (page if `exhausted` also rises) | RB-02 |
| retry budget exhausted | `exhausted` counter increases for 5 minutes | ticket | RB-02, RB-05 |
| retry ratio | `retries / committed` above 0.2 for 5 minutes (ASSUMPTION) | ticket | RB-05 |
| lock timeouts | `lockTimeouts` increases | ticket | RB-03 |
| idle in transaction | a session `idle in transaction` for more than 30 s | ticket | RB-03 |
| pool saturation | `hikaricp_connections_pending > 0` for 10 s | ticket, then page | RB-04 |
| `db_busy` rate | 503 `db_busy` above 1 percent of transfers for 5 minutes | page | RB-04 |
| slow statements | 504 `deadline_exceeded` above 0 for 5 minutes | ticket | RB-10 |
| 5xx other than 503 and 504 | `http_server_requests{status="500"}` above 0 for 5 minutes (excluding lab `injected_failure`) | page | RB-01, RB-11 |
| duplicate complaints | ratio of `replayed` to `committed` rising together with support tickets | ticket | RB-06 |
| Mongo transient errors (UNVERIFIED) | `mongoTransient` rate above a threshold, or no member in state PRIMARY | page | RB-09 |
| admin guessing | 401 rate on `/admin/*` above a few per minute | ticket | RB-12 |
| connection budget | `pg_stat_activity` count above 80 percent of the usable connections | ticket | RB-04 |

SLO example (ILLUSTRATIVE, ASSUMPTION): 99.9 percent of transfer requests complete (201, 200 replay or a business refusal 422) in under 500 ms; 503 `try_again` and `db_busy` are counted on a separate availability SLI because they are safe to retry; the books-balance SLI has a target of 100 percent with no error budget (any failure pages). Graceful degradation priorities (reads may be stale or shed; money correctness may not) are in [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

## 6. Fictional blameless postmortems and exercises

All content below is invented for teaching. People are roles, times are invented, numbers are ILLUSTRATIVE. Each maps to a scenario and a runbook. Each ends with an exercise for the learner (answer from the runbook and the linked documents).

### PM-01 "The refactor that read the balance first" (maps to S03-03, RB-01)

- Summary: a refactor replaced the conditional UPDATE with "read the balance, check in Java, write the new balance" for readability. Single-user tests and a staging run with two testers passed. At month end, two payments from the same account overlapped; both committed and one debit vanished.
- Impact (ILLUSTRATIVE): the account held INR 500 more than its ledger said; found by the nightly reconciliation; support handled 12 tickets.
- Timeline (ILLUSTRATIVE): T+0 batch of payments; T+6 h reconciliation reports `ok:false` for one account; T+6 h 10 min on-call stops writes; T+6 h 40 min the INV-LEDGER query shows balance above expected by 50000; T+8 h previous release restored; T+1 day compensating entry recorded.
- Root cause: the check and the write were separate statements and the write was an absolute value (a lost update at READ COMMITTED); the CHECK constraint stayed silent because every written value was legal.
- Contributing factors: no concurrent test in the pull request; the guard that makes the flawed strategy impossible without lab mode did not exist in the refactored copy.
- What went well: the reconciliation caught it within hours; writes were stopped before diagnosis; the ledger was intact, so the loss was provable.
- Actions: restore the atomic statement (ADR-005); add barrier-based concurrency tests to the pipeline (`UnsafeAndIsolationTest` is the pattern); reconcile continuously, not nightly; alert on `inv_ledger_ok`.
- Exercise: (1) Which invariant fails first, INV-TOTAL or INV-LEDGER, and why? (2) Why is the balance not negative? (3) Which isolation levels would have turned the bug into 40001 plus a retry, and what would that cost?

### PM-02 "Two payments, one wait: the deadlock the retry hid" (maps to S03-06, RB-02)

- Summary: a settlement batch moved money between pairs of accounts in both directions. A new code path locked the SOURCE account first. Opposite payments between two accounts formed lock cycles; PostgreSQL aborted one side after 500 ms and the service retried, so every request eventually succeeded and nobody looked.
- Impact (ILLUSTRATIVE): p95 of the batch tripled for a week; a growing `deadlocks` counter that nobody watched; once a request exhausted its attempts and answered 503 `try_again`.
- Root cause: two code paths took the same two rows in different orders (the id order in one, the request order in the other).
- What went well: the retry and the 503 mapping kept the failure harmless; the counter existed.
- Actions: one global lock order; a test that fails on a different order; alert on `deadlocks`; document that a retried failure is still a signal.
- Exercise: (1) Compute the added latency per victim from `deadlock_timeout` and the backoff ceilings. (2) Why does `lockOrderIdNeverDeadlocksForTheSameOppositePair` expect `attempts` 1? (3) Why is raising `max-attempts` the wrong fix?

### PM-03 "The transaction that waited for a person" (maps to S03-10 part A, RB-03)

- Summary: an operator tool opened a database transaction, updated an account row and waited for a confirmation click before committing. For two minutes every transfer touching that account queued behind it; after 3 s each waiter gave up with a lock timeout and was retried.
- Impact (ILLUSTRATIVE): transfers on one account answered 503 `try_again` for 2 minutes; others unaffected; no money lost.
- Timeline (ILLUSTRATIVE): T+0 tool starts; T+30 s alert on `lockTimeouts`; T+2 min `db.sh locks` shows the blocker `idle in transaction`; T+3 min session terminated; T+4 min recovery.
- Root cause: user think-time inside a transaction; no `idle_in_transaction_session_timeout`.
- What went well: `lock_timeout` bounded each wait; `log_lock_waits` named the blocker.
- Actions: never hold a transaction across a human step; `idle_in_transaction_session_timeout`; alert on idle-in-transaction age.
- Exercise: (1) Why did waiters hold pooled connections while they waited? (2) How long can one request wait before `try_again`? (3) What does terminating the blocker do to its transaction?

### PM-04 "Busy, but the CPU was asleep" (maps to S03-10 part B, RB-04)

- Summary: a reporting job held connections in slow lock waits; eight overlapping requests took all three connections of a small pool; the rest answered 503 `db_busy` after one second while the application and database CPU were low.
- Impact (ILLUSTRATIVE): 40 percent of transfers answered `db_busy` for 5 minutes; recovery as soon as the holders finished.
- Root cause: hold time grew from milliseconds to seconds, so the bound N / W collapsed; no per-role timeout for the job; the job shared the pool with payments.
- What went well: error codes separated pool saturation from application errors; `pool.pending` showed the queue.
- Actions: run reports on a separate pool or replica; per-role timeouts; alert on `pool.pending`; keep `connection-timeout` short.
- Exercise: (1) With pool 3 and eight 1.5 s holders, how many requests wait and for how long before `db_busy`? (2) Why would a pool of 30 not fix a hot account? (3) What recovery check proves the pool is healthy?

### PM-05 "The merchant account and the retry storm" (maps to S03-07, RB-05)

- Summary: every customer payment of a campaign credited one merchant account. The team had chosen OPTIMISTIC locking because it was fast in tests with many accounts. On campaign day most requests collided on the one row; each commit invalidated the others, retries piled up and many requests answered 503 `try_again`.
- Impact (ILLUSTRATIVE): useful throughput fell to a fraction of the offered load while CPU was high; customers saw errors; no money was lost.
- Root cause: optimistic locking is a bet on low contention; one hot row loses the bet (attempts grow roughly with the square of the number of contenders while commits per second stay flat).
- What went well: the invariants held; `exhausted` and `versionConflicts` pointed straight at the cause.
- Actions: switch to the conditional update; remove the hot row by design (split balances, ledger append with asynchronous projection, batching); a load test on the hot-account profile before every campaign.
- Exercise: (1) With 20 writers in lockstep and 5 attempts, how many attempts, commits and exhausted requests? (2) Why does the conditional update not show a storm but still have a ceiling? (3) Which of the three mitigations changes the funds check, and how?

### PM-06 "I clicked once": the retry with a new key (maps to S03-01, S03-02, RB-06)

- Summary: a mobile app generated a new idempotency key on every retry after a timeout. The first request had committed; the retry was a new request and moved the money a second time.
- Impact (ILLUSTRATIVE): 30 customers paid twice; reversed by compensating transfers.
- Root cause: the client contract was misunderstood (one key per user intent, reused on every retry); the server executed exactly what it was asked, twice.
- What went well: the ledger showed both transfers with their keys, so the duplicates were provable and reversible without touching history.
- Actions: client fix (stable key per intent); documentation of the contract; alert on the ratio of retries to originals; production: scope keys per principal, store a request hash, expire keys.
- Exercise: (1) How does the server answer a retry with the SAME key after the first commit, and with the same key but another amount? (2) Why is a client timeout shorter than the server's worst case dangerous? (3) Which test proves the concurrent same-key case?

### PM-07 "The audit that could not see" (maps to RB-07; PREDICTED blind spot, 17 section 8 item 69)

- Summary: a data fix script posted a ledger line to the wrong account with the right amount. Per-account sums and the total stayed consistent with the balances the script also adjusted; the reconciliation reported `ok:true` for weeks.
- Impact (ILLUSTRATIVE): a customer's statement showed a payment that was not theirs; found by a customer call.
- Root cause: the reconciliation checks counts and sums per account, not that each ledger line matches its transfer; the schema owner role could write the line.
- What went well: the ledger was append-only for the application; the fix and the evidence were visible.
- Actions: extend the audit to join ledger lines to transfers (account, direction, amount) and to recompute `balance_after_minor`; separate the owner role from the runtime role; review data fixes.
- Exercise: (1) Which query of section 1 finds the wrong-account line? (2) Why can the owner role defeat the append-only trigger? (3) What is the cost of the stronger audit as the ledger grows?

### PM-08 "A debit without a credit" (maps to S03-12, RB-08; UNVERIFIED)

- Summary: in a Mongo-backed test environment a lab request ran with `transactional:false` and an injected failure after the debit; the debit stayed and the credit never ran. Only the reconciliation noticed.
- Impact (ILLUSTRATIVE): none in production; the lab was reseeded.
- Root cause: without a session there is no atomic scope; the demonstration is deliberate. The lesson is that the comparison is about transaction scope: with a session and majority write concern the same failure rolls both legs back.
- What went well: `totalOk:false` flagged it at once; the production endpoint cannot ask for the non-transactional mode.
- Actions: keep the mode lab-only; run the contract tests against Mongo with `--mongo`; keep the reconciliation as the safety net; document the modelling cost (the single ledger id counter document, 17 section 8 item 51).
- Exercise: (1) Which assertion of the contract proves the transactional case? (2) What does `UnknownTransactionCommitResult` mean for a retry, and what makes the retry safe? (3) Why is "MongoDB has no ACID" the wrong conclusion?

### PM-09 "The election that outlasted the retry budget" (maps to S03-12, RB-09; UNVERIFIED hazard)

- Summary: during a planned restart of the database node the application answered 503 `db_busy` for a few seconds and then a wave of 503 `try_again` as in-flight transactions aborted with transient labels; the retry budget of 5 attempts with at most 150 ms of backoff ended long before the new primary was available.
- Impact (ILLUSTRATIVE): a burst of retryable errors for the length of the election; no money lost; clients that reused their keys completed afterwards.
- Root cause: the retry budget was sized for write conflicts (milliseconds), not for elections (seconds).
- What went well: the answers were retryable and honest (503 with `Retry-After`); idempotency keys made client retries safe.
- Actions: size or separate the budget for failover, add a circuit breaker, use a seed-list connection (no `directConnection`), drill the failover.
- Exercise: (1) Why does `directConnection=true` suit the single-node lab and not a three-node set? (2) What is the maximum total backoff of the budget, and why is it irrelevant to an election? (3) Which counter and which log line show the event?

### PM-10 "The statement that scanned a hundred thousand rows" (maps to S03-09, RB-10)

- Summary: a new statement-history endpoint filtered by account on a table without an index; it was fast on test data and slow in production; each call held a connection for tens of milliseconds, then seconds as data grew, and transfers started to queue behind it.
- Impact (ILLUSTRATIVE): p95 of transfers doubled during peak hours; some reads answered 504.
- Root cause: a missing index; hold time W grew with the table, lowering the pool bound N / W for everyone.
- What went well: `db.sh plan` showed a sequential scan immediately.
- Actions: add the index; add a plan check to review; pagination limits; per-role `statement_timeout`.
- Exercise: (1) Compute the pool bound for 20 ms and for 0.5 ms holds with a pool of 10. (2) Why is the planner's choice UNVERIFIED here? (3) Which API parameter bounds the work of one call?

## 7. Blameless postmortem template

Copy for a real or lab incident. No names, no blame: describe systems, decisions and information available at the time.

| Section | Content |
|---|---|
| Title and id | |
| Summary (two sentences) | |
| Impact (who, how much, how long; label estimates) | |
| Detection (signal, time, who or what noticed) | |
| Timeline (UTC, one line per event) | |
| Root cause and contributing factors | |
| What went well | |
| What went badly or was lucky | |
| Mitigation used, permanent fix | |
| Evidence (commands, counter values, files; never secrets) | |
| Action items (owner role, due date, status) | |
| Invariants checked after recovery (`/audit/reconciliation`, `db.sh invariants`) | |

## 8. Prevention backlog derived from reading the code

| ID | Item | Source | Priority (ESTIMATE) |
|---|---|---|---|
| B-01 | a continuous reconciliation job and an alert on `ok:false`, `totalOk:false`, `unpairedTransfers > 0` | RB-01, RB-07 | high |
| B-02 | extend the audit to check each ledger line against its transfer and the running `balance_after_minor` | 17 section 8 item 69, RB-07, [12-SECURITY.md](12-SECURITY.md) D-8 | high |
| B-03 | revoke TRUNCATE and DDL from the runtime role; separate owner and runtime roles | 17 section 8 item 11, [12-SECURITY.md](12-SECURITY.md) D-6 | medium |
| B-04 | expiry or a retention policy for idempotency keys; scope keys per principal | 17 section 8 item 18, RB-06 | medium |
| B-05 | cap JSON body size | 17 section 8 item 20, [12-SECURITY.md](12-SECURITY.md) D-3, P-07 | low |
| B-06 | rate limit or lockout for admin token guesses | 17 section 8 item 21, [12-SECURITY.md](12-SECURITY.md) D-1, P-08 | low |
| B-07 | align `start.sh --max-attempts` (1..50) with the application (1..20) | 17 section 8 item 72, P-06 | low |
| B-08 | collect statement-level statistics (or SQL logging) for the JDBC versus JPA comparison; `pg_stat_statements` is not installed | 17 section 8 items 54 and 68, P-05 | medium |
| B-09 | put the request id in every log line so logs correlate with `X-Request-Id` | section 1 | medium |
| B-10 | rename one of the two `waiting_sessions` keys of `db.sh`; document that `jfr.sh locks` cannot see row locks | 17 section 8 items 76 and 77 | low |
| B-11 | per-role `statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout` | RB-03, RB-04, RB-10 | medium |
| B-12 | distinguish "database unavailable" from "pool saturated" in the error code | RB-04 | low |
| B-13 | a hot-account design (split balances, asynchronous projection, batching) with a load test | RB-05, [11-PERFORMANCE.md](11-PERFORMANCE.md) | medium |
| B-14 | Host-header validation and a token on lab endpoints | [12-SECURITY.md](12-SECURITY.md) R-14, D-5 | low |
| B-15 | a separate monitoring role instead of `pg_monitor` on the application role | [12-SECURITY.md](12-SECURITY.md) D-2 | low |
| B-16 | add the missing assertion in S03-12 and make S03-02 tolerate `db_busy` consistently with the Java tests | 17 section 8 items 78 and 79 | low |
| B-17 | tests P-01 to P-16 | [10-TESTING.md](10-TESTING.md) heading "12. Pending tests (P-01 to P-16)" | medium |
| B-18 | a failover drill and a retry budget sized for elections (Mongo, UNVERIFIED) | RB-09, PM-09 | low |
| B-19 | alert rules of section 5 once metrics exist | later weeks | planned |
