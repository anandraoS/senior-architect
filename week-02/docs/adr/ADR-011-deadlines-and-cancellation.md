# ADR-011: Deadlines as a request budget plus database statement and transaction timeouts, with explicit context propagation

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. SQLSTATE 57014 translation and Spring 7 timeout behaviour are UNVERIFIED (checks C-07, C-12; 17 section 8 items 3, 7, 29, 30).
- Date: 2026-12-07 (generation date).
- Related: [ADR-008](ADR-008-hikaricp-sizing-and-bounded-timeouts.md), [ADR-009](ADR-009-platform-threads-default-virtual-threads-switch.md), [ADR-010](ADR-010-bounded-admission-lanes.md), [ADR-004](ADR-004-idempotency-key-with-unique-constraint.md).

## Context

### Business context

A shopper's phone gives up after a few seconds. If the server keeps working on that request, it keeps holding a connection and a lock for someone who has left, and the shopper's retry competes with the abandoned original. The business wants work to stop soon after the answer stops mattering, and wants to know honestly what is and is not cancelled.

### Functional requirements

- Optional header `X-Deadline-Ms` (integer 1..30000) is the caller's remaining time budget; anything else is rejected with 400 `invalid_request` before work starts (`RequestContextFilter`).
- `X-Request-Id` accepted only as 1..64 characters of `[A-Za-z0-9_-]`, otherwise replaced by a generated UUID; echoed in the response.
- A spent deadline gives 504 `deadline_exceeded` at service entry and at admission.
- A statement that exceeds its timeout is cancelled by PostgreSQL (SQLSTATE 57014) and answered 504; a lock failure or deadlock victim answers 503 `db_busy`; no connection within the Hikari timeout answers 503 `db_busy`.
- `/lab/slow?ms=&deadlineMs=` shows server-side cancellation with `SET LOCAL statement_timeout`.
- Work handed to another thread keeps the request id only if it is wrapped (`RequestContext.wrap`, `wrapSupplier`).

### Non-functional requirements

- Every wait has an upper bound; no handler waits forever.
- Context must work on platform and virtual threads; loss on hand-off must be demonstrable (`/lab/context`).
- Error bodies never expose SQL, constraint names or stack traces.

### Constraints

- Java 21: no stable scoped values or structured concurrency; `ThreadLocal` is the available mechanism.
- Spring behaviour (item 3): inside a `TransactionTemplate` with a timeout, Spring applies the REMAINING transaction time as the statement timeout, which overrides `spring.jdbc.template.query-timeout=2s`. Statements outside a transaction template get the 2 s default. Checkout and expiry transactions use a 5 s timeout; the read-only hold transaction in `ProductService` and `LabController` uses 10 s so that `holdMs` up to 5000 works.
- Spring's exception translation does not necessarily map every SQLSTATE; 57014 may arrive as a generic `DataAccessException` (item 7).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Cooperative request deadline (checked at entry, capped waits) plus database statement and transaction timeouts, explicit `RequestContext` propagation (chosen) | Yes | Simple, visible, works on both thread types; real cancellation happens where the cost is, in the database. |
| B. Interrupt the handler thread (`Future.cancel(true)`, executor per request) | Yes | Cancels Java waits; JDBC drivers react unevenly to interrupts, and an executor hop loses the `ThreadLocal` unless wrapped. More machinery. |
| C. Role-level `statement_timeout` and `lock_timeout` only | Yes, as a backstop | Protects the database from any client; knows nothing about the request deadline. Recommended in addition for production (stated in S02-10). |
| D. Tomcat connection and read timeouts only | Partial | Closes sockets, does not cancel the running handler or its query (the lab shows that a disconnect cancels nothing). |
| E. Propagate a decreasing deadline to every downstream call (gRPC style) | Yes, later | The complete answer once there are downstream services; Week 04 and later. |
| F. Structured concurrency and scoped values | Preview on 21 | Cleanest model; not stable on Java 21, deliberately not used. |

Selection criteria: bounded waits, honest failure modes, no hidden thread hand-offs, cancellation at the expensive resource, portability across thread models.

## Decision

