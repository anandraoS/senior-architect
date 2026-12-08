# ADR-007: State pattern for the payment lifecycle

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. `PaymentStateTableTest` (all 80 cells) and the lifecycle, webhook and reconciliation tests are PREDICTED to pass, not run. Limits: 17 section 8 items 5 and 13 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), [ADR-008](ADR-008-observer-event-bus-with-failure-isolation.md), [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [ADR-012](ADR-012-unknown-state-and-reconciliation.md), [ADR-013](ADR-013-failover-only-on-not-processed.md), [ADR-014](ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md), [ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md).

## Context

### Business context

A payment is not a row with a status string: it is a small process with legal moves. Money must never be reported as taken before the provider said so, a declined payment must never become successful because a stale callback arrives, a refunded payment must never be refunded again, and "we do not know" is a real state that must not be mistaken for "it failed". Every actor that can move a payment (the synchronous provider answer, an asynchronous webhook, a reconciliation run, a refund) must follow the same rules, and an illegal move must be refused without changing anything.

### Functional requirements

- Eight statuses: CREATED, PENDING, SUCCEEDED, DECLINED, FAILED, UNKNOWN, PARTIALLY_REFUNDED, REFUNDED. Ten triggers: SENT, PROVIDER_SUCCESS, PROVIDER_DECLINE, PROVIDER_FAILURE, PROVIDER_TIMEOUT, RECONCILED_SUCCESS, RECONCILED_DECLINE, RECONCILED_FAILURE, REFUND_PARTIAL, REFUND_FULL. The transition table is the contract; 19 of the 80 cells are accepted:

| From | Accepts (to) |
|---|---|
| CREATED | SENT (PENDING), PROVIDER_FAILURE (FAILED: no provider could be tried) |
| PENDING | PROVIDER_SUCCESS and RECONCILED_SUCCESS (SUCCEEDED), PROVIDER_DECLINE and RECONCILED_DECLINE (DECLINED), PROVIDER_FAILURE and RECONCILED_FAILURE (FAILED), PROVIDER_TIMEOUT (UNKNOWN) |
| UNKNOWN | PROVIDER_SUCCESS and RECONCILED_SUCCESS (SUCCEEDED), PROVIDER_DECLINE and RECONCILED_DECLINE (DECLINED), PROVIDER_FAILURE and RECONCILED_FAILURE (FAILED); no second timeout |
| SUCCEEDED | REFUND_PARTIAL (PARTIALLY_REFUNDED), REFUND_FULL (REFUNDED) |
| PARTIALLY_REFUNDED | REFUND_PARTIAL (PARTIALLY_REFUNDED), REFUND_FULL (REFUNDED) |
| DECLINED, FAILED, REFUNDED | nothing: terminal, every trigger throws `IllegalTransitionException` (409 `illegal_transition`) |

- Every successful move appends a `PaymentEvent` with a sequence number from 1 (`GET /api/v1/payments/{id}/events`) and wakes threads waiting for a settled payment (`waitMs`).
- UNKNOWN is not settled: `PaymentStatus.settled()` is false for CREATED, PENDING and UNKNOWN, so a `waitMs` wait does not end on UNKNOWN.
- A late or duplicate webhook that the state refuses is answered 200 `ignored` (reason `illegal_transition`) so that the provider stops retrying; the status stays unchanged.

### Non-functional requirements

- The table must be provable exhaustively (8 x 10 cells) and written down independently of the implementation.
- Concurrent actors must not corrupt the lifecycle: of two conflicting triggers exactly one wins.
- A state must be cheap to share: no per-payment data in a state object.

### Constraints

- No state-machine library. Money arithmetic of refunds stays in the aggregate ([ADR-002](ADR-002-money-as-long-minor-units-inr-only.md)).
- Nothing inside the payment's monitor may call a provider, a listener or any foreign code (no deadlock with the orchestration).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. State pattern: a `PaymentState` interface, one stateless singleton class per status, an `AbstractPaymentState` that owns `accepts` and `next`, a lookup `PaymentStates`, and a `Payment` that delegates (chosen) | Yes | Each status owns its row of the table; no central `switch` over statuses in the orchestration; per-status behaviour has an obvious home. Cost: eight small classes whose only behaviour today is the table. |
| B. An enum plus a table (`EnumMap<PaymentStatus, EnumMap<PaymentTrigger, PaymentStatus>>`) | Yes | Shortest, and the table is data, so it can be printed or tested directly. Per-status behaviour later would need a second mechanism. Equally correct for today's needs. |
| C. Transitions declared inside the enum constants (constructor arguments) | Yes | One file, compile-checked, readable; the enum then mixes naming with rules, and a long table makes the enum unwieldy. |
| D. One `switch (status)` with nested `switch (trigger)` in `Payment` | Yes | Simple; every new status or trigger edits the same method, and the exhaustiveness is only as good as the reviewer. |
| E. A status `String` that is overwritten (the legacy baseline) | Yes | No code at all; and no protection: a stale callback can turn a declined payment into a success (S05-06 shows the baseline). |
| F. Spring Statemachine or another library | Yes | Declarative, with persistence and listeners; a heavy dependency for eight states and another vocabulary. |
| G. Event sourcing: derive the status by replaying `PaymentEvent`s | Yes | Natural audit; a different persistence and consistency model than a lab with in-memory state needs. |

Selection criteria, in order: (1) refuse illegal moves without side effects, (2) an exhaustive, independently written test, (3) one place per status for rules, (4) thread safety with a single consistency boundary, (5) no dependency.

## Decision

Option A. Honest note: with only the table to implement, option B would be as correct; A is chosen because the spec asks for the State pattern, because per-status behaviour (for example the refundable amount) then has a natural home, and because the tests prove the same contract either way.

- `domain.state.PaymentState { PaymentStatus status(); boolean accepts(PaymentTrigger t); PaymentState next(PaymentTrigger t); }`; `next` throws `IllegalTransitionException(from, trigger)` and never returns null. A null trigger is not accepted.
- `AbstractPaymentState` implements `status()`, `accepts` and `next` as `final` methods once; each concrete state only declares `targetOf(PaymentTrigger)` (null means not accepted), so a state can never accept a trigger without a target. The eight classes are `CreatedState`, `PendingState`, `UnknownState`, `SucceededState`, `PartiallyRefundedState`, `DeclinedState`, `FailedState`, `RefundedState`: stateless singletons.
- `PaymentStates.initial()` (CREATED) and `PaymentStates.of(PaymentStatus)`: a `switch` expression without a default branch, so adding a status constant fails to compile until a state exists.
- `domain.Payment` is the aggregate and the single consistency boundary: every mutator and every multi-field reader is `synchronized` on the instance. `apply(trigger, now, detail)` calls `state.next(t)` first (it throws before any mutation), then swaps the state, sets `updatedAt`, appends `PaymentEvent(events.size() + 1, from, to, trigger, detail, now)` and `notifyAll()`. `awaitSettled(timeoutMs)` is a guarded `wait` loop on the same monitor. `addRefund` checks amount, status and refundable amount and then applies `REFUND_FULL` exactly when the refunded total equals the captured amount, otherwise `REFUND_PARTIAL`.
- `PaymentStatus.terminal()` (DECLINED, FAILED, REFUNDED) and `settled()` (everything except CREATED, PENDING, UNKNOWN) answer questions that do not depend on a trigger.
- Who applies triggers: `core.Transitions.apply` reads from and to under the payment's monitor, applies, then announces `payment.state_changed` with the detail `FROM->TO via TRIGGER` after the monitor is released ([ADR-008](ADR-008-observer-event-bus-with-failure-isolation.md)); `Transitions.tryApply` returns null instead of throwing where another actor may have decided first (the synchronous outcome after a webhook). The webhook path catches `IllegalTransitionException` and answers `ignored`; the reconciler applies `RECONCILED_*` triggers.

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PENDING : SENT
    CREATED --> FAILED : PROVIDER_FAILURE
    PENDING --> SUCCEEDED : PROVIDER_SUCCESS or RECONCILED_SUCCESS
    PENDING --> DECLINED : PROVIDER_DECLINE or RECONCILED_DECLINE
    PENDING --> FAILED : PROVIDER_FAILURE or RECONCILED_FAILURE
    PENDING --> UNKNOWN : PROVIDER_TIMEOUT
    UNKNOWN --> SUCCEEDED : PROVIDER_SUCCESS or RECONCILED_SUCCESS
    UNKNOWN --> DECLINED : PROVIDER_DECLINE or RECONCILED_DECLINE
    UNKNOWN --> FAILED : PROVIDER_FAILURE or RECONCILED_FAILURE
    SUCCEEDED --> PARTIALLY_REFUNDED : REFUND_PARTIAL
    SUCCEEDED --> REFUNDED : REFUND_FULL
    PARTIALLY_REFUNDED --> PARTIALLY_REFUNDED : REFUND_PARTIAL
    PARTIALLY_REFUNDED --> REFUNDED : REFUND_FULL
    DECLINED --> [*]
    FAILED --> [*]
    REFUNDED --> [*]
```

SOLID and GRASP mapping:

| Principle | Where |
|---|---|
| Open/Closed, Polymorphism (GRASP) | A new status is a new class and one row in `PaymentStates.of`; callers never switch on status |
| Information Expert | `Payment.refundable()` and `addRefund` know the amounts; each state knows its row of the table |
| High Cohesion | `PaymentStatus` names, `PaymentState` decides legality, `Payment` keeps history, `Transitions` announces |
| Liskov | Every state answers `accepts` and `next` consistently by construction (`AbstractPaymentState`) |

## Rejected alternatives and reasons

- B: right for a pure table and the better answer when no per-status behaviour is expected; kept as the documented alternative here and in 17 section 8 item 13.
- C: a table of 19 accepted cells does not fit comfortably in an enum constructor list.
- D: the baseline's shape; every change edits one method.
- E: the lesson of the legacy engine ([ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md)).
- F and G: a dependency or a persistence model beyond the lab.

## Consequences

### Positive

- An illegal move cannot change a payment: `apply` throws before it mutates, so a late `payment.failed` webhook for a SUCCEEDED payment leaves status and history unchanged (`illegalTransitionThrowsAndLeavesStatusAndHistoryUnchanged`).
- The contract table exists twice, independently: in the state classes and typed by hand in `PaymentStateTableTest` (not derived from the implementation); the test asserts 80 cells and exactly 19 accepted.
- UNKNOWN is a first-class, non-settled state, which is what makes the timeout path honest ([ADR-012](ADR-012-unknown-state-and-reconciliation.md)).
- The event history is a by-product: every payment carries `seq`, `from`, `to`, `trigger`, `detail`, `at`.
- Concurrent conflicting triggers have one winner (`concurrentConflictingTriggersLetExactlyOneWin`) and `awaitSettled` wakes on `apply` (`awaitSettledIsWokenByAnotherThreadApplyingTheOutcome`).

### Negative

- Eight classes whose only content is a table: more ceremony than option B (item 13).
- The legality of a refund lives in two places on purpose: the state table (SUCCEEDED and PARTIALLY_REFUNDED accept refund triggers) and the amount rules in `Payment.addRefund`; the three refund error texts exist twice, in `core/Errors` and as `Payment.MSG_*` (item 20).
- One consistency boundary per payment means `Payment` methods are synchronized; every reader pays for the monitor. Acceptable at lab scale; a hot payment could contend.
- `PaymentTrigger` mixes sources (provider, reconciliation, refund): the table does not record who is allowed to send which trigger; callers decide (for example only the reconciler sends `RECONCILED_*`).
- One capture per payment: no AUTHORISED state, no CHARGEBACK, no multi-capture (item 5).

## Risks and failure modes

- A caller that applies a trigger and ignores `IllegalTransitionException` hides a bug; `Transitions.tryApply` is used only where a competing actor is legitimate (the synchronous outcome after a webhook).
- Holding the payment's monitor while calling a listener would deadlock with a listener that reads the payment: `Transitions.apply` releases it before `announce`, and the aggregate calls no foreign code.
- A status added without updating `PaymentStates.of` does not compile (intended); a trigger added without a row is rejected by every state (safe by default).
- The announced `FROM->TO via TRIGGER` pair is read under the monitor; a concurrent webhook cannot make the pair wrong, but events of different payments interleave freely.

## Operational burden

None at run time. For diagnosis: `GET /api/v1/payments/{id}/events` shows the history with `seq` from 1; `GET /lab/stats` shows `payments.byStatus` with all eight statuses always present ([08-RUNBOOK](../08-RUNBOOK.md)).

## Reversibility

HIGH. `Payment` talks to `PaymentState` only through `next`, `accepts` and `status`; the eight classes can be replaced by an `EnumMap` table (option B) without touching the orchestration, the webhook processor, the reconciler or the tests (the table test would keep its meaning).

## Evidence and verification

- Tests (PREDICTED to pass, not run; counts are declared `@Test` methods): `PaymentStateTableTest` (9: `everyOneOfTheEightyCellsMatchesTheContractTable`, `theExpectedMatrixHasExactlyNineteenAcceptedCells`, `terminalStatesRejectEveryTrigger`, `exactlyDeclinedFailedAndRefundedAreTerminalAndTheyAcceptNothing`, `illegalTransitionCarriesHttp409AndStableCode`, `initialStateIsCreatedAndStatesAreSingletons`, `nextStateIsTheSingletonOfTheTargetStatus`, `nullTriggerIsNotAcceptedAndIsAnIllegalTransition`, `unknownIsNotSettledAndTimeoutTwiceIsRejected`), `DomainBasicsTest` (10: terminal and settled sets, enum sizes), `PaymentTest` (12: `successfulLifecycleAppendsEventsWithSequenceNumbersFromOne`, `timeoutPathPassesThroughUnknownAndIsResolvedByReconciliation`, `createdPaymentCanFailWhenNoProviderCouldBeTried`, `illegalTransitionThrowsAndLeavesStatusAndHistoryUnchanged`, `awaitSettledTimesOutWhilePendingAndWhileUnknown`, `awaitSettledPropagatesInterruption`, `concurrentConflictingTriggersLetExactlyOneWin`), `PaymentRefundTest` (11: partial, full, cumulative, `refundOfAnAlreadyFullyRefundedPaymentIsRejectedAs409`, `concurrentRefundsNeverExceedTheCapturedAmount`), `WebhookTest.aLateFailureForASucceededPaymentIsIgnoredAsIllegalTransition`, `WebhookTest.aSecondConfirmationIsIgnoredAsAlreadyApplied`, `ReconciliationTest` (11), `ObserverAndResetTest.aCardPaymentPublishesCreatedAndTwoStateChangesInOrder`, `PaymentApiTest.readEndpointsReturnPaymentsListAndEventsInOrder`.
- Scenarios: S05-09 (`GET /events` of a card payment is CREATED to PENDING to SUCCEEDED with seq 1 and 2; a late `payment.failed` webhook for a SUCCEEDED payment is `ignored` `illegal_transition` and the status stays SUCCEEDED), S05-05 (UNKNOWN is reached and resolved), S05-08 (refund states), S05-06 (the legacy status string is overwritten).
- Checks pending: C-08 (latch-released concurrency tests on the Mac) in [17-VERIFICATION](../17-VERIFICATION.md) section 4.
- No result of the table test is recorded; none is claimed.

## Migration trigger

Reconsider if: authorisation and capture become separate (new statuses AUTHORISED, CAPTURED, VOIDED and a rewritten table, item 5); state must survive restarts (persist the status and the event list, option G is then natural); another source of triggers appears (record the actor in `PaymentEvent`); the table grows beyond what eight classes express readably (move to option B or a library); per-status behaviour never appears (inline to a table, item 13).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (design patterns and principles), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 protecting an invariant against concurrent writers, D-15 state model)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: [17 section 8 item 5](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md)
