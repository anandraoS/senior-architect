# Week 08 CoinLedger Event-Sourced Wallet Lab: Verification, Checks and Known Defects

> **STATUS BANNER: GENERATED / NOT EXECUTED.**
> Nothing in Week 08 has been compiled, started, tested or run: not by the generator, not by the independent static reviewers, not by the authors of the documents. The code was written and reviewed by reading only. Every outcome below is a PREDICTION. Every table that would hold a measurement is BLANK and stays blank until the owner fills it from a real run on the Mac. Commands that depend on macOS, Maven resolution, build-helper-maven-plugin 3.6.0, the PostgreSQL JDBC driver, Docker or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac". No claim of success is made anywhere in this folder. All twenty checks C-01 .. C-20 are NOT RUN.
>
> Markers: `week-08/.executed` does NOT exist (it belongs to the owner, see section 7). `week-08/.static-review` is not created by this document (see section 7).

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the 12 scenarios, 688 fixed assertions), [10-TESTING.md](10-TESTING.md) (the 362 own declared tests, the two shared contract suites and the 30 PostgreSQL-gated tests), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [08-RUNBOOK.md](08-RUNBOOK.md), [12-SECURITY.md](12-SECURITY.md), [../../00-foundation/AGENTS.md](../../00-foundation/AGENTS.md), [../../00-foundation/GENERATION_MANIFEST.md](../../00-foundation/GENERATION_MANIFEST.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).

Labels used in this document: PREDICTED (what the author expects, UNVERIFIED), ESTIMATE (a rough size), ILLUSTRATIVE (an example, not a measurement), ASSUMPTION (a premise), UNVERIFIED (not checked by running). "Result" lines and "Actual" columns are blank on purpose.

## Contents

1. What was generated
2. How the review was done
3. Execution order on the Mac
4. Checks C-01 to C-20
5. PREDICTED results (blank for actual)
6. Evidence log template
7. Sign-off rules and markers
8. Known defects and limitations (41 items, all OPEN), observations that are not numbered defects, and the recount of every number

## 1. What was generated

CoinLedger is a small loyalty-points wallet built TWICE from one HTTP contract, to compare an EVENT-SOURCED ledger (immutable events with a per-member aggregate version, optimistic concurrency, idempotent commands, a CQRS read model fed by a pull-based projector, snapshots, schema evolution by upcasting on read, time travel) with a deliberately FLAWED CRUD BASELINE (a mutable balance, no idempotency, no version check, editable history). Stack: Java 21, Spring Boot 4.0.0 pinned (UNVERIFIED, check C-01), Spring MVC (`spring-boot-starter-webmvc`), `spring-boot-starter-actuator`, `spring-boot-starter-jdbc` (event-sourced app), `spring-boot-starter-test`, Jackson 3 (`tools.jackson.*`), the PostgreSQL JDBC driver and HikariCP as managed by Boot (UNVERIFIED, check C-03), `build-helper-maven-plugin` 3.6.0 (adds the shared `contract/` folder as a test root, UNVERIFIED, check C-02), two independent Maven builds (no shared parent), no Mockito, no ArchUnit, no JPA, no Spring Data, no Testcontainers. Ports, all `127.0.0.1`: 20801 event-sourced app, 20802 CRUD baseline, 20805 PostgreSQL 16 (Compose project `coinledger-w08`, container `coinledger-w08-db`, database `coinledger`, roles `coinledger_admin` (image and init script only) and `coinledger_app`, one schema `coinledger`). The database is used only by the event-sourced app in storage mode `jdbc` (property `coinledger.storage`, default `memory`); the baseline is memory only. The two database passwords are generated per lab by `scripts/db-up.sh` into `.run/db-admin-password` and `.run/db-password` (directory mode 700, files mode 600) and handed over only as the environment variables `CL_DB_ADMIN_PASSWORD` and `CL_DB_PASSWORD` for the single command that needs them; no password value appears anywhere in this folder.

The lab exists to show what an event store buys (a complete history, replay, time travel, idempotent and version-checked commands, a read model that can be rebuilt) and what it costs (a projector, staleness, upcasters, a second model to keep consistent). It does not claim that event sourcing is better, faster or simpler than the baseline: it states a PREDICTED direction, the criterion and when the prediction would be wrong, and the event-sourced app does MORE work per command (an append plus an asynchronous projection), so no throughput or latency advantage is claimed or expected (brief section 10; measurement tables are BLANK).

### 1.1 Inventory (sizes read by listing the folder and counting lines, not by building)

Counted with `find` and `wc -l` at the time of writing (ESTIMATE of the size; the files may change in later review rounds, and the line counts include comments and blank lines).

| Part | Files | Lines | Notes |
|---|---|---|---|
| `apps/eventsourced/src/main/java` | 64 | 5674 | packages `domain`, `application`, `application/port`, `adapter/memory`, `adapter/jdbc`, `web`, `config` |
| `apps/eventsourced/src/main/resources` | 2 | 95 | `application.properties` and the schema script |
| `apps/eventsourced/src/test/java` | 33 | 6385 | 24 test classes plus 9 helper classes (section 9 of [10-TESTING.md](10-TESTING.md)) |
| `apps/eventsourced/pom.xml` | 1 | 107 | |
| `apps/crud/src/main/java` | 14 | 1777 | the baseline: model, repository, service, web, config |
| `apps/crud/src/main/resources` | 1 | 20 | |
| `apps/crud/src/test/java` | 7 | 1012 | 6 test classes plus `CrudContractTest` |
| `apps/crud/pom.xml` | 1 | 97 | |
| `contract/src/test/java/com/senior/coinledger/contract` | 4 | 2230 | `LedgerContract`, `EventSourcingContract`, `ContractClient`, `Json` (compiled into both apps through build-helper) |
| `scripts` | 10 | 1799 | `lib.sh`, `build.sh`, `start.sh`, `stop.sh`, `health.sh`, `test.sh`, `reset.sh`, `db-up.sh`, `db-down.sh`, `run-scenario.sh` |
| `scenarios` | 12 | 2471 | `S08-01.sh` .. `S08-12.sh` |
| `db` | 1 | 49 | `init/10-roles-and-schemas.sh` |
| `compose.yaml`, `env.example` | 2 | 58 and 10 | PostgreSQL 16 only; `env.example` holds no secret |
| `GENERATION_BRIEF.md` | 1 | 249 | the design contract; section 11 is the source of section 8 below |

### 1.2 Documents

The 22 documents of `docs/` (01 .. 22, with 06a, 06b and 06c as listings generated later by a tool), `docs/adr/README.md` and the 16 files ADR-001 .. ADR-016 are written by different authors; this file, [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md) and [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md) are the verification set. Existence check (read-only, from `week-08`):

```bash
# prints nothing when all 22 numbered documents exist (06a, 06b and 06c are generated later by a tool)
for f in 01-REQUIREMENTS 02-SETUP 03-ARCHITECTURE 04-CONCEPTS 05-NOTES 06-CODE-WALKTHROUGH 07-CONFIGURATION 08-RUNBOOK 09-SCENARIOS 10-TESTING 11-PERFORMANCE 12-SECURITY 13-QUESTIONS 14-CLOUD-MAPPING 15-LEADERSHIP 16-DAILY-LESSONS 17-VERIFICATION 18-TECHNOLOGY-COMPARISONS 19-CAPACITY-PLANNING 20-INCIDENTS-AND-RCA 21-MIGRATION-AND-EVOLUTION 22-DECISION-DEFENSE; do
  [ -f "docs/$f.md" ] || echo "missing docs/$f.md"
done
ls docs/adr | wc -l     # PREDICTED 17: README.md plus ADR-001 .. ADR-016
```

