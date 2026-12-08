# 10 - Testing

Status: GENERATED / NOT EXECUTED. The tests below were written and counted by reading the files; none was compiled or run. Every Surefire figure is a PREDICTION until check C-15 in
[17-VERIFICATION.md](17-VERIFICATION.md) (heading "4. Checks C-01 to C-20") is executed on the Mac. Defects and limitations are cited as "17 section 8 item N". The inventory (161 declared `@Test` methods in 14 classes that declare tests,
16 test classes in total) was recounted from `src/test` by reading: a plain `grep` for the text `@Test` can print more than 161 because comments mention it; the pattern `@Test\b` does not match `@TestConfiguration`
but still matches comments, so the count below is by reading and agrees with the design brief.

The MongoDB part of the suite (`MongoTransferContractTest`) is UNVERIFIED and OPT-IN: without the environment variable `POCKETBANK_TEST_MONGO_PASSWORD` it is SKIPPED and never counted as passed.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md) (acceptance matrix), [09-SCENARIOS.md](09-SCENARIOS.md) (scripted assertions), [12-SECURITY.md](12-SECURITY.md) (abuse cases that tests cover),
[06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), [06b-SOURCE-LISTING-TEST.md](06b-SOURCE-LISTING-TEST.md) (generated listing of every test file), [11-PERFORMANCE.md](11-PERFORMANCE.md) (experiments, deliberately separate from tests),
[20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [adr/ADR-002-real-postgresql-not-h2.md](adr/ADR-002-real-postgresql-not-h2.md),
[adr/ADR-010-jdbc-primary-jpa-comparison-variant.md](adr/ADR-010-jdbc-primary-jpa-comparison-variant.md), [adr/ADR-011-mongodb-replica-set-transfer-variant.md](adr/ADR-011-mongodb-replica-set-transfer-variant.md),
[adr/ADR-013-compose-postgresql-with-tests-against-it.md](adr/ADR-013-compose-postgresql-with-tests-against-it.md).

## 1. Test strategy

| Layer | What it proves | Where | Needs a server | Needs PostgreSQL |
|---|---|---|---|---|
| Unit (no Spring, no database) | the retry-backoff arithmetic (ceilings 10/20/40/80/160 capped at 200, overflow safety, full jitter) and the SQLSTATE classifier (40001, 40P01, 55P03, 57014, the idempotency unique violation) | `RetryPolicyTest`, `SqlStatesTest` | no | no |
| Schema (database constraints through plain SQL) | the schema itself enforces INV-NONNEG, INV-IMMUTABLE, INV-PAIRED, key uniqueness, foreign keys, the account id pattern, the single currency, and the honest limit (TRUNCATE is not blocked) | `SchemaConstraintsTest` | in-process (it extends the shared base) | yes (schema `pocketbank_test`) |
| Contract (one behaviour specification, run once per persistence adapter) | the external behaviour of the transfer API: happy path, idempotency, validation, insufficient funds, atomic rollback of injected failures, strategies, concurrency invariants, reads, reconciliation shape | `TransferContractTest` run by `JdbcTransferContractTest`, `JpaTransferContractTest`, `MongoTransferContractTest` | in-process (real Tomcat, random loopback port) | yes (the Mongo variant also needs MongoDB) |
| Service-level concurrency (real transactions, real row locks, threads released by a latch, a 500 ms gap inside the lab transfer) | lost update of the flawed baseline versus the conditional update, higher isolation making the same pair consistent, deadlock with request lock order versus none with id order, bounded retry and exhaustion mapped to 503, the metrics counters | `UnsafeAndIsolationTest`, `DeadlockAndRetryTest`, `RetryExhaustionTest` | in-process | yes |
| Isolation probes (server-side threads ordered by latches and barriers, never sleeps) | non-repeatable read and write skew at each isolation level | `UnsafeAndIsolationTest` 8 to 12 (through `GET /lab/isolation-probe`) | in-process | yes |
| Audit | reconciliation notices tampering that the application itself can never produce, and the append-only trigger protects the evidence | `ReconciliationTest` | in-process | yes |
| Integration (API shape, admin, lab, secure defaults) | error-body contract, request ids, admin token and ranges, lab-mode validation and the plan-lab endpoint, secure defaults and startup refusals | `ApiErrorShapeTest`, `AdminApiTest`, `AdminDisabledApiTest`, `LabEndpointsTest`, `SecureDefaultsTest` | in-process | yes |
| Scripted assertions (scenario level) | the same invariants over a real process boundary and under load | `scenarios/S03-NN.sh` ([09-SCENARIOS.md](09-SCENARIOS.md)) | yes | yes (Compose) |
| Performance | not tests: separate experiments ([11-PERFORMANCE.md](11-PERFORMANCE.md)) | `scripts/load.sh` and the load tools | yes | yes |

Rules from the spec honoured here: PostgreSQL is real (never H2: ADR-002, and `DbTestSupport` refuses any URL that is not `jdbc:postgresql:`); concurrency is driven by barriers (`CountDownLatch`, `CyclicBarrier`) and a deliberate server-side
`gapMs` between the read and the write, not by sleeping in the test thread; correctness assertions and performance experiments are separate (no test asserts a throughput or a latency percentile; the only wall-clock assertion is
`SecureDefaultsTest` 2, "took less than 1900 ms" against a requested `gapMs` of 2000). An unreachable database or a missing password makes the tests FAIL loudly with a message that names `bash scripts/test.sh`; they never skip for that reason.
The only skip is the explicit Mongo opt-in.

Framework: JUnit Jupiter from `spring-boot-starter-test` (the brief says JUnit 6 with Spring Boot 4.0.0 pinned: both UNVERIFIED, checks C-01 and C-15). No Mockito, no `MockMvc`, no `TestRestTemplate`: Spring Boot 4 test support moved and is not assumed,
so `HttpSupport` wraps `java.net.http.HttpClient` (HTTP/1.1, loopback, every call has a timeout) and bodies are read by substring and by `JsonText`, a tiny reader for the flat JSON the API returns. That keeps the tests independent of Jackson 3 types
(17 section 8 item 57). The admin token of the tests is never a literal: `AbstractPocketBankTest.TOKEN` is `pbt-` plus a random UUID generated at JVM start and published through `@DynamicPropertySource`; it is never written anywhere.

## 2. Inventory and count

Counted by reading each file for `@Test` annotations (161 in total; recount with the commands in "Verification commands").

| # | Class (path under `src/test/java/com/senior/pocketbank/`) | Layer | Spring context | `@Timeout` (s, per test) | `@Test` methods |
|---|---|---|---|---|---|
| 1 | `SchemaConstraintsTest` | schema (SQL) | shared default | 60 | 16 |
| 2 | `TransferContractTest` (abstract) | contract | inherited by the three subclasses | 180 | 43 |
| 3 | `JdbcTransferContractTest` | contract, adapter jdbc | shared default (jdbc, lab on) | (inherits 180) | 0 (runs the 43) |
| 4 | `JpaTransferContractTest` | contract, adapter jpa | own, `@DirtiesContext(AFTER_CLASS)` | (inherits 180) | 0 (runs the 43) |
| 5 | `MongoTransferContractTest` | contract, adapter mongo, UNVERIFIED | own, `@DirtiesContext(AFTER_CLASS)`, `@EnabledIfEnvironmentVariable` | (inherits 180) | 1 (runs the 43 plus its own 1) |
| 6 | `UnsafeAndIsolationTest` | service concurrency, isolation probes | shared default | 120 | 13 |
| 7 | `DeadlockAndRetryTest` | service concurrency, retry, counters | shared default | 120 | 10 |
| 8 | `RetryExhaustionTest` | retry exhaustion (`max-attempts=1`, `base-backoff-ms=1`) | own, `@DirtiesContext(AFTER_CLASS)` | 120 | 3 |
| 9 | `ReconciliationTest` | audit | shared default | 60 | 8 |
| 10 | `AdminApiTest` | integration, per-run random token | shared default | 120 | 12 |
| 11 | `AdminDisabledApiTest` | integration, empty token | own (`pocketbank.admin.token=`), `@DirtiesContext(AFTER_CLASS)` | 60 | 4 |
| 12 | `SecureDefaultsTest` | integration and configuration, lab OFF | own (`pocketbank.lab.enabled=false`), `@DirtiesContext(AFTER_CLASS)`; starts 4 extra web-less contexts | 120 | 9 |
| 13 | `LabEndpointsTest` | integration, lab on | shared default | 120 | 9 |
| 14 | `ApiErrorShapeTest` | integration | shared default | 60 | 9 |
| 15 | `service/RetryPolicyTest` | unit | not a Spring test | none | 10 |
| 16 | `engine/jdbc/SqlStatesTest` | unit | not a Spring test | none | 14 |
| | Total declared | | | | 161 (16 + 43 + 1 + 13 + 10 + 3 + 8 + 12 + 4 + 9 + 9 + 9 + 10 + 14) |

Support classes in `support/` (no `@Test`): `AbstractPocketBankTest` (shared base: the default `@SpringBootTest`, helpers, `@BeforeEach` reset), `Concurrent` (latch-released threads), `DbTestSupport` (URL and password from the environment, fail-loud check),
`HttpSupport`, `JsonText`, `Waits` (bounded polling). That is 16 + 6 = 22 test files.

Executions arithmetic (PREDICTED):

| Quantity | Value | How |
|---|---|---|
| Declared `@Test` methods | 161 | the table above |
| Declared in the abstract contract class | 43 | executed once per concrete subclass |
| Declared in non-contract classes (excluding the contract class and the one Mongo-only method) | 117 | 161 - 43 - 1 = 16 + 13 + 10 + 3 + 8 + 12 + 4 + 9 + 9 + 9 + 10 + 14 |
| Executions without Mongo | 203 | 117 + 43 (jdbc) + 43 (jpa) |
| Executions with Mongo (`bash scripts/test.sh --mongo`), UNVERIFIED | 247 | 203 + 43 (mongo inherited) + 1 (the Mongo-only method) |
| Tests not executed without Mongo | 44 | 43 inherited + 1 own, all inside the skipped class |

How Surefire reports the skipped Mongo class is UNVERIFIED (verify on the Mac): it may print `Skipped: 1` (the class as one container) or `Skipped: 44` (every method). The `Tests run:` total may then read 203 (executed only), 204, or 247. A line `Tests run: 247 ... Skipped: 44` without Mongo
looks like the with-Mongo total, so always read the `Skipped` figure and the `MongoTransferContractTest` line, not only the total. The word PASSED must never be applied to the Mongo class unless its own line shows executed tests and `Skipped: 0`.

Contexts (PREDICTED): the shared default application context (lab on, jdbc, random per-run token) serves eight classes in this order of encounter (the order in the Maven output is not guaranteed): `SchemaConstraintsTest`, `JdbcTransferContractTest`, `UnsafeAndIsolationTest`, `DeadlockAndRetryTest`, `ReconciliationTest`,
`AdminApiTest`, `LabEndpointsTest`, `ApiErrorShapeTest`. Four classes declare their own properties and are closed after the class: `JpaTransferContractTest`, `RetryExhaustionTest`, `AdminDisabledApiTest`, `SecureDefaultsTest`; `MongoTransferContractTest` is a fifth when it runs.
`SecureDefaultsTest` additionally starts four short-lived web-less contexts (unsafe default refused, lock order REQUEST refused, lab-on accepted, invalid persistence refused) through `SpringApplicationBuilder`.
Wall-clock time is UNVERIFIED (ESTIMATE: two to five minutes after the first compile; dominated by about six to nine context starts and by 0.5 s gaps, 0.5 s deadlock waits and the 40 to 60 thread bursts in each of two contract runs).

Connection arithmetic (ESTIMATE, from the code): the tests run with the production Hikari settings (pool 10, `minimum-idle` 10, connection timeout 1 s). The shared context keeps up to 10 pooled connections for the whole run; one own context at a time adds up to 10;
`SecureDefaultsTest` can add up to 10 more for each short-lived context while it exists; `DbTestSupport` opens one-off connections that it closes. So the database sees at most about 30 to 40 pooled test connections at the peak. `compose.yaml` sets `max_connections=100`
(PostgreSQL reserves a few for superusers, default 3, UNVERIFIED), so the margin is wide. Pending test P-10 measures it.

## 3. How to run

```bash
# working directory: week-03
bash scripts/test.sh            # PostgreSQL only: 203 executions PREDICTED, the Mongo class reported SKIPPED
bash scripts/test.sh --mongo    # also starts the Mongo replica-set container (UNVERIFIED): 247 executions PREDICTED
```

`test.sh` (1) requires Java 21 (`require_java21`), (2) starts or reuses the Compose database through `db-up.sh` (`db-up.sh --mongo` with the option), generating the random passwords on the first run only, (3) removes every `POCKETBANK_*`, `SERVER_*`, `SPRING_*`,
`MANAGEMENT_*` and `PB_*` variable from its environment so that a leftover value cannot change what the tests expect (Spring reads the process environment through relaxed binding), (4) exports only `POCKETBANK_TEST_JDBC_URL`
(`jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test`, a fixed value without a secret) and `PB_DB_PASSWORD` (read from `.run/db-app-password`, environment only, never an argument); with `--mongo` it also exports `POCKETBANK_TEST_MONGO_PASSWORD`,
`PB_MONGO_ROOT_PASSWORD`, `POCKETBANK_TEST_MONGO_URI` (no password inside) and `POCKETBANK_TEST_MONGO_DATABASE=pocketbank_test`, (5) runs `bash scripts/_mvn.sh test`, tees the output to a timestamped file under `.run/results/` and prints the Surefire summary lines and
`maven_exit_status=N`. The first run needs internet access so Maven can download the pinned dependencies (verify on the Mac). At most one option is accepted; anything else is refused.

Run one class while fixing a failure. The password is placed in the environment of this one command only, never in an argument (do this in a shell without other `POCKETBANK_*`, `SPRING_*` or `PB_*` variables, and only after `bash scripts/db-up.sh`):

```bash
# working directory: week-03; the database must already be up (bash scripts/db-up.sh)
PB_DB_PASSWORD="$(cat .run/db-app-password)" bash scripts/_mvn.sh -Dtest=DeadlockAndRetryTest test
```

`POCKETBANK_TEST_JDBC_URL` is optional there because `DbTestSupport` defaults to the same Compose URL (the default is the test schema, never the application schema `pocketbank`).

Rules: do not enable JUnit or Surefire parallel execution (the `pom.xml` fixes `forkCount` 1 and `reuseForks` true; every class shares the schema `pocketbank_test` and resets it before each test). Do not run `test.sh` while a scenario is running:
both use the same Compose database (different schemas), the same machine resources and, for lab-mode contexts, the same pool arithmetic, and the scenario timings would suffer. Running from an IDE bypasses the environment clean-up of `test.sh`: unset the variables listed above first.

## 4. Test-by-test catalogue

Descriptions come from the method names, the `// Proves:` comments and the bodies as read. "Forced" means the interleaving is produced by a barrier or by the server-side gap, not by luck. Cross-references such as `TransferContractTest 26` use the ROW NUMBER of the class's own table
(declaration order in the file); the contract rows 1 to 43 apply to each adapter. INV-... names are the invariants defined in [01-REQUIREMENTS.md](01-REQUIREMENTS.md): INV-TOTAL (the sum of balances is constant), INV-NONNEG, INV-LEDGER (opening + credits - debits = balance),
INV-PAIRED (two ledger entries per transfer), INV-IMMUTABLE (no update or delete of ledger and transfers), INV-ONCE (one key, one execution).

### 4.1 `SchemaConstraintsTest` (16)

Plain SQL as the application role against `pocketbank_test`; each test expects a specific SQLSTATE. These tests prove that correctness does not depend on application code alone (the constraints are the last line of defence behind the conditional UPDATE).

| # | Method | Asserts |
|---|---|---|
| 1 | `negativeBalanceIsRejectedByTheCheckConstraint` | `balance_minor = -1` violates a CHECK (INV-NONNEG lives in the database) |
| 2 | `zeroAndNegativeTransferAmountsAreRejected` | `transfers.amount_minor > 0` CHECK: 0 and -5 rejected |
| 3 | `transferFromAnAccountToItselfIsRejected` | table check `from_account <> to_account` |
| 4 | `transferToOrFromAnUnknownAccountIsRejectedByTheForeignKey` | both account columns of `transfers` reference `accounts(id)` |
| 5 | `ledgerEntryForAnUnknownTransferOrAccountIsRejectedByTheForeignKey` | `ledger_entries` reference `transfers(id)` and `accounts(id)` |
| 6 | `duplicateIdempotencyKeyIsRejectedByTheUniqueConstraint` | INV-ONCE has a database backstop (23505 on `idempotency_key`) |
| 7 | `secondEntryOfTheSameDirectionForOneTransferIsRejected` | unique `(transfer_id, direction)`: at most one DEBIT and one CREDIT per transfer (INV-PAIRED backstop) |
| 8 | `ledgerDirectionAmountAndBalanceAfterAreChecked` | direction in (DEBIT, CREDIT), amount > 0, `balance_after >= 0` |
| 9 | `accountIdPatternRejectsBadCharactersAndLengthButAcceptsAValidId` | `^[A-Za-z0-9-]{1,32}$`: `ACC_X`, `ACC X`, `ACC.X`, empty and 33 characters rejected |
| 10 | `accountCurrencyMustBeInr` | single-currency rule (`currency = 'INR'`) |
| 11 | `ledgerEntriesRejectUpdateAndDeleteWithTheAppendOnlyTrigger` | UPDATE and DELETE raise SQLSTATE P0001 and the rows stay as they were (INV-IMMUTABLE) |
| 12 | `transfersRejectUpdateAndDeleteWithTheAppendOnlyTrigger` | the same trigger guards `transfers` |
| 13 | `truncateIsNotBlockedByTheTriggerAndWorksInsideARolledBackTransaction` | the honest limit (17 section 8 item 11): the row trigger does not fire for TRUNCATE; shown inside a transaction that is rolled back |
| 14 | `theApplicationRoleIsNotASuperuser` | least privilege: `pocketbank_app` cannot bypass constraints as a superuser |
| 15 | `labJointHasNoPerRowCheckSoTheWriteSkewProbeCanGoNegative` | `lab_joint` deliberately lacks the CHECK that the write-skew demonstration needs; the rows are cleaned afterwards |
| 16 | `theFixtureRowsExistWithTheOpeningBalanceAndAVersion` | the reset fixture matches the schema defaults: two accounts, balance equals opening, `version` column present |

### 4.2 `TransferContractTest` (43) - the contract, run once per adapter

All rows go through HTTP only (no direct SQL), so the same assertions hold for PostgreSQL through JDBC, PostgreSQL through JPA and the MongoDB variant. Section 5 explains the design. Money: opening balance 1000000 minor units (INR 10,000.00), standard transfer 50000 (INR 500.00), total 2000000.

| # | Method | Asserts |
|---|---|---|
| 1 | `healthyTransferMovesMoneyAndReturnsTheCreatedShape` | 201, response shape, balances move by 50000, reconciliation ok |
| 2 | `ledgerShowsDebitThenCreditWithBalanceAfter` | one DEBIT and one CREDIT with `balanceAfterMinor` (INV-LEDGER, INV-PAIRED) |
| 3 | `sameBodyWithANewKeyIsANewTransfer` | a new key is a new transfer, not a replay |
| 4 | `aTransferLeavesOtherAccountsUntouchedAndBumpsTheVersionOfTheTwoInvolved` | only the two accounts change; their `version` advances |
| 5 | `replayWithTheSameKeyGives200ReplayedTrueAndBalancesUnchanged` | INV-ONCE: replay is 200 with `replayed:true`, no second movement |
| 6 | `replayDoesNotAddLedgerEntries` | a replay writes nothing |
| 7 | `keyReusedWithAnotherAmountGives422IdempotencyKeyReusedAndMovesNothingMore` | same key, other amount: 422 `idempotency_key_reused` |
| 8 | `keyReusedWithAnotherAccountPairGives422IdempotencyKeyReused` | same key, other accounts: 422 `idempotency_key_reused` |
| 9 | `missingIdempotencyKeyHeaderGives400` | 400 `invalid_request` |
| 10 | `tooShortIdempotencyKeyGives400` | 7 characters refused (minimum 8) |
| 11 | `tooLongIdempotencyKeyGives400AndTheLongestAllowedKeyWorks` | 65 refused, 64 accepted (the limit is exact) |
| 12 | `idempotencyKeyWithBadCharactersGives400` | spaces, dots, semicolons, slashes refused (only `[A-Za-z0-9_-]`) |
| 13 | `missingBodyOrEmptyObjectGives400` | no body and `{}` are 400 |
| 14 | `sameSourceAndTargetAccountGives400` | self-transfer refused before the database |
| 15 | `zeroAndNegativeAmountsGive400` | amounts 0 and negative refused |
| 16 | `amountAboveTheMaximumGives400` | 100000001 refused by validation (maximum 100000000), nothing written |
| 17 | `theMaximumAmountPassesValidationAndIsRefusedOnlyForInsufficientFunds` | 100000000 is inside the range: the refusal is 422 `insufficient_funds`, not 400 |
| 18 | `missingOrNonNumericAmountGives400` | missing or non-numeric `amountMinor` |
| 19 | `nonIntegralOrNonNumericAmountIsRejectedWith400AndMovesNoMoney` | strict integer binding (17 section 8 item 57: Jackson 3 behaviour UNVERIFIED) |
| 20 | `accountIdsWithBadCharactersOrLengthGive400` | the same id pattern as the schema, enforced at the API |
| 21 | `unknownSourceAccountGives404AndWritesNothing` | 404 `unknown_account` |
| 22 | `unknownTargetAccountGives404AndTheDebitIsNotApplied` | the debit is rolled back when the credit side is unknown |
| 23 | `insufficientFundsGives422AndNothingIsWritten` | 422 `insufficient_funds`, no ledger entry, balances untouched |
| 24 | `spendingTheWholeBalanceIsAllowedAndOneMoreMinorUnitIsRefused` | the boundary: balance exactly 0 is legal, one more minor unit is refused (INV-NONNEG) |
| 25 | `concurrentMixedTransfersKeepTheTotalAndReconcile` | 60 simultaneous opposite-direction transfers on the same two rows: only 201 or 503 `db_busy`; ledger entries = 2 x committed; reconciliation ok; total 2000000 |
| 26 | `concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays` | INV-ONCE under a race: ten threads, one key: exactly one 201 and nine replays (Mongo: at most one) |
| 27 | `concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422` | eight threads, ACC-A holds exactly the amount: the losers replay (200), never 422, because the winner already spent it |
| 28 | `injectedFailureAfterDebitRollsBackBothLegs` | 500 `injected_failure`; nothing written; the same key then executes once |
| 29 | `injectedFailureAfterCreditRollsBackBothLegs` | the same after the credit |
| 30 | `injectedFailureAfterLedgerRollsBackEverything` | the same after the ledger inserts (balances, transfer row, ledger entries) |
| 31 | `labPersistenceAdvertisesTheNameAndTheSupportedStrategies` | `GET /lab/persistence` names the adapter and lists exactly the strategies it supports |
| 32 | `adminStatsReportTheActivePersistence` | `GET /admin/stats` reports `jdbc`, `jpa` or `mongo` |
| 33 | `everySupportedStrategyCompletesAHealthyTransferAndKeepsTheTotal` | each supported strategy is wired and moves money once |
| 34 | `unsupportedStrategiesAreRefusedWith400UnsupportedOptionAndWriteNothing` | a strategy the adapter cannot run is 400 `unsupported_option`, never a silent fallback (the unsupported set is empty for jdbc) |
| 35 | `pessimisticStrategyPreservesTheTotalUnderConcurrency` | 40 simultaneous transfers, `FOR UPDATE` in id order |
| 36 | `optimisticStrategyPreservesTheTotalUnderConcurrency` | 20 simultaneous transfers: 503 `try_again` is allowed, lost money is not |
| 37 | `conditionalUpdateStrategyPreservesTheTotalUnderConcurrency` | 60 simultaneous transfers on the single conditional UPDATE |
| 38 | `labTransferEchoesStrategyAndIsolationAndUsesTheDefaultsWhenOmitted` | the lab response reports strategy, isolation and lock order (defaults `CONDITIONAL_UPDATE`, `READ_COMMITTED`); `SERIALIZABLE` works |
| 39 | `listingAccountsReturnsTheFixtureOrderedById` | `GET /accounts`: two accounts, ordered, holders, INR, balances, `version` |
| 40 | `readingAnUnknownOrMalformedAccountIdFailsCleanly` | unknown id 404 `unknown_account` (also for the ledger), malformed 400, never 500 |
| 41 | `ledgerLimitBoundsAreEnforced` | `limit` must be 1..200: 0, 201, -1, `abc` are 400; 1, 200 and the default are 200 |
| 42 | `ledgerIsNewestFirstAndRespectsTheLimit` | newest first, ids descend, `limit=2` returns two |
| 43 | `reconciliationHasEveryDocumentedFieldAndIsOkOnAHealthyFixture` | the shape of `GET /audit/reconciliation` and its values on the untouched fixture |

### 4.3 The three concrete contract classes

| Class | `persistenceName()` | `supportedStrategies()` | Overrides | Extra tests |
|---|---|---|---|---|
| `JdbcTransferContractTest` | `jdbc` | all four (`CONDITIONAL_UPDATE`, `PESSIMISTIC`, `OPTIMISTIC`, `UNSAFE_READ_MODIFY_WRITE`) | none | 0 |
| `JpaTransferContractTest` | `jpa` | `CONDITIONAL_UPDATE`, `PESSIMISTIC`, `OPTIMISTIC` (the flawed baseline must answer 400 `unsupported_option`) | none | 0 |
| `MongoTransferContractTest` (UNVERIFIED, opt-in) | `mongo` | `CONDITIONAL_UPDATE`, `OPTIMISTIC` | `tolerateTransientRefusals()` true; `isolationEcho` always `SNAPSHOT` | 1 |

The one Mongo-only method:

| # | Method | Asserts |
|---|---|---|
| 1 | `nonTransactionalFailureAfterDebitLeavesTheDebitAndReconciliationReportsIt` | with `transactional:false` and `failAt:AFTER_DEBIT` the debit stays (500, ACC-A 950000, ACC-B untouched) and reconciliation reports `totalOk:false` (17 section 8 item 53). It proves the documented difference: without a session the work is not atomic, and only the audit notices |

### 4.4 `UnsafeAndIsolationTest` (13)

JDBC adapter, lab mode on. Determinism: barrier-released start plus a 500 ms `gapMs` between the read and the write, so both transactions have read the same balances long before either writes (FORCED within the margin discussed in "Flakiness risks").

| # | Method | Asserts |
|---|---|---|
| 1 | `unsafeReadModifyWriteAtReadCommittedLosesAnUpdateWhenTwoTransfersOverlap` | two transfers both answer 201 yet INV-TOTAL or INV-LEDGER is broken and `ok` is false |
| 2 | `lostUpdateShowsAsBalanceDifferingFromTheLedgerOfTheSourceAccount` | ACC-A: debits 100000 in the ledger, expected 900000, balance 950000: one update lost, `ok:false` for ACC-A |
| 3 | `fourOverlappingUnsafeTransfersLoseMoreThanOneUpdate` | four committed transfers leave ACC-A above the correct 800000 |
| 4 | `conditionalUpdateAtReadCommittedLosesNothingForTheSameOverlappingPair` | the control: same load and gap, correct strategy: 900000 and 1100000, reconciled |
| 5 | `theSameUnsafePairAtRepeatableReadIsRetriedAndEndsConsistent` | PostgreSQL aborts the second writer (40001), the service retries (`attempts >= 2` or `serializationFailures > 0`), both transfers end applied once |
| 6 | `theSameUnsafePairAtSerializableIsRetriedAndEndsConsistent` | the same at SERIALIZABLE |
| 7 | `nonRepeatableReadIsObservedAtReadCommitted` | the probe's second read differs: `anomalyObserved:true` |
| 8 | `nonRepeatableReadIsPreventedAtRepeatableRead` | one snapshot: `anomalyObserved:false` |
| 9 | `nonRepeatableReadIsPreventedAtSerializable` | at least as strong as repeatable read for this anomaly |
| 10 | `writeSkewHappensAtRepeatableReadAndBothTransactionsCommit` | snapshot isolation does not prevent write skew: the joint sum goes below zero |
| 11 | `writeSkewHappensAtReadCommitted` | nor does READ COMMITTED |
| 12 | `writeSkewIsPreventedAtSerializableBecauseOneTransactionAbortsWith40001` | SERIALIZABLE aborts one transaction (the first-aborted transaction is UNVERIFIED); the rule holds |
| 13 | `invalidProbeParametersGive400` | unknown scenario or isolation, empty, blank, lowercase isolation, missing parameters: all 400 (an empty value never falls back to a default level) |

The probe tests use `GET /lab/isolation-probe`, which orders two server-side threads with latches and barriers (never sleeps); the non-repeatable-read run permanently adds one transfer of 1 minor unit between ACC-B and ACC-A (17 section 8 item 63), which the reset before the next test removes.

### 4.5 `DeadlockAndRetryTest` (10) and `RetryExhaustionTest` (3)

The opposite-direction pair: A to B and B to A released together with `gapMs` 500 (the gap exceeds any realistic start skew of two threads, stays far below `lock_timeout` 3 s and the transaction timeout 5 s, and the deadlock is detected after `deadlock_timeout`: 500 ms in Compose, PostgreSQL default 1 s).

| # | Method | Asserts |
|---|---|---|
| 1 | `oppositeDirectionsWithRequestLockOrderDeadlockAndBothFinallyCommit` | lock order REQUEST: `deadlocks >= 1`, `retries >= 1`, both transfers finally succeed, net 0, reconciled |
| 2 | `theDeadlockVictimNeededMoreThanOneAttempt` | the retry is visible to the client: one response has `attempts >= 2` |
| 3 | `pessimisticWithRequestLockOrderAlsoDeadlocksAndRecovers` | the deadlock is about lock order, not about the strategy |
| 4 | `lockOrderIdNeverDeadlocksForTheSameOppositePair` | the fix: `deadlocks` 0, `retries` 0, `attempts` 1 for both |
| 5 | `pessimisticWithLockOrderIdNeverDeadlocksEither` | the single ordered `SELECT ... FOR UPDATE` takes both locks in id order |
| 6 | `optimisticConflictsAreCountedAndTheTotalIsPreserved` | two optimistic transfers from one source: each 201 or 503, at least one commits, balance follows the committed debits |
| 7 | `anUncontendedTransferNeedsNoRetryAndIsCountedAsCommitted` | counters: attempts 1, committed 1, nothing else |
| 8 | `aReplayIsCountedAsReplayedAndNotAsCommitted` | INV-ONCE is visible in the metrics |
| 9 | `anInjectedFailureIsNotRetried` | only `RetryableTransferException` is retried: 500 at once, counted in `injectedFailures` |
| 10 | `insufficientFundsIsNotRetried` | a business error is final: `insufficientFunds` counted, no retry |

`RetryExhaustionTest` runs in its own context with `pocketbank.retry.max-attempts=1` and `base-backoff-ms=1`, so the service never retries:

| # | Method | Asserts |
|---|---|---|
| 1 | `aDeadlockVictimGets503TryAgainWithRetryAfterAndNothingMovedForThatRequest` | exactly one 201 and one 503 `try_again` with `Retry-After: 1`; `deadlocks >= 1` and `exhausted >= 1`; only the survivor's two ledger entries exist; the SAME key then succeeds with `replayed:false` and the pair nets out |
| 2 | `aSerializationVictimGets503TryAgainAndTheSameKeyThenSucceeds` | unsafe strategy at REPEATABLE_READ: first writer 201, second 503 `try_again`; `serializationFailures` is exactly 1; the same key succeeds afterwards, both transfers applied once |
| 3 | `anUncontendedTransferStillSucceedsOnTheOnlyAttempt` | one attempt is enough on the happy path: `attempts` 1, `retries` 0, `exhausted` 0 |

### 4.6 `ReconciliationTest` (8)

| # | Method | Asserts |
|---|---|---|
| 1 | `aHealthyFixtureReconcilesWithNoLedgerEntries` | reference state: ok, totalOk, total 2000000, no ledger entry, no unpaired transfer |
| 2 | `afterSeveralTransfersTheLedgerCountAndEveryAccountStayConsistent` | INV-LEDGER arithmetic: three transfers, six ledger entries |
| 3 | `aCorruptedBalanceIsReportedForThatAccountAndForTheTotal` | direct tampering (+7 on ACC-A): that account `ok:false`, `totalOk:false`, the other account stays ok |
| 4 | `moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts` | the total alone is not enough: a silent move keeps INV-TOTAL but INV-LEDGER fails for both accounts |
| 5 | `ledgerRowsCannotBeDeletedToHideACorruption` | the DELETE is rejected (P0001) and the reconciliation still sees the entries |
| 6 | `aTransferWithOnlyADebitEntryIsReportedAsUnpaired` | a hand-written transfer with one DEBIT and no CREDIT gives `unpairedTransfers` 1 (INV-PAIRED) |
| 7 | `reconciliationContainsEveryDocumentedFieldAtTopLevelAndPerAccount` | the shape of the audit response |
| 8 | `reconciliationIsReadOnlyAndRepeatable` | two calls return the same body (the engine reads in one read-only REPEATABLE READ transaction) |

### 4.7 `AdminApiTest` (12) and `AdminDisabledApiTest` (4)

| # | Method | Asserts |
|---|---|---|
| 1 | `aWrongOrMissingTokenGives401OnEveryAdminEndpointAndChangesNothing` | 401 for `GET /admin/stats`, `POST /admin/stats/reset`, `POST /admin/fixture/reset`; state untouched |
| 2 | `theWrongTokenIsNeverEchoedInTheErrorBody` | a presented secret is not reflected |
| 3 | `resetWithoutTheExactConfirmValueGives400AndChangesNothing` | only `confirm=RESET-POCKETBANK` (exact) empties the ledger |
| 4 | `resetRangesAreEnforcedForAccountsAndBalance` | accounts 2..20, `balanceMinor` 0..100000000, anything else 400 |
| 5 | `resetBoundaryValuesAreAccepted` | 2 accounts at balance 0 and 20 accounts at 100000000 |
| 6 | `resetWithFiveAccountsCreatesAccCThroughAccE` | accounts=5 upserts ACC-A..ACC-E with the same opening balance |
| 7 | `resetWithFewerAccountsDeletesTheExtraOnes` | a smaller count removes the accounts beyond it (the ledger is emptied first) |
| 8 | `resetEmptiesLedgerAndTransfersAndFreesTheIdempotencyKeys` | the old key can execute again afterwards |
| 9 | `statsHaveThePoolAndTransfersSectionsWithEveryDocumentedKey` | the shape of `GET /admin/stats` (pool section, 12 transfer counters) |
| 10 | `statsCountCommittedAndReplayedTransfers` | one commit, one replay, one insufficient-funds refusal |
| 11 | `statsResetZeroesEveryTransferCounter` | `{"reset":true}` and all counters zero |
| 12 | `statsReportTheActivePersistenceAsJdbc` | the shared default context runs the JDBC adapter |

`AdminDisabledApiTest` (own context, token empty, lab on; `@BeforeEach` resets the fixture through the `FixtureEngine` bean because admin is closed):

| # | Method | Asserts |
|---|---|---|
| 1 | `statsGives503AdminDisabledWithoutAToken` | an empty configured token disables admin instead of accepting any caller |
| 2 | `everyAdminEndpointStaysClosedEvenWhenATokenIsPresented` | presenting a token does not help, it is not echoed, the refused reset touched nothing |
| 3 | `adminDisabledIsReportedBeforeTheConfirmValueIsChecked` | the disabled check is first: 503, not 400 or 401 |
| 4 | `publicEndpointsStillWorkWhileAdminIsDisabled` | disabling admin does not disable the business API or the audit |

### 4.8 `SecureDefaultsTest` (9), `LabEndpointsTest` (9) and `ApiErrorShapeTest` (9)

`SecureDefaultsTest` runs with lab mode OFF. The four startup tests start extra web-less contexts with every override as a `--key=value` argument inside the JVM (highest precedence; `SpringApplicationBuilder.properties` would only set defaults and `application.properties` would silently win).
The datasource password reaches those arguments from the environment inside the test JVM only; it is not a process command line.

| # | Method | Asserts |
|---|---|---|
| 1 | `labEndpointsAnswer404WhenLabModeIsOff` | `/lab/persistence`, `/lab/statement`, `/lab/isolation-probe` and `POST /lab/transfers` answer 404 and move no money |
| 2 | `theProductionEndpointIgnoresOrRefusesLabOptions` | `POST /transfers` with `UNSAFE_READ_MODIFY_WRITE`, `REQUEST`, `gapMs` 2000, `AFTER_DEBIT` is either 400 or a plain fast correct 201 (under 1900 ms); `failAt` not honoured |
| 3 | `unsafeStrategyAsDefaultFailsStartupWhileLabModeIsOff` | `pocketbank.transfer.strategy=UNSAFE_READ_MODIFY_WRITE` is refused without lab mode (`IllegalStateException` mentioning lab) |
| 4 | `lockOrderRequestAsDefaultFailsStartupWhileLabModeIsOff` | `pocketbank.transfer.lock-order=REQUEST` is refused without lab mode |
| 5 | `theSameFlawedDefaultsStartWhenLabModeIsOn` | the refusal is about lab mode only; the effective values are read back from the environment |
| 6 | `anInvalidPersistenceValueFailsStartup` | `pocketbank.persistence=oracle` stops the application |
| 7 | `theServerIsBoundToTheLoopbackAddress` | `server.address` is `127.0.0.1` (a property check; real-socket check is P-11) |
| 8 | `errorBodiesNeverContainDatabaseOrJavaInternals` | eight forced error paths: no `org.postgresql`, `SQL`, `Exception`, `java.lang`, `trace`, `stackTrace`, tab-at or `at com.` |
| 9 | `actuatorExposesOnlyHealthAndMetrics` | health and metrics 200; env, beans, heapdump, threaddump, mappings, configprops, loggers, shutdown 404 |

`LabEndpointsTest` (shared context, lab on; the statement tests drop and re-seed the plan-lab tables of `pocketbank_test` from `db/lab/plan-lab.sql`, so the order does not matter):

| # | Method | Asserts |
|---|---|---|
| 1 | `persistenceEndpointDescribesTheJdbcAdapter` | name, all four strategies, no non-transactional mode |
| 2 | `labTransferRejectsUnknownStrategyIsolationLockOrderAndFailAt` | every enum-valued option is validated: 400 `invalid_request`, nothing written |
| 3 | `labTransferRejectsGapMsOutsideZeroToTwoThousandOrNotANumber` | `gapMs` 0..2000 so the lab cannot hold locks for long; 1 accepted |
| 4 | `labTransferEchoesTheEffectiveOptions` | strategy, isolation, lock order echoed, defaults included |
| 5 | `nonTransactionalModeIsRefusedByTheJdbcAdapter` | `transactional:false` is Mongo only: 400 `unsupported_option` |
| 6 | `unsafeStrategyWorksForASingleUncontendedTransfer` | the flawed baseline is flawed only under concurrency |
| 7 | `statementEndpointAnswers404PlanLabNotSeededWhenThePlanTablesAreMissing` | clean 404 `plan_lab_not_seeded` instead of a 500 with SQL text |
| 8 | `indexedAndUnindexedStatementsReturnTheSameRowCountForTheSameAccount` | after seeding both variants read the same data; positive server time; variant echoed (plan shape itself is NOT asserted) |
| 9 | `statementEndpointValidatesItsParameters` | unknown variant, bad limit, missing account: 400 `invalid_request` |

`ApiErrorShapeTest` (shared context):

| # | Method | Asserts |
|---|---|---|
| 1 | `anApplicationErrorHasStatusErrorAndMessageFieldsAndIsJson` | the documented body for a business failure |
| 2 | `malformedJsonGives400InvalidRequest` | an unreadable body is the standard 400, not a framework page (17 section 8 item 4) |
| 3 | `aWrongContentTypeGivesAClientErrorWithTheSameShape` | `text/plain` is a 4xx (415 or 400) with status, error, message |
| 4 | `anUnknownPathGives404WithTheStandardShape` | no whitelabel page, no stack trace |
| 5 | `aWrongMethodGives405WithTheStandardShape` | on a read and a write endpoint |
| 6 | `theRequestIdFromTheClientIsEchoedOnSuccessAndOnError` | `X-Request-Id` correlation on a 200 and a 404 |
| 7 | `aRequestIdIsGeneratedWhenTheClientSendsNone` | every response carries an id; generated ids are not constant |
| 8 | `theStatusFieldMatchesTheHttpStatusForEveryErrorKind` | 400, 404, 422 with the documented codes |
| 9 | `aMissingIdempotencyKeyHeaderHasTheStandardShape` | a framework-detected missing header maps to `invalid_request` |

### 4.9 `RetryPolicyTest` (10) and `SqlStatesTest` (14) - unit tests

| # | Class and method | Asserts |
|---|---|---|
| 1 | `RetryPolicyTest.attemptOneCeilingEqualsTheBaseBackoff` | the first retry waits at most the base value |
| 2 | `theCeilingDoublesWithEveryAttempt` | exponential growth 10, 20, 40, 80, 160 for attempts 1..5 |
| 3 | `theCeilingIsCappedAtTheMaximum` | attempt 6 would be 320 ms but the cap is 200 ms; later attempts stay at the cap |
| 4 | `aHugeAttemptNumberDoesNotOverflow` | `2^(attempt-1)` overflows `long` from attempt 64: the result is still the cap, never negative or zero |
| 5 | `aHugeBaseDoesNotOverflowEither` | base times a power of two overflowing still yields the cap |
| 6 | `aBaseAboveTheMaximumIsCappedAtTheMaximum` | the cap applies to the first attempt too |
| 7 | `theCeilingIsNeverNegativeAndNeverDecreasesAcrossAttempts` | monotonic and bounded for attempts 1..200 |
| 8 | `jitterStaysBetweenZeroAndTheCeiling` | full jitter: every sample within [0, ceiling] |
| 9 | `jitterOfAZeroCeilingIsZero` | no wait is possible when the ceiling is zero |
| 10 | `jitterCoversBothHalvesOfTheRange` | the jitter is really random (low and high samples both occur) |
| 11 | `SqlStatesTest.serializationFailure40001IsClassifiedAsSerialization` | 40001 maps to the SERIALIZATION retry kind |
| 12 | `deadlock40P01IsClassifiedAsDeadlock` | 40P01 maps to DEADLOCK |
| 13 | `lockTimeout55P03IsClassifiedAsLockTimeout` | 55P03 maps to LOCK_TIMEOUT |
| 14 | `theStateIsFoundWhenTheSqlExceptionIsNestedInACause` | runtime wrapper then Spring's translation are unwrapped |
| 15 | `theStateIsFoundSeveralCausesDeep` | four wrappers around the driver exception |
| 16 | `anUnknownSqlStateIsNotClassified` | unique violation, check violation and other states are NOT retryable |
| 17 | `anExceptionWithoutSqlStateOrCauseIsNotClassified` | a null SQLSTATE or a plain exception gives an empty result, not an error |
| 18 | `aRetryableTransferExceptionKindEnumHasTheFiveDocumentedValues` | the Kind values are part of the domain contract |
| 19 | `statementCancellation57014IsRecognisedDirectlyAndNested` | `isCancelled` finds 57014 on the exception and in its causes |
| 20 | `otherStatesAndPlainExceptionsAreNotCancellations` | false for retryable states and unrelated states |
| 21 | `uniqueViolationWithAMatchingConstraintFragmentIsRecognised` | 23505 whose message names the idempotency constraint is the idempotency race |
| 22 | `uniqueViolationWithoutAFragmentMatchesAnyUniqueViolation` | an empty fragment means any unique violation; other states never match |
| 23 | `uniqueViolationOfAnotherConstraintIsNotTheIdempotencyRace` | a fragment the message does not contain is rejected |
| 24 | `aMatchingFragmentWithAnotherSqlStateIsNotAUniqueViolation` | the state is checked, not only the text |

(Rows 1-10 belong to `RetryPolicyTest`, rows 11-24 to `SqlStatesTest`: 10 and 14 methods. These two classes also pin the facts of the backoff: ceilings 10, 20, 40, 80 ms are the waits after attempts 1 to 4; with the default `max-attempts` 5 there is no sleep after attempt 5, so the 160 and 200 ms values
are policy outputs that the default configuration never waits.)

## 5. The contract test over three adapters (design)

Why one specification: the three adapters (`jdbc` primary with `JdbcClient` and `TransactionTemplate`; `jpa` comparison with `EntityManager`, `@Version` and `PESSIMISTIC_WRITE`; `mongo` comparison with `ClientSession`, snapshot read concern and majority write concern) must show the SAME external behaviour,
and the comparison in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) is only meaningful if the behaviour is identical and only cost, scope and retry behaviour differ. Writing the 43 assertions once and running them three times makes divergence a test failure instead of a documentation claim.

