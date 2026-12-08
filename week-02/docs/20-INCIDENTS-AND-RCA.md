# 20 - Incidents and RCA

Status: GENERATED / NOT EXECUTED. The runbooks below were written from the code, the scripts and the scenarios; none was exercised on a running system, and the postmortems are FICTIONAL teaching narratives, not records of real events (all names, times and numbers in them are invented and labelled ILLUSTRATIVE).
Predicted symptoms are PREDICTIONS. Metric names marked UNVERIFIED depend on Spring Boot 4 / Micrometer behaviour (check C-05). Commands that depend on macOS, Docker Desktop, PostgreSQL or Boot 4 are marked "verify on the Mac". Defects are cited as "17 section 8 item N".

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the scripted forms of the incidents), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset), [10-TESTING.md](10-TESTING.md), [17-VERIFICATION.md](17-VERIFICATION.md), [15-LEADERSHIP.md](15-LEADERSHIP.md),
[19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (section 13: graceful degradation priorities). The working directory for every command is `week-02`.

## 1. Observability inventory (what a responder actually has)

| Source | How to read it | What it tells you | Limits |
|---|---|---|---|
| HTTP status and body | `curl -sS -i URL`; the body is `{"status":..,"error":"code","message":".."}` | the error CODE separates causes: `out_of_stock`, `already_reserved`, `idempotency_key_reused`, `reservation_expired`, `payment_declined`, `admission_rejected`, `db_busy`, `deadline_exceeded`, `invalid_request`, `admin_disabled`, `unauthorized`, `internal_error` | a 503 `db_busy` is also returned when the database is down (item 40) |
| `Retry-After: 1` header | on 503 `admission_rejected` and 503 `db_busy` | the server expects a retry to be safe | clients must back off with jitter |
| `X-Request-Id` | echoed in every response (a valid client id, else a UUID) | correlate a client report with one request | no logging pattern is configured, so the id is NOT in the log lines (prevention backlog B-05) |
| application log | `.run/logs/phonerush.log` (`baseline.log` for 20203) | warnings listed below | JUL logging routed by Boot; format UNVERIFIED |
| `GET /admin/stats` (token) | lanes (`inflight`, `waiting`, `peakWaiting`, `admitted`, `rejectedQueueFull`, `rejectedWaitTimeout`), pool (`active`, `idle`, `pending`, `total`, `max`), `virtualThreads`, expiry (`expiredTotal`, `lastRunAt`, `workerEnabled`) | the first dashboard in a lab: where requests wait | in-process counters; reset on restart; one instance only |
| `GET /actuator/health`, `/actuator/metrics` | `bash scripts/health.sh`; `curl http://127.0.0.1:20201/actuator/metrics` | liveness; JVM, Hikari (`hikaricp.connections.*`, UNVERIFIED), `http.server.requests`, `process.cpu.usage`, `jvm.*` | health shows no details by design; Tomcat thread metrics not predicted (item 41) |
| `GET /inventory/PHONE-001` | `{"total","available","reserved","confirmed","reconciled"}` | INV-STOCK in one call (`reconciled`) | reads through the read lane |
| `bash scripts/db.sh invariants` | `inv_stock_ok`, `oversold`, `total`, `available`, `reserved`, `confirmed`, `reservations_active` | INV-STOCK computed in SQL, per schema | the fixture SKU only |
| `bash scripts/db.sh activity`, `locks`, `plan` | sessions (`state`, `wait_event`, running time, query start), `pg_locks` joined to sessions, `EXPLAIN (ANALYZE, BUFFERS)` of the hot statements | what PostgreSQL is doing; blockers; plans | sampled; reading other sessions' SQL needs `pg_monitor` (item 48) |
| `pg_stat_statements` | `bash scripts/db.sh psql -- -c "select calls, round(total_exec_time::numeric,1) as total_ms, left(query,60) from pg_stat_statements order by total_exec_time desc limit 5"` | the costliest statements | extension created by the init script |
| PostgreSQL log | `docker compose -p phonerush-w02 -f compose.yaml logs --tail 200 db` | statements slower than 250 ms, deadlock reports (`deadlock detected`), connection errors | the init script keeps the role password out of it (item 14) |
| container | `docker stats --no-stream phonerush-w02-db`, `docker inspect --format '{{.State.OOMKilled}}' phonerush-w02-db` | memory against the 512 MiB limit, OOM kill | Docker Desktop VM in between |
| thread dump | `bash scripts/thread-dump.sh [--json]` (`blocked_threads`, `runnable_threads`, `waiting_threads`) | pinned carriers, blocked threads, who waits for a connection | `--json` also lists virtual threads |
| JFR | `bash scripts/jfr.sh start|dump|pinned|summary FILE` | `jdk.VirtualThreadPinned`, allocation, locks | recordings are sensitive (12 section 8) |
| load generator output | `bash scripts/load.sh` key=value lines | status mix, percentiles, `dropped`, `generator_max_lag_ms` | timeouts excluded from percentiles (item 46) |
| traces | none | n/a | Week 20 |

Log lines the application writes (JUL, warning level unless noted): `database connection unavailable: <ExceptionClass>` (503 `db_busy`), `statement or transaction timed out: <ExceptionClass>` and `statement cancelled (57014)` (504), `lock failure, caller may retry: <ExceptionClass>` (503 `db_busy` from a lock failure or deadlock victim),
`unexpected data-access error` and `unexpected error` (severe, with stack; 500 `internal_error`), `admin expire: released=N` and `admin fixture reset: stock=N` (info), `expiry sweep released N reservation(s)` (info) and `expiry sweep failed, will retry: <ExceptionClass>` (warning).

Useful diagnostic SQL (all read-only; run through `bash scripts/db.sh psql -- -c "..."`):

```sql
-- sessions by state (idle in transaction for long = a leak or a stuck client)
select state, count(*) from pg_stat_activity where datname = 'phonerush' group by 1 order by 2 desc;
-- longest running statements
select pid, now() - query_start as age, state, wait_event_type, wait_event, left(query, 60) as q
  from pg_stat_activity where datname = 'phonerush' and state <> 'idle' order by age desc limit 10;
-- who blocks whom
select pid, pg_blocking_pids(pid) as blockers, wait_event_type, wait_event, left(query, 60) as q
  from pg_stat_activity where datname = 'phonerush' and cardinality(pg_blocking_pids(pid)) > 0;
-- deadlocks seen by the database since statistics reset
select deadlocks from pg_stat_database where datname = 'phonerush';
-- headroom against max_connections
select count(*) as sessions, current_setting('max_connections') as max from pg_stat_activity;
-- reservations past their deadline according to the DATABASE clock (the app uses its own Clock, ADR-006, item 27)
select count(*) as due, min(expires_at) as oldest from reservations where status = 'RESERVED' and expires_at <= now();
```

## 2. Universal triage

First five minutes, in this order (each step is one command):

```bash
bash scripts/health.sh                                   # 1. is the app up, is the database container running?
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20201/admin/stats   # 2. lanes and pool
bash scripts/db.sh activity                              # 3. what PostgreSQL runs and how many app sessions exist
bash scripts/db.sh invariants                            # 4. INV-STOCK
tail -n 100 .run/logs/phonerush.log                      # 5. the warning lines of section 1
```

```mermaid
flowchart TD
    S["Symptom reported by a client or an alert"] --> H{"health.sh: health=UP?"}
    H -- "no" --> R9["RB-09 start-up and environment"]
    H -- "yes" --> I{"db.sh invariants: inv_stock_ok=true?"}
    I -- "no" --> R1["RB-01 oversell or INV-STOCK drift (stop selling first)"]
    I -- "yes" --> C{"dominant client status or error code"}
    C -- "503 admission_rejected" --> R3["RB-03 overload, lane shedding"]
    C -- "503 db_busy" --> D{"pool.pending above 0 and sessions equal pool.max?"}
    D -- "yes" --> R2["RB-02 pool exhaustion, slow SQL"]
    D -- "no, log says lock failure" --> R7["RB-07 deadlock or lock wait"]
    D -- "no, log says connection unavailable and db container down" --> R9
    C -- "504 deadline_exceeded" --> R8["RB-08 deadlines and cancellation (also RB-02)"]
    C -- "409 out_of_stock too early, 422 or odd replays" --> R4["RB-04 idempotency anomalies"]
    C -- "stock not returning, RESERVED rows past TTL" --> R5["RB-05 expiry anomalies"]
    C -- "slow with idle CPU, virtual threads on" --> R6["RB-06 pinning and carrier starvation"]
    C -- "401 or 503 admin_disabled, unexpected lab endpoints" --> R10["RB-10 admin and lab misuse"]
```

Rules: (1) protect the invariant before the experience: if `inv_stock_ok=false`, stop selling (stop the app) before diagnosing; (2) do not restart first: a restart clears lane counters, the pool state and the evidence; capture `/admin/stats`, `db.sh activity` and a thread dump, then restart if needed;
(3) change one thing at a time; (4) record the timeline (section 7) as you go; (5) never paste a token, password or JFR into a ticket.

## 3. Runbooks

Format: signals, triage, decision table, mitigation, recovery, permanent fix. Scenario ids tell where the situation is reproduced safely.

### RB-01 Oversell or INV-STOCK drift (S02-01, S02-03)

- Signals: more reservations than stock (`reserved > total`), `GET /inventory` `reconciled:false`, `db.sh invariants` `inv_stock_ok=false` or `oversold=true`, `stock_events` rows with reason `UNSAFE_RESERVE`.
- Triage: `bash scripts/db.sh invariants`; `bash scripts/db.sh psql -- -c "select reason, count(*), sum(delta) from stock_events group by reason"`; `bash scripts/db.sh psql -- -c "select status, count(*), sum(qty) from reservations group by status"`; check which strategy runs: the application log at start, `.run/mode` (`reservation=`).
- Decision: `UNSAFE_RESERVE` events present means the flawed strategy ran (lab mode, or a code change that reintroduced read-modify-write); only `RESERVE` events but the sum disagrees means a manual SQL change or a reset during traffic (P-05); `available` negative is impossible (CHECK), so a drift shows as `available + reserved + confirmed != total`.
- Mitigate: stop selling (`bash scripts/stop.sh`); do not "fix" the numbers by hand before capturing the rows.
- Recover: decide per reservation (honour or cancel the oversold ones, business decision); in the lab `bash scripts/seed.sh --stock 3` resets the fixture.
- Fix: the conditional `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty` inside the reservation transaction (ADR-003); add the reconciliation job and alert (section 5); keep the unsafe mode impossible without lab mode (`SecureDefaultsTest` 6, 7).

### RB-02 `db_busy`: pool exhaustion, slow SQL, or database down (S02-05, S02-06, S02-08)

- Signals: 503 `db_busy` after about one second (Hikari timeout 1000 ms), `pool.pending > 0`, `pool.active == pool.max`, rising p95, `jdbc` warnings `database connection unavailable: <class>`.
- Triage: `/admin/stats` (pool); `bash scripts/db.sh activity` (sessions `active` running one slow statement, or `idle in transaction`); `docker compose -p phonerush-w02 -f compose.yaml ps` (is the container up); `show max_connections` headroom query.
- Decision table:

| Evidence | Cause | Next step |
|---|---|---|
| sessions equal `pool.max`, state `active`, the same slow query text, `wait_event` such as `PgSleep` or `Lock` | slow SQL holding connections | find the statement (`pg_stat_statements`, `db.sh plan`), fix query or index, shorten the transaction |
| sessions equal `pool.max`, state `idle in transaction`, age growing | a leak or a stuck transaction | find the code path; the pool does not recover by itself (S02-08 shows recovery for slow SQL, a leak would not recover) |
| `pool.max` small (2 or 5) and a healthy database | pool too small for the offered load | arithmetic: demand L = lambda x W against N; raise N only if PostgreSQL has head-room (section 4, 11 section 4) |
| `pool.total` low or 0, log says connection unavailable, container not running | the database is down (shown as `db_busy`, item 40) | RB-09 |
| `pg_stat_activity` shows 90+ sessions | connection budget exceeded across instances and tests | stop the extra pools (tests, baseline instance), item 39 |

- Mitigate: shed more at the edge (smaller read lane: restart with a smaller `max-concurrent`), stop non-essential load, keep checkout protected (its lane is separate); `select pg_terminate_backend(pid)` for a runaway session of the same role (only after capturing evidence); never raise `connection-timeout` to "fix" it (it lengthens queues).
- Recover: holders finish or are terminated; `pool.active` returns to 0; verify with a read and a checkout.
- Fix: shorter transactions, indexes, statement timeouts per role (`statement_timeout`, `lock_timeout`), a pool sized from the database and the arithmetic in [11-PERFORMANCE.md](11-PERFORMANCE.md) section 2, an alert on `pool.pending` (section 5).

### RB-03 `admission_rejected`: overload and lane shedding (S02-07)

- Signals: 503 `admission_rejected` with `Retry-After: 1`, lane `rejectedQueueFull` and `rejectedWaitTimeout` rising, `peakWaiting` at `maxQueue` (8), `pool.active` well below `max`.
- Triage: `/admin/stats` for both lanes; which lane rejects: `read` (browse, carts, inventory, reservation reads) or `checkout` (reserve, confirm)? Compare client request rate against `maxConcurrent / hold time` (default 4 permits).
- Decision: read lane rejects, checkout does not: working as designed under a read flood (checkout protected); checkout lane rejects: either real checkout overload (the 4-permit lane over a 10-connection pool) or a stuck transaction holding permits; both lanes reject with an idle pool: the lanes are smaller than the pool allows (tune); lanes unbounded and `db_busy` instead: someone ran `--unbounded` (RB-02, RB-10).
- Mitigate: nothing to do for browse (clients retry after 1 s with jitter); for checkout raise `phonerush.admission.checkout.max-concurrent` only up to what the pool and the hot row can serve (the hot row serialises, 11 section 4); add edge shedding.
- Recover: rejections stop when offered load falls below `maxConcurrent / W`.
- Fix: capacity planning ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)); limits at the gateway; separate lanes (ADR-010); clients with jittered retry.

