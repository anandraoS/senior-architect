# 10 - Testing

Status: GENERATED / NOT EXECUTED. The tests below were written and counted by reading the files; none was compiled or run. Every Surefire figure is a PREDICTION until check C-14 in
[17-VERIFICATION.md](17-VERIFICATION.md) section 4 is executed on the Mac. Defects and limitations are cited as "17 section 8 item N". The inventory (118 `@Test` methods in 14 classes) was recounted from
`src/test` by reading: `grep` for the bare text `@Test` prints 119 because `@TestConfiguration` in `TestClockConfig.java` also matches; the real count is 118 and agrees with the design brief.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md) (acceptance matrix), [09-SCENARIOS.md](09-SCENARIOS.md) (scripted assertions), [12-SECURITY.md](12-SECURITY.md) (abuse cases that tests cover),
[06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), [06b-SOURCE-LISTING-TEST.md](06b-SOURCE-LISTING-TEST.md) (generated listing of every test file), [adr/ADR-002-real-postgresql-not-h2.md](adr/ADR-002-real-postgresql-not-h2.md),
[adr/ADR-012-compose-postgresql-with-tests-against-it.md](adr/ADR-012-compose-postgresql-with-tests-against-it.md).

## 1. Test strategy

| Layer | What it proves | Where | Needs a server | Needs PostgreSQL |
|---|---|---|---|---|
| Unit (no Spring, no database) | admission lane arithmetic, request-context propagation and deadlines | `AdmissionGateTest`, `RequestContextTest` | no | no |
| Schema (database constraints through SQL) | the schema itself enforces INV-STOCK, one active reservation per shopper, key uniqueness, enums | `SchemaConstraintsTest` | no | yes (schema `phonerush_test`) |
| Service-level concurrency (real transactions, real row locks, threads released by a latch) | atomic checkout, idempotency, expiry, confirm-versus-expire exclusion, the flawed baseline's race | `AtomicCheckoutTest`, `ExpiryTest`, `UnsafeCheckoutTest` | no (service beans from a Spring context) | yes |
| Integration (real Spring context, real Tomcat on a random loopback port, `java.net.http` client) | API contract, status codes, error bodies, admin token, secure defaults, lab endpoints | `PhoneRushApiTest`, `AdminApiTest`, `AdminDisabledApiTest`, `SecureDefaultsTest`, `LabEndpointsTest` | in-process | yes |
| Fault injection (small pool, small lane, deadlines) | pool exhaustion gives `db_busy` and recovers; a full read lane sheds while checkout is served; a deadline cancels a statement | `PoolExhaustionTest`, `ReadLaneSheddingTest`, `DeadlineCancellationTest` | in-process | yes |
| Scripted assertions (scenario level) | the same invariants over a real process boundary and under load | `scenarios/S02-NN.sh` ([09-SCENARIOS.md](09-SCENARIOS.md)) | yes | yes (Compose) |
| Performance | not tests: separate experiments ([11-PERFORMANCE.md](11-PERFORMANCE.md)) | `scripts/load.sh` and friends | yes | yes |

Rules from the spec honoured here: PostgreSQL is real (never H2: ADR-002); concurrency is driven by barriers (`CountDownLatch`, `CyclicBarrier`) and an injected, mutable `Clock`, not by sleeps; correctness assertions and performance experiments are separate
(no unit or integration test asserts a throughput or a latency percentile; the only time-related assertions are generous upper bounds such as "cancellation took less than 2500 ms" against a 3000 ms statement).
An unreachable database makes the tests FAIL loudly with a message that names `bash scripts/test.sh`; they never skip.

Framework: JUnit Jupiter from `spring-boot-starter-test` (the brief says JUnit 6 with Spring Boot 4.0.0 pinned: both UNVERIFIED, checks C-01 and C-14). No Mockito and no `MockMvc`: Spring Boot 4 test support for `TestRestTemplate` and `MockMvc` moved and
is not assumed, so `HttpSupport` wraps `java.net.http.HttpClient` and bodies are checked by substring (`JsonText` helps with a few numeric fields), which keeps the tests independent of Jackson 3 types (item 29).

## 2. Inventory and count

Counted by reading each file for `@Test` annotations (118 in total; recount with the command in section 11).

| # | Class (path under `src/test/java/com/senior/phonerush/`) | Layer | Own Spring context | `@Test` methods |
|---|---|---|---|---|
| 1 | `SchemaConstraintsTest` | schema (SQL) | no (shared default) | 11 |
| 2 | `AtomicCheckoutTest` | service concurrency | no (shared default) | 14 |
| 3 | `UnsafeCheckoutTest` | service concurrency, flawed baseline | no (shared default; the strategy is built by hand) | 6 |
| 4 | `ExpiryTest` | service concurrency, injected clock | no (shared default) | 10 |
| 5 | `PhoneRushApiTest` | integration over HTTP | no (shared default) | 23 |
| 6 | `AdminApiTest` | integration, token `test-token-not-a-secret` | no (shared default) | 8 |
| 7 | `AdminDisabledApiTest` | integration, empty token | yes (`phonerush.admin.token=`) | 3 |
| 8 | `PoolExhaustionTest` | fault injection | yes (lab on, pool 2, connection timeout 300 ms, read lane 8) | 3 |
| 9 | `ReadLaneSheddingTest` | fault injection | yes (lab on, read lane 1/0/500 ms) | 3 |
| 10 | `DeadlineCancellationTest` | fault injection | yes (lab on) | 5 |
| 11 | `SecureDefaultsTest` | integration and configuration | no (shared default, lab off) | 9 |
| 12 | `LabEndpointsTest` | integration, lab on | yes (lab on) | 5 |
| 13 | `admission/AdmissionGateTest` | unit | not a Spring test | 10 |
| 14 | `api/RequestContextTest` | unit | not a Spring test | 8 |
| | Total | | | 118 |