The ADR topics (brief section 9): 001 baseline versus event-sourced, 002 events as the source of truth and the aggregate version, 003 optimistic concurrency and bounded retry, 004 idempotent commands, 005 CQRS and the staleness contract, 006 pull-based projector with checkpoint, 007 duplicate and out-of-order events, 008 rebuild and reconciliation, 009 snapshots as an optimisation, 010 schema evolution with upcasters, 011 store ports and the two adapters, 012 PostgreSQL constraints and serialised appends, 013 time travel by `asOfVersion`, 014 the lab guard, 015 testing event-sourced code, 016 when not to use event sourcing.

### 1.3 The 12 scenarios

Each scenario is a bash script `scenarios/S08-NN.sh` with a header that states the purpose, the preconditions, the assertion count, and the exit statuses (0 pass, 1 an assertion failed, 2 a precondition is missing: curl, the jars, the database, or a Java major version other than 21 through `require_java_major 21`). Details, assertions and PREDICTED outcomes are in [09-SCENARIOS.md](09-SCENARIOS.md).

| ID | Subject | Assertions (header, RECOUNTED) | Needs |
|---|---|---|---|
| S08-01 | the story on both apps: 70 after replay, time travel | 38 | java, curl, both jars |
| S08-02 | validation and error parity table, lab guard | 284 | both jars |
| S08-03 | duplicate command ignored (and the baseline earns twice) | 26 | both jars |
| S08-04 | stale version rejected, parallel redeems | 22 | both jars |
| S08-05 | delayed projection: stale then catches up | 43 | event-sourced jar |
| S08-06 | duplicate and out-of-order delivery at the projector | 31 | event-sourced jar |
| S08-07 | rebuild and reconciliation (baseline drift contrast) | 31 | both jars |
| S08-08 | snapshots are an optimisation | 37 | event-sourced jar |
| S08-09 | schema evolution without losing history | 30 | event-sourced jar |
| S08-10 | PostgreSQL parity and durability | 51 | event-sourced jar, PostgreSQL (exit 2 without it) |
| S08-11 | the comparison table | 23 | both jars |
| S08-12 | startup safety and the lab guard | 72 | java |
| total | | 688 | |

### 1.4 What generation did NOT do

- It did not compile anything, run any test, start any application, start the database or run any scenario. Not even `mvn -version` was run.
- It did not resolve Spring Boot 4.0.0 (only the neighbouring versions 4.0.3 and 4.1.0 could be inspected, 17 section 8 item 27), the PostgreSQL driver, build-helper-maven-plugin 3.6.0 or any other dependency.
- It did not execute any PostgreSQL statement: the schema script, the advisory lock, the unique-violation translation and the position sequence were only READ (17 section 8 items 9 and 22).
- It did not measure any time, size, throughput or latency, and did not create `.executed`.
- It did not test macOS behaviour (`ps -p`, `lsof`, `/dev/tcp`, bash 3.2, Apple silicon images).

## 2. How the review was done

What the author of this document knows, and no more: the code of Week 08 was generated from `GENERATION_BRIEF.md` and then reviewed STATICALLY (reading only) in one or more review rounds, after which some files differ from the first wording of the brief (the documents describe the FILES, and every difference found is reported to the coordinator). A reviewer added `require_java_major 21` to `scripts/lib.sh` and to every scenario, so a scenario started under another Java major version exits 2 with one explanatory line instead of failing later (the assertion counts are unchanged, 688). The list of known defects of section 8 grew from 27 to 41 items as review findings were appended (items 28 .. 41, numbers stable, new items only appended). The review reports themselves were not given to this author, so the summary of what each round fixed is not reproduced here (section 8.3 says what is known).

How the numbers of this folder were produced: by READING, not by running.

- Test counts: every `@Test` declaration was grepped per class and cross-read with the class text; no `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory`, `@Disabled` or `@Nested` exists, so one declaration is one execution (section 8.4).
- Scenario assertion counts: the number in each scenario header was compared with the arithmetic that the header spells out and with the assertion calls of the script (section 8.4).
- Facts about behaviour (status codes, order of checks, header names, port numbers) were taken from the code and compared with the HTTP contract of the brief; where the code and the brief differ, the code is described (the differences are in section 8.2).

Independence limits, stated plainly (ASSUMPTION): the generator, the reviewers and the documentation authors worked from the same brief, so a misreading of the brief that all of them share would not be caught. A review is evidence of internal consistency, not of correctness.

## 3. Execution order on the Mac

ASSUMPTION: a Mac with a JDK 21 as the `java` on the path (the scripts check the major version; they never read or change `JAVA_HOME`), Maven 3.9 or later, `curl`, `bash` (the stock 3.2 is the target), `lsof`, Docker with the `docker compose` v2 plugin (needed only for the database checks C-03, C-14 and C-15 and scenario S08-10), internet access for the first Maven run and the first image pull, and ports 20801, 20802 and 20805 free. No `sudo`. Do not run the scripts as another user. Work in a copy of the folder if you want the original to stay pristine. The scripts target macOS and are not expected to work in Windows Git Bash (17 section 8 item 16). The path of the whole project may contain a space: quote it. Everything below is "verify on the Mac".

Run the steps in order; stop at the first unexplained failure and record it in section 6 before continuing. Every command runs from `week-08` as `bash scripts/x.sh`.

| Step | Command | Verifies | Time ESTIMATE |
|---|---|---|---|
| 0 | `java -version`, `mvn -version`, `docker --version`, `docker compose version`, `bash --version`, `curl --version`, `lsof -v` | tool versions for the evidence header | seconds |
| 1 | the existence check of section 1.2 | the tree is complete | seconds |
| 2 | `bash scripts/build.sh all` | C-01 (dependencies resolve), compilation of the main code of the two apps; `build.sh` skips test compilation (17 section 8 item 16) | a few minutes the first time (downloads) |
| 3 | `bash scripts/test.sh all` (no database needed: the 30 gated tests skip) | C-02, C-05 (contract suites), C-16, C-17, C-18, C-19 and the surefire summary of section 5.2 | a few minutes |
| 4 | `bash scripts/start.sh --app eventsourced --lab`, `bash scripts/start.sh --app crud --lab`, then `bash scripts/health.sh all` and `bash scripts/stop.sh all` | C-04 | minutes |
| 5 | `bash scripts/db-up.sh`, then `bash scripts/test.sh eventsourced --with-db --tests '*AdapterTest,*JdbcBehaviourTest'` | C-03, C-14 and the gated part of C-19 | minutes the first time (image pull) |
| 6 | the scenarios in numeric order, each as `bash scripts/run-scenario.sh S08-NN`; each scenario starts and stops the apps it needs itself (S08-10 needs the database from step 5) | C-05 .. C-17, see [09-SCENARIOS.md](09-SCENARIOS.md) | minutes each |
| 7 | `bash scripts/run-scenario.sh all` | the summary line `passed=N failed=M skipped=K total=12 assertions=A assertion_failures=B` (PREDICTED with the database up: `passed=12 failed=0 skipped=0 total=12 assertions=688 assertion_failures=0`; without the database S08-10 exits 2 and counts as FAIL: `passed=11 failed=1`, 637 assertions run) | the sum of the above |
| 8 | repeat the timing- and concurrency-sensitive items three times: the parallel tests of C-05 and C-08, S08-04 (12 parallel redeems) and S08-05 (bounded waits for the projector) | stability of the concurrency and timeout assertions | minutes |
| 9 | `bash scripts/stop.sh all`, then `bash scripts/db-down.sh` (add `--volumes` only to delete the data) | clean end state | seconds |
| 10 | fill sections 5 and 6, then section 7 | the record | owner's time |