### RB-04 Idempotency anomalies (S02-02)

- Signals: customers report "I was charged or reserved twice" (should be impossible), unexpected 422 `idempotency_key_reused`, unexpected 409 `already_reserved` after a retry, replays returning an EXPIRED reservation (item 24).
- Triage: `bash scripts/db.sh psql -- -c "select idempotency_key, shopper_id, status, created_at from reservations order by created_at desc limit 20"`; `bash scripts/db.sh psql -- -c "select count(*), count(distinct idempotency_key) from reservations"` (both equal: the UNIQUE holds); `stock_events` per reservation id (one `RESERVE` each).
- Decision: a client generated a NEW key on retry: the partial index answers 409 `already_reserved` (safe, confusing); the SAME key from another shopper: 422 (a client or a probing attacker, AC-04); a replay with status EXPIRED: the documented choice, the client must read `status` and use a new key; two decrements for one key: a regression of the transaction rollback (check `AtomicCheckoutTest` 4-7).
- Mitigate: none needed for safe answers; communicate the client contract (key per user intent, reuse on retry).
- Fix: client SDK guidance; production: store a request hash, scope keys per principal, expire stored keys (S02-02 production adaptation).

### RB-05 Expiry anomalies: stock not returning, double release, confirm versus expire (S02-04)

