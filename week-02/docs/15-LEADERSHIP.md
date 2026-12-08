# 15 - Leadership Practice (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. All people, teams, tickets, durations and costs in this document are fictional or ILLUSTRATIVE. Estimates are labelled ESTIMATE; no measurement from the lab exists yet. Nothing here is a claim about a real organisation, and nothing says that any code in this project was compiled or run.

Purpose: Week 02 teaches database-bound concurrency, but a technical lead is paid to turn that knowledge into decisions other people accept. This document practises the non-code half: stakeholder discussion, requirement clarification, ADR defence, delegation to a team of ten, risk management, estimation, code review and incident communication, all anchored to PhoneRush facts (SKU `PHONE-001` with stock 3 and ten shoppers `S001` to `S010`, atomic conditional UPDATE, idempotency key, expiry sweep, HikariCP pool of 10, two bounded admission lanes, platform versus virtual threads, scenarios S02-01 to S02-10, ADR-001 to ADR-016, known defects in 17 section 8).

Related: [13-QUESTIONS.md](13-QUESTIONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [adr/README.md](adr/README.md), [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md).

Fictional cast used below: Priya (product owner), Marcus (head of engineering), Lena (security officer), Tomasz (on-call SRE), Sunita (customer support lead), Omar (finance partner), Dev (payments integration engineer), and a team of ten engineers named by role: E1 to E10.

## 1. Stakeholder map

| Stakeholder | Cares about | Typical worry | What they need from you | How to talk to them |
|---|---|---|---|---|
| Priya, product owner | Conversion on drop day, no angry buyers, launch date | "Customers will see sold-out errors and leave" | A plain statement of what can and cannot be promised, options with dates and a recommendation | Outcomes first (buyers served, buyers refused, wording of the refusal), then options, then cost; no pool or thread jargon unless asked |
| Omar, finance partner | Revenue recognised, refunds, cost of peak capacity | Money taken for stock that is not there; a bill sized for one minute a month | A list of how money and stock can disagree, with the control for each; a cost worksheet, not a promise | Structure from [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section 8; the trade-off between provisioning and rejecting |
| Sunita, support lead | Fewer tickets, clear scripts | "Why did I get an error and my friend did not?" "I paid and got nothing" | Error codes mapped to customer words, a way to look up a reservation, a refund path | A table of codes (`out_of_stock`, `admission_rejected`, `db_busy`, `reservation_expired`) with what to tell the customer and when to escalate |
| Marcus, head of engineering | Delivery predictability, team load, operational risk | Surprises, unplanned work, a flaky drop day | Clear scope, an estimate with a range, risks with owners | One page: decision needed, by when, consequence of delay |
| Lena, security officer | Admin abuse, secrets in environment, lab code in production | Static token, passwords visible in container environment | Threat model, controls with tests, residual risks stated | Show the tests (`SecureDefaultsTest`, 9 tests; `AdminApiTest`, 8 tests; `AdminDisabledApiTest`, 3 tests), the limits (17 section 8 items 16 and 17) and what you do not claim |
| Tomasz, on-call SRE | Pager noise, diagnosability, safe changes | "What do I do at 3 a.m. when everything is 503?" | Runbook, metrics, a decision tree separating `db_busy` from `admission_rejected` from lock waits | Copyable commands (`bash scripts/db.sh activity`, `bash scripts/db.sh locks`), thresholds with reasons ([08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)) |
| Dev, payments engineer | A protocol he can implement without double charges | "What happens to my authorisation when the reservation expires?" | The confirm contract, the known gap and a proposed authorise-capture-void flow | Sequence diagrams and the line of `ConfirmService` where the gap is |
| Customers (via support) | A fair, fast, honest answer | "Did I get it or not?" | Reliability and idempotent retries | Plain-language SLO and clear states: RESERVED, CONFIRMED, EXPIRED |
| The team (E1 to E10) | Clarity, growth, fair workload | Unclear ownership, review bottlenecks | Interfaces, definition of done, review capacity | Written working agreement (section 11) |

## 2. Stakeholder discussions (worked dialogues)

Each dialogue shows the stance, the evidence you bring and the wording to avoid. All numbers are ILLUSTRATIVE unless tagged otherwise.

### 2.1 Product: "We cannot show customers a sold-out error during the drop."

Priya: "The campaign sends ten thousand people to three phones. If they see 'out of stock' the whole launch looks broken. Can we make it so nobody gets that error?"

Lead: "We can make sure nobody gets the wrong error, and we can make sure nobody pays for a phone we do not have. We cannot make seven out of ten buyers get a phone when there are three. So the work is in what they see. Three things in the design help. First, the stock is not 'sold', it is 'reserved': an unpaid reservation expires after two minutes and the unit comes back, so 'sold out' at second five can be 'available again' at minute three. Second, the system answers 'out of stock' in a few milliseconds and 'busy, try again in a second' as a different answer, so we can show different screens. Third, a repeated tap cannot take a second phone, because the retry carries the same key. What I would like from you: the wording for the three screens, a decision on the waiting list, and a decision on the reservation time. A longer hold is kinder to slow payers and worse for the people behind them."

Evidence to bring: S02-01 (ten buyers, exactly three succeed, seven get `out_of_stock`), S02-04 (expiry returns the unit), S02-02 (retry returns the same reservation), `PhoneRushApiTest.tenShoppersFillCartsThenExactlyThreeReservationsSucceedAndSevenAreOutOfStock`. All PREDICTED: nothing has been run.

Avoid: promising "no errors"; promising a response time; saying "the database is the limit".

### 2.2 Finance: "Can we simply oversell and sort it out later? It never costs more than a refund."

Omar: "Our old system oversold by a few units every drop and finance refunded them. It was cheaper than losing sales to a queue."

Lead: "That is a legitimate business choice, and it is a different system. The code I have defends the rule 'available is never below zero and the numbers always add up' with one statement in the database. If we choose to oversell, we remove that rule, and we need a backorder state, a promise date, a refund policy and a limit on how far we oversell. I want that to be a decision with an owner, not an accident. Let me show you what an accidental oversell looks like: in the flawed lab version five reservations are created for three units and the stock number no longer matches the reservations, and nothing in the database complains. Which version do you want to defend in front of an auditor?"

Evidence: S02-03 (baseline versus atomic; the race is probabilistic and reported, not asserted), `UnsafeCheckoutTest.theBaselineOversellsMoreReservationsThanStockAndBreaksReconciliation`, INV-STOCK via `bash scripts/db.sh invariants`, ADR-003.

Avoid: calling oversell a bug when finance chose it, and calling it free when support carries the cost. Offer the cost worksheet: refunds, support minutes, brand impact, all ASSUMPTION values from finance.

### 2.3 Support: "A customer says they paid and got nothing. How do I find out?"

Sunita: "Someone says the app took their money and then said the reservation expired. What do I tell them?"

Lead: "First, how the system behaves today: a reservation lasts two minutes. If the payment completes after the deadline, our confirm call answers 'reservation expired' and the phone goes to the next buyer. In the lab the payment is simulated and the system has no step that gives the money back; in a real integration that step has to exist. So today the honest answer is: look up the reservation by id, see whether it is CONFIRMED or EXPIRED, and if EXPIRED and the payment provider shows an authorisation, refund it. I am asking Dev to build the void call and a nightly list of authorised-but-expired reservations so you do not have to find them one by one. Meanwhile I would like to extend the window a little when a payment has started."

Evidence: `ConfirmService` (the payment is authorised before the guarded update), 17 section 8 item 31 (scope: no payments table), [13-QUESTIONS.md](13-QUESTIONS.md) Q30, `ExpiryTest.confirmAfterTheSweepGives409ReservationExpired`.

Avoid: pretending it cannot happen; blaming the customer's connection.

### 2.4 Engineering: "The database is slow. Raise the threads and the pool, and turn on virtual threads."

Marcus: "On the last drop we saw timeouts. A couple of other teams fixed that by switching on virtual threads and doubling the pool. Can we do the same?"

Lead: "I want to reproduce it first on a small scale. Our lab reproduces it with a pool of two and a 200-millisecond hold: ten successful calls per second at most, whatever the thread model. Virtual threads make waiting cheap, they do not make the database faster. If the timeouts were caused by connection demand above pool divided by hold time, more threads means more people waiting and a longer queue. A bigger pool can help only until the database itself is the limit, and with one hot row it is the limit almost immediately. I will give you a one-page comparison: current pool and hold time, the ceiling in requests per second, what the lanes did, and which of the three levers (shorter transactions, fewer requests reaching the database, more database) fits what we saw. The change you suggested is on the list but third."

Evidence: S02-05, S02-06, S02-07, `LittleLaw`, [13-QUESTIONS.md](13-QUESTIONS.md) Q3 and Q32, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).

Avoid: "virtual threads do not work"; they do, for other workloads.

### 2.5 Security: "The admin token is a static string and the lab endpoints have no authentication."

Lena: "I do not like a shared token, a reset endpoint and unauthenticated lab endpoints in one codebase."

Lead: "Agreed that it would not pass review for production, and the code says so. Today: everything listens on loopback only, the token is random per run and kept in a mode-600 file, the reset endpoint needs the token and an exact confirmation string, the lab controller does not exist unless the lab flag is on, and the application refuses to start with the flawed strategy or unbounded admission without it. What is missing: rate limiting on token guesses, a body size cap, a token on lab endpoints, and a real secret store. Those are in the known-defects list as OPEN items 16 and 17. For any non-loopback use I would split admin and lab into their own deployable with identity-aware access."

Evidence: `SecureDefaultsTest`, `AdminApiTest.theTokenIsNeverEchoedInAnyResponseBodyOrHeader`, ADR-013, ADR-014, [12-SECURITY.md](12-SECURITY.md).

### 2.6 On-call: "At 3 a.m. all I see is 503. Is it busy, broken or under attack?"

Tomasz: "Three different 503 bodies. Which one pages me?"

Lead: "`admission_rejected` is the system protecting itself: expected during a drop, page only if checkout rejections are sustained. `db_busy` means a request waited a second for a database connection or lost a lock race: page if it lasts more than a minute, and the first command is `bash scripts/db.sh activity` to see what the connections are doing. `deadline_exceeded` (504) means a statement or a client budget ran out: look for slow statements. The decision tree is in the runbook. What I would ask you not to do is restart: the pool recovers when the slow work ends, and a restart loses the evidence."

Evidence: [08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), S02-08, `PoolExhaustionTest`.

## 3. Requirement clarification

Ask before building. Each question has the default assumption this project took (so a missing answer does not block work) and the part of the design the answer would change.

| # | Question to the business | Default assumption in PhoneRush | What changes if the answer differs |
|---|---|---|---|
| 1 | How many units, how many buyers, how many requests in the first minute? | 3 units, 10 shoppers, at most 200 virtual users locally | Above about 1,000 reserves per second on one SKU the hot row is the limit (sharded counters, queue); see Q28 in [13-QUESTIONS.md](13-QUESTIONS.md) |
| 2 | Is overselling ever acceptable? | Never: `available >= 0` and INV-STOCK | Backorder state, promise dates, refund policy, no hard stock invariant |
| 3 | What happens to an unpaid reservation and for how long? | Expires after 120 seconds, the unit returns | Longer hold lowers conversion for others; shorter penalises slow payers; payment-in-flight extension |
| 4 | Can a shopper hold more than one unit? More than one SKU? | One active reservation per shopper and SKU; cart quantity 1 or 2; one cart line per shopper | Cross-row rules need SERIALIZABLE or explicit locking ([13-QUESTIONS.md](13-QUESTIONS.md) Q12) |
| 5 | Is "first come, first served" a promise? | No: roughly arrival order only | A ticket queue or lottery; see Q18 |
| 6 | What does the customer see for each failure? | Distinct codes: `out_of_stock` (409), `admission_rejected` and `db_busy` (503 with `Retry-After`), `deadline_exceeded` (504) | Copy, UX and support scripts |
| 7 | Do clients retry? Do they send an idempotency key? | Yes and yes (8 to 64 characters of `[A-Za-z0-9_-]`) | Without keys, retries are unsafe; the server must refuse non-idempotent retries at the gateway |
| 8 | What is the rejection budget? How many refused buyers is acceptable under overload? | Not defined; lane limits 4/8/500 ms are ASSUMPTION | Lane sizing and cost of capacity |
| 9 | Who owns the money side: authorise, capture, void, refund? | Simulated payment; no void | Payment protocol, reconciliation, a payments table |
| 10 | Is the drop one SKU or many? Regional or global? | One SKU, one database, one region | Sharding, multi-region, inventory per warehouse (Weeks 13 and 14) |
| 11 | What is the recovery objective after a database failure? | Not covered (single container) | Multi-AZ, backups, restore drills ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)) |
| 12 | Who may reset stock and read stats? | A token holder on loopback | Identity-aware admin and audit |
| 13 | How long must idempotency keys and reservations be kept? | As long as the rows; no retention job | Retention, archiving, key expiry |
| 14 | What time source is authoritative for the deadline? | The application's clock | Database time or a skew margin (ADR-006) |
| 15 | What is the target latency of a reserve call and of a read? | Not stated; the lab does not claim any | SLO, pool and lane sizing from `lambda * W` |

