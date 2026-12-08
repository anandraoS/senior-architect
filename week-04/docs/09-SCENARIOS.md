# 09 - Scenarios (S04-01 .. S04-12)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled or run: no Maven, no JVM, no curl, no script, no gRPC call. Every number below is labelled PREDICTED (derived from stated assumptions and from reading the scripts and the code), ILLUSTRATIVE (a worked example) or ESTIMATE.
Measured-result tables are blank on purpose. Commands that depend on macOS, JDK output formats, Maven resolution, or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 / grpc-java behaviour are marked "verify on the Mac" and tied to a check id in [17-VERIFICATION.md](17-VERIFICATION.md) (check ids C-01 .. C-20).
Defects found by reading are listed in [17-VERIFICATION.md](17-VERIFICATION.md) and cited here as "17 section 8 item N". No benchmark claim is made: where a direction is predicted (REST versus gRPC, platform versus virtual threads versus WebFlux) the document states the reasoning and when the prediction would be wrong. Data is fictional, no command here carries a secret.

Related documents: [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset, token and TLS handling), [07-CONFIGURATION.md](07-CONFIGURATION.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md),
[19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md).

## 1. How the scenarios are built

Every scenario is a self-contained bash script in `scenarios/S04-NN.sh`. It drives a bounded workload on loopback (ports 20401 to 20405), prints evidence, evaluates assertions printed as `PASS` or `FAIL`, and ends with the line
`scenario_result=PASS|FAIL assertions=N failed=M` (exit 0 for PASS, non-zero for FAIL; `skip_scenario` can end `scenario_result=SKIPPED assertions=0 failed=0`, but no Week 04 scenario uses it: 17 section 8 item 21). Output is saved under `.run/results/S04-NN-<timestamp>.txt` (`result_file`), and `run-scenario.sh` also keeps `.run/results/last-S04-NN.txt`.
Each script puts its cleanup trap INSIDE the `tee` group, so the trap that restores the default runtime runs in the same shell that restarted it. A PASS means "the scripted assertions held on that run on that machine"; it is never a performance claim. The assertions are correctness and safety properties (equal results, exact status and error codes, counters, bounded waits with generous slack);
latencies, throughput, percentiles, byte counts beyond the one strict size comparison, and thread counts are REPORTED (printed as `REPORT ...` lines), never asserted against a numeric performance limit.

The scenarios fall into three kinds, which decides what you must do before a single run (`run-scenario.sh all` prepares each one itself):

| Kind | Scenarios | Behaviour | Exit 2 (precondition not met) |
|---|---|---|---|
| dependent, mvc runtime, lab optional | S04-02, S04-09 | use the runtime that is ALREADY running (`mvc-platform` or `mvc-virtual`, because gRPC exists only in `tracking-mvc`) | application unreachable, or the runtime is `reactive`, or (S04-02) `.run/courier-token` is missing |
| dependent, mvc runtime, lab required | S04-01, S04-06 | need `bash scripts/start.sh --lab` on an mvc runtime | application unreachable, lab off, or the wrong runtime |
| dependent, lab required, any runtime (REST only) | S04-03, S04-04, S04-07 | need `bash scripts/start.sh --lab`; the REST contract is the same on 20401 and 20404 | application unreachable or lab off |
| self-restarting | S04-05, S04-08, S04-10, S04-11 (needs a lab runtime running first), S04-12 | stop and start the runtime themselves and restore the DEFAULT (`bash scripts/start.sh --lab`) at the end, also on failure or Ctrl-C | none for S04-05, S04-08, S04-10, S04-12; S04-11 exits 2 when no lab runtime answers or a contract file is missing |

Exit status 2 means "nothing was asserted": `run-scenario.sh` prints a hint, and `all` lists it as a FAIL with the note `(exit 2: precondition missing)`. A missing `java`, `mvn`, `keytool` or `curl` exits 1 through `need_cmd` (17 section 8 item 21).

The failure-first workflow (spec 7A.A) used by the scenarios:

```mermaid
flowchart LR
    A["Known state: 100 synthetic parcels PP-000001..PP-000100, 383 events, fixture re-created by a restart or POST /lab/reset"] --> B["Baseline: the correct default behaviour under the workload"]
    B --> C["Fault injection: slow courier (courier.sh delay), stopped courier, malformed input, client abort or deadline, new connection per request, unbounded wait (lab only, bounded, loopback)"]
    C --> D["Observation: HTTP status and error code, GET /lab/stats, courier simulator stats, grpc-call output, lab tool key=value lines, .run/logs"]
    D --> E["Hypotheses and the evidence that separates them"]
    E --> F["Root cause, fix, retest under the same workload"]
    F --> G["Rollback and cleanup: fixture reset, courier delay 0, default runtime restored, optional reset.sh --yes"]
```

The system under test (simulated infrastructure on one laptop, everything on 127.0.0.1):

```mermaid
flowchart LR
    L["curl, grpc-call, lab tools (simulated partners and customers)"] --> R1["REST 20401: Tomcat 11 (platform or virtual threads), h2c, optional TLS connector 20403"]
    L --> G1["gRPC 20402: grpc-java server, plaintext (mvc runtimes)"]
    L --> R2["WebFlux REST 20404: Reactor Netty (reactive runtime, one at a time with the mvc runtimes)"]
    R1 --> S["TrackingService: in-memory fixture, keyset cursors, idempotent events (shared core module)"]
    G1 --> S
    R2 --> S
    R1 -->|"ETA: JDK HttpClient, timeout = max(1, remaining - 50) ms, X-Deadline-Ms forwarded"| C["Courier simulator 20405 (SIMULATED slow downstream, JDK HttpServer, virtual threads)"]
    G1 -->|"ETA: same client, cancel on context cancel"| C
    R2 -->|"ETA: WebClient, dedicated pool 512 connections, cancel on disconnect"| C
    A["lab endpoints /lab/** (lab mode, loopback, no token)"] --> S
```

| ID | Title | Script | Fault or flawed baseline | Corrected or control | Runtime (kind) | Asserted | Duration (ESTIMATE) |
|---|---|---|---|---|---|---|---|
| S04-01 | REST and gRPC return the same tracking result | `scenarios/S04-01.sh` | none (verification) | one shared service behind two thin adapters | mvc, lab (dependent) | 11 | 10 to 30 s |
| S04-02 | Invalid ids and payloads are rejected, on both protocols | `scenarios/S04-02.sh` | twelve bad REST inputs, four bad gRPC calls | one error envelope, fixed order of checks | mvc, courier token (dependent) | 32 | 10 to 20 s |
| S04-03 | Pagination walks a 45-event history without gaps or duplicates | `scenarios/S04-03.sh` | an event appended between two pages; a tampered cursor | exclusive keyset cursor | any runtime, lab (dependent) | 16 | 5 to 10 s |
| S04-04 | Courier updates, transitions and duplicate suppression | `scenarios/S04-04.sh` | replay, id reuse, impossible transition, wrong token | idempotent by `eventId`, state machine, token first | any runtime, lab (dependent) | 24 | about 5 s |
| S04-05 | A delayed courier triggers a bounded timeout; the unbounded baseline hangs | `scenarios/S04-05.sh` | `--unbounded-courier` with a 3000 ms courier | deadline budget 500 ms gives 504 | restarts twice (self-restarting) | 12 | 1 to 3 min |
| S04-06 | Deadlines propagate and cancellation reaches the courier | `scenarios/S04-06.sh` | REST client abort on MVC (known defect 7) | gRPC deadline and cancel | mvc, lab (dependent) | 7 | 20 to 40 s |
| S04-07 | Connection reuse: new connection per request vs keep-alive vs HTTP/2 | `scenarios/S04-07.sh` | `h1-new` (a TCP connection per request) | `h1-keepalive`, `h2c` | any runtime, lab (dependent) | 8 | 15 to 40 s |
| S04-08 | Local TLS | `scenarios/S04-08.sh` | curl without trust, plain HTTP to the TLS port | trust the PEM explicitly; ALPN | restarts with `--tls` (self-restarting) | 10 + 1 conditional | 1 to 3 min |
| S04-09 | REST vs gRPC overhead | `scenarios/S04-09.sh` | `new-channel` (a connection per call) | reused channel, keep-alive | mvc (dependent) | 9 | 30 to 90 s |
| S04-10 | Thread models under a slow courier: platform vs virtual vs WebFlux | `scenarios/S04-10.sh` | 20 platform threads and a 500 ms dependency | virtual threads, non-blocking stack | restarts three times (self-restarting) | 9 | 2 to 5 min |
| S04-11 | Backward-compatible contract evolution | `scenarios/S04-11.sh` | `--mutate` renames `status` to `state` | additive-only fields, tolerant reader | one restart (needs a lab runtime first) | 8 + 1 conditional | 1 to 2 min (3 to 6 with tests) |
| S04-12 | Courier outage and recovery | `scenarios/S04-12.sh` | courier stopped; application restarted | 502 fast, other endpoints keep working | restarts twice (self-restarting) | 12 | 1 to 3 min |

Assertion counts above were counted by reading the assertion lines of every script and agree with the header of each script: 158 fixed assertions in total (11 + 32 + 16 + 24 + 12 + 7 + 8 + 10 + 9 + 9 + 8 + 12), plus the two conditional ones (S04-08 TLS 1.1 refusal, S04-11 unit tests). Durations are ESTIMATES from the script headers (they include JVM starts and the first Maven build where noted).

List and run:

```bash
# working directory: week-04
bash scripts/run-scenario.sh list
bash scripts/start.sh --lab                  # default runtime for the dependent scenarios
bash scripts/run-scenario.sh S04-01
bash scripts/run-scenario.sh all
```

Only one scenario may run at a time: all use the fixed ports, and the self-restarting ones stop whatever runs. `run-scenario.sh all` runs S04-01 .. S04-12 in file order, prepares each one by stopping everything and starting `start.sh --lab`, keeps going after a failure, and prints a table `id verdict counts title` and `passed=N failed=M skipped=K total=12`. A SKIPPED scenario never counts as PASS (none exists today).

Common prerequisites for every scenario: Java 21 on `PATH` (`require_java21`; the scripts never read or change `JAVA_HOME`), `curl`, Maven plus internet access for the first build (`ensure_built` builds BEFORE any timed window with `-Dmaven.test.skip=true`), ports 20401 to 20405 free of foreign programs (the scripts refuse to start otherwise and never kill a foreign process). See [02-SETUP.md](02-SETUP.md).

Things every scenario does and every reader should know:

- **Known state.** The scenarios that write (S04-03, S04-04) call `POST /lab/reset` first and again at the end; the self-restarting ones start a fresh runtime. `bash scripts/seed.sh` does the same by hand. Remember that a restart also issues a NEW courier token (`.run/courier-token` is re-read at every call).
- **Courier token.** `courier_event <parcel> <json-body> [extra curl args]` posts to `/api/v1/parcels/<id>/events` with `Content-Type: application/json` and the token from `.run/courier-token` through curl's stdin configuration (`-K -`), never on a command line. The wrong-token cases use a fixed fake value (`not-the-token`), which is not a secret.
- **Event ids.** `event_id <prefix> <n>` prints `<prefix>-<run tag>-<n>` (8 to 64 characters of `[A-Za-z0-9._-]`; the run tag is fixed per script run, so the same arguments give the same id inside one run, which is how replays are produced, and never collide with an earlier run).
- **Lab statistics.** `lab_stat <key>` reads one value from `GET /lab/stats?format=flat` (for example `courier.cancelled`, `requests.maxInFlight`); `lab_stats_reset` posts `/lab/stats/reset`; `courier_stat <key>` reads the courier simulator (`aborted`, `completed`, `inFlight`, `requests`); `courier_set_delay <ms>` posts `/courier/config?delayMs=`; `courier_stats_reset` posts `/courier/stats/reset`.
- **Restarts.** `restart_runtime <start.sh flags>` runs `stop.sh` (which also stops the courier) and then `start.sh`; the new start brings up a fresh courier with the delay given by `--courier-delay-ms` (default 0). `restore_default_runtime` is `restart_runtime --lab` and is what every self-restarting trap runs, in a subshell so that a `die` inside it cannot end the trap early.
- **Assertion helpers** (`scripts/lib.sh`): `assert_eq`, `assert_ne`, `assert_ge`, `assert_le`, `assert_lt`, `assert_float_ge`, `assert_float_le`, `assert_one_of`, `assert_contains`, `assert_not_contains`, `assert_file_contains`, `assert_status`; each prints `PASS` or `FAIL`; an EMPTY actual value is always a failure (so a broken extraction can never pass); `note` prints a `NOTE` line that never changes the verdict; `finish_assertions` prints the totals and fails when any assertion failed or none ran.
- **Timing.** Timed values come from curl's `time_total` (`HTTP_TIME_MS`, whole milliseconds; macOS `date` has no nanoseconds). A failed request has code `000` and time 0, so every timing assertion is paired with a status assertion. Bounds are deliberately generous (for example 1500 ms for a 500 ms budget); the PREDICTED value is tighter and is only reported.
- **Pass criteria vocabulary.** "Asserted" means a line in the script's assertion list; "reported" means printed for you to read; "conditional" means the assertion runs only when the run reached a precondition (S04-08 needs an openssl that knows `-tls1_1`, S04-11 needs `--with-tests`).
- **Warm-up.** Most scenarios send no throwaway request (the lab tools `connbench` discard 10 warm-up requests themselves). The ones with a timing bound on a freshly started JVM (S04-05 part A, S04-12 step 2) therefore include the cold first request in the measured time (check C-20): a failure there should be repeated once before it is believed.

