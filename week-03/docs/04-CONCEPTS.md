# 04 - Concepts (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Every number below is ILLUSTRATIVE, an ASSUMPTION or PREDICTED from the code; nothing was
measured. PostgreSQL behaviour is stated from the documented semantics of PostgreSQL 16 and is "verify on the Mac" wherever a
scenario is supposed to confirm it. The MongoDB material (sections 20 and 21) is UNVERIFIED. Concept status labels mean what the
lab is DESIGNED to show; none of them has been run (see [17 Verification](17-VERIFICATION.md)).

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) |
[09 Scenarios](09-SCENARIOS.md) | [11 Performance](11-PERFORMANCE.md) | [13 Questions](13-QUESTIONS.md) |
[19 Capacity planning](19-CAPACITY-PLANNING.md) | repository file: [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md)

How to read this file: each concept has three layers. "In a kid's words" is an analogy to build the picture. "Precisely" is the
engineering statement, in PostgreSQL terms. "In PocketBank" says where the code and the scenarios show it. The worked examples
use small, invented numbers (ILLUSTRATIVE) so you can follow them on paper; money is in minor units (1000000 = INR 10,000.00,
standard transfer 50000 = INR 500.00). The difficulty tiers are: Part 1 beginner (sections 1 to 7), Part 2 intermediate
(sections 8 to 14), Part 3 advanced (sections 15 to 23). Each part ends with a table of its worked examples.

| Section | Concept | Tier | Status (by design) | Scenario |
|---|---|---|---|---|
| 1 | ACID | Beginner | DEMONSTRATED | S03-05 |
| 2 | Constraints | Beginner | DEMONSTRATED | tests (`SchemaConstraintsTest`) |
| 3 | Immutable ledger and double entry | Beginner | DEMONSTRATED | S03-01, S03-05 |
| 4 | Projection versus source of truth | Beginner | DEMONSTRATED | S03-01, S03-03 |
| 5 | Idempotency | Beginner | DEMONSTRATED | S03-01 |
| 6 | Conditional UPDATE | Beginner | DEMONSTRATED | S03-02, S03-04 |
| 7 | Reconciliation | Beginner | DEMONSTRATED | S03-01 to S03-05 |
| 8 | MVCC and snapshots | Intermediate | PARTLY | S03-08 |
| 9 | Isolation levels and anomalies | Intermediate | DEMONSTRATED | S03-03, S03-08 |
| 10 | Row locks and lock queues | Intermediate | DEMONSTRATED | S03-02, S03-10 |
| 11 | Optimistic versus pessimistic | Intermediate | DEMONSTRATED | S03-07 |
| 12 | Bounded retry with jitter | Intermediate | DEMONSTRATED | S03-06 |
| 13 | Query plans | Intermediate | DEMONSTRATED | S03-09 |
| 14 | JDBC versus JPA | Intermediate | DEMONSTRATED | S03-11 |
| 15 | Deadlock | Advanced | DEMONSTRATED | S03-06 |
| 16 | Write skew and serializable snapshot isolation | Advanced | DEMONSTRATED | S03-08 |
| 17 | Connection pools and Little's Law | Advanced | PARTLY | S03-10 |
| 18 | Hot-row ceilings | Advanced | PARTLY | S03-02, S03-07, S03-10 |
| 19 | Transaction scope across layers | Advanced | PARTLY | S03-05 |
| 20 | Document-database transactions and the replica-set requirement | Advanced | UNVERIFIED | S03-12 |
| 21 | Partial failure without a transaction | Advanced | UNVERIFIED | S03-12 |
| 22 | What PocketBank deliberately does not do | Advanced | NOT DEMONSTRATED | none |
| 23 | Misconceptions and quick answers | all | not applicable | none |

---

# Part 1 - Beginner

## 1. ACID

In a kid's words: a transfer is like handing a friend a coin through a window. Either the coin leaves your hand AND lands in
theirs, or the window stays shut and you keep your coin. There is no state where the coin hangs in the air (atomic). The coin
count in the room is the same before and after (consistent). Two kids passing coins at the same time do not confuse each other
(isolated). Once the teacher writes it in the book, a power cut does not erase it (durable).

Precisely:

| Letter | Meaning | Mechanism in PostgreSQL | Where PocketBank relies on it |
|---|---|---|---|
| Atomicity | All statements of a transaction take effect or none | Transaction commit marker in the write-ahead log, rollback marks the changes dead | Debit, credit, transfer row and two ledger rows in one transaction; `failAt` rolls all back |
| Consistency | A commit moves the database from one valid state to another valid state, where valid means all declared constraints hold | CHECK, NOT NULL, UNIQUE, FOREIGN KEY checked at statement end (or deferred to commit) | `balance_minor >= 0`, unique idempotency key; the SUM invariant is NOT a constraint, it follows from writing both legs together |
| Isolation | Concurrent transactions behave as if in some order, to a degree set by the isolation level | MVCC snapshots plus row locks (sections 8 to 10) | The default is READ COMMITTED; the lab compares REPEATABLE READ and SERIALIZABLE |
| Durability | A committed transaction survives a crash | The log is flushed to disk at commit (`synchronous_commit` on by default) | Never tested here (Docker volume on a laptop); named so the word is not misused |

Important detail: "consistency" in ACID is the database's promise to keep declared rules. The business rule "money is neither
created nor destroyed" is only as strong as the transaction that moves both legs. This is the reason the invariants are
tested end to end by the reconciliation and not only by constraints (section 7).

Worked example B1 (atomicity, ILLUSTRATIVE): `ACC-A` holds 1000000. A transfer of 50000 to `ACC-B` runs `failAt=AFTER_DEBIT`.
Inside the transaction `ACC-A` reads 950000, then the code throws. PostgreSQL rolls back: the new row version of `ACC-A` is
marked aborted, and every other session still sees 1000000. After the failure `GET /accounts/ACC-A` shows 1000000, the ledger
is empty, `injectedFailures` is 1. The same `Idempotency-Key` then commits normally (S03-05).

Worked example B2 (consistency versus business invariant, ILLUSTRATIVE): suppose a buggy code path debits 50000 from `ACC-A`
and forgets the credit. Every constraint still holds (the balance is positive), the commit succeeds, yet the total is 1950000.
No constraint was violated; only reconciliation (`totalOk:false`) notices. That is what
`ReconciliationTest#moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts` shows from the other side.

## 2. Constraints

In a kid's words: constraints are the rules painted on the playground wall: "no negative scores", "one name per locker", "every
note must point to a real kid". The playground itself stops you, even when a teacher forgot to say it.

Precisely: PocketBank puts the rules into the schema, so every code path, every future script and every manual `psql` session is
subject to them. A rule enforced only in Java is a rule for one caller.

| Constraint | Rule | SQLSTATE on violation |
|---|---|---|
| `CHECK (balance_minor >= 0)` | No overdraft | 23514 |
| `CHECK (amount_minor > 0)` | No zero or negative transfer or ledger line | 23514 |
| `CHECK (from_account <> to_account)` | No self transfer | 23514 |
| `UNIQUE (idempotency_key)` named `transfers_idempotency_key_key` | One transfer per key | 23505 |
| `UNIQUE (transfer_id, direction)` | At most one DEBIT and one CREDIT per transfer | 23505 |
| Foreign keys | No ledger entry for a missing transfer or account | 23503 |
| `CHECK (currency = 'INR')`, account id regex | One currency, safe ids | 23514 |
| Trigger `pb_ledger_immutable()` | Ledger and transfer rows are append-only | P0001 |