- Signals: reservations stay RESERVED past their `expires_at`; `available` never returns; `GET /inventory` `reconciled:false`; confirm answers 409 `reservation_expired` for a shopper who "paid in time"; `expiredTotal` and `lastRunAt` in `/admin/stats` not moving.
- Triage: `/admin/stats` `expiry.workerEnabled`, `lastRunAt`; log lines `expiry sweep released N` or `expiry sweep failed`; the due query of section 1 (database clock) versus the application clock (`expiresAt` in a fresh reserve response versus `date -u`); `db.sh invariants`.
- Decision: worker disabled (`--no-worker` or the property) means nothing sweeps (scenarios do that on purpose; production must not); `lastRunAt` frozen and warnings in the log: the sweep fails (pool exhausted, RB-02; it takes connections outside the lanes, item 26); due rows exist but the sweep returns 0: clock difference between the app and the database or the caller's `now` (ADR-006, item 27); confirm 409 near the deadline is correct behaviour: the guarded update decides, the loser gets 409 (the shopper's payment may have been authorised by the provider, item 34).
- Mitigate: `POST /admin/expire` (token) runs one sweep now; fix the clock; enable the worker.
- Recover: `available` returns; check `inv_stock_ok=true`.
- Fix: monitor the age of the oldest due reservation (section 5); single clock source; compensate payments authorised for expired reservations (D-5 in [12-SECURITY.md](12-SECURITY.md) section 11).

