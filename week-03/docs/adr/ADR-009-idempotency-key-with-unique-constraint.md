# ADR-009: Idempotency key backed by a unique constraint, never expiring, with replay semantics

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. The race handling (unique violation 23505 caught outside the aborted transaction, key re-read in a fresh transaction) and the exact-funds duplicate fix (17 section 8 item 25) are FIXED by reading only; the PostgreSQL behaviour is UNVERIFIED. Growth without expiry is a known limit (item 18, OPEN).
- Date: 2026-12-07 (generation date).
- Related: [ADR-004](ADR-004-immutable-ledger-with-balance-projection.md), [ADR-005](ADR-005-conditional-update-and-ordered-locks-by-default.md), [ADR-007](ADR-007-isolation-level-and-retry.md), [ADR-008](ADR-008-deadlock-avoidance-and-bounded-retry.md), [ADR-010](ADR-010-jdbc-primary-jpa-comparison-variant.md), [ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md).

## Context

### Business context

A client that times out does not know whether its transfer happened. If it simply retries, the customer may be debited twice; if it never retries, a lost request is never completed. The bank's answer is a client-chosen key: the same key means "this one transfer", executed at most once, whatever the number of retries and however they interleave (INV-ONCE).

### Functional requirements

- `POST /transfers` requires header `Idempotency-Key` of 8..64 characters `[A-Za-z0-9_-]` (`Ids.idempotencyKey`); missing or malformed gives 400 `invalid_request`.
- First execution: 201 with `replayed:false`. Same key with the SAME `from`, `to` and `amountMinor`: 200 with `replayed:true` and the balances recorded by the original transfer. Same key with different `from`, `to` or amount: 422 `idempotency_key_reused` and nothing is written.
- Concurrent duplicates: exactly one executes; the others return the winner's result as replays, including when the account holds exactly the amount (the loser must not answer 422 `insufficient_funds`).
- A transfer that failed and rolled back leaves no key behind: the same key can be used again and executes for the first time.
- A retry after 503 `try_again` or a client timeout is safe with the same key.

### Non-functional requirements

- The guarantee must live in the database, not in an in-memory map (several attempts, restarts, two application instances in a future step).
- One lookup on the happy path; no extra table to keep consistent with the transfer.

### Constraints

- Key scope is global (not per client): there is no authentication on `/transfers` in this lab ([../12-SECURITY.md](../12-SECURITY.md)).
- Replay compares only `from`, `to` and amount, not a hash of the whole body.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. `UNIQUE (idempotency_key)` on `transfers`, written in the same transaction as the money (chosen) | Yes | The key row and the money commit or roll back together; the database serialises duplicates; no TTL job, no second store. Keys live as long as the ledger (growth). |
| B. A separate `idempotency_keys` table storing the response body and a TTL | Yes | Replays can return the exact original body, keys can expire, cleanup is a job; two writes per request, a second consistency story, and the key row must be in the same transaction anyway. The production norm for HTTP APIs with large responses. |
| C. In-memory or Redis `SETNX` before the transaction | Yes | Fast; a crash between the key and the commit loses or duplicates; the key store can disagree with the money. Fine as an optimisation in front of A, never as the guarantee. |
| D. Client-chosen transfer id as the primary key of `transfers` | Yes | The same constraint with one fewer column; couples the key format to the entity id and the 8..64 rule to a UUID column. |
| E. Application-level lock per key | Yes | Serialises duplicates inside one JVM only. |

Selection criteria, in order: (1) at-most-once under any interleaving, (2) atomic with the money, (3) simple, (4) replay returns a faithful result.

## Decision

Option A. [schema.sql](../../src/main/resources/db/schema.sql) names the constraint explicitly: `CONSTRAINT transfers_idempotency_key_key UNIQUE (idempotency_key)`; the engine recognises the race by that exact name (`JdbcTransferEngine.IDEMPOTENCY_CONSTRAINT`, `SqlStates.isUniqueViolation(e, fragment)`). Inside every attempt `findReplay` looks the key up first: unknown means execute; known with the same parameters means build the replay result from the two ledger lines of that transfer (`LEDGER_BALANCES_OF_TRANSFER`, the balances after the original transfer, `replayed:true`); known with other parameters throws `IdempotencyConflictException` (422). Two requests can both pass the pre-check; the loser fails on the unique constraint when it inserts the `transfers` row. By then PostgreSQL has aborted that transaction, so `JdbcTransferEngine.transfer` catches the violation OUTSIDE the `TransactionTemplate` and runs `lookupReplayFresh` in a NEW short READ COMMITTED transaction (`replayAfterRace`). A guarded debit that matches zero rows because the winner already spent the money raises `InsufficientFundsException` inside the transaction; the engine then also re-reads the key in a fresh transaction (`replayOrRethrow`) and returns the replay if the key now exists (17 section 8 item 25, repeat of the Week 02 defect). The JPA engine does the same (`replayAfterFailure`; any 23505, not only this constraint) and the Mongo engine uses the unique index on `transfers.idempotencyKey` and error code 11000 (ADR-011). Keys never expire; the admin fixture reset truncates `transfers` and thereby frees every key (`resetEmptiesLedgerAndTransfersAndFreesTheIdempotencyKeys`).

