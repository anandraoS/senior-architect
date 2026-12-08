# 13 - Interview Questions (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Nothing in this repository was compiled, tested, started or measured when this file was written. Every number below is labelled PREDICTED (derived from the code and stated assumptions), ILLUSTRATIVE (worked arithmetic), ESTIMATE, ASSUMPTION or UNVERIFIED. No measurement is claimed, and no answer says that anything passed. Everything that involves MongoDB is UNVERIFIED, and no answer says that MongoDB lacks ACID or transactions: the comparison is about transaction scope, retry behaviour and modelling cost.

Scope: 30 numbered questions (Q1 to Q30) in four groups (debugging, design, coding, scenario), then five senior-architect defence questions (D1 to D5). Every question is tied to files that really exist in this project. Facts used throughout: Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01), Spring MVC on platform threads, `JdbcClient` over HikariCP (pool 10, connection timeout 1000 ms), PostgreSQL 16 in Docker Compose (real database, never H2, `deadlock_timeout=500ms`, `lock_timeout` 3 s and `statement_timeout` 5 s through the connection init SQL, transaction timeout 5 s), ports 20301 (app), 20302 (PostgreSQL), 20303 (MongoDB, profile `mongo`), fixture `ACC-A` (Asha Rao) and `ACC-B` (Bala Iyer) with `1000000` minor units each (INR 10,000.00), the standard transfer `50000` (INR 500.00), total `2000000`, strategies `CONDITIONAL_UPDATE` (default), `PESSIMISTIC`, `OPTIMISTIC`, `UNSAFE_READ_MODIFY_WRITE` (lab only), lock orders `ID` (default) and `REQUEST` (lab only), isolation `READ_COMMITTED` (default), `REPEATABLE_READ`, `SERIALIZABLE`, retry policy of at most 5 attempts with full-jitter backoff 10..200 ms, 161 declared `@Test` methods in 14 classes (recounted by reading; 203 executions without MongoDB, 247 with it), scenarios S03-01 to S03-12, ADR-001 to ADR-016.

Related documents: [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) (shared numbers N1 to N20), [adr/README.md](adr/README.md), [17-VERIFICATION.md](17-VERIFICATION.md) (check list and known defects 1 to 64), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

## How to use this file

1. Cover the answer, say yours aloud for two minutes, then compare. A strong answer names the mechanism, the evidence you would collect, the trade-off, and what you would not claim.
2. "Follow-ups" are what a good interviewer asks next. "Trade-offs and traps" are the places candidates lose points.
3. "Evidence here" points to the file, test or scenario in this repository that demonstrates the point. Predicted numbers must be replaced by your own measurements once you run the lab; the result tables in [11-PERFORMANCE.md](11-PERFORMANCE.md) and [17-VERIFICATION.md](17-VERIFICATION.md) are blank on purpose.
4. Difficulty marks: (S) solid mid-level, (T) technical lead, (A) architect.
5. Every ASSUMPTION value (a hold time, a round-trip cost, a request rate) is a stated guess used to show the arithmetic: 0.5 ms per round trip, 8 round trips per transfer, 3 ms of row-lock hold. Replace it with a measured value before you use the conclusion.
6. Commands are shown from the `week-03` working directory. Admin calls use the helpers in `scripts/lib.sh` through a throwaway `bash -c`; the token is read from `.run/admin-token` and sent through curl's stdin configuration, never on a command line.

## Index

| Q | Group | Topic | Level | Evidence here |
|---|---|---|---|---|
| Q1 | Debugging | The total changed after a busy hour: the lost update | T | S03-03, `UnsafeAndIsolationTest` |
| Q2 | Debugging | One customer's balance disagrees with the ledger, the total is fine | T | `ReconciliationTest`, 17 section 8 item 12 |
| Q3 | Debugging | Clients receive 503 `try_again` and the `deadlocks` counter climbs | T | S03-06, `RetryExhaustionTest` |
| Q4 | Debugging | Latency up, CPU low, 503 `db_busy`: pool or lock queue | T | S03-10, `db.sh activity`, `db.sh locks` |
| Q5 | Debugging | 503 or 504: which timeout fired | A | 17 section 8 items 3 and 50, `ApiExceptionHandler` |
| Q6 | Debugging | "The customer was charged twice" with idempotency in place | T | S03-01, `idem_key`, 17 section 8 item 60 |
| Q7 | Debugging | Two opposite transfers hang for half a second and one fails | A | S03-06, `DeadlockAndRetryTest` |
| Q8 | Debugging | Spring named parameters and the `int` overload | T | 17 section 8 item 1 |
| Q9 | Design | Idempotency: replay, reuse, race, fresh transaction | A | ADR-009, S03-01 |
| Q10 | Design | The retry policy: what, how often, how long | A | ADR-007, ADR-008, `RetryPolicy` |
| Q11 | Design | Conditional UPDATE, `SELECT FOR UPDATE` or a version column | A | ADR-005, ADR-006, S03-07 |
| Q12 | Design | READ COMMITTED, REPEATABLE READ or SERIALIZABLE | A | ADR-007, S03-08 |
| Q13 | Design | Immutable ledger, balance projection, reconciliation | A | ADR-004, ADR-012 |
| Q14 | Design | Transaction scope: what may run inside the transaction | A | S03-10, ADR-005 |
| Q15 | Design | JDBC or JPA for the money path | A | ADR-010, S03-11 |
| Q16 | Design | The hot account: ceiling, retry storm, mitigations | A | 17 section 8 item 13, S03-07 |
| Q17 | Design | Sizing the pool from the hold time; why bigger can be worse | A | N5, N11, S03-10 |
| Q18 | Design | PostgreSQL versus a MongoDB replica set: transaction scope | A | ADR-011, S03-12 (UNVERIFIED) |
| Q19 | Coding | Write the guarded debit and read the affected row | S | `JdbcSql.DEBIT_GUARDED` |
| Q20 | Coding | Write the two-account transfer with ordered locks | T | `JdbcTransferEngine.conditionalUpdate` |
| Q21 | Coding | Write an idempotent insert that survives concurrent duplicates | T | `JdbcTransferEngine.replayAfterRace` |
| Q22 | Coding | Write full-jitter backoff and its tests | S | `RetryPolicy`, `RetryPolicyTest` |
| Q23 | Coding | Test a race deterministically, without sleeps | T | `IsolationProbe`, `UnsafeAndIsolationTest` |
| Q24 | Coding | Spot the bug: a transfer that writes absolute balances | T | `unsafeReadModifyWrite`, S03-03 |
| Q25 | Scenario | "Use H2 for the lock tests" | T | ADR-002 |
| Q26 | Scenario | "Make every transaction SERIALIZABLE" | A | S03-08, 22 section 3.1 |
| Q27 | Scenario | "Use a document database from the start" | A | ADR-011, S03-12 (UNVERIFIED) |
| Q28 | Scenario | The auditor's query at ten million transfers | A | ADR-012, N16 |
| Q29 | Scenario | Going to a managed database with several replicas | A | [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) |
| Q30 | Scenario | "Product wants no 503 on salary day" | A | S03-07, S03-10 |
| D1 | Defence | A MongoDB adapter in a bank lab | A | ADR-011 |
| D2 | Defence | A deliberately flawed strategy in the repository | A | ADR-006, ADR-014 |
| D3 | Defence | "Immutable" ledger that `TRUNCATE` can empty | A | ADR-004, 17 section 8 item 11 |
| D4 | Defence | Answering 503 `try_again` to a paying customer | A | ADR-008 |
| D5 | Defence | Static admin token, open lab endpoints, root Mongo user, passwords in container environment | A | ADR-014, ADR-015 |

---

## Part A - Debugging questions

### Q1. After a busy hour the sum of all balances is not 20,000.00 any more. Diagnose it. (T)

Answer.
1. State the invariants first. `INV-TOTAL`: the sum of all balances equals the sum of all opening balances (`2000000` for the default fixture). `INV-LEDGER`: per account, `opening + sum(CREDIT) - sum(DEBIT) = balance`. `INV-PAIRED`: every transfer has exactly one DEBIT and one CREDIT of its amount. `GET /audit/reconciliation` returns `ok`, `totalOk`, `unpairedTransfers` and per account `balanceMinor` against `expectedMinor`; `bash scripts/db.sh invariants` computes the same in SQL and prints `inv_total_ok`, `inv_ledger_ok`, `inv_paired_ok`, `inv_nonneg_ok`.
2. Find which strategy ran. The effective values are logged at start (`EngineConfig` prints persistence, strategy, isolation, lock order, lab flag, max attempts, transaction timeout). `UNSAFE_READ_MODIFY_WRITE` is refused as a default unless lab mode is on, and the per-request `strategy` field exists only on `/lab/transfers`.
3. Explain the mechanism. The flawed baseline reads both balances without a lock, decides in Java, optionally waits `gapMs`, then writes ABSOLUTE values (`SET balance_minor = :newAbsolute`). Two transfers that both read 1,000,000 and 1,000,000 both compute from the same inputs; the second writer overwrites the first one's result. A lost update always breaks `INV-LEDGER` for the accounts involved (the ledger has both transfers, the balance reflects one). Whether `INV-TOTAL` breaks depends on the interleaving: two same-direction transfers lose the same amount from both rows and keep the total; two opposite-direction transfers (S03-03 uses mixed directions) can leave 950000 and 950000 (money destroyed) or 1050000 and 1050000 (money created).
4. The CHECK constraints (`balance_minor >= 0`) are satisfied by every intermediate state, so the database never objects.
5. Fix: one statement that checks and changes under the row lock, `UPDATE accounts SET balance_minor = balance_minor - :amount ... WHERE id = :id AND balance_minor >= :amount RETURNING balance_minor`, and a relative credit (ADR-005).
6. PREDICTED for S03-03 with `gapMs` 150 and 8 concurrent workers: the baseline at READ COMMITTED breaks reconciliation within a few rounds; the same load at REPEATABLE READ or SERIALIZABLE aborts the second writer with 40001, the service retries, and the books balance; the default strategy balances. The scenario asserts the correct runs and only reports the broken one.

