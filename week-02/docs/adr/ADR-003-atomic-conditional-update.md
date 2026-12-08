# ADR-003: Atomic conditional UPDATE for the stock decrement, with an unsafe read-modify-write kept as a lab-only baseline

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. The concurrency claims below are reasoned from documented PostgreSQL READ COMMITTED behaviour; no test or scenario has run.
- Date: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-real-postgresql-not-h2.md), [ADR-004](ADR-004-idempotency-key-with-unique-constraint.md), [ADR-006](ADR-006-expiry-by-guarded-updates-with-injected-clock.md), [ADR-007](ADR-007-jdbcclient-and-explicit-sql.md), [ADR-015](ADR-015-payment-simulated-outside-the-transaction.md).

## Context

### Business context

Ten shoppers press "reserve" at the same moment and only three phones exist. Selling a fourth phone means a refund and a support ticket; selling only two means lost revenue. The invariant is `INV-STOCK`: `available + sum(RESERVED qty) + sum(CONFIRMED qty) = total` and `0 <= available <= total`.

### Functional requirements

- Exactly three of ten concurrent reservations succeed with stock 3; seven receive 409 `out_of_stock` (S02-01).
- A quantity-2 cart against one remaining unit fails cleanly and leaves stock unchanged.
- The decision must be correct whichever order the requests arrive in.

### Non-functional requirements

- Correct under concurrency without application-level locks (the service may be replicated later).
- Short lock hold time: the contested row is a single hot row.
- No retry loop visible to the client for the common case.

### Constraints

- Default isolation READ COMMITTED (PostgreSQL default; not changed).
- `JdbcClient` with explicit SQL (ADR-007), `TransactionTemplate` with a 5 second transaction timeout.
- The database CHECK constraints (`available >= 0`, `available <= total`) exist but are not the control: they reject a negative value, they cannot detect a lost update.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. One conditional `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty`, affected rows 0 or 1 (chosen) | Yes | The database checks and changes under the row lock in one statement; waiting writers re-evaluate the `WHERE` against the committed value; one round trip; no version column; correctness does not depend on the client. |
| B. Read, decide in Java, write an absolute value (`UnsafeCheckoutStrategy`) | Not for production | Two buyers can both read 3 and both write 2 (lost update); reservations exceed stock; CHECK constraints do not stop it. Kept as the flawed baseline (lab only, refused without `phonerush.lab.enabled=true`). |
| C. Pessimistic: `SELECT available FROM inventory WHERE sku=? FOR UPDATE`, decide, then `UPDATE` | Yes | Correct; two round trips; the lock is held across a network round trip and the application decision. Useful when the decision needs several reads. |
| D. Optimistic: `version` column, `UPDATE ... WHERE sku=? AND version=?`, retry on 0 rows | Yes | Correct; wins when conflicts are rare. Here conflict is the normal case on a hot row, so retries multiply (PREDICTED), and a bounded retry loop adds latency and a new failure mode. |
| E. `SERIALIZABLE` (or `REPEATABLE READ`) around the unsafe read-modify-write | Yes | Correct if every caller retries serialization failures (SQLSTATE 40001); retries are mandatory work and abort rates on a hot row are high. |
| F. External atomic counter (Redis `DECR`, later weeks) | Yes, elsewhere | Fast, but a second source of truth for stock; reconciliation with the database is a new problem (caches are Week 13). |
| G. In-JVM lock (`synchronized`, `ReentrantLock`) | Not acceptable | Correct only for one JVM; fails the moment a second replica starts. |

Selection criteria, in order: correctness under concurrency, independence from client discipline (no mandatory retry), lock hold time, number of round trips, portability of the idea to another SQL database.

## Decision

`AtomicCheckoutStrategy` runs one `TransactionTemplate` transaction: find the idempotency key, read the cart line, run the conditional decrement (`InventoryRepository.tryDecrement`, affected rows must be exactly 1), insert the reservation, append a `stock_events` row. A zero-row decrement is 409 `out_of_stock` (after re-reading the key, see ADR-004). `UnsafeCheckoutStrategy` stays in the source tree, selectable only with `phonerush.reservation.mode=unsafe` and lab mode, and used by the second app instance (`start.sh --baseline`, port 20203, schema `baseline`).