## Rejected alternatives and reasons

- B: the right production upgrade when responses are large or keys must expire; not needed because the replay response is reconstructible from the ledger and the lab never deletes history.
- C: acceptable only as a cache in front of A.
- D: couples two decisions that should be free to change.
- E: wrong scope.

## Consequences

### Positive

- At-most-once holds under 10 concurrent threads with one key (`concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays`: one 201, nine 200 replays, money moved once) and with exactly the needed funds (`concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422`: eight threads, one 201, seven 200s, none 422).
- No extra table; the replay needs the `transfers` row and the two ledger rows that already exist.
- A rolled-back transfer (injected failure after any step) frees its key automatically, because the key row was part of the rolled-back transaction.

### Negative

- Never expires (17 section 8 item 18, OPEN): one `transfers` row and one unique index entry per key forever; about 150 bytes per row plus the index entry (ESTIMATE) means roughly 150 MB per million transfers before ledger rows. Retention would need an archive policy that keeps the ledger intact.
- The replay returns the balances AFTER the original transfer, not the current balances: a client may see numbers that are no longer true. This is deliberate and documented.
- Parameter comparison is by `from`, `to`, amount only: a request that differs in nothing else (a header, a future reference field) still replays.
- Global key space: a key chosen by one client and reused by another replays the first client's transfer (information about from, to, amount and balances after it). Acceptable in a loopback lab; a real service scopes keys per authenticated client and includes the client id in the constraint.
- Under SERIALIZABLE a duplicate race may be reported as 40001 instead of 23505 (verify on the Mac); both paths replay, via the retry's pre-check or via the fresh lookup.
- A request that wins the race is slower by the lost transactions' cost: each loser has already done a read and, for the exact-funds case, a lock wait.

## Risks and failure modes

- Fresh-transaction lookup returns nothing after a unique violation (the winner rolled back after all): the engine throws `IllegalStateException` ("unique violation on the idempotency key but no stored transfer was found"), which the handler maps to 500; this is unreachable if the constraint belongs to the committed row, and is the one honest crash path.
- Mongo non-transactional mode writes the `transfers` document first; a replay after a partial failure finds no ledger lines and is reported as a retryable error, ending as 503 `try_again` (17 section 8 items 46 and 53).
- A client that generates a new key per retry defeats the mechanism; the API cannot detect that.
- A key stored by an old version of the schema is not migrated (ADR-016): the constraint name is fixed in the DDL.

## Operational burden

Low. Growth monitoring: `SELECT count(*) FROM transfers`. Clean-up in the lab is the explicit reset (`POST /admin/fixture/reset` or `bash scripts/reset.sh --yes`).

## Reversibility

MEDIUM. Moving to B means a new table, a backfill from `transfers`, and keeping the response body; the API contract (201/200/422 and the header) does not change.

## Evidence

- Tests (each runs for jdbc and jpa, plus Mongo when enabled): `TransferContractTest.replayWithTheSameKeyGives200ReplayedTrueAndBalancesUnchanged`, `replayDoesNotAddLedgerEntries`, `keyReusedWithAnotherAmountGives422IdempotencyKeyReusedAndMovesNothingMore`, `keyReusedWithAnotherAccountPairGives422IdempotencyKeyReused`, `missingIdempotencyKeyHeaderGives400`, `tooShortIdempotencyKeyGives400`, `tooLongIdempotencyKeyGives400AndTheLongestAllowedKeyWorks`, `idempotencyKeyWithBadCharactersGives400`, `concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays`, `concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422`, `injectedFailureAfterDebitRollsBackBothLegs` (the key is free afterwards); [SchemaConstraintsTest](../../src/test/java/com/senior/pocketbank/SchemaConstraintsTest.java) `duplicateIdempotencyKeyIsRejectedByTheUniqueConstraint`; [SqlStatesTest](../../src/test/java/com/senior/pocketbank/engine/jdbc/SqlStatesTest.java) (unique violation recognition by constraint fragment); [DeadlockAndRetryTest](../../src/test/java/com/senior/pocketbank/DeadlockAndRetryTest.java) `aReplayIsCountedAsReplayedAndNotAsCommitted`; [AdminApiTest](../../src/test/java/com/senior/pocketbank/AdminApiTest.java) `resetEmptiesLedgerAndTransfersAndFreesTheIdempotencyKeys`. PREDICTED to pass, not run.
- Scenarios: S03-01 (replay is 200 `replayed:true`), S03-02 and S03-07 (keys built by `TransferClient` from a prefix of 2..58 characters, 17 section 8 item 27).
- Pending checks: C-04 (JSON shapes), C-06 (SQLSTATE 23505 handling).

## Migration trigger

Reconsider if: the ledger must be archived or pruned (introduce option B with TTL); clients become authenticated (scope the key per client and add the client id to the constraint); responses grow beyond what the ledger can reconstruct; the key table's size or the unique index becomes a measurable cost.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04, D-18 resilience), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../12-SECURITY.md](../12-SECURITY.md)
- Known limitations: [17 section 8 item 18](../17-VERIFICATION.md), [item 25](../17-VERIFICATION.md), [item 27](../17-VERIFICATION.md), [item 46](../17-VERIFICATION.md), [item 53](../17-VERIFICATION.md)