How it works:

1. `TransferContractTest` is abstract and goes through HTTP only (no SQL), so it cannot depend on an adapter's tables.
2. Each subclass answers `persistenceName()` and `supportedStrategies()`. The base derives `unsupportedStrategies()` as the complement over `Strategy.values()` and asserts the partition (rows 31, 33, 34, 35 to 37), so an adapter cannot silently drop or invent a strategy.
3. Two hooks express legitimate differences without forking the test bodies: `tolerateTransientRefusals()` (default false; true for Mongo, where transient transaction labels can run out under heavy contention and the answer is 503 `try_again`) and `isolationEcho(requested)` (Mongo reports `SNAPSHOT`).
4. PostgreSQL adapters must never refuse a correct strategy under contention except with 503 `db_busy` (no pooled connection within the 1 s timeout). That tolerance is deliberate (17 section 8 item 49) because the 40 to 60 thread tests run against the production pool of 10 and 1 s connection timeout: the invariants are still asserted on whatever committed,
   and `committed >= 1` is required. Optimistic runs additionally allow 503 `try_again`.
5. The Mongo-only method of section 4.3 lives in the subclass because only the Mongo adapter has a non-transactional mode.

The three subclasses and their contexts: jdbc reuses the shared default context (so jdbc contract runs cost no extra context start); jpa has its own context closed after the class; mongo has its own context and is skipped unless `POCKETBANK_TEST_MONGO_PASSWORD` is present (the value is handed to the application as `PB_MONGO_ROOT_PASSWORD` through `@DynamicPropertySource`, never through the URI, which may be logged).
The PostgreSQL schema is still needed for Mongo runs because the application starts its datasource either way.

