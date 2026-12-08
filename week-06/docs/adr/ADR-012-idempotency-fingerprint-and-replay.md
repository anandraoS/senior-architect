# ADR-012: Idempotency key plus a request fingerprint stored with the transfer, replay inside the transaction

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. The tests named below are PREDICTED to pass, not run; the jdbc race paths run only against PostgreSQL (checks C-08 and C-11, UNVERIFIED). Limits: 17 section 8 items 4, 10, 18 and 20 (OPEN); the lock re-check in hexagonal and onion is a review fix (item 24, FIXED in the source, not yet executed).
- Date: 2026-12-08 (generation date).
- Related: [ADR-007](ADR-007-transaction-placement-per-variant.md), [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-010](ADR-010-shared-black-box-contract-suite.md), [ADR-011](ADR-011-fault-point-seam-for-failure-injection.md), [ADR-013](ADR-013-error-mapping-parity-and-strict-json.md).

## Context

### Business context

A client that times out does not know whether its transfer happened. It retries. Without a defence the retry moves INR 100.00 a second time. The standard defence is an idempotency key: the client names the logical operation, the server executes it once and answers every repeat with the first answer. The lab uses it for a second purpose: the way each architecture handles a replay, a key reuse and a concurrent duplicate is a good probe of where each variant keeps its transaction (ADR-007), so the behaviour must be identical from outside and the code that produces it deliberately different.

### Functional requirements (brief section 3)

- Header `Idempotency-Key`, regex `^[A-Za-z0-9._-]{8,64}$`; missing is 400 `idempotency_key_required`, malformed is 400 `invalid_idempotency_key`; a malformed BODY is judged before the header.
- A first execution answers 201. A replay (same key AND same request) answers 200 with the SAME stored body and the header `Idempotent-Replay: true` and moves no money and writes no ledger entry.
- The same key with a DIFFERENT request answers 422 `idempotency_key_reused`. "Same request" is decided by the request fingerprint, not by the JSON text: reordered fields and extra whitespace are the same request.
- The idempotency lookup runs inside the transaction and BEFORE account existence and funds: a replay still answers 200 after the source account was emptied (`replayWinsOverInsufficientFundsOfTheLaterState`).
- A transfer that fails (validation, account, funds, injected failure) stores no key: the same key can be used for a corrected request, and a retry after a rolled-back failure succeeds.
- Two concurrent requests with the same key execute once; the loser answers as a replay (or as a reuse if its request differs), never as a 500 and never as `insufficient_funds`.

### Non-functional requirements

- Same observable behaviour in all four variants, memory and jdbc.
- No new infrastructure (no Redis, no separate idempotency table): the key lives where the money lives.

### Constraints

