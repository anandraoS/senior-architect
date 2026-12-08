# ADR-008: Deadlock avoidance by consistent lock order, plus a bounded full-jitter retry of retryable failures

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. The deadlock timing (`deadlock_timeout=500ms` honoured, one victim chosen), `lock_timeout` and `statement_timeout` through the connection init SQL, and the SQLSTATE translation are UNVERIFIED (checks C-06, C-07, C-20). The scenarios S03-06 and S03-10 are timing dependent (17 section 8 item 24).
- Date: 2026-12-07 (generation date).
- Related: [ADR-005](ADR-005-conditional-update-and-ordered-locks-by-default.md), [ADR-006](ADR-006-optimistic-versus-pessimistic-locking.md), [ADR-007](ADR-007-isolation-level-and-retry.md), [ADR-009](ADR-009-idempotency-key-with-unique-constraint.md).

## Context

### Business context

Two customers transfer to each other at the same moment (A to B and B to A). If each transaction locks its own source row first and then asks for the other row, each waits for the other: a deadlock. PostgreSQL resolves it by aborting one victim, but only after a wait, and an application that treats that abort as an error loses a transfer that would succeed a moment later. The design must avoid the cycle by construction and still survive the other transient failures (serialization aborts, lock timeouts, version conflicts) without retry storms or unbounded latency.

### Functional requirements

- Default lock order `ID`: the smaller account id first (ADR-005), so opposite transfers cannot form a cycle.
- Lab-only `LockOrder.REQUEST` (source first, then target, with a `gapMs` between the two) to produce a real deadlock on demand; PostgreSQL aborts one victim with SQLSTATE 40P01 after `deadlock_timeout`; the service retries it (`DEADLOCK`) and both transfers finally commit (S03-06).
- Retry only `RetryableTransferException` (kinds `SERIALIZATION`, `DEADLOCK`, `VERSION_CONFLICT`, `LOCK_TIMEOUT`, `MONGO_TRANSIENT`). Business errors (`InsufficientFundsException`, `UnknownAccountException`, `IdempotencyConflictException`), `InjectedFailureException` and unknown exceptions are not retried.
- When attempts run out: 503 `try_again` with header `Retry-After: 1`, counter `exhausted`; money did not move; the same `Idempotency-Key` may be retried.

### Non-functional requirements

- Bounded latency: maximum 5 attempts (`pocketbank.retry.max-attempts`, validated 1..20 by `EngineConfig`), backoff `random(0, min(max-backoff-ms, base-backoff-ms * 2^(attempt-1)))` with defaults 10 ms and 200 ms.
- Timeouts at three layers: `deadlock_timeout` (server, 500 ms in Compose, PostgreSQL default 1 s), `lock_timeout` 3 s and `statement_timeout` 5 s (connection init SQL on every pooled connection), Spring transaction timeout 5 s per attempt, Hikari connection timeout 1000 ms.
- Retry must not amplify an overload: jitter spreads competing retries; the budget is small.

### Constraints

- One retry loop shared by all adapters (`TransferService.transfer`); engines perform exactly one attempt in one transaction.
- A transaction timeout overrides the statement timeout inside the transaction (17 section 8 item 3).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Consistent lock order by default, bounded full-jitter retry for the rest (chosen) | Yes | Prevents the common deadlock at no runtime cost; the retry handles what ordering cannot (40001, 55P03, optimistic conflicts). |
| B. No ordering, rely on deadlock detection and retry | Yes | Works but every opposite-direction pair pays `deadlock_timeout` and a rollback; a busy system deadlocks often. |
| C. Retry without backoff, or fixed backoff | Yes | Simple; synchronised retries collide again; on a hot row this is a retry storm. |
| D. Exponential backoff with "equal jitter" or additive noise | Yes | Better than C; competing transactions still cluster near the ceiling. Full jitter (uniform over the whole interval) spreads them best. |
| E. Unbounded retry until success | No | One stuck row blocks a thread and a connection forever; violates the bounded-everything rule. |
| F. A circuit breaker or queue in front | Yes | The right next layer for sustained overload (Week 12); outside this week. |

Selection criteria, in order: (1) no deadlock cycle in the default path, (2) bounded worst-case time, (3) retry never changes the money result (idempotency makes a retry safe), (4) visible counters per cause.

## Decision

- Lock order: `LockOrder.ID` by default. In [JdbcTransferEngine](../../src/main/java/com/senior/pocketbank/engine/jdbc/JdbcTransferEngine.java) `debitFirst` is `opt.lockOrder() == REQUEST || from.compareTo(to) < 0`; the pessimistic ID path locks both rows with one ordered `FOR UPDATE` statement. JPA uses `firstId`, Mongo orders by id and ignores the request order.
- Classification: `SqlStates.classify` maps 40001, 40P01 and 55P03 found anywhere in the cause chain (32 levels maximum) to `Kind.SERIALIZATION`, `DEADLOCK`, `LOCK_TIMEOUT`; 57014 (`isCancelled`) is not retried and ends as 504 `deadline_exceeded`; Spring's `CannotSerializeTransactionException`, `DeadlockLoserDataAccessException` and `CannotAcquireLockException` are the fallback.
- Policy: `RetryPolicy.backoffCeilingMs(attempt, base, max)` doubles from the base up to the cap without overflow; `RetryPolicy.jitterMs(ceiling)` is uniform in `[0, ceiling]` (both inclusive). `TransferService` sleeps with interrupt handling between attempts and stops at `max-attempts`; each retryable kind has its own counter, and `retries` counts the attempts that were repeated.
- Mapping: a `RetryableTransferException` that escapes the loop is 503 `try_again` plus `Retry-After: 1` (`ApiExceptionHandler.handleRetryExhausted`); lock failures that bypass the loop are 503 `db_busy`; statement or transaction timeouts are 504 `deadline_exceeded`; Hikari connection timeouts are 503 `db_busy` and are not retried.
- Server settings: `-c deadlock_timeout=500ms -c log_lock_waits=on` in [compose.yaml](../../compose.yaml); `spring.datasource.hikari.connection-init-sql=SET statement_timeout = 5000; SET lock_timeout = 3000`.

