# ADR-011: A framework-free fault point seam, owned by the ring that calls it, for failure injection

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. The tests named below are PREDICTED to pass, not run. Rollback on both injection points over memory and over a real PostgreSQL transaction is check C-07 (UNVERIFIED). Limits: 17 section 8 items 2, 18 and 20 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-006](ADR-006-onion-variant.md), [ADR-007](ADR-007-transaction-placement-per-variant.md), [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-010](ADR-010-shared-black-box-contract-suite.md), [ADR-013](ADR-013-error-mapping-parity-and-strict-json.md), [ADR-014](ADR-014-lab-endpoints-loopback-and-db-secret-handling.md).

## Context

### Business context

The business story of the lab ends with a promise: a failure in the middle of a transfer leaves both balances unchanged. A promise that was never exercised is a hope. The four variants place the transaction in four different ways (ADR-007), so the same fault must be injectable in all four, deterministically, from the outside (a running jar, scenario S06-02 and S06-05) and from the inside (plain unit tests with fakes), at exactly two points: after the debit side was applied and before the credit side (`AFTER_DEBIT`), and after both sides and both ledger entries were applied but before the transaction commits (`AFTER_CREDIT`).

### Functional requirements

- `POST /lab/failure?at=NONE|AFTER_DEBIT|AFTER_CREDIT` arms one point; while armed EVERY transfer that passes validation reaches it, throws, rolls back fully and answers 500 `transfer_failed` (brief section 3).
- The injected exception must be an ordinary unexpected exception for the web layer: no special branch that makes the failure cleaner than a real one.
- The seam must exist in the code that moves the money, so it must not drag Spring, JDBC or HTTP into an inner ring: ArchUnit forbids that (ADR-009).
- Without lab mode nothing can arm the seam.

### Non-functional requirements

- No mocking library (brief section 1). Fakes are hand written.
- Thread safe: transfer threads read, the lab controller writes.
- The same injection must work over the memory snapshot rollback and over a real JDBC transaction.

### Constraints

- The comparison depends on identical external behaviour, so the seam's semantics (point names, "throws every time while armed", validation errors are not masked) are part of the shared contract and tested by it (ADR-010).
- Layered has no inner ring free of Spring; the seam there is only as framework-free as the interface itself.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. A tiny interface `reach(FailurePoint)` called by the transfer code at the two points, owned by the ring that calls it, implemented by a lab bean in an outer ring (chosen) | Yes | Deterministic, same in all four variants, testable with a recording or throwing fake, respects the dependency rule. Puts two lines of test machinery into production code. |
| B. An aspect or proxy that throws after a method (Spring AOP, `@Around`) | Partly | Works only where Spring proxies exist, cannot stop in the MIDDLE of a method (between debit and credit) without splitting the method, and the inner rings of clean, hexagonal and onion are plain classes that are not proxied. |
| C. Fakes inside unit tests only | Yes, necessary but not enough | Proves the use case rolls back against a fake; cannot prove the real PostgreSQL rollback from a running jar (S06-05). The seam is used by both. |
| D. Make the database fail (constraint violation, `pg_terminate_backend`, `pg_sleep` and a timeout) | Partly | Realistic, but PostgreSQL only (memory has no such failure), non-deterministic in timing, and it tests the driver more than the architecture. |
| E. Network fault tooling (a TCP proxy that cuts the connection) | Partly | Faults the wire, not the application step; again impossible for memory. |
| F. Bytecode agent or rule engine (Byteman) | Yes | Powerful, invisible to the code, but one more tool to install, version and explain; against the "generate, do not install" rule. |
| G. A flag in the business code (`if (failAfterDebit) throw`) read from properties | Yes | Simplest, and it makes the business class depend on lab configuration and on a mutable global. |

Selection criteria, in order: (1) the same fault in all four variants and both persistence modes, (2) deterministic at the two points, (3) no framework type in an inner ring, (4) arming only through a lab-gated controller, (5) no new tool.

## Decision

Option A. Each variant has an enum `FailurePoint { NONE, AFTER_DEBIT, AFTER_CREDIT }` and an interface with one method `void reach(FailurePoint point)`. The transfer code calls it twice; the implementation (a lab bean in an outer ring) throws a `RuntimeException` when the armed point equals the point reached and the point is not `NONE`. Everything else about the failure is the ordinary exception path: the transaction mechanism of the variant rolls back, the web layer maps the exception to 500 `transfer_failed` and logs it without a stack in the body (ADR-013).

