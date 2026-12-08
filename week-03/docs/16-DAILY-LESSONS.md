# 16 - Daily Lessons (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Every command below was written but never run. Every output is a PREDICTION from reading the code, labelled PREDICTED, ESTIMATE or UNVERIFIED; where a command depends on macOS, Docker Desktop, PostgreSQL behaviour, JDK output formats or Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 behaviour it is marked "verify on the Mac". Measurement tables are blank. The MongoDB variant is UNVERIFIED wherever it appears. Learning mastery is a separate status from generation (see [../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md)); nothing here is complete until you have done the work. All money is simulated INR in minor units: `1000000` = INR 10,000.00, a standard transfer `50000` = INR 500.00, the two fixture accounts hold `2000000` in total.

Six sessions of 90 minutes plus one optional revision day. Every session has the same five blocks:

| Block | Minutes | Purpose |
|---|---|---|
| Concepts | 20 | Specific reading, then say the idea in your own words |
| Design | 20 | A paper or Markdown exercise that produces an artefact |
| Code | 30 | Exact commands and file reading in this repository |
| Failure simulation | 10 | A bounded, safe fault and its diagnosis |
| Communication and interview | 10 | Speak the answer aloud; use [13-QUESTIONS.md](13-QUESTIONS.md) |

## How to use this file

1. Working directory is `week-03` for every command unless stated. From the repository root run `cd "week-03"`. The parent folder name contains a space, so quote any path you type that includes it.
2. Core work is exactly the five blocks (90 minutes). Optional extended exercises are listed separately at the end of each day. They are NOT part of the 90 minutes and do not pretend to fit: scenarios restart the application, warm it up, run concurrent load and shut down again, which takes minutes each, and the first Maven build needs internet and time. Do them on another day or skip them.
3. Setup is not counted in the session. Before Day 1 follow [02-SETUP.md](02-SETUP.md): Java 21 on `PATH`, Maven 3.9.x, Docker Desktop running, curl, and a first successful `bash scripts/test.sh` (203 test executions predicted without MongoDB, from 161 declared tests in 14 classes; see [10-TESTING.md](10-TESTING.md) and checks C-01 to C-20 in [17-VERIFICATION.md](17-VERIFICATION.md)). If the first build or the first database start has not been done, do it before the session, not inside it. The PostgreSQL image download alone can take longer than a session block (verify on the Mac).
4. Only one lab application instance runs at a time. Ports 20301 (application), 20302 (PostgreSQL) and, only on Day 6 and the Revision day, 20303 (MongoDB, compose profile `mongo`) must be free or already belong to this project. Everything is bound to 127.0.0.1; the Compose project is `pocketbank-w03` and the containers are `pocketbank-w03-db` and `pocketbank-w03-mongo`. End every day with `bash scripts/stop.sh`; the database container stays up unless you stop it.
5. `.run/` holds logs, JFR files, thread dumps, results, the per-run admin token and the generated database passwords. Treat it as sensitive; delete what you do not need. `bash scripts/reset.sh --yes` is DESTRUCTIVE (it removes the containers, the data volume and `.run/`) and appears only on the Revision day.
6. Never put the admin token or a database password on a command line. The scripts read them from `.run/` themselves. Where a day needs an admin call, use the `lib.sh` helpers through a throwaway `bash -c` as shown below; they send the token through curl's stdin configuration. Idempotency keys are not secrets: typing a literal key such as `d1-pay-0001` is fine.
7. Keep a notebook. At the end of each session write three lines: what I predicted, what happened (or "not run"), what I would check next.
8. Every number printed here is a PREDICTION or ILLUSTRATIVE arithmetic. Replace each with your own observation, or write "not run". Never write a result you did not see.
9. Each session leaves the database in a known state through `fixture_reset` (it truncates the ledger and the transfers and re-creates the accounts; it needs the admin token and the exact confirmation string, both supplied by the helper). Keys can therefore be reused after a reset; without a reset a reused key is a replay on purpose.

Helpers used on several days (copy into your terminal, not into a file; verify on the Mac that sourcing `scripts/lib.sh` inside `bash -c` behaves as written):

```bash
BASE=http://127.0.0.1:20301
# admin and fixture calls without a token on any command line
reset_fixture() { bash -c '. scripts/lib.sh; fixture_reset "$@"' _ "$@"; }          # reset_fixture [balanceMinor] [accounts]
admin_stats()   { bash -c '. scripts/lib.sh; admin_get "$(url_of)/admin/stats"'; echo; }
stats_zero()    { bash -c '. scripts/lib.sh; stats_reset'; }
reconcile()     { bash -c '. scripts/lib.sh; reconcile_state'; echo; }              # true | false | unavailable
total()         { bash -c '. scripts/lib.sh; total_balance'; echo; }
# one transfer through the public endpoint: pay KEY FROM TO AMOUNT
pay() { curl -sS -i -X POST "$BASE/transfers" -H "Idempotency-Key: $1" -H "Content-Type: application/json" \
          --data "{\"from\":\"$2\",\"to\":\"$3\",\"amountMinor\":$4}"; echo; }
# lab transfer (needs: bash scripts/start.sh --lab): labpay KEY FROM TO AMOUNT 'extra json fields'
labpay() { curl -sS -i -X POST "$BASE/lab/transfers" -H "Idempotency-Key: $1" -H "Content-Type: application/json" \
          --data "{\"from\":\"$2\",\"to\":\"$3\",\"amountMinor\":$4,$5}"; echo; }
```

Reading references that exist outside this repository (look them up; they are standard): the PostgreSQL documentation chapters on concurrency control (introduction to MVCC, transaction isolation, explicit locking, and the error codes appendix for SQLSTATE 40001, 40P01, 55P03, 57014 and 23505); the page on `EXPLAIN` and `pg_stat_activity`; Martin Kleppmann, Designing Data-Intensive Applications, chapters 3 (storage and indexes) and 7 (transactions); the HikariCP wiki page "About Pool Sizing"; the MongoDB manual pages on transactions, read concern, write concern and the `TransientTransactionError` label (UNVERIFIED relevance until you run the variant); John Little's law as taught in any queueing text; the AWS Architecture Blog article "Exponential Backoff and Jitter".

## Scenario integration map

The twelve labs S03-01 to S03-12 are spread over the six days, two per day. Each day has a core part that fits the 90 minutes (mostly by hand, with a handful of short commands) and an optional part (the full scripted scenario). The durations are ESTIMATES for a first run on the Mac, including application restarts; no scenario has been run. A scenario passing means its scripted assertions held on that run on that machine; it is not a performance claim.