Support classes in `support/` (no `@Test`): `AbstractPhoneRushTest` (shared base), `TestClockConfig` (`@TestConfiguration`, fixed start instant `2031-01-01T00:00:00Z`), `MutableClock`, `DbTestSupport`, `HttpSupport`, `JsonText`, `Concurrent`, `Waits`.

PREDICTED Surefire line at the end of `bash scripts/test.sh`: `Tests run: 118, Failures: 0, Errors: 0, Skipped: 0` followed by `BUILD SUCCESS` and `maven_exit_status=0`. The per-class lines are PREDICTED as 11, 14, 6, 10, 23, 8, 3, 3, 3, 5, 9, 5, 10, 8
(order in the Maven output is not guaranteed). Six Spring contexts are PREDICTED: the shared default one (seven classes reuse it) and five that declare their own `@SpringBootTest` properties; those five are `@DirtiesContext(AFTER_CLASS)` so their pool is closed afterwards.
Wall-clock time is UNVERIFIED (ESTIMATE: one to three minutes after the first compile, dominated by a handful of 300 ms to 1500 ms waits in the fault-injection classes and six context starts).

Connection arithmetic (ESTIMATE, from the code): the shared context keeps a pool of up to 10 for the whole run (`minimum-idle=10`); one own context at a time adds up to 10 (`PoolExhaustionTest` only 2); so the database sees at most about 20 pooled test connections
plus one-off connections (`DbTestSupport` opens one for 5 s). PostgreSQL allows 100 connections and reserves a few for superusers (default 3, UNVERIFIED), so about 97 remain; the test run leaves a wide margin (pending test P-06 measures it, item 47).

## 3. How to run

```bash
# working directory: week-02
bash scripts/test.sh
```

`test.sh` (1) starts or reuses the Compose database through `db-up.sh` (generating the random passwords on the first run), (2) removes every `PHONERUSH_*`, `SERVER_*` and `SPRING_*` variable from the environment so that a leftover value cannot change what the
tests expect (item 19), (3) exports only `PHONERUSH_TEST_JDBC_URL` (`jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush_test`) and `PHONERUSH_DB_PASSWORD` (read from `.run/db-app-password`, environment only), and (4) runs `bash scripts/_mvn.sh test`,
prints the Surefire summary and saves the output under `.run/results/`. The first run needs internet access so Maven can download the pinned dependencies (verify on the Mac).

Run one class (for example while fixing a failure). The password is placed in the environment of this one command only, never in an argument; do this in a shell without other `PHONERUSH_*` variables:

```bash
# working directory: week-02; the database must already be up (bash scripts/db-up.sh)
PHONERUSH_DB_PASSWORD="$(cat .run/db-app-password)" bash scripts/_mvn.sh -Dtest=ExpiryTest test
```

Do not enable JUnit or Surefire parallel execution: every class shares the schema `phonerush_test` and resets it before each test (item 47). Do not run `test.sh` while a scenario is running: both use the same Compose database (different schemas) and the same machine resources, and
the scenario timings would suffer.

## 4. Test-by-test catalogue

Descriptions come from the test names and bodies as read; "forced" means the interleaving is produced by a barrier, not by luck. Cross-references in this document such as `PhoneRushApiTest 7` or `LabEndpointsTest 13` use the ROW NUMBER of the
table in which the class appears: in the tables of sections 4.6 to 4.9, which cover two or three classes each, the row numbers continue across the classes.

### 4.1 `SchemaConstraintsTest` (11)

Plain SQL against `phonerush_test`; each test expects a specific constraint violation. These tests prove that correctness does not depend on application code alone.

| # | Method | Asserts |
|---|---|---|
| 1 | `negativeStockIsRejectedByTheCheckConstraint` | `available < 0` violates `available >= 0` |
| 2 | `availableAboveTotalIsRejected` | `available > total` violates the table check |
| 3 | `cartQuantityZeroIsRejected` | `qty = 0` violates `qty between 1 and 2` |
| 4 | `cartQuantityThreeIsRejectedButOneAndTwoAreAccepted` | boundary values 1 and 2 pass, 3 fails |
| 5 | `duplicateIdempotencyKeyIsRejectedAsDuplicateKey` | UNIQUE on `idempotency_key` raises a duplicate-key error |
| 6 | `secondActiveReservationForTheSameShopperAndSkuIsRejectedByThePartialIndex` | `reservations_one_active_per_shopper` rejects a second RESERVED row |
| 7 | `aConfirmedReservationAlsoBlocksANewActiveOne` | the partial index covers CONFIRMED as well |
| 8 | `anExpiredReservationDoesNotBlockANewReservedOne` | an EXPIRED row is outside the partial index, so a new RESERVED row is allowed |
| 9 | `reservationForAnUnknownSkuIsRejectedByTheForeignKey` | FK to `products` |
| 10 | `stockEventReasonMustBeOneOfTheFourKnownValues` | `RESERVE`, `EXPIRE`, `RESET`, `UNSAFE_RESERVE` only |
| 11 | `reservationStatusQuantityAndProductPriceAreChecked` | status enum, `qty > 0`, `price_minor > 0` checks |

### 4.2 `AtomicCheckoutTest` (14)

The correct strategy through `CheckoutService` with threads released together by `Concurrent.runTogether` (a ready latch and a go latch).

