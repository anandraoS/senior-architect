# 09 - Scenarios (S08-01 .. S08-12)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled or run: no Maven, no JVM, no curl, no script, no scenario, no container. Every outcome below is labelled PREDICTED (derived from stated assumptions and from reading the scripts and the code), ILLUSTRATIVE (a worked example) or ESTIMATE. Measured-result tables are blank on purpose and stay blank until the owner fills them from a real run on the Mac.
Commands that depend on macOS, Maven resolution, build-helper-maven-plugin 3.6.0, the PostgreSQL JDBC driver, Docker or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac" and tied to a check id of [17-VERIFICATION.md](17-VERIFICATION.md) (C-01 .. C-20). Defects and limits found by reading are listed in its section 8 and cited here as "17 section 8 item N".
All data is fictional and simulated: the loyalty wallet "CoinLedger", member `M1` (and `M2`, `M9` in a few probes), points, commands `c-0001` and so on. The only secret of the week is the generated PostgreSQL password; no scenario reads it, prints it or puts it on a command line (it reaches the JVM through the environment variable `CL_DB_PASSWORD`, set by `scripts/start.sh` for that one process; S08-12 uses a run-time dummy that is not a secret).

Related documents: [08-RUNBOOK.md](08-RUNBOOK.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [17-VERIFICATION.md](17-VERIFICATION.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md).

## 1. How the scenarios are built

Every scenario is a self-contained bash script [`scenarios/S08-NN.sh`](../scenarios/S08-01.sh) (bash 3.2 compatible, run as `bash scenarios/S08-NN.sh` or `bash scripts/run-scenario.sh S08-NN`, working directory `week-08`). It drives black-box HTTP calls against the event-sourced app (port 20801) and, where the lesson is a contrast, against the deliberately flawed CRUD baseline (port 20802); S08-10 runs the event-sourced app on PostgreSQL (127.0.0.1:20805); S08-11 additionally reads the line count of both main source trees; S08-12 also starts refusal JVMs directly. Each script prints evidence, evaluates assertions printed as `PASS` or `FAIL`, and ends with

`scenario_result=PASS|FAIL assertions=N failed=M` (exit 0 for PASS, 1 for FAIL, 2 when a precondition is missing and nothing was asserted).

The helpers live in [`scripts/lib.sh`](../scripts/lib.sh): `assert_eq`, `assert_ne`, `assert_ge`, `assert_le`, `assert_contains`, `assert_not_contains`, `finish_assertions`; the request helpers are `api NAME METHOD PATH [BODY] [curl args]` (sets `HTTP_CODE`, `HTTP_BODY`, `HTTP_HEADERS`; adds `Content-Type: application/json` for a BODY and `X-CoinLedger-Lab: 1` for a POST below `/lab/` unless a scenario asks otherwise), `http_call METHOD URL [curl args]`, `earn NAME MEMBER CMD POINTS [EXTRA_JSON_FIELDS]`, `redeem` (same shape), `lab_reset NAME`, `await_projection NAME MEMBER VERSION` (polls `/balance` until `asOfVersion >= VERSION` and `stale` is false, bounded to about 5 seconds), `start_app NAME [options]` (always with `--lab`), `stop_app NAME`, `json_val`, `require_java_major 21`, `require_db`, `result_file`. An assertion with an EMPTY extracted value always fails (the extraction, not the system, would be broken). Output is kept in `.run/results/` (mode 600 files in a mode 700 folder).
Each script puts its cleanup trap inside the `tee` group, so the trap that stops the apps it started runs in the shell that started them (`scenario_cleanup`: `kill_background_jobs`, then `stop_app` for every app in `STARTED`, removal of a private temporary folder), also on failure and on Ctrl-C (`trap 'exit 130' INT TERM HUP`).

A PASS means "the scripted assertions held on that run on that machine". It is never a performance claim and never a verdict on which structure is better. The scenarios assert correctness, parity, contrast and safety properties only: exact status codes, error codes, balances, versions, counters, startup refusals. No scenario compares the throughput or latency of the two apps and none may be read that way (brief section 10). The event-sourced app does MORE work per command (an append plus an asynchronous projection); that is a PREDICTED direction with reasoning, and the measurement tables are BLANK (see [11-PERFORMANCE.md](11-PERFORMANCE.md)). S08-11 counts lines of source and states a PREDICTED direction only.

Six facts shape every assertion:

1. One contract, two implementations. The scenarios never look inside an application; they compare what an HTTP client can see. A parity assertion compares a raw body or a `status:error` signature of the first app with that of the second.
2. Message texts are free. The contract compares status and `error` code; the error body must have exactly the three fields `status`, `error`, `message` in that order, and S08-02 checks that SHAPE with a regular expression for every case.
3. The baseline is deliberately flawed (pinned by `CrudFlawTest`, [ADR-001](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md)): no idempotency, no version check, mutable history, no time travel, and an in-place balance under a per-member lock (so NO lost update in memory, 17 section 8 item 2). Where the apps differ, the scenario asserts each side's OWN documented behaviour; it never "fixes" the baseline.
4. Reads come in two consistencies. `GET /wallet` is strongly consistent (snapshot plus tail events, never the read model); `GET /balance` and `GET /history` come from the read model and carry `asOfVersion`, `headVersion` and `stale`. A scenario that reads the read model right after a write on the event-sourced app waits with `await_projection` (bounded) or drives the projector by hand (`pause`, `step`, `inject`).
5. Every scenario that mutates state calls `POST /lab/reset` first (`lab_reset`), so event ids restart at `EV-000001`, the position counter, the read model, the checkpoint, snapshots, held events, counters and the paused flag are empty. All `/lab/**` requests pass the lab guard (flag, then Host `127.0.0.1:<port>` or `localhost:<port>`, then for POST the header `X-CoinLedger-Lab: 1`); the scripts add the header for you. The reset does not block concurrent commands (17 section 8 item 21): the scenarios have one operator.
6. A review round added `require_java_major 21` to `scripts/lib.sh` and to the precondition block of every scenario: a `java` on the PATH whose major version is not 21 makes the scenario exit 2 with one line (`precondition failed: Java 21 is required on PATH ...`) before anything starts. Assertion counts are unchanged by it.

The scenarios fall into four kinds:

| Kind | Scenarios | Behaviour | Exit 2 (precondition not met) |
|---|---|---|---|
| two apps (event-sourced and baseline) | S08-01, S08-02, S08-03, S08-04, S08-07, S08-11 | start both JVMs with `--lab` (memory storage, automatic projection), run the same calls on each, stop both in the EXIT trap | `curl` or `java` missing, Java major not 21, a jar missing (`bash scripts/build.sh all`); S08-11 also a missing `src/main` folder |
| event-sourced alone, memory | S08-05, S08-06, S08-08, S08-09 | one JVM (S08-05 starts it twice: automatic, then `--projection manual`; S08-08 uses `--snapshot-every 5`) | `curl` or `java` missing, Java major not 21, the event-sourced jar missing (`bash scripts/build.sh eventsourced`) |
| event-sourced on PostgreSQL | S08-10 | one JVM with `--storage jdbc`, restarted once; the database is NOT started or touched by the scenario | the same as above and `require_db`: 127.0.0.1:20805 closed or `.run/db-password` missing (hint: `bash scripts/db-up.sh`) |
| refusals and guard | S08-12 | `start.sh` refusals, ten `java -jar` refusal JVMs bounded to 60 s each, apps started without and with `--lab` | `curl` or `java` missing, Java major not 21, a jar missing |

Exit status 2 means "nothing was asserted": `run-scenario.sh` prints a hint, and `all` counts it as FAIL (nothing was proven). `bash scripts/run-scenario.sh all` never builds anything and never starts anything on its own account except what each scenario starts itself; it stops every app before each scenario and after the last one (stopping is not starting; the database container is never touched) and keeps going after a failure. Its final line is `passed=N failed=M skipped=K total=12 assertions=A assertion_failures=B`.

- PREDICTED (UNVERIFIED until run, jars built, Maven able to resolve, PostgreSQL up): `passed=12 failed=0 skipped=0 total=12 assertions=688 assertion_failures=0`.
- PREDICTED WITHOUT the database (S08-10 exits 2 and counts as FAIL with 0 assertions): `passed=11 failed=1 skipped=0 total=12 assertions=637 assertion_failures=0` and exit status 1 (688 minus the 51 of S08-10).

The prediction would be wrong if the build or a dependency does not resolve (C-01, C-02, C-03), if a Boot 4 / Jackson 3 / Spring 7 behaviour differs (strict JSON, error mapping, startup refusal text, record field order: S08-02, S08-12, 17 section 8 item 23), if a macOS tool differs (`lsof`, `/dev/tcp`, `ps -p`: 17 section 8 item 16), if a PostgreSQL behaviour differs (S08-10: 17 section 8 items 9 and 22), or if a bounded wait is not long enough on a loaded machine (`await_projection`, the 60-second refusal bound of S08-12). No scenario uses the SKIPPED convention (`skip_scenario` exists in `lib.sh`; none of the twelve calls it); a SKIPPED scenario would never be a PASS.

The failure-first workflow of the scenarios (spec 7A.A), adapted to the event-sourcing lab:

```mermaid
flowchart LR
    A["Known state: no events, empty read model, checkpoint 0, fixture restored by POST /lab/reset"] --> B["Baseline run: M1 earns 100 and redeems 30"]
    B --> C["Fault injection: invalid requests, a repeated command, a stale expectedVersion, 12 parallel redeems, a paused projector, a duplicate or skipped-ahead event, a corrupted read model or snapshot, a legacy v1 event, a restart, a bad configuration, a hostile Host header"]
    C --> D["Observation: HTTP status and error code, wallet, balance with stale flag, lab events, projection status, reconcile report, test.sh summary line"]
    D --> E["Hypotheses and the evidence that separates them"]
    E --> F["Root cause, fix in the application, retest with the same script"]
    F --> G["Rollback and cleanup: POST /lab/reset, the trap stops the apps, bash scripts/stop.sh all"]
```

The system under test (SIMULATED infrastructure on one laptop: up to two JVMs and one container on loopback; the event store, read model, snapshots and checkpoint are in-memory maps unless `--storage jdbc`; the PostgreSQL 16 container is a local lab database, not a managed service):

```mermaid
flowchart LR
    S["scenario script (bash and curl: simulated wallet client)"] --> E["event-sourced app 20801 (domain, application, ports, adapters; SIMULATED infrastructure)"]
    S --> C["CRUD baseline 20802 (one mutable balance and one mutable list per member; SIMULATED flawed baseline)"]
    E --> W["projector worker thread (auto) or POST /lab/projection/step (manual)"]
    E -.->|"storage jdbc: JdbcClient, HikariCP, pg_advisory_xact_lock(8008)"| P["PostgreSQL 16 container coinledger-w08-db on 127.0.0.1:20805 (SIMULATED production database, lab only)"]
    T["scenario S08-12 (refusal JVMs and start.sh refusals)"] --> E
    T --> C
```

Index. Assertion counts were RECOUNTED by reading each script, expanding its loops and helper functions, and they agree with the script headers: 38 + 284 + 26 + 22 + 43 + 31 + 31 + 37 + 30 + 51 + 23 + 72 = 688. Every assertion is unconditional on the success path. Durations are ESTIMATES taken from the script headers, not measurements.

| ID | Title | Script | Needs | Fault or control | Property proven | Asserted | Duration (ESTIMATE) |
|---|---|---|---|---|---|---|---|
| S08-01 | The story on both apps: earn 100, redeem 30, balance 70; only the event-sourced app can replay the past | [`S08-01.sh`](../scenarios/S08-01.sh) | both jars | the story | one contract, two structures; time travel versus 501 | 38 | 1 to 2 min |
| S08-02 | Invalid requests are refused the same way by both apps and the lab guard holds | [`S08-02.sh`](../scenarios/S08-02.sh) | both jars | 38 invalid requests per app, 7 refused lab requests | error parity, strict JSON, order of checks, the guard | 284 | 1 to 3 min |
| S08-03 | A duplicate command is ignored (event-sourced) and earns twice (baseline, pinned flaw) | [`S08-03.sh`](../scenarios/S08-03.sh) | both jars | the same `commandId` repeated, reused with other points | idempotent commands | 26 | 1 to 2 min |
| S08-04 | A stale `expectedVersion` is rejected and parallel redeems cannot overdraw (baseline accepts a stale writer) | [`S08-04.sh`](../scenarios/S08-04.sh) | both jars | `expectedVersion` 5 and 0, 12 parallel redeems | optimistic concurrency and the invariant | 22 | 1 to 2 min |
| S08-05 | A delayed projection is visibly stale and then catches up | [`S08-05.sh`](../scenarios/S08-05.sh) | event-sourced jar | paused worker, then `--projection manual` and `step` | CQRS staleness contract | 43 | 1 to 2 min |
| S08-06 | The projector tolerates duplicate and out-of-order delivery | [`S08-06.sh`](../scenarios/S08-06.sh) | event-sourced jar | `inject` of EV-000003, 1, 2, 1 | per-member, per-version delivery rule | 31 | 1 min |
| S08-07 | A corrupted read model is found by reconcile and healed by a rebuild; the baseline sees drift and cannot repair it | [`S08-07.sh`](../scenarios/S08-07.sh) | both jars | `corrupt`, `edit-transaction` | events as the truth, rebuild | 31 | 1 to 2 min |
| S08-08 | Snapshots are an optimisation, never a source of truth | [`S08-08.sh`](../scenarios/S08-08.sh) | event-sourced jar | interval 5, `snapshot/delete`, `snapshot/corrupt` | snapshot equals replay at its version | 37 | 1 min |
| S08-09 | Schema evolution without losing history: v1 events upcast on read | [`S08-09.sh`](../scenarios/S08-09.sh) | event-sourced jar | `append-legacy`, `rebuild` | upcasting on read, rows never rewritten | 30 | 1 min |
| S08-10 | PostgreSQL parity and durability | [`S08-10.sh`](../scenarios/S08-10.sh) | event-sourced jar, PostgreSQL | restart, 4 identical parallel commands, 8 parallel redeems | constraints decide races, durability | 51 | 1 to 3 min |
| S08-11 | The comparison table with numbers read from both apps | [`S08-11.sh`](../scenarios/S08-11.sh) | both jars, `src/main` | five questions put to both apps | what event sourcing adds and what it costs in code | 23 | 1 to 2 min |
| S08-12 | Startup safety and the lab guard | [`S08-12.sh`](../scenarios/S08-12.sh) | both jars | 6 `start.sh` refusals, 10 refusal JVMs, lab off, lab on | fail-fast startup, secure defaults, no secret leak | 72 | 2 to 5 min |

Recount arithmetic (each term is the number of assertions that EXECUTE, loops expanded; the number of `assert_*` lines in a script is smaller wherever a loop or a helper runs more than once):

| ID | Recount |
|---|---|
| S08-01 | 2 apps x 13 + 9 (event-sourced extras) + 2 (baseline extras) + 1 (parity) = 38 (25 assertion lines: 13 in the loop, 9 and 3 in the two branches) |
| S08-02 | 2 apps x 141 + 2 parity = 284; per app 38 table cases x 3 = 114, + 1 (no stream created) + 7 refused lab requests x 3 = 21 + 5 (two accepted requests: 2 + 2, one plain `/lab/info`: 1) = 141 |
| S08-03 | 18 event-sourced + 8 baseline = 26 |
| S08-04 | 9 + 10 + 3 = 22 |
| S08-05 | part A 17 + part B 26 = 43 |
| S08-06 | 5 + 5 + 3 + 5 + 3 + 4 + 3 + 3 = 31 |
| S08-07 | 21 event-sourced + 10 baseline = 31 |
| S08-08 | 1 + 3 + 8 + 5 + 10 + 10 = 37 (the header counts "Start (1)" separately) |
| S08-09 | 1 + 4 + 3 + 4 + 2 + 5 + 4 + 1 + 6 = 30 |
| S08-10 | 14 + 14 + 6 + 4 + 6 + 7 = 51 |
| S08-11 | 2 apps x 10 + 3 = 23 |
| S08-12 | 13 + 40 (10 cases x 4) + 8 + 11 = 72 |
| total | 688 |

Recommended order for a first run on the Mac (verify on the Mac): after the build and the test run of [17-VERIFICATION.md](17-VERIFICATION.md), S08-01 (the cheapest proof that both jars start and agree), then S08-06 and S08-09 (one JVM, no baseline), S08-05, S08-08, S08-03, S08-04, S08-07, S08-02, S08-11, S08-12, then the database scenario S08-10 after `bash scripts/db-up.sh`, then `bash scripts/run-scenario.sh all` for the full table. Run ONE scenario at a time: they share the ports 20801 and 20802, `.run/` and the single database. Expected total for `all` (ESTIMATE): 12 to 30 minutes after the first Maven download; the application starts (about 20 across the twelve scripts, a few seconds each, ESTIMATE) and the ten refusal JVMs of S08-12 dominate.

Reading the result tables: every "x.8 Results (blank)" table below has the same columns and is filled by the owner from `.run/results/last-S08-NN.txt` (never edit a PREDICTED line afterwards; a wrong prediction is a lesson).

## 2. The five spec scenarios and where they are proven

The spec (4A Week 08) asks for five demonstrable behaviours. Each is traceable to one or more scenarios here, to automated tests, and to a check; the full matrix is [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md).

| # | Spec scenario | Scenarios | What the scenario asserts (short) | Automated tests of the same behaviour (examples) | Check |
|---|---|---|---|---|---|
| (a) | balance 70 after replay | S08-01 (both apps), S08-09 and S08-10 (replay after a rebuild, after a restart) | `M1` earns 100 (`EV-000001`, version 1) and redeems 30 (`EV-000002`, version 2): `/wallet` balance 70 version 2; the read model catches up to balance 70 `asOfVersion` 2; `asOfVersion=1` gives 100 and `asOfVersion=0` gives 0 | `WalletStatePlainTest.theStoryGivesBalance70AtVersion2`, `WalletCommandHandlerPlainTest.theStoryEarn100ThenRedeem30`, `EventSourcedBehaviourTest.storyCommandsReturnThePinnedBodies`, contract `earnThenRedeemAnswersTheExactBodiesInContractOrder` | C-05, C-06 |
| (b) | a duplicate event is ignored | S08-03 (a duplicate COMMAND: one event, `Idempotent-Replay: true`), S08-06 (a duplicate EVENT at the projector: `DUPLICATE_IGNORED`) | the same `commandId` gives 201 then 200 with the same body and ONE stored event; the projector counts a second delivery of the same version as `duplicatesIgnored` 1 and the read model still equals the replay | `WalletCommandHandlerPlainTest.theSameCommandAgainIsAReplayAndAppendsNothing`, `ProjectionServicePlainTest.deliveringTheSameEventTwiceIsIgnoredTheSecondTime`, contract `aDuplicateCommandReplaysWith200TheSameBodyAndTheReplayHeader`, `injectedDuplicateAndOutOfOrderEventsAreHandledAndTheReadModelEqualsTheReplay` | C-07, C-10 |
| (c) | a stale version is rejected | S08-04 | `expectedVersion` 5 (and 0) on a stream at version 2 gives 409 `version_conflict` naming the current version; nothing is appended; the right value 2 gives 201 version 3; 12 parallel redeems never overdraw | `WalletCommandHandlerPlainTest.aStaleExpectedVersionIsAVersionConflictNamingTheCurrentVersion`, `theRetryIsBoundedAtThreeAttemptsInTotal`, contract `staleAndFutureExpectedVersionsAnswer409VersionConflictNamingTheCurrentVersion`, `parallelRedeemsWithoutExpectedVersionKeepTheInvariantAndContiguousVersionsInTheStore` | C-08 |
| (d) | a delayed projection is visibly stale, then catches up | S08-05 | with the worker paused (and in manual mode) `/wallet` shows the new balance, `/balance` the old one with `stale` true and `lagEvents` above 0; after `resume` or `step` the read model equals the wallet and the lag is 0 | `ProjectionWorkerPlainTest.runOnceWhilePausedDoesNothingUntilResumed`, `EventSourcedBehaviourTest.pausedProjectionIsVisiblyStaleAndTheStepCatchesUp`, contract `aPausedProjectionMakesTheBalanceStaleWhileTheWalletStaysStrong` | C-09 |
| (e) | rebuild the projection and evolve the event schema without losing history | S08-07 (rebuild after corruption, reconcile), S08-09 (legacy v1 events, upcast on read, rebuild leaves the rows unchanged), S08-08 (snapshots do not change an answer) | reconcile flags a corrupted balance (999 against a replay of 90) and a rebuild heals it with the history untouched; legacy rows keep `schemaVersion` 1 and the old field names while wallet, history (`reason` `LEGACY`) and a rebuilt projection include them | `ProjectionServicePlainTest.rebuildClearsTheReadModelAndReplaysEverythingInBatches`, `EventSerdePlainTest.upcastV1RedeemedRenamesAmountToPointsAndGetsTheReasonLegacy`, contract `rebuildProducesTheSameReadModelAsTheOriginalProjection`, `legacyEventsAreUpcastOnReadAndStayRawInTheStore` | C-11, C-12, C-13 |

Every other scenario adds a property the spec scenarios rely on: S08-02 (the contract is identical on both apps), S08-10 (the database constraints give the same answers), S08-11 (the cost side of the argument) and S08-12 (the lab cannot be reached or misconfigured silently).

## 3. S08-01 The story on both apps: earn 100, redeem 30, balance 70

### 3.1 Purpose and business impact

Member `M1` earns 100 points (version 1) and redeems 30 (version 2). Whatever the internal structure of the wallet (an append-only event stream with an asynchronous read model, or one mutable balance row), the member must see the same business result: wallet balance 70 at version 2, a history of two entries with `balanceAfter` 100 and 70, and a `/balance` read that reaches 70 / `asOfVersion` 2 / `stale` false (the event-sourced read model catches up asynchronously, the baseline is always current). Equal behaviour is what makes the comparison of the rest of the week fair. Only the event-sourced app can answer "what was the balance as of version 1" (100) and "as of version 0" (0); the baseline answers 501 `not_supported`. It does NOT prove that event sourcing is the better choice for a wallet this small (17 section 8 item 1); that is S08-11 and ADR-016.

### 3.2 How to run

```bash
# working directory: week-08
bash scripts/build.sh all                  # two jars (-Dmaven.test.skip=true)
bash scripts/run-scenario.sh S08-01        # starts and stops both apps itself
bash scenarios/S08-01.sh                   # the same, directly
```

Needs: Java 21 (`require_java_major 21`), `curl`, the jars `apps/eventsourced/target/coinledger-eventsourced.jar` and `apps/crud/target/coinledger-crud.jar`, ports 20801 and 20802 free (a leftover instance is stopped first). Exit 2 with one line when a tool or a jar is missing or Java is not 21. Verify on the Mac (C-01, C-02, C-04).

### 3.3 Steps

1. Start the event-sourced app, then the baseline, both with `--lab` (memory storage, automatic projection).
2. Per app, in that order: `lab_reset`; `GET /lab/info` (names the application); `earn M1 c-0001 100`; `redeem M1 c-0002 30`; `GET /wallet`; `await_projection M1 2`; `GET /balance`; `GET /history`.
3. Event-sourced extras: `GET /lab/events?member=M1`, `GET /wallet?asOfVersion=1`, `GET /wallet?asOfVersion=0`. Baseline extras: `GET /wallet?asOfVersion=1` and the comparison of its raw `/wallet` body with the event-sourced one.

### 3.4 Fixed assertions (38 = 2 x 13 + 9 + 2 + 1)

Per app (13): `/lab/info` names the application (1); the earn answers 201 (1) with the raw body `{"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100}` (1; on the baseline the `eventId` is only matched against `TX-nnnnnn`); the redeem answers 201 (1) with the body of `EV-000002` (baseline `TX-nnnnnn`), version 2, `PointsRedeemed`, 30, balance 70 (1); `/wallet` balance 70 (1) and version 2 (1); the read model catches up within the bounded wait (1); `/balance` balance 70 (1), `asOfVersion` 2 (1), `stale` false (1); `/history` `balanceAfter` values 100,70 (1) and types in order `PointsEarned,PointsRedeemed` (1). Event-sourced extras (9): `/lab/events` holds exactly 2 events (1); the raw payloads are `{"points":100,"reason":"UNSPECIFIED"}` (1) and `{"points":30,"reason":"UNSPECIFIED"}` (1); both `schemaVersion` values are 2 (1); `asOfVersion=1` answers 200 (1) with balance 100 (1) and version 1 (1); `asOfVersion=0` gives balance 0 (1) and version 0 (1). Baseline extras (2): `asOfVersion=1` answers 501 (1) with error `not_supported` (1). Parity (1, for the second app): the raw `/wallet` body of the baseline equals that of the event-sourced app, field order included.

### 3.5 PREDICTED outcome

Both apps give balance 70 at version 2 with identical `/wallet` bodies `{"memberId":"M1","balance":70,"version":2}`; the event-sourced app also answers 100 for version 1 and 0 for version 0 and holds exactly two v2 events (`EV-000001`, `EV-000002`); the baseline refuses time travel with 501. This is the contract of brief section 3; if the field order of the records differs under Jackson 3 the raw-body assertions fail first (17 section 8 item 23).

### 3.6 What a failure means

Balance 0 and `stale` true for a long time on the event-sourced app: the projection worker is not running (read `.run/eventsourced.log` and `GET /lab/projection/status`). A 201 with another `eventId`: the lab reset did not restart the position counter. A wrong `balanceAfter`: the projector computed the balance from the wrong base. A parity failure: compare the field order of the `/wallet` records.

### 3.7 Property proven, fix, rollback

Property: behaviour independent of structure, plus time travel as the first thing the event log buys. Fix: keep the HTTP contract of the brief identical in both apps and re-run the shared contract suites (`bash scripts/test.sh all`). Rollback: none (the lab reset restores an empty ledger; nothing outside `.run/` is written).

### 3.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 4. S08-02 Invalid requests are refused the same way by both apps, and the lab guard holds

### 4.1 Purpose and business impact

Client teams write one error handler. If the event-sourced wallet answers a malformed command with 400 and the baseline with 422, or one of them leaks a framework error page, every client needs special cases and a later migration silently changes the API. The shared contract fixes status and error code for every kind of invalid request, the ORDER of the checks (media type, JSON shape and patterns, points range, member existence) and an error body of exactly three fields (`status`, `error`, `message`, in that order). The lab endpoints can destroy the ledger, so every `/lab/**` request also passes the lab guard: a `Host` header of `127.0.0.1:PORT` or `localhost:PORT` (else 403 `forbidden_host`; this stops DNS rebinding) and, for POST, the custom header `X-CoinLedger-Lab: 1` (else 400 `lab_header_required`; a custom header forces a CORS preflight that no endpoint answers). The guard is a speed bump against browser attacks, not authentication (17 section 8 item 5).

### 4.2 How to run

```bash
# working directory: week-08
bash scripts/run-scenario.sh S08-02
```

Needs: as S08-01 (both jars, ports 20801 and 20802 free). Exit 2 when a tool or a jar is missing or Java is not 21.

### 4.3 Steps

For each app, in the order event-sourced, baseline: `lab_reset`; the 38 table requests below (the bodies are sent with `api`, or with `http_call` where the header or an empty body must be controlled); `GET /api/v1/members` (must be `{"members":[]}`: no invalid request created a stream); seven refused lab requests and three accepted ones (Host and `X-CoinLedger-Lab` variations sent with `http_call`). Between the two apps nothing is carried except the two signature strings used by the parity assertions.

### 4.4 The 38 table cases (status, error code)

M1 has no events while the table runs. Every case is asserted three ways: the HTTP status, the `error` code, and the raw body matching `{"status":<code>,"error":"<code>","message":"..."}` exactly.

| Cases | Request | Status and error |
|---|---|---|
| 01 to 04 | `GET` wallet of M1; wallet of the malformed id `bad`; balance of M1; history of M1 | 404 `member_not_found` |
| 05 | malformed JSON `{"commandId":"c-1","points":` | 400 `invalid_request` |
| 06 | trailing tokens `{...} {}` | 400 `invalid_request` |
| 07 | unknown property | 400 `invalid_request` |
| 08 | duplicate property `commandId` twice | 400 `invalid_request` |
| 09 | `points` as the string `"100"` | 400 `invalid_request` |
| 10 | `points` 2.5 | 400 `invalid_request` |
| 11 | `points` 99999999999999999999 (beyond the long range) | 400 `invalid_request` |
| 12, 13 | missing `commandId`; missing `points` | 400 `invalid_request` |
| 14 | empty body (sent with `http_call`) | 400 `invalid_request` |
| 15, 16 | `commandId` `bad id!`; `commandId` of 65 characters | 400 `invalid_request` |
| 17, 18 | `reason` `bad;reason`; `reason` of 41 characters | 400 `invalid_request` |
| 19, 20 | `expectedVersion` as the string `"1"`; `expectedVersion` 1.5 | 400 `invalid_request` |
| 21 | a JSON array `[]` instead of an object | 400 `invalid_request` |
| 22, 23 | member id `X1`; member id `M1234567` (seven digits) | 400 `invalid_request` |
| 24 | a body above 16 KiB (a `reason` of 20000 characters) | 400 `invalid_request` |
| 25 | bad `commandId` together with `points` 0 (shape is judged before points) | 400 `invalid_request` |
| 26, 27, 28 | `points` 0; 1000001; -5 | 422 `invalid_points` |
| 29 | `redeem` of `points` 0 for the unknown member `M9` (points are judged before the member) | 422 `invalid_points` |
| 30 | `redeem` of 10 for the unknown member `M9` | 404 `member_not_found` |
| 31, 32 | `Content-Type: text/plain`; `application/json; charset=ISO-8859-1` | 415 `unsupported_media_type` |
| 33, 34 | unknown path `/api/v1/nothing-here`; unknown sub path of a member | 404 `not_found` |
| 35, 36, 37, 38 | `DELETE` on `.../earn`; `GET` on `.../earn`; `POST` on `/api/v1/members`; `POST` on `.../wallet` | 405 `method_not_allowed` |

The seven refused lab requests (also three assertions each): `GET /lab/info` with Host `evil.example:PORT` (G1, 403 `forbidden_host`); Host `127.0.0.1:1` (G2, 403 `forbidden_host`); `POST /lab/reset` without the header (G3, 400 `lab_header_required`); with `X-CoinLedger-Lab: 0` (G4, 400 `lab_header_required`); with the header but Host `evil.example:PORT` (G5, 403 `forbidden_host`: the Host check comes before the header check); `GET /lab/nothing` (G6) and `POST /lab/nothing` with the header (G7), both 404 `not_found`.

### 4.5 Fixed assertions (284 = 2 x 141 + 2)

Per app (141): 38 cases x 3 = 114; `/api/v1/members` is exactly `{"members":[]}` (1); the seven refused lab requests x 3 = 21; five more: `/lab/info` through Host `localhost:PORT` answers 200 (1) and names the application (1), `POST /lab/reset` with the header and Host `localhost:PORT` answers 200 (1) and `status` `reset` (1), `/lab/info` through the plain helper answers 200 (1). 114 + 1 + 21 + 5 = 141. Parity (2, once, for the second app): the list of 38 `status:error` pairs and the list of 7 guard pairs equal those of the first app.

### 4.6 PREDICTED outcome

Both apps answer every case identically with the status and code listed; no stream exists afterwards; the guard refuses the hostile or incomplete lab requests and accepts the well-formed ones. UNVERIFIED (C-05, C-17): the strict reading depends on Jackson 3 (`STRICT_DUPLICATE_DETECTION`, `FAIL_ON_TRAILING_TOKENS`) and the mapping of framework 404, 405 and 415 on Spring 7 / Tomcat 11.

### 4.7 What a failure means, property proven, fix, rollback

A 500 or an HTML body for cases 05 to 25: an app relies on the framework's lenient JSON conversion instead of the strict reader. 422 instead of 400 for case 25: the points range is checked before the commandId pattern. 404 instead of 422 for case 29: the member lookup runs before the points range. A 500 for case 33 or 35: the framework 404 or 405 is not mapped to the contract body. 200 for the evil Host: the guard is missing or reads the wrong header. Property: the contract, its ORDER of checks and the three-field error body are identical in both apps. Fix: read POST bodies as a tree with a strict mapper, run the checks in the documented order, map every framework exception in one handler, run the lab guard before any lab logic. Rollback: the scenario creates nothing; the last lab reset of the guard step restores an empty ledger.

### 4.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 5. S08-03 A duplicate command is ignored by the event-sourced app and earns twice on the baseline

### 5.1 Purpose and business impact

A mobile client that times out retries the same command. With an idempotency key (`commandId`) the retry must not earn the points twice. The event-sourced app keeps `(member, commandId)` unique in its event store: the same command again answers 200 with the header `Idempotent-Replay: true` and the SAME body as the first answer (rebuilt from the stored event: its version, its id, the balance AT THAT VERSION, even after later events), and nothing is appended; the same `commandId` with other points or another command type is 409 `command_conflict`. The CRUD baseline validates the `commandId` and ignores it: the retry earns again (balance 200 after two earns of 100 with the same `commandId`). The contrast is the point. The dedupe key is kept for ever (17 section 8 item 14), the same `commandId` on two members is two commands, and a replay compares only the event type and the points: the same `commandId` with a different `reason` is answered as a replay and the original reason stays (17 section 8 item 29; the scenario does not assert it).

### 5.2 How to run

```bash
# working directory: week-08
bash scripts/run-scenario.sh S08-03
```

Needs: both jars (exit 2 otherwise), Java 21, `curl`.

### 5.3 Steps

1. Event-sourced: `lab_reset`; `earn M1 c-0001 100` twice (201, then 200); `GET /wallet`; `GET /lab/events?member=M1`.
2. Event-sourced, later events: `redeem M1 c-0002 30`; `earn M1 c-0001 100` again (still the first answer); `earn M1 c-0001 200` (409); `redeem M1 c-0001 100` (409); `GET /wallet`; `GET /lab/events?member=M1`.
3. Baseline: `lab_reset`; `earn M1 c-0001 100` twice (201 both); `GET /wallet` (200); `earn M1 c-0001 50` (201); `GET /wallet` (250).

### 5.4 Fixed assertions (26 = 18 + 8)

Event-sourced (18): the first earn answers 201 (1) without an `Idempotent-Replay` header (1); the second identical earn answers 200 (1) with `Idempotent-Replay: true` (1) and a body equal to the first answer (1); wallet balance 100 (1) and version 1 (1); exactly 1 event stored (1); the redeem `c-0002` answers 201 (1); the replay of `c-0001` after the redeem answers 200 (1) and its body still equals the FIRST answer, balance 100 and version 1, not the current balance (1); the same `commandId` with 200 points answers 409 (1) `command_conflict` (1); the same `commandId` as a redeem of 100 answers 409 (1) `command_conflict` (1); wallet balance 70 (1) and version 2 (1); exactly 2 events stored (1). Baseline (8): the first earn answers 201 (1) without the header (1); the identical second earn answers 201 (1) without the header (1); wallet balance 200 (1) and version 2 (1); the same `commandId` with 50 points answers 201, no `command_conflict` exists (1); wallet balance 250 (1).

### 5.5 PREDICTED outcome

The event-sourced app stores one event for `c-0001` and replays it as often as asked, ending at balance 70 version 2 with two events; the baseline adds 100 for every call and ends at 250. The replay is judged before the version check and before the domain rule (contract `aReplayIsJudgedBeforeTheVersionCheckAndBeforeTheDomainRule`).

### 5.6 What a failure means

A 201 instead of 200 on the second earn: the replay check is missing or keyed on the wrong pair. 409 instead of a replay for identical points: the comparison uses the wrong field. A replay body with the CURRENT balance: the balance was not recomputed as of the event's version (`stateAsOf`). Two events for one `commandId`: the unique constraint or the in-memory check is missing. A baseline that answers 200 on the repeat: someone "improved" the baseline (the flaw is pinned by `CrudFlawTest`).

### 5.7 Property proven, fix, rollback

Property: idempotent commands by `commandId` ([ADR-004](adr/ADR-004-idempotent-commands-by-command-id.md)), and the cost of not having them. Fix: check `(member, commandId)` before deciding, append atomically with the uniqueness guard, rebuild the replay answer from the stored event. Rollback: none (lab reset).

### 5.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 6. S08-04 A stale expectedVersion is rejected and parallel redeems cannot overdraw the wallet

### 6.1 Purpose and business impact

Two writers that both read version 2 must not both write version 3. The event-sourced app compares the client's `expectedVersion` (the version it believes the stream is at) with the stream's real version and answers 409 `version_conflict` when they differ; the right version is accepted. Without an `expectedVersion` the app re-reads and re-decides up to 3 attempts IN TOTAL when the store reports a concurrent append; the third conflict is a 409 (so a command without `expectedVersion` can still answer 409 under heavy contention and the client retries). Twelve parallel redeems of 30 points from a balance of 100 therefore end with at most 3 successes, every other answer is 422 `insufficient_points` or 409 `version_conflict`, the balance never goes below 0, the stored versions are contiguous 1..n and a full replay gives the reported balance. The baseline validates `expectedVersion` and ignores it: a stale value is accepted (pinned flaw 2). The baseline's per-member lock means it does NOT lose updates in memory; its weakness is the missing check, not a data race (17 section 8 item 2).

### 6.2 How to run

```bash
# working directory: week-08
bash scripts/run-scenario.sh S08-04
```

Needs: both jars, Java 21, `curl`, a writable temporary directory (`mktemp -d`; the scenario releases the twelve background requests together through a barrier file, a bounded 20-second wait, and removes the folder in its trap). Exit 2 for a missing tool or jar or Java not 21. The burst is the timing-sensitive part: run it on an idle machine and repeat it three times (check C-08).

### 6.3 Steps

1. Event-sourced stale version: `lab_reset`; `earn c-0001 100`; `redeem c-0002 30`; `GET /wallet` (version 2); `earn c-0003 10` with `expectedVersion` 5 (409); with 0 (409); `GET /wallet` (still 2); with 2 (201, version 3, balance 80).
2. Event-sourced burst: `lab_reset`; `earn c-0100 100`; twelve `redeem` calls `r-001` to `r-012` of 30, started as background jobs that wait for the barrier file, then released together; `wait`; `GET /wallet`; `GET /lab/events?member=M1`; `GET /lab/reconcile`.
3. Baseline: `lab_reset`; `earn c-0001 100`; `redeem c-0002 30`; `earn c-0003 10` with `expectedVersion` 5; `GET /wallet`.

### 6.4 Fixed assertions (22 = 9 + 10 + 3)

Stale version (9): the stream is at version 2 (1); `expectedVersion` 5 answers 409 (1) `version_conflict` (1) and the message names the current version 2 (1); `expectedVersion` 0 answers 409 (1); nothing was appended, wallet version still 2 (1); the right `expectedVersion` 2 answers 201 (1) with version 3 (1) and balance 80 (1). Parallel redeems (10): the setup earn answers 201 (1); the number of 201 answers is at least 1 (1) and at most 3 (1); every one of the 12 answers is 201, 422 `insufficient_points` or 409 `version_conflict` (1); no answer is a 5xx (1); the wallet balance equals 100 - 30 x (number of 201) (1) and is not below 0 (1); the stored versions are exactly 1..(1 + number of 201) (1); the number of stored `PointsRedeemed` events equals the number of 201 (1); `/lab/reconcile` `replayBalance` (a FULL replay) equals the wallet balance (1). Baseline (3): the earn with the stale `expectedVersion` 5 answers 201 (1) and its version is 3 (1); wallet balance 80 (1).

### 6.5 PREDICTED outcome

The stale writers get 409 `version_conflict`, the right one gets version 3. Of the 12 parallel redeems between 1 and 3 succeed (exactly 3 when no retry budget is exhausted; fewer than 3 is allowed because a writer that loses three races answers 409), the rest are 422 or 409, the balance is 100 minus 30 per success and never negative; the baseline takes the stale write as transaction 3. The asserted range is a PREDICTION about interleavings, not a measurement; the repetition rule of [17-VERIFICATION.md](17-VERIFICATION.md) applies.

### 6.6 What a failure means

More than 3 successes: the append is not atomic with the version check (a lost update: two writers appended the same version, or the balance was decided from a stale read). A 5xx with a store message in `.run/eventsourced.log`: the store reported an unexpected failure instead of `Conflict`. Non-contiguous versions: positions or versions were taken outside the store's lock. A replay balance different from the wallet: the wallet read a stale or wrong snapshot (see S08-08).

### 6.7 Property proven, fix, rollback

Property: optimistic concurrency with `expectedVersion` and a bounded retry ([ADR-003](adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md)); the invariant "balance never negative" lives in the aggregate and is protected by the atomic append. Fix: append with the loaded version as the expected version, let the store decide atomically, retry only on `Conflict` and only when the client sent no `expectedVersion`. Rollback: none (lab reset; the trap kills background requests and removes the temporary files).

### 6.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 7. S08-05 A delayed projection is visibly stale and then catches up

### 7.1 Purpose and business impact

CQRS splits writing from reading: a command appends an event, a separate projector (pull based, with a checkpoint) builds the read model later. Between the two the read model is STALE by design. The contract makes that visible instead of hiding it: `GET /wallet` is strongly consistent (snapshot plus tail events, it already shows the new balance), while `GET /balance` comes from the read model and says so with `asOfVersion`, `headVersion` and `stale`. Part A pauses the automatic worker, writes, sees `stale` true and `lagEvents` above 0, resumes and waits (bounded) for the catch-up. Part B starts the app with `--projection manual` (no worker thread exists): nothing is projected until `POST /lab/projection/step`, which also works while paused. A client that needs its own write uses `/wallet` or polls (17 section 8 item 18); the read model lags by up to the poll interval plus processing time because the projector is pull based (17 section 8 item 4).

### 7.2 How to run

```bash
# working directory: week-08
bash scripts/build.sh eventsourced
bash scripts/run-scenario.sh S08-05
```

Needs: the event-sourced jar only (exit 2 otherwise), Java 21, `curl`, port 20801 free. The scenario starts the app twice (default automatic projection, then `--projection manual`) and stops it in its trap.

### 7.3 Steps

Part A: `start_app eventsourced`; `lab_reset`; `GET /lab/info` (mode auto); `POST /lab/projection/pause`; `earn c-0001 100`; `GET /wallet`; `GET /balance`; `GET /lab/projection/status`; `POST /lab/projection/resume`; `await_projection M1 1`; `GET /balance`; `POST /lab/projection/step`; `GET /lab/projection/status`. Part B: `start_app eventsourced --projection manual`; `lab_reset`; `earn c-0001 100`; `redeem c-0002 30`; `GET /balance`, `/wallet`, `/lab/projection/status`; `POST /lab/projection/step?max=1`; `GET /balance`; `POST /lab/projection/step`; `GET /balance`; status; one more step; `pause`; `earn c-0003 10`; `step` while paused; `GET /balance`; `resume`.

### 7.4 Fixed assertions (43 = 17 + 26)

Part A (17): `/lab/info` `projectionMode` auto (1); pause answers `paused` true (1); the earn answers 201 (1); `/wallet` balance 100 (1) and version 1 (1) (strong); `/balance` balance 0 (1), `asOfVersion` 0 (1), `headVersion` 1 (1), `stale` true (1) (the read model has not seen the event); status `lagEvents` at least 1 (1) and `paused` true (1); resume answers `paused` false (1); the read model catches up within the bounded wait (1); `/balance` balance 100 (1) and `stale` false (1); a projector step after the catch-up applies 0 events (1) (it takes the same lock as the worker, so the worker's pass is finished: no sleep decides it); status `lagEvents` 0 (1). Part B (26): `/lab/info` `projectionMode` manual (1); earn 201 (1) and redeem 201 (1); `/balance` `asOfVersion` 0 (1) and `stale` true (1) although two events exist; `/wallet` balance 70 (1) and version 2 (1); status `mode` manual (1) and `lagEvents` 2 (1); `step?max=1` applies 1 (1), `checkpoint` 1 (1), `headPosition` 2 (1); `/balance` `asOfVersion` 1 (1), balance 100 (1), `stale` true (1); a step without `max` applies 1 (1); `/balance` balance 70 (1), `asOfVersion` 2 (1), `stale` false (1); status `lagEvents` 0 (1); a further step applies 0 (1); pause answers `paused` true (1); an earn while paused answers 201 (1); a step while paused applies 1 (1); `/balance` balance 80 (1); resume answers `paused` false (1).

### 7.5 PREDICTED outcome

While paused or in manual mode `/balance` shows the old balance with `stale` true and the wallet shows the new one; after `resume` or `step` the read model equals the wallet and `lagEvents` is 0. The catch-up after `resume` is bounded by `await_projection` (about 5 s), far more than the default poll interval of 100 ms (ASSUMPTION; verify on the Mac).

### 7.6 What a failure means

`/balance` already 100 while paused: pause does not stop the worker (or the worker applied the event before the flag was read). `stale` false with `asOfVersion` 0: `stale` is computed from the wrong versions. A manual-mode app that projects by itself: a worker thread exists in manual mode. A step that applies 0 events right after a write: the step reads from the wrong checkpoint. `lagEvents` never reaching 0: the checkpoint is not advanced after a delivery.

### 7.7 Property proven, fix, rollback

Property: the staleness contract of the read side ([ADR-005](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [ADR-006](adr/ADR-006-pull-based-projector-with-checkpoint.md)). Fix: compute `stale` as `asOfVersion < headVersion`, advance the checkpoint to the last delivered position under the projector lock, start the worker only in auto mode, let the lab step bypass the paused flag. Rollback: none (the lab reset clears the paused flag).

### 7.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 8. S08-06 The projector tolerates duplicate and out-of-order delivery

### 8.1 Purpose and business impact

A projector fed by a broker, a retry or an operator can see an event twice, or see version 3 before version 2. The read model must still end up equal to a replay of the stream. The rule is per member and per version: an event whose version is not above the last projected version is a DUPLICATE (ignored, counted); an event that skips ahead is HELD in memory (counted) and applied automatically as soon as its predecessors have been applied; the next expected version is applied. The scenario pauses the automatic worker, writes three events and delivers them through `POST /lab/projection/inject` in a hostile order: `EV-000003` (held), `EV-000001` (applied), `EV-000002` (applied, and the held `EV-000003` drains), `EV-000001` again (duplicate). Injected events do NOT move the checkpoint, so the scenario never steps or resumes afterwards (a later step would re-read them and count them as `DUPLICATE_IGNORED`; known, the tests account for it). Held events live in memory only, the map has no size bound or timeout, and in the poller path a held event cannot arise at all (per member the version order equals the position order): it arises only through lab `inject` or a future broker (17 section 8 items 12 and 30).

```mermaid
sequenceDiagram
    participant Op as "operator (scenario script)"
    participant P as "projector (SIMULATED, paused worker)"
    participant R as "read model (in-memory map)"
    Op->>P: "inject EV-000003 (version 3, last projected 0)"
    P-->>Op: "HELD_OUT_OF_ORDER (held 1, outOfOrderHeld 1)"
    Op->>P: "inject EV-000001 (version 1)"
    P->>R: "append version 1, balance 100"
    P-->>Op: "APPLIED"
    Op->>P: "inject EV-000002 (version 2)"
    P->>R: "append version 2, balance 150"
    P->>R: "drain held: append version 3, balance 120"
    P-->>Op: "APPLIED (heldNow 0)"
    Op->>P: "inject EV-000001 again"
    P-->>Op: "DUPLICATE_IGNORED (duplicatesIgnored 1)"
```

### 8.2 How to run

```bash
# working directory: week-08
bash scripts/run-scenario.sh S08-06
```

Needs: the event-sourced jar only, Java 21, `curl`, port 20801 free. Exit 2 otherwise.

### 8.3 Steps

`start_app eventsourced`; `lab_reset`; `POST /lab/projection/pause`; `earn c-0001 100`, `earn c-0002 50`, `redeem c-0003 30`; `GET /lab/events?member=M1`; `GET /lab/projection/status`; then `inject` of `EV-000003`, `EV-000001`, `EV-000002`, `EV-000001`, with `GET /lab/projection/status` and `GET /balance` between them; `GET /history`; `GET /wallet`; `GET /lab/reconcile`; finally the refusals: inject of `EV-000099` and of `EV-1`.

### 8.4 Fixed assertions (31)

Setup (5): pause answers `paused` true (1); the three commands answer 201,201,201 (1); `/lab/events` holds 3 events (1) with the ids `EV-000001,EV-000002,EV-000003` (1); status `lagEvents` 3 (1). Inject `EV-000003` first (5): outcome `HELD_OUT_OF_ORDER` (1); status `heldNow` 1 (1) and `outOfOrderHeld` 1 (1); `/balance` `asOfVersion` 0 (1) and `stale` true (1). Inject `EV-000001` (3): outcome `APPLIED` (1); `/balance` `asOfVersion` 1 (1) and balance 100 (1). Inject `EV-000002` (5): outcome `APPLIED` (1); the held event drained: `/balance` `asOfVersion` 3 (1), balance 120 (1), `stale` false (1) and status `heldNow` 0 (1). Inject `EV-000001` again (3): outcome `DUPLICATE_IGNORED` (1); status `duplicatesIgnored` 1 (1) and `outOfOrderHeld` 1 (1). Read model against replay (4): history `balanceAfter` values 100,150,120 (1) and versions 1,2,3 (1); `/wallet` (strong) balance equals `/balance` balance (1) and `/wallet` version equals `/balance` `asOfVersion` (1). Reconcile (3): `consistent` true (1), the member row has `"ok":true` (1) and `"lagging":false` (1). Errors (3): inject of the unknown `EV-000099` answers 404 (1) with error `event_not_found` (1); inject of the malformed id `EV-1` answers 400 (1).

### 8.5 PREDICTED outcome

The four deliveries answer `HELD_OUT_OF_ORDER`, `APPLIED`, `APPLIED`, `DUPLICATE_IGNORED`; the counters read `duplicatesIgnored` 1, `outOfOrderHeld` 1, `heldNow` 0; the read model shows balance 120 at version 3 with the history 100, 150, 120, and reconcile reports the wallet consistent.

### 8.6 What a failure means

`APPLIED` for `EV-000003` as the first delivery: the version gap is not detected (the balance would be wrong). `heldNow` 1 after `EV-000002`: the held event is not drained. A 500 on the duplicate: the read model's primary key `(member, version)` was hit instead of the version check. A wrong `balanceAfter` for version 3: the drained event was computed from the wrong base (the balance of an applied event is the previous PROJECTED balance plus or minus its points).

### 8.7 Property proven, fix, rollback

Property: the projector is safe under at-least-once and unordered delivery ([ADR-007](adr/ADR-007-duplicate-and-out-of-order-events-at-the-projector.md)); this is the property a broker-fed projector of Week 11 will need. Fix: decide by version (`<=` last is a duplicate, `== last + 1` is applied, above is held), compute `balanceAfter` from the projected wallet row, drain held events of the member after every applied event, all under the one projector lock. Rollback: none (the lab reset clears held events and counters).

### 8.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 9. S08-07 A corrupted read model is found by reconcile and healed by a rebuild

### 9.1 Purpose and business impact

In an event-sourced system the events are the truth and every other table is derived. If the read model is damaged (a bug, a bad deployment, a hand edit) there is a way back: `GET /lab/reconcile` compares each member's read model with a FULL replay of the stream and flags the difference; `POST /lab/projection/rebuild` clears the read model and the checkpoint and replays the whole event store; the history rows (derived from the same events) are not touched by the corruption. In the CRUD baseline the history is a mutable list next to a mutable balance: after a "fix it in the database" edit of one history row (`POST /lab/edit-transaction`) `GET /lab/consistency` reports the drift (balance differs from the signed sum of the rows), but nothing records which of the two is right and there is no rebuild: any repair is a guess. Reconcile replays every stream in full per call, fine for a lab and wrong for load (17 section 8 item 13); the rebuild takes the projector lock and so pauses projection, and it empties the read model before it replays, so `/balance` and `/history` are empty or partial with `stale` true while it runs (17 section 8 items 12 and 31).

### 9.2 How to run

```bash
# working directory: week-08
bash scripts/run-scenario.sh S08-07
```

Needs: both jars, Java 21, `curl`. Exit 2 otherwise.

### 9.3 Steps

Event-sourced: `lab_reset`; `earn c-0001 100`; `redeem c-0002 30`; `earn c-0003 20`; `await_projection M1 3`; `GET /lab/reconcile`; `GET /history`; `POST /lab/projection/corrupt?member=M1&balance=999`; `GET /balance`; `GET /lab/reconcile`; `GET /history`; `POST /lab/projection/rebuild`; `GET /lab/reconcile`; `GET /balance`; `GET /history`; `GET /lab/projection/status`; `POST /lab/projection/corrupt?member=M9&balance=1`. Baseline: `lab_reset`; `earn c-0001 100`; `redeem c-0002 30`; `GET /lab/consistency`; `POST /lab/edit-transaction?member=M1&version=1&points=500`; `GET /history`; `GET /wallet`; `GET /lab/consistency`; `POST /lab/projection/rebuild`.

### 9.4 Fixed assertions (31 = 21 + 10)

Event-sourced (21): the three commands answer 201,201,201 (1); the read model catches up to version 3 (1); reconcile before: `consistent` true (1), the member row has `"ok":true` (1) and `"problems":[]` (1); history `balanceAfter` values 100,70,90 (1); corrupt answers balance 999 (1); `/balance` now shows 999 (1); reconcile after the corruption: `consistent` false (1), `"ok":false` (1), `replayBalance` 90 (1), `projectionBalance` 999 (1), the problems list is not empty (1); the history is unchanged by the corruption (1); rebuild answers `replayed` 3 (1) and `members` 1 (1); reconcile after the rebuild: `consistent` true (1); `/balance` shows 90 again (1); the history is unchanged by the rebuild (1); status `rebuilds` 1 (1); corrupt of the unknown member `M9` answers 404 (1). Baseline (10): the two commands answer 201,201 (1); `/lab/consistency` before: `consistent` true (1) and `"violations":[]` (1); `edit-transaction` answers points 500 (1); the history now lists the points 500,30 (1) while the wallet balance is still 70 (1); `/lab/consistency` now says `consistent` false (1), lists at least one violation (1) that names `M1` (1); `POST /lab/projection/rebuild` answers 404 (1) (there is no rebuild: nothing can repair the drift).

### 9.5 PREDICTED outcome

Reconcile flags the corrupted balance (999 against a replay of 90) while the history stays intact; the rebuild replays 3 events for 1 member and reconcile is consistent again. The baseline reports the drift after the edit, the wallet keeps 70, the history shows 500, and there is no endpoint that could decide which is right.

### 9.6 What a failure means

Reconcile consistent after the corruption: the replay balance is taken from the read model or the comparison is only done when lagging. A history that changes after the corruption: the corrupt operation touched the history rows. A rebuild that replays 0 events: it read from the checkpoint instead of position 0. A baseline consistency that stays true after the edit: the check compares the wrong sides.

### 9.7 Property proven, fix, rollback

Property: derived data can be thrown away and rebuilt from the events; a mutable ledger cannot ([ADR-008](adr/ADR-008-projection-rebuild-and-reconciliation.md)). Fix: compute `replayBalance` from the event stream alone, compare it only when the projection is at the head version, make rebuild start from the beginning of the store under the projector lock. Rollback: none (the lab reset restores an empty ledger; the rebuild heals the corruption).

### 9.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 10. S08-08 Snapshots are an optimisation, never a source of truth

### 10.1 Purpose and business impact

Replaying a long stream on every command gets slower with every event. A snapshot (member, version, balance) lets the app load "snapshot plus the events after it". The app starts with `--snapshot-every 5`, so the fifth event of a member creates a snapshot at version 5 (and every fifth after it replaces it). The principle: the events stay the truth. Deleting all snapshots must not change any answer; a snapshot that disagrees with the replay at its own version is a defect that `GET /lab/reconcile` reports (it is NOT validated on every load, only by the version check and by reconciliation) and that deleting the snapshot heals. The scenario deliberately does not assert `/wallet` while the corrupted snapshot sits at the head version: the strong read trusts a snapshot that is not above the head (17 section 8 items 10 and 19: a lab-corrupted snapshot can even be copied forward at the next interval), which is exactly why reconcile exists. Snapshot saving is best effort and a failure never fails a command.

### 10.2 How to run

```bash
# working directory: week-08
bash scripts/run-scenario.sh S08-08
```

Needs: the event-sourced jar only, Java 21, `curl`, port 20801 free. The scenario starts the app itself with `start_app eventsourced --snapshot-every 5` (always `--lab`). Exit 2 otherwise.

### 10.3 Steps

`start_app eventsourced --snapshot-every 5`; `lab_reset`; `GET /lab/info`; four commands (earn 100, earn 100, redeem 30, earn 50); `GET /lab/snapshot?member=M1` (404); the fifth command (redeem 20); `GET /lab/snapshot`; `await_projection M1 5`; `GET /lab/reconcile`; `GET /wallet`; `POST /lab/snapshot/delete?member=all`; `GET /wallet`; `POST /lab/snapshot/take?member=M1`; `POST /lab/snapshot/corrupt?member=M1&balance=999`; `GET /lab/reconcile`; `POST /lab/snapshot/delete?member=all`; `GET /lab/reconcile`; `GET /wallet`; five more earns of 10; `GET /lab/snapshot`; `GET /wallet`; `POST /lab/snapshot/delete?member=all`; `GET /wallet`; `await_projection M1 10`; `GET /lab/reconcile`.

### 10.4 Fixed assertions (37)

Start (1): `/lab/info` `snapshotEvery` 5 (1). Before the fifth event (3): the four commands answer 201 four times (1); `GET /lab/snapshot` answers 404 (1) with error `snapshot_not_found` (1). The fifth event (8): the redeem of 20 answers 201 (1); `GET /lab/snapshot` answers 200 (1) with version 5 (1) and balance 200 (1); the read model catches up to version 5 (1); reconcile `replayBalance` equals the snapshot balance (1), `consistent` true (1) and `snapshotVersion` 5 (1). Deleting does not change the answers (5): `/wallet` balance 200 (1) and version 5 (1); delete `?member=all` answers `deleted` 1 (1); `GET /lab/snapshot` answers 404 (1); the `/wallet` body is identical to the one before the deletion (1). Corrupted snapshot (10): take answers version 5 (1) and balance 200 (1); corrupt answers balance 999 (1); reconcile `consistent` false (1), `"ok":false` (1), `snapshotBalance` 999 (1) and a non-empty problems list (1); delete answers `deleted` 1 (1); reconcile `consistent` true (1); `/wallet` balance 200 (1). More events (10): five earns of 10 answer 201 five times (1); `GET /lab/snapshot` answers version 10 (1) and balance 250 (1) (the interval replaced or recreated it); `/wallet` balance 250 (1) and version 10 (1) with the snapshot; delete answers `deleted` 1 (1); the `/wallet` body without the snapshot is identical to the body with it (1); the read model catches up to version 10 (1); reconcile `consistent` true (1) and `snapshotVersion` null (1).

### 10.5 PREDICTED outcome

No snapshot before the fifth event, one at version 5 with balance 200 after it; deleting snapshots changes no wallet body; a corrupted snapshot makes reconcile report 999 against a replay of 200 and is healed by deleting it; the tenth event writes a snapshot at version 10 with balance 250.

### 10.6 What a failure means

A snapshot before the fifth event: the interval check is wrong (`version % every`). A wallet that differs after the deletion: a snapshot was a hidden source of truth (for example a tail that skips events). Reconcile consistent with a corrupted snapshot: the snapshot is compared at the wrong version or not at all. No snapshot at version 10: the command handler does not call `maybeSnapshot` after a successful append.

### 10.7 Property proven, fix, rollback

Property: a snapshot equals the replay at its own version, or it is a defect that reconcile reports ([ADR-009](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md)). Fix: snapshot only at `version % every == 0` after a successful append, load snapshot plus tail with a fallback to a full replay, compare the snapshot balance with the replay at the snapshot's version in reconcile, never fail a command on a snapshot error. Rollback: none (the lab reset removes snapshots).

### 10.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 11. S08-09 Schema evolution without losing history

### 11.1 Purpose and business impact

Events are immutable, but their shape changes over time. Schema v1 stored `PointsEarned {"points":N}` and `PointsRedeemed {"amount":N}`; schema v2 (current) stores `{"points":N,"reason":"..."}` for both. The app never rewrites old rows: it UPCASTS on read (v1 to v2: `reason` `LEGACY`, and for `PointsRedeemed` the field `amount` becomes `points`). The scenario writes two current events, then two legacy events through `POST /lab/append-legacy` (a lab-only way to produce rows an old version of the app would have written), and shows that the raw rows keep `schemaVersion` 1 and the old field names in `/lab/events`, while the wallet, the history (`reason` `LEGACY`), the time-travel read and a REBUILT projection all include the legacy events, and the stored rows are unchanged by the rebuild. The invariants hold for history written through the lab too (a legacy redeem above the balance is 422). Only one upcast step exists and is tested; a chain of several steps, a breaking change that needs a new event type and a downcast are not built (17 section 8 item 11). The `commandId` of a legacy append is `legacy-` plus the head position plus one, which in jdbc mode may differ from the real position after a gap (17 section 8 item 24).

### 11.2 How to run

```bash
# working directory: week-08
bash scripts/run-scenario.sh S08-09
```

Needs: the event-sourced jar only, Java 21, `curl`, port 20801 free. Exit 2 otherwise.

### 11.3 Steps

`start_app eventsourced`; `lab_reset`; `earn c-0001 100`; `redeem c-0002 30`; `POST /lab/append-legacy?member=M1&type=PointsEarned&amount=50`; `...&type=PointsRedeemed&amount=25`; refused legacy appends (amount 5000, amount 0, type `Bogus`); `GET /wallet`; `GET /lab/events?member=M1`; `await_projection M1 4`; `GET /history`; `GET /wallet?asOfVersion=3`; `POST /lab/projection/rebuild`; `GET /history`; `GET /wallet`; `GET /lab/events?member=M1`; `GET /lab/reconcile`.

### 11.4 Fixed assertions (30)

Current events (1): the two commands answer 201,201 (1). Legacy earn (4): `append-legacy` answers 201 (1) with `eventId` `EV-000003` (1), version 3 (1) and `schemaVersion` 1 (1). Legacy redeem (3): 201 (1), version 4 (1), `schemaVersion` 1 (1). Refused legacy appends (4): amount 5000 (more than the balance 95 at that moment) answers 422 (1) with error `insufficient_points` (1); amount 0 answers 422 `invalid_points` (1); type `Bogus` answers 400 (1). Wallet (2): balance 95 (1) and version 4 (1). Raw events (5): 4 events are stored (1) (the refusals appended nothing); `schemaVersion` values 2,2,1,1 (1); the raw earned payload is `{"points":50}` (1); the raw redeemed payload is `{"amount":25}` (1); no stored payload was renamed to `{"points":25` (1). Read model (4): the read model catches up to version 4 (1); history `reason` values `UNSPECIFIED,UNSPECIFIED,LEGACY,LEGACY` (1); history points 100,30,50,25 (1); history `balanceAfter` 100,70,120,95 (1). Time travel (1): `wallet?asOfVersion=3` balance 120 (1). Rebuild (6): rebuild answers `replayed` 4 (1) and `members` 1 (1); the history body after the rebuild equals the one before (1); the wallet body equals the one before (1); the `/lab/events` body after the rebuild equals the one before (1); reconcile says `consistent` (1).

### 11.5 PREDICTED outcome

The raw rows show `schemaVersion` 1 with `points` or `amount`, the read side shows `reason` `LEGACY` and points 50 and 25 (the rename), the balance is 95 at version 4 and 120 at version 3, and a rebuild changes neither the rows nor the read side.

### 11.6 What a failure means

A history without the legacy rows or a balance of 70: the upcaster dropped or mis-read v1 events (the field rename of `PointsRedeemed` is the usual culprit). `schemaVersion` 2 in `/lab/events` after `append-legacy`: the legacy path wrote the current schema. A changed `/lab/events` body after the rebuild: the rebuild rewrote stored rows. An unknown-event error in `.run/eventsourced.log`: an unrecognised type or version reached the serde.

### 11.7 Property proven, fix, rollback

Property: schema evolution by upcasting on read keeps history immutable and complete ([ADR-010](adr/ADR-010-event-schema-evolution-with-upcasters.md)). Fix: keep the upcast chain in one place (`EventSerde.toDomain`), apply it on every read path (command handling, wallet, projector, rebuild), never write back, reject unknown types or versions loudly. Rollback: none (lab reset).

### 11.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 12. S08-10 PostgreSQL parity and durability

### 12.1 Purpose and business impact

The event store is a port with two adapters. With `--storage jdbc` the events, the read model and the projector checkpoint live in PostgreSQL 16. This scenario proves four things from the outside: (1) parity: the story of `M1` (earn 100, redeem 30) gives the same bodies, ids and balances as in memory; (2) durability: after a stop and a start of the application the wallet, the events (`EV-000001`, `EV-000002`), the read model and the checkpoint are intact, nothing is projected a second time (the in-memory counters of the new process show `applied` 0 and `duplicatesIgnored` 0) and the history has no duplicate row; (3) the unique constraints `(member_id, version)` and `(member_id, command_id)`, together with the serialised append (`pg_advisory_xact_lock(8008)`), answer concurrent commands without a duplicate version or a duplicate command: four parallel copies of one command give exactly one 201 and three 200 replays, eight parallel redeems never overdraw and leave contiguous versions; (4) `POST /lab/reset` empties the tables and restarts the position at 1. UNVERIFIED until run on a machine with the database (C-03, C-14, C-15; 17 section 8 items 9 and 22). The one advisory lock makes appends one-writer-at-a-time across all members: correct, simple, a throughput ceiling (17 section 8 item 3).

### 12.2 How to run

```bash
# working directory: week-08
bash scripts/build.sh eventsourced
bash scripts/db-up.sh                      # generates .run/db-password (mode 600), starts the container; verify on the Mac (Docker)
bash scripts/run-scenario.sh S08-10
bash scripts/db-down.sh                    # when finished (add --volumes only to delete the data)
```

Needs: the event-sourced jar, Java 21, `curl`, the database up (127.0.0.1:20805 accepting connections AND the file `.run/db-password` present) or the scenario exits 2 with `precondition failed: the database is not available ... Start it with: bash scripts/db-up.sh` (this is `require_db`), port 20801 free. The scenario starts the app with `start_app eventsourced --storage jdbc`, restarts it once and stops it in its trap; it never touches the container. The password is read by `scripts/start.sh` from `.run/db-password` and reaches the JVM only through the environment variable `CL_DB_PASSWORD`; the scenario never reads, prints or passes it. Do not paste `.run/eventsourced.log` anywhere without checking it for secrets.

### 12.3 Steps

`start_app eventsourced --storage jdbc`; `lab_reset`; `GET /lab/info`; `earn c-0001 100`; `redeem c-0002 30`; `await_projection M1 2`; `GET /wallet`, `/balance`, `/history`; `POST /lab/projection/step`; `GET /lab/projection/status`; stop and `start_app eventsourced --storage jdbc` WITHOUT a reset; `GET /lab/info`; `GET /wallet`; `GET /lab/events?member=M1`; `GET /lab/projection/status`; `GET /balance`; `GET /history`; `earn c-0003 20`; `await_projection M1 3`; four parallel earns with the same `commandId` `c-0009`; eight parallel redeems `r-001` to `r-008` of 30; `lab_reset`; `GET /lab/events`; `GET /api/v1/members`; `GET /lab/projection/status`; `GET /balance` of `M1`; `earn c-0001 100` once more.

### 12.4 Fixed assertions (51)

Parity (14): `/lab/info` `storage` jdbc (1); the earn answers 201 (1) with the exact body of `EV-000001` (1); the redeem answers 201 (1) with the body of `EV-000002`, version 2, 30, balance 70 (1); the read model catches up (1); `/wallet` balance 70 (1) and version 2 (1); `/balance` balance 70 (1), `asOfVersion` 2 (1), `stale` false (1); history `balanceAfter` 100,70 (1); a step after the catch-up applies 0 (1) and the status `checkpoint` is 2 (1). Durability after the restart (14): `/lab/info` `storage` jdbc (1); `/wallet` balance 70 (1) and version 2 (1); 2 events (1) with the ids `EV-000001,EV-000002` (1); status `checkpoint` 2 (1), `headPosition` 2 (1), `lagEvents` 0 (1), `applied` 0 (1) and `duplicatesIgnored` 0 (1); `/balance` balance 70 (1), `asOfVersion` 2 (1), `stale` false (1); history `balanceAfter` 100,70 (1) (no duplicate row). Continue after the restart (6): the earn `c-0003` answers 201 (1) with `eventId` `EV-000003` (1); the read model catches up to version 3 (1); `/balance` balance 90 (1); history `balanceAfter` 100,70,90 (1); the stored versions are 1,2,3 (1). Same command in parallel (4): exactly one 201 (1) and exactly three 200 (1) among four copies of `c-0009`, no 5xx (1), exactly one stored event carries `c-0009` (1); the balance is then 95 and the stream is at version 4. Parallel redeems (6): 8 redeems of 30 from balance 95: at least 1 (1) and at most 3 (1) answer 201; every answer is 201, 422 `insufficient_points` or 409 `version_conflict` (1); no 5xx (1); the wallet balance equals 95 - 30 x successes (1); the stored versions are exactly 1..(4 + successes) (1). Reset (7): `/lab/events` is empty (1); `/api/v1/members` is `{"members":[]}` (1); status `checkpoint` 0 (1) and `headPosition` 0 (1); `/balance` of `M1` answers 404 (1) with error `member_not_found` (1); a new earn is `EV-000001` again, the position restarted (1). Sum: 14 + 14 + 6 + 4 + 6 + 7 = 51.

### 12.5 PREDICTED outcome

Identical bodies to the memory run; after the restart the same wallet, events and checkpoint with no re-projection; exactly one winner among the identical commands, between 1 and 3 winners among the redeems, contiguous versions; the reset leaves empty tables and the position counter at 1. Positions of the jdbc store may have gaps after a rolled-back transaction (harmless to the projector, visible in event ids; 17 section 8 item 3), so the exact `EV-000003` assertion assumes no rollback happened in this run.

### 12.6 What a failure means

A start failure with a database message in `.run/eventsourced.log`: the schema script or the credentials failed (check the log for secrets before sharing it). `applied` above 0 after the restart: the checkpoint was not persisted or was reset at startup. Two 201 for one `commandId`: the `(member_id, command_id)` constraint or its translation to `Duplicate` is missing. A 5xx in a burst: a unique violation was not translated (or was translated inside the aborted transaction). Non-contiguous VERSIONS: appends were not serialised or a rollback left a gap in the version (gaps in the POSITION are harmless).

### 12.7 Property proven, fix, rollback

Property: the unique constraints are the authoritative guard and the same story, the same bodies and the same invariants hold on PostgreSQL ([ADR-011](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [ADR-012](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md)). Fix: keep the constraints as the last line of defence, take `pg_advisory_xact_lock` first in the append transaction, translate the unique violation AFTER the transaction has ended and decide `Duplicate` or `Conflict` with a fresh read, persist the checkpoint in the same store as the read model. Rollback: none (the lab reset empties the tables; the database container stays up until `bash scripts/db-down.sh`).

### 12.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 13. S08-11 The comparison table, with numbers read from both apps

### 13.1 Purpose and business impact

The week's argument as a table the reader can check. The same five questions are put to the CRUD baseline and to the event-sourced app and the answers are read from the running apps, not from the documents: (1) can it answer the balance as of version 1 (time travel); (2) does it detect a duplicate command; (3) does it detect a stale writer; (4) can it prove that history equals balance, and can it repair a difference (reconcile and rebuild against consistency and nothing); (5) how many lines of main source each app needs (`wc -l` of `src/main/**/*.java`). The line counts are a PREDICTED direction only: the event-sourced app is expected to need more code than the baseline for the same HTTP contract (more ports, an upcaster, a projector, a snapshot policy, a reconciler, two storage adapters); no performance claim is made (the event-sourced app does more work per command: an append plus an asynchronous projection). Event sourcing is not free, and for a domain this small the baseline is simpler (17 section 8 item 1, [ADR-016](adr/ADR-016-when-not-to-use-event-sourcing.md)). The criterion that would change the verdict is stated in the ADR: a requirement for history, audit, replay or time travel that the baseline cannot meet.

### 13.2 How to run

```bash
# working directory: week-08
bash scripts/run-scenario.sh S08-11
```

Needs: both jars, `find` and `wc` on the PATH, the folders `apps/eventsourced/src/main` and `apps/crud/src/main`, Java 21, `curl`. Exit 2 when any of them is missing (the `need_src` check names the missing folder).

### 13.3 Steps

Per app (event-sourced, then baseline): `lab_reset`; `GET /lab/info`; `earn M1 c-0001 100`; `redeem M1 c-0002 30`; `await_projection M1 2`; `GET /wallet?asOfVersion=1`; `earn M1 c-0001 100` again; `GET /wallet`; `earn M1 c-0003 10` with `expectedVersion` 0. Event-sourced: `POST /lab/projection/corrupt?member=M1&balance=999`; `GET /lab/reconcile`; `POST /lab/projection/rebuild`; `GET /lab/reconcile`. Baseline: `POST /lab/edit-transaction?member=M1&version=1&points=500`; `GET /lab/consistency`; `POST /lab/projection/rebuild` (404). Then `find apps/NAME/src/main -type f -name '*.java' -exec cat {} + | wc -l` for both apps, and the comparison table is printed.

### 13.4 Fixed assertions (23 = 2 x 10 + 3)

Per app (10): `/lab/info` names the application (1); the read model catches up to version 2 (1); time travel to version 1: event-sourced 200 (1) with balance 100 (1), baseline 501 (1) with error `not_supported` (1); the same earn again: event-sourced answers 200 (a replay) (1) and the wallet balance stays 70 (1), baseline answers 201 (1) and the balance becomes 170 (1); an earn with `expectedVersion` 0 on a stream that is further along: event-sourced 409 (1) `version_conflict` (1), baseline 201 (1) and its transaction number is 4 (1); drift: event-sourced, after a corrupted read model reconcile says `consistent` false (1) and after a rebuild `consistent` true (1); baseline, after an edited history row consistency says `consistent` false (1) and `POST /lab/projection/rebuild` answers 404 (1) (nothing repairs it). Code size (3): lines of main Java source of the event-sourced app at least 1 (1); of the baseline at least 1 (1); the event-sourced app has at least as many lines as the baseline (1) (the predicted direction).

### 13.5 PREDICTED outcome

The table reads: time travel yes / no (501); duplicate command detected yes / no (earned twice); stale writer detected yes / no (accepted); drift detected and repaired by a rebuild yes / detected only, not repairable; main code lines larger for the event-sourced app. Illustrative reading of the file counts at generation time (files and lines of `src/main/java`, counted by `find` and `wc -l`, not a measurement of the scenario): about 64 files and 5674 lines for the event-sourced app against 14 files and 1777 lines for the baseline; the scenario's own number can differ by a few lines of comments if the sources change.

### 13.6 What a failure means

A baseline 200 on the repeated earn: the baseline was "improved" (the flaw is pinned by `CrudFlawTest`). An event-sourced 201 on the repeated earn: idempotency is missing. A line count of 0: the source folder is empty or the `find` ran from the wrong directory. Fewer lines in the event-sourced app than in the baseline would not be a defect but would make the predicted direction wrong; the assertion would fail and the finding is the lesson.

### 13.7 Property proven, fix, rollback

Property: what event sourcing buys over a CRUD ledger in answers (history, replay, idempotency, detection and repair) and what it costs in code, read from running code. Fix: none needed when the table matches; a mismatch means one app drifted from the pinned contract (brief sections 3 and 5). Rollback: none (lab reset).

### 13.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

The comparison table printed by the scenario (BLANK until run; the cells come from the apps):

| Question | CRUD baseline | Event-sourced |
|---|---|---|
| balance as of version 1 | | |
| duplicate command detected | | |
| stale writer detected | | |
| history equals balance, repairable | | |
| main Java lines (`wc -l`) | | |

## 14. S08-12 Startup safety and the lab guard

### 14.1 Purpose and business impact

A ledger that starts with a typo in its storage mode, a snapshot interval of ten million, a bind to every network interface or a database URL that points to a stranger's machine fails later and in a confusing place, or worse starts and leaks. Failing fast at startup with a message that names the PROPERTY (never its value, which may be a secret or a hostile string) is cheaper. Three layers are checked from the outside: (1) `scripts/start.sh` refuses a bad option value before it builds, stops or starts anything; (2) the application itself (`StartupChecks`, a `BeanFactoryPostProcessor` that runs before any other bean exists) refuses bad properties when its jar is started directly (`start.sh` always passes a loopback address, so those cases run `java -jar` with a bounded wait of 60 s each, the ambient environment scrubbed, port 0): the exit status is non-zero, the output names the property, does not echo the value and contains no database password; (3) the lab endpoints answer 404 `not_found` unless explicitly enabled (the flag is checked BEFORE the guard), and when enabled the guard answers 403 `forbidden_host` for a wrong Host and 400 `lab_header_required` for a POST without the custom header; no CORS header is ever sent; no password appears in the process list or in the application log. The database password used by three cases is a dummy generated at run time (never a literal, never on a command line); no real database or password is needed or read for a check, only compared against. The Boot 3 DataSource exclusion names are inert under Boot 4 (17 section 8 item 27) and the lab flag has a string-versus-Boolean quirk (17 section 8 item 26): neither is asserted here.

### 14.2 How to run

```bash
# working directory: week-08
bash scripts/run-scenario.sh S08-12
```

Needs: both jars, Java 21, `curl`, ports 20801 and 20802 free, NO database. The scenario starts apps through `scripts/start.sh` (also WITHOUT `--lab`) and refusal JVMs directly with `java -jar apps/eventsourced/target/coinledger-eventsourced.jar --server.port=0 ...` with the exported environment removed, and stops everything in its trap (the trap also kills a refusal JVM that is still alive). Exit 2 for a missing tool or jar or Java not 21.

### 14.3 Steps

1. `bash scripts/start.sh` with a bad `--storage`, `--projection`, `--snapshot-every` (not a number, then 1001) for the event-sourced app, and with `crud` plus `--storage jdbc` and `--projection manual`; then check that neither app answers health.
2. Ten refusal JVMs (the table below).
3. Lab off: `bash scripts/start.sh --app eventsourced` (no `--lab`): health 200, `GET /lab/info`, `POST /lab/reset` with and without the header, `GET /lab/info` with Host `evil.example:20801`; stop; the same two requests on `crud`.
4. Lab on: `start_app eventsourced`; refused guard requests, one accepted request, an `OPTIONS` preflight to `/lab/reset`, the `ps` line of the JVM, the application log.

| Case | Property or variable that must be named | Value that must NOT appear |
|---|---|---|
| 01 | `coinledger.storage` | `bogus-store` |
| 02 | `coinledger.projection.mode` | `bogus-mode` |
| 03 | `coinledger.snapshot.every` (not a number) | `notanumber-snap` |
| 04 | `coinledger.projection.poll-ms` (31415926, out of range) | `31415926` |
| 05 | `coinledger.projection.batch` (not a number) | `notanumber-batch` |
| 06 | `server.address` (203.0.113.9, not loopback) | `203.0.113.9` |
| 07 | `CL_DB_PASSWORD` (jdbc without the variable) | the default URL `jdbc:postgresql://127.0.0.1:20805` |
| 08 | `coinledger.db.url` (URL on 203.0.113.9, dummy password set) | `203.0.113.9` |
| 09 | `coinledger.db.url` (`jdbc:mysql://127.0.0.1:3306/coinledger`) | `jdbc:mysql` |
| 10 | `coinledger.db.url` (user info `uinfo-marker@`) | `uinfo-marker` |

### 14.4 Fixed assertions (72 = 13 + 40 + 8 + 11)

`start.sh` (13): event-sourced with `--storage nosuch-storage` exits with a failure status (1) and its message names `--storage` (1); `--projection nosuch-mode` exits non-zero (1) and names `--projection` (1); `--snapshot-every abc-x` exits non-zero (1) and names `--snapshot-every` (1); `--snapshot-every 1001` exits non-zero (1) and names `--snapshot-every` (1); `crud` with `--storage jdbc` exits non-zero (1) and names `--storage` (1); `crud` with `--projection manual` exits non-zero (1); nothing was started: neither event-sourced (1) nor `crud` (1) answers health. JVM refusals (10 cases x 4 = 40): per case the JVM exits on its own with a failure status within the bound (1) (a start that succeeds or hangs is a failure); the output names the property or variable (1); the output does not echo the configured value (1); no generated or dummy database password appears in the output (1, compared with `grep -f` against a file, so no password is on a command line). Lab off (8): event-sourced without `--lab`: `/actuator/health` answers 200 (1); `GET /lab/info` answers 404 (1) with error `not_found` (1); `POST /lab/reset` with the header answers 404 (1); without the header 404 (1); `GET /lab/info` with Host `evil.example:20801` still 404 (1) (the flag is checked before the guard); `crud` without `--lab`: `GET /lab/info` 404 (1) and `POST /lab/reset` 404 (1). Lab on (11): event-sourced with `--lab`: Host `evil.example` answers 403 (1) `forbidden_host` (1); `POST /lab/reset` without the header answers 400 (1) `lab_header_required` (1); with `X-CoinLedger-Lab: 0` answers 400 (1) `lab_header_required` (1); `/lab/info` through Host `localhost:20801` answers 200 (1); an `OPTIONS` preflight to `/lab/reset` carries no `Access-Control-Allow-*` header (1); the process list line of the JVM contains no `PASSWORD` (1); the application log contains no password assignment (1) and none of the generated database password if one exists (1).

### 14.5 PREDICTED outcome

Every refusal exits non-zero within seconds with a message that names the property and does not repeat the value; with the lab off every `/lab/**` call answers 404 while health works; with the lab on the guard answers 403 and 400 to the unsafe requests; no password shows up anywhere. UNVERIFIED (C-17): the text of a Spring Boot 4 startup failure and whether a `BeanFactoryPostProcessor` refusal surfaces the property name in the printed output on this stack.

### 14.6 What a failure means

A hung case (bounded 60 s, then killed): the application started although it must not (`StartupChecks` missing, too late, or the property is not checked). Output without the property name: a bare stack trace instead of a clear message. A value in the output: the message concatenated it, or a binding error of the properties record came before `StartupChecks`. 200 for the hostile Host with the lab on: the guard reads the wrong header. 403 instead of 404 for the hostile Host with the lab off: the guard runs before the flag check.

### 14.7 Property proven, fix, rollback

Property: unsafe configuration is refused before any bean exists, with a message that names the property and never a value; the lab is off by default and guarded when on ([ADR-014](adr/ADR-014-lab-guard-host-header-and-custom-header.md)); no secret leaks to the process list or the log ([12-SECURITY.md](12-SECURITY.md)). Fix: validate every property in `StartupChecks` with a message that names it, never print a value, run it as a `BeanFactoryPostProcessor`, gate the lab controllers on the flag BEFORE the guard, run the guard (Host, then header) before any lab logic. Rollback: nothing is changed; the trap stops the lab apps.

### 14.8 Results (blank)

| Run date | passed / total assertions | failed | REPORT ONLY duration | notes |
|---|---|---|---|---|
| | | | | |

## 15. What the scenarios do not prove

- They run on one machine against loopback; they say nothing about a network, a cluster or a managed database. The PostgreSQL in S08-10 is a local container (SIMULATED production).
- They do not measure speed. No throughput, latency or memory number is produced or compared (brief section 10). The only bounded waits (`await_projection` about 5 s, the 60-second refusal bound) measure patience, not performance.
- They do not prove regulatory outcomes. Events are immutable and never deleted, which makes an audit trail possible, but a right-to-erasure request cannot be met by deleting rows and crypto-shredding or a redaction event is not built (17 section 8 item 6). No authentication exists on any endpoint (17 section 8 item 5).
- They do not exercise a push-based projector, a transactional outbox or a broker; those are Weeks 10 and 11 (17 section 8 item 4). They do not exercise a poison event either: when a delivery throws, the checkpoint stays at the delivered prefix, the worker swallows the exception and everything behind that event waits, with no skip, dead letter or alarm except `lagEvents` growing (17 section 8 items 20 and 28). Week 07 is the in-process bus and the idempotent consumers this week builds on.
- Reconcile is O(total events) per call; the dedupe key is kept for ever; the lab reset may race a concurrent command; none of these is stress-tested here (17 section 8 items 13, 14, 21).
- Every scenario except S08-10 runs on the in-memory store; only S08-10 touches PostgreSQL, and the PostgreSQL behaviour (unique violations as `Conflict` and `Duplicate`, the advisory lock, the position sequence and its gaps) stays UNVERIFIED until it has run (17 section 8 items 9 and 22).

## 16. Where the scenarios meet the tests

Every scenario has an automated counterpart that runs without a deployed app: the shared contract suites ([10-TESTING.md](10-TESTING.md), run by `EventSourcedContractTest` and `CrudContractTest`), the behaviour classes (`EventSourcedBehaviourTest`, `EventSourcedJdbcBehaviourTest`, `EventSourcedLabOffTest`, `CrudFlawTest`, `CrudLabOffTest`) and the plain tests of each class. The scenarios add what a test inside the JVM cannot: a real `java -jar` start with a real environment, real process stop and restart (S08-10), refusal exit codes (S08-12) and the side-by-side reading of two running apps (S08-01, S08-02, S08-11). When a scenario and a test disagree, the scenario is evidence about the packaged jar and the test is evidence about the code; record both in [17-VERIFICATION.md](17-VERIFICATION.md) section 6 and look at the difference first.
