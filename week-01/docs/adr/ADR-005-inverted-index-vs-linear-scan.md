# ADR-005: Inverted index (sorted posting lists) for production search, linear scan kept as a lab-only baseline

## Status

- Decision status: ACCEPTED for Week 01.
- Evidence status: GENERATED / NOT EXECUTED. The speed-up is a PREDICTION; the equivalence property is covered by tests that have not been run.
- Decided: 2026-12-07 (generation date).
- Related: [ADR-004](ADR-004-immutable-snapshot-copy-on-write.md), [ADR-008](ADR-008-jfr-as-the-profiler.md), [ADR-009](ADR-009-hand-written-timing-harness-vs-jmh.md).

## Context

### Business context

Search is the busiest endpoint of the bookstore. Customers type one to three words and expect a page of matching books ordered by rating. The linear implementation is correct but burns CPU and allocates garbage on every request, so throughput collapses long before network or storage would matter (scenario S01-04). The lab needs the slow version to exist so that a profile can find it, and the fast version to prove the fix, with identical business results.

### Functional requirements

- Free-text query: every token must appear in the title or author (`Tokens.textOf`); optional genre filter; paging (`limit` 1..100, `offset` 0..10,000).
- Ordering is rating descending, then id ascending, shared by all engines (`SearchOrdering`).
- Empty query matches every book.
- Both engines return exactly the same `total` and the same ordered page for every input.

### Non-functional requirements

- Selective queries must cost far less than a catalogue scan (PREDICTED order of magnitude; see CMP-03 in [18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md)).
- Index build cost is paid once per snapshot, not per query.
- Production traffic must always use the indexed engine; the linear engine and the `?engine=` override exist only in lab mode (ADR-011).

### Constraints

- No external search library or service (ADR-003, ADR-013, generate-do-not-install).
- One tokenizer (`Tokens`: maximal runs of ASCII letters and digits, lower-cased) shared by index build, query parsing and linear scan; this is what makes equivalence a code property.
- Index lives inside the immutable `CatalogSnapshot` (ADR-004): `Map<String,int[]>` from token to ascending book positions.

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Inverted index with sorted `int[]` posting lists, intersected smallest-first by two-pointer merge | Yes (chosen) | Simple, allocation-light, exact; cost proportional to posting-list lengths, not catalogue size. |
| B. Linear scan with per-book re-tokenisation (`LinearBookSearch`) | Yes, as baseline only | Correct and trivial, O(N x text length) per query plus a token list per book. Kept deliberately as the flawed baseline for S01-04 and as the equivalence oracle for S01-07 and `SearchEquivalenceTest`. Not reachable without lab mode. |
| C. Linear scan with pre-tokenised books (token sets cached per book) | Yes | Rejected: still O(N) per query; hides the lesson that an algorithmic change, not caching, is the fix. |
| D. Embedded search library (Lucene) | Yes | Rejected for Week 01: dependency weight, hides the structure the lab teaches; considered at Week 13 together with PostgreSQL full-text and OpenSearch. |
| E. Relational `LIKE` or full-text query | Yes | Rejected: needs a database (ADR-003); compared in Week 13. |
| F. Trie or n-gram index | Yes | Rejected: prefix and fuzzy search are not requirements; more memory for no stated benefit. |
| G. Regular-expression matching per book | Weak | Rejected: slower than C and harder to keep equivalent to the shared tokenizer. |

## Decision

Production search uses `IndexedBookSearch`: look up the posting list of each distinct query token, sort the lists by length, intersect from the smallest, then filter by genre and order and page the m matches with `SearchOrdering.page` (O(m log m)). `LinearBookSearch` remains in the code base as a clearly labelled flawed baseline, reachable only with `booknest.lab.enabled=true` and `?engine=linear`. `SearchEngines` exposes both; `BookController` refuses the override outside lab mode (HTTP 400).

## Consequences

### Benefits

- Selective queries touch only their posting lists. Cost model: sum of list lengths for the intersections plus O(m log m) ordering.
- Equivalence is enforced by a single tokenizer and a single ordering rule, and verified twice: offline (`SearchEquivalenceTest`, 8 tests) and over HTTP (S01-07, 14 queries).
- The baseline gives a real profile to analyse (`LinearBookSearch.search` and `Tokens.of` frames in JFR, S01-04).

### Costs

- Memory for the index (ESTIMATE: well under 1 MiB for 10,000 books because the synthetic vocabulary is small; grows with distinct tokens and with total token occurrences) and O(N) build time per snapshot.
- Two code paths to keep equivalent; any change to `Tokens` or `SearchOrdering` affects both.

### Risks

- A query with a very common token ("the" appears in roughly three of four title templates, ILLUSTRATIVE) or an empty query matches most of the catalogue, so the indexed engine degrades to a full pass plus a sort of the matches; the speed-up is not universal (see counterexamples in CMP-03).
- ASCII-only tokenisation: non-ASCII letters are separators. Acceptable for the synthetic data, not for a real multilingual catalogue.
- The lab-only override is a security-relevant switch; see ADR-011.

### Failure modes

- Divergence between engines after a change to the tokenizer or ordering: S01-07 and `SearchEquivalenceTest` fail with the first differing query.
- Heavy queries at high concurrency allocate large match lists (m up to N): a source of GC pressure not removed by the index.

### Operational burden

Low. No index maintenance beyond rebuild on import. Monitor query latency per query class; alert on mismatch if a shadow comparison is ever added.

## Reversibility and migration trigger

- Reversibility: HIGH. `BookSearch` is a one-method interface; the engine is selected in `BookController`.
- Migration triggers to an external engine: catalogue beyond what fits comfortably in the heap; need for stemming, fuzzy match, relevance scoring or multilingual analysis; frequent incremental updates (ADR-004 rebuild cost); more than one replica needing consistent search.
- Shadow-compare strategy (dark launch) is described in [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 7, path M-C.

## Evidence or pending experiment

- Scenarios: S01-04 (CPU hotspot, JFR, linear versus indexed), S01-07 (identical results for 14 queries over HTTP).
- Tests: `SearchEquivalenceTest` (8), `BookNestApiTest` (search and paging). PREDICTED to pass, not run.
- Checks: C-05 (the `jfr print` layout parsed by `scripts/jfr-hotspots.sh`), C-02 (JSON output shape the equivalence script reads).
- Pending experiment: the throughput ratio. The assertion in S01-04 is only "indexed throughput is greater than or equal to linear throughput"; the ratio itself is a blank result in [18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md) section 4.
