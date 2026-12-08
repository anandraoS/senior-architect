# 15 - Leadership Practice (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. All people, teams, tickets, durations and costs in this document are fictional or ILLUSTRATIVE. Estimates are labelled ESTIMATE; no measurement from the lab exists yet. Nothing here is a claim about a real organisation.

Purpose: Week 01 teaches JVM performance, but a technical lead is paid to turn that knowledge into decisions other people accept. This document practises the non-code half: stakeholder discussion, requirement clarification, ADR defence, delegation to a team of ten, risk management, estimation, code review and incident communication, all anchored to BookNest facts (10,000 synthetic books, 100 synthetic customers, bounded versus leaky recommendation cache, linear versus indexed search, admin CSV import, JFR, scenarios S01-01 to S01-10, ADR-001 to ADR-013).

Related: [13-QUESTIONS.md](13-QUESTIONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [adr/README.md](adr/README.md), [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [12-SECURITY.md](12-SECURITY.md).

Fictional cast used below: Priya (product owner), Marcus (head of engineering), Lena (security officer), Tomasz (on-call SRE), Ines (catalogue administrator), Omar (finance partner), and a team of ten engineers named by role: E1 to E10.

## 1. Stakeholder map

| Stakeholder | Cares about | Typical worry | What they need from you | How to talk to them |
|---|---|---|---|---|
| Priya, product owner | Search quality, sale-day revenue, release dates | "Search felt slow last sale" | A plain statement of risk, options with dates, a recommendation | Outcomes first (users, minutes of delay), then options, then cost; no JVM jargon unless asked |
| Marcus, head of engineering | Delivery predictability, team load, operational risk | Surprises, unplanned work, hero culture | Clear scope, estimate with range, risks with owners | One page: decision needed, by when, consequence of delay |
| Lena, security officer | Data exposure, abuse, auditability | Admin endpoints, heap dumps, tokens in environment | Threat model, controls with tests, residual risks stated | Show the tests (`SecureDefaultsApiTest`, 7 tests), the limits, and what you do not claim |
| Tomasz, on-call SRE | Pager noise, diagnosability, safe changes | "What do I do at 3 a.m.?" | Runbook, metrics, safe defaults, rollback | Decision trees, copyable commands, thresholds with reasons ([08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)) |
| Ines, catalogue administrator | Uploading spreadsheets without losing work | Bad rows blocking good rows, duplicates | Clear error reports, safe re-upload | Show the import report (accepted, rejected, first ten errors) and idempotent re-send |
| Omar, finance partner | Cost and predictability | Scaling bill | Cost drivers and a worksheet, not a promise | Structure from [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section 8; ranges and assumptions |
| Customers (via support) | Fast, consistent search | Different results on refresh | Reliability, consistency | Support talking points; SLO in plain words |
| The team (E1 to E10) | Clarity, growth, fair workload | Unclear ownership, review bottlenecks | Interfaces, definition of done, review capacity | Written working agreement (section 11) |

## 2. Stakeholder discussions (worked dialogues)

Each dialogue shows the stance, the evidence you bring and the wording to avoid. All numbers are ILLUSTRATIVE unless tagged otherwise.

### 2.1 "Search is slow on sale days. Buy bigger servers."

Priya: "Last sale the search page stalled. Can we just add servers before the next one?"

Lead: "We can, but I want to check what we would be buying. In our profiling lab the slow path is one algorithm: the old search re-reads and splits every book's title and author for every query. More servers would run the same waste more times. The fix is a few hundred lines and is already built and tested to return identical results; what we still need is a measurement under sale-like traffic. I can give you three options by Friday: do nothing, switch the engine, switch the engine plus a second server. Each comes with a risk and a cost range."

Evidence to bring: S01-04 method (CPU samples by Java Flight Recorder; result table blank until run), `SearchEquivalenceTest` (8 tests) and S01-07 for equivalence, Little's Law arithmetic in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).

Avoid: promising a speed-up factor; saying "it is a JVM problem".

### 2.2 "Cache everything so it is fast."

Marcus: "The recommendations cache works. Let us cache search results too."

Lead: "A cache is a promise about memory. Today the recommendation key contains a client-supplied session label, and the flawed baseline shows what happens when that is unbounded: about 3,000 sessions hold about 187 MiB (PREDICTED). The search query is free text up to 100 characters, so its key space is even larger. I will agree to a search cache if it is bounded by entries and bytes, has a time limit, publishes size, evictions and hit ratio, and has a kill switch. Otherwise we trade a CPU problem for an out-of-memory problem."

Evidence: S01-01, `BoundedRecommendationCache`, [adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md).

### 2.3 "Let partners upload the catalogue themselves."

Ines: "Partners keep emailing me spreadsheets. Can they call the import directly?"

Lead: "Not with what exists. The import is protected by one shared token, there is no identity or audit trail, and the token sits in the process environment. For a partner endpoint we need per-partner credentials, an audit log, rate limits, a staging step before the catalogue changes, and an asynchronous job so a large file does not use a request thread. I can scope that as a separate piece of work. Meanwhile you keep your safe path: bad rows are rejected with reasons, good rows are accepted, and re-sending a file changes nothing."

Evidence: `AdminAuth`, `CsvImporter`, S01-10, [12-SECURITY.md](12-SECURITY.md).

### 2.4 "We do not have time for profiling; just tune the flags."

Marcus: "Can someone try the newer collector and see if the spikes go away?"

Lead: "We can try, and I would like to do it in an order that cannot mislead us. First confirm the spikes are garbage collection pauses by checking the GC log against the spike times. If they are not, a collector change is wasted work. If they are, we run the same load on one canary with each setting and compare pause maximum, throughput and CPU. The comparison script and the logging are already in the repository (S01-03); the time cost is about an afternoon, and the result goes into a table, not into folklore."

Evidence: S01-03, `scripts/gc-compare.sh`, [adr/ADR-007-g1-default-with-zgc-comparison.md](adr/ADR-007-g1-default-with-zgc-comparison.md).

### 2.5 "Can we enable the heap dump endpoint? It would help debugging."

Lena: "I saw an actuator heap dump enabled in another team's service."

Lead: "We keep it off. A heap dump contains everything in memory. We expose only health and metrics, and a test fails if `env`, `heapdump`, `threaddump` or `beans` become reachable. For diagnosis we capture dumps from the host with a tool that requires operating-system access, to a protected location, with retention and access logging."

Evidence: `SecureDefaultsApiTest.sensitiveActuatorEndpointsAreNotExposed`.

## 3. Requirement clarification

A requirement is clear when it has a number, a trigger and an owner. Questions to ask before building (with the design consequence in BookNest terms):

| Area | Question | Why it matters / what changes |
|---|---|---|
| Load | How many search requests per second on a normal day, on a peak day, in a 10-second burst? | Decides whether the single JVM suffices; Little's Law L = lambda x W gives in-flight requests; see doc 19 |
| Latency | What p95 and p99 are acceptable for search and for recommendations? | Chooses algorithm and GC strategy; p99 needs open-model load tests |
| Freshness | After an import, how soon must search show new books? | Snapshot swap is immediate in one process; replicas need a refresh protocol |
| Consistency | Must two users see identical results at the same moment? | Forces shared state once there is more than one replica |
| Data size | How many books in a year? Maximum? | The code caps at 200,000 books and 50,000 rows per import; heap sizing follows |
| Import | Who imports, how often, how large, what happens to bad rows? | Synchronous versus job; rejection policy; audit |
| Availability | What downtime per month is acceptable? Is restarting (losing in-memory imports) acceptable? | Durable store versus in-memory |
| Security | What data is in the catalogue? Who may import? | Admin model, audit, retention of dumps and recordings |
| Recommendations | Does personalisation need the session label? | Removing it from the key removes the leak surface |
| Cost | What budget and what growth? | Replica count and cache decisions |
| Operations | Who is on call? What can they safely do? | Runbooks, metrics, safe defaults |

Technique: restate the requirement as a testable sentence ("search p95 below 100 ms at 200 requests per second for a 10,000-book catalogue, identical results across engines") and attach the test or scenario that will check it, as the acceptance matrix in [01-REQUIREMENTS.md](01-REQUIREMENTS.md) does. When stakeholders disagree, write both numbers down and ask what decision changes between them; if none, take the cheaper.

## 4. ADR defence

An architecture decision record is a contract with your future self and your reviewers. Defending one means showing the options considered, the criteria, the evidence status and the conditions that reverse it.

### 4.1 Five-minute defence structure

1. Context (30 s): the business need and constraint in one sentence.
2. Options (60 s): at least two real alternatives, including the one you rejected and why.
3. Decision (30 s): what you chose and the selection criteria in order.
4. Evidence (60 s): what supports it and what is still only a prediction.
5. Consequences (60 s): cost, risk, operational burden, what you gave up.
6. Reversal (60 s): measurable triggers that would make you change it, and the cost of changing.

### 4.2 One-line defence and reversal trigger per ADR

| ADR | Decision | One-line defence | Reversal trigger |
|---|---|---|---|
| [001](adr/ADR-001-java-21-lts.md) | Java 21 LTS | Long-term support, virtual threads and generational ZGC are available, and it is the installed toolchain | A required library or platform needs a newer LTS; flags in scripts change (generational ZGC flags differ in later JDKs, verify) |
| [002](adr/ADR-002-spring-boot-4-spring-mvc.md) | Spring Boot 4 with Spring MVC | The curriculum targets Boot 4; MVC fits a CPU-bound, in-memory workload and allows a virtual-thread switch | Check C-01 or C-15 fails on the Mac (fall back to the newest stable line), or a non-blocking dependency appears |
| [003](adr/ADR-003-in-memory-catalogue-no-database.md) | In-memory catalogue | The subject is JVM behaviour; a database moves the costs elsewhere | Second replica, durability, more than 200,000 books, concurrent writers |
| [004](adr/ADR-004-immutable-snapshot-copy-on-write.md) | Immutable snapshot, one volatile reference | Lock-free consistent reads; simple reasoning | Imports become frequent or large enough that O(N) rebuild or transient double memory hurts |
| [005](adr/ADR-005-inverted-index-vs-linear-scan.md) | Inverted index | Removes the O(N x text) per-request waste at low complexity | Need for prefix, fuzzy, relevance or catalogue growth beyond one heap |
| [006](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md) | Bounded LRU plus a lab-only leaky baseline | Bound memory by construction; make the failure reproducible | Need weight-based bounds, TTL, stampede protection: adopt a library cache |
| [007](adr/ADR-007-g1-default-with-zgc-comparison.md) | G1 default, compare ZGC | Default until evidence says otherwise | Measured GC-pause-caused tail-latency violation, large heap |
| [008](adr/ADR-008-jfr-as-the-profiler.md) | JFR | Built into the JDK, low overhead, nothing to install | Need native frames or wall-clock profiling: add a sampling profiler |
| [009](adr/ADR-009-hand-written-timing-harness-vs-jmh.md) | Hand-written timing harness | Large effect sizes need only indicative numbers | Any decision on a small ratio or a CI regression gate |
| [010](adr/ADR-010-custom-load-generator-vs-k6-jmeter.md) | Custom load generator | Open model with intended-time latency and a loopback guard, no installs | Multi-step scripted flows, HTTP/2, distributed load, reporting needs |
| [011](adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md) | Loopback binding, token admin, lab endpoints | Threat model is local; controls are layered and tested | Any non-loopback exposure, second user, real data |
| [012](adr/ADR-012-shell-scripts-maven-wrapper-bootstrap.md) | Shell scripts, wrapper generated on the Mac | Text-only generation cannot fabricate binary wrapper files | Wrapper generated and committed; scripts grow beyond maintainability |
| [013](adr/ADR-013-no-containers-in-week-01.md) | No containers | Isolate JVM lessons from container effects | Memory-limit or orchestration lessons begin |

### 4.3 Handling hostile review

- Concede true points quickly ("a shared static token has no identity: agreed") and move to scope ("that is why it is loopback-only and not for production").
- Separate facts from predictions out loud: "that number is PREDICTED; the table is blank until I run it".
- Turn objections into experiments: "if you think ZGC wins, here is the script and the blank table".
- Never defend a technology as universally best.

## 5. Delegation to a team of ten

Scenario (fictional): a team of ten engineers must productise the lessons of Week 01 into a service with the same behaviour on a production platform within six weeks. The lead's job is to create independent work packages with interfaces that do not require daily negotiation.

### 5.1 Work packages

| WP | Package | Role | Size ESTIMATE (person-days) | Interface / contract | Definition of done |
|---|---|---|---|---|---|
| 1 | Catalogue persistence and migration of the 10,000-book fixture | E1 backend | 8 | Repository interface returning `Book` records and a version number | Fixture loaded; counts and checksums equal `SeedCsv` output |
| 2 | Snapshot refresh by version polling | E2 backend | 5 | `CatalogStore.snapshot()` contract unchanged | Equivalence tests (SearchEquivalenceTest) pass unchanged |
| 3 | Search parity harness against a managed search option | E3 backend | 8 | `BookSearch` interface | Shadow comparison reports zero mismatches on sampled queries |
| 4 | Import as asynchronous job with staging | E4 backend | 10 | Same CSV header and validation rules | `CsvImporterTest` equivalents pass; idempotent re-run |
| 5 | Identity for admin operations | E5 security engineer | 8 | Role claim `catalog-admin` | Tests for 401 and 403; audit event per import |
| 6 | Cache policy: bounds by entries and bytes, TTL, metrics | E6 backend | 5 | `RecommendationCache` interface | Concurrency test with latch; size, evictions, hit ratio exported |
| 7 | Observability: metrics, dashboards, alerts | E7 SRE | 6 | Metric names agreed (verify C-10) | SLO dashboard; alert with runbook link |
| 8 | Load and soak testing | E8 performance engineer | 8 | Open-model scenarios; `LoadGenerator` ideas | Result tables filled with machine, JDK, runs; regressions flagged |
| 9 | Container image, JVM flags, probes | E9 platform | 6 | Memory limit and heap fraction table | Image runs with limits; OOM kill drill documented |
| 10 | Runbooks, incident drills, documentation | E10 tech writer or senior | 5 | Templates from this document | Drill executed; postmortem written |

Totals: 69 person-days ESTIMATE of work, but critical path is shorter because packages 3, 5, 6, 7 run in parallel after package 1 defines the interface. Do not divide 69 days by ten and promise 7 days; integration, review and waiting dominate (see section 7).

```mermaid
flowchart LR
    WP1["WP1 persistence"] --> WP2["WP2 snapshot refresh"]
    WP1 --> WP4["WP4 import job"]
    WP2 --> WP3["WP3 search parity"]
    WP4 --> WP5["WP5 identity"]
    WP2 --> WP6["WP6 cache policy"]
    WP6 --> WP7["WP7 observability"]
    WP3 --> WP8["WP8 load and soak"]
    WP7 --> WP8
    WP5 --> WP9["WP9 image and probes"]
    WP8 --> WP10["WP10 runbooks and drills"]
    WP9 --> WP10
```

### 5.2 Delegation rules

1. Delegate outcomes with a test, not instructions: "search results identical to the current engine on 14 sampled queries" beats "port the search".
2. Own the interface, not the implementation: write the contracts (`BookSearch`, `RecommendationCache`, `CatalogStore.snapshot()`) first and freeze them for a sprint.
3. Pair a senior with a junior on packages that touch concurrency (WP2, WP6): the snapshot and cache code are small but the failure modes are subtle.
4. Cap work in progress: at most two packages per engineer; reviews have priority over starting new work.
5. Review gates: every package needs (a) tests, (b) a note on what is not covered, (c) a metric or log that shows it working, (d) rollback instructions.
6. Check in on signals, not status: failing tests, review queue age, estimates drifting.
7. Make the lead's calendar the integration buffer: roughly 20 percent of the lead's time for reviews and unblocking is an ESTIMATE that holds up in practice for teams of this size.

### 5.3 RACI for the six weeks

| Activity | Lead | Package owner | Security | SRE | Product |
|---|---|---|---|---|---|
| Interfaces and ADRs | A, R | C | C | C | I |
| Implementation | A | R | C | C | I |
| Threat model and abuse tests | C | R | A | C | I |
| SLO and alerts | C | C | I | A, R | C |
| Release decision | A | R | C | C | R |
| Incident command | A, R | C | C | R | I |

(R responsible, A accountable, C consulted, I informed.)

## 6. Risk register

Likelihood and impact are ESTIMATE ratings on a three-level scale (L, M, H); scores are for ordering, not forecasting.

| ID | Risk | L | I | Trigger / early signal | Mitigation | Owner | Residual |
|---|---|---|---|---|---|---|---|
| R-01 | Unbounded cache from client-controlled key | M | H | Heap after GC trending up; `/cache/stats` size without plateau | Bounded cache default; no client input in keys; alert on heap-after-GC trend | E6 | L after fix |
| R-02 | CPU saturation from an O(N) search path | M | H | CPU high, throughput flat, JFR shows `Tokens.of` | Indexed engine only in production path; lab engine behind lab flag; regression equivalence tests | E3 | L |
| R-03 | Admin token leakage (environment, JFR, dump, logs) | M | H | Recording or dump shared without review | Treat `.run/` as sensitive; delete after use; real identity provider for production | E5 | M until identity exists |
| R-04 | Spring Boot 4.0.0 coordinates or packages differ from expectation | M | M | C-01 or C-15 fails on first build | Pin and verify on the Mac first; fallback to newest stable line | Lead | L |
| R-05 | Performance numbers misread (hand-written harness, closed-loop test) | H | M | A single number quoted without context | Label results; use open model; JMH for small ratios | E8 | M |
| R-06 | In-memory state lost or divergent across replicas | H (if replicated) | H | Different `catalogVersion` per replica | Do not replicate before the design change in doc 14 | Lead | L after WP1 and WP2 |
| R-07 | Import exhausts heap at the 200,000-book ceiling | L | M | Import slow; GC pauses grow | Lower ceiling or increase heap; stage imports; UNVERIFIED | E4 | M |
| R-08 | Shell scripts break on macOS bash 3.2 or JDK output differences | M | M | Check C-09 or C-05 fails | Verify on the Mac; keep scripts small; add checks | E10 | L |
| R-09 | Collector change made without evidence | M | M | Change proposed without GC log | Policy: evidence first (S01-03 method) | Lead | L |
| R-10 | Review bottleneck delays six-week plan | M | M | Reviews older than two days | Review SLA; pair on risky packages | Lead | M |
| R-11 | Heap dump or recording stored in shared location | L | H | File found outside protected store | Protected volume, retention policy, audit | E9 | L |
| R-12 | Pager fatigue from noisy memory alerts | M | M | More than two non-actionable pages a week | Alert on trends not thresholds; runbook with decision tree | E7 | L |
| R-13 | Load test run against a shared environment | L | H | Non-loopback target requested | Keep loopback guard in the generator; use an owned environment | E8 | L |
| R-14 | Container memory kill without Java error | M | M | Exit status 137, no OutOfMemoryError | Heap fraction of limit; RSS monitoring; ExitOnOutOfMemoryError | E9 | L |

Review the register weekly; close a risk only with evidence, not with a date.

## 7. Estimation

### 7.1 Principles

- An estimate is a range with assumptions, not a commitment. A commitment is chosen from the range after risks are known.
- Estimate in person-days of focused work, then convert to calendar time using a focus factor (ESTIMATE: 0.5 to 0.7 for teams with reviews, meetings and interruptions).
- Estimate the unknowns separately: work that depends on UNVERIFIED items (first build on the Mac, Boot 4 resolution) gets an explicit contingency.
- Use three points: optimistic O, most likely M, pessimistic P; expected = (O + 4M + P) / 6; spread = (P - O) / 6.

### 7.2 Worked example (ILLUSTRATIVE): WP4 import as asynchronous job

| Task | O | M | P | Expected | Note |
|---|---|---|---|---|---|
| Staging store and job skeleton | 1.5 | 2 | 4 | 2.25 | Depends on platform choice |
| Reuse `CsvImporter` unchanged | 0.5 | 1 | 1.5 | 1.00 | Pure function; low risk |
| Idempotent upsert by SKU | 1 | 2 | 4 | 2.17 | Concurrency with readers |
| Job status API and audit | 1 | 2 | 3 | 2.00 | |
| Tests (equivalents of the 15 importer tests plus job tests) | 1.5 | 2.5 | 4 | 2.58 | |
| Contingency for UNVERIFIED items | 0 | 1 | 3 | 1.17 | |
| Total | | | | 11.17 | Standard deviation about 1 day (square root of the summed variances); plan 10 to 14 person-days |

Section 5.1 lists WP4 at 10 person-days (a rounded most-likely value); the three-point expected total is 11.17. Report the range, not one rounded point.

### 7.3 Estimation traps seen in this project

1. Treating generated artefacts as done: Week 01 is GENERATED / NOT EXECUTED; first builds may reveal compatibility defects (checks C-01 to C-20). Budget verification time.
2. Estimating the happy path: negative tests were as numerous as positive ones (CSV importer has 15 tests, most of them rejection cases).
3. Ignoring warm-up and measurement time: a fair performance comparison needs repeated runs; S01 scenarios take minutes each, not seconds.
4. Underestimating review: concurrency code (snapshot swap, bounded cache) is small and expensive to review.

### 7.4 Communicating an estimate

"Most likely three weeks, range two to five. The wide end is driven by two things I have not been able to check yet: the first build on the execution machine and the search parity result. I will narrow the range after the first of them, on Thursday."

## 8. Code review

### 8.1 Checklist (what a lead looks for in a change like this)

Correctness: invariants stated and tested (identical results; cache bound; version bumps only when something is accepted); inputs validated at the boundary (length, range, media type, size); error bodies free of internals.
Concurrency: what is shared, what is immutable, what publishes; is `volatile` or a lock the single point; are lock hold times bounded (never sleep or do I/O under a lock outside a lab); are blocking calls in virtual-thread-sensitive code?
Performance: complexity stated; allocation in hot paths; unbounded growth (caches, queues, lists built from input); measured, not assumed.
Security: secrets never logged, never on command lines; defaults secure; lab features cannot be reached in default mode; token comparison constant time.
Operations: metrics and logs for new state; failure behaviour; rollback; documentation of limits.
Tests: deterministic (barriers not sleeps); negative cases; one test per rule; names that state the rule.

### 8.2 Review exercises

Each exercise gives a flawed fragment (fictional pull request) and the review comments a good reviewer writes. Comment prefixes: BLOCKER (must fix), SHOULD (fix or justify), NIT (optional), QUESTION.

Exercise 1: caching search results.

```java
private final Map<String, SearchResult> cache = new ConcurrentHashMap<>();

public SearchResult search(String q) {
    return cache.computeIfAbsent(q, key -> engine.search(snapshot(), new SearchQuery(key, null, 20, 0)));
}
```

Comments: BLOCKER the key is client input of up to 100 characters, so the map is unbounded (the leak in S01-01 again); bound by entries and bytes, add a time limit and metrics. BLOCKER entries are not tied to `catalogVersion`, so results go stale after an import; put the version in the key. SHOULD `computeIfAbsent` runs the loader inside the map's internal lock for that bin; long computations block other keys in the same bin. QUESTION: what hit ratio justifies this? Show a measurement.

Exercise 2: a non-volatile published reference.

```java
private CatalogSnapshot snapshot;

public CatalogSnapshot snapshot() { return snapshot; }

public synchronized void importCsv(String csv) { snapshot = build(csv); }
```

Comments: BLOCKER readers take no lock, so there is no happens-before edge from the writer; a reader may keep seeing an old snapshot. Make the field `volatile`. SHOULD add a test or a comment that the published object is immutable, which is what makes one volatile sufficient.

Exercise 3: naive CSV.

```java
for (String line : csv.split("\n")) {
    String[] f = line.split(",");
    books.add(new Book(next++, f[0], f[1], f[2], Genre.valueOf(f[3]), Integer.parseInt(f[4]), Integer.parseInt(f[5]), Integer.parseInt(f[6])));
}
```

Comments: BLOCKER quoted fields containing commas break; CRLF leaves `\r` in the last field; a byte-order mark corrupts the header. BLOCKER unvalidated input: one bad row throws and aborts the whole import with a 500; reject per row with a reason as `CsvImporter` does. BLOCKER no limit on rows or size. SHOULD duplicate SKU check for idempotency. NIT `Genre.valueOf` is case-sensitive.

Exercise 4: sleeping under a lock outside a lab.

```java
synchronized (this) {
    Thread.sleep(retryDelayMs);
    refresh();
}
```

Comments: BLOCKER every other caller queues behind the sleep (the S01-05 pattern); do the wait outside the lock. SHOULD note that in Java 21 a virtual thread blocked inside `synchronized` pins its carrier thread.

Exercise 5: token comparison and logging.

```java
if (!token.equals(presented)) { log.info("bad token " + presented + " expected " + token); throw new ApiException(401, "bad", "no"); }
```

Comments: BLOCKER `equals` is not constant time; use `MessageDigest.isEqual`. BLOCKER logs a presented secret and the expected secret. SHOULD check the "admin disabled" case before comparing so an empty configured token never matches an empty presented one (503 first, as `AdminAuth` does).

Exercise 6: a benchmark presented as proof.

```java
long t0 = System.nanoTime();
for (int i = 0; i < 1000; i++) { map.get(keys[i]); }
System.out.println("hashmap is " + (System.nanoTime() - t0) / 1000 + " ns per lookup");
```

Comments: BLOCKER result is unused (dead-code risk) and there is no warm-up; the claim is not evidence. SHOULD print a checksum, discard a warm-up round, repeat and report min, mean, max, or use JMH if the decision depends on the number. QUESTION: which access pattern does production use?

### 8.3 Giving and receiving review

Comment on the code, not the person; ask questions where intent is unclear; explain the failure mode in one sentence; offer a concrete alternative; separate blockers from preferences; approve quickly when blockers are resolved. As an author: state what is not tested; link the scenario or test; keep changes small (one decision per change).

## 9. Incident communication

### 9.1 Severity and roles

| Severity | Meaning (ILLUSTRATIVE) | Update cadence | Roles |
|---|---|---|---|
| SEV1 | Search or recommendations unavailable for most users, or data exposure | Every 15 minutes | Incident commander, communications lead, operations lead, scribe |
| SEV2 | Degraded latency or partial failure | Every 30 minutes | Incident commander, operations lead |
| SEV3 | Minor or contained | Hourly or at milestones | Single owner |

Incident commander decides and coordinates; does not debug. Operations lead investigates and applies mitigations. Communications lead writes updates. Scribe keeps the timeline with timestamps and actions.

### 9.2 Message templates

Initial (within the first update window):

"Status: investigating. Impact: some customers see slow search results since 14:05 (fictional time). Scope: recommendations unaffected so far. Current action: collecting thread dumps and heap data. Next update: 14:35. Owner: Tomasz (incident commander)."

Update:

"Status: identified. Cause: memory is filling because the recommendation cache holds an entry per client session label. Action: restarting one instance now to restore service, then deploying the bounded configuration. Customer impact: brief increase in response time during restart. Next update: 15:05."

Resolution:

"Status: resolved at 15:20. Impact window: 14:05 to 15:12. Cause and fix: summarised above. Follow-up: blameless postmortem on Thursday; actions listed with owners. No customer data was exposed."

Rules: say what you know, what you do not know and when you will update next; never speculate on cause in customer-facing text; avoid blame; keep internal and external versions consistent.

### 9.3 Example (fictional) incident drawn from S01-01

| Time | Event |
|---|---|
| 14:05 | Alert: heap after GC above threshold for 15 minutes (trend alert). |
| 14:09 | On-call confirms `/cache/stats` mode `leaky`, size 4,100, evictions 0 (a configuration drift put the lab cache in a non-lab environment; the guard `CacheConfig` should have refused; investigation item). |
| 14:20 | Mitigation: restart with `booknest.cache.mode=bounded`; size returns below 500. |
| 14:35 | Update sent; root cause hypothesis: configuration drift. |
| 15:12 | Normal latency restored; heap after GC flat. |
| 15:20 | Resolved. Postmortem scheduled. |

(The timeline is fictional and ILLUSTRATIVE: with the code as written the leaky mode cannot start without lab mode, which is exactly what the guard is for. The exercise is about communication and diagnosis.)

### 9.4 Blameless postmortem outline

1. Summary and impact (duration, users, business effect). 2. Timeline. 3. Detection: how long to notice, what would have caught it earlier. 4. Root cause and contributing factors (technical and process). 5. What went well. 6. Where we got lucky. 7. Actions: prevention, detection, mitigation, each with an owner and a date. 8. Lessons. More in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

## 10. Mentoring conversation prompts

For use with an engineer learning this material: "Which of today's numbers are predictions and which are measurements?", "Show me the line of code that makes this property true", "What would make you reverse this decision?", "What does this test not prove?", "If this was on fire at 3 a.m., what is the first command you run and what do you expect to see?"

## 11. Team working agreement (starter)

1. Predictions are labelled; measurements carry machine, JDK, flags, workload and number of runs.
2. No secret in source, logs, tests or command lines; recordings and dumps are sensitive.
3. Every defect fix comes with a test that fails without it.
4. Changes touching concurrency or caches need two reviewers.
5. Review turnaround within one working day; blockers explained with the failure mode.
6. Every operational feature ships with a metric and a runbook entry.
7. ADRs for decisions that are expensive to reverse; each states its reversal trigger.
8. Disagree in writing, decide with a named owner, revisit on evidence.