How to fill the blank tables: run once, copy the printed value (not the prediction) into the cell, and note the date, machine and JDK in the `Notes` column. A prediction replaced by an observation is recorded in [17-VERIFICATION.md](17-VERIFICATION.md); an observation that contradicts a prediction is a finding, not an error of the run.

## 2. S04-01 REST and gRPC return the same tracking result

### 2.1 Purpose and business impact

A partner system reads parcel tracking over REST today and wants to move to gRPC. If the two protocols ever disagree (a status mapped differently, a missing last event, a different page boundary) the partner shows customers the wrong parcel state and support cannot tell which protocol to believe. One shared service layer behind two thin adapters is meant to make that impossible;
this scenario proves it over the WHOLE fixture (100 parcels, tracking and history) instead of a few samples. Spec link: "Same tracking result via REST/gRPC" (4A, Week 04). Why it matters beyond this lab: the same-result rule is the contract that lets a team migrate a consumer between protocols without a data audit.

### 2.2 How to run

Prerequisites: runtime `mvc-platform` or `mvc-virtual` already running with lab endpoints (`bash scripts/start.sh --lab`), Java 21, curl, ports 20401, 20402, 20405. Working directory `week-04`. Configuration key to change: `parcelpath.grpc.enabled` and `parcelpath.grpc.port` (`start.sh --grpc-off` makes the scenario exit 2).

```bash
# working directory: week-04
bash scripts/start.sh --lab
bash scripts/health.sh                          # PREDICTED: HEALTHY with grpc=UP
bash scripts/run-scenario.sh S04-01             # or: bash scenarios/S04-01.sh
```

### 2.3 Steps, baseline command, fault injection and observation

There is no fault: this is verification of intended behaviour (the contrast is a mapper that drifts, see 2.6). Steps of the script: (1) `POST /lab/reset` so that earlier courier events cannot disturb the comparison; (2) `parity --rest $BASE_URL --grpc $GRPC_TARGET --parcels 100`, which compares for every parcel the REST `tracking` and the gRPC `GetTracking` (status enum mapped to the REST string, `last_event` equal to `lastEvent`, `estimated_delivery` empty string where REST has null),
and the first history page of REST and `ListHistory` (same items, `next_cursor` and effective limit; empty cursor where REST has null); (3) counts the `"parcelId"` occurrences of `GET /api/v1/parcels?status=...&limit=100` for the three statuses and of `?limit=100`. Manual equivalents:

```bash
# working directory: week-04
curl -sS -X POST http://127.0.0.1:20401/lab/reset
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli parity --rest http://127.0.0.1:20401 --grpc 127.0.0.1:20402 --parcels 100
curl -sS "http://127.0.0.1:20401/api/v1/parcels?status=IN_TRANSIT&limit=100" | grep -o '"parcelId"' | wc -l
bash scripts/grpc.sh --method GetTracking --parcel PP-000050
curl -sS http://127.0.0.1:20401/api/v1/parcels/PP-000050/tracking
```

### 2.4 Fixed assertions (11, from the script)

1. `lab reset answers 200`.
2. `parity: parcels_checked` equals 100.
3. `parity: tracking_mismatches` equals 0.
4. `parity: history_mismatches` equals 0.
5. `parity: rest_errors` equals 0.
6. `parity: grpc_errors` equals 0.
7. `parity: parity_ok` equals `true`.
8. `fixture: 30 CREATED parcels`.
9. `fixture: 40 IN_TRANSIT parcels`.
10. `fixture: 30 DELIVERED parcels`.
11. `fixture: limit=100 returns all 100 parcels in one page`.

No conditional assertions. Pass requires all eleven.

### 2.5 PREDICTED outcome

`parcels_checked=100`, both mismatch counters 0, both error counters 0, `parity_ok=true`; the status filter returns 30, 40 and 30 parcels and `limit=100` returns all 100 (`nextCursor` null). The prediction rests on `TrackingService` being the only code that computes values and on the mapper converting only types, not content. Expected duration (ESTIMATE): 10 to 30 s (200 tracking calls and 100 history calls; the first call includes the lab tools build).
The prediction would be wrong if `grpc-java` or the protobuf plugin fails to resolve (check C-02: `grpc_errors` would then be 100 or `parity` would exit non-zero) or if Jackson 3 serialises a `null` differently from the contract (check C-03).

### 2.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| `tracking_mismatches` above 0 with `mismatch=...` lines naming one field | the gRPC mapper converts that field differently (the enum string, the empty-string-for-null rule of `estimated_delivery`, `last_event`) | the `mismatch=` text names parcel and field; compare `bash scripts/grpc.sh --method GetTracking --parcel <id>` with the REST body of the same parcel |
| `history_mismatches` above 0 | a different effective limit (0 means 20 in proto) or an off-by-one in `next_cursor` | compare `limit` and `nextCursor` of page 1 on both protocols for `PP-000050` |
| `grpc_errors` above 0 | 20402 is not serving, or a call failed | `bash scripts/health.sh` (`grpc=`), `.run/logs/tracking.log` line `gRPC server listening on 127.0.0.1:20402`; `grpc-call` for one id |
| `rest_errors` above 0 | REST failed (port, JVM down) | `bash scripts/health.sh`; `curl -i` of one parcel |
| wrong status counts | the fixture generator or the list filter changed | `FixtureTest` expectation (30/40/30); `curl ...?status=CREATED` count |
| exit 2 | no runtime, lab off, reactive runtime, or `--grpc-off` | the printed hint |

### 2.7 What a failure teaches

Two protocols over one domain stay equal only if neither adapter computes anything. The classic drift is a nullable value (REST `null`, proto empty string) or an enum mapped in two places. The lesson generalises: when an API is exposed twice, test equality over the whole dataset in the pipeline, not over samples.

### 2.8 Root cause, fix and retest

Fix: keep the REST and gRPC adapters thin, let both call `TrackingService` with the same arguments, map enums and null conventions in exactly one place (`GrpcMapper`), and document the null rule once (proto header comment). Retest: `bash scripts/run-scenario.sh S04-01`.

### 2.9 Rollback and cleanup

Read-only after the reset; `bash scripts/seed.sh` re-creates the fixture at any time. No restart, nothing left running by the scenario. Full cleanup (destructive, explicit): `bash scripts/reset.sh --yes`.

### 2.10 Production adaptation

Run a parity job like this one in the release pipeline for every API exposed on two protocols, against production-shaped data, and make a mismatch block the release; generate both adapters from one contract where possible; compare `p99`, not only equality, before moving consumers (see S04-09).

### 2.11 Results (blank)

| Run | Date | `scenario_result` | assertions / failed | `parcels_checked` | tracking / history mismatches | `rest_errors` / `grpc_errors` | counts CREATED / IN_TRANSIT / DELIVERED / all | Notes |
|---|---|---|---|---|---|---|---|---|
| 1 | | | | | | | | |

## 3. S04-02 Invalid ids and payloads are rejected, on both protocols

### 3.1 Purpose and business impact

Anything that reaches the service from outside is hostile or broken until proven otherwise: typos in tracking numbers, truncated JSON, a body the size of a movie, a client that streams without announcing a length. The service must answer each with a precise status and a stable machine-readable error code, must never write anything, and must never leak a stack trace or class name (which tell an attacker the framework and its version).
Spec link: "invalid ID and payload rejected" (4A, Week 04); section 4 "malformed payload".

### 3.2 How to run

Prerequisites: mvc runtime running (lab fine, not required), Java 21 (`grpc-call`), curl, `.run/courier-token` (generated by `start.sh`). Configuration keys to change: `Limits.MAX_BODY_BYTES` (16384) in core with `BodyLimitFilter` (MVC) and `RequestFilters` (reactive); the token changes at every start.

```bash
# working directory: week-04
bash scripts/start.sh            # lab mode is fine too
bash scripts/run-scenario.sh S04-02
```

### 3.3 Steps, baseline command, fault injection and observation

The script sends twelve REST requests and four gRPC calls. The fault IS the bad input; the control is the exact status and `error` code each must produce. Table of the twelve REST cases (all PREDICTED):

| # | Request | Status | `error` | Why this check fires |
|---|---|---|---|---|
| 1 | `GET /api/v1/parcels/PP-12/tracking` | 400 | `invalid_parcel_id` | id regex `^PP-[0-9]{6}$` fails, before any lookup |
| 2 | `GET /api/v1/parcels/PP-000999/tracking` | 404 | `parcel_not_found` | valid shape, not in the fixture |
| 3 | `GET .../PP-000050/history?limit=0` | 400 | `invalid_limit` | limit is 1..100 |
| 4 | `GET .../PP-000050/history?cursor=not-a-cursor` | 400 | `invalid_cursor` | not base64url of `h1:<seq>` |
| 5 | `GET /api/v1/parcels?status=LOST` | 400 | `invalid_status` | unknown status name |
| 6 | `GET .../PP-000050/eta` with `X-Deadline-Ms: 0` | 400 | `invalid_deadline` | range is 1..5000 |
| 7 | `POST events` with the body `{"eventId":` | 400 | `malformed_json` | truncated JSON |
| 8 | `POST events` with an extra property `"colour"` | 400 | `invalid_request` | strict reader rejects unknown properties |
| 9 | `POST events`, 16385-character `note` inside valid JSON | 413 | `payload_too_large` | declared length above 16384, decided from the header |
| 10 | `POST events` with `Transfer-Encoding: chunked` (no `Content-Length`) | 411 | `length_required` | the size filter wants a declared length |
| 11 | `POST events` with `Content-Type: text/plain` | 415 | `unsupported_media_type` | only `application/json` |
| 12 | `POST events` without `X-Courier-Token` | 401 | `unauthorized` | valid body, token missing |

