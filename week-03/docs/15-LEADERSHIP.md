# 15 - Leadership Practice (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. All people, teams, tickets, durations and costs in this document are fictional or ILLUSTRATIVE. Estimates are labelled ESTIMATE; no measurement from the lab exists yet. Nothing here is a claim about a real organisation, and nothing says that any code in this project was compiled or run. All money is simulated INR in minor units (`50000` = INR 500.00).

Purpose: Week 03 teaches transactional correctness (ACID, isolation, locking, retry, idempotency, ledger design, reconciliation), but a technical lead is paid to turn that knowledge into decisions other people accept. This document practises the non-code half: stakeholder discussion, requirement clarification, ADR defence, delegation to a team of ten, risk management, estimation, code review and incident communication, all anchored to PocketBank facts (accounts `ACC-A` and `ACC-B` with `1000000` minor units each, total `2000000`, a transfer that holds two row locks for its whole transaction, a bounded retry of 5 attempts, an immutable ledger, reconciliation, a MongoDB comparison variant that is UNVERIFIED).

Related: [13-QUESTIONS.md](13-QUESTIONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [adr/README.md](adr/README.md), [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [08-RUNBOOK.md](08-RUNBOOK.md), [17-VERIFICATION.md](17-VERIFICATION.md).

Fictional cast used below: Priya (product owner), Omar (finance controller), Ravi (internal auditor), Sunita (customer support lead), Marcus (head of engineering), Lena (security and compliance officer), Tomasz (on-call SRE), Dev (merchant integrations engineer), and a team of ten engineers named by role: E1 to E10.

## 1. Stakeholder map

| Stakeholder | Cares about | Typical worry | What they need from you | How to talk to them |
|---|---|---|---|---|
| Priya, product owner | Transfers that feel instant, no scary errors, launch date | "Customers will see 'try again' and lose trust" | A plain statement of what can and cannot be promised, the wording of each failure, options with dates and a recommendation | Outcomes first (done, not done, safe to retry), then options, then cost; no lock or pool jargon unless asked |
| Omar, finance controller | Books that balance, no money created or lost, period-end close | "Two systems disagree by a few rupees and nobody knows why" | A list of how money and records can disagree, with the control for each; a cost worksheet, not a promise | Invariants (`INV-TOTAL`, `INV-LEDGER`, `INV-PAIRED`) as accounting statements; reconciliation as the daily close |
| Ravi, internal auditor | Evidence, immutability, who can change what | "Can anyone edit the ledger?" | The truth about the trigger (a guard, not an audit-grade control), the privileges, the reconciliation output | Show the tests and the limits (17 section 8 items 11 and 12) and what you do not claim |
| Sunita, support lead | Fewer tickets, clear scripts | "I was charged twice", "the app said try again, did it go through?" | Error codes mapped to customer words, a way to look up a transfer by key, a replay rule | A table of codes (`insufficient_funds`, `try_again`, `db_busy`, `deadline_exceeded`, `idempotency_key_reused`) with what to tell the customer and when to escalate |
| Marcus, head of engineering | Delivery predictability, team load, operational risk | Surprises, unplanned work, a flaky salary-day peak | Clear scope, an estimate with a range, risks with owners | One page: decision needed, by when, consequence of delay |
| Lena, security and compliance | Admin abuse, secrets in environment, lab code in production, data retention | Static token, passwords visible in container environment, a destructive reset endpoint | Threat model, controls with tests, residual risks stated | Show the tests (`SecureDefaultsTest` 9, `AdminApiTest` 12, `AdminDisabledApiTest` 4, `LabEndpointsTest` 9) and the open items (17 section 8 items 17, 20, 21, 62) |
| Tomasz, on-call SRE | Pager noise, diagnosability, safe changes | "What do I do at 3 a.m. when payments return 503?" | Runbook, counters, a decision tree separating `db_busy` from `try_again` from lock waits | Copyable commands (`bash scripts/db.sh activity`, `bash scripts/db.sh locks`, `GET /admin/stats`), thresholds with reasons ([08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)) |
| Dev, merchant integrations engineer | A protocol he can implement without double charges | "Our merchant receives thousands of payments a minute on one account; will it keep up?" | The idempotency contract, the hot-account ceiling and the mitigation options | The arithmetic (N4) and the replay rules |
| Customers (via support) | A fast, honest answer | "Did my money move or not?" | Reliability and idempotent retries | Plain-language states: done, not done and safe to retry, refused for funds |
| The team (E1 to E10) | Clarity, growth, fair workload | Unclear ownership, review bottlenecks | Interfaces, definition of done, review capacity | Written working agreement (section 11) |

## 2. Stakeholder discussions (worked dialogues)

Each dialogue shows the stance, the evidence you bring and the wording to avoid. All numbers are ILLUSTRATIVE unless tagged otherwise.

### 2.1 Product: "A customer must never see an error when paying."

Priya: "Payments are our product. If someone sees an error the trust is gone. Can we make errors impossible?"

Lead: "We can make sure nobody gets a wrong outcome and nobody is charged without a record, and we can make every failure safe to retry. We cannot promise zero refusals: if a customer has too little money the answer is no, and under heavy contention on one account a few attempts may run out of retries. So the work is in what they see. Three things in the design help. First, a refusal for funds is immediate and explicit (`insufficient_funds`, nothing moved). Second, 'try again' means nothing moved and the same tap is safe to repeat, because the retry carries the same key. Third, every outcome is counted, so we know if 'try again' is rare or frequent. What I need from you: the wording of three screens (refused for funds, not completed so try again, completed), and a decision on whether payroll-style bulk payments may be asynchronous."

Evidence to bring: S03-04 (30 concurrent transfers against an account holding two payments: exactly 2 succeed, 28 get a clean refusal), S03-01 (the replay), `TransferContractTest.replayWithTheSameKeyGives200ReplayedTrueAndBalancesUnchanged`. All PREDICTED: nothing has been run.

Avoid: promising "no errors"; promising a response time; saying "the database is the limit".

### 2.2 Finance and audit: "Can we fix a wrong balance with an UPDATE and move on?"

Omar: "Last close the balance of one customer was off by INR 500. In the old system we just changed the number."

Ravi: "I want to be able to prove the books balance, and I want to know who can edit them."

Lead: "Here the balance is a projection of the ledger. The ledger lines are the facts; a rule check, reconciliation, proves per account that opening plus credits minus debits equals the balance and that every transfer has exactly one debit and one credit. If it ever disagrees, editing the balance hides the cause and breaks the next audit. The right fix is to find the writer that moved the balance without a ledger line, correct the code, and book a compensating transfer that has its own lines. Today the ledger rejects UPDATE and DELETE through a trigger, but I will not call it tamper-proof: a table owner can drop the trigger and TRUNCATE is not blocked. For an audit-grade control I would split the roles, revoke TRUNCATE, enable database audit logging and export entries to write-once storage. I can show you the reconciliation output and the lines that break it."

Evidence: `ReconciliationTest.moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts`, `SchemaConstraintsTest.truncateIsNotBlockedByTheTriggerAndWorksInsideARolledBackTransaction`, ADR-004, ADR-012, 17 section 8 items 11 and 12.

Avoid: calling the ledger "immutable" without the qualifier; promising reconciliation runs in real time at any size (it scans the whole ledger, N16).

### 2.3 Support: "A customer says they were charged twice, and another says the app told them to try again. What do I do?"

Sunita: "I get two kinds of calls. Charged twice, and 'it said try again, did my payment go through?'"

Lead: "For 'try again': that answer means the system used up its retries and nothing moved for that request. The app should keep the same request key and retry, which is safe. For 'charged twice': first check whether the two transfers share a key. If the key is the same, the second one was a replay and nothing moved twice; if the keys differ and the amounts and accounts match within seconds, the client sent two intentions. I am asking Dev to add a lookup by key and by account for you, and a plain note of the difference between a replay and a new transfer. What I need from you is the list of phrases customers use so we can map them to the codes."

Evidence: 13-QUESTIONS Q6 and Q9, `TransferContractTest.keyReusedWithAnotherAmountGives422IdempotencyKeyReusedAndMovesNothingMore`, S03-01.

Avoid: pretending it cannot happen; blaming the customer's connection; promising a refund finance has not approved.

### 2.4 Engineering: "Payments are slow. Raise the pool, add threads and make everything SERIALIZABLE."

Marcus: "Last peak we saw timeouts. Another team fixed theirs with a bigger pool and SERIALIZABLE. Can we?"

Lead: "I want to reproduce it first at small scale. Our lab shows two things. A pool of N connections with transaction time W completes at most N / W per second; with a pool of 3 and a transfer held for two seconds that is 1.5 per second whatever the thread count. And when all the work is on one account, a bigger pool only lengthens the lock queue. SERIALIZABLE turns waits into aborts: ten writers of one row give one commit and nine aborts in the first round, and our service gives each request five attempts. For the single-row rule we use, a guarded UPDATE under READ COMMITTED is correct and cheaper; SERIALIZABLE is right for rules across rows. I will give you a one-page comparison of the current pool, hold time and ceiling, what the counters said, and which lever (shorter transactions, fewer requests reaching the hot row, more database) fits what we saw. Your suggestion is on the list but third."

Evidence: S03-10, S03-07, S03-08, 13-QUESTIONS Q12, Q16, Q17, Q26, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) sections 3.1 and 3.9.

Avoid: "SERIALIZABLE does not work"; it does, for the multi-row rule.

### 2.5 Security and compliance: "A static token, a reset endpoint, open lab endpoints and passwords in the container environment."

Lena: "I do not like a shared token, a destructive reset and unauthenticated lab endpoints in one codebase, and the database password is readable with `docker inspect`."

Lead: "Agreed that it would not pass review for production, and the documents say so. Today: everything listens on loopback only, the token and the passwords are random per run, kept in mode-600 files and passed through the environment or stdin; the reset needs the token and an exact confirmation string and touches only this schema; the lab controller does not exist unless the flag is on and the application refuses to start with the unsafe strategy without it. What is missing: rate limiting on token guesses, a body size cap, a token on lab endpoints, least-privilege roles for the MongoDB variant, and a real secret store. Those are open items 17, 20, 21 and 62. For any non-loopback use I would split admin and lab into their own deployable with identity-aware access and remove the reset endpoint."

Evidence: `SecureDefaultsTest`, `AdminApiTest`, ADR-014, ADR-015, [12-SECURITY.md](12-SECURITY.md).

### 2.6 On-call: "At 3 a.m. payments return 503. Is it busy, broken or a hot account?"

Tomasz: "Two different 503 bodies. Which one pages me?"

Lead: "`try_again` means one request ran out of retries under contention: nothing moved, the client retries with the same key. A trickle is normal; a sustained rate means a hot account or a lock-order bug, so look at the `deadlocks` and `retries` counters first. `db_busy` means a request waited a second for a connection or a lock failure escaped the retries: page if it lasts a minute, and the first commands are `bash scripts/db.sh activity` and `bash scripts/db.sh locks`. `deadline_exceeded` (504) means a statement or the 5-second transaction ran out. What I would ask you not to do is restart: the pool recovers when the slow work ends, and a restart loses the evidence. If the counters show `deadlocks` with the default lock order, we have a writer that breaks the ordering rule and that is a code fix."

Evidence: [08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), S03-06, S03-10, `RetryExhaustionTest`.

### 2.7 Merchant integration: "Our merchant account receives every payment. Will it keep up on salary day?"

Dev: "One merchant account, maybe 1,000 payments a second at the peak minute."

Lead: "Every payment updates that one account row, so they take turns. If a transfer holds the row for about 3 milliseconds, the ceiling is about 333 payments a second for that account, no matter how many servers we add (an ASSUMED hold, not measured). At 1,000 offered, two thirds cannot be served in the peak minute. Options, each with a cost: shorten the transaction (a few round trips, a modest gain); split the merchant balance into several sub-accounts and credit one by hash (eight buckets lift the ceiling about eightfold, then the pool is the next limit; the visible balance becomes a sum); append the ledger only and update the merchant balance in batches (the balance lags); or put payroll through a queue with an asynchronous answer. I would not use optimistic locking on that account: a crowd of contenders costs about the square of its size in retries and with five attempts most of them would be told to try again. I want a measured hold time from the real database before we pick."

Evidence: S03-07 (hot account against random pairs), 13-QUESTIONS Q16, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) section 6, 17 section 8 item 13.