Rules while running:

- The two passwords are generated by `db-up.sh` into `.run/` (mode 600). Never paste them into a document, an issue, a shell history or an IDE run configuration, never put one on a command line, and never commit `.run/`. A log line that looks like a password is a finding (check C-17, S08-12).
- Scripts exit 2 for a missing precondition (a missing jar, the database, the wrong Java major); `run-scenario.sh all` counts that as FAIL (17 section 8 item 16).
- A timing or concurrency failure is only a finding if it repeats on an idle machine.
- If step 2 fails because Spring Boot 4.0.0 cannot be resolved, change the parent version in the two `pom.xml` files to a version that resolves and record it (17 section 8 items 7 and 27); that edit is the owner's decision and is not part of generation.
- The Spring tests use random ports and do not collide with 20801 or 20802; the database tests use the lab database on 20805 and EMPTY its tables (section 7.3 of [10-TESTING.md](10-TESTING.md)): do not run them while a jdbc-mode application serves a session you care about.

## 4. Checks C-01 to C-20

Each check has an ID that the rest of Week 08 uses (README, the other documents, `SCENARIO_COVERAGE.md`; defined in brief section 8). **Every check below is NOT RUN.** The "Result" column is BLANK: write PASS, FAIL or SKIPPED with the date and a pointer into the evidence log of section 6, only after running the check. "PREDICTED" is what the author expects if the code behaves as read, not an outcome. All commands run from `week-08` unless another directory is stated, and every one is "verify on the Mac".

### 4.1 The checks

