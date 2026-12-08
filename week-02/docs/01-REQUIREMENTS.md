# 01 - Requirements (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. Requirements describe intended behaviour read from the generated code; nothing here was
observed at run time. Labels: PREDICTED, ILLUSTRATIVE, ESTIMATE, UNVERIFIED. Evidence columns say where evidence will be
recorded, not that it exists: every evidence cell in this file is "pending: run on the Mac".

Navigation: [README](../README.md) | [02 Setup](02-SETUP.md) | [03 Architecture](03-ARCHITECTURE.md) |
[04 Concepts](04-CONCEPTS.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) |
[17 Verification](17-VERIFICATION.md) | [ADR index](adr/README.md) | repository files:
[ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md),
[SCENARIO_COVERAGE (repository)](../../00-foundation/SCENARIO_COVERAGE.md), [SCENARIO_COVERAGE (week)](../SCENARIO_COVERAGE.md),
[CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md)

Identifier scheme used across all Week 02 documents:

| Prefix | Meaning | Range |
|---|---|---|
| UC-nn | Use case | UC-01 .. UC-14 |
| FR-nn | Functional requirement | FR-01 .. FR-27 |
| NFR-nn | Non-functional requirement | NFR-01 .. NFR-14 |
| INV-NAME | Invariant (must hold at all times, tested or asserted); named, not numbered | 15 invariants, section 6 |
| AC-nn | Acceptance criterion (a pass/fail statement) | AC-01 .. AC-20 |
| AS-nn | Assumption | AS-01 .. AS-12 |
| S02-nn | Scenario | S02-01 .. S02-10 |
| C-nn | Verification check, defined in [17 section 4](17-VERIFICATION.md) | C-01 .. C-20 |

Source paths below are relative to `src/main/java/com/senior/phonerush/` unless they start with `scripts/`, `scenarios/`,
`src/`, `db/` or are a named root file. Test names are written `Class#method`; the classes are in
`src/test/java/com/senior/phonerush/` (the packages `admission` and `api` hold `AdmissionGateTest` and `RequestContextTest`).
"Known defect N" means "[17 section 8](17-VERIFICATION.md) item N" (the numbered list reproduced from the generation brief).

## 1. Business context and purpose

PhoneRush is a fictional online shop running a flash sale of one limited smartphone, the PhoneRush X1 (SKU `PHONE-001`,
4,999,900 minor units of INR, simulated). Three units exist. Ten shoppers (`S001` .. `S010`) all try to buy at the same instant.
The shop must:

- let all ten put the phone in a cart (a cart is an intention, not a promise);
- at checkout, hand out exactly three reservations and answer the other seven "out of stock" at once;
- never let a retry or a double click take a second unit;
- give stock back when a shopper walks away without paying, and never both confirm and release the same reservation;
- stay honest and responsive when requests arrive faster than the database can serve them: shed the excess quickly instead of
  queueing without bound, and keep the money path (checkout, confirm) alive while browsing is saturated.

The week is a study of the database and thread layer under contention (transactions, constraints, connection pools, Little's
Law, platform versus virtual threads, admission control), not of shop features. Every shopper, SKU and amount is invented and
every payment is simulated. Business purpose of the engineering: protect inventory correctness first, then availability of
the checkout path, then browsing; and learn to prove each claim with evidence from the database rather than folklore.

## 2. Actors

| Actor | Kind | Goal | Interface |
|---|---|---|---|
| Shopper (`S001` .. `S010`; any id matching `[A-Za-z0-9_-]{1,32}` is accepted) | Human or app, untrusted | Fill a cart, reserve, pay | `PUT /carts/...`, `POST /checkout/.../reserve`, `POST /reservations/{id}/confirm`, reads |
| Administrator / operator | Trusted human with `.run/admin-token` | Sweep expiry now, reset the fixture, read live statistics | `POST /admin/expire`, `POST /admin/fixture/reset`, `GET /admin/stats` with `X-Admin-Token` |
| Expiry worker | System (`@Scheduled`) | Release unpaid reservations automatically | `ExpiryWorker` calling `ExpiryService` |
| Lab operator (the learner) | Trusted human on the same machine | Run scenarios, start the flawed baseline, saturate the pool, take thread dumps and JFR recordings | `scripts/*.sh`, `/lab/*`, `lab/` tools |
| Lab tools | Programs | Generate bounded load and the flash-sale flow | `LoadGenerator`, `FlashSaleClient`, `LittleLaw` (loopback only) |
| PostgreSQL 16 | Supporting system (Docker Compose container, a real database) | Store inventory, carts, reservations, events; arbitrate concurrency | JDBC through HikariCP on `127.0.0.1:20202` |
| Simulated payment provider | Internal pure function | Authorise or decline | `SimulatedPayment` (no network, no database, outside any transaction) |
| Flawed baseline instance | Lab-only second application instance | Demonstrate the lost update | Port 20203, schema `baseline`, `UnsafeCheckoutStrategy` |

Trust boundaries and abuse cases are in [12 Security](12-SECURITY.md).

## 3. Use cases

| ID | Use case | Actor | Main flow | Alternative or failure flows |
|---|---|---|---|---|
| UC-01 | See the product and its availability | Shopper | `GET /products/PHONE-001` returns name, price, currency, `available` | 404 `unknown_sku`; 503 `admission_rejected` or `db_busy` when saturated; 400 `lab_only` for `holdMs` outside lab mode |
| UC-02 | Add to cart | Shopper | `PUT /carts/{shopper}/items/{sku}` with `qty` 1 or 2 upserts one line; stock untouched | 400 `invalid_request` (qty, ids); 404 `unknown_sku` |
| UC-03 | View cart | Shopper | `GET /carts/{shopper}` returns lines | 400 bad id |
| UC-04 | Reserve (checkout) | Shopper | `POST /checkout/{shopper}/reserve` with an `Idempotency-Key`; atomic decrement plus reservation insert; 201 `RESERVED` with `expiresAt` | 409 `out_of_stock`; 409 `already_reserved`; 404 `cart_empty`; 400 invalid key or multi-line cart; 503 `admission_rejected`; 503 `db_busy`; 504 `deadline_exceeded` |
| UC-05 | Retry the same reservation | Shopper (double click, timed-out app) | Same key and shopper returns 200 `replayed:true` with the same `reservationId`; stock moves once | 422 `idempotency_key_reused` when another shopper presents the key; concurrent duplicates: one 201, the rest 200 |
| UC-06 | Pay and confirm | Shopper | `POST /reservations/{id}/confirm` with `SIMULATED_OK`; status `CONFIRMED`, `paymentRef` set; repeat confirm returns 200 `replayed:true` | 409 `reservation_expired` (deadline passed or already expired); 404; 400 unknown method |
| UC-07 | Payment declined | Shopper | `SIMULATED_DECLINE` returns 402 `payment_declined`; the reservation is unchanged and may still be confirmed or expire | none |
| UC-08 | Release unpaid reservations | Expiry worker, administrator | Guarded update marks due reservations `EXPIRED` and returns exactly their quantity, one transaction each | Two sweepers at once: each reservation released at most once; a concurrent confirm wins or loses cleanly |
| UC-09 | Reconcile inventory | Operator, scenarios | `GET /inventory/PHONE-001` and `scripts/db.sh invariants` compute INV-STOCK in one SQL statement | `reconciled:false` or `inv_stock_ok=false` signals a defect (expected only on the flawed baseline) |
| UC-10 | Reset the fixture | Administrator | `POST /admin/fixture/reset?stock=N&confirm=RESET-PHONERUSH` empties carts, reservations, events of this schema and sets stock | 400 without the exact confirm value or stock outside 0..1000; 401/503 token problems |
| UC-11 | Inspect live statistics | Administrator | `GET /admin/stats`: lane counters, pool gauges, `virtualThreads`, expiry counters | 401/503 |
| UC-12 | Saturate and observe | Lab operator | `/lab/hold`, `/lab/slow`, `LoadGenerator`, `db.sh activity`: pool exhaustion, `db_busy`, recovery | Lab endpoints answer 404 outside lab mode |
| UC-13 | Compare thread models and pool sizes | Lab operator | `start.sh --vthreads`, `--pool N`, `--carriers N`, `--unbounded` with the same workload | n/a |
| UC-14 | Run the flawed baseline beside the correct one | Lab operator | `start.sh --baseline` (20203, schema `baseline`, unsafe strategy) versus 20201; `FlashSaleClient` against both | Unsafe or unbounded modes without `phonerush.lab.enabled=true`: the application refuses to start |