Avoid: "add more servers"; "shard the account" (one row cannot be sharded, only split).

## 3. Requirement clarification

Questions to ask before building or changing something like PocketBank. The "default here" column states what the project assumes; most are stated in [01-REQUIREMENTS.md](01-REQUIREMENTS.md) and the scope item 19 of 17 section 8.

| # | Question | Why it matters | Default here |
|---|---|---|---|
| 1 | Which currencies, and what is the smallest unit? | Decides integer minor units and exponent handling (ADR-003) | INR only, paise, `long` |
| 2 | Can an account go negative (overdraft, credit lines)? | The conditional UPDATE guard encodes the rule | No; `balance_minor >= 0` and the guard |
| 3 | Are there fees, interest or holds? | Changes the ledger entries per transfer and the invariants | None; one entry pair per transfer |
| 4 | What does the customer see when the system cannot decide? | Wording for `try_again`, `db_busy`, `deadline_exceeded` | Nothing moved, retry with the same key |
| 5 | Who generates the idempotency key, and how long must it be remembered? | Retention is unbounded here (17 section 8 item 18) | Client; 8..64 characters; never expires |
| 6 | Must a replay return the original result or the current state? | Replay returns the balances AFTER the original transfer | Original result |
| 7 | Is a transfer synchronous (the answer means done) or asynchronous (received)? | Decides queue, outbox and status endpoint | Synchronous |
| 8 | What is the required consistency of balance reads right after a transfer? | Replicas break read-your-writes | Primary only |
| 9 | What is the hottest account, and what rate does it receive? | The per-account ceiling `1 / lock hold` | Unknown; assumed 3 ms hold |
| 10 | What must the auditor be able to prove, and how often? | Reconciliation cost and cadence (N16) | Three invariants on demand |
| 11 | Who may change or delete ledger data, and how is it evidenced? | Trigger versus privileges versus audit log (item 11) | Guard only |
| 12 | What are the RPO and RTO? | Backups, standby, failover, restore drills | Not stated; lab has none |
| 13 | What transfer volume per day, and what growth? | Ledger size (N15), partitioning, connection budget | Not stated |
| 14 | Are there counterparties outside the database (another bank, a card network)? | Decides saga versus local transaction (22 section 3.7) | None (by spec) |
| 15 | What are the latency and availability targets? | SLO, pool and timeout sizing | None claimed |
| 16 | Which regulations apply to the data (retention, residency, encryption)? | Keys, regions, retention of the ledger and keys | None stated; fictional data |