| ID | Status | What is checked | How to verify | PREDICTED when it holds | Result |
|---|---|---|---|---|---|
| C-01 | NOT RUN | Spring Boot 4.0.0 and the starters `spring-boot-starter-webmvc`, `-actuator`, `-test` (both poms) and `-jdbc` (event-sourced pom) resolve | `bash scripts/build.sh all` (needs internet the first time). Look for "Could not find artifact" or "Non-resolvable parent POM" in the output | `apps/eventsourced/target/coinledger-eventsourced.jar` and `apps/crud/target/coinledger-crud.jar` exist; the script's last lines say `artefact ok` for both; exit status 0. If it fails, see 17 section 8 items 7 and 27 and section 3 step 2 | |
| C-02 | NOT RUN | `build-helper-maven-plugin` 3.6.0 resolves and adds the shared `contract/src/test/java` folder as a test source root of each app | `bash scripts/test.sh all --tests 'EventSourcedContractTest,CrudContractTest'`, then `ls apps/eventsourced/target/test-classes/com/senior/coinledger/contract` (the compiled suites, folder name as in the source tree) | `app=eventsourced tests_run=75 failures=0 errors=0 skipped=0` (43 `LedgerContract` + 32 `EventSourcingContract`), `app=crud tests_run=43 failures=0 errors=0 skipped=0`, `total tests_run=118`. A compile error such as "package com.senior.coinledger.contract does not exist" means the plugin did not add the root (17 section 8 item 8) | |
| C-03 | NOT RUN | the PostgreSQL JDBC driver and HikariCP resolve and connect to PostgreSQL 16 on the Mac (ARM64 image) | `bash scripts/db-up.sh` (Docker running), then `docker image inspect postgres:16 --format '{{.Architecture}}'`, then `bash scripts/test.sh eventsourced --with-db --tests '*AdapterTest,*JdbcBehaviourTest'` | the image architecture `arm64` on Apple silicon (ASSUMPTION); `app=eventsourced tests_run=30 failures=0 errors=0 skipped=0`. Skipped counts above 0 mean the gate did not open (`DbGate`: `CL_DB_PASSWORD` unset or nothing on 127.0.0.1:20805). Errors that mention the driver mean a dependency or a connection problem | |
| C-04 | NOT RUN | each app builds (`build.sh all`) and starts on its fixed port | `bash scripts/build.sh all`; then `bash scripts/start.sh --app eventsourced --lab`, `bash scripts/start.sh --app crud --lab`; then `bash scripts/health.sh all`; `bash scripts/stop.sh all` | two lines `app=eventsourced port=20801 status=UP storage=memory lab=true` and `app=crud port=20802 status=UP storage=memory lab=true`, exit status 0 (the exact `storage=` value for the baseline is read from `start.sh`, ASSUMPTION); `start.sh` waits at most 60 seconds | |
| C-05 | NOT RUN | the shared `LedgerContract` passes on both apps and `EventSourcingContract` on the event-sourced app | `bash scripts/test.sh eventsourced --tests EventSourcedContractTest` and `bash scripts/test.sh crud --tests CrudContractTest`; the story in S08-01 runs the same numbers over HTTP | `tests_run=75` and `tests_run=43`, 0 failures, 0 errors, 0 skipped. The two apps agree on every `LedgerContract` assertion (the contract allows the id pattern `^(EV\|TX)-[0-9]{6}$` and the application name through `expectedApplication()`) | |
| C-06 | NOT RUN | balance 70 after replay and the read model catches up: M1 earns 100 then redeems 30; `/wallet` 70 at version 2; `/balance` 70 with `asOfVersion` 2 and `stale` false after the bounded wait; time travel gives 100 at version 1 and 0 at version 0; the baseline answers 501 `not_supported` for time travel | `bash scripts/run-scenario.sh S08-01` (it starts and stops both apps itself); the contract suites check the same numbers (C-05) | `result=PASS`, 38 assertions, 0 failed | |
| C-07 | NOT RUN | a duplicate command is ignored (one event): 201 then 200 with `Idempotent-Replay: true` and the same body; the same `commandId` with other points is 409 `command_conflict`; the baseline earns twice (flaw pinned) | `bash scripts/run-scenario.sh S08-03`; the unit tests run under C-18 | 26 assertions (18 event-sourced + 8 baseline), 0 failed; one stored event, balance unchanged; baseline balance 200 | |
| C-08 | NOT RUN | a stale version is rejected and concurrent redeems keep the invariant: `expectedVersion` 5 on a stream at version 2 is 409 `version_conflict`; 12 parallel redeems of 30 from balance 100 give at most 3 successes, never a negative balance, contiguous versions 1..n, and the stored events replay to the reported balance | `bash scripts/run-scenario.sh S08-04`; repeat three times (section 3 step 8); the two parallel contract tests run under C-05 | 22 assertions (9 + 10 + 3), 0 failed, the same result on every repetition. The number of successes among the 12 may vary between runs within the stated bound; the invariants may not | |
| C-09 | NOT RUN | a delayed projection is visibly stale and then catches up: with the projector paused `/wallet` is already new while `/balance` is old with `stale` true and `lagEvents` above 0; after resume (or `step` in manual mode) it catches up within a bounded wait | `bash scripts/run-scenario.sh S08-05`; timing is the risk, run on an idle machine | 43 assertions (17 automatic + 26 manual-mode), 0 failed | |
| C-10 | NOT RUN | duplicate and out-of-order delivery at the projector: an event that arrives ahead of a gap is HELD, the gap fills and the held one drains, a repeated event is DUPLICATE_IGNORED; read model equals replay | `bash scripts/run-scenario.sh S08-06` | 31 assertions, 0 failed; counters `duplicatesIgnored` 1 and `outOfOrderHeld` 1 (the exact counter values are asserted by the script) | |
| C-11 | NOT RUN | rebuild and reconciliation: a corrupted read-model balance is reported not ok by `/lab/reconcile`, `projection/rebuild` replays everything, reconcile is consistent, history unchanged; on the baseline `/lab/consistency` reports the drift after `/lab/edit-transaction` and cannot say which side is right | `bash scripts/run-scenario.sh S08-07` | 31 assertions (21 event-sourced + 10 baseline), 0 failed | |
| C-12 | NOT RUN | snapshots are an optimisation only: with `--snapshot-every 5` the fifth event creates a snapshot at version 5; deleting all snapshots does not change `/wallet`; a corrupted snapshot is flagged by reconcile and healed by deleting it | `bash scripts/run-scenario.sh S08-08`; the unit tests `SnapshotServicePlainTest` run under C-18 | 37 assertions, 0 failed. Note the limits in 17 section 8 items 10, 19 and 32: a wrong snapshot can also affect command decisions until it is healed | |
| C-13 | NOT RUN | schema evolution keeps history (upcasting on read): legacy v1 events appended through the lab are stored unchanged (`schemaVersion` 1, field `amount`) while wallet, history (reason `LEGACY`) and a rebuilt read model include them | `bash scripts/run-scenario.sh S08-09`; `EventSerdePlainTest` runs under C-18 | 30 assertions, 0 failed; the stored rows are byte-for-byte unchanged by the rebuild (as asserted) | |
| C-14 | NOT RUN | PostgreSQL starts healthy, the init script creates the role and the schema, and the unique constraints exist | `bash scripts/db-up.sh` (waits at most 90 seconds for the health check, then proves that `coinledger_app` can log in and that the schema `coinledger` exists), then `bash scripts/test.sh eventsourced --with-db --tests JdbcSnapshotAndCheckpointAdapterTest` | the script ends without a `die` message; `tests_run=7 failures=0 errors=0 skipped=0` (the schema test creates five tables plus the sequence and checks the unique constraints). A stale volume initialised with older passwords is the known failure (remedy: `bash scripts/db-down.sh --volumes`, then `db-up.sh`) | |
| C-15 | NOT RUN | jdbc durability across a restart and the checkpoint; parity of the story on PostgreSQL; the unique constraints answer concurrent commands without a duplicate version; reset empties the tables | `bash scripts/run-scenario.sh S08-10` (needs the database from step 5; without it the script exits 2); `bash scripts/test.sh eventsourced --with-db` | S08-10: 51 assertions, 0 failed, no event projected twice after the restart, no duplicate in the history; the gated tests (C-03) 30 pass. Position gaps are allowed (17 section 8 item 3) | |
| C-16 | NOT RUN | the CRUD flaws are real and pinned: no idempotency, no version check, mutable history, no time travel (501), in-place balance with no lost update in memory | `bash scripts/test.sh crud --tests CrudFlawTest`; `bash scripts/run-scenario.sh S08-11` (comparison table) | `tests_run=10 failures=0 errors=0 skipped=0`; the tests pass BECAUSE they assert the bad behaviour. S08-11: 23 assertions, 0 failed. A FAIL of `CrudFlawTest` means a flaw was fixed, which would invalidate the comparison | |
| C-17 | NOT RUN | the lab guard and the loopback rules hold: flag first (404 `not_found`), Host (403 `forbidden_host`), POST header `X-CoinLedger-Lab: 1` (400 `lab_header_required`); each app binds `127.0.0.1` only; a bad `storage`, projection mode, snapshot interval, non-loopback `server.address` or database URL is refused naming the property and never the value; no password in the process list or the log | `bash scripts/run-scenario.sh S08-02` (guard cases) and `S08-12` (startup refusals, lab off); with the apps started as in section 3 step 4: `lsof -nP -iTCP:20801 -iTCP:20802 -sTCP:LISTEN` | every listening socket shows `127.0.0.1:<port>`, none shows `*:<port>`; S08-02 284 assertions and S08-12 72 assertions, 0 failed | |
| C-18 | NOT RUN | the plain tests run without Spring and without a database | `bash scripts/test.sh eventsourced --tests '*PlainTest'`, then `bash scripts/test.sh crud --tests '*PlainTest'`; no free port is needed | `tests_run=243` and `tests_run=34` (total 277) with 0 failures, 0 errors, 0 skipped; fast because no context starts (ESTIMATE: seconds, not measured). Includes `DependencyRulePlainTest` (15) | |
| C-19 | NOT RUN | the recounted test counts and the skipped counts match the documents | the recount commands of section 12 of [10-TESTING.md](10-TESTING.md); then `bash scripts/test.sh all` and `bash scripts/test.sh eventsourced --with-db` | without the database: `app=eventsourced tests_run=389 failures=0 errors=0 skipped=30`, `app=crud tests_run=91 ... skipped=0`, `total tests_run=480 ... skipped=30`; with it: `skipped=0`. UNVERIFIED: how Surefire counts a CLASS-level assumption abort (30 skipped tests or 4 skipped classes), see section 2 of [10-TESTING.md](10-TESTING.md); if it differs, correct the documents, not the expectation | |
| C-20 | NOT RUN | documentation spot check: the pattern-to-class tables name real classes | pick at least five rows from [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md) and [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md) and run `find apps -name 'ClassName.java'` for each; also open three links of this folder at random and one ADR | every named class and path exists; a name that does not exist is a documentation defect to record in section 6 | |

### 4.2 Commands that need more than one line

Check C-17, the listening sockets (macOS; `lsof` with the apps and, if wanted, the database up):

```bash
# working directory: week-08. Verify on the Mac.
bash scripts/start.sh --app eventsourced --lab
bash scripts/start.sh --app crud --lab
lsof -nP -iTCP:20801 -iTCP:20802 -iTCP:20805 -sTCP:LISTEN
# PREDICTED: the NAME column shows 127.0.0.1:20801 and 127.0.0.1:20802 (and, with the database up, the Docker proxy on 127.0.0.1:20805); nothing shows * or 0.0.0.0
bash scripts/stop.sh all
```

Check C-03 and C-14, database start, gated tests and stop (needs Docker; the password files are created by `db-up.sh` and are never printed):

```bash
# working directory: week-08. Verify on the Mac (Docker, PostgreSQL 16 image, JDBC driver).
bash scripts/db-up.sh
bash scripts/test.sh eventsourced --with-db --tests '*AdapterTest,*JdbcBehaviourTest'
bash scripts/run-scenario.sh S08-10
bash scripts/db-down.sh            # add --volumes only to delete the data and the generated passwords' volume
```

Check C-19, the numbers of one full pass (the database up):

