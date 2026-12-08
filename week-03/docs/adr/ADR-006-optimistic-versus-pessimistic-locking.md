# ADR-006: Optimistic versus pessimistic locking: both implemented, neither the default

## Status

- Decision status: ACCEPTED for Week 03 (both strategies selectable; the default stays `CONDITIONAL_UPDATE`, ADR-005).
- Evidence status: GENERATED / NOT EXECUTED. The relative cost of retries and lock waits (scenario S03-07) is PREDICTED and has never been measured. Hibernate 7 `@Version` and `PESSIMISTIC_WRITE` SQL are UNVERIFIED (check C-12).
- Date: 2026-12-07 (generation date).
- Related: [ADR-005](ADR-005-conditional-update-and-ordered-locks-by-default.md), [ADR-007](ADR-007-isolation-level-and-retry.md), [ADR-008](ADR-008-deadlock-avoidance-and-bounded-retry.md), [ADR-010](ADR-010-jdbc-primary-jpa-comparison-variant.md), [ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md).

## Context

### Business context

Engineers will meet both techniques in production code and in interviews. The lab has to show, with the same transfer and the same invariants, when each wins and how each fails: pessimistic locking queues writers and can deadlock; optimistic locking never waits for a lock but makes losers redo their work, and on a hot row most of that work is wasted.

### Functional requirements

- `PESSIMISTIC`: `SELECT id, balance_minor FROM accounts WHERE id IN (:a, :b) ORDER BY id COLLATE "C" FOR UPDATE` (lock order `ID`: one ordered statement) or two `SELECT balance_minor ... FOR UPDATE` statements, source first (lock order `REQUEST`, lab only); funds checked in Java under the locks; then relative updates.
- `OPTIMISTIC`: read both rows without locks (`id`, `balance_minor`, `version`), check funds in Java, then `UPDATE ... SET balance_minor = :new, version = version + 1 WHERE id = :id AND version = :v` per leg; a zero-row result throws `RetryableTransferException(VERSION_CONFLICT)`, the transaction rolls back and the service retries.
- Both preserve INV-TOTAL and INV-LEDGER, and both are counted separately (`versionConflicts`, `deadlocks`, `lockTimeouts` in `/admin/stats`).

### Non-functional requirements

- Equal observable contract for jdbc and jpa (JPA: `em.find(..., PESSIMISTIC_WRITE)` in id order and `@Version`), and the closest equivalent for Mongo (version in the filter inside a snapshot transaction).
- Bounded work: at most 5 attempts with full-jitter backoff (ADR-008), so an optimistic storm ends in 503 `try_again`, not in an unbounded loop.

### Constraints

- Every strategy maintains `version = version + 1` and `updated_at`, so strategies can run against the same rows without hiding each other's writes.
- Production default must not be a storm-prone strategy on a hot row; `EngineConfig` only refuses the unsafe baseline, so `--strategy OPTIMISTIC` is allowed without lab mode.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Conditional update as default, optimistic and pessimistic selectable (chosen) | Yes | The default has the shortest lock hold and no retry for correctness; the other two exist to be compared under identical load (S03-07). |
| B. Pessimistic as default | Yes | Predictable under high contention: waiting is cheaper than redoing work. Costs an extra statement and a longer hold; needs the id-order discipline to stay deadlock free. |
| C. Optimistic as default | Yes | Best when conflicts are rare and the transaction is long or user-paced (an edit form). For a short money transfer the lock hold is already tiny, so the saving is small and the hot-row failure mode is severe. |
| D. SERIALIZABLE with retry for all | Yes | Strongest and simplest to state; abort rate under contention is higher than either lock strategy (ADR-007). |
| E. No strategy choice, one hard-coded | Yes | Less code; nothing to compare, so the lesson would be assertion instead of experiment. |

Selection criteria, in order: (1) correctness of the invariants, (2) how the strategy fails under a hot row, (3) cost at low contention, (4) ability to compare on identical fixtures.

## Decision

Implement all three correct strategies in the JDBC adapter and the JPA adapter, the two Mongo-capable ones (`CONDITIONAL_UPDATE`, `OPTIMISTIC`) in the Mongo adapter, and compare them with the same transfer client (`TransferClient --mode random-pairs` for low contention, `--mode hot-account` for high contention). The production endpoint uses the property `pocketbank.transfer.strategy` (default `CONDITIONAL_UPDATE`); the lab endpoint accepts a per-request `strategy`. Decision guide used in the docs:

| Situation | Winner | Why |
|---|---|---|
| Many accounts, random pairs, short transaction (low contention) | OPTIMISTIC or CONDITIONAL_UPDATE | Almost no conflicts, so no retries; no lock wait either way; conditional update has fewer statements. |
| One hot account receiving every transfer | CONDITIONAL_UPDATE or PESSIMISTIC | Writers queue on the row lock and each commits once; the queue is bounded by 1 / lock hold. |
| One hot account with OPTIMISTIC | Neither: the loser | Among N concurrent writers one commits per round and N - 1 redo everything; with 5 attempts and jitter many requests still end as 503 `try_again`. ILLUSTRATIVE: 10 simultaneous contenders and 5 attempts leave several requests exhausted when the lock hold is long compared with the backoff ceiling. |
| Rule spans several rows, check must be arbitrary Java | PESSIMISTIC (ordered `FOR UPDATE`) | Locks both rows before any decision. |
| Long user think time between read and write | OPTIMISTIC | A lock held across a user pause is a denial of service. |