The four gRPC calls through `grpc_call`: `GetTracking PP-12` (INVALID_ARGUMENT, `invalid_parcel_id`), `GetTracking PP-000999` (NOT_FOUND, `parcel_not_found`), `ListHistory PP-12` (INVALID_ARGUMENT), `ListHistory PP-000050 --cursor not-a-cursor` (INVALID_ARGUMENT). `grpc-call` accepts any identifier-shaped id so that the SERVER, not the tool, rejects `PP-12` (17 section 8 item 25 FIXED).
The oversize body is valid JSON with a 16385-character `note` (the size check runs before parsing, so raw bytes would also do). The missing Content-Length is produced with `-H 'Transfer-Encoding: chunked' -H 'Expect:'` (the empty `Expect:` switches off curl's 100-continue wait). Manual equivalents of the hardest cases (token over stdin):

```bash
# working directory: week-04
curl -sS -w '\n%{http_code}\n' http://127.0.0.1:20401/api/v1/parcels/PP-12/tracking
BIG="$(head -c 16385 /dev/zero | LC_ALL=C tr '\0' 'a')"
printf 'header = "X-Courier-Token: %s"\n' "$(cat .run/courier-token)" | curl -sS -w '\n%{http_code}\n' -K - -X POST \
  http://127.0.0.1:20401/api/v1/parcels/PP-000031/events -H 'Content-Type: application/json' \
  --data "{\"eventId\":\"rb-s0402-0001\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"$BIG\"}"
printf 'header = "X-Courier-Token: %s"\n' "$(cat .run/courier-token)" | curl -sS -w '\n%{http_code}\n' -K - -X POST \
  http://127.0.0.1:20401/api/v1/parcels/PP-000031/events -H 'Content-Type: application/json' -H 'Transfer-Encoding: chunked' -H 'Expect:' \
  --data '{"eventId":"rb-s0402-0002","status":"IN_TRANSIT","location":"Aster Hub","note":"x"}'
bash scripts/grpc.sh --method GetTracking --parcel PP-12
```

Observation: the printed lines `  <label>: HTTP <code> <body>`, the collected bodies for the leak check, and the `grpc-call` outputs. The order of checks the code enforces: size and length (411, 413) first, then authorisation (503 or 401), then id validation (400), then media type (415), then body syntax and shape (400), then field rules and state inside the service (404, 400, 409). That order is why a wrong token on an oversize body is 413, not 401 (17 section 8 item 33).

### 3.4 Fixed assertions (32, from the script)

For each of the twelve REST cases two assertions (24): `<label>: status <code>` and `<label>: error code <code>`, in the order listed in the table above. Then eight more: `grpc GetTracking bad id: grpc_status` is `INVALID_ARGUMENT` (25); `grpc GetTracking bad id: error_code` is `invalid_parcel_id` (26); `grpc GetTracking unknown id: grpc_status` is `NOT_FOUND` (27); `grpc GetTracking unknown id: error_code` is `parcel_not_found` (28);
`grpc ListHistory bad id: grpc_status` is `INVALID_ARGUMENT` (29); `grpc ListHistory bad cursor: grpc_status` is `INVALID_ARGUMENT` (30); no REST error body matches `Exception|org\.|java\.|at com\.` (31); no gRPC output matches the same pattern (32). No conditional assertions.

### 3.5 PREDICTED outcome

Every case answers exactly the status and code in the table; every error body has the shape `{"status":N,"error":"code","message":"text"}`; gRPC answers INVALID_ARGUMENT (bad id, bad cursor) or NOT_FOUND (unknown id); no body contains a class or package name; no case changes any parcel (no event is appended, which you can confirm by comparing `eventCount` of `PP-000031` before and after the run: it must be unchanged). Expected duration (ESTIMATE): 10 to 20 s (each gRPC call starts a JVM).
The prediction would be wrong in four known ways: a Tomcat-level rejection answers Boot's body instead of the contract body (17 section 8 item 16, not exercised by these twelve cases); `Transfer-Encoding: chunked` may be buffered by the container before the filter looks (check C-15); the strict reader property name may differ in Jackson 3 (check C-03); and on the reactive runtime the same cases give the same status and code but other message texts (item 18).

### 3.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| 500 `internal_error` instead of a 400 | an exception was not mapped | `.run/logs/tracking.log` line `unexpected error, request <id>` with the request id of the response header |
| 400 with a framework message and an unknown code | the framework default handler answered before the contract handler | the `error` value is not in the 21-code list; `ApiExceptionHandler` order |
| 401 instead of 411, 413 or 415 | the order of checks changed (size and type before the token) | status of case 9 and 10 |
| 201 for case 8 | the strict reader is off (`spring.jackson.deserialization.fail-on-unknown-properties`, check C-03) | `GET tracking` shows `eventCount` increased |
| 200 or 400 instead of 411 for case 10 | the container buffered the chunked body, or the client sent a length (check C-15) | `curl -v` shows `Transfer-Encoding: chunked` and no `Content-Length` |
| class names in a body | a raw exception message reached the client | the leak assertion output names the pattern |
| gRPC `UNKNOWN` or `INTERNAL` | the status mapping lacks a code | `grpc.byCode` in `/lab/stats` |

### 3.7 What a failure teaches

Input validation is an ordering problem as much as a regex problem: cheap, safe checks (length, media type, token) must run before expensive ones (parsing), and every rejection must use the same envelope so that clients can branch on `error` and never on message text.

### 3.8 Root cause, fix and retest

Fix: map every framework exception to the contract error body in one handler, validate in the fixed order (size and length, authorisation, id, body, fields, state), and keep messages free of internals. Retest: `bash scripts/run-scenario.sh S04-02`.

### 3.9 Rollback and cleanup

Nothing is written; no restart. `bash scripts/seed.sh` or a restart re-creates the fixture. Full cleanup: `bash scripts/reset.sh --yes`.

### 3.10 Production adaptation

Apply the same size, media-type and unknown-field limits at the edge (gateway) as well as in the service, return one error envelope everywhere, log the request id (never the body) with each rejection, and rate-limit repeated rejections per client.

### 3.11 Results (blank)

| Case | Observed status | Observed `error` | Case | Observed status | Observed `error` |
|---|---|---|---|---|---|
| 1 bad id | | | 7 malformed JSON | | |
| 2 unknown id | | | 8 unknown property | | |
| 3 bad limit | | | 9 oversize body | | |
| 4 bad cursor | | | 10 no Content-Length | | |
| 5 bad status | | | 11 wrong media type | | |
| 6 bad deadline | | | 12 no token | | |

| gRPC call | Observed `grpc_status` | Observed `error_code` |
|---|---|---|
| `GetTracking PP-12` | | |
| `GetTracking PP-000999` | | |
| `ListHistory PP-12` | | |
| `ListHistory` bad cursor | | |

| `scenario_result` | assertions / failed | leak check REST / gRPC | Notes |
|---|---|---|---|
| | | | |

## 4. S04-03 Pagination walks a 45-event history without gaps or duplicates

### 4.1 Purpose and business impact

A partner downloads the full event history of a parcel page by page while couriers keep scanning it. With offset paging (`page=3`) a new event shifts every later row: the partner sees duplicates or silently misses events. Keyset cursors ("continue after sequence number N") are stable for appends. A tampered or foreign cursor must be refused, not guessed.
Spec link: "tracking and paginated history APIs" (4A, Week 04); section 4 "pagination".

### 4.2 How to run

Prerequisites: a runtime with lab endpoints running (any runtime, REST only), curl, `.run/courier-token`. Configuration keys to change: the page size (query parameter `limit` 1..100, default 20) and `Limits.MAX_LIMIT`; the cursor format (`Cursor.encodeSeq` and `decodeSeq`).

```bash
# working directory: week-04
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S04-03
```

### 4.3 Steps, baseline command, fault injection and observation

`PP-000050` has 45 events, so `limit=20` gives pages of 20, 20 and 5. Steps: (1) `POST /lab/reset`, then walk the history by following `nextCursor` (at most 6 pages) and collect every `"seq"`; (2) tamper with the page-1 cursor and use a parcel LIST cursor on a history; (3) fetch page 1, append one courier event to `PP-000050` (seq 46), then fetch page 2 and page 3 with the cursors from before the append; (4) re-walk the history (now 46 events); finally `POST /lab/reset`.
A deviation from the first plan is documented in the script header: the page-1 cursor is `base64url("h1:20")` = `aDE6MjA`; appending a letter such as `x` gives `aDE6MjAx`, which decodes to `h1:201` and is a VALID cursor (an empty page past the end), so the tampering appends `*`, which is not in the base64url alphabet. Manual walk:

```bash
# working directory: week-04
curl -sS -X POST http://127.0.0.1:20401/lab/reset
curl -sS "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20"
curl -sS "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20&cursor=aDE6MjA"
curl -sS "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20&cursor=aDE6NDA"
curl -sS -w '\n%{http_code}\n' "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20&cursor=aDE6MjA*"
curl -sS "http://127.0.0.1:20401/api/v1/parcels?limit=20"          # note nextCursor, an l1: cursor (ILLUSTRATIVE: bDE6UFAtMDAwMDIw)
curl -sS -w '\n%{http_code}\n' "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20&cursor=bDE6UFAtMDAwMDIw"
printf 'header = "X-Courier-Token: %s"\n' "$(cat .run/courier-token)" | curl -sS -K - -X POST http://127.0.0.1:20401/api/v1/parcels/PP-000050/events \
  -H 'Content-Type: application/json' --data '{"eventId":"rb-s0403-0001","status":"IN_TRANSIT","location":"Aster Hub","note":"appended between pages"}'
curl -sS -X POST http://127.0.0.1:20401/lab/reset
```

### 4.4 Fixed assertions (16, from the script)

1. `lab reset answers 200`. Clean walk: 2. three pages; 3. page sizes `20 20 5`; 4. the concatenated `seq` list is exactly 1..45; 5. the last page has `nextCursor` null. Tampered cursor: 6. status 400; 7. error code `invalid_cursor`. List cursor on a history: 8. status 400; 9. error code `invalid_cursor`.
Interleaved walk: 10. the courier event between the pages answers 201; 11. page 2 starts at `seq` 21; 12. no duplicate `seq`; 13. the walk covers exactly 1..46 (the new event is not skipped). Final re-walk: 14. three pages; 15. page sizes `20 20 6`; 16. 46 events. No conditional assertions.

### 4.5 PREDICTED outcome

The clean walk returns 20 + 20 + 5 events, the concatenated `seq` list is exactly 1..45, the last page has `"nextCursor":null`. A cursor with `*` appended and a list cursor both give 400 `invalid_cursor`. In the interleaved walk the append of seq 46 between page 1 and page 2 changes nothing for the cursor: page 2 starts at 21, nothing repeats, and the new event shows up at the end of the last page (seq 41..46, six events).
A fresh walk afterwards reads 46 events in pages of 20, 20 and 6. Expected duration (ESTIMATE): 5 to 10 s. Why offset paging would differ (ILLUSTRATIVE contrast, not run): with `offset=20` after an append at the HEAD of a newest-first list the second page would repeat event 20; here the order is oldest first and the cursor is a sequence number, so an append can only add to the end.
The prediction would be wrong if the cursor decoder accepts the `*` (Java's `Base64.getUrlDecoder` is strict, which is the assumption) or if the service ordering is not by sequence number.

### 4.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| page 2 starts at 20 or 22 | the cursor is off by one (inclusive instead of exclusive) | first `seq` of page 2 in the output |
| a duplicate after the append | the cursor is an offset, not a sequence number | `DUPS` line in the output (`duplicates=`) |
| `seq` 46 missing in the interleaved walk | the cursor pinned a snapshot | the interleaved seq list ends at 45 |
| 200 for the tampered cursor | the decoder accepts garbage | status of step 2 |
| 500 for the tampered cursor | the decode error is not mapped | `.run/logs/tracking.log` `unexpected error` line |
| page sizes `20 20 6` missing in the re-walk | the append did not persist (it answered 201 but was lost) | `eventCount` of `PP-000050` |

### 4.7 What a failure teaches

Stable paging for growing data needs an opaque, validated, exclusive "after key" value and a sort key that never changes. The scenario also shows the limits of keyset paging (10 in 17 section 8: no total count, no random page access, the list cursor assumes ids are never deleted).

### 4.8 Root cause, fix and retest

Fix: keep the cursor an opaque, validated, exclusive "after seq N" value and never expose page numbers or offsets for data that grows. Retest: `bash scripts/run-scenario.sh S04-03`.

### 4.9 Rollback and cleanup

The scenario ends with `POST /lab/reset` (`PP-000050` back to 45 events); `bash scripts/seed.sh` does the same at any time. No restart. Full cleanup: `bash scripts/reset.sh --yes`.

### 4.10 Production adaptation

Sign or encrypt cursors if they must not be forged, expire them, cap the page size, index the sort key, and add a total count only if the product needs it (it costs a scan and is stale a moment later).

### 4.11 Results (blank)

| Run | Date | `scenario_result` | assertions / failed | clean walk sizes | interleaved seq list | re-walk sizes | Notes |
|---|---|---|---|---|---|---|---|
| 1 | | | | | | | |

## 5. S04-04 Courier updates, transitions and duplicate suppression

### 5.1 Purpose and business impact

Couriers' handheld scanners post status events over flaky mobile networks, so the same scan is often sent twice. The service must apply it once (idempotent by `eventId`), refuse a different scan that reuses the id, refuse impossible state changes (a delivered parcel cannot go back in transit) and refuse anyone without the courier token. Otherwise customers see duplicated scans, parcels that "un-deliver" themselves, or forged statuses.
Spec link: "courier updates status" (4A, Week 04); duplicate and retry behaviour (section 7).

### 5.2 How to run

Prerequisites: a runtime with lab endpoints running (any runtime, REST only), curl, `.run/courier-token`. Configuration keys to change: `ParcelStatus.canBeFollowedBy` (the transition table: CREATED to IN_TRANSIT, IN_TRANSIT to IN_TRANSIT or DELIVERED, DELIVERED to nothing), the event id rule `^[A-Za-z0-9._-]{8,64}$`, and `parcelpath.courier-token`.

```bash
# working directory: week-04
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S04-04
```

### 5.3 Steps, baseline command, fault injection and observation

Steps (every step ends with `GET tracking` to read `status` and `eventCount`): (0) reset; `PP-000030` is CREATED with one event; (1) first event IN_TRANSIT at `Aster Hub` with a new `eventId`; (2) the identical request again (a replay); (3) the same `eventId` with `location` `Birch Depot`; (4) IN_TRANSIT on the DELIVERED parcel `PP-000100`;
(5) DELIVERED on `PP-000031` (IN_TRANSIT) and then IN_TRANSIT again; (6) a fresh `eventId` with the fake header `X-Courier-Token: not-the-token` (a fresh id so only the token can be the reason); finally reset. Manual first event and replay (token over stdin):

```bash
# working directory: week-04
curl -sS -X POST http://127.0.0.1:20401/lab/reset
for i in 1 2; do
  printf 'header = "X-Courier-Token: %s"\n' "$(cat .run/courier-token)" | curl -sS -i -K - -X POST http://127.0.0.1:20401/api/v1/parcels/PP-000030/events \
    -H 'Content-Type: application/json' --data '{"eventId":"rb-s0404-0001","status":"IN_TRANSIT","location":"Aster Hub","note":"picked up"}'
done
curl -sS http://127.0.0.1:20401/api/v1/parcels/PP-000030/tracking
```

PREDICTED: the first iteration `201` with `"replayed":false`, the second `200` with `"replayed":true`, and `eventCount` 2 in the final tracking call.

### 5.4 Fixed assertions (24, from the script)

1. `lab reset answers 200`. Initial state: 2. `PP-000030 starts CREATED`; 3. `PP-000030 starts with 1 event`. First event: 4. answers 201; 5. `replayed` is false; 6. `PP-000030` is IN_TRANSIT; 7. `eventCount` 2. Replay: 8. answers 200; 9. `replayed` is true; 10. `eventCount` unchanged (2).
Id reuse: 11. same `eventId` with a different location answers 409; 12. error code `event_id_reused`; 13. `eventCount` unchanged (2). Delivered parcel: 14. IN_TRANSIT on a delivered parcel answers 409; 15. error code `invalid_transition`; 16. `PP-000100` stays DELIVERED. `PP-000031`: 17. DELIVERED answers 201; 18. `PP-000031` is DELIVERED; 19. IN_TRANSIT after DELIVERED answers 409; 20. error code `invalid_transition`.
Wrong token: 21. answers 401; 22. error code `unauthorized`; 23. `eventCount` of `PP-000030` unchanged (2); 24. `PP-000030` is still IN_TRANSIT. No conditional assertions.

### 5.5 PREDICTED outcome

`PP-000030` goes CREATED to IN_TRANSIT with `eventCount` 1 to 2 on the first post; the replay answers 200 with `replayed` true and the count stays 2; the same `eventId` with another location answers 409 `event_id_reused` and the count stays 2; the delivered parcel `PP-000100` refuses IN_TRANSIT with 409 `invalid_transition` and stays DELIVERED; `PP-000031` accepts DELIVERED (201) and then refuses IN_TRANSIT (409);
the wrong token answers 401 `unauthorized` and appends nothing. Expected duration (ESTIMATE): about 5 s. The prediction would be wrong if the idempotency record is per-request (a replay would append) or if the comparison of "same content" ignores `note` or `location` (id reuse would be accepted).

### 5.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| 201 for the replay | the idempotency lookup is missing or per-request | `replayed` false in the second body; count 3 |
| a replay count of 3 | the duplicate was appended before it was recognised | `eventCount` after step 2 |
| 200 for the id reuse | only the `eventId` is compared, not the content | status of step 3 |
| 409 instead of 401 for the wrong token | authorisation runs after the transition check (wrong order) | status of step 6 |
| a counter that moves after a refusal | the append is not atomic with the validation | `eventCount` after steps 3, 4 and 6 |
| 201 for IN_TRANSIT on the delivered parcel | the transition table allows DELIVERED to IN_TRANSIT | status of step 4; `ParcelStatus.canBeFollowedBy` |

### 5.7 What a failure teaches

At-least-once delivery from a client plus a server that applies an effect once is idempotency, and it needs a key, a stored fingerprint of the content and an atomic check-and-append. A key that is accepted with different content is a client bug that must be loud (409), not silently merged. State machines belong in the domain, not in the controller.

### 5.8 Root cause, fix and retest

Fix: validate everything, then append and record the `eventId` in one atomic step; compare the stored content on a repeated `eventId`; check the token first. Retest: `bash scripts/run-scenario.sh S04-04`.

### 5.9 Rollback and cleanup

The scenario ends with `POST /lab/reset`; `bash scripts/seed.sh` does the same at any time. No restart. Full cleanup: `bash scripts/reset.sh --yes`.

### 5.10 Production adaptation

Make the idempotency record durable and shared (a database unique key on the `eventId`), expire old ids deliberately, use one credential per courier with rotation (17 section 8 item 3), and alert on bursts of refused transitions (a sign of buggy scanner firmware).

### 5.11 Results (blank)

| Step | Observed HTTP | Observed `replayed` / `error` | Observed `status` | Observed `eventCount` |
|---|---|---|---|---|
| 0 initial `PP-000030` | | | | |
| 1 first event | | | | |
| 2 replay | | | | |
| 3 id reuse | | | | |
| 4 delivered parcel `PP-000100` | | | | |
| 5a DELIVERED on `PP-000031` | | | | |
| 5b IN_TRANSIT afterwards | | | | |
| 6 wrong token | | | | |

| `scenario_result` | assertions / failed | Notes |
|---|---|---|
| | | |

## 6. S04-05 A delayed courier triggers a bounded timeout; the unbounded baseline hangs

### 6.1 Purpose and business impact

The ETA comes from a separate courier-planning service. When that service slows down (here: 3 seconds per call) a service without a timeout budget keeps every caller waiting, holds a thread per caller and eventually stops answering even the cheap tracking requests. With a deadline budget the slow dependency is cut off in about the time the caller agreed to wait (504 `deadline_exceeded`) and everything else keeps working.
This is the smallest model of a retry storm and cascading failure. Spec link: "delayed courier service triggers bounded timeout" (4A, Week 04); million-user lab item 3 in miniature (bounded admission, deadlines, protected capacity). The idea: a deadline is a budget that shrinks as it crosses hops (courier call timeout = `max(1, remaining - 50)` ms).
A timeout without cancellation leaks work; an unbounded client turns a slow dependency into a thread, connection and memory exhaustion.

### 6.2 How to run

Prerequisites: Java 21, Maven (first build), curl, ports 20401 (or 20404) and 20405 free. The scenario RESTARTS the runtime twice (`start.sh --lab --courier-delay-ms 3000`, then the same with `--unbounded-courier`) and restores the default at the end, also on failure or Ctrl-C. Configuration keys to change: the request header `X-Deadline-Ms` (1..5000, default 1000), `parcelpath.deadline.default-ms`, `max-ms`, `reserve-ms` (50), `parcelpath.courier.connect-timeout-ms` (200);
the flaw is `parcelpath.lab.unbounded-courier=true` (`start.sh --unbounded-courier`, refused without `--lab`).

```bash
# working directory: week-04
bash scripts/run-scenario.sh S04-05            # self-restarting: no preparation needed
```

### 6.3 Steps, baseline command, fault injection and observation

Part A (bounded, the default): `restart_runtime --lab --courier-delay-ms 3000`; reset the lab counters; start `GET .../PP-000050/eta` with `X-Deadline-Ms: 500` in the background; in the same period `GET .../PP-000050/tracking`; read both `HTTP_TIME_MS` and `courier.timeouts`. Part B (BASELINE, FLAWED ON PURPOSE): `restart_runtime --lab --unbounded-courier --courier-delay-ms 3000`; the same ETA request (the header is ignored), a second ETA for `PP-000051`, the simulator's `requests` and `runtime.unboundedCourier`.
Isolated baseline command (run it alone to see the flaw, then restore):

```bash
# working directory: week-04
bash scripts/start.sh --lab --unbounded-courier --courier-delay-ms 3000
curl -sS -H 'X-Deadline-Ms: 500' -w '\n%{http_code} %{time_total}\n' http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta
bash scripts/start.sh --lab                      # restore the default
```

Bounded comparison (the corrected behaviour) with the same slow courier:

```bash
# working directory: week-04
bash scripts/start.sh --lab --courier-delay-ms 3000
curl -sS -H 'X-Deadline-Ms: 500' -w '\n%{http_code} %{time_total}\n' http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta
curl -sS -w '\n%{http_code} %{time_total}\n' http://127.0.0.1:20401/api/v1/parcels/PP-000050/tracking
curl -sS "http://127.0.0.1:20401/lab/stats?format=flat" | grep -E '^courier\.'
bash scripts/courier.sh stats
```

Observation (every value is PREDICTED, nothing was run): in part A the courier call gets `max(1, 500 - 50)` = 450 ms; the handler waits at most 450 + 25 ms (`SAFETY_MS`), so the 504 arrives after about 450 to 500 ms; the courier simulator still sleeps and counts an abort about 2.5 s later when its write fails (the exchange was closed by the client timeout). The request carries `X-Deadline-Ms: <remaining>` to the courier, which only records it (`lastDeadlineHeaderMs`).

### 6.4 Fixed assertions (12, from the script)

Part A (6): 1. `bounded: ETA with a 500 ms budget answers 504`; 2. error code `deadline_exceeded`; 3. the 504 arrives in under 1500 ms; 4. tracking answers 200 while the ETA is waiting; 5. tracking answers in under 500 ms; 6. `lab courier.timeouts` is at least 1.
Part B, the flawed baseline (6): 7. the ETA request waits for the courier and answers 200; 8. `etaMinutes` of `PP-000050` is 35 (`15 + (50 * 7) % 165`); 9. the answer needs at least 2500 ms (the deadline was ignored); 10. the second ETA also answers 200; 11. the courier simulator received at least 2 requests; 12. `unboundedCourier` is `true` in `/lab/stats` (`runtime.unboundedCourier`). A failed restart aborts the scenario with status 1. No conditional assertions.

### 6.5 PREDICTED outcome

Part A: the 504 `deadline_exceeded` arrives after about 500 ms (PREDICTED within budget plus 150 ms, check C-20; asserted at 1500 ms to leave slack on a busy laptop); tracking answers 200 in a few milliseconds although the ETA request is still in flight (one handler thread waits, 199 Tomcat threads are free); `courier.timeouts` is 1.
Part B: the deadline header is ignored, the request returns 200 only after the courier answered, about 3000 ms (asserted at least 2500 ms), with `etaMinutes` 35; the second ETA (`PP-000051`, `etaMinutes` 42) takes about 3 s as well. Expected duration (ESTIMATE): 1 to 3 minutes (two JVM starts; the timed requests take about 0.5 s and 6 s).
Little's law for the harm (ILLUSTRATIVE, ASSUMPTION: 20 Tomcat threads, 3 s courier, 5 ETA calls per second): `L = 5 x 3 = 15` threads held by ETA waits, 75 percent of the pool, so a burst of 7 calls per second already exhausts it and tracking requests queue behind it. The prediction would be wrong if the first request after a restart pays JVM warm-up (the tracking assertion at 500 ms has no warm-up request, check C-20; repeat before believing a failure there).

### 6.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| a 504 that takes about 3 s | the budget is not applied to the courier call (the baseline code path is active) | `curl -sS .../lab/config` shows `courier.unbounded` true (the script header says "unboundedCourier"; `/lab/stats` names it `runtime.unboundedCourier`) |
| a 502 | the courier is down or the base URL is wrong | `bash scripts/courier.sh status`; `/lab/config` `courier.baseUrl` |
| a slow tracking answer during part A | handler threads exhausted, or a cold first request | `requests.maxInFlight`; repeat the scenario once warm |
| part B returning 504 | the unbounded flag did not reach the runtime | `runtime.unboundedCourier` false; `start.sh` effective settings line `effective unbounded ETA` |
| `courier.timeouts` 0 in part A | the 504 came from another path (awaitEta timeout before the client timeout) or the stats were reset after the call | `courier.unavailable`, `courier.cancelled`; counters are cumulative since the reset |

### 6.7 What a failure teaches

A timeout must come from the caller's remaining budget, be propagated downstream (`X-Deadline-Ms`) and be mapped to a distinct status (504) from a connection failure (502). A bounded wait is also a bounded resource: the baseline holds one platform thread per slow call, which is the mechanism behind cascading failure.

### 6.8 Root cause, fix and retest

Fix: give every outbound call a timeout derived from the caller's remaining budget (request deadline minus a reserve), propagate the remaining budget in a header, map the timeout to 504 and the connection failure to 502, and never use an unbounded wait. Retest: `bash scripts/run-scenario.sh S04-05`.

### 6.9 Rollback and cleanup

`bash scripts/start.sh --lab` restores the default; `bash scripts/courier.sh delay 0` resets the simulator delay while it runs. The exit trap kills background jobs and restores the default runtime (`restore_default_runtime`). The scenario also leaves `.run/results/s0405-<pid>-eta.txt` (a three-line capture of the background ETA call). Full cleanup: `bash scripts/reset.sh --yes`.

### 6.10 Production adaptation

Budget equals client deadline minus a reserve, propagated across hops (gRPC does this natively); add a circuit breaker and a bulkhead around the dependency, shed load when the budget is already spent, and alert on the timeout rate, not on the average latency.

### 6.11 Results (blank)

| Part | Request | Observed HTTP | Observed `error` / `etaMinutes` | Observed time (ms) | Notes |
|---|---|---|---|---|---|
| A bounded | ETA, `X-Deadline-Ms: 500` | | | | |
| A bounded | tracking during the wait | | | | |
| B baseline | ETA, header ignored | | | | |
| B baseline | second ETA `PP-000051` | | | | |

| `courier.timeouts` (A) | simulator `requests` (B) | `runtime.unboundedCourier` (B) | `scenario_result` | assertions / failed |
|---|---|---|---|---|
| | | | | |

## 7. S04-06 Deadlines propagate and cancellation reaches the courier

### 7.1 Purpose and business impact

When a caller gives up (its deadline passed, the user closed the app) the work done on its behalf is waste: a slow courier call that nobody waits for still holds a connection and a thread, and under load that waste becomes an outage. gRPC carries the caller's deadline and cancellation to the server, which can stop the downstream call.
A plain REST handler on a blocking thread does not notice that the client left and keeps waiting (known defect 7, intentionally shown). This scenario shows both behaviours side by side. Spec link: "slow downstream, deadlines, cancellation" (7A.C, Week 04); million-user lab item 3 in miniature.

### 7.2 How to run

Prerequisites: `mvc-platform` or `mvc-virtual` running with lab endpoints, Java 21 (`grpc-call` and `abort`), curl; the scenario sets the courier delay to 3000 ms and back to 0 at the end (also on failure or Ctrl-C). Configuration keys to change: the gRPC client deadline (`--deadline-ms`), the courier delay (`bash scripts/courier.sh delay N`, `start.sh --courier-delay-ms`), `parcelpath.deadline.*`; the cancellation listener lives in `ParcelTrackingGrpcService`.

```bash
# working directory: week-04
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S04-06
```

### 7.3 Steps, baseline command, fault injection and observation

Steps: (1) `courier_set_delay 3000`, `lab_stats_reset`, `courier_stats_reset`; (2) `grpc_call --method GetEta --parcel PP-000050 --deadline-ms 300` and, after it, `--cancel-after-ms 200`; (3) a bounded poll (10 x 0.5 s) until `lab courier.cancelled` is at least 1 and the simulator's `aborted` is at least 1; (4) wait until the simulator's `inFlight` is 0 (at most 10 x 0.5 s), reset both counter sets;
(5) BASELINE (FLAWED, known defect 7): `abort --base $BASE_URL --requests 3 --abort-after-ms 300 --deadline-ms 5000`, poll (at most 12 x 0.5 s) until the simulator finished all three calls (`completed + aborted >= 3`), read `aborted` and `courier.cancelled`; finally `courier_set_delay 0`. The REST deadline is 5000 ms on purpose: with the default 1000 ms the handler would time out and close the courier exchange itself,
and the simulator would count an abort that has nothing to do with the client leaving. Isolated baseline:

```bash
# working directory: week-04
bash scripts/courier.sh delay 3000
bash scripts/courier.sh reset
curl -sS -X POST http://127.0.0.1:20401/lab/stats/reset
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli abort --base http://127.0.0.1:20401 --requests 3 --abort-after-ms 300 --deadline-ms 5000
sleep 4
bash scripts/courier.sh stats            # PREDICTED: completed 3, aborted 0
curl -sS "http://127.0.0.1:20401/lab/stats?format=flat" | grep -E '^courier\.'    # PREDICTED: cancelled=0
bash scripts/courier.sh delay 0
```

The corrected comparison (gRPC cancel):

```bash
# working directory: week-04
bash scripts/courier.sh delay 3000
bash scripts/grpc.sh --method GetEta --parcel PP-000050 --cancel-after-ms 200     # PREDICTED grpc_status=CANCELLED
sleep 4
bash scripts/courier.sh stats            # PREDICTED: aborted at least 1
curl -sS "http://127.0.0.1:20401/lab/stats?format=flat" | grep -E '^courier\.cancelled'
bash scripts/courier.sh delay 0
```

Assertions about `courier.cancelled` are made only after an EXPLICIT client cancel, never after a deadline: with the 50 ms reserve the courier call ends as a TIMEOUT (`courier.timeouts`) about 50 ms before the gRPC context deadline (17 section 8 items 30 and 35, FIXED).

### 7.4 Fixed assertions (7, from the script)

1. `gRPC GetEta with a 300 ms deadline` gives `DEADLINE_EXCEEDED`. 2. `gRPC GetEta cancelled by the client after 200 ms` gives `CANCELLED`. 3. `lab courier.cancelled` counted the cancelled courier call (at least 1). 4. the courier simulator saw an aborted exchange (`aborted` at least 1).
5. `REST abort: the lab tool closed 3 sockets` (`aborted` of the `abort` tool equals 3). 6. documents a limitation (known defect 7): the REST client abort on MVC leaves the courier `aborted` at 0. 7. documents a limitation (known defect 7): it leaves `lab courier.cancelled` at 0. No conditional assertions. Assertions 6 and 7 assert a DEFECT: if MVC ever propagates disconnects they will fail and must be updated together with the register of defects.

### 7.5 PREDICTED outcome

The 300 ms gRPC deadline ends with `DEADLINE_EXCEEDED` after about 300 ms and the 200 ms client cancel ends with `CANCELLED`; the server cancels the in-flight `HttpClient` call (`CompletableFuture.cancel(true)`), so `courier.cancelled` reaches at least 1, and the simulator sees an IOException when it finally writes its answer (about 3 s after the request arrived), so its `aborted` counter reaches at least 1 within the 5 s poll.
For REST on MVC the three clients disconnect after 300 ms but the handler threads keep waiting for the courier (3 s), the courier writes its three answers successfully, so `aborted` stays 0 and `courier.cancelled` stays 0 (`courier.ok` becomes 3): the client disconnect was not propagated. Expected duration (ESTIMATE): 20 to 40 s (3 s courier calls, two polls, a few JVM starts for the lab tools).
The prediction would be wrong in three ways: the simulator may not register the failed write (check C-11), cancelling the `sendAsync` future may not close the exchange (check C-09), and the gRPC context listener may not run on the deadline (check C-10). The WebFlux runtime would behave like gRPC for REST (a disconnect cancels the WebClient call, check C-12), but this scenario does not run it.

### 7.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| `courier.cancelled` stays 0 after the gRPC cancel | the context listener is not registered, or it runs after the future completed | `lab_stat courier.cancelled`, `grpc.byCode.CANCELLED` |
| `aborted` stays 0 while `courier.cancelled` is at least 1 | the `HttpClient` cancel did not close the exchange (check C-09), or the simulator did not register the failed write (check C-11) | `bash scripts/courier.sh stats` after waiting 4 s |
| `DEADLINE_EXCEEDED` missing (status `UNAVAILABLE` or `INTERNAL`) | the budget path mapped the timeout to another code | `grpc.byCode` in `/lab/stats`; `GrpcErrors` mapping |
| REST `aborted` above 0 | the MVC handler now propagates disconnects (defect 7 fixed): update the assertions and the register of defects | the abort output, `courier.cancelled` |
| `aborted` of the lab tool below 3 | a client could not connect | the tool's stderr `abort client failed` |

### 7.7 What a failure teaches

Cancellation is a protocol feature, not a Java feature: HTTP/1.1 has no cancel signal other than closing the socket, and a blocking handler thread does not look at the socket. A bounded server-side timeout is the safety net when the protocol cannot signal cancellation. Measure "work done for callers that were already gone" as a metric.

### 7.8 Root cause, fix and retest

Fix: register a cancellation listener on the gRPC context and cancel the downstream future; for blocking REST handlers use async handlers with a disconnect callback, or keep the budget short so the waste is bounded; WebFlux cancels on disconnect natively. Retest: `bash scripts/run-scenario.sh S04-06`.

### 7.9 Rollback and cleanup

`bash scripts/courier.sh delay 0` (the scenario does this itself at the end and in its trap). The trap also kills background jobs. The runtime is not restarted. Full cleanup: `bash scripts/reset.sh --yes`.

### 7.10 Production adaptation

Always propagate deadlines and cancellation across hops, cap the work a disconnected caller can still cause, and report work done for callers that were already gone; keep a bounded server-side timeout as the safety net for REST handlers.

### 7.11 Results (blank)

| Part | Observation | Observed value | Notes |
|---|---|---|---|
| gRPC deadline 300 ms | `grpc_status` | | |
| gRPC cancel after 200 ms | `grpc_status` | | |
| after the gRPC calls | `courier.cancelled` / `courier.timeouts` / simulator `aborted` | | |
| REST abort (MVC) | `abort` tool `aborted` | | |
| REST abort (MVC) | simulator `completed` / `aborted`, `courier.cancelled`, `courier.ok` | | |

| `scenario_result` | assertions / failed | Notes |
|---|---|---|
| | | |

## 8. S04-07 Connection reuse: new connection per request vs keep-alive vs HTTP/2

### 8.1 Purpose and business impact

Every new TCP connection costs a handshake (and a TLS handshake on top when encrypted), a socket on the server and a slot in the accept queue. A partner integration that opens a fresh connection per call multiplies that cost by its call rate. Keep-alive (HTTP/1.1) and multiplexing (HTTP/2) reuse one connection for many requests.
The number of distinct client ports the server saw is a cheap, deterministic proxy for "how many connections were opened". Spec link: "compare connection reuse" (4A, Week 04); section 4 "connection reuse".

### 8.2 How to run

Prerequisites: a runtime with lab endpoints running (any runtime), Java 21 (`connbench`), curl. Configuration keys to change: `server.tomcat.keep-alive-timeout` (5s), `server.tomcat.max-keep-alive-requests` (100), `server.http2.enabled` (true); on the client side the `--mode`.

```bash
# working directory: week-04
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S04-07
```

### 8.3 Steps, baseline command, fault injection and observation

For each mode `h1-new`, `h1-keepalive`, `h2c`: reset the lab counters, run `connbench --mode MODE --base $BASE_URL --requests 100`, then read `connections.distinctRemotePorts`. `h1-new` opens a raw TCP socket per request with `Connection: close`; `h1-keepalive` uses one shared JDK `HttpClient` on HTTP/1.1; `h2c` uses one shared client that asks for HTTP/2 over cleartext through the upgrade.
The tool sends 10 warm-up requests first and they ARE counted by the server (the counters are reset before the tool starts), so the server sees 110 requests per mode. If the runtime was started with `--tls` the three TLS modes are run as REPORT ONLY lines; otherwise the script prints `note tls modes in S04-08`. Manual run:

```bash
# working directory: week-04
for m in h1-new h1-keepalive h2c; do
  curl -sS -X POST http://127.0.0.1:20401/lab/stats/reset
  java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli connbench --mode "$m" --base http://127.0.0.1:20401 --requests 100
  curl -sS "http://127.0.0.1:20401/lab/stats?format=flat" | grep -E '^connections\.|^requests\.total'
done
```

### 8.4 Fixed assertions (8, from the script)

1. `h1-new: ok` equals 100. 2. `h1-new: errors` equals 0. 3. `h1-keepalive: ok` equals 100. 4. `h1-keepalive: errors` equals 0. 5. `h2c: ok` equals 100. 6. `h2c: errors` equals 0. 7. `h1-keepalive: the server saw at least one client port` (`distinctRemotePorts` at least 1).
8. `h1-new opened at least 10 times more connections than keep-alive` (`distinctRemotePorts` of `h1-new` at least 10 x the keep-alive value). Timings are REPORT ONLY (`REPORT mode=... elapsed_ms=... p50_ms=... throughput_per_s=... http_version_seen=...`). There is no conditional assertion in this scenario: the optional TLS comparison (only when the runtime was started with `--tls`) is report only.

### 8.5 PREDICTED outcome

All 300 requests answer 200. `h1-new` opens one connection per request, so `distinctRemotePorts` is about 110 (warm-up included; it can be lower when the operating system reuses a source port after the close, known defect 8). `h1-keepalive` uses one connection, or two because the server closes a connection after 100 requests (`max-keep-alive-requests`) and the 110 requests of this run cross that limit: PREDICTED 2, so the threshold of assertion 8 is 20.
`h2c` uses one multiplexed connection (PREDICTED 1; `http_version_seen=HTTP/2`, UNVERIFIED, check C-04; if the upgrade fails the tool reports `HTTP/1.1` and the port count approaches 110). Timings: `h1-new` is expected to be the slowest per request, but the difference on loopback is small and noisy and no claim is made. Expected duration (ESTIMATE): 15 to 40 s.
Reasoning for the direction (ILLUSTRATIVE, ASSUMPTION): a loopback TCP handshake costs on the order of tens of microseconds, so the saving is small here; with a 20 ms round trip and TLS 1.3 (one extra round trip) a fresh connection adds about 40 ms per request, which dominates a 2 ms handler. The prediction would be wrong if the machine reuses source ports aggressively (the proxy undercounts) or if the JDK client opens extra connections for h2c.

### 8.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| errors in `h1-new` | the accept queue or the ephemeral ports are exhausted (TIME_WAIT) | the tool's stderr `first failure:`; count TIME_WAIT sockets with `netstat -an` and a `grep -c` filter (verify on the Mac) |
| a keep-alive port count near 100 | the client did not really reuse the connection, or the server closes after every request | `h1-keepalive` ports; `server.tomcat.max-keep-alive-requests` in `/lab/config` is not shown, read `application.properties` |
| `h2c` ending with about 100 ports | the upgrade failed and the client fell back to HTTP/1.1 per request | `http_version_seen=HTTP/1.1` in the tool output (check C-04) |
| `h1-new` ports below 20 | source-port reuse, or the stats were reset during the run | `requests.total` in the stats; repeat |
| `ok` below 100 | server errors or timeouts | `requests.byStatus` |

### 8.7 What a failure teaches

Connection churn is an invisible cost until you count it. The lesson is to pool and reuse connections in every client, to size the server's keep-alive timeout below the load balancer's idle timeout, and to watch "new connections per second" as a first-class metric. The proxy has limits (17 section 8 item 8): it is evidence, not a counter.

### 8.8 Root cause, fix and retest

Fix: one shared client (connection pool) per target, keep-alive and HTTP/2 end to end, and a server keep-alive timeout that matches the client's call pattern. Retest: `bash scripts/run-scenario.sh S04-07`.

### 8.9 Rollback and cleanup

Read only (the lab counters are only reset). `bash scripts/start.sh --lab` restarts the default runtime. No restart by the scenario. Full cleanup: `bash scripts/reset.sh --yes`.

### 8.10 Production adaptation

Pool connections in every client library, set idle timeouts below the load balancer's idle timeout, prefer HTTP/2 between gateway and service, and watch connection churn.

### 8.11 Results (blank)

| Mode | `ok` | `errors` | `http_version_seen` | `distinctRemotePorts` | `elapsed_ms` | `p50_ms` | `p95_ms` | `throughput_per_s` |
|---|---|---|---|---|---|---|---|---|
| h1-new | | | | | | | | |
| h1-keepalive | | | | | | | | |
| h2c | | | | | | | | |

| `scenario_result` | assertions / failed | machine, JDK, run header (warm-up, requests, concurrency 1) | Notes |
|---|---|---|---|
| | | | |

## 9. S04-08 Local TLS

### 9.1 Purpose and business impact

Tracking data and courier tokens must not cross a network in clear text. TLS gives confidentiality, integrity and server authentication, but only if clients really verify the certificate: a client that skips verification "to make it work" gets the encryption without the authentication. This scenario shows what a correct client sees (trust the PEM explicitly), what a client without the trust anchor sees (a verification failure, not a silent success) and that plain HTTP to the TLS port is not served.
It also measures what the handshake costs (REPORT ONLY). Spec link: "local TLS" (4A, Week 04). The TLS connector, ALPN and the curl and openssl behaviour are UNVERIFIED (checks C-05, C-06, C-07).

### 9.2 How to run

Prerequisites: Java 21, a JDK with `keytool`, curl, optional openssl, Maven (first build), ports 20401, 20402, 20403, 20405 free. The scenario creates the keystore with `bash scripts/tls-setup.sh` when `.run/tls/keystore.p12` is missing (non-destructive: an existing keystore is kept), RESTARTS the runtime with `start.sh --lab --tls` and restores the default (`start.sh --lab`) at the end, also on failure or Ctrl-C.
The keystore password stays in `.run/tls/keystore.pass` and is never printed or passed on a command line. Configuration keys to change: `parcelpath.tls.enabled`, `port`, `keystore-path`, `key-alias`, the environment variable `PB_TLS_KEYSTORE_PASSWORD` (generated by `start.sh`, never written to a file of the project), and the enabled protocols (TLS 1.3 and 1.2) of the connector.

```bash
# working directory: week-04
bash scripts/run-scenario.sh S04-08
```

### 9.3 Steps, baseline command, fault injection and observation

Steps: (1) keystore and restart with `--tls`; (2) HTTPS with `--cacert .run/tls/parcelpath-localhost.pem`; (3) HTTPS without a trust anchor (curl must refuse, no `-k`; exit status read from `HTTP_CURL_EXIT`); (4) plain HTTP to port 20403; (5) ALPN: `curl --http2 --cacert ... -w '%{http_version}'`; (6) TLS 1.1 through `openssl s_client -connect localhost:20403 -tls1_1` when the local openssl lists that flag; (7) `connbench` modes `tls-h1-new`, `tls-h1`, `tls-h2` (100 requests each) and the cleartext `h1-new` reference. Manual commands:

```bash
# working directory: week-04
bash scripts/tls-setup.sh
bash scripts/start.sh --lab --tls
curl -sS --cacert .run/tls/parcelpath-localhost.pem https://localhost:20403/api/v1/parcels/PP-000001/tracking
curl -sS https://localhost:20403/api/v1/parcels/PP-000001/tracking; echo "curl exit $?"
curl -sS http://127.0.0.1:20403/api/v1/parcels/PP-000001/tracking; echo "curl exit $?"
curl -sS --http2 --cacert .run/tls/parcelpath-localhost.pem -o /dev/null -w '%{http_version}\n' https://localhost:20403/api/v1/parcels/PP-000001/tracking
openssl s_client -connect localhost:20403 -tls1_1 </dev/null 2>&1 | grep -Ei 'alert|cipher|error|handshake' | head -n 6
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli connbench --mode tls-h1-new --base https://localhost:20403 --cacert .run/tls/parcelpath-localhost.pem --requests 100
bash scripts/start.sh --lab        # restore the default
```

### 9.4 Fixed assertions (10, plus 1 conditional)

1. `https with the certificate PEM answers 200`. 2. `curl without the PEM fails certificate verification` (curl exit code is not 0). 3. `plain HTTP to the TLS port is not answered with 200`. 4. `ALPN: the negotiated HTTP version is 2 or 1.1` (a curl without HTTP/2 prints 1.1; both pass). 5-10. `tls-h1-new`, `tls-h1` and `tls-h2` each `ok` equals 100 and `errors` equals 0 (six assertions).
Conditional (11): only when the local openssl lists `-tls1_1`: `TLS 1.1 handshake does not complete` (the output contains an alert, `(NONE)`, `: 0000`, a failure, `no protocols`, `unsupported` or `wrong version`; the `Protocol` line is NOT used because openssl prints the requested version even when the handshake failed); otherwise a `note` says it was skipped. Timings are REPORT ONLY.

### 9.5 PREDICTED outcome

The PEM-trusting request answers 200; without `--cacert` curl exits with 60 (certificate not trusted, self-signed; only asserted as non-zero); plain HTTP to the TLS port gets no valid answer (connection closed, or a 400 from the TLS-aware connector); `%{http_version}` prints 2 because the connector offers ALPN `h2` (asserted as one of 2 or 1.1 because curl builds differ); the TLS 1.1 handshake fails (only TLS 1.3 and 1.2 are enabled).
The three TLS benchmarks complete with 100 ok. Handshake cost: `tls-h1-new` is expected to be clearly slower per request than cleartext `h1-new` (a TLS 1.3 handshake adds a round trip and public-key work per connection), `tls-h1` and `tls-h2` close to cleartext keep-alive because the handshake is amortised over the whole run; on loopback the numbers are small and noisy, so nothing is asserted about them.
Expected duration (ESTIMATE): 1 to 3 minutes (one keystore creation when missing, two JVM starts, four benchmarks). The prediction would be wrong if the programmatic connector or ALPN does not work as written (check C-05), keytool rejects an option (check C-06), or curl differs on the Mac (check C-07).

### 9.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| curl exit 35 or 56 for the request WITH the PEM | the connector is not speaking TLS | `.run/logs/tracking.log`; `bash scripts/health.sh` prints `tls=DOWN` |
| exit 60 for the request WITH `--cacert` | the PEM does not match the keystore certificate, or the SAN lacks `localhost` | `openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -fingerprint -sha256` against the fingerprint printed by `tls-setup.sh`; recreate with `bash scripts/tls-setup.sh --force` |
| `http_version` 1.1 | ALPN `h2` is not offered, or curl lacks HTTP/2 | `curl -V` lists `HTTP2`; `tls-h2` `http_version_seen` (check C-05) |
| an expired certificate (30 days) | exit 60 with `certificate has expired` | `openssl x509 -noout -enddate` |
| TLS 1.1 completes | protocols not restricted | `TLSv1.3+TLSv1.2` in `TlsConnectorConfig`; openssl output |
| `tls-setup.sh failed` | keytool options differ on this JDK (check C-06) | the keytool usage text; partial files were removed |

### 9.7 What a failure teaches

Never fix a certificate error with `-k`; fix the trust. Self-signed material only works where the PEM is passed on purpose, and short-lived certificates need a rotation habit. The handshake cost argument is the reason connection reuse (S04-07) matters more once TLS is on.

### 9.8 Root cause, fix and retest

Fix: trust the certificate through a PEM or truststore (never `--insecure` or `-k`), keep certificates short-lived and rotate them, enable only TLS 1.2 and 1.3, and offer `h2` through ALPN. Retest: `bash scripts/run-scenario.sh S04-08`.

### 9.9 Rollback and cleanup

`bash scripts/start.sh --lab` (the default runtime without TLS); delete `.run/tls` to create a fresh keystore. The trap restores the default runtime; the keystore stays in `.run/tls` (modes 700 and 600). Full cleanup: `bash scripts/reset.sh --yes` (also deletes the keystore).

### 9.10 Production adaptation

Certificates from a real CA with automated renewal (ACME or an internal PKI), TLS terminated at a managed edge or by the service with a secret store for the key, HSTS for browsers, mutual TLS for service-to-service calls, and an expiry alert.

### 9.11 Results (blank)

| Check | Observed | Notes |
|---|---|---|
| HTTPS with PEM: HTTP status | | |
| curl without PEM: exit code | | |
| plain HTTP to 20403: HTTP code / curl exit | | |
| `%{http_version}` | | |
| TLS 1.1: openssl lines | | |

| Mode | `ok` | `errors` | `http_version_seen` | `elapsed_ms` | `p50_ms` | `p95_ms` | `throughput_per_s` |
|---|---|---|---|---|---|---|---|
| cleartext h1-new | | | | | | | |
| tls-h1-new | | | | | | | |
| tls-h1 | | | | | | | |
| tls-h2 | | | | | | | |

| `scenario_result` | assertions / failed | certificate end date | Notes |
|---|---|---|---|
| | | | |

## 10. S04-09 REST vs gRPC overhead

### 10.1 Purpose and business impact

"gRPC is faster than REST" is repeated everywhere and is only half true. What is robustly true is smaller payloads (binary protobuf instead of text JSON) and cheaper parsing; what depends on the setup is latency, because connection reuse, TLS and the work behind the endpoint usually dominate. Before a partner is asked to migrate, the team needs a measurement of its own payloads and call pattern, and the confirmation that both protocols answer the same thing.
Spec link: "compare connection reuse and protocol overhead" (4A) and "REST vs gRPC; serialization overhead" (7A.C, Week 04).

### 10.2 How to run

Prerequisites: `mvc-platform` or `mvc-virtual` running (lab mode fine), Java 21, curl. Configuration keys to change: `parcelpath.grpc.enabled`, `port`, `max-inbound-message-bytes`, `server.tomcat.keep-alive-timeout`; the client `--mode` and request count.

```bash
# working directory: week-04
bash scripts/start.sh
bash scripts/run-scenario.sh S04-09
```

### 10.3 Steps, baseline command, fault injection and observation

Steps: (1) `parity` over 100 parcels; (2) `serbench --events 20` (bytes of the same 20-event history as JSON and as protobuf, plain and gzip, and nanoseconds per operation over 20000 iterations after a warm-up of the same size); (3) 200 calls each of `grpcbench --mode reuse` (one channel), `grpcbench --mode new-channel` (a new channel, hence a new connection, per call) and `connbench --mode h1-keepalive` (the REST counterpart).
There is no fault: the slow variant (`new-channel`) is the contrast. Manual commands:

```bash
# working directory: week-04
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli serbench --events 20
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli grpcbench --target 127.0.0.1:20402 --mode reuse --requests 200
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli grpcbench --target 127.0.0.1:20402 --mode new-channel --requests 200
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli connbench --mode h1-keepalive --base http://127.0.0.1:20401 --requests 200
```

### 10.4 Fixed assertions (9, from the script)

1. `parity: parity_ok` is `true`. 2. `payload size: protobuf_bytes is strictly smaller than json_bytes`. 3. `grpc reuse: ok` equals 200. 4. `grpc reuse: errors` equals 0. 5. `grpc new-channel: ok` equals 200. 6. `grpc new-channel: errors` equals 0. 7. `rest keep-alive: ok` equals 200. 8. `rest keep-alive: errors` equals 0.
9. `same result rule`: tracking and history mismatches are both 0 (read from the parity run, compared as `0:0`). Latencies, throughput and ns per operation are REPORT ONLY. No conditional assertions.

### 10.5 PREDICTED outcome

The parity run reports no mismatch; the protobuf encoding of 20 events is clearly smaller than the JSON encoding. ESTIMATE of the ratio, from field counts (not a measurement): one event is about 114 bytes of JSON (field names, quotes, punctuation, an ISO timestamp) and about 55 bytes of protobuf (tags, varints, the same strings, because `occurred_at` is a string in the proto), so protobuf is roughly 40 to 60 percent of the JSON size.
The gain comes mainly from the schema and the binary form (no repeated field names), not from a better algorithm, and it shrinks after gzip (reported as `json_gzip_bytes` and `protobuf_gzip_bytes`). Both protocols serve 200 calls without error. Latency: gRPC with a reused channel and REST with keep-alive are expected to be in the same range on loopback; a gRPC channel created per call is expected to be slower than both (connection and HTTP/2 setup per call).
All timings are indicative only (microbenchmark caveats, 17 section 8 item 9). Expected duration (ESTIMATE): 30 to 90 s. The prediction about size would be wrong for payloads dominated by long strings (little to save) or by compressible repetition after gzip; the prediction about latency would be wrong if the server work (not the codec) dominates, which is exactly the point: measure your own payloads.

### 10.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| `protobuf_bytes` not below `json_bytes` | the benchmark compares different objects (for example an empty history) or the JSON was formatted differently from production | `events=` key and both byte counts |
| errors in `new-channel` | the process ran out of ephemeral ports or the server limits concurrent connections | the tool's stderr; `grpc.byCode` in `/lab/stats` |
| a parity mismatch | the adapters diverged (see S04-01) | the `mismatch=` lines |
| `grpcbench reuse` slower than REST keep-alive by a large factor | the first calls pay JVM and class loading; or server-side work dominates | repeat with 1000 requests; compare `p50_ms` not the mean |
| `ok` below 200 | calls failed or timed out | `grpc_errors`, `requests.byStatus` |

### 10.7 What a failure teaches

A protocol switch is not a performance plan: the remedy for slow clients is connection reuse and deadlines. Decide on the contract and tooling benefits (schema, code generation, streaming, deadlines) and keep the measurement honest: loopback has no network cost, so absolute numbers say nothing about production.

### 10.8 Root cause, fix and retest

Fix: n/a (a measurement scenario). Retest: `bash scripts/run-scenario.sh S04-09`, then repeat three times and record the spread.

### 10.9 Rollback and cleanup

Read only; no restart; the lab counters are not touched. Full cleanup: `bash scripts/reset.sh --yes`.

### 10.10 Production adaptation

Benchmark with JMH or a load tool against production-shaped payloads and a realistic network, include TLS and the gateway, compare p99 and not the average, and decide on the contract and tooling, not on a loopback microbenchmark.

### 10.11 Results (blank)

| Quantity | JSON | Protobuf | Notes |
|---|---|---|---|
| bytes of a 20-event history (`json_bytes`, `protobuf_bytes`) | | | |
| gzip bytes | | | |
| ns per serialisation | | | |

| Transport | `ok` | `errors` | `p50_ms` | `p95_ms` | `throughput_per_s` | `elapsed_ms` |
|---|---|---|---|---|---|---|
| gRPC reuse | | | | | | |
| gRPC new-channel | | | | | | |
| REST keep-alive | | | | | | |

| `scenario_result` | assertions / failed | machine, JDK | Notes |
|---|---|---|---|
| | | | |

## 11. S04-10 Thread models under a slow courier: platform vs virtual vs WebFlux

### 11.1 Purpose and business impact

A service that waits on a slow dependency spends most of its time idle. With one platform thread per request the thread pool is the capacity limit (20 threads and a 500 ms dependency allow about 40 requests per second, however fast the CPU is); virtual threads and a non-blocking stack make waiting cheap, so the same 60 simultaneous callers are served in about one wait instead of three.
None of them adds capacity to the slow dependency itself: the courier still sees every call. The scenario puts numbers next to that sentence (REPORT ONLY) and asserts only what is deterministic. Spec link: "Spring MVC platform/virtual threads vs WebFlux with a genuinely nonblocking dependency" (7A.C, Week 04); million-user lab item 1 in miniature (virtual threads do not add downstream capacity).

### 11.2 How to run

Prerequisites: Java 21, Maven (first build), curl, ports 20401, 20402, 20404, 20405 free. The scenario RESTARTS the runtime three times (`mvc-platform` with 20 Tomcat threads, `mvc-virtual`, `reactive`; courier delay 500 ms each time) and restores the default at the end, also on failure or Ctrl-C. Configuration keys to change: `server.tomcat.threads.max` (`--tomcat-threads`), `spring.threads.virtual.enabled` (`--runtime mvc-virtual`), the runtime itself (`tracking-reactive`), the courier delay (`--courier-delay-ms`), the request deadline (`--deadline-ms`).

```bash
# working directory: week-04
bash scripts/run-scenario.sh S04-10
```

### 11.3 Steps, baseline command, fault injection and observation

For each runtime: `restart_runtime`, `lab_stats_reset`, `slowload --base $BASE_URL --requests 60 --concurrency 60 --deadline-ms 2000`, then `requests.maxInFlight`, `threads.distinctHandlerThreads`, `threads.virtualHandlerThreads` and one `REPORT <runtime> p50_ms=... p95_ms=... elapsed_ms=... maxInFlight=... distinctHandlerThreads=... virtualHandlerThreads=...` line. The fault is the 500 ms courier with 60 simultaneous callers; the baseline is the platform runtime with 20 threads. Manual single runtime (replace the flags):

```bash
# working directory: week-04
bash scripts/start.sh --lab --tomcat-threads 20 --courier-delay-ms 500
curl -sS -X POST http://127.0.0.1:20401/lab/stats/reset
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli slowload --base http://127.0.0.1:20401 --requests 60 --concurrency 60 --deadline-ms 2000
curl -sS "http://127.0.0.1:20401/lab/stats?format=flat" | grep -E '^(requests\.maxInFlight|threads\.|courier\.calls)'
bash scripts/start.sh --runtime mvc-virtual --lab --tomcat-threads 20 --courier-delay-ms 500
bash scripts/start.sh --runtime reactive --lab --courier-delay-ms 500        # base URL is http://127.0.0.1:20404
bash scripts/start.sh --lab                                                    # restore the default
```

Observation notes: the 2000 ms budget starts when a handler starts, so a request waiting for a Tomcat thread does not consume it (platform runtime: the wait in the queue is invisible to the budget and visible in `elapsed_ms`). On the reactive runtime the courier client has its own pool (512 connections, 1024 pending, 10 s acquire, 10 s idle) so that 60 concurrent ETA calls do not queue (17 section 8 item 28 FIXED); without it the default pool would queue them and cost budget.

### 11.4 Fixed assertions (9, from the script)

1. `mvc-platform: ok_200` equals 60. 2. `mvc-platform: errors` equals 0. 3. `mvc-virtual: ok_200` equals 60. 4. `mvc-virtual: errors` equals 0. 5. `reactive: ok_200` equals 60. 6. `reactive: errors` equals 0. 7. `mvc-platform: distinct handler threads do not exceed the 20 Tomcat threads`.
8. `mvc-virtual: at least one handler ran on a virtual thread` (`virtualHandlerThreads` at least 1). 9. `reactive: at most CORES distinct handler threads` where CORES is the number of online CPU cores, at least 4 (`max(4, cores)`, computed with `getconf _NPROCESSORS_ONLN`; a fixed 16 would fail on bigger machines, 17 section 8 item 32 FIXED). Durations, percentiles and `maxInFlight` are REPORT ONLY. No conditional assertions.

### 11.5 PREDICTED outcome

Every request answers 200 in every runtime. `mvc-platform`: at most 20 requests are in the handler at once (`maxInFlight` about 20), the 60 requests need about three waves of 500 ms, `elapsed_ms` about 1500 to 2000, distinct handler threads up to 20. `mvc-virtual`: `maxInFlight` about 60, `elapsed_ms` about 600 to 1000, handler threads are virtual (`virtualHandlerThreads` at least 1, about one per request, so the distinct count can approach 60).
`reactive`: `maxInFlight` about 60, `elapsed_ms` about 600 to 1000, a handful of `reactor-http-*` threads (about the number of CPU cores, at most `max(4, cores)` asserted). The courier receives 60 calls in each run (`courier.calls` 60): no extra capacity was created behind the dependency.
Little's law (ILLUSTRATIVE, ASSUMPTION): `throughput ceiling = threads / latency = 20 / 0.5 = 40` requests per second for the platform runtime, so `60 / 40 = 1.5` s for the last of 60; the other two are bounded by the courier's own concurrency (the simulator runs on virtual threads, so it accepts all 60) and by the client concurrency of 60, giving about one wait.
Expected duration (ESTIMATE): 2 to 5 minutes (three JVM starts of 20 to 60 s, three load runs of a few seconds). The prediction of the DIRECTION would be wrong, and must be recorded as a finding, if: Tomcat is not really switched to virtual threads by the property (check C-08), the laptop has fewer cores than load threads so CPU, not waiting, dominates, the courier client has a hidden concurrency limit, or the JIT warm-up of the first run distorts a three-wave difference of about one second (check C-20). Repeat each runtime three times before comparing.

### 11.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| platform `elapsed_ms` about 500 | the Tomcat thread flag was not applied | `curl -sS http://127.0.0.1:20401/lab/config` shows `runtime.tomcatMaxThreads`; `start.sh` line `effective tomcat threads` |
| virtual `elapsed_ms` about 1500, or `virtualHandlerThreads` 0 | the property did not switch the Tomcat executor (check C-08) | `runtime.virtualThreads` in `/lab/stats`; a thread dump with `jcmd` shows `http-nio-...-exec-N` platform threads |
| reactive distinct threads above the core count, or `elapsed_ms` about 1500 | something blocks an event-loop thread (a sleep or a blocking client in a handler) | thread names in `jcmd Thread.print`; `ReactiveNonBlockingTest` |
| 503 `busy` answers | connections were refused or queued beyond what the connector accepts (not expected at concurrency 60) | `busy_503` in the `slowload` output |
| 504 answers | the budget was spent: a queue before the handler is not counted, so the courier or a pool queue is responsible | `deadline_504`; on reactive the pool settings |
| `errors` above 0 with `client_timeouts` | the client timeout (8000 ms) passed | `client_timeouts` key |

### 11.7 What a failure teaches

Concurrency models change where waiting happens, not how much work the dependency receives. Platform threads make the pool the bottleneck (size it from the dependency's latency); virtual threads and WebFlux make waiting cheap but move the bottleneck to the dependency, a connection pool or memory. Reactive code must never block an event-loop thread.

### 11.8 Root cause, fix and retest

Fix: size thread pools from the dependency's latency and capacity (Little's law: threads = rate x latency), prefer virtual threads or a non-blocking stack for waiting-heavy services, and bound the concurrent calls to the slow dependency with a bulkhead. Retest: `bash scripts/run-scenario.sh S04-10`.

### 11.9 Rollback and cleanup

`bash scripts/start.sh --lab` (the default runtime); `bash scripts/courier.sh delay 0` resets the simulator delay while it runs. The trap kills background jobs and restores the default runtime. Full cleanup: `bash scripts/reset.sh --yes`.

### 11.10 Production adaptation

Virtual threads remove the thread pool as the bottleneck but not the dependency, a connection pool, a database or memory; always add timeouts, per-dependency concurrency limits and load shedding, and load test with the real dependency latencies ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md)).