Limits of the design (honest): the contract proves behaviour, not equal cost; it does not compare statement counts (P-05) or throughput; a bug that exists identically in all adapters passes all three runs; the Mongo run's value is UNVERIFIED until C-15 is executed with `--mongo` (and C-13 and C-14 pass).

## 6. Determinism

- **Barriers, not sleeps in the test.** `Concurrent.runTogether` starts every task on its own daemon thread (so no task waits for a pool slot), waits until all are ready (a `CountDownLatch`) and releases them with one `countDown`; a 90 s limit turns a hang into a failure with a message. `valuesTogether` also fails when any task threw.
- **Server-side gap for the interleavings that matter.** The lab transfer accepts `gapMs` (0..2000) between the read or first lock and the write. The tests use 500 ms: both requests take their first lock (or read the same balance) before either takes the second (or writes). This is a margin, not a proof; see "Flakiness risks".
- **Latches inside the probe.** The isolation probe orders its two threads with latches and barriers (no sleeps) and every wait has a timeout of a few seconds, so its three outcomes are deterministic given PostgreSQL's isolation semantics.
- **Bounded polls.** `Waits.until(limit, condition, message)` polls every 20 ms up to a limit then fails with a message; `awaitPoolIdle()` waits up to 10 s for `GET /admin/stats` to report `pool.active` 0 before any counter or balance assertion, so no request is still running when invariants are read.
- **Known state.** `@BeforeEach` calls `POST /admin/fixture/reset?balanceMinor=1000000&accounts=2&confirm=RESET-POCKETBANK` and `POST /admin/stats/reset` (or, in a context without an admin token, the `FixtureEngine` bean). Tests do not depend on each other or on execution order. `LabEndpointsTest` and `SchemaConstraintsTest` set up and clean the extra tables they touch.
- **Sequential execution is a requirement.** All classes share the schema `pocketbank_test`; the `pom.xml` pins one fork and Surefire runs classes one after another. Parallelism would corrupt every test.
- **Own contexts are closed.** Five classes use `@DirtiesContext(AFTER_CLASS)`; the shared context is closed at the end of the JVM.
- **No hidden environment.** `test.sh` removes `POCKETBANK_*`, `SERVER_*`, `SPRING_*`, `MANAGEMENT_*` and `PB_*` first; `DbTestSupport` reads the URL and password only from `POCKETBANK_TEST_JDBC_URL` and `PB_DB_PASSWORD`; the tests do not read `.env` or the `.run/` files.
- **No clock injection.** Unlike Week 02, there is no mutable clock: nothing in PocketBank expires, so there is no time to freeze. The only wall-clock assertion is generous (section 1).