Turn answers into acceptance criteria (see [01-REQUIREMENTS.md](01-REQUIREMENTS.md)): for example "with two accounts of 1,000,000 and 200 concurrent mixed transfers of 50,000, the total stays 2,000,000, every ledger entry has its pair and reconciliation is `ok`".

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
| [001](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md) Java 21 and Boot 4 with Spring MVC | The curriculum baseline; blocking drivers make MVC on platform threads the honest choice for a pool-arithmetic lab | C-01 fails (artifacts do not resolve), or a dependency drops Java 21 |
| [002](adr/ADR-002-real-postgresql-not-h2.md) Real PostgreSQL, not H2 | The locks, SQLSTATE codes, snapshots and plans under test are PostgreSQL's | None for locking tests; unit tests that need no database may run without it |
| [003](adr/ADR-003-money-as-integer-minor-units.md) Money as integer minor units | A `long` of paise cannot be rounded wrongly and sums exactly | Multiple currencies with different exponents, or sub-minor-unit amounts |
| [004](adr/ADR-004-immutable-ledger-with-balance-projection.md) Immutable ledger with balance projection | The ledger is the fact, the balance a same-transaction cache that makes the funds check one statement | Tamper-evidence requirements, or ledger size beyond the audit window |
| [005](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md) Conditional update and ordered locks by default | One statement enforces the single-row rule at the smallest lock hold; id order removes the deadlock cycle | A rule over more than two rows, or one account above about 60 percent of its measured ceiling |
| [006](adr/ADR-006-optimistic-versus-pessimistic-locking.md) Optimistic versus pessimistic locking | None is right without the workload; both are selectable so S03-07 reports rather than argues | Measurements at real contention show another strategy winning on latency and errors |
| [007](adr/ADR-007-isolation-level-and-retry.md) Isolation level and retry | READ COMMITTED with a guarded statement never aborts for serialization; stronger levels are a switch with a bounded retry | A multi-row rule, or stronger-level retries over budget |
| [008](adr/ADR-008-deadlock-avoidance-and-bounded-retry.md) Deadlock avoidance and bounded retry | Prevent by ordering, absorb the rest with five full-jitter attempts and a counted 503 | `exhausted` above about 1 percent of attempts, or any deadlock with lock order `ID` |
| [009](adr/ADR-009-idempotency-key-with-unique-constraint.md) Idempotency key with a unique constraint | The constraint, not an `if`, makes duplicates safe under concurrency; key and effect commit together | Need to replay rejections, fingerprint payloads, or expire keys |
| [010](adr/ADR-010-jdbc-primary-jpa-comparison-variant.md) JDBC primary, JPA comparison variant | The hot statements are the design; JPA runs the same contract for comparison | A large CRUD surface where SQL repeats |
| [011](adr/ADR-011-mongodb-replica-set-transfer-variant.md) MongoDB replica-set transfer variant | A labelled UNVERIFIED comparison of transaction scope, retry behaviour and modelling cost | Judged noise (delete it), or a team puts documents on the money path (re-model, verify) |
| [012](adr/ADR-012-reconciliation-as-a-first-class-audit.md) Reconciliation as a first-class audit | Constraints enforce rows; only reconciliation proves the ledger explains the balance | Scan time above the audit window: checkpoints and partitions |
| [013](adr/ADR-013-compose-postgresql-with-tests-against-it.md) Compose PostgreSQL with tests against it | One stack for tests and scenarios; zero extra Java test infrastructure | CI with parallel jobs, or schema pollution causing flakiness |
| [014](adr/ADR-014-loopback-token-admin-and-lab-endpoints.md) Loopback, token admin, lab endpoints | Smallest attack surface for a local lab, with explicit limits | Any non-loopback exposure |
| [015](adr/ADR-015-per-run-random-credentials.md) Per-run random credentials | No secret in any committed file or command line | Shared machine or deployment: secret store and workload identity |
| [016](adr/ADR-016-schema-sql-initialisation-vs-flyway.md) `schema.sql` initialisation versus Flyway | Idempotent DDL at start is enough for a disposable lab | First deployment or any schema change on existing data |

