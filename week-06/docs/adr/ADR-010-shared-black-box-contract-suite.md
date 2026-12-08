# ADR-010: One shared black-box contract suite, written once and run against every variant

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. `ContractSuite` declares 48 tests (counted by reading the file); each of the four `VariantContractTest` classes runs them once, so the PREDICTED number of executions is 4 x 48 = 192 (ESTIMATE; fewer for layered when no database is available, see below). None has run. `build-helper-maven-plugin` adding the shared sources is UNVERIFIED (check C-03); the suite passing on every variant is check C-05. Limits: 17 section 8 items 6, 8, 15, 18 and 20 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-011](ADR-011-fault-point-seam-for-failure-injection.md), [ADR-012](ADR-012-idempotency-fingerprint-and-replay.md), [ADR-013](ADR-013-error-mapping-parity-and-strict-json.md), [ADR-014](ADR-014-lab-endpoints-loopback-and-db-secret-handling.md).

## Context

### Business context

The lesson of the week is a comparison of four architectures built from the SAME use case. A comparison is only fair if the four applications really are the same from outside: same statuses, same error codes, same field order, same idempotency behaviour, same rollback. A contract written in prose (the table in the generation brief) drifts the first time a fourth author reads it differently from the first. An executable contract does not drift silently: a variant that deviates fails a named test.

### Functional requirements

- One definition of the HTTP contract (brief section 3) that every variant must pass: reads, transfers, idempotency, validation, business failures, HTTP-level behaviour, audit, rollback at both failure points, lab endpoints, concurrency.
- The suite must be black-box: it talks to a running server over HTTP only. It must not import a class of the code under test, so it cannot accidentally depend on an architecture.
- It must run against a layered variant that needs PostgreSQL and against three variants that can run on memory.

### Non-functional requirements

- Failures compare STATUS and the `error` code only; message texts are variant-specific on purpose (17 section 8 item 6). The shape of every error body (exactly `status`, `error`, `message`, in that order) and the field ORDER of every success body are asserted on the raw text, because the contract fixes them.
- Deterministic: every test starts from the fixture (`ACC-A` and `ACC-B` at 100000 minor units, no transfers), so tests do not depend on order.
- No secret in the suite: it needs no database password (the variant under test gets it from the environment, ADR-014).

### Constraints

- Four independent Maven builds, no parent, no aggregation (ADR-001). The suite can therefore not be a module that the variants depend on; it is a shared SOURCE folder.
- JDK only for the client (`java.net.http`); Jackson 3 (`tools.jackson.databind`) for reading bodies, from the classpath each variant already has.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. One source folder `contract/src/test/java/com/senior/pocketbank/contract/` added as an extra TEST source root to each variant by `build-helper-maven-plugin`; each variant has a thin `VariantContractTest extends ContractSuite` (chosen) | Yes | One copy of the truth, compiled four times. Keeps the builds independent. Introduces a coupling point (the shared folder, 17 section 8 item 8) and an unverified plugin (C-03). |
| B. Copy the suite into each variant | Yes | No shared folder, but four copies that drift: exactly the problem the suite is meant to remove. |
| C. A fifth Maven module (`contract`) published as a test-jar and depended on | Yes | Clean by Maven's rules, but needs aggregation or an install step, which contradicts four independent builds (ADR-001). |
| D. A black-box tool outside the JVM (Postman/Newman collection, REST Assured in a separate project, curl scripts only) | Yes | Language-neutral. Curl scripts exist anyway (scenarios S06-03 and S06-04 re-check parity on running JVMs) but have no per-test reporting and no JUnit integration; they complement the suite, they do not replace it. |
| E. Consumer-driven contract testing (Pact, Spring Cloud Contract) | Yes | Models a consumer and a provider with a broker. Here there is no consumer and four providers of one contract; the tool's strength is not used. |
| F. `MockMvc` or `WebTestClient` slice tests per variant | Yes | Faster, but they bind to the web framework of each variant and skip the real server (media-type, strict JSON, header handling, the JDK HTTP stack); and each variant would write its own assertions. |

Selection criteria, in order: (1) one definition for all variants, (2) black-box over real HTTP, (3) independent builds, (4) no secret, (5) reports per test.

## Decision

Option A.