### RB-06 Latency with idle CPU after enabling virtual threads: pinning and carrier starvation (S02-09, S02-05)

- Signals: p95 up, CPU low, requests waiting, `/admin/stats` `virtualThreads:true`, a small carrier count (`jdk.virtualThreadScheduler.parallelism`), JFR `jdk.VirtualThreadPinned` events, short pinned-thread lines when `-Djdk.tracePinnedThreads=short` is set.
- Triage: `bash scripts/thread-dump.sh --json` (carriers parked inside `synchronized` frames); `bash scripts/jfr.sh dump .run/rb06.jfr` then `bash scripts/jfr.sh pinned .run/rb06.jfr`; compare with the platform-thread configuration; check the pool: pinning looks like "slow" but `pool.pending` stays low.
- Decision: pinned events with the code's `synchronized` around a blocking call: pinning (JDK 21); `pool.pending` high: it is the pool, not the threads (RB-02; virtual threads do not add database capacity, 11 section 4); few carriers and normal code: the scheduler is too small (never shrink it to "protect" something).
- Mitigate: restart without `--vthreads` (platform threads); or increase carriers temporarily.
- Fix: replace `synchronized` around blocking calls with `ReentrantLock` or other `java.util.concurrent` locks; upgrade to a JDK where monitors no longer pin (JDK 24 and later, JEP 491); continuous JFR with an alert on pinned events.