Follow-ups.
- Does the race need the gap? No; the gap widens the window so the loss is practically certain. Without it the loss is probabilistic (17 section 8 item 14), and the deterministic proof is the barrier-based test `UnsafeAndIsolationTest.unsafeReadModifyWriteAtReadCommittedLosesAnUpdateWhenTwoTransfersOverlap`.
- Could `synchronized` have fixed it? It serialises one JVM, not a second instance, and it hides the real rule.
- Could a constraint have caught it? Only the negative-balance symptom; here nothing went negative.

Trade-offs and traps. Do not answer "raise the isolation level" without saying what the client then sees (40001 aborts and retries, Q12). A run that loses nothing proves nothing about safety. Evidence here: S03-03, `lostUpdateShowsAsBalanceDifferingFromTheLedgerOfTheSourceAccount`, `conditionalUpdateAtReadCommittedLosesNothingForTheSameOverlappingPair`, `theSameUnsafePairAtRepeatableReadIsRetriedAndEndsConsistent`.

### Q2. The total is right, but one customer's balance does not match the sum of their ledger entries. How do you find the cause? (T)

Answer. A balanced total with a wrong account means money moved between accounts without a matching record. Work from the evidence outward.
1. Localise: `GET /audit/reconciliation` lists each account with `balanceMinor`, `openingMinor`, `creditsMinor`, `debitsMinor`, `expectedMinor` and `ok`. The difference `balanceMinor - expectedMinor` is the unexplained amount; the same value with the opposite sign on another account means a balance-only movement.
2. Find the first divergent entry. Each ledger row stores `balance_after_minor`, so a running sum shows where the account left the ledger (read-only; verify on the Mac):

```sql
SELECT l.id, l.account_id, l.direction, l.amount_minor, l.balance_after_minor,
       a.opening_minor + SUM(CASE l.direction WHEN 'CREDIT' THEN l.amount_minor ELSE -l.amount_minor END)
         OVER (PARTITION BY l.account_id ORDER BY l.id) AS running
  FROM ledger_entries l JOIN accounts a ON a.id = l.account_id
 ORDER BY l.account_id, l.id;
```

   Run it through `bash scripts/db.sh psql -- -c '<statement>'` (the statement is visible on the container command line, so it must contain no secret). The first row where `running` differs from `balance_after_minor` is where an entry was recorded against a wrong balance, and a final `running` that differs from `accounts.balance_minor` means a write to `accounts` with no entry.
3. Candidate causes in this code base: (a) a code path that updates `accounts` and forgets the ledger insert (17 section 8 item 12: only reconciliation notices, no constraint does); (b) a lost update from the unsafe strategy; (c) a manual `UPDATE accounts` by someone with the owner role (the append-only trigger protects `ledger_entries` and `transfers`, not `accounts`); (d) on the MongoDB variant (UNVERIFIED), a non-transactional transfer with `failAt=AFTER_DEBIT` leaves the debit in place; (e) the isolation probe, which adds a transfer of 1 minor unit from ACC-B to ACC-A with full ledger lines each run (item 63) and therefore never causes a mismatch, but changes balances by 1.
4. Decide by evidence: the `version` column increments on every guarded write, so an account whose version count disagrees with its number of entries (plus the number of writes with no entry) points at the writer; transfers rows with fewer than two entries show up as `unpairedTransfers`.