| # | Method | Asserts |
|---|---|---|
| 1 | `tenShoppersAndStockThreeGiveExactlyThreeReservationsAndSevenOutOfStock` | ten concurrent reserves: 3 succeed, 7 fail with 409 `out_of_stock` |
| 2 | `afterTheRushStockReconcilesAndStockEventsSumToMinusThree` | `available=0`, `reserved=3`, reconciled; the sum of stock-event deltas is -3 |
| 3 | `theThreeWinnersAreThreeDifferentShoppersEachHoldingOneReservedRow` | three distinct shoppers, one RESERVED row each |
| 4 | `sameKeyReplayedSequentiallyReturnsTheOriginalAndDecrementsOnce` | second call is a replay of the same reservation; one decrement |
| 5 | `sameKeySubmittedBySixThreadsOfTheSameShopperCreatesOneReservationAndFiveReplays` | one 201-equivalent and five replays under concurrency (the item 2 fix) |
| 6 | `sameKeyFromADifferentShopperIsRejectedWith422AndDoesNotChangeStock` | 422 `idempotency_key_reused` |
| 7 | `sameKeyFromTwoShoppersAtTheSameTimeLetsOneWinAndGivesTheOther422` | concurrent key reuse: one winner, one 422 |
| 8 | `secondReserveByTheSameShopperWithANewKeyGives409AlreadyReservedAndStockIsUnchanged` | partial unique index maps to 409 `already_reserved`; the transaction rolled back the decrement |
| 9 | `anEmptyCartGives404CartEmptyAndTouchesNothing` | 404 `cart_empty` |
| 10 | `aCartLineOfTwoWhenOnlyOneUnitExistsGivesOutOfStockAndStockStaysOne` | the conditional update checks the quantity, not just "some stock" |
| 11 | `tenShoppersWithQuantityTwoCartsShareStockThreeAsOneReservationOfTwoUnits` | quantity 2 each, stock 3: exactly one reservation of two units, one unit left |
| 12 | `stockResetToZeroGivesOutOfStockToEveryone` | zero stock is a valid state |
| 13 | `invalidStockValuesAreRejectedByTheFixtureResetWith400` | reset rejects values outside 0..1000 |
| 14 | `stockBoundariesZeroAndOneThousandAreAccepted` | boundaries accepted |

### 4.3 `UnsafeCheckoutTest` (6)

The flawed baseline, built by hand on the real repositories with a 150 ms gap. Thin subclasses of the repositories (`AllHaveReadInventory`, `GatedInventory`, `GatedReservations`) hold callers at barriers so that all of them read the same value: the lost update is FORCED, not probabilistic (this answers item 25 for the automated suite).

| # | Method | Asserts |
|---|---|---|
| 1 | `theBaselineOversellsMoreReservationsThanStockAndBreaksReconciliation` | more than 3 reservations exist; the inventory view is not reconciled |
| 2 | `theCheckConstraintsDidNotStopTheOversell` | the absolute write `read - qty` is a legal value, so the CHECK constraints stay silent |
| 3 | `theBaselineLosesUpdatesAndTheAuditTrailDisagreesWithTheStockRow` | stock events (`UNSAFE_RESERVE`) and the stock row disagree |
| 4 | `withoutConcurrencyTheBaselineLooksCorrectSoTheFlawIsARace` | sequential use produces the right counts: the flaw is only visible under concurrency |
| 5 | `aDuplicateKeyDecrementsTheStockTwiceInTheBaselineButOnlyOnceInTheAtomicStrategy` | forced duplicate-key interleaving: two decrements in the baseline, one in the atomic strategy |
| 6 | `theAtomicStrategyLeavesTwoUnitsWhenTheSameKeyArrivesTwiceAtOnce` | atomic control: stock 3 becomes 2 |

### 4.4 `ExpiryTest` (10)

Time is a `MutableClock` (`clock.advance`, `clock.setInstant`); no sleeps. Sweeps call `expiry.expireDue(clock.instant(), 50)`.

| # | Method | Asserts |
|---|---|---|
| 1 | `afterTheTtlOneSweepReleasesExactlyOneUnitAndRecordsAnExpireEvent` | one released, status EXPIRED, available 3, one `EXPIRE` and one `RESERVE` event, net delta 0 |
| 2 | `aSecondSweepReleasesNothingSoNothingIsRestoredTwice` | the second sweep returns 0; available stays 3 |
| 3 | `aReservationBeforeItsDeadlineIsNotExpired` | TTL minus one second: sweep returns 0 |
| 4 | `confirmAfterTheSweepGives409ReservationExpired` | 409 `reservation_expired`; stock stays 3 |
| 5 | `confirmAfterTheDeadlineButBeforeAnySweepAlsoGives409AndALaterSweepStillRestoresExactlyOneUnit` | the guard uses time, not the sweep; the failed confirm leaves status RESERVED; a later sweep restores one unit |
| 6 | `confirmBeforeTheDeadlineSucceedsAndALaterSweepDoesNotReleaseIt` | CONFIRMED with a `SIM-` payment reference; the sweep ignores it |
| 7 | `anExpiredReservationFreesTheShopperToReserveAgain` | the partial index no longer blocks; a new reservation is created |
| 8 | `confirmAndExpiryReleasedTogetherAtExactlyTheDeadlineAlwaysEndExpired` | repeated rounds with the clock frozen at `expires_at`: confirm gets 409, the sweep releases one; always EXPIRED (frozen clock makes it deterministic) |
| 9 | `confirmAndExpiryReleasedTogetherJustBeforeTheDeadlineAlwaysEndConfirmed` | one millisecond before the deadline: confirm succeeds, the sweep releases nothing |
| 10 | `twoConcurrentSweepersOverThreeDueReservationsReleaseEachExactlyOnce` | two sweepers release three units in total, three `EXPIRE` events |

### 4.5 `PhoneRushApiTest` (23)

Real HTTP against the shared context (lab off). Selected assertions are exact status codes and `"error":"..."` substrings.