### 4.3 Handling hostile review

Rules: separate the person from the proposal; restate the objection in its strongest form before answering; answer with an experiment, not an adjective; concede honest gaps ([22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) section 9 lists all 64 with their 17 section 8 numbers); never claim a result you did not measure. If asked "did you run it?": "No. The code, tests and scripts were generated and statically reviewed; none was compiled or executed. Here is the check list that decides it, C-01 to C-20 in [17-VERIFICATION.md](17-VERIFICATION.md)."

## 5. Delegation to a team of ten

### 5.1 Work packages

If a team of ten built a service like PocketBank, a plausible split follows. Person-days are ILLUSTRATIVE most-likely values, not forecasts.

| WP | Package | Owner | Interfaces | Definition of done | Person-days |
|---|---|---|---|---|---|
| WP1 | Schema, constraints, triggers, init script, roles | E1 | `db/schema.sql`, `db/init/10-roles-and-schemas.sh` | `SchemaConstraintsTest` (16) green on a real PostgreSQL; roles have least privilege; trigger and TRUNCATE gap documented | 6 |
| WP2 | JDBC transfer engine: strategies, lock order, idempotency race | E2 | `TransferEngine`, `JdbcSql` | `JdbcTransferContractTest` (the 43 inherited tests) green; one attempt per call, no retry inside | 10 |
| WP3 | Service retry, exception mapping, error shapes | E3 | `TransferService`, `RetryPolicy`, `SqlStates`, `ApiExceptionHandler` | `RetryPolicyTest` (10), `SqlStatesTest` (14), `RetryExhaustionTest` (3), `ApiErrorShapeTest` (9) green; 40001, 40P01, 55P03, 57014 mapped | 6 |
| WP4 | JPA comparison adapter | E4 | `JpaTransferEngine`, entities | `JpaTransferContractTest` (43 inherited) green; unsupported options refused before any write | 6 |
| WP5 | MongoDB comparison variant (UNVERIFIED) | E5 | `MongoTransferEngine`, `db/mongo/*` | `MongoTransferContractTest` opt-in (43 inherited plus 1) reported SKIPPED without the variable; every claim labelled UNVERIFIED | 7 |
| WP6 | Reconciliation and audit | E6 | `AuditEngine`, `db.sh invariants` | `ReconciliationTest` (8) green; invariants documented | 4 |
| WP7 | Lab endpoints, isolation probe, load tools | E7 | `LabController`, `IsolationProbe`, `LoadGenerator`, `TransferClient` | `LabEndpointsTest` (9), `UnsafeAndIsolationTest` (13), `DeadlockAndRetryTest` (10) green; the lab flag fences everything | 9 |
| WP8 | Test harness (real PostgreSQL, barriers) | E8 | `scripts/test.sh`, `support/*` | One command runs all declared tests with a loud failure when the database is down | 5 |
| WP9 | Scenarios S03-01..S03-12 and shell library | E9 | `scenarios/`, `scripts/lib.sh` | Every scenario asserts safety properties and only reports performance | 10 |
| WP10 | Security, secrets, review and verification checklist | E10 | `SecureDefaultsTest`, `AdminApiTest`, `AdminDisabledApiTest`, `12-SECURITY.md`, `17-VERIFICATION.md` | No secret on any command line; residual risks listed with numbers | 6 |

Total about 69 person-days; with a focus factor of 0.6 (ESTIMATE) and ten people, roughly two to two and a half calendar weeks, plus verification time (all checks C-01 to C-20 are open).

### 5.2 Delegation rules

1. Delegate outcomes with a test, not tasks with instructions: "200 concurrent mixed transfers leave the total unchanged and every entry paired" is an outcome.
2. Keep the risky decisions with the owner who can defend them: WP2, WP3 and WP6 own correctness under concurrency; the lead reviews every change in them.
3. Pair on the first real PostgreSQL test and the first change to a SQL predicate: they teach the whole team the model.
4. One decision per change, and each change links the scenario or test that shows it.
5. Rotate review of concurrency code; no one reviews code they alone wrote.
6. Make the unknowns visible: the Boot 4, Spring 7, Hibernate 7 and Jackson 3 behaviours (17 section 8 items 22, 57, 58, 59) belong to one person to verify first.
7. Keep the MongoDB variant on its own owner and label: nothing from it may be quoted as established.

### 5.3 RACI for the first three weeks

| Activity | Lead | E1-E6 (build) | E7-E8 (lab and test) | E9-E10 (scenarios and security) | Product | Finance and audit | Support |
|---|---|---|---|---|---|---|---|
| Requirements and answers to section 3 | A | C | I | C | R | C | C |
| Transfer engine and idempotency | A | R | C | I | I | I | I |
| Retry policy and error mapping | A | R | C | C | C | I | C |
| Reconciliation and audit rules | A | R | C | I | I | R | I |
| Test harness on real PostgreSQL | A | C | R | I | I | I | I |
| Scenarios and load tools | A | C | R | R | I | I | I |
| Security review | C | C | I | R | I | C | I |
| Runbook and incident drill | A | C | C | R | I | I | C |
| Customer wording of failures | C | I | I | I | A | I | R |

