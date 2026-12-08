# ADR-012: Reconciliation as a first-class audit read, in one consistent snapshot

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. That one read-only REPEATABLE READ transaction gives all three queries the same snapshot on PostgreSQL 16 is documented behaviour but UNVERIFIED here (checks C-05, C-04). The Mongo reconciliation is UNVERIFIED (ADR-011).
- Date: 2026-12-07 (generation date).
- Related: [ADR-003](ADR-003-money-as-integer-minor-units.md), [ADR-004](ADR-004-immutable-ledger-with-balance-projection.md), [ADR-007](ADR-007-isolation-level-and-retry.md), [ADR-009](ADR-009-idempotency-key-with-unique-constraint.md), [ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md).

## Context

### Business context

The balance is a projection of the ledger (ADR-004) and the projection can drift: a code path that forgets the ledger insert, a manual fix, the flawed lab strategy, the Mongo non-transactional mode. No constraint can express "the balance equals opening plus credits minus debits across rows", so a bank needs a periodic or on-demand check that compares the two, and the check must itself be correct while transfers keep running. The auditor's question is "does the books balance, and if not, which account?".

### Functional requirements

- `GET /audit/reconciliation` returns `{"ok","totalBalanceMinor","totalOpeningMinor","totalOk","ledgerEntries","unpairedTransfers","accounts":[{"id","balanceMinor","openingMinor","creditsMinor","debitsMinor","expectedMinor","ok"}]}`.
- Checks: INV-TOTAL (sum of balances equals sum of opening balances; `2000000` for the default fixture), INV-LEDGER per account (`expectedMinor = openingMinor + creditsMinor - debitsMinor` equals `balanceMinor`), INV-PAIRED (every transfer has exactly one DEBIT and one CREDIT entry of the transfer's amount and exactly two entries; `unpairedTransfers` counts the exceptions). INV-NONNEG is a CHECK in PostgreSQL and a Java check in the Mongo audit. `ok` is `totalOk && every account ok && unpairedTransfers == 0`.
- Read only: two calls on a quiet system return the same body.
- The same response shape from the PostgreSQL and Mongo engines (`AuditEngine`).
- A command-line variant: `bash scripts/db.sh invariants` prints PASS/FAIL for INV-TOTAL, INV-LEDGER, INV-PAIRED and INV-NONNEG with plain SQL (used by the scenarios' recovery and assertion steps).

### Non-functional requirements

- No false alarms while transfers commit during the audit.
- No row locks taken by the audit (reads never block transfers).
- Bounded cost: the transaction timeout (5 s) applies to the audit too.

### Constraints

- The audit runs on the same database as the data and trusts the same application role.
- The ledger is O(rows): the audit cost grows with history (17 section 8 item 18 is the related growth limit).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. A read-only REPEATABLE READ transaction running three SQL statements (chosen) | Yes | One snapshot for the per-account sums, the entry count and the unpaired count; no locks; the answer is internally consistent. A long audit holds a snapshot (vacuum horizon) for its duration. |
| B. Three statements at READ COMMITTED | Yes | Each statement sees a different moment; a transfer committing between them makes a healthy state look broken (a false mismatch). |
| C. SERIALIZABLE read-only | Yes | Stronger than needed for a pure read; a read-only transaction can be deferrable to avoid aborts, a detail not needed here. |
| D. Lock the tables (`LOCK TABLE`) during the audit | Yes | Exact and simple; blocks every transfer; unacceptable on a live system. |
| E. Continuous or incremental reconciliation (per-entry checks, running hashes, a materialised view) | Yes | The production answer at scale; more moving parts; Week 3 needs the concept and the invariant, not the engine. |
| F. Trust the constraints and skip the audit | No | Constraints cannot express the cross-row invariant; drift would be invisible. |

Selection criteria, in order: (1) no false positives under load, (2) no blocking of transfers, (3) pinpoints the account, (4) cheap to explain.

## Decision

Option A. [JdbcAuditEngine.reconcile](../../src/main/java/com/senior/pocketbank/engine/jdbc/JdbcAuditEngine.java) executes in a `TransactionTemplate` with `ISOLATION_REPEATABLE_READ`, `setReadOnly(true)` and the 5 s timeout, and runs `RECON_ACCOUNTS` (one row per account via a LEFT JOIN to `ledger_entries` with `CASE` sums cast to `bigint`), `RECON_LEDGER_COUNT` and `RECON_UNPAIRED` (three correlated sub-selects per transfer). Java then computes `expected = opening + credits - debits`, per-account `ok`, `totalOk` and the overall `ok`. [MongoAuditEngine](../../src/main/java/com/senior/pocketbank/engine/mongo/MongoAuditEngine.java) does the same in Java over the collections inside one read-only snapshot transaction (streaming the ledger and the transfers, and counting a ledger entry whose transfer does not exist as unpaired because MongoDB has no foreign key). The plain reads (`accounts`, `account`, `ledger`) take no transaction and no locks. The test infrastructure calls the endpoint through `assertReconciled` after almost every state-changing test; the scenarios assert `ok` for correct runs and report the broken state for the deliberately flawed ones (S03-03, S03-12).

## Rejected alternatives and reasons

- B: false alarms under load defeat the point of the tool.
- C: unnecessary strength for a read.
- D: blocks the business.
- E: the evolution path ([../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)).
- F: leaves drift undetected.

## Consequences

### Positive

- The auditor can say which account drifted and by how much (`expectedMinor` versus `balanceMinor`), and whether the total is intact: the test `moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts` shows INV-TOTAL alone is not enough because a silent move keeps the sum.
- The audit proves the lab's headline claims: the lost update at READ COMMITTED shows as `debitsMinor` 100000 with a balance that fell only once (`lostUpdateShowsAsBalanceDifferingFromTheLedgerOfTheSourceAccount`).
- Snapshot consistency: no transfer can make a correct state look wrong between the three statements.

### Negative

- What it CANNOT detect: (1) consistent corruption: an attacker or bug that changes the ledger and the balance together; (2) a ledger line posted to the wrong account with a matching balance change, because INV-PAIRED counts entries per transfer, not per account, and does not compare the entry's account with the transfer's `from_account`/`to_account`; (3) a wrong `balance_after_minor` on a ledger line (the audit sums amounts, it does not replay running balances); (4) a changed `opening_minor` together with a balance (the opening is part of the check's input, mutable by the application role); (5) transfers that were never recorded because the request never reached the database; (6) business correctness (the right person received the right amount) and anything external, since there is no external bank statement to compare; (7) a `TRUNCATE` that also reset balances to openings, since the audit sees an empty, consistent ledger.
- Cost is O(ledger rows) per call (the unpaired query has three correlated sub-selects per transfer; ILLUSTRATIVE: 100,000 transfers means hundreds of thousands of index probes); it is a lab and an on-demand tool, not a per-request check. The repeatable-read snapshot also holds back vacuum for its duration.
- It reports after the fact; it does not prevent anything. Prevention is the job of the guarded update, the constraints and the trigger.
- A READ COMMITTED reader (the plain `accounts` endpoint) can see a balance and a ledger from different moments; only the reconciliation is snapshot-consistent.

## Risks and failure modes

- An audit that is slower than the 5 s transaction timeout fails with a timeout (504 `deadline_exceeded` through the handler) on a large ledger, hiding the real state; the remedy is incremental reconciliation, not a longer timeout.
- A future ledger shape (a fee leg, a third entry per transfer) makes INV-PAIRED report every transfer as unpaired: the audit and the writers must change together.
- Mongo: the audit assumes unique ledger ids and streams two full collections; the snapshot read concern needs the replica set (UNVERIFIED).
- The audit trusts `opening_minor`: a reset (`POST /admin/fixture/reset`) rewrites openings and truncates history, which is exactly why it is token-protected and needs the confirmation value (ADR-014).

## Operational burden

Low: one endpoint and one script. Interpreting a failure takes the account row of the response and `bash scripts/db.sh psql` to inspect the ledger lines of that account (`GET /accounts/{id}/ledger`).

## Reversibility

HIGH. The audit is a read; replacing it with an incremental design changes no table.

## Evidence

- Tests: [ReconciliationTest](../../src/test/java/com/senior/pocketbank/ReconciliationTest.java) (8): `aHealthyFixtureReconcilesWithNoLedgerEntries`, `afterSeveralTransfersTheLedgerCountAndEveryAccountStayConsistent` (1000000 + 20000 - 150000 = 870000), `aCorruptedBalanceIsReportedForThatAccountAndForTheTotal`, `moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts`, `ledgerRowsCannotBeDeletedToHideACorruption`, `aTransferWithOnlyADebitEntryIsReportedAsUnpaired`, `reconciliationContainsEveryDocumentedFieldAtTopLevelAndPerAccount`, `reconciliationIsReadOnlyAndRepeatable`; `AbstractPocketBankTest.assertReconciled` used by the contract, deadlock, retry and isolation tests; `TransferContractTest.reconciliationHasEveryDocumentedFieldAndIsOkOnAHealthyFixture`. PREDICTED to pass, not run.
- Scenarios: S03-01 (reconciliation `ok`, total 20,000), S03-02, S03-03 (broken state reported for the flawed run), S03-05, S03-12 (Mongo partial failure reported). 
- Pending checks: C-04 (JSON shape), C-05 (isolation reaches PostgreSQL).

## Migration trigger

Reconsider if: the ledger exceeds what one 5 s transaction can scan (incremental or sampled reconciliation, a checkpoint table of verified sums); the audit must prove tamper evidence (hash chain, external anchoring); balances and ledger move to different stores (reconciliation becomes a cross-system job with its own tolerance for lag).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 invariants, D-05 isolation), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: [17 section 8 item 11](../17-VERIFICATION.md), [item 12](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 63](../17-VERIFICATION.md)