## 7. Flakiness risks

17 section 8 item 79 and item 24 refer to this section. Each risk names the symptom, the mechanism and the mitigation or the honest remaining exposure. All are PREDICTED risks: nothing has been run.

| ID | Risk | Affected tests | Mechanism and mitigation |
|---|---|---|---|
| F-01 | 503 `db_busy` in the 40 to 60 thread bursts | `TransferContractTest` 25, 35, 36, 37 (each run per adapter) | 60 simultaneous requests against a pool of 10 with a 1 s connection timeout; a transfer that waits longer than 1 s for a connection is refused with 503 `db_busy`. The tests accept it (17 section 8 item 49) and require only `committed >= 1`; the weakness is that a heavily loaded machine could pass with few commits. The scenarios S03-02 and S03-04 do NOT accept `db_busy` in their tallies, so they send only 10 requests at a time, the pool size (17 section 8 items 79 and 71, FIXED by reading, not run) |
| F-02 | Overlap depends on the 500 ms gap | `UnsafeAndIsolationTest` 1 to 6; `DeadlockAndRetryTest` 1 to 3, 6; `RetryExhaustionTest` 1, 2 | Both requests must start within the gap. A start skew above 500 ms (a cold JIT, GC pause, an overloaded Docker VM) means no overlap: no lost update, no deadlock, `deadlocks >= 1` fails, and `RetryExhaustionTest` 1 sees two 201 instead of one 201 and one 503. Mitigation: the barrier release and a gap larger than normal skew; remaining exposure: cold first requests |
| F-03 | Deadlock detection time | `DeadlockAndRetryTest` 1 to 3; `RetryExhaustionTest` 1 | The victim is chosen after `deadlock_timeout` (500 ms in Compose, 1 s default). Against another PostgreSQL (`POCKETBANK_TEST_JDBC_URL` override) the tests still pass but slower; a `@Timeout` of 120 s leaves room. Which of the two requests becomes the victim is not fixed: the tests find the victim by index, never assume it |
| F-04 | Exact counter equalities | `DeadlockAndRetryTest` 4, 5, 7; `RetryExhaustionTest` 2 (`serializationFailures` equals 1) | Counters are per JVM and reset in `@BeforeEach`; `awaitPoolIdle` runs first. A stray request from an earlier test cannot exist because every burst is awaited, but a failing earlier test that leaves background work could shift a counter; read the FIRST failure only |
| F-05 | The only wall-clock assertion | `SecureDefaultsTest` 2 | A plain transfer must finish within 1900 ms. A warm-up transfer precedes it; a long GC pause or an overloaded host could still exceed it. Limit: the threshold exists only to show that `gapMs` 2000 is not honoured |
| F-06 | Write-skew and isolation probe outcomes | `UnsafeAndIsolationTest` 10 to 12 | Deterministic by latches given PostgreSQL semantics; which transaction PostgreSQL aborts at SERIALIZABLE (and whether at the update or at commit) is UNVERIFIED (verify on the Mac); the assertion is only that the anomaly is not observed |
| F-07 | Isolation probe needs three pool connections | `UnsafeAndIsolationTest` 7 to 13 | The probe holds two connections and refuses to run when the pool can hold fewer than three. With the production pool of 10 this holds unless other threads hold connections; `awaitPoolIdle` runs before the assertions, not before the probe |
| F-08 | Shared database and shared schema | every Spring test | A scenario, a manual `psql` session holding a lock, or a second `test.sh` running at the same time breaks reset-and-assert tests. Mitigation: one thing at a time; `db.sh activity` shows leftover sessions |
| F-09 | Stale environment | every Spring test | A leftover `SPRING_*` or `POCKETBANK_*` variable changes the application under test (relaxed binding). `test.sh` unsets them; an IDE run or `mvn` by hand does not |
| F-10 | Timeouts are per test | all classes with `@Timeout` | 60, 120 or 180 seconds on a cold machine; the first run also pays context start and class loading. A timeout failure shows as `TimeoutException`, not an assertion message |
| F-11 | Docker Desktop resource limits | everything | A VM with little CPU turns 0.5 s gaps into long skews (F-02) and slows the 60-thread bursts (F-01); give Docker at least the memory and CPUs recommended in [02-SETUP.md](02-SETUP.md) |
| F-12 | Mongo transient behaviour (UNVERIFIED) | `MongoTransferContractTest` (all inherited rows) | WriteConflict and transient transaction labels under contention (17 section 8 items 51 and 52) produce 503 `try_again` by design and `tolerateTransientRefusals()` allows it; an election during the run would also produce transient errors; row 27 and 26 allow at most one execution when nothing commits |
| F-13 | Probe side effect | `UnsafeAndIsolationTest` 7 | Each non-repeatable-read run adds one transfer of 1 minor unit (17 section 8 item 63); the reset in the next `@BeforeEach` clears it, so no leak, but a test that read the ledger count after a probe within the same test would see it (none does) |
| F-14 | Surefire counting of the skipped class | the summary line | Not flakiness but a reading risk: see section 2 |
| F-15 | First-run dependency downloads | the first `bash scripts/test.sh` | Maven needs internet; a partial download shows as a build failure before any test runs |