### RB-07 Deadlock or lock wait (item 18; P-02)

- Signals: 503 `db_busy` with the log line `lock failure, caller may retry: <class>`; `pg_stat_database.deadlocks` increasing; the PostgreSQL log shows `deadlock detected`; a request that took about one second then failed.
- Triage: the blocking query of section 1; `bash scripts/db.sh locks`; the PostgreSQL log (which two statements, which rows).
- Cause (PREDICTED from the code): the expiry sweep locks the reservation row first and then the inventory row (`UPDATE reservations ... RETURNING` then `UPDATE inventory`), while a re-checkout by the same shopper locks the inventory row first (the conditional decrement) and then inserts into the partial unique index of reservations; opposite orders on the same rows can deadlock. PostgreSQL aborts one side after `deadlock_timeout` (about 1 s by default); the application maps it to a retryable 503.
- Mitigate: retry (the aborted transaction left no effect); reduce sweep batch or interval to shrink the window; stop the worker during a hot sale if it recurs (stock would not return meanwhile).
- Fix: one lock order in both paths (take the inventory row first in the sweep, or order both by a fixed rule), or `SELECT ... FOR UPDATE` ordering; add test P-02; keep the 503 mapping.

### RB-08 Deadlines, cancellation and lost context (S02-10)

- Signals: 504 `deadline_exceeded`; logs that cannot be correlated to a request; queries still running after the client left; `pg_sleep` or other statements outliving their callers.
- Triage: 504: which branch (`statement or transaction timed out` or `statement cancelled (57014)`); `db.sh activity` for sessions that outlive their callers; for correlation: is the work on a thread the context did not reach (an executor, an async task)?
- Decision: a client disconnect does NOT cancel the server-side statement (S02-10): it ends by itself or by `statement_timeout`; a caller deadline reaches only the entry check and the admission wait, not a running checkout statement (item 33: transaction timeout 5 s, P-13); lost request id: a naive executor hand-off (use `RequestContext.wrap` / `wrapSupplier`).
- Mitigate: lower `statement_timeout` for the role as a backstop; terminate runaway sessions (`pg_terminate_backend`, same role).
- Fix: pass the remaining deadline into the transaction timeout (`min(5 s, remaining)`), propagate context explicitly, add `lock_timeout`, include the request id in the log pattern (B-05), test cancellation explicitly.

### RB-09 Start-up and environment failures (found by reading; no scenario)

| Symptom | Likely cause | Check and fix |
|---|---|---|
| `db-up.sh` fails or the container is `unhealthy` | the init script failed on a non-empty volume (item 32) or Docker Desktop has too little memory (C-18) | `docker compose -p phonerush-w02 -f compose.yaml logs db`; `bash scripts/reset.sh --yes`, then `bash scripts/db-up.sh` |
| "application role could not log in" | `.run/db-app-password` does not match the volume (volume survived, `.run` was deleted) | `bash scripts/reset.sh --yes` removes both |
| start fails with "port in use" | 20201, 20202 or 20203 owned by another program | `lsof -nP -iTCP:20201 -sTCP:LISTEN`; stop it or set `PHONERUSH_PORT` |
| `require_java21` stops | `java` is not 21 | put JDK 21 first on `PATH` for this shell only (never `JAVA_HOME` globally) |
| Maven cannot resolve Boot 4.0.0 or an artifact | the version or a starter name differs (C-01, item 29) | read the first error, adjust `pom.xml` |
| application starts then exits | `IllegalStateException` from `StrategyConfig` or `Admission` (unsafe or unbounded without lab mode, bad TTL, bad batch or interval) | the first log line; fix the flag or property |
| scenarios use an unexpected pool size or TTL | `.env` or the environment leaked a value (item 19) | read the effective-value lines printed by `start.sh`; delete `.env` |
| tests fail loudly "database not reachable" | the Compose database is down or the password env is missing | `bash scripts/test.sh` (it starts the database) |
| `docker compose exec` psql prints an authentication error | `dc_exec_psql` quoting differs on your Compose version (C-09) | run the check C-09 commands |
| everything `db_busy` right after start | the pool could not connect (`initialization-fail-timeout=10000`) | check the container, the password, the schema owner (C-03) |

