# ADR-011: A MongoDB single-node replica-set variant of the transfer (comparison only, UNVERIFIED)

## Status

- Decision status: ACCEPTED for Week 03 as a comparison variant, never as the primary store.
- Evidence status: GENERATED / NOT EXECUTED, and the WHOLE MongoDB variant is UNVERIFIED. The `mongo:7` ARM64 image, the keyfile and root-user start-up, `rs.initiate` through the health check, the driver version managed by the Boot BOM, the transaction behaviour, the `WriteConflict` mapping and `mongosh` reading `process.env` were never run (checks C-13, C-14; 17 section 8 items 16, 17, 37, 43, 45 to 47, 51 to 53, 55, 61, OPEN or FIXED by reading only).
- Date: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-real-postgresql-not-h2.md), [ADR-006](ADR-006-optimistic-versus-pessimistic-locking.md), [ADR-009](ADR-009-idempotency-key-with-unique-constraint.md), [ADR-012](ADR-012-reconciliation-as-a-first-class-audit.md), [ADR-015](ADR-015-per-run-random-credentials.md).

## Context

### Business context

"Should this be a document database?" is a standard architecture question. The honest comparison is not "which one has ACID": MongoDB provides atomic single-document operations and, on a replica set, multi-document transactions. The comparison is about transaction scope, conflict and retry behaviour, and modelling cost for an aggregate that spans three entities (account, transfer, ledger entry). The lab runs the same transfer invariants on both (decision matrix D-02).

### Functional requirements

- Same port and contract as the PostgreSQL adapters (`TransferEngine`, `AuditEngine`, `FixtureEngine`), selected with `pocketbank.persistence=mongo` (`bash scripts/start.sh --persistence mongo`).
- Collections `accounts`, `transfers`, `ledger_entries`, `counters` in database `pocketbank` (the tests use `pocketbank_test`). Unique index on `transfers.idempotencyKey`, index `(accountId, _id desc)` and `transferId` on `ledger_entries`, counter document `ledger` for ledger ids.
- Supported strategies: `CONDITIONAL_UPDATE` (`findOneAndUpdate` with a `balanceMinor >= amount` filter) and `OPTIMISTIC` (version in the filter). `PESSIMISTIC` and `UNSAFE_READ_MODIFY_WRITE` answer 400 `unsupported_option`.
- Transactional mode (default): one `ClientSession` transaction, read concern `snapshot`, write concern `majority`. Lab option `transactional=false` (only `CONDITIONAL_UPDATE`): independent writes with no session, to demonstrate partial failure.
- Reconciliation in a read-only snapshot transaction, same response shape.

### Non-functional requirements

- Everything bound to `127.0.0.1:20303`, started only under the Compose profile `mongo`, container `pocketbank-w03-mongo`, volume `pocketbank-w03-mongodata`, memory limit 1 GiB.
- No secret in a committed file or on a command line: the root password and the replica-set keyfile content are generated per run (ADR-015).
- The variant must never be counted as passed unless it ran: the Mongo contract test is skipped without `POCKETBANK_TEST_MONGO_PASSWORD`.

### Constraints

- MongoDB multi-document transactions need a replica set; a standalone `mongod` cannot start a transaction. A single-node replica set `rs0` with keyfile authentication is therefore the smallest valid setup.
- `mongodb-driver-sync` only (no Spring Data MongoDB, no Boot Mongo starter); its version is expected to come from the Boot BOM (C-14).
- The application uses the root user of the lab container (a dedicated least-privilege role is the production choice, item 17).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Single-node replica set `rs0`, keyfile and root auth, transactions through `ClientSession` (chosen) | Yes, UNVERIFIED | Gives real multi-document transactions and snapshot reads at the cost of a replica-set start-up (keyfile, `rs.initiate`, a health check that initiates and waits for PRIMARY). |
| B. Standalone `mongod`, no transactions | Yes | Simplest; the transfer would then be two independent single-document updates with a partial-failure window; that is only the `transactional=false` demonstration, not a fair comparison. |
| C. Single-document model: embed the ledger entries in the account document | Yes | One atomic document update per account, but a transfer touches two accounts, so two documents are still involved; unbounded array growth and the 16 MiB document limit. |
| D. Spring Data MongoDB with `@Transactional` | Yes | Less driver code; hides the session, the retry labels and the transaction options that the lesson inspects. |
| E. Driver `withTransaction` helper | Yes | It retries internally on transient errors, which would hide the retries the service is supposed to count; deliberately not used. |
| F. Do not build a document variant | Yes | No unverified code; no answer to the D-02 comparison. |