| Scenario | Topic | Day | Core part (inside the 90 minutes) | Optional full scenario (outside) | Estimated full run |
|---|---|---|---|---|---|
| S03-01 | Healthy transfer, ledger, replay, reconciliation | Day 1 | One transfer, its two ledger lines, the replay and `db.sh invariants` by hand | `bash scripts/run-scenario.sh S03-01` | 1 to 2 minutes |
| S03-02 | 200 concurrent mixed transfers keep the total | Day 1 | Predict the counters on paper and run 20 concurrent transfers once | `bash scripts/run-scenario.sh S03-02` | 2 to 4 minutes |
| S03-03 | Lost update baseline versus the guarded default | Day 2 | Read the unsafe path, run two overlapping lab transfers by hand | Full scenario with REPEATABLE READ and SERIALIZABLE rounds (restarts the application) | 4 to 8 minutes |
| S03-04 | Insufficient funds, 30 concurrent transfers | Day 2 | Three sequential transfers from an account holding two payments | Full scenario with 30 concurrent requests | 2 to 4 minutes |
| S03-05 | Injected failure rolls back both legs | Day 3 | `failAt` AFTER_DEBIT once, then the same key without it | Full scenario with all three failure points | 2 to 3 minutes |
| S03-09 | Query plans: Seq Scan versus Index Scan | Day 3 | Seed the plan lab, read both plans from `db.sh plan` | Full scenario with the `/lab/statement` calls | 2 to 4 minutes |
| S03-06 | Opposite lock order, deadlock, ordered locks | Day 4 | Two overlapping lab transfers with lock order REQUEST, then ID | Full scenario (two restarts, a no-retry run) | 4 to 8 minutes |
| S03-10 | Lock wait, timeouts, tiny pool | Day 4 | One slow transfer, one waiting transfer, `db.sh locks`; pool arithmetic | Full scenario with the pool squeeze (restarts with `--pool 3`) | 4 to 8 minutes |
| S03-08 | Isolation: non-repeatable read and write skew | Day 5 | The four `/lab/isolation-probe` calls | `bash scripts/run-scenario.sh S03-08` | about 1 minute (ESTIMATE; the scenario header says about 15 seconds of work) |
| S03-07 | Locking strategies, low versus high contention | Day 5 | One workload per profile with the default strategy and OPTIMISTIC | Full scenario with six runs | 2 to 5 minutes |
| S03-11 | JDBC versus JPA, same contract | Day 6 | Read the engines side by side; one contract subset on each adapter by hand | Full scenario (two restarts) | 5 to 10 minutes |
| S03-12 | PostgreSQL versus MongoDB variant (UNVERIFIED) | Day 6 | Read only (design and expected failure shape); run only if you accepted the unverified image | Full scenario (needs `bash scripts/db-up.sh --mongo`) | 5 to 15 minutes, UNVERIFIED |

Dependent scenarios (S03-01, S03-02, S03-04, S03-05, S03-07, S03-08, S03-09) use the application that is already running and exit with status 2 (nothing asserted) when it is unreachable or in the wrong mode: S03-05, S03-07, S03-08 and S03-09 need `bash scripts/start.sh --lab`. Self-restarting scenarios (S03-03, S03-06, S03-10, S03-11, S03-12) stop and start the application themselves and restore the default mode at the end. When the day text says "start the application", the mode is named.

Question numbers (Q1 and so on) refer to [13-QUESTIONS.md](13-QUESTIONS.md). Decision numbers refer to [adr/README.md](adr/README.md) and [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md).

## Day 1

Theme: a transfer is one transaction. ACID, MVCC, money as integer minor units and the ledger that explains every balance. Scenarios S03-01 and S03-02.

### Concepts (20 minutes)

1. Read the sections of [04-CONCEPTS.md](04-CONCEPTS.md) on ACID, MVCC (row versions, snapshots, why readers do not block writers) and transactions (read the headings, then the sections on atomicity and durability). Read [adr/ADR-003-money-as-integer-minor-units.md](adr/ADR-003-money-as-integer-minor-units.md) and [adr/ADR-004-immutable-ledger-with-balance-projection.md](adr/ADR-004-immutable-ledger-with-balance-projection.md).
2. Say aloud, with one PocketBank example each: Atomicity (the debit and the credit and the two ledger lines are all or nothing), Consistency (`CHECK (balance_minor >= 0)`, the unique constraint, and the rules the database cannot check: the total), Isolation (what a second transaction may see of the first), Durability (what a commit promises, and what it does not promise on a laptop with a single container).
3. Say why money is a `long` of paise and never a `double`: `0.1 + 0.2` is not `0.3`, and a sum of floats depends on the order of addition. Say what an INR amount of `50000` means (INR 500.00).
4. Say the six invariants in your own words: INV-TOTAL (the total stays `2000000`), INV-NONNEG, INV-LEDGER (opening plus credits minus debits equals the balance, per account), INV-PAIRED (every transfer has exactly one DEBIT and one CREDIT), INV-IMMUTABLE, INV-ONCE (a key moves money at most once). Which of them can a constraint enforce, and which need reconciliation?

### Design (20 minutes)

Artefact: `notes/day1-transfer-trace.md` (your own file, not in the repository).

1. Write the statement sequence of one transfer for CONDITIONAL_UPDATE as a numbered list, from "does the key exist?" to commit. Do not read the code first; then compare with `JdbcTransferEngine` (Code block). Mark which statements take row locks.
2. For each crash point (after statement 1, after the debit, after the credit, after the ledger lines, after commit but before the HTTP answer) write what the database contains afterwards and what the client sees. The last case is the reason idempotency exists (Day 3).
3. Draw a three-row table of the money state for a transfer of `50000` between `ACC-A` (1000000) and `ACC-B` (1000000): before, after, ledger lines with `balanceAfterMinor`. Compute the reconciliation formula for both accounts by hand.
4. Decide, with a reason, whether the balance column is a fact or a cache of the ledger (ADR-004) and what you would do if they disagreed.

### Code (30 minutes)

Read (10 minutes): `src/main/resources/db/schema.sql` (constraints, the unique key `transfers_idempotency_key_key`, the unique `(transfer_id, direction)`, the index `ledger_entries_account (account_id, id DESC)`, the trigger `pb_ledger_immutable`), the `conditionalUpdate` method of `src/main/java/com/senior/pocketbank/engine/jdbc/JdbcTransferEngine.java` and `JdbcSql.java`. Note which statement returns the new balance (`RETURNING`) and why the engine never reads a balance first.

Run (20 minutes). Start the application in default mode, reset the fixture and make one transfer:

```bash
# working directory: week-03
bash scripts/start.sh
BASE=http://127.0.0.1:20301     # plus the helpers from "How to use this file"
reset_fixture
curl -sS "$BASE/accounts"; echo
pay d1-pay-0001 ACC-A ACC-B 50000
```

PREDICTED: the fixture shows `ACC-A` 1000000 and `ACC-B` 1000000. The transfer answers `201`; the body has `transferId`, `from`, `to`, `amountMinor` 50000, `fromBalanceMinor` 950000, `toBalanceMinor` 1050000, `replayed` false and `attempts` 1. The response fields are listed in `TransferController.TransferResponse`; verify the exact JSON on the Mac.

```bash
curl -sS "$BASE/accounts/ACC-A/ledger"; echo
curl -sS "$BASE/accounts/ACC-B/ledger"; echo
reconcile
bash scripts/db.sh invariants
```

PREDICTED: one DEBIT line for `ACC-A` with `balanceAfterMinor` 950000 and one CREDIT line for `ACC-B` with 1050000, both for the same `transferId`; `reconcile` prints `true`; `db.sh invariants` prints four PASS lines (`INV-TOTAL`, `INV-LEDGER`, `INV-PAIRED`, `INV-NONNEG`) and exits 0.

Replay the same request (the second call must not move money):

```bash
pay d1-pay-0001 ACC-A ACC-B 50000
curl -sS "$BASE/accounts"; echo
```

PREDICTED: `200` (not 201), `replayed` true, balances unchanged at 950000 and 1050000, still only one DEBIT and one CREDIT per account. Write down what `attempts` says on the replay and why.

Concurrent total (S03-02 core): predict first, then run 20 concurrent mixed transfers once.

```bash
bash -c '. scripts/lib.sh; fixture_reset; run_client --base "$(url_of)" --transfers 20 --concurrency 10 --mode mixed --amount 50000 --expected-total 2000000'
reconcile
bash scripts/db.sh invariants
```

PREDICTED: the client prints a tally in which every request is a 201 (balances 1000000 cannot be exhausted by twenty payments of 50000 in either direction); `total_ok=true`; `reconcile` prints `true`. The first call may compile the client classes and takes longer (verify on the Mac). Which counter in `admin_stats` shows whether any retry was needed? PREDICTED: `retries` 0 or very small, `deadlocks` 0, because the default lock order is by id.

### Failure simulation (10 minutes)

Safe fault: try to break the ledger. Nothing here is destructive to anything but the lab data.

```bash
bash scripts/db.sh psql -- -c "UPDATE ledger_entries SET amount_minor = 1"
bash scripts/db.sh psql -- -c "DELETE FROM ledger_entries"
pay d1-bad-0001 ACC-A ACC-B 0
pay d1-bad-0002 ACC-A ACC-ZZ 50000
```