- One PostgreSQL schema per variant, one transaction per transfer (ADR-007), locks taken in ascending account id order (ADR-008). `transfers.idempotency_key` is `unique`, `request_hash` is `text not null`.
- READ COMMITTED (17 section 8 item 10): a lookup before the locks cannot see a transfer that commits while the request waits for the locks.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Key stored as a UNIQUE column of the transfer row together with the SHA-256 fingerprint of `from\|to\|amount`; lookup in the transaction before existence and funds; a second lookup after the account locks; the unique index as last arbiter (chosen) | Yes | One transaction covers money, ledger, key and answer, so there is no window where money moved but the key is unknown. Needs a race path for the unique violation. |
| B. A separate idempotency table that stores the whole response with a TTL | Yes | The production pattern for gateways (stored response, expiry, per-caller scope). More moving parts and a second write in the same transaction; here the transfer row already is the stored response. |
| C. An in-process cache or map outside the database | No | Not durable, not shared between instances, lost on restart; memory mode has it by construction but jdbc must not. |
| D. Deduplicate by business content (same accounts and amount within N seconds) | No | Two legitimate identical transfers would be merged. The client, not the server, knows what "the same operation" means. |
| E. A distributed lock (Redis `SETNX`) in front of the transfer | Partly | Useful across services (Week 05's payment flow); adds an infrastructure dependency and a second failure mode to protect one row. |
| F. Fingerprint of the raw body bytes | Yes | Trivial, and wrong: a client that re-serialises with another field order would get 422. |
| G. No server side defence | Yes | Moves the risk to the client; unacceptable for money. |

Selection criteria, in order: (1) no double execution under retry and under a concurrent duplicate, (2) the same answer in all four variants, (3) no new infrastructure, (4) the meaning of "same request" independent of JSON text, (5) the code stays testable without Spring.

## Decision

Option A.

### The fingerprint

SHA-256 of the UTF-8 text `fromAccount|toAccount|amountMinor`, as 64 lower-case hexadecimal characters. Account ids match `^[A-Za-z0-9-]{1,32}$`, so they contain no `|`, and the amount is the last segment, so the text is unambiguous for every stored request. One plain static function per variant, in the innermost place that variant has:

| Variant | Where the fingerprint lives | Ring |
|---|---|---|
| layered | `service.IdempotencyHasher.hash` (static helper, no framework) | service layer (it is the one trivially testable business piece there) |
| clean | `entity.RequestFingerprint.of`, with `TransferRecord.isSameRequest(fingerprint)` | entity ring |
| hexagonal | `domain.TransferPolicy.requestHash` | domain |
| onion | `core.service.IdempotencyHasher.fingerprint` | domain services |

The fingerprint is an equality check, not a security feature: it is not keyed and it is not meant to be secret.

### The algorithm inside the transaction

| Step | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| Before the transaction | `validate` (amount, same account) is called inside `transfer`; key checked in the controller | key, amount, distinct accounts checked in `TransferRules` | key, amount, distinct accounts in `TransferPolicy` | `requireValidKey`, `domain.validateRequest` |
| First lookup of the key | `findByKey` before the locks | none: locks first | `earlierResult` before the locks | `findByIdempotencyKey` before the locks |
| Account locks (ascending id) | `lockForUpdate` | `lockForUpdate` FIRST | `loadPairForUpdate` | `lockForTransfer` |
| Second lookup, now under the locks | yes | the single lookup is already under the locks | yes (review fix, item 24) | yes (review fix, item 24) |
| Same key, other fingerprint | `IdempotencyKeyReusedException` | `IdempotencyKeyReusedException` | `DomainException.IdempotencyKeyReused` | `RuleViolationException.idempotencyKeyReused` |
| Replay answer | the stored record, flag `replayed` | `presentReplay` on the output boundary | `Result(view, true)` | `TransferResult(view, true)` |
| Unique violation of the key on insert (a duplicate from another account pair or process) | `IdempotencyRaceException`; the CONTROLLER calls `TransferService.replayAfterRace` (a new read-only transaction) | `DuplicateIdempotencyKeyException`; the interactor runs the unit once more | `IdempotencyRaceException` from `JdbcTransferStoreAdapter` (message contains `idempotency_key`); the DECORATOR `TransactionalTransferUseCase` runs the use case once more in a new transaction, a second race is not retried | `DuplicateIdempotencyKeyException`; the application service runs `replayAfterRace` in a new unit of work |

The last row is the architectural point: WHERE the retry lives follows where the transaction lives (ADR-007). A declarative `@Transactional` has finished when its exception arrives, so the layered variant can only start a new transaction from outside the proxy, and that outsider is the web controller, which is business recovery logic inside the web layer. Clean and onion own an explicit unit of work, so the use case retries itself. Hexagonal keeps transactions out of the core, so the decorator that owns the transaction owns the retry. Memory adapters have one global lock and no unique-index race, so none of this runs there.

### Worked examples

1. Replay. `POST /transfers` key `k-replay-0001`, ACC-A to ACC-B 10000: 201, 90000/110000. The same request again: 200, `Idempotent-Replay: true`, the identical body (same `transferId`, same `createdAt`, same `fromBalanceMinor` 90000 and `toBalanceMinor` 110000 as of the first execution, not the current balances), audit unchanged (1 transfer, 2 ledger entries). Contract test `replayAnswers200WithTheStoredBodyAndMovesNoMoney`.
2. Replay wins over the later state. Transfer 100000 (the whole balance) with key K: 201, ACC-A at 0. Resend it: still 200 and the stored body, not 422 `insufficient_funds`. Contract test `replayWinsOverInsufficientFundsOfTheLaterState`; plain tests `sameKeyRaceWithADrainedBalanceIsAReplayNotInsufficientFunds` (hexagonal) and `aKeyCommittedWhileTheRequestWaitedForTheLocksIsStillAnsweredAsAReplay` (onion) cover the case where the duplicate waited on the lock while the first request spent the balance.
3. Reuse. Key K was used for ACC-A to ACC-B 10000. `ACC-A to ACC-B 5000` and `ACC-B to ACC-A 10000` with the same key both answer 422 `idempotency_key_reused`; balances unchanged (`keyReusedWithAnotherRequestAnswers422`).
4. Same request, different text. Fields reordered and spaces added: 200 replay (`replayIsDecidedByTheRequestNotByItsText`).

## Rejected alternatives and reasons

- B (response table with TTL): right for a gateway with many callers; here it would duplicate the transfer row. See the migration trigger.
- C, D, F, G: not durable, merges legitimate transfers, breaks on harmless re-serialisation, or leaves the risk with the client.
- E (distributed lock): infrastructure for a one-row problem; the unique index already arbitrates.

## Consequences

### Positive

- One transaction contains the money movement, both ledger rows, the stored key and the stored answer; a crash before commit leaves no key (the retry executes).
- The behaviour is identical in four architectures whose code is arranged four ways; the contract suite proves it and the placement of the retry is a readable difference.
- The fingerprint function is a plain static method, tested without Spring (`RequestFingerprintPlainTest`, `IdempotencyHasherPlainTest` in layered and onion).

### Negative

- Keys and fingerprints live with the transfer row forever: no expiry, no size bound, no scoping by caller (17 section 8 item 4). Two different customers who pick the same key collide.
- Failed requests store nothing, so a key can be reused for a different request after a failure; many payment APIs store failures too. The lab chooses "a failure leaves no trace", which keeps rollback testable.
- A replay returns the stored body, so the balances in it are historical; a client that wants the current balance reads the account.
- A replay answers before the injection point, so with a failure armed a replay still returns 200 (17 section 8 item 20).
- The second lookup under the locks costs one extra indexed read per transfer. It is not measured here (no throughput claim is made).
- Four implementations of the same race handling in four places (controller, interactor, decorator, application service): the duplication is the price of independent variants (ADR-001).

## Risks and failure modes

- Lookup before the locks only (the original hexagonal and onion code): a duplicate waiting on the lock saw "key unknown", then found the balance gone and answered `insufficient_funds`. Fixed by the second lookup (item 24); covered by plain tests with a fake that commits during the lock, and by S06-07 style concurrency.
- Unique violation text matching: hexagonal decides "idempotency key race" by looking for `idempotency_key` in the driver's message (`JdbcTransferStoreAdapter`); a different constraint name or driver wording would make the race a 500 `transfer_failed`. UNVERIFIED against PostgreSQL's real message (C-11).
- After a unique violation PostgreSQL aborts the transaction; any code that continues in it fails. Each variant therefore re-reads in a NEW transaction (layered through the proxy, the others through a fresh unit).
- A transfer id taken from `transfer_seq` and rolled back leaves a gap on jdbc (item 18).
- The fingerprint ignores the Idempotency-Key header's case or encoding questions: the key is compared as the stored text.

## Operational burden

The `transfers` table grows by one row per successful transfer and nothing deletes it; for a lab this is irrelevant (`POST /lab/reset` clears it), in production it needs retention and scoping (14-CLOUD-MAPPING and 21-MIGRATION-AND-EVOLUTION discuss the managed alternatives).

## Reversibility

MEDIUM-HIGH. Moving to a separate idempotency table or a stored-response cache changes the persistence adapters and the transaction code in each variant, not the HTTP contract. The fingerprint function is a pure function and can be replaced alone.

## Evidence and verification

- Tests (PREDICTED to pass, not run): clean `RequestFingerprintPlainTest` (`sameMeaningGivesTheSameFingerprint`, `storedTransferTellsReplayFromReuse`), `TransferMoneyInteractorPlainTest` (`replayPresentsReplayAndMovesNoMoney`, `keyReuseIsJudgedBeforeAccountExistence`, `duplicateKeyRaceIsAnsweredAsAReplayNotAnError`); layered `IdempotencyHasherPlainTest` (`requestHashIsTheSha256OfFromToAmountJoinedByPipes`), `UniqueViolationsPlainTest` (7 tests), `TransferServiceJdbcAdapterTest` (`theSameKeyWithTheSameRequestIsAReplayThatMovesNoMoney`, `replayAfterRaceReturnsTheWinnersTransferAndRefusesAnotherRequest`; PostgreSQL); hexagonal `TransferMoneyServicePlainTest` (`replayWinsEvenWhenTheAccountIsEmptiedAfterwards`), `TransactionalDecoratorPlainTest` (`anIdempotencyRaceIsRetriedOnceInANewTransaction`, `aSecondRaceIsNotRetriedAgain`); onion `IdempotencyHasherPlainTest` (`fingerprintIsSha256OfFromBarToBarAmount`), `TransferApplicationServicePlainTest` (`loserOfAConcurrentSameKeyRaceIsAnsweredAsAReplay`, `loserOfARaceWithAnotherRequestGetsKeyReused`); contract suite `replayAnswers200WithTheStoredBodyAndMovesNoMoney`, `keyReusedWithAnotherRequestAnswers422`, `missingIdempotencyKeyAnswers400`, `invalidIdempotencyKeyAnswers400`, `idempotencyKeyOfEightAndSixtyFourCharactersIsValid`.
- Scenarios: S06-03 (idempotency parity), S06-07 (20 parallel transfers), S06-02 (retry after rollback).
- Checks: C-08 (idempotency parity), C-11 (jdbc adapters on a real database), C-12 (concurrency without deadlock).

## Migration trigger

Reconsider if: callers become several (scope the key by caller and add expiry); retention matters (move keys and answers to their own table with a TTL job); the retry logic is copied a fifth time (extract it into the transaction abstraction of the variant); the key must be honoured across services (a distributed lock or a gateway-level idempotency store, as in the payment flow of Week 05).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Source: [layered TransferService](../../variants/layered/src/main/java/com/senior/pocketbank/service/TransferService.java), [layered TransferController](../../variants/layered/src/main/java/com/senior/pocketbank/web/TransferController.java), [clean TransferMoneyInteractor](../../variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferMoneyInteractor.java), [clean RequestFingerprint](../../variants/clean/src/main/java/com/senior/pocketbank/entity/RequestFingerprint.java), [hexagonal TransferMoneyService](../../variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/TransferMoneyService.java), [hexagonal TransactionalTransferUseCase](../../variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/TransactionalTransferUseCase.java), [onion TransferApplicationService](../../variants/onion/src/main/java/com/senior/pocketbank/application/TransferApplicationService.java), [onion IdempotencyHasher](../../variants/onion/src/main/java/com/senior/pocketbank/core/service/IdempotencyHasher.java)
- Known limitations: [17 section 8 item 4](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md)
