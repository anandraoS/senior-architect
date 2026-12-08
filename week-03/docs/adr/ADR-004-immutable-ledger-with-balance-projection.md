# ADR-004: An immutable ledger as the source of truth with the account balance as a projection

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. That the append-only trigger rejects UPDATE and DELETE on PostgreSQL 16 is UNVERIFIED (check C-11). Known limits: 17 section 8 items 11 and 12 (OPEN).
- Date: 2026-12-07 (generation date).
- Related: [ADR-003](ADR-003-money-as-integer-minor-units.md), [ADR-005](ADR-005-conditional-update-and-ordered-locks-by-default.md), [ADR-009](ADR-009-idempotency-key-with-unique-constraint.md), [ADR-012](ADR-012-reconciliation-as-a-first-class-audit.md), [ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md).

## Context

### Business context

An auditor must be able to explain every balance from a history that nobody can rewrite, and a customer reading `GET /accounts/{id}` must see a current balance without summing the history. Both needs pull in different directions: history wants append-only rows, speed wants one mutable number per account.

### Functional requirements

- Each transfer writes one `transfers` row and exactly two `ledger_entries` rows in the same transaction: a DEBIT for the source and a CREDIT for the target, each of the transfer's amount, each carrying `balance_after_minor`.
- `accounts.balance_minor` is updated in the same transaction (relative update, never an absolute value except in the flawed lab baseline).
- Named invariants: INV-LEDGER (per account `opening + sum(CREDIT) - sum(DEBIT) = balance`), INV-PAIRED (one DEBIT and one CREDIT of the transfer's amount per transfer), INV-IMMUTABLE (the application role cannot update or delete ledger rows), INV-NONNEG, INV-TOTAL.
- `GET /accounts/{id}/ledger` newest first, `limit` 1..200.

### Non-functional requirements

- The balance read must not scan history.
- The history must be tamper-evident enough for a lab: an `UPDATE` or `DELETE` by the application role fails loudly.
- Drift between history and balance must be detectable, even if not preventable by a constraint.

### Constraints

- One PostgreSQL schema, `schema.sql` executed at every start, idempotent ([ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md)).
- The fixture reset must be able to clear the ledger between tests and scenarios.
- No external banking system and no event store (specification).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Immutable ledger plus a balance column maintained in the same transaction, reconciled by a read (chosen) | Yes | Fast balance reads, full history, the reconciliation proves they agree. Costs a hot row per account (the balance row serialises its writers) and relies on code discipline to write both. |
| B. Balance only (mutable), no history | Yes | Simplest and fastest; nothing to audit, a lost update is invisible. Unacceptable for a bank. |
| C. Ledger only; balance computed as `opening + SUM(...)` on read | Yes | A single source of truth, no drift possible, no hot balance row on write (append-only inserts do not contend on one row). Reads cost O(history) per account unless a snapshot is kept, and the overdraft guard needs a lock or a serializable read of the sum. |
| D. Event sourcing with snapshots | Yes | C plus replayable domain events and periodic snapshots; heavy for a lab and Week 03 is about row contention, not about event models (D-15 in the decision matrix). |
| E. Double-entry with a chart of accounts and journal | Yes | The accounting-correct form of A or C; more tables and rules than the lesson needs. Noted as an evolution. |

Selection criteria, in order: (1) the invariant `balance = opening + credits - debits` is checkable, (2) balance reads are cheap, (3) writes show the contention lesson (a row lock per account), (4) history cannot be silently edited by the application role.

## Decision

Option A. The schema ([schema.sql](../../src/main/resources/db/schema.sql)) has `accounts` (the projection: `balance_minor`, `opening_minor`, `version`), `transfers` (one row per executed key), and `ledger_entries` (`bigserial` id, `UNIQUE (transfer_id, direction)`, `balance_after_minor`, index `ledger_entries_account (account_id, id DESC)` for the statement query). Immutability is a guard, not a control: the function `pb_ledger_immutable()` raises `P0001` ("... is append-only") and two `BEFORE UPDATE OR DELETE ... FOR EACH ROW` triggers (`ledger_entries_append_only`, `transfers_append_only`) call it. All strategies write the balance and the two ledger lines in one transaction ([JdbcTransferEngine](../../src/main/java/com/senior/pocketbank/engine/jdbc/JdbcTransferEngine.java) `attempt`: strategy, `INSERT_TRANSFER`, DEBIT line, CREDIT line, `failAt` hook). The reconciliation ([ADR-012](ADR-012-reconciliation-as-a-first-class-audit.md)) is the detector for projection drift.

## Rejected alternatives and reasons

- B: no evidence trail, no audit.
- C: the better answer for write contention (see Consequences) and the stated mitigation for a hot account, but it moves the cost to every balance read and makes the funds guard harder. Kept as design text, not built.
- D and E: scope; they are evolution paths ([../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)).

## Consequences

### Positive

- A balance is one primary-key read; the ledger query is one index range scan.
- Every committed transfer leaves two rows with `balance_after_minor`, so a replayed request (ADR-009) returns the original balances without recomputing them.
- `UNIQUE (transfer_id, direction)` and `CHECK (from_account <> to_account)` make a malformed pair impossible to insert, and `CHECK (balance_minor >= 0)` is a last-line backstop for the funds guard.

### Negative

- The immutability guard has honest limits (17 section 8 item 11, OPEN): `TRUNCATE` is not blocked by a row trigger (the fixture reset uses it: [JdbcFixtureEngine](../../src/main/java/com/senior/pocketbank/engine/jdbc/JdbcFixtureEngine.java)), and the superuser or the schema owner (here `pocketbank_app` owns the schemas) can `ALTER TABLE ... DISABLE TRIGGER`, drop the trigger or replace the function. The test `truncateIsNotBlockedByTheTriggerAndWorksInsideARolledBackTransaction` demonstrates it inside a rolled-back transaction. `accounts` is mutable by design, and the application role can update `opening_minor` and `balance_minor`; [ReconciliationTest](../../src/test/java/com/senior/pocketbank/ReconciliationTest.java) tampers with `balance_minor` on purpose to prove the auditor notices.
- The projection can drift (17 section 8 item 12, OPEN): a new code path that updates a balance without writing the ledger pair, a manual SQL fix, the flawed `UNSAFE_READ_MODIFY_WRITE` strategy (absolute writes lose updates), or the MongoDB non-transactional mode break INV-LEDGER. No constraint stops it; only the reconciliation notices, after the fact.
- The balance row is the hot spot: every transfer into or out of one account takes that row's lock for the whole transaction, so one hot account is bounded by about 1 / lock hold time (17 section 8 item 13). With an ASSUMED 5 ms hold that is about 200 transfers per second for the account whatever the pool size; with the lab `gapMs` of 2000 it is 0.5 per second (ILLUSTRATIVE).
- `bigserial` ids are not gapless and not strictly commit-ordered: a rolled-back transfer burns ids, and a transaction that obtained a lower id can commit after one with a higher id. "Newest first by id" is therefore approximately, not exactly, commit order (ESTIMATE: only visible under concurrency).
- `created_at` is the application clock at the start of the attempt, not the commit time.

## Risks and failure modes

- A future feature (fees, reversals) adds a balance write without a ledger pair: INV-LEDGER fails in the reconciliation and the CI-style scenario S03-02 would show it only if it exercises that path.
- Someone "fixes" a wrong balance by hand with `UPDATE accounts`: the trigger does not cover `accounts`; the next reconciliation reports the account as not ok, which is the correct outcome.
- Disabling the trigger to repair data is possible for the owner role: operational procedure and role separation (a migration role distinct from the application role) are the production answer, not code.
- Mitigations for a hot account, design text only: split balances (sub-accounts summed on read), ledger-only append with an asynchronous balance projection, batching several transfers into one transaction. Each trades the simple invariant for eventual consistency or complexity.

## Operational burden

Low: no jobs, no compaction. Growth: two ledger rows (about 100 bytes of payload each, ESTIMATE) per transfer, never deleted by the application. The reconciliation is O(ledger rows) per call, acceptable for a lab and not for a large ledger.

## Reversibility

MEDIUM. Moving to option C removes `accounts.balance_minor` as a write target and rewrites the guard; moving to a hardened audit store (WORM storage, hash-chained entries, a database role without trigger privileges) adds controls without changing the table shape.

## Evidence

- Tests: [SchemaConstraintsTest](../../src/test/java/com/senior/pocketbank/SchemaConstraintsTest.java) (`ledgerEntriesRejectUpdateAndDeleteWithTheAppendOnlyTrigger`, `transfersRejectUpdateAndDeleteWithTheAppendOnlyTrigger`, `truncateIsNotBlockedByTheTriggerAndWorksInsideARolledBackTransaction`, `secondEntryOfTheSameDirectionForOneTransferIsRejected`); [ReconciliationTest](../../src/test/java/com/senior/pocketbank/ReconciliationTest.java) (`aCorruptedBalanceIsReportedForThatAccountAndForTheTotal`, `moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts`, `ledgerRowsCannotBeDeletedToHideACorruption`, `aTransferWithOnlyADebitEntryIsReportedAsUnpaired`); `TransferContractTest.ledgerShowsDebitThenCreditWithBalanceAfter`, `injectedFailureAfterLedgerRollsBackEverything`. PREDICTED to pass, not run.
- Scenarios: S03-01 (one DEBIT and one CREDIT), S03-03 (the flawed baseline breaks INV-LEDGER, reported by reconciliation), S03-05 (injected failure rolls back all legs), S03-07 (hot account contention).
- Pending checks: C-11 (trigger behaviour on PostgreSQL 16).

## Migration trigger

Reconsider if: a hot account becomes a real constraint (move to ledger-only append with an asynchronous projection, ADR superseding this one); an auditor requires tamper evidence beyond a guard (hash chain, separate role, WORM export); multi-leg postings (fees, taxes) appear (double-entry journal, option E).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 invariants, D-15 CRUD, CQRS or event sourcing), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (section 7.4 hot SKU, same shape as a hot account)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../12-SECURITY.md](../12-SECURITY.md)
- Known limitations: [17 section 8 item 11](../17-VERIFICATION.md), [item 12](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 14](../17-VERIFICATION.md)
