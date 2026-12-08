# ADR-007: READ COMMITTED by default, REPEATABLE READ and SERIALIZABLE on request, and every abort is retried

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. That Spring's `TransactionTemplate.setIsolationLevel` reaches PostgreSQL (`SHOW transaction_isolation` inside the transaction), that 40001 is raised for the second writer at REPEATABLE READ, and that SERIALIZABLE aborts write skew are UNVERIFIED (checks C-05, C-06).
- Date: 2026-12-07 (generation date).
- Related: [ADR-005](ADR-005-conditional-update-and-ordered-locks-by-default.md), [ADR-006](ADR-006-optimistic-versus-pessimistic-locking.md), [ADR-008](ADR-008-deadlock-avoidance-and-bounded-retry.md), [ADR-009](ADR-009-idempotency-key-with-unique-constraint.md), [ADR-012](ADR-012-reconciliation-as-a-first-class-audit.md).

## Context

### Business context

Isolation is the most misunderstood setting in a transactional system: teams raise it hoping to "make it safe" and then discover aborts they never handled. PocketBank has to show three things on one fixture: (1) a read-modify-write at the default level loses updates, (2) the correct guarded update does not, and (3) higher levels make the flawed code correct only by aborting a transaction that the application must retry.

### Functional requirements

- Isolation per transfer: `READ_COMMITTED` (default), `REPEATABLE_READ`, `SERIALIZABLE` (enum `Isolation`), applied through one `TransactionTemplate` per level in each engine (`JdbcTransferEngine` constructor, `JpaTransferEngine` constructor).
- The flawed baseline `UNSAFE_READ_MODIFY_WRITE` (lab only): read both balances with no lock, check funds in Java, optional `gapMs`, write ABSOLUTE values. At READ COMMITTED this loses updates; at REPEATABLE READ and SERIALIZABLE PostgreSQL aborts the second writer with 40001, the service retries it (`RetryableTransferException(SERIALIZATION)`) and the result is correct.
- Two probes (`GET /lab/isolation-probe`): `non-repeatable-read` (T1 reads `ACC-A` twice around T2's committed transfer of 1 minor unit from `ACC-B`) and `write-skew` (`lab_joint` rows `J1`, `J2` with 100 each, rule "the SUM must stay >= 0", each transaction subtracts 150 from a different row).

### Non-functional requirements

- The default must be correct without retries (ADR-005), cheap, and unsurprising to operators.
- Aborts are expected events, not errors: they are classified by SQLSTATE and counted (`serializationFailures`).
- Reads for the auditor see one consistent snapshot (ADR-012).

### Constraints

- PostgreSQL maps READ UNCOMMITTED to READ COMMITTED and offers snapshot isolation as REPEATABLE READ and SSI as SERIALIZABLE, so only three levels are exposed.
- `SqlStates.classify` reads the SQLSTATE from the cause chain first; Spring 7 exception types are only a fallback (C-06).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. READ COMMITTED default, higher levels selectable per request, retry on 40001 (chosen) | Yes | Matches the PostgreSQL default; the guarded `UPDATE` is correct at this level; the unsafe baseline shows the flaw; the higher levels show the cost (aborts, retries). |
| B. REPEATABLE READ for all transfers | Yes | One snapshot per transaction; a concurrent update of a row this transaction wants to change aborts it with 40001. Safe for read-modify-write, but every contended transfer becomes an abort and a retry, and write skew is still possible. |
| C. SERIALIZABLE for all transfers | Yes | Strongest; detects dangerous dependency structures (write skew) and aborts one transaction; more aborts, false positives possible, predicate-lock memory; needs a flawless retry loop. Right when a multi-row rule cannot be a constraint or a lock. |
| D. READ COMMITTED plus explicit row locks everywhere | Yes | Equivalent to the `PESSIMISTIC` strategy; correct and simple but not automatic. |
| E. Let each caller choose through the production endpoint | No | A client must not be able to select an isolation level or an unsafe strategy; only the lab endpoint accepts them. |

Selection criteria, in order: (1) the default is correct on its own, (2) aborts are visible and retried, (3) the demonstration needs a flawed and a fixed variant on identical data, (4) the production endpoint cannot be steered into an unsafe mode.

## Decision

Default `pocketbank.transfer.isolation=READ_COMMITTED`. `TransferOptions` carries the isolation; the production endpoint always uses the property (`TransferService.defaultOptions`), the lab endpoint (`LabController`) parses `"isolation"` strictly (case sensitive, empty is 400). The engine picks the template of the requested level; REPEATABLE READ and SERIALIZABLE are therefore ordinary `TransactionDefinition.ISOLATION_*` values handled by the single transaction manager (assumed to be the `JpaTransactionManager` with both starters on the class path, 17 section 8 item 59, check C-05). `SqlStates.classify` maps SQLSTATE 40001 to `Kind.SERIALIZATION`, 40P01 to `DEADLOCK`, 55P03 to `LOCK_TIMEOUT`; a commit-time 40001 is also retryable because nothing was committed ([JdbcTransferEngine](../../src/main/java/com/senior/pocketbank/engine/jdbc/JdbcTransferEngine.java) `transfer`). `TransferService` retries only `RetryableTransferException` (ADR-008). The replay lookup after an idempotency race runs in a fresh READ COMMITTED transaction. The reconciliation read runs in one read-only REPEATABLE READ transaction ([JdbcAuditEngine](../../src/main/java/com/senior/pocketbank/engine/jdbc/JdbcAuditEngine.java)). MongoDB ignores the field and reports `SNAPSHOT` (transactional) or `NONE` (non-transactional) (ADR-011).

## Rejected alternatives and reasons

- B and C as defaults: correct, but they move correctness from one guarded statement to a retry loop, and under contention to an abort storm; both stay available as demonstrations and as the right tool for multi-row rules.
- D: that is the `PESSIMISTIC` strategy; an isolation level does not add to it.
- E: a security and safety rule, not a performance one (ADR-014).

## Consequences

### Positive

- The same fixture proves the lesson: lost update at READ COMMITTED with `UNSAFE_READ_MODIFY_WRITE`, no loss with `CONDITIONAL_UPDATE`, no loss at REPEATABLE READ or SERIALIZABLE after the retry.
- The probes show the anomalies directly: non-repeatable read at READ COMMITTED (reads differ) and not at REPEATABLE READ; write skew at READ COMMITTED and REPEATABLE READ (final sum negative, both transactions commit) and `aborted_40001` at SERIALIZABLE.
- Aborts are first-class: `serializationFailures` in `/admin/stats`, and a victim whose retries ran out gets 503 `try_again` with `Retry-After: 1` and may repeat with the same key.

### Negative

- Every level above READ COMMITTED needs retry logic to be correct; a client or a code path that treats 40001 as a failure loses transfers that would have succeeded on retry.
- SERIALIZABLE can abort transactions that were in fact safe (false positives of the dependency detection), and its cost grows with the number of concurrent transactions touching the same rows; not measured here.
- Under SERIALIZABLE a duplicate-key race may surface as 40001 rather than 23505 (to my knowledge PostgreSQL prefers a serialization failure when the conflicting row was not visible to the snapshot; verify on the Mac); both paths end in a replay (ADR-009) because the retry's pre-check sees the committed key.
- The probes take two connections out of the pool for their duration and refuse a pool maximum below 3 (`probe_needs_pool`, 17 section 8 item 15); each `non-repeatable-read` run permanently adds one transfer of 1 minor unit from `ACC-B` to `ACC-A`, with ledger lines, so reconciliation stays ok (item 63).
- The unsafe loss is probabilistic without `gapMs` (item 14); the tests use a 500 ms gap and a barrier-released start to make the overlap practically certain, still PREDICTED.

## Risks and failure modes

- A future query is added that reads, decides and writes at READ COMMITTED: the same flaw as the baseline; review rule: every decision that depends on a read needs a guard in the write, a lock, or SERIALIZABLE.
- The isolation level silently not reaching the server (a pooled connection keeps an old level, a different `PlatformTransactionManager` wins): the probes and `UnsafeAndIsolationTest` would show the wrong anomaly set; check C-05 reads `SHOW transaction_isolation`.
- `IsolationProbe` restores each connection to READ COMMITTED and auto-commit before it returns to the pool; a failure in that step is logged only at FINE level.
- A transaction timeout (5 s) overrides the statement timeout inside the transaction (17 section 8 item 3), so a SERIALIZABLE transaction waiting on a lock is cut by the transaction bound.

## Operational burden

Low: the default is the server default. Raising it needs the lab flag for per-request use or `bash scripts/start.sh --isolation SERIALIZABLE` for the default (the retry loop is always on).

## Reversibility

HIGH. The level is a property and a request field.

## Evidence

- Tests: [UnsafeAndIsolationTest](../../src/test/java/com/senior/pocketbank/UnsafeAndIsolationTest.java) (13): `unsafeReadModifyWriteAtReadCommittedLosesAnUpdateWhenTwoTransfersOverlap`, `lostUpdateShowsAsBalanceDifferingFromTheLedgerOfTheSourceAccount`, `fourOverlappingUnsafeTransfersLoseMoreThanOneUpdate`, `conditionalUpdateAtReadCommittedLosesNothingForTheSameOverlappingPair`, `theSameUnsafePairAtRepeatableReadIsRetriedAndEndsConsistent`, `theSameUnsafePairAtSerializableIsRetriedAndEndsConsistent`, the six probe tests and `invalidProbeParametersGive400`; [RetryExhaustionTest](../../src/test/java/com/senior/pocketbank/RetryExhaustionTest.java) `aSerializationVictimGets503TryAgainAndTheSameKeyThenSucceeds` (with `max-attempts=1`, the 40001 victim gets 503 `try_again` and the same key succeeds afterwards); [SqlStatesTest](../../src/test/java/com/senior/pocketbank/engine/jdbc/SqlStatesTest.java) (14, hand-made `SQLException`s, no database). PREDICTED to pass, not run.
- Scenarios: S03-03 (lost update baseline; correct runs asserted, the broken one reported), S03-08 (isolation probes, four cells), S03-02.
- Pending checks: C-05, C-06.

## Migration trigger

Reconsider if: a rule over several rows appears that cannot be a conditional update or an ordered lock (adopt SERIALIZABLE for that route with measured abort rates); the abort rate at the default is not zero under the expected load (that would indicate a code path other than the guarded update); PostgreSQL's behaviour in C-05/C-06 differs from this text (update the ADR and the tests together).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-05 transaction isolation level), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (retry amplification, section 3)
- [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md)
- Known limitations: [17 section 8 item 3](../17-VERIFICATION.md), [item 14](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md), [item 59](../17-VERIFICATION.md), [item 63](../17-VERIFICATION.md)