### RB-10 Admin and lab misuse (S02-10 for lab behaviour; 12 section 5)

- Signals: 401 on admin calls from scripts, 503 `admin_disabled`, `/lab/*` answering 200 where it should be 404, an unexplained fixture reset, an instance started with `--unbounded` or `--baseline` that nobody remembers.
- Triage: `.run/mode` and `.run/baseline.mode` (flags of each instance); `bash scripts/health.sh` and `--baseline`; the log lines `admin expire`, `admin fixture reset`; `lsof -nP -iTCP:20201 -iTCP:20203 -sTCP:LISTEN` (loopback only).
- Decision: 503 `admin_disabled` right after a start means the token did not bind (C-19) or a manual start without the token; 401 means a stale `.run/admin-token` after a restart of only one instance; lab endpoints reachable means the instance was started with `--lab` (intended in scenarios, never in a shared environment).
- Mitigate: `bash scripts/stop.sh`, restart without `--lab`; verify with the 404 check of [12-SECURITY.md](12-SECURITY.md) section 13.
- Fix: keep lab mode out of any shared or long-running environment; rotate by restarting (a new token each run).

## 4. Mitigation catalogue (what each lever does and costs)

| Lever | Effect | Cost or risk | When |
|---|---|---|---|
| shed at the edge or shrink a lane | fast 503s instead of queues; protects the pool and checkout | legitimate users retry; lost browse traffic | read flood (RB-03) |
| shorten transactions, add an index, fix a query | raises the bound N / W by lowering W | needs a code or schema change | slow SQL (RB-02) |
| raise the pool | raises N | memory and connections; contention can lower throughput; the budget across replicas (11 section 2.1) | the database has head-room and the arithmetic says so |
| lower `connection-timeout` | faster failure, shorter queues | more `db_busy` | queues too long |
| raise `connection-timeout` | fewer failures now | longer queues, more wasted work, worse tails | almost never |
| `pg_terminate_backend(pid)` (same role) | ends a runaway session | the caller gets an error; the transaction rolls back | after capturing evidence |
| per-role `statement_timeout`, `lock_timeout` | backstop for slow or blocked statements | cancels legitimate long work | permanent fix |
| disable the expiry worker | removes sweep load and lock contention | stock does not return | RB-07 emergency only |
| `POST /admin/expire` | one deterministic sweep | uses a pool connection outside the lanes (item 35) | RB-05 |
| restart without `--vthreads` | removes pinning and unbounded waiting | loses the virtual-thread experiment | RB-06 |
| restart the app | clears counters and the pool | loses evidence; the first requests are cold | last, after capture |
| `bash scripts/seed.sh --stock N` | resets the fixture of one instance (token and confirm value) | deletes carts, reservations and events of that schema | lab only |
| `bash scripts/reset.sh --yes` | removes containers, the volume and `.run/` | destroys all lab data and secrets | a failed init (RB-09) |

## 5. Illustrative alert rules (not implemented in Week 02)

ILLUSTRATIVE, written in a PromQL-like notation; metric names are UNVERIFIED (C-05) and no Prometheus exists until Week 20. Thresholds are ASSUMPTIONS to be replaced by measured values.

| Alert | Condition (ILLUSTRATIVE) | Severity | Runbook |
|---|---|---|---|
| INV-STOCK drift | reconciliation job reports `available + reserved + confirmed != total` for any SKU | page | RB-01 |
| checkout shed | any `admission_rejected` on the checkout lane for 1 minute | page | RB-03 |
| pool saturation | `hikaricp_connections_pending > 0` for 10 s | ticket, then page | RB-02 |
| acquisition timeouts | `hikaricp_connections_timeout_total` increases | ticket | RB-02 |
| 5xx other than 503/504 | `http_server_requests{status="500"}` above 0 for 5 minutes | page | RB-08 |
| p95 checkout latency | above an SLO threshold (ASSUMPTION 500 ms) for 5 minutes | ticket | RB-02, RB-06 |
| read shed ratio | `rejected / (admitted + rejected)` above 50 percent for 5 minutes | ticket | RB-03 |
| expiry staleness | oldest due reservation older than three sweep intervals | ticket | RB-05 |
| deadlocks | `pg_stat_database.deadlocks` increases | ticket | RB-07 |
| connection budget | `pg_stat_activity` count above 80 percent of the usable connections | ticket | RB-02 |
| admin guessing | 401 rate on `/admin/*` above a few per minute | ticket | RB-10 |