## Rejected alternatives and reasons

- B: incorrect by construction; present only to demonstrate the failure (S02-03, UnsafeCheckoutTest).
- C: acceptable but strictly slower here (extra round trip, longer lock); revisit if the decision grows beyond one comparison.
- D: optimism is the wrong bet when the expected contention is high; it also needs a schema column the design otherwise lacks.
- E: pushes retry logic into every caller; the conditional update achieves the same invariant with one statement.
- F, G: a second truth or a single-JVM truth; neither fits "database-enforced correctness" ([ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)).

## Consequences

### Positive

- The invariant holds for any interleaving (PREDICTED): concurrent decrements queue on one row lock; each sees the committed value; the first three win.
- Simple and auditable: one SQL statement is the whole policy; `stock_events` rows (`RESERVE`, delta -qty) sum to the decrements.
- The flawed twin makes the lesson concrete: UnsafeCheckoutTest asserts oversell, broken reconciliation and that the CHECK constraints did not stop it.

### Negative

- A hot row serialises all buyers of one SKU. The lock is held from the decrement until commit, i.e. through the reservation insert and the event insert; a per-SKU ceiling of roughly 1 / (time after the decrement) transactions per second applies (ASSUMPTION: about 2 ms gives about 500 per second per SKU; ILLUSTRATIVE, not measured).
- Sharding stock across rows ("bucketed counters") would raise that ceiling but complicates `INV-STOCK`; not done.
- The pattern fits a single scalar; multi-line carts or several SKUs per order need ordered locking to avoid deadlocks (one cart line per shopper here, [17 section 8 item 31](../17-VERIFICATION.md)).

## Risks and failure modes

- Lock wait behind a stuck transaction: bounded by the transaction timeout (5 s), the Hikari timeouts (ADR-008) and mapping to 503 `db_busy` or 504 (ADR-011).
- Lock-order deadlock with the expiry sweep when the same shopper re-checks out (reservation row versus inventory row): PostgreSQL aborts one side after about 1 s; mapped to 503 `db_busy`, not prevented ([17 section 8 item 18](../17-VERIFICATION.md), ADR-006).
- Someone changes the isolation level to SERIALIZABLE without adding retries: serialization failures surface as 500 or 503; the code does not retry.
- A future writer that bypasses the conditional update (a manual `UPDATE inventory SET available = ...`) reintroduces the lost update; the CHECK constraints would not catch it.

## Operational burden

Low. `GET /inventory/{sku}` reports `reconciled`; `bash scripts/db.sh invariants` evaluates `INV-STOCK` from SQL; `db.sh locks` shows waiters on the inventory row.

## Reversibility

HIGH. The strategy is one interface (`CheckoutStrategy`); replacing the decrement with C, D or E touches one class and its tests. Data and schema are unchanged.

## Evidence

- Tests: AtomicCheckoutTest (14: ten shoppers and stock three give exactly three reservations and seven `out_of_stock`; events sum to -3; qty-2 cases), UnsafeCheckoutTest (6: oversell, CHECK constraints do not stop it, lost updates, correct without concurrency, duplicate key double decrement versus atomic), PhoneRushApiTest (burst over HTTP). PREDICTED, not run.
- Scenarios: S02-01 (healthy sale), S02-03 (baseline on 20203 versus atomic on 20201; probabilistic without the gap, [17 section 8 item 25](../17-VERIFICATION.md)).
- Pending: no dedicated check ID; first run of S02-03 and `db.sh invariants` is the experiment.

## Migration trigger

Reverse or extend when: a measured per-SKU ceiling is below the demand (then evaluate bucketed counters or an admission queue in front, [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) D-19); orders span several SKUs (then ordered row locking); the database changes to one that evaluates `WHERE` differently after a lock wait (re-run S02-01/03).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 protecting an invariant, D-05 isolation), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Known limitations: 17 section 8 items 18, 25, 31 ([17-VERIFICATION.md](../17-VERIFICATION.md))
