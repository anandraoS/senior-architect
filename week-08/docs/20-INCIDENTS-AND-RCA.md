# 20 - Incidents and RCA (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. The runbooks below were written from the code, the scripts, the scenarios and the tests; none was exercised on a running system. The thirteen incident narratives are FICTIONAL, blameless teaching stories, not records of real events: every name, clock time, count and duration in them is invented and labelled ILLUSTRATIVE. Predicted symptoms are PREDICTED (derived from the code by reading). Commands that depend on macOS, Maven resolution, the PostgreSQL driver, Docker, or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac". Defects are cited as "17 section 8 item N". The working directory for every command is `week-08`. The members (`M1`, `M2`), the points, the command ids and the people are fictional and simulated. Week 08 has one secret, the generated PostgreSQL password, and it never appears here: it lives in `.run/db-password` (mode 600) and travels only as the environment variable `CL_DB_PASSWORD` for the one process that needs it; never paste it into a ticket, a chat, a log or a command line, and never attach `docker inspect` output of the database container to a ticket (known defect 17). The memory mode has no secret at all.

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the scripted forms of the incidents), [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (incident communication), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), and the decisions [adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md](adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [adr/ADR-004-idempotent-commands-by-command-id.md](adr/ADR-004-idempotent-commands-by-command-id.md), [adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [adr/ADR-006-pull-based-projector-with-checkpoint.md](adr/ADR-006-pull-based-projector-with-checkpoint.md), [adr/ADR-007-duplicate-and-out-of-order-events-at-the-projector.md](adr/ADR-007-duplicate-and-out-of-order-events-at-the-projector.md), [adr/ADR-008-projection-rebuild-and-reconciliation.md](adr/ADR-008-projection-rebuild-and-reconciliation.md), [adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [adr/ADR-010-event-schema-evolution-with-upcasters.md](adr/ADR-010-event-schema-evolution-with-upcasters.md), [adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), [adr/ADR-014-lab-guard-host-header-and-custom-header.md](adr/ADR-014-lab-guard-host-header-and-custom-header.md), [adr/ADR-016-when-not-to-use-event-sourcing.md](adr/ADR-016-when-not-to-use-event-sourcing.md).

Which scenario or test reproduces which incident (the last column says honestly how much of the incident the scenario shows):

| Incident | Narrative | Scenario | Tests that prove the mechanism | How much is reproduced |
|---|---|---|---|---|
| INC-01 | The read model stops moving: a projector that is paused, in manual mode, or stuck behind an unreadable event | S08-05 (paused and manual, Parts A and B) | `ProjectionServicePlainTest`: `aFailingEventStopsThePassButTheCheckpointKeepsTheDeliveredPrefix`; `ProjectionWorkerPlainTest`: `aFailingPassIsCountedAndTheNextOneSucceeds`, `runOnceWhilePausedDoesNothingUntilResumed`; `EventSerdePlainTest`: `aSchemaVersionAboveTheCurrentOneIsRefused`; `EventSourcedBehaviourTest`: `pausedProjectionIsVisiblyStaleAndTheStepCatchesUp` | the paused and manual variants completely; the poison-event variant is PREDICTED from the code (no lab endpoint can write an unreadable row), only its pieces are tested |
| INC-02 | A corrupted snapshot makes `/wallet` wrong and lets a redeem overdraw (known defects 10 and 19, OPEN) | S08-08 | `EventSourcedBehaviourTest`: `corruptedSnapshotIsFlaggedByReconcileAndHealedByDeletingIt`; `WalletQueryServicePlainTest`: `aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay`; `SnapshotServicePlainTest`: `takeIgnoresAndReplacesACorruptedSnapshot`; `ReconciliationServicePlainTest`: `aWrongSnapshotBalanceIsFlaggedAndTheReplayDoesNotUseIt` | detection and healing completely; the overdraw that follows is PREDICTED from `WalletCommandHandler` and `WalletRules` |
| INC-03 | A client times out and retries the same command | S08-03 (18 event-sourced assertions, 8 on the baseline), S08-10 (four parallel copies on PostgreSQL) | `EventSourcingContract`: `aDuplicateCommandReplaysWith200TheSameBodyAndTheReplayHeader`, `aReplayAnswersTheBalanceAtThatVersionNotTheCurrentBalance`, `theSameCommandIdWithOtherPointsOrAnotherTypeAnswers409CommandConflict`; `parallelDuplicateCommandsAppendExactlyOneEvent`; `WalletCommandHandlerPlainTest`: `aRaceBetweenLookupAndAppendIsAnsweredAsAReplay`, `aReplayStillWorksWithAStaleExpectedVersionBecauseTheReplayCheckComesFirst`; `CrudFlawTest`: `flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays` | the replay and the double-earn contrast completely; the lost response itself (a gateway dropping the answer) is simulated by sending the command twice |
| INC-04 | A bad upcaster changes what old events mean | S08-09 (the SAFE path, 30 assertions) | `EventSerdePlainTest`: `upcastV1EarnedGetsTheReasonLegacy`, `upcastV1RedeemedRenamesAmountToPointsAndGetsTheReasonLegacy`, `readingDoesNotChangeTheStoredEvent`; `EventSourcedBehaviourTest`: `legacyEventsAreUpcastOnReadAndTheStoredRowsNeverChange`; `ProjectionServicePlainTest`: `legacyEventsAreUpcastWhileProjecting` | the correct chain and the unchanged rows completely; the BAD upcaster is not shipped, it is PREDICTED, including the fact that reconcile cannot see it after a rebuild |
| INC-05 | "I earned points and my balance did not change" (the read-your-write complaint; known defect 18, OPEN by design) | S08-05, S08-01 | `EventSourcedBehaviourTest`: `walletIsStronglyConsistentWhileTheReadModelWaitsForTheProjector`; `EventSourcingContract`: `aPausedProjectionMakesTheBalanceStaleWhileTheWalletStaysStrong` | completely, with a paused projector as the stand-in for lag |
| INC-06 | The read model disagrees with the events (a hand-edited view) and a rebuild heals it | S08-07 (21 event-sourced, 10 baseline assertions) | `EventSourcedBehaviourTest`: `corruptThenReconcileFlagsTheMemberAndRebuildHealsIt`; `EventSourcingContract`: `aCorruptReadModelIsFlaggedByReconcileAndHealedByRebuild`, `rebuildProducesTheSameReadModelAsTheOriginalProjection`; `ReconciliationServicePlainTest`: `historyRowsThatDoNotAddUpAreFlaggedEvenWhenTheBalanceIsRight`; `CrudFlawTest`: `flaw3AnEditedHistoryRowLeavesTheBalanceAloneAndTheConsistencyCheckFlagsTheDrift` | completely; the real-world cause (a person editing a table) is simulated by `/lab/projection/corrupt` |
| INC-07 | A burst of commands for one member produces 409 `version_conflict` (known defect 3 for the jdbc ceiling) | S08-04 (22 assertions) | `WalletCommandHandlerPlainTest`: `withoutAnExpectedVersionAConflictIsRetriedAndThenSucceeds`, `theRetryIsBoundedAtThreeAttemptsInTotal`, `aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative`, `withAnExpectedVersionAConflictGoesBackToTheClientWithoutRetry`; the contract tests `parallelRedeemsWithoutExpectedVersionKeepTheInvariantAndContiguousVersionsInTheStore`, `parallelWritersWithTheSameExpectedVersionLetExactlyOneWin` (event-sourced) and `twelveParallelRedeemsOfThirtyFromOneHundredKeepTheBalanceNonNegative` (both apps) | the invariant and the bound completely; how many of 12 racers end in 409 is timing dependent and only bounded by the scenario |
| INC-08 | `duplicatesIgnored` is not zero: is something wrong? (a false alarm caused by the lab itself) | S08-06 (31 assertions) | `ProjectionServicePlainTest`: `theInjectScenarioHoldsAppliesDrainsAndIgnoresTheDuplicate`, `aHeldEventDrainedByTheInjectIsIgnoredWhenThePollerDeliversItLater`, `deliverDoesNotMoveTheCheckpoint`; `EventSourcedBehaviourTest`: `aStepAfterInjectionIgnoresTheEventsThatWereAlreadyApplied` | completely |
| INC-09 | A restart "loses" every member (the default storage is memory) and a bad configuration is refused | S08-12 (72 assertions), S08-10 (restart on PostgreSQL) | `StartupChecksPlainTest` (config, 11 tests); `EventSourcedJdbcBehaviourTest` (PostgreSQL-gated) | the refusals completely; the orchestrator side (a crash loop) is PREDICTED |
| INC-10 | PostgreSQL becomes unavailable while the app runs (jdbc mode) | S08-10 shows only the healthy restart | `JdbcEventStoreAdapterTest`: `aConnectionFailureIsAStoreExceptionWithoutThePasswordInItsMessage` (PostgreSQL-gated) | the translation of a connection failure to `StoreException`; the outage itself and the recovery are PREDICTED and UNVERIFIED (17 section 8 items 9 and 22) |
| INC-11 | A gap in the event ids is read as a lost event (jdbc mode; known defects 3 and 24) | none | `JdbcEventStoreAdapterTest`: `appendAssignsPositionsEventIdsVersionsAndTruncatedTime` shows the normal case; `WalletQueryServicePlainTest`: `aStreamWithAGapIsAStoreFailureNotASilentWrongBalance` pins the version rule | PREDICTED from the code; no test asserts a gap |
| INC-12 | A support agent asks to delete or correct an event (known defect 6, OPEN) | S08-07 (the baseline half) | `CrudFlawTest`: `flaw3AnEditedHistoryRowLeavesTheBalanceAloneAndTheConsistencyCheckFlagsTheDrift`; the `EventStore` port itself, which has no update and no delete method (`InMemoryEventStorePlainTest` pins `append`, `loadStream`, `readAfter` and `reset` only) | the contrast completely; the erasure design is NOT built |
| INC-13 | Lab surprises: a reset that races a command, a flag value `yes`, a 19-digit `asOfVersion` (known defects 21, 25, 26) | S08-12 (guard and flag part) | `EventSourcedBehaviourTest`: `resetClearsEverythingATestCouldObserve`, `labPostNeedsTheLabHeaderAndLabGetDoesNot`; `EventSourcedLabOffTest` | the guard and the reset completely; the three edge cases are PREDICTED from the code |

## 1. Observability inventory (what a responder actually has)

| Source | How to read it | What it tells you | Limits |
|---|---|---|---|
| HTTP status and body | `curl -sS -i URL`; every failure body is `{"status":N,"error":"code","message":"text"}` with exactly these three fields in this order | the error CODE separates causes: `invalid_request`, `invalid_points`, `member_not_found`, `version_not_found`, `command_conflict`, `version_conflict`, `insufficient_points`, `unsupported_media_type`, `not_found`, `method_not_allowed`, `internal_error`; lab: `forbidden_host`, `lab_header_required`, `event_not_found`, `snapshot_not_found`; baseline only: `not_supported` (501) | message texts are free and not contract; a 500 body never shows an exception class or a stack, the detail goes to the server log only |
| `GET /api/v1/members/{id}/wallet` | `curl -sS "$B/api/v1/members/M1/wallet"` | the STRONG answer: snapshot plus tail events, never the read model; `version` is the number of events | trusts a snapshot (INC-02); `?asOfVersion=N` replays the first N events |
| `GET /api/v1/members/{id}/balance` and `/history` | same host | the READ MODEL answer with `asOfVersion`, `headVersion` and `stale` | eventually consistent by design (INC-05); `headVersion` is read AFTER the projection, so `asOfVersion` never exceeds it |
| `GET /lab/projection/status` (lab on) | `curl -sS "$B/lab/projection/status"` | `mode`, `paused`, `checkpoint`, `headPosition`, `lagEvents`, cumulative `applied`, `duplicatesIgnored`, `outOfOrderHeld`, `heldNow`, `rebuilds` | does NOT show worker failures (17 section 8 item 20); `applied` also counts rebuild work; the counters are in memory and start at zero after a restart (a stored checkpoint does not) |
| `GET /lab/reconcile` | `curl -sS "$B/lab/reconcile"` | per member: full-replay balance, projection, snapshot, `lagging`, `ok`, `problems` | replays EVERY stream in full for every call (17 section 8 item 13); sees a derived-data error, not an upcaster error that the replay shares (INC-04) |
| `GET /lab/events[?member=M1]` | `curl -sS "$B/lab/events?member=M1"` | the last at most 1000 stored events, oldest first, with the RAW payload and `schemaVersion` | PREDICTED from `LabController.events` and `ApiJson.parseObject`: every payload is parsed with the request-body reader, so one row whose payload is not a JSON object would make the whole endpoint answer 400 `invalid_request` instead of showing the bad row (a doubt, section 6 item 1); a payload that is valid JSON but of an unknown schema is shown as it is |
| `GET /lab/info` | `curl -sS "$B/lab/info"` | `storage` (`memory` or `jdbc`), `projectionMode`, `projectionPaused`, `snapshotEvery`, `schemaVersion`, `labEnabled` | answers 404 `not_found` with the lab flag off |
| `GET /lab/snapshot?member=M1` | `curl -sS "$B/lab/snapshot?member=M1"` | the stored snapshot (version, balance) | 404 `snapshot_not_found` when none exists |
| `GET /actuator/health` | `curl -sS "$B/actuator/health"` | `{"status":"UP"}` | liveness only: `management.health.db.enabled=false`, so the health NEVER depends on PostgreSQL (INC-10), and it says nothing about the projector |
| Application log | `.run/eventsourced.log`, `.run/crud.log` | start-up refusals (`StartupChecks` messages name the PROPERTY, never a value) and `unexpected error` lines with the stack from `ApiExceptionHandler` | the only logger in the application is `ApiExceptionHandler`: a worker pass that throws is counted and NOT logged, a swallowed snapshot failure is counted and NOT logged; treat logs as possibly sensitive |
| `bash scripts/test.sh NAME` | `app=NAME tests_run=N failures=N errors=N skipped=N` | the unit result | needs Maven and the Mac; PostgreSQL-gated tests count as skipped without the database |
| `bash scripts/run-scenario.sh S08-NN` | exit 0 pass, 1 fail, 2 precondition missing; `all` counts 2 as FAIL and starts nothing itself | the scripted check | needs the Mac |
| Thread dump | `jcmd "$(cat .run/eventsourced.pid)" Thread.print` (verify on the Mac) | the thread `coinledger-projection` (daemon): sleeping, or waiting for the projector lock, or inside a store call | holds class and method names, not secrets |

Helpers for the commands below (paste once into a bash shell; working directory `week-08`; verify on the Mac; the lab must be on: start with `bash scripts/start.sh --app eventsourced --lab`; the port is 20801 event-sourced, 20802 baseline; the function names start with `cl_` so that they never shadow a shell builtin such as `history`):

```bash
B=http://127.0.0.1:20801
C=http://127.0.0.1:20802
H='X-CoinLedger-Lab: 1'
J='Content-Type: application/json'
cl_info()      { curl -sS "$B/lab/info"; echo; }
cl_status()    { curl -sS "$B/lab/projection/status"; echo; }
cl_events()    { curl -sS "$B/lab/events${1:+?member=$1}"; echo; }
cl_reconcile() { curl -sS "$B/lab/reconcile"; echo; }
cl_wallet()    { curl -sS "$B/api/v1/members/$1/wallet${2:+?asOfVersion=$2}"; echo; }
cl_balance()   { curl -sS "$B/api/v1/members/$1/balance"; echo; }
cl_history()   { curl -sS "$B/api/v1/members/$1/history"; echo; }
cl_lab()       { curl -sS -X POST -H "$H" "$B/lab/$1"; echo; }          # for example: cl_lab projection/pause   or   cl_lab "snapshot/take?member=M1"
cl_earn()      { curl -sS -i -X POST "$B/api/v1/members/$1/earn" -H "$J" --data "{\"commandId\":\"$2\",\"points\":$3}"; echo; }
cl_redeem()    { curl -sS -i -X POST "$B/api/v1/members/$1/redeem" -H "$J" --data "{\"commandId\":\"$2\",\"points\":$3}"; echo; }
```

The helpers send no `expectedVersion`; add `,\"expectedVersion\":N` to the body by hand where an incident needs it. No helper puts a secret anywhere: memory mode has none, and in jdbc mode the password is only ever in the environment of the application process.

## 2. Universal triage

First five minutes, in this order (each step is one command):

```bash
# working directory: week-08
bash scripts/health.sh                      # 1. is each app up (liveness only)
cl_info                                     # 2. storage memory or jdbc? projection mode? paused? snapshot interval?
cl_status                                   # 3. checkpoint versus headPosition: is the read model moving? counters?
cl_reconcile                                # 4. consistent? which member? which problem text? lagging is NOT a problem
tail -n 100 ".run/eventsourced.log"         # 5. start-up refusals and 'unexpected error' stacks (a stuck projector writes nothing here)
```

```mermaid
flowchart TD
    S["Symptom: a member, support, the reconcile report, a red build or a refused start"] --> H{"health.sh: up?"}
    H -- "no" --> R9["INC-09: read .run/eventsourced.log, the message names the property"]
    H -- "yes" --> T{"What is wrong?"}
    T -- "balance or history old, stale true" --> L{"status: lagEvents shrinking?"}
    L -- "paused or mode manual" --> INC1A["INC-01 variants B and C, then INC-05 for the member"]
    L -- "no change, not paused, auto" --> INC1["INC-01 variant A: unreadable event, try POST /lab/projection/step and read the log"]
    L -- "yes, just slow" --> INC5["INC-05: wait, or use /wallet"]
    T -- "wallet and balance disagree, stale false" --> D{"reconcile says what?"}
    D -- "projection balance differs from replay" --> D2{"did a deploy change the serde?"}
    D2 -- "yes" --> INC4["INC-04 bad upcaster"]
    D2 -- "no" --> INC6["INC-06 hand-edited or corrupted view"]
    D -- "snapshot balance differs" --> INC2["INC-02 corrupted snapshot"]
    T -- "the same command counted twice" --> INC3["INC-03: new commandId per retry? or the baseline"]
    T -- "409 version_conflict" --> INC7["INC-07 contention"]
    T -- "duplicatesIgnored above 0" --> INC8["INC-08 injected events, usually a false alarm"]
    T -- "500 internal_error" --> E{"storage jdbc?"}
    E -- "yes" --> INC10["INC-10 database unavailable"]
    E -- "no" --> LOG["read the stack in the log: INC-01 variant A, INC-04"]
    T -- "members vanished after a restart" --> INC9
    T -- "gap in EV ids" --> INC11["INC-11 position gap"]
    T -- "delete this event" --> INC12["INC-12 immutable history"]
    T -- "lab answers 404, 403, 400" --> INC13["INC-13 lab guard and flag"]
```

Rules, in this order of importance:

1. Do not restart first. In memory mode every event, snapshot, read-model row and counter lives in the process (the DEFAULT storage is `memory`): a restart loses the evidence and the data (INC-09). Capture `cl_info`, `cl_status`, `cl_reconcile`, `cl_events` and the three reads of the affected member into files in a private folder before anything changes. In jdbc mode a restart keeps the events but loses the in-memory counters and the held events (17 section 8 item 12).
2. Do not call `POST /lab/reset` to "fix" anything: it deletes the events (the position restarts at 1), the snapshots, the read model, the checkpoint, the held events and the counters, and un-pauses the projector. It does not block commands that run at the same moment (17 section 8 item 21).
3. The events are the truth; everything else is derived. A wrong `/balance`, `/history` or snapshot is repaired by rebuilding or deleting the derived data, never by editing it, and never by deleting or changing an event (INC-12). A wrong EVENT is repaired by appending a compensating event.
4. A rebuild is only as correct as the code that runs it: it replays the events through the CURRENT serde (INC-04). Check the code version before you rebuild.
5. Never retry a command with a NEW `commandId` when the outcome is unknown: reuse the same `commandId` (the replay answers 200 with `Idempotent-Replay: true`, INC-03), or read `/wallet` first. A new id is a new command.
6. A stale read is not an error: `stale` true on `/balance` or `/history` is the contract. Use `/wallet` when a member needs their own write (INC-05).
7. Change one thing at a time and write the timeline as you go.

## 3. Incident narratives and runbooks

Each incident has: the story (ILLUSTRATIVE), a timeline (ILLUSTRATIVE clock times), detection, root cause, mitigation, fix, prevention, and the scenario or tests that reproduce it.

### INC-01 The read model stops moving (a paused, manual or stuck projector; variants B and C reproduced by S08-05)

Story (ILLUSTRATIVE). Support reports that the "points history" screen has not shown a new entry for an hour, while members can still earn and redeem. The cause is one of four, and the first job is to tell them apart (the table below). Variant A is the dangerous one: a fictional rewards squad rolls a new writer that emits event schema version 3 while the older instance that runs the projector can only read versions 1 and 2. `EventSerde.toDomain` refuses a schema above `CURRENT_SCHEMA` with `UnknownEventException`; the projector pass throws at that event; the worker counts the failure, swallows it and polls again 100 ms later (the default), for ever. Because the checkpoint is ONE global position, every event behind the unreadable one, for every member, waits (head-of-line blocking). Variant B is a forgotten `POST /lab/projection/pause`. Variant C is an app started with `--projection manual` and nobody calls `step`. Variant D is just a slow pass.

Timeline of variant A (ILLUSTRATIVE clock times).

| Time | Event |
|---|---|
| Thu 14:02 | the new writer is deployed to one instance; it appends `EV-000412` for `M7` with `schemaVersion` 3 |
| Thu 14:02 | `EV-000413` (member `M9`) and later events are appended normally by the old schema |
| Thu 14:20 | support: `M9` earned points but `/history` shows nothing new; `/balance` says `stale` true |
| Thu 14:35 | `cl_status` shows `checkpoint` 411, `headPosition` 440, `lagEvents` 29, `paused` false, `mode` auto, and the numbers do not change between two calls |
| Thu 14:40 | `POST /lab/projection/step?max=1` answers 500 `internal_error`; the log has `unexpected error` and a stack that ends in `UnknownEventException: unsupported event schema version 3` |
| Thu 14:50 | `cl_events M7` shows the raw row `EV-000412` with `"schemaVersion":3`; `cl_wallet M7` answers 500 too, because the aggregate cannot be read |
| Thu 15:30 | a reader that knows schema 3 is deployed; the next worker pass applies `EV-000412` and drains the backlog; `lagEvents` falls to 0 without any manual step |

Detection (commands; verify on the Mac; variants B and C are reproducible, variant A is PREDICTED because no lab endpoint can write an unreadable row).

```bash
# working directory: week-08; lab on; automatic projection (the default)
cl_lab reset                              # PREDICTED: {"status":"reset"}
cl_lab projection/pause                   # PREDICTED: {"paused":true}
cl_earn M1 c-0001 100                     # PREDICTED: 201, {"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100}
cl_balance M1                             # PREDICTED: {"memberId":"M1","balance":0,"asOfVersion":0,"headVersion":1,"stale":true}
cl_status                                 # PREDICTED: {"mode":"auto","paused":true,"checkpoint":0,"headPosition":1,"lagEvents":1,"applied":0,"duplicatesIgnored":0,"outOfOrderHeld":0,"heldNow":0,"rebuilds":0}
cl_lab projection/resume                  # PREDICTED: {"paused":false}; within a few poll intervals cl_balance M1 shows balance 100, asOfVersion 1, stale false
bash scripts/run-scenario.sh S08-05       # Parts A (automatic) and B (manual): 43 assertions
```

How to tell the variants apart (PREDICTED from the code):

| Observation | A: unreadable event | B: paused | C: manual mode | D: slow pass |
|---|---|---|---|---|
| `cl_info` `projectionPaused` | false | true | false (the flag only flips) or true | false |
| `cl_info` / status `mode` | auto | auto | manual | auto |
| `lagEvents` over two calls a few seconds apart | constant, above 0 | constant, above 0 | constant, above 0 | falling |
| `checkpoint` | constant | constant | constant | rising |
| `POST /lab/projection/step?max=1000` | 500 `internal_error`, stack in the log | 200 and it applies the backlog (a step is allowed while paused) | 200 and it applies the backlog | 200 |
| `GET /lab/reconcile` | `consistent` false for the affected member: `stream cannot be replayed at version N (UnknownEventException)`; other members `lagging` true, not problems | `lagging` true for the affected members, `consistent` true | the same as B | the same as B |
| Affected members | the member of the bad event cannot be read or written (500); every member BEHIND it in position has a frozen read model; `/wallet` of other members is correct | all members | all members | all members |

Root cause. Variant A: (1) a writer emitted a schema that the running reader cannot read (version skew during a rolling deploy; `CURRENT_SCHEMA` is a single constant, so within one build writer and reader cannot disagree, the skew exists only between builds); (2) the projector's failure policy is "stop at the first event that cannot be delivered and try again for ever", which is correct (guessing at an unreadable fact would corrupt balances) but turns one bad row into a global stall; (3) nothing alarms on "head moves, checkpoint does not": the worker keeps a failure counter (`ProjectionWorker.failures()`) that is not exposed anywhere and does not log (17 section 8 item 20), so the only signs are `lagEvents` that never shrinks and a 500 on a manual step. Variants B and C: a lab control left in the wrong position; the flag is in memory, so a restart clears it (and, in memory mode, everything else).

Mitigation. Do not delete the event (the port has no delete, and removing a row would break the contiguous version of its member: `WalletQueryService` answers a gap with a `StoreException`, never with a silent wrong balance). Do not roll the writer back and expect the row to go away: the row stays. Roll FORWARD: deploy a reader that understands the new schema (add the upcast step, `EventSerde` carries the comment where), and the running worker resumes from the checkpoint by itself. Do not run `rebuild` first: it clears the read model and the checkpoint, replays up to the same unreadable event, throws, and leaves the read model with everything before it, so it only adds a period in which the read model is empty. Variants B and C: `cl_lab projection/resume`, or run `POST /lab/projection/step`.

Fix. Variant A: readers first, writers second (expand, then contract: 21 section "Schema evolution beyond v1"); a plain test that every schema version the writer can emit is accepted by `EventSerde` (the existing `aSchemaVersionAboveTheCurrentOneIsRefused` pins the refusal, a new test would pin the acceptance of 3). Variants B and C: put the state in the runbook of every drill.

Prevention. An alarm on "headPosition minus checkpoint above 0 and the checkpoint unchanged for N minutes" (the lab's `lagEvents` is the number; the stall alarm needs a second reading, which no endpoint stores); export the worker failure counter and log the exception message at WARN once per distinct failure (improvements the lab lacks, section 6 item 2); a dead-letter or "skip and park" policy is a product decision with a price (a skipped event changes balances) and is NOT built. Baseline contrast, to say aloud in a review: the CRUD baseline has no projector, so it cannot stall this way; it also has no history to protect, no schema to evolve and nothing to rebuild, which is the whole trade (ADR-006, [adr/ADR-016-when-not-to-use-event-sourcing.md](adr/ADR-016-when-not-to-use-event-sourcing.md)).

Reproduced by. S08-05 for B and C; the tests of the table at the top for the pieces of A (`aFailingEventStopsThePassButTheCheckpointKeepsTheDeliveredPrefix` shows that the member behind the bad event, `M2`, stays unprojected while `M1` keeps its first event).

### INC-02 A corrupted snapshot makes `/wallet` wrong and lets a redeem overdraw (known defects 10 and 19, OPEN; reproduced by S08-08)

Story (ILLUSTRATIVE). A fictional bug in a snapshot writer (the lab simulates it with `POST /lab/snapshot/corrupt`) stores balance 999 at version 5 for `M1`, whose five earns of 100 really make 500. Snapshots are an optimisation: `WalletQueryService.currentState` starts from the snapshot and folds only the events after it, so the wrong balance is TRUSTED by `/wallet` and by every command. A member redeems 900 points: `WalletRules.decideRedeem` sees 999 and allows it. The event is durable. `/wallet` now says 99, the read model (which never sees snapshots, it adds event points to its own previous balance) says -400, and the full replay says -400 (`WalletState.apply` never validates). One wrong cache turned into a permanent fact in the log.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Fri 10:00 | `M1` has earned 100 five times (`c-1` .. `c-5`); the automatic snapshot at version 5 is correct (500) |
| Fri 10:05 | the faulty writer overwrites the snapshot: version 5, balance 999 |
| Fri 10:10 | `M1` redeems 900 (`c-6`): 201, `EV-000006`, version 6, balance 99 in the answer |
| Fri 10:12 | `cl_wallet M1` says balance 99; `cl_balance M1` says balance -400, `stale` false: the two reads disagree by 499 |
| Fri 10:20 | `cl_reconcile` answers `consistent` false; the member's problems name the snapshot; the replay balance is -400 |
| Fri 10:40 | the snapshot is deleted, the wallet now answers -400 version 6, and a compensating earn is booked |

Detection (verify on the Mac).

```bash
# working directory: week-08; lab on; automatic projection; the default snapshot interval 5
cl_lab reset
for i in 1 2 3 4 5; do cl_earn M1 "c-$i" 100 > /dev/null; done      # PREDICTED: five 201 answers; balance 500 at version 5
cl_lab "snapshot/take?member=M1"          # PREDICTED: {"memberId":"M1","version":5,"balance":500} (a full replay; the automatic one at version 5 is the same)
cl_lab "snapshot/corrupt?member=M1&balance=999"    # PREDICTED: {"memberId":"M1","version":5,"balance":999}
cl_wallet M1                              # PREDICTED: {"memberId":"M1","balance":999,"version":5}  (the snapshot is trusted)
cl_redeem M1 c-6 900                      # PREDICTED: 201, EV-000006, version 6, balance 99 (it should have been 422 insufficient_points)
cl_balance M1                             # PREDICTED, after the projector caught up: balance -400, asOfVersion 6, stale false
cl_reconcile                              # PREDICTED: consistent false; M1: replayBalance -400, projectionBalance -400, snapshotVersion 5, snapshotBalance 999, ok false,
                                          #   problems: "snapshot balance 999 differs from the replay balance 500 at snapshot version 5"
bash scripts/run-scenario.sh S08-08       # the scripted form up to the heal: 37 assertions (the overdraw itself is not asserted)
```

Root cause. Two. (1) The snapshot content was wrong, and a snapshot is validated only by two cheap checks (its version is between 1 and the head), not by its balance (17 section 8 item 10); the balance check exists only in `ReconciliationService`, which replays every stream and is therefore run on demand (item 13). (2) The writer that builds the NEXT snapshot at an interval uses the current state, which was itself loaded from the bad snapshot, so a corrupted snapshot can be copied forward at version 10 and 15 until someone looks (item 19; `SnapshotService.take`, the explicit action, replays in full and therefore REPLACES it: `takeIgnoresAndReplacesACorruptedSnapshot`). The overdraw is a consequence, not a separate bug: the decision `decideRedeem` was correct for the state it was given.

Mitigation. Delete the snapshot of the member (`cl_lab "snapshot/delete?member=M1"` answers `{"deleted":1}`) or all of them (`member=all`): every answer of `/wallet` is then a full replay and is correct again (`deletingTheSnapshotsChangesNoAnswerBecauseTheyAreOnlyAnOptimisation`). Then repair the BUSINESS damage with a compensating event, never by rewriting history: the member's replayed balance is -400, so the business decision is whether to book an earn of 400 with a clear reason such as `CORRECTION` (the reason regex allows it), or to write the points off. Neither is in the lab; the lab only shows that the log keeps both the mistake and the correction (21 section "What is not built").

Fix. Make the snapshot self-checking before it is trusted (for example store a checksum of the events it summarises, or verify one random member per hour with the replay); build the next snapshot from `fullReplay`, not from the current state; alarm on `snapshot balance differs` from a scheduled reconcile restricted to snapshotted members.

Prevention. Treat every derived store as untrusted input to a decision: a command that moves money (or points) should decide on a full replay, or on a snapshot that was verified, while a read may use the cache. The price is a longer command path, which only a measurement can size (11-PERFORMANCE has the blank table, PREDICTED direction: slower for long streams).

Reproduced by. S08-08 and the tests of the table at the top; the overdraw is PREDICTED from `WalletCommandHandler.handle` and `WalletRules.decideRedeem`.

### INC-03 A client times out and retries the same command (reproduced by S08-03 and S08-10)

Story (ILLUSTRATIVE). A mobile client sends `earn` 100 for `M1` with `commandId` `c-0001`; the server stores `EV-000001`; the gateway drops the response; the client's timeout fires and it retries the SAME body. In the event-sourced app the retry finds the stored command and answers 200 with the original body and the header `Idempotent-Replay: true`: nothing is appended. On the CRUD baseline `commandId` is validated and ignored (flaw 1 of `CrudFlawTest`): the second request earns 100 again and the balance is 200. A second story is the client bug: it generates a NEW `commandId` for every attempt, so the retry is a new command and earns twice on BOTH apps.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Sat 09:00:00 | `POST /api/v1/members/M1/earn` `c-0001` 100: stored as `EV-000001`, version 1; the 201 is lost on the way back |
| Sat 09:00:05 | client timeout; retry with the same body |
| Sat 09:00:05 | event-sourced app: 200, `Idempotent-Replay: true`, body identical to the first answer (`EV-000001`, version 1, balance 100) |
| Sat 09:00:05 | baseline: 201, `TX-000002`, balance 200 |

Detection (verify on the Mac).

```bash
# working directory: week-08; lab on; both apps running (bash scripts/start.sh --app eventsourced --lab ; bash scripts/start.sh --app crud --lab)
cl_lab reset
cl_earn M1 c-0001 100                     # PREDICTED: 201, EV-000001, version 1, balance 100
cl_earn M1 c-0001 100                     # PREDICTED: 200, header Idempotent-Replay: true, the SAME body as above
cl_earn M1 c-0001 150                     # PREDICTED: 409 command_conflict (same id, other points)
cl_wallet M1                              # PREDICTED: {"memberId":"M1","balance":100,"version":1}
cl_events M1                              # PREDICTED: exactly one event
# the baseline, same two requests (the lab helper is for the event-sourced app, so use curl against $C):
curl -sS -X POST -H "$H" "$C/lab/reset"; echo
for n in 1 2; do curl -sS -i -X POST "$C/api/v1/members/M1/earn" -H "$J" --data '{"commandId":"c-0001","points":100}'; echo; done
                                          # PREDICTED: two 201 answers (TX-000001, TX-000002), no Idempotent-Replay header
curl -sS "$C/api/v1/members/M1/wallet"; echo      # PREDICTED: balance 200, version 2 (the pinned flaw)
bash scripts/run-scenario.sh S08-03       # 26 assertions: 18 event-sourced, 8 baseline
```

Two details that a reviewer will probe (both pinned by tests). A replay is judged BEFORE the version check: a retry that still carries the old `expectedVersion` (say 3, after the command had already created version 4) is answered 200 with the original body, not 409 (`aReplayStillWorksWithAStaleExpectedVersionBecauseTheReplayCheckComesFirst`). A replay answers the balance AT the original version, not today's: a replay of `c-0001` after more events still says balance 100 (`aReplayAnswersTheBalanceAtThatVersionNotTheCurrentBalance`). Two concurrent copies of one command: one wins the append and the other receives `Duplicate` from the store and is answered as a replay (`aRaceBetweenLookupAndAppendIsAnsweredAsAReplay`); on PostgreSQL the same decision is made under the advisory lock and, as the last line of defence, by the unique constraint on `(member_id, command_id)` (S08-10: four parallel copies give one 201 and three 200; UNVERIFIED until run, C-14, C-15).

Root cause. A network cannot tell a lost request from a lost response; the only safe client behaviour is "retry with the same key". The server side is idempotent by design (ADR-004); the baseline was built without a key on purpose. The residual risks are on the client (a new id per attempt) and in scope: the key is (member, `commandId`), kept for ever in the event table (17 section 8 item 14), so the same id on two members is two commands, and an id reused for a DIFFERENT command on the same member is a `command_conflict`, which is a client defect, not a server one.

Mitigation. Do not "fix" a doubled earn by deleting the duplicate event (INC-12). Book a compensating redeem with a clear reason and tell the member. Find the client defect (a new id per attempt) by looking at `cl_events M1`: two events with ids that differ and equal points close in time.

Fix. Generate the `commandId` once per user action and persist it with the pending action before the first send; reuse it on every retry. Prevention. A contract test in the client repository: "two sends of one action carry one `commandId`"; alarm on the rate of 200 `Idempotent-Replay` answers (it is a healthy signal in small numbers and a sign of a flaky network in large ones). The retention policy for the dedupe key (when may a key be forgotten?) is an open design question (21 section "What is not built").

Reproduced by. S08-03 and the tests of the table at the top.

### INC-04 A bad upcaster changes what old events mean (the safe path is reproduced by S08-09; the bad one is PREDICTED)

Story (ILLUSTRATIVE). `M1`'s history holds two current-schema events and two legacy rows written by an old release: a v1 `PointsEarned {"points":50}` and a v1 `PointsRedeemed {"amount":20}` (the lab writes exactly these through `POST /lab/append-legacy`). The correct upcast chain gives them the reason `LEGACY` and renames `amount` to `points`; the stored rows never change. A fictional developer believes legacy amounts were stored in tenths and changes `upcastV1ToV2` to multiply them by 10. Every field still passes the checks (the exact field set, an integral number, the range 1..1000000), so nothing is refused: the old events silently mean something else.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Mon 11:00 | the faulty `EventSerde` is deployed; the read model already holds balance 100 for `M1` (100 - 30 + 50 - 20) from the old code |
| Mon 11:05 | `cl_wallet M1` answers balance 370 version 4 (100 - 30 + 500 - 200) because `/wallet` replays through the new upcaster; `cl_balance M1` still says 100, `stale` false |
| Mon 11:30 | support sees two different balances for one member; `cl_reconcile` flags `projection balance 100 differs from the replay balance 370 at head version 4` |
| Mon 11:45 | someone runs `POST /lab/projection/rebuild`: the read model is rebuilt through the bad upcaster and says 370; `cl_reconcile` is now `consistent` true |
| Mon 13:00 | the deploy is rolled back; the wallet is 100 again at once (the rows were never touched); a second rebuild makes the read model 100 again |

Detection (verify on the Mac). The correct chain, which is what the lab ships:

```bash
# working directory: week-08; lab on
cl_lab reset
cl_earn M1 c-0001 100 ; cl_redeem M1 c-0002 30                 # PREDICTED: versions 1 and 2, balance 70
cl_lab "append-legacy?member=M1&type=PointsEarned&amount=50"    # PREDICTED: 201 {"eventId":"EV-000003","version":3,"schemaVersion":1}
cl_lab "append-legacy?member=M1&type=PointsRedeemed&amount=20"  # PREDICTED: 201 {"eventId":"EV-000004","version":4,"schemaVersion":1}
cl_events M1                              # PREDICTED: positions 3 and 4 keep "schemaVersion":1 and the raw payloads {"points":50} and {"amount":20}
cl_wallet M1                              # PREDICTED: balance 100, version 4
cl_history M1                             # PREDICTED: entries 3 and 4 with "reason":"LEGACY", balanceAfter 120 and 100
cl_lab projection/rebuild                 # PREDICTED: {"replayed":4,"members":1}; the stored rows are unchanged, balance still 100
bash scripts/run-scenario.sh S08-09       # 30 assertions
```

The bad chain cannot be shipped in the lab (it would have to change `EventSerde`, which no script does), so the narrative above is PREDICTED from `EventSerde.upcastV1ToV2`, `WalletQueryService.replayFrom`, `ProjectionService.applyLocked` and `ReconciliationService.reconcileMember`, all of which call the same `EventSerde.toDomain`.

Root cause. (1) A semantic change to an upcaster that no test pinned: `EventSerdePlainTest` pins the CORRECT mapping (`upcastV1EarnedGetsTheReasonLegacy`, `upcastV1RedeemedRenamesAmountToPointsAndGetsTheReasonLegacy`), so the change would turn those tests red; the story needs the developer to have changed the test with the code. (2) The structural lesson, the one a reviewer must hear: reconciliation compares derived data with a replay that uses the SAME serde, so after a rebuild with the bad code the report is green. A consistency check proves "derived equals source as interpreted today", never "the interpretation is right". The only defences are golden tests on the mapping, review, and the fact that the rows are untouched.

Mitigation. Roll the code back first; do not rebuild with the bad code, and if someone did, rebuild again after the rollback. This is the benefit of upcasting on read over migrating rows (21 section "Schema evolution beyond v1"): the damage is in the interpretation, not in the data, so a rollback heals it completely. During the window, commands decided on the wrong balance (a redeem allowed or refused against 370 instead of 100) are the real damage and must be listed from `cl_events` by `recordedAt` and decided one by one.

Fix. A golden file of real legacy payloads with their expected current-schema values, checked in and never edited together with the upcaster in one commit; a review rule that a change to `EventSerde` needs a second reviewer from the data owners. Prevention. Before an upcaster change, run the new code on a COPY of the event store and compare the full-replay balance of every member with the old code's (a drill that needs the jdbc mode and a second database, NOT built).

Reproduced by. S08-09 for the correct chain; INC-04's bad chain is PREDICTED.

### INC-05 "I earned points and my balance did not change" (the read-your-write complaint; known defect 18, OPEN by design; reproduced by S08-05)

Story (ILLUSTRATIVE). A member earns 100 points in the app; the app then loads the "my points" screen, which reads `/balance`. The screen shows the old balance, and the "history" screen has no new row. A minute later everything is right. Support files the ticket "points missing". Nothing is missing: the write was durable in the event store when the 201 was sent, and the read model is a different, asynchronous copy. The body of every `/balance` and `/history` answer says so: `stale` is `asOfVersion < headVersion`.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Sun 18:00:00.0 | `earn` 100 answers 201, version 1, balance 100 (the answer already carries the balance AFTER the event) |
| Sun 18:00:00.1 | the app reads `/balance`: `{"balance":0,"asOfVersion":0,"headVersion":1,"stale":true}` |
| Sun 18:00:00.3 | the worker passes (poll 100 ms by default, PREDICTED lag at most the poll interval plus the pass) |
| Sun 18:01:10 | the member reloads: balance 100, `stale` false; the ticket arrives |

Detection (verify on the Mac; a paused projector is the stand-in for a slow one).

```bash
# working directory: week-08; lab on; automatic projection
cl_lab reset
cl_lab projection/pause                   # PREDICTED: {"paused":true}
cl_earn M1 c-0001 100                     # PREDICTED: 201, version 1, balance 100
cl_wallet M1                              # PREDICTED: {"memberId":"M1","balance":100,"version":1}   (strong: snapshot plus tail, never the read model)
cl_balance M1                             # PREDICTED: {"memberId":"M1","balance":0,"asOfVersion":0,"headVersion":1,"stale":true}
cl_history M1                             # PREDICTED: {"memberId":"M1","asOfVersion":0,"headVersion":1,"stale":true,"entries":[]}
cl_status                                 # PREDICTED: "paused":true,"checkpoint":0,"headPosition":1,"lagEvents":1
cl_lab projection/resume                  # PREDICTED: {"paused":false}; a bounded poll of cl_balance M1 ends with balance 100, asOfVersion 1, stale false
bash scripts/run-scenario.sh S08-05       # 43 assertions, automatic and manual mode
```

Root cause. The design choice, stated in the contract and in ADR-005: commands and strongly consistent reads (`/wallet`) go through the event log; list-shaped reads (`/balance`, `/history`) go through a read model that a pull-based projector fills (ADR-006). The staleness is visible and bounded in theory (lag at most the poll interval plus the processing time, PREDICTED, no measurement) and unbounded in failure (INC-01). The defect is in the CLIENT: it read a derived view right after its own write and treated `stale` as an error or ignored it.

Mitigation. Tell support the rule: `stale` true means "the read side is behind, the write is safe"; ask the member to reload, or read `/wallet`. For the app: show the balance from the 201 body, or read `/wallet` after a write, or poll `/balance` with a bound until `stale` is false or `asOfVersion` is at least the version of the write (the contract suites do exactly this: `awaitProjection`, at most 5 s in 25 ms steps, a failed wait is a test failure that prints the last body).

Fix and prevention. Do NOT make the command wait for the projection: that couples the write path to the slowest reader and breaks when the projector stalls (a PREDICTED trade-off; a measurement would size it). Put the `stale` flag on the screen ("updating") and add a client test for "a write followed by a read shows the write". An alarm on the age of the oldest unprojected event belongs to INC-01.

Reproduced by. S08-05, S08-01 (the story with the bounded wait) and the tests of the table at the top.

### INC-06 The read model disagrees with the events; a rebuild heals it (reproduced by S08-07)

Story (ILLUSTRATIVE). A fictional operator, annoyed by a complaint, "fixes" the member's balance directly in the `wallet_view` table (the lab simulates this with `POST /lab/projection/corrupt`). The habit is a CRUD habit: in a CRUD ledger the balance row IS the truth. Here it is a cache of the events. The edited value looks healthy: `/balance` answers `stale` false because the version is at the head. Worse, the projector never re-reads events beyond the one it is given; it adds the next event's points to ITS previous balance, so the error is carried forward by every later event.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Tue 16:00 | `M1` earned 100 and redeemed 30; the read model says 70 at version 2 |
| Tue 16:05 | an operator overwrites the wallet row with 999; `/history` still sums to 70 |
| Tue 16:10 | a nightly `cl_reconcile` reports `M1` not ok with two problems |
| Tue 16:20 | `POST /lab/projection/rebuild` answers `{"replayed":2,"members":1}`; the next reconcile is `consistent` true |

Detection (verify on the Mac).

```bash
# working directory: week-08; lab on; automatic projection
cl_lab reset
cl_earn M1 c-0001 100 ; cl_redeem M1 c-0002 30             # PREDICTED: versions 1 and 2, balance 70
cl_lab "projection/corrupt?member=M1&balance=999"           # PREDICTED: {"memberId":"M1","balance":999}   (history rows are untouched)
cl_balance M1                             # PREDICTED: balance 999, asOfVersion 2, headVersion 2, stale false   (it LOOKS healthy)
cl_wallet M1                              # PREDICTED: balance 70 version 2   (the strong read disagrees)
cl_reconcile                              # PREDICTED: "consistent":false; M1: replayBalance 70, projectionBalance 999, lagging false, ok false, problems:
                                          #   "projection balance 999 differs from the replay balance 70 at head version 2"
                                          #   "history rows add up to 70 but the projection balance is 999"
cl_lab projection/rebuild                 # PREDICTED: {"replayed":2,"members":1}
cl_reconcile                              # PREDICTED: "consistent":true, M1 ok true, problems []
cl_status                                 # PREDICTED: "rebuilds":1 and "applied" 4 (2 projected, then 2 re-applied by the rebuild: not a count of distinct events, 17 section 8 item 20)
bash scripts/run-scenario.sh S08-07       # 31 assertions: 21 event-sourced, 10 baseline
```

The baseline contrast, to say aloud (the same scenario runs it): after `POST $C/lab/edit-transaction?member=M1&version=1&points=500` (answers `{"memberId":"M1","version":1,"points":500}`) the history row says 500 and the balance row still says 70; `GET $C/lab/consistency` answers `"consistent":false` with a violation that names the member, and NOTHING in the baseline can say which side is right: there is no source of truth to rebuild from (flaw 3, `flaw3AnEditedHistoryRowLeavesTheBalanceAloneAndTheConsistencyCheckFlagsTheDrift`).

Root cause. A derived store was edited by hand. The system tolerates it (the projector refuses to overwrite a history row: the primary key `(member_id, version)` is the last line of defence, and `ReadModelStore.append` refuses a second row with `StoreException`), but it cannot prevent it: in jdbc mode the application role owns the schema and anyone with that role can write the table (17 section 8 item 17 is the same family: the lab trusts its operator).

Mitigation. Rebuild. It clears the read model and the checkpoint under the projector lock and replays the whole event store in position order in batches of `coinledger.projection.batch` (default 100); while it runs, projection and the lab `step` wait for the lock, and `/balance` may be empty or partial and `stale` (17 section 8 item 12). Its cost is O(total events), PREDICTED, with a blank measurement in 11-PERFORMANCE. Run it only after INC-04's check (is the serde right?), because it replays through the CURRENT code.

Fix. Give humans a read-only database role and make the application role the only writer (not built; the compose file creates one application role); route "fix the balance" tickets to a compensating EVENT (INC-12). Prevention. Run `cl_reconcile` on a schedule for a sample of members (it replays every stream for every call, 17 section 8 item 13, so a full run is a lab tool, not a production health check); alarm on `ok` false.

Reproduced by. S08-07 and the tests of the table at the top.

### INC-07 A burst of commands for one member produces 409 `version_conflict` (reproduced by S08-04)

Story (ILLUSTRATIVE). A promotion makes the app fire a redeem for every tap: 12 parallel redeems of 30 against a wallet of 100 for one member. Several of them load the stream at the same version and race to append the next one; the store lets exactly one win per version and reports `Conflict` to the others. The handler, WITHOUT an `expectedVersion`, reloads and decides again, up to 3 attempts in total (`WalletCommandHandler.MAX_ATTEMPTS`); a request that loses three times answers 409 `version_conflict`. Re-deciding on fresh state is what keeps the invariant: at most three redeems succeed (3 x 30 = 90, a fourth would need 120), the rest are 422 `insufficient_points` or 409, the balance never goes below zero and the versions are contiguous.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Wed 20:00:00 | `M1` has 100 points (one earn, version 1) |
| Wed 20:00:01 | 12 redeems of 30 arrive within a few milliseconds |
| Wed 20:00:01 | PREDICTED outcome: between 1 and 3 answers 201, the others 422 or 409; none is a 5xx |
| Wed 20:00:02 | `cl_wallet M1`: balance 10 at version 4 if three succeeded (100 - 90), versions 1..4 contiguous in `cl_events M1` |

Detection (verify on the Mac; how many of the 12 end in 409 is timing dependent, the scenario asserts only the bounds).

```bash
# working directory: week-08; lab on
bash scripts/run-scenario.sh S08-04       # 22 assertions: 9 stale version, 10 parallel redeems, 3 baseline
cl_lab reset
cl_earn M1 c-0100 100 > /dev/null
cl_redeem M1 r-001 30 | head -n 1         # one request; the scenario fires the 12 together behind a barrier file
cl_events M1                              # contiguous versions 1..n, one event per success
cl_reconcile                              # consistent true once the projector caught up
```

A client WITH `expectedVersion` gets no retry: the 409 comes back at once and names the current version in its message. Pinned: `withAnExpectedVersionAConflictGoesBackToTheClientWithoutRetry`, `theRetryIsBoundedAtThreeAttemptsInTotal`, `aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative`, and in the contract suite `staleAndFutureExpectedVersionsAnswer409VersionConflictNamingTheCurrentVersion`.

Root cause. Optimistic concurrency is working as designed (ADR-003): the loser must start again from fresh state. What looks like an incident is a client that treats a 409 as terminal, or that retries with a NEW `commandId` (INC-03). The bound (3 attempts in total) is a choice: unbounded retry would hide hot-stream contention and could spin; the price is that under heavy contention a command without `expectedVersion` can still answer 409 (the contract says so). In jdbc mode there is a second effect: appends are serialised by ONE advisory lock for all members (`pg_advisory_xact_lock(8008)`), a deliberate ceiling of one writer at a time (17 section 8 item 3). ILLUSTRATIVE: if one append transaction takes 2 ms, the ceiling is about 500 appends per second for the whole system; the real figure is a measurement, BLANK in 11-PERFORMANCE.

Mitigation. Retry on 409 with the SAME `commandId` after re-reading `/wallet` (the replay protects against a double effect if the first attempt had in fact succeeded); add jitter. For one very hot member, queue the commands on the client side or per member. Fix. Document in the client SDK: 409 `version_conflict` is "reload and decide again", not "failed". Prevention. A load test with parallel commands for one member in the capacity plan (19-CAPACITY-PLANNING) and an alarm on the 409 rate per member.

Reproduced by. S08-04 and the tests above.

### INC-08 `duplicatesIgnored` is not zero: is something wrong? (a false alarm; reproduced by S08-06)

Story (ILLUSTRATIVE). During a lab session a learner sees `duplicatesIgnored` 4 in `/lab/projection/status` after delivering only three events and files a "duplicate event bug". The counter is right and nothing is broken. `POST /lab/projection/inject` delivers a stored event straight to the projector and does NOT move the checkpoint (`deliverDoesNotMoveTheCheckpoint`); the next ordinary pass reads the same events again after the checkpoint and the projector, which is idempotent per (member, version), ignores each as `DUPLICATE_IGNORED`. That is known and intended (the tests account for it); it looks like a bug only to someone who forgot that inject bypasses the checkpoint.

Worked example (PREDICTED; verify on the Mac). Three events for `M1`, projector paused, then four injects and one step:

```bash
# working directory: week-08; lab on
cl_lab reset ; cl_lab projection/pause
{ cl_earn M1 c-1 10 ; cl_earn M1 c-2 10 ; cl_earn M1 c-3 10 ; } > /dev/null    # EV-000001, EV-000002, EV-000003 stored, nothing projected
cl_lab "projection/inject?eventId=EV-000003"   # PREDICTED: {"eventId":"EV-000003","outcome":"HELD_OUT_OF_ORDER"}   (version 3 skips ahead)
cl_lab "projection/inject?eventId=EV-000001"   # PREDICTED: outcome APPLIED
cl_lab "projection/inject?eventId=EV-000002"   # PREDICTED: outcome APPLIED, and the held EV-000003 drains (applied 3 in total)
cl_lab "projection/inject?eventId=EV-000001"   # PREDICTED: outcome DUPLICATE_IGNORED
cl_status                                      # PREDICTED: checkpoint 0, applied 3, outOfOrderHeld 1, heldNow 0, duplicatesIgnored 1
cl_lab projection/step                         # PREDICTED: {"applied":0,"heldOutOfOrder":0,"duplicatesIgnored":3,"checkpoint":3,"headPosition":3}
cl_status                                      # PREDICTED: duplicatesIgnored 4 (1 + the 3 re-read), applied still 3
cl_balance M1                                  # PREDICTED: balance 30, asOfVersion 3, stale false
cl_reconcile                                   # PREDICTED: consistent true
```

Read the numbers this way: `applied` 3 is the distinct events, `outOfOrderHeld` 1 is the single skip-ahead that was parked, `duplicatesIgnored` 4 is one deliberate duplicate plus the three events re-read by the step. A real incident looks different: `duplicatesIgnored` growing WITHOUT any inject in the session, which means the checkpoint is not advancing (INC-01) or a rebuild is looping (check `rebuilds`). Held events live in memory only: after a restart they are re-read through the checkpoint, which is correct for the poller and wrong only for events that were merely injected (17 section 8 item 12).

Root cause, fix, prevention. A counter that mixes two sources (deliberate injects and checkpoint re-reads) cannot be read without the session history; the fix is documentation and, in a production design, separate counters by source plus an alarm on the DIFFERENCE between delivered and distinct. The projector's idempotency (ADR-007) is the property being shown, and the primary key of the read model is the last line of defence if the version check were ever skipped.

Reproduced by. S08-06 (31 assertions) and the tests of the table at the top.

### INC-09 A restart "loses" every member, and a bad configuration is refused (reproduced by S08-12; S08-10 for the restart on PostgreSQL)

Story (ILLUSTRATIVE). An operator restarts the event-sourced app with `bash scripts/start.sh --app eventsourced --lab` after a laptop sleep and finds an empty wallet list: `GET /api/v1/members` answers `{"members":[]}`. The default storage is `memory`, so the earlier run (started with `--storage jdbc`) kept its events in PostgreSQL, and the new run ignored them. Nothing was deleted: start the app again with `--storage jdbc` and the members are back. The second half of the story: a deploy with a bad setting does not start; the message names the PROPERTY and never a value.

Detection (verify on the Mac).

```bash
# working directory: week-08
cat ".run/eventsourced.storage"            # PREDICTED: memory or jdbc, written by start.sh for the running process
curl -sS "http://127.0.0.1:20801/lab/info" # PREDICTED: {"application":"eventsourced","storage":"memory","projectionMode":"auto","projectionPaused":false,"snapshotEvery":5,"schemaVersion":2,"labEnabled":true}   (lab on)
bash scripts/stop.sh eventsourced          # idempotent
bash scripts/db-up.sh                      # idempotent; needs Docker; reuses .run/db-password; never prints it
bash scripts/start.sh --app eventsourced --storage jdbc --lab    # reads the password from the file and hands it over as CL_DB_PASSWORD only
bash scripts/run-scenario.sh S08-12        # 72 assertions: refusals, lab off, lab on
bash scripts/run-scenario.sh S08-10        # 51 assertions; exits 2 without PostgreSQL
```

The refusals (messages from `StartupChecks`, PREDICTED: they run before any other bean exists, so the failure is one `IllegalStateException` and not an anonymous missing-bean error):

| Bad setting | Message (names the property, never a value) |
|---|---|
| `coinledger.storage` not `memory` or `jdbc` | `coinledger.storage must be memory or jdbc` |
| `coinledger.projection.mode` not `auto` or `manual` | `coinledger.projection.mode must be auto or manual` |
| poll outside 10..5000 | `coinledger.projection.poll-ms must be a number between 10 and 5000` |
| batch outside 1..1000 | `coinledger.projection.batch must be a number between 1 and 1000` |
| snapshot interval outside 0..1000 | `coinledger.snapshot.every must be a number between 0 and 1000` |
| `server.address` not `127.0.0.1` | `server.address must be 127.0.0.1: CoinLedger is a local lab` |
| jdbc with an empty password | `coinledger.storage=jdbc needs the database password in the environment variable CL_DB_PASSWORD` |
| jdbc with a URL that is not loopback PostgreSQL | `coinledger.db.url must be jdbc:postgresql://127.0.0.1:<port>/<database> or jdbc:postgresql://localhost:<port>/<database> (loopback only, no credentials in the URL)` |

Root cause. (1) The safe default (memory, no secret needed) is also the surprising one; the only visible cue is `storage` in `/lab/info` and the file `.run/eventsourced.storage`. (2) `start.sh` validates option values before anything starts (a bad value exits 1 at once), and the JVM refuses the same values from any other route (S08-12 drives 10 JVM refusals directly). The orchestrator effect of a refusal in production (a crash loop with a restart back-off) is PREDICTED and not tested.

Mitigation. Start with the intended storage; read the log (`tail -n 30 ".run/eventsourced.log"`), which `start.sh` also prints on failure. Never "fix" a refusal by weakening the check or by passing the password on the command line (the check exists so that neither is needed). Fix and prevention. Make `storage` part of the readiness report of the deploy; keep the memory default (it is the secure default and the CI default) but print a one-line warning at start in memory mode (an improvement the lab lacks).

Reproduced by. S08-12 for the refusals and the lab guard (72 assertions); S08-10 for the durable restart on PostgreSQL (51 assertions, exit 2 without the database); the orchestrator behaviour is PREDICTED.

### INC-10 PostgreSQL becomes unavailable while the app runs (jdbc mode; PREDICTED, UNVERIFIED; 17 section 8 items 9 and 22)

Story (ILLUSTRATIVE). The database container stops (a laptop sleeps, Docker restarts). The event-sourced app keeps running. `GET /actuator/health` still answers `{"status":"UP"}`, because the database health indicator is switched off on purpose (`management.health.db.enabled=false`: health never depends on the database). Every command and every read that touches a store fails with 500 `internal_error`; the projector fails silently; when the database returns, the app recovers by itself (PREDICTED, UNVERIFIED), and because the checkpoint, the read model and the events are all in PostgreSQL, nothing is lost and nothing is projected twice.

Timeline (ILLUSTRATIVE).

| Time | Event |
|---|---|
| Thu 22:10 | the container stops; `bash scripts/health.sh` still says up |
| Thu 22:11 | a member's `earn` waits about 3 s (the pool's `connectionTimeout` 3000 ms, a pool of at most 10) and answers 500 `internal_error`; the log has `unexpected error` and a `StoreException` whose message names the operation (for example "event append" or "find by command") and never the password |
| Thu 22:11 | `/wallet`, `/balance`, `/history` and `/members` answer 500 too; `/lab/info` still answers (it reads no store) |
| Thu 22:12 | the worker's pass throws on every poll; the failure counter rises and nothing is logged (17 section 8 item 20) |
| Thu 22:30 | the container is started again with the same volume; requests succeed again; `cl_status` shows the checkpoint where it was, then catching up |

Detection and drill (verify on the Mac; Docker needed; a drill, not a scenario: none of the 12 scenarios stops the database).

```bash
# working directory: week-08; jdbc mode running (bash scripts/db-up.sh ; bash scripts/start.sh --app eventsourced --storage jdbc --lab)
bash scripts/db-down.sh                    # removes the container; the data volume coinledger-w08-pgdata is KEPT (no --volumes)
curl -sS -i "http://127.0.0.1:20801/api/v1/members"        # PREDICTED: about 3 s, then 500 {"status":500,"error":"internal_error","message":"..."}
curl -sS "http://127.0.0.1:20801/actuator/health"; echo     # PREDICTED: {"status":"UP"} although the database is gone
bash scripts/db-up.sh                      # same volume, same password file; idempotent
curl -sS "http://127.0.0.1:20801/api/v1/members"; echo      # PREDICTED: the members are back (events were never lost)
```

NEVER use `bash scripts/db-down.sh --volumes` during an incident: it deletes the data volume, that is, every event of the lab.

Root cause. An infrastructure dependency failed; the design translates a connection failure into `StoreException` in `JdbcSupport` (`aConnectionFailureIsAStoreExceptionWithoutThePasswordInItsMessage`, PostgreSQL-gated) and the web layer maps every `StoreException` to a generic 500. The visibility gap is the finding: liveness is UP, there is no readiness check that includes the database, and the projector fails without a log line.

Ambiguous outcome. A command whose connection died mid-transaction may or may not be stored: the client sees 500 either way. The retry with the SAME `commandId` is safe: either it stores the event, or it is a replay of the one that was stored (INC-03); the unique constraint on `(member_id, command_id)` makes a double effect impossible even if the advisory lock were removed (ADR-012, UNVERIFIED until C-14 and C-15 run).

Mitigation. Restore the database; do not restart the app unless it was started while the database was down (the schema script runs at startup, so a start without the database fails, PREDICTED). Fix and prevention. Add a readiness probe that includes a cheap store call; log the first failure of a worker pass; alarm on the 500 rate. Hikari behaviour after the outage (dead connection eviction) is UNVERIFIED.

Reproduced by. Not reproduced; S08-10 shows only the healthy restart.

### INC-11 A gap in the event ids is read as a lost event (jdbc mode; known defects 3 and 24; PREDICTED, no scenario)

Story (ILLUSTRATIVE). An auditor lists `/lab/events` and sees `EV-000041` followed by `EV-000043`. "Where is 42?" The event id is built from the GLOBAL position, and the position comes from the PostgreSQL sequence `event_position_seq`, which is not transactional: if an append transaction takes its number and then rolls back (a connection drop after `nextval`, a failed insert), the number is gone for ever. Nothing is lost: no event ever had that number. In the memory store the counter is taken under the store's lock and the story cannot happen (PREDICTED by reading).

What matters, stated as rules (each is enforced by code, PREDICTED for jdbc):

| Quantity | Gaps allowed? | Why | Where it is checked |
|---|---|---|---|
| global `position` and the id `EV-NNNNNN` | yes | only ordering matters: the projector reads `position > checkpoint`, so a gap is harmless | `JdbcEventStore.readAfter` |
| aggregate `version` per member | NO | the unique constraint `(member_id, version)` plus the expected version make it contiguous; a hole is a corruption | `WalletQueryService.replayFrom` throws `StoreException` ("not contiguous") and `aStreamWithAGapIsAStoreFailureNotASilentWrongBalance` pins it |
| `commandId` of a legacy row | n/a | built as `legacy-` plus head position plus one; with a gap it can differ from the real position (known defect 24) | the contract checks only the prefix |
| ids after `POST /lab/reset` | repeat | the position restarts at 1, so `EV-000001` exists again, a different event | the reset is a lab tool |

Detection. Compare the versions of one member, not the ids: `cl_events M1` must show versions 1..n without a hole. `cl_reconcile` replays every stream and would report an unreadable stream, but it does not look at positions at all. Fix and prevention. Never use the event id as a gapless counter or as a count of events (use the version per member, or count rows); say in the audit documentation that ids are unique, ordered and possibly sparse. Normal concurrency does NOT burn a position: the version conflict is detected under the lock BEFORE `nextval`.

Reproduced by. Not reproduced; `appendAssignsPositionsEventIdsVersionsAndTruncatedTime` (PostgreSQL-gated) shows the normal case.

### INC-12 A support agent asks to delete or correct an event (known defect 6, OPEN; the contrast is S08-07)

Story (ILLUSTRATIVE). Two tickets arrive in one week. (a) "Member `M1` was credited 500 by mistake: delete event `EV-000007`." (b) "A member asks that all data about them be erased." Neither can be done through the application: the `EventStore` port has `append`, reads and `reset` (a lab tool), and no update or delete method; there is no endpoint. A person with database access could issue a `DELETE`, and the narrative below says what that would do (PREDICTED, not run).

| Action done by hand | PREDICTED effect |
|---|---|
| delete the LAST event of a member | the head version falls back; the next command re-uses that version number; the read model is AHEAD of the head, and `cl_reconcile` reports `projection version N is ahead of the event store head N-1`; the audit trail of the mistake is gone |
| delete a MIDDLE event | the stream has a hole: `/wallet`, every command and the projector for that member fail with 500 (`not contiguous`); `cl_reconcile` reports the stream as not replayable |
| edit a payload | the replay changes, the derived data does not: `cl_reconcile` flags the disagreement; the original fact is gone and nothing can say what it was |

The event-sourced way: a compensating event. For ticket (a) book a `redeem` of 500 with a reason such as `CORRECTION` (the reason pattern allows it); the log keeps the mistake, the correction and who asked. Two honest limits: only `PointsEarned` and `PointsRedeemed` exist (no adjustment or reversal type, so the vocabulary is thin), and the domain refuses a negative balance, so if the member already spent the points the correcting `redeem` answers 422 `insufficient_points`: the business must decide (write it off, or allow a negative adjustment, which the lab does not model). Ticket (b) cannot be solved by deletion: immutable events are the design (ADR-002), and the lab builds neither crypto-shredding (a per-member key whose deletion makes the payloads unreadable) nor a redaction event (known defect 6). Whether either would satisfy a legal requirement is NOT claimed here: the design makes a crypto-shredding or redaction approach POSSIBLE; the decision and its assessment belong to the privacy owner.

The baseline contrast, to say aloud: `POST $C/lab/edit-transaction?member=M1&version=1&points=500` rewrites a history row silently and leaves the balance alone (flaw 3), so a CRUD ledger makes "fix it in the database" EASY and the evidence of the fix impossible; the event store makes it HARD and keeps the evidence. That is the audit trade, and it is a cost when the requirement is erasure (ADR-016, [adr/ADR-016-when-not-to-use-event-sourcing.md](adr/ADR-016-when-not-to-use-event-sourcing.md)).

Reproduced by. S08-07 for the baseline half; the erasure design is not built.

### INC-13 Lab surprises: a reset that races a command, a flag value `yes`, a 19-digit `asOfVersion` (known defects 21, 25, 26; PREDICTED)

Three small cases that look like incidents and are lab behaviour.

| Case | What happens (PREDICTED from the code) | Rule |
|---|---|---|
| `POST /lab/reset` while a command is in flight | the reset pauses the worker (a bounded wait of 2 s for a running pass), then clears the events, snapshots, read model and checkpoint inside the projector critical section; commands do NOT take the projector lock, so a command racing the reset may land on either side of it (an event in the new world, or a snapshot of the old world) (known defect 21) | the lab is for ONE operator; reset only when nothing else is writing; after a reset read `cl_info` and `cl_status` |
| the property `coinledger.lab.enabled` is set to `yes` instead of `true` | `LabController` is conditional on the string `true`, so it is absent; `LabGuardFilter` reads the flag through the Boolean binder, so it lets the request pass; every `/lab/**` path then answers 404 `not_found`, exactly like the flag off (known defect 26) | `start.sh --lab` always passes `true`; use only `true` or `false` |
| `GET /wallet?asOfVersion=` with a purely numeric value of 19 or more digits | answers 400 `invalid_request` instead of 404 `version_not_found` (the query accepts at most 18 digits, known defect 25); 18 digits that exceed the head answer 404 `version_not_found` | a client must treat both as "not that version" |

The guard itself (what answers what; pinned by `labPostNeedsTheLabHeaderAndLabGetDoesNot`, `LabGuardPlainTest` and `EventSourcedLabOffTest`):

| Request | Flag off | Flag on |
|---|---|---|
| any method on `/lab/**` | 404 `not_found`, BEFORE the guard | continues |
| `Host` other than `127.0.0.1:20801` or `localhost:20801` | 404 (flag first) | 403 `forbidden_host` |
| POST without `X-CoinLedger-Lab: 1` | 404 | 400 `lab_header_required` |
| GET with a good Host | 404 | 200 |

The guard blunts a browser attack (a web page cannot set the custom header without a preflight that nothing answers); it is NOT authentication: any local process can write events (17 section 8 item 5, [adr/ADR-014-lab-guard-host-header-and-custom-header.md](adr/ADR-014-lab-guard-host-header-and-custom-header.md)).

Reproduced by. S08-12 (guard and flag part); the three edge cases are PREDICTED.

## 4. Blameless post-incident review template

| Section | Content |
|---|---|
| Summary | one paragraph: member effect, duration, detection, resolution |
| Impact | members affected, commands answered 5xx or 409, derived reads wrong or stale, events that should not exist (from `cl_events`, `cl_reconcile`, not from memory) |
| Timeline | UTC times of: first symptom, detection, first action, mitigation, resolution |
| Detection | who or what noticed, and how long after the first symptom (a customer is the worst answer; the stall of INC-01 has no alarm in the lab) |
| Root cause | the mechanism, naming the code path (class and method) and the condition that triggered it |
| Contributing factors | what made it hard to see (for example: the worker failure counter is not exposed and nothing logs the failure) |
| What went well | guards, tests and design properties that worked (for example: the events were intact, a rollback of the upcaster healed everything) |
| Fixes | with owner and date; each fix names the test or rule that will keep it fixed; a data fix is a COMPENSATING event, never an edit |
| Open items | the known defect numbers of 17 section 8 that remain OPEN |
| Evidence kept | the captured outputs of `cl_info`, `cl_status`, `cl_reconcile`, `cl_events`, stored privately; never the database password, never `docker inspect` output |

## 5. Blank incident log (fill in when a scenario or a drill is run on the Mac)

| Incident | Scenario run | Date | Exit code | Assertions passed / total | Matches the narrative? | Notes |
|---|---|---|---|---|---|---|
| INC-01 (B and C) | S08-05 | | | / 43 | | |
| INC-02 | S08-08 | | | / 37 | | |
| INC-03 | S08-03 (and S08-10 for PostgreSQL) | | | / 26 (and / 51) | | |
| INC-04 (safe path) | S08-09 | | | / 30 | | |
| INC-05 | S08-05, S08-01 | | | / 43, / 38 | | |
| INC-06 | S08-07 | | | / 31 | | |
| INC-07 | S08-04 | | | / 22 | | |
| INC-08 | S08-06 | | | / 31 | | |
| INC-09 | S08-12, S08-10 | | | / 72, / 51 | | |
| INC-10 | none (drill of this document) | | | n/a | | |
| INC-11 | none | | | n/a | | |
| INC-12 | S08-07 (baseline half) | | | / 31 | | |
| INC-13 | S08-12 (guard and flag part) | | | / 72 | | |

## 6. Defects and doubts found while writing this document (not in 17 section 8 at the time of writing)

1. `LabController.events` parses every stored payload with `ApiJson.parseObject`, the request-body reader. One stored row whose payload is not a JSON object (the poison row of INC-01 in its worst form) would make the whole `GET /lab/events` answer 400 `invalid_request`, which hides the very row a responder needs. PREDICTED by reading; no test covers it.
2. The failure counters are written and never read: `SnapshotService.failures()` and `ProjectionWorker.failures()` are not used by any web class, so neither a swallowed snapshot save (17 section 8 item 10 says "counted") nor a failed worker pass (item 20) is observable; and the only logger in the application is in `ApiExceptionHandler`, so neither is logged either. INC-01 and INC-10 depend on this.
3. The test name `anUnreadableEventFailsTheRebuildLoudly` in `WalletQueryServicePlainTest` asserts that `currentState` throws `UnknownEventException`; it does not exercise a projection rebuild (that is `aFailingEventStopsThePassButTheCheckpointKeepsTheDeliveredPrefix` for a step). The name promises more than the body proves.
4. A member whose stream holds an unreadable event answers 500 `internal_error` on every command and read, the same code as an infrastructure fault; a client cannot tell a poisoned member from an outage. A dedicated error code is a contract change and is not proposed here, only recorded.
5. The projector's failure policy (stop at the first undeliverable event, retry for ever, one global checkpoint) means one bad row stalls every member (head-of-line blocking). It is the correct, safe policy for an unreadable fact and an availability gap at the same time; the documents of Week 08 should say both (ADR-006, ADR-007).
6. `/actuator/health` is UP while PostgreSQL is down by configuration (`management.health.db.enabled=false`); there is no readiness endpoint that includes the database or the projector lag.
7. Memory is the default storage and the start prints no warning, so a restart without `--storage jdbc` looks like data loss (INC-09).

## 7. What this document does not claim

No incident was reproduced on a running system; no time, count or duration is a measurement; no claim is made that event sourcing avoids incidents (it changes their shape: a lost update becomes a visible stale read, a silent edit becomes a durable fact that needs a compensating event, and a stuck derived view becomes a global stall with one bad row). Real-world causes (a bug, an outage, a network partition, a person with database access) are simulated by the lab endpoints (`pause`, `inject`, `corrupt`, `append-legacy`) and are more regular than reality. No statement here about audit, privacy or erasure is a statement that a regulation is or is not met; the design makes certain things possible and the lab does not build them (17 section 8 item 6). Predicted behaviour of PostgreSQL, Hikari and Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 is UNVERIFIED until checks C-01, C-03, C-14 and C-15 have run (17-VERIFICATION.md).