```bash
# working directory: week-08. Verify on the Mac.
bash scripts/test.sh all --with-db           # PREDICTED: total tests_run=480 failures=0 errors=0 skipped=0
bash scripts/run-scenario.sh all             # PREDICTED: passed=12 failed=0 skipped=0 total=12 assertions=688 assertion_failures=0
```

Check C-20, the existence of named classes (read-only):

```bash
# working directory: week-08. Replace the names by the ones you picked from the tables.
for c in WalletCommandHandler ProjectionService ReconciliationService EventSerde JdbcEventStore InMemoryEventStore LabGuard; do
  find apps -name "$c.java" | head -1 | grep . > /dev/null || echo "no class named $c"
done
```

### 4.3 What a FAIL means

| Check | A FAIL most probably means | First thing to look at |
|---|---|---|
| C-01, C-02, C-03 | an environment or dependency problem (version 4.0.0 not resolvable, a plugin name or version, a driver), not a design problem | the Maven output; 17 section 8 items 7, 8 and 27; until these three pass, no other result of this week means anything |
| C-04 | a port is taken, the wrong Java major version, a startup refusal (a bad property is refused on purpose) | `.run/eventsourced.log`, `.run/crud.log`; the message names the property |
| C-05 | a behaviour of the contract differs between the apps, or Boot 4 / Jackson 3 reads or writes JSON differently from what was read (17 section 8 item 23) | the failing assertion text (the contract suites name the request) |
| C-06 .. C-13 | a mismatch between the PREDICTED order of checks, status or counter and the code | the scenario's result file under `.run/results/` and the matching section of [09-SCENARIOS.md](09-SCENARIOS.md) |
| C-08, C-09 | timing: a loaded machine, or a bounded wait that is too short | rerun on an idle machine three times; only a repeated failure is a finding |
| C-14, C-15 | the PostgreSQL behaviour that was only READ: sequence, unique-violation translation, advisory lock, restart (17 section 8 items 9, 22 and 36) | `docker logs coinledger-w08-db`, the surefire report of the failing gated test |
| C-16 | a baseline flaw was fixed or the baseline changed | `CrudFlawTest`; S08-11 |
| C-17 | the guard order, a bind address, or a leaked secret: the last is a SECURITY finding, stop and fix before anything else | the failing assertion, `.run/*.log` (never paste them anywhere) |
| C-18 | a plain test needs something it should not (a port, a context, the database) | the surefire report; the dependency rule test names the offending import and line |
| C-19 | a test was added or removed without updating the documents, or the Surefire counting assumption is wrong | the recount; section 8.4 |
| C-20 | a documentation defect | record it in section 6 |

## 5. PREDICTED results (blank for actual)

Everything in the PREDICTED columns is UNVERIFIED. The "Actual" columns are blank on purpose; do not copy a predicted value into one.

### 5.1 Scenarios

| Scenario | Assertions fixed in the header | PREDICTED exit | Linked checks | Actual |
|---|---|---|---|---|
| S08-01 | 38 | 0 | C-05, C-06 | |
| S08-02 | 284 | 0 | C-05, C-17 | |
| S08-03 | 26 | 0 | C-07 | |
| S08-04 | 22 | 0 | C-08 | |
| S08-05 | 43 | 0 | C-09 | |
| S08-06 | 31 | 0 | C-10 | |
| S08-07 | 31 | 0 | C-11 | |
| S08-08 | 37 | 0 | C-12 | |
| S08-09 | 30 | 0 | C-13 | |
| S08-10 | 51 | 0 with the database up; 2 without it | C-03, C-14, C-15 | |
| S08-11 | 23 | 0 | C-16 | |
| S08-12 | 72 | 0 | C-17 | |
| sum | 688 | `run-scenario.sh all` with the database up: `passed=12 failed=0 skipped=0 total=12 assertions=688 assertion_failures=0`. Without it: `passed=11 failed=1 skipped=0 total=12 assertions=637 assertion_failures=0` (S08-10 exits 2, which `all` counts as FAIL; the exact summary wording for that case is read from `run-scenario.sh`, UNVERIFIED) | | |

Scenarios run in numeric order, each starts and stops the apps it needs, and a scenario that finds a port already in use or the wrong Java major exits 2 with one line. Do not start the apps by hand before `run-scenario.sh` unless the scenario's header says so.

### 5.2 Test runs

| Command | PREDICTED summary | Linked checks | Actual |
|---|---|---|---|
| `bash scripts/test.sh eventsourced` (no database) | `app=eventsourced tests_run=389 failures=0 errors=0 skipped=30` (the skipped count depends on how Surefire reports a class-level assumption abort, UNVERIFIED) | C-05, C-18, C-19 | |
| `bash scripts/test.sh crud` | `app=crud tests_run=91 failures=0 errors=0 skipped=0` | C-05, C-16, C-18, C-19 | |
| `bash scripts/test.sh all` (no database) | `total tests_run=480 failures=0 errors=0 skipped=30` | C-19 | |
| `bash scripts/test.sh eventsourced --with-db` | `app=eventsourced tests_run=389 failures=0 errors=0 skipped=0` | C-03, C-14, C-15 | |
| `bash scripts/test.sh eventsourced --tests '*PlainTest'` | `tests_run=243` | C-18 | |
| `bash scripts/test.sh crud --tests '*PlainTest'` | `tests_run=34` | C-18 | |
| `bash scripts/test.sh all --tests 'EventSourcedContractTest,CrudContractTest'` | eventsourced 75, crud 43, total 118 | C-02, C-05 | |
| `bash scripts/test.sh eventsourced --tests '*AdapterTest,*JdbcBehaviourTest'` | `tests_run=30`, `skipped=30` without the database, `skipped=0` with `--with-db` | C-03, C-14 | |
| `bash scripts/test.sh crud --tests CrudFlawTest` | `tests_run=10` | C-16 | |

### 5.3 Comparison of the two apps (direction only, no performance claim)

The scenario S08-11 prints a comparison table from both running apps. The PREDICTED direction, with reasoning and the case where it would be wrong:

| Question | PREDICTED direction | Reasoning | Would be wrong when |
|---|---|---|---|
| Can the app answer the balance as of version 1? | event-sourced yes, baseline no (501 `not_supported`) | the baseline keeps only the current balance and an editable list of transactions | the baseline were given an append-only history, which is a different design |
| Does it detect a duplicate command? | event-sourced yes, baseline no (earns twice) | the event table has the dedupe key (member, `commandId`); the baseline has none | a client never retries (then the flaw is invisible, not absent) |
| Does it detect a stale writer? | event-sourced yes with `expectedVersion`, baseline no | the version check on append; the baseline ignores the field | a per-member lock plus no concurrent writers hides the flaw in a small lab (17 section 8 item 2) |
| Can it prove that history equals the balance? | event-sourced yes (reconcile by replay), baseline can only show a drift | the baseline has two stores that can disagree and nothing says which is right | the baseline's history table were also immutable |
| Main code size (lines, `wc -l` of the main sources) | the event-sourced app is larger: more files and more layers for the same two commands | ports, adapters, projector, snapshots, upcasters; at the time of writing 5674 lines in 64 files against 1777 in 14 (ESTIMATE, includes comments) | the baseline grew the same features |
| Work per command | the event-sourced app does MORE work: an append plus an asynchronous projection | brief section 10 | never as a measured fact until a measurement exists |