- [ContractSuite](../../contract/src/test/java/com/senior/pocketbank/contract/ContractSuite.java) is an abstract class with two abstract methods, `baseUrl()` and `expectedVariant()`, and 48 `@Test` methods. `@BeforeEach resetToFixture()` calls `POST /lab/reset` and `POST /lab/failure?at=NONE` (lab mode must therefore be on); `@AfterEach disarmFailure()` disarms the failure point. Both lifecycle methods are `protected` (review fix, 17 section 8 item 24).
- [ContractClient](../../contract/src/test/java/com/senior/pocketbank/contract/ContractClient.java) is a minimal blocking client over `java.net.http` (HTTP/1.1, 5 s connect timeout, 30 s per request, thread safe because the parallel test shares it). [Json](../../contract/src/test/java/com/senior/pocketbank/contract/Json.java) wraps the tree reading.
- Each variant has `variants/<name>/src/test/java/com/senior/pocketbank/VariantContractTest.java`: `@SpringBootTest(webEnvironment = RANDOM_PORT, properties = {"pocketbank.persistence=memory", "pocketbank.lab.enabled=true"})` and a `@LocalServerPort`. Clean, hexagonal and onion use `memory`; layered uses `jdbc` and carries `@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")`, so without the variable the class is skipped (the brief spoke of an `Assumptions` check; the file uses the annotation, and the file is what counts).
- Surefire runs with `forkCount` 1 and `reuseForks` true (the poms), the tests share one server per variant, so they must not run in parallel.

### What the 48 tests cover

| Group | Tests | Declared names (examples) |
|---|---|---|
| Reads | 6 | `initialFixtureHasTwoAccountsInIdOrder`, `invalidAccountIdAnswers400`, `ledgerHoldsDebitAndCreditWithBalanceAfterOldestFirst` |
| Transfers | 5 | `standardTransferCreatesWithExactBodyAndMovesMoney`, `transferIdsFollowTheSequenceAndCreatedAtIsUtcSeconds`, `illFormedTransferIdAnswers404` |
| Idempotency | 7 | `replayAnswers200WithTheStoredBodyAndMovesNoMoney`, `replayIsDecidedByTheRequestNotByItsText`, `replayWinsOverInsufficientFundsOfTheLaterState`, `keyReusedWithAnotherRequestAnswers422` |
| Request validation | 12 | `malformedJsonAnswers400InvalidRequest`, `duplicatePropertyAnswers400InvalidRequest`, `wrongTypedValuesAnswer400InvalidRequest`, `malformedBodyIsJudgedBeforeTheIdempotencyKey`, `amountBoundariesAreInclusive`, `checksRunInTheDocumentedOrder` |
| Business failures | 4 | `unknownFromAccountAnswers404`, `insufficientFundsAnswers422AndLeavesEverythingUntouched`, `transferOfExactlyTheBalanceSucceeds` |
| HTTP level and error shape | 5 | `everyErrorBodyHasExactlyStatusErrorMessageInOrder`, `nonJsonMediaTypeAnswers415`, `wrongMethodAnswers405MethodNotAllowed`, `healthAnswersUp` |
| Audit | 2 | `initialAuditSummaryIsBalancedAndEmpty`, `auditSummaryStaysBalancedAfterSeveralTransfers` |
| Rollback (lab) | 4 | `failureAfterDebitRollsEverythingBack`, `failureAfterCreditRollsEverythingBack`, `armedFailureDoesNotMaskValidationErrors`, `failureEndpointRejectsAnUnknownValue` |
| Lab endpoints | 2 | `labInfoDescribesTheVariantAndFollowsTheFailureSetting`, `labResetRestoresFixtureAndRestartsTheSequence` |
| Concurrency | 1 | `twentyParallelOppositeTransfersKeepTheTotalAndBalance` (`@Timeout(90)`, 10 A to B and 10 B to A of 1000, all 201, balances back at 100000, audit balanced with 20 transfers) |

`labInfoDescribesTheVariantAndFollowsTheFailureSetting` also compares the `transactionPlacement` text with the exact text of the variant (layered "declarative @Transactional on the service layer", clean "use case calls the TransactionBoundary port (owned by the use-case ring)", hexagonal "decorator on the input port, applied in the composition root", onion "application service uses the UnitOfWork interface owned by the domain ring"): the placement text is part of the contract (ADR-007).

### Worked examples

1. A deviation is caught. A variant author maps `same_account` to 400 instead of 422. `sameAccountAnswers422`, `checksRunInTheDocumentedOrder` and `everyErrorBodyHasExactlyStatusErrorMessageInOrder` fail on that variant only, and the assertion message names the context (for example "ACC-A to ACC-A: HTTP status") and the body.
2. A rollback regression. A change in the jdbc adapter commits the debit before the injected failure. `failureAfterDebitRollsEverythingBack` arms `AFTER_DEBIT`, expects 500 `transfer_failed`, then checks both balances, both ledgers, the absence of `TRF-000001` and `TRF-000002`, a balanced audit, and that the SAME key succeeds after the failure point is set to `NONE`.
3. Same request, different text. `replayIsDecidedByTheRequestNotByItsText` resends the request with the fields reordered and extra whitespace under the same key and expects 200, the replay header and the identical stored body (ADR-012).