Rule of thumb for a red run: rerun only the first failing class (section 3). A failure that disappears on a quiet machine is F-01 to F-05; a failure that reproduces is a real defect (record it as a new item in 17 section 8).

## 8. Negative-test catalogue

| Input or condition | Expected | Test |
|---|---|---|
| missing `Idempotency-Key` | 400 `invalid_request` | `TransferContractTest` 9; `ApiErrorShapeTest` 9 |
| key shorter than 8, longer than 64, or with characters outside `[A-Za-z0-9_-]` | 400 | `TransferContractTest` 10, 11, 12 |
| same key, other amount or other account pair | 422 `idempotency_key_reused` | `TransferContractTest` 7, 8 |
| same key replayed (sequential and concurrent) | 200 `replayed:true`, no second movement | `TransferContractTest` 5, 6, 26, 27; `DeadlockAndRetryTest` 8 |
| missing body, `{}`, malformed JSON, wrong content type | 400 `invalid_request` (or 415/400 for a wrong content type) with the standard shape | `TransferContractTest` 13; `ApiErrorShapeTest` 2, 3 |
| same source and target | 400 | `TransferContractTest` 14; `SchemaConstraintsTest` 3 |
| amount 0, negative, above 100000000, missing, non-integral | 400 `invalid_request` | `TransferContractTest` 15, 16, 18, 19; `SchemaConstraintsTest` 2 |
| account id with bad characters or length | 400 | `TransferContractTest` 20, 40; `SchemaConstraintsTest` 9 |
| unknown source or target account | 404 `unknown_account`, nothing written | `TransferContractTest` 21, 22, 40 |
| insufficient funds (one minor unit too much, whole maximum amount) | 422 `insufficient_funds`, nothing written | `TransferContractTest` 17, 23, 24; `DeadlockAndRetryTest` 10 |
| negative balance written directly | CHECK violation | `SchemaConstraintsTest` 1 |
| injected failure after debit, credit or ledger | 500 `injected_failure`, everything rolled back, key reusable | `TransferContractTest` 28, 29, 30; `DeadlockAndRetryTest` 9 |
| strategy the adapter lacks | 400 `unsupported_option` | `TransferContractTest` 34; `LabEndpointsTest` 5 |
| unknown strategy, isolation, lock order, `failAt`; `gapMs` outside 0..2000 | 400 `invalid_request` | `LabEndpointsTest` 2, 3 |
| lab endpoints with lab mode off | 404 `not_found` | `SecureDefaultsTest` 1 |
| lab options sent to `POST /transfers` | 400 or a plain correct 201, never unsafe, never a gap | `SecureDefaultsTest` 2 |
| flawed default strategy or REQUEST lock order without lab mode; invalid persistence | startup refusal | `SecureDefaultsTest` 3, 4, 6 |
| deadlock victim with `max-attempts=1` | 503 `try_again` + `Retry-After: 1`, nothing moved | `RetryExhaustionTest` 1 |
| serialization victim with `max-attempts=1` | 503 `try_again` + `Retry-After: 1` | `RetryExhaustionTest` 2 |
| admin without or with a wrong token | 401; with an empty configured token 503 `admin_disabled` (checked first) | `AdminApiTest` 1, 2; `AdminDisabledApiTest` 1, 2, 3 |
| reset without the exact confirm, accounts or balance out of range | 400, nothing changed | `AdminApiTest` 3, 4 |
| ledger `limit` 0, 201, -1, `abc` | 400 | `TransferContractTest` 41 |
| UPDATE or DELETE of ledger or transfers | P0001 from the trigger | `SchemaConstraintsTest` 11, 12; `ReconciliationTest` 5 |
| tampered balance, silent move, one-sided transfer | reconciliation reports it | `ReconciliationTest` 3, 4, 6 |
| unknown path, wrong method | standard error shape, no stack trace | `ApiErrorShapeTest` 4, 5; `SecureDefaultsTest` 8 |
| error bodies must not leak SQL, driver, exception names | substring check | `SecureDefaultsTest` 8 |
| sensitive actuator endpoints | 404 | `SecureDefaultsTest` 9 |
| bad probe or plan-lab parameters | 400 `invalid_request` | `UnsafeAndIsolationTest` 13; `LabEndpointsTest` 9 |
| plan-lab tables missing | 404 `plan_lab_not_seeded` | `LabEndpointsTest` 7 |
| `transactional:false` on JDBC | 400 `unsupported_option` | `LabEndpointsTest` 5 |