Selection criteria, in order: (1) a fair transaction-scope comparison, (2) visible retry behaviour, (3) smallest replica-set footprint, (4) honesty: every step is labelled UNVERIFIED.

## Decision

Option A, labelled UNVERIFIED wherever it appears. [MongoTransferEngine](../../src/main/java/com/senior/pocketbank/engine/mongo/MongoTransferEngine.java) starts a `ClientSession`, `startTransaction` with read concern `ReadConcern.SNAPSHOT`, write concern `WriteConcern.MAJORITY` and `maxCommitTime` equal to the 5 s transaction timeout, performs the two `findOneAndUpdate` calls in account id order (the request's `lockOrder` is ignored, reported as `IGNORED`; the response reports isolation `SNAPSHOT`), inserts the `transfers` document, takes two consecutive ledger ids from the counter document (`$inc` by 2 inside the transaction) and inserts the DEBIT and CREDIT documents, then commits. An attempt that raises a `TransientTransactionError` label, an `UnknownTransactionCommitResult` label or error code 112 (`WriteConflict`) becomes `RetryableTransferException(MONGO_TRANSIENT)`; timeouts and socket errors become `MongoUnavailableException` (503 `db_busy`). A retry after an unknown commit result begins with the idempotency pre-check, which replays the transfer if the first commit did succeed. The idempotency key is the unique index (duplicate key code 11000, then a replay lookup outside the aborted session, ADR-009). In `transactional=false` mode the `transfers` document is written first (claiming the key), then debit, credit and ledger entries as independent writes; with `failAt=AFTER_DEBIT` the debit stays and the credit never happens, and the reconciliation reports INV-TOTAL, INV-LEDGER and INV-PAIRED broken (isolation reported as `NONE`, 17 section 8 item 53). The Compose service ([compose.yaml](../../compose.yaml), profile `mongo`) writes the keyfile from `PB_MONGO_KEYFILE_CONTENT` to `/tmp/keyfile`, `chmod 400`, `chown mongodb`, then starts `mongod --replSet rs0 --keyFile /tmp/keyfile --bind_ip_all`; its health check runs [db/mongo/init-replset.sh](../../db/mongo/init-replset.sh), which calls `mongosh` with `init-replset.js` (initiate once, exit 0 only for PRIMARY).

## Rejected alternatives and reasons

- B: not a fair comparison (it is the partial-failure demonstration only).
- C: shifts the cost to unbounded growth and still spans two documents.
- D and E: hide what the lab shows (session options, retry counting).
- F: leaves D-02 as an assertion.

## Consequences

### Positive

- The comparison is concrete: PostgreSQL waits on a row lock and then re-evaluates; MongoDB (to my knowledge) detects a conflicting write inside a snapshot transaction immediately and fails the transaction with a write conflict, which the application must retry (`mongoTransient`, 17 section 8 item 52: versionConflicts stays 0 on Mongo).
- Partial failure is visible and honest: `transactional=false` with `AFTER_DEBIT` leaves money destroyed in a way only the reconciliation detects, which shows what the transaction scope buys. This is a statement about scope, not about MongoDB lacking ACID.
- The same invariants, tests and reconciliation shape apply; the variant is skipped, not faked, when Mongo is not up.

### Negative

- The ledger id counter is ONE document incremented inside every transaction: a global write-conflict hot spot, so concurrent Mongo transfers retry heavily and may end in 503 `try_again` (17 section 8 item 51, OPEN). This is a modelling cost the comparison is meant to show; PostgreSQL's `bigserial` does not conflict.
- A transfer is three collections and a counter, so the document model gives no single-document atomicity advantage for this aggregate; the contract test tolerates transient refusals (`tolerateTransientRefusals`) where PostgreSQL requires every response to be 201.
- No row locks and no isolation choice: `PESSIMISTIC` has no equivalent; `isolation` and `lockOrder` are ignored.
- Root credentials for the application (item 17); the keyfile and password are visible through `docker inspect` to the same OS user (item 62).
- A replay after a partial failure finds no ledger lines and ends as a retryable error and then 503 `try_again` (items 46 and 53); the demonstration leaves the data inconsistent until the next fixture reset.
- `MongoFixtureEngine.reset` is three independent deletes and is not atomic; it is meant for an idle system.

## Risks and failure modes

- Image or start-up failures (UNVERIFIED): the root user is created by the image entrypoint on first start with an empty volume, possibly on a temporary server without the replica set; `rs.initiate` therefore runs from the health check, not from an init script (compose comments). Symptoms: container `starting` or `unhealthy`, `db-up.sh --mongo` dies after 150 s with the log. Remedy: `bash scripts/reset.sh --yes`.
- `mongosh` may not expose `process.env` to a `--file` script (item 43): the health check would fail forever; remedy is to adapt the helper on the Mac.
- A password-less `ConnectionString` plus an explicit `MongoCredential` (item 47) behaves differently from the assumed driver contract: authentication failure at start (3 s server selection timeout).
- A driver or server version where the label constants or code 112 differ: the error would end as 500 instead of a retry; `MongoTransferContractTest` is the check.
- Compose interpolation of the `:?` variables for an inactive profile (item 61): `lib.sh` `dc()` supplies a non-secret placeholder when no real value exists.

## Operational burden

High relative to PostgreSQL for a lab: a second container, a keyfile, a replica-set initiation, 1 GiB of memory (check C-18 for Docker Desktop headroom with two database containers). Everything is opt-in: `bash scripts/db-up.sh --mongo`, `bash scripts/test.sh --mongo`, `bash scripts/db.sh mongo '<js>'` (at most one JavaScript string after `--`, item 55).

## Reversibility

HIGH. Delete `engine/mongo`, the `mongodb-driver-sync` dependency, the `mongo` Compose profile, `db/mongo/` and the opt-in test; nothing in the PostgreSQL path depends on them.

## Evidence

- Tests: [MongoTransferContractTest](../../src/test/java/com/senior/pocketbank/MongoTransferContractTest.java) runs the 43 inherited contract tests plus 1 of its own (`nonTransactionalFailureAfterDebitLeavesTheDebitAndReconciliationReportsIt`) and is annotated `@EnabledIfEnvironmentVariable(named = "POCKETBANK_TEST_MONGO_PASSWORD", matches = ".+")`. Without Mongo it is SKIPPED (never counted as passed): 203 executions PREDICTED without Mongo, 247 with. Not run.
- Scenarios: S03-12 (transactional run keeps the invariants, `transactional=false` with `AFTER_DEBIT` breaks them, retry labels counted as `mongoTransient`), UNVERIFIED.
- Pending checks: C-13 (`mongo:7` ARM64, one-node replica set with keyfile and auth), C-14 (driver managed by the Boot BOM, transactions work), C-18 (memory).

## Migration trigger

Reconsider if: C-13 or C-14 fail and cannot be repaired cheaply (keep the variant as documentation only, state it in [../17-VERIFICATION.md](../17-VERIFICATION.md)); a real aggregate appears that is read and written as one document (then a document store is a candidate for that aggregate, not for the ledger); the counter hot spot is replaced by a different id scheme (ObjectId or a UUID) and the comparison is rerun.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-01 datastore fit, D-02 PostgreSQL or MongoDB), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../12-SECURITY.md](../12-SECURITY.md)
- Known limitations: [17 section 8 item 16](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 45](../17-VERIFICATION.md), [item 51](../17-VERIFICATION.md), [item 52](../17-VERIFICATION.md), [item 53](../17-VERIFICATION.md), [item 62](../17-VERIFICATION.md)