- `RequestContextFilter` binds a `RequestContext` (request id, optional absolute deadline in nanoseconds) to the serving thread and clears it in `finally`.
- Services call `RequestContext.requireTime()` and pass `RequestContext.remainingMs()` to the admission gate, which caps its wait by it.
- `ApiExceptionHandler` maps: `QueryTimeoutException` and `TransactionTimedOutException` to 504 `deadline_exceeded`; any other `DataAccessException` whose cause chain contains a `SQLException` with state 57014 to 504; `PessimisticLockingFailureException` (lock wait, deadlock victim) to 503 `db_busy` with `Retry-After: 1` (item 7); connection-unavailable exceptions to 503 `db_busy`; framework 400s (malformed JSON) to `invalid_request` (item 4).
- Transaction timeouts: 5 s for checkout and expiry, 10 s for read-only hold transactions (item 3, comments corrected in `ProductService` and `LabController`).
- `/lab/slow` runs raw JDBC with `SET LOCAL statement_timeout` to show real cancellation.

## Rejected alternatives and reasons

- B: complexity and uneven driver behaviour for little gain at this size.
- C alone: does not express the caller's own budget; kept as a production backstop.
- D alone: does not cancel work.
- E, F: later weeks or preview features.

## Consequences

### Positive

- Cancellation evidence is concrete: a 3 s `pg_sleep` with a 300 ms deadline returns 504 quickly and leaves no session in `pg_stat_activity` (S02-10, PREDICTED); DeadlineCancellationTest asserts quick 504, connection returned, no leak after more cancellations than pool size.
- A timeout never leaves a half-done reservation: the transaction rolls back (unit returned), and a retry with the same key replays or decides afresh (ADR-004).
- The lost-context failure is reproducible: unwrapped tasks print `none` (RequestContextTest, LabEndpointsTest).

### Negative

- The request deadline is cooperative. On the production paths it governs admission and the entry checks, not a running statement: after admission, a checkout is bounded by its 5 s transaction timeout (and the 2 s statement timeout only outside transactions), not by a shorter `X-Deadline-Ms`. This gap is not a numbered item in section 9; it is recorded in ADR text and reported for [17-VERIFICATION.md](../17-VERIFICATION.md).
- A client that disconnects cancels nothing on the server (S02-10 PREDICTED); the query and its connection live until the statement ends or times out.
- Manual propagation is easy to forget; a new `CompletableFuture.supplyAsync` without `wrap` silently loses the id.
- Timeout stacking can surprise: connection wait 1 s, plus statement or transaction time.

## Risks and failure modes

- 57014 not translated (item 7, FIXED in files): the cause-chain fallback gives 504; without it a 500 `internal_error` would hide a deadline. The untested part is the non-lab statement-timeout mapping (pending test, [17 section 8 item 30](../17-VERIFICATION.md)).
- Transaction timeout masking: if a statement runs inside a transaction with a long timeout, the 2 s default does not apply (item 3); a learner who expects 2 s will not get it.
- A 504 after a client already left: the server may have committed (if the timeout fell after commit, the client cannot know), which is exactly why checkout is idempotent.
- Lock waits unbounded in theory: no `lock_timeout` is set on the role or session; the transaction timeout is the only bound.

## Operational burden

Low in the lab. In production: set `statement_timeout` and `lock_timeout` on the database role as a backstop, propagate deadlines to every downstream call, and test cancellation explicitly.

## Reversibility

HIGH. Each element is local: the filter, the exception handler, the transaction timeout constants, the admission cap.

## Evidence

- Tests: DeadlineCancellationTest (5), RequestContextTest (8), PhoneRushApiTest (`anInvalidDeadlineHeaderGives400...`, `aValidRequestIdIsEchoed...`), LabEndpointsTest (5), AdmissionGateTest (`anAlreadySpentDeadlineGives504...`, `aRemainingDeadlineSmallerThanTheMaxWaitCapsTheWait`). PREDICTED, not run.
- Scenario S02-10 (lost id on a naive executor thread, deadline cancels a query, disconnect does not).
- Pending checks: C-07 (`spring.jdbc.template.query-timeout` accepted), C-12 (query timeout maps to `QueryTimeoutException`, SQLSTATE 57014), C-13.

## Migration trigger

Revisit when: downstream services appear (propagate the remaining budget on every call); Java offers stable scoped values and structured concurrency (replace the `ThreadLocal`); a real query exceeds the deadline repeatedly (push the remaining deadline into `SET LOCAL statement_timeout` for the production paths).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-18 resilience controls), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: 17 section 8 items 3, 4, 7, 29, 30 ([17-VERIFICATION.md](../17-VERIFICATION.md))