Not covered by any automated negative test: oversized JSON bodies (17 section 8 item 20, P-07), admin token guessing at volume (item 21, P-08), a forced 57014 mapping through the HTTP handler (P-04), a lock timeout 55P03 mapped through the whole stack (P-09), a request-timeout over `X-Deadline`-style headers (there is no deadline header in Week 03).

## 9. Concurrency coverage and its honest limits

Covered with real PostgreSQL row locks and real transactions:

| Risk | Test | Strength |
|---|---|---|
| 60 opposite-direction transfers on two rows | `TransferContractTest` 25 (jdbc and jpa) | simultaneous release through a latch; the interleaving inside PostgreSQL is not forced; asserts invariants, not outcomes |
| ten threads, one key | `TransferContractTest` 26 | simultaneous; exercises the unique-violation-then-replay path only when the timing lines up |
| eight threads, one key, exactly enough funds | `TransferContractTest` 27 | the INV-ONCE-before-funds-check ordering, only when the race happens |
| 40 pessimistic, 20 optimistic, 60 conditional-update transfers | `TransferContractTest` 35, 36, 37 | invariants under contention; not a throughput claim |
| lost update of the flawed baseline | `UnsafeAndIsolationTest` 1 to 3 | forced by the 500 ms gap: deterministic within the F-02 margin |
| the same pair at REPEATABLE READ and SERIALIZABLE | `UnsafeAndIsolationTest` 5, 6 | forced by the gap; 40001 then retry |
| non-repeatable read and write skew | `UnsafeAndIsolationTest` 7 to 12 | forced by latches inside the probe |
| deadlock with request lock order | `DeadlockAndRetryTest` 1 to 3 | forced by the gap; the victim is chosen by PostgreSQL |
| no deadlock with id order | `DeadlockAndRetryTest` 4, 5 | the cycle cannot form; absence of a deadlock on one run is weak evidence, the proof is the lock-order argument |
| retry exhaustion | `RetryExhaustionTest` 1, 2 | forced by `max-attempts=1` |
| optimistic conflict | `DeadlockAndRetryTest` 6 | 201 or 503 only; the exact `versionConflicts` count is not asserted |

