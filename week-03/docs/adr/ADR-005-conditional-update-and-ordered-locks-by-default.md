# ADR-005: Conditional UPDATE and ordered row locks as the default transfer strategy

## Status

- Decision status: ACCEPTED for Week 03 (default `Strategy.CONDITIONAL_UPDATE`, default `LockOrder.ID`).
- Evidence status: GENERATED / NOT EXECUTED. The READ COMMITTED re-evaluation of an `UPDATE ... WHERE` after a lock wait is documented PostgreSQL behaviour but UNVERIFIED here (checks C-05, C-07).
- Date: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-real-postgresql-not-h2.md), [ADR-006](ADR-006-optimistic-versus-pessimistic-locking.md), [ADR-007](ADR-007-isolation-level-and-retry.md), [ADR-008](ADR-008-deadlock-avoidance-and-bounded-retry.md), [ADR-009](ADR-009-idempotency-key-with-unique-constraint.md).

## Context

### Business context

A transfer reads "does the source have enough money?" and then changes two balances. If the check and the change are separate steps, two concurrent transfers can both pass the check and both debit: money is created or an overdraft appears. The default path of the production endpoint must be correct without relying on the caller or on a high isolation level.

### Functional requirements

- Never overdraw: `balance_minor >= 0` after every committed transfer; 30 concurrent transfers of 50000 from an account holding 100000 commit exactly 2 and refuse 28 with 422 `insufficient_funds` (S03-04).
- Both legs commit together or not at all; an injected failure after any step rolls both legs back (S03-05).
- Unknown accounts answer 404 `unknown_account`, never 422 or 500 (17 section 8 item 26).
- Opposite-direction transfers (A to B and B to A) must not deadlock by default.

### Non-functional requirements

- Short lock hold time: the whole transaction is the lock hold (`UPDATE` locks the row until commit), so it holds two ledger inserts and a commit. Little's Law bound: pool of 10 connections and an ASSUMED 20 ms transaction gives at most 10 / 0.020 = 500 transfers per second (ILLUSTRATIVE); one hot row is bounded by 1 / lock hold.
- Correct at the PostgreSQL default isolation (READ COMMITTED), so the default needs no retry for correctness (ADR-007).
- The flawed alternatives remain available in the lab, never as a default.

### Constraints

- The strategy set is fixed by the brief: `CONDITIONAL_UPDATE`, `PESSIMISTIC`, `OPTIMISTIC`, `UNSAFE_READ_MODIFY_WRITE` (lab only); lock orders `ID` and `REQUEST` (lab only).
- `EngineConfig` refuses `UNSAFE_READ_MODIFY_WRITE` and `LockOrder.REQUEST` as defaults unless `pocketbank.lab.enabled=true` (17 section 8 item 9).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. One guarded `UPDATE ... WHERE id = :id AND balance_minor >= :amount RETURNING balance_minor` per leg, legs in id order (chosen) | Yes | The check and the write are one statement under the row lock; under READ COMMITTED the `WHERE` is re-evaluated against the latest committed row after waiting, so the second debit sees the first. No read-modify-write window, no version, no retry for correctness. Handles one-row inequalities only. |
| B. `SELECT ... FOR UPDATE` both rows in id order, check in Java, plain updates | Yes | Correct and flexible (the check can be any Java logic over both rows); one extra round trip, locks held slightly longer; the same ordering rule applies. Selectable as `PESSIMISTIC`. |
| C. Optimistic version check | Yes | No locks while reading; best at low contention; a hot row turns it into a retry storm (ADR-006). Selectable as `OPTIMISTIC`. |
| D. Read, check in Java, write absolute values (no lock) | No | The lost update: both read the same balance and the later write wins. Kept only as the lab baseline `UNSAFE_READ_MODIFY_WRITE`. |
| E. SERIALIZABLE for everything, retry on 40001 | Yes | Correct for multi-row rules without custom locking; more aborts and retries under contention, needs the retry loop to be perfect (ADR-007). |
| F. PostgreSQL advisory locks or one actor queue per account | Yes | Removes row lock waits from the database but adds a coordination layer that must itself be correct across restarts; out of scope. |

Selection criteria, in order: (1) correctness at READ COMMITTED, (2) shortest lock hold, (3) no deadlock cycle by construction, (4) one statement to reason about, (5) simplicity of the retry story.

## Decision

The default is A. `JdbcTransferEngine.conditionalUpdate` first calls `requireBothExist` (one `SELECT id FROM accounts WHERE id IN (:a, :b)`; 404 before any write), then runs two legs in lock order: the debit is `JdbcSql.DEBIT_GUARDED` (guarded `UPDATE ... RETURNING balance_minor`; zero rows means the account vanished or the funds are insufficient, resolved by `accountExists`), the credit is `JdbcSql.ADJUST` (relative update). Both bump `version = version + 1` and set `updated_at`, so an optimistic reader notices a conditional writer. The default lock order is `LockOrder.ID`: the leg of the smaller account id runs first regardless of direction (`debitFirst` is `from.compareTo(to) < 0`). SQL that sorts ids uses `COLLATE "C"` so the database and Java agree on "smaller" for the allowed ASCII ids (`[A-Za-z0-9-]{1,32}`). The funds check and the debit are one statement; the second leg never runs after a zero-row first write (17 section 8 item 5). The JPA adapter uses the same native guarded `UPDATE` (ADR-010); the MongoDB adapter uses `findOneAndUpdate` with a `balanceMinor >= amount` filter (ADR-011).