PREDICTED: the UPDATE and the DELETE fail with an error naming `ledger_entries is append-only` (SQLSTATE `P0001`), nothing changes; amount 0 answers `400 invalid_request`; the unknown account answers `404 unknown_account` and no balance moves. Then think about what the trigger does NOT stop: `TRUNCATE` (the reset endpoint uses it) and a table owner who drops the trigger. That is why the documents call the ledger "append-only by guard", not tamper-proof (17 section 8 items 11 and 12). Do not run TRUNCATE by hand; the reset helper is the supported way.

### Communication and interview (10 minutes)

Answer aloud in 90 seconds each, then compare with the model answers: Q13 (why an immutable ledger plus a balance column), Q1 (the total is wrong after a busy hour: diagnose), Q2 (a customer's balance does not match their ledger). Practise the one-line statement: "The balance is a projection of the ledger that is updated in the same transaction; reconciliation is the proof that they agree."

### Expected learning

- You can list the seven statements and the commit of one transfer and say which hold locks.
- You can state each ACID property with a PocketBank example and the limit of each on a single-container laptop.
- You can say why the balance may never be derived by the client and why a `double` is wrong for money.
- You can state which invariants the schema enforces and which only reconciliation proves.

### Homework (45 to 60 minutes, outside the session)

1. Write the reconciliation SQL for one account from memory (opening plus credits minus debits against the balance) and run it with `bash scripts/db.sh psql -- -c "..."` against the fixture (read-only). Compare with the query in Q2.
2. Read [04-CONCEPTS.md](04-CONCEPTS.md) on MVCC again and explain, with `xmin` and `xmax`, why an UPDATE of the balance creates a new row version and what that implies for table bloat on a hot account (autovacuum).
3. Write three sentences for finance: what "exactly once" means for a transfer, and what it cannot mean.
4. Predict (and write down) what S03-02 does with 200 transfers instead of 20; do not run it yet.

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S03-01` then `bash scripts/run-scenario.sh S03-02` (the scenario assertions are listed in the headers of `scenarios/S03-01.sh` and `scenarios/S03-02.sh`; PASS means the invariants held, nothing more).
- Write a unit-level argument for why `INV-TOTAL` could hold while `INV-LEDGER` breaks (Day 2 shows a real example).
- Run `bash scripts/db.sh activity` during the concurrent run from another terminal and note what an idle pooled connection looks like in `pg_stat_activity`.

## Day 2

Theme: the lost update and the three correct ways to avoid it. Atomic conditional UPDATE, `SELECT ... FOR UPDATE`, an optimistic version column; the exact-funds boundary. Scenarios S03-03 and S03-04.

### Concepts (20 minutes)

1. Read [adr/ADR-005-conditional-update-and-ordered-locks-by-default.md](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md) and [adr/ADR-006-optimistic-versus-pessimistic-locking.md](adr/ADR-006-optimistic-versus-pessimistic-locking.md), and the locking sections of [04-CONCEPTS.md](04-CONCEPTS.md) (row locks, how a second `UPDATE` waits and re-checks the predicate in READ COMMITTED).
2. Say the lost update in three steps: both read 1000000, both compute 950000 in Java, the second write overwrites the first. Say why every single-user test passes.
3. Say how `UPDATE accounts SET balance_minor = balance_minor - :amount WHERE id = :id AND balance_minor >= :amount RETURNING balance_minor` removes the race: the decision and the write are one statement, the row lock serialises writers, the waiting writer re-evaluates the predicate against the new committed value (UNVERIFIED detail of PostgreSQL EvalPlanQual; check in the documentation).
4. Say the three strategies in one sentence each with their cost: conditional update (shortest lock hold, one rule only), pessimistic lock (explicit and general, holds the lock across the read-decide-write), optimistic version (no lock, retries under contention; Day 5 shows the storm).

### Design (20 minutes)

Artefact: `notes/day2-strategy-table.md`.

1. Build a table of the four strategies (CONDITIONAL_UPDATE, PESSIMISTIC, OPTIMISTIC, UNSAFE_READ_MODIFY_WRITE) by: statements per transfer, where the funds check happens, what is locked and for how long, what a conflict looks like, and what the client sees. Fill it from the code on Day 2 (`conditionalUpdate`, `pessimistic`, `optimistic`, `unsafeReadModifyWrite` in `JdbcTransferEngine`) rather than from memory.
2. Work the exact-funds case: an account holds `100000`, thirty requests of `50000` arrive together. How many succeed (exactly 2), how many are refused (28), and what does the guard do for the third writer. Why can the balance never be observed below zero even for a moment?
3. Write the hold-time estimate: with 3 round trips inside the lock at ASSUMED 0.5 ms each the hold is 1.5 ms, so one account tops out near 667 transfers per second (ILLUSTRATIVE). Redo it for 7 round trips.

### Code (30 minutes)

Read (10 minutes): `unsafeReadModifyWrite` and `debitGuarded` in `JdbcTransferEngine`, the `TransferService.transfer` retry loop, `ApiExceptionHandler` (which status for `InsufficientFundsException`).

Run (20 minutes). Part A, the exact-funds boundary (S03-04 core, default mode):

```bash
# working directory: week-03; the application runs in default mode (bash scripts/start.sh)
BASE=http://127.0.0.1:20301
reset_fixture 100000 2
pay d2-fund-0001 ACC-A ACC-B 50000
pay d2-fund-0002 ACC-A ACC-B 50000
pay d2-fund-0003 ACC-A ACC-B 50000
curl -sS "$BASE/accounts"; echo
reconcile
```

PREDICTED: the first two answer `201`, the third answers `422 insufficient_funds` with nothing written; `ACC-A` 0, `ACC-B` 200000, total 200000, `reconcile` prints `true`. Note that the total of this fixture is 200000, not 2000000.

Part B, the lost update by hand (S03-03 core). Restart in lab mode (the unsafe strategy exists only there) and make two overlapping requests that both read before either writes:

```bash
bash scripts/stop.sh
bash scripts/start.sh --lab
BASE=http://127.0.0.1:20301
reset_fixture
labpay d2-lost-0001 ACC-A ACC-B 50000 '"strategy":"UNSAFE_READ_MODIFY_WRITE","gapMs":1500' > .run/d2-1.txt &
labpay d2-lost-0002 ACC-A ACC-B 50000 '"strategy":"UNSAFE_READ_MODIFY_WRITE","gapMs":1500' > .run/d2-2.txt &
wait
cat .run/d2-1.txt .run/d2-2.txt
curl -sS "$BASE/accounts"; echo
curl -sS "$BASE/accounts/ACC-A/ledger"; echo
reconcile
```

PREDICTED (READ COMMITTED default, both requests read 1000000 inside the 1.5 s gap, then write absolute values): both answer `201`; `ACC-A` 950000 and `ACC-B` 1050000 although two payments of 50000 were accepted; the ledger shows two DEBIT lines for `ACC-A`, each with `balanceAfterMinor` 950000; `reconcile` prints `false` (expected 900000 for `ACC-A`). The TOTAL is still 2000000, because both absolute writes agree. That is the lesson: `INV-TOTAL` can hold while `INV-LEDGER` is broken, and 500.00 rupees have effectively been given away. Verify the exact tally on the Mac; if the answers differ, write down which statement ordering explains it. Then repeat with the default strategy (omit the strategy field, keep `gapMs` 1500) after another `reset_fixture`: PREDICTED both succeed, `ACC-A` 900000, `ACC-B` 1100000, `reconcile` prints `true`; the second request waits for the first one's row lock, so total wall time is about two gaps, not one (explain why).

Keep the `.run/d2-*.txt` files out of any shared place (they hold only fictional responses, but `.run/` is treated as sensitive by convention).

### Failure simulation (10 minutes)

Safe fault: exactly the unsafe run above is the fault. Diagnose it as if it were an incident: you are told only "ACC-A looks 500.00 too high". Which commands do you run, in which order? Expected path: `reconcile` (false), `GET /audit/reconciliation` (read the per-account entries, find `ACC-A` with `balanceMinor` different from `expectedMinor`), the ledger of `ACC-A` (two DEBIT lines with the same `balanceAfterMinor`), then search the code for the writer that sets an absolute balance. Write the root cause in one sentence and the fix in one sentence (Q1, Q2). Do not edit the balance by hand; the repair is a compensating transfer with its own lines.

After the exercise restore the default mode: `bash scripts/stop.sh` then `bash scripts/start.sh`, and `reset_fixture`.

### Communication and interview (10 minutes)

Answer aloud: Q11 (conditional UPDATE, `FOR UPDATE` or an optimistic version column), Q19 (write the guarded debit and read the result), Q24 (spot the bug in this transfer). Practise: "The decision and the write must be one atomic statement, otherwise the race is just moved from the application to the database."

### Expected learning

- You can reproduce the lost update on purpose and show why the total can look right while the ledger is wrong.
- You can write the guarded debit and say what zero rows mean (unknown account or not enough money) and why the second write must never run after it.
- You can compare the three correct strategies by lock scope and failure mode, without claiming one wins in general.
- You can explain the exact-funds boundary and why exactly two of thirty requests succeed.

### Homework (45 to 60 minutes, outside the session)

1. Write the optimistic version of the debit as SQL (`UPDATE ... SET version = version + 1 WHERE id = :id AND version = :seen`) and describe what a 0-row result means and what the retry must re-read.
2. Read the `pessimistic` method and say why the lock order (by id) matters even though each statement locks one row.
3. In [05-NOTES.md](05-NOTES.md), find the paragraph on READ COMMITTED re-evaluation and summarise it in four lines.
4. Predict what `PESSIMISTIC` and `OPTIMISTIC` do in the Part B experiment with the same gap. Run them only after writing the prediction.

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S03-03` (restarts the application in lab mode; the rounds include REPEATABLE READ and SERIALIZABLE where PostgreSQL aborts the second writer with 40001 and the service retries) and `bash scripts/run-scenario.sh S03-04` (30 concurrent requests, exactly 2 succeed).
- Run `bash scripts/run-scenario.sh S03-04` with `--strategy PESSIMISTIC` as the default (`bash scripts/start.sh --strategy PESSIMISTIC`) and compare the counters, not the times.

## Day 3

Theme: exactly-once effects and atomic failure, plus reading the ledger efficiently. Idempotency keys, the unique constraint, rollback of both legs, and the plan of the statement query. Scenarios S03-05 and S03-09.

### Concepts (20 minutes)

1. Read [adr/ADR-009-idempotency-key-with-unique-constraint.md](adr/ADR-009-idempotency-key-with-unique-constraint.md) and the idempotency sections of [04-CONCEPTS.md](04-CONCEPTS.md). Say what is promised: the same key and body moves money at most once and the replay returns the original result; the same key with another body is `422 idempotency_key_reused`.
2. Say why an `if (exists(key))` check is not enough and what the unique constraint adds under a race. Say what happens to the loser: its insert fails with 23505 (`unique_violation`); that failure poisons its transaction; so it re-reads the key in a NEW transaction and replays (read `replayAfterRace` and `lookupReplayFresh`).
3. Say why all legs live in one transaction (ADR-004, Day 1) and what `failAt` simulates: a crash between two writes.
4. For the plan lab: say what a sequential scan reads, why `ORDER BY id DESC LIMIT 20` with `WHERE account_id = ...` wants the index `(account_id, id DESC)`, and what `Buffers: shared hit` and `Rows Removed by Filter` tell you.

### Design (20 minutes)

Artefact: `notes/day3-idempotency-contract.md`.

1. Write the idempotency contract as a table: request (key, body) against stored state (no key, same key same body, same key different body, key from a concurrent in-flight request) with the status, the body and the effect. Include the missing-header case.
2. Draw the sequence diagram (text is fine) of two concurrent requests with the same key and an account holding exactly the amount: the winner debits, the loser's guarded debit finds no money. Which answer must the loser give (a replay, not 422), and why is the order "debit first, then check the key" a bug (17 section 8 item 25)?
3. Decide the retention rule for keys (they never expire here, 17 section 8 item 18) and write two sentences for finance on what a purge would risk.
4. Predict which plan PostgreSQL chooses for `SELECT * FROM plan_entries_idx WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20` and for the unindexed copy (100000 rows, 1000 accounts, so about 100 rows per account). Write your prediction before you look.

### Code (30 minutes)

Read (10 minutes): the idempotency path of `JdbcTransferEngine` (`replayAfterRace`, `replayOrRethrow`, `lookupReplayFresh`), the failure injection (`failIf`, `FailAt`), `ledger_entries_account` in the schema, `src/main/resources/db/lab/plan-lab.sql`.

Run (20 minutes). Part A, atomic failure (S03-05 core; lab mode; the application from Day 2 may still run in default mode, so restart):

```bash
# working directory: week-03
bash scripts/stop.sh
bash scripts/start.sh --lab
BASE=http://127.0.0.1:20301
reset_fixture
labpay d3-fail-0001 ACC-A ACC-B 50000 '"failAt":"AFTER_DEBIT"'
curl -sS "$BASE/accounts"; echo
curl -sS "$BASE/accounts/ACC-A/ledger"; echo
reconcile
```

PREDICTED: `500` with `injected_failure`; `ACC-A` 1000000 and `ACC-B` 1000000 (the debit was rolled back with the transaction); the ledger of `ACC-A` is empty; `reconcile` prints `true`. Now retry the same key without the failure:

```bash
pay d3-fail-0001 ACC-A ACC-B 50000
curl -sS "$BASE/accounts"; echo
```

PREDICTED: `201` (nothing was committed under that key, so it is a first success, not a replay), balances 950000 and 1050000. Repeat the experiment with `AFTER_CREDIT` and `AFTER_LEDGER` and a fresh key each time, and record, for each, the balances and the number of ledger lines (PREDICTED: unchanged and zero).

Idempotency details:

```bash
pay d3-key-0001 ACC-A ACC-B 50000
pay d3-key-0001 ACC-A ACC-B 60000
curl -sS -i -X POST "$BASE/transfers" -H "Content-Type: application/json" --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'; echo
```

PREDICTED: the first answers `201`; the second answers `422 idempotency_key_reused` and moves nothing; the third (no `Idempotency-Key` header) answers `400 invalid_request` (verify the exact message on the Mac).

Part B, the plan (S03-09 core; needs only the database and a seeded copy; the application is not involved):

```bash
bash scripts/seed-plan-lab.sh
bash scripts/db.sh plan
```

PREDICTED: the seed prints `plan_entries_noidx_rows=100000` and `plan_entries_idx_rows=100000`; the plan for the unindexed table shows a sequential scan with a sort (or a top-N sort) and `Rows Removed by Filter` close to 99900; the indexed table shows an index scan on `(account_id, id DESC)` (or an index-only variant) with no sort node and far fewer buffers. Every timing in the output is yours to record, not predictable (blank table below). Verify on the Mac: the planner may choose a bitmap scan for the indexed table; explain the output you actually see.

| Plan | Node type | Rows removed by filter | Buffers (shared hit + read) | Execution time (ms) |
|---|---|---|---|---|
| plan_entries_noidx | (fill in) | (fill in) | (fill in) | (fill in) |
| plan_entries_idx | (fill in) | (fill in) | (fill in) | (fill in) |

### Failure simulation (10 minutes)

Safe fault: a missing index. With the lab application running, ask for statements of the two copies and compare what you see in `db.sh activity` while a loop runs the unindexed request:

```bash
for i in 1 2 3 4 5; do curl -sS "$BASE/lab/statement?account=PL-0007&variant=unindexed&limit=20"; echo; done
curl -sS "$BASE/lab/statement?account=PL-0007&variant=indexed&limit=20"; echo
```

PREDICTED: each answer is a small JSON object with `variant`, `account`, `rows` 20 and `serverNanos`; the numbers differ per run and are yours to record; `404 plan_lab_not_seeded` if you skipped the seed. Write down what a Seq Scan on a ten-million-row ledger would mean for a pool of 10 connections (every statement holds a connection for longer, so fewer fit per second; Little's law again).

### Communication and interview (10 minutes)

Answer aloud: Q9 (design the idempotency of POST /transfers), Q21 (an idempotent insert that survives concurrent duplicates), Q6 (a customer was charged twice although there are keys). Practise: "The unique constraint is the arbiter; the application only re-reads the result of the winner in a fresh transaction."

### Expected learning

- You can state the idempotency contract, including the replay status and the mismatch case.
- You can explain the race between two requests with the same key and why the loser must re-read in a new transaction.
- You can show that an injected failure at any point leaves no trace because the legs share one transaction.
- You can read an `EXPLAIN (ANALYZE, BUFFERS)` plan well enough to name the scan type and say whether an index would help.

### Homework (45 to 60 minutes, outside the session)

1. Write the SQL that finds duplicate-looking transfers (same accounts and amount within ten seconds, different keys) and say what support does with the result (see [15-LEADERSHIP.md](15-LEADERSHIP.md) section on support).
2. Explain why a rejection (`insufficient_funds`) is NOT stored under the key and what a client retry sees (17 section 8 item 18 family).
3. Create the same index choice for a `(account_id, created_at)` statement query and write why `id DESC` is a better order key here.
4. Read [adr/ADR-016-schema-sql-initialisation-vs-flyway.md](adr/ADR-016-schema-sql-initialisation-vs-flyway.md) and write what adding the index on an existing large table would require in production.

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S03-05` (needs `start.sh --lab`) and `bash scripts/run-scenario.sh S03-09` (lab mode, plus the seeded tables).
- Run six concurrent identical requests with one key using background `curl` jobs and the lab flag off; confirm one 201 and five 200 replays by reading the status lines, then check that `ACC-A` fell by exactly one transfer and that `GET /accounts/ACC-A/ledger` has one DEBIT line.

## Day 4

Theme: waiting is the normal cost of consistency. Deadlock by lock order, bounded retry with jitter, lock waits, timeouts and the connection pool. Scenarios S03-06 and S03-10.

### Concepts (20 minutes)

1. Read [adr/ADR-008-deadlock-avoidance-and-bounded-retry.md](adr/ADR-008-deadlock-avoidance-and-bounded-retry.md), [adr/ADR-007-isolation-level-and-retry.md](adr/ADR-007-isolation-level-and-retry.md) and the deadlock and retry sections of [04-CONCEPTS.md](04-CONCEPTS.md).
2. Say the deadlock cycle: A to B locks A then B; B to A locks B then A; each holds one row and waits for the other. PostgreSQL detects it after `deadlock_timeout` (500 ms in this Compose file, default 1 s) and aborts one with SQLSTATE 40P01. Say why ordering the two ids removes the cycle.
3. Say the retry rules: only `RetryableTransferException` is retried (kinds SERIALIZATION, DEADLOCK, VERSION_CONFLICT, LOCK_TIMEOUT, MONGO_TRANSIENT), at most 5 attempts, full-jitter backoff with a ceiling that grows from 10 ms to 200 ms, and a final answer of `503 try_again` with `Retry-After: 1`. Say why a business error (422) is never retried and why every attempt is a whole new transaction.
4. Say the timeouts: `lock_timeout` 3 s and `statement_timeout` 5 s (connection init SQL), transaction timeout 5 s, Hikari connection timeout 1000 ms. Say which answer each produces: 503 `try_again` (retries exhausted), 503 `db_busy` (no connection in 1 s, or a lock failure that escaped), 504 `deadline_exceeded`.
5. Say Little's law for the pool: at most N / W transactions per second. With N = 10 and W = 5 ms (ASSUMED) the ceiling is 2000 per second; with W = 2 s and N = 3 it is 1.5 per second.

### Design (20 minutes)

Artefact: `notes/day4-wait-budget.md`.

1. Draw the timeline of two opposite transfers with lock order REQUEST and a 200 ms gap: t=0 both lock their first row; t=200 ms both request the second; t=700 ms (200 ms plus the 500 ms detection) one is aborted; the survivor commits; the victim retries after a jittered delay of up to 10 ms. Compute the worst-case added latency of a victim that is aborted on all five attempts: there are only four sleeps (after attempts 1 to 4, none after the last), and the backoff ceilings double from 10 ms (10, 20, 40, 80), so the jitter delays sum to at most 150 ms; add five detection waits of 500 ms each: at most about 2.65 s before the final `503 try_again`, which is below the 5 s transaction timeout of a single attempt and below the client timeout of `TransferClient` (ILLUSTRATIVE; read `RetryPolicy.backoffCeilingMs` and the configured base and maximum, and correct the arithmetic if the code differs).
2. Compute the worst case of a lock wait: 3 s `lock_timeout` per statement, so a transfer holding two row waits can exceed the 5 s transaction timeout; which timeout fires first (the 5 s transaction timeout, answered as 504)?
3. Write the on-call decision tree for "503 appears": which counter (`deadlocks`, `retries`, `exhausted`, `lockTimeouts`) separates a lock-order bug from a hot account from a slow transaction; see [08-RUNBOOK.md](08-RUNBOOK.md) and [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

### Code (30 minutes)

Read (10 minutes): `service/RetryPolicy.java` (`backoffCeilingMs`, `jitterMs`), the retry loop in `service/TransferService.java`, `SqlStates` (cause-chain classification of 40001, 40P01, 55P03, 57014), `debitFirst` and `lockOrder` in `JdbcTransferEngine`.

Run (20 minutes). Part A, deadlock and ordered locks (S03-06 core; lab mode):

```bash
# working directory: week-03
bash scripts/stop.sh
bash scripts/start.sh --lab
BASE=http://127.0.0.1:20301
reset_fixture
stats_zero
labpay d4-dead-0001 ACC-A ACC-B 50000 '"lockOrder":"REQUEST","gapMs":200' > .run/d4-1.txt &
labpay d4-dead-0002 ACC-B ACC-A 50000 '"lockOrder":"REQUEST","gapMs":200' > .run/d4-2.txt &
wait
cat .run/d4-1.txt .run/d4-2.txt
admin_stats
total
```

PREDICTED: both finally answer `201`; one of them reports `attempts` 2 (the deadlock victim after the retry) and the transfer took roughly 0.7 s or more because of the 500 ms detection; `admin_stats` shows `deadlocks` of at least 1 and `retries` of at least 1; the total is 2000000. Whether the two requests really collide depends on timing (both must reach their second row inside the gap); if `deadlocks` is 0, repeat; do not treat a miss as a bug (17 section 8 items 24 and 54 note the timing dependence).

Now the same pair with the default lock order:

```bash
reset_fixture
stats_zero
labpay d4-ord-0001 ACC-A ACC-B 50000 '"lockOrder":"ID","gapMs":200' > .run/d4-3.txt &
labpay d4-ord-0002 ACC-B ACC-A 50000 '"lockOrder":"ID","gapMs":200' > .run/d4-4.txt &
wait
cat .run/d4-3.txt .run/d4-4.txt
admin_stats
```

PREDICTED: both answer `201` with `attempts` 1, `deadlocks` 0 and `retries` 0; the second request waited for the first one's row lock for about the gap (200 ms) and then ran. Note that waiting is not an error.

Part B, a lock wait and the connection pool (S03-10 core): one slow transfer holds the `ACC-A` row; a second transfer waits behind it.

```bash
reset_fixture
labpay d4-slow-0001 ACC-A ACC-B 50000 '"gapMs":2000' > .run/d4-5.txt &
sleep 1
curl -sS -o /dev/null -w "second transfer: HTTP %{http_code} in %{time_total}s\n" -X POST "$BASE/transfers" \
  -H "Idempotency-Key: d4-slow-0002" -H "Content-Type: application/json" \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}' &
sleep 0.5
bash scripts/db.sh locks
wait
cat .run/d4-5.txt
```

PREDICTED: `db.sh locks` prints `waiting_sessions=1` (or more) and `blocking_pids=` with one pid while the slow transfer holds its locks; the second transfer answers `201` after roughly the remaining part of the 2 s gap (about 1 s here), its time printed by curl; no money is lost (`reconcile` prints `true`). The fixed `sleep` calls are acceptable here because this is a human exercise; the scripted scenario polls instead (explain why scripts must not rely on fixed sleeps, 17 section 8 items 24 and 54).

Pool arithmetic on paper (no command): for a pool of 3 and the 2 s gap, how many slow transfers can run at the same time (3), and what does the fourth request see after 1 s (`503 db_busy`, with `Retry-After: 1`)? The scripted squeeze (`--pool 3`) is optional.

### Failure simulation (10 minutes)

Safe fault: the deadlock of Part A, and the retry. Diagnose it from the logs and counters only, as if you did not know the cause: `admin_stats` (`deadlocks` above 0), the database log (`docker logs pocketbank-w03-db`, search for `deadlock detected`, verify on the Mac), the lock order that the request carried. Write the incident note in the format of [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md): symptom, detection, cause, fix (a global lock order, not more retries), prevention (a test and an alarm on `deadlocks` with lock order ID). Then restore the default mode: `bash scripts/stop.sh`, `bash scripts/start.sh`.

### Communication and interview (10 minutes)

Answer aloud: Q3 (503 try_again and rising deadlocks), Q7 (opposite transfers hang half a second), Q10 (design the retry policy), Q20 (two-account transfer without deadlock), Q4 (latency climbing, CPU low, `db_busy`). Practise: "Retries absorb rare conflicts; they do not repair a design that creates them."

### Expected learning

- You can explain the deadlock cycle, the detection delay and why ordering removes the cycle instead of detecting it.
- You can state the retry policy and its worst-case bound, and name what is never retried.
- You can tell `try_again`, `db_busy` and `deadline_exceeded` apart and name the first command for each.
- You can use Little's law to size a pool and explain why a bigger pool can lengthen a lock queue.

### Homework (45 to 60 minutes, outside the session)

1. Compute the pool ceiling N / W for W = 2 ms, 5 ms, 20 ms and N = 5, 10, 20 and fill the table in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) by hand (ILLUSTRATIVE; label every cell).
2. Write the minimal test that proves the ordered lock does not deadlock, using barriers instead of sleeps (compare with `DeadlockAndRetryTest`), and say what it cannot prove.
3. Read `RetryExhaustionTest` and list the three behaviours it pins down (the `exhausted` counter, the 503 body and `Retry-After`, that no money moves).
4. Explain why `Retry-After: 1` for every client is itself a risk (a synchronised herd) and what the client must do (jitter, budget).

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S03-06` (two restarts; the second run uses `--max-attempts 1` to show the victim's 503) and `bash scripts/run-scenario.sh S03-10` (restarts with `--lab --pool 3`).
- Start with `bash scripts/start.sh --lab --max-attempts 1` and repeat Part A; PREDICTED: the victim answers `503 try_again` and the counters show `exhausted` 1 with the money unmoved. Restore the default afterwards.

## Day 5

Theme: isolation levels and contention. Non-repeatable read, write skew, SERIALIZABLE and its retry; locking strategies under low and high contention; the hot account. Scenarios S03-08 and S03-07.

### Concepts (20 minutes)

1. Read [adr/ADR-007-isolation-level-and-retry.md](adr/ADR-007-isolation-level-and-retry.md) again and the isolation sections of [04-CONCEPTS.md](04-CONCEPTS.md). In PostgreSQL READ UNCOMMITTED behaves as READ COMMITTED; REPEATABLE READ is snapshot isolation; SERIALIZABLE adds conflict tracking and aborts with 40001 (check the documentation page on transaction isolation; verify on the Mac).
2. Say the two anomalies: a non-repeatable read (same query twice in one transaction, two answers, at READ COMMITTED) and write skew (two transactions each check a rule across two rows, each update a different row, the rule breaks at REPEATABLE READ). Say why a single-row guard never needs more than READ COMMITTED.
3. Read [adr/ADR-006-optimistic-versus-pessimistic-locking.md](adr/ADR-006-optimistic-versus-pessimistic-locking.md) once more and say, for a hot row with k concurrent writers, why optimistic conflicts cost about k(k+1)/2 attempts in total while a lock queue costs k waits (ILLUSTRATIVE).
4. Say the hot-account ceiling: if a transfer holds the row for h seconds the account sustains at most 1 / h per second regardless of servers. With ASSUMED h = 3 ms the ceiling is about 333 per second; offered 1000 per second, two thirds cannot be served (Q16, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md)).

### Design (20 minutes)

Artefact: `notes/day5-isolation-matrix.md`.

1. Fill a matrix: rows READ COMMITTED, REPEATABLE READ, SERIALIZABLE; columns non-repeatable read, write skew, abort kind (40001), what the application must add (a bounded retry), what it costs. Mark each cell PREDICTED from the documentation before running the probe.
2. Design a rule that needs SERIALIZABLE in a bank: "the sum of two joint accounts must stay at or above zero" (the `lab_joint` table). Write the two transactions that break it at REPEATABLE READ with starting balances 100 and 100 and withdrawals of 150 each.
3. List four mitigations for a hot merchant account and their price: shorter transaction, split balance into buckets, ledger-only append with asynchronous projection, a queue with an asynchronous answer ([22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) section on hot-account mitigations).
4. Write the experiment that would compare strategies: same seed, same workload, counters (`versionConflicts`, `retries`, `exhausted`), and why wall time on one laptop proves nothing.

### Code (30 minutes)

Read (10 minutes): `lab/IsolationProbe.java` (barriers, not sleeps, order the two transactions), the `optimistic` method of `JdbcTransferEngine` and the retry loop for `VERSION_CONFLICT`.

Run (20 minutes). Part A, the four isolation probes (S03-08 core). The probe needs lab mode and a pool of at least 3 (the default pool is 10):

```bash
# working directory: week-03
bash scripts/stop.sh
bash scripts/start.sh --lab
BASE=http://127.0.0.1:20301
reset_fixture
curl -sS "$BASE/lab/isolation-probe?scenario=non-repeatable-read&isolation=READ_COMMITTED"; echo
curl -sS "$BASE/lab/isolation-probe?scenario=non-repeatable-read&isolation=REPEATABLE_READ"; echo
curl -sS "$BASE/lab/isolation-probe?scenario=write-skew&isolation=REPEATABLE_READ"; echo
curl -sS "$BASE/lab/isolation-probe?scenario=write-skew&isolation=SERIALIZABLE"; echo
```

PREDICTED: `anomalyObserved` is true for non-repeatable-read at READ COMMITTED, false at REPEATABLE_READ; true for write-skew at REPEATABLE_READ (the final sum is below zero and the second transaction committed); false at SERIALIZABLE with the second transaction aborted with `aborted_40001`. The probe's exact JSON field names are in `IsolationProbe.Result`; verify on the Mac. If READ COMMITTED shows no anomaly, the requested isolation did not reach PostgreSQL (check C-05).

Note for the record: the non-repeatable-read probe moves 1 minor unit between accounts of the fixture and records it with a real transfer and ledger lines (17 section 8 item 63), so each run adds one small transfer to the books. The total stays 2000000 and `reconcile` should still print `true`; read `IsolationProbe` to see which accounts it uses and write the answer in your notebook. Call `reset_fixture` afterwards if you want exact round numbers again.

Part B, strategies under contention (S03-07 core). Ten accounts, 100 transfers each profile, small enough for the session:

```bash
reset_fixture 1000000 10
stats_zero
bash -c '. scripts/lib.sh; run_client --base "$(url_of)" --transfers 100 --concurrency 10 --mode random-pairs --accounts 10 --amount 1000 --expected-total 10000000 --lab-json "\"strategy\":\"OPTIMISTIC\""'
admin_stats
reset_fixture 1000000 10
stats_zero
bash -c '. scripts/lib.sh; run_client --base "$(url_of)" --transfers 100 --concurrency 10 --mode hot-account --accounts 10 --amount 1000 --expected-total 10000000 --lab-json "\"strategy\":\"OPTIMISTIC\""'
admin_stats
reconcile
```

PREDICTED: both runs end with `total_ok=true` and `reconcile` prints `true`; `versionConflicts` is small (possibly 0) with random pairs and clearly larger with the hot account; `exhausted` may be above 0 under the hot profile (a 503 `try_again`, money not moved). These are PREDICTED shapes, not numbers; record yours in the blank table.

| Strategy and profile | committed | versionConflicts | retries | exhausted | total_ok | reconcile |
|---|---|---|---|---|---|---|
| OPTIMISTIC, random-pairs | (fill in) | (fill in) | (fill in) | (fill in) | (fill in) | (fill in) |
| OPTIMISTIC, hot-account | (fill in) | (fill in) | (fill in) | (fill in) | (fill in) | (fill in) |
| CONDITIONAL_UPDATE, hot-account | (fill in) | (fill in) | (fill in) | (fill in) | (fill in) | (fill in) |

### Failure simulation (10 minutes)

Safe fault: the hot-account run with OPTIMISTIC is the fault. Diagnose it as an on-call engineer who sees `try_again` spikes: `admin_stats` (which counter rises, `versionConflicts`), `bash scripts/db.sh activity` during a repeat run (few waiting sessions, because optimistic locking does not wait; the cost is repeated work, not queueing). Repeat the hot profile with the default strategy and compare the counters: PREDICTED `versionConflicts` 0 and `exhausted` 0, but a longer queue on one row. Write the remedy for each (Q16): shorter holds, split balance, asynchronous projection; and explain why raising `--max-attempts` would only make the storm longer. Restore: `bash scripts/stop.sh`, `bash scripts/start.sh`.

### Communication and interview (10 minutes)

Answer aloud: Q12 (which isolation level), Q16 (one merchant account receives every transfer), Q26 (make every transaction SERIALIZABLE), Q30 (no 503 on salary day), Q17 (pool sizing). Practise: "SERIALIZABLE is correct and sometimes the right tool, but it turns waits into aborts, so it needs a bounded retry and a rule that actually spans rows."

### Expected learning

- You can name an anomaly for each isolation level in PostgreSQL and the SQLSTATE that SERIALIZABLE raises.
- You can explain why a single-row guarded update does not need SERIALIZABLE and when a rule does.
- You can describe the shape (not the numbers) of optimistic locking on a hot row and four ways to relieve a hot account.
- You can say why a bigger pool or more application servers do not raise a single account's ceiling.

### Homework (45 to 60 minutes, outside the session)

1. Rework the ceiling arithmetic for h = 1.5 ms, 3 ms and 7 ms and offered rates of 200, 1000 and 5000 per second; label every number ILLUSTRATIVE (Q16, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)).
2. Write one paragraph for a product owner explaining why some payments to a popular merchant may be queued rather than answered at once.
3. Read `UnsafeAndIsolationTest` and `DeadlockAndRetryTest` and list the barrier technique they use in place of sleeps.
4. Write the SQL of the write-skew rule with `FOR UPDATE` on both rows as an alternative to SERIALIZABLE and say what it costs in lock scope.

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S03-08` and `bash scripts/run-scenario.sh S03-07` (lab mode, six runs; assertions are invariants only).
- Start with `bash scripts/start.sh --lab --isolation SERIALIZABLE` and rerun Part B with the default strategy; PREDICTED: a rise in `serializationFailures` with correct totals, the price of the stronger level for a rule that did not need it.

## Day 6

Theme: choosing and defending. JDBC versus JPA, the document-database comparison (UNVERIFIED), and the decision defence. Scenarios S03-11 and S03-12.

### Concepts (20 minutes)

1. Read [adr/ADR-010-jdbc-primary-jpa-comparison-variant.md](adr/ADR-010-jdbc-primary-jpa-comparison-variant.md), [adr/ADR-011-mongodb-replica-set-transfer-variant.md](adr/ADR-011-mongodb-replica-set-transfer-variant.md) and [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) (read the headings, then the comparisons of JDBC with JPA and PostgreSQL with a document database).
2. Say what an ORM adds (entity mapping, dirty checking, a persistence context, version fields) and what it hides (when SQL runs, the flush order, the balance read-modify-write that a loaded entity invites). Say why this project writes the hot statements as SQL and still runs the same contract on JPA.
3. Say the document-database comparison without claiming a lack: multi-document transactions work on a replica set (UNVERIFIED here, never run); the comparison is about transaction scope (client session, snapshot read concern, majority write concern), retry behaviour (a `WriteConflict` is a transient error that the application retries, labelled `mongoTransient`) and modelling cost (a ledger of documents, the unique indexes that stand in for constraints, no foreign keys, a `counters` collection that becomes a hot spot, 17 section 8 item 51).
4. Say the partial-failure demo: with `transactional=false` the debit and the credit are independent writes, so a crash between them leaves money missing and only reconciliation notices. That is the argument for one transaction, not an argument about any product.

### Design (20 minutes)

Artefact: `notes/day6-defence-sheet.md`.

1. Pick three decisions from [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) (suggestion: ADR-005, ADR-009, ADR-011) and write, for each: the context in one sentence, the options, the decision, the cost accepted, the evidence (labelled), and the reversal trigger as a measurable threshold.
2. Take the competing proposals of that document (serializable-everywhere, event-sourced ledger, balance-only table, NoSQL-first, Redis counters, per-account actors, saga) and write one question you would ask each proposer before answering.
3. Choose five rows of the known-gaps table (all 83 items of 17 section 8 are listed there) and prepare what you say about each: what it is, whether it is fixed or open, what you would do first.
4. Write the sentence you say when asked "did you run it?": "No. The code, tests and scripts were generated and statically reviewed; none was compiled or executed. The checks C-01 to C-20 in [17-VERIFICATION.md](17-VERIFICATION.md) decide it."

### Code (30 minutes)

Read (15 minutes): side by side, the three engines for the same operation: `JdbcTransferEngine.conditionalUpdate`, `JpaTransferEngine` (a plain `EntityManager`, not Spring Data; where it uses native SQL and where it uses entities), and `MongoTransferEngine` (the transaction body, the unique indexes, the `counters` write). Note for each: the statements per transfer, where the funds check happens, how the idempotency race is resolved, how a retryable failure is classified.

Run (15 minutes). Part A, the same contract on both PostgreSQL adapters (S03-11 core):

```bash
# working directory: week-03
bash scripts/stop.sh
bash scripts/start.sh --lab --persistence jdbc
BASE=http://127.0.0.1:20301
curl -sS "$BASE/lab/persistence"; echo
reset_fixture
pay d6-jdbc-0001 ACC-A ACC-B 50000
pay d6-jdbc-0001 ACC-A ACC-B 50000
labpay d6-jdbc-0002 ACC-A ACC-B 50000 '"failAt":"AFTER_LEDGER"'
reconcile
bash scripts/stop.sh
bash scripts/start.sh --lab --persistence jpa
curl -sS "$BASE/lab/persistence"; echo
reset_fixture
pay d6-jpa-0001 ACC-A ACC-B 50000
pay d6-jpa-0001 ACC-A ACC-B 50000
labpay d6-jpa-0002 ACC-A ACC-B 50000 '"failAt":"AFTER_LEDGER"'
reconcile
```

PREDICTED, on each adapter: `/lab/persistence` lists the supported strategies and `supportsNonTransactional` false; the first transfer answers `201`, its repetition `200` with `replayed` true, the injected failure `500 injected_failure` with the balances unchanged, and `reconcile` prints `true`. `UNSAFE_READ_MODIFY_WRITE` is refused by the JPA adapter with `400 unsupported_option` (read the engine and verify on the Mac). A difference between the adapters in any of these answers is a defect to report, not a feature.

Part B, MongoDB (UNVERIFIED, read only). Do not start the Mongo container inside the session. Read `scenarios/S03-12.sh` and write down, before looking at its predictions, what you expect: transactional failure leaves both balances at 1000000; non-transactional failure leaves `ACC-A` at 950000, the total at 1950000 and the ledger empty, so reconciliation reports `false`. The scenario header says this part is deterministic by construction; it is still UNVERIFIED until the Mongo engine runs.

After the exercise: `bash scripts/stop.sh` and `bash scripts/start.sh` to restore the default mode.

### Failure simulation (10 minutes)

Safe fault, paper only: walk the non-transactional Mongo failure and the injected `AFTER_LEDGER` failure side by side. For each write the engine makes, mark whether it is inside a transaction and what remains visible if the process stops there. Then write the diagnosis path of the partial failure: reconciliation reports `ok:false`, the per-account entry shows `ACC-A` expected 1000000 minus the debit against a ledger with no lines, `INV-TOTAL` shows 1950000. State which of these a PostgreSQL deployment would have prevented by construction (everything, because one transaction rolls all of it back) and which it would not (a bug that updates a balance outside any ledger entry, 17 section 8 item 12).

### Communication and interview (10 minutes)

Answer aloud: Q15 (JDBC or JPA for the money path), Q18 (PostgreSQL versus the MongoDB variant, UNVERIFIED), Q27 (use a document database from the start), D1 (why does a bank-transfer lab contain a MongoDB adapter), D2 (why is a flawed strategy in the repository), D3 (the ledger is "immutable" but TRUNCATE works). Practise a five-minute defence of one ADR with the structure of [15-LEADERSHIP.md](15-LEADERSHIP.md) section on ADR defence.

### Expected learning

- You can compare the JDBC and JPA engines by statements, locking and failure behaviour, and say what the shared contract tests prove.
- You can describe the document-database transaction model accurately, without claiming it lacks transactions, and say what is unverified.
- You can defend one ADR in five minutes with its cost, its evidence and its reversal trigger.
- You can state the honest gaps (the 83 items) and separate fixed from open.

### Homework (45 to 60 minutes, outside the session)

1. Write a one-page defence of the decision you find hardest and have another person try to break it with the stakeholder bank of [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md).
2. Read [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) and compute the connection budget for twelve application instances with a pool of 10 against a database allowing 100 connections (ILLUSTRATIVE: 120 against 100); say what you change (smaller pools, a pooler).
3. Read [12-SECURITY.md](12-SECURITY.md) and list the controls that exist, the controls that do not, and which open items (17, 20, 21, 62) you would fix first.
4. Write the three questions you would ask before moving this design to a cloud database.

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S03-11` (two restarts in lab mode; a counters-side-by-side report with invariants asserted).
- `bash scripts/db-up.sh --mongo` then `bash scripts/run-scenario.sh S03-12` (UNVERIFIED; a SKIPPED result with no PASS lines is the correct outcome when the Mongo container is not running). Record the result as UNVERIFIED either way, including every Mongo number.
- `bash scripts/test.sh --mongo` runs the opt-in Mongo contract test (UNVERIFIED; 247 executions instead of 203 when it runs).

