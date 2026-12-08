# ADR-008: HikariCP sized from the database and the hold time, with every wait bounded

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. Every number is an ASSUMPTION or PREDICTED value; Hikari 7 property handling and the metric names are UNVERIFIED (checks C-05, C-07, C-13; 17 section 8 items 28 and 29).
- Date: 2026-12-07 (generation date).
- Related: [ADR-009](ADR-009-platform-threads-default-virtual-threads-switch.md), [ADR-010](ADR-010-bounded-admission-lanes.md), [ADR-011](ADR-011-deadlines-and-cancellation.md), [ADR-012](ADR-012-compose-postgresql-with-tests-against-it.md).

## Context

### Business context

The database connection is the scarcest resource in the service. Each reservation, cart write and product read needs one for the duration of its statements. If requests are allowed to wait for connections without limit, a slow query turns into a pile-up, then into timeouts and retries that make the pile bigger. The business wants fast, honest refusals during overload and quick recovery afterwards.

### Functional requirements

- A request that cannot obtain a connection within a short time answers 503 `db_busy` with `Retry-After: 1`.
- A statement that runs too long is cancelled and answers 504 `deadline_exceeded` (ADR-011).
- The pool size is changeable per run (`start.sh --pool N`) so that S02-06 can sweep 2, 5 and 10 and S02-05 and S02-08 can use 2.
- `/admin/stats` reports pool gauges: active, idle, pending, total, max.

### Non-functional requirements

- Little's Law bound: a pool of N connections with mean hold time W seconds serves at most N / W transactions per second, whatever the number of threads. With N = 10 and W = 20 ms the bound is 500 per second; with N = 2 and W = 200 ms it is 10 per second (both ASSUMPTION, ILLUSTRATIVE). `LittleLaw --pool N --hold-ms M` prints the same arithmetic.
- Total connections across all instances must stay below the database limit with headroom: `sum(instance pools) + tests + admin sessions < max_connections`. The Compose database sets `max_connections=100`; PostgreSQL also keeps `superuser_reserved_connections` (default 3, ASSUMPTION unchanged).
- Bounded waits everywhere: no thread waits forever.

### Constraints

- Hikari is provided by `spring-boot-starter-jdbc`; one `DataSource` per JVM; the expiry worker shares the pool (it is not behind an admission lane, [17 section 8 item 26](../17-VERIFICATION.md)).
- Local machine, one Postgres container limited to 512 MiB.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Fixed pool of 10 (`maximum-pool-size=10`, `minimum-idle=10`), connection timeout 1000 ms, query timeout 2 s, transaction timeouts 5 s and 10 s (chosen) | Yes | Small, fixed pool (no resize churn); bounded waits; simple budget; override per run for experiments. |
| B. Larger pool (50 or 100) "to be safe" | Yes, but risky | More concurrent statements on the same CPU, locks and memory can lengthen W and reduce throughput; hides slow queries; consumes the database connection budget. A bigger pool can make saturation worse, not better. |
| C. Smaller dynamic pool (`minimum-idle` below max, idle eviction) | Yes | Saves idle connections; adds connect latency during bursts; no benefit on a lab database. |
| D. Long connection timeout (Hikari default 30 s) | Yes | Requests queue invisibly; at 100 requests per second a 30 s wait means thousands of parked threads. Rejected. |
| E. External pooler (PgBouncer) in front | Yes, later | Appropriate when many replicas multiply connections; adds a component and transaction-pooling constraints (prepared statements, session state). Capacity weeks. |
| F. Pool size from a formula such as `cores * 2 + spindles` | Heuristic | A starting point from pool-sizing folklore, not a law; must be validated by measurement. Not applied mechanically. |

Selection criteria: worst-case behaviour under saturation, budget across instances, ease of running pool experiments, diagnosability.

## Decision

`application.properties`: `maximum-pool-size=10`, `minimum-idle=10`, `connection-timeout=1000` (ms), `initialization-fail-timeout=10000`, `pool-name=phonerush`, `spring.jdbc.template.query-timeout=2s`. Checkout and expiry transactions have a 5 s timeout, the read-only hold transaction 10 s (ADR-011). Admission lanes (4 plus 4 permits, ADR-010) keep the number of concurrent database users at or below 8, leaving 2 connections for the worker, admin calls and statistics. `start.sh --pool N` sets BOTH maximum and minimum idle through environment variables (1..100).