Turn answers into acceptance criteria (see [01-REQUIREMENTS.md](01-REQUIREMENTS.md)): for example "with stock 3 and ten simultaneous reserves, exactly three return 201 and seven return 409 `out_of_stock`, and `reconciled` is true afterwards".

## 4. ADR defence

### 4.1 Five-minute defence structure

1. Context in one sentence: the force that made a decision necessary (an invariant, a scarce resource).
2. The options considered, including the do-nothing option and the one the audience prefers.
3. The decision and the single most important reason.
4. The cost you accepted and who pays it.
5. The evidence, honestly labelled (PREDICTED, not run) and the experiment that would confirm it.
6. The condition under which you would reverse it, stated as a measurable threshold.

### 4.2 One-line defence and reversal trigger per ADR

| ADR | One-line defence | Reversal trigger |
|---|---|---|
| [001](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md) Java 21 and Boot 4 with Spring MVC | The curriculum baseline; MVC with JDBC is blocking by nature, so the thread model is a switch and a measurement, not a rewrite | C-01 fails (artifacts do not resolve), or a dependency drops Java 21 |
| [002](adr/ADR-002-real-postgresql-not-h2.md) Real PostgreSQL, not H2 | The lock, constraint and cancellation behaviour under test is PostgreSQL's | None for locking tests; H2 only for tests with no database-specific behaviour |
| [003](adr/ADR-003-atomic-conditional-update.md) Atomic conditional UPDATE | One statement enforces the single-row invariant at the smallest lock hold | A rule spanning several rows, or one SKU above the measured single-row ceiling |
| [004](adr/ADR-004-idempotency-key-with-unique-constraint.md) Idempotency key with a unique constraint | The constraint, not an `if`, makes duplicates safe under concurrency | Need to replay rejections or detect payload changes (request fingerprint) |
| [005](adr/ADR-005-cart-does-not-reserve-checkout-does.md) Cart does not reserve, checkout does | Browsing must not consume stock; only an intent to pay does | Business wants a held cart; then reservations at add-to-cart with their own expiry |
| [006](adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md) Expiry by guarded updates, injected clock | Guarded updates make confirm and sweep mutually exclusive without locks; an injected clock makes tests deterministic | Second replica with measurable skew, or boundary disputes |
| [007](adr/ADR-007-jdbcclient-and-explicit-sql.md) `JdbcClient` and explicit SQL | The hot statements are the design; an ORM would hide them | A large CRUD surface where hand-written SQL repeats |
| [008](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md) HikariCP sizing and bounded timeouts | A small fixed pool sized from `lambda * W` with a short wait protects the database | Measured database headroom allows more, or the connection budget forces a pooler |
| [009](adr/ADR-009-platform-threads-default-virtual-threads-switch.md) Platform threads default, virtual threads switch | Virtual threads do not add database capacity; keep the switch and the evidence | Measurements show virtual threads win for a workload with many slow non-database waits and no pinning |
| [010](adr/ADR-010-bounded-admission-lanes.md) Bounded admission lanes | Fast explicit rejection beats unbounded queues; checkout keeps protected capacity | Lane rejections at less than the measured database capacity (limits too low) |
| [011](adr/ADR-011-deadlines-and-cancellation.md) Deadlines and cancellation | The caller's budget bounds waiting; server-side timeouts cancel for real | Need for per-statement budget propagation (SET LOCAL from the header) for all endpoints |
| [012](adr/ADR-012-compose-postgresql-with-tests-against-it.md) Compose PostgreSQL with tests against it | One stack for tests and scenarios; zero Java test infrastructure | CI with parallel jobs, or schema pollution causing flakiness: Testcontainers |
| [013](adr/ADR-013-loopback-token-admin-lab-endpoints.md) Loopback, token admin, lab endpoints | Smallest attack surface for a local lab, with explicit limits | Any non-loopback exposure |
| [014](adr/ADR-014-per-run-random-database-passwords.md) Per-run random database passwords through the environment | No password in any committed file or command line | Shared machine, or deployment: secret store |
| [015](adr/ADR-015-payment-simulated-outside-the-transaction.md) Payment simulated outside the transaction | A slow provider must not hold a database connection | A payment protocol requiring atomicity with the database (use an outbox and saga instead) |
| [016](adr/ADR-016-schema-sql-initialisation-vs-flyway.md) `schema.sql` initialisation versus Flyway | Idempotent DDL at start is enough for a disposable lab | First deployment or any schema change on existing data: versioned migrations |