### 11.11 Results (blank)

| Runtime | `ok_200` | `errors` | `deadline_504` | `elapsed_ms` | `p50_ms` | `p95_ms` | `max_ms` | `maxInFlight` | `distinctHandlerThreads` | `virtualHandlerThreads` | courier `calls` |
|---|---|---|---|---|---|---|---|---|---|---|---|
| mvc-platform (20 threads) | | | | | | | | | | | |
| mvc-virtual | | | | | | | | | | | |
| reactive | | | | | | | | | | | |

| Run header | Value |
|---|---|
| machine, CPU cores, JDK | |
| warm-up (none in this scenario) | |
| repeats of each runtime | |
| `scenario_result` and assertions / failed | |

## 12. S04-11 Backward-compatible contract evolution

### 12.1 Purpose and business impact

Partners integrate against the response shape, not against your source code. Adding a field must never break them; renaming or removing one does. Consumer-driven contracts record the fields each partner really depends on, so the producing team can change everything else freely and finds out BEFORE release when a change would break a consumer.
The same service runs in two runtimes (MVC and WebFlux): both must satisfy the same contracts. Spec link: "backward-compatible contract tests" (4A, Week 04); section 4 "version compatibility".

### 12.2 How to run

Prerequisites: a lab runtime running first (the scenario restarts it into the reactive runtime and back), Java 21, curl, the folder `contracts/` (`consumer-v1-tracking.json`, `consumer-v1-history.json`); Maven only for the optional unit-test step. The scenario restarts the runtime once (`--runtime reactive`) and restores the default (`start.sh --lab`) at the end, also on failure or Ctrl-C. Configuration keys to change: `contracts/consumer-v1-*.json` (what the consumers depend on), the response records in core (`EventView`, `TrackingView`, `HistoryPage`), `contracts/openapi-v1.yaml`;
the additive v1.1 fields (`courierId`, `estimatedDelivery`, `weightGrams`) are NOT in the contracts.