## Revision day (optional)

A full review session without new material. Allow 2 to 3 hours; none of it is part of the six 90-minute sessions.

1. Re-run the safety properties end to end with the scripts (each restarts the application as needed):

```bash
# working directory: week-03
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh all
```

PREDICTED: a table of PASS, FAIL and SKIPPED; S03-12 is SKIPPED unless the Mongo container runs, and SKIPPED is not PASS. A FAIL is information, not a mistake of yours: read the result file under `.run/results/` and the scenario header's diagnostic hypotheses. `all` can take 30 to 60 minutes on a first run (ESTIMATE).

2. Run the whole test suite once: `bash scripts/test.sh` (203 executions predicted without MongoDB; 247 with `--mongo`; the Mongo class is SKIPPED, never counted as passed, when the variable is not set).
3. Re-answer all of Q1 to Q30 and D1 to D5 of [13-QUESTIONS.md](13-QUESTIONS.md) aloud with a timer: 2 minutes for debugging, 3 for design, 5 for coding on paper, 2 for scenario questions.
4. Walk the review exercises of [15-LEADERSHIP.md](15-LEADERSHIP.md) and find, without reading the answers, the defect in each fragment.
5. Pick six items from [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) section on honest gaps and explain them to someone who has not seen the project.
6. Fill the blank measurement tables in [11-PERFORMANCE.md](11-PERFORMANCE.md) with your own numbers, or write "not run".
7. Cleanup (DESTRUCTIVE, optional, only when you are finished): `bash scripts/stop.sh`, then `bash scripts/reset.sh --yes` removes the containers, the data volume and `.run/` (the generated secrets go with it).