### 4.3 Handling hostile review

Rules: separate the person from the proposal; restate the objection in its strongest form before answering; answer with an experiment, not an adjective; concede honest gaps (22-DECISION-DEFENSE section 8 lists them with their 17 section 8 numbers); never claim a result you did not measure. If asked "did you run it?": "No. The code, tests and scripts were generated and statically reviewed; none was compiled or executed. Here is the check list that decides it, C-01 to C-20 in [17-VERIFICATION.md](17-VERIFICATION.md)."

## 5. Delegation to a team of ten

### 5.1 Work packages

If a team of ten built a service like PhoneRush, a plausible split follows. Person-days are ILLUSTRATIVE most-likely values, not forecasts.

| WP | Package | Owner | Interfaces | Definition of done | Person-days |
|---|---|---|---|---|---|
| WP1 | Schema, constraints, init script, roles | E1 | `db/schema.sql`, `db/init/10-roles-and-schemas.sh` | `SchemaConstraintsTest` (11) green on a real PostgreSQL; roles have least privilege | 6 |
| WP2 | Atomic checkout and unsafe baseline | E2 | `CheckoutStrategy` | `AtomicCheckoutTest` (14) and `UnsafeCheckoutTest` (6) green; INV-STOCK check in SQL | 8 |
| WP3 | Idempotency and replay semantics | E3 | `Idempotency-Key`, `reservations` | Concurrent duplicates yield one decrement; written rules for expired replay and key reuse | 5 |
| WP4 | Expiry, confirm, clock | E4 | `ExpiryService`, `ConfirmService`, `Clock` | `ExpiryTest` (10) green; boundary rules documented; skew risk recorded | 6 |
| WP5 | Pool, admission lanes, error mapping | E5 | `AdmissionGate`, `ApiExceptionHandler`, Hikari config | `AdmissionGateTest` (10), `PoolExhaustionTest` (3), `ReadLaneSheddingTest` (3) green | 7 |
| WP6 | Deadlines, cancellation, context propagation, lab endpoints | E6 | `RequestContext`, `LabController` | `DeadlineCancellationTest` (5), `RequestContextTest` (8), `LabEndpointsTest` (5) green | 6 |
| WP7 | Test harness (real PostgreSQL, barriers, mutable clock) | E7 | `scripts/test.sh`, `support/*` | One command runs all 118 tests with a loud failure when the database is down | 5 |
| WP8 | Load tools and scenarios S02-01..S02-10 | E8 | `LoadGenerator`, `FlashSaleClient`, `scenarios/` | Every scenario has asserted safety properties and reported performance | 9 |
| WP9 | Observability, runbook, incident notes | E9 | `/admin/stats`, `db.sh`, docs 08 and 20 | A person who did not write the code resolves a seeded `db_busy` using only the runbook | 5 |
| WP10 | Security, secrets, review and verification checklist | E10 | `scripts/lib.sh`, `12-SECURITY.md`, `17-VERIFICATION.md` | No secret on any command line; residual risks listed with numbers | 5 |