```bash
# working directory: week-04
bash scripts/start.sh --lab
bash scripts/run-scenario.sh S04-11
bash scenarios/S04-11.sh --with-tests        # optional: also runs bash scripts/test.sh --module core (17 section 8 item 20: not available through run-scenario.sh)
```

### 12.3 Steps, baseline command, fault injection and observation

Runtime 1 (the one that was running): `contract --base $BASE_URL --contracts contracts`, then the same with `--mutate`. `restart_runtime --lab --runtime reactive`; the same two commands against 20404. Optional unit tests only with `--with-tests`. The `contract` tool runs three checks: the core `HttpContractSuite` against the live runtime (every REST behaviour of the OpenAPI document; it assumes a FRESH fixture, 17 section 8 item 22: `PP-000050` has 45 events, and the tool passes no courier token so the courier-event checks are skipped),
the consumer contract `consumer-v1-tracking.json` against `GET tracking PP-000050`, and `consumer-v1-history.json` against the first history page. With `--mutate` one more check renames the top-level `status` to `state` in the live tracking JSON; the checker must report a failure (those failures are expected and are not counted in `failures`). Manual:

```bash
# working directory: week-04
bash scripts/seed.sh
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli contract --base http://127.0.0.1:20401 --contracts contracts
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli contract --base http://127.0.0.1:20401 --contracts contracts --mutate
bash scripts/test.sh --module core
bash scripts/test.sh --module grpc-contract         # proto unknown-field and unknown-enum tolerance (ProtoCompatibilityTest, 8 tests)
```

