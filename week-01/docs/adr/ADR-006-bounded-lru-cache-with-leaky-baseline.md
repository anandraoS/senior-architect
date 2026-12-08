# ADR-006: Bounded LRU recommendation cache, with an intentionally leaky baseline

## Status

- Decision status: ACCEPTED for Week 01.
- Evidence status: GENERATED / NOT EXECUTED. Heap figures quoted here are PREDICTIONS from simple multiplication, not measurements.
- Decided: 2026-12-07 (generation date).
- Related: [ADR-004](ADR-004-immutable-snapshot-copy-on-write.md), [ADR-007](ADR-007-g1-default-with-zgc-comparison.md), [ADR-011](ADR-011-loopback-binding-token-admin-lab-endpoints.md).

## Context

### Business context

Recommendations are expensive to compute (a pass over the whole catalogue per customer) and are requested repeatedly, so they are cached. An unbounded cache keyed partly by a client-controlled value is the classic "works for a week, then falls over" outage: heap fills, GC gets slower, the process dies with `OutOfMemoryError`. The lab reproduces that failure safely and demonstrates the fix (scenario S01-01).

### Functional requirements

- Cache key `version|customerId|limit|session`. The catalogue version prevents stale lists after an import; the caller-supplied `session` (validated as 1-64 characters of `[A-Za-z0-9_-]`) is the deliberate leak trigger: many distinct sessions give many distinct keys.
- `GET /cache/stats` exposes mode, hits, misses, evictions, size and bound.
- `POST /admin/cache/clear` resets the cache and its counters.
- Entries carry a byte padding (`booknest.cache.padding-bytes`, default 65536) to make each entry heavy enough that a leak is visible with a few thousand requests.

### Non-functional requirements

- Hard upper bound on the number of entries in production mode (`booknest.cache.max-entries`, default 500).
- Thread-safe; the bound must hold under concurrent puts (`RecommendationCacheTest.concurrentPutsNeverExceedTheBound`).
- Predictable eviction: least recently used.
- The flawed baseline must not be reachable by accident: it needs `booknest.cache.mode=leaky` and `booknest.lab.enabled=true`, otherwise start-up fails (`CacheConfig`).

### Constraints

- No external cache (no Redis, no containers; ADR-013).
- No third-party libraries beyond the Boot starters.
- Identical business behaviour in both modes: same keys, same values, same API; only retention differs.

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. `BoundedRecommendationCache`: access-ordered `LinkedHashMap` with `removeEldestEntry`, every operation `synchronized` | Yes (chosen) | Simple, exact bound, O(1) critical sections, teachable. |
| B. `LeakyRecommendationCache`: unbounded `HashMap` | Yes, as baseline only | Used to demonstrate and measure the leak. Selectable only in lab mode. Rejected as production behaviour. |
| C. Caffeine (W-TinyLFU, TTL, weigher by bytes, stats) | Yes | Better hit ratios and byte-based bounds; rejected for Week 01 because it adds a dependency and hides the structure; named as the production choice in the documents and re-examined in Week 13. |
| D. Time-to-live expiry only | Yes | Rejected: a TTL bounds age, not size; a burst of distinct keys inside the TTL window still exhausts the heap. |
| E. `SoftReference` values | Weak | Rejected: eviction timing is GC-driven and non-deterministic, which makes tests and scenario assertions unreliable and shifts pressure onto the collector (see ADR-007). |
| F. Remove `session` from the key (fix the root cause) | Yes | Not rejected: recommended as the second half of the fix (S01-01 "Fix" line). The code keeps `session` in the key on purpose, because the leak trigger is the lesson. |
| G. Shared cache (Redis) | Yes | Rejected for Week 01 (needs a container); relevant when there are several replicas (Week 13, Week 15). |
| H. No cache | Yes | Rejected: every request would recompute the top-N over the whole catalogue (O(N log limit)). Valid as a measured comparison variant: the `padding-bytes` and `max-entries` properties let a learner approximate it by setting `max-entries=1`. |