Total about 62 person-days; with a focus factor of 0.6 (ESTIMATE) and ten people, roughly two and a half to three calendar weeks, plus verification time (all checks C-01 to C-20 are open).

### 5.2 Delegation rules

1. Delegate outcomes with a test, not tasks with instructions: "ten simultaneous reserves leave exactly three reservations" is an outcome.
2. Keep the risky decisions with the owner who can defend them: WP2, WP3 and WP4 own correctness under concurrency; the lead reviews every change in them.
3. Pair on the first real PostgreSQL test and the first admission change: they teach the whole team the model.
4. One decision per change, and each change links the scenario or test that shows it.
5. Rotate review of concurrency code; no one reviews code they alone wrote.
6. Make the unknowns visible: the Boot 4 and Spring 7 behaviours (17 section 8 item 29) belong to one person to verify first.

### 5.3 RACI for the first three weeks

| Activity | Lead | E1-E6 (build) | E7-E8 (test and load) | E9-E10 (ops and security) | Product | Support |
|---|---|---|---|---|---|---|
| Requirements and answers to section 3 | A | C | I | C | R | C |
| Atomic checkout and idempotency | A | R | C | I | I | I |
| Test harness on real PostgreSQL | A | C | R | I | I | I |
| Admission and pool sizing | A | R | C | C | I | I |
| Security review | C | C | I | R | I | I |
| Runbook and incident drill | A | C | C | R | I | C |
| Customer wording of errors | C | I | I | I | A | R |