SLO example (ILLUSTRATIVE, ASSUMPTION): 99.9 percent of checkout requests that are admitted complete in under 500 ms; shed requests (503 with `Retry-After`) are not errors of the checkout SLO but are counted on a separate availability SLI. The error-budget method and graceful degradation priorities (browse may be stale or shed; payment and inventory correctness may not) are in
[../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) sections 12 and 13.

## 6. Fictional blameless postmortems

All content below is invented for teaching. People are roles, times are invented, numbers are ILLUSTRATIVE. Each maps to a scenario and a runbook.

### PM-01 "Seven too many": the oversell after a SQL simplification (maps to S02-03, RB-01)

- Summary: a refactor replaced the conditional `UPDATE` with "read the row, check in Java, write the new value" for readability. Single-user tests and the staging run with two testers passed. During the real drop, ten buyers collided; five reservations existed for three phones.
- Impact (ILLUSTRATIVE): two customers received an apology and a voucher; support handled 40 tickets.
- Timeline (ILLUSTRATIVE): T+0 min drop opens; T+2 reconciliation job reports drift; T+3 on-call stops selling; T+9 `db.sh invariants` shows `oversold=true`, events `RESERVE` with a sum that does not match the stock row; T+25 previous release restored; T+60 decision on the two oversold orders.
- Root cause: check and write were separate statements and the write was absolute (a lost update); the CHECK constraints stayed silent because every written value was legal.
- Contributing factors: no concurrent test in the pull request; the guard that makes the flawed strategy impossible without lab mode did not exist in the refactored copy.
- What went well: the reconciliation alert fired quickly; selling was stopped before diagnosis.
- Actions: restore the atomic statement (ADR-003); add `AtomicCheckoutTest`-style concurrency tests to the pipeline; add the barrier-based `UnsafeCheckoutTest` as a regression guard; add a reconciliation alert on `inv_stock_ok`.

### PM-02 "Busy, but the CPU was asleep": a report that held the pool (maps to S02-08, RB-02)

- Summary: a "stock export" report ran a query without an index inside a transaction and held 4 of 10 connections for several seconds; two exports at once held 8. Customers saw "service busy" while the application and database CPU were low.
- Impact (ILLUSTRATIVE): 6 percent of requests answered 503 `db_busy` for 12 minutes; checkout success rate fell to about 85 percent.
- Timeline (ILLUSTRATIVE): T+0 export starts; T+1 `pool.pending` above 0; T+4 first customer reports; T+6 on-call reads `/admin/stats` (`pool.active=10`, `pending=14`) and `db.sh activity` (four sessions with the report query); T+8 sessions terminated with `pg_terminate_backend` after copying the query text; T+12 recovery confirmed by a read and a checkout.
- Root cause: slow SQL holding connections (hold time W grew from 5 ms to seconds, so the bound N / W collapsed); no statement timeout for that role; the report shared the pool with checkout.
- What went well: error codes separated pool saturation from application errors; evidence was in `pg_stat_activity`.
- Actions: index and rewrite the query; per-role `statement_timeout`; run exports on a separate pool or replica; alert on `pool.pending`.

### PM-03 "We turned on virtual threads and p99 tripled" (maps to S02-09, S02-05, RB-06)

- Summary: after enabling virtual threads in a copy of the service, p99 tripled while CPU stayed low. A legacy helper called a blocking client inside `synchronized`. On JDK 21 each such call pinned a carrier; with the default scheduler size under load the carriers ran out.
- Impact (ILLUSTRATIVE): a canary was rolled back after 15 minutes; no customer-visible outage.
- Timeline (ILLUSTRATIVE): T+0 canary at 10 percent; T+5 p99 alert; T+9 thread dump shows carriers parked in the pinned frame; T+12 JFR `jdk.VirtualThreadPinned` events point at the helper; T+15 rollback.
- Root cause: blocking inside `synchronized` on JDK 21; the team assumed virtual threads add capacity (they add cheap waiting only; the database bound was unchanged).
- What went well: canary, quick rollback; the JFR event identified the frame.
- Actions: replace `synchronized` with `ReentrantLock`; scan for monitors around I/O; keep continuous JFR with a pinned-event alert; re-test with `/lab/pin` versus `/lab/nopin`; plan the move to JDK 24 or later.