Follow-ups.
- Can the database prevent it? A deferred constraint trigger could check `balance = opening + sum(entries)` at commit, at the price of an aggregate in every transfer; the lab keeps the check out of the hot path and makes reconciliation first-class (ADR-012).
- Why store `balance_after_minor`? It makes the replay answer exact (the replay returns the balances after the original transfer, not today's) and gives the running-sum check above.

Trade-offs and traps. Do not "fix" the balance by hand: the ledger is the fact, correct the writer, then add a compensating transfer with its own entries. Evidence here: `ReconciliationTest.moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts`, `aCorruptedBalanceIsReportedForThatAccountAndForTheTotal`, `aTransferWithOnlyADebitEntryIsReportedAsUnpaired`, `ledgerRowsCannotBeDeletedToHideACorruption`.

### Q3. Some clients receive `503 try_again`. The `deadlocks` counter is rising. What is happening and what do you do? (T)

Answer. `503 try_again` with `Retry-After: 1` means the service used all of its attempts on `RetryableTransferException` and nothing moved for that request; the counter `exhausted` counts it. The kinds are `SERIALIZATION` (40001), `DEADLOCK` (40P01), `LOCK_TIMEOUT` (55P03), `VERSION_CONFLICT` and `MONGO_TRANSIENT`.
1. Read the counters: `bash -c '. scripts/lib.sh; admin_get "$(url_of)/admin/stats"'` shows `attempts`, `committed`, `replayed`, `retries`, `serializationFailures`, `deadlocks`, `versionConflicts`, `lockTimeouts`, `mongoTransient`, `exhausted`. `retries / attempts` is the contention rate; `exhausted` above a small fraction means the policy ran out.
2. A rising `deadlocks` counter with the default configuration should be zero: the default lock order is `ID` and two opposite transfers take the smaller account id first. Non-zero means some writer takes locks in a different order. Candidates: the server started with `--lab --lock-order REQUEST`, a new code path that updates the larger id first, a manual script, or a PESSIMISTIC request using `lockOrder=REQUEST`. `lockOrder` is a lab-only field on `/lab/transfers`; the production endpoint cannot select it.
3. Confirm in the database: `log_lock_waits=on` and `deadlock_timeout=500ms` are set in `compose.yaml`, so `docker logs pocketbank-w03-db` (the container name, no Compose variables needed) shows "process ... still waiting" and "deadlock detected" lines with both statements; `bash scripts/db.sh locks` shows waiting sessions and blocking pids while it happens.
4. Mitigate: restore a single lock order; keep the retry (it is correct: the victim's transaction rolled back); ask clients to retry with the SAME `Idempotency-Key` (Q9). Do not raise `max-attempts` blindly: it lengthens the worst case (Q10).

PREDICTED for S03-06 part A (`lockOrder=REQUEST`, `gapMs` 200, A to B and B to A together): both transfers end 200 or 201, the `deadlocks` counter is at least 1 (timing dependent, so it is only reported when it is 0), a victim made two or more attempts, and the books balance; part B with `lockOrder=ID` shows 0 deadlocks. Victim latency about 0.2 + 0.5 + 0.2 = 0.9 to 1.0 s (N9, ILLUSTRATIVE).

Follow-ups.
- Why 503 and not 500? Capacity and contention, not a defect; nothing moved and a retry is safe.
- Why does the victim not hang forever? PostgreSQL's detector aborts one session after `deadlock_timeout`; `lock_timeout` 3 s caps any other wait.

Trade-offs and traps. A deadlock is not a failure of the database; it is a design signal. Evidence here: S03-06, `DeadlockAndRetryTest.oppositeDirectionsWithRequestLockOrderDeadlockAndBothFinallyCommit`, `lockOrderIdNeverDeadlocksForTheSameOppositePair`, `RetryExhaustionTest.aDeadlockVictimGets503TryAgainWithRetryAfterAndNothingMovedForThatRequest`. 17 section 8 items 24 and 54 state that deadlock outcomes are timing dependent and that no log line is collected by the scenario.

### Q4. Latency is climbing, application CPU is low, and the API returns `503 db_busy`. What do you check? (T)

Answer. Low CPU with rising latency means threads are waiting, not working. They wait for a connection, for a row lock, or for the database. Separate them:
1. Pool: `/admin/stats` returns `pool.active`, `idle`, `pending`, `total`, `max`. `pending > 0` with `active = max` is pool saturation: demand is above `pool / hold time`.
2. Locks versus slow work: `bash scripts/db.sh activity` prints `app_connections`, `active_sessions` and `waiting_sessions`; `bash scripts/db.sh locks` prints waiting sessions with `blocking_pids`. If many sessions wait on locks, hold time is dominated by a lock queue (a hot account, Q16, or a slow transaction holding rows, Q14). If sessions are active running statements, check the statement (`EXPLAIN`, Q28 and S03-09). If sessions are `idle in transaction`, code holds a transaction open while doing something else.
3. Threads: `bash scripts/thread-dump.sh` shows many Tomcat threads parked in the Hikari acquire path.
4. Cause versus symptom: Hikari waited `connection-timeout` (1000 ms) and gave up, so `db_busy` is the symptom (`CannotGetJdbcConnectionException` mapped by `ApiExceptionHandler`). Little's Law: with pool 10 and W = 4 ms the ceiling is 2,500 per second (N5); if a lock queue makes W = 1 s the same pool completes 10 per second and `L = lambda x W` explodes (N12).

PREDICTED for S03-10 part B (pool 3, a lab transfer with `gapMs` 2000 holding row locks while others queue): at most 3 / 2.004 = 1.5 transfers complete per second; waiting requests time out at 1 s with 503 (`db_busy`) or end at 504; every answer is one of 200, 201, 503, 504; the books balance; after the holds end the system answers normally. A restart is not needed and would destroy the evidence.

Follow-ups.
- Why is `db_busy` 503? Capacity exhausted, retry later is safe (`Retry-After: 1`).
- How do you alert earlier? Pool `pending` above 0 for several seconds, the `retries` rate, lock-wait count from the database; metric names UNVERIFIED (check C-05).

Trade-offs and traps. Doubling the pool moves the wait into the database (section Q17). Evidence here: S03-10, `scripts/db.sh locks`, `RetryExhaustionTest` for the 503 mapping. 17 section 8 item 50: a lock timeout that exhausts its attempts answers `try_again`, not `db_busy`, so the two 503 bodies tell you which wait it was.

### Q5. The API answered 503 once and 504 another time for what looks like the same slowness. Which timeout fired? (A)

Answer. Five different bounds exist and each maps to a distinct outcome:

| Bound | Setting here | SQLSTATE or exception | Result |
|---|---|---|---|
| Waiting for a pooled connection | Hikari `connection-timeout` 1000 ms | `CannotGetJdbcConnectionException` | 503 `db_busy`, `Retry-After: 1` |
| Waiting for a row lock | `lock_timeout` 3 s via `connection-init-sql` | 55P03 | retried as `LOCK_TIMEOUT`; after 5 attempts 503 `try_again` (17 section 8 item 50) |
| Detecting a deadlock | `deadlock_timeout` 500 ms in Compose (PostgreSQL default 1 s) | 40P01 | retried as `DEADLOCK`; the other transaction continues |
| One statement | `statement_timeout` 5 s | 57014 | 504 `deadline_exceeded` (not retried) |
| One transaction attempt | `TransactionTemplate` timeout 5 s (`pocketbank.transaction-timeout-seconds`) | `TransactionTimedOutException` | 504 `deadline_exceeded` |

Inside a Spring transaction the remaining transaction time becomes the statement timeout and overrides any default, so the 5 s transaction timeout is the effective bound for statements in a transfer (17 section 8 item 3); `lock_timeout` is applied independently through the init SQL and is shorter, so a lock wait ends first at 3 s. Worst case of one request (N7): 5 attempts x 5 s + about 150 ms of backoff = about 25.2 s, or about 15.2 s when every attempt ends at the 3 s lock timeout (PREDICTED from the settings, not measured).

Follow-ups. Why is 57014 not retried? The statement already consumed its whole budget; repeating it would multiply the cost of a slow query. Why is the lock timeout shorter than the statement timeout? A waiter should give up before the holder's budget is spent, so the waiter's retry has a chance.

Trade-offs and traps. Do not set `lock_timeout` above the transaction timeout; the transaction timeout would fire first and the retryable path would never run. The 504 mapping is not forced by any scenario (17 section 8 item 54). Evidence here: `ApiExceptionHandler`, `SqlStates`, `SqlStatesTest` (14), `RetryExhaustionTest`, `ApiErrorShapeTest`.

### Q6. A customer was charged twice although the API has idempotency keys. What do you check? (T)

Answer. Idempotency is a contract between client and server: the server makes a key safe, the client must reuse it. Candidates in order of likelihood:
1. The client generated a new key for the retry. Two `transfers` rows with different keys, the same `from_account`, `to_account` and `amount_minor` within seconds is the signature (read-only query grouped by those columns and `date_trunc('second', created_at)`). The server cannot know two intentions are one.
2. A layer regenerated the key: a gateway or SDK that adds its own key per attempt, or a retry wrapper that rebuilds the request. In this repository the scripts use `idem_key <prefix> <n>`, which returns the SAME key for the same arguments within one shell process (17 section 8 item 60), so a script that calls it twice with the same `n` replays instead of creating a new transfer; and `TransferClient` builds keys from a prefix plus a counter (a prefix of 2..58 characters, item 27).
3. The same key was reused for a different body: that is 422 `idempotency_key_reused` and nothing moves, so it cannot cause a second charge.
4. The two requests hit different databases or adapters (a test instance and a real one): keys are unique per database, not global.
5. The server really executed twice: only possible if the unique constraint `transfers_idempotency_key_key` is missing or the key was never sent (a missing header is 400, not a transfer).

Prove the server side with the contract tests: `concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays` (many threads, one key: exactly one commit, the rest `replayed:true`), `replayDoesNotAddLedgerEntries`, `keyReusedWithAnotherAmountGives422IdempotencyKeyReusedAndMovesNothingMore`.

PREDICTED for S03-01: the first call is 201 with `replayed:false` and `attempts:1`; the replay is 200 with `replayed:true`, the SAME `transferId`, balances unchanged, two ledger entries in total.

Follow-ups. How long does a key live? Forever (17 section 8 item 18), because it is a column of `transfers`; that is a growth issue, not a correctness issue. What if the first request is still running when the retry arrives? The second request either waits on the unique index entry (then fails with 23505 and replays) or, when the first has already committed, replays at the pre-check.

Trade-offs and traps. "We use idempotency" is a claim about the client too. Evidence here: S03-01, `TransferContractTest`, ADR-009.

### Q7. Opposite-direction transfers between the same two accounts hang for about half a second and one of them is retried. Explain it. (A)

Answer. Transaction T1 moves A to B and T2 moves B to A. If T1 locks A then B, and T2 locks B then A, each holds one row and waits for the other: a cycle. PostgreSQL does not check for cycles when a lock wait starts (that would be expensive); a waiter that has waited `deadlock_timeout` runs the detector, finds the cycle, aborts one transaction with SQLSTATE 40P01 and lets the other proceed. With the Compose setting of 500 ms the victim loses at least half a second (N9).

The lab provokes it on purpose: `POST /lab/transfers` with `"lockOrder":"REQUEST","gapMs":200` locks `from` first, sleeps 200 ms holding that lock, then locks `to`. With `"lockOrder":"ID"` (the default and the only production behaviour) both transactions lock the smaller id first: T2 simply waits for T1 and there is no cycle, because acquisition order is a total order. The rule is the classic one: acquire resources in a global order. The code makes the order explicit twice: the engines compare account ids as strings (`from.compareTo(to)`), and the SQL that sorts uses `COLLATE "C"` so SQL and Java agree on which id is smaller (otherwise an index collation could order `ACC-a` and `ACC-B` differently from Java and bring the cycle back).

After the abort the service classifies 40P01 as `DEADLOCK`, backs off with full jitter, and retries the whole transaction. Both transfers end committed; `deadlocks >= 1` and `retries >= 1` are the evidence.

Follow-ups.
- Does the pessimistic strategy deadlock too? With `lockOrder=REQUEST` yes (two `SELECT ... FOR UPDATE` statements in request order); with `ID` it locks both rows in one ordered statement (`ORDER BY id COLLATE "C" FOR UPDATE`) and does not (`pessimisticWithRequestLockOrderAlsoDeadlocksAndRecovers`, `pessimisticWithLockOrderIdNeverDeadlocksEither`).
- What about three accounts? The same rule extends: lock all in id order.

Trade-offs and traps. Ordered locking prevents deadlocks only if every writer follows it; one script that updates accounts in request order reintroduces the problem. Evidence here: S03-06, `DeadlockAndRetryTest`, `JdbcSql.LOCK_BOTH_ORDERED`.

### Q8. A query fails or binds the wrong value only for some statements: `.param("limit", limit)`. What is going on? (T)

Answer. Overload resolution in `JdbcClient.StatementSpec`: `param(Object)` (positional), `param(String, Object)` (named) and `param(Object, int sqlType)` (positional with a SQL type). A call `.param("limit", limit)` where `limit` is a primitive `int` matches `param(Object, int)` exactly, with no boxing, so the String `"limit"` is bound as a positional value with SQL type `limit`; named and positional parameters get mixed and the statement fails or binds the wrong thing. `long` and `double` arguments do not match the `int` overload, so the many `long` money parameters (`.param("amount", cmd.amountMinor())`) are not affected (verify by reading and on the first compile). The rule recorded as 17 section 8 item 1 is to box every `int`, `short` and `byte` argument: `LabController.statement` does it with `.param("limit", Integer.valueOf(limit))`. The finding came from a static review; it is not confirmed by a compile or a run (checks C-01, C-04).

Follow-ups.
- How do you prevent it? A statement-level test with the real database for every method that passes an int (the contract tests exercise `limit` through `ledgerLimitBoundsAreEnforced`), a review checklist line (see [15-LEADERSHIP.md](15-LEADERSHIP.md), code review section), or `MapSqlParameterSource`.
- Why does the money path not hit it? Amounts and balances are `long`; counts are `long` in SQL; only paging limits are `int`.

Trade-offs and traps. This is the typical failure of a framework upgrade nobody has run: `JdbcClient` signatures on Spring Framework 7 are UNVERIFIED (item 22). Evidence here: `JdbcSql`, `LabController.statement`, ADR-010.

---

## Part B - Design questions

### Q9. Design the idempotency of `POST /transfers`: what exactly is promised, and how does it survive a race? (A)

Answer. The promise: one `Idempotency-Key` (8..64 characters of `[A-Za-z0-9_-]`) moves money at most once (`INV-ONCE`). Four cases, all implemented in the engines:

| Situation | Behaviour |
|---|---|
| New key | One transaction: money movement, `transfers` row with the key, two ledger entries; answer 201, `replayed:false` |
| Known key, same from, to and amount | No write; the stored transfer id and the balances AFTER it (from the two ledger lines) are returned: 200, `replayed:true` |
| Known key, different from, to or amount | 422 `idempotency_key_reused`; nothing moves |
| Two concurrent requests, same new key | Both pass the pre-check; the first insert wins; the loser fails on the unique constraint `transfers_idempotency_key_key` (SQLSTATE 23505) |

The race is the interesting part. PostgreSQL aborts the loser's transaction at the failed insert, so the transaction cannot be used to read the winner's row. The engine therefore catches the violation OUTSIDE the transaction template and re-reads the key in a NEW short READ_COMMITTED transaction (`replayAfterRace`, `lookupReplayFresh`), which now sees the committed winner and answers as a replay. A second ordering exists (17 section 8 item 25): two same-key requests against an account holding exactly the amount, where the winner's debit makes the loser's guarded debit match 0 rows and raise `InsufficientFundsException`; that path also re-reads the key in a fresh transaction before it answers 422, so a request that actually committed under its key never gets `insufficient_funds`. The same logic is repeated in the JPA and Mongo engines (duplicate key code 11000 there) and the contract tests check all three adapters.

Why the key lives in `transfers`: the unique constraint is the arbiter, and key and effect commit atomically; there is no key table to clean and no window where the key exists without the transfer. What is not stored: rejections (422 and 503). A retry after `insufficient_funds` is a fresh attempt, which is right because the balance may have changed. Costs: keys never expire (item 18), no request fingerprint beyond from, to and amount, and a replay returns the original balances, not the current ones.

Follow-ups.
- Why compare from, to and amount rather than the whole body? Those are the money-bearing fields; extra fields on `/lab/transfers` are options, not intent.
- Is a replay a read? Yes: two statements, no locks on `accounts`.
- Could the client use the `transferId` as the key? Only if it creates the id; here the server generates the UUID.

Trade-offs and traps. An idempotency table storing full responses (payment-provider style) also replays errors; the lab chose the smaller design and states the gap. Evidence here: ADR-009, S03-01, `TransferContractTest.concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays`, `concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422`, `keyReusedWithAnotherAccountPairGives422IdempotencyKeyReused`, `SchemaConstraintsTest.duplicateIdempotencyKeyIsRejectedByTheUniqueConstraint`.

### Q10. Design the retry policy of the transfer service: what is retried, how often, with what delay, and what bounds the worst case? (A)

Answer.
1. What: only `RetryableTransferException` (kinds `SERIALIZATION`, `DEADLOCK`, `VERSION_CONFLICT`, `LOCK_TIMEOUT`, `MONGO_TRANSIENT`). Business errors (insufficient funds, unknown account, key reuse), injected failures, statement timeouts (57014) and unknown exceptions are never retried: a retry cannot change their outcome, or would repeat an expensive failure.
2. Safety: a retried attempt is a whole new transaction (the failed one rolled back), so retry cannot double-apply money; the replay path covers a commit whose acknowledgement was lost.
3. How often: at most 5 attempts (`pocketbank.retry.max-attempts`, validated 1..20).
4. Delay: full jitter, `random(0, min(200, 10 x 2^(attempt-1)))` ms (N7): ceilings 10, 20, 40, 80 ms after attempts 1 to 4. Randomising the whole interval spreads competing transactions apart; a fixed or lightly jittered delay lets the same crowd collide again in lock-step.
5. Bound: each attempt is bounded by the 5 s transaction timeout and each lock wait by 3 s, so the worst request is about 25.2 s (about 15.2 s when lock waits dominate); after the last attempt the client gets 503 `try_again` with `Retry-After: 1` and the same key is safe to retry.
6. One policy in the service, none in the engines: each `TransferEngine.transfer` performs exactly ONE attempt in ONE transaction, so JDBC, JPA and Mongo share identical retry semantics and the counters (`retries`, `exhausted`) mean the same thing.

Why bounded: an unbounded retry on a hot row is a retry storm (Q16): every failed attempt adds database work while the pool is busiest. Why not retry at the HTTP layer: a gateway that retries a POST without the key header is the double-charge scenario (Q6); retries must carry the key.

Follow-ups. Where does the client's retry fit? It should add its own jittered backoff and a retry budget; `Retry-After: 1` from every response makes a synchronised herd one second later. How would you tune `max-attempts`? From the measured `exhausted` fraction at the expected contention, not from a guess (22 section 8 reversal row for ADR-008).

Trade-offs and traps. Retrying `LOCK_TIMEOUT` three seconds at a time is slow; the attempt budget is the real limit. Evidence here: ADR-007, ADR-008, `RetryPolicy`, `RetryPolicyTest` (10), `RetryExhaustionTest` (3), `DeadlockAndRetryTest.anInjectedFailureIsNotRetried`, `insufficientFundsIsNotRetried`.

### Q11. Atomic conditional UPDATE, `SELECT ... FOR UPDATE`, or an optimistic version column: which and why? (A)

Answer. Three ways to make "debit only if the money is there" safe:

| Approach | Statement shape | Concurrency behaviour | Cost |
|---|---|---|---|
| Conditional UPDATE (default, `CONDITIONAL_UPDATE`) | `UPDATE accounts SET balance_minor = balance_minor - :a, version = version + 1, updated_at = :now WHERE id = :id AND balance_minor >= :a RETURNING balance_minor` | Concurrent debits queue on the row lock; after the wait PostgreSQL re-evaluates the `WHERE` on the newest committed row version, so the guard sees the money already spent | One statement; lock held from the UPDATE to the commit (about 3 ms, N3) |
| Pessimistic (`PESSIMISTIC`) | `SELECT id, balance_minor FROM accounts WHERE id IN (:a,:b) ORDER BY id COLLATE "C" FOR UPDATE`, check in Java, plain updates | Same serialisation, but the lock spans one extra round trip and Java code | Hold 3.5 ms (N8), about 286 against 333 per second on one row; JPA `PESSIMISTIC_WRITE` also blocks foreign-key checks from other transactions (PostgreSQL documentation, verify) |
| Optimistic (`OPTIMISTIC`) | read both rows with `version`, then `UPDATE ... SET balance_minor = :new, version = version + 1 WHERE id = :id AND version = :v` | No waiting, but a stale write matches 0 rows and the transaction is retried | k contenders on one row: k(k + 1) / 2 attempts for k winners (55 for 10, N6); bounded retries shed the crowd |

The decision (ADR-005, ADR-006): the funds rule is a single-row inequality, so the check belongs inside the statement. Hold time is smallest, there is no retry loop, and a caller who forgets to lock cannot bypass the rule. Optimistic wins when conflicts are rare and the update is computed from a long read (editing a profile); a merchant account has conflicts by design. Pessimistic wins when a decision needs several rows read together or an external input between read and write. All three are implemented so S03-07 can report `retries`, `versionConflicts` and `exhausted` under low contention (random pairs over ten accounts) and high contention (one hot account); the scenario asserts invariants only.

A subtle point: 0 rows from the guarded debit means the account is missing or the money is not there, and the second write must never run (17 section 8 item 5): the engine re-checks existence (404 `unknown_account` against 422 `insufficient_funds`) and returns. The existence of both accounts is checked first (`requireBothExist`, item 26), so an unknown target never produces 422.

Follow-ups.
- Why does the `RETURNING` matter? It returns the new balance without another statement, which feeds `balance_after_minor` of the ledger entry.
- What does `balance_minor >= :a` do for exactly the balance? It passes (`spendingTheWholeBalanceIsAllowedAndOneMoreMinorUnitIsRefused`).
- Why also a CHECK constraint `balance_minor >= 0`? Defence in depth: a future buggy path becomes an error instead of a negative balance; it did not protect the unsafe baseline from losing updates (Q1).

Trade-offs and traps. "Atomic" is not magic: the atomicity is the row lock plus the re-check of the predicate after the wait (verify with `bash scripts/db.sh locks` and the scenario S03-04: 30 concurrent transfers of 50000 against 100000 give exactly 2 commits and 28 `insufficient_funds`). Do not claim a lock-free design: it is a short lock. Evidence here: ADR-005, ADR-006, S03-02, S03-04, S03-07, `TransferContractTest.insufficientFundsGives422AndNothingIsWritten`, `conditionalUpdateStrategyPreservesTheTotalUnderConcurrency`, `optimisticStrategyPreservesTheTotalUnderConcurrency`.

### Q12. Which isolation level should a transfer use: READ COMMITTED, REPEATABLE READ or SERIALIZABLE? (A)

Answer. In PostgreSQL READ COMMITTED gives each statement its own snapshot; REPEATABLE READ gives one snapshot per transaction (snapshot isolation) and aborts a writer that tries to update a row changed since the snapshot with 40001; SERIALIZABLE adds predicate tracking and aborts one of any set of transactions whose combined effect no serial order could produce. The lab shows three anomalies through `/lab/isolation-probe` (two threads, two connections, latches and barriers, never sleeps):

| Probe | READ COMMITTED | REPEATABLE READ | SERIALIZABLE |
|---|---|---|---|
| non-repeatable read (T1 reads `ACC-A` twice while T2 commits a transfer to it) | anomaly observed | not observed | not observed |
| write skew (two transactions each subtract 150 from a DIFFERENT `lab_joint` row when the sum stays >= 0) | anomaly (final sum below 0) | anomaly (both commit) | one transaction aborts with 40001 (`secondTransaction: aborted_40001`) |

PREDICTED from PostgreSQL's documented behaviour (verify on the Mac, checks C-05, C-06). For the transfer itself the invariant is a single-row inequality enforced by one guarded statement, which is correct at READ COMMITTED because the guard is re-evaluated after the lock wait; so the default is READ COMMITTED (ADR-007). Stronger levels would turn lock waits into aborts and retries (N13: ten writers of one row give one commit and nine 40001 in the first round).

When stronger is needed: a rule that spans rows and cannot be written as one statement (the `lab_joint` sum rule, "at most N pending transfers per customer across accounts"). Then use SERIALIZABLE for that transaction only, with the bounded retry already in `TransferService`. The flawed baseline demonstrates the same point from the other side: at REPEATABLE READ and SERIALIZABLE the second writer of the same row aborts with 40001, the retry re-reads fresh data and the result is consistent; at READ COMMITTED it silently overwrites.

Follow-ups.
- Does READ COMMITTED allow dirty reads in PostgreSQL? No: PostgreSQL treats READ UNCOMMITTED as READ COMMITTED.
- Why does the idempotency re-read use a fresh READ COMMITTED transaction? A snapshot isolation level would hide the concurrent winner until the transaction ends (Q9).
- Does the isolation level reach the database? The engines use one `TransactionTemplate` per level over one transaction manager; whether `SHOW transaction_isolation` inside a transaction reports it is check C-05, and 17 section 8 item 59 states the one-manager assumption.

Trade-offs and traps. "SERIALIZABLE makes it safe" means "the application must retry". Evidence here: ADR-007, S03-08, `UnsafeAndIsolationTest` (13 tests, including `nonRepeatableReadIsObservedAtReadCommitted`, `writeSkewHappensAtRepeatableReadAndBothTransactionsCommit`, `writeSkewIsPreventedAtSerializableBecauseOneTransactionAbortsWith40001`). Every probe run adds one transfer of 1 minor unit from `ACC-B` to `ACC-A` (17 section 8 item 63).

### Q13. Design the ledger: why immutable entries plus a balance column, and how does reconciliation fit? (A)

Answer.
1. Facts versus cache: `ledger_entries` rows (DEBIT then CREDIT per transfer, `UNIQUE (transfer_id, direction)`, `balance_after_minor`) are the facts; `accounts.balance_minor` is a projection maintained in the same transaction so the funds check is one primary-key statement.
2. Immutability: a `BEFORE UPDATE OR DELETE` trigger (`pb_ledger_immutable`) raises SQLSTATE `P0001` on `ledger_entries` and `transfers`. This is a guard against application bugs, not an audit-grade control: `TRUNCATE` is not blocked by a row trigger, and the owner or a superuser can drop the trigger (17 section 8 item 11; D3).
3. Corrections are new entries, never edits: a reversal is a second transfer with its own pair of entries and its own key.
4. Reconciliation (ADR-012): `INV-TOTAL` (sum of balances equals sum of openings), `INV-LEDGER` (per account `opening + credits - debits = balance`) and `INV-PAIRED` (each transfer has exactly one DEBIT and one CREDIT of its amount, and no third entry). `INV-NONNEG` is also a CHECK, `INV-IMMUTABLE` the trigger, `INV-ONCE` the unique constraint. The auditor calls `GET /audit/reconciliation`; `bash scripts/db.sh invariants` runs the SQL form and exits non-zero on failure.
5. Why both: constraints enforce per-row rules; they cannot say "the ledger explains the balance". A code path that updates the balance and forgets the ledger insert (item 12) passes every constraint and is caught only by reconciliation.

Cost: three extra statements per transfer (N1) and about 1.5 ms of ASSUMED lock hold, which lowers the hot-account ceiling from about 667 to 333 per second against a balance-only design (22 section 3.3). Benefit: auditability and a detectable corruption.

Follow-ups.
- Why `balance_after_minor` on each entry? Replay answers and the running-sum diagnostic of Q2.
- Event sourcing instead? The ledger already is the event table; deriving the balance only from events makes the funds check O(entries) unless snapshots exist (22 section 3.2).
- What about `transfers` having no entry for a rolled-back attempt? Nothing is written: the whole transaction rolls back (S03-05).

Trade-offs and traps. Do not claim "immutable" without the qualifier. Evidence here: ADR-004, ADR-012, `SchemaConstraintsTest.ledgerEntriesRejectUpdateAndDeleteWithTheAppendOnlyTrigger`, `truncateIsNotBlockedByTheTriggerAndWorksInsideARolledBackTransaction`, `ReconciliationTest` (8).

### Q14. What may run inside the transfer transaction, and what must not? (A)

Answer. A transfer holds two row locks and one pooled connection for its whole transaction (N1, N3). Everything inside the transaction therefore multiplies two scarce things at once. The rule: inside the transaction only database statements that are part of the invariant (guarded debit, credit, `transfers` row, two ledger entries); outside it, validation, key checks that can be done first, and every remote call.

The lab proves the cost with `gapMs`: a lab transfer that sleeps 2 s between its two writes holds the first row lock and the connection for 2 s. A second transfer touching the same account waits (and holds its own connection while it waits); with a pool of 3 the ceiling is 3 / 2.004 = 1.5 per second (N5); waits over 1 s on the pool become 503 `db_busy`, waits over 3 s on the lock become 55P03. The same arithmetic applies to a production design that calls a fraud service, a notification service or an external bank inside the transaction: at 800 ms per call a pool of 10 supports 10 / 0.8 = 12.5 transfers per second instead of 2,500 (ILLUSTRATIVE), and every slow call extends row-lock hold time on hot accounts.

Design consequences: (1) fraud checks before the transaction; (2) notifications after the commit, through an outbox row written in the same transaction and published asynchronously (Week 11 and 15); (3) a transfer that must involve an external bank is a saga with a pending state, never a longer local transaction (22 section 3.7); (4) bound everything: `lock_timeout`, `statement_timeout`, transaction timeout (Q5) so a stuck transaction cannot hold locks forever.

Follow-ups. What about the idempotency pre-check inside the transaction? It is two cheap reads and gives a consistent view with the writes; the cost is small compared with a network call. Could the ledger inserts move out? No: balance and ledger must commit together or INV-LEDGER breaks.

Trade-offs and traps. `idle in transaction` sessions (a transaction opened and left waiting for the application) are the same disease; `idle_in_transaction_session_timeout` is the production backstop (not set in this lab, ASSUMPTION for a managed instance). Evidence here: S03-10, S03-05 (`failAt` proves everything inside rolls back together), `TransferContractTest.injectedFailureAfterDebitRollsBackBothLegs`.

### Q15. JDBC or JPA for the money path? (A)

Answer. Both are implemented behind the same `TransferEngine` port and the same 43 contract tests (`JdbcTransferEngine`, `JpaTransferEngine`), so the comparison is concrete.

| Aspect | JDBC (`JdbcClient`, primary) | JPA (plain `EntityManager`, comparison) |
|---|---|---|
| Statements | Every statement visible in `JdbcSql` (163 lines) | Native `UPDATE ... RETURNING` for the guarded debit; Hibernate generates the rest |
| Optimistic | Hand-written `WHERE version = :v` and a 0-row check | `@Version`; a stale flush raises `OptimisticLockException`, mapped to `VERSION_CONFLICT` (exact exception types UNVERIFIED on Hibernate 7, item 58) |
| Pessimistic | `SELECT ... FOR UPDATE ... ORDER BY id COLLATE "C"` in one statement | `em.find(..., PESSIMISTIC_WRITE)` per account in id order |
| Lock visibility | Lock scope equals the statement you read | Lock scope depends on flush order and entity state |
| Unsafe baseline | Supported (lab only) | `UnsupportedOptionException` (400 `unsupported_option`) |
| Risk | The `int` overload trap (item 1) | The first-level cache and flush timing; one transaction manager must be the `JpaTransactionManager` (item 59) |

The reason JDBC is primary: this week studies lock scope, statement count and hold time, which an ORM hides. The guarded debit stays a native statement in JPA too, because a managed-entity update (`from.balanceMinor -= amount`) computes the new value in Java from a possibly stale read, which is exactly the flaw of Q24 unless a lock or version protects it. JPA is a good tool for CRUD aggregates; the money path is a handful of statements where explicitness is worth the typing. S03-11 reports counters for both adapters and asserts only the same invariants; statement counts are not collected (item 54).

Follow-ups. Would Spring Data repositories change this? They add convenience and hide even more; the project deliberately avoids them. What does JPA cost in the hold time? A flush per leg (the engine flushes after each write to keep `failAt` placement honest), so statement count is higher; reported, not measured.

Trade-offs and traps. "ORM or no ORM" is not the question; "who decides the lock scope" is. Evidence here: ADR-010, S03-11, `JdbcTransferContractTest`, `JpaTransferContractTest` (each runs the 43 inherited tests).

### Q16. One merchant account receives every transfer. What is the throughput ceiling, what does optimistic locking do to it, and what can you change? (A)

Answer. Every transfer to the merchant updates its row, so all of them serialise on that row lock. The ceiling is `1 / lock hold time` (17 section 8 item 13): with the ASSUMED 3 ms hold (N3) about 333 transfers per second, whatever the pool size, the thread model or the number of application instances. Offered load above that queues; Little's Law (`L = lambda x W`) shows the queue: at 500 per second offered and W grown to 1 s, L = 500 requests in flight against a pool of 10 (N12). Waiters hold pooled connections, so unrelated transfers (other accounts) starve too: a hot account is a pool problem as well.

Optimistic locking on this row is worse than waiting: every contender reads the same version, one wins per round, the rest retry. k contenders cost k(k + 1) / 2 attempts for k commits (N6), and with the bounded policy a lock-step crowd above 5 is shed as 503 `try_again`. `versionConflicts` rises while `committed` stays flat: that is the retry storm. S03-07 contrasts all three strategies under low contention (random pairs over ten accounts) and high contention (hot account) and reports `retries`, `versionConflicts`, `exhausted`, committed and elapsed time, never asserting numbers.

Mitigations (design text, not implemented; 22 section 6 has the arithmetic): shorten the hold (fewer round trips after the first UPDATE: one multi-row ledger insert saves one, 2.5 ms gives 400 per second); split the merchant balance into N sub-accounts and credit one by hash (8 buckets lift the account ceiling to about 2,664, after which the pool is the next limit at 2,500 for pool 10); append ledger entries only and project the merchant balance asynchronously in batches (the balance lags; debits from the merchant need a different rule); admission before the lock (a bounded queue, Week 15) which smooths a burst but does not raise the ceiling.

Follow-ups. Why does a bigger pool not help? More connections just lengthen the lock queue (22 section 3.9). Does lock order matter here? Yes: with `ID` a hot account that has the smallest id is locked first and held for the whole transaction (3 ms), one with the largest id is held 2.5 ms; choosing ids is not a design lever, but it shows the hold is the quantity that matters.

Trade-offs and traps. Do not propose sharding: a single row cannot be sharded, only split. Evidence here: S03-07, `TransferClient --mode hot-account`, `DeadlockAndRetryTest.optimisticConflictsAreCountedAndTheTotalIsPreserved`.

### Q17. How do you size the connection pool for transfers, and why can a bigger pool make things worse? (A)

Answer. Little's Law: `L = lambda x W`. A pool of N connections with transaction time W completes at most `N / W` transactions per second. Default pool 10, W = 4 ms (8 round trips x 0.5 ms, ASSUMPTION): ceiling 2,500 per second (N5). Required pool for a target rate: `lambda x W`; at 300 transfers per second and 4 ms that is 1.2 connections on average, so 10 is generous; the pool is sized for bursts and for slow outliers, not for the mean.

Three effects make a bigger pool worse: (1) all connections of all instances share `max_connections` (N10: about 90 usable of 100; a pool of 100 takes all of it and leaves nothing for administration or a second instance; 9 instances at pool 10); (2) when W grows because work serialises on one row, W rises with the pool and the ceiling `N / W` does not; (3) each extra backend is a process with memory and scheduling cost, and concurrent writers of one row are not faster, only more numerous. The 1000 ms connection timeout turns overload into an honest, fast 503 `db_busy` instead of an unbounded queue (N11: 200 simultaneous requests at W = 4 ms all fit; at W = 2 s about 190 give up at 1 s).

Procedure: measure W at p50 and p99 for the transfer transaction, compute `lambda x W` for the burst, add headroom, then check the total across instances against the connection budget before touching the pool property. `start.sh --pool N` sets both `maximum-pool-size` and `minimum-idle` (1..50; the isolation probe needs 3 or more).

Follow-ups. Why is `minimum-idle` equal to the maximum? A fixed-size pool avoids resizing under load. What changes with a pooler such as PgBouncer or RDS Proxy? Server connections are capped at the proxy, but lock hold time is unchanged and session state needs care (14-CLOUD-MAPPING).

Trade-offs and traps. The per-attempt hold time includes lock waits, so W is not constant: under contention it is dominated by the queue (Q16). Evidence here: S03-10 (pool 3 with a 2 s hold), `application.properties`, [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 4.

### Q18. Compare the PostgreSQL transfer with the MongoDB replica-set variant: what is different, and what is not? (A) (UNVERIFIED)

Answer. The whole variant is UNVERIFIED (checks C-13, C-14): image, keyfile, replica-set initialisation, driver and transaction behaviour were never run. The comparison is about transaction scope, retry behaviour and modelling cost, not about a missing capability: MongoDB supports multi-document transactions on a replica set (hence the single-node set `rs0`), and the transactional variant aims at the same invariants.

| Aspect | PostgreSQL (primary) | MongoDB variant (UNVERIFIED) |
|---|---|---|
| Atomic unit | One SQL transaction at a chosen isolation level | One `ClientSession` transaction, read concern snapshot, write concern majority; isolation not selectable (`isolation` and `lockOrder` are ignored and reported) |
| Guarded debit | `UPDATE ... WHERE balance_minor >= :a RETURNING` | `findOneAndUpdate` with a `balanceMinor >= amount` filter |
| Conflict behaviour | Row locks queue writers; deadlocks possible, detected | No row-lock queue in the same sense: a concurrent write conflict surfaces as WriteConflict (code 112, label `TransientTransactionError`) and the attempt is retried (`mongoTransient`) |
| Optimistic | `versionConflicts` counter | Version filter inside a snapshot transaction; a conflicting commit appears as WriteConflict, so `versionConflicts` stays 0 (17 section 8 item 52) |
| Ledger id | `bigserial` | Ids from one `counters` document incremented inside every transaction: a global conflict point, heavy retries, possible 503 `try_again` (item 51, N17) |
| Strategies | all four (jdbc), three (jpa) | `CONDITIONAL_UPDATE` and `OPTIMISTIC`; `PESSIMISTIC` and `UNSAFE_READ_MODIFY_WRITE` give 400 `unsupported_option` |
| Partial-failure demo | not possible (one transaction) | `transactional=false` (lab only): independent writes, with `failAt=AFTER_DEBIT` the debit stays and reconciliation reports `INV-LEDGER` and `INV-TOTAL` broken |
| Retry | the same service policy | the same service policy; the driver's `withTransaction` helper is NOT used so retries stay visible |

What carries over: the idempotency unique index (key in the `transfers` collection), the reconciliation invariants, the error shapes (400 `unsupported_option`, 503 `db_busy` for an unreachable server via `MongoUnavailableException`). What it teaches: a document model that needs a counter or a multi-document invariant pays in retries; the data model decides the contention, not the product. The application uses the root user (item 17), the keyfile and password are generated per run, and the opt-in test class is SKIPPED, never counted as passed, without `POCKETBANK_TEST_MONGO_PASSWORD`.

Follow-ups. What would you change for production? Per-account sequence-free ids (ObjectId or UUID plus a created-at ordering), a dedicated least-privilege role, verified driver and server versions. When is a document store right? Single-aggregate reads and writes with no cross-document invariant (TECHNOLOGY_DECISION_MATRIX D-01, D-02).

Trade-offs and traps. Never say "MongoDB has no transactions" and never present a variant result as established. Evidence here: ADR-011, S03-12, `MongoTransferContractTest` (the 43 contract tests plus one non-transactional test).

---

## Part C - Coding questions

### Q19. Write the guarded debit and read the result. (S)

Answer. One statement; the affected row (via `RETURNING`) is the answer:

```java
private static final String DEBIT_GUARDED = """
        UPDATE accounts
           SET balance_minor = balance_minor - :amount, version = version + 1, updated_at = :now
         WHERE id = :id AND balance_minor >= :amount
        RETURNING balance_minor
        """;

Optional<Long> balance = jdbc.sql(DEBIT_GUARDED)
        .param("amount", amountMinor).param("now", now).param("id", fromId)
        .query(Long.class).optional();
if (balance.isEmpty()) {
    // 0 rows: the account is missing OR the money is not there; tell them apart, never write the credit
    if (!accountExists(fromId)) throw new UnknownAccountException("unknown account: " + fromId);
    throw new InsufficientFundsException("insufficient funds in " + fromId);
}
```

Points that earn credit: the guard and the change are one statement so there is no window between check and write; the second write must never run after a 0-row first write (17 section 8 item 5); `RETURNING` gives `balance_after_minor` for the ledger entry without another round trip; `long` parameters are not affected by the `int` overload trap (Q8); the existence of both accounts is checked before any write (`requireBothExist`) so an unknown target never becomes 422. Evidence here: `JdbcSql.DEBIT_GUARDED`, `JdbcTransferEngine.debitGuarded`, `TransferContractTest.unknownTargetAccountGives404AndTheDebitIsNotApplied`.

### Q20. Write the two-account transfer so that opposite directions cannot deadlock. (T)

Answer. Decide the order from the ids, not from the direction, and make SQL and Java agree on it:

```java
boolean debitFirst = from.compareTo(to) < 0;             // smaller id first; REQUEST order (lab) would be 'true'
for (int step = 0; step < 2; step++) {
    boolean debitStep = (step == 0) == debitFirst;
    if (debitStep) fromBalance = debitGuarded(cmd, now);  // locks the source row
    else           toBalance   = adjust(cmd.to(), cmd.amountMinor(), now);   // locks the target row
}
// then: INSERT transfers, INSERT DEBIT entry, INSERT CREDIT entry (all inside the same transaction)
```

For the pessimistic variant lock both rows in one ordered statement: `SELECT id, balance_minor FROM accounts WHERE id IN (:a,:b) ORDER BY id COLLATE "C" FOR UPDATE`. Points: A to B and B to A both touch the smaller id first, so the second waits instead of forming a cycle (Q7); `COLLATE "C"` makes the database ordering equal to `String.compareTo` for the allowed ASCII ids (`[A-Za-z0-9-]{1,32}`); the whole function runs inside one `TransactionTemplate` with a 5 s timeout and is called by a service that retries only retryable failures. Evidence here: `JdbcTransferEngine.conditionalUpdate` and `debitFirst`, `DeadlockAndRetryTest.lockOrderIdNeverDeadlocksForTheSameOppositePair`.

### Q21. Write an idempotent insert that survives concurrent duplicates. (T)

Answer. The transaction that hit the unique violation is aborted; the re-read must happen in a new one, outside the failed template:

```java
try {
    return template.execute(status -> attempt(command, options));   // may throw a unique violation on the key
} catch (RuntimeException e) {
    if (SqlStates.isUniqueViolation(e, "transfers_idempotency_key_key")) {
        TransferResult known = fresh.execute(status -> findReplay(command, options).orElse(null));
        if (known == null) throw new IllegalStateException("unique violation but no stored transfer", e);
        return known;                                            // the winner's result, replayed:true
    }
    throw e;
}
```

Points: name the constraint explicitly in the schema so the code can recognise exactly this race (23505 on any other constraint is not a replay); never swallow the exception inside the transaction (PostgreSQL would answer "current transaction is aborted" to the next statement); use a fresh READ COMMITTED transaction so the winner's committed row is visible; a conflict of body (different from, to or amount) must throw `IdempotencyConflictException` (422), not replay; the same re-read is needed after `InsufficientFundsException` (17 section 8 item 25). Evidence here: `JdbcTransferEngine.transfer`, `replayAfterRace`, `lookupReplayFresh`, `SqlStatesTest`.

### Q22. Write the full-jitter backoff and say how you test it. (S)

Answer.

```java
static long backoffCeilingMs(int attempt, long baseMs, long maxMs) {
    long ceiling = Math.min(baseMs, maxMs);
    for (int i = 1; i < attempt && ceiling < maxMs; i++) {
        ceiling = ceiling > maxMs / 2L ? maxMs : ceiling * 2L;   // never overflows
    }
    return Math.min(ceiling, maxMs);
}
static long jitterMs(long ceilingMs) {                           // uniform in [0, ceiling], both inclusive
    return ceilingMs <= 0L ? 0L : ThreadLocalRandom.current().nextLong(0L, ceilingMs + 1L);
}
```

With the defaults the ceilings after attempts 1 to 4 are 10, 20, 40 and 80 ms (attempt 5 would give 160 and the cap is 200). Full jitter randomises the whole interval, not a small delta, which is what de-synchronises a crowd. Tests need no database or clock: assert the ceiling table including the cap and the overflow guard, reject `attempt < 1`, and assert that `jitterMs(c)` stays in `[0, c]` over many draws (a statistical check, not a distribution proof). `RetryPolicyTest` has 10 such tests; they are plain unit tests. Evidence here: `RetryPolicy`, `RetryPolicyTest`.

### Q23. How do you test a race deterministically without sleeps? (T)

Answer. Replace time with ordering. Barriers and latches force the interleaving; a gap parameter widens a window only where a barrier is impossible.
1. Two-transaction anomalies: `IsolationProbe` starts two threads on two pooled connections and orders them with `CountDownLatch` and `CyclicBarrier`: for write skew both transactions read, then both write, then both commit; the result is the same on every run, so `anomalyObserved` at READ COMMITTED and REPEATABLE READ and `aborted_40001` at SERIALIZABLE are deterministic (PREDICTED, verify on the Mac). Every wait has a timeout of a few seconds so a failure fails loudly instead of hanging.
2. Concurrent bursts: `TransferContractTest` and `Concurrent` release N threads together from a barrier, then assert invariants (total, ledger count, paired entries) instead of timing; a pool of 10 with a 1 s connection timeout can answer 503 `db_busy` for 40 to 60 threads, so the assertions accept 503 and still check the invariants (17 section 8 item 49).
3. Lost update: `gapMs` makes the loss practically certain with a barrier-like start (S03-03 reports it; asserting a loss would be flaky, 17 section 8 item 14); the deterministic proof is the barrier-based test.
4. Deadlock: two lab transfers with `lockOrder=REQUEST` and `gapMs` 200; `deadlocks >= 1` is reported, asserted only conditionally because detection timing depends on the server (item 24).
A sleep used for ordering is a defect (item 6); a poll with a deadline is acceptable (S03-10 polls the pool for a busy connection). Evidence here: `UnsafeAndIsolationTest`, `support/Concurrent`, `support/Waits`, `IsolationProbe`.

### Q24. Spot the bug in this transfer. (T)

```java
long fromBalance = jdbc.sql("SELECT balance_minor FROM accounts WHERE id = :id").param("id", from).query(Long.class).single();
long toBalance   = jdbc.sql("SELECT balance_minor FROM accounts WHERE id = :id").param("id", to).query(Long.class).single();
if (fromBalance < amount) throw new InsufficientFundsException("insufficient funds");
jdbc.sql("UPDATE accounts SET balance_minor = :b WHERE id = :id").param("b", fromBalance - amount).param("id", from).update();
jdbc.sql("UPDATE accounts SET balance_minor = :b WHERE id = :id").param("b", toBalance + amount).param("id", to).update();
```

Answer (review comments, BLOCKER first).
- BLOCKER: read-modify-write with absolute writes: two concurrent transfers read the same balances and the second write overwrites the first (Q1). At READ COMMITTED nothing aborts. Use one guarded relative UPDATE for the debit and a relative UPDATE for the credit.
- BLOCKER: the funds check is in Java between a read and a write; there is no lock. If a lock-based design is wanted, `SELECT ... FOR UPDATE` both rows in id order first.
- BLOCKER: the second update runs even when the first matched 0 rows (an unknown account would silently do nothing, or a version mismatch would half-apply); check affected rows and stop (17 section 8 item 5).
- BLOCKER: no ledger entries and no `transfers` row: nothing for reconciliation, no idempotency key, and the balance can drift from the facts (Q13).
- SHOULD: the transaction scope and isolation are implicit (the template or `@Transactional` is not visible here); say them.
- SHOULD: two reads in different statements can see different snapshots at READ COMMITTED; one `IN (:a, :b)` read is closer, though still not safe.
- QUESTION: where is the lock order? A and B may be locked in different orders by opposite requests (Q7).
This is the shape of `UNSAFE_READ_MODIFY_WRITE`, kept in the repository as a fenced baseline (D2). Evidence here: `JdbcTransferEngine.unsafeReadModifyWrite`, `UnsafeAndIsolationTest`.

---

## Part D - Scenario questions

### Q25. "Use H2 for the lock tests, it is faster." (T)

Answer. The behaviour under test is PostgreSQL's: row-lock waits and the re-check of the `WHERE` afterwards, 40001, 40P01, 55P03 and 57014, `deadlock_timeout`, MVCC snapshots at REPEATABLE READ, `EXPLAIN (ANALYZE, BUFFERS)` plans, triggers that raise `P0001`, `UPDATE ... RETURNING`, `COLLATE "C"`. H2 reproduces syntax, not concurrency semantics, so a test that passes there says nothing about the production database. The cost of a real database is one container (512 MB limit) and a few seconds of start-up; the benefit is that 161 declared tests (203 executions) mean something. The pure unit tests (`RetryPolicyTest`, `SqlStatesTest`) already run without any database. Tests fail loudly when PostgreSQL is unreachable, never skip. Evidence here: ADR-002, ADR-013, `SchemaConstraintsTest`.

### Q26. "Make every transaction SERIALIZABLE and stop thinking about races." (A)

Answer. It converts races into aborts the application must retry; it does not make a hot row faster. Ten writers of one account give one commit and nine 40001 in the first round (N13); with a budget of 5 attempts a lock-step crowd above 5 is shed as `try_again`. The default of this project is READ COMMITTED with a single guarded statement, which is correct for the single-row rule and never aborts for serialization. SERIALIZABLE is the right tool for a rule across rows that no one statement can express: the `lab_joint` sum rule is the example (write skew is allowed at REPEATABLE READ and prevented at SERIALIZABLE by aborting one transaction with 40001). So the answer is: keep the default, apply SERIALIZABLE to the specific multi-row transaction, keep the bounded retry and the idempotency key. See [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) section 3.1. Evidence here: S03-08, `UnsafeAndIsolationTest`, ADR-007.

### Q27. "Use a document database from the start; schemas slow us down." (A) (UNVERIFIED variant)

Answer. Ask what the invariants are. Transfers are multi-record invariants (two balances and two entries commit together, a unique key makes them once-only), so the question is transaction scope. A document database can do it with multi-document transactions on a replica set, at a price visible in this repository: a replica set even for one node, WriteConflict retries instead of a row-lock queue, a ledger counter that becomes a global hot spot unless the ids are modelled differently (17 section 8 item 51), no per-transaction isolation choice, and a different reconciliation implementation to maintain. Where documents fit: single-aggregate reads and writes with no cross-document invariant. The decision is per aggregate (TECHNOLOGY_DECISION_MATRIX D-01, D-02), not per company. The honest status: the Mongo variant is UNVERIFIED end to end (C-13, C-14), so any measurement must come from your own run. Evidence here: ADR-011, S03-12, Q18.

### Q28. The auditor wants reconciliation every night; the ledger has ten million transfers. What happens? (A)

Answer. `RECON_ACCOUNTS` joins accounts to the whole `ledger_entries` table and aggregates credits and debits: O(ledger rows) per call, here about 20,000,000 rows (N16, ILLUSTRATIVE; the count assumes 2 entries per transfer). On a laptop container that is a long scan that also competes for buffer cache and a pooled connection with the live workload; a request that exceeds `statement_timeout` (5 s) becomes 504, so the lab endpoint does not scale to that size by design. Options: (1) run the audit on a read replica or a restored backup (Week 14 and 20 territory); (2) checkpoint balances periodically and reconcile only the entries since the checkpoint (a table of `(account_id, as_of_entry_id, balance)`, itself audited by a rarer full pass); (3) partition `ledger_entries` by day so each audit scans one partition; (4) stream entries to an audit store. The statement query has its own lesson: `GET /accounts/{id}/ledger` uses the index `ledger_entries_account (account_id, id DESC)`; without it the same request would be a sequential scan holding a connection longer (S03-09 shows `Seq Scan` against `Index Scan` on 100,000 rows: about 5,000 times fewer rows examined, N14, rows not time). Evidence here: ADR-012, S03-09, `bash scripts/db.sh plan`.

### Q29. The business wants twelve application instances against a managed PostgreSQL. What breaks first? (A)

Answer. The connection budget. `instances x pool + workers + admin sessions + monitoring <= max_connections - reserved`. With the lab's numbers (N10: about 90 usable) twelve instances at the default pool of 10 need 120 and cannot all initialise; at pool 4 they need 48. A pooler in transaction mode (RDS Proxy or PgBouncer) caps server connections, but it does not shorten lock hold time or help a hot account, and session state (`SET`, advisory locks, prepared statements) behaves differently; the project's `lock_timeout` and `statement_timeout` are set per connection through the init SQL, so a transaction pooler must either preserve them (set at role level) or they must be moved to role defaults. Failover resets connections: in-flight transfers fail and roll back (no half state), the client retries with the SAME key. Clock skew between instances only affects the `created_at` and `updated_at` timestamps here, not correctness (there is no time-based rule such as expiry). The hot-account ceiling (N4) is unchanged by any number of instances: more instances add waiters. `max_connections` is derived from the instance class on managed services, and several settings (`deadlock_timeout`, `log_lock_waits`) become parameter-group entries (verify in provider documentation). No cloud deployment is required for this course; see [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md).

### Q30. "Product wants no 503 on salary day." (A)

Answer. You cannot promise zero refusals; you can promise no wrong outcomes and honest ones. Salary day is a burst on many accounts plus a few hot ones (employers paying staff from one account, merchants receiving). What the design gives: (1) two kinds of 503 with different meaning: `db_busy` (no connection within 1 s) and `try_again` (retry budget used up, nothing moved), both with `Retry-After: 1`; (2) idempotency keys make every client retry safe; (3) a bounded worst-case duration (Q5); (4) reconciliation proves nothing was lost. What reduces refusals: shorter holds (round trips inside the lock), a pool sized by `lambda x W` for the burst, splitting or batching hot accounts (Q16), a queue in front for payroll files (asynchronous answer, Week 11 and 15), and capacity (read replicas do not help transfers; a larger instance helps CPU, not a row lock). What you must decide with product: what the customer sees on `try_again` ("not completed, you were not charged, try again"), whether payroll is allowed to be asynchronous, and the cost of provisioning for the peak minute versus rejecting some (the cost worksheet in 14-CLOUD-MAPPING is structure only). Evidence here: S03-07, S03-10, `RetryExhaustionTest`.

---

## Part E - Senior-architect defence questions

### D1. Why does a bank-transfer lab contain a MongoDB adapter? (A)

Answer. To compare transaction scope, retry behaviour and modelling cost on the same invariants, honestly labelled UNVERIFIED. It is a comparison variant (ADR-011), not a recommendation. It uses `mongodb-driver-sync` only (no Spring Data MongoDB), a single-node replica set because multi-document transactions require one, and the same `TransferEngine` port, retry policy, idempotency rule and reconciliation invariants. The cost is stated: a second container, a keyfile, a root user (17 section 8 item 17), an unverified image and driver, one scenario (S03-12) and one opt-in test class that is SKIPPED, never counted as passed, without its password variable. If it is judged noise it can be deleted (profile, adapter, scenario) without touching the PostgreSQL path. Reversal condition and numbers: [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) sections 3.4 and 4.11.

### D2. Why is a deliberately flawed strategy in the repository? (A)

Answer. Because a race you have never seen is a race you will not believe in, and the flawed baseline is the controlled way to see it. `UNSAFE_READ_MODIFY_WRITE` is fenced four ways: the application refuses to start with it as a default unless `pocketbank.lab.enabled=true` (`EngineConfig`, 17 section 8 item 9); the per-request `strategy` field exists only on `/lab/transfers`, whose controller does not exist outside lab mode (and answers 404 for every method, item 28); the JPA and Mongo adapters refuse it with 400 `unsupported_option`; and its effect is detected by reconciliation, not hidden. The scenarios assert the correct runs and only report the broken one (17 section 8 item 14), so a lucky run cannot fake a pass. Cost: about 25 lines in `JdbcTransferEngine`. Reversal: delete it the day nobody needs the demonstration; the isolation probe would remain.

### D3. The ledger is called immutable, but `TRUNCATE` can empty it. Defend the wording. (A)

Answer. The wording in the code and documents is "append-only guard", not "tamper-proof". A row trigger rejects `UPDATE` and `DELETE` on `ledger_entries` and `transfers` with `P0001`, which stops application bugs and careless scripts; it does not block `TRUNCATE`, and the owner or a superuser can drop the trigger (17 section 8 item 11). The fixture reset uses `TRUNCATE TABLE ledger_entries, transfers` deliberately and only on this schema, behind the admin token and the confirm string. An audit-grade control needs more: a separate owner role for the tables, revoked `TRUNCATE` and `TRIGGER` privileges for the application role, a hash chain or periodic signed export to write-once storage, and database audit logging. The test `truncateIsNotBlockedByTheTriggerAndWorksInsideARolledBackTransaction` documents the gap instead of hiding it. Reversal: any audit finding; ADR-004 lists the options.

### D4. Is it acceptable to answer a paying customer with 503 `try_again`? (A)

Answer. It is the honest alternative to hanging or to a wrong answer. The response means: nothing moved, you were not charged, retry with the same key; `Retry-After: 1` tells the client when. The alternatives are worse: an unbounded retry holds the customer's request and the pool during exactly the contention that caused the failure (retry storm); a 500 says "defect" for what is contention; a hang breaches every timeout upstream. The policy is bounded (5 attempts, full jitter, worst case about 25 s, N7), counted (`exhausted`), and the service does not shed customers silently: the counters let operations see whether `try_again` is rare (healthy) or frequent (capacity or hot-account problem). The product decision is the wording and the retry behaviour of the client. Reversal condition: `exhausted` above about 1 percent of attempts at expected load means redesign (hold time, hot-account mitigations), not a larger budget.

### D5. A static admin token, open lab endpoints, a root Mongo user and passwords visible in the container environment: is that acceptable? (A)

Answer. For a loopback-only teaching laboratory with stated limits; not for anything else. Controls in place: everything bound to 127.0.0.1 (app, PostgreSQL and MongoDB ports), per-run random token and passwords in mode-600 files under `.run/`, passed through environment variables or stdin and never on a command line, constant-time token comparison, 503 `admin_disabled` until a token exists, authentication before parameter binding, exact `confirm=RESET-POCKETBANK` for the destructive reset, the lab controller absent unless the flag is on, startup refusal of unsafe defaults, actuator limited to `health` and `metrics`. Stated residual risks: no rate limit on token guesses and no token on lab endpoints (item 21), JSON bodies not size-capped (item 20), the Mongo application uses the root user (item 17), and the container environment, `docker inspect` and `ps eww` expose secrets to the same OS user (item 62, C-17), as can JFR files and heap dumps (treat `.run/` as sensitive and delete it with `bash scripts/reset.sh --yes`). Any non-loopback exposure reverses the decision: split admin and lab into their own deployable with identity, move secrets to a secret store, give the application a least-privilege database role. See ADR-014, ADR-015 and [12-SECURITY.md](12-SECURITY.md).