(R responsible, A accountable, C consulted, I informed.)

## 6. Risk register

Likelihood and impact are ESTIMATE ratings on a three-level scale (L, M, H); scores are for ordering, not forecasting. The `17 s8` column refers to [17-VERIFICATION.md](17-VERIFICATION.md) section 8 item numbers.

| ID | Risk | L | I | 17 s8 | Trigger / early signal | Mitigation | Owner | Residual |
|---|---|---|---|---|---|---|---|---|
| R-01 | Lost update or oversell from read-modify-write | M | H | 25 | Reconciliation shows `reconciled: false`; stock events disagree with `available` | Atomic conditional UPDATE only; unsafe strategy refused outside lab; reconciliation alarm | E2 | L |
| R-02 | Connection pool exhaustion (slow SQL, held transactions) | H | H | 26 | Pool `pending > 0`, `db_busy` rate; `idle in transaction` sessions | Pool from `lambda * W`; bounded waits; no work inside transactions; `idle_in_transaction_session_timeout` | E5 | M |
| R-03 | Connection budget exceeded when replicas multiply | M | H | none | Pool initialisation fails; "too many clients" | Budget arithmetic in [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md); pooler; small pools | E5 | M |
| R-04 | Spring Boot 4, Spring 7, Jackson 3, Hikari 7 behave differently than assumed | M | M | 29 | C-01, C-04, C-05, C-12, C-13, C-14 fail on the first build | Verify on the Mac first; fallback to the newest stable line | Lead | L |
| R-05 | Tests never compiled or run, hidden defects remain | H | M | 30 | First `scripts/test.sh` fails | Run first; fix with a failing test per defect; listed pending tests | E7 | M until run |
| R-06 | Hot row serialises all buyers | M | H | none | Throughput flat while pool active equals lane size; ungranted row locks | Shorter lock window; sold-out short circuit; sharded counters or queue | E2 | M |
| R-07 | Lock-order deadlock between expiry and a re-checkout | L | M | 18 | `deadlock detected` in the database log; `db_busy` with idle pool | Consistent lock order; `lock_timeout`; client retry with key | E4 | M |
| R-08 | Clock skew between replicas changes expiry outcomes | L (one instance), M (replicas) | M | 27 | Reservations expiring early or late relative to the client's clock | Database time or skew margin; NTP monitoring | E4 | M |
| R-09 | Payment authorised but reservation expired, no void | M | H | 31, 34 | Support tickets "paid, nothing"; authorised-but-expired list not empty | Authorise-capture-void protocol; reconciliation job; grace period | E3 | M |
| R-10 | Virtual threads enabled where code pins carriers | M | M | 21 | Latency with idle CPU after the switch; `jdk.VirtualThreadPinned` events | `ReentrantLock` around blocking calls; pinned-thread tracing; review of libraries | E6 | L |
| R-11 | Retry herd from uniform `Retry-After: 1` and gateway retries | M | M | none | Spikes of rejected requests every second | Client jitter and backoff; retry budget; gateway limits | E5 | L |
| R-12 | Admin token guessed, reset endpoint abused, lab endpoints exposed | L | H | 17 | Repeated 401 on `/admin/*` | Loopback only; rate limit before any exposure; separate deployables | E10 | M |
| R-13 | Secrets leak through `docker inspect`, `ps eww`, JFR, heap dump | M | H | 14, 15 | A recording or dump outside `.run/` | Per-run secrets; treat `.run/` as sensitive; secret store for production | E10 | M |
| R-14 | Scenario timing falls outside the load window on slow machines | M | L | 20 | A scenario reports "not observed" or fails for timing | Polling instead of fixed sleeps; report-only performance numbers | E8 | M |
| R-15 | Defaults from `.env` leak into scenarios that do not pass the flag | M | L | 19 | `start.sh` prints a different effective pool than the scenario expects | Read the printed values; unset `PHONERUSH_*` before scenarios | E8 | M |
| R-16 | Failed first start leaves a data volume that skips init scripts | M | M | 32 | Role or schema missing after a failed start | `bash scripts/reset.sh --yes` (destructive, opt-in) | E1 | L |

Review the register weekly; close a risk only with evidence, not with a date.

## 7. Estimation

### 7.1 Principles