## Decision

Production mode uses `BoundedRecommendationCache` (default maximum 500 entries, LRU). `LeakyRecommendationCache` exists only as a flawed baseline for S01-01 and is blocked unless lab mode is also enabled. The cache key keeps the caller's `session`. Keep both implementations behind the `RecommendationCache` interface so that the scenario compares the same service code under both.

## Consequences

### Benefits

- Maximum retained cache payload is bounded: 500 entries x 64 KiB padding is about 31 MiB (ESTIMATE from multiplication; excludes per-entry overhead), independent of traffic.
- Eviction counts and size are observable at `/cache/stats`, giving scenario assertions a direct, non-heap signal.
- The leak is reproducible and bounded in time: 3,000 distinct sessions x 64 KiB is about 188 MiB (PREDICTED), safely below the 512 MiB heap used by the scenario.

### Costs

- One monitor guards the whole cache. Critical sections are O(1) (hash lookup and linked-list relink), so contention is negligible at lab rates; at many cores a striped or Caffeine-style cache would be better (UNVERIFIED, discussed in [18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md) CMP-04).
- Bounded by count, not bytes: entry size is padding plus payload; a larger `padding-bytes` multiplies memory. OPEN hazard ([17-VERIFICATION.md](../17-VERIFICATION.md) section 8 item 39): `padding-bytes` may reach 1 MiB and `max-entries` has no upper bound, so 500 entries x 1 MiB is about 500 MiB (ESTIMATE from multiplication), enough to exhaust a 512 MiB heap through configuration alone; nothing checks the product.
- No stampede protection (OPEN, item 40): two concurrent misses for the same key both compute and both put.
- Old-version entries linger until evicted.

### Risks

- With low reuse (many sessions, few repeats) the bounded cache has a poor hit ratio and the recommendation path degrades to compute-per-request (see [19-CAPACITY-PLANNING.md](../19-CAPACITY-PLANNING.md) section 6.2 for the ILLUSTRATIVE LRU hit-ratio estimate).
- Operators may enable the leaky mode in a shared environment; mitigated by the lab-mode requirement and loopback binding (ADR-011).

### Failure modes

- Leaky mode: `OutOfMemoryError` after enough distinct sessions; heap-after-GC rises linearly (the S01-01 evidence).
- Bounded mode with a misconfigured `max-entries` of 1: near-zero hit ratio, high CPU on the recommendation path.
- Bounded mode with a huge `max-entries`: the bound exists but is larger than the heap can hold; behaves like a leak.

### Operational burden

Low. Alert on heap-after-GC trend and on cache size reaching its bound together with a falling hit ratio; both are visible from `/cache/stats` and actuator metrics.

## Reversibility and migration trigger

- Reversibility: HIGH. `CacheConfig` selects the implementation; `RecommendationCache` is a four-method interface.
- Migration triggers: hit ratio below target at the bound that fits the heap (move to byte-weighted Caffeine with TTL); more than one replica (shared cache, with the stampede and outage multipliers from [CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) section 5); a requirement for coalescing concurrent misses.
- Path details: [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 5 (path M-D).

## Evidence or pending experiment

- Scenario S01-01 (3,000 unique sessions, 4 users, heap 512m): asserts leaky size at least 2900 (PREDICTED), bounded size at most 500, bounded evictions at least 2400 (PREDICTED), and that the leaky phase retains at least 50 MiB more heap after a forced GC than the bounded phase (PREDICTED).
- Tests: `RecommendationCacheTest` (8 tests: LRU order, recency refresh, statistics, clear, constructor guard, leak growth, concurrent bound, configuration guard) and `RecommendationServiceTest` (9 tests). PREDICTED to pass, not run.
- Checks: C-06 (actuator metric JSON used by `heap_used_mib`), C-10 (metric names).
- Pending experiment: byte-weighted bound and stampede behaviour are not demonstrated in Week 01 (Week 13).