No throughput or latency number for either app exists or is claimed; the measurement table of S08-11 and of [11-PERFORMANCE.md](11-PERFORMANCE.md) is BLANK until a real run. "Larger" here counts lines and files and says nothing about quality.

### 5.4 Million-user lab

Not a listed week for this lab (brief section 10). The structural lesson only: the write side is a single-stream append (one writer per member wins), the read side scales separately and lags. The PostgreSQL append is serialised by one advisory lock across all members (17 section 8 items 3 and 36), which is a PREDICTED throughput ceiling, not a measured one. Any measurement table belongs to a later week and stays BLANK here.

## 6. Evidence log template

Fill this in during a real run on the Mac. Everything here is BLANK. Keep the raw output (terminal text, the `.run/results/` files, the surefire summary) next to the filled copy. Do NOT paste a database password, a password file, `docker inspect` output or an environment dump into it: a log line that looks like a secret is a finding (check C-17).

### 6.1 Run header

| Field | Value |
|---|---|
| Date and time of the run | |
| Machine (model, chip, RAM) | |
| macOS version | |
| `java -version` (must be 21) | |
| `mvn -version` | |
| `docker --version` and `docker compose version` | |
| `bash --version` (3.2 is the target) | |
| `curl --version`, `lsof -v` | |
| Maven repository state (cold download or warm) | |
| Network available during the first build and the image pull | |
| Folder used (original or copy) | |
| Anything else running on ports 20801, 20802 and 20805 | |

### 6.2 Check results

| ID | Result (PASS, FAIL, SKIPPED) | Date | Evidence (file or pasted line, no secrets) | Note |
|---|---|---|---|---|
| C-01 | | | | |
| C-02 | | | | |
| C-03 | | | | |
| C-04 | | | | |
| C-05 | | | | |
| C-06 | | | | |
| C-07 | | | | |
| C-08 | | | | |
| C-09 | | | | |
| C-10 | | | | |
| C-11 | | | | |
| C-12 | | | | |
| C-13 | | | | |
| C-14 | | | | |
| C-15 | | | | |
| C-16 | | | | |
| C-17 | | | | |
| C-18 | | | | |
| C-19 | | | | |
| C-20 | | | | |

### 6.3 Differences between prediction and actual

| Where (check, scenario or test) | PREDICTED | Actual | Probable cause | Decision (fix code, fix document, accept) |
|---|---|---|---|---|
| | | | | |

### 6.4 Repetitions of the timing- and concurrency-sensitive items

| Item | Run 1 | Run 2 | Run 3 | Machine idle (yes or no) |
|---|---|---|---|---|
| S08-04 (12 parallel redeems: number of successes, final balance) | | | | |
| S08-05 (bounded wait for the projector: elapsed ms) | | | | |
| the two parallel tests of the contract suite (C-05) | | | | |
| `EventSourcedJdbcBehaviourTest` concurrent tests (C-03) | | | | |

Write the elapsed milliseconds and the counts you actually saw, not a rounded success. A value close to a bound is a finding even when the assertion passes.

### 6.5 Surefire counting of skipped database tests (BLANK)

| Run | `tests_run` | `skipped` | Skipped entries are tests or classes | Matches the PREDICTED 389 / 30 |
|---|---|---|---|---|
| `bash scripts/test.sh eventsourced` without the database | | | | |
| `bash scripts/test.sh eventsourced --with-db` | | | | |

### 6.6 Comparison table of S08-11 (BLANK)

| Question | Event-sourced | CRUD baseline |
|---|---|---|
| balance as of version 1 | | |
| duplicate command detected | | |
| stale writer detected | | |
| history proven equal to the balance | | |
| lines of main code (`wc -l` of the main sources) | | |

## 7. Sign-off rules and markers

1. Nothing is "verified" until a human has run the check and written the result in section 6. A reviewer's reading is not a run, a green IDE is not a run of these scripts, and a PREDICTED value copied into a result column is a falsification.
2. A check is PASS only with evidence (the output line). A check that could not be run is SKIPPED with the reason, not PASS. In particular C-03, C-14 and C-15 are SKIPPED, never PASS, on a machine without Docker.
3. A FAIL is a finding, not an embarrassment. Record it in section 6.3, decide with the owner whether to fix the code, the test, the scenario or the document, and re-run the check. Never weaken an assertion to make a check pass without writing the reason next to the change.
4. Changing a PREDICTED column after the fact is forbidden. Add the actual value beside it.
5. The checks C-01, C-02 and C-03 are environment checks; until they pass, no other result of this week means anything (C-03 only for the database part).
6. Security rules for the run: loopback only (C-17), the lab flag on only while a check needs it, the generated passwords stay in `.run/` (mode 600) and in the environment of the one process that needs them, never on a command line and never in a document, and never run the lab on a shared or public network. The lab has no authentication (17 section 8 item 5): any local process can write events.
7. Markers. `week-08/.executed` is created by the OWNER (and only the owner) after a real run, as a plain text file naming the date, the machine and the checks that passed. It does not exist now, and this document does not create it. `week-08/.static-review` is a marker of the generation process; this document does not create or change it. A marker file is a claim: do not create `.executed` for a partial run.
8. When the owner has a full run, the first line of this file may change from "GENERATED / NOT EXECUTED" to the owner's own wording, with the date and a link to the evidence. The authors of this document do not make that change.

## 8. Known defects and limitations

### 8.1 The numbered list (41 items, all OPEN)

Reproduced exactly from section 11 of `GENERATION_BRIEF.md` (same numbers, same wording, same status). The numbers are stable: new items are only appended, and other documents cite them as "17 section 8 item N". No item has been fixed or closed; every status is OPEN.