## Rejected alternatives and reasons

- B and D: both convert overload into latency instead of explicit failure. A large pool is sometimes correct when the database has the cores to match; the claim here is only that size must come from measured hold time and database capacity, not from fear.
- C: no gain for the lab; adds noise to S02-06.
- E, F: later weeks / heuristics, not decisions.

## Consequences

### Positive

- Saturation is visible and bounded: with pool 2 and two long holds, a third read gets 503 `db_busy` within about the connection timeout (PoolExhaustionTest, PREDICTED).
- `pending` and `active` gauges explain the symptom ("many waiting threads, few active connections") without a debugger.
- The connection budget is simple arithmetic: two app instances (normal and baseline) at 10 each plus one test pool of 10 is 30 of 100 (ASSUMPTION); AbstractPhoneRushTest caps tests at two pools at once.

### Negative

- 1000 ms is aggressive for a production WAN database; a cold start or a failover could produce a burst of `db_busy`. It is a lab value (ASSUMPTION), not advice.
- `minimum-idle=10` pins ten connections for the life of the JVM even when idle.
- Item 28 ([17 section 8 item 28](../17-VERIFICATION.md), OPEN): `minimum-idle=10` above `maximum-pool-size` (for `--pool 2` without the script) relies on Hikari reducing minimum idle to the maximum; `start.sh --pool` sets both so the script path never relies on it, but a manual override of only the maximum does. Behaviour in Hikari 7 is UNVERIFIED.
- The expiry worker and admin endpoints compete with requests for the same ten connections.

## Risks and failure modes

- Pool smaller than lane permits (`--pool 2` with 4 plus 4 permits): the lanes admit more callers than there are connections, so the visible rejection is `db_busy`, not `admission_rejected` (intended for S02-08).
- `initialization-fail-timeout=10000`: the application fails to start if the database is unreachable for 10 s; a missing password gives an authentication failure at first connection.
- Replica multiplication: eight instances at 10 each is 80 of 100, leaving little for administration, migrations or a worker pool (CAPACITY_MODEL section 4 explains the budget); autoscaling without a pooler can exhaust connections exactly at peak.
- Timeout stacking: connection wait 1 s, statement 2 s, transaction 5 s; a request can legitimately take about 1 s + 5 s in the worst case unless the request deadline is shorter (ADR-011).

## Operational burden

Moderate. Someone must own the budget table, review pool changes together with the database limit, and watch `hikaricp.connections.*` (metric names UNVERIFIED, C-05) and `pg_stat_activity` (`db.sh activity`).

## Reversibility

HIGH. All values are properties or flags; the experiment path is the same as the production tuning path.

## Evidence

- Tests: PoolExhaustionTest (3: a third read gets 503 `db_busy`; recovery after holds; a reserve during exhaustion gets 503 and leaves stock untouched), DeadlineCancellationTest (`moreCancellationsThanThePoolSizeNeverLeakAConnection`). PREDICTED, not run.
- Scenarios: S02-05 (pool 2, 50 users on `/lab/hold?ms=200`, ceiling 10 per second), S02-06 (pool 2, 5, 10), S02-08 (pool saturation, `db_busy`, `pg_stat_activity`, recovery).
- Pending checks: C-05 (Hikari metric names), C-07 (query timeout accepted), C-13 (Hikari timeout maps to a connection-unavailable exception), C-10 (`pg_stat_activity` columns).

## Migration trigger

Change when: measured W or p99 shows the pool, not the database, limits throughput and the database has idle CPU (raise N gradually); total connections approach 70 percent of `max_connections` (add a pooler or reduce replicas); connection wait time (`pending`) is non-zero in steady state (find the slow statement first).

## Links

- [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (section 3 Little's Law, section 4 connection budget), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md)
- [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../19-CAPACITY-PLANNING.md](../19-CAPACITY-PLANNING.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: 17 section 8 items 26, 28, 29 ([17-VERIFICATION.md](../17-VERIFICATION.md))