| # | Method | Asserts |
|---|---|---|
| 1 | `tenShoppersFillCartsThenExactlyThreeReservationsSucceedAndSevenAreOutOfStock` | the acceptance fixture over HTTP: ten cart adds 200, three 201, seven 409 `out_of_stock` |
| 2 | `afterTheFlashSaleTheInventoryShowsZeroAvailableAndIsReconciled` | `/inventory` shows 0 available, 3 reserved, `reconciled:true` |
| 3 | `aReservationResponseCarriesIdStatusAndExpiryFromTheInjectedClock` | `expiresAt` equals the injected clock plus the TTL |
| 4 | `replayingTheSameKeyReturns200WithReplayedTrueAndTheSameReservation` | 200 with `replayed:true` |
| 5 | `theSameKeyForAnotherShopperGives422IdempotencyKeyReused` | 422 |
| 6 | `aSecondReservationWithANewKeyGives409AlreadyReserved` | 409 |
| 7 | `aMissingIdempotencyKeyGives400` | 400 `invalid_request` |
| 8 | `malformedIdempotencyKeysGive400` | too short, too long, bad characters |
| 9 | `anUnknownShopperWithoutACartGets404CartEmpty` | 404 `cart_empty` |
| 10 | `badShopperIdsGive400OnCartAndCheckoutPaths` | id validation |
| 11 | `cartQuantityZeroThreeOrMissingGives400AndAValidCartLineIsReadBack` | body validation and read-back |
| 12 | `addingToACartForAnUnknownSkuGives404UnknownSku` | 404 |
| 13 | `theProductEndpointReturnsThePriceAndCurrency` | `priceMinor` 4999900, `INR` |
| 14 | `holdMsWithoutLabModeGives400LabOnly` | 400 `lab_only` |
| 15 | `confirmingWithSimulatedOkGives200ConfirmedAndAReplayIsMarkedReplayed` | CONFIRMED, second confirm `replayed:true` |
| 16 | `aDeclinedPaymentGives402AndLeavesTheReservationUnchanged` | 402 `payment_declined`; status RESERVED |
| 17 | `confirmWithAnUnknownMethodOrNoMethodGives400` | 400 |
| 18 | `confirmingARandomUuidGives404AndANonUuidGives400` | 404 and 400 |
| 19 | `aReservationCanBeReadByIdAndAnUnknownIdGives404` | `GET /reservations/{id}` |
| 20 | `aValidRequestIdIsEchoedAndAnInvalidOneIsReplacedByAGeneratedUuid` | `X-Request-Id` handling (log-forging characters are not echoed) |
| 21 | `anInvalidDeadlineHeaderGives400AndAValidOneIsAccepted` | `X-Deadline-Ms` 1..30000 |
| 22 | `anUnknownPathAndAWrongMethodUseTheApiErrorBodyShape` | the error body shape for framework errors |
| 23 | `errorBodiesNeverContainExceptionNamesPackagesOrSql` | no class names, packages or SQL in any error body |

### 4.6 `AdminApiTest` (8) and `AdminDisabledApiTest` (3)

| # | Class and method | Asserts |
|---|---|---|
| 1 | `AdminApiTest.aWrongTokenGives401AndAMissingTokenGives401` | 401 for both |
| 2 | `theCorrectTokenGives200` | 200 |
| 3 | `resetWithoutTheConfirmationValueGives400AndChangesNothing` | the exact `confirm=RESET-PHONERUSH` is required; data untouched |
| 4 | `resetWithConfirmAndStockFiveSetsTotalAndAvailableAndEmptiesReservationsAndCarts` | total and available 5; carts, reservations, events emptied |
| 5 | `stockAboveOneThousandOrNegativeOrNotANumberGives400` | stock validation |
| 6 | `expireReturnsTheNumberOfReleasedReservationsUsingTheInjectedClock` | `{"expired":N}` follows the mutable clock |
| 7 | `statsListTheAdmissionLanesThePoolAndTheExpiryCounters` | `/admin/stats` structure |
| 8 | `theTokenIsNeverEchoedInAnyResponseBodyOrHeader` | no response contains the token |
| 9 | `AdminDisabledApiTest.statsGives503AdminDisabledWithoutAToken` | 503 `admin_disabled` while the token is empty |
| 10 | `everyAdminEndpointStaysClosedEvenWhenATokenIsPresented` | an empty configured token never matches a presented one |
| 11 | `publicEndpointsStillWorkWhileAdminIsDisabled` | the shop works without admin |

### 4.7 `PoolExhaustionTest` (3), `ReadLaneSheddingTest` (3), `DeadlineCancellationTest` (5)

Own contexts; waits are bounded polls on `/admin/stats` (`Waits.until(limit, condition, message)`), each class has `@Timeout(60)`.

| # | Class and method | Asserts |
|---|---|---|
| 1 | `PoolExhaustionTest.aThirdReadGets503DbBusyWithinAboutTheConnectionTimeoutWhileTwoHoldsPinTheWholePool` | pool 2, two 1500 ms `/lab/hold` calls; a third needing a connection gets 503 `db_busy` within about 300 ms (bounded above generously) |
| 2 | `afterTheHoldsFinishTheProductReadSucceedsAgainAndThePoolIsIdle` | recovery: reads work again; `pool.active` returns to 0 |
| 3 | `aReserveWhileThePoolIsExhaustedGets503DbBusyLeavesStockUntouchedAndWorksAfterwards` | a failed checkout leaves stock intact; checkout works afterwards |
| 4 | `ReadLaneSheddingTest.aReadWhileTheReadLaneIsFullIsShedWith503AdmissionRejectedAndRetryAfter` | read lane 1/0: the second read gets 503 `admission_rejected` with `Retry-After` |
| 5 | `theCheckoutLaneStillServesAReserveWhileTheReadLaneIsSaturated` | protected checkout capacity |
| 6 | `afterTheHoldEndsReadsWorkAgainAndTheStatsCountedTheShedRequest` | recovery and the lane counters |
| 7 | `DeadlineCancellationTest.aStatementWithAShortDeadlineIsCancelledAndAnswered504QuicklyInsteadOfRunningFor3Seconds` | `/lab/slow?ms=3000&deadlineMs=300` gives 504 `deadline_exceeded`, no exception text, under 2500 ms |
| 8 | `afterTheCancellationTheConnectionIsBackInThePoolAndReadsWork` | `/products` works; `pool.active` returns to 0 |
| 9 | `moreCancellationsThanThePoolSizeNeverLeakAConnection` | pool-size-plus-two cancellations leave no leaked connection |
| 10 | `aStatementThatFinishesBeforeItsDeadlineSucceeds` | 200 with `sleptMs` and `deadlineMs` in the body |
| 11 | `outOfRangeSlowParametersGive400` | `ms` 1..5000, `deadlineMs` 0..5000 |