## Rejected alternatives and reasons

- B (copies): drift; C (test-jar module): contradicts independent builds; D (external tool only): no JUnit reporting; kept as the scenario layer; E (Pact): wrong shape for one contract and four providers; F (`MockMvc`): framework-bound and skips the real HTTP stack.

## Consequences

### Positive

- One executable definition of the HTTP contract; a fifth variant would be added by writing a 20-line `VariantContractTest`.
- The suite is itself a black-box test of the architectural claim "a persistence adapter swap changes nothing outside" (the three swappable variants pass the same suite on `memory`; the scenario S06-06 repeats it on `jdbc`).
- Failures name the check and the body; field order and error-body shape are asserted, not assumed.

### Negative

- The shared folder is a coupling point (17 section 8 item 8): a change to the suite changes four builds, and each variant's test classpath must provide Jupiter, Jackson 3 and the JDK HTTP client. The suite is "no Spring" but not "no dependency".
- Passing means "matches the contract", not "is identical": things the contract does not test differ (17 section 8 item 20: a `Location` header on 201 in layered, other framework 4xx statuses in hexagonal, the replay-before-injection order when a failure is armed).
- The suite never asserts the id of the next transfer after a rollback (17 section 8 item 18): jdbc sequences have gaps, memory restores its sequence, and the suite stays silent on purpose.
- Layered can only be tested with PostgreSQL (17 section 8 items 3 and 23); when `PB_DB_PASSWORD` is set but no database answers on 127.0.0.1:20605 the class fails at context start instead of skipping (17 section 8 item 15), and the skipped counts reported by `test.sh` and S06-12 are not predictable.
- The request-validation table exists twice, in `ContractSuite` and in scenario S06-04 (curl): two copies that can drift apart.
- The suite needs lab mode (`/lab/reset` before every test): a variant without lab endpoints cannot run it.

## Risks and failure modes

- The plugin does not add the folder (C-03): the variant compiles without `VariantContractTest` resolving its superclass, a compile error that is loud, not silent.
- A flaky concurrency test: 20 threads and 90 s limit on a laptop; a deadlock would show as a timeout. ADR-008 explains the lock order that is meant to prevent it.
- The test order dependence is removed by the reset; a failure left armed by a crashed test is disarmed by `@AfterEach` (and by the next `@BeforeEach`).
- A variant that answers the right status with a wrong body shape is caught only for the shapes the suite asserts (the three error fields, the success field lists, raw order).

## Operational burden

Four extra test executions of 48 tests per full run, each starting one Spring context on a random port; no new service. Runtime is not measured (ESTIMATE: tens of seconds per variant, UNVERIFIED; the concurrency test dominates).

## Reversibility

HIGH. The suite uses only HTTP; it can be moved to its own project, to a test-jar, or replaced by a generated suite (OpenAPI) without touching production code. The coupling to remove first is the build-helper source root.

## Evidence and verification

- Tests (PREDICTED to pass, not run): the 48 methods of `ContractSuite` through `VariantContractTest` in layered (`jdbc`), clean, hexagonal and onion (`memory`).
- Scenarios: S06-03 (idempotency parity across running variants), S06-04 (validation and error parity), S06-02 (rollback on all four), S06-06 (swap), S06-07 (concurrency over jdbc) repeat parts of the contract on running jars.
- Checks: C-03 (shared sources compile into each variant), C-05 (suite passes on every variant), C-09 (error-body parity), C-19 (recounted test counts and skipped counts).

## Migration trigger

Reconsider if: the contract grows past what a hand-written suite can hold (generate it from an OpenAPI description); a real consumer appears (add consumer-driven contracts); the build-helper coupling causes one broken build per month (publish the suite as a test-jar behind an aggregator, giving up independence); a variant must run without lab mode (split the suite into a read-only part and a lab part).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../17-VERIFICATION.md](../17-VERIFICATION.md)
- Source: [ContractSuite](../../contract/src/test/java/com/senior/pocketbank/contract/ContractSuite.java), [layered VariantContractTest](../../variants/layered/src/test/java/com/senior/pocketbank/VariantContractTest.java), [clean VariantContractTest](../../variants/clean/src/test/java/com/senior/pocketbank/VariantContractTest.java), [scenario S06-04](../../scenarios/S06-04.sh)
- Known limitations: [17 section 8 item 6](../17-VERIFICATION.md), [item 8](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md)