Honest limits:

1. The race tests prove invariants, not absence of races: a subtle mutation could pass by luck. The proof is the single conditional UPDATE, the schema constraints and repeated scenario runs.
2. Hot-account throughput is untested (P-03); the bound of at most 1 / lock-hold-time transfers per second on one account is argued in [11-PERFORMANCE.md](11-PERFORMANCE.md) and measured only by S03-07.
3. The 57014 statement-timeout mapping is unit-tested at the classifier only (`SqlStatesTest` 19, 20); no test forces a statement over `statement_timeout` through the handler (P-04; 17 section 8 item 54). The 55P03 lock-timeout path is likewise unit-tested at the classifier only (P-09).
4. No test exhausts and recovers the pool in a JUnit run (the production-like pool is exercised by S03-10 only; P-15).
5. Mongo is entirely UNVERIFIED: the hot ledger id counter (17 section 8 item 51), the WriteConflict-as-transient mapping (item 52) and the non-transactional replay (item 53) have one test between them (4.3 row 1).
6. Lock waits are never asserted from PostgreSQL's side (`pg_locks`, `log_lock_waits`): the tests see only effects. Evidence of waiting is collected by the scenarios.
7. No test runs the application as a separate process, so `start.sh` flags (`--pool`, `--max-attempts`, `--persistence`) are covered only by scenarios and by the C-checks (17 section 8 item 72 is one result of that gap).
8. The tests run with the production pool and timeout values on purpose; a smaller or larger pool is not exercised by JUnit (scenarios S03-03 and S03-10 do).

## 10. Scripted assertions as automated tests

The twelve scenarios (`scenarios/S03-NN.sh`) contain assertions counted by reading: S03-01 25, S03-02 11, S03-03 16, S03-04 15, S03-05 25, S03-06 17 fixed plus 2 (part A) and 9 (part C) conditional, S03-07 20, S03-08 10, S03-09 8 fixed plus 1 soft check, S03-10 17, S03-11 45 (2 x 22 + 1),
S03-12 22 (UNVERIFIED; printed SKIPPED with `assertions=0` when Mongo is not running). A run ends with `scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M`. S03-04 drives 30 transfers at `--concurrency 10` (the pool size, so a refusal can only be a business refusal; 17 section 8 item 71). They complement the JUnit tests: they cross a process boundary (shell, curl, a separate JVM, the real Compose database),
run under load, include the self-restarting configuration comparisons, and use a different schema (`pocketbank`, not `pocketbank_test`); they are slower and less precise. Mapping of requirements to both layers is in [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md); each scenario is described in [09-SCENARIOS.md](09-SCENARIOS.md).

## 11. Complementary non-automated checks

- `bash scripts/db.sh invariants`: INV-TOTAL, INV-NONNEG, INV-LEDGER, INV-PAIRED computed in SQL as `*_ok=true|false` after any experiment (the scenarios assert on it).
- `bash scripts/db.sh plan` and the plan-lab endpoint: `EXPLAIN (ANALYZE, BUFFERS)` of the indexed and unindexed statements (plan shape is UNVERIFIED; the JUnit test asserts only equal row counts).
- `bash scripts/db.sh activity` and `bash scripts/db.sh locks`: sessions, wait events and blocking pids during a scenario (17 section 8 item 76 explains the two `waiting_sessions` definitions).
- `GET /audit/reconciliation` after any manual experiment.
- The C-12 manual drill in [17-VERIFICATION.md](17-VERIFICATION.md) for the 57014 and 55P03 mappings until P-04 and P-09 exist.
- Reading `docs/06b-SOURCE-LISTING-TEST.md` against the files after any edit (the listing is generated by a tool).

## 12. Pending tests (P-01 to P-16)

None of these exists. Each is specified so that it can be added without redesign (they reuse `AbstractPocketBankTest`, `Concurrent`, `Waits`, `HttpSupport` and the `// Proves:` convention).

| ID | Gap | Sketch | Reason it matters | Item |
|---|---|---|---|---|
| P-01 | `TransferToolsTest`: the load tools have no unit test | unit tests for `TransferClient` and `LoadGenerator`: option parsing and ranges, the loopback guard, `{n}` key substitution, the measured-window accounting, the `percentiles_optimistic` flag, the 1..200 user cap, censored-sample counting, regex extraction of `replayed` and `error`. Needs a small HTTP-free helper first (the tools expose none) | the tools produce every number in [11-PERFORMANCE.md](11-PERFORMANCE.md) and every scenario assertion on client output | 56, 64 |
| P-02 | Mongo contract on a real replica set (execution, not authoring) | run `bash scripts/test.sh --mongo`; expect 247 executions; record how Surefire counts the skipped class when run without `--mongo`; then add an own-context test that forces contention on the ledger id counter and asserts 503 `try_again` stays bounded and the audit stays ok | the whole variant is UNVERIFIED; the hot-spot claim is argued, not measured | 16, 51, 52, 53 |
| P-03 | hot-account throughput regression | own context; N threads (for example 20) each running a closed loop of transfers on ONE account pair for a fixed number of requests; assert correctness invariants and, as a recorded number only (no pass threshold), committed per second; compare `CONDITIONAL_UPDATE`, `PESSIMISTIC` and `OPTIMISTIC` retry counters | the 1 / lock-hold ceiling and the optimistic retry storm are only measured by S03-07 | none (see item 67 for a related lock-holding refusal) |
| P-04 | 57014 mapped to 504 `deadline_exceeded` with a forced slow statement | own context with lab on and `spring.datasource.hikari.connection-init-sql=SET statement_timeout = 200`; hold a row lock from a second connection (`SELECT ... FOR UPDATE`) and send a transfer on that row; assert 504 `deadline_exceeded` through `ApiExceptionHandler`, no money moved, and that the statement timeout (not `lock_timeout`) fired by ordering the two limits | the mapping is unit-tested only at the classifier; the transaction-timeout versus `statement_timeout` precedence is UNVERIFIED (check C-20) | 54 |
| P-05 | statement counts: JDBC versus JPA | with Hibernate statistics or the PostgreSQL log (`log_statement=all` in a throw-away container, not committed) count statements per transfer for each adapter; assert JDBC <= JPA only as a recorded finding | the comparison in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) claims JPA costs more round trips; `pg_stat_statements` is NOT available, so the log is the source | 54, 68 |
| P-06 | `--max-attempts` range alignment | a shell-level check, or a Java test of `EngineConfig` validation, that 21..50 is refused consistently by `start.sh` and the application (today `start.sh` accepts 1..50 and the application refuses above 20) | the script and the code disagree | 72 |
| P-07 | JSON body size | `POST` a multi-megabyte body to `/transfers`; expect 413 or 400 and bounded memory once a cap exists | currently expected to be accepted (only form posts are capped) | 20 |
| P-08 | admin rate limit | send many wrong tokens within a second; expect 401 each time today (no limit), then 429 once a limit exists | token guessing is unthrottled | 21 |
| P-09 | lock timeout 55P03 through the whole stack | own context with `connection-init-sql` `SET lock_timeout = 200`; hold a row lock from a second connection; assert the request is retried (`lockTimeouts` counter increments) and, when attempts are exhausted, answers 503 `try_again` (not `db_busy`) | pins the mapping that the brief text first got wrong | 50 |
| P-10 | connection count of the whole suite | after the suite, query `pg_stat_activity` for `pocketbank_app` sessions in `pocketbank_test`; assert at most 40 plus a margin | the arithmetic in section 2 is an estimate | none |
| P-11 | real-socket loopback bind | read the connector's local address, or connect through a non-loopback interface address and expect refusal | `SecureDefaultsTest` 7 checks a property only | 62 |
| P-12 | lab abuse bound | with lab on, fire N concurrent `gapMs=2000` requests and assert `db_busy` for the excess and prompt recovery after they finish | one unauthenticated lab request can hold locks and a connection for 2 s | 74 |
| P-13 | reconciliation during writes | run `GET /audit/reconciliation` repeatedly while transfers run; assert `ok` on every response (a single read-only REPEATABLE READ snapshot) | `ReconciliationTest` 8 is sequential only | none |
| P-14 | Mongo replay after a non-transactional partial failure | repeat the failed `transactional:false` request with the same key; PREDICTED 503 `try_again` | the documented consequence has no test | 53 |
| P-15 | pool saturation and recovery in JUnit | own context with pool 2 and lab on; hold both connections with `gapMs` requests, assert the next request is 503 `db_busy` within about 1 s, then assert full recovery after the holders finish | S03-10 does it only through scripts | 74 |
| P-16 | schema owner and superuser bypass | document-only: no test can show that a superuser or schema owner can drop the trigger or TRUNCATE; a role-privilege test (`has_table_privilege` for `TRUNCATE` on `ledger_entries` for `pocketbank_app`) can show that the application role lacks the privilege | the trigger is a guard, not an audit-grade control | 11 |