## Rejected alternatives and reasons

- B and C as defaults: each is the right default only in its regime; the production endpoint should be safe at the worst regime (a hot row), which is the conditional update.
- D: kept as the isolation demonstration (ADR-007).
- E: no experiment, no learning.

## Consequences

### Positive

- The same code path exposes the cost of each failure mode: `versionConflicts` rises for OPTIMISTIC, `lockTimeouts` and queueing for PESSIMISTIC under a long `gapMs`, `deadlocks` only with `LockOrder.REQUEST` (S03-06, S03-07, S03-10).
- Optimistic and conditional strategies are compatible because the conditional strategy also increments `version`: a concurrent conditional write makes an optimistic writer's `version = :v` predicate match zero rows.
- Under READ COMMITTED the optimistic `UPDATE` waits for a concurrent writer's row lock, re-evaluates `version = :v` against the new row version, finds zero rows and the attempt is retried (documented PostgreSQL behaviour; UNVERIFIED here).

### Negative

- Optimistic wasted work: every failed attempt consumed a pooled connection for the full transaction time W. At the pool bound of N / W attempts per second (Little's Law, L = lambda x W), a storm spends capacity on attempts that cannot commit; retries add arrivals exactly when capacity is lowest ([CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) section 3, retry amplification).
- Pessimistic holds two row locks across an extra statement and, with a gap, across a sleep; throughput on one row is 1 / hold time; unordered locks deadlock.
- In the Mongo variant optimistic conflicts surface as `WriteConflict` inside a snapshot transaction and are counted as `mongoTransient`, so `versionConflicts` stays 0 there (17 section 8 item 52); the comparison with PostgreSQL is therefore about behaviour, not identical counters.
- Two more code paths per adapter to keep equal; the JPA optimistic path discovers a stale version at `flush`, and the exception type (`OptimisticLockException`, Spring's translated type, or Hibernate's stale-state exceptions matched by simple name) is UNVERIFIED on Hibernate 7 (17 section 8 item 58 is the related RETURNING doubt).

## Risks and failure modes

- A storm hides as latency: with backoff the client sees slow 201s, then 503 `try_again` with `Retry-After: 1`; the signal is the counters `versionConflicts`, `retries`, `exhausted`, not CPU.
- Raising `--max-attempts` or the pool to "fix" a storm makes it worse: more concurrent losers per round.
- Mixing `PESSIMISTIC` with `lock-order REQUEST` reintroduces deadlocks (ADR-008).
- A lock wait longer than `lock_timeout` (3 s) ends as SQLSTATE 55P03, retried as `LOCK_TIMEOUT`.

## Operational burden

Low: strategy is a start flag (`bash scripts/start.sh --strategy PESSIMISTIC`) or a lab request field. Reading the result needs `GET /admin/stats` (token) and the Compose log lines from `log_lock_waits=on`.

## Reversibility

HIGH. Nothing in the schema depends on the strategy; `version` is maintained by all of them.

## Evidence

- Tests: `TransferContractTest` (`pessimisticStrategyPreservesTheTotalUnderConcurrency`, `optimisticStrategyPreservesTheTotalUnderConcurrency`, `conditionalUpdateStrategyPreservesTheTotalUnderConcurrency`, `everySupportedStrategyCompletesAHealthyTransferAndKeepsTheTotal`, `unsupportedStrategiesAreRefusedWith400UnsupportedOptionAndWriteNothing`), each run for jdbc and jpa; [DeadlockAndRetryTest](../../src/test/java/com/senior/pocketbank/DeadlockAndRetryTest.java) (`optimisticConflictsAreCountedAndTheTotalIsPreserved`, `pessimisticWithRequestLockOrderAlsoDeadlocksAndRecovers`, `pessimisticWithLockOrderIdNeverDeadlocksEither`). PREDICTED to pass, not run.
- Scenarios: S03-07 (low versus high contention, counts only, no numeric pass limit), S03-10 (lock wait evidence), S03-11 (JPA versus JDBC), S03-12 (Mongo, UNVERIFIED).
- Pending checks: C-12 (Hibernate `@Version` and `PESSIMISTIC_WRITE` SQL), C-06.

## Migration trigger

Reconsider if: S03-07 measurements show OPTIMISTIC beating CONDITIONAL_UPDATE at low contention by a margin that matters (then document a per-route choice); an interactive edit flow appears (optimistic with a version token in the API); measured retry rates at the real contention exceed the PREDICTED bounds (move the hot account to a different structure, ADR-004).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 how to protect an invariant), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md)
- Known limitations: [17 section 8 item 13](../17-VERIFICATION.md), [item 52](../17-VERIFICATION.md), [item 58](../17-VERIFICATION.md)