The consumer contract format is documented in `contracts/README.md`: a `required` map of dotted keys to `string`, `integer`, `object`, `array` or `nullable-string`; extra properties in the response are ignored (tolerant reader); an `integer` is not `1.0` and not a string; `items[].seq` checks every element.

### 12.4 Fixed assertions (8, plus 1 conditional)

Per runtime (default runtime, then reactive; 4 each): 1/5. `the contract run evaluated at least one check` (`checks` at least 1); 2/6. `failures` equals 0; 3/7. `contract_ok` is `true`; 4/8. `the breaking mutation (status renamed to state) is detected` (`mutation_detected` is `true`). Conditional (9): only with `--with-tests`: `core unit tests (contract checker, additive evolution) pass` (exit code 0 of `bash scripts/test.sh --module core`).
The proto unknown-field tolerance is covered by `ProtoCompatibilityTest` (run `bash scripts/test.sh --module grpc-contract`), not by an assertion of this scenario.

### 12.5 PREDICTED outcome

Both runtimes satisfy both consumer contracts (`failures` 0, `contract_ok` true) although their responses carry extra fields the consumers never asked for (`courierId`, `estimatedDelivery`, `weightGrams`: the tolerant reader); the mutated response (`status` renamed to `state`) is reported as a violation in both runtimes (`mutation_detected` true), which proves that the checker can fail.
`checks` is 3 without `--mutate` and 4 with it (PREDICTED from the code). Expected duration (ESTIMATE): 1 to 2 minutes without `--with-tests` (one restart), 3 to 6 with it (Maven). The prediction would be wrong if the first runtime is not on a fresh fixture (the suite expects 45 events on `PP-000050`, item 22), if Jackson 3 writes `null` or property order differently on WebFlux (the contract keeps `null`, order is not part of it), or if the reactive runtime's error messages are compared (they differ and must not be).