Not applicable in Week 03 (reasons): browser UI tests (no UI; the Angular front end belongs to later weeks), consumer contract tests (single service), Testcontainers (ADR-013: the Compose database is shared by tests, scenarios and `psql`), mutation-testing tools (not installed here), H2 (ADR-002), a mutable clock (nothing expires).

## 13. Verification commands (for check C-15)

```bash
# working directory: week-03
grep -rhoE '@Test\b' src/test/java | wc -l
# PREDICTED: 161 (comments that mention the annotation can raise it; count by reading if the number differs)
for f in $(grep -rlE '@Test\b' src/test/java); do printf '%s %s\n' "$(grep -cE '^\s*@Test\b' "$f")" "$f"; done | sort -k2
# PREDICTED per file (the pattern prints one line per file that declares tests):
#   12 AdminApiTest, 4 AdminDisabledApiTest, 9 ApiErrorShapeTest, 10 DeadlockAndRetryTest, 9 LabEndpointsTest, 1 MongoTransferContractTest,
#   8 ReconciliationTest, 3 RetryExhaustionTest, 16 SchemaConstraintsTest, 9 SecureDefaultsTest, 43 TransferContractTest, 13 UnsafeAndIsolationTest,
#   14 engine/jdbc/SqlStatesTest, 10 service/RetryPolicyTest   (Jdbc and Jpa contract classes declare none and do not appear)
bash scripts/test.sh
# PREDICTED: Tests run: 203 executed, Failures: 0, Errors: 0 ... BUILD SUCCESS ... maven_exit_status=0; MongoTransferContractTest reported as skipped
# (Surefire's counting of the skipped class is UNVERIFIED: read the Skipped figure, see section 2)
bash scripts/test.sh --mongo
# UNVERIFIED (checks C-13, C-14 first): PREDICTED 247 executed, MongoTransferContractTest 44 executed (43 inherited + 1), Skipped: 0
```

Per-class counts in the Surefire output are PREDICTED as in the blank template below (Maven prints classes in an order that is not guaranteed). The Surefire reports are written under `target/surefire-reports/` by Maven; `test.sh` also saves the console output under `.run/results/` (it contains no secret: passwords are only in the environment).

## 14. Results template (blank)

| Field | Value |
|---|---|
| Date | |
| Machine, JDK, Maven, Docker Desktop | |
| PostgreSQL server version | |
| MongoDB server version (UNVERIFIED variant) | |
| `bash scripts/test.sh` exit status | |
| `bash scripts/test.sh --mongo` exit status | |
| Surefire total line (without Mongo) | |
| Surefire total line (with Mongo) | |
| Wall-clock time | |

| Class | Predicted executions | Run | Failures | Errors | Skipped |
|---|---|---|---|---|---|
| SchemaConstraintsTest | 16 | | | | |
| JdbcTransferContractTest | 43 | | | | |
| JpaTransferContractTest | 43 | | | | |
| MongoTransferContractTest | 0 without Mongo (44 skipped, UNVERIFIED count); 44 with Mongo | | | | |
| UnsafeAndIsolationTest | 13 | | | | |
| DeadlockAndRetryTest | 10 | | | | |
| RetryExhaustionTest | 3 | | | | |
| ReconciliationTest | 8 | | | | |
| AdminApiTest | 12 | | | | |
| AdminDisabledApiTest | 4 | | | | |
| SecureDefaultsTest | 9 | | | | |
| LabEndpointsTest | 9 | | | | |
| ApiErrorShapeTest | 9 | | | | |
| RetryPolicyTest | 10 | | | | |
| SqlStatesTest | 14 | | | | |
| Total | 203 without Mongo, 247 with Mongo | | | | |

Failure log (copy the first failing assertion message, never a password or a token):

| Test | Message | Suspected cause (F-nn, item, or new) | Fix or item |
|---|---|---|---|
| | | | |

## 15. Mutation thinking: which test notices which defect

A thought experiment (not executed): if the code or schema were changed in the way shown, which test is predicted to fail first? "none" marks a gap.

| Mutation | First test to notice | Gap |
|---|---|---|
| remove `balance_minor >= :amount` from the conditional update (CONDITIONAL_UPDATE) | `TransferContractTest` 23 (the CHECK turns the refusal into a database error instead of 422) and 24 | none |
| replace the conditional update by read-then-write | `UnsafeAndIsolationTest` 4 only if the interleaving occurs; `TransferContractTest` 25, 37 only on a lucky interleaving | the contract race tests do not force the interleaving; `UnsafeAndIsolationTest` 4 uses the gap, so it would catch it for the lab path only if the mutated code honours `gapMs` |
| lock the two rows in request order by default instead of id order | `TransferContractTest` 25 (a deadlock shows only with a gap, so probably none); `DeadlockAndRetryTest` 4, 5 (no gap in the default path, they use the lab path with lock order ID explicitly, so they test the option, not the default) | the default lock order is only protected by `SecureDefaultsTest` 4 (refuses REQUEST as a default without lab mode) |
| drop the UNIQUE on `idempotency_key` | `SchemaConstraintsTest` 6; `TransferContractTest` 26 | none |
| let a replay run the funds check first | `TransferContractTest` 27 | none |
| remove the unique-violation-then-replay handling | `TransferContractTest` 26, 27 only when the timing lines up | timing dependent |
| drop the append-only trigger | `SchemaConstraintsTest` 11, 12; `ReconciliationTest` 5 | none |
| drop `unique (transfer_id, direction)` | `SchemaConstraintsTest` 7 | none |
| write only one ledger entry per transfer | `TransferContractTest` 2, 43 and `ReconciliationTest` 6 | none |
| post the ledger line to the wrong account, or write a wrong `balance_after_minor` | `TransferContractTest` 2 (it reads the ledger of each account with the expected `balanceAfterMinor`); the reconciliation endpoint itself would NOT notice (17 section 8 item 69) | the audit has a blind spot; only the direct contract assertion covers it |
| credit before debit but not atomically (no transaction) | `TransferContractTest` 28 to 30 | none |
| catch and swallow the injected failure after the debit | `TransferContractTest` 28 | none |
| retry a business error (`insufficient_funds`) | `DeadlockAndRetryTest` 10 | none |
| retry an injected failure | `DeadlockAndRetryTest` 9 | none |
| change the backoff cap or doubling | `RetryPolicyTest` 2, 3, 6, 7 | none |
| classify 40001 as non-retryable | `SqlStatesTest` 11; `UnsafeAndIsolationTest` 5, 6; `RetryExhaustionTest` 2 | none |
| map exhausted retries to 500 instead of 503 `try_again` | `RetryExhaustionTest` 1, 2 | none |
| drop `Retry-After` on `try_again` | `RetryExhaustionTest` 1, 2 | none |
| map 57014 to 500 again | none | P-04 |
| map 55P03 to `db_busy` first | none | P-09 |
| let the unsafe strategy start without lab mode | `SecureDefaultsTest` 3 | none |
| honour `gapMs` or `failAt` on `POST /transfers` | `SecureDefaultsTest` 2 | none |
| make admin accept an empty token | `AdminDisabledApiTest` 1, 2 | none |
| echo the token in a response | `AdminApiTest` 2; `AdminDisabledApiTest` 2 | none |
| expose another actuator endpoint | `SecureDefaultsTest` 9 | none |
| put SQL or a class name in an error body | `SecureDefaultsTest` 8 | none |
| bind to `0.0.0.0` in code (not in the property) | none | P-11 |
| raise `maximum-pool-size` or the connection timeout default | none (tests run with the production values but assert no pool figure) | scenarios S03-03 and S03-10 |
| let reconciliation read without a snapshot | none | P-13 |
| `start.sh` accepts a range the application refuses | none | P-06 |
| the Mongo ledger id counter changes to a per-account sequence | none (the contract passes either way) | P-02 |

## 16. Limitations (summary)

- Never compiled or run: every API call is UNVERIFIED against Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 / JUnit 6 (17 section 8 items 22 and 57, checks C-01 and C-15).
- The tests share one PostgreSQL schema and must run sequentially; they cannot run next to a scenario (section 7, F-08).
- The overlaps that matter are forced by a 500 ms server-side gap, which is a margin and not a guarantee (F-02); the contract race tests are not forced and assert invariants only.
- The 40 to 60 thread tests accept 503 `db_busy`, so they can pass on a loaded machine with few commits (F-01, 17 section 8 item 49).
- The Mongo variant has one skipped class, one own test, and no verified result; its numbers must never be reported as measured until C-13, C-14 and C-15 with `--mongo` are executed.
- Sixteen pending tests are listed in section 12; items 20, 21, 50, 54, 56 and 72 of 17 section 8 are only partly covered until they exist.
- The generation machine had no database: all SQL behaviour (row-lock waiting, the READ COMMITTED re-evaluation of a conditional update, 40001 versus 23505 for a duplicate-key race under SERIALIZABLE, deadlock victim choice, error codes) is argued from PostgreSQL documentation knowledge and is UNVERIFIED until C-12, C-14 and C-15 are run.