| Variant | Interface (owner ring) | Enum | Lab implementation (outer ring) | Injected exception | Calls in the transfer code |
|---|---|---|---|---|---|
| layered | `service.FaultPoint` | `service.FailurePoint` | `config.LabFaultPoint` (`@Component`, one `volatile` field) | `model.InjectedFailureException` | `TransferService.transfer`: balance of the source updated, `AFTER_DEBIT`, balance of the target updated, transfer row and two ledger rows inserted, `AFTER_CREDIT` |
| clean | `usecase.FaultPoint` | `usecase.FailurePoint` | `framework.config.LabFaultPoint` (`AtomicReference`) | `framework.config.InjectedFailureException` | `TransferMoneyInteractor.applyOnce`: source saved, `AFTER_DEBIT`, target saved, transfer inserted, two ledger entries appended, `AFTER_CREDIT` |
| hexagonal | `application.port.out.FaultPort` (an OUTPUT port; the brief called it `FaultPoint`) | `application.port.out.FailurePoint` | `adapter.out.fault.LabFaultAdapter` (`AtomicReference`), created in `bootstrap.UseCaseConfig` | `domain.InjectedFailureException` | `TransferMoneyService.transfer`: transfer row saved, source saved, `AFTER_DEBIT`, target saved, two ledger lines, `AFTER_CREDIT` |
| onion | `core.repository.FaultPoint` (a domain-services-ring interface) | `core.repository.FailurePoint` | `infrastructure.config.LabFaultPoint` (also implements the application ring's `FaultSwitch`, which the lab application service uses to arm it) | `infrastructure.config.InjectedFailureException` | `TransferApplicationService.applyOrReplay`: transfer saved, source saved, debit ledger entry, `AFTER_DEBIT`, target saved, credit ledger entry, `AFTER_CREDIT` |

Read the right-hand column honestly: the statement order around the first injection point differs between the variants (the debit ledger entry is written before `AFTER_DEBIT` in onion, the transfer row before it in hexagonal and onion, after the balances in layered and clean). The contract does not look inside, it checks the outcome: nothing persisted, key reusable, balances unchanged. That the observable result is the same although the writes happen in a different order is itself a result of the week (it is only true because the whole use case is inside one transaction).

### Properties of the seam

- `reach(NONE)` never throws. A disarmed seam never throws. The armed point stays armed until changed: every transfer that reaches it fails, so the lab cannot confuse "one unlucky request" with a regression.
- The two failure points are reached only AFTER validation, idempotency lookup, account existence and funds have been checked, so an armed failure never masks a validation error (`armedFailureDoesNotMaskValidationErrors`), and a replay answers before the injection point (17 section 8 item 20).
- The interface is owned by the ring that calls it. For clean that is the use-case ring, for hexagonal it is an output port of the application core, for onion it is the domain-services ring, for layered the service layer. The implementation is always in the outermost ring and the lab controller (present only with `pocketbank.lab.enabled=true`) is the only thing that arms it. Without lab mode the bean still exists (the transfer code needs a collaborator) but nothing can arm it, and every `/lab/**` request answers 404 `not_found` (ADR-014).
- Arming is process wide, not per request, so the concurrency scenario (S06-07) and the concurrency contract test must run with the point at `NONE`.

### Worked examples

1. Hexagonal, plain test, no Spring. `TransferMoneyServicePlainTest.failureAfterDebitPropagatesAfterTheDebitWasApplied` gives the service a fake `FaultPort` that throws at `AFTER_DEBIT` and checks that the debit was already applied when the exception left the service, so the rollback has something to undo. The real rollback is then the executor's job and is checked in `MemoryAdapterTest.aFailureAfterTheDebitRollsBackBalancesTransferLedgerAndKey` (memory) and in the contract suite over HTTP.
2. Layered, real database. `TransferServiceJdbcAdapterTest.aFailureAfterTheCreditRollsEverythingBackIncludingTheTransferRowAndTheLedger` (skipped without `PB_DB_PASSWORD`) arms `AFTER_CREDIT`: both balances, the `transfers` row and both `ledger_entries` rows must be absent after the exception, which only PostgreSQL's transaction can guarantee.
3. A retry. After `AFTER_DEBIT` the lab sets `NONE` and resends the SAME `Idempotency-Key`: the response is 201, because a rolled-back transfer stored no key (`assertRollbackAt` in the contract suite; `retryOfTheSameKeyAfterTheRollbackSucceedsAndNumbersFromOne` in the clean interactor test). On jdbc the next transfer id may skip a number (17 section 8 item 18).

## Rejected alternatives and reasons

- B (aspect): cannot reach the middle of a method and does not exist in the plain inner rings; C alone: no proof against the real database; D and E: PostgreSQL only and non-deterministic; F: another tool; G: a lab flag in business code is exactly the coupling the week argues against.

## Consequences

### Positive

- One fault vocabulary for all variants, exercised by plain unit tests (fakes), by the memory snapshot rollback, by a real PostgreSQL transaction, and by the shared HTTP suite.
- The dependency rule survives: the seam is an interface in the calling ring, and ArchUnit still forbids Spring in the inner rings (ADR-009).
- A transaction placed in the wrong ring would be found by the rollback tests, because the injected exception leaves the unit of work.

### Negative

- Test machinery lives in production code: two `reach(...)` calls in the transfer path and a lab concept (`FailurePoint`, `InjectedFailureException`) inside inner rings, in hexagonal even in the `domain` package and in onion in the repository-interface package. A purist would place the exception in the lab bean's ring only; the ring that throws it must still be able to name it.
- The seam names differ between variants (`FaultPoint` in three, `FaultPort` in hexagonal), which makes cross-variant diffs slightly noisier.
- The seam covers two points only; it cannot model a crash between the commit and the response, a lost connection, or a partial network failure (Week 03 and Week 05 treat those).
- A volatile or atomic holder is process local: with several instances behind a load balancer the lab would arm only one of them. Not relevant on 127.0.0.1.

## Risks and failure modes

- The lab is enabled outside a lab: anybody who reaches the port can make every transfer fail (17 section 8 item 5; loopback and flag only).
- An injection point is moved by a refactoring so that it is reached before the money moved: `AFTER_DEBIT` would then prove nothing. Tests that check the state at the time of the throw guard it (`failureAfterDebitPropagatesAfterTheDebitWasApplied`, `faultPointsAreReachedInOrderOnASuccessfulTransfer`).
- A variant catches the exception inside the transaction and continues: the contract test `failureAfterDebitRollsEverythingBack` would show a commit.
- The jdbc rollback and the memory snapshot rollback behave differently for the id sequence (item 18); the contract never asserts the id after a rollback.

## Operational burden

None at run time without lab mode: one interface call per transfer step, a field read. With lab mode the operator must remember to set the point back to `NONE` (`POST /lab/reset` also does it; `@AfterEach` of the contract suite does it).

## Reversibility

HIGH. Removing the seam means deleting the two calls, the interface, the enum, the implementation and the lab endpoint; no data or contract changes. Moving the seam to a decorator around the gateways (so that the use case no longer calls it) is possible and would cost the ability to stop between two statements of the same method.

## Evidence and verification

- Tests (PREDICTED to pass, not run): hexagonal `FaultAdapterPlainTest` (`aFreshAdapterNeverThrows`, `onlyTheArmedPointThrows`, `armingNoneDisarms`, `theArmedPointStaysUntilItIsChanged`), `TransferMoneyServicePlainTest` (`failureAfterDebitPropagatesAfterTheDebitWasApplied`, `failureAfterCreditPropagatesAfterBothSidesAndBothLedgerLines`, `anArmedFailureDoesNotMaskValidationErrors`), `MemoryAdapterTest` (`aFailureAfterTheCreditRollsBackEvenWithBothLedgerLinesWritten`); clean `TransferMoneyInteractorPlainTest` (`faultAfterDebitRollsEverythingBack`, `faultAfterCreditRollsEverythingBackIncludingTheLedger`, `armedFaultDoesNotMaskBusinessFailures`), `StartupChecksPlainTest` (`armedFaultPointThrowsOnlyAtItsOwnPointAndEveryTime`), `MemoryRollbackAdapterTest` (`injectedFailureAfterDebitLeavesNothingBehind`, `injectedFailureAfterCreditLeavesNothingBehindNotEvenTheLedger`); onion `TransferApplicationServicePlainTest` (`failureAfterDebitRollsBackEverythingAndTheRetrySucceeds`, `faultPointsAreReachedInOrderOnASuccessfulTransfer`); layered `TransferServiceJdbcAdapterTest` (needs PostgreSQL); contract suite `failureAfterDebitRollsEverythingBack`, `failureAfterCreditRollsEverythingBack`, `armedFailureDoesNotMaskValidationErrors`, `failureEndpointRejectsAnUnknownValue`.
- Scenarios: S06-02 (rollback on all four), S06-05 (real database rollback), S06-06 (swap), S06-11 (lab gating).
- Checks: C-07 (memory snapshot rollback and real PostgreSQL rollback), C-15 (swap needs no inner-ring change).

## Migration trigger

Reconsider if: more than two injection points are needed (introduce a named fault catalogue and a decorator on the gateways); the lab must fail one request only (carry the fault in a request-scoped context); the seam is copied into a production service (move it behind a build profile or delete it); a real chaos tool is available in the target environment (use it for the network and process faults and keep this seam for the two in-transaction points).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Source: [clean FaultPoint](../../variants/clean/src/main/java/com/senior/pocketbank/usecase/FaultPoint.java), [clean LabFaultPoint](../../variants/clean/src/main/java/com/senior/pocketbank/framework/config/LabFaultPoint.java), [hexagonal FaultPort](../../variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/out/FaultPort.java), [hexagonal LabFaultAdapter](../../variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/fault/LabFaultAdapter.java), [layered LabFaultPoint](../../variants/layered/src/main/java/com/senior/pocketbank/config/LabFaultPoint.java), [onion LabFaultPoint](../../variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/LabFaultPoint.java)
- Known limitations: [17 section 8 item 2](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md)