### 12.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| `failures` above 0 with a text naming a field | a response lost or renamed a required field or changed its type | the `failure=` lines of the tool output |
| failures about counts or `PP-000050` | the fixture is not fresh (earlier events) | `curl .../PP-000050/history?limit=100`; `bash scripts/seed.sh` and rerun |
| `mutation_detected` false | the checker is too lax (for example it only checks the presence of the object, not of its fields) | `ContractCheckerTest`; `ContractMutationTest` in lab-tools |
| a difference between the two runtimes | the WebFlux adapter serialises a record differently (property order is not part of the contract, null handling is) | diff the two live tracking bodies |
| exit 2 | no lab runtime, or a contract file missing | the printed message |
| `core unit tests` fail with `--with-tests` | a unit test or Maven resolution problem (checks C-01, C-02) | `.run/results/test-<timestamp>.txt` |

### 12.7 What a failure teaches

A schema is a promise to people you cannot see. Additive change (new optional fields, new endpoints, new enum values announced in advance) is safe for tolerant readers; a rename or a type change is a new major version. The strict request reader (unknown properties rejected) is the deliberate asymmetry: responses may grow, requests may not (17 section 8 item 12).

### 12.8 Root cause, fix and retest

Fix: evolve additively, never rename or retype in v1, and run the consumer contracts of every known partner in the producer's build. Retest: `bash scripts/run-scenario.sh S04-11`.