(R responsible, A accountable, C consulted, I informed.)

## 6. Risk register

Likelihood and impact are ESTIMATE ratings on a three-level scale (L, M, H); scores are for ordering, not forecasting. The `17 s8` column refers to [17-VERIFICATION.md](17-VERIFICATION.md) section 8 item numbers.

| ID | Risk | L | I | 17 s8 | Trigger / early signal | Mitigation | Owner | Residual |
|---|---|---|---|---|---|---|---|---|
| R-01 | Lost update from a read-modify-write path | M | H | 14 | Reconciliation `ok:false`; `INV-LEDGER` per account | Guarded UPDATE only; unsafe strategy refused outside lab mode; reconciliation alarm | E2 | L |
| R-02 | Balance changed without a ledger entry | L | H | 12 | `expectedMinor` differs from `balanceMinor` for one account | Review rule "every balance write has its ledger insert"; reconciliation job; a test per writer | E6 | M |
| R-03 | Hot account serialises all payments | H | H | 13 | Throughput flat while pool active equals max; ungranted row locks; `retries` rising | Shorter holds; split balances; batching; queue for bulk payments | E2 | M |
| R-04 | Optimistic locking retry storm on a hot row | M | H | 13 | `versionConflicts` rising with `committed` flat; `exhausted` > 0 | Conditional UPDATE default; bounded attempts with full jitter | E3 | L |
| R-05 | Deadlock from a writer that breaks the lock order | L | M | 24, 54 | `deadlocks` counter above 0 with lock order `ID`; "deadlock detected" in the database log | Single ordering rule; review checklist; `DeadlockAndRetryTest` | E2 | M |
| R-06 | Connection pool exhaustion (slow SQL, held transactions) | H | H | 15 | Pool `pending > 0`, `db_busy` rate, `idle in transaction` sessions | Pool from `lambda x W`; bounded waits; no remote call in a transaction; `idle_in_transaction_session_timeout` | E3 | M |
| R-07 | Connection budget exceeded when instances multiply | M | H | none | Pool initialisation fails; "too many clients" | Budget arithmetic in [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md); a pooler; small pools | E3 | M |
| R-08 | Spring Boot 4, Spring 7, Hibernate 7 and Jackson 3 behave differently than assumed | M | M | 22, 57, 58, 59 | C-01, C-04, C-05, C-06, C-12 fail on the first build | Verify on the Mac first; fallback to the newest stable line | Lead | L |
| R-09 | Tests never compiled or run, hidden defects remain | H | M | 23 | First `bash scripts/test.sh` fails | Run first; fix with a failing test per defect | E8 | M until run |
| R-10 | Idempotency keys never expire (table growth) and retries after a restore | M | M | 18 | `transfers` size; duplicate-intention claims after a restore | Retention policy; key table with TTL; restore runbook | E2 | M |
| R-11 | Immutability believed to be audit-grade | M | H | 11 | An auditor asks who can TRUNCATE | State the limit; privileges, audit log, immutable exports | E1 | M |
| R-12 | Reconciliation scan too slow at scale | M | M | none | Seconds per `GET /audit/reconciliation` rise; 504 on the endpoint | Checkpoints, partitions, replica for audit | E6 | M |
| R-13 | Retry herd from a uniform `Retry-After: 1` and gateway retries | M | M | none | Spikes of `try_again` every second | Client jitter and backoff; retry budget; gateway limits | E3 | L |
| R-14 | Admin token guessed, reset endpoint abused, lab endpoints exposed | L | H | 20, 21 | Repeated 401 on `/admin/*` | Loopback only; rate limit before any exposure; separate deployables | E10 | M |
| R-15 | Secrets leak through `docker inspect`, `ps eww`, JFR, heap dump | M | H | 62 | A recording or dump outside `.run/` | Per-run secrets; treat `.run/` as sensitive; secret store for production | E10 | M |
| R-16 | MongoDB variant results quoted as established | M | M | 16, 17, 51, 52, 53 | A slide that quotes a Mongo number | Label UNVERIFIED everywhere; keep its owner separate | E5 | L |
| R-17 | Scenario timing falls outside the window on slow machines | M | L | 24, 54 | A scenario reports "not observed" or fails for timing | Polling instead of fixed sleeps; report-only performance numbers | E9 | M |
| R-18 | A stale script helper replays instead of creating a transfer | M | L | 60 | A scenario shows `replayed:true` where it expects a new transfer | Pass distinct `n` to `idem_key`; read the printed key | E9 | L |

Review the register weekly; close a risk only with evidence, not with a date.

## 7. Estimation

### 7.1 Principles

- An estimate is a range with assumptions, not a commitment. A commitment is chosen from the range after risks are known.
- Estimate in person-days of focused work, then convert to calendar time using a focus factor (ESTIMATE: 0.5 to 0.7 for teams with reviews, meetings and interruptions).
- Estimate the unknowns separately: work that depends on UNVERIFIED items (the first build on the Mac, Boot 4 resolution, PostgreSQL behaviour on ARM64, the MongoDB image) gets an explicit contingency.
- Use three points: optimistic O, most likely M, pessimistic P; expected = (O + 4M + P) / 6; spread = (P - O) / 6.
- Concurrency and database work estimates must include the time to write the failing test first and the time to reproduce the race.

### 7.2 Worked example (ILLUSTRATIVE): replace the full-scan reconciliation with checkpoints (N16)