- An estimate is a range with assumptions, not a commitment. A commitment is chosen from the range after risks are known.
- Estimate in person-days of focused work, then convert to calendar time using a focus factor (ESTIMATE: 0.5 to 0.7 for teams with reviews, meetings and interruptions).
- Estimate the unknowns separately: work that depends on UNVERIFIED items (the first build on the Mac, Boot 4 resolution, PostgreSQL behaviour on ARM64) gets an explicit contingency.
- Use three points: optimistic O, most likely M, pessimistic P; expected = (O + 4M + P) / 6; spread = (P - O) / 6.
- Concurrency and database work estimates must include the time to write the failing test first.

### 7.2 Worked example (ILLUSTRATIVE): add authorise, capture and void to confirm (closing the gap in 17 section 8 item 31)

| Task | O | M | P | Expected | Note |
|---|---|---|---|---|---|
| Payments table and migration (needs ADR-016 change) | 1 | 2 | 4 | 2.17 | Decide on Flyway first |
| Idempotent void call and retry until acknowledged | 2 | 3 | 6 | 3.33 | Provider semantics unknown: ASSUMPTION |
| Reorder confirm: guard check, authorise, guarded update, void on loss | 1 | 2 | 3 | 2.00 | The change is small; the review is not |
| Reconciliation job: authorised-but-expired | 1.5 | 3 | 5 | 3.08 | Needs a provider listing endpoint |
| Tests with a spying payment stub and a mutable clock | 2 | 3 | 5 | 3.17 | Barrier tests for the race |
| Contingency for UNVERIFIED items | 0 | 1 | 3 | 1.17 | First build, pool behaviour |
| Total | | | | 14.92 | Plan 13 to 18 person-days |

### 7.3 Estimation traps seen in this project