| # | Where | Finding | Status |
|---|---|---|---|
| 1 | whole project | The domain is tiny (two event types, one aggregate): event sourcing costs more structure here than a CRUD ledger needs; the lab shows the mechanism, not that it is the right default | OPEN |
| 2 | baseline | The CRUD baseline is memory-only and `synchronized` per member; it shows the missing history, idempotency, version check and audit, not a database lost update; a CRUD ledger on a database without a lock or version column would lose updates | OPEN |
| 3 | event store | The jdbc append is serialised by one advisory lock (all members, one writer at a time): correct, simple, and a throughput ceiling; the position gaps after a rolled-back transaction are harmless to the projector but visible in event ids | OPEN |
| 4 | projection | The projector is PULL based (polling with a checkpoint): the read model lags by up to the poll interval plus processing time, and no event is pushed; the transactional outbox or change-data-capture alternative is not built (Week 10) | OPEN |
| 5 | security | No authentication or authorisation on any endpoint; the lab guard (Host and custom header, loopback, flag) raises the bar against browser attacks but is not authentication; any local process can write events | OPEN |
| 6 | privacy | Events are immutable and never deleted: a right-to-erasure request cannot be met by deleting rows; crypto-shredding or a redaction event is not built | OPEN |
| 7 | build | Spring Boot 4.0.0 (pinned) and the PostgreSQL driver managed by it could not be resolved or verified on the generation machine | OPEN |
| 8 | build | The shared contract sources are compiled into each app through a build-helper plugin (UNVERIFIED, C-02): the builds are independent but the shared source folder is a coupling point | OPEN |
| 9 | tests | The database-gated tests and scenario S08-10 are skipped or exit 2 without PostgreSQL; the PostgreSQL behaviour (unique violations as `Conflict` and `Duplicate`, the advisory lock) is UNVERIFIED until C-14 and C-15 are run | OPEN |
| 10 | snapshots | Snapshot saving is best effort and failures are swallowed and counted (never fail a command); a snapshot is only validated by the version check and by reconciliation, not on every load | OPEN |
| 11 | schema evolution | Only one upcast step (v1 to v2) exists and is tested; a chain of several steps, a breaking change that needs a new event type, and a downcast for old readers are not built | OPEN |
| 12 | projection | Held out-of-order events live in memory only: after a restart they are re-read from the store through the checkpoint, which is correct for the poller but not for events that were only injected; the reads of a rebuild take the projector lock, so a rebuild pauses projection | OPEN |
| 13 | reconciliation | `/lab/reconcile` replays EVERY stream in full for every call: O(total events), fine for a lab, wrong for load | OPEN |
| 14 | commands | The dedupe key is (member, commandId) and is kept for ever in the event table (no retention window); the same `commandId` on two members is two commands | OPEN |
| 15 | time | `recordedAt` comes from the wall clock of the application at append time, not from the event itself; it is informational and no rule depends on it | OPEN |
| 16 | scripts | The scripts target macOS (`ps -p`, `lsof`, `/dev/tcp`) and are not expected to work under Windows Git Bash; `build.sh` skips test compilation (`-Dmaven.test.skip=true`) so a broken test source cannot block the lab jars; `run-scenario.sh all` never starts anything itself | OPEN |
| 17 | secrets | The database password is generated per lab and visible to anyone who can run `docker inspect` on the container (container environment is not secret storage): acceptable for a local lab, wrong for production | OPEN |
| 18 | reads | A client that reads `/balance` right after a write may see the old balance (`stale` true) by design; clients that need their own write use `/wallet` (strongly consistent) or poll; the contract suites poll with a bound | OPEN |
| 19 | snapshots | The snapshot writer builds the next snapshot from the current state, which trusts an existing snapshot: a snapshot corrupted through the lab can be copied forward at the next interval until reconciliation (which always replays in full) or a delete notices it; extends item 10 | OPEN |
| 20 | projection | A worker pass that throws is counted and swallowed (the worker keeps polling) and the failure count is not exposed in the lab status; `rebuild()` increments the `applied` counter, so the counter is not a count of distinct events | OPEN |
| 21 | lab | `/lab/reset` pauses the projector and clears the stores inside one projector critical section, but it does not block concurrent commands: a command racing a reset may land on either side of it; the lab is meant for one operator | OPEN |
| 22 | PostgreSQL | The runtime behaviour of the jdbc adapters is UNVERIFIED: the global position sequence and column grammar, the translation of unique-violation errors to `Conflict` and `Duplicate`, and the transaction and advisory-lock behaviour were only read, never executed (extends item 9) | OPEN |
| 23 | JSON | The field order of every response body that is a Java record (lab step, rebuild, status and reconcile results) relies on Jackson 3 keeping record component order with alphabetical sorting disabled; read in the bytecode of 3.0.4 and 3.1.4, never executed | OPEN |
| 24 | lab | `append-legacy` builds the `commandId` as `legacy-` plus the head position plus one; in jdbc mode a position gap makes that differ from the real global position of the appended event (the memory store matches exactly); the contract only checks the prefix | OPEN |
| 25 | queries | `asOfVersion` accepts at most 18 digits: a purely numeric value of 19 or more digits answers 400 `invalid_request` instead of 404 `version_not_found`; the brief does not define this case | OPEN |
| 26 | lab | The lab controller is conditional on the property string `true`, while the guard filter reads the flag through the Boolean binder: an unusual flag value such as `yes` leaves the controller absent but the guard passing, so every lab path answers 404 | OPEN |
| 27 | build | The Boot 3 `DataSource` auto-configuration class names in `excludeName` are inert under Boot 4 (the Boot 4 names are excluded too); and Boot 4.0.0 itself was not available to check, only 4.0.3 and 4.1.0 | OPEN |
| 28 | projection | A poison event stalls the projector: when a delivery throws, `ProjectionService.step` keeps the checkpoint at the delivered prefix and the worker swallows the exception, so the next pass re-reads and fails on the same event and everything behind it waits; there is no skip, dead letter or alarm except `lagEvents` growing (related to item 20) | OPEN |
| 29 | commands | A replay compares only the event type and the points: a repeat of the same `commandId` with a different `reason` is answered as a replay and the original reason stays (the reason is informational, not part of the command identity) | OPEN |
| 30 | projection | The map of held out-of-order events has no size bound and no timeout or dead letter for a gap that never fills; in the poller path a held event cannot arise (per member the version order equals the position order), it arises only through lab `inject` or a future broker, so item 12's restart wording applies to injected events only | OPEN |
| 31 | projection | `rebuild` empties the read model before it replays: while it runs, `/balance` and `/history` show an empty or partial model with `stale` true for members that have events (extends item 12; a shadow model with a swap is not built) | OPEN |
| 32 | snapshots | A wrong snapshot affects command decisions, not only `/wallet`: the command handler loads the aggregate state through the same snapshot-trusting path, so the decision (insufficient points, the balance in the answer) can be wrong until the snapshot is healed by `/lab/snapshot/take` (a full replay) or deleted; the read model is unaffected; worse, a command decided against a wrong snapshot at the head version can store an event that a full replay would reject (for example a redeem larger than the true balance), and events are immutable, so deleting the snapshot does not repair that history (extends items 10 and 19) | OPEN |
| 33 | projection | The worker loop catches `RuntimeException` but not `Error`, so an `OutOfMemoryError` would end the daemon thread silently, and the projection status has no liveness field; a failing pass leaves no log line (the lab `step` call runs on the request thread and logs the exception) (extends item 20) | OPEN |
| 34 | PostgreSQL | The event table is not protected against UPDATE or DELETE: the application role owns the schema, so immutability is a code convention, not a database guarantee; contiguous versions are also enforced only by code (`UNIQUE (member_id, version)` forbids a duplicate, not a gap) | OPEN |
| 35 | tests | No test class is shared by the memory and the PostgreSQL event stores: they have separately written tests, and the contract suites run against the memory application only (the jdbc application is covered by `EventSourcedJdbcBehaviourTest`, gated); several fakes of the store ports exist in the test sources | OPEN |
| 36 | PostgreSQL | `pg_advisory_xact_lock` is taken without a lock or statement timeout: a waiting appender holds one pooled connection, so a stalled lock holder could exhaust the pool (default 10) and later requests would answer 500; UNVERIFIED | OPEN |
| 37 | misc | The synthesised reason `LEGACY` is also a valid client reason, so history cannot tell the two apart; snapshot saves replace the previous snapshot without an order check, so an older save may overwrite a newer one (harmless for correctness, longer tail); `/wallet` validates `asOfVersion` (400) before the member lookup (404) | OPEN |
| 38 | reconciliation | The reconciliation history check sums the signed points of a member's history, so a wrong `balanceAfter` in the middle of a history (the sum still right) is not detected; a projector that skips an event leaves the member `lagging` with `ok` true | OPEN |
| 39 | errors | A stored event with an unknown schema version or type raises `UnknownEventException`, which falls into the last-resort handler: every request that needs that event answers 500 `internal_error` with no specific code; the strict reader is deliberate (ADR-010), the error mapping is not refined | OPEN |
| 40 | observability | The only logger in the event-sourced app is in the exception handler: a swallowed snapshot save (`SnapshotService.failures()`) or a failed worker pass (`ProjectionWorker.failures()`) is neither logged nor exposed by any endpoint; `GET /lab/events` parses every stored payload as JSON, so one non-JSON payload would make the whole answer 400 and hide the bad row; no lab endpoint can write an unreadable row or a schema above 2, so the unknown-schema and bad-upcaster incidents can only be drilled in pieces (extends items 20 and 33) | OPEN |
| 41 | schema evolution | `EventSerde.CURRENT_SCHEMA` is both the version written and the highest version read, and the reader is strict about fields, so even an additive field is a two-release change (read first, then write) that the code cannot express today; `ReconciliationService.checkHistory` and the legacy append know event types by string, outside the compiler's exhaustive-switch protection (extends item 11) | OPEN |