| Task | O | M | P | Expected | Spread |
|---|---|---|---|---|---|
| Checkpoint table and writer (`(account_id, as_of_entry_id, balance)`) | 1 | 2 | 4 | 2.17 | 0.50 |
| Incremental reconciliation query over entries after the checkpoint | 2 | 3 | 6 | 3.33 | 0.67 |
| Backfill and verification against the full scan on a large copy | 2 | 3 | 5 | 3.17 | 0.50 |
| Tests (checkpoint boundaries, a corrupted balance before and after the checkpoint) | 2 | 3 | 5 | 3.17 | 0.50 |
| Runbook, alarm and the periodic full pass | 1 | 2 | 3 | 2.00 | 0.33 |
| Contingency for UNVERIFIED items (plan changes on the real data volume) | 1 | 2 | 4 | 2.17 | 0.50 |
| Total (person-days) | | | | 16.0 | 1.25 (root of the sum of squares) |

Reading: about 16 person-days, plausible range 13.5 to 18.5 (two spreads). Two engineers at a focus factor of 0.6 deliver 1.2 person-days per day: about 13 working days, range 11 to 15. Say it as: "About three weeks, range two and a half to three and a half, with the wide end depending on how the plan behaves at real ledger size, which I cannot check until we have a copy."

### 7.3 Estimation traps seen in this project

1. Counting the happy path: the idempotency race and the exact-funds ordering (17 section 8 items 25 and 26) took design, not typing.
2. Forgetting the failing-test-first rule: a race test needs barriers and a reproduction, not a sleep.
3. Treating the first build as free: Boot 4, Spring 7, Hibernate 7 and Jackson 3 are all UNVERIFIED (item 22).
4. Treating a scenario as a unit test: scenarios start applications, warm up, run load and stop them; they take minutes (see [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md)).
5. Counting a comparison variant as a deliverable: the MongoDB adapter has an unverified image, driver and transaction behaviour; its estimate carries contingency until the first run.

### 7.4 Communicating an estimate

"Most likely three weeks, range two and a half to three and a half. The wide end depends on two things I have not been able to check yet: the first build on the execution machine and how the reconciliation plan behaves at real size. I will narrow the range after the first test run, on Thursday."

## 8. Code review

### 8.1 Checklist (what a lead looks for in a change like this)

Correctness: the invariant is stated and tested (`INV-TOTAL`, `INV-LEDGER`, `INV-PAIRED`); the decision is made by one SQL statement, not by a read in Java followed by a write; the second write never runs after a 0-row first write; every balance write has its ledger insert; unique constraints are the arbiter of duplicates; error bodies are free of internals.
Parameters: every `int`, `short` or `byte` passed to `JdbcClient.param(name, x)` is boxed (`Integer.valueOf`) so the named overload is selected (17 section 8 item 1).
Transactions: nothing slow inside a transaction (no remote call, no sleep outside lab code); the transaction timeout and the statement and lock timeouts are understood (items 3, 50); every code path that locks two accounts uses id order; retry only for `RetryableTransferException`, one attempt per engine call.
Concurrency: what is shared, what is immutable; barriers instead of sleeps; the key re-read after a failed insert happens in a NEW transaction (items 25).
Failure mapping: 40001, 40P01 and 55P03 outside the retry loop are 503, 57014 is 504, never 500 (item 4); business errors are 404 and 422; framework 400s are `invalid_request`.
Capacity: every pool, queue and wait is bounded; every ASSUMPTION value is labelled; pool size is consistent with the connection budget.
Security: secrets never in a command line, a log, a SQL statement text or `env.example`; the lab controller and the unsafe strategy unreachable by default; constant-time token compare; authentication before parameter binding (item 31).
Operations: counters for new retry kinds; a runbook entry; rollback.
Tests: barriers and latches, not sleeps; the real PostgreSQL; negative cases; one test per rule; names that state the rule; a baseline test that can fail.

### 8.2 Review exercises

Each exercise gives a flawed fragment (a fictional pull request, modelled on a real defect from 17 section 8 where noted; the code shown is a reconstruction of the pattern, not a copy of the repository) and the review comments a good reviewer writes. Comment prefixes: BLOCKER (must fix), SHOULD (fix or justify), NIT (optional), QUESTION.

Exercise 1: the `int` overload (17 section 8 item 1).

```java
List<Long> ids = jdbc.sql("SELECT id FROM plan_entries_idx WHERE account_id = :a ORDER BY id DESC LIMIT :limit")
        .param("a", accountId)
        .param("limit", limit)   // limit is an int
        .query(Long.class).list();
```

- BLOCKER: `limit` is a primitive `int`, so `.param("limit", limit)` matches the positional overload `param(Object, int sqlType)` exactly and the named statement mixes positional and named parameters. Box it: `Integer.valueOf(limit)`. `long` money parameters are not affected, but every `int` is.
- SHOULD: a statement-level test against the real database; a mock would never see this.
- QUESTION: is there a checklist line that would have caught it? Add one.

Exercise 2: the second write runs after a 0-row first write (item 5).

```java
jdbc.sql("UPDATE accounts SET balance_minor = balance_minor - :a WHERE id = :from AND balance_minor >= :a")
        .param("a", amount).param("from", from).update();
jdbc.sql("UPDATE accounts SET balance_minor = balance_minor + :a WHERE id = :to")
        .param("a", amount).param("to", to).update();
```

- BLOCKER: the return value of the debit is ignored. When the guard fails (0 rows) the credit still runs: money is created. Use `RETURNING` or check the row count and stop with `insufficient_funds` (after telling it apart from an unknown account).
- BLOCKER: no ledger entries and no `transfers` row: reconciliation cannot see this movement.
- SHOULD: add a test with an account holding less than the amount and assert both balances unchanged (`insufficientFundsGives422AndNothingIsWritten`).

Exercise 3: a concurrent duplicate answered with the wrong error (item 25).

```java
Optional<Long> debit = debitGuarded(cmd);
if (debit.isEmpty()) {
    throw new InsufficientFundsException("insufficient funds in " + cmd.from());
}
```

- BLOCKER: two requests with the same key against an account holding exactly the amount: the second one's guarded debit waits for the row lock, finds the money gone and returns 422 for a request that actually succeeded under its key. After a failed guard, re-read the key in a NEW transaction and replay if a winner exists; only then answer 422.
- SHOULD: test with two threads, one key, balance equal to the amount (`concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422`).
- NIT: the same logic must exist in the JPA and Mongo engines; a shared helper name makes the three read the same.