## Mastery rubric

Score yourself honestly after each day and again after the revision day: 0 (cannot), 1 (with notes), 2 (without notes and with an example), 3 (can teach it and name the failure mode and the cost). A day is mastered only when every row is 2 or more and the evidence column is something you produced, not something you read. Evidence is your own notes or your own observed command output, never the predictions in this file.

| Skill | Day | Evidence you must hold | 0-3 |
|---|---|---|---|
| State ACID with a PocketBank example each and the single-container limits | 1 | Your day-1 trace and spoken answer to Q13 | |
| Write the seven statements of a transfer and mark the locks | 1 | `day1-transfer-trace.md` compared with `JdbcTransferEngine` | |
| Explain money as `long` minor units and the six invariants | 1 | The invariants sheet and the Q1 answer | |
| Reproduce the lost update and show total versus ledger | 2 | Your own `reconcile` output (or "not run") | |
| Write a guarded debit and interpret zero rows | 2 | Q19 on paper | |
| Compare the three correct strategies by lock scope | 2 | `day2-strategy-table.md` | |
| State the idempotency contract and the race resolution | 3 | `day3-idempotency-contract.md` and Q9 aloud | |
| Show that an injected failure leaves no trace | 3 | Your balances and ledger after each `failAt` | |
| Read an EXPLAIN plan and name the scan | 3 | Your filled plan table | |
| Explain deadlock, detection delay and ordered locks | 4 | The timeline in `day4-wait-budget.md` and Q7 aloud | |
| State the retry policy and its worst-case bound | 4 | The arithmetic with your corrections | |
| Tell `try_again`, `db_busy` and `deadline_exceeded` apart | 4 | The decision tree and Q3, Q4 aloud | |
| Use Little's law for pool and hot-account ceilings | 4 and 5 | Your homework tables, every cell labelled ILLUSTRATIVE | |
| Name an anomaly per isolation level and the 40001 case | 5 | `day5-isolation-matrix.md` and your own probe output | |
| Describe optimistic behaviour on a hot row and four mitigations | 5 | Your strategy table (blank cells are honest) and Q16 aloud | |
| Compare JDBC, JPA and the MongoDB variant without overclaiming | 6 | `day6-defence-sheet.md` and Q15, Q18 aloud | |
| Defend one ADR in five minutes with a reversal trigger | 6 | A timed spoken defence | |
| State the honest gaps and fixed versus open | 6 | Six rows of the gaps table explained | |
| Run an incident-style diagnosis from counters and `db.sh` | 2 to 5 | Your notes from the failure simulations | |

Total possible: 19 skills times 3 = 57. Under 30 means repeat the days that scored low before moving on; 30 to 44 means revisit the weak rows; 45 or more means ready for the mock interview. These thresholds are ESTIMATES of a study plan, not a certification, and generating this document counts for none of it.