## Rejected alternatives and reasons

- B: pays for a deadlock where ordering costs nothing.
- C and D: collide again; full jitter is the lowest-collision choice of the simple policies (ILLUSTRATIVE: with 10 competitors retrying after attempt 1 and a 10 ms ceiling, 10 uniform draws over 0..10 ms spread them; fixed 10 ms delays send all 10 back at once).
- E: unbounded.
- F: a different layer.

## Consequences

### Positive

- With `LockOrder.ID` the opposite-direction pair never deadlocks: zero `deadlocks`, zero `retries`, `attempts` 1 for both (test `lockOrderIdNeverDeadlocksForTheSameOppositePair`).
- Worst-case request time is computable from the settings (PREDICTED, not measured): with the defaults the waits after attempts 1..4 are at most 10, 20, 40 and 80 ms (150 ms in total; the 200 ms cap is first reached at attempt 6, which the default 5 attempts never wait for), and each attempt is bounded by the 5 s transaction timeout, so about 5 x 5 s + 0.15 s = 25.2 s plus up to 1 s of connection wait per attempt in the extreme. The `TransferService` Javadoc states the same bound loosely ("at most 200 ms").
- A deadlock victim in the lab costs about `deadlock_timeout` (0.5 s in Compose) plus a rollback and one retry, then both commit (S03-06); the evidence is `deadlocks` greater than 0 in `/admin/stats`.

### Negative

- Retry hides contention: a client sees slow 201s before it sees 503; the signal is in the counters, not in the status code.
- 55P03 is retried although a 3 s lock wait already consumed most of the 5 s transaction budget; a long lock holder (the lab `gapMs` 2000) therefore produces `lockTimeouts`, `retries` and finally `try_again` rather than a fast failure (S03-10).
- Retry multiplies attempts: with failure probability p and r retries the expected attempts per request is 1 + p + ... + p^r ([CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) section 3 retry amplification); at p = 0.5 and r = 4 that is 1.94 attempts (ILLUSTRATIVE).
- The whole policy is per attempt; there is no overall request deadline besides the sum of attempt bounds and no retry budget shared across requests.

## Risks and failure modes

- A new code path takes locks in another order: deadlocks return; the deadlock tests assert the counters for both strategies.
- `deadlock_timeout` too low on a loaded server causes false deadlock checks (a slower check, not a wrong result); 500 ms is a lab value.
- A retry after a client timeout is safe only with the same `Idempotency-Key` (17 section 8 item 18); without it a client could execute two transfers.
- Spring 7 may wrap commit-time 40001 differently; the cause-chain scan is the defence (C-06).
- `Thread.sleep` blocks a platform thread and keeps nothing else: the connection is already released because each attempt is its own transaction.

## Operational burden

Low. Counters: `GET /admin/stats` (`attempts`, `committed`, `replayed`, `retries`, `insufficientFunds`, `serializationFailures`, `deadlocks`, `versionConflicts`, `lockTimeouts`, `mongoTransient`, `exhausted`, `injectedFailures`). Server evidence: `log_lock_waits=on` lines and `scripts/db.sh locks`. Tuning flags: `bash scripts/start.sh --max-attempts N`.

## Reversibility

HIGH: all values are properties; the ordering rule is code in two helper methods per engine.

## Evidence

- Tests: [RetryPolicyTest](../../src/test/java/com/senior/pocketbank/service/RetryPolicyTest.java) (10: ceiling doubles, is capped, never overflows, jitter stays within bounds); [SqlStatesTest](../../src/test/java/com/senior/pocketbank/engine/jdbc/SqlStatesTest.java) (14); [DeadlockAndRetryTest](../../src/test/java/com/senior/pocketbank/DeadlockAndRetryTest.java) (`oppositeDirectionsWithRequestLockOrderDeadlockAndBothFinallyCommit`, `theDeadlockVictimNeededMoreThanOneAttempt`, `lockOrderIdNeverDeadlocksForTheSameOppositePair`, `anInjectedFailureIsNotRetried`, `insufficientFundsIsNotRetried`); [RetryExhaustionTest](../../src/test/java/com/senior/pocketbank/RetryExhaustionTest.java) (`aDeadlockVictimGets503TryAgainWithRetryAfterAndNothingMovedForThatRequest`). PREDICTED to pass, not run.
- Scenarios: S03-06 (opposite lock order deadlocks and recovers; `ID` has zero deadlocks), S03-10 (lock and statement timeout evidence); 17 section 8 item 54 records that no PostgreSQL log line is collected automatically.
- Pending checks: C-06, C-07, C-20.

## Migration trigger

Reconsider if: measured deadlock victim time differs from `deadlock_timeout` plus a retry (check C-07); `exhausted` is non-zero at the expected load (add admission control, Week 12, or a retry budget); the transfer needs more than two rows (a global lock order over all accounts involved, or a sorted batch).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04, D-18 resilience controls), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (section 3)
- [../04-CONCEPTS.md](../04-CONCEPTS.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [../09-SCENARIOS.md](../09-SCENARIOS.md)
- Known limitations: [17 section 8 item 3](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 24](../17-VERIFICATION.md), [item 50](../17-VERIFICATION.md), [item 54](../17-VERIFICATION.md)