Note: `/lab/slow` catches the `SQLException` itself, so `DeadlineCancellationTest` does NOT prove the handler's 57014 mapping (pending P-01, item 7).

### 4.8 `SecureDefaultsTest` (9) and `LabEndpointsTest` (5)

| # | Class and method | Asserts |
|---|---|---|
| 1 | `SecureDefaultsTest.labEndpointsDoNotExistWhenLabModeIsOff` | all five `/lab/*` paths give 404 and no `LabController` bean exists |
| 2 | `healthIsExposedAndReportsUp` | `/actuator/health` status UP |
| 3 | `metricsAreExposed` | `/actuator/metrics` lists names |
| 4 | `sensitiveActuatorEndpointsAreNotExposed` | `env`, `heapdump`, `beans`... are not exposed |
| 5 | `theServerIsBoundToTheLoopbackAddress` | the property `server.address` is `127.0.0.1` (property only, item 43, pending P-07) |
| 6 | `unboundedAdmissionIsRefusedWithoutLabModeButAcceptedWithIt` | `IllegalStateException` mentioning `phonerush.lab.enabled=true` |
| 7 | `theUnsafeCheckoutIsRefusedWithoutLabModeButAcceptedWithIt` | same for `phonerush.reservation.mode=unsafe` |
| 8 | `unknownModesAndAnInvalidTtlAreRefused` | startup validation |
| 9 | `theRunningApplicationUsesTheAtomicStrategyByDefault` | the injected strategy is `AtomicCheckoutStrategy` |
| 10 | `LabEndpointsTest.contextEndpointShowsTheRequestIdSurvivingOnlyOnThreadsThatUsedWrap` | request thread and `wrap`ped threads see the id; naive platform and virtual threads see `none` |
| 11 | `contextEndpointUsesTheGeneratedIdWhenNoneIsSent` | generated id |
| 12 | `pinAndNopinReturnTheirVariantNamesAndAVirtualThreadFlag` | `synchronized` and `reentrantlock` variants; `virtualThread` false on platform threads |
| 13 | `msOutOfRangeOrNotANumberGives400` | parameter validation |
| 14 | `holdAndTheProductHoldKnobWorkInLabModeAndAreRangeChecked` | `/lab/hold` and `holdMs` in range |

### 4.9 `AdmissionGateTest` (10) and `RequestContextTest` (8)

Pure unit tests (no Spring, no database).

| # | Class and method | Asserts |
|---|---|---|
| 1 | `AdmissionGateTest.maxConcurrencyIsNeverExceededUnderSixteenThreads` | the observed maximum in-flight never exceeds `maxConcurrent` |
| 2 | `aFullWaitingRoomGivesAdmissionRejected503WithRetryAfterOne` | queue full: 503 `admission_rejected`, `retryAfterSeconds` 1 |
| 3 | `waitingLongerThanTheMaxWaitGivesAdmissionRejected` | wait timeout counts as `rejectedWaitTimeout` |
| 4 | `anAlreadySpentDeadlineGives504DeadlineExceededAndTheWorkNeverRuns` | non-positive remaining time: 504 and the work is not called |
| 5 | `aRemainingDeadlineSmallerThanTheMaxWaitCapsTheWait` | the wait is `min(maxWaitMs, remaining)` |
| 6 | `thePermitIsReleasedWhenTheWorkThrows` | no permit leak on exceptions |
| 7 | `unboundedModeAdmitsMoreThanMaxConcurrentAtTheSameTime` | the lab-only mode really does not limit |
| 8 | `statsCountersAreConsistentAfterTimeoutsAndAdmissions` | counters add up |
| 9 | `anUncontendedCallReturnsTheWorkResultWithoutQueueing` | fast path |
| 10 | `invalidConstructorArgumentsAreRejected` | `maxConcurrent >= 1`, `maxQueue >= 0`, `maxWaitMs >= 0` |
| 11 | `RequestContextTest.wrapPropagatesTheRequestIdToAnotherThread` | `wrap` carries the context |
| 12 | `anUnwrappedTaskOnAnotherThreadSeesNone` | the ThreadLocal does not follow |
| 13 | `wrapSupplierReturnsTheValueComputedUnderTheCapturedContext` | `wrapSupplier` |
| 14 | `wrapRestoresTheContextThatWasBoundOnTheRunningThread` | the executor thread's own context is restored afterwards |
| 15 | `aTinyDeadlineEventuallyMakesRequireTimeThrow504` | 504 once the deadline passes |
| 16 | `remainingMsIsBoundedByTheDeadlineAndDecreasesNeverBelowZero` | monotone, non-negative |
| 17 | `aContextWithoutADeadlineHasUnlimitedTime` | `Long.MAX_VALUE` semantics |
| 18 | `clearingLeavesNoContextBehind` | `clear()` removes the ThreadLocal |

(Rows 1-10 belong to `AdmissionGateTest` and rows 11-18 to `RequestContextTest`: 10 and 8 methods.)

## 5. Determinism

- **Barriers, not sleeps.** `Concurrent.runTogether` starts every task on its own daemon thread, waits until all are ready (a `CountDownLatch`), and releases them with one `countDown`: the burst is as simultaneous as the JVM allows.
  `UnsafeCheckoutTest` goes further and FORCES the harmful interleaving with `CyclicBarrier`s inside thin repository subclasses.
- **Injected clock.** `TestClockConfig` provides a `@Primary` `MutableClock` starting at `2031-01-01T00:00:00Z`; `AbstractPhoneRushTest` resets it before every test. Expiry tests move time by `advance` or `setInstant`; the race tests freeze it at the exact deadline or
  one millisecond before it, which turns "confirm versus expire" into a deterministic assertion (the real production race needs concurrent wall-clock time, which is why S02-04 reports it instead of asserting the winner).