1. Treating generated artefacts as done: Week 02 is GENERATED / NOT EXECUTED; the first build may reveal defects of the kind already found statically (17 section 8 items 1 to 15). Budget verification time.
2. Estimating the happy path: concurrency tests are written for failure interleavings, and the baseline (unsafe) variant needs its own test and scenario.
3. Ignoring warm-up and measurement time: scenarios S02-05 to S02-09 take minutes each and depend on a warm JVM (17 section 8 item 9); a fair comparison needs repeated runs.
4. Underestimating review: small SQL statements carry the whole design; a one-word change in a predicate is a correctness change.
5. Assuming laptop capacity transfers: a hold time measured on loopback excludes the network and the real database (see [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section 9).

### 7.4 Communicating an estimate

"Most likely three weeks, range two and a half to five. The wide end depends on two things I have not been able to check yet: the first build on the execution machine and how the payment provider's void behaves. I will narrow the range after the first test run, on Thursday."

## 8. Code review

### 8.1 Checklist (what a lead looks for in a change like this)

Correctness: the invariant is stated and tested (INV-STOCK); the decision is made by one SQL statement, not by a read in Java followed by a write; every writer of `status` carries the guard; unique constraints are the arbiter of duplicates; error bodies are free of internals.
Parameters: every `int` or `long` passed to `JdbcClient.param(name, x)` is boxed (`Integer.valueOf`, `Long.valueOf`) so the named overload is selected (17 section 8 item 1).
Transactions: nothing slow inside a transaction (no remote call, no sleep outside lab code); transaction timeout and query timeout interplay understood (17 section 8 item 3); no lock acquired in a different order than elsewhere (17 section 8 item 18).
Concurrency: what is shared, what is immutable; permits released in `finally`; thread-locals captured at hand-off; no `synchronized` around blocking calls where virtual threads may run.
Failure mapping: exceptions map to honest statuses (503 for capacity and lock failures, 504 for cancelled statements, 409 for business conflicts); a cancelled statement (SQLSTATE 57014) is not a 500 (17 section 8 item 7).
Capacity: every pool, queue and wait is bounded; every ASSUMPTION value is labelled; lane permits and pool size are consistent.
Security: secrets never in a command line, a log, a SQL statement text or `env.example`; lab features unreachable by default; constant-time token compare.
Operations: metrics and logs for new state; failure behaviour documented; runbook entry; rollback.
Tests: barriers and latches, not sleeps; a mutable clock; the real PostgreSQL; negative cases; one test per rule; names that state the rule; a baseline test that can fail.

### 8.2 Review exercises

Each exercise gives a flawed fragment (a fictional pull request, modelled on a real defect from 17 section 8 where noted) and the review comments a good reviewer writes. Comment prefixes: BLOCKER (must fix), SHOULD (fix or justify), NIT (optional), QUESTION.

Exercise 1: the `int` overload (17 section 8 item 1).

```java
public boolean tryDecrement(String sku, int qty) {
    int rows = jdbc.sql("UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty")
            .param("qty", qty)
            .param("sku", sku)
            .update();
    return rows == 1;
}
```

- BLOCKER: `qty` is a primitive `int`, so `.param("qty", qty)` matches the positional overload `param(Object, int sqlType)` exactly, and the named statement mixes positional and named parameters. Box it: `Integer.valueOf(qty)`. The same applies to every repository method in the project.
- SHOULD: add a repository test per statement against the real database; a unit test with a mock would never see this.
- QUESTION: is there a lint or review checklist entry that would have caught it? Add one.

Exercise 2: a concurrent retry reports the wrong error (17 section 8 item 2).

```java
if (!inventory.tryDecrement(line.sku(), line.qty())) {
    throw new ApiException(409, "out_of_stock", "not enough stock for " + line.sku());
}
```

- BLOCKER: when two requests carry the same key and the last unit is available, the second one's conditional UPDATE waits for the row lock, then finds stock gone, and returns `out_of_stock` for a request that actually succeeded under its key. After a failed decrement, re-read the key and replay if a winner exists; only then answer `out_of_stock`.
- SHOULD: add a test with two threads, one key, stock 1 (the concurrency test `AtomicCheckoutTest.sameKeySubmittedBySixThreadsOfTheSameShopperCreatesOneReservationAndFiveReplays` covers the common case, not necessarily this ordering).
- NIT: name the helper that decides replay versus conflict, so the three call sites read the same.

Exercise 3: a timeout that does not mean what the author thinks (17 section 8 item 3).

```java
this.readTx = new TransactionTemplate(txManager);
this.readTx.setReadOnly(true);
this.readTx.setTimeout(2);          // "same as the query timeout"
// ... readTx.execute(status -> { inventory.sleep(holdMs / 1000.0); ... });   // holdMs up to 5000
```

- BLOCKER: inside a transaction Spring applies the remaining transaction time as the statement timeout, which overrides `spring.jdbc.template.query-timeout`. A 2 s transaction cannot hold for 3 s, so every `holdMs` above about 2000 fails with a timeout. Raise the read-only transaction timeout to cover the largest hold (the project uses 10 s for 5 s holds) and correct the comment.
- QUESTION: which timeout applies to a statement outside any transaction? The 2 s default.

Exercise 4: a cancelled statement becomes a 500 (17 section 8 item 7).

```java
@ExceptionHandler(DataAccessException.class)
ResponseEntity<ApiError> handleDataAccess(DataAccessException e) {
    return ResponseEntity.status(500).body(new ApiError(500, "internal_error", "unexpected server error"));
}
```

- BLOCKER: PostgreSQL cancels a statement with SQLSTATE 57014 and Spring's translator may not map every SQLSTATE to `QueryTimeoutException`; a timeout then looks like a server bug and alarms the wrong team. Walk the cause chain for 57014 and answer 504 `deadline_exceeded`; map lock failures (`PessimisticLockingFailureException`) to a retryable 503.
- SHOULD: log server-side, never return SQL text or constraint names to the client.
- QUESTION: do we have a test that induces a non-lab 57014? (Pending, 17 section 8 item 30.)

Exercise 5: a read endpoint that skips admission (17 section 8 item 5).

```java
@GetMapping("/reservations/{id}")
public ReservationResponse get(@PathVariable String id) {
    return ReservationResponse.of(reservations.findById(Ids.reservation(id)).orElseThrow(...));
}
```

- BLOCKER: this route goes straight to the repository, so it ignores the read lane and the request deadline: a flood of lookups uses pool connections without bound and can starve checkout of connections. Route it through `admission.read().execute(RequestContext.remainingMs(), ...)` after `RequestContext.requireTime()`.
- SHOULD: add a test that the read lane sheds this route too.

Exercise 6: money inside a transaction.

```java
tx.execute(status -> {
    Reservation r = reservations.findById(id).orElseThrow();
    String ref = paymentClient.authorise(r.shopperId(), amount);     // remote call, up to 800 ms
    reservations.confirm(id, ref, clock.instant());
    return null;
});
```

- BLOCKER: the transaction holds a pooled connection for the whole remote call. At 0.8 s per call a pool of 10 supports 12.5 per second (10 / 0.8) instead of thousands, and a slow provider exhausts the pool for every endpoint. Authorise outside the transaction, then run the guarded UPDATE (as `ConfirmService` does) and add a void path for the lost race.
- QUESTION: what does the user see if authorise succeeds and the guarded UPDATE changes zero rows? (A known gap in the lab: 17 section 8 item 31.)

Exercise 7: a script that exposes a password (17 section 8 items 11, 14).

```bash
docker compose -p phonerush-w02 exec -e PGPASSWORD="$DB_PASSWORD" db psql -h 127.0.0.1 -U phonerush_app -d phonerush -c "$SQL"
```

- BLOCKER: the host must hold the password in its environment and the expanded value can appear in the process list; and `exec -e VAR=value` may not resolve as intended. Run `sh -c` inside the container and let the process use the password variable already present in the container environment (as `db.sh` does).
- SHOULD: the same rule for SQL text: a statement that contains a cleartext password (such as `CREATE ROLE ... PASSWORD`) can be written to the server log; switch statement logging off for that session first (the init script does).

Exercise 8: a cleanup trap that does not clean (17 section 8 item 12).

```bash
trap 'bash scripts/stop.sh' EXIT
{ ...scenario steps... ; } 2>&1 | tee "$LOG"
```

- BLOCKER: the pipe runs the group in a subshell, so the trap registered outside it does not fire for that subshell's exit; the application keeps running. Register the trap inside the group.
- QUESTION: with `{ ...; } 2>&1 | tee ... || status=$?`, does `set -e` still apply inside the group? No: explicit guards are needed (17 section 8 item 22).

Exercise 9: unbounded concurrency in front of a bounded resource.

```java
ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor();
for (Request r : batch) pool.submit(() -> repository.load(r));      // pool of 10 connections
```

- BLOCKER: ten thousand virtual threads will queue for ten connections; each waits up to `connection-timeout` and then fails, and the whole application's other endpoints now compete with them. Put a semaphore sized from the pool (or an admission lane) in front, or process the batch in bounded waves.
- QUESTION: where does the caller's deadline go? Pass the remaining budget and cancel the tail.

### 8.3 Giving and receiving review

Comment on the code, not the person; ask questions where intent is unclear; explain the failure mode in one sentence; offer a concrete alternative; separate blockers from preferences; approve quickly when blockers are resolved. As an author: state what is not tested (the whole project is not compiled yet); link the scenario or test; keep changes small (one decision per change).

## 9. Incident communication

### 9.1 Severity and roles

| Severity | Meaning (ILLUSTRATIVE) | Update cadence | Roles |
|---|---|---|---|
| SEV1 | Checkout unavailable for most buyers during a drop, or stock and money disagree, or data exposure | Every 15 minutes | Incident commander, communications lead, operations lead, scribe |
| SEV2 | Checkout degraded (high rejection, slow), or reads unavailable while checkout works | Every 30 minutes | Incident commander, operations lead |
| SEV3 | Minor or contained (a scheduled sweep late, one replica unhealthy) | Hourly or at milestones | Single owner |

Incident commander decides and coordinates; does not debug. Operations lead investigates and applies mitigations. Communications lead writes updates. Scribe keeps the timeline with timestamps and actions.

### 9.2 Message templates

Initial (within the first update window):

"Status: investigating. Impact: some buyers see 'busy, try again' when reserving since 14:05 (fictional time). Scope: browsing works; reservations already made are unaffected. Current action: checking database activity and connection usage. Next update: 14:20. Owner: Tomasz (incident commander)."

Update:

"Status: identified. Cause: a slow report query is holding database connections, so reservation requests wait for a free connection and then give up. Action: stopping the report; connections free up as it ends; no restart needed. Customer impact: a minute of 'busy' answers for some buyers; nobody was charged for a phone they did not get, and stock is correct. Next update: 14:50."

Resolution:

"Status: resolved at 14:41. Impact window: 14:05 to 14:38. Cause and fix: summarised above. Follow-up: blameless postmortem on Thursday; actions with owners (isolate reports from the primary, add an alert on pool waiting). No stock or money inconsistency was found (reconciliation check true)."

Support script (customer-facing, plain words):

- `out_of_stock`: "All units were taken. If someone's payment does not complete, a unit can come back; try again in a few minutes."
- `admission_rejected` or `db_busy`: "We are very busy. Nothing was reserved or charged. Please try again in a moment."
- `reservation_expired`: "Your two minutes ran out before payment finished. If you were charged, the amount will be returned; we will check this for you."

Rules: say what you know, what you do not know and when you will update next; never speculate on cause in customer-facing text; never promise a refund the finance team has not approved; avoid blame; keep internal and external versions consistent.

### 9.3 Example (fictional) incident drawn from S02-08

| Time | Event |
|---|---|
| 14:05 | Alert: checkout `db_busy` above threshold for five minutes; pool `pending` above zero. |
| 14:08 | On-call runs `bash scripts/db.sh activity`: every application connection is active running the same long statement; `bash scripts/db.sh locks` shows no ungranted locks (so not a hot row; it is hold time). |
| 14:12 | Owner of the report identified; report stopped. |
| 14:14 | Pool `pending` returns to zero; `db_busy` stops; checkout success returns to normal. |
| 14:20 | Update sent. Reconciliation check: `reconciled: true`. |
| 14:41 | Resolved. Postmortem scheduled. |

(The timeline is fictional and ILLUSTRATIVE. In the lab the same shape is produced by `/lab/hold` with a pool of 2: PREDICTED, not run.)

### 9.4 Blameless postmortem outline

1. Summary and impact (duration, buyers affected, business effect). 2. Timeline. 3. Detection: how long to notice, what would have caught it earlier (pool pending alarm). 4. Root cause and contributing factors (technical and process): a slow statement and no isolation of reports from the primary; the pool was correctly small, which is why the blast radius stayed bounded. 5. What went well (checkout lane protected, no stock inconsistency). 6. Where we got lucky. 7. Actions: prevention, detection, mitigation, each with an owner and a date. 8. Lessons. More in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

## 10. Mentoring conversation prompts

For use with an engineer learning this material: "Which of today's numbers are predictions and which are measurements?", "Show me the line of code that makes this invariant true", "What would make you reverse this decision?", "What does this test not prove?", "If every request returned 503 at 3 a.m., what is the first command you run and what do you expect to see?", "Where does a connection get held longer than it needs to be?", "What does the gate protect, and what does it not protect?"

## 11. Team working agreement (starter)

1. Predictions are labelled; measurements carry machine, JDK, flags, workload and number of runs.
2. No secret in source, logs, tests, SQL text or command lines; recordings and dumps are sensitive.
3. Every defect fix comes with a test that fails without it; tests for locking and isolation run against real PostgreSQL.
4. Changes touching SQL predicates, transactions, locks or admission need two reviewers.
5. No remote call inside a transaction; every pool, queue and wait is bounded and its size derived from arithmetic that is written down.
6. Review turnaround within one working day; blockers explained with the failure mode.
7. Every operational feature ships with a metric and a runbook entry.
8. ADRs for decisions that are expensive to reverse; each states its reversal trigger.
9. Disagree in writing, decide with a named owner, revisit on evidence.
