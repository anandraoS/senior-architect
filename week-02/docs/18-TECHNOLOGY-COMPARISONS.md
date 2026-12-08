# 18 - Technology comparisons (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started or measured. Every number is PREDICTED (derived from stated reasoning), ILLUSTRATIVE (a worked example), ESTIMATE or UNVERIFIED. Every results table is blank; a blank row means NOT EXECUTED. Commands that depend on macOS, Docker Desktop, PostgreSQL behaviour, JDK output formats or Spring Boot 4 / Spring 7 / Jackson 3 behaviour are marked "verify on the Mac".

Working directory for every command is `week-02` unless stated. The parent folder name of the repository contains a space, so quote any absolute path you build yourself. All ports are on 127.0.0.1: app 20201, PostgreSQL 20202, flawed baseline instance 20203; Compose project `phonerush-w02`. No command in this file puts a secret on a command line: the admin token is read from `.run/admin-token` by `scripts/lib.sh` helpers and sent through curl's standard-input configuration.

Related documents: [09-SCENARIOS.md](09-SCENARIOS.md) (scenarios S02-01 .. S02-10), [11-PERFORMANCE.md](11-PERFORMANCE.md) (load profiles, open versus closed, tuning experiments), [10-TESTING.md](10-TESTING.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 .. C-20 in section 4; known defects in section 8), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), the decisions in [adr/README.md](adr/README.md), the foundation documents [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (sections 3, 4, 14, 15) and [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

This document answers the specification row "7A.C, Week 02": platform versus virtual threads on the same JDBC workload; bounded versus unbounded admission; HikariCP pool sizes 2, 5 and 10; slow SQL and pool timeout; `synchronized` pinning versus `ReentrantLock`; context propagation; cancellation; atomic conditional UPDATE versus unsafe read-modify-write (with optimistic and pessimistic locking analysed, not run).

## 1. Method shared by all comparisons

### 1.1 What a fair comparison needs

| Rule | Why | How it is applied here |
|---|---|---|
| Same requirement | A faster system that returns different answers is not faster. | CMP-01 uses the same endpoint, hold time, pool and users for both thread models. CMP-08 requires the same fixture (3 phones, 10 shoppers) and the same client. |
| Same workload | A different request mix changes the answer. | One URL, one hold time, one user count or arrival rate per pair of arms. |
| One variable | Two changes at once cannot be attributed. | Each comparison varies one start flag (`--vthreads`, `--unbounded`, `--pool N`, `--carriers N`, `--baseline`) or one query parameter (`ms`, `deadlineMs`). |
| Warm-up discarded | JIT, class loading, first connections distort the first seconds. | `--warmup 2` of `LoadGenerator`; `warm_up` (throwaway shopper S900, then a fixture reset) in the scenarios; for manual runs repeat the first request once and discard it. |
| Repeat and alternate | One run proves nothing; thermal state and page cache cause order effects. | Three runs per arm in the order A B B A A B. Record the order. |
| State the model | A closed generator slows down when the server slows down. | Every row names the model: closed (`--users N`) or open (`--rate R`). |
| Check the generator | A saturated generator on the same laptop under-reports latency. | Read `generator_max_lag_ms`, `dropped` and `percentiles_optimistic` before reading percentiles. |
| One app instance at a time | Two JVMs and a database share the same cores and the same 100 connections. | `bash scripts/stop.sh` between arms. CMP-08 is the only comparison that runs two instances at once (20201 and 20203, separate schemas). |
| Check for leaked defaults | `.env` or exported `PHONERUSH_POOL_SIZE`, `PHONERUSH_TOMCAT_THREADS`, `PHONERUSH_TTL_SECONDS` apply to scenarios that do not pass the flag (17 section 8 item 19). | `start.sh` prints one `effective ...` line per tunable with its source. Copy those lines into the run header. |

### 1.2 Run header (copy once per session; blank)

| Field | Value |
|---|---|
| Comparison ID and scenario ID |  |
| Date |  |
| Machine (model, RAM), macOS version |  |
| Docker Desktop version, VM CPU and memory limits |  |
| Other applications running |  |
| JDK vendor and full version (`java -version`) |  |
| Spring Boot version resolved (C-01) |  |
| PostgreSQL image digest (`docker inspect`), `max_connections` (100 from `compose.yaml`) |  |
| `start.sh` `effective ...` lines (pool, tomcat threads, ttl, checkout wait) |  |
| Mode file (`.run/mode`) |  |
| Workload model, users or rate, warm-up, duration |  |
| Repeats and order |  |
| Generator health (`dropped`, `generator_max_lag_ms`, `percentiles_optimistic`) |  |
| Status | NOT EXECUTED |

### 1.3 Reading helper for load output

`scripts/load.sh` prints and saves `key=value` lines. The helper below, pasted once into the terminal, prints the keys that matter and the successful-requests-per-second figure (`status_200` divided by `measured_seconds`), which is the number Little's Law bounds. `throughput_rps` counts any HTTP status, so a fast stream of 503 answers looks like high throughput; never use it as capacity.

```bash
summ() {
  printf '%s\n' "$1" | grep -E '^(label|model|users|rate|measured_completed|measured_seconds|throughput_rps|status_[0-9]+|timeouts|connection_errors|dropped|unexpected|p50_ms|p95_ms|p99_ms|max_ms|generator_max_lag_ms|percentiles_optimistic)='
  printf 'ok_per_s=%s\n' "$(printf '%s\n' "$1" | awk -F= '/^status_200=/{o=$2} /^measured_seconds=/{s=$2} END{if (s > 0) printf "%.1f", o / s}')"
}
```

Usage: `OUT="$(bash scripts/load.sh --name NAME -- ...)"; summ "$OUT"`. Two further helpers are used by several comparisons: the live pool and lane gauges, and the database view.

```bash
stats() { bash -c '. scripts/lib.sh; admin_get "$(url_of app)/admin/stats"'; }
bash scripts/db.sh activity
```

`stats` prints the JSON of `GET /admin/stats` (admission lanes, Hikari `active/idle/pending/total/max`, `virtualThreads`, expiry counters). The token never appears in the process list because `admin_get` feeds it to curl through `-K -`. `db.sh activity` prints `pg_stat_activity` rows and the keys `app_connections`, `active_sessions`, `pg_sleep_sessions` (verify the column names on the Mac, check C-10).

### 1.4 The real flags used in this file

| Tool | Flags used here (all exist in the scripts) |
|---|---|
| `scripts/start.sh` | `--vthreads`, `--carriers N` (needs `--vthreads`), `--lab`, `--unbounded` (needs `--lab`), `--gap-ms N` (needs `--lab`), `--pool N` (sets maximum-pool-size and minimum-idle), `--tomcat-threads N`, `--ttl-seconds N`, `--checkout-max-wait-ms N`, `--no-worker`, `--baseline` (instance on 20203, schema `baseline`, unsafe strategy, implies `--lab`), `--jfr .run/FILE.jfr`, `--trace-pinned`, `--heap 512m`, `--port N` |
| `scripts/load.sh` | `--name NAME -- <LoadGenerator arguments>`; LoadGenerator: `--base`, `--path`, `--method`, `--header Name=Value`, `--body`, `--users 1..200` or `--rate 1..2000` with `--max-inflight`, `--duration 1..120`, `--warmup 0..60`, `--requests N`, `--timeout-ms`, `--label`, `--expect-statuses 200,503` |
| `scripts/seed.sh` | `--stock N`, `--baseline`, `--port N` |
| `FlashSaleClient` | `--shoppers N --stock-check --key-mode unique\|same\|per-shopper --run-id T --repeat-same-key N --sequential --base URL --timeout-ms N`; run it with `java -cp target/classes com.senior.phonerush.lab.FlashSaleClient ...` after the first `start.sh` has built `target/classes` |
| `LittleLaw` | `java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool N --hold-ms M [--concurrency C]` |
| `scripts/db.sh` | `activity`, `invariants [SCHEMA]`, `locks`, `plan`, `psql [--schema NAME] [-- <psql arguments>]` |
| `scripts/thread-dump.sh`, `scripts/jfr.sh` | `thread-dump.sh [--json]`, `jfr.sh dump FILE`, `jfr.sh pinned FILE`, `jfr.sh summary FILE` |
| Scenarios | `bash scripts/run-scenario.sh S02-05` (platform versus virtual), `S02-06` (pool sweep), `S02-07` (admission), `S02-08` (slow SQL), `S02-09` (pinning), `S02-10` (context and cancellation), `S02-03` (atomic versus unsafe) |

Lab endpoints (exist only with `--lab`, otherwise 404): `/lab/hold?ms=` (one connection held inside a read-only transaction by `pg_sleep`, read lane), `/lab/slow?ms=&deadlineMs=` (raw JDBC, `SET LOCAL statement_timeout`, read lane), `/lab/pin?ms=` (`synchronized` sleep, no lane), `/lab/nopin?ms=` (`ReentrantLock` sleep, no lane), `/lab/context` (request id on four helper threads), `/products/PHONE-001?holdMs=` (the real read path with a lab-only hold). `ms` is capped at 5000.

### 1.5 Which comparison answers which question

```mermaid
flowchart TD
    Q["What are you deciding?"] --> D1["Do virtual threads add database capacity?"]
    Q --> D2["Should overload queue or be rejected?"]
    Q --> D3["How big should the connection pool be?"]
    Q --> D4["How should slow SQL be contained?"]
    Q --> D5["Is it safe to block inside a lock on virtual threads?"]
    Q --> D6["Does request context follow the work?"]
    Q --> D7["What does cancellation really cancel?"]
    Q --> D8["How is the last phone sold exactly once?"]
    D1 --> C1["CMP-01, scenario S02-05"]
    D2 --> C2["CMP-02, scenario S02-07"]
    D3 --> C3["CMP-03, scenario S02-06"]
    D4 --> C4["CMP-04, scenario S02-08"]
    D5 --> C5["CMP-05, scenario S02-09"]
    D6 --> C6["CMP-06, scenario S02-10 part A"]
    D7 --> C7["CMP-07, scenario S02-10 parts B and C"]
    D8 --> C8["CMP-08, scenario S02-03"]
```

### 1.6 Confidence labels used in the predictions

HIGH: follows from the code alone (control flow, SQL semantics, constants in `application.properties`). MEDIUM: follows from the code plus typical JVM, Tomcat, HikariCP or PostgreSQL behaviour. LOW: depends on hardware, timing, JDK build, Docker Desktop or library details that could not be checked. A prediction that turns out wrong is a result, not an embarrassment: record it in the results table and explain it.

### 1.7 Constants that every prediction below relies on (read from the files)

| Constant | Value | Source |
|---|---|---|
| Hikari `maximum-pool-size`, `minimum-idle` | 10, 10 (both set to N by `--pool N`) | `application.properties`, `start.sh` |
| Hikari `connection-timeout` | 1000 ms | `application.properties` |
| `spring.jdbc.template.query-timeout` | 2 s (applies to statements run through `JdbcTemplate` outside a transaction template; inside a transaction Spring applies the remaining transaction timeout instead, 17 section 8 item 3) | `application.properties`, `ProductService` |
| Read lane, checkout lane (bounded) | 4 permits, queue 8, wait 500 ms each | `application.properties` |
| Tomcat | `threads.max=200`, `accept-count=100`, `max-connections=2000` | `application.properties` |
| Atomic checkout transaction timeout | 5 s | `AtomicCheckoutStrategy` |
| Read-only hold transaction timeout (`/lab/hold`, `holdMs`) | 10 s | `LabController`, `ProductService` |
| PostgreSQL | 16, `max_connections=100`, container `mem_limit` 512 MB, `log_min_duration_statement=250` | `compose.yaml` |
| Little's Law bound | successful holds per second at most pool / hold time | [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 3.3 |

Reference table (ILLUSTRATIVE, arithmetic only): upper bound on successful `/lab/hold` requests per second, pool size / hold time.

| Pool | Hold 50 ms | Hold 200 ms | Hold 1500 ms |
|---|---|---|---|
| 2 | 40 | 10 | 1.3 |
| 5 | 100 | 25 | 3.3 |
| 10 | 200 | 50 | 6.7 |

Why virtual threads cannot move these numbers: with L the connections in use, W the hold time and lambda the completion rate, L = lambda x W (Little's Law). A pool of N connections caps L at N, so lambda is at most N / W. Virtual threads remove a limit on application threads, not on connections or on the database; they let more requests wait cheaply. Why a bigger pool or more threads can make saturation worse: when the database (CPU, locks, I/O) is the saturated resource, lambda is fixed by it, so extra concurrency only raises W (queueing inside PostgreSQL and in the pool), adds context switching and lock contention, and raises the number of requests that outlive their client's patience. The lab's `pg_sleep` workload consumes no database CPU, so it demonstrates the pool bound only; it cannot demonstrate database CPU saturation (see counterexamples in CMP-03).

---

## 2. CMP-01: platform threads versus Java 21 virtual threads, same JDBC workload

Decision records: [adr/ADR-009-platform-threads-default-virtual-threads-switch.md](adr/ADR-009-platform-threads-default-virtual-threads-switch.md), [adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md), [adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md). Scenario S02-05.

### 2.1 Alternatives

| Alternative | What serves a request | Cost of a waiting request | Where waiting requests queue | Notes |
|---|---|---|---|---|
| Platform threads (default, `spring.threads.virtual.enabled=false`) | one Tomcat worker thread, at most `server.tomcat.threads.max` (200) | one OS thread (about 1 MB reserved stack, ESTIMATE) | Tomcat accept queue (`accept-count=100`), then the admission lane, then the Hikari pool | Thread limit can itself become the bottleneck, which hides the real one. |
| Virtual threads (`--vthreads`) | one virtual thread per request, scheduled on a small carrier pool (default parallelism = CPU cores) | a few hundred bytes to a few KB of heap, ESTIMATE | the admission lane (semaphore park) and the Hikari pool (parked); no thread-count limit | Needs no code change; blocking JDBC unmounts the virtual thread (PostgreSQL JDBC driver, UNVERIFIED for the resolved driver version). |
| Reactive stack (WebFlux, R2DBC) (not run) | event loop | a small object per request | operators, a bounded connection pool | Not implemented in Week 02 (ADR-001). Same Little's Law bound on the connection pool. |
| Larger Tomcat thread pool on platform threads (variant V4) | `--tomcat-threads N` | N OS threads | as above | Included to show that adding threads moves the queue, not the capacity. |

The project's decision: platform threads by default, virtual threads as an explicit switch, because the evidence (this comparison) is pending and because pinning on Java 21 (CMP-05) is a known hazard.

### 2.2 Runnable variants and exact commands

All variants use pool size 2 and `/lab/hold?ms=200`, so the Little's Law ceiling is 2 / 0.2 s = 10 successful holds per second (ILLUSTRATIVE). Start each arm, run the load, stop the app. The first `start.sh` builds `target/phonerush.jar` and `target/classes` (needs Maven and internet access once; verify on the Mac).

| Variant | Commands | Purpose |
|---|---|---|
| V1 platform, bounded lanes | `bash scripts/start.sh --lab --pool 2`<br>`OUT="$(bash scripts/load.sh --name cmp01-v1 -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 50 --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label cmp01-v1)"; summ "$OUT"`<br>`stats; bash scripts/db.sh activity; bash scripts/stop.sh` (run `stats` and `db.sh activity` about 6 s into the load from a second terminal) | The S02-05 platform arm. |
| V2 virtual, bounded lanes | `bash scripts/start.sh --lab --pool 2 --vthreads`, then the same `load.sh` line with `--name cmp01-v2 --label cmp01-v2`, then `stop.sh` | The S02-05 virtual arm. `stats` must print `"virtualThreads":true`. |
| V3 both arms, admission unbounded | `bash scripts/start.sh --lab --unbounded --pool 2` and `bash scripts/start.sh --lab --unbounded --pool 2 --vthreads` with the same load line (`--name cmp01-v3p`, `cmp01-v3v`) | Removes the read lane (4 permits) so only the pool limits concurrency (the S02-06 configuration). |
| V4 platform threads limited to 10, versus virtual | `bash scripts/start.sh --lab --pool 2 --tomcat-threads 10` and `bash scripts/start.sh --lab --pool 2 --vthreads --tomcat-threads 10`, same load line with `--users 50` | Shows where the queue lives. With 10 platform workers, 40 of the 50 users wait in Tomcat's accept queue where the lane cannot see them; with virtual threads all 50 reach the lane. Whether `--tomcat-threads` is ignored under `--vthreads` is a Boot 4 behaviour to verify (check C-06). |
| V5 real read path instead of the lab endpoint | the V1 and V2 commands with `--path '/products/PHONE-001?holdMs=200'` | Same hold through `ProductService` (read lane, read-only transaction), not the lab controller. |
| V6 scenario | `bash scripts/run-scenario.sh S02-05` | Scripted, asserts the ceiling, `virtualThreads`, DB sessions at most the pool size, INV-STOCK and a checkout during saturation; reports the comparison without failing on it. |
| V7 ceiling arithmetic | `java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool 2 --hold-ms 200 --concurrency 50` | Prints `ideal_max_tps`, `expected_wait_ms`, `worst_wait_ms`, `last_completion_ms` (ILLUSTRATIVE). |
| V8 open model | `bash scripts/start.sh --lab --pool 2` (then `--vthreads`), then `bash scripts/load.sh --name cmp01-v8 -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --rate 20 --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label cmp01-v8` | Offered load 20 per second is twice the ceiling; the open model keeps offering it, so rejection and latency are not hidden by a slowing generator. |
| V9 thread counts | during V1 and V2: `bash scripts/thread-dump.sh` (and `--json` for V2) | Prints `runnable_threads`, `waiting_threads`, `blocked_threads`. `Thread.print` lists platform threads only; the JSON dump also lists virtual threads. |

### 2.3 Equivalent requirement and workload

- Same endpoint (`/lab/hold?ms=200`, or the real read path in V5), same pool (2), same JDBC statement (`SELECT pg_sleep(0.2)` inside a read-only transaction with a 10 s timeout), same JVM flags except the one under test, same PostgreSQL container and data (the lab endpoints touch no table).
- Same load: closed model, 50 users, 2 s warm-up, 15 s measured; or open model at 20 per second.
- Same start state: both arms start a fresh JVM (cold JIT); the warm-up is the only equaliser.
- What differs on purpose: only `spring.threads.virtual.enabled` (and `--tomcat-threads` in V4).

### 2.4 Semantic differences

| Aspect | Platform threads | Virtual threads |
|---|---|---|
| Concurrency limit | Tomcat `threads.max` (200) | none beyond memory and the admission lane |
| Blocking JDBC call | blocks the OS thread | unmounts from the carrier, except while pinned (CMP-05) |
| `ThreadLocal` (request id, deadline) | works; pooled threads reuse the slot | works; every request has its own thread, so no stale value is inherited by a later request |
| Thread dump | `jcmd Thread.print` lists everything | `Thread.print` omits virtual threads; use `Thread.dump_to_file -format=json` (`thread-dump.sh --json`) |
| Backpressure | thread exhaustion pushes queueing into Tomcat's accept queue, invisible to application counters | queueing moves into application structures (lane, pool) where `/admin/stats` can see it |
| Database effect | none: both hold one pooled connection per statement or transaction | none |
| Failure mode under overload | slow accept, connection resets after `accept-count` | more requests alive at once, each waiting; timeouts are the first symptom |

### 2.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-01-1 | In V1 and V2, successful holds per second (`ok_per_s`) never exceed 1.5 x the ceiling of 10 (the S02-05 assertion tolerance) and sit between 6 and 10. | MEDIUM |
| P-01-2 | The ratio `ok_per_s(V2) / ok_per_s(V1)` lies between 0.7 and 1.4: virtual threads add no database capacity. | MEDIUM |
| P-01-3 | In V1 and V2 the 503 count exceeds the 200 count by at least a factor of 3 (the closed generator re-sends immediately after a fast rejection, and lane permits are 4 against 50 users). | MEDIUM |
| P-01-4 | `app_connections` from `db.sh activity` never exceeds 2 in any arm (pool maximum). It reads 2 even before load because `minimum-idle` equals the pool size. | HIGH |
| P-01-5 | V1 shows `waiting_threads` of the order of tens (Tomcat workers parked on the lane or the pool); V2 shows few platform threads and a JSON dump listing the parked virtual threads. | LOW |
| P-01-6 | In V4 the platform arm shows a higher p95 than the virtual arm, or a different rejection mix, because queueing before the lane differs; `ok_per_s` is still at or below 10 in both. | LOW |
| P-01-7 | In V3 (no lane) the 503s are `db_busy` after about 1000 ms (connection timeout), p95 near 1000 to 1300 ms for both arms. | MEDIUM |
| P-01-8 | S02-05 prints `predicted_vt_adds_no_database_capacity=true` and `scenario_result=PASS` (the scenario never fails on the comparison). | MEDIUM |

Reasoning for P-01-1 (ILLUSTRATIVE): the lane admits at most 4 requests; only 2 of them hold connections at once, the other 2 wait at most the remainder of a 200 ms hold for a connection (well under the 1000 ms connection timeout). Completions per second are bounded by 2 / 0.2 = 10; JDBC round trips, transaction begin and commit and scheduling add a few milliseconds per hold, so 8 to 9.5 is the likely band.

### 2.6 Results (blank)

| Run | Variant | Arm | Model, users or rate | ok_per_s | status_200 | status_503 | p50 (ms) | p95 (ms) | p99 (ms) | max app connections | Generator health | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | V1 | platform |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | V2 | virtual |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | V2 | virtual |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | V1 | platform |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 5 | V3 | platform |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 6 | V3 | virtual |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 7 | V4 | platform, 10 threads |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 8 | V4 | virtual, 10 threads |  |  |  |  |  |  |  |  |  | NOT EXECUTED |

Thread evidence (blank):

| Arm | `runnable_threads` | `waiting_threads` | `blocked_threads` | JSON dump virtual thread count | Status |
|---|---|---|---|---|---|
| platform |  |  |  | not applicable | NOT EXECUTED |
| virtual |  |  |  |  | NOT EXECUTED |

### 2.7 Decision criteria

| Question | Choose virtual threads when | Keep platform threads when |
|---|---|---|
| Is the Tomcat thread limit the bottleneck? | thread dump shows all 200 workers parked, CPU and database idle | workers are not exhausted |
| Is the database the bottleneck? | never as a remedy: fix the hold time, the query or the pool | always the default; threads are irrelevant |
| Is pinning absent? | JFR shows no `jdk.VirtualThreadPinned` events above the threshold under the production-like load (CMP-05) | pinning events appear |
| Is a `ThreadLocal`-heavy library in use? | its behaviour was tested on virtual threads | unknown |
| Operational readiness | thread-dump procedure moved to the JSON format, dashboards read pool pending | team relies on `Thread.print` only |

Evidence required before switching: p95 and error rate not worse in V2 than V1 under the Week 02 profiles ([11-PERFORMANCE.md](11-PERFORMANCE.md)); pool pending and lane counters visible; no pinning. Reversal condition: any pinning event on a hot path, or a rise in p99 with idle CPU.

### 2.8 Counterexamples (where the prediction fails)

1. Thread-bound service: if the work were 50 ms of blocking calls to a slow remote HTTP service with no pool in the way and Tomcat limited to 10 threads, virtual threads would raise throughput roughly 5x. The lab cannot show this because the only remote resource is the connection pool.
2. A pool larger than the thread count: with pool 20 and `--tomcat-threads 10`, platform threads are the limit and virtual threads would raise throughput up to the pool bound. Variant V4 with `--pool 20` demonstrates it (not in the default list).
3. Pinned monitor: virtual threads can be slower than platform threads when blocking happens inside `synchronized` (CMP-05).
4. JDK 24 and later (JEP 491) removed monitor pinning; the pinning half of this decision changes on a newer JDK. The project requires exactly Java 21 (`require_java21`).

### 2.9 Threats to validity

- The generator, the JVM, Docker's VM and PostgreSQL share one machine (CAPACITY_MODEL section 14); rejected requests are cheap, so a closed 50-user generator can saturate a core with 503 answers and distort both arms equally.
- JIT: each arm is a new JVM; 2 s of warm-up is short. Repeat and alternate.
- `percentiles_optimistic=true` appears when timeouts or drops occurred; percentiles then understate reality.
- The fixed offsets in the scenarios (17 section 8 item 20) can fall outside the load window on a slow machine; for manual runs sample `stats` and `db.sh activity` at the middle of the window.
- Boot 4 / Spring 7 behaviour of `spring.threads.virtual.enabled`, and the Tomcat executor it selects, is UNVERIFIED (17 section 8 item 29, checks C-06 and C-11).
- `--carriers` is not used in this comparison; the default scheduler size depends on the machine's core count and is a hidden variable (record `Runtime.availableProcessors` from the mode file or the log).

---

## 3. CMP-02: bounded versus unbounded admission

Decision record: [adr/ADR-010-bounded-admission-lanes.md](adr/ADR-010-bounded-admission-lanes.md), related [adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md). Scenario S02-07.

### 3.1 Alternatives

| Alternative | Behaviour at overload | Latency of rejected requests | Protects checkout | Implemented |
|---|---|---|---|---|
| Bounded lanes (default, `AdmissionGate` BOUNDED) | admits `maxConcurrent`, queues at most `maxQueue` for at most `maxWaitMs` (also capped by the remaining deadline), else 503 `admission_rejected` with `Retry-After: 1` | milliseconds | yes: reads cannot consume checkout permits | yes |
| Unbounded (lab only, `--unbounded`) | admits everyone; only HikariCP limits connections, waits end with 503 `db_busy` after 1000 ms | about `connection-timeout` | no: checkout competes with reads for the same pool | yes (lab) |
| Only the pool bounds (no lane) | identical to unbounded | as above | no | same as unbounded |
| Gateway rate limit or waiting room (not run) | rejected before reaching the service | sub-millisecond at the edge | yes | Week 15 |
| Adaptive concurrency (not run) | limit tuned from observed latency | milliseconds | yes | Week 12 |

### 3.2 Runnable variants and exact commands

Workload: `/lab/hold?ms=200`, 100 closed users, pool 10 (ceiling 50 per second by the pool, 20 per second by a lane of 4 permits).

| Variant | Commands | Purpose |
|---|---|---|
| V1 bounded | `bash scripts/start.sh --lab --pool 10`<br>`bash scripts/seed.sh --stock 3` and `curl -sS -X PUT http://127.0.0.1:20201/carts/S001/items/PHONE-001 -H 'Content-Type: application/json' --data '{"qty":1}'`<br>`OUT="$(bash scripts/load.sh --name cmp02-v1 -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 100 --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label cmp02-v1)"; summ "$OUT"` | S02-07 bounded arm. |
| V1 probe (during the load, from a second terminal, about 6 s in) | `curl -sS -o /dev/null -w '%{http_code} %{time_total}\n' -X POST http://127.0.0.1:20201/checkout/S001/reserve -H 'Idempotency-Key: cmp02-co-v1-0001' --data-binary ''` and `stats` | Checkout during overload; lane and pool gauges. |
| V2 unbounded | `bash scripts/stop.sh`, then `bash scripts/start.sh --lab --pool 10 --unbounded`, then the same seed, cart, load (`--name cmp02-v2 --label cmp02-v2`) and probe (`Idempotency-Key: cmp02-co-v2-0001`) | S02-07 unbounded arm. |
| V3 bounded, read lane widened to the pool | `PHONERUSH_ADMISSION_READ_MAX_CONCURRENT=10 PHONERUSH_ADMISSION_READ_MAX_QUEUE=8 bash scripts/start.sh --lab --pool 10` (the lane variables are not `start.sh` flags; they reach the JVM through the inherited environment and relaxed binding, verify on the Mac, check C-19) | Separates "bounded" from "lane smaller than the pool": here the lane no longer limits below the pool. |
| V4 bounded, short wait | `PHONERUSH_ADMISSION_READ_MAX_WAIT_MS=100 bash scripts/start.sh --lab --pool 10` | Shows the cost of waiting: a shorter wait rejects more and lowers tail latency of admitted requests. |
| V5 open model, below capacity | bounded and unbounded arms with `--rate 15` instead of `--users 100` (`bash scripts/load.sh --name cmp02-v5 -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --rate 15 --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label cmp02-v5`) | Below the lane ceiling of 20 per second both modes should serve almost everything; shows that bounding costs nothing when there is no overload. |
| V6 open model, above capacity | `--rate 100` with `--max-inflight 256` | The generator keeps offering 100 per second; unbounded queueing becomes visible as `db_busy` and growing latency, and the generator reports `dropped` if it cannot keep up. |
| V7 scenario | `bash scripts/run-scenario.sh S02-07` | Scripted; asserts that during the bounded phase the checkout returns 201, that a refused checkout is never `admission_rejected`, recovery and INV-STOCK; the direction checks are reported only. |

### 3.3 Equivalent requirement and workload

- Same endpoint, hold, pool (10), user count (100), duration (15 s after 2 s warm-up) and checkout probe; the only difference is `phonerush.admission.mode`.
- The probe is the same request (`POST /checkout/S001/reserve` with a distinct idempotency key per arm) sent about 6 s into the load.
- Equivalence caveat: the arms are not equivalent in what they serve. Bounded mode deliberately refuses work; "same requirement" here means the same offered load and the same correctness invariants (INV-STOCK, no 5xx other than 503), not the same success count.

### 3.4 Semantic differences

| Aspect | Bounded | Unbounded |
|---|---|---|
| Rejection code | 503 `admission_rejected` + `Retry-After: 1`, in milliseconds | 503 `db_busy` + `Retry-After: 1`, after the 1000 ms connection timeout |
| Where the queue is | semaphore wait (at most 8 requests, at most 500 ms) | HikariCP's handoff queue (unbounded by count, bounded per request by 1000 ms) |
| Visible counters | `/admin/stats`: `inflight`, `waiting`, `peakWaiting`, `admitted`, `rejectedQueueFull`, `rejectedWaitTimeout` | `/admin/stats`: pool `pending` |
| Deadline interaction | wait is `min(maxWaitMs, remaining deadline)`; a spent deadline gives 504 before any work | deadline checked once at entry |
| Fairness | fair semaphore, roughly arrival order; a request that finds a free permit skips the queue | Hikari's own handoff order |
| Capacity of the protected resource | at most lane permits / hold time (here 20 per second for reads) | at most pool / hold time (50 per second) |
| Checkout isolation | separate lane: reads cannot take checkout permits; checkout still needs a pool connection | none |

### 3.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-02-1 | Bounded (V1): most of the 100 users are rejected with 503 `admission_rejected`; the 503 share of completed responses is at least 0.8. | MEDIUM |
| P-02-2 | Bounded p95 is far below unbounded p95 (S02-07 prints `predicted_bounded_p95_lower_than_unbounded=true`); bounded p95 under 300 ms, unbounded p95 near 1000 to 1300 ms. | MEDIUM |
| P-02-3 | Bounded `ok_per_s` is at most 20 (lane 4 / 0.2 s) and unbounded `ok_per_s` is at most 50 (pool 10 / 0.2 s); unbounded serves more successful holds per second than bounded. | MEDIUM |
| P-02-4 | The checkout probe during bounded overload returns 201 in well under 500 ms (the lane is separate and at most 4 of 10 pool connections are held by reads). | MEDIUM |
| P-02-5 | The checkout probe during unbounded overload is slower than the bounded one or returns 503 `db_busy` (S02-07 prints `predicted_unbounded_checkout_slower_than_bounded`). | LOW |
| P-02-6 | `db.sh activity` never shows more than 10 application sessions in either arm; `stats` in the unbounded arm shows pool `pending` above 0 (tens). | HIGH for the first part, MEDIUM for the second |
| P-02-7 | V3 (lane widened to 10) behaves like unbounded in throughput (about 50 per second) but still rejects after 8 queued and 500 ms. | LOW |
| P-02-8 | V5 (15 per second): both modes serve at least 90 percent with status 200 and p95 under 300 ms. | MEDIUM |
| P-02-9 | After the load the service recovers: `GET /products/PHONE-001` answers 200 within a few seconds in both arms; INV-STOCK holds (`inv_stock_ok=true`). | HIGH |

Reasoning for P-02-3 (ILLUSTRATIVE): with 4 read permits and a 200 ms hold, at most 4 / 0.2 = 20 reads complete per second regardless of the pool; the unbounded arm lets 10 holds proceed in parallel, 10 / 0.2 = 50 per second. Bounding therefore trades a lower ceiling for protected latency and protected checkout capacity: it is a choice of what to sacrifice, not a free win.

### 3.6 Results (blank)

| Run | Variant | Mode | Model | ok_per_s | 503 share | p50 (ms) | p95 (ms) | p99 (ms) | max (ms) | Checkout probe (status, seconds) | max app connections | Pool pending (peak seen) | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | V1 | bounded | 100 users |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | V2 | unbounded | 100 users |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | V2 | unbounded | 100 users |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | V1 | bounded | 100 users |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 5 | V5 | bounded | open 15 per s |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 6 | V5 | unbounded | open 15 per s |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 7 | V6 | bounded | open 100 per s |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 8 | V6 | unbounded | open 100 per s |  |  |  |  |  |  |  |  |  | NOT EXECUTED |

Lane counters (blank, from `/admin/stats` at the end of each arm):

| Run | `admitted` | `rejectedQueueFull` | `rejectedWaitTimeout` | `peakWaiting` | Status |
|---|---|---|---|---|---|
| bounded |  |  |  |  | NOT EXECUTED |

### 3.7 Decision criteria

| Question | Bound (default) when | Leave unbounded when |
|---|---|---|
| Is there a latency SLO? | always: wait must be shorter than the SLO budget (the 500 ms wait already exceeds a 300 ms read SLO, see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section 3) | never in production |
| Is checkout revenue-critical? | yes: separate lane with permits sized from the pool and the checkout hold time | only in a lab demonstrating failure |
| Is the lane smaller than the pool? | deliberate: the remaining connections are headroom for checkout | accidental: a lane of 4 on a pool of 10 caps reads at 40 percent of what the pool could serve |
| Does the client retry? | yes, with `Retry-After` honoured and jitter: rejection is cheap | clients retry immediately: rejection amplifies load (CAPACITY_MODEL section 3.5) |

Evidence required: rejection rate and p95 of admitted requests at the planned peak from [11-PERFORMANCE.md](11-PERFORMANCE.md); `rejectedWaitTimeout` versus `rejectedQueueFull` ratio (queue sized right if timeouts dominate, too small if queue-full dominates). Reversal condition: rejection rate above the error budget at the planned (not overload) peak means the lane is undersized, not that bounding is wrong.

### 3.8 Counterexamples

1. A lane that is too small rejects healthy load: at 30 reads per second of 200 ms holds (below the pool's 50 per second) a lane of 4 (ceiling 20) rejects a third of them. Bounded admission needs sizing from Little's Law, not a default.
2. When the downstream is fast (1 ms holds) the lane is never the limit and bounded and unbounded are indistinguishable (V5 shows the shape).
3. A rejected request that the client retries instantly makes total attempts larger than the unbounded arm would have seen.
4. Rejecting by lane does not help if the scarce resource is not behind the lane (the expiry worker takes pool connections outside the lanes, 17 section 8 item 26).

### 3.9 Threats to validity

- Closed model hides overload: when the server rejects quickly the same 100 users loop at very high rates, which burns generator and server CPU; compare with the open model (V5, V6).
- The 6-second probe offset is a fixed sleep (17 section 8 item 20); sample the lanes when `stats` shows `inflight` at the maximum.
- `PHONERUSH_ADMISSION_*` variable names for the V3 and V4 lines follow relaxed binding of `phonerush.admission.read.max-concurrent` and are UNVERIFIED (C-19 verifies the admin token only); check `stats` for `maxConcurrent` before reading V3 or V4.
- Docker Desktop's VM scheduling adds jitter to a 200 ms hold of the order of milliseconds, small against the hold but not against the 500 ms wait.

---

## 4. CMP-03: HikariCP pool sizes 2, 5 and 10

Decision record: [adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md). Scenario S02-06.

### 4.1 Alternatives

| Alternative | Concurrency at the database | Connection cost | Notes |
|---|---|---|---|
| Pool 2 | 2 | 2 backends | Reproduces saturation at laptop scale; ceiling 10 per second at 200 ms. |
| Pool 5 | 5 | 5 backends | Ceiling 25 per second. |
| Pool 10 (default) | 10 | 10 backends | Ceiling 50 per second; two replicas already use 20 of 100 `max_connections`. |
| Large pool (50, 100) (not run, ESTIMATE only) | up to 50 or 100 | one backend process each, several MB each, ESTIMATE | More than the container's 512 MB comfortably supports once work memory is used; adds contention rather than capacity when the database is CPU bound. |
| Dynamic sizing (Hikari min < max) (not run) | varies | connections created on demand | The project fixes min = max (`--pool N` sets both) for predictable behaviour; 17 section 8 item 28 notes the `minimum-idle` capping subtlety. |
| External pooler (PgBouncer) (not run) | many clients, few backends | pooler hop | Needed before adding replicas (19 section 5). |

### 4.2 Runnable variants and exact commands

`--unbounded` is used so that only the pool limits concurrency; with the default read lane of 4 permits, pools of 5 and 10 could never be used by `/lab/hold`, which is itself a lesson in layered limits (variant V4).

| Variant | Commands | Purpose |
|---|---|---|
| V1 pool 2 | `bash scripts/start.sh --lab --unbounded --pool 2`<br>`OUT="$(bash scripts/load.sh --name cmp03-p2 -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 50 --duration 12 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label cmp03-p2)"; summ "$OUT"`<br>`bash scripts/db.sh activity` (during the load), `bash scripts/stop.sh` | S02-06 phase 1. |
| V2 pool 5 | the same with `--pool 5`, `--name cmp03-p5` | S02-06 phase 2. |
| V3 pool 10 | the same with `--pool 10`, `--name cmp03-p10` | S02-06 phase 3. |
| V4 bounded lane, pool 10 | `bash scripts/start.sh --lab --pool 10` (no `--unbounded`), same load | Demonstrates that the read lane (4) caps `/lab/hold` below what a pool of 10 could serve. |
| V5 hold time 50 ms | pools 2, 5, 10 with `--path '/lab/hold?ms=50'` | Ceilings 40, 100, 200 per second; tests the "halve the hold, double the bound" rule. With 50 users the generator or Tomcat may become the limit at pool 10; check `generator_max_lag_ms` (open model) or lower `--users`. |
| V6 ceiling arithmetic | `java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool 5 --hold-ms 200 --concurrency 50` (also `--pool 2` and `--pool 10`) | Prints `ideal_max_tps` and the wave model of the wait (ILLUSTRATIVE). |
| V7 pool gauges | `stats` during each load | `pool.active`, `idle`, `pending`, `total`, `max`. |
| V8 scenario | `bash scripts/run-scenario.sh S02-06` | Scripted three-phase sweep; asserts the 1.5 x ceiling, sessions at most the pool, no unexpected statuses; reports `predicted_throughput_rises_with_pool`. |
| V9 real read path | pools 2, 5, 10 with `--path '/products/PHONE-001?holdMs=200'` | The same sweep through `ProductService`. |

### 4.3 Equivalent requirement and workload

- Same endpoint, hold (200 ms), users (50), warm-up (2 s), measured window (12 s), `--unbounded`, JVM heap (512 MB) and thread model (platform).
- The only variable is `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE` and `..._MINIMUM_IDLE` (both set by `--pool N`).
- The workload consumes no database CPU (`pg_sleep`), so differences are pure connection-hold effects.

### 4.4 Semantic differences

| Aspect | Small pool | Large pool |
|---|---|---|
| Throughput bound (hold-bound workload) | pool / hold, low | pool / hold, high |
| Behaviour when the database is the saturated resource | queueing happens in the pool (cheap, visible as `pending`) | queueing happens inside PostgreSQL (more backends, lock and cache contention), where it is expensive and less visible |
| Rejection style | many `db_busy` after 1000 ms | few `db_busy` |
| Connection budget | 2 backends per replica | 10 per replica; replicas x pool must stay under `max_connections` (100) minus headroom ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section 5) |
| Idle connections | `minimum-idle` = pool: all connections open from start-up, so `app_connections` reads the pool size even without load | same |
| Failure isolation | one slow query can hold half the pool | one slow query holds a tenth |

### 4.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-03-1 | `ok_per_s` rises monotonically with the pool: roughly 8 to 10 (pool 2), 20 to 25 (pool 5), 40 to 50 (pool 10), always at or under the ceilings 10, 25, 50 (the scenario asserts at most 1.5 x ceiling). | MEDIUM |
| P-03-2 | The ratio of throughput between pool 5 and pool 2 is between 2 and 3 (ideal 2.5); between pool 10 and pool 5 between 1.6 and 2.2 (ideal 2.0). | MEDIUM |
| P-03-3 | The 503 share falls as the pool grows: above 0.9 (pool 2), above 0.6 (pool 5), below 0.5 (pool 10). | LOW |
| P-03-4 | `max_app_connections` sampled by `db.sh activity` equals the pool size in every phase (never above). | HIGH |
| P-03-5 | p95 latency of completed requests is close to 1000 ms in the small pools (requests time out after the 1000 ms connection timeout) and lower at pool 10. | LOW |
| P-03-6 | V4 (bounded lane, pool 10) yields `ok_per_s` of at most 20, not 40 to 50: the lane, not the pool, is the limit. | MEDIUM |
| P-03-7 | V5 (hold 50 ms) multiplies each ceiling by 4 but measured gains are smaller at pool 10 because the generator, Tomcat and the machine become the limit. | LOW |
| P-03-8 | S02-06 prints `predicted_throughput_rises_with_pool=true` and `scenario_result=PASS`. | MEDIUM |

Reasoning for P-03-3 (ILLUSTRATIVE): with 50 closed users, `pool` connections hold and `50 - pool` wait. Average wait for a connection in a saturated closed system is about (50 - pool) x 0.2 s / pool: 19.2 s (pool 2), 1.8 s (pool 5), 0.8 s (pool 10). Waits above the 1.0 s connection timeout become `db_busy`, so pools 2 and 5 time out most waiters and pool 10 serves most of them, the 503 share falling as the pool rises.

### 4.6 Results (blank)

| Run | Variant | Pool | Hold (ms) | ceiling (per s) | ok_per_s | ok_per_s / ceiling | 503 share | p95 (ms) | p99 (ms) | max app connections | Pool pending (peak) | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | V1 | 2 | 200 | 10 |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | V2 | 5 | 200 | 25 |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | V3 | 10 | 200 | 50 |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | V3 | 10 | 200 | 50 |  |  |  |  |  |  |  | NOT EXECUTED |
| 5 | V2 | 5 | 200 | 25 |  |  |  |  |  |  |  | NOT EXECUTED |
| 6 | V1 | 2 | 200 | 10 |  |  |  |  |  |  |  | NOT EXECUTED |
| 7 | V4 | 10 (bounded lane) | 200 | 20 (lane) |  |  |  |  |  |  |  | NOT EXECUTED |
| 8 | V5 | 2 | 50 | 40 |  |  |  |  |  |  |  | NOT EXECUTED |
| 9 | V5 | 5 | 50 | 100 |  |  |  |  |  |  |  | NOT EXECUTED |
| 10 | V5 | 10 | 50 | 200 |  |  |  |  |  |  |  | NOT EXECUTED |

### 4.7 Decision criteria

| Question | Larger pool when | Smaller pool or different fix when |
|---|---|---|
| Is `pending` above 0 for long while database CPU and lock waits are low? | the pool is the bottleneck: raise it, within the connection budget | the database is busy: raise nothing; shorten the transaction first |
| Is hold time reducible? | not needed | shorten it (index, remove work from the transaction, payment outside the transaction as ADR-015) before touching the pool: halving hold time doubles the bound |
| Replica count | budget: replicas x pool + workers + admin headroom at most 100 | otherwise add a pooler |
| Spiky load | bounded admission in front, pool sized to the steady need | an oversized pool to absorb spikes only moves the queue into PostgreSQL |

Evidence required: measured saturation point of PostgreSQL (the pool size at which throughput stops rising), not a guess; the CPU rule of thumb in ADR-008 (a small multiple of the core count) is a starting point to measure from.

### 4.8 Counterexamples

1. Database CPU bound: if each transaction needs 2 ms of CPU and the database has 2 cores, the CPU bound is 2 / 0.002 = 1000 per second; a pool of 100 with 10 ms holds (bound 10,000) buys nothing and raises W (CAPACITY_MODEL section 4.3). The lab's `pg_sleep` cannot show this; `bash scripts/db.sh plan` and `pg_stat_statements` are the tools for a real statement.
2. Lock contention on one row: the hot SKU row serialises all checkouts at one update per row-lock hold time regardless of pool size (CAPACITY_MODEL section 7.4).
3. Pool 2 can beat pool 10 on tail latency when the database degrades under concurrency (more contention per statement); not reproducible with `pg_sleep`.
4. A pool smaller than the lane permits plus the expiry worker starves checkout (17 section 8 item 26).

### 4.9 Threats to validity

- The load generator needs CPU: at `--users 50` with fast 503 answers it can lag; `generator_max_lag_ms` is printed only in the open model. Prefer a lower user count when `percentiles_optimistic=true`.
- `minimum-idle` above `maximum-pool-size` for `--pool 2` relies on Hikari capping it (17 section 8 item 28); `start.sh --pool` sets both, so the lab avoids the issue; hand-set properties may not.
- Sampling `db.sh activity` four or five times at one-second intervals can miss the peak; the maximum sampled value is a lower bound of the true maximum.
- Hikari 7 metric and MXBean behaviour (UNVERIFIED, 17 section 8 item 29, check C-05) affect `stats`.

---

## 5. CMP-04: slow SQL and pool timeout

Decision records: [adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md), [adr/ADR-011-deadlines-and-cancellation.md](adr/ADR-011-deadlines-and-cancellation.md), [adr/ADR-015-payment-simulated-outside-the-transaction.md](adr/ADR-015-payment-simulated-outside-the-transaction.md). Scenario S02-08.

### 5.1 Alternatives (how to contain one slow statement pattern)

| Alternative | What it bounds | Cost | Implemented |
|---|---|---|---|
| Nothing (slow statement runs to completion) | nothing | connections held for the full duration | `/lab/slow?ms=1500` without `deadlineMs` |
| Statement timeout (server-side, SQLSTATE 57014) | how long one statement may hold a connection | the work is lost and the caller sees 504 | `/lab/slow?...&deadlineMs=N` (`SET LOCAL statement_timeout`); `spring.jdbc.template.query-timeout=2s` for `JdbcTemplate` statements outside a transaction |
| Transaction timeout (Spring) | the whole transaction (also becomes the statement timeout inside it) | same | `TransactionTemplate.setTimeout(5)` in checkout and expiry, 10 s on read-only holds |
| Connection timeout (Hikari, 1000 ms) | how long a caller waits for a connection | callers fail with 503 `db_busy` | default |
| Admission lane in front | how many requests may try | rejection with 503 `admission_rejected` | default |
| Role-level `statement_timeout`, `lock_timeout` (not run) | a database-side backstop independent of the application | a role setting to manage | pending, see 12-SECURITY and ADR-011 |
| Fix the query (index, shape) | the cause | engineering time | outside the lab (use `db.sh plan`) |

### 5.2 Runnable variants and exact commands

Workload: pool 2, 8 closed users, bounded lanes (the S02-08 configuration). With pool 2 and hold 1500 ms the ceiling is 2 / 1.5 = 1.3 successful holds per second.

| Variant | Commands | Purpose |
|---|---|---|
| V1 saturation, no protection | `bash scripts/start.sh --lab --pool 2`<br>`bash scripts/seed.sh --stock 3`<br>`OUT="$(bash scripts/load.sh --name cmp04-v1 -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=1500' --users 8 --duration 12 --warmup 1 --timeout-ms 10000 --expect-statuses 200,503 --label cmp04-v1)"; summ "$OUT"` | S02-08. |
| V1 evidence (a second terminal, 3 to 8 s into the load) | `bash scripts/db.sh activity`, `bash scripts/db.sh locks`, `stats`, `for i in 1 2 3 4 5 6; do curl -sS -o /dev/null -w '%{http_code} %{time_total}\n' http://127.0.0.1:20201/products/PHONE-001; done` | Pool saturation seen from the database and from the API. |
| V1 checkout probe | `curl -sS -X PUT http://127.0.0.1:20201/carts/S001/items/PHONE-001 -H 'Content-Type: application/json' --data '{"qty":1}'`, then `curl -sS -w '\n%{http_code} %{time_total}\n' -X POST http://127.0.0.1:20201/checkout/S001/reserve -H 'Idempotency-Key: cmp04-co-0001' --data-binary ''` during the load | Own lane: 201 or a clean 503 `db_busy`, never `admission_rejected`. |
| V2 statement timeout shorter than the hold | `OUT="$(bash scripts/load.sh --name cmp04-v2 -- --base http://127.0.0.1:20201 --path '/lab/slow?ms=1500&deadlineMs=500' --users 8 --duration 12 --warmup 1 --timeout-ms 10000 --expect-statuses 200,503,504 --label cmp04-v2)"; summ "$OUT"` | The same slow SQL, cancelled by the server after 500 ms: each connection is held at most 500 ms. Every answer is 504 or 503; none is 200. |
| V3 shorter slow query (below the connection timeout) | the V1 load with `ms=600` (ceiling 2 / 0.6 = 3.3 per second) | A hold of 600 ms: a waiter queued behind one holder waits at most 600 ms, under the 1000 ms connection timeout, so fewer `db_busy`. |
| V4 same hold, bigger pool | `bash scripts/start.sh --lab --pool 4`, V1 load | Pool 4 halves the saturation at the same hold (ceiling 2.7 per second). |
| V5 longer connection timeout | `SPRING_DATASOURCE_HIKARI_CONNECTION_TIMEOUT=3000 bash scripts/start.sh --lab --pool 2`, V1 load (verify the effective value in the log, check C-13) | Waiters wait 3 s instead of 1 s: fewer `db_busy`, slower failures, more requests alive at once. |
| V6 recovery | after any of the above: `for i in 1 2 3 4 5 6 7 8 9 10; do curl -sS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:20201/products/PHONE-001; sleep 1; done`, then `bash scripts/db.sh activity` | A leak would not recover; a healthy pool answers 200 and `pg_sleep_sessions=0` once the holders finish. |
| V7 scenario | `bash scripts/run-scenario.sh S02-08` | Asserts the saturation signals (a 503 during the load or `db_busy` in probe reads), at least one `pg_sleep` session visible in the database, sessions at most the pool, a checkout that is 201 or a clean 503/504, recovery and a post-recovery checkout of 201, INV-STOCK. |

### 5.3 Equivalent requirement and workload

- Same pool (2), users (8), bounded lanes, window (12 s after 1 s warm-up).
- V1 and V2 hold the connection for different times by design; they are the same slow statement (`pg_sleep`) with and without a server-side limit, so the comparison is "what does a statement timeout change", not "which is faster".
- Success is not comparable across V1 and V2 (200 versus 504); compare connection occupancy (`pg_sleep_sessions`, `app_connections`), `db_busy` counts and time to recover.

### 5.4 Semantic differences

| Aspect | No protection | Statement timeout | Connection timeout only |
|---|---|---|---|
| Caller sees | 200 after the full hold, or 503 `db_busy` if no connection within 1000 ms | 504 `deadline_exceeded` after the limit (SQLSTATE 57014 on the server) | 503 `db_busy` |
| Server-side work | runs to completion | cancelled; transaction rolled back | the waiter never started |
| Connection occupancy | the full hold | at most the limit | not applicable |
| Idempotency risk | none for reads | a cancelled write is rolled back, so a retry is safe; a payment call is not part of the transaction (ADR-015) | none |
| Where configured | nowhere | `deadlineMs` (lab), `query-timeout` 2 s (outside transactions), `TransactionTemplate` timeouts | `connection-timeout=1000` |

Important detail from the code (17 section 8 item 3): inside a `TransactionTemplate` Spring applies the remaining transaction time as the statement timeout, which overrides `spring.jdbc.template.query-timeout`; read-only transactions were given 10 s so that `holdMs` up to 5000 works. The 2 s default therefore does NOT cut a `/lab/hold` or a `holdMs` request.

### 5.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-04-1 | V1: `pg_sleep_sessions` sampled during the load is 1 or 2; `app_connections` never exceeds 2. | HIGH |
| P-04-2 | V1: `status_503` is greater than 0 (S02-08 asserts at least one 503 in the load or `db_busy` in the probe reads) and the probe reads show a mix of 200, `db_busy` and `admission_rejected`. | HIGH |
| P-04-3 | V1: `ok_per_s` is at most 1.3 (2 / 1.5) and most of the 8 users are rejected quickly. | MEDIUM |
| P-04-4 | V1 checkout probe: 201 or a clean 503 `db_busy`/504, never `admission_rejected` (separate lane). | HIGH for the never, MEDIUM for 201 |
| P-04-5 | V2: all answers are 504 or 503; `status_200` is 0; `pg_sleep_sessions` is lower on average than in V1 because each statement lasts 500 ms instead of 1500 ms; `db_busy` is rarer than in V1. | MEDIUM |
| P-04-6 | V3 (600 ms): fewer 503 than V1; `ok_per_s` at most 3.3. | MEDIUM |
| P-04-7 | V5 (3 s connection timeout): fewer `db_busy` than V1, but the failures that remain take about 3 s and p95 is higher. | MEDIUM |
| P-04-8 | V6: within a few seconds after the load ends the service answers 200 and `pg_sleep_sessions=0` (no leak). | HIGH |
| P-04-9 | `log_min_duration_statement=250` writes the 1500 ms `pg_sleep` statements to the database log (`docker logs phonerush-w02-db`). | MEDIUM |

### 5.6 Results (blank)

| Run | Variant | Pool | Hold or limit | status_200 | status_503 | status_504 | `db_busy` seen in probe reads (of 6) | max `pg_sleep` sessions | max app connections | Checkout probe | Seconds to recover | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | V1 | 2 | 1500 ms |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | V2 | 2 | 1500 ms, limit 500 ms |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | V3 | 2 | 600 ms |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | V4 | 4 | 1500 ms |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 5 | V5 | 2 | 1500 ms, connection timeout 3000 ms |  |  |  |  |  |  |  |  | NOT EXECUTED |

### 5.7 Decision criteria

| Question | Add a statement timeout when | Do something else when |
|---|---|---|
| Can one query pattern hold connections for seconds? | always, shorter than the request deadline | the pattern is fixable by an index: fix it |
| Is the work idempotent and retryable? | yes, the cancelled statement rolled back | a side effect lives outside the transaction (payment): never cancel mid-call, design the compensation |
| Pool saturated by many fast queries? | no: a timeout does not help; size pool and shorten hold | yes: bounded admission |
| Alert | pool pending above 0 for more than a few seconds; `log_min_duration_statement` hits | none of these exist |

Evidence required: `pg_stat_statements` ranking and the `db.sh plan` output for the suspect statement; the time-to-recover after the slow work ends.

### 5.8 Counterexamples

1. A statement timeout shorter than the normal tail (p99) of a legitimate query converts healthy requests into 504: V2 shows the price, every request fails.
2. A lock wait is not a slow statement: `lock_timeout` (not set in the lab) is the control, and a request blocked on a lock holds a connection while doing no work (17 section 8 item 18 describes a lock-order deadlock mapped to 503).
3. When the connection timeout is longer than the client's own timeout, the server keeps queueing requests nobody waits for (V5 with a 1 s client timeout).
4. A real slow statement burns database CPU and I/O; `pg_sleep` does not, so V1 understates the damage to other queries.

### 5.9 Threats to validity

- `pg_stat_activity` columns and the `PgSleep` wait event name are checked by C-10; the `pg_sleep_sessions` key relies on the query text containing `pg_sleep`.
- The probe reads run for about 6 seconds against a pool whose state changes every 1.5 s; counts are small and noisy.
- `SPRING_DATASOURCE_HIKARI_CONNECTION_TIMEOUT` reaching Hikari is UNVERIFIED (C-13).
- The 1500 ms hold with a 1000 ms connection timeout is deliberately chosen to produce `db_busy`; a different pair changes the picture.

---

## 6. CMP-05: `synchronized` pinning versus `ReentrantLock`

Decision records: [adr/ADR-009-platform-threads-default-virtual-threads-switch.md](adr/ADR-009-platform-threads-default-virtual-threads-switch.md). Scenario S02-09.

### 6.1 Alternatives

| Alternative | Behaviour of a virtual thread that blocks while holding it (Java 21) | Notes |
|---|---|---|
| `synchronized` block around a blocking call | the virtual thread is pinned: it keeps its carrier thread while blocked | `/lab/pin`; the carrier cannot run anything else |
| `ReentrantLock` (or other `java.util.concurrent` lock) around the same call | the virtual thread unmounts while blocked; the carrier is free | `/lab/nopin`; `lockInterruptibly` and `unlock` in a `finally` |
| No lock at all (restructure so nothing blocks inside) | not applicable | The best fix when possible. |
| Platform threads | pinning is irrelevant: the thread is the OS thread | baseline arm V4 |
| Newer JDK (24 and later, JEP 491) (not run) | monitors no longer pin | Outside the project's required Java 21. |
| More carriers (`--carriers N`) | masks the problem by providing more carriers | V5; not a fix |

### 6.2 Runnable variants and exact commands

Workload: 20 concurrent requests, each waits 300 ms inside the lock (a striped monitor or lock per request, so there is no contention between requests, only the pinned wait). With 2 carriers the predicted wall time of the pinned variant is ceil(20 / 2) x 0.3 s = 3.0 s, against about 0.3 to 0.6 s unpinned.

| Variant | Commands | Purpose |
|---|---|---|
| V1 virtual, 2 carriers, `ReentrantLock` | `bash scripts/start.sh --lab --vthreads --carriers 2 --unbounded --jfr .run/cmp05.jfr --trace-pinned`<br>`bash scripts/load.sh --name cmp05-warm -- --base http://127.0.0.1:20201 --path '/lab/nopin?ms=50' --users 5 --requests 10 --duration 15 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label cmp05-warm >/dev/null`<br>`OUT="$(bash scripts/load.sh --name cmp05-v1 -- --base http://127.0.0.1:20201 --path '/lab/nopin?ms=300' --users 20 --requests 20 --duration 30 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label cmp05-v1)"; summ "$OUT"` | S02-09 unpinned arm. |
| V2 virtual, 2 carriers, `synchronized` | same app instance, same line with `--path '/lab/pin?ms=300'`, `--name cmp05-v2 --label cmp05-v2` | S02-09 pinned arm. |
| V3 evidence | with V2 running as a 6 s load (`--users 20 --duration 6`), after 2 s: `bash scripts/thread-dump.sh --json`; afterwards `bash scripts/jfr.sh dump .run/cmp05-dump.jfr` and `bash scripts/jfr.sh pinned .run/cmp05-dump.jfr`; `grep -c onPinned .run/logs/phonerush.log` | Thread dump with carriers parked in the pinned frames, JFR event count (`virtual_thread_pinned_events=N`), and the `-Djdk.tracePinnedThreads=short` log lines. JFR files can contain the process environment (token, database password): `start.sh --jfr` switches the environment event off, `jfr.sh start` on a running JVM does not. Delete `.run/` when finished. |
| V4 platform threads (control) | `bash scripts/start.sh --lab --unbounded` (no `--vthreads`), then V1 and V2 load lines | Without virtual threads, pinned and unpinned variants should behave the same: both about 0.3 to 0.4 s. |
| V5 more carriers | `bash scripts/start.sh --lab --vthreads --carriers 8 --unbounded`, V2 load line | Predicted wall time ceil(20 / 8) x 0.3 = 0.9 s. |
| V6 carriers = 20 | `--carriers 20` (range 1..64), V2 load line | 20 / 20 = 1 wave, about 0.3 s: the pinning is hidden by capacity, not removed. |
| V7 scenario | `bash scripts/run-scenario.sh S02-09` | Asserts that the instance really runs 2 carriers and virtual threads, 20 answers of 200 per arm, a real thread dump, the JFR dump and a `pinned` count (even 0); reports the timing and the JFR event count without asserting them (17 section 8 item 21). |

### 6.3 Equivalent requirement and workload

- Same request count (20), same concurrency (20 users, one request each), same wait (300 ms), same JVM and carriers; only the locking primitive differs. Each request uses a different stripe (`stripe.getAndIncrement()` over 64 monitors or locks), so no request ever waits for another's lock: the only blocking is the sleep itself.
- Same answers: both return a small JSON object with the variant name, `ms` and `virtualThread`.
- The endpoints bypass the admission lanes, so `--unbounded` changes nothing for them; it is kept to match the scenario.

### 6.4 Semantic differences

| Aspect | `synchronized` | `ReentrantLock` |
|---|---|---|
| Carrier thread while blocked on Java 21 | held (pinned) | released |
| Interruptibility | no (`synchronized` entry is not interruptible) | `lockInterruptibly` |
| Fairness option | none | optional fair mode |
| Scope | lexical, released automatically | explicit `lock`/`unlock`, must be in `finally` |
| Diagnostics | `jdk.VirtualThreadPinned` event (threshold 20 ms by default), `-Djdk.tracePinnedThreads=short` | no pinned event |
| Condition waits | `Object.wait` pins on Java 21 | `Condition.await` does not |
| Other pinning causes | native frames (`native` methods) pin as well; JDBC drivers using `synchronized` internally can pin | not affected by this choice |

### 6.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-05-1 | V1 (nopin): the 20 requests finish in about 0.3 to 0.6 s; `max_ms` under 1000. | MEDIUM |
| P-05-2 | V2 (pin): about 3.0 s wall time (10 waves of 2); `max_ms` between 2500 and 4000. | MEDIUM (HIGH for the order of magnitude, LOW for the exact figure) |
| P-05-3 | S02-09 prints `predicted_pin_slower_than_nopin=true`. | MEDIUM |
| P-05-4 | JFR shows at least one `jdk.VirtualThreadPinned` event whose stack contains `LabController.pin` (on Java 21 only). | MEDIUM (event name and threshold are check C-06) |
| P-05-5 | The JSON thread dump lists virtual threads; the plain `Thread.print` shows two carrier threads (`ForkJoinPool-1-worker-1` and `-2`) parked inside `Thread.sleep` frames of the pinned requests. | LOW |
| P-05-6 | V4 (platform): pin and nopin both finish in about 0.3 to 0.4 s (200 Tomcat workers available). | MEDIUM |
| P-05-7 | V5 (8 carriers): pinned wall time about 0.9 s; V6 (20 carriers): about 0.3 to 0.4 s. | MEDIUM |
| P-05-8 | The CPU of the JVM stays low during V2 (carriers sleeping, not computing): latency with idle CPU is the symptom. | MEDIUM |
| P-05-9 | `trace_pinned_log_lines` is above 0 after V2 (cumulative over runs because the log file is appended). | LOW |

Reasoning for P-05-2 (ILLUSTRATIVE): T_pin = ceil(R / C) x w with R = 20 requests, C = 2 carriers and w = 0.3 s gives 10 x 0.3 = 3.0 s; T_nopin is about w plus scheduling overhead because all 20 virtual threads unmount while sleeping.

### 6.6 Results (blank)

| Run | Variant | Threads, carriers | Endpoint | measured_seconds | p50 (ms) | max (ms) | status_200 | JFR pinned events | Pinned log lines | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | V1 | virtual, 2 | nopin |  |  |  |  | not applicable |  | NOT EXECUTED |
| 2 | V2 | virtual, 2 | pin |  |  |  |  |  |  | NOT EXECUTED |
| 3 | V2 | virtual, 2 | pin |  |  |  |  |  |  | NOT EXECUTED |
| 4 | V1 | virtual, 2 | nopin |  |  |  |  | not applicable |  | NOT EXECUTED |
| 5 | V4 | platform | nopin |  |  |  |  | not applicable | not applicable | NOT EXECUTED |
| 6 | V4 | platform | pin |  |  |  |  | not applicable | not applicable | NOT EXECUTED |
| 7 | V5 | virtual, 8 | pin |  |  |  |  |  |  | NOT EXECUTED |
| 8 | V6 | virtual, 20 | pin |  |  |  |  |  |  | NOT EXECUTED |

### 6.7 Decision criteria

| Question | Replace `synchronized` when | Leave it when |
|---|---|---|
| Does the block contain blocking I/O, `sleep`, `wait` or a JDBC call, on Java 21, with virtual threads? | yes: use a `ReentrantLock` or restructure | the block is a pure in-memory update measured in nanoseconds |
| Does JFR show `jdk.VirtualThreadPinned` above the threshold on a hot path? | yes | no events under the production-like load |
| Can the JDK be upgraded to 24 or later? | the upgrade is planned: the pinning concern disappears for monitors (native frames still pin) | not applicable on Java 21 |
| Third-party code pins (a driver, a logging appender)? | upgrade the library or isolate the call on a bounded platform executor | no evidence |

Never respond by shrinking the carrier pool "to protect something" and do not hide pinning by raising `--carriers` without a measurement.

### 6.8 Counterexamples

1. Short critical sections: a `synchronized` block that updates a map in nanoseconds pins only nanoseconds; replacing it gains nothing and costs lock-handling code.
2. Contended `ReentrantLock` with a long wait queue is not faster than a contended monitor; it only avoids occupying a carrier while parked.
3. With platform threads (V4) the comparison is a tie, so the finding is specific to virtual threads on Java 21.
4. If the blocking call is native (a JNI call), switching the lock type does not unpin.

### 6.9 Threats to validity

- Only JFR event name `jdk.VirtualThreadPinned`, its 20 ms threshold, the `--carriers` scheduler flags and the `jfr print` layout parsed by `jfr.sh pinned` are version dependent (checks C-06, C-11, C-20).
- The first requests after a fresh JVM include class loading; the warm-up line discards it.
- On a machine with many cores the default scheduler would have more carriers; `--carriers 2` makes the effect visible and is an artificial setting.
- The load tool's `measured_seconds` includes the tail while in-flight requests finish; with `--requests 20` it approximates the wall time of the batch.
- `--trace-pinned` output goes to `.run/logs/phonerush.log`, which is cumulative across starts.

---

## 7. CMP-06: context propagation, naive versus wrapped

Decision records: [adr/ADR-011-deadlines-and-cancellation.md](adr/ADR-011-deadlines-and-cancellation.md), [adr/ADR-009-platform-threads-default-virtual-threads-switch.md](adr/ADR-009-platform-threads-default-virtual-threads-switch.md). Scenario S02-10 part A. Tests `RequestContextTest`.

### 7.1 Alternatives

| Alternative | Reaches work handed to another thread? | Risk | Implemented |
|---|---|---|---|
| Plain `ThreadLocal` (the request context) with a naive hand-off | no | the helper thread logs `none`; the deadline is lost | `/lab/context` (naive arms) |
| `RequestContext.wrap(Runnable)` / `wrapSupplier(Supplier)` | yes: captures the context on the calling thread and re-binds it on the executing thread, restoring the previous value afterwards | must be remembered at every hand-off | `/lab/context` (wrapped arms) |
| `InheritableThreadLocal` (not run) | only for threads created by the request thread; never for pooled threads | stale context on reused pool threads | not used |
| `ScopedValue` (not run) | with structured concurrency | preview feature in Java 21, so deliberately not used | not used |
| Micrometer context-propagation or OpenTelemetry context (not run) | wrappers and instrumented executors | a dependency, configuration | pending, production adaptation |
| Pass the context explicitly as a parameter (not run) | yes | verbose | possible for small call trees |

### 7.2 Runnable variants and exact commands

| Variant | Commands | Purpose |
|---|---|---|
| V1 platform request thread | `bash scripts/start.sh --lab`<br>`curl -sS -H 'X-Request-Id: cmp06-trace-0001' http://127.0.0.1:20201/lab/context` | The JSON `{"requestThread","naivePlatform","wrappedPlatform","naiveVirtual","wrappedVirtual"}`. |
| V2 virtual request thread | `bash scripts/stop.sh`, `bash scripts/start.sh --lab --vthreads`, the same `curl` | The request itself runs on a virtual thread; the answer should be unchanged. |
| V3 without a supplied id | the same `curl` without the header | A UUID is generated and echoed in the `X-Request-Id` response header (`curl -sS -D - -o /dev/null ...`). |
| V4 invalid id | `curl -sS -D - http://127.0.0.1:20201/lab/context -H 'X-Request-Id: bad id!'` | Only 1..64 characters of `[A-Za-z0-9_-]` are accepted; otherwise a UUID replaces the value (log-forging protection). |
| V5 deadline header survives the wrap | `curl -sS -H 'X-Deadline-Ms: 5000' http://127.0.0.1:20201/lab/context` | A valid deadline (1..30000) is accepted; `X-Deadline-Ms: 0` or `x` returns 400 `invalid_request`. |
| V6 scenario | `bash scripts/run-scenario.sh S02-10` | Part A asserts `naivePlatform` and `naiveVirtual` equal `none` and the two wrapped values equal the request id; also runs the cancellation parts (CMP-07). |
| V7 unit level | `bash scripts/test.sh` (runs `RequestContextTest`, 8 tests, among 118) | Deterministic checks of capture, restore and nesting without a server. |

### 7.3 Equivalent requirement and workload

Each arm answers the same question, "what request id does the work see", from helper threads of two kinds (a fixed platform pool of 2 daemon threads, and a virtual-thread-per-task executor) with and without `wrapSupplier`. The same request, same header, same JVM; the controller runs all five observations inside one request.

### 7.4 Semantic differences

| Aspect | Naive | Wrapped |
|---|---|---|
| Value seen on the helper thread | `none` | the request's id |
| Deadline (`remainingMs`) on the helper thread | `Long.MAX_VALUE` (no deadline) | the remaining time of the original request (absolute `nanoTime` deadline) |
| State left on a reused pool thread | none | restored to the previous value in `finally`, so the next task does not inherit it |
| Cost | none | one closure and two `ThreadLocal` operations per task |
| Failure mode | silent: uncorrelated logs, unbounded work after the caller's deadline | forgetting one hand-off reintroduces the problem; no compile-time check |

### 7.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-06-1 | `requestThread` equals the supplied id (`cmp06-trace-0001`). | HIGH |
| P-06-2 | `naivePlatform` and `naiveVirtual` are `none`. | HIGH |
| P-06-3 | `wrappedPlatform` and `wrappedVirtual` equal the request id. | HIGH |
| P-06-4 | V2 (virtual request thread) gives the same five values as V1. | HIGH |
| P-06-5 | V3 returns a UUID in the body and in the `X-Request-Id` response header; V4 does not echo `bad id!`. | HIGH |
| P-06-6 | V5: a valid deadline gives 200; `X-Deadline-Ms: 0` gives 400 `invalid_request`. | HIGH |
| P-06-7 | S02-10 part A assertions all pass. | MEDIUM (JSON field extraction by `json_val` is the weak point, check C-04) |

### 7.6 Results (blank)

| Run | Variant | `requestThread` | `naivePlatform` | `wrappedPlatform` | `naiveVirtual` | `wrappedVirtual` | Response header id | Status |
|---|---|---|---|---|---|---|---|---|
| 1 | V1 |  |  |  |  |  |  | NOT EXECUTED |
| 2 | V2 |  |  |  |  |  |  | NOT EXECUTED |
| 3 | V3 |  |  |  |  |  |  | NOT EXECUTED |

### 7.7 Decision criteria

| Question | Wrap explicitly when | Prefer another mechanism when |
|---|---|---|
| How many hand-offs exist? | a few, all in code you own | many, across libraries: use an instrumented executor (Micrometer, OpenTelemetry) |
| Java version | 21: no stable scoped values | 25 and later: `ScopedValue` with structured concurrency |
| Does lost context cause a correctness problem or only an observability one? | deadline or tenant lost means correctness: wrap and test | log correlation only: instrumentation is enough |

Evidence required: a test at every hand-off that asserts the id (as `RequestContextTest` does for the wrapper).

### 7.8 Counterexamples

1. A plain `new Thread` inside the request sees `none` too (`ThreadLocal` is not inherited); only `InheritableThreadLocal` would copy at creation, and it copies stale values into reused pool threads.
2. Capturing the context lets work outlive the request: a wrapped task running after the response was sent still carries the id; this is desirable for logs, dangerous for resources released at the end of the request.
3. Wrapping does not propagate a cancellation: the helper keeps running after the caller gives up (CMP-07).

### 7.9 Threats to validity

- The helper pool has two threads and tasks complete in microseconds; a reused thread could show a leftover value only if `wrap` were broken, which the arms cannot prove; `RequestContextTest` covers restoration.
- Jackson 3 serialisation of the response record and the field names (C-04) affect the extraction in the scenario, not the semantics.
- The `/lab/context` helper waits are capped at 2 s and surface as 504.

---

## 8. CMP-07: cancellation, deadline versus client disconnect

Decision record: [adr/ADR-011-deadlines-and-cancellation.md](adr/ADR-011-deadlines-and-cancellation.md). Scenario S02-10 parts B and C. Tests `DeadlineCancellationTest` (5 tests).

### 8.1 Alternatives

| Alternative | What it stops | What it does not stop | Implemented |
|---|---|---|---|
| Statement timeout (`SET LOCAL statement_timeout = N`, SQLSTATE 57014) | the running statement on the server; the transaction rolls back and the connection returns to the pool | the client's own wait (the client simply receives 504) | `/lab/slow?...&deadlineMs=N` |
| `X-Deadline-Ms` request deadline | admission waiting (wait is capped by the remaining deadline) and the entry check; sequential steps call `RequestContext.requireTime()` between steps | a statement already running (no statement timeout is derived from it in the lab endpoints) | `RequestContextFilter`, `AdmissionGate`, `CheckoutService`, `/lab/slow` entry |
| Client disconnect (curl `--max-time`, a closed tab) | the client's wait | the server-side query, which keeps its connection until the statement ends | S02-10 part C |
| JDBC `Statement.setQueryTimeout` (driver-side timer sending a cancel request) | the statement after the timeout | work that is not a statement | `spring.jdbc.template.query-timeout=2s` for `JdbcTemplate` outside transactions |
| Thread interruption / `Future.cancel(true)` | a thread blocked in an interruptible call | a JDBC call in progress (the driver call is not reliably interruptible) | `/lab/context` uses `cancel(true)` on a timed-out helper only |
| `pg_cancel_backend(pid)` by an operator (not run) | a specific backend's statement | | manual tool |
| Role-level `statement_timeout` (not run) | any statement of the role | | production backstop |

### 8.2 Runnable variants and exact commands

| Variant | Commands | Purpose |
|---|---|---|
| V1 deadline cancels the query | `bash scripts/start.sh --lab`<br>`curl -sS -w '\n%{http_code} %{time_total}\n' 'http://127.0.0.1:20201/lab/slow?ms=3000&deadlineMs=300'`<br>`bash scripts/db.sh activity` | 504 `deadline_exceeded` after about 0.3 s; `pg_sleep_sessions=0` immediately after. |
| V2 client disconnect | `curl -sS --max-time 1 -o /dev/null 'http://127.0.0.1:20201/lab/slow?ms=3000'; echo "curl exit $?"` then immediately `bash scripts/db.sh activity`, then again after 3 to 4 s | curl exits with status 28 after 1 s; the `pg_sleep` session is expected to be still active right after, and gone after about 3 s. |
| V3 request deadline header on a slow statement | `curl -sS -w '\n%{http_code} %{time_total}\n' -H 'X-Deadline-Ms: 300' 'http://127.0.0.1:20201/lab/slow?ms=3000'` | The header is checked at entry and when waiting for admission, but `runSlow` derives no statement timeout from it: the statement is expected to run to completion. |
| V4 both | `curl ... -H 'X-Deadline-Ms: 300' '.../lab/slow?ms=3000&deadlineMs=300'` | Both limits; same as V1. |
| V5 deadline spent before work starts | `curl -sS -w '\n%{http_code}\n' -H 'X-Deadline-Ms: 1' 'http://127.0.0.1:20201/products/PHONE-001'` repeated | A deadline of 1 ms is likely spent by the time admission runs: 504 `deadline_exceeded` sometimes. Timing dependent. |
| V6 connection occupied during the abandoned request | in a second terminal during V2: `bash scripts/db.sh activity` once a second for 5 s | `app_connections` shows the held connection and `active_sessions` 1 after the disconnect. |
| V7 deadline in the checkout path | `curl -sS -w '\n%{http_code}\n' -X POST http://127.0.0.1:20201/checkout/S001/reserve -H 'Idempotency-Key: cmp07-co-0001' -H 'X-Deadline-Ms: 5000' --data-binary ''` (after `seed.sh` and a cart PUT) | A generous deadline changes nothing: 201. |
| V8 scenario | `bash scripts/run-scenario.sh S02-10` | Asserts 504 for the deadline call, elapsed seconds at most 2.5, `pg_sleep` sessions 0 afterwards, `curl` exit 28, abandoned statement ends by itself, service still answers; `server_side_query_survived_disconnect` is reported as a soft check. |
| V9 tests | `bash scripts/test.sh` (runs `DeadlineCancellationTest` and `PoolExhaustionTest`) | Deterministic coverage of the 57014 mapping and deadline checks. |

### 8.3 Equivalent requirement and workload

All variants run the same slow statement (`SELECT pg_sleep(3)`) through the same endpoint on the same instance; only the cancelling party differs (the database through `statement_timeout`, nobody, or the client). The comparable quantity is how long the server-side `pg_sleep` session lives after the caller stopped waiting.

### 8.4 Semantic differences

| Aspect | Statement timeout | Client disconnect | Deadline header only |
|---|---|---|---|
| Who acts | PostgreSQL | the client | the application at entry and admission |
| Statement outcome | cancelled (57014), rollback | runs to completion | runs to completion |
| Connection | returned to the pool at once | held until the statement ends | held until the statement ends |
| Caller sees | 504 `deadline_exceeded` | nothing (it left) | 200 late (or 504 if the deadline expired during admission) |
| Wasted work | at most the timeout | the whole statement | the whole statement |
| Safe for writes | yes, rolled back | the write commits if the statement finishes: the client must retry with the same idempotency key (ADR-004) | same |

### 8.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-07-1 | V1 returns 504 with error `deadline_exceeded` in 0.3 to 0.6 s, far below 3 s; `pg_sleep_sessions=0` within a second. | HIGH for the status and the cancellation, MEDIUM for the timing |
| P-07-2 | V2: curl exits with status 28; `pg_sleep_sessions` is 1 right after; it is 0 after about 3 to 4 s; the service answers 200 afterwards. | MEDIUM (timing: Tomcat notices a closed socket only when it writes the response) |
| P-07-3 | V3: the answer is 200 after about 3 s, not 504: a request deadline does not cancel a running statement in the lab endpoints. | HIGH from the code (`runSlow` receives only `deadlineMs`, default 0) |
| P-07-4 | V4 behaves like V1. | HIGH |
| P-07-5 | V6: `app_connections` is at least 1 and `active_sessions` is 1 for about 2 s after the disconnect. | MEDIUM |
| P-07-6 | V5: a mix of 200 and 504 (timing dependent); never a 5xx other than 504. | LOW |
| P-07-7 | V7: 201. | HIGH |
| P-07-8 | The PostgreSQL log (`docker logs phonerush-w02-db`) contains `canceling statement due to statement timeout` for V1. | MEDIUM (log text is PostgreSQL behaviour, verify on the Mac) |

### 8.6 Results (blank)

| Run | Variant | HTTP status | Error code | Seconds to answer | `pg_sleep` sessions right after | `pg_sleep` sessions after 4 s | curl exit status | Status |
|---|---|---|---|---|---|---|---|---|
| 1 | V1 |  |  |  |  |  | not applicable | NOT EXECUTED |
| 2 | V2 | not applicable | not applicable | 1 (client limit) |  |  |  | NOT EXECUTED |
| 3 | V3 |  |  |  |  |  | not applicable | NOT EXECUTED |
| 4 | V4 |  |  |  |  |  | not applicable | NOT EXECUTED |

### 8.7 Decision criteria

| Question | Do this | Because |
|---|---|---|
| Every blocking call needs a bound | derive the statement timeout from the remaining request deadline (the lab does not; a production design would pass `min(remaining, cap)` to `SET LOCAL statement_timeout`) | otherwise a spent deadline leaves a running query |
| Client may disconnect | treat disconnects as best-effort signals only; keep server-side timeouts | the server cannot rely on detecting a closed socket |
| Writes | make the operation idempotent (ADR-004) so a retry after an abandoned success is safe | disconnect does not roll back a committed write |
| Backstop | role-level `statement_timeout` and `lock_timeout` | defence in depth |

### 8.8 Counterexamples

1. A statement timeout that is shorter than the real work produces 504 for correct requests (the V1 lesson in reverse).
2. Some drivers and servers cancel work when the socket closes (a streaming response being written); this application does not, because it computes the full body first.
3. Cancelling a statement does not cancel an external side effect: the payment simulation is deliberately outside any transaction (ADR-015) so a cancelled transaction never leaves a half-recorded payment.
4. `Future.cancel(true)` interrupts a thread, but a thread blocked inside the PostgreSQL JDBC driver socket read is not reliably interrupted; the server-side cancel is the dependable one.

### 8.9 Threats to validity

- Detecting the surviving session is a race: `db.sh activity` takes about a second (a `docker compose exec`); a 3 s statement leaves about 2 s to observe it. S02-10 treats the observation as a soft check for that reason.
- SQLSTATE 57014 mapping to `QueryTimeoutException` is UNVERIFIED (17 section 8 items 7 and 29, check C-12); the lab endpoint maps it explicitly from the `SQLException`.
- `curl --max-time 1` includes connect and queue time; a loaded machine can make the "1 second" shorter than the statement start.
- PostgreSQL log text and `pg_stat_activity` content are server behaviour to verify on the Mac (C-10).

---

## 9. CMP-08: atomic conditional UPDATE versus unsafe read-modify-write (with optimistic and pessimistic locking analysed)

Decision record: [adr/ADR-003-atomic-conditional-update.md](adr/ADR-003-atomic-conditional-update.md), related [adr/ADR-004-idempotency-key-with-unique-constraint.md](adr/ADR-004-idempotency-key-with-unique-constraint.md), [adr/ADR-005-cart-does-not-reserve-checkout-does.md](adr/ADR-005-cart-does-not-reserve-checkout-does.md), [adr/ADR-002-real-postgresql-not-h2.md](adr/ADR-002-real-postgresql-not-h2.md). Scenario S02-03. Tests `AtomicCheckoutTest` (14), `UnsafeCheckoutTest` (6).

### 9.1 Alternatives

| Alternative | Mechanism | Runnable in this lab |
|---|---|---|
| A. Atomic conditional UPDATE (default) | `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty`; zero rows changed means `out_of_stock`; one transaction with the reservation insert | yes (`AtomicCheckoutStrategy`) |
| B. Unsafe read-modify-write (flawed baseline) | `SELECT available`, decide in Java, optional gap, `UPDATE inventory SET available = :available - :qty` (absolute value), each statement in its own auto-commit transaction | yes (`UnsafeCheckoutStrategy`, instance on 20203, lab only) |
| C. Pessimistic row lock | `SELECT available FROM inventory WHERE sku = :sku FOR UPDATE`, check in Java, `UPDATE`, in one transaction | NOT RUNNABLE as an application strategy (no code); bounded substitute in variant V6 |
| D. Optimistic version column | `ALTER TABLE inventory ADD COLUMN version`; `UPDATE inventory SET available = :new, version = version + 1 WHERE sku = :sku AND version = :seen`; zero rows means retry | NOT RUNNABLE (needs a schema change and code); conceptual analysis below; bounded substitute: compare-and-set on the value (V7) |
| E. Serializable isolation with retry (not run) | `SET TRANSACTION ISOLATION LEVEL SERIALIZABLE`, retry on SQLSTATE 40001 | not implemented |
| F. Single-writer queue per SKU (not run) | an actor or queue serialises decisions | Week 15 |
| G. Cache counter (Redis `DECR`) (not run) | a hint only; never the authority (CAPACITY_MODEL section 5.6) | Week 13 |

### 9.2 Runnable variants and exact commands

| Variant | Commands | Purpose |
|---|---|---|
| V1 both instances, default | `bash scripts/start.sh --checkout-max-wait-ms 5000`<br>`bash scripts/start.sh --baseline --gap-ms 50 --checkout-max-wait-ms 5000`<br>`bash scripts/seed.sh --stock 3; bash scripts/seed.sh --baseline --stock 3`<br>`java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 10 --stock-check --key-mode unique --base http://127.0.0.1:20201`<br>`java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 10 --stock-check --key-mode unique --base http://127.0.0.1:20203`<br>`bash scripts/db.sh invariants phonerush; bash scripts/db.sh invariants baseline` | The S02-03 pair. Do a throwaway warm-up first (the scenario uses a throwaway shopper S900: cart PUT, reserve, confirm, then a reset), otherwise the first concurrent burst on a cold JVM can exceed the 500 ms lane wait (17 section 8 item 9; the `--checkout-max-wait-ms 5000` flag exists for this). |
| V2 no gap | restart the baseline with `bash scripts/start.sh --baseline --gap-ms 0 --checkout-max-wait-ms 5000`, reseed and rerun the client; repeat the whole sequence 10 times | The race exists without the gap (17 section 8 item 25: probabilistic); measures how often it shows. |
| V3 wide gap | `--gap-ms 200` | Makes the race near-certain. |
| V4 duplicate key, concurrent | `java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 10 --repeat-same-key 5 --key-mode per-shopper --stock-check --base http://127.0.0.1:20201` after a reseed (atomic) and the same on 20203 | Idempotency under concurrency: one decrement per shopper on the atomic instance; the unsafe baseline may double-decrement for some interleavings (17 section 8 item 25). |
| V5 same key for everyone | `--key-mode same` on both | Exactly one reservation and nine 422 `idempotency_key_reused` on the atomic instance. |
| V6 pessimistic-lock substitute (SQL only) | start the normal instance once so that the schema exists, then in terminal 1: `bash scripts/db.sh psql -- -c "BEGIN; SELECT available FROM inventory WHERE sku = 'PHONE-001' FOR UPDATE; SELECT pg_sleep(4); ROLLBACK;"` and about 1 s later in terminal 2: `bash scripts/db.sh psql -- -c "SELECT clock_timestamp() AS t0" -c "SELECT available FROM inventory WHERE sku = 'PHONE-001' FOR UPDATE" -c "SELECT clock_timestamp() AS t1"`; while waiting, in terminal 3: `bash scripts/db.sh locks` | Shows the serialisation that a `FOR UPDATE` strategy would impose (the second session waits about 3 s for the lock); changes no data (the first transaction rolls back). A bounded substitute, not an application strategy. |
| V7 optimistic (compare-and-set by value) substitute | after `bash scripts/seed.sh --stock 3`: `bash scripts/db.sh psql -- -c "UPDATE inventory SET available = 2 WHERE sku = 'PHONE-001' AND available = 3" -c "UPDATE inventory SET available = 2 WHERE sku = 'PHONE-001' AND available = 3"`, then restore with `bash scripts/seed.sh --stock 3` | First statement `UPDATE 1`, second `UPDATE 0`: the stale writer detects the conflict and must retry. Also shows the baseline's flaw: it writes an absolute value without such a guard. This temporarily breaks INV-STOCK (no reservation row), which is why the reseed follows. |
| V8 plan | `bash scripts/db.sh plan phonerush` | `EXPLAIN (ANALYZE, BUFFERS)` of the checkout UPDATE (rolled back); tiny tables use sequential scans. |
| V9 scenario | `bash scripts/run-scenario.sh S02-03` | Scripted pair; asserts the atomic results (3 reserved, 7 `out_of_stock`, INV-STOCK, not oversold) and that the baseline is the flawed instance; reports `baseline_race_observed` (true or false) without failing when the race is missed. |

### 9.3 Equivalent requirement and workload

- Same fixture (SKU `PHONE-001`, stock 3, shoppers S001..S010), same client (`FlashSaleClient --shoppers 10 --key-mode unique`: ten sequential cart adds, then ten concurrent reservations released together from a start gate), same endpoints, same PostgreSQL container, separate schemas (`phonerush` and `baseline`) so the arms cannot influence each other.
- Equivalence of the requirement: "sell at most three phones, each once". The healthy outcome is exactly 3 reserved and 7 `out_of_stock`; INV-STOCK: `available + reserved + confirmed = total` and `0 <= available <= total`.
- The unsafe arm adds `--gap-ms` as an amplifier only; the flaw is the structure, not the sleep.

### 9.4 Semantic differences

| Aspect | A. Atomic conditional UPDATE | B. Unsafe read-modify-write | C. `SELECT ... FOR UPDATE` | D. Version column |
|---|---|---|---|---|
| Check and write | one statement, under the row lock | two statements, no lock between them | two statements under an explicit lock | two statements, conflict detected at write |
| Lost update | impossible | yes (both write `read - qty`) | impossible | impossible (the loser's UPDATE changes 0 rows) |
| Oversell | impossible | yes (reserved above total possible, CHECK constraints do not detect it) | impossible | impossible |
| Waiting | waiters queue on the row lock (milliseconds) | none | waiters queue on the explicit lock, held for the whole transaction (longer) | no waiting; losers retry (wasted round trips) |
| Round trips per attempt | 1 for the stock decision | 2 | 2 | 2 plus retries |
| Failure under contention on one row | steady: serial updates, rejects cost one statement | wrong answers | serial, hold time includes the Java decision | retry storms at high contention (livelock risk) |
| Transaction needed | yes, with the reservation insert, so a duplicate key rolls back the unit | not used (flaw: a duplicate key fails after the stock was already written) | yes | yes |
| Code complexity | low | low (and wrong) | medium (always lock in the same order, 17 section 8 item 18) | higher (schema change, retry loop, bound) |
| Idempotency interaction | key looked up first, again after a failed decrement (17 section 8 item 2) | key looked up first only | same as A | same as A |
| Hot-row ceiling | about 1 / lock hold time per row (CAPACITY_MODEL section 7.4) | none, because it is wrong | lower: lock held through Java code | lower under contention |

The unsafe strategy's consequences (from its class comment): two requests that both read 3 both write 2, hiding the second decrement; a request that reads after the first write but looked up the key before the first insert writes 1 for a single reservation. The CHECK constraints (`available >= 0`, `available <= total`) cannot detect either.

### 9.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-08-1 | Atomic instance: `carts_ok=10`, `reserved=3`, `out_of_stock=7`, `other=0`; `db.sh invariants phonerush` gives `inv_stock_ok=true`, `reserved=3`, `oversold=false`. | HIGH |
| P-08-2 | Baseline with `--gap-ms 50`: the ten requests read stale stock, so `reserved` (client and SQL) is above 3, possibly 10, `inv_stock_ok=false` and `oversold=true`; the final `available` is unpredictable (between 0 and 2) because each writer stores an absolute value. | MEDIUM |
| P-08-3 | Baseline with `--gap-ms 0`: the race shows in some but not all of 10 repeats (a fraction between 0.1 and 0.9); `baseline_race_observed=false` is possible on any single run. | LOW |
| P-08-4 | Baseline with `--gap-ms 200`: the race shows in at least 9 of 10 repeats. | MEDIUM |
| P-08-5 | The atomic schema (`phonerush`) is unaffected by the baseline run: `inv_stock_ok=true`, `reserved=3` after both (S02-03 asserts it). | HIGH |
| P-08-6 | V5 on the atomic instance: exactly one 201 and nine 422 `idempotency_key_reused`; SQL `reserved=1`. | HIGH |
| P-08-7 | V4 on the atomic instance: three distinct reservations (`distinct_reservation_ids=3`), the repeats are `replayed` (200) or `out_of_stock`, never more than 3 reserved units; `inv_stock_ok=true`. | MEDIUM |
| P-08-8 | V6: terminal 2's second statement returns after about 3 s (t1 - t0 near 3 s) and `db.sh locks` shows a `granted = f` row for the waiting backend during the wait. | MEDIUM |
| P-08-9 | V7: `UPDATE 1` then `UPDATE 0`. | HIGH |
| P-08-10 | `stock_events` on the baseline contain `UNSAFE_RESERVE` rows; the ledger check `total + sum(delta) = available` of [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) section 6 fails on the baseline after a race and holds on the atomic schema. | MEDIUM |

Reasoning for P-08-2 (ILLUSTRATIVE): `FlashSaleClient` releases ten requests from a gate; each strategy call starts with an idempotency lookup, a cart read and `SELECT available`, then sleeps 50 ms before writing. All ten reads happen within a few milliseconds of each other and before any write, so all ten see 3 and pass the check; each writes 2 and inserts a reservation (the unique indexes do not conflict: different keys, different shoppers). Lane permits (4 checkout, queue 8, wait 5000 ms with the flag) admit them all within the wait, but at most 4 execute at a time: the first 4 read 3 and write 2 after 50 ms; the next admitted requests read 2 (after those writes) and write 1; the last ones read 1 and write 0. Each wave still passes the `available < qty` check against its own stale read, so every request can succeed: `reserved` up to 10 against a total of 3. The exact count and the final `available` depend on the permit pattern, which is why P-08-2 asserts only "above 3".

### 9.6 Results (blank)

| Run | Variant | Instance | gap (ms) | client `reserved` | client `out_of_stock` | client `other` | SQL `reserved` | SQL `available` | `inv_stock_ok` | `oversold` | Race observed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | V1 | atomic 20201 | not applicable |  |  |  |  |  |  |  | not applicable | NOT EXECUTED |
| 2 | V1 | baseline 20203 | 50 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | V2 | baseline 20203 | 0 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | V3 | baseline 20203 | 200 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 5 | V4 | atomic | not applicable |  |  |  |  |  |  |  | not applicable | NOT EXECUTED |
| 6 | V5 | atomic | not applicable |  |  |  |  |  |  |  | not applicable | NOT EXECUTED |

Race frequency over 10 repeats (blank):

| gap (ms) | Repeats | Runs with `reserved` above 3 or `inv_stock_ok=false` | Fraction | Status |
|---|---|---|---|---|
| 0 | 10 |  |  | NOT EXECUTED |
| 50 | 10 |  |  | NOT EXECUTED |
| 200 | 10 |  |  | NOT EXECUTED |

V6 and V7 (blank, bounded substitutes):

| Run | Variant | t0 | t1 | t1 - t0 | `UPDATE n` of the first statement | `UPDATE n` of the second | Status |
|---|---|---|---|---|---|---|---|
| 1 | V6 |  |  |  | not applicable | not applicable | NOT EXECUTED |
| 2 | V7 | not applicable | not applicable | not applicable |  |  | NOT EXECUTED |

### 9.7 Decision criteria

| Question | Atomic conditional UPDATE when | Other approach when |
|---|---|---|
| The decision is a single numeric guard on one row | always (this project) | not needed |
| The decision needs several rows or complex rules read first | not enough | `FOR UPDATE` on a consistent lock order, or serializable with a bounded retry |
| Read-heavy with rare conflicts and slow human think time (editing a profile) | not applicable | optimistic version column |
| Very high contention on one row | serial updates cap throughput at 1 / lock hold time per row | split stock into buckets, admission control (CAPACITY_MODEL section 7.4, Week 15) |
| Sold-out answer for the crowd | the cheap rejection is a statement that changes 0 rows | cached sold-out flag as a hint only, never the authority |

Evidence required: INV-STOCK holds after the Week 02 profiles including the hot-SKU profile; `db.sh plan` shows the conditional UPDATE using the primary key; zero `UNSAFE_RESERVE` events outside the baseline schema. Reversal condition: a business rule that cannot be expressed as one conditional UPDATE (bundles, multi-SKU carts, Week 03 onward) moves the project to locking or optimistic concurrency, an ADR-003 trigger.

### 9.8 Counterexamples

1. Optimistic locking is better than the atomic UPDATE when the conflicting work between read and write is long and conflicts are rare, because it holds no lock during that work.
2. `SELECT FOR UPDATE` is necessary when two tables must be read and updated consistently and no single guarded statement exists; the cost is lock hold time and deadlock risk if the lock order differs (the current atomic strategy has one known lock-order risk with the expiry sweep, 17 section 8 item 18).
3. The unsafe strategy passes every single-user test and most low-concurrency tests; a clean run of the baseline proves nothing (`baseline_race_observed=false` is possible).
4. At the isolation level SERIALIZABLE, PostgreSQL would also protect the unsafe flow, at the price of aborts and retries.
5. The atomic UPDATE protects the stock row only; it does not protect against a duplicate payment or a lost notification (ADR-015, later weeks).

### 9.9 Threats to validity

- The race is probabilistic (17 section 8 item 25). Ten requests on loopback are released from a latch, but thread scheduling, the lane's fair semaphore and JIT decide the overlap; report fractions over repeats, not single runs.
- Cold JVM effects on the first concurrent burst (17 section 8 item 9) can turn requests into 503 `admission_rejected` or 504; `other` and `rejected_503` in the client output show it. Warm up first.
- `FlashSaleClient` parses JSON with regular expressions, not a JSON parser; field changes break the tally.
- The baseline instance runs with lab mode on and a different schema; reading the wrong schema in `db.sh invariants` is the commonest mistake (the script prints `schema=` first).
- V6 and V7 touch the normal schema: V7 deliberately breaks INV-STOCK until the reseed; do not run them next to a scenario.
- PostgreSQL's behaviour under READ COMMITTED (re-evaluating the UPDATE predicate after a lock wait) is the foundation of the atomic strategy; it is the default isolation level here and is verified by `AtomicCheckoutTest` only once those tests have run (they have not).

---

## 10. Summary matrix

| ID | Decision | Default in the project | Variable that moves | Key metric | What the alternative buys | What it costs | Runnable here | Evidence level now | Scenario | ADR |
|---|---|---|---|---|---|---|---|---|---|---|
| CMP-01 | Thread model | platform threads | `--vthreads` | `ok_per_s` against pool / hold; where waiting requests queue | cheap waiting; no thread limit | pinning risk on Java 21; thread dumps need JSON; no extra database capacity | yes | PREDICTED | S02-05 | 009 |
| CMP-02 | Overload policy | bounded lanes (4/8/500 ms) | `--unbounded` (lab) | rejection rate, p95 of admitted, checkout probe | more successful requests when the lane is smaller than the pool | latency collapse; checkout starves; `db_busy` after 1 s | yes | PREDICTED | S02-07 | 010 |
| CMP-03 | Pool size | 10 | `--pool N` | `ok_per_s` / ceiling, 503 share, sessions | more concurrency at the database | connections x replicas; contention when the database is the limit | yes | PREDICTED | S02-06 | 008 |
| CMP-04 | Slow SQL containment | 1000 ms connection timeout, 2 s query timeout, 5 s and 10 s transaction timeouts | `deadlineMs`, hold `ms`, connection timeout | `pg_sleep` sessions, `db_busy`, time to recover | bounded blast radius | cancelled work, 504s | yes | PREDICTED | S02-08 | 008, 011, 015 |
| CMP-05 | Lock primitive under virtual threads | not applicable (lab endpoints) | `/lab/pin` versus `/lab/nopin`, `--carriers N` | wall time of 20 x 300 ms requests, JFR pinned events | no carrier pinning | explicit lock code | yes | PREDICTED | S02-09 | 009 |
| CMP-06 | Context propagation | `RequestContext.wrap` | `/lab/context` | request id seen on helper threads | correct logs and deadlines | discipline at every hand-off | yes | PREDICTED | S02-10 A | 011 |
| CMP-07 | Cancellation | statement timeout, deadline at admission | `deadlineMs`, client `--max-time`, `X-Deadline-Ms` | `pg_sleep` session lifetime | released connections | lost work, 504 | yes | PREDICTED | S02-10 B, C | 011 |
| CMP-08 | Stock decision | atomic conditional UPDATE | `--baseline` (unsafe, lab) | `reserved`, `inv_stock_ok`, `oversold` | none (the baseline is wrong by design) | serial hot-row updates | yes (A, B); substitutes only for C, D | PREDICTED | S02-03 | 003, 004 |
| CMP-08 C, D | Pessimistic and optimistic locking | not implemented | not applicable | not applicable | multi-row rules (C); no lock during long work (D) | lock hold time, deadlocks (C); retry storms, schema change (D) | NOT RUNNABLE (V6 and V7 are substitutes) | conceptual analysis, NOT EXECUTED | not applicable | 003 |

Cross-comparison notes:

- CMP-01 and CMP-03 are the same physics seen twice: the number that matters is pool / hold. CMP-02 changes where excess demand is turned away; CMP-04 changes how long one request may hold a connection; CMP-05 is the only comparison where virtual threads can make things worse.
- Run the comparisons in the order CMP-03, CMP-01, CMP-02, CMP-04 to build the Little's Law intuition first, then CMP-05 to CMP-07 (independent), then CMP-08.
- Every comparison ends with the same rule: record what you saw, including predictions that failed, in the blank tables and in the results template of [17-VERIFICATION.md](17-VERIFICATION.md).

## 11. Cleanup

```bash
bash scripts/stop.sh
```

The database container keeps running with its data. Remove everything, including the generated passwords, the admin token, JFR files, thread dumps and result files (all of which can contain sensitive data) with the explicit opt-in script, which is destructive and local to this project:

```bash
bash scripts/reset.sh --yes
```