- **Bounded polls.** Where a condition depends on another thread (a hold starting, the pool going idle) the tests use `Waits.until(limit, condition, message)`, which polls up to a limit and then fails with a message that includes `/admin/stats`. The few unavoidable timing assertions are generous upper bounds.
- **Known state.** `@BeforeEach` resets the clock and calls `FixtureService.reset(3)`, which empties carts, reservations and stock events of the test schema and sets total and available to 3. Tests do not depend on each other or on execution order.
- **Sequential execution is a requirement.** All classes share the schema `phonerush_test`; Surefire's default (sequential) must not be changed (item 47).
- **Own contexts are closed.** Five classes use `@DirtiesContext(AFTER_CLASS)`; the shared context is closed at the end of the JVM.
- **No hidden environment.** `test.sh` removes `PHONERUSH_*`, `SERVER_*` and `SPRING_*` variables first; `DbTestSupport` takes the URL and password only from `PHONERUSH_TEST_JDBC_URL` and `PHONERUSH_DB_PASSWORD`.

## 6. Negative-test catalogue

| Input or condition | Expected | Test |
|---|---|---|
| missing `Idempotency-Key` | 400 `invalid_request` | `PhoneRushApiTest` 7 |
| key shorter than 8, longer than 64, or with characters outside `[A-Za-z0-9_-]` | 400 | `PhoneRushApiTest` 8 |
| same key, different shopper | 422 `idempotency_key_reused` | `AtomicCheckoutTest` 6, 7; `PhoneRushApiTest` 5 |
| second reservation with a new key | 409 `already_reserved` | `AtomicCheckoutTest` 8; `PhoneRushApiTest` 6 |
| empty cart | 404 `cart_empty` | `AtomicCheckoutTest` 9; `PhoneRushApiTest` 9 |
| quantity 0, 3 or missing | 400 `invalid_request` | `PhoneRushApiTest` 11; `SchemaConstraintsTest` 3, 4 |
| unknown SKU on cart or product | 404 `unknown_sku` | `PhoneRushApiTest` 12 |
| malformed shopper id | 400 | `PhoneRushApiTest` 10 |
| no stock, or quantity above stock | 409 `out_of_stock` | `AtomicCheckoutTest` 1, 10, 12 |
| unknown confirm method or none | 400 | `PhoneRushApiTest` 17 |
| `SIMULATED_DECLINE` | 402 `payment_declined`, state unchanged | `PhoneRushApiTest` 16 |
| confirm of a random UUID, of a non-UUID | 404, 400 | `PhoneRushApiTest` 18 |
| confirm after the deadline | 409 `reservation_expired` | `ExpiryTest` 4, 5, 8 |
| invalid `X-Deadline-Ms` (non-numeric, 0, above 30000) | 400 | `PhoneRushApiTest` 21 |
| unknown path or wrong method | `ApiError` body shape | `PhoneRushApiTest` 22 |
| `holdMs` without lab mode | 400 `lab_only` | `PhoneRushApiTest` 14 |
| lab parameters out of range | 400 | `LabEndpointsTest` 13, 14; `DeadlineCancellationTest` 11 |
| admin without token, wrong token | 503 `admin_disabled` (no token configured) or 401 | `AdminApiTest` 1; `AdminDisabledApiTest` 9, 10 |
| reset without `confirm=RESET-PHONERUSH`, stock outside 0..1000 | 400 | `AdminApiTest` 3, 5; `AtomicCheckoutTest` 13 |
| lab endpoints with lab mode off | 404 | `SecureDefaultsTest` 1 |
| unsafe strategy or unbounded admission without lab mode | startup refusal | `SecureDefaultsTest` 6, 7 |
| bad TTL, bad mode, bad lane arguments | refusal | `SecureDefaultsTest` 8; `AdmissionGateTest` 10 |
| negative stock, available above total, orphan SKU, bad enums | database constraint error | `SchemaConstraintsTest` 1, 2, 9, 10, 11 |
| pool exhausted | 503 `db_busy` | `PoolExhaustionTest` 1, 3 |
| lane full | 503 `admission_rejected` with `Retry-After` | `ReadLaneSheddingTest` 4; `AdmissionGateTest` 2, 3 |
| error bodies must not leak exceptions, packages or SQL | substring check | `PhoneRushApiTest` 23; `DeadlineCancellationTest` 7 |

Not covered by any automated negative test: oversized JSON bodies (item 16, P-04), non-lab statement timeouts (P-01), deadlock victims (P-02), admin token guessing at volume (item 17).

## 7. Concurrency coverage and its honest limits

Covered with real PostgreSQL row locks and real transactions:

| Risk | Test | Strength |
|---|---|---|
| ten buyers, three phones | `AtomicCheckoutTest` 1-3, `PhoneRushApiTest` 1 | simultaneous release through a latch; the interleaving inside PostgreSQL is not forced |
| duplicate key, same shopper, six threads | `AtomicCheckoutTest` 5 | simultaneous; exercises the replay-after-failed-decrement path of item 2 only when the timing lines up |
| duplicate key, two shoppers | `AtomicCheckoutTest` 7 | one winner, one 422 |
| lost update in the flawed baseline | `UnsafeCheckoutTest` 1-5 | forced by barriers: deterministic |
| confirm versus expire | `ExpiryTest` 8, 9 | deterministic via the frozen clock and the guarded updates; the true wall-clock race is not reproduced |
| two sweepers | `ExpiryTest` 10 | simultaneous release; exactly-once by the guarded `UPDATE ... RETURNING` |
| admission lane bound | `AdmissionGateTest` 1, 7 | sixteen threads; no timing assertions |

Honest limits:

1. The atomic tests cannot prove the absence of a race (a mutation that removes the `available >= :qty` guard fails them through the CHECK constraint or the count, but a subtler mutation could pass by luck); the proof is the SQL statement itself, the schema constraints and repeated scenario runs.
2. No test covers the lock-order deadlock between the expiry sweep and a re-checkout (item 18, pending P-02); the PostgreSQL deadlock detector's roughly one-second delay would make such a test slow and the 503 mapping is therefore unverified.
3. No test replays a key whose reservation has expired (items 24, 36, pending P-12) or exercises a declined payment against an expired reservation (item 34, pending P-14).
4. The deadline gap (item 33, pending P-13): no test shows that a caller deadline shorter than a running checkout statement fails to cancel it.
5. `PoolExhaustionTest` uses a 300 ms connection timeout and `ReadLaneSheddingTest` a one-permit lane; production-like values are only exercised by the scenarios.
6. Virtual-thread behaviour is not tested: `LabEndpointsTest` runs on platform threads (pending P-08); pinning needs the scenario S02-09 and JFR.