### PM-04 "I clicked once": the retry that did not take a second phone (maps to S02-02, RB-04) - a near miss

- Summary: a mobile app generated a new idempotency key on every retry after a network timeout. The first request had succeeded on the server. The retry received 409 `already_reserved` instead of the original reservation, and the app showed "something went wrong" although the shopper held a phone. No stock was lost.
- Impact (ILLUSTRATIVE): 120 confused users, no double reservation (the partial unique index and the rollback of the second transaction held).
- Root cause: the client contract was misunderstood: one key per user intent, reused on retry. The server design made the mistake safe but not friendly.
- What went well: defence in depth; no oversell.
- Actions: client fix (stable key per checkout attempt); documentation of the contract; alert on the ratio of 409 `already_reserved` to 201; production design stores the request hash and returns the stored response.

### PM-05 "The bots ate the checkout": an unbounded lane left on (maps to S02-07, RB-03, RB-10)

- Summary: during a load test in a shared environment someone started an instance with the unbounded admission mode (a lab switch) and left it running; a product-page bot burst then queued 300 requests for 10 connections; checkout calls waited for connections and many failed with 503 `db_busy` after a second.
- Impact (ILLUSTRATIVE): checkout success fell to about 60 percent for 20 minutes.
- Root cause: the lab-only switch ran outside its safety envelope (here the code refuses it without lab mode, so lab mode was also on in a shared environment: two switches, one mistake); no gateway limit.
- What went well: the lanes and error codes made the diagnosis quick once `.run/mode` was read.
- Actions: never run lab mode in shared environments; a startup banner and a metric for "admission mode"; gateway rate limits; alert on checkout `db_busy`.

### PM-06 "The deadlock the retry hid" (maps to item 18, RB-07; PREDICTED hazard, no test yet)

- Summary: once a day a few checkouts took one second and then failed with 503; clients retried and succeeded, so nobody looked. The cause was a lock-order inversion between the expiry sweep and a same-shopper re-checkout right after an expiry. PostgreSQL's deadlock detector aborted one side after about one second.
- Impact (ILLUSTRATIVE): negligible customer impact; a slow tail and a growing `deadlocks` counter that nobody watched.
- Root cause: the sweep took reservation then inventory, the checkout took inventory then the reservation index (item 18).
- What went well: the 503 mapping kept the failure retryable and harmless.
- Actions: one lock order in both paths; test P-02; alert on `pg_stat_database.deadlocks`; document that a retried failure is still a signal.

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
| Evidence (commands, metric names, files; never secrets) | |
| Action items (owner role, due date, status) | |
| Invariants checked after recovery (`inv_stock_ok`, `reconciled`) | |

## 8. Prevention backlog derived from reading the code

| ID | Item | Source | Priority (ESTIMATE) |
|---|---|---|---|
| B-01 | pass the remaining caller deadline into the checkout and expiry transaction timeouts | item 33, RB-08, P-13 | medium |
| B-02 | check status and `expires_at` before authorising a payment; design void or refund compensation | item 34, D-5, P-14 | medium |
| B-03 | one lock order between the expiry sweep and checkout | item 18, RB-07, P-02 | medium |
| B-04 | cap JSON body size | item 16, D-3, P-04 | low |
| B-05 | put the request id in the log pattern so logs correlate with `X-Request-Id` | section 1 | medium |
| B-06 | distinguish "database unavailable" from "pool saturated" in the error code | item 40 | low |
| B-07 | per-role `statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout` | RB-02, RB-08 | medium |
| B-08 | a reconciliation job and metric for INV-STOCK | RB-01 | high |
| B-09 | a monitoring role instead of `pg_monitor` on the app role | item 48, D-2 | low |
| B-10 | cap `start.sh --pool` to the usable connections; print the connection budget | item 39 | low |
| B-11 | tests P-01 .. P-15 | [10-TESTING.md](10-TESTING.md) section 10 | medium |
| B-12 | alert rules of section 5 once metrics exist | Week 20 | planned |
| B-13 | rate limiting or lockout for admin guesses | item 17, D-1 | low |
| B-14 | expose the admission mode and lab flag as a metric or banner | PM-05, RB-10 | low |
| B-15 | stop shipping stray files (`scripts/reset.sh.x`) | item 37 | low |
