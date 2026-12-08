# 10 Testing strategy (CoinLedger: event-sourced wallet and CRUD baseline)

Status: GENERATED / NOT EXECUTED. No test of Week 08 was compiled or run: not by the generator, not by the reviewers, not by the author of this document. Every outcome below is PREDICTED. Every number that is a COUNT was obtained by reading the files (RECOUNTED: `@Test` declarations per class, grepped and cross-read, see section 12); every number that would be a measurement (run time, surefire summary of a real run, coverage) is BLANK or labelled PREDICTED, ESTIMATE or UNVERIFIED. Commands that depend on macOS, Maven resolution, build-helper-maven-plugin 3.6.0, the PostgreSQL JDBC driver, Docker or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac" and tied to the checks of [17-VERIFICATION.md](17-VERIFICATION.md) (C-01 .. C-20; defects cited as "17 section 8 item N").

Related: [09-SCENARIOS.md](09-SCENARIOS.md), [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), [06b-SOURCE-LISTING-TEST.md](06b-SOURCE-LISTING-TEST.md), [08-RUNBOOK.md](08-RUNBOOK.md), [02-SETUP.md](02-SETUP.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [12-SECURITY.md](12-SECURITY.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [ADR-015](adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md), [ADR-001](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).

## Contents

1. Strategy: what each kind of test is for, and the naming rules
2. The numbers: per app, own and with the contract suites
3. The test pyramid of each app
4. The shared contract suites and how they are compiled into each app
5. Test classes of the event-sourced app
6. Test classes of the CRUD baseline
7. The PostgreSQL-gated tests
8. The dependency rule test (no ArchUnit)
9. Helper classes
10. Running the tests: selectors, the summary line, Spring contexts
11. How to write a new test (given-when-then over events)
12. Recounting on the Mac (check C-19)
13. What is not tested
14. Results (blank)

## 1. Strategy: what each kind of test is for, and the naming rules

Event-sourced code has a testing advantage that the lab uses on purpose: a decision is a pure function from (state, command) to an event or an exception, and state is a pure fold of events. So most of the behaviour can be tested GIVEN a history of events, WHEN a command arrives, THEN an event is appended or an exception is thrown, with no web server and no database ([ADR-015](adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md)). The pyramid below follows from that.

| Kind | What it proves | Needs | Class name rule |
|---|---|---|---|
| plain unit and given-when-then tests | domain rules, the aggregate fold, the upcast chain, command handling over a fake or the in-memory store, query rebuild (snapshot plus tail equals full replay), the projector (order, duplicate, held, rebuild, counters), reconciliation, the snapshot policy, the in-memory adapters, strict JSON, error mapping, the lab guard decisions, the startup rules, the dependency rule | JUnit only. NO `org.springframework` import, NO Spring context, NO socket, NO database; in-memory adapters are allowed | `*PlainTest` |
| adapter tests against a real database | the JDBC adapters: unique constraints, the advisory lock, translation of unique violations, positions, reset, the schema script | PostgreSQL 16 on 127.0.0.1:20805 AND the environment variable `CL_DB_PASSWORD`; otherwise SKIPPED by a JUnit assumption | `*AdapterTest` (storage level, no Spring) |
| Spring-context database test | the whole event-sourced app on PostgreSQL through HTTP | the same gate, plus a Spring context | `*JdbcBehaviourTest` |
| Spring-context behaviour tests | the app started on a random port, driven only through HTTP and the lab endpoints | a Spring context; no database in memory mode | `EventSourcedBehaviourTest`, `EventSourcedLabOffTest`, `CrudFlawTest`, `CrudLabOffTest`; they must NOT end with `PlainTest` |
| contract test classes | run the shared black-box suites against a started app | a Spring context | `EventSourcedContractTest` (extends `EventSourcingContract`, which extends `LedgerContract`), `CrudContractTest` (extends `LedgerContract`) |
| scenarios (not unit tests) | the same properties against the packaged jars, restarts and refusals | the scripts of [09-SCENARIOS.md](09-SCENARIOS.md) | n/a |

Why the split is by NAME: `scripts/test.sh --tests '*PlainTest'` selects exactly the tests that need nothing but a JDK (check C-18), and the database-gated classes are selectable by `'*AdapterTest,*JdbcBehaviourTest'`. A test that starts Spring or opens a port but ends in `PlainTest` is a classification mistake and a defect of the docs (C-18 would catch it by the count). Conversely a class that must not be a plain test must not carry the suffix.

Further rules the tests follow (read from the files, not just promised):

1. No sleeping to decide an outcome. The in-process projector is driven by hand (`manual` mode and `POST /lab/projection/step`), by `runOnceWith...` hooks and by the worker's own iteration hook with a bounded wait; the contract suites poll with a bound (5 s, 25 ms steps) and a failed wait is a test failure that prints the last body. Every parallel test uses a barrier or latch and a `@Timeout`.
2. Every test is independent: a `@BeforeEach` resets the lab (`POST /lab/reset`) or builds a fresh object; no test depends on the order of another.
3. Message texts are free; the contract compares status and `error` only, and the three-field order of the error body.
4. A refusal message must name the property and never the value; `StartupChecksPlainTest.refusalMessagesNameThePropertyAndNeverEchoTheValue` and `LabGuardPlainTest` pin it. The password-looking strings in the tests are random per-run markers or the shape of a variable name, never a credential.
5. The baseline's flaws are PINNED, not fixed: `CrudFlawTest` and `LedgerServicePlainTest` assert the bad behaviour (a repeated command earns twice, a stale version is accepted, an edited history row leaves the balance alone). A failure of those tests means the baseline was "improved", which would void the comparison (check C-16).
6. Tests may use the Java 21 JDK and Jackson 3 (`tools.jackson.*`); there is no Mockito (hand-written fakes), no ArchUnit, no Testcontainers (the database is the one of `scripts/db-up.sh`).

## 2. The numbers: per app, own and with the contract suites

All counts are RECOUNTED by reading: a test is a method annotated `@Test`; the grep found no `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory`, `@Disabled` or `@Nested` anywhere in Week 08, so one declaration is one execution. They agree with the figures given to the author of this document (own total 362; contract suites 75; 437 distinct declared; 480 with the suites counted once per app that runs them); there is no difference.

| Item | Event-sourced app | CRUD baseline | Total |
|---|---|---|---|
| own declared `@Test` (excluding the shared suites) | 314 | 48 | 362 |
| shared `LedgerContract` (43 declared once under `contract/`), executed per app | 43 | 43 | 86 executions |
| shared `EventSourcingContract` (32 declared once, extends `LedgerContract`), executed in the event-sourced app only | 32 | 0 | 32 executions |
| executed per app by `scripts/test.sh` (own plus the suites run) | 389 = 314 + 43 + 32 | 91 = 48 + 43 | 480 |
| distinct declared `@Test` methods | 314 + 48 + 75 (the contract suites counted once) = 437 | | 437 |
| plain tests (`*PlainTest`) | 243 | 34 | 277 |
| PostgreSQL-gated (25 adapter tests + 5 `EventSourcedJdbcBehaviourTest`) | 30 | 0 | 30 |
| Spring-context own tests | 46 | 14 | 60 |
| test source files (Java) | 33 (24 test classes plus 9 helpers) | 7 | plus 4 shared files under `contract/` |

Arithmetic: event-sourced own 314 = domain 27 + application 142 + adapters memory 22 + adapters jdbc 25 + web 26 + config 11 + architecture 15 + Spring 46. CRUD own 48 = plain 34 (16 + 2 + 7 + 9) + Spring 14 (10 + 4). 362 + 75 = 437. 314 + 75 = 389 and 48 + 43 = 91, so 389 + 91 = 480 executions when the suites run in every app that extends them.

PREDICTED surefire summary lines of a default run WITHOUT the database (nothing exported, no PostgreSQL; verify on the Mac, C-19):

| Command (from `week-08`) | PREDICTED summary line | Why |
|---|---|---|
| `bash scripts/test.sh eventsourced` | `app=eventsourced tests_run=389 failures=0 errors=0 skipped=30` | 359 tests run and 30 gated tests are skipped. UNVERIFIED how Surefire reports a CLASS-level assumption abort (see the note below the table) |
| `bash scripts/test.sh crud` | `app=crud tests_run=91 failures=0 errors=0 skipped=0` | no database tests in the baseline |
| `bash scripts/test.sh all` | `total tests_run=480 failures=0 errors=0 skipped=30` | |
| `bash scripts/test.sh eventsourced --with-db` | `app=eventsourced tests_run=389 failures=0 errors=0 skipped=0` | the database is up and `.run/db-password` exists; `test.sh` hands the password to the Maven process through the environment only |
| `bash scripts/test.sh eventsourced --tests '*PlainTest'` | `tests_run=243` | |
| `bash scripts/test.sh crud --tests '*PlainTest'` | `tests_run=34` | |
| `bash scripts/test.sh eventsourced --tests '*AdapterTest,*JdbcBehaviourTest'` | `tests_run=30 skipped=30` without the database, `skipped=0` with `--with-db` | |
| `bash scripts/test.sh crud --tests CrudFlawTest` | `tests_run=10` | |

Note on skipped counts (UNVERIFIED, part of check C-19): all four database classes skip themselves in a static `@BeforeAll` through `DbGate.require()` (a JUnit `Assumptions.assumeTrue`). JUnit marks the CLASS as aborted; whether Surefire then reports the 30 individual tests as skipped (the PREDICTED 389 / 30), reports one skipped entry per class (then `skipped` would be 4 and `tests_run` smaller), or reports them differently, is a property of the Surefire and JUnit versions managed by Boot 4.0.0 that the author could not check. The own and distinct counts do not depend on it; the executed and skipped columns do. Record the actual and the reason in [17-VERIFICATION.md](17-VERIFICATION.md) section 6 and correct the documents, not the expected number, if it differs.

## 3. The test pyramid of each app

```mermaid
flowchart TB
    subgraph ES["Event-sourced app: 314 own tests (389 executed with the suites)"]
        direction TB
        E4["Contract suites over HTTP: LedgerContract 43 + EventSourcingContract 32 = 75 (EventSourcedContractTest, auto projection, SIMULATED random-port server)"]
        E3["Spring-context behaviour: EventSourcedBehaviourTest 36, EventSourcedLabOffTest 5, EventSourcedJdbcBehaviourTest 5 (PostgreSQL-gated)"]
        E2["Adapter tests: in-memory 22 plain, JDBC 25 gated on a real PostgreSQL 16 (SIMULATED lab database)"]
        E1["Plain tests: domain 27, application 142, web 26, config 11, architecture 15 = 221"]
        E1 --> E2 --> E3 --> E4
    end
    subgraph CR["CRUD baseline: 48 own tests (91 executed with the suite)"]
        direction TB
        C3["Contract suite over HTTP: LedgerContract 43 (CrudContractTest)"]
        C2["Spring-context: CrudFlawTest 10, CrudLabOffTest 4"]
        C1["Plain tests: LedgerService 16, ApiJson 9, LabGuard 7, StartupChecks 2 = 34"]
        C1 --> C2 --> C3
    end
```

| Layer | Event-sourced app | CRUD baseline | Speed (PREDICTED direction, not measured) | Determinism |
|---|---|---|---|---|
| plain, domain and application | 169 (27 + 142) | 16 (service) | milliseconds each (ESTIMATE) | no I/O, no threads except the bounded worker and concurrency tests |
| plain, adapters (memory) | 22 | none (the repository is tested through the service) | milliseconds | in-memory, one lock per store |
| plain, web, config, architecture | 52 (26 + 11 + 15) | 18 (9 + 2 + 7) | milliseconds; the architecture test reads the source tree | no Spring |
| database adapter tests | 25 (gated) | 0 | tens to hundreds of milliseconds each against a local container (ESTIMATE) | depends on PostgreSQL; empties the tables of schema `coinledger` |
| Spring-context behaviour | 46 (36 + 5 + 5 gated) | 14 | seconds per context start, then milliseconds per request (ESTIMATE) | random port, manual projection, no sleeps |
| shared contract suites | 75 | 43 | seconds (contexts are cached) | polls with a bound; parallel tests use latches |

The shape is a pyramid by design: 221 of the 314 event-sourced own tests are plain. The baseline is mostly plain and flaw-pinning. No claim is made that either suite is faster than the other; the event-sourced app has a larger suite because it has more behaviour (projector, snapshots, upcasting, reconcile, two adapters).

## 4. The shared contract suites and how they are compiled into each app

The four files of `contract/src/test/java/com/senior/coinledger/contract/` have no pom of their own and no Spring import (only JUnit, the JDK and Jackson 3): [`ContractClient`](../contract/src/test/java/com/senior/coinledger/contract/ContractClient.java) (HTTP over `java.net.http`: `get`, `post`, `send`, `Response(status, body, headers)`), [`Json`](../contract/src/test/java/com/senior/coinledger/contract/Json.java) (`tree`, `text`, `str`, `num`, `bool`, `names`), the abstract [`LedgerContract`](../contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java) (43 tests, both apps) and the abstract [`EventSourcingContract`](../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java) (32 tests, extends `LedgerContract`, event-sourced app only).

Both `apps/*/pom.xml` add `${project.basedir}/../../contract/src/test/java` as an extra test source root with `build-helper-maven-plugin` 3.6.0 in the phase `generate-test-sources` (UNVERIFIED, C-02; 17 section 8 item 8: the builds stay independent, but the shared folder is a coupling point). The concrete subclass of each app supplies `baseUrl()` and `expectedApplication()` and starts the app: `EventSourcedContractTest` (properties `coinledger.lab.enabled=true`, `coinledger.projection.mode=auto`, `coinledger.projection.poll-ms=20`, `coinledger.snapshot.every=5`) and `CrudContractTest` (`coinledger.lab.enabled=true`), both with `SpringBootTest.WebEnvironment.RANDOM_PORT`. The suites require `projection.mode=auto` (they poll `/balance` until `asOfVersion >= N` and `stale` is false, at most about 5 s in 25 ms steps; a timeout fails with the last body). Every test starts from an empty ledger: the `@BeforeEach` calls `POST /lab/reset` with the lab header (which also clears the paused flag, so a failed test cannot leave the projector paused for the next one).

What is deliberately NOT in `LedgerContract`, because the apps differ by design: command replay and `command_conflict`, `version_conflict`, projection control, snapshots, time travel, upcasting (all in `EventSourcingContract`); the pinned flaws (in `CrudFlawTest`); the lab guard with a foreign Host (a restricted header that `java.net.http` cannot send; covered by the plain `LabGuardPlainTest` and by S08-02/S08-12) and the lab-off 404 (the apps' own `*LabOffTest`, because one Spring context has one property set).

### 4.1 `LedgerContract` (43 tests; run in the event-sourced app and in the baseline)

The group letters are this document's own grouping of the declared methods (counted by reading; they sum to 43) and are not names in the code.

| Group | Tests | Behaviour pinned |
|---|---|---|
| L1 story and queries | 9: `healthAnswersUpAndApiBodiesAreJson`, `earnThenRedeemAnswersTheExactBodiesInContractOrder`, `walletIsStronglyConsistentWithoutWaiting`, `balanceCatchesUpToTheStoryAndIsNotStale`, `historyListsBothEntriesInVersionOrderWithBalanceAfter`, `sevenCommandsKeepEveryBalanceAfterAndTheWalletInStep`, `customReasonsAreKeptInTheHistory`, `membersAreListedSortedByNumericIdThenText`, `membersListIsEmptyBeforeAnyEvent` | the standard story with the exact bodies (EV or TX ids by pattern `^(EV|TX)-[0-9]{6}$`), strong wallet versus polled read model, history order and `balanceAfter`, `/members` order |
| L2 points, balance and command rules | 9: `pointsBoundariesOneAndOneMillionAreAccepted`, `pointsOutsideTheRangeAnswer422InvalidPointsForEarnAndRedeem`, `redeemForAnUnknownMemberAnswers404AndCreatesNothing`, `insufficientPointsAnswers422AndChangesNothing`, `theWholeBalanceCanBeRedeemedAndThenNothingIsLeft`, `aRejectedCommandIsNotRememberedSoItsCommandIdCanBeUsedAgain`, `theSameCommandIdOnTwoMembersIsTwoCommands`, `expectedVersionOfTheRightValueIsAccepted`, `commandIdsAndReasonsOfAllowedShapesAreAccepted` | 1..1000000, 422 `invalid_points`, 404 `member_not_found`, 422 `insufficient_points`, a rejected command leaves no trace, the dedupe key is per member |
| L3 strict reading: 415 and 400 | 16: `nonJsonMediaTypeAnswers415`, `jsonContentTypeWithUtf8CharsetIsAccepted`, `malformedJsonAnswers400InvalidRequest`, `trailingTokenAnswers400InvalidRequest`, `duplicatePropertyAnswers400InvalidRequest`, `unknownFieldAnswers400InvalidRequest`, `wronglyTypedPointsAnswer400InvalidRequest`, `pointsBeyondTheRangeOfALongAnswer400InvalidRequest`, `missingRequiredFieldAnswers400InvalidRequest`, `emptyAndNonObjectBodiesAnswer400InvalidRequest`, `bodiesAbove16KiBAnswer400InvalidRequest`, `commandIdsThatDoNotMatchTheirPatternAnswer400InvalidRequest`, `reasonsThatDoNotMatchTheirPatternAnswer400InvalidRequest`, `expectedVersionThatIsNotANonNegativeIntAnswers400InvalidRequest`, `memberIdsThatDoNotMatchTheirPatternAnswer400OnCommands`, `shapeErrorsAreJudgedBeforeTheBusinessRules` | media type, strict JSON, id and reason patterns, the 16 KiB cap, the ORDER of checks (shape before points before member) |
| L4 404, 405 and body shape | 5: `unknownMemberOnEveryQueryAnswers404MemberNotFound`, `unknownPathAnswers404NotFound`, `wrongMethodAnswers405MethodNotAllowed`, `everyErrorBodyHasExactlyStatusErrorMessageInOrder`, `queryBodiesKeepTheContractFieldOrderInTheRawText` | the three-field error body and the field order of every query body in the raw text (17 section 8 item 23) |
| L5 time travel, concurrency, lab | 4: `asOfVersionIsSupportedByTheEventSourcedAppAndNotSupportedByTheBaseline`, `twelveParallelRedeemsOfThirtyFromOneHundredKeepTheBalanceNonNegative`, `labInfoNamesTheApplicationAndHasThePinnedShape`, `labResetClearsEverythingAndLetsEarlierCommandIdsBeUsedAgain` | the branch on `expectedApplication()` where the apps differ by design (200 versus 501, `EV-` versus `TX-` ids), the 12-redeem race (latch, `@Timeout(90)`), the lab info shape, the reset |

9 + 9 + 16 + 5 + 4 = 43.

### 4.2 `EventSourcingContract` (32 tests; event-sourced app only)

| Group | Tests | Behaviour pinned |
|---|---|---|
| E1 replay and conflict | 4: `aDuplicateCommandReplaysWith200TheSameBodyAndTheReplayHeader`, `aReplayAnswersTheBalanceAtThatVersionNotTheCurrentBalance`, `aReplayIsJudgedBeforeTheVersionCheckAndBeforeTheDomainRule`, `theSameCommandIdWithOtherPointsOrAnotherTypeAnswers409CommandConflict` | 200 with `Idempotent-Replay: true` and the original body, one event, 409 `command_conflict` |
| E2 version, ids and concurrency | 6: `staleAndFutureExpectedVersionsAnswer409VersionConflictNamingTheCurrentVersion`, `expectedVersionIsJudgedAfterTheMemberLookupAndBeforeTheDomainRule`, `parallelRedeemsWithoutExpectedVersionKeepTheInvariantAndContiguousVersionsInTheStore`, `theStoryGetsTheFixtureEventIdsOfTheEventStore`, `parallelDuplicateCommandsAppendExactlyOneEvent`, `parallelWritersWithTheSameExpectedVersionLetExactlyOneWin` | 409 `version_conflict`, the order of checks, three barrier tests (`@Timeout(90)`), `EV-000001` and `EV-000002` |
| E3 time travel | 2: `timeTravelAnswersTheWalletAsOfEveryVersion`, `asOfVersionRejectsBadValuesAndUnknownMembers` | `asOfVersion` 0, 1, 2, above head (404 `version_not_found`), a bad value (400), unknown member (404); the 18-digit cap of 17 section 8 item 25 is a limit, not asserted |
| E4 raw events and upcasting | 5: `labEventsShowTheRawStoredPayloadsWithSchemaVersions`, `labEventsCanBeFilteredByMemberAndRejectBadIds`, `legacyEventsAreUpcastOnReadAndStayRawInTheStore`, `appendLegacyValidatesItsParameters`, `replayOfALegacyCommandAnswersFromTheUpcastEvent` | the raw v1 row keeps `schemaVersion` 1 and `amount`, history shows `reason` `LEGACY` |
| E5 projection control | 6: `aPausedProjectionMakesTheBalanceStaleWhileTheWalletStaysStrong`, `stepWhilePausedCatchesUpAndReportsTheNumbersOfThatPassOnly`, `pauseAndResumeShowInInfoAndStatusAndAResetClearsThePause`, `injectedDuplicateAndOutOfOrderEventsAreHandledAndTheReadModelEqualsTheReplay`, `injectRejectsBadAndUnknownEventIds`, `projectionStatusHasThePinnedShapeAndStartsAtZero` | stale then caught up, step numbers per pass, inject outcomes, status shape |
| E6 rebuild and reconcile | 4: `rebuildProducesTheSameReadModelAsTheOriginalProjection`, `aCorruptReadModelIsFlaggedByReconcileAndHealedByRebuild`, `reconcileHasThePinnedShapeForCaughtUpMembers`, `aLaggingProjectionIsNotAReconcileProblem` | rebuild equals the original projection, reconcile flags 999, lag is not a problem |
| E7 snapshots | 3: `aSnapshotIsTakenAtTheConfiguredIntervalAndNeverBefore`, `takingAndDeletingSnapshotsChangesNoAnswer`, `aCorruptSnapshotIsFlaggedByReconcileAndHealedByDeletingIt` | the first needs a snapshot interval between 2 and 20 (a JUnit assumption skips it otherwise; `EventSourcedContractTest` sets 5, so PREDICTED: not skipped) |
| E8 lab info and reset | 2: `labInfoOfTheEventSourcedAppAndTheShapeOfWrongLabRequests`, `labResetClearsEverythingATestCouldObserve` | the info shape and the full reset (events, position, read model, checkpoint, snapshots, counters, held, paused) |

4 + 6 + 2 + 5 + 6 + 4 + 3 + 2 = 32.

## 5. Test classes of the event-sourced app

Path prefix of every class below: `apps/eventsourced/src/test/java/com/senior/coinledger/`. Counts are RECOUNTED `@Test` declarations. Total 314.

### 5.1 Domain (plain, 27)

| Class | Tests | What it proves | Notable tests |
|---|---|---|---|
| `domain/WalletStatePlainTest` | 11 | the aggregate state is a pure fold: `apply` adds or subtracts and bumps the version, NEVER validates (so history can be replayed as it was), returns a new state; `rehydrate` from empty equals applying one by one, from a snapshot state adds only the tail, refuses a start state of another member | `theStoryGivesBalance70AtVersion2`, `applyNeverValidatesSoHistoryCanBeReplayedAsItWas`, `rehydrateFromASnapshotStateAddsOnlyTheTail` |
| `domain/WalletRulesPlainTest` | 16 | the decisions: constants (`MIN_POINTS` 1, `MAX_POINTS` 1000000, `UNSPECIFIED`, `LEGACY`), `decideEarn` and `decideRedeem` give an event or throw `InvalidPointsException` (range) or `InsufficientPointsException`; the range is checked before the balance; the whole balance may be redeemed; the id, reason and command id formats | `earnRejectsZeroNegativeAndTooManyPoints`, `redeemOfOnePointTooManyIsInsufficient`, `redeemChecksTheRangeBeforeTheBalance`, `memberIdFormat`, `commandIdFormat` |

### 5.2 Application (plain, 142)

These tests use hand-written fakes of the ports (section 9) or the in-memory adapters; there is no Mockito.

| Class | Tests | What it proves | Notable tests |
|---|---|---|---|
| `application/EventSerdePlainTest` | 25 | serialisation with the fixed field order `points`, `reason`; the legacy builder (schema 1: `points` for an earn, `amount` for a redeem); the upcast chain 1 to 2 on READ only (earned gets `reason` `LEGACY`; redeemed renames `amount` to `points` and gets `LEGACY`); reading never changes the stored event; unknown type, schema above 2 or below 1, wrong shape, missing or unknown field, duplicate property, trailing tokens, non-integral points, points outside the range are refused loudly; boundaries accepted; text in a reason is escaped | `upcastV1RedeemedRenamesAmountToPointsAndGetsTheReasonLegacy`, `readingDoesNotChangeTheStoredEvent`, `aSchemaVersionAboveTheCurrentOneIsRefused`, `legacyEventsBuiltByTheSerdeAreReadBackByTheUpcastChain` |
| `application/WalletCommandHandlerPlainTest` | 31 | given-when-then of the order of checks (points range, member for redeem, replay or `command_conflict`, `expectedVersion`, domain rule); the replay answers the balance AT THE ORIGINAL VERSION and appends nothing; replay still works with a stale `expectedVersion` because the replay check comes first; a race between lookup and append is answered as a replay; the bounded retry (up to 3 attempts IN TOTAL without `expectedVersion`, re-deciding on fresh state; none with it) over a store fake that conflicts N times; snapshot saved at the interval, none on a replay, a failing snapshot save never fails the command, interval 0 means none; decisions on legacy history go through the upcast chain | `theRetryIsBoundedAtThreeAttemptsInTotal`, `aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative`, `withAnExpectedVersionAConflictGoesBackToTheClientWithoutRetry`, `theVersionCheckComesBeforeTheBalanceRule`, `aReplayStillWorksWithAStaleExpectedVersionBecauseTheReplayCheckComesFirst`, `aFailingSnapshotSaveNeverFailsTheCommand` |
| `application/WalletQueryServicePlainTest` | 21 | the state rebuild: no snapshot means a full replay; snapshot plus tail EQUALS the full replay; a snapshot above the head, below version 1 or unreadable is ignored (full replay instead); a snapshot with a wrong balance is trusted by the load but not by the full replay (the reason reconcile exists, 17 section 8 items 10 and 19); `stateAsOf` for 0, every version, above the head (answers the head so the caller sees the gap), unknown member, negative (refused); a snapshot is used for as-of only at or below the requested version; a stream with a gap is a store failure, not a silent wrong balance; an unreadable event fails the rebuild loudly | `snapshotPlusTailEqualsTheFullReplay`, `aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay`, `stateAsOfIgnoresASnapshotAboveTheRequestedVersion`, `aStreamWithAGapIsAStoreFailureNotASilentWrongBalance` |
| `application/SnapshotServicePlainTest` | 14 | the snapshot policy: saved only when `version % every == 0` (every 1 snapshots each event, 0 turns it off, version 0 never); a failing save is swallowed and counted, any runtime failure of the store is swallowed; `take` saves the full-replay state, works with the interval off, replaces a corrupt snapshot, is 404 without events, and its failure is NOT swallowed and not counted as an automatic failure | `aSnapshotIsSavedOnlyWhenTheVersionIsAMultipleOfTheInterval`, `takeIgnoresAndReplacesACorruptedSnapshot`, `aFailureOfAnExplicitTakeIsNotSwallowed` |
| `application/ProjectionServicePlainTest` | 23 | the projector driven only through `step`, `deliver`, `rebuild` (no thread timing): ordered application and checkpoint advance, `max`, interleaved members, a duplicate is ignored and counted, a skipped-ahead event is held and drained when its predecessors arrive, the inject scenario (held, applied, drained, duplicate), `deliver` does not move the checkpoint, a held event drained by `inject` is ignored when the poller reads it later, upcasting while projecting, rebuild clears and replays in batches, rebuild drops held events (they are read again from the store), a new projector resumes from the stored checkpoint, status and lag (never negative), `resetAll` clears the stores and the state so the new world projects from position 1, a failing event stops the pass but keeps the delivered prefix | `anEventThatSkipsAheadIsHeldAndAppliedWhenItsPredecessorsArrive`, `theInjectScenarioHoldsAppliesDrainsAndIgnoresTheDuplicate`, `aNewProjectorResumesFromTheStoredCheckpointWithoutReapplying`, `aFailingEventStopsThePassButTheCheckpointKeepsTheDeliveredPrefix` |
| `application/ProjectionWorkerPlainTest` | 13 | the polling loop without timing: `runOnce` projects without a thread, does nothing while paused until resumed, a failing pass is counted and the next one succeeds (17 section 8 item 20: the failure count is not exposed in the lab status), pause and resume only flip the flag when no thread exists, bounded `stop`; the threaded tests wait on the worker's own iteration hook with a bounded wait instead of sleeping | `runOnceWhilePausedDoesNothingUntilResumed`, `aFailingPassIsCountedAndTheNextOneSucceeds`, `constructorRefusesNonPositiveBatchAndPollInterval` |
| `application/ReconciliationServicePlainTest` | 15 | events are the truth: an empty store is consistent; a fully projected member is ok; members ordered numerically; a projection behind the head is `lagging` and NOT a problem; a member never projected is lagging with balance 0; a corrupted balance at the head is flagged and a rebuild heals it; a corrupted balance of a lagging projection is still caught by the history check; history rows that do not add up are flagged even when the balance is right; a correct snapshot is reported ok, an older correct snapshot is compared at its own version, a wrong snapshot balance or a snapshot above the head is flagged; legacy events are upcast for the replay; a stream that cannot be replayed is a problem, not a failed report | `aCorruptedBalanceAtTheHeadIsFlaggedAndARebuildHealsIt`, `aProjectionBehindTheHeadIsLaggingButNotAProblem`, `aWrongSnapshotBalanceIsFlaggedAndTheReplayDoesNotUseIt`, `oneBadMemberMakesTheWholeReportInconsistentButNotTheOthers` |

142 = 25 + 31 + 21 + 14 + 23 + 13 + 15.

### 5.3 Adapters, in memory (plain, 22) and on PostgreSQL (gated, 25)

| Class | Tests | What it proves |
|---|---|---|
| `adapter/memory/InMemoryEventStorePlainTest` | 10 | global positions from 1, event ids `EV-` plus six digits, per-member contiguous versions; `Conflict` carries the actual version; `Duplicate` is reported BEFORE `Conflict`; the same `commandId` on another member is another command; `loadStream`, `readAfter`, lookups, member list, `recent` (oldest first, optionally one member); `reset` restarts the position counter and the dedupe index; concurrent writers on one member give contiguous versions and gap-free positions |
| `adapter/memory/InMemoryReadModelStorePlainTest` | 7 | `append` writes the history row and moves the wallet row together; history ordered by version whatever the insertion order; a second row for the same member and version is REFUSED and nothing changes (the primary key is the last line of defence); members independent; `corrupt` changes only the balance and reports whether the row exists; `clear` allows the same version again; `reset` |
| `adapter/memory/InMemoryStoresMiscPlainTest` | 5 | the snapshot store (save replaces, `deleteOne` and `deleteAll` return counts, reset) and the checkpoint store (zero when unknown, set replaces, names independent, reset clears all) |
| `adapter/jdbc/JdbcEventStoreAdapterTest` | 11 | gated, see section 7 |
| `adapter/jdbc/JdbcReadModelStoreAdapterTest` | 7 | gated, see section 7 |
| `adapter/jdbc/JdbcSnapshotAndCheckpointAdapterTest` | 7 | gated, see section 7 |

22 = 10 + 7 + 5 in memory; 25 = 11 + 7 + 7 on PostgreSQL. The memory tests double as the executable specification of the port contract that the JDBC tests re-assert on a real database ([ADR-011](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md)).

### 5.4 Web, configuration and architecture (plain, 52)

| Class | Tests | What it proves | Notable tests |
|---|---|---|---|
| `web/ApiJsonPlainTest` | 13 | strict reading and writing: record declaration order is kept (17 section 8 item 23 is about Jackson 3 doing so), map insertion order and nested lists, the three-field error body, every contract error code has a standard message, every bad shape is refused, bad UTF-8, empty and oversize bodies, at most the limit plus one byte is read, `requiredLong` and `optionalNonNegativeInt` accept only integral numbers that fit, unknown fields, content type must be JSON and charset UTF-8 | `parseObjectRejectsEveryBadShape`, `readBodyNeverReadsMoreThanTheLimitPlusOneByte`, `requiredLongAcceptsOnlyIntegralNumbersThatFitALong` |
| `web/LabGuardPlainTest` | 7 | which paths are lab paths (also disguised), the Host rule (loopback name with the connection port), flag off is 404 for every method BEFORE the guard looks at Host or header, wrong or missing Host is 403 before the header check, POST needs the header with the exact value 1, GET needs no header, the rejection body is the contract error body | `flagOffIs404NotFoundForEveryMethodBeforeTheGuardLooksAtHostOrHeader`, `wrongOrMissingHostIs403ForbiddenHostBeforeTheHeaderCheck` |
| `web/ApiExceptionHandlerPlainTest` | 6 | the failure mapping through the static methods the advice delegates to: business exceptions map to their status and code, the `version_conflict` message names the current version, web exceptions keep their own status, store and unexpected failures are a generic 500 `internal_error` without detail, framework statuses map to the contract codes, every body has exactly three fields in order | `storeAndUnexpectedFailuresAreAGeneric500WithoutAnyDetail` |
| `config/StartupChecksPlainTest` | 11 | every refusal of `StartupChecks.check`: accepts the shipped defaults and both storage modes; refuses an unknown or missing storage and projection mode; refuses poll, batch and snapshot values outside their ranges or not numbers; refuses every `server.address` but the exact IPv4 loopback; jdbc mode needs a password and the message names the VARIABLE `CL_DB_PASSWORD`; refuses every non-loopback or malformed URL (including another database kind and user info) and accepts loopback URLs with harmless parameters; URL and password are not examined in memory mode; messages name the property and never echo the value; the rules run in the documented order | `refusalMessagesNameThePropertyAndNeverEchoTheValue`, `jdbcModeRefusesEveryNonLoopbackOrMalformedUrl`, `theRulesRunInTheDocumentedOrder` |
| `architecture/DependencyRulePlainTest` | 15 | the dependency rule by reading source files, see section 8 | |

52 = 13 + 7 + 6 + 11 + 15.

### 5.5 Spring-context tests (46)

| Class | Tests | Context properties | What it proves |
|---|---|---|---|
| `EventSourcedBehaviourTest` | 36 | `coinledger.lab.enabled=true`, `coinledger.projection.mode=manual`, `coinledger.snapshot.every=5`; random port; `@Timeout(120)` | the event-sourced behaviour through HTTP only (scenarios S08-01 and S08-03 to S08-09). MANUAL projection means every read-model change happens when the test calls `POST /lab/projection/step` or injects an event: stale-then-caught-up is deterministic without a sleep |
| `EventSourcedLabOffTest` | 5 | `coinledger.lab.enabled=false`, `coinledger.projection.mode=manual`; `@Timeout(60)` | the secure default: every method on `/lab/**` is 404 `not_found` even with the lab header and even without it (the flag is checked BEFORE the guard); other methods and unknown lab paths too; the business API and health still work |
| `EventSourcedJdbcBehaviourTest` | 5 | `coinledger.lab.enabled=true`, `coinledger.storage=jdbc`, `coinledger.projection.mode=manual`, `coinledger.snapshot.every=5`; gated | see section 7 |
| `EventSourcedContractTest` | 0 own | `coinledger.lab.enabled=true`, `coinledger.projection.mode=auto`, `coinledger.projection.poll-ms=20`, `coinledger.snapshot.every=5` | inherits 43 + 32 = 75 tests (section 4); the real worker thread polls every 20 ms |

The 36 tests of `EventSourcedBehaviourTest`, grouped (counted by reading; the group names are this document's): story and queries (`storyCommandsReturnThePinnedBodies`, `walletIsStronglyConsistentWhileTheReadModelWaitsForTheProjector`, `historyHasTwoEntriesWithTheRunningBalance`, `eventsHoldTheCurrentSchemaPayloadsInStoredOrder`, `timeTravelAnswersFromTheReplayOfTheFirstNEvents`, `membersAreListedByNumericIdFromTheEventStore`, `labInfoShowsTheContextConfiguration`: 7); idempotency and versions (`duplicateCommandIsReplayedWithTheSameBodyAndNothingIsAppended`, `replayOfAnEarlierCommandReportsTheBalanceAtThatVersion`, `sameCommandIdWithOtherPointsOrOtherTypeIsACommandConflict`, `sameCommandIdOnTwoMembersIsTwoCommands`, `staleAndFutureExpectedVersionsAreRejectedAndTheRightOneSucceeds`, `expectedVersionZeroCreatesTheStreamAndOneDoesNot`, `parallelRedeemsKeepTheBalanceNonNegativeAndTheVersionsContiguous`, `parallelCommandsWithTheSameExpectedVersionLetExactlyOneWin`: 8; the two parallel tests carry `@Timeout(60)`); projector control (`pausedProjectionIsVisiblyStaleAndTheStepCatchesUp`, `pauseAndResumeFlipTheFlagAndTheInfoShowsIt`, `stepWithAMaxAppliesAtMostThatManyEvents`, `stepRejectsAMalformedMaxAndAppliesNothing`, `injectedOutOfOrderAndDuplicateEventsEndWithTheReplayState`, `aStepAfterInjectionIgnoresTheEventsThatWereAlreadyApplied`, `injectRejectsAnUnknownAndAMalformedEventId`: 7); reconcile and rebuild (`reconcileDescribesAConsistentProjectionWithAllItsFields`, `corruptThenReconcileFlagsTheMemberAndRebuildHealsIt`, `aProjectionBehindTheHeadIsLaggingAndNotAProblem`, `corruptOfAMemberWithoutAWalletRowIsNotFound`, `rebuildOfAnEmptyStoreReplaysNothingAndCountsOneRebuild`: 5); snapshots (`snapshotIsTakenAtTheIntervalAndMatchesTheReplay`, `deletingTheSnapshotsChangesNoAnswerBecauseTheyAreOnlyAnOptimisation`, `corruptedSnapshotIsFlaggedByReconcileAndHealedByDeletingIt`, `snapshotEndpointsAnswerTheirErrorsAndValidateTheirParameters`: 4); legacy and lab (`legacyEventsAreUpcastOnReadAndTheStoredRowsNeverChange`, `appendLegacyValidatesItsParametersAndKeepsTheInvariant`, `resetClearsEverythingATestCouldObserve`, `labPostNeedsTheLabHeaderAndLabGetDoesNot`, `eventsCanBeFilteredByMemberAndAMalformedMemberIsRejected`: 5). 7 + 8 + 7 + 5 + 4 + 5 = 36. The lab guard with a FOREIGN Host cannot be sent through `java.net.http` (Host is a restricted header); that case is covered by `LabGuardPlainTest` and by scenarios S08-02 and S08-12, while this class checks the missing header.

Contexts: with the memory-mode classes there are three distinct Spring contexts in the event-sourced app (Behaviour: manual, snapshot 5; Contract: auto, poll 20, snapshot 5; LabOff: flag false, manual), plus a fourth for `EventSourcedJdbcBehaviourTest` when the database is present. Spring caches a context per distinct property set, so each starts once per Surefire JVM. All use `RANDOM_PORT`, so they never collide with a running app on 20801.

## 6. Test classes of the CRUD baseline

Path prefix: `apps/crud/src/test/java/com/senior/coinledger/crud/`. Total 48 own tests (plain 34, Spring 14); `CrudContractTest` adds the 43 of `LedgerContract`, so 91 are executed. The baseline has no database, no DataSource and no JDBC starter.

| Class | Tests | What it proves | Notable tests |
|---|---|---|---|
| `LedgerServicePlainTest` | 16 | the service over the in-memory repository with a fixed clock: the receipt of an earn, contiguous transaction numbers, the points range at its boundaries, redeem for a member without transactions is 404 with the points check first, redeem above the balance is 422 and changes nothing, `recordedAt` is UTC ISO truncated to seconds, members listed by numeric id, the ids of the validators follow the contract patterns; AND the flaws at service level | `theSameCommandIdTwiceEarnsTwiceBecauseTheBaselineHasNoIdempotency`, `aStaleOrFutureExpectedVersionIsAcceptedBecauseTheBaselineHasNoVersionCheck`, `editTransactionRewritesTheRowButNotTheBalanceAndConsistencyExposesTheDrift`, `editTransactionErrorsFollowMemberThenVersionThenPoints` |
| `config/StartupChecksPlainTest` | 2 | only the exact IPv4 loopback is accepted for `server.address`, and every other address is refused with a message that names the property and never echoes the value | `everyOtherAddressIsRefusedWithAMessageThatNamesThePropertyAndNoValue` |
| `web/LabGuardPlainTest` | 7 | the same seven decisions as the event-sourced guard (lab paths, Host rule, flag off is 404 first, wrong Host 403, header with the exact value 1, GET needs none, the rejection body) | `flagOffIs404NotFoundForEveryMethodBeforeTheGuardLooksAtHostOrHeader` |
| `web/ApiJsonPlainTest` | 9 | strict reading and writing for the baseline: map order, the three-field error body, every bad shape, bad UTF-8, empty and oversize bodies, the limit plus one byte, `parseCommand` accepts the full and the minimal body in any property order, leaves the points range to the service (422 versus 400), rejects every bad shape, content type and charset rules | `parseCommandLeavesThePointsRangeToTheService`, `parseCommandAcceptsTheFullAndTheMinimalBodyInAnyPropertyOrder` |
| `CrudFlawTest` | 10 | Spring context, `coinledger.lab.enabled=true`, random port; PINS the five flaws through HTTP (check C-16), resets the application before every test | below |
| `CrudLabOffTest` | 4 | Spring context, `coinledger.lab.enabled=false`; every lab endpoint is 404 even with the header; a POST without the header is a plain 404 (flag before guard); other methods and unknown lab paths too; business API and health still work | `everyLabEndpointAnswers404WithTheLabHeaderPresent` |
| `CrudContractTest` | 0 own | `coinledger.lab.enabled=true`; runs `LedgerContract` (43) | |

16 + 2 + 7 + 9 + 10 + 4 = 48.

`CrudFlawTest`, test by test (each describes behaviour that must NEVER be copied or fixed): `flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays`, `flaw1TheSameCommandIdWithOtherPointsIsNotAConflictEither` (flaw 1, no idempotency); `flaw2AStaleOrFutureExpectedVersionIsAccepted` (flaw 2, no version check); `flaw3AnEditedHistoryRowLeavesTheBalanceAloneAndTheConsistencyCheckFlagsTheDrift`, `flaw3TheLabEditRefusesUnknownMembersVersionsAndPoints` (flaw 3, mutable history); `flaw4TimeTravelIsNotSupported` (flaw 4, 501 `not_supported`); `flaw5TheBalanceIsUpdatedInPlaceSoThereIsNoProjectionAndNothingIsEverStale`, `flaw5ParallelEarnsLoseNoUpdateInMemoryBecauseOfTheLockNotBecauseOfTheDesign` (flaw 5: the balance row is updated in place under a per-member lock, so there is NO lost update in memory; the weakness is the missing history and idempotency, 17 section 8 item 2; the parallel test has `@Timeout(60)`); `theEventSourcingLabEndpointsDoNotExistInTheBaseline` (404 for every event-sourcing lab path); `labInfoDescribesTheBaselineAndResetRestartsTheTransactionCounter`. 2 + 1 + 2 + 1 + 2 + 2 = 10.

`CrudFlawTest` and `CrudContractTest` carry the same property set (`coinledger.lab.enabled=true`), so Spring starts ONE context for both; `CrudLabOffTest` is the second (a flag has one value per context, hence the separate small class).

## 7. The PostgreSQL-gated tests

Thirty tests need a real PostgreSQL: the 25 of the three `*AdapterTest` classes and the 5 of `EventSourcedJdbcBehaviourTest`. They are the ONLY place where the JDBC adapters, the unique constraints, the advisory lock and the unique-violation translation are executed in a test, and the first time they run is the first time that behaviour is verified (17 section 8 items 9 and 22; checks C-03, C-14, C-15).

### 7.1 The gate

[`support/DbGate`](../apps/eventsourced/src/test/java/com/senior/coinledger/support/DbGate.java) decides: `available()` is true only when the environment variable `CL_DB_PASSWORD` is set and not blank AND `127.0.0.1:20805` accepts a TCP connection within 500 ms. `DbGate.require()` calls `Assumptions.assumeTrue(available(), ...)`: a failed assumption SKIPS, it never fails. All four classes call it in a static `@BeforeAll`, which JUnit executes BEFORE the Spring extension builds a context, so without a database no context and no connection pool is ever started. The password is read from the environment only, never printed, logged or put in a message, and the URL carries no credentials (`jdbc:postgresql://127.0.0.1:20805/coinledger?currentSchema=coinledger`, user `coinledger_app`, a Hikari pool with a 3000 ms connection timeout).

How the password gets there without touching a command line: `bash scripts/test.sh eventsourced --with-db` reads `.run/db-password` into an unexported variable and exports `CL_DB_PASSWORD` only inside the one subshell that runs Maven (it refuses with exit status 1 before Maven starts when the file or the database is missing, and WITHOUT the flag it removes every ambient `CL_DB_PASSWORD`, so a default run needs no database). Never write the value into a document, an IDE run configuration or a shell history.

### 7.2 The classes

| Class | Tests | What it runs against PostgreSQL |
|---|---|---|
| `adapter/jdbc/JdbcEventStoreAdapterTest` | 11 | applying the schema script twice keeps the data; `append` assigns positions, event ids, versions and a truncated time; `Duplicate` is reported before `Conflict`; a conflict carries the actual version and stores nothing; reads in the port's order; `recent` oldest first; `reset` empties all tables and restarts the position sequence at 1; the unique constraint on `(member_id, version)` is the last line of defence; concurrent appends at the same version have exactly one winner; concurrent appends of the same command end as one event and the rest duplicates; a connection failure is a `StoreException` WITHOUT the password in its message |
| `adapter/jdbc/JdbcReadModelStoreAdapterTest` | 7 | the history row and the wallet row move in one step; history ordered by version whatever the insertion order; a second row for the same version is refused and the wallet row is rolled back; members independent and unknown members empty; `corrupt` changes only the balance; `clear` and `reset` empty both tables; concurrent appends of the same version have exactly one winner |
| `adapter/jdbc/JdbcSnapshotAndCheckpointAdapterTest` | 7 | snapshot save replaces, `deleteOne` and `deleteAll` return counts, `reset`; the checkpoint is 0 when unknown, set replaces, names are independent, reset clears them; the schema script created the five tables and the sequence; the event table has the unique constraints that guard versions and commands |
| `EventSourcedJdbcBehaviourTest` | 5 | the whole app with `coinledger.storage=jdbc`, manual projection: `theStoryRunsOnPostgresqlLikeInMemory`, `duplicateCommandAndStaleVersionAreDecidedOnPostgresql`, `theUniqueConstraintLetsExactlyOneOfManyConcurrentWritersWinAVersion` (`@Timeout(60)`), `aDuplicateCommandIdSentTwiceAtOnceIsStoredOnce` (`@Timeout(60)`), `resetEmptiesTheTablesAndRestartsThePositionAtOne`; durability across an application RESTART is not in this class: it is S08-10 |

11 + 7 + 7 + 5 = 30.

### 7.3 Safety and how to run them

These tests EMPTY the tables of the schema `coinledger` (a `@BeforeEach` truncates). Do not run them while a jdbc-mode application serves a session you care about, and never point them at a database that is not the lab container (the role `coinledger_app` owns only the schema `coinledger`; the host is fixed to 127.0.0.1:20805 in `DbGate`). No Testcontainers is used and nothing is started by the tests.

```bash
# working directory: week-08  (verify on the Mac: Docker, the PostgreSQL driver, check C-03 and C-14)
bash scripts/db-up.sh                                             # generates .run/db-password (mode 600) and starts the container
bash scripts/test.sh eventsourced --with-db --tests '*AdapterTest,*JdbcBehaviourTest'
bash scripts/db-down.sh                                           # stop it (--volumes deletes the data)
```

PREDICTED: `app=eventsourced tests_run=30 failures=0 errors=0 skipped=0`; without `--with-db` the same selection reports the 30 as skipped (see the note in section 2 about class-level aborts). A failing database test is not a reason to weaken the assertion: the constraint translation, the position sequence and the advisory lock were only READ, never executed (17 section 8 item 22), so a failure is the finding.

## 8. The dependency rule test (no ArchUnit)

[`architecture/DependencyRulePlainTest`](../apps/eventsourced/src/test/java/com/senior/coinledger/architecture/DependencyRulePlainTest.java) (15 tests) is the fitness function of the hexagonal-ish layout (brief section 4.1, [03-ARCHITECTURE.md](03-ARCHITECTURE.md)). It uses no ArchUnit, no Spring and no class loading: it walks `src/main/java/com/senior/coinledger` (the working directory of Maven is the app directory) and judges the IMPORT lines and fully qualified names of each source file. Comments and string literals are blanked before judging, so prose cannot trigger a rule and a rule cannot be dodged with a comment.

| Rule (enforced) | Test |
|---|---|
| the tree exists and every layer is present, and the one Jackson class (`application.EventSerde`) exists: a rule over an empty selection proves nothing | `guardTheTreeHoldsEveryLayerAndTheOneJacksonClass`, `everyFileLivesInAKnownPackageAndDeclaresThePackageOfItsDirectory` |
| `domain` imports nothing outside the JDK and itself | `domainImportsNothingOutsideTheJdkAndItself` |
| `application` imports only the domain, its own `port` package and the JDK; Jackson only in `EventSerde`; no `org.springframework`, no jdbc | `applicationImportsOnlyTheDomainItsPortsAndTheJdkWithJacksonOnlyInEventSerde` |
| memory adapters import only `application.port`, `domain` and the JDK | `memoryAdaptersImportOnlyPortsDomainAndTheJdk` |
| jdbc adapters import `application.port`, `domain`, the JDK and Spring's JDBC support (a deliberate, tested whitelist: `jdbc`, `transaction`, `dao`, `core.io`, `javax.sql`, and only in `JdbcSchema` `org.springframework.beans.factory.InitializingBean`) | `jdbcAdaptersImportOnlyPortsDomainTheJdkAndSpringJdbcSupport` |
| no class outside `config` and the adapters themselves references an adapter | `noClassOutsideConfigAndTheAdaptersReferencesAnAdapter` |
| `web` and `config` are not imported by the inner layers | `webAndConfigAreNotImportedByTheInnerLayers` |
| the checker itself works (self-tests: it flags an illegal domain import with its line, ignores comments and string literals, flags fully qualified usage, `sql` and the word `jdbc`, allows Jackson only in `EventSerde`, lets `config` reference an adapter but not `web` nor the root class, keeps the adapters apart and limited to ports and domain, maps paths to layers and rejects unknown packages) | the six `checker...` tests and `layerOfMapsPathsAndRejectsUnknownPackages` |

2 + 1 + 1 + 1 + 1 + 1 + 1 + 7 = 15 (the last row covers the six `checker...` tests plus `layerOfMapsPathsAndRejectsUnknownPackages`). Because the test reads source text, it detects a violation only in files under `src/main/java`; it does not read bytecode and does not see reflection. It is the executable form of the dependency rule of [ADR-011](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md) and the reason a new adapter class cannot be referenced from `web` without failing the build.

## 9. Helper classes

Not tests (no `@Test`); counted in the 33 source files of the event-sourced app, section 2.

| Class | Used by | Role |
|---|---|---|
| `support/LedgerHttp` | the four Spring-context classes | wraps the shared `ContractClient` with the calls every scenario repeats: commands, lab endpoints with the lab header, one projector pass, the contract error assertion; everything through HTTP so a test cannot reach into an internal class |
| `support/DbGate` | the four database classes | the gate of section 7 and a small Hikari pool as `coinledger_app` with the password from the environment |
| `application/WalletFakeEventStore`, `application/WalletFakeSnapshotStore` | `WalletCommandHandlerPlainTest`, `WalletQueryServicePlainTest`, `SnapshotServicePlainTest` | a list with one lock that follows the port rules (`Duplicate` before `Conflict`, positions from 1, contiguous versions), not final so tests subclass it to inject conflicts or spy on reads; a snapshot fake with switches that make saving or finding fail |
| `projectiontest/FakeEventStore`, `FakeReadModelStore`, `FakeCheckpointStore`, `FakeSnapshotStore`, `ProjectionRig` | `ProjectionServicePlainTest`, `ProjectionWorkerPlainTest`, `ReconciliationServicePlainTest` | test-local fakes of the four ports (events are added with `put*` helpers; the read-model fake refuses a second row for the same member and version like the real stores) and the wiring of the projector and the reconciler over them; `ProjectionRig` relies on `EventSerde` having a public no-argument constructor, which it has |

Why fakes and no Mockito: the ports are small interfaces, a fake keeps the tests readable as given-when-then, and a fake can be made to conflict N times, to fail a save or to refuse a duplicate row exactly as a store would.

## 10. Running the tests: selectors, the summary line, Spring contexts

All commands run from the `week-08` directory and are invoked as `bash scripts/x.sh` (the scripts are written for macOS and bash 3.2; verify on the Mac, 17 section 8 item 16). The first run needs network access for Maven (UNVERIFIED: C-01, C-02, C-03). Java 21 is required: `test.sh` stops with exit status 1 and a message when the Java major version is not 21 (the scenarios use `require_java_major 21` and exit 2 instead, see [09-SCENARIOS.md](09-SCENARIOS.md)).

```bash
# everything of both apps, no database (the 30 database tests skip)            C-05, C-16, C-18
bash scripts/test.sh all

# one app
bash scripts/test.sh eventsourced
bash scripts/test.sh crud

# plain tests only: no Spring, no port, no database, a few seconds (ESTIMATE)   C-18
bash scripts/test.sh eventsourced --tests '*PlainTest'
bash scripts/test.sh crud --tests '*PlainTest'

# the contract suites only                                                      C-05
bash scripts/test.sh all --tests 'EventSourcedContractTest,CrudContractTest'

# one class, one method
bash scripts/test.sh eventsourced --tests 'WalletCommandHandlerPlainTest'
bash scripts/test.sh crud --tests 'CrudFlawTest#flaw4TimeTravelIsNotSupported'

# with PostgreSQL (database up first)                                           C-03, C-14, C-15
bash scripts/db-up.sh
bash scripts/test.sh eventsourced --with-db
```

How the selector works: `--tests PATTERN` becomes `-Dtest=PATTERN` plus `-Dsurefire.failIfNoSpecifiedTests=false`, so an app with no match prints `tests_run=0` instead of failing (for example `--tests 'EventSourcedContractTest'` on the baseline). The pattern accepts letters, digits and `. _ * # , ! |` only; anything else is refused with exit status 2 BEFORE Maven starts. Maven arguments after `--` are limited to `-Dname=value`, `-q`, `-B`, `-e` and `-o`; nothing that could point Maven at another pom or settings file. `--offline` adds `-o`.

Environment: before Maven starts the script unsets every ambient `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `COINLEDGER_*` and `CL_*` variable, so a shell that was used to start the lab cannot change a test. `CL_DB_PASSWORD` comes back ONLY with `--with-db`, from `.run/db-password`, inside the one subshell (section 7.1).

### 10.1 The summary line

Before Maven starts, the script creates a marker file; afterwards only the surefire report files NEWER than the marker (`apps/NAME/target/surefire-reports/*.txt` written by THIS run, never a stale one) are added up and printed:

```text
app=eventsourced tests_run=N failures=N errors=N skipped=N
app=eventsourced maven_exit_status=N
app=crud tests_run=N failures=N errors=N skipped=N
app=crud maven_exit_status=N
total tests_run=N failures=N errors=N skipped=N
```

Exit status: 0 when every selected app's Maven run succeeded and no test failed or errored; 1 for a failing test, a compile error, a Maven failure or `--with-db` without the database; 2 for a usage error. The raw output of each app is saved under `.run/results/` (it contains no secret). The PREDICTED values of these lines for a default run are in section 2; the blank table for the real values is section 14.

### 10.2 Spring contexts, ports and timeouts

All Spring tests use `webEnvironment = RANDOM_PORT`: they start their OWN server on a random port and never use 20801, 20802 or 20805 for the application, so a running lab is not disturbed (the database tests are the exception: they use the lab database on 20805, section 7). Contexts are cached by Spring per distinct configuration (properties, class-level annotations), which is why the number of contexts per app is small and why a class with a different property set pays one more start (section 5.5; the number of started contexts is an ESTIMATE until C-18 and C-05 are run).

Timeouts read from the sources (JUnit `@Timeout`, a hung test fails instead of blocking the build): class-level 120 s on `EventSourcedBehaviourTest` and `EventSourcedJdbcBehaviourTest`, 60 s on `EventSourcedLabOffTest` and `CrudLabOffTest`; method-level 60 s on the parallel and concurrent tests of the Spring and database classes and on the baseline's parallel earn test, 30 s on the concurrent plain tests (`InMemoryEventStorePlainTest`, `ProjectionWorkerPlainTest`, one test of `LedgerServicePlainTest`) and 20 s on two tests of `ProjectionServicePlainTest`. The timeout values are a bound, not a performance claim.

## 11. How to write a new test (given-when-then over events)

The rule of [ADR-015](adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md): a test of event-sourced behaviour states the HISTORY it starts from (given), the command (when) and the new events or the rejection (then). It never reaches into the state of an aggregate, because the state is a fold over events.

1. Choose the layer. A decision rule belongs to a `domain` test (a pure function of events and a command: no store, no clock, no Spring). A flow over ports (conflict retry, duplicate detection, snapshot fallback, projector steps) belongs to an `application` plain test with the fakes of section 9. A statement about HTTP (status, headers, body shape) belongs to a `web` plain test or to the contract suites. Use a Spring-context test only when the wiring itself is the subject. Use a database test only for a behaviour that PostgreSQL decides (a constraint, the sequence, the lock).
2. Name it with the rules of section 1: class suffix `PlainTest`, `AdapterTest`, `BehaviourTest` or `ContractTest`; a method name that is a sentence about behaviour; no numbers, no `test` prefix.
3. Given: build the history with the events themselves (`PointsEarned` and `PointsRedeemed` with their versions), not by calling the code under test to produce state.
4. When: one command.
5. Then: assert the NEW events (type, version, points, `balanceAfter` where the event carries it) or the rejection (exception type and the code of the error body), and, for a replay, that the stored events did not change.
6. Fakes: subclass `WalletFakeEventStore` to make the first N appends conflict; use the switches of `WalletFakeSnapshotStore` to make a save fail; never add Mockito for a port.
7. No sleeping. Projection tests drive the projector with `step` through `ProjectionRig`; a test that must wait polls with a bound (the contract suites do), because a fixed sleep is the common source of flaky tests (17 section 8 item 18).
8. Add a test for the dependency rule only when you add a layer or a package: `DependencyRulePlainTest` rejects an unknown package on purpose (a new package must be added to the checker deliberately, with its allowed imports).
9. Never delete a failing assertion to make a run green. For the baseline, `CrudFlawTest` pins the flaws; changing one of its assertions means the flaw was fixed, which defeats the comparison of S08-11.

A skeleton (illustrative; names are fictional and the class does not exist):

```java
@Test
void aRedeemAboveTheBalanceIsRefusedAndStoresNothing() {
    // given: a history of one earn of 40 points for member M1
    var store = new WalletFakeEventStore();
    var handler = newHandler(store);
    handler.earn("M1", "cmd-1", 40, null, "welcome");

    // when: the member redeems more than the balance
    var thrown = assertThrows(InsufficientPointsException.class,
            () -> handler.redeem("M1", "cmd-2", 41, null, "too much"));

    // then: the rejection is a domain error and the stream still has one event
    assertEquals(1, store.readStream("M1").size());
    assertTrue(thrown.getMessage().contains("41"));
}
```

## 12. Recounting on the Mac (check C-19)

The counts in this document were produced by reading the sources. The check C-19 repeats them mechanically. These are read-only commands (no build, no Maven); the numbers PREDICTED below are the totals of section 2.

```bash
# working directory: week-08. @Test per class of the event-sourced app (the 'count' output is path:count)
grep -rc '@Test' apps/eventsourced/src/test/java | grep -v ':0$' | sort

# @Test per class of the baseline
grep -rc '@Test' apps/crud/src/test/java | grep -v ':0$' | sort

# the shared contract suites (compiled into both apps)
grep -c '@Test' contract/com/senior/coinledger/contract/LedgerContract.java \
                contract/com/senior/coinledger/contract/EventSourcingContract.java

# no other test annotation is used (PREDICTED: no output)
grep -rEn '@ParameterizedTest|@RepeatedTest|@TestFactory|@Disabled|@Nested' apps contract
```

PREDICTED totals (section 2): event-sourced app 314 own `@Test` methods; baseline 48 own; `LedgerContract` 43; `EventSourcingContract` 32. The sum per app that Surefire executes is own plus the contract suites that the app's contract test class inherits (event-sourced app: 314 + 43 + 32 = 389; baseline: 48 + 43 = 91). Surefire counts each inherited method once per concrete subclass, so the contract tests appear under `EventSourcedContractTest` and `CrudContractTest`, not under the suite names (the suites are abstract and are not selected by `*Test` patterns).

Then compare with the real run: the line `app=NAME tests_run=...` of `test.sh` must equal own plus inherited tests for that app (section 2), and `skipped` must equal 30 without `--with-db` (or 30 minus the database tests that ran, which is 0 with it), subject to the Surefire counting note of section 2 (UNVERIFIED). A difference is a finding: either a test was added without updating this document, or the counting note is wrong.

A recount of the scenario assertions (688, see [09-SCENARIOS.md](09-SCENARIOS.md) section 1) is a different command (`grep -c` over the `assert_` calls per scenario script on the success path) and belongs to the same check.

## 13. What is not tested

State it plainly; each line is also a limit of the lab.

- Nothing of Week 08 was executed (status GENERATED / NOT EXECUTED). Every PREDICTED outcome stands until checks C-01 .. C-20 are run.
- Load and performance: no benchmark, no throughput or latency measurement, no claim that one app is faster than the other. Measurement tables are BLANK.
- The Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviours that the web tests rely on (the strict JSON reading, the response header handling, the field order of record bodies) were read in the library sources, never run (17 section 8 items 7, 23 and 27).
- The PostgreSQL adapters outside the 30 gated tests: the Docker image, the init script and the ARM64 behaviour (C-03, C-14).
- Crash consistency: no test kills the JVM between the event append and the checkpoint save; S08-10 restarts the app cleanly.
- A poison event in the projector, an unbounded held-event map, a rebuild that empties the read model while it runs (17 section 8 items 28, 30 and 31): described and cited, not covered by a test that asserts a remedy, because none is built.
- Authentication, authorisation and privacy (right to erasure): none exists (17 section 8 items 5 and 6).
- Browsers, the front end and macOS-specific script behaviour (`ps -p`, `lsof`, `/dev/tcp`): the scripts are not unit tested (17 section 8 item 16).
- Multi-JVM concurrency: the concurrent tests run threads in ONE JVM; two application processes on one database are not exercised (the advisory lock would serialise them, which is ADR-012 reasoning, not a test result).
- Mutation testing and code coverage: not measured; no coverage number appears in this document.

## 14. Results (blank)

Fill after a real run on the Mac. Leave blank until then; do not copy the PREDICTED values into it.

| Command | Date | Java, Maven, Docker versions | tests_run | failures | errors | skipped | Run time | Notes |
|---|---|---|---|---|---|---|---|---|
| `bash scripts/test.sh all` | | | | | | | | |
| `bash scripts/test.sh eventsourced --tests '*PlainTest'` | | | | | | | | |
| `bash scripts/test.sh crud --tests '*PlainTest'` | | | | | | | | |
| `bash scripts/test.sh eventsourced --with-db` | | | | | | | | |
| `bash scripts/test.sh all --tests 'EventSourcedContractTest,CrudContractTest'` | | | | | | | | |

Recount table (C-19):

| Item | PREDICTED (section 2) | Counted on the Mac |
|---|---|---|
| `@Test` in the event-sourced app, own | 314 | |
| `@Test` in the baseline, own | 48 | |
| `LedgerContract` | 43 | |
| `EventSourcingContract` | 32 | |
| database-gated tests | 30 | |