## 8. Scripted assertions as automated tests

The ten scenarios (`scenarios/S02-NN.sh`) contain assertions counted by reading: S02-01 18, S02-02 22, S02-03 14, S02-04 23, S02-05 12 per phase plus 1 conditional, S02-06 8 per pool size, S02-07 11 per phase plus up to 2 conditional, S02-08 15 plus 1 conditional,
S02-09 14, S02-10 14. A run ends with `scenario_result=PASS|FAIL assertions=N failed=M`. They complement the JUnit tests: they cross a process boundary (shell, curl, a separate JVM, the real Compose database) and run under load, but they are slower and
less precise (clock-free, timing-dependent). Mapping of invariants to both layers is in [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md). They are listed in [09-SCENARIOS.md](09-SCENARIOS.md).

## 9. Complementary non-automated checks

- `bash scripts/db.sh invariants [schema]`: INV-STOCK computed in SQL (`inv_stock_ok`, `oversold`, `reserved`, `confirmed`, `available`) after any experiment.
- `bash scripts/db.sh plan`: `EXPLAIN (ANALYZE, BUFFERS)` of the checkout `UPDATE` and the expiry queries inside a rolled-back transaction (evidence that the primary-key update and the partial expiry index are used; plan shape is UNVERIFIED).
- `bash scripts/db.sh activity` and `locks`: sessions, wait events and locks during a scenario.
- The C-12 manual drill in [17-VERIFICATION.md](17-VERIFICATION.md) for the 57014 mapping.
- Reading `docs/06b-SOURCE-LISTING-TEST.md` against the files after any edit (the listing is generated by a tool).

## 10. Pending tests (P-01 to P-15)

None of these exists. Each is specified so that it can be added without redesign (they reuse `AbstractPhoneRushTest`, `Concurrent`, `Waits`, `HttpSupport`).

| ID | Gap | Sketch | Reason it matters | Item |
|---|---|---|---|---|
| P-01 | non-lab statement timeout mapping (SQLSTATE 57014) through `ApiExceptionHandler` | own context with lab mode on and a server-side limit that is shorter than the statement (for example `spring.datasource.hikari.connection-init-sql=SET statement_timeout=200`); call `GET /lab/hold?ms=1500`; assert 504 `deadline_exceeded` through the handler and record which branch fired (`QueryTimeoutException` or the 57014 cause chain) | the only proof that `QueryTimeoutException` or the cause-chain check produces 504 | 7, 30 |
| P-02 | deadlock mapping: 40P01 becomes 503 `db_busy` | two threads: one holds the reservation row (`SELECT ... FOR UPDATE`) then wants the inventory row; the other holds the inventory row then wants the reservation row; assert exactly one 503 and that stock still reconciles; expect about one second of wait (`deadlock_timeout` default 1 s) | the lock-order hazard is only argued | 18, 30 |
| P-03 | expiry worker scheduling | own context with `phonerush.expiry.worker-enabled=true`, `interval-ms=100`, `ttl` small via the mutable clock; poll until the reservation is EXPIRED without calling `/admin/expire` | `@Scheduled` wiring, the `fixedDelayString` placeholder and the enabled flag are untested | 30 |
| P-04 | JSON body size | `POST` a multi-megabyte body to `/checkout` or `PUT` to `/carts`; expect 413 or 400 and bounded memory once a cap exists | currently expected to be accepted (unbounded buffering) | 16, 30 |
| P-05 | concurrent admin reset during checkout | run `fixture.reset` while ten checkouts run; assert INV-STOCK after both finish | reset deletes rows a checkout may be using | 30 |
| P-06 | shared-context connection count | after the whole suite, query `pg_stat_activity` for `phonerush_app` sessions in `phonerush_test`; assert at most 20 plus a margin | the arithmetic in section 2 is an estimate | 30, 47 |
| P-07 | real-socket loopback bind | read the Tomcat connector's local address, or connect to the port through a non-loopback interface address and expect failure | `SecureDefaultsTest` 5 checks a property only | 43 |
| P-08 | `--vthreads` effect | own context with `spring.threads.virtual.enabled=true`; `GET /lab/nopin?ms=1` must report `virtualThread:true`; `/admin/stats` `virtualThreads` true | proves the switch (C-06) in CI instead of by hand | 29, 42 |
| P-09 | `LoadGenerator` behaviour | unit tests for the loopback guard, the `{n}` substitution, the measured-window accounting, the `percentiles_optimistic` flag, the 1..200 user cap | the tool produces every performance number | 46 |
| P-10 | `FlashSaleClient` parsing | unit tests for the regex extraction of `reservationId`, `replayed`, `error`, and the key modes | the scenarios assert on its output | 29 |
| P-11 | read-lane shedding of `GET /reservations/{id}` | like `ReadLaneSheddingTest` but calling the reservation endpoint while `/lab/hold` occupies the lane | the item 5 fix has no direct test | 5 |
| P-12 | replay of an EXPIRED key | reserve, advance the clock, sweep, repeat the same key: expect 200, `replayed:true`, status EXPIRED (documented choice, ADR-004) | the behaviour is a design choice with no test | 24, 36 |
| P-13 | deadline versus a running checkout statement | hold the inventory row lock from another connection, send a reserve with `X-Deadline-Ms: 300`, and time the answer: PREDICTED to wait up to the 5 s transaction timeout, not 300 ms | documents the gap until it is closed | 33 |
| P-14 | confirm of an EXPIRED reservation with a declined payment | expire a reservation, then confirm with `SIMULATED_DECLINE`: PREDICTED 402 (not 409) because the payment is attempted before the status check; with `SIMULATED_OK` PREDICTED 409 | pins the authorised-but-expired hazard | 34, 36 |
| P-15 | work outside the admission lanes | with the checkout lane saturated (permits held by slow work) call `POST /admin/expire` and `GET /lab/context`: PREDICTED to be served (they bypass the lanes); with the pool exhausted `POST /admin/expire` PREDICTED 503 `db_busy` | documents that the lanes do not protect against admin and lab traffic | 35 |