A constraint is a last line of defence, not the user interface: the application checks first so that the customer gets
`422 insufficient_funds`, not a database error. The constraint exists for the day the check is bypassed.

Worked example B3 (defence in depth): an attacker or a bug sends amount 50000 from an account with 30000. The guarded UPDATE
matches 0 rows and the client gets 422. If someone later "simplified" the code to `UPDATE ... SET balance_minor = balance_minor - :a`
without the guard, the `CHECK` would raise 23514 and the transaction would roll back: the money is still safe, the answer is just
uglier (500). Both layers exist on purpose (`SchemaConstraintsTest#negativeBalanceIsRejectedByTheCheckConstraint`).

Worked example B4 (what a constraint cannot do): nothing in the schema says that a transfer's DEBIT and CREDIT amounts equal the
transfer amount, or that the sum of balances is constant. Those facts are checked by the reconciliation (section 7) because
they are relationships across rows that a row-level CHECK cannot see.

## 3. Immutable ledger and double entry

In a kid's words: a bank keeps a diary. You never erase a line; if you made a mistake, you write a new line that corrects it.
Every move of money is written twice, once where it left (minus) and once where it arrived (plus), so a page that does not
balance shows immediately that something is missing.

Precisely: `ledger_entries` holds one DEBIT and one CREDIT per transfer, each with `amount_minor`, the account and
`balance_after_minor` (a snapshot of the account's balance after that line). Rows are never updated or deleted: a row trigger
raises `P0001` ("... is append-only"). Double entry means the two lines of one transfer have the same amount and opposite
direction, so over all transfers `sum(CREDIT) = sum(DEBIT)`, and per account `opening + credits - debits = balance`.

Honest limit: the trigger blocks `UPDATE` and `DELETE` of rows by the application role. `TRUNCATE` does not fire row triggers
(only the owner can run it, and only the fixture reset does), and a superuser or the owner can drop the trigger. This is a guard
against mistakes, not an audit-grade control (known defect 11); an audit-grade ledger needs WORM storage, hash chains or an
external notary, which are out of scope.

Worked example B5 (a correct transfer, ILLUSTRATIVE): `ACC-A` 1000000, `ACC-B` 1000000, transfer 50000.

| Ledger line | Account | Direction | Amount | Balance after |
|---|---|---|---|---|
| 1 | ACC-A | DEBIT | 50000 | 950000 |
| 2 | ACC-B | CREDIT | 50000 | 1050000 |

`opening + credits - debits` for `ACC-A` is 1000000 + 0 - 50000 = 950000 (matches), for `ACC-B` 1000000 + 50000 - 0 = 1050000
(matches); the total is 2000000.

Worked example B6 (a correction is a new line, ILLUSTRATIVE): the transfer above was wrong. The fix is a compensating transfer
of 50000 from `ACC-B` to `ACC-A` with a new idempotency key, producing lines 3 (DEBIT `ACC-B`) and 4 (CREDIT `ACC-A`). The
history shows both the mistake and its correction; balances return to 1000000 each. `DELETE` of line 1 would be rejected with
`P0001` (`SchemaConstraintsTest#ledgerEntriesRejectUpdateAndDeleteWithTheAppendOnlyTrigger`).

## 4. Projection versus source of truth

In a kid's words: the diary (ledger) is the truth; the number on the piggy bank's sticker (balance) is a quick summary you
update every time you write a line. If the sticker and the diary ever disagree, believe the diary.

Precisely: `accounts.balance_minor` is a projection kept in the same transaction as the ledger insert, so reads are O(1) and
the conditional UPDATE can guard against overdraft with one row. The ledger is the source of truth from which the balance can be
recomputed. The cost: the projection is a hot row (every transfer to or from an account locks and updates it, section 18) and a
code path that forgets one of the two writes silently splits them apart (section 7 finds it).

Alternative designs, for comparison (ILLUSTRATIVE trade-offs):

| Design | Read of balance | Write cost | Overdraft guard | Contention |
|---|---|---|---|---|
| Projection in the same transaction (PocketBank) | one row | row lock plus ledger insert | one conditional UPDATE | one hot row per account |
| Balance computed from the ledger on read | `SUM` over all lines (grows with history) | insert only, no row lock | needs a lock or a reservation anyway | none on write |
| Projection updated asynchronously | one row, eventually correct | insert only | needs a reservation step | moves to the projector |

Worked example B7 (recompute from truth, ILLUSTRATIVE): a manual edit set `ACC-A.balance_minor` to 900000 while the ledger says
950000. Reconciliation: `expected = 1000000 - 50000 = 950000`, stored 900000, so `ok:false` for `ACC-A`, `totalOk:false`
(1950000 against 2000000). The repair is to rebuild the projection from the ledger, not the reverse
(`ReconciliationTest#aCorruptedBalanceIsReportedForThatAccountAndForTheTotal`).

## 5. Idempotency

In a kid's words: you press the lift button three times because you are impatient. The lift still comes once. The button
remembers "someone already called me for this floor".

Precisely: a network can lose a response after the server committed. A client that retries a non-idempotent POST then moves the
money twice. The `Idempotency-Key` header names the logical request. The database stores the key in a unique column of
`transfers`, in the same transaction as the money movement, so "key recorded" and "money moved" are atomic: either both
happened or neither. Retrying with the same key and the same parameters returns the stored result (200, `replayed:true`);
the same key with other parameters is 422 `idempotency_key_reused` (a client bug, not a retry).

The concurrent case is the hard one. Two requests with the same new key race: both see "no row" and both try to insert; the
unique index lets exactly one commit, and the loser gets SQLSTATE 23505 (or, if its guarded debit ran after the winner's commit,
a 0-row debit). The loser's transaction is aborted and unusable, so the engine catches the error OUTSIDE the transaction and
re-reads the key in a NEW READ COMMITTED transaction, which now sees the winner's row and answers a replay.

Worked example B8 (sequential retry, ILLUSTRATIVE): key `K1`, transfer 50000. First call: 201, balances 950000 / 1050000.
The client times out and sends the same call again: 200, `replayed:true`, same `transferId`, the same two balances from the
stored ledger lines (not the live balances), ledger still 2 lines, total 2000000.

Worked example B9 (concurrent duplicate with exact funds, ILLUSTRATIVE): `ACC-A` holds exactly 50000; two requests with key `K2`
race. Request 1 commits: `ACC-A` is 0. Request 2's guarded debit finds 0 funds and matches 0 rows, which would look like
`insufficient_funds`, but the engine re-reads the key first and finds the committed transfer: the answer is the replay, not 422
(`TransferContractTest#concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422`).

## 6. Conditional UPDATE

In a kid's words: "take 500 coins from the jar, but only if the jar has 500 or more, and do it in one grab". The check and the
grab are the same motion, so nobody can sneak a coin out between your looking and your taking.

Precisely: the check-then-act pattern (read the balance, compare in Java, write the new balance) has a gap in which another
transaction can change the row. The conditional statement closes the gap:

```sql
UPDATE accounts
   SET balance_minor = balance_minor - :amount, version = version + 1, updated_at = :now
 WHERE id = :id AND balance_minor >= :amount
RETURNING balance_minor
```

The update takes the row lock first. If another transaction holds the lock, this one waits; when the other commits, PostgreSQL
(READ COMMITTED) re-evaluates the WHERE clause on the NEW committed version of the row (the "EvalPlanQual" recheck), so the
guard sees the money that is really there. Zero rows returned means the guard failed or the account does not exist: the engine
checks which, then answers 422 `insufficient_funds` or 404 `unknown_account`. The credit is a relative update
(`balance_minor = balance_minor + :amount`), which cannot lose another transaction's credit because it does not copy a stale value.

Worked example B10 (two debits race, ILLUSTRATIVE): `ACC-A` holds 100000, two transfers of 60000 start together.

| Step | Transaction 1 | Transaction 2 |
|---|---|---|
| 1 | UPDATE ... guard `100000 >= 60000` true, row locked, balance 40000 | UPDATE waits for the row lock |
| 2 | COMMIT | Lock granted, guard re-evaluated on 40000: `40000 >= 60000` false, 0 rows |
| 3 | 201 | 422 insufficient_funds |

The final balance is 40000, never negative, no lost update, no extra code. In S03-04: 30 concurrent transfers of 50000 against
an account holding 100000 end with exactly 2 commits and 28 refusals.

Worked example B11 (the same race written badly, ILLUSTRATIVE): the baseline `UNSAFE_READ_MODIFY_WRITE` reads 100000 in both
transactions, both pass the Java check, both write an absolute `100000 - 60000 = 40000`. Balance 40000, but 120000 left the
account in the ledger; `INV-LEDGER` is broken. The two writes did not conflict because the second UPDATE had no guard and wrote
a value computed from a stale read (S03-03, REPORTED, probabilistic).

## 7. Reconciliation

In a kid's words: at the end of the day, a teacher counts the coins in the room and compares with the diary. If the counts differ,
the teacher knows a coin went missing and in which pocket.

Precisely: `GET /audit/reconciliation` recomputes `expected = opening + sum(CREDIT) - sum(DEBIT)` for every account and compares
it with the stored balance; checks that the total balance equals the total opening balance (`totalOk`); and counts transfers
whose ledger lines are not exactly one DEBIT and one CREDIT (`unpairedTransfers`). `ok` is the conjunction.

The reconciliation runs in ONE read-only REPEATABLE READ transaction. Reason: at READ COMMITTED each query sees its own
snapshot, so a transfer committing between the "balances" query and the "ledger" query would make the two disagree and the
audit would cry wolf on a healthy system. A single snapshot is a consistent view of one instant.

Worked example B12 (healthy, ILLUSTRATIVE): after the transfer of B5, `ACC-A` expected 950000 and stored 950000; `ACC-B` expected
1050000 and stored 1050000; total 2000000 against 2000000; `unpairedTransfers` 0; `ok:true`.

Worked example B13 (broken, ILLUSTRATIVE): a transfer row with only a DEBIT line exists (inserted by hand): `unpairedTransfers`
1, `ACC-A` expected 950000 but stored 1000000 (if the balance was not touched), so the account and the pairing both fail
(`ReconciliationTest#aTransferWithOnlyADebitEntryIsReportedAsUnpaired`).

## Part 1 worked examples

| ID | Topic | Section |
|---|---|---|
| B1 | Atomic rollback of a transfer | 1 |
| B2 | Consistency versus business invariant | 1 |
| B3 | Defence in depth: guard plus CHECK | 2 |
| B4 | What a constraint cannot see | 2 |
| B5 | A correct transfer and its ledger | 3 |
| B6 | A correction is a new line | 3 |
| B7 | Recompute the balance from the ledger | 4 |
| B8 | Sequential retry with the same key | 5 |
| B9 | Concurrent duplicate with exact funds | 5 |
| B10 | Two debits race on one account | 6 |
| B11 | The same race written as read-modify-write | 6 |
| B12 | Reconciliation on a healthy system | 7 |
| B13 | Reconciliation catches an unpaired transfer | 7 |

---

# Part 2 - Intermediate

## 8. MVCC and snapshots

In a kid's words: imagine a library where the librarian never tears out a page. When someone edits, she writes a new page and
stamps it "valid from now". A reader holding yesterday's stamp keeps reading yesterday's page, and nobody has to wait.

Precisely: PostgreSQL implements Multi-Version Concurrency Control. An UPDATE does not overwrite a row; it writes a new row
version (a tuple) and marks the old one as ended. Each tuple carries `xmin` (the transaction that created it) and `xmax` (the
transaction that ended or locked it). A snapshot is the set of transactions considered committed at one moment; a tuple is
visible to a snapshot when `xmin` is committed in it and `xmax` is not. Consequences:

- Readers do not block writers and writers do not block readers (that is why `GET /accounts` never waits for a transfer).
- Writers block writers of the SAME row: the second UPDATE waits for the first transaction to end (section 10).
- Dead tuples accumulate until VACUUM reclaims them; a very hot row creates a stream of dead versions (bloat), part of the
  real cost of a hot account (HOT updates and autovacuum soften it).
- The snapshot's lifetime depends on the isolation level: per STATEMENT at READ COMMITTED, per TRANSACTION at REPEATABLE READ
  and SERIALIZABLE.
- PocketBank's `accounts.version` column is an application-level counter used by the optimistic strategy and the JPA
  `@Version`. It is unrelated to the engine's `xmin` and `xmax`.

Worked example I1 (two snapshots, ILLUSTRATIVE): transaction R starts at REPEATABLE READ and reads `ACC-A` = 1000000. Transaction W
commits a transfer, `ACC-A` becomes 950000 (a new tuple, `xmin` = W). R reads again: its snapshot predates W's commit, so the
old tuple is still visible: 1000000 again. At READ COMMITTED R's second statement would take a fresh snapshot and see 950000.
That difference is the non-repeatable read of section 9, and `IsolationProbe` reproduces it with a latch instead of a sleep.

Worked example I2 (the hot row's dead tuples, ILLUSTRATIVE ASSUMPTION): 100 transfers per second touching one account create
100 dead tuple versions per second of an account row of a few dozen bytes; autovacuum runs periodically, so the table stays
small, but a long-running transaction holding an old snapshot can prevent cleanup. PocketBank does not measure this; it names it
so the cost of "projection in the hot row" is visible (section 18).

## 9. Isolation levels and anomalies (PostgreSQL terms)

In a kid's words: isolation is how much of other kids' scribbles you can see on the shared whiteboard while you are writing.
At the loosest level you see finished sentences as they appear; at the strictest, you are given your own copy and the teacher
tells you to redo your work if it clashes with another copy.

Precisely: the SQL standard defines four levels by the anomalies they forbid. PostgreSQL implements three distinct behaviours:

| Level | Snapshot | Dirty read | Non-repeatable read | Phantom read | Lost update (read-modify-write across statements) | Write skew |
|---|---|---|---|---|---|---|
| READ UNCOMMITTED | behaves as READ COMMITTED in PostgreSQL | not possible | possible | possible | possible | possible |
| READ COMMITTED (default, PocketBank default) | per statement | not possible | possible | possible | possible, unless one statement does the read and write | possible |
| REPEATABLE READ | per transaction (snapshot isolation) | not possible | not possible | not possible in PostgreSQL (stronger than the standard) | prevented: the second writer gets 40001 "could not serialize access due to concurrent update" | possible |
| SERIALIZABLE | per transaction plus conflict tracking (SSI) | not possible | not possible | not possible | prevented | prevented: one transaction gets 40001 |

Anomaly definitions:

- Dirty read: reading data another transaction has not committed. PostgreSQL never does it.
- Non-repeatable read: reading the same row twice in one transaction and getting different committed values.
- Phantom read: running the same range query twice and getting different row sets.
- Lost update: two transactions read the same value, both compute a new value from it, the later write erases the earlier one.
- Write skew: two transactions read an overlapping set, each writes a DIFFERENT row based on what it read, and together they
  break a rule that each preserved alone (section 16).

PocketBank's default stays at READ COMMITTED because the default write path is one conditional UPDATE per leg, which is
correct at that level (section 6), and the lock on the row serialises the writers that matter. REPEATABLE READ and SERIALIZABLE
are available in the lab; at those levels the retry loop is mandatory because 40001 failures become routine (AS-07).

Worked example I3 (non-repeatable read, ILLUSTRATIVE): `IsolationProbe` scenario `non-repeatable-read`: T1 reads `ACC-A`
(1000000), a latch releases T2 which commits a 1-minor-unit transfer `ACC-B` to `ACC-A`, T1 reads `ACC-A` again. At READ
COMMITTED the two reads are 1000000 and 1000001: `anomalyObserved:true`. At REPEATABLE READ both are 1000000: `false`. Each run
permanently adds one 1-minor-unit transfer (known defect 63), so reset the fixture afterwards.

Worked example I4 (lost update at two levels, ILLUSTRATIVE): the flawed baseline reads 1000000 in two overlapping transfers of
50000 and writes absolute 950000 in both. At READ COMMITTED both commit and the account lost one debit (money appears to be
destroyed on the source, the ledger shows 100000 debited while the balance moved by 50000). At REPEATABLE READ the second UPDATE
finds the row changed since the snapshot and PostgreSQL aborts it with 40001; the retry loop re-reads 950000 and writes 900000:
correct. At SERIALIZABLE the same (UnsafeAndIsolationTest, S03-03). The statement-level shortcut (a relative or conditional
UPDATE) is correct at READ COMMITTED because the row lock plus the recheck do the job the higher level does generally.

Worked example I5 (phantom, for completeness, ILLUSTRATIVE): a report counts the ledger lines of an account twice; at READ
COMMITTED a transfer committing in between changes the count. At REPEATABLE READ in PostgreSQL the count is stable because the
snapshot is fixed (the standard would allow a phantom here). The reconciliation uses this property (section 7).

## 10. Row locks and lock queues

In a kid's words: a row is one toilet cubicle. Whoever is inside holds the key; the others line up in a queue outside and go in
one at a time. Nobody can skip the queue, and a person who stays in too long makes the whole queue slow.

Precisely: `UPDATE` and `SELECT ... FOR UPDATE` take an exclusive row-level lock on every row they touch. The lock is held until
the transaction commits or rolls back, not until the statement ends. A second transaction that wants the same row waits; in
`pg_locks` it appears as waiting for the `transactionid` of the holder, and `db.sh locks` shows blocked and blocking sessions.
Waiters are queued; if the wait exceeds `lock_timeout` (3 s in PocketBank through the connection init SQL) PostgreSQL raises
55P03, which PocketBank treats as retryable. With `log_lock_waits=on` the server logs a line when a wait exceeds
`deadlock_timeout` (500 ms in Compose).

Two row locks per transfer means two queues. For a transfer between `ACC-A` and `ACC-B`, any other transfer touching either
account queues behind it. The time a transfer holds the locks is its whole transaction (the UPDATEs are early, but the
COMMIT is last), including the INSERTs of the transfer and ledger rows, and, in the lab, `gapMs`.

Worked example I6 (a two-second lock, ILLUSTRATIVE; S03-10): transfer T1 on A to B runs with `gapMs=2000`: it updates `ACC-A`,
sleeps 2 s, updates `ACC-B`, commits. Transfer T2 on the same accounts starts 200 ms later: its first UPDATE waits. T2 waits about
1.8 s (below `lock_timeout` 3 s), then proceeds; both return 2xx and the final balances are 900000 and 1100000 (two transfers of
50000 each way A to B). With `lock_timeout` at 3 s and a gap of 5 s, T2 would raise 55P03 after 3 s and be retried.

Worked example I7 (read does not queue, ILLUSTRATIVE): while T1 holds the locks, `GET /accounts/ACC-A` returns immediately with the
last committed balance (MVCC, section 8). Only writers queue. The auditor's reconciliation also does not wait.

## 11. Optimistic versus pessimistic control

In a kid's words: pessimistic is "I will lock the door before I rearrange the room, and you wait outside". Optimistic is "I will
rearrange my own copy of the room, and when I carry it in, I check nobody changed the room meanwhile; if they did I start again".

Precisely:

| Aspect | Pessimistic (`SELECT ... FOR UPDATE`) | Optimistic (version check) | Conditional UPDATE (default) |
|---|---|---|---|
| Conflict shows up as | Waiting (latency) | A failed write (0 rows) and a retry | Waiting (briefly), then a re-evaluated guard |
| Lock held | From the SELECT until commit | Only during the UPDATE at the end | From the UPDATE until commit |
| Round trips | Read, then write | Read, then write | One statement per leg |
| Under low contention | Slower than needed | Cheap and never blocks | Cheapest correct |
| Under a hot row | Queue, bounded by `1 / hold` | Retry storm: many attempts per commit | Queue, bounded by `1 / hold`, shortest hold |
| Failure to handle | Deadlock if lock order differs | `VERSION_CONFLICT`, bounded retry, exhaustion | Deadlock if lock order differs |

Optimistic locking trades waiting for work. With k transactions reading the same version, one wins and k-1 fail and retry; in the
next round up to k-2 fail again. The expected total attempts for k concurrent writers on one row is of the order of k^2 / 2
(ILLUSTRATIVE worst case). With a bounded retry of 5 attempts and jitter, some callers exhaust (`503 try_again`) while the
database is busy doing wasted work: the hot row becomes a retry storm. That is why optimistic control is right for rare conflicts
(a user editing a profile) and wrong for a hot balance.

Worked example I8 (optimistic conflict, ILLUSTRATIVE): T1 and T2 both read `ACC-A` at version 7. T1 writes
`WHERE version = 7`, version becomes 8. T2's `WHERE version = 7` matches 0 rows: `VERSION_CONFLICT`; T2's next attempt reads version
8 and succeeds (attempts 2). `versionConflicts` rises by 1 (`DeadlockAndRetryTest#optimisticConflictsAreCountedAndTheTotalIsPreserved`).

Worked example I9 (storm arithmetic, ILLUSTRATIVE ASSUMPTION): 20 concurrent optimistic transfers on one account, each attempt
takes 5 ms of database work. In a perfect round, 1 commits and 19 fail; the next round 1 commits and 18 fail. Attempts to
finish all 20: 20 + 19 + ... + 1 = 210, against 20 for a conditional UPDATE. With 5 allowed attempts per request, only about the first 5 callers can win within their budget in this perfect-round model; the other
15 exhaust their attempts and receive 503. S03-07 compares the counters of the three
strategies at low and high contention and REPORTS them.

## 12. Bounded retry with jitter

In a kid's words: ten kids bump into each other at a door. If they all step back for exactly one second and try again, they
bump again. If each steps back a random amount, they sort themselves out. And after five tries, a kid goes to ask a teacher
instead of bumping forever.

Precisely: `TransferService` retries only `RetryableTransferException` (kinds `SERIALIZATION` 40001, `DEADLOCK` 40P01,
`LOCK_TIMEOUT` 55P03, `VERSION_CONFLICT`, `MONGO_TRANSIENT`), at most 5 attempts. Before attempt n+1 it sleeps a random
duration in `[0, min(200, 10 x 2^(n-1))]` ms: ceiling 10, 20, 40, 80 ms after attempts 1 to 4. The randomness ("full jitter")
spreads retries so the victims of one conflict do not collide again in lockstep; the doubling backs off when the conflict is
persistent; the cap keeps the wait bounded; and the attempt limit keeps the whole request bounded. Not retried: business
errors (422, 404, 400), `InjectedFailureException`, and anything unknown, because a retry cannot change their outcome and could
hide a bug. Retrying a request that did NOT commit is safe; the idempotency key makes retrying a request that MIGHT have
committed safe too.

Retry amplification: if a fraction p of attempts fail and each request retries up to 5 times, the load on the database is up to
`1 + p + p^2 + p^3 + p^4` times the offered load. At p = 0.5 (ILLUSTRATIVE) that is about 1.94x. Retries add load exactly when the
system is already contended, which is why the retry budget is small, jittered and bounded.

Worked example I10 (the schedule, ILLUSTRATIVE): a transfer is a deadlock victim. Attempt 1 fails (40P01); sleep random(0, 10) ms,
say 6 ms; attempt 2 succeeds. Result: `attempts:2`, counters `deadlocks` 1, `retries` 1, `committed` 1 (S03-06).

Worked example I11 (exhaustion, ILLUSTRATIVE): five attempts all fail with `VERSION_CONFLICT`. Sleeps happened after attempts
1 to 4 (ceilings 10, 20, 40, 80 ms, so at most 150 ms in total). The service rethrows the last failure, `exhausted` rises, the
client sees 503 `try_again` with `Retry-After: 1`. The money did not move; the same key can be sent again
(`RetryExhaustionTest`). With `--max-attempts 1`, the first conflict is already the answer.

## 13. Query plans

In a kid's words: finding a classmate's drawing in a pile of 100000 papers. Option one: look at every paper from the top
(Seq Scan). Option two: use the class index card box that says "Asha's drawings are papers 12, 840, 9011" (Index Scan).

Precisely: `EXPLAIN` shows the plan the optimiser chose; `EXPLAIN (ANALYZE, BUFFERS)` runs the statement and adds actual rows, actual
time and buffer counts (`shared hit` pages found in memory, `shared read` pages fetched from the operating system or disk). Key
terms: Seq Scan reads the whole table; Index Scan follows a btree index to the matching rows; Bitmap Heap Scan collects matching
row locations and visits the pages in order (used for medium selectivity); Sort and Limit nodes; "Rows Removed by Filter" counts
rows read and discarded. Estimated rows come from statistics (`ANALYZE`); a gap between estimated and actual rows signals stale
or insufficient statistics.

The plan-lab query (the statement of an account): `SELECT id FROM <table> WHERE account_id = :a ORDER BY id DESC LIMIT :limit`.
`plan_entries_noidx` has no index on `account_id`; `plan_entries_idx` has the btree `plan_entries_idx_account (account_id, id DESC)`,
whose order matches `WHERE account_id = ... ORDER BY id DESC`, so the index can deliver the first rows already ordered and the
LIMIT stops after `limit` rows with no sort.

Predictions (PREDICTED, planner choice UNVERIFIED): without the index, a Seq Scan over 100000 rows with a Filter on `account_id`
that discards about 99900 rows (each account has 100 rows), then a top-N sort for the ORDER BY and LIMIT; with the index, an Index
Scan (or Bitmap Heap Scan) using `plan_entries_idx_account`, reading a handful of pages. Because the statement holds a pooled connection
while it runs, a slow plan lengthens the connection hold time of every request that issues it (7A.D item 2, section 17).

Worked example I12 (page arithmetic, ILLUSTRATIVE ASSUMPTION): suppose the unindexed table occupies about 800 8-KiB pages (a row of
roughly 64 bytes: 100000 rows x 64 bytes is about 6.4 MB, about 800 pages). The Seq Scan reads all 800 pages. The indexed query
reads the index leaf pages for one account (about 100 index entries, 1 to 2 pages), plus up to 100 heap pages (the rows of one account are
interleaved with other accounts, so each row may sit on a different page) but with `LIMIT 20` it stops after about 20 heap
visits. Reading 800 pages against 20 to 25 is a ratio of about 30, not a promise: `db.sh plan` prints the real counters, record
them in [11 Performance](11-PERFORMANCE.md).

Worked example I13 (statistics matter, ILLUSTRATIVE): `plan-lab.sql` ends with `ANALYZE` on both tables, so the optimiser knows
there are 1000 distinct account ids and estimates 100 rows per account. Without `ANALYZE` right after the bulk load, the first plan
could be chosen on default estimates and differ from the prediction (autovacuum would fix it later, not immediately).

Worked example I14 (when the index is not used, ILLUSTRATIVE): for a table of 800 pages and a query that returns 30 percent
of the rows, the optimiser prefers a Seq Scan even with an index, because following 30000 index pointers costs more random page
reads than reading the table once in order. An index is not always a speed-up; the plan says why.

## 14. JDBC versus JPA

In a kid's words: JDBC is writing your own shopping list and walking every aisle yourself, exactly the items you want. JPA is
handing your list to a helper who also tidies your fridge afterwards; handy, but sometimes the helper fetches things you did
not ask for and you must check what they did.

Precisely: both adapters implement the same port and pass the same 43 contract tests. Differences that matter for money code:

| Aspect | JDBC (primary, `JdbcClient`) | JPA (comparison, plain `EntityManager`) |
|---|---|---|
| SQL | Written by hand as constants in `JdbcSql`; what you read is what runs | Generated by Hibernate except for the native guarded UPDATE |
| Statements per transfer (CONDITIONAL_UPDATE, ILLUSTRATIVE) | existence check, 2 UPDATEs, 3 INSERTs, plus the key lookup | similar for the native path; the entity path adds SELECTs by id and a flush before commit |
| Pessimistic | `SELECT ... FOR UPDATE ORDER BY id COLLATE "C"` in one statement for the pair | `find(..., PESSIMISTIC_WRITE)` per account in lock order (one statement per account) |
| Optimistic | `WHERE id = :id AND version = :v`, 0 rows is `VERSION_CONFLICT` | `@Version`, Hibernate adds the same predicate, a stale version raises an optimistic-lock exception mapped to `VERSION_CONFLICT` |
| Visibility of SQL | Direct | Needs logging or a statement count to see |
| Transaction control | `TransactionTemplate`, one template per isolation level | The same transaction manager; the persistence context lives inside it |
| Hidden costs | none | Flush timing, dirty checking, the persistence context holding entities until commit |
| Reads and reconciliation | Plain SQL | Also plain SQL (shared engines) |

`UNSAFE_READ_MODIFY_WRITE` is JDBC only, because writing the flaw on purpose is clearest in SQL. The native guarded
`UPDATE ... RETURNING` run through `getResultList()` on Hibernate 7 is UNVERIFIED (check C-12, known defect 58).

Worked example I15 (what the ORM hides, ILLUSTRATIVE): with the entity path, `em.find(AccountEntity, "ACC-A")` loads the row, you
change `balance`, and on `commit` Hibernate issues `UPDATE accounts SET ..., version=? WHERE id=? AND version=?`. If two
transactions did that, the second gets 0 rows and the exception: you obtained optimistic locking for free by adding `@Version`.
But the code between `find` and `commit` also holds a stale copy: a read-modify-write that is only as safe as the version check.

Worked example I16 (when JPA is reasonable, ILLUSTRATIVE): for a screen that edits an address with a rare conflict, the
entity model and `@Version` are productive and safe. For the balance of a hot account, you still want the conditional statement,
which is why the JPA adapter has a native guarded update as its default.

## Part 2 worked examples

| ID | Topic | Section |
|---|---|---|
| I1 | Two snapshots of one row | 8 |
| I2 | Dead tuples of a hot row | 8 |
| I3 | Non-repeatable read at two levels | 9 |
| I4 | Lost update at two levels | 9 |
| I5 | Phantom read and the reconciliation snapshot | 9 |
| I6 | A two-second lock and a waiting transfer | 10 |
| I7 | Readers do not queue | 10 |
| I8 | Optimistic conflict and one retry | 11 |
| I9 | Retry storm arithmetic | 11 |
| I10 | The retry schedule of a deadlock victim | 12 |
| I11 | Retry exhaustion | 12 |
| I12 | Page arithmetic of the two plans | 13 |
| I13 | Why `ANALYZE` follows the bulk load | 13 |
| I14 | An index that the planner ignores | 13 |
| I15 | What the ORM hides | 14 |
| I16 | When JPA is the right tool | 14 |

---

# Part 3 - Advanced

## 15. Deadlock

In a kid's words: two kids each hold one crayon and each wants the other kid's crayon. Both wait politely forever. A teacher
(the database) notices after a short while, takes one crayon away from one kid, and tells that kid to start the drawing again.

Precisely: a deadlock is a cycle in the wait-for graph. PostgreSQL does not check on every wait; after a transaction has waited
`deadlock_timeout` (500 ms in the Compose file, default 1 s) the detector looks for a cycle and, if found, aborts one transaction
with SQLSTATE 40P01; the other continues. Which one is the victim is not specified, so tests and scenarios must not depend on it.
Detection costs time (at least `deadlock_timeout` for the victim) and work (the victim redoes its transaction).

Two defences, and PocketBank uses both:

1. Prevention by ordering. If every transaction takes the same locks in the same global order, no cycle can form. PocketBank
   locks the smaller account id first (`lockOrder=ID`, default). In SQL: `ORDER BY id COLLATE "C"` (byte order, matching Java's
   `String.compareTo` for the ASCII ids the pattern allows).
2. Detection and recovery. For cycles that ordering cannot prevent, the victim is retried (section 12).

The lab's `lockOrder=REQUEST` takes the source first then the target; with `gapMs` between the locks it forms the cycle
reliably. It is refused as a default unless lab mode is on.

Worked example A1 (the cycle, ILLUSTRATIVE; S03-06): transfer 1 is A to B, transfer 2 is B to A, `lockOrder=REQUEST`, `gapMs=200`.

| Time (ms, ILLUSTRATIVE) | Transfer 1 | Transfer 2 |
|---|---|---|
| 0 | UPDATE ACC-A (lock A) | UPDATE ACC-B (lock B) |
| 0 to 200 | sleeps | sleeps |
| 200 | UPDATE ACC-B waits for transfer 2 | UPDATE ACC-A waits for transfer 1 |
| 700 | detector runs (500 ms after the wait began) | |
| 700 | one of them gets 40P01 and rolls back | the other continues and commits |
| 700 + jitter | the victim retries (attempt 2), no longer in conflict, commits | |

Both end `201`, one with `attempts:2`, balances unchanged in total. The evidence is `deadlocks >= 1` (the scenario prints a NOTE
when timing prevented the deadlock). The time cost about 500 ms plus the retry.

Worked example A2 (the same pair with ordering, ILLUSTRATIVE): `lockOrder=ID`: both lock `ACC-A` first. Transfer 2's first UPDATE
waits for transfer 1 (a queue, not a cycle), proceeds after the commit; `deadlocks == 0`,
`DeadlockAndRetryTest#lockOrderIdNeverDeadlocksForTheSameOppositePair`. The price of safety is only that the two transfers
serialise.

Worked example A3 (a deadlock the ordering does not prevent, ILLUSTRATIVE): a transfer locks accounts in id order but another
code path (a bulk job) locks a ledger row first and an account second. The ordering of accounts alone cannot see that cycle. The
rule is global: every transaction in the system must follow one lock-acquisition order; this is a design discipline, not a
feature of the database. Retry remains the net below.

## 16. Write skew and serializable snapshot isolation

In a kid's words: two night guards in a building are each told "you may leave if at least one other guard stays". Each looks at
the room, sees two guards, and leaves. Now the building is empty, though each guard followed the rule on what he saw.

Precisely: write skew occurs when two transactions read overlapping data, make disjoint writes, and each write is valid given
its own snapshot but not given the other's. Snapshot isolation (REPEATABLE READ) allows it, because there is no write-write
conflict on the same row to detect. SERIALIZABLE in PostgreSQL uses Serializable Snapshot Isolation: it tracks read-write
dependencies between concurrent transactions and aborts one when it finds a dangerous structure, with SQLSTATE 40001 ("could not
serialize access due to read/write dependencies among transactions"). The application must retry; false positives are possible
(SSI is conservative), so a retry loop is part of using the level.

The lab table `lab_joint` models "two accounts with a joint rule: the SUM must stay at least 0". It has no per-row check on
purpose.

Worked example A4 (write skew, ILLUSTRATIVE; S03-08): `J1` = 100, `J2` = 100 (sum 200). Transaction 1 reads the sum (200) and
subtracts 150 from `J1` if `sum - 150 >= 0` (50 >= 0, true); transaction 2 reads the sum (200) and subtracts 150 from `J2`. A
`CyclicBarrier` makes both read before either writes.

| Level | T1 | T2 | Final `J1 + J2` | `anomalyObserved` |
|---|---|---|---|---|
| READ COMMITTED | commits (J1 = -50 would be allowed, rule is on the sum) | commits | -100 | true |
| REPEATABLE READ | commits | commits (different row, no write conflict) | -100 | true |
| SERIALIZABLE | commits | 40001 `aborted_40001` | 50 | false |

(`UnsafeAndIsolationTest#writeSkewHappensAtRepeatableReadAndBothTransactionsCommit`,
`#writeSkewIsPreventedAtSerializableBecauseOneTransactionAbortsWith40001`.) The values assume the sum rule is enforced only in the
application code, as in the probe.

Worked example A5 (the single-statement alternative, ILLUSTRATIVE): the same joint rule can be enforced without SERIALIZABLE by locking
a single parent row (`SELECT ... FOR UPDATE` on a "joint" row that both transactions must take), turning the skew into a
queue; or by one conditional statement that reads and writes the same rows. The point: a higher isolation level is one way to
close a gap, a narrower critical section is another, and which is cheaper depends on contention. PocketBank's default avoids the gap
by never separating the check from the write.

## 17. Connection pools and Little's Law

In a kid's words: a pool is a rack of 10 bicycles for 200 kids. Kids who find the rack empty wait a short while and then
go home disappointed. If some kids sit on a bicycle for an hour without pedalling (waiting for a locked door), the rack is empty
even though nobody is going anywhere.

Precisely: opening a database connection is expensive (a backend process, authentication), so the application keeps a pool
(HikariCP: `maximum-pool-size` 10, `minimum-idle` 10, `connection-timeout` 1000 ms). A request borrows a connection for the
duration of its transaction and returns it afterwards. A request that cannot get one in 1000 ms fails with
`SQLTransientConnectionException`, which becomes `503 db_busy`.

Little's Law relates three averages in a stable system: `L = lambda x W`, with L the number of items in the system, lambda the
arrival (and departure) rate and W the time each item spends in it. For a pool: connections busy `L` = transactions per second
`lambda` times connection hold time `W`. The maximum throughput of a pool of N connections is therefore `N / W`, independent of
how many threads call it.

Connection hold time is NOT query time: a transaction holds its connection while it waits for a row lock, while a lab `gapMs`
sleeps, and while it waits for a slow plan. Everything that lengthens W lowers the ceiling (7A.D item 2).

Worked example A6 (ILLUSTRATIVE, ASSUMPTION): N = 10, W = 10 ms: ceiling 10 / 0.010 = 1000 tps. If lock waits push W to
100 ms, the ceiling is 100 tps. The same 200 Tomcat threads now find the pool empty most of the time, and requests beyond the
pool wait up to 1000 ms and then answer 503 `db_busy`.

Worked example A7 (the foundation example): the repository's [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) works through 5
connections x 200 ms = 25 tps (a standing illustration there, not a PocketBank measurement): the same arithmetic, a slower
transaction.

Worked example A8 (why a bigger pool can hurt, ILLUSTRATIVE): when the bottleneck is one row lock, every extra connection adds one more
transaction that can be waiting for the same lock. 50 connections do not give 5x the throughput of 10; they give the same
throughput with 50 waiters, longer queues, more transactions that cross `lock_timeout`, and 50 PostgreSQL backends competing for CPU.
The right size is the smallest pool that keeps the CPU busy, not the largest the server allows. S03-10 (a pool of 3 and eight slow
transfers) reports `pool.pending`, `503 db_busy` and recovery.

## 18. Hot-row ceilings

In a kid's words: if every kid in school wants to write on the same sticker, they queue at the one sticker, however many
pencils the school buys.

Precisely: all transfers involving one account must update one row. Two transactions cannot hold the lock together, so the
transactions touching that account run one after another. If each holds its lock for the transaction time `hold`, the ceiling
for that account is `1 / hold` per second, however many CPUs, threads or connections exist. Total throughput across many
distinct accounts scales (until the pool or CPU limit); throughput on ONE account does not. Only a shorter `hold` raises
the ceiling.

What shortens `hold` (all in the default path): conditional UPDATE rather than SELECT-then-UPDATE (no round trip while locked), no
network calls or slow work inside the transaction, commit right after the last write, indexes so no UPDATE or INSERT waits for
I/O. What does not: more threads, bigger pools, more retries.

Remedies beyond this lab (design text, [03 Architecture](03-ARCHITECTURE.md) scaling evolution, ILLUSTRATIVE): split the hot
balance into buckets; append to the ledger only and project asynchronously (the overdraft guard becomes a reservation); batch small
credits; shard by account.

Worked example A9 (the ceiling, ILLUSTRATIVE ASSUMPTION): `hold` = 8 ms: ceiling 125 tps on the hot account. Offered load 400 tps
to one account: the queue grows without bound at 275 tps arrival-over-capacity; waiters hold connections, the pool empties,
`lock_timeout` (3 s) starts to fire, transfers retry (more load), then `503 try_again` and `503 db_busy` appear. The system
fails by queueing, not by crashing; the honest signals are the counters of `/admin/stats` and `db.sh locks`.

Worked example A10 (many accounts versus one, ILLUSTRATIVE): `TransferClient --mode random-pairs --accounts 20` spreads load over
20 accounts; transfers on disjoint pairs do not wait for each other, so the aggregate is far higher than the single-account
ceiling. `--mode hot-account` sends every transfer to one account and hits the ceiling. S03-07 contrasts the two for each strategy.
Numbers are measured by you, not predicted here.

## 19. Transaction scope across layers

Precisely: where the transaction begins and ends decides what can be atomic, what is held, and what can be retried:

- Engine: one transaction per attempt. All writes of one transfer are inside it. This gives atomicity of the legs.
- Service: the retry loop is OUTSIDE the transaction (an aborted transaction cannot be continued, only restarted).
- Controller: no transaction (open-in-view is off, so no connection is held while the response is serialised).
- A retry loop INSIDE a transaction would retry statements in an aborted transaction (PostgreSQL ignores them until
  rollback), which is why it is never done.
- Idempotency re-read after a race: a NEW transaction, because the first is aborted.
- Reconciliation: one read-only REPEATABLE READ transaction, because a consistent snapshot is the requirement.

Rule of thumb: keep transactions as short as correctness allows, do slow work (HTTP calls, sleeps, file I/O) outside, and
never hold a transaction open across a user interaction.

Worked example A11 (scope too large, ILLUSTRATIVE): imagine a transfer that calls a fraud-scoring service for 300 ms inside
the transaction after locking the debit account. `hold` becomes at least 300 ms, so the hot-account ceiling falls to about
3 tps (`1 / 0.3`), and a pool of 10 holds at most 33 such transactions per second (`10 / 0.3`). Doing the call BEFORE the
transaction, and passing the result in, restores the milliseconds. (PocketBank has no such call; the example shows why.)

Worked example A12 (scope too small, ILLUSTRATIVE): committing the debit and then starting a second transaction for the credit
makes a crash between them lose money: the debit is durable, the credit never happened. Atomicity needs ONE transaction for both
legs, which is what `failAt=AFTER_DEBIT` shows (S03-05, and S03-12 for the non-transactional MongoDB option, UNVERIFIED).

## 20. Document-database transactions and the replica-set requirement (UNVERIFIED)

In a kid's words: a notebook with one page per account. Changing one page at a time is always safe. To change two pages as one
move, the teacher needs a second notebook to compare against (a replica set) so she can promise "both pages changed or neither".

Precisely (UNVERIFIED in this lab; the statements describe MongoDB's documented model, to be verified on the Mac): MongoDB
operations on a SINGLE document are atomic, even when they modify several fields. Changes across several documents, such as
debiting one account document, crediting another and inserting a transfer and two ledger documents, need a multi-document
transaction. Multi-document transactions are available on a replica set and on a sharded cluster (a standalone `mongod` does not
support them). The lab therefore runs a single-node replica set `rs0`. This is a deployment requirement, not a weakness of the
guarantee: MongoDB provides ACID transactions across documents.

What differs from the SQL version is transaction scope, retry behaviour and modelling cost:

| Aspect | PostgreSQL (jdbc, jpa) | MongoDB replica set (UNVERIFIED) |
|---|---|---|
| Atomic unit | A transaction over rows in any tables | One document without a transaction; several documents within a transaction |
| Conflict on the same row or document | The second writer WAITS for the row lock | The second writer fails FAST with a write conflict (error 112, label `TransientTransactionError`); no queue |
| Retry | Needed for 40001, 40P01, 55P03, version conflicts | Needed for `TransientTransactionError` and `UnknownTransactionCommitResult` |
| Isolation | READ COMMITTED default; REPEATABLE READ, SERIALIZABLE | Snapshot read concern in the transaction (`SNAPSHOT` in the lab response) |
| Durability handshake | `synchronous_commit` | Write concern `majority` in the transaction |
| Integrity rules | CHECK, FOREIGN KEY, UNIQUE, trigger in the schema | Unique index on `idempotencyKey`; the rest is application code (no FK, no CHECK, no append-only trigger) |
| Ledger id source | `bigserial` sequence | A `counters` document updated in the transaction: a global hot spot (every transfer writes it) |
| Deployment | One server is enough | A replica set (or sharded cluster) is required for transactions |

Worked example A13 (a write conflict, ILLUSTRATIVE, UNVERIFIED): two transactions debit the same account document. The second
`findOneAndUpdate` meets a document modified by an uncommitted transaction and raises a write conflict at once; the driver
labels the error `TransientTransactionError`; PocketBank maps it to `MONGO_TRANSIENT`; the same bounded retry loop applies. In
SQL the second transaction would wait on the row lock (and succeed or time out). Under a hot account the Mongo version tends to
a retry storm like `OPTIMISTIC`; the SQL conditional update tends to a queue.

Worked example A14 (the counter hot spot, ILLUSTRATIVE, UNVERIFIED): every transfer increments one `counters` document to get ledger
ids. Even transfers between completely different accounts conflict on that document: contention that does not exist in the
PostgreSQL version (a sequence is not rolled back and does not conflict). The lab keeps this design so the cost of mimicking a
relational feature is visible; production designs would use ObjectIds or generated identifiers.

Worked example A15 (a transient commit, ILLUSTRATIVE, UNVERIFIED): the commit reply is lost (network); the driver cannot know whether it
committed and labels `UnknownTransactionCommitResult`. The engine maps it to `MONGO_TRANSIENT` and retries; the idempotency key (unique
index) turns a retry of an already committed transfer into a replay. This is why idempotency is not optional with retries, in any
database.

## 21. Partial failure without a transaction (UNVERIFIED, lab only)

Precisely: the MongoDB adapter has `transactional=false` for `CONDITIONAL_UPDATE`: the transfer document is inserted first (it
claims the idempotency key), then the debit, the credit and the ledger lines are written as independent operations, each atomic
on its own document, with no transaction around them. With `failAt=AFTER_DEBIT` the debit stays; the credit and ledger never
happen; the response reports isolation `NONE`.

Worked example A16 (what the reconciliation shows, ILLUSTRATIVE, UNVERIFIED): `ACC-A` is 950000 (debited), `ACC-B` is 1000000 (not
credited). Total 1950000 against 2000000: `totalOk:false`, `ACC-A` fails (`expected = 1000000 - 0 = 1000000` from an empty ledger,
stored 950000), `ACC-B` is consistent with its empty ledger, and `unpairedTransfers` is 1 (a transfer document with no ledger
lines). `INV-TOTAL`, `INV-LEDGER` and `INV-PAIRED` are reported broken. The message for a team: "each write was atomic; the
business operation was not".

Worked example A17 (the repair is a decision, ILLUSTRATIVE): the broken transfer can be completed (credit and ledger written
with the same transfer id, because the transfer document exists) or reversed (credit the debit back). Either is a new, recorded
action. A transaction makes the question disappear; its absence makes it a runbook.

## 22. What PocketBank deliberately does not do

| Topic | Why not here | Where it belongs |
|---|---|---|
| Multi-currency, fees, interest | The lab is about the transactional core | Not in the curriculum |
| Asynchronous projection, outbox, events | Needs a broker and delivery semantics | Weeks 11 and 15 (messaging, throughput) |
| Caching the balance | Staleness against a ledger that must be exact | Week 13 |
| Replicas and sharding | Replication lag and cross-shard transfers | Week 14 |
| Audit-grade immutability | WORM, hash chains, notary | Beyond this curriculum |
| Authentication and per-account authorisation | Identity is a separate subject | Week 19 |
| `SELECT ... FOR UPDATE SKIP LOCKED`, advisory locks | Queue semantics rather than balances | Later weeks |
| Table partitioning of the ledger | Ledger size is small here | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) |
| Prepared-statement and plan caching details | Not material to the lab | [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) |

## 23. Misconceptions and quick answers

| Claim | Correct statement |
|---|---|
| "SERIALIZABLE everywhere makes it safe and simple" | It makes anomalies impossible but adds 40001 failures and retries; the default conditional UPDATE needs no more than READ COMMITTED |
| "REPEATABLE READ in PostgreSQL allows phantoms" | Not in PostgreSQL; it is snapshot isolation. It still allows write skew |
| "Optimistic locking is always faster" | Only when conflicts are rare; on a hot row it becomes a retry storm |
| "More connections, more throughput" | Only until a bottleneck: with one hot row more connections add waiters (sections 17, 18) |
| "A retry is always safe" | Only for idempotent operations or with an idempotency key; only for RETRYABLE failures |
| "A unique constraint stops duplicates, so no code is needed" | It stops the second insert; the loser's transaction is aborted and the code must turn that into a replay |
| "A deadlock is a bug" | A cycle is a design outcome; prevention by ordering removes most; detection and retry cover the rest |
| "An index always helps" | Not for low-selectivity queries or tiny tables; read the plan (section 13) |
| "MongoDB cannot do transactions" | It can, on a replica set or sharded cluster; the comparison is scope, retry behaviour and modelling cost (UNVERIFIED here) |
| "The balance column is the truth" | The ledger is the truth; the balance is a projection that reconciliation verifies |
| "A passing test run proves performance" | Correctness assertions say nothing about throughput; measurements are separate and blank until you fill them |

## Part 3 worked examples

| ID | Topic | Section |
|---|---|---|
| A1 | The deadlock cycle with `REQUEST` order | 15 |
| A2 | The same pair with `ID` order | 15 |
| A3 | A cycle that account ordering cannot prevent | 15 |
| A4 | Write skew at three levels | 16 |
| A5 | Closing the gap with a single lock | 16 |
| A6 | Pool ceiling and hold time | 17 |
| A7 | The foundation Little's Law example | 17 |
| A8 | Why a bigger pool can hurt | 17 |
| A9 | The hot-row ceiling and the queue | 18 |
| A10 | Many accounts versus one | 18 |
| A11 | A transaction scope that is too large | 19 |
| A12 | A transaction scope that is too small | 19 |
| A13 | A MongoDB write conflict (UNVERIFIED) | 20 |
| A14 | The counters hot spot (UNVERIFIED) | 20 |
| A15 | An unknown commit result (UNVERIFIED) | 20 |
| A16 | What the reconciliation shows after a partial failure (UNVERIFIED) | 21 |
| A17 | Repair is a decision (UNVERIFIED) | 21 |

Totals: 13 beginner, 16 intermediate and 17 advanced worked examples. Every figure in them is ILLUSTRATIVE or an ASSUMPTION; your
own measurements belong in [11 Performance](11-PERFORMANCE.md).