### 8.2 Observations and differences that are NOT numbered defects

These are not rows of the list above (the list is reproduced exactly and is not extended by this document). They are differences found while reading, for the owner and the coordinator to decide on.

| # | Where | Observation | Suggested handling |
|---|---|---|---|
| O-1 | `scenarios/S08-12.sh` header, line 15 | The header says the dummy database password is used by "two cases"; the script passes it in THREE cases (lines 219 .. 221: 08 non-loopback URL, 09 URL of another database kind, 10 URL with user info). The dummy value is generated at run time into a temporary file and is never a literal or on a command line, so there is no security effect; only the comment is wrong | correct the comment in the script (not done here: scripts are not edited by this author) |
| O-2 | `scripts/test.sh` versus the scenarios | `test.sh`, `build.sh` and `start.sh` use `require_java21`, which dies with exit status 1; the scenarios use `require_java_major 21`, which exits 2 (a missing precondition). The difference is deliberate (`lib.sh` lines 173 .. 192) and documented in [09-SCENARIOS.md](09-SCENARIOS.md) and [10-TESTING.md](10-TESTING.md) | none, stated for readers who expect one exit status |
| O-3 | Surefire accounting of the 30 gated tests | The four database classes skip through a static `@BeforeAll` assumption. How Surefire (the version managed by Boot 4.0.0) reports that, 30 skipped tests or 4 skipped classes, could not be checked; the PREDICTED `tests_run=389 skipped=30` for a run without the database is UNVERIFIED | check C-19; correct the documents, not the expectation, if the report differs (section 6.5) |
| O-4 | `run-scenario.sh all` without PostgreSQL | S08-10 exits 2 and `all` counts it as FAIL, so the PREDICTED summary without the database is `passed=11 failed=1` with 637 assertions, not a green run; the summary wording for this case was read, not run | start the database first (section 3 step 5) or expect the one FAIL |
| O-5 | startup checks of the two apps | The event-sourced `StartupChecks` is a `BeanFactoryPostProcessor` and the baseline's an `InitializingBean`; both refuse a bad configuration naming the property and never the value, but the point in the startup at which they run differs by design | none |
| O-6 | injected events and the checkpoint | Injected events do not move the projector's checkpoint, so a later `step` re-reads them and counts them as DUPLICATE_IGNORED; the tests and scenario S08-06 account for it. It relates to items 12 and 30 | none, a known behaviour |
| O-7 | test counts | No difference between the RECOUNTED numbers and the numbers handed to the documentation authors (section 8.4) | none |

### 8.3 Review-round summary: what is known

The authors of this document were not given the review reports, so no per-round list of fixes is reproduced. What is certain from the files themselves:

- The brief's list of known defects grew in steps from 27 items to the 41 above (items 28 .. 41 were appended; no number changed and nothing was removed), which shows that the static reviews kept finding limitations of the code and recorded them in the list. All are OPEN: none is marked fixed.
- A reviewer added `require_java_major 21` to `scripts/lib.sh` and to every scenario; the assertion counts did not change.
- The brief describes some behaviours with older wording than the code; the documents follow the code (the files are the truth). The sentence of the common instructions "where code and brief disagree, document the code and report the difference" was applied; the differences found are O-1 .. O-6 above and, for the authors of the other documents, the facts of section 8.4.

None of this is evidence that the code works. A review that reads is not a run (section 7 rule 1).

### 8.4 Recount of every number (read, not run)

All numbers were recounted by reading the sources. One `@Test` declaration is one execution: no `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory`, `@Disabled` or `@Nested` exists in Week 08. **Difference to the numbers given in the common instructions of the documentation authors: none.** The per-class split is in [10-TESTING.md](10-TESTING.md) sections 5 and 6.

| Item | Recounted | Given to the authors | Difference |
|---|---|---|---|
| own `@Test`, event-sourced app | 314 (domain 27, application 142, adapters memory 22, adapters jdbc 25, web 26, config 11, architecture 15, Spring 46) | 314 | none |
| own `@Test`, CRUD baseline | 48 (plain 34, Spring 14) | 48 | none |
| own total | 362 | 362 | none |
| `LedgerContract` | 43 | 43 | none |
| `EventSourcingContract` | 32 | 32 | none |
| contract suites declared once | 75 | 75 | none |
| distinct declared | 437 | 437 | none |
| executed per app | event-sourced 389 = 314 + 43 + 32; baseline 91 = 48 + 43; together 480 | 389, 91, 480 | none |
| plain tests (`*PlainTest`) | 243 and 34 (277) | derived | none |
| PostgreSQL-gated | 30 (25 adapter tests + 5 `EventSourcedJdbcBehaviourTest`) | 30 | none |
| Spring-context own tests | 46 and 14 (60); `EventSourcedBehaviourTest` 36, `EventSourcedLabOffTest` 5, `EventSourcedJdbcBehaviourTest` 5; `CrudFlawTest` 10, `CrudLabOffTest` 4; the two contract test classes 0 own | 46 | none |
| test source files | event-sourced 33 (24 test classes and 9 helpers), baseline 7, plus 4 files under `contract/` | | derived, no counterpart |
| scenario assertions, sum of the headers | 688 = 38 + 284 + 26 + 22 + 43 + 31 + 31 + 37 + 30 + 51 + 23 + 72 | 688 | none |

The arithmetic that each scenario header spells out was re-added: S08-01 2 x 13 + 9 + 2 + 1 = 38; S08-02 2 x 141 + 2 = 284 (with 141 = 114 + 1 + 21 + 5 per app: 38 table cases x 3, the empty member list, 7 refused lab requests x 3, and 5 further guard assertions, as the header lists them); S08-03 18 + 8 = 26; S08-04 9 + 10 + 3 = 22; S08-05 17 + 26 = 43; S08-07 21 + 10 = 31; S08-11 2 x 10 + 3 = 23; S08-12 13 + 40 + 8 + 11 = 72. The remaining headers (S08-06 31, S08-08 37, S08-09 30, S08-10 51) state a single number. A mechanical recount of the assertion calls belongs to check C-19 on the Mac.

No count in this document comes from a run.

Closing note: nothing here says the lab works. It says what was built, what each check will look at, what the author expects, and what is known to be missing or doubtful. The first honest sentence after the first real run is the one the owner writes in section 6.