Not applicable in Week 02 (reasons): browser UI tests (no UI; the Angular front end belongs to later weeks), contract tests with a consumer (single service), Testcontainers (ADR-012: the Compose database is shared by tests, scenarios and `psql`), mutation-testing tools (not installed here).

## 11. Verification commands (for check C-14)

```bash
# working directory: week-02
grep -rhoE '@Test\b' src/test/java | wc -l
# PREDICTED: 118
for f in $(grep -rlE '@Test\b' src/test/java); do printf '%s %s\n' "$(grep -cE '@Test\b' "$f")" "$f"; done | sort -k2
# PREDICTED counts: 11 SchemaConstraintsTest, 14 AtomicCheckoutTest, 6 UnsafeCheckoutTest, 10 ExpiryTest, 23 PhoneRushApiTest, 8 AdminApiTest, 3 AdminDisabledApiTest, 3 PoolExhaustionTest,
#                   3 ReadLaneSheddingTest, 5 DeadlineCancellationTest, 9 SecureDefaultsTest, 5 LabEndpointsTest, 10 AdmissionGateTest, 8 RequestContextTest
bash scripts/test.sh
# PREDICTED: Tests run: 118, Failures: 0, Errors: 0, Skipped: 0 ... BUILD SUCCESS ... maven_exit_status=0
```

## 12. Results template (blank)

| Field | Value |
|---|---|
| Date | |
| Machine, JDK, Maven, Docker Desktop | |
| PostgreSQL server version | |
| `bash scripts/test.sh` exit status | |
| Surefire total line | |
| Wall-clock time | |

| Class | Predicted | Run | Failures | Errors | Skipped |
|---|---|---|---|---|---|
| SchemaConstraintsTest | 11 | | | | |
| AtomicCheckoutTest | 14 | | | | |
| UnsafeCheckoutTest | 6 | | | | |
| ExpiryTest | 10 | | | | |
| PhoneRushApiTest | 23 | | | | |
| AdminApiTest | 8 | | | | |
| AdminDisabledApiTest | 3 | | | | |
| PoolExhaustionTest | 3 | | | | |
| ReadLaneSheddingTest | 3 | | | | |
| DeadlineCancellationTest | 5 | | | | |
| SecureDefaultsTest | 9 | | | | |
| LabEndpointsTest | 5 | | | | |
| AdmissionGateTest | 10 | | | | |
| RequestContextTest | 8 | | | | |
| Total | 118 | | | | |

Failure log (copy the first failing assertion message, never a password):

| Test | Message | Suspected cause | Fix or item |
|---|---|---|---|
| | | | |

## 13. Mutation thinking: which test notices which defect

A thought experiment (not executed): if the code or schema were changed in the way shown, which test is predicted to fail first? "none" marks a gap.

| Mutation | First test to notice | Gap |
|---|---|---|
| remove `AND available >= :qty` from the decrement | `AtomicCheckoutTest` 1 (the CHECK `available >= 0` turns the extra buyers into a database error instead of 409) | none |
| replace the conditional update by read-then-write in `AtomicCheckoutStrategy` | `AtomicCheckoutTest` 1, 2 only if the timing races; otherwise none | the atomic suite does not force the interleaving; `UnsafeCheckoutTest` tests the baseline class, not a mutated atomic one |
| drop the UNIQUE on `idempotency_key` | `SchemaConstraintsTest` 5, `AtomicCheckoutTest` 5 | none |
| drop `reservations_one_active_per_shopper` | `SchemaConstraintsTest` 6, 7, 8; `AtomicCheckoutTest` 8 | none |
| remove the key re-read after a failed decrement (item 2) | `AtomicCheckoutTest` 5 only on a lucky interleaving | timing dependent |
| remove `status = 'RESERVED'` from the expiry update | `ExpiryTest` 2, 6 | none |
| remove `expires_at > :now` from the confirm update | `ExpiryTest` 5, 8 | none |
| replace the injected clock by `now()` in SQL | `ExpiryTest` (all time-moving tests) | none |
| let the unsafe strategy start without lab mode | `SecureDefaultsTest` 7 | none |
| make admin accept an empty token | `AdminDisabledApiTest` 10 | none |
| echo the token in a response | `AdminApiTest` 8 | none |
| remove `RequestContext.wrap` propagation | `RequestContextTest` 11; `LabEndpointsTest` 10 | none |
| drop the read lane from `ReservationController` (undoing item 5) | none | P-11 |
| drop the 57014 branch of the handler (item 7) | none | P-01 |
| map lock failures to 500 again | none | P-02 |
| raise `maximum-pool-size` default | none (tests set their own pool sizes) | scenarios S02-06, S02-08 |
| remove `Retry-After` from `admission_rejected` | `AdmissionGateTest` 2, `ReadLaneSheddingTest` 4 | none |
| shorten a transaction timeout below the lab holds | `LabEndpointsTest` 14; `PoolExhaustionTest` 1 | none |

## 14. Limitations (summary)

- Never compiled or run: every API call is UNVERIFIED against Spring Boot 4 / Spring 7 / Jackson 3 (item 29, check C-14).
- Tests share one PostgreSQL schema and must run sequentially; they cannot run next to a scenario (items 43, 47).
- The atomic-checkout race is not forced (section 7); the baseline race is.
- Six behaviours are named as untested in item 30; four more were found while documenting (items 33, 34, 36, 43).
- The generation machine had no database: all SQL behaviour (row-lock waiting, `READ COMMITTED` re-evaluation of a conditional update, error codes) is argued from PostgreSQL documentation knowledge and is UNVERIFIED until C-12, C-13 and C-14 are run.