Exercise 4: validation order differs between adapters (item 26).

```java
// JPA CONDITIONAL_UPDATE, new code path
long fromBalance = debit(cmd.from(), cmd.amountMinor(), now);   // 0 rows -> insufficient_funds
long toBalance = credit(cmd.to(), cmd.amountMinor(), now);      // 0 rows -> unknown_account
```

- BLOCKER: an unknown target with an amount above the source's balance answers 422 instead of 404, and an unknown target with enough money debits first and relies on the rollback for the credit failure. Check that both accounts exist before any write (`requireBothExist`), identically in all three adapters.
- QUESTION: is there a contract test that every adapter must pass for the order of validation? The shared `TransferContractTest` is the place (`unknownTargetAccountGives404AndTheDebitIsNotApplied`).

Exercise 5: amount binding that coerces (item 30).

```java
public record TransferRequest(String from, String to, Long amountMinor) { }
```

- BLOCKER: Jackson may coerce `500.9` or `"50000"` into a `Long`; a money API must accept only a true integer. Bind as `Object` and accept only `Integer` or `Long` (400 `invalid_request` otherwise), as `Ids.transferCommand` does.
- SHOULD: add the cases `500.9`, `"50000"`, `null`, `true` to the contract tests (`nonIntegralOrNonNumericAmountIsRejectedWith400AndMovesNoMoney`).
- QUESTION: does this rely on a Jackson 3 default that is UNVERIFIED (item 57)? Yes: say so and verify on the first run.

Exercise 6: authentication after parameter binding (item 31).

```java
@PostMapping("/admin/fixture/reset")
public ResetResponse reset(@RequestHeader("X-Admin-Token") String token,
                           @RequestParam long balanceMinor, @RequestParam int accounts,
                           @RequestParam String confirm) {
    auth.require(token);
    ...
}
```

- BLOCKER: Spring binds and validates parameters before the method runs, so a bad number gives 400 to an unauthenticated caller and leaks that the endpoint exists and what it expects. Take numbers as text and authenticate first, as `AdminController` does.
- SHOULD: test the order: no token and a bad number must answer 401 or 503, not 400.
- NIT: the token header should be optional in the signature so a missing header is 401 and not a framework 400.

Exercise 7: a test that never tests what it says (item 35).

```java
SpringApplication app = new SpringApplication(PocketBankApplication.class);
app.setDefaultProperties(Map.of("pocketbank.transfer.strategy", "UNSAFE_READ_MODIFY_WRITE"));
assertThrows(IllegalStateException.class, () -> app.run());
```

- BLOCKER: default properties have the LOWEST precedence; `application.properties` wins, so the application starts with the safe strategy and the assertion fails, or worse, the override is silently ignored. Pass overrides as command-line arguments (`--pocketbank.transfer.strategy=...`) and point the context at the test schema so the refusal test does not touch real data.
- QUESTION: does the test also prove the refusal message? Assert on the message, not just the type.

Exercise 8: dead code after a function that exits (item 41).

```bash
if restart_app --lab; then
  pass "default mode restored"
else
  fail "default mode not restored"
fi
```

- BLOCKER: `restart_app` calls `die`, which exits the whole shell, so the `else` branch can never run and a failed restart aborts the scenario without a result line. Call it in a subshell: `if ( restart_app ); then`.
- SHOULD: call `refresh_urls` afterwards because a subshell cannot update the base URL.

Exercise 9: a helper that merges two states (item 42).

```bash
reconcile_ok() { json_val "$(api_get "$(url_of)/audit/reconciliation")" ok; }   # prints false for a failed request too
assert_eq "books are broken" "false" "$(reconcile_ok)"
```

- BLOCKER: an empty or failed request is printed as `false`, so a negative assertion ("the books MUST be broken") passes when the server is down. Use a three-state helper (true, false, unavailable) and assert `false` exactly (`reconcile_state`).
- SHOULD: every negative assertion needs a positive control that proves the request worked.

Exercise 10: a timeout that does not mean what the author thinks (item 3).

```java
template.setTimeout(2);                       // "same as the statement timeout"
template.execute(status -> { ...; pause(gapMs); ... });   // gapMs up to 2000
```

- BLOCKER: inside a Spring transaction the remaining transaction time becomes the statement timeout and overrides other defaults; a 2 s transaction cannot hold a lab gap of 2 s plus the statements around it, so every long gap ends in 504. The project uses 5 s per attempt and `lock_timeout` 3 s from the init SQL.
- QUESTION: which timeout applies to a statement outside any transaction? The `statement_timeout` of 5 s from the init SQL.

### 8.3 Giving and receiving review

Comment on the code, not the person; ask questions where intent is unclear; explain the failure mode in one sentence; offer a concrete alternative; separate blockers from preferences; approve quickly when blockers are resolved. As an author: state what is not tested (the whole project is not compiled yet); link the scenario or test; keep changes small (one decision per change).

## 9. Incident communication

### 9.1 Severity and roles

| Severity | Meaning (ILLUSTRATIVE) | Update cadence | Roles |
|---|---|---|---|
| SEV1 | Money and records disagree (reconciliation `ok:false`), transfers unavailable for most customers, a duplicate charge pattern, or data exposure | Every 15 minutes | Incident commander, communications lead, operations lead, scribe |
| SEV2 | Transfers degraded (high `try_again` or `db_busy`, slow), or statements unavailable while transfers work | Every 30 minutes | Incident commander, operations lead |
| SEV3 | Minor or contained (one slow endpoint, a scheduled audit late) | Hourly or at milestones | Single owner |

Incident commander decides and coordinates; does not debug. Operations lead investigates and applies mitigations. Communications lead writes updates. Scribe keeps the timeline with timestamps and actions. For a SEV1 with a money mismatch, finance and audit join as observers from the first update.

### 9.2 Message templates

Initial (within the first update window):