## Rejected alternatives and reasons

- D: wrong by design; present only to be shown wrong (`UNSAFE_READ_MODIFY_WRITE`, refused as a default).
- B, C: correct in their regimes; the choice table in ADR-006 says when each wins. They are not the default because A holds the lock for the shortest time and needs no extra read.
- E: valid; kept as an isolation demonstration (ADR-007), not as the default because every contended transfer would pay an abort and a retry.
- F: scope.

## Consequences

### Positive

- With A at READ COMMITTED the total and every balance stay correct under 200 concurrent mixed transfers (S03-02); the invariant does not depend on retries.
- With `LockOrder.ID`, A to B and B to A request their locks in the same order, so a wait-for cycle cannot form; the deadlock scenario needs the lab-only `REQUEST` order to produce one (S03-06).
- The same SQL text is in one class (`JdbcSql`), which makes the statement count and locking visible.

### Negative

- The rule covers one row's inequality. A rule over several rows ("the sum of two accounts must stay >= 0", the write-skew probe) cannot be expressed this way and needs a lock over both rows or SERIALIZABLE (ADR-007).
- With `LockOrder.ID` and `from > to`, the credit leg (smaller id) runs before the guarded debit. A transfer that will be refused for insufficient funds therefore briefly holds the target row's lock before it rolls back: refused transfers still cost lock time on both rows.
- A transfer holds two row locks for the whole transaction, so throughput on one hot account is about 1 / lock hold time regardless of pool size, and a bigger pool or more threads only lengthen the queue (ILLUSTRATIVE: lock hold 5 ms gives at most 200 per second on that row).
- READ COMMITTED correctness relies on the `UPDATE` re-evaluating its `WHERE` after a wait; on an engine without that behaviour (or at REPEATABLE READ, where PostgreSQL aborts with 40001 instead) the same SQL behaves differently, which is why ADR-002 insists on the real engine.
- Ordering depends on every code path sorting the same way: `IsolationProbe.plainTransfer` was changed to id order for this reason (17 section 8 item 44).

## Risks and failure modes

- A new code path that locks in request order reintroduces deadlocks; defence: the lock order lives in two helper methods per engine (`debitFirst`, `firstId`) and the deadlock tests assert zero deadlocks for `ID`.
- Ids with non-ASCII characters would sort differently in Java and in `COLLATE "C"`; the id pattern in `Ids` and in the `accounts.id` CHECK forbids them.
- A foreign-key check on the `transfers` insert takes a `FOR KEY SHARE` lock on the two account rows; this is compatible with the row's own update lock held by the same transaction and is not a deadlock source here (to my knowledge; UNVERIFIED, observable in `pg_locks`).
- If the guard is ever removed, `CHECK (balance_minor >= 0)` still prevents a negative balance but turns the refusal into an unmapped check violation (a 500); the guard is the design, the CHECK is a backstop.

## Operational burden

None beyond the retry loop that exists anyway. The strategy and lock order can be switched at start (`bash scripts/start.sh --strategy PESSIMISTIC`; `--lock-order REQUEST` and the unsafe strategy need `--lab`).

## Reversibility

HIGH. Strategy is a startup property for the production endpoint and a request field on the lab endpoint; the schema is the same for all strategies because every strategy maintains `version`.

## Evidence

- Tests: `TransferContractTest` (`conditionalUpdateStrategyPreservesTheTotalUnderConcurrency`, `concurrentMixedTransfersKeepTheTotalAndReconcile`, `insufficientFundsGives422AndNothingIsWritten`, `unknownTargetAccountGives404AndTheDebitIsNotApplied`, `spendingTheWholeBalanceIsAllowedAndOneMoreMinorUnitIsRefused`); [UnsafeAndIsolationTest](../../src/test/java/com/senior/pocketbank/UnsafeAndIsolationTest.java) (`conditionalUpdateAtReadCommittedLosesNothingForTheSameOverlappingPair`, the control for `unsafeReadModifyWriteAtReadCommittedLosesAnUpdateWhenTwoTransfersOverlap`); [DeadlockAndRetryTest](../../src/test/java/com/senior/pocketbank/DeadlockAndRetryTest.java) (`lockOrderIdNeverDeadlocksForTheSameOppositePair`, `pessimisticWithLockOrderIdNeverDeadlocksEither`). PREDICTED to pass, not run.
- Scenarios: S03-02, S03-03, S03-04, S03-05, S03-06, S03-07 ([../09-SCENARIOS.md](../09-SCENARIOS.md)).
- Pending checks: C-05 (isolation reaches PostgreSQL), C-06 (SQLSTATE mapping), C-07 (deadlock detector honoured).

## Migration trigger

Reconsider if: a business rule spans several rows (use `PESSIMISTIC` over both rows or SERIALIZABLE with retry); a hot account dominates (ledger-only append with asynchronous projection, ADR-004); measurements contradict the PREDICTED lock-hold ceiling (state it in [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 invariants, D-05 isolation), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (section 3 Little's Law, section 7.4 hot SKU)
- [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md)
- Known limitations: [17 section 8 item 5](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 26](../17-VERIFICATION.md), [item 44](../17-VERIFICATION.md)