### 12.9 Rollback and cleanup

Read only; the trap restores the default runtime (`restore_default_runtime`) and kills background jobs. Full cleanup: `bash scripts/reset.sh --yes`.

### 12.10 Production adaptation

Publish the consumer contracts from each partner (Pact-style) to a broker, verify them in the provider's pipeline, document a deprecation window for any breaking change, and version the API (`/api/v2`) instead of mutating v1.

### 12.11 Results (blank)

| Runtime | `checks` | `failures` | `contract_ok` | `mutation_detected` | `failure=` lines | Notes |
|---|---|---|---|---|---|---|
| first (default) | | | | | | |
| reactive | | | | | | |

| `--with-tests` exit code | `bash scripts/test.sh --module grpc-contract` result | `scenario_result` | assertions / failed |
|---|---|---|---|
| | | | |

## 13. S04-12 Courier outage and recovery

### 13.1 Purpose and business impact

The ETA depends on a separate planning service that WILL be down sometimes. The tracking API must degrade, not collapse: the ETA answers a fast, honest 502 `courier_unavailable`, while the core features (tracking, history) keep working, and the ETA comes back by itself when the dependency returns. The second half shows the other kind of outage: the application itself restarts and, because state lives only in memory (ADR-002, 17 section 8 item 1),
a courier event accepted before the restart is gone. That is acceptable for a lab and a serious defect for a product. Spec link: courier outage and recovery (section 7A.A failure, mitigation, recovery; section 4 "slow upstream").

### 13.2 How to run

Prerequisites: Java 21, Maven (first build), curl, ports 20401 (or 20404), 20402, 20405 free, and the courier token that `start.sh` generates. The scenario RESTARTS the runtime itself (`start.sh --lab`, twice) and restores the default at the end, also on failure or Ctrl-C; it stops and starts the courier simulator itself (`bash scripts/courier.sh stop`, then `start`). Configuration keys to change: `parcelpath.courier.base-url`, `parcelpath.courier.connect-timeout-ms` (200), `parcelpath.deadline.*`; the in-memory store is ADR-002 (a durable store is the fix for the second half).

```bash
# working directory: week-04
bash scripts/run-scenario.sh S04-12
```

### 13.3 Steps, baseline command, fault injection and observation

(1) `restart_runtime --lab`, `lab_stats_reset`; (2) outage: `bash scripts/courier.sh stop`, then `GET .../PP-000050/eta` (time measured), tracking and history of `PP-000050`, `lab courier.unavailable`; (3) recovery: `bash scripts/courier.sh start`, then retry the ETA (at most 10 x 0.5 s); (4) in-memory state: `courier_event PP-000030 IN_TRANSIT` (201, `eventCount` 2), `restart_runtime --lab`, tracking of `PP-000030` (`eventCount` back to 1, status CREATED). Manual equivalents:

```bash
# working directory: week-04
bash scripts/start.sh --lab
bash scripts/courier.sh stop
curl -sS -w '\n%{http_code} %{time_total}s\n' http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta
curl -sS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:20401/api/v1/parcels/PP-000050/tracking
curl -sS -o /dev/null -w '%{http_code}\n' "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20"
curl -sS "http://127.0.0.1:20401/lab/stats?format=flat" | grep -E '^courier\.'
bash scripts/courier.sh start
curl -sS -w '\n%{http_code}\n' http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta
printf 'header = "X-Courier-Token: %s"\n' "$(cat .run/courier-token)" | curl -sS -K - -X POST http://127.0.0.1:20401/api/v1/parcels/PP-000030/events \
  -H 'Content-Type: application/json' --data '{"eventId":"rb-s0412-0001","status":"IN_TRANSIT","location":"Aster Hub","note":"before the restart"}'
bash scripts/start.sh --lab
curl -sS http://127.0.0.1:20401/api/v1/parcels/PP-000030/tracking
```

### 13.4 Fixed assertions (12, from the script)

Outage (6): 1. `outage: ETA answers 502`; 2. `outage: ETA error code` is `courier_unavailable`; 3. `outage: ETA fails fast (under 1000 ms)`; 4. `outage: tracking still answers 200`; 5. `outage: history still answers 200`; 6. `outage: lab courier.unavailable counted the failure` (at least 1). Recovery (2): 7. `recovery: ETA answers 200 after the courier is back (bounded retry)`; 8. `recovery: etaMinutes of PP-000050` is 35.
Restart (4): 9. `restart test: the courier event was accepted (201)`; 10. `eventCount of PP-000030 was 2 before the restart`; 11. documents a limitation (known defect 1): `eventCount` of `PP-000030` is 1 again after the restart; 12. documents a limitation (known defect 1): `PP-000030` is CREATED again after the restart. No conditional assertions. Assertions 11 and 12 assert a DEFECT: a durable store would make them fail, and they must then be inverted.

### 13.5 PREDICTED outcome

With the simulator stopped the connection is refused immediately, so the ETA answers 502 `courier_unavailable` in a few milliseconds (well under 1 s; a refused connection is not a timeout), while tracking and history are unaffected (200) and `courier.unavailable` is at least 1. After the simulator is started again the next ETA answers 200 with `etaMinutes` 35; no restart of the application is needed (the `HttpClient` opens a new connection per attempt).
After the application restart the fixture is re-created: `PP-000030` is CREATED with one event again, the accepted event is lost. Expected duration (ESTIMATE): 1 to 3 minutes (two JVM starts and a few seconds for the outage and recovery steps). The prediction would be wrong if the connection attempt hangs instead of being refused (a firewall drop or a wrong host: the 200 ms connect timeout then decides and the answer is 504, still bounded), or if the first request after the restart is slow because of a cold JVM (the 1000 ms bound has no warm-up request, check C-20).

### 13.6 Diagnostic hypotheses and the evidence that separates them

| If the result differs | Hypothesis | Evidence |
|---|---|---|
| a 504 instead of 502 | the connection attempt hung instead of being refused (a firewall drop or a wrong host); the connect timeout of 200 ms then decides | `courier.timeouts` instead of `courier.unavailable`; `courier.baseUrl` in `/lab/config` |
| a 502 that persists after the courier restarted | the ETA path caches a failure, or the simulator did not come back | `bash scripts/courier.sh status` and `stats`; `.run/logs/courier.log` |
| tracking or history not 200 during the outage | an unrelated endpoint depends on the courier (a coupling bug) | status codes; the code path of `TrackingController` |
| a surviving event after the restart | state is persisted somewhere unexpected (not the case in this project) | `eventCount` after the restart |
| `courier.unavailable` 0 although the ETA was 502 | the counter was reset or the failure was counted as another kind | `lab_stats_reset` order; `courier.timeouts` |
| ETA 200 only after several retries | the simulator needed time to start | `after N retries` in the output |

### 13.7 What a failure teaches

Classify dependency failures (refused is 502, timeout is 504), fail fast, and keep unrelated endpoints independent so that one dependency cannot take the whole API down. Recovery without a restart is the property to test, and in-memory state is the second, separate outage mode.

### 13.8 Root cause, fix and retest

Fix: first half: classify failures, fail fast, keep unrelated endpoints independent, add retries with a budget and a circuit breaker; second half: persist the events (database or log) and make restarts safe. Retest: `bash scripts/run-scenario.sh S04-12`.

### 13.9 Rollback and cleanup

`bash scripts/courier.sh start` (when the simulator was left stopped), `bash scripts/start.sh --lab` (the default runtime). The trap restores the default runtime, which also starts the courier simulator, and kills background jobs. Full cleanup: `bash scripts/reset.sh --yes`.

### 13.10 Production adaptation

Health-check dependencies separately from the service's own liveness, degrade features (ETA) rather than the whole API, use a circuit breaker with half-open probes for recovery, and keep durable state so that a restart or a deploy never loses accepted business events ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)).

### 13.11 Results (blank)

| Step | Observed HTTP | Observed `error` / `etaMinutes` | Observed time (ms) | Notes |
|---|---|---|---|---|
| ETA during the outage | | | | |
| tracking during the outage | | | | |
| history during the outage | | | | |
| ETA after the courier restart (retries) | | | | |
| event on `PP-000030` before the restart | | | | |
| `PP-000030` after the restart (`status`, `eventCount`) | | | | |

| `courier.unavailable` | `scenario_result` | assertions / failed |
|---|---|---|
| | | |

## 14. Running order, time budget and dependencies

Dependencies between scenarios: none by data (S04-03 and S04-04 reset the fixture, the self-restarting ones start fresh runtimes), but all share the fixed ports, so they run one at a time. The dependent scenarios need the right runtime already running; the self-restarting ones do not care what is running and leave the default (`start.sh --lab`) behind.

Recommended order for a first run on the Mac (cheapest first, correctness before measurement; this is also the order of the first execution pass in [17-VERIFICATION.md](17-VERIFICATION.md)):

| Order | Scenario | Runtime needed before | Runtime after | Time (ESTIMATE) |
|---|---|---|---|---|
| 1 | S04-01 | `bash scripts/start.sh --lab` | unchanged (default) | 10 to 30 s |
| 2 | S04-02 | default (already running) | unchanged | 10 to 20 s |
| 3 | S04-03 | default (already running) | unchanged | 5 to 10 s |
| 4 | S04-04 | default (already running) | unchanged | about 5 s |
| 5 | S04-07 | default (already running) | unchanged | 15 to 40 s |
| 6 | S04-09 | default (already running) | unchanged | 30 to 90 s |
| 7 | S04-06 | default (already running) | unchanged (courier delay back to 0) | 20 to 40 s |
| 8 | S04-11 | default lab runtime (already running) | default (restarts once) | 1 to 2 min |
| 9 | S04-05 | any (restarts itself twice) | default | 1 to 3 min |
| 10 | S04-12 | any (restarts itself twice) | default | 1 to 3 min |
| 11 | S04-08 | any (restarts itself, needs keytool) | default | 1 to 3 min |
| 12 | S04-10 | any (restarts itself three times) | default | 2 to 5 min |

`bash scripts/run-scenario.sh all` runs them in file order S04-01 .. S04-12 instead: before each it stops everything, runs `bash scripts/start.sh --lab`, waits up to 60 s for health, runs the scenario and, after the last one, stops everything. The PASS, FAIL and SKIPPED table ends with `passed=N failed=M skipped=K total=12`; the exit status is non-zero only when `failed` is above 0.
Total (ESTIMATE): about 11 to 25 minutes of scenario time plus twelve default starts of 20 to 60 s each in `all` mode (the first start also builds with Maven). Scenarios with a timing-dependent element (S04-05 part A, S04-06, S04-10, S04-12 step 2) should be repeated three times and the frequency of a deviation recorded: that frequency is itself a result.

Time budget by cost driver (ESTIMATE): JVM starts of 20 to 60 s each (S04-05: 3 starts including the restore, S04-08: 2, S04-10: 4, S04-11: 2, S04-12: 3); the `grpc-call` and lab tool JVMs of about a second each (S04-02 has four gRPC calls, S04-06 four tool runs); the deliberate waits of S04-06 (two polls) and S04-05 (6 s of slow courier).
Memory ESTIMATE: one tracking JVM at `-Xmx512m` plus the courier simulator plus a lab tool JVM, well under 2 GB in total; the scenarios never start two tracking runtimes at once.

Output files: `.run/results/S04-NN-<timestamp>.txt` (the scenario), `.run/results/last-S04-NN.txt` (the capture of `run-scenario.sh`), `.run/results/s0405-<pid>-eta.txt` (the background ETA call of S04-05). The contents contain parcel ids, status codes and event ids, never the courier token or the keystore password; delete with `bash scripts/reset.sh --yes`.