"Status: investigating. Impact: some customers see 'not completed, try again' when sending money since 14:05 (fictional time). Scope: balances and statements are readable; transfers that completed are unaffected; nothing is charged unless a transfer shows as completed. Current action: checking database activity and lock waits. Next update: 14:20. Owner: Tomasz (incident commander)."

Update:

"Status: identified. Cause: one account is receiving a very high number of payments, so payments to it queue behind each other and some run out of retries. Action: pausing the bulk payment job that targets it; the queue drains when it stops; no restart needed. Customer impact: some customers saw 'try again'; retries with the same request are safe and nobody was charged twice. Next update: 14:50."

Resolution:

"Status: resolved at 14:41. Impact window: 14:05 to 14:38. Cause and fix: summarised above. Follow-up: blameless postmortem on Thursday; actions with owners (route bulk payments through a queue, alarm on the `exhausted` counter). Reconciliation was run after the incident and reported `ok:true` (totals and per-account ledgers agree)."

Support script (customer-facing, plain words):

- `insufficient_funds`: "The account does not hold enough money for this payment. Nothing was moved."
- `try_again` or `db_busy`: "We could not complete this payment right now. You were not charged. Please try again in a moment."
- `deadline_exceeded`: "The payment took too long and was cancelled. You were not charged; please check your balance and try again."
- `idempotency_key_reused`: "This request was already used for a different payment. Please start a new payment."

Rules: say what you know, what you do not know and when you will update next; never speculate on cause in customer-facing text; never promise a refund the finance team has not approved; avoid blame; keep internal and external versions consistent.

### 9.3 Incident templates by type (fictional, ILLUSTRATIVE)

| Type | Detection | First commands | Mitigation | Communication |
|---|---|---|---|---|
| Reconciliation mismatch (SEV1) | Scheduled reconciliation returns `ok:false` | `GET /audit/reconciliation`, `bash scripts/db.sh invariants`, the running-sum query of 13-QUESTIONS Q2 | Stop the writer that bypasses the ledger; freeze the affected accounts if policy allows; book compensating transfers with their own entries | Finance and audit from the first update; never edit balances by hand |
| Deadlock storm (SEV2) | `deadlocks` counter above 0 with lock order `ID`; "deadlock detected" in the database log | `GET /admin/stats`, `bash scripts/db.sh locks`, `docker logs pocketbank-w03-db` (lab) | Roll back the change that took locks in a different order; keep the retry | "Some payments needed a second attempt; none was lost" |
| Hot account (SEV2) | `retries` and `exhausted` rising for one counterparty | `bash scripts/db.sh locks` shows many waiters on one key | Pause or queue the bulk job; later split balances | Merchant contact (Dev) plus customer wording for `try_again` |
| Duplicate charge claim (SEV2 or SEV3) | Support ticket | Lookup by key and by account pair and amount in `transfers` | A replay is not a second charge; two keys are two intentions: refund by compensating transfer | Support script above; finance approves refunds |
| Statement endpoint slow (SEV3) | p99 of the ledger endpoint rises | `bash scripts/db.sh plan` for the statement query | Add or restore the index `ledger_entries_account` | "Statements are slow; transfers unaffected" |

### 9.4 Example (fictional) incident drawn from S03-10

| Time | Event |
|---|---|
| 14:05 | Alert: `db_busy` above threshold for five minutes; pool `pending` above zero. |
| 14:08 | On-call runs `bash scripts/db.sh activity`: most application sessions are waiting; `bash scripts/db.sh locks` shows `waiting_sessions` above zero and one blocking pid (a transaction holding two account rows). |
| 14:12 | Owner of the slow transaction identified (a job that calls an external service inside the transfer transaction). Job paused. |
| 14:14 | The blocking transaction ends; waiting sessions clear; pool `pending` returns to zero; `db_busy` stops. |
| 14:20 | Update sent. Reconciliation check: `ok:true`. |
| 14:41 | Resolved. Postmortem scheduled. |

(The timeline is fictional and ILLUSTRATIVE. In the lab the same shape is produced by a lab transfer with `gapMs` 2000 and a pool of 3: PREDICTED, not run.)

### 9.5 Blameless postmortem outline

1. Summary and impact (duration, customers affected, business effect). 2. Timeline. 3. Detection: how long to notice, what would have caught it earlier (pool pending and lock-wait alarms). 4. Root cause and contributing factors (technical and process): a remote call inside the transfer transaction extended row-lock hold time; the pool was correctly small, which kept the blast radius bounded. 5. What went well (no money inconsistency, retries with keys were safe). 6. Where we got lucky. 7. Actions: prevention, detection, mitigation, each with an owner and a date. 8. Lessons. More in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

## 10. Mentoring conversation prompts

For use with an engineer learning this material: "Which of today's numbers are predictions and which are measurements?", "Show me the line of code that makes this invariant true", "What would make you reverse this decision?", "What does this test not prove?", "If every transfer returned 503 at 3 a.m., what is the first command you run and what do you expect to see?", "Where is a lock held longer than it needs to be?", "In what order does this code lock two accounts, and what if the order were reversed?", "What does the ledger prove that a constraint cannot?", "What does the retry policy do to the worst-case duration of a request?"

## 11. Team working agreement (starter)

1. Predictions are labelled; measurements carry machine, JDK, flags, workload and number of runs.
2. No secret in source, logs, tests, SQL text or command lines; recordings and dumps are sensitive.
3. Every defect fix comes with a test that fails without it; tests for locking and isolation run against real PostgreSQL.
4. Changes touching SQL predicates, transactions, lock order, retry or the ledger need two reviewers.
5. No remote call inside a transaction; every pool, queue and wait is bounded and its size derived from arithmetic that is written down.
6. Review turnaround within one working day; blockers explained with the failure mode.
7. Every operational feature ships with a counter and a runbook entry.
8. ADRs for decisions that are expensive to reverse; each states its reversal trigger.
9. Anything about MongoDB is labelled UNVERIFIED until it has been run.
10. Disagree in writing, decide with a named owner, revisit on evidence.