## 4. Functional requirements

| ID | Requirement | Origin |
|---|---|---|
| FR-01 | The fixture is one product `PHONE-001` "PhoneRush X1", price 4,999,900 INR (minor units, simulated), stock 3, and ten shoppers `S001` .. `S010` by convention. Startup seeding inserts only what is missing: a restart never resets stock | Spec 4A Week 02 |
| FR-02 | `GET /products/{sku}` returns sku, name, priceMinor, currency and live `available`, read from the database on every call (no cache); unknown SKU is 404 `unknown_sku`; `holdMs` 0..5000 is accepted only in lab mode (400 `lab_only` otherwise, 400 `invalid_request` out of range) | Spec 7A.D item 1 |
| FR-03 | `PUT /carts/{shopper}/items/{sku}` upserts exactly one line with `qty` 1 or 2 and never touches inventory; unknown SKU is 404; qty missing, 0 or 3 is 400 | Spec 7 flash-sale detail |
| FR-04 | `GET /carts/{shopper}` returns the lines of a cart | Spec 4A (cart) |
| FR-05 | Checkout reserves in ONE transaction: look up the key, read the cart line, atomic conditional decrement, insert the reservation, append a stock event. Affected rows 0 means 409 `out_of_stock`. A cart with more than one line is refused (400) because the lab reserves exactly one line | Spec 7 flash-sale detail |
| FR-06 | Ten distinct shoppers with stock 3 and quantity 1 produce exactly three `201` and seven `409 out_of_stock` under healthy conditions | Spec 4A Week 02 |
| FR-07 | A repeated `Idempotency-Key` from the same shopper returns the original reservation with 200 and `replayed:true`; stock decrements at most once per key, also under concurrent duplicates (the loser's whole transaction rolls back, returning its unit) | Spec 4A Week 02, 7 |
| FR-08 | A key presented by a different shopper than the one that created it is refused with 422 `idempotency_key_reused` and changes nothing | Design (ADR-004) |
| FR-09 | A shopper holds at most one live (`RESERVED` or `CONFIRMED`) reservation per SKU; another attempt with a new key is 409 `already_reserved`; an `EXPIRED` reservation does not block a new one | Design (partial unique index) |
| FR-10 | An empty cart is 404 `cart_empty`; the `Idempotency-Key` header is mandatory and must be 8-64 characters of `[A-Za-z0-9_-]` (400 otherwise) | Spec 7 (validation) |
| FR-11 | `POST /reservations/{id}/confirm` with `SIMULATED_OK` moves `RESERVED` to `CONFIRMED` only before the deadline; payment is simulated BETWEEN two short database calls, never inside a transaction; `SIMULATED_DECLINE` is 402 and leaves state unchanged; any other method is 400; an unknown id is 404, a non-UUID id 400; a late or expired reservation is 409 `reservation_expired`; a second confirm is 200 `replayed:true` | Spec 4A (confirm), 7 (payment simulation) |
| FR-12 | `GET /reservations/{id}` returns a reservation (read lane) or 404 | Spec 4A (reserve, confirm, expire endpoints) |
| FR-13 | Expiry: `UPDATE ... SET status='EXPIRED' ... WHERE id=:id AND status='RESERVED' AND expires_at <= :now RETURNING sku, qty`, then `available + qty`, each reservation in its own transaction; time comes from the injected `Clock`, not SQL `now()`; the `ExpiryWorker` sweeps every `phonerush.expiry.interval-ms` (default 1000) in batches of `phonerush.expiry.batch` (default 50); `POST /admin/expire` runs one sweep on demand | Spec 4A Week 02 |
| FR-14 | `GET /inventory/{sku}` returns `total`, `available`, `reserved`, `confirmed` and `reconciled` (INV-STOCK) computed in one SQL statement (one snapshot) | Spec 7 (reconciliation) |
| FR-15 | Admin endpoints: `POST /admin/expire`, `POST /admin/fixture/reset` (requires `confirm=RESET-PHONERUSH`, stock 0..1000, affects only this instance's schema), `GET /admin/stats`; while `phonerush.admin.token` is empty every one answers 503 `admin_disabled`; a wrong or missing token is 401 (constant-time compare) | Security defaults |
| FR-16 | Two admission lanes, `checkout` (checkout reserve and confirm) and `read` (product, cart, inventory, reservation read): `maxConcurrent` permits, a bounded waiting room `maxQueue`, a wait of at most `min(maxWaitMs, remaining deadline)`; otherwise 503 `admission_rejected` with `Retry-After: 1`. Defaults 4 / 8 / 500 ms per lane | Spec 7A.D item 3 |
| FR-17 | When no pooled connection is available within the Hikari `connection-timeout` (default 1000 ms) the answer is 503 `db_busy` with `Retry-After: 1` | Spec 7A.D items 1, 3 |
| FR-18 | A statement or transaction that exceeds its timeout is cancelled and answered 504 `deadline_exceeded` (SQLSTATE 57014 mapped, also by cause-chain inspection); a deadlock or lock failure is 503 `db_busy` | Spec 7A.D item 3; known defect 7 |
| FR-19 | Every request carries a request id (`X-Request-Id` accepted if 1-64 chars of `[A-Za-z0-9_-]`, otherwise a UUID; echoed in the response) and an optional deadline `X-Deadline-Ms` (1..30000, else 400) held in a `ThreadLocal` `RequestContext`; the deadline caps admission waits and is checked between steps | Spec 7A.C row 02 (context propagation, cancellation) |
| FR-20 | Every stock movement appends a `stock_events` row in the same transaction (`RESERVE`, `EXPIRE`, `RESET`, `UNSAFE_RESERVE`) | Spec 7 (reconciliation) |
| FR-21 | Lab endpoints exist only with `phonerush.lab.enabled=true` (otherwise 404): `/lab/hold`, `/lab/slow`, `/lab/pin`, `/lab/nopin`, `/lab/context`; every `ms` is 1..5000 | Spec 7A.D items 1, 2, 3; 7A.C row 02 |
| FR-22 | The flawed baselines (`phonerush.reservation.mode=unsafe`, `phonerush.admission.mode=unbounded`) are selectable only with lab mode on; otherwise the application refuses to start. Invalid TTL, batch or interval values are refused at startup | Spec 7A.A (isolated flawed baseline) |
| FR-23 | Every failure body is `{"status":N,"error":"code","message":"..."}` with no stack trace, SQL, class name or constraint name | Security defaults |
| FR-24 | Command-line tools: `FlashSaleClient` (ten-shopper flow, key modes, stock check), `LoadGenerator` (closed and open models, loopback only, bounded), `LittleLaw` (pool and hold arithmetic, labelled ILLUSTRATIVE) | Spec 7A.A, 7A.D |
| FR-25 | Scripts `start`, `stop`, `health`, `seed`, `test`, `run-scenario`, `load`, `db`, `thread-dump`, `jfr`, `db-up`, guarded `reset` with documented invocation, bounded waits, no `sudo` | Spec 7 |
| FR-26 | `start.sh --vthreads` enables `spring.threads.virtual.enabled`; `--carriers N` sets the virtual-thread scheduler parallelism and maximum pool size; `--pool N` sets Hikari maximum and minimum idle | Spec 7A.C row 02 |
| FR-27 | Every client-supplied identifier is validated against a strict pattern before it reaches SQL or a log line | Security defaults |

## 5. Non-functional requirements

| ID | Requirement | How it is checked |
|---|---|---|
| NFR-01 | Everything binds `127.0.0.1`: application (20201), baseline instance (20203), PostgreSQL published as `127.0.0.1:20202` | `SecureDefaultsTest#theServerIsBoundToTheLoopbackAddress` (asserts the property, not the socket), `lsof` in [02 Setup](02-SETUP.md), [17 Verification](17-VERIFICATION.md) |
| NFR-02 | Secure defaults: admin 503 with no token, lab endpoints 404, unsafe and unbounded refused without lab mode, actuator exposes only `health` and `metrics` | `SecureDefaultsTest`, `AdminDisabledApiTest` |
| NFR-03 | No secret in any file or command line: database passwords generated per run into `.run/` (mode 600) and passed through environment variables only; the admin token the same, sent to curl through a stdin configuration; `env.example` carries no secret | Static reading; check C-17 (macOS `ps eww`); [12 Security](12-SECURITY.md), ADR-014 |
| NFR-04 | Every wait is bounded: admission wait 500 ms (default) and queue 8; Hikari acquisition 1000 ms; pool initialisation 10 s; JDBC query timeout 2 s; transaction timeout 5 s (read-only product transaction 10 s); request deadline at most 30 s; scenarios and load runs have fixed durations | `AdmissionGateTest`, `PoolExhaustionTest`, `DeadlineCancellationTest`, scenarios S02-05..S02-08 |
| NFR-05 | Correctness is asserted; performance is only reported. Scenario assertions are safety properties; every throughput, latency and ratio is PREDICTED or ILLUSTRATIVE and the result tables in [11](11-PERFORMANCE.md) are blank | [09 Scenarios](09-SCENARIOS.md), [11 Performance](11-PERFORMANCE.md) |
| NFR-06 | Deterministic tests: real PostgreSQL, `CountDownLatch` and `CyclicBarrier` instead of sleeps, a mutable test `Clock`, bounded polling | [10 Testing](10-TESTING.md) |
| NFR-07 | Operational visibility: `/admin/stats` (lanes, pool, expiry), `/actuator/health`, `/actuator/metrics`, `scripts/db.sh activity|locks|plan|invariants`, thread dumps, JFR, the application log | S02-05..S02-10 |
| NFR-08 | Resource envelope on the Mac (ESTIMATE): database container capped at 512 MiB, JVM heap 512 MiB, two pools of 10 plus the test pools stay well under `max_connections=100` | [02 Setup](02-SETUP.md) section 11, [19 Capacity planning](19-CAPACITY-PLANNING.md) |
| NFR-09 | Portability: Apple Silicon, macOS system bash 3.2, Java 21, Docker Desktop; no `sudo`; scripts touch only this project and its Compose project `phonerush-w02` | [02 Setup](02-SETUP.md); checks C-02, C-16 |
| NFR-10 | Error hygiene: error bodies never expose stack traces, SQL or internals; details go to the server log only | `PhoneRushApiTest#errorBodiesNeverContainExceptionNamesPackagesOrSql` |
| NFR-11 | Repeatability: every scenario starts from a known state (`seed.sh`, fixed shoppers, fixed fixture) and cleans up its own processes | [09 Scenarios](09-SCENARIOS.md); known defects 12, 22 |
| NFR-12 | No production capacity claim: all bounds are arithmetic (Little's Law, ILLUSTRATIVE); laptop results inform design reasoning only | [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) section 14 |
| NFR-13 | Recoverability: a restart keeps stock and reservations; the pool and the lanes recover by themselves after saturation; a failed first database initialisation has a documented remedy (`reset.sh --yes`) | `PoolExhaustionTest#afterTheHoldsFinishTheProductReadSucceedsAgainAndThePoolIsIdle`, S02-08, known defect 32 |
| NFR-14 | Isolation of data: three schemas (`phonerush`, `baseline`, `phonerush_test`); a reset affects only the instance's own schema; tests never touch the application schemas | `db/init/10-roles-and-schemas.sh`, `src/test/.../support/AbstractPhoneRushTest.java` |

## 6. Invariants

An invariant is a statement that must hold at all times (for committed states). "Defined precisely" gives the exact
predicate; "Guarded by" names the tests, scenarios and database checks that would detect a violation. Where an invariant is
deliberately broken by the flawed baseline the guard says so (a negative test).

| ID | Defined precisely | Guarded by |
|---|---|---|
| INV-STOCK | For the SKU, observed in ONE SQL snapshot: `available + sum(qty of RESERVED) + sum(qty of CONFIRMED) = total` AND `0 <= available <= total`. The CHECK constraints `available >= 0`, `available <= total` hold unconditionally; the equality is maintained by the transaction design. Reading the three quantities with separate statements under READ COMMITTED may show a transient mismatch, which is why `view` and `db.sh invariants` use one statement | `AtomicCheckoutTest#afterTheRushStockReconcilesAndStockEventsSumToMinusThree`, `PhoneRushApiTest#afterTheFlashSaleTheInventoryShowsZeroAvailableAndIsReconciled`, `ExpiryTest` (all 10), `SchemaConstraintsTest#negativeStockIsRejectedByTheCheckConstraint`, `#availableAboveTotalIsRejected`; S02-01, S02-02, S02-04 (`db.sh invariants`); NEGATIVE: `UnsafeCheckoutTest#theBaselineOversellsMoreReservationsThanStockAndBreaksReconciliation`, S02-03 |
| INV-NOOVERSELL | `sum(qty of RESERVED) + sum(qty of CONFIRMED) <= total` at every committed state; with quantity 1 this means at most `total` live reservations. Distinct from INV-STOCK: the flawed baseline can break both, and the CHECK constraints cannot detect either violation of this one | `AtomicCheckoutTest#tenShoppersAndStockThreeGiveExactlyThreeReservationsAndSevenOutOfStock`, `#tenShoppersWithQuantityTwoCartsShareStockThreeAsOneReservationOfTwoUnits`, `#aCartLineOfTwoWhenOnlyOneUnitExistsGivesOutOfStockAndStockStaysOne`, `#stockResetToZeroGivesOutOfStockToEveryone`, `PhoneRushApiTest#tenShoppersFillCartsThenExactlyThreeReservationsSucceedAndSevenAreOutOfStock`; S02-01 (`oversold=false`); NEGATIVE: `UnsafeCheckoutTest#theCheckConstraintsDidNotStopTheOversell`, S02-03 |
| INV-IDEMP | An `Idempotency-Key` is attached to at most one reservation row (`UNIQUE`), and stock is decremented at most once for it. Same key and same shopper returns that reservation (`replayed:true`, 200); same key and another shopper is 422 and changes nothing; concurrent duplicates yield one 201 and replays, because the loser's transaction rolls back, returning its unit | `AtomicCheckoutTest#sameKeyReplayedSequentiallyReturnsTheOriginalAndDecrementsOnce`, `#sameKeySubmittedBySixThreadsOfTheSameShopperCreatesOneReservationAndFiveReplays`, `#sameKeyFromADifferentShopperIsRejectedWith422AndDoesNotChangeStock`, `#sameKeyFromTwoShoppersAtTheSameTimeLetsOneWinAndGivesTheOther422`, `PhoneRushApiTest#replayingTheSameKeyReturns200WithReplayedTrueAndTheSameReservation`, `#theSameKeyForAnotherShopperGives422IdempotencyKeyReused`, `SchemaConstraintsTest#duplicateIdempotencyKeyIsRejectedAsDuplicateKey`; S02-02; NEGATIVE: `UnsafeCheckoutTest#aDuplicateKeyDecrementsTheStockTwiceInTheBaselineButOnlyOnceInTheAtomicStrategy` (probabilistic, known defect 25) |
| INV-ONE-ACTIVE | At most one reservation with status `RESERVED` or `CONFIRMED` per `(shopper_id, sku)`; an `EXPIRED` row does not count (partial unique index `reservations_one_active_per_shopper`) | `SchemaConstraintsTest#secondActiveReservationForTheSameShopperAndSkuIsRejectedByThePartialIndex`, `#aConfirmedReservationAlsoBlocksANewActiveOne`, `#anExpiredReservationDoesNotBlockANewReservedOne`, `AtomicCheckoutTest#secondReserveByTheSameShopperWithANewKeyGives409AlreadyReservedAndStockIsUnchanged`, `ExpiryTest#anExpiredReservationFreesTheShopperToReserveAgain` |
| INV-EXPIRY | A reservation that is `RESERVED` with `expires_at <= now` is released by exactly one sweep, which returns exactly its quantity to `available` and appends one `EXPIRE` event; a second sweep releases nothing; two concurrent sweepers release each reservation exactly once; a reservation before its deadline is never released | `ExpiryTest#afterTheTtlOneSweepReleasesExactlyOneUnitAndRecordsAnExpireEvent`, `#aSecondSweepReleasesNothingSoNothingIsRestoredTwice`, `#aReservationBeforeItsDeadlineIsNotExpired`, `#twoConcurrentSweepersOverThreeDueReservationsReleaseEachExactlyOnce`, `AdminApiTest#expireReturnsTheNumberOfReleasedReservationsUsingTheInjectedClock`; S02-04 |
| INV-CONFIRM-XOR-EXPIRE | Every reservation ends in at most one of `CONFIRMED` and `EXPIRED`. The two guards are complementary on the clock: confirm requires `status='RESERVED' AND expires_at > now`, expiry requires `status='RESERVED' AND expires_at <= now`; at the exact instant `now = expires_at` expiry wins; a late confirm is 409 and a confirmed reservation is never released | `ExpiryTest#confirmAfterTheSweepGives409ReservationExpired`, `#confirmAfterTheDeadlineButBeforeAnySweepAlsoGives409AndALaterSweepStillRestoresExactlyOneUnit`, `#confirmBeforeTheDeadlineSucceedsAndALaterSweepDoesNotReleaseIt`, `#confirmAndExpiryReleasedTogetherAtExactlyTheDeadlineAlwaysEndExpired`, `#confirmAndExpiryReleasedTogetherJustBeforeTheDeadlineAlwaysEndConfirmed`; S02-04 race part |
| INV-BOUNDED | No unbounded wait or queue anywhere: (a) in bounded mode `inflight <= maxConcurrent` and `waiting <= maxQueue` per lane and an admission wait never exceeds `min(maxWaitMs, remaining deadline)`; (b) the application never holds more sessions than the Hikari `maximum-pool-size`; (c) a connection wait never exceeds `connection-timeout`; (d) a statement never exceeds the query or transaction timeout | `AdmissionGateTest#maxConcurrencyIsNeverExceededUnderSixteenThreads`, `#aFullWaitingRoomGivesAdmissionRejected503WithRetryAfterOne`, `#waitingLongerThanTheMaxWaitGivesAdmissionRejected`, `#aRemainingDeadlineSmallerThanTheMaxWaitCapsTheWait`, `PoolExhaustionTest` (all 3), `DeadlineCancellationTest` (all 5); S02-05..S02-08 (`db.sh activity` sessions never above the pool size) |
| INV-LANE-ISOLATION | Saturating the `read` lane never consumes a `checkout` permit; a reserve is still served while every read permit is taken. Not claimed for the database pool, which both lanes share (see S02-08: a checkout may get `db_busy`, never `admission_rejected`) | `ReadLaneSheddingTest#theCheckoutLaneStillServesAReserveWhileTheReadLaneIsSaturated`, `#aReadWhileTheReadLaneIsFullIsShedWith503AdmissionRejectedAndRetryAfter`; S02-07, S02-08 |
| INV-CART-NO-RESERVE | Cart operations never change `inventory.available` | `PhoneRushApiTest#tenShoppersFillCartsThenExactlyThreeReservationsSucceedAndSevenAreOutOfStock` (carts first), `PhoneRushApiTest#cartQuantityZeroThreeOrMissingGives400AndAValidCartLineIsReadBack`; S02-01 (available stays 3 after ten cart adds) |
| INV-AUDIT | With the atomic strategy and since the last reset, `sum(stock_events.delta) = available - total`; each reservation appends `-qty` (`RESERVE`), each expiry `+qty` (`EXPIRE`), a reset appends 0 (`RESET`); confirm moves no stock and writes no event. The flawed baseline writes `UNSAFE_RESERVE` rows whose sum disagrees with the stock row | `AtomicCheckoutTest#afterTheRushStockReconcilesAndStockEventsSumToMinusThree`, `ExpiryTest#afterTheTtlOneSweepReleasesExactlyOneUnitAndRecordsAnExpireEvent`; NEGATIVE: `UnsafeCheckoutTest#theBaselineLosesUpdatesAndTheAuditTrailDisagreesWithTheStockRow` |
| INV-SECURE-DEFAULTS | With packaged defaults: admin endpoints 503 for everyone (also with a token presented), `/lab/*` 404, `holdMs` 400, unsafe and unbounded modes refuse to start, server address `127.0.0.1`, only `health` and `metrics` exposed, the token is never echoed | `SecureDefaultsTest` (all 9), `AdminDisabledApiTest` (all 3), `AdminApiTest#theTokenIsNeverEchoedInAnyResponseBodyOrHeader`, `PhoneRushApiTest#holdMsWithoutLabModeGives400LabOnly` |
| INV-NO-LEAK-ERR | Error bodies contain no stack trace, exception class name, package name or SQL, and always use the `{status,error,message}` shape, including framework 404/405 | `PhoneRushApiTest#errorBodiesNeverContainExceptionNamesPackagesOrSql`, `#anUnknownPathAndAWrongMethodUseTheApiErrorBodyShape` |
| INV-RESET-SCOPE | A fixture reset empties carts, reservations and stock events of ITS OWN schema only and sets `total = available = stock`; without the exact `confirm` value nothing changes | `AdminApiTest#resetWithoutTheConfirmationValueGives400AndChangesNothing`, `#resetWithConfirmAndStockFiveSetsTotalAndAvailableAndEmptiesReservationsAndCarts`, `#stockAboveOneThousandOrNegativeOrNotANumberGives400`; the cross-schema property is by construction (JDBC URL `currentSchema`) and has no automated test (pending test, [10](10-TESTING.md)) |
| INV-CONTEXT | The request context is cleared when a request ends; a `ThreadLocal` context does not reach threads the application starts itself, only tasks wrapped with `RequestContext.wrap` / `wrapSupplier`; the previously bound context is restored after a wrapped task | `RequestContextTest` (all 8), `LabEndpointsTest#contextEndpointShowsTheRequestIdSurvivingOnlyOnThreadsThatUsedWrap`; S02-10 |
| INV-PAYMENT-OUTSIDE-TX | No database connection is held while the simulated payment runs: `ConfirmService` opens no transaction and `SimulatedPayment` touches neither network nor database | Design only (ADR-015); no automated test (pending test, [10](10-TESTING.md)) |

## 7. Acceptance criteria

| ID | Acceptance criterion (pass/fail) | Origin |
|---|---|---|
| AC-01 | All ten shoppers add the phone to a cart (ten 200 responses) and `available` is still 3 | Spec 4A Week 02 ("all ten carts succeed"); 7 flash-sale detail |
| AC-02 | Ten concurrent reserves with stock 3 give exactly three `201` with three distinct `reservationId` values held by three distinct shoppers | Spec 4A Week 02 |
| AC-03 | The other seven reserves are `409 out_of_stock`; none is a 5xx; `reserved=3`, `out_of_stock=7`, `other=0` in `FlashSaleClient` output (when no request was shed) | Spec 4A Week 02 |
| AC-04 | A duplicate idempotency key cannot decrement stock twice: sequential replay, six concurrent duplicates and a key reused by another shopper (422) leave exactly one decrement | Spec 4A Week 02 |
| AC-05 | An expired reservation restores exactly one unit; a second sweep restores nothing; confirm after expiry is 409; confirm and expiry never both succeed | Spec 4A Week 02; INV-EXPIRY, INV-CONFIRM-XOR-EXPIRE |
| AC-06 | Platform and virtual threads are compared with pool size 2 and bounded waits on the same slow-read workload; database sessions never exceed the pool size and successful holds per second stay at or below `pool / hold` (the scenario asserts safety properties, the comparison is reported) | Spec 4A Week 02; 7A.C row 02; 7A.D item 1 |
| AC-07 | The flawed read-modify-write baseline is shown next to the atomic conditional update on the same workload; the atomic side holds INV-STOCK and INV-NOOVERSELL; the baseline race is reported as observed or not observed (probabilistic, never a failure of the scenario) | Spec 7A.C row 02; 7A.A |
| AC-08 | Pool sizes 2, 5 and 10 are swept under the same hold time; application sessions never exceed the pool size; the ceilings 10, 25, 50 successful holds per second are ILLUSTRATIVE | Spec 7A.C row 02; 7A.D |
| AC-09 | With bounded admission, overload is rejected quickly with 503 `admission_rejected` and the checkout is served; with unbounded admission the excess queues for the pool and `db_busy` appears; the comparison is reported | Spec 7A.D item 3 |
| AC-10 | Two held connections in a pool of 2 make a third request fail with 503 `db_busy` within about the connection timeout; the checkout during saturation is either 201 or `db_busy`, never `admission_rejected`; everything recovers afterwards | Spec 7A.D items 2, 3 |
| AC-11 | A statement with a short deadline is cancelled (504 `deadline_exceeded`) long before it would finish and the connection returns to the pool; a client that merely disconnects does not cancel the server-side query | Spec 7A.C row 02 (cancellation) |
| AC-12 | A request id stored in a `ThreadLocal` is visible on the request thread, absent on a naively spawned thread and present again on a thread that used `RequestContext.wrap` | Spec 7A.C row 02 (context propagation) |
| AC-13 | Pinning: with a small carrier pool, the `synchronized` wait is reported slower than the `ReentrantLock` wait and JFR `jdk.VirtualThreadPinned` events are reported; the scenario can pass without showing pinning (known defect 21) | Spec 7A.C row 02 (pinning) |
| AC-14 | With packaged defaults only: admin 503, lab endpoints 404, `holdMs` 400, unsafe and unbounded refused, address `127.0.0.1`, actuator limited | Security defaults |
| AC-15 | The schema enforces: no negative stock, `available <= total`, cart qty 1..2, unique idempotency key, one active reservation per shopper and SKU, status and reason enumerations, foreign keys | Spec 7 ("enforce nonnegative stock, unique constraints") |
| AC-16 | `bash scripts/test.sh` reports 118 tests, 0 failures, 0 errors, 0 skipped on a started Compose database (PREDICTED); an unreachable database fails the tests, never skips them | Completion gate |
| AC-17 | `db.sh invariants` reports `inv_stock_ok=true` and `oversold=false` after S02-01, S02-02 and S02-04 | INV-STOCK, INV-NOOVERSELL |
| AC-18 | Every document carries the status GENERATED / NOT EXECUTED and every measurement table is blank until filled by the learner | Spec 7A.A |
| AC-19 | `FlashSaleClient` tallies partition the requests: `reserved + replayed + out_of_stock + already_reserved + key_reused + rejected_503 + deadline_504 + other = reserve_requests` | Tool contract |
| AC-20 | `LittleLaw --pool 5 --hold-ms 200` prints `ideal_max_tps=25.00` (the specification's worked example, ILLUSTRATIVE) | Spec 7A.D |

## 8. Acceptance matrix: requirement to file to scenario to test to evidence

Every row names implementation files, a scenario (or "none" with a reason), the automated tests, and where evidence would be
recorded. Evidence status for every row: **pending: run on the Mac**. "Result file" means
`.run/results/<scenario>-<timestamp>.txt`; "Surefire" means `target/surefire-reports/` and `.run/results/test-<timestamp>.txt`.
Implementation paths are relative to `src/main/java/com/senior/phonerush/` unless they start with another root.

| Requirement | Implementation file(s) | Scenario | Test(s) | Evidence |
|---|---|---|---|---|
| FR-01 fixture | `service/FixtureService.java`, `repo/FixtureRepository.java`, `src/main/resources/application.properties` | S02-01 | `AtomicCheckoutTest#stockBoundariesZeroAndOneThousandAreAccepted`, `AdminApiTest#resetWithConfirmAndStockFiveSetsTotalAndAvailableAndEmptiesReservationsAndCarts` | pending: run on the Mac (Surefire, result file) |
| FR-02 product read | `api/ProductController.java`, `service/ProductService.java`, `repo/InventoryRepository.java` | S02-05, S02-07, S02-08 | `PhoneRushApiTest#theProductEndpointReturnsThePriceAndCurrency`, `#holdMsWithoutLabModeGives400LabOnly`, `LabEndpointsTest#holdAndTheProductHoldKnobWorkInLabModeAndAreRangeChecked` | pending: run on the Mac |
| FR-03 cart upsert | `api/CartController.java`, `service/CartService.java`, `repo/CartRepository.java` | S02-01 | `PhoneRushApiTest#cartQuantityZeroThreeOrMissingGives400AndAValidCartLineIsReadBack`, `#addingToACartForAnUnknownSkuGives404UnknownSku`, `SchemaConstraintsTest#cartQuantityZeroIsRejected`, `#cartQuantityThreeIsRejectedButOneAndTwoAreAccepted` | pending: run on the Mac |
| FR-04 cart read | `api/CartController.java`, `service/CartService.java` | S02-01 | `PhoneRushApiTest#cartQuantityZeroThreeOrMissingGives400AndAValidCartLineIsReadBack`, `#badShopperIdsGive400OnCartAndCheckoutPaths` | pending: run on the Mac |
| FR-05 atomic checkout transaction | `service/AtomicCheckoutStrategy.java`, `service/CheckoutService.java`, `repo/InventoryRepository.java#tryDecrement`, `repo/ReservationRepository.java#insert`, `repo/StockEventRepository.java` | S02-01, S02-03 | `AtomicCheckoutTest` (14 tests), `PhoneRushApiTest#aReservationResponseCarriesIdStatusAndExpiryFromTheInjectedClock` | pending: run on the Mac |
| FR-06 three of ten | `service/AtomicCheckoutStrategy.java`, `repo/InventoryRepository.java` | S02-01, S02-03 (atomic side) | `AtomicCheckoutTest#tenShoppersAndStockThreeGiveExactlyThreeReservationsAndSevenOutOfStock`, `#theThreeWinnersAreThreeDifferentShoppersEachHoldingOneReservedRow`, `PhoneRushApiTest#tenShoppersFillCartsThenExactlyThreeReservationsSucceedAndSevenAreOutOfStock` | pending: run on the Mac |
| FR-07 idempotent replay | `service/AtomicCheckoutStrategy.java` (`replayOrConflict`, duplicate-key handling), `db/schema.sql` (UNIQUE key), `api/CheckoutController.java` | S02-02 | `AtomicCheckoutTest#sameKeyReplayedSequentiallyReturnsTheOriginalAndDecrementsOnce`, `#sameKeySubmittedBySixThreadsOfTheSameShopperCreatesOneReservationAndFiveReplays`, `PhoneRushApiTest#replayingTheSameKeyReturns200WithReplayedTrueAndTheSameReservation` | pending: run on the Mac |
| FR-08 key reuse by another shopper | `service/AtomicCheckoutStrategy.java#replayOrConflict` | S02-02 | `AtomicCheckoutTest#sameKeyFromADifferentShopperIsRejectedWith422AndDoesNotChangeStock`, `#sameKeyFromTwoShoppersAtTheSameTimeLetsOneWinAndGivesTheOther422`, `PhoneRushApiTest#theSameKeyForAnotherShopperGives422IdempotencyKeyReused` | pending: run on the Mac |
| FR-09 one active reservation | `db/schema.sql` (partial unique index), `service/AtomicCheckoutStrategy.java` | none: covered by tests (the scenarios use distinct shoppers) | `SchemaConstraintsTest#secondActiveReservationForTheSameShopperAndSkuIsRejectedByThePartialIndex`, `#aConfirmedReservationAlsoBlocksANewActiveOne`, `#anExpiredReservationDoesNotBlockANewReservedOne`, `AtomicCheckoutTest#secondReserveByTheSameShopperWithANewKeyGives409AlreadyReservedAndStockIsUnchanged`, `PhoneRushApiTest#aSecondReservationWithANewKeyGives409AlreadyReserved` | pending: run on the Mac |
| FR-10 empty cart, key validation | `service/AtomicCheckoutStrategy.java#CartLines`, `api/Ids.java` | none: covered by tests | `AtomicCheckoutTest#anEmptyCartGives404CartEmptyAndTouchesNothing`, `PhoneRushApiTest#aMissingIdempotencyKeyGives400`, `#malformedIdempotencyKeysGive400`, `#anUnknownShopperWithoutACartGets404CartEmpty` | pending: run on the Mac |
| FR-11 confirm and simulated payment | `service/ConfirmService.java`, `service/SimulatedPayment.java`, `api/ReservationController.java`, `repo/ReservationRepository.java#confirm` | S02-04 | `PhoneRushApiTest#confirmingWithSimulatedOkGives200ConfirmedAndAReplayIsMarkedReplayed`, `#aDeclinedPaymentGives402AndLeavesTheReservationUnchanged`, `#confirmWithAnUnknownMethodOrNoMethodGives400`, `#confirmingARandomUuidGives404AndANonUuidGives400`, `ExpiryTest#confirmAfterTheSweepGives409ReservationExpired` | pending: run on the Mac |
| FR-12 reservation read | `api/ReservationController.java`, `repo/ReservationRepository.java#findById` | S02-04 | `PhoneRushApiTest#aReservationCanBeReadByIdAndAnUnknownIdGives404` | pending: run on the Mac |
| FR-13 expiry | `service/ExpiryService.java`, `service/ExpiryWorker.java`, `repo/ReservationRepository.java#expireOne`, `config/ClockConfig.java` | S02-04 | `ExpiryTest` (10 tests), `AdminApiTest#expireReturnsTheNumberOfReleasedReservationsUsingTheInjectedClock` | pending: run on the Mac; the `@Scheduled` worker itself has no test (pending test, known defect 30) |
| FR-14 reconciliation view | `service/InventoryService.java`, `repo/InventoryRepository.java#view`, `api/InventoryController.java`, `scripts/db.sh` (`invariants`) | S02-01, S02-02, S02-03, S02-04 | `PhoneRushApiTest#afterTheFlashSaleTheInventoryShowsZeroAvailableAndIsReconciled`, `AtomicCheckoutTest#afterTheRushStockReconcilesAndStockEventsSumToMinusThree` | pending: run on the Mac |
| FR-15 admin endpoints and token | `admin/AdminController.java`, `admin/AdminAuth.java`, `service/FixtureService.java` | S02-01..S02-08 (seed and expire calls) | `AdminApiTest` (8 tests), `AdminDisabledApiTest` (3 tests) | pending: run on the Mac |
| FR-16 admission lanes | `admission/AdmissionGate.java`, `admission/Admission.java`, `service/CheckoutService.java`, `service/ConfirmService.java` | S02-05, S02-07, S02-08 | `AdmissionGateTest` (10 tests), `ReadLaneSheddingTest` (3 tests) | pending: run on the Mac |
| FR-17 pool exhaustion `db_busy` | `api/ApiExceptionHandler.java#handleNoConnection`, `application.properties` (Hikari) | S02-06, S02-08 | `PoolExhaustionTest#aThirdReadGets503DbBusyWithinAboutTheConnectionTimeoutWhileTwoHoldsPinTheWholePool`, `#aReserveWhileThePoolIsExhaustedGets503DbBusyLeavesStockUntouchedAndWorksAfterwards`, `#afterTheHoldsFinishTheProductReadSucceedsAgainAndThePoolIsIdle` | pending: run on the Mac; exception mapping UNVERIFIED (check C-13) |
| FR-18 statement timeout and cancellation | `api/ApiExceptionHandler.java#handleTimeout`, `#handleDataAccess`, `lab/LabController.java#runSlow`, `application.properties` (query timeout) | S02-10, S02-08 | `DeadlineCancellationTest` (5 tests) | pending: run on the Mac; non-lab statement timeout mapping has no test (pending test, known defect 30); check C-12 |
| FR-19 request context and deadline | `api/RequestContext.java`, `api/RequestContextFilter.java`, `admission/AdmissionGate.java` | S02-10 | `RequestContextTest` (8 tests), `PhoneRushApiTest#aValidRequestIdIsEchoedAndAnInvalidOneIsReplacedByAGeneratedUuid`, `#anInvalidDeadlineHeaderGives400AndAValidOneIsAccepted`, `AdmissionGateTest#anAlreadySpentDeadlineGives504DeadlineExceededAndTheWorkNeverRuns` | pending: run on the Mac |
| FR-20 stock events | `repo/StockEventRepository.java`, `service/AtomicCheckoutStrategy.java`, `service/ExpiryService.java`, `service/FixtureService.java` | S02-03 (`UNSAFE_RESERVE` evidence) | `AtomicCheckoutTest#afterTheRushStockReconcilesAndStockEventsSumToMinusThree`, `SchemaConstraintsTest#stockEventReasonMustBeOneOfTheFourKnownValues` | pending: run on the Mac |
| FR-21 lab endpoints | `lab/LabController.java` | S02-05, S02-08, S02-09, S02-10 | `LabEndpointsTest` (5 tests), `DeadlineCancellationTest`, `SecureDefaultsTest#labEndpointsDoNotExistWhenLabModeIsOff` | pending: run on the Mac |
| FR-22 flawed baselines gated | `config/StrategyConfig.java`, `admission/Admission.java`, `service/UnsafeCheckoutStrategy.java` | S02-03, S02-06, S02-07 | `SecureDefaultsTest#unboundedAdmissionIsRefusedWithoutLabModeButAcceptedWithIt`, `#theUnsafeCheckoutIsRefusedWithoutLabModeButAcceptedWithIt`, `#unknownModesAndAnInvalidTtlAreRefused`, `UnsafeCheckoutTest` (6 tests) | pending: run on the Mac |
| FR-23 error body shape | `api/ApiError.java`, `api/ApiException.java`, `api/ApiExceptionHandler.java` | none: covered by tests | `PhoneRushApiTest#anUnknownPathAndAWrongMethodUseTheApiErrorBodyShape`, `#errorBodiesNeverContainExceptionNamesPackagesOrSql` | pending: run on the Mac |
| FR-24 lab tools | `lab/FlashSaleClient.java`, `lab/LoadGenerator.java`, `lab/LittleLaw.java`, `lab/Cli.java` | S02-01..S02-03 (client), S02-05..S02-09 (load), S02-05, S02-06 (LittleLaw) | none: command-line tools with no unit tests (pending test, [10](10-TESTING.md)) | pending: run on the Mac (scenario result files) |
| FR-25 scripts | `scripts/*.sh`, `scenarios/*.sh` | all | none: no shell test framework; `bash -n` syntax check in [02 Setup](02-SETUP.md) | pending: run on the Mac; check C-16 |
| FR-26 virtual-thread and pool switches | `scripts/start.sh`, `application.properties` | S02-05, S02-06, S02-09 | `LabEndpointsTest#pinAndNopinReturnTheirVariantNamesAndAVirtualThreadFlag` (flag only) | pending: run on the Mac; checks C-06, C-11 |
| FR-27 identifier validation | `api/Ids.java` | none: covered by tests | `PhoneRushApiTest#badShopperIdsGive400OnCartAndCheckoutPaths`, `#malformedIdempotencyKeysGive400` | pending: run on the Mac |
| NFR-01 loopback | `application.properties` (`server.address`), `compose.yaml` (`127.0.0.1:20202:5432`) | S02-01 (health) | `SecureDefaultsTest#theServerIsBoundToTheLoopbackAddress` | pending: run on the Mac (`lsof`) |
| NFR-02 secure defaults | `config/StrategyConfig.java`, `admin/AdminAuth.java`, `lab/LabController.java`, `application.properties` | none: covered by tests | `SecureDefaultsTest` (9), `AdminDisabledApiTest` (3) | pending: run on the Mac |
| NFR-03 no secrets | `scripts/db-up.sh`, `scripts/start.sh`, `scripts/lib.sh`, `compose.yaml`, `db/init/10-roles-and-schemas.sh` | none: static property | `AdminApiTest#theTokenIsNeverEchoedInAnyResponseBodyOrHeader` (response side only) | pending: run on the Mac; check C-17 |
| NFR-04 bounded waits | `admission/AdmissionGate.java`, `application.properties`, `service/AtomicCheckoutStrategy.java` (tx timeout 5 s) | S02-05..S02-08 | `AdmissionGateTest`, `PoolExhaustionTest`, `DeadlineCancellationTest` | pending: run on the Mac |
| NFR-06 determinism | `src/test/java/.../support/*` | none | `Concurrent`, `MutableClock`, `Waits` support classes used by the test classes | pending: run on the Mac |
| NFR-13 recoverability | `application.properties`, `scripts/reset.sh` | S02-08 | `PoolExhaustionTest#afterTheHoldsFinishTheProductReadSucceedsAgainAndThePoolIsIdle`, `ReadLaneSheddingTest#afterTheHoldEndsReadsWorkAgainAndTheStatsCountedTheShedRequest` | pending: run on the Mac |
| INV-STOCK, INV-NOOVERSELL | `repo/InventoryRepository.java`, `db/schema.sql` (CHECK), `service/AtomicCheckoutStrategy.java` | S02-01, S02-02, S02-03, S02-04 | see section 6 | pending: run on the Mac |
| INV-IDEMP | `db/schema.sql`, `service/AtomicCheckoutStrategy.java` | S02-02 | see section 6 | pending: run on the Mac |
| INV-EXPIRY, INV-CONFIRM-XOR-EXPIRE | `repo/ReservationRepository.java` (`confirm`, `expireOne`), `service/ExpiryService.java`, `service/ConfirmService.java` | S02-04 | `ExpiryTest` (all 10) | pending: run on the Mac |
| INV-BOUNDED | `admission/AdmissionGate.java`, `application.properties` | S02-05..S02-08 | see section 6 | pending: run on the Mac |
| Platform versus virtual threads, pool 2 (AC-06) | `application.properties` (`spring.threads.virtual.enabled`), `scripts/start.sh`, `lab/LabController.java#hold` | S02-05 | `LabEndpointsTest#pinAndNopinReturnTheirVariantNamesAndAVirtualThreadFlag` (flag only); comparison is scenario-only | pending: run on the Mac |
| Pool size sweep 2, 5, 10 (AC-08) | `application.properties`, `scripts/start.sh --pool`, `lab/LittleLaw.java` | S02-06 | none: measurement scenario | pending: run on the Mac |
| Bounded versus unbounded (AC-09) | `admission/Admission.java`, `admission/AdmissionGate.java` | S02-07 | `AdmissionGateTest#unboundedModeAdmitsMoreThanMaxConcurrentAtTheSameTime` | pending: run on the Mac |
| Pinning (AC-13) | `lab/LabController.java#pin`, `#nopin`, `scripts/jfr.sh`, `scripts/thread-dump.sh` | S02-09 | `LabEndpointsTest#pinAndNopinReturnTheirVariantNamesAndAVirtualThreadFlag` (shape only) | pending: run on the Mac; pinning evidence is reported not asserted (known defect 21) |
| Context propagation and cancellation (AC-11, AC-12) | `api/RequestContext.java`, `lab/LabController.java#context`, `#slow` | S02-10 | `RequestContextTest`, `LabEndpointsTest#contextEndpointShowsTheRequestIdSurvivingOnlyOnThreadsThatUsedWrap`, `DeadlineCancellationTest` | pending: run on the Mac; the disconnect observation is a soft timing check |

Coverage audit (static): every FR has an implementation file; FR-24, FR-25 and the lab tools have no automated unit test
(command-line and shell code, no test framework for them), recorded in [10](10-TESTING.md) and in
[17 section 8](17-VERIFICATION.md) item 30; INV-PAYMENT-OUTSIDE-TX and the cross-schema part of INV-RESET-SCOPE have no
automated test. The test count (118 `@Test` in 14 classes) was recounted by reading the sources; the generation brief's figure
matches.

### 8.1 Case coverage required by the specification (section 7)

| Case | Covered by | Applicable? |
|---|---|---|
| Happy path | `PhoneRushApiTest#tenShoppersFillCartsThenExactlyThreeReservationsSucceedAndSevenAreOutOfStock`, `AtomicCheckoutTest#tenShoppersAndStockThreeGiveExactlyThreeReservationsAndSevenOutOfStock`, `PhoneRushApiTest#confirmingWithSimulatedOkGives200ConfirmedAndAReplayIsMarkedReplayed`; S02-01, S02-04 | Yes |
| Invalid input | `PhoneRushApiTest#malformedIdempotencyKeysGive400`, `#badShopperIdsGive400OnCartAndCheckoutPaths`, `#cartQuantityZeroThreeOrMissingGives400AndAValidCartLineIsReadBack`, `#confirmWithAnUnknownMethodOrNoMethodGives400`, `#anInvalidDeadlineHeaderGives400AndAValidOneIsAccepted`, `AdminApiTest#stockAboveOneThousandOrNegativeOrNotANumberGives400`, `SchemaConstraintsTest` | Yes |
| Concurrency or contention | `AtomicCheckoutTest` (concurrent bursts released together by latches), `ExpiryTest#twoConcurrentSweepersOverThreeDueReservationsReleaseEachExactlyOnce`, `AdmissionGateTest#maxConcurrencyIsNeverExceededUnderSixteenThreads`, `UnsafeCheckoutTest`; S02-01, S02-02, S02-03 | Yes |
| Dependency failure | `PoolExhaustionTest` (database pool exhausted), `DeadlineCancellationTest` (statement cancelled); S02-08 | Partly: pool exhaustion and slow SQL are covered; a stopped or unreachable database container is not scripted (manual drill in [21](21-MIGRATION-AND-EVOLUTION.md)); tests fail loudly when the database is unreachable |
| Recovery | `PoolExhaustionTest#afterTheHoldsFinishTheProductReadSucceedsAgainAndThePoolIsIdle`, `ReadLaneSheddingTest#afterTheHoldEndsReadsWorkAgainAndTheStatsCountedTheShedRequest`, `ExpiryTest`; S02-04, S02-08; restart keeps stock; `reset.sh --yes` | Yes |
| Duplicate or retry | `AtomicCheckoutTest` (six same-key tests), `PhoneRushApiTest#replayingTheSameKeyReturns200WithReplayedTrueAndTheSameReservation`, confirm replay; S02-02 | Yes |
| Operational visibility | `/admin/stats` (`AdminApiTest#statsListTheAdmissionLanesThePoolAndTheExpiryCounters`), `db.sh activity|locks|plan|invariants`, `/actuator/metrics`, thread dump, JFR; S02-05..S02-10 | Yes |

## 9. Assumptions

Every assumption value is labelled; nothing here was measured.

| ID | Assumption | If it is false |
|---|---|---|
| AS-01 | The learner runs on an Apple Silicon Mac with Java 21, Maven 3.9.x, curl, system bash 3.2 and Docker Desktop with Compose v2 | Re-read [02](02-SETUP.md); versions differ in `jfr print` layout, metric names and driver behaviour (checks C-05, C-06, C-20) |
| AS-02 | Spring Boot 4.0.0 resolves from Maven Central with the starters in `pom.xml` (`spring-boot-starter-webmvc`, `-jdbc`, `-actuator`, `-test`) and the PostgreSQL driver is managed by the parent; Spring 7, Jackson 3 and Hikari 7 behave as the code assumes | Adjust `pom.xml` and fix compile errors (checks C-01, C-04, C-05, C-12, C-13, C-14; known defect 29) |
| AS-03 | `postgres:16` has an ARM64 variant, ships psql 16 (the init script uses `\getenv`, psql 15 and later) and starts healthy in under 90 seconds with 512 MiB | Check C-02, C-03, C-18; raise the Docker Desktop memory or pin another tag |
| AS-04 | The first build and the image pull have internet access; later runs can be offline | `mvn dependency:go-offline`, `docker pull postgres:16` while online (`docker compose pull` needs the password variables, see [02-SETUP.md](02-SETUP.md)) |
| AS-05 | One experiment runs at a time on an otherwise quiet machine; a fanless laptop may throttle, so timing results vary | Repeat runs, record variation ([11](11-PERFORMANCE.md)) |
| AS-06 | Ports 20201, 20202 and 20203 are free and no other PostgreSQL uses 20202 | `db-up.sh` stops with a clear message; free the port (check C-08) |
| AS-07 | One SKU, one cart line per shopper (quantity 1 or 2), stock small (default 3, up to 1000), ten shoppers | Scope in section 10; a multi-SKU design needs lock ordering ([04](04-CONCEPTS.md), known defect 18) |
| AS-08 | The default isolation level READ COMMITTED is what PostgreSQL gives every Spring transaction here; no code sets another level | REPEATABLE READ or SERIALIZABLE would turn concurrent-update waits into serialization failures (SQLSTATE 40001) the code does not retry ([04](04-CONCEPTS.md) section 2) |
| AS-09 | The application clock and the database clock are the same machine's time; a single application instance reads the clock | With several replicas, skew changes who wins near the deadline (ADR-006, known defect 27) |
| AS-10 | `jcmd` and `jfr` come from the same JDK 21 as `java`, and the same user owns the target process | Checks C-11, C-20 |
| AS-11 | The learner is the only user of the machine and the only person who can read `.run/`; anyone who can run `docker inspect` can read the database passwords | Treat `.run/` and the container environment as sensitive ([12](12-SECURITY.md), ADR-014) |
| AS-12 | The core 90-minute daily work excludes the optional extended experiments; load stays at or below 200 users locally, and every illustrative figure (hold times, pool sizes, rates) is an ASSUMPTION chosen to reproduce saturation with small numbers | [16](16-DAILY-LESSONS.md) separates core from optional |

## 10. Scope and exclusions

In scope: everything in sections 4 to 7.

Explicitly out of scope for Week 02 (see [17 section 8](17-VERIFICATION.md) item 31: one SKU and one cart line per shopper;
cart quantity 1 or 2; no payments table; no outbox; no notifications), with the week that introduces each where applicable:

| Excluded | Reason |
|---|---|
| More than one SKU, multi-line carts, multi-SKU checkout | Item 31. Multi-row transactions need a lock-order discipline (a deadlock risk is already recorded for single-SKU sweep versus re-checkout, item 18) |
| A payments table, payment compensation, refunds, payment reconciliation | Item 31; the specification places compensation and reconciliation "in later stages" (Weeks 05, 10, 15). Payment is a pure function here |
| Outbox, inbox, notifications, events, brokers | Item 31; Weeks 08, 11 |
| Strict FIFO fairness among buyers | The spec forbids promising FIFO from database locking alone. The lab makes no ordering promise: which three of ten win is nondeterministic. A defined admission fairness is Week 15 (virtual waiting room) |
| Caches, stampede, hot key, stale data | Item 4 of 7A.D, Week 13. The product read is deliberately uncached to exhaust the pool |
| Read replicas, replication lag, sharding, hot partitions | Item 5 of 7A.D (replica part), Week 14. Only the connection-budget arithmetic is here ([19](19-CAPACITY-PLANNING.md)) |
| Queues and consumer lag, backlog drain | Item 6 of 7A.D, Weeks 11 and 15 |
| JVM heap pressure and retry-storm drills | Item 8 of 7A.D; heap and GC were Week 01; retry storms Week 12 |
| Customer authentication, sessions, JWT | The shopper id is an opaque path value; Week 19 covers identity |
| TLS, reverse proxy, rate limiting of admin guesses | Loopback only; known defect 17; later weeks |
| Request body size cap for JSON | Known defect 16 (OPEN); loopback only |
| Database migrations with Flyway or Liquibase | ADR-016 explains `schema.sql` with idempotent DDL; Week 21 covers migration |
| JPA, ORM, optimistic locking with a version column | ADR-007 (`JdbcClient`, explicit SQL); optimistic and pessimistic locking are explained in [04](04-CONCEPTS.md) and compared in ADR-003 but NOT implemented or run |
| Isolation levels REPEATABLE READ and SERIALIZABLE, advisory locks, `SELECT ... FOR UPDATE`, `SKIP LOCKED` | Explained in [04](04-CONCEPTS.md), not demonstrated; Week 03 compares isolation levels |
| Multiple application replicas, a connection pooler (PgBouncer) | Arithmetic only in [19](19-CAPACITY-PLANNING.md); Weeks 13 and 15 |
| Metrics dashboards, tracing, alerting | Week 20; Week 02 uses `/admin/stats`, actuator, `pg_stat_activity`, JFR, thread dumps |
| k6 or JMeter | The hand-written bounded `LoadGenerator` is used (the spec allows k6 or JMeter; k6 arrives in Week 15) |
| Production performance claims | Laptop results cannot prove production capacity ([CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) section 14) |

## 11. Requirement-to-specification trace

Authority: [Senior_Architect_Claude_Master_Prompt_v3.md](../../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md).

### 11.1 Section 4A, Week 02 (PhoneRush)

| Spec statement | Where satisfied |
|---|---|
| Business workflow: ten shoppers add phones to cart; checkout reserves stock; expiry worker releases unpaid reservations | UC-02, UC-04, UC-08; FR-03, FR-05, FR-13 |
| Fixture: SKU PHONE-001, stock 3, ten unique shoppers; cart, reserve, confirm, expire endpoints | FR-01, FR-03, FR-05, FR-11, FR-13; `FlashSaleClient` shoppers `S001`..`S010` |
| All ten carts succeed | AC-01; S02-01 |
| Exactly three distinct reservations succeed and seven return stock rejection | AC-02, AC-03; INV-NOOVERSELL; S02-01; `AtomicCheckoutTest` |
| Duplicate key cannot decrement twice | AC-04; INV-IDEMP; S02-02 |
| Expired reservation restores one unit | AC-05; INV-EXPIRY; S02-04 |
| Compare platform and virtual threads with pool size 2 and bounded waits | AC-06; S02-05 |

### 11.2 Section 7 and the mandatory flash-sale design detail

| Spec statement | Where satisfied |
|---|---|
| Scripts `start`, `stop`, `health`, `seed`, `test`, `run-scenario`, guarded `reset`; unique Compose project; bounded waits; no sudo; macOS-compatible | FR-25; `scripts/`; Compose project `phonerush-w02`; NFR-09 |
| Intentionally flawed baseline, isolated and marked | FR-22; `UnsafeCheckoutStrategy`, schema `baseline`, port 20203 |
| Acceptance matrix; happy path, invalid input, concurrency, dependency failure, recovery, duplicate, visibility | Section 8, 8.1 |
| Real PostgreSQL for locking and isolation tests, not H2 | NFR-06; ADR-002; ADR-012 |
| Deterministic concurrency barriers, not only sleeps | NFR-06; `Concurrent`, `CountDownLatch`, `CyclicBarrier` |
| Separate performance experiments from correctness assertions | NFR-05 |
| "Allow all ten customers to add to cart without reserving stock" | FR-03, INV-CART-NO-RESERVE; ADR-005 |
| Atomic conditional update, affected rows inside a transaction with reservation persistence | FR-05; ADR-003 |
| Validate positive quantities, enforce nonnegative stock, idempotency keys and unique constraints | FR-03, FR-07, FR-10, AC-15; `db/schema.sql` |
| Three units and ten distinct requests: exactly three and seven | FR-06, AC-02, AC-03 |
| Expiry, payment simulation (compensation and reconciliation later) | FR-11, FR-13, FR-14; section 10 |
| Do not promise strict FIFO | Section 10 |
| Explain why virtual threads do not increase database capacity; pool sizing from hold time; connection budget across replicas; bounded admission, timeouts, queue limits, backpressure | [04 Concepts](04-CONCEPTS.md) sections 7 to 10; [11](11-PERFORMANCE.md), [19](19-CAPACITY-PLANNING.md); S02-05..S02-08; FR-16..FR-18 |
| Billion requests per minute worksheet; do not run locally | Not run: [19](19-CAPACITY-PLANNING.md) cross-references Week 15 and [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) section 7 |
| Show how the architecture evolves from a single service to a distributed system | [03 Architecture](03-ARCHITECTURE.md) section 16; [21](21-MIGRATION-AND-EVOLUTION.md) |

### 11.3 Section 7A.C row 02 and 7A.D

| Spec item | Where satisfied |
|---|---|
| 7A.C 02: platform versus virtual threads, same JDBC workload | S02-05; FR-26 |
| 7A.C 02: bounded versus unbounded admission | S02-07; FR-16, FR-22 |
| 7A.C 02: HikariCP pool sizes 2/5/10 | S02-06 |
| 7A.C 02: slow SQL and pool timeout | S02-08; FR-17 |
| 7A.C 02: synchronized pinning on Java 21 | S02-09; AC-13 |
| 7A.C 02: context propagation, cancellation | S02-10; AC-11, AC-12; FR-19 |
| 7A.C 02: atomic stock update versus unsafe read-modify-write | S02-03; AC-07; FR-22 |
| 7A.D item 1: uncached reads exhaust connections; platform versus virtual; bottleneck stays the database | FR-02; S02-05, S02-06 |
| 7A.D item 2: slow query and lock contention raise hold time; transaction scope | S02-08; ADR-015 (no payment inside a transaction); `/lab/hold` |
| 7A.D item 3: bounded admission, deadlines, cancellation, pool sizing, load shedding, protected checkout | FR-16..FR-19; INV-BOUNDED, INV-LANE-ISOLATION; S02-07, S02-08, S02-10 |
| 7A.D item 7: ten buyers and three phones; expiry, duplicate request preserve stock | FR-06, FR-07, FR-13; S02-01, S02-02, S02-04; payment timeout and compensation are later stages |
| 7A.D item 5, connection-budget part (arithmetic only) | [19 Capacity planning](19-CAPACITY-PLANNING.md); [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) section 4 |
| 7A.D items 4, 5 (replica and sharding parts), 6, 8 | Not applicable here, hosted in Weeks 13, 14, 11 and 15, 12 and 20 (section 10) |

## 12. Traceability pointers

- Scenario detail: [09 Scenarios](09-SCENARIOS.md). Test detail: [10 Testing](10-TESTING.md). Week map: [SCENARIO_COVERAGE](../SCENARIO_COVERAGE.md).
- Check definitions and the known-defects list: [17 Verification](17-VERIFICATION.md) (sections 4 and 8).
- Decisions: [ADR index](adr/README.md); ADR-003 (INV-STOCK, INV-NOOVERSELL), ADR-004 (INV-IDEMP), ADR-005
  (INV-CART-NO-RESERVE), ADR-006 (INV-EXPIRY, INV-CONFIRM-XOR-EXPIRE, AS-09), ADR-008 and ADR-010 (INV-BOUNDED,
  INV-LANE-ISOLATION), ADR-011 (FR-19), ADR-013 (NFR-01, NFR-02), ADR-014 (NFR-03), ADR-015 (INV-PAYMENT-OUTSIDE-TX).
- Concepts behind each invariant: [04 Concepts](04-CONCEPTS.md); architecture: [03 Architecture](03-ARCHITECTURE.md).
