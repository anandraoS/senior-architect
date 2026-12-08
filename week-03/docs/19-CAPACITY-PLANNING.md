# 19 - Capacity planning (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Nothing was measured. Every number is ASSUMPTION (an input chosen and to be defended), ILLUSTRATIVE (arithmetic from stated assumptions), ESTIMATE (reasoned from typical behaviour, including every row size) or PREDICTED. Measurement tables are blank; a blank row means NOT EXECUTED. Commands that depend on macOS, Docker Desktop, PostgreSQL or MongoDB behaviour are marked "verify on the Mac". The MongoDB variant is UNVERIFIED wherever it is mentioned. Money is simulated INR in minor units; customers, volumes and prices are fictional.

Week 03 is a single-node laboratory (one JVM, one PostgreSQL 16 container with `max_connections=100`, `deadlock_timeout=500ms`, `mem_limit` 512 MB), so this document does two jobs: it applies the reusable model in [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) to PocketBank, where the scarce resources are database connections, row locks held for the whole transaction, and ledger storage; and it states which parts of the model do not apply yet. Working directory for commands: `week-03`.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [09-SCENARIOS.md](09-SCENARIOS.md), [11-PERFORMANCE.md](11-PERFORMANCE.md) (load profiles), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 .. C-20; known defects in section 8), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) (the measurements that replace the assumptions below), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md).

The two laws that carry this document (Little's Law, L = lambda x W): (1) a pool of N connections, each held W seconds per transaction, completes at most N / W transactions per second; (2) a transfer holds two row locks for its whole transaction, so the throughput on one hot account is bounded by 1 / (lock hold time), whatever the pool size. Bigger pools and more threads do not raise either bound; when the lock is the saturated resource they raise W (waiters hold connections while they wait) and make everything slower, including transfers that never touch the hot account. Optimistic locking turns a hot row into a retry storm instead of a queue. Every input labelled ASSUMPTION below is a guess to be replaced by a measurement from [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) or [11-PERFORMANCE.md](11-PERFORMANCE.md).

## 1. Applicability of the capacity model

| Capacity model topic (heading) | Applies to Week 03? | How |
|---|---|---|
| Purpose and honesty statement | Yes | the status line above; the blank tables at the end |
| Vocabulary (registered, active, in-flight, RPS, TPS, goodput, think time) | Yes | section 3 separates them with one worked set of numbers |
| Closed versus open workload models | Yes | `LoadGenerator` offers both; `TransferClient` is a fixed batch started together (section 3.4) |
| Little's Law, pool table, two bounds | Yes, the core | sections 4 and 5 |
| Connection budget across replicas, workers and administrative headroom | Yes, as arithmetic | section 6 (no replicas run in the lab) |
| Bigger pools and more threads can worsen saturation | Yes | sections 5.4 and 6.4 (the lock convoy) |
| Cache hit ratio, stampede, cold start | No | no cache in PocketBank; Week 13 |
| Checkout conversion, fan-out, write amplification | Partly | 5 tuple writes and 8 index entries per transfer (section 3.2); no fan-out to a broker (outbox in Week 10, messaging in Week 11) |
| Rejections are not free | Yes | a 422 `insufficient_funds` still runs the guarded UPDATE (0 rows); a 503 `try_again` is a failure in the SLO (section 12) |
| Theoretical stress cases (one million sessions, spike, billion per minute) | Partly | a spike is worked in section 13; the billion-per-minute case is hypothetical and hosted in Week 15 |
| Hot SKU: sharding does not help one row | Yes, as the hot account | section 5 and stage 6 of section 11 |
| CPU and core estimates | Yes (formula) | section 10 with ASSUMED CPU per transfer |
| Bandwidth, storage, replica and shard estimates | Partly | storage and index size in sections 8 and 9; replicas and shards as design stages in section 11 (Week 14 hosts them) |
| Queue growth and drain time | Partly | pool and lock queues, section 13 |
| Sensitivity analysis | Yes | section 14 |
| SLO and error budget | Yes | section 12, with 503 `try_again` counted as failure |
| Graceful degradation priorities | Partly | section 15 |
| Why laptop numbers diverge | Yes | section 16 |
| Blank measured-results templates | Yes | section 17 |

## 2. Assumptions A1 .. A22 (every one labelled ASSUMPTION unless stated)

Constants read from the files are labelled SOURCE and are facts of the project; everything else is a guess to be defended and replaced.

| ID | Assumption | Value | Label and source |
|---|---|---|---|
| A1 | Registered customers at stage 1 | 1,000,000 | ASSUMPTION |
| A2 | Share of customers active on a day | 20 percent (200,000) | ASSUMPTION |
| A3 | Transfers per active customer per day | 2 (400,000 transfers per day at stage 1) | ASSUMPTION |
| A4 | Peak-to-daily-average ratio | 10 (salary day, evening) | ASSUMPTION |
| A5 | Reads per active customer per day | 10 statement views plus 20 balance views = 30 (6,000,000 reads per day at stage 1); a third of reads are statement views | ASSUMPTION |
| A6 | Statement read hold (indexed, one statement) / balance read hold | 2 ms / 1 ms (so a read averages 1.33 ms) | ASSUMPTION |
| A7 | Statement round trip on loopback to the container | 0.5 ms | ASSUMPTION (Docker Desktop port forwarding makes this larger on the Mac; measure) |
| A8 | Commit latency (WAL flush) | 2 ms | ASSUMPTION (the Docker virtual disk may be much slower; measure it, section 17.2) |
| A9 | Transaction time W of one committed transfer (connection hold) | 7 statements x 0.5 ms + 2 ms commit + 1 ms application overhead = 6.5 ms | ILLUSTRATIVE from A7, A8 and SOURCE (7 statements per transfer, JDBC adapter) |
| A10 | Lock hold on the row locked FIRST (CONDITIONAL_UPDATE, OPTIMISTIC: from the debit or first versioned write to commit) | 5 x 0.5 + 2 = 4.5 ms | ILLUSTRATIVE from A7 and A8 |
| A11 | Lock hold on the row locked SECOND (CONDITIONAL_UPDATE) | 4 x 0.5 + 2 = 4.0 ms | ILLUSTRATIVE |
| A12 | Lock hold, PESSIMISTIC (from the `FOR UPDATE` select, statement 2 of 7) | 6 x 0.5 + 2 = 5.0 ms | ILLUSTRATIVE |
| A13 | `max_connections`; reserved for the superuser; administrative and monitoring headroom | 100; 3; 10 (includes the reserved 3) | SOURCE (`compose.yaml`); the 3 is the PostgreSQL default; A13 headroom ASSUMPTION |
| A14 | Background workers holding connections | 0 (PocketBank has no scheduled job; Week 02's expiry worker has no analogue) | SOURCE |
| A15 | CPU per committed transfer, application / database | 1.0 ms / 1.5 ms | ASSUMPTION |
| A16 | CPU per read, application / database | 0.4 ms / 0.3 ms | ASSUMPTION |
| A17 | Target utilisation: CPU / hot row lock | 60 percent / 80 percent | ASSUMPTION |
| A18 | Usable write capacity of one primary | 2,500 transfers per second (50 percent of an assumed saturation of 5,000) | ASSUMPTION (depends entirely on hardware and WAL storage) |
| A19 | Row sizes (heap): ledger entry / transfer | 100 B / 120 B | ESTIMATE (section 8.1) |
| A20 | Index entry sizes: ledger `id` primary key / `(transfer_id, direction)` unique / `ledger_entries_account` / `transfers` primary key / `transfers_idempotency_key_key` | 20 / 36 / 32 / 28 / 44 B | ESTIMATE (section 8.1) |
| A21 | Overhead factor for bloat, fill factor and free space | 1.3 | ESTIMATE |
| A22 | Ledger retention | 7 years (regulatory-style); online 13 months | ASSUMPTION |

Constants from the project (SOURCE, `application.properties`, `compose.yaml`, `RetryPolicy`): pool 10 (minimum idle 10), connection timeout 1000 ms, `statement_timeout` 5 s, `lock_timeout` 3 s, transaction timeout 5 s, at most 5 attempts with backoff ceilings 10, 20, 40 and 80 ms between them, `deadlock_timeout` 500 ms, `max_connections` 100, container `mem_limit` 512 MB, `shm_size` 128 MB, PostgreSQL default `shared_buffers` 128 MB.

## 3. Traffic model

### 3.1 The numbers that must not be confused (ILLUSTRATIVE, stage 1)

| Quantity | Calculation | Value |
|---|---|---|
| Registered customers | A1 | 1,000,000 (an identity and storage number) |
| Active customers on a day | A1 x A2 | 200,000 |
| Transfers per day | 200,000 x A3 | 400,000 |
| Daily-average transfer rate | 400,000 / 86,400 | 4.63 per second |
| Peak transfer rate (lambda_t) | 4.63 x A4 | 46.3 per second |
| Reads per day | 200,000 x 30 | 6,000,000 |
| Daily-average read rate | 6,000,000 / 86,400 | 69.4 per second |
| Peak read rate (lambda_r) | 69.4 x A4 | 694.4 per second |
| Busy connections from transfers | lambda_t x W = 46.3 x 0.0065 | 0.30 |
| Busy connections from reads | lambda_r x 0.00133 | 0.93 |
| Busy connections, total (L_db) | 0.30 + 0.93 | 1.23 |

So 1,000,000 customers produce about 46 transfers and 694 reads per second at the peak, and about 1.2 busy connections. The pool is sized from the last number (at a 60 percent target, 2.0 connections), not from the first.

### 3.2 What one transfer costs the database (SOURCE: `JdbcTransferEngine`, `schema.sql`)

| Item | Count | Where |
|---|---|---|
| Statements in one transaction | 7 | key lookup, one existence or lock or versioned read, two account writes, `INSERT transfers`, two `INSERT ledger_entries` |
| Transactions | 1 on JDBC; about 2 on JPA (a read-only pre-check transaction, then the attempt) | [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) CMP-01 |
| Tuple versions written | 5 (2 new account versions, 1 transfer, 2 ledger entries) | `accounts` is updated in place logically but each update writes a new tuple version that vacuum reclaims |
| Index entries inserted | 8 (`transfers`: 2; each ledger row: 3, so 6) | `transfers` primary key and unique key; ledger primary key, unique `(transfer_id, direction)`, `ledger_entries_account` |
| Row locks taken | 2 (`accounts`), in id order | the UPDATEs, or the ordered `FOR UPDATE` select |
| Constraint checks | 4 foreign keys (the transfer's two accounts, the ledger's transfer and account, each ledger row), CHECKs, one unique key | `schema.sql` |

Write amplification: 5 logical business facts (a transfer, two ledger lines, two balance changes) become 5 tuple writes, 8 index entries and WAL for all of them. The two balance changes are the only writes that REWRITE existing rows, and they are the ones that lock.

### 3.3 Read and write mix at the peak (stage 1, ILLUSTRATIVE)

| Operation | Rate (per second) | Database work | Kind |
|---|---|---|---|
| `POST /transfers` | 46.3 | 1 transaction, 7 statements, 2 row locks | write, hot rows possible |
| `GET /accounts/{id}/ledger` (statement) | 231.5 (a third of 694.4) | 1 indexed query (A6: 2 ms) | read |
| `GET /accounts/{id}` and `GET /accounts` (balance) | 462.9 | 1 read (A6: 1 ms) | read |
| `GET /audit/reconciliation` | not part of the customer traffic | 2 queries over all accounts and the whole ledger: cost grows with the ledger, see section 9 | read, scheduled |

Reads are 94 percent of requests (694.4 of 740.7) but each is cheap; the writes are 6 percent and each holds locks. The balance in `accounts` is a PROJECTION of the ledger (17 section 8 item 12): reads of it are the cheapest, and the reconciliation is what proves it is right.

### 3.4 From virtual users to customers (closed model)

`LoadGenerator --users N` has no think time: each virtual user sends the next request as soon as the previous one finishes. N users are N requests in flight, not N customers. `TransferClient` starts C threads together and sends N transfers once: it measures a burst, not a rate. With X completed requests per second and Z the think time of a real customer, the customers a measured throughput could serve is N_customers = X x Z.

| Measured completed throughput X | Customers it could serve at Z = 30 s | Status |
|---|---|---|
| (blank, from `ok_per_s` of a run) |  | NOT EXECUTED |

ILLUSTRATIVE: if a run completed 300 successful reads per second, that is 300 x 30 = 9,000 customers each acting every 30 s, however many virtual users the generator used. Local limits: closed model at most 200 users, open model at most 2,000 requests per second, at most 120 s per run, `TransferClient` at most 2,000 transfers and 100 threads, loopback only. Start at 10, 50 and 100 users and never exceed 200 locally ([11-PERFORMANCE.md](11-PERFORMANCE.md)).

## 4. Transfers per second per pool: N / W

### 4.1 Formula and the project's numbers

Pool bound = N / W. With N = 10 (the default pool) and W = 6.5 ms (A9): 10 / 0.0065 = 1,538 committed transfers per second; this assumes every connection is always busy doing a transfer and nothing else (no reads, no waiting for a lock). It is an upper bound that the CPU bound (section 10) and the hot-row bound (section 5) usually undercut.

| Pool N | W = 2 ms | W = 6.5 ms | W = 10 ms | W = 20 ms | W = 50 ms | W = 206.5 ms (a 200 ms lab gap) |
|---|---|---|---|---|---|---|
| 2 | 1,000 | 308 | 200 | 100 | 40 | 9.7 |
| 5 | 2,500 | 769 | 500 | 250 | 100 | 24.2 |
| 10 | 5,000 | 1,538 | 1,000 | 500 | 200 | 48.4 |
| 20 | 10,000 | 3,077 | 2,000 | 1,000 | 400 | 96.9 |
| 50 | 25,000 | 7,692 | 5,000 | 2,500 | 1,000 | 242.1 |

ILLUSTRATIVE arithmetic, committed transfers per second at most. Halving W doubles the bound at no connection cost, which is why shortening the transaction (fewer statements, no sleeping or external call inside it, an index on every predicate) is the first fix. The lab's `gapMs` is a deliberate way to lengthen W: with `gapMs=2000` the hold is 2,006.5 ms and a pool of 10 completes at most 5 transfers per second.

### 4.2 Why W grows under load, and why the pool is not the only bound

W is not a constant: it is statement time plus lock waits plus commit. When transfers contend on a row, the waiter holds its connection while it waits (the row lock is requested inside the transaction), so W for the waiters becomes the queue wait plus the work. The pool bound must be computed with the W that the workload actually produces, which is why the measured `elapsed_ms` of a hot-account run, not A9, is the number to put into the formula ([18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) CMP-04).

### 4.3 Lab predictions derived from the model (PREDICTED, blank measured column)

| Experiment | Model | Predicted lower bound on `elapsed_ms` | Measured |
|---|---|---|---|
| 200 mixed transfers, 2 accounts, 8 threads (S03-02 shape) | every transfer locks `ACC-A` first (smaller id): hot-row bound 1 / 0.0045 = 222 per second | 200 / 222 = 0.90 s | (blank) |
| 200 transfers all TO `ACC-A`, `CONDITIONAL_UPDATE` (CMP-04 profile H) | same bound; `ACC-A` is the smallest id | 0.90 s | (blank) |
| the same with `PESSIMISTIC` | hold 5.0 ms, bound 200 per second | 1.00 s | (blank) |
| 200 transfers over 20 accounts, 4 clients, `CONDITIONAL_UPDATE` (CMP-04 profile L1) | pool bound 1,538 and no hot row; the client concurrency (4) limits: 4 / 0.0065 = 615 per second | 0.33 s | (blank) |
| two opposite transfers, lock order ID, `gapMs` 200 (CMP-06) | second waits for the first's 200 ms hold, then its own gap | about 0.4 s for the second | (blank) |

These are lower bounds from the model; the cold JVM, JSON parsing and HTTP add to them. A measured value BELOW the bound means an assumption (A7, A8, A10) is too pessimistic; far ABOVE it means something other than the lock or the pool binds.

## 5. Hot-account ceiling: 1 / lock hold time

### 5.1 Why one row serialises writers

An UPDATE takes a row lock that is held until the transaction commits or rolls back. A transfer changes two `accounts` rows, so it holds two row locks for the rest of its transaction. Any second transfer that needs one of the same rows WAITS (READ COMMITTED) for the first to finish. Throughput on one row is therefore at most one transaction per lock hold: 1 / H. Sharding, replicas or a bigger pool do not help one row (CAPACITY_MODEL, "Hot SKU: sharding does not help one row", re-read here for an account).

### 5.2 Which hold applies (read from the code)

With lock order ID the smaller account id is locked FIRST in every transfer, whichever direction the money moves (CONDITIONAL_UPDATE: the debit runs first only if `from < to`, otherwise the credit leg runs first). The first lock is held for the remaining statements and the commit: A10 = 4.5 ms; the second lock for A11 = 4.0 ms; PESSIMISTIC takes both at statement 2 and holds them for A12 = 5.0 ms.

| Strategy | Lock hold on the first-locked row | Ceiling 1 / H | Row locked first |
|---|---|---|---|
| CONDITIONAL_UPDATE (default) | 4.5 ms | 222 per second | the smaller id |
| CONDITIONAL_UPDATE, second-locked row | 4.0 ms | 250 per second | the larger id |
| PESSIMISTIC, lock order ID | 5.0 ms | 200 per second | the smaller id |
| OPTIMISTIC | 4.5 ms (locks only at the two versioned writes), plus wasted attempts | 222 per second of COMMITS, fewer completed requests | the smaller id |

Consequence worth knowing (derived, not measured): a hot account with the SMALLEST id (`ACC-A`, the target of the `hot-account` mode) has the longest possible hold; the same demand on the account with the LARGEST id would be locked last and held for 4.0 ms (250 per second), a small gain that must not be designed around.

### 5.3 Ceiling versus lock hold (ILLUSTRATIVE)

| Hold H | Ceiling 1 / H per second | Meaning |
|---|---|---|
| 1 ms | 1,000 | an ideal one-statement transfer |
| 2 ms | 500 | |
| 4.5 ms | 222 | CONDITIONAL_UPDATE as written (A10) |
| 5.0 ms | 200 | PESSIMISTIC |
| 10 ms | 100 | a slow disk or a remote database (a 5 ms commit) |
| 50 ms | 20 | an external call inside the transaction (never do this) |
| 204.5 ms | 4.9 | a lab `gapMs` of 200 |
| 2,004.5 ms | 0.5 | `gapMs` 2000 (S03-10): the third concurrent transfer waits past `lock_timeout` (3 s) and gets 55P03, retried, then 503 `try_again` |

Utilisation and waiting (M/M/1 form, an upper estimate; deterministic service roughly halves the wait): with offered rate lambda and ceiling mu = 1 / H, utilisation rho = lambda / mu and the mean wait before the lock is rho / (1 - rho) x H. At H = 4.5 ms: rho 0.5 gives 4.5 ms, 0.8 gives 18 ms, 0.9 gives 40.5 ms, 0.95 gives 85.5 ms. The planning target of 80 percent (A17) keeps the mean wait near 4 holds.

### 5.4 The convoy: a hot row drags the whole pool (ILLUSTRATIVE, worst case)

Waiters hold connections. When the offered rate on the hot row exceeds 222 per second, the queue grows until it fills the pool: at most 10 transactions in the database, 9 of them waiting, and a hot transfer then spends 10 x 4.5 = 45 ms in the system (Little's Law check: L = 222 x 0.045 = 10). Unrelated transfers need a connection too: they wait in the pool queue behind hot transfers that hold connections for 45 ms, and are rejected with 503 `db_busy` after the 1000 ms connection timeout when the queue outlasts it. For a mix with a share h of hot transfers, the average connection hold is W_avg = h x 45 + (1 - h) x 6.5 ms and the pool bound falls to 10 / W_avg:

| Hot share h | W_avg (ms) | Total pool bound (per second) | Hot part (per second) | Compared with the hot ceiling of 222 |
|---|---|---|---|---|
| 0 | 6.5 | 1,538 | 0 | no hot row |
| 0.1 | 10.35 | 966 | 97 | below |
| 0.3 | 18.05 | 554 | 166 | below |
| 0.5 | 25.75 | 388 | 194 | below |
| 0.9 | 41.15 | 243 | 219 | at the ceiling |

A hot row that takes half of the offered transfers cuts the whole pool's bound by a factor of about 4 (1,538 to 388) even though only half the traffic touches it. This is the capacity form of "bigger pools and more threads can make lock contention worse": a pool of 50 would hold more waiters, not complete more hot transfers, and would push the wait (and `lock_timeout` risk) up. The mitigations are design changes, not tuning: split the hot balance into sub-accounts, append to the ledger only and project the balance asynchronously, batch (stage 6, section 11), or shorten the transaction so that H falls.

### 5.5 Hot-account mitigation arithmetic (ILLUSTRATIVE)

A merchant account receives 1,000 transfers per second at its peak (ASSUMPTION). Ceiling 222 per second: demand is 4.5 times the ceiling. Splitting the balance into b sub-accounts (each transfer picks one) gives a ceiling of b x 222 per second; for 80 percent utilisation the required b is ceil(1,000 / (0.8 x 222)) = ceil(5.63) = 6 sub-accounts, with a combined ceiling of 1,332 per second and utilisation 75 percent. The price: the merchant balance is the SUM of 6 rows (a read that must aggregate, or a periodic roll-up), the funds check cannot apply to the merchant side (a credit never fails for insufficient funds), and an auditor must reconcile the merchant total from the ledger. Ledger-only append (insert a credit line, no UPDATE on the merchant row) removes the lock entirely: inserts into `ledger_entries` do not conflict with each other, only the asynchronous projection updates the balance, in batches (a batch of 100 credits per UPDATE multiplies the ceiling by 100 for that row).

## 6. Connection budget across replicas, poolers and administrative headroom

### 6.1 Formula (CAPACITY_MODEL, "Connection budget across replicas, workers and administrative headroom")

```text
total connections = replicas x pool + workers + admin headroom
application budget = max_connections - admin headroom - replication - workers
```

Every PocketBank replica opens `pool` connections at start-up and keeps them (`minimum-idle` equals the pool size), so the total is replicas x pool at all times, not a function of load. With the MongoDB adapter the application still opens its PostgreSQL pool (the DataSource is created either way), so a Mongo start uses connections too.

### 6.2 ILLUSTRATIVE worked example (all inputs ASSUMPTIONS from A13 and A14; read the real value with `bash scripts/db.sh psql -- -At -c "SHOW max_connections"`, verify on the Mac)

| Input | Value |
|---|---|
| M, `max_connections` | 100 |
| A, administrative and monitoring headroom (3 reserved for the superuser by default, plus monitoring, migration and `db.sh` sessions) | 10 |
| B, replication and backup | 0 (none configured) |
| K, workers | 0 (A14) |
| Application budget = 100 - 10 - 0 - 0 | 90 |
| Replicas | 4 |
| Surge during a rolling update | 2 pods |
| Per-replica pool, steady = floor(90 / 4) | 22 |
| Per-replica pool, rolling = floor(90 / (4 + 2)) | 15 |
| Need at stage 2 (section 11): 6.1 busy connections at the peak, 10.2 at the 60 percent target | 10 for the whole fleet |
| Chosen pool per replica | 10 |
| Worst case total = (4 + 2) x 10 + 10 | 70, at most 100 |

Growth table (pool as stated; total = pods in a roll x pool + A with A = 10, K = 0):

| Replicas | Surge | Pods during a roll | Pool | Total connections | At most 100? |
|---|---|---|---|---|---|
| 2 | 1 | 3 | 10 | 40 | yes |
| 4 | 2 | 6 | 10 | 70 | yes |
| 6 | 2 | 8 | 10 | 90 | yes |
| 8 | 2 | 10 | 10 | 110 | NO |
| 8 | 2 | 10 | 8 | 90 | yes |
| 12 | 2 | 14 | 6 | 94 | yes |
| 20 | 2 | 22 | 4 | 98 | yes, but a pool of 4 per replica needs a pooler to be efficient |
| 50 | 5 | 55 | 10 | 560 | NO: a pooler is mandatory |

Autoscaling changes the replica count; the budget must be recomputed for the MAXIMUM replica count, or a connection pooler (PgBouncer in transaction mode, CONCEPTUAL here) must sit in front of PostgreSQL. A pooler with a server pool of P connections shares them between all replicas: with P = 20 the transfer bound is 20 / 0.0065 = 3,077 per second for the whole fleet, independent of the replica count. A pooler in transaction mode does NOT preserve session state across clients: the project sets `statement_timeout` and `lock_timeout` through the connection init SQL (session `SET`), so behind a pooler they must move to role-level settings (`ALTER ROLE pocketbank_app SET statement_timeout = '5s'`, CONCEPTUAL, UNVERIFIED) or the timeouts silently disappear (check C-20 is about the session form only).

### 6.3 The laboratory's own connections

| Consumer | Connections | Note |
|---|---|---|
| Application instance on 20301 (any adapter) | pool size (default 10; `--pool N`, 1..50) | open from start-up; Mongo start also opens it |
| `/lab/isolation-probe` | 2 of the pool's connections for the probe duration | refuses a pool below 3 (17 section 8 item 15); not extra connections |
| `db.sh` sessions (psql, activity, invariants, plan, locks) | 1 each, short lived | `activity` excludes `psql` sessions from `app_connections` |
| Test run (`bash scripts/test.sh`) | one cached Spring context pool of 10, plus at most one more while a class with its own properties runs | tests run against the schema `pocketbank_test` |
| Reserved for the superuser | 3 | default |

ILLUSTRATIVE total in the worst lab situation (application, a test run with a second context, and two `db.sh` sessions): 10 + 10 + 10 + 2 + 3 = 35, well under 100. Verify with `bash scripts/db.sh activity` (the key `app_connections`). Memory arithmetic (ESTIMATE): 128 MB shared buffers + 35 connections x about 7 MB = about 373 MB, inside the 512 MB container limit; 100 connections would need about 828 MB and could be killed by the container limit. The lab therefore stays far below `max_connections`; Docker Desktop's VM memory is the real limit (check C-18, two database containers when the Mongo profile runs).

### 6.4 Why the pool is not sized from the thread count

| Sizing rule | Result for this app | Verdict |
|---|---|---|
| One connection per Tomcat thread (`threads.max` 200) | 200 per replica | one replica already exceeds `max_connections`; wrong |
| One connection per customer session | 200,000 at stage 1 | absurd |
| From measured saturation and W (section 4) at the 60 percent target | stage 1: 2 connections; stage 2: 10 | right; the default of 10 is a generous lab value and a reasonable production starting point |

A larger pool also lengthens waiters' holds when the bottleneck is a row lock (section 5.4): the pool is a limit on harm, and a small one is a feature.

## 7. Retry amplification on a hot row

### 7.1 The retry policy as numbers (SOURCE: `RetryPolicy`, `TransferService`)

At most 5 attempts of `engine.transfer`. Before attempt k + 1 the thread sleeps a random time, uniform on 0 .. min(200, 10 x 2^(k-1)) ms, so the ceilings are 10, 20, 40, 80 ms and the expected total sleep over a request that uses all 5 attempts is 5 + 10 + 20 + 40 = 75 ms (at most 150 ms). The 5th failure is not followed by a sleep: the request ends as 503 `try_again` with `Retry-After: 1`, `exhausted` +1 and the money NOT moved. Only `RetryableTransferException` is retried (kinds `SERIALIZATION`, `DEADLOCK`, `VERSION_CONFLICT`, `LOCK_TIMEOUT`, `MONGO_TRANSIENT`); business errors, injected failures and unknown exceptions are not. Every attempt takes its own connection from the pool and can wait up to 1000 ms for it (a failure to get one is 503 `db_busy` and is NOT retried).

Worst-case time of one request (PREDICTED from the settings): 5 attempts x (up to the 5 s transaction timeout) + at most 150 ms of sleep = about 25.15 s; a realistic hot-row request is tens of milliseconds.

### 7.2 Optimistic locking on a hot row: the synchronous worst case (ILLUSTRATIVE)

Assume k transfers reach the same hot row together, all read version v, and the first writer commits; at READ COMMITTED the others block on the row lock held by the winner, then fail their `version = :v` predicate (0 rows) and retry. One commit per round, and k - 1 retries into the next round. With the 5-attempt budget:

| Contenders k | Attempts (k + (k-1) + ... for at most 5 rounds) | Commits | Exhausted (503 `try_again`) | Attempts per commit |
|---|---|---|---|---|
| 2 | 3 | 2 | 0 | 1.5 |
| 3 | 6 | 3 | 0 | 2.0 |
| 5 | 15 | 5 | 0 | 3.0 |
| 6 | 20 | 5 | 1 | 4.0 |
| 8 | 30 | 5 | 3 | 6.0 |
| 10 | 40 | 5 | 5 | 8.0 |

For contrast `CONDITIONAL_UPDATE` and `PESSIMISTIC` need exactly k attempts for k commits (amplification 1.0): the lock queue replaces the retries, and the last of k = 10 waiters finishes after 10 x 4.5 = 45 ms. In-flight contenders are capped by the pool (10), so k above 10 waits in the pool queue first. Wasted work per failed attempt (ILLUSTRATIVE): the key lookup, the versioned read and the failed write (3 statements, 1.5 ms) plus the wait for the winner's remaining hold (up to 4.5 ms): about 6 ms of connection time, the same as a committed transfer. At k = 10, 35 wasted attempts burn 35 x 6 = 210 ms of connection time to commit 5 transfers.

### 7.3 What jitter changes

The synchronous worst case needs the losers to retry at the same instant. Full jitter spreads them: the first retry is uniform over 0..10 ms (9 losers in a 10 ms window against a 4.5 ms service time still collide), the second over 0..20 ms, the third over 0..40 ms, the fourth over 0..80 ms. By the fourth retry 9 contenders occupy a window of 80 ms against 9 x 4.5 = 40.5 ms of work (about 50 percent utilisation), so most conflicts resolve before the budget ends. The real amplification should lie between 1 and the table; the number of `exhausted` requests at k = 10 should be far below 5 (LOW confidence). A shorter budget (`--max-attempts 2`) cuts the wasted work and raises `exhausted`: the conflict becomes a customer-visible 503 instead of latency. Measure with CMP-04 profile H and variant V3.

### 7.4 Retry amplification at the client and at the SLO

A client that retries a 503 `try_again` with the SAME Idempotency-Key is safe (the key store is the unique constraint, so a retry replays or commits once, 17 section 8 item 18) but it multiplies offered load: a 50 percent failure rate with 3 client retries multiplies attempts by 1 + 0.5 + 0.25 + 0.125 = 1.875 (CAPACITY_MODEL, "Rejections are not free" and the overload discussion), on top of the server-side attempts of section 7.2. A client that retries with a NEW key after a timeout can double-pay; no client in this project does. Honour `Retry-After` and add client-side jitter, otherwise 503s synchronise the clients into a second spike (section 13).

## 8. Ledger growth and storage arithmetic

### 8.1 Row and index sizes (all ESTIMATE; measure with the query in section 8.4 after loading data)

| Object | Calculation | Size (ESTIMATE) |
|---|---|---|
| `ledger_entries` heap tuple | 24 B header + `id` 8 + `transfer_id` uuid 16 + `account_id` text (short varlena, about 8) + `direction` text ('CREDIT' about 7) + `amount_minor` 8 + `balance_after_minor` 8 + `created_at` 8, with alignment, plus a 4 B line pointer | 100 B (A19) |
| `ledger_entries` indexes | primary key `id` (8 B tuple header + 8 B key, with b-tree fill) 20 B; `unique (transfer_id, direction)` (header + 16 + about 8) 36 B; `ledger_entries_account (account_id, id DESC)` (header + about 8 + 8) 32 B | 88 B (A20) |
| One ledger row, table plus indexes | 100 + 88 | 188 B, use 190 B |
| `transfers` heap tuple | 24 header + uuid 16 + `idempotency_key` text (up to 64, typical 32) + `from_account` 6 + `to_account` 6 + `amount_minor` 8 + `created_at` 8, with alignment and line pointer | 120 B (A19) |
| `transfers` indexes | primary key uuid 28 B; `transfers_idempotency_key_key` 44 B | 72 B (A20) |
| One transfer row, table plus indexes | 120 + 72 | 192 B, use 190 B |
| One committed transfer (2 ledger rows + 1 transfer row) | 2 x 190 + 190 | 570 B raw; x 1.3 = 741 B with overhead (A21) |
| `accounts` | one row per account, updated in place logically; dead versions are reclaimed by autovacuum | bounded by the account count; the churn shows as WAL, not growth |

The indexes are 248 of the 570 bytes (43 percent) of every transfer: the `idempotency_key` index never shrinks (17 section 8 item 18: keys never expire), and `ledger_entries_account` is the price of the statement query ([18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) CMP-02).

### 8.2 Growth at stage 1 (A1 to A4: 400,000 transfers per day; ILLUSTRATIVE)

| Quantity | Calculation | Value |
|---|---|---|
| Ledger rows per day | 400,000 x 2 | 800,000 |
| Raw storage per day | 400,000 x 570 B | 228 MB |
| With overhead (A21) | 228 x 1.3 | 296 MB per day |
| Ledger rows per year | 800,000 x 365 | 292,000,000 |
| Storage per year | 296 MB x 365 | 108 GB |
| Seven-year retention (A22) | 108 GB x 7 | 757 GB |
| Ledger share of every transfer's bytes | 380 / 570 | 66.7 percent |
| WAL per transfer (ESTIMATE: 5 tuples, 8 index entries, commit record; more after a checkpoint because of full-page images) | about 2 KB steady, up to 8 KB | at the peak 46.3 per second: about 93 KB per second |

### 8.3 Growth by stage (A3 and A4 scaled by customers; ILLUSTRATIVE)

| Stage | Customers | Transfers per day | Ledger rows per day | Storage per day (x 1.3) | Storage per year | Peak partition size if partitioned monthly | If partitioned weekly |
|---|---|---|---|---|---|---|---|
| 1 | 1,000,000 | 400,000 | 800,000 | 0.30 GB | 108 GB | 24 M rows, about 5.9 GB | about 1.4 GB |
| 2 | 5,000,000 | 2,000,000 | 4,000,000 | 1.48 GB | 541 GB | 120 M rows, about 29.6 GB | about 6.9 GB |
| 3 | 20,000,000 | 8,000,000 | 16,000,000 | 5.93 GB | 2.16 TB | 480 M rows, about 118 GB | about 27.7 GB |
| 4 | 50,000,000 | 20,000,000 | 40,000,000 | 14.8 GB | 5.41 TB | 1.2 B rows, about 296 GB (too large to vacuum and index comfortably) | 280 M rows, about 69 GB |
| 5 | 200,000,000 | 80,000,000 | 160,000,000 | 59.3 GB | 21.6 TB (5.4 TB per shard with 4 shards) | per shard 300 M rows monthly, about 74 GB | about 17 GB per shard |

A partition of at most a few tens of gigabytes keeps vacuum, index builds and `pg_dump` of one partition tractable (ESTIMATE of a comfortable ceiling). Partitioning also lets old partitions be detached and archived instead of deleted, which the append-only trigger would reject anyway (`DELETE` on `ledger_entries` raises P0001; a detach is not a row delete). The constraints of partitioning this ledger are in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) (a unique key on a partitioned table must contain the partition key).

### 8.4 Measure instead of guess (RUNNABLE after loading data; verify on the Mac)

```bash
bash scripts/db.sh psql -- -c "SELECT relname, pg_size_pretty(pg_total_relation_size(oid)) AS total, pg_size_pretty(pg_relation_size(oid)) AS heap FROM pg_class WHERE relnamespace = 'pocketbank'::regnamespace AND relkind = 'r' ORDER BY pg_total_relation_size(oid) DESC"
bash scripts/db.sh psql -- -c "SELECT indexrelid::regclass AS index, pg_size_pretty(pg_relation_size(indexrelid)) AS size FROM pg_index WHERE indrelid IN ('ledger_entries'::regclass, 'transfers'::regclass) ORDER BY pg_relation_size(indexrelid) DESC"
```

Divide each total by `SELECT count(*)` of the table to replace A19 and A20 with measured bytes per row (the lab holds a handful of rows, so measure after `bash scripts/run-scenario.sh S03-02` or a larger `TransferClient` batch; tiny tables are dominated by fixed page overhead).

## 9. Index size and query plan cost reasoning

### 9.1 Index size and depth (ESTIMATE)

`ledger_entries_account (account_id, id DESC)` costs about 32 B per ledger row (A20). At stage 1 after one year (292 M rows) that is 292,000,000 x 32 = 9.3 GB. A b-tree page of 8 KB holds about 230 entries at the default leaf fill factor (8192 x 0.9 / 32), so the depth is ceil(log base 230 of rows): 292 M gives log10(2.92e8) / log10(230) = 8.47 / 2.36 = 3.6, so 4 levels; 14.6 B rows (stage 4 after one year) give 10.16 / 2.36 = 4.3, so 5 levels. One more level is one more page read per lookup, not a different order of magnitude: index access scales with the logarithm of the table, a sequential scan with the table.

The lab's `plan_entries_idx_account` over 100,000 rows with about 28 B per entry is about 2.8 MB and, with 230 entries per page, 435 leaf pages under one internal level and a root: 3 levels (ESTIMATE).

### 9.2 Plan cost on the lab table (ILLUSTRATIVE; the planner's defaults: `seq_page_cost` 1.0, `cpu_tuple_cost` 0.01, `cpu_operator_cost` 0.0025, `random_page_cost` 4.0)

| Plan for `WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20` | Work | Planner cost units (ESTIMATE) | Buffers (ESTIMATE) |
|---|---|---|---|
| `Seq Scan` on `plan_entries_noidx` (100,000 rows, about 125 tuples per page, so 800 pages), filter, top-N sort of 100 rows | read all 800 pages, test 100,000 rows | 800 x 1.0 + 100,000 x 0.01 + 100,000 x 0.0025 = 2,050 | about 800 |
| `Index Scan` on `plan_entries_idx_account` (3 index levels, the 100 entries of one account sit in 1 or 2 leaf pages, 20 heap fetches because the account's rows are interleaved across the heap) | descend 3 levels, read 20 entries, fetch 20 heap tuples | about 4.0 x (3 + 20) = 92 plus a few CPU units, so near 100 | about 23 to 24 |

Ratio: cost about 20x, buffers about 35x. The ratio is a property of the shape (selective predicate, small limit), not of a number to remember. Scaling to the production ledger (ILLUSTRATIVE): the heap tuple is about 100 B (A19), so about 78 tuples per page; 292 M rows are 3.74 M pages = 30.7 GB. A sequential scan at an assumed 500 MB per second from cache or SSD (ESTIMATE) takes 61 s, far beyond the 5 s `statement_timeout`, so every statement request without the index would answer 504 `deadline_exceeded` after holding a connection for 5 s: the pool bound for that endpoint would be 10 / 5 = 2 requests per second. With the index: 5 levels plus up to 20 heap pages, 25 buffers, 2.5 to 12.5 ms at 0.1 to 0.5 ms per buffer (cache versus SSD, ESTIMATE): a hold of a few milliseconds, which is the A6 value.

### 9.3 The reconciliation is the one full scan the system needs

`GET /audit/reconciliation` runs `RECON_ACCOUNTS` (join of `accounts` and ALL ledger entries, grouped), `RECON_LEDGER_COUNT` and `RECON_UNPAIRED` (per transfer, two correlated subqueries that use the unique index `(transfer_id, direction)`): its cost grows with the ledger, and on 292 M rows it is minutes of work that would hit the 5 s statement timeout. At scale it must become incremental (reconcile a day or a partition at a time, compare with a stored checkpoint balance per account) and run against a replica or a snapshot, never on the transfer path's connections. That is an evolution trigger, not a lab problem ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)).

### 9.4 Checking the plan in the lab (RUNNABLE, verify on the Mac)

```bash
bash scripts/seed-plan-lab.sh
bash scripts/db.sh plan
bash scripts/db.sh psql -- -c "SELECT pg_size_pretty(pg_total_relation_size('plan_entries_noidx')) AS noidx, pg_size_pretty(pg_total_relation_size('plan_entries_idx')) AS idx, pg_size_pretty(pg_relation_size('plan_entries_idx_account')) AS the_index"
```

Compare the reported `Buffers` and page counts with the 800 and 23 of the table above; a difference means a row-size assumption is wrong, which is the point of the exercise ([18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) CMP-02).

## 10. CPU, memory and network

### 10.1 CPU (formula from CAPACITY_MODEL, "CPU and core estimates"; ASSUMED values A15, A16)

Demand at the stage-1 peak (46.3 transfers and 694.4 reads per second), ILLUSTRATIVE:

| Tier | Calculation | Cores demanded | At 60 percent target |
|---|---|---|---|
| Application | 46.3 x 0.0010 + 694.4 x 0.0004 = 0.046 + 0.278 | 0.32 | 0.54: one replica of 1 to 2 vCPU |
| Database | 46.3 x 0.0015 + 694.4 x 0.0003 = 0.069 + 0.208 | 0.28 | 0.46: one small primary |

At stage 3 (925.9 transfers and 13,889 reads per second): application 0.926 + 5.56 = 6.5 cores (10.8 at 60 percent); database 1.39 + 4.17 = 5.56 cores (9.3 at 60 percent). The reads dominate the database CPU 3 to 1, which is the trigger for read replicas (stage 3): moved to replicas, the primary needs only 1.39 / 0.6 = 2.3 cores for transfers (4 vCPU) and two replicas of 4 vCPU carry the reads (4.17 / 0.6 = 7 cores). The laptop cannot reproduce these numbers: the load generator, the JVM, Docker's VM and PostgreSQL share the same cores (CAPACITY_MODEL, "Why laptop numbers diverge from production"). Method for a real value: process CPU time divided by completed requests over a steady window (JFR `jdk.CPULoad` through `start.sh --jfr .run/NAME.jfr`, or `ps`; container CPU from `docker stats`, verify on the Mac).

### 10.2 Memory

| Component | Estimate (ESTIMATE) | Basis |
|---|---|---|
| JVM heap per instance | 512 MB | `start.sh --heap`, default `POCKETBANK_HEAP` or 512m |
| Platform threads | up to 200 x about 1 MB reserved stack | `server.tomcat.threads.max` 200; virtual threads are off (`spring.threads.virtual.enabled=false`) |
| PostgreSQL container | `mem_limit: 512m`, `shm_size: 128m` | `compose.yaml` |
| PostgreSQL backends | about 5 to 10 MB resident per backend plus `work_mem` (default 4 MB) per sort | typical behaviour, verify on the Mac |
| Shared buffers | 128 MB (default, not changed) | at stage 1 the hot index pages fit; a production ledger needs a fraction of its index cached |
| MongoDB container (profile `mongo`, UNVERIFIED) | `mem_limit: 1g` | `compose.yaml`; the WiredTiger cache takes about half of RAM minus 1 GB by default, UNVERIFIED |

### 10.3 Network (ILLUSTRATIVE)

A transfer response is about 250 B of JSON plus headers (ASSUMPTION 0.8 KB with headers). Stage 1 peak: 740.7 requests x 0.8 KB = 593 KB per second, under 5 Mbit per second; the database traffic is about 7 statements x 0.3 KB per transfer plus the reads, under 1 MB per second. Loopback in the lab has near-zero latency; every millisecond of real network time per statement adds 7 ms to W (7 round trips) and therefore multiplies the lock hold H by 5 / 4.5 per millisecond added to each statement, which is why a remote database multiplies the hot-row problem: at 2 ms per round trip A10 becomes 5 x 2 + 2 = 12 ms and the ceiling falls from 222 to 83 per second.

## 11. Scaling stages

All stage inputs are ASSUMPTIONS (A1 to A22); arithmetic is ILLUSTRATIVE. Transfers per second use A3 and A4 (peak = customers x 0.4 / 86,400 x 10); reads use A5 (peak = customers x 6 / 86,400 x 10); busy connections L_db = transfers x 6.5 ms + reads x 1.33 ms.

| Stage | Customers | Peak transfers per second | Peak reads per second | Busy connections L_db | At 60 percent | What changes | Trigger to move on (ASSUMPTION) |
|---|---|---|---|---|---|---|---|
| 0 Lab | not applicable | set by the client, at most 200 users or 2,000 per second | not applicable | not applicable | not applicable | 1 JVM, pool 10, 1 container | not applicable |
| 1 Single node | 1,000,000 | 46.3 | 694 | 0.30 + 0.93 = 1.23 | 2.1 | one application replica, one PostgreSQL primary with backups, pool 10, the index on `ledger_entries (account_id, id DESC)` | availability objective of 99.9 percent (a second replica), or application CPU above 60 percent |
| 2 Pooler | 5,000,000 | 231.5 | 3,472 | 1.50 + 4.63 = 6.13 | 10.2 | 2 to 4 replicas (availability, rolling update), PgBouncer in transaction mode with role-level timeouts so replicas x pool stops constraining `max_connections` | replicas x pool above the application budget (90) during a roll, or `pending` above 0 for more than 5 s |
| 3 Read replicas for statements | 20,000,000 | 925.9 | 13,889 | 6.02 + 18.52 = 24.5 | 40.8 (primary alone: 10.0) | statement and balance reads go to 1 to 2 replicas; transfers and the reconciliation stay on the primary; read-your-writes handled by reading the primary right after a transfer (the replica lags) | database CPU above 60 percent with reads above 70 percent of it |
| 4 Partitioned ledger | 50,000,000 | 2,314.8 | 34,722 | 15.05 + 46.30 = 61.3 | 102 (primary alone: 25.1) | `ledger_entries` partitioned by time (weekly), old partitions detached and archived, reconciliation per partition | a ledger partition above about 30 GB (ESTIMATE), or vacuum and index maintenance falling behind |
| 5 Sharded accounts | 200,000,000 | 9,259 | 138,889 | per shard (4): 15.05 | 25.1 per shard | accounts hashed by id to 4 shards (peak / A18 usable 2,500 = 3.7, so 4), each a primary with its own ledger; a transfer between accounts on different shards is no longer one local transaction (saga with a clearing account, CONCEPTUAL) | one primary above 80 percent of A18 |
| 6 Split hot balances | independent of customers | hot account demand 1,000 against a ceiling of 222 | not applicable | not applicable | not applicable | b = 6 sub-accounts or ledger-only append with an asynchronous projection (section 5.5) | hot-row demand above 80 percent of the ceiling: 0.8 x 222 = 178 per second on one account |

Stage arithmetic: stage 3 transfers 925.9 x 0.0065 = 6.02; reads 13,889 x 0.001333 = 18.52; total 24.5; at 60 percent 40.8 (fits 90, but the CPU says replicas). Stage 4 total 61.3 connections busy needs 102 at the target, above the 90-connection budget of section 6, which is why a pooler and read replicas must both exist by then. Stage 5: the application budget per shard is 90; the 25.1 needed per shard fits. The cross-shard transfer is the real change at stage 5: the single-transaction atomicity this whole week demonstrates does not survive a shard boundary, so the design choice (keep both accounts of a transfer on one shard when possible, saga otherwise) belongs in an ADR before any code ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), "extracting a service" and "event-sourced ledger").

```mermaid
flowchart LR
    B0["Lab: pool and lock hold time, pool 2 to 10"] --> B1["Stage 1: nothing binds, hot rows only on purpose"]
    B1 --> B2["Stage 2: connections across replicas, then the pooler"]
    B2 --> B3["Stage 3: database CPU from reads, then read replicas"]
    B3 --> B4["Stage 4: ledger size, vacuum and index maintenance, then partitioning"]
    B4 --> B5["Stage 5: primary write capacity, then shards and cross-shard transfers"]
    B1 -. "any stage: one hot account" .-> B6["Stage 6: row lock ceiling 1 over hold, then split balances"]
```

| Stage | First bound to bind | Evidence you would watch | Move |
|---|---|---|---|
| Lab | pool over W, or the hot-row lock | `pending` above 0, `db_busy`, `db.sh locks` | shorter transaction, bounded retry, ordered locks |
| 1 | none | CPU, p99 | nothing |
| 2 | connections: replicas x pool | `app_connections` against 90, pool `pending` | pooler, smaller pool per replica |
| 3 | database CPU from reads | CPU above 60 percent, statement p99 | read replicas for statements |
| 4 | ledger size | partition and index size, autovacuum lag | partition, detach and archive, incremental reconciliation |
| 5 | primary write rate | commit latency, WAL rate, transfers per second against A18 | shards, saga for cross-shard transfers |
| 6 | one row lock | `waiting_sessions` and one `blocking_pids`, p99 of transfers touching the account | split balances, ledger-only append, batching |

## 12. SLOs and an error budget (ILLUSTRATIVE; method from CAPACITY_MODEL, "SLO and error-budget example")

The laboratory itself has no SLO. The objectives below show the method for a hypothetical production deployment of PocketBank, with 503 `try_again` and 503 `db_busy` COUNTED AS FAILURES.

### 12.1 SLIs and SLOs (30-day window)

| Journey | SLI | SLO |
|---|---|---|
| Transfer availability | fraction of `POST /transfers` that return a correct result: 201 (committed), 200 (replay), 400 `invalid_request`, 404 `unknown_account`, 422 `insufficient_funds` and 422 `idempotency_key_reused` are correct results; 503 `try_again`, 503 `db_busy`, 504 `deadline_exceeded`, 500 `internal_error` count against the budget (500 `injected_failure` exists only in lab mode) | 99.9 percent |
| Transfer latency | fraction of committed transfers answered within 300 ms | 99 percent |
| Statement and balance reads | fraction of `GET /accounts...` answered 200 within 300 ms | 99.5 percent |
| Reconciliation correctness | fraction of reconciliation samples with `ok:true` | 100 percent: any violation is an incident (INV-TOTAL, INV-LEDGER, INV-PAIRED), not a budget item |
| Idempotency | a replay of a committed key answers 200 `replayed:true` with the same transfer id | 100 percent |

Why `try_again` counts: it is a visible failure for the customer even though the money did NOT move. A client that retries with the same key usually succeeds on the second call, but the first call still failed; counting every 503 is the strict, conservative policy and the one used here. A policy that counts only requests still failing after a client retry (a user-journey SLI) is gentler and valid; state which one is used before alerting on it. 422 `insufficient_funds` is NOT a failure: it is the correct answer.

### 12.2 Error budget for transfers

Budget = 1 - 0.999 = 0.1 percent. A 30-day window is 30 x 24 x 60 = 43,200 minutes.

- Time view: 0.1 percent of 43,200 = 43.2 minutes of complete unavailability if traffic were uniform.
- Request view (stage 1): 400,000 transfers per day x 30 = 12,000,000 transfers; the budget allows 12,000 failures.
- Peak-weighted view: at the peak of 46.3 transfers per second, 12,000 / 46.3 = 259 s, about 4.3 minutes of complete failure at the peak rate exhausts the month. A 5-minute total failure at the peak costs 13,890 failures, 116 percent of the budget.
- A hot-account event (section 5): a merchant receives 1,000 transfers per second against a ceiling of 222. If the surplus is rejected (503 `db_busy` after the connection timeout, or 503 `try_again` after 5 lost optimistic rounds), 778 failures per second x 60 s = 46,680 failures in one minute: 3.9 times the whole monthly budget, and the convoy of section 5.4 also fails the unrelated transfers. With 6 sub-accounts (section 5.5) the same demand is within the combined ceiling of 1,332 per second and costs nothing.
- Retry storm cost: the optimistic synchronous worst case of section 7.2 at k = 10 has 5 of 10 requests ending as `try_again`: a 50 percent failure rate for that wave.
- Insufficient funds is not an error: 422 answers are correct results by definition.

### 12.3 Burn rate

Burn rate = observed error rate / budget rate. At a burn rate of 14.4 the 30-day budget is exhausted in 30 / 14.4 = 2.08 days and one hour of burn consumes 14.4 / 720 = 2 percent of the monthly budget; at a 14.4 burn the transfer error rate would be 1.44 percent. At a 1 percent `try_again` rate the burn is 10 and the budget lasts 3 days. A fast-burn alert at 14.4 over one hour and a slower one at a lower rate over a longer window are common starting points; tune them from your own incident data. Leading indicators in this project: pool `pending` above 0 for more than a few seconds, `exhausted`, `lockTimeouts`, `versionConflicts` and `deadlocks` rising in `GET /admin/stats`, `waiting_sessions` in `bash scripts/db.sh activity` and `db.sh locks`, and any `ok:false` from the reconciliation ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)).

### 12.4 Latency budget check

At a hot-row utilisation of 80 percent (A17) the mean lock wait is 4 holds, about 18 ms (M/M/1 form), plus W of 6.5 ms: about 25 ms mean, with a tail several times that; far inside 300 ms. At the convoy of section 5.4 a hot transfer takes 45 ms, still inside; the SLO breaks on availability (503), not on latency, which is why `db_busy` and `try_again` must be on the dashboard next to p99.

## 13. Queue growth and drain time

### 13.1 The pool and lock queues at lab scale

| Quantity | Calculation | Value (ILLUSTRATIVE) |
|---|---|---|
| Longest pool wait | `connection-timeout` | 1000 ms, then 503 `db_busy` (not retried) |
| Longest lock wait | `lock_timeout` | 3000 ms, then 55P03, a retryable `LOCK_TIMEOUT`, then 503 `try_again` after 5 attempts (17 section 8 item 50) |
| Longest transaction | transaction timeout | 5 s, then 504 `deadline_exceeded` |
| Pool queue bound without a lane | connection timeout x pool completion rate = 1.0 s x 1,538 per second | at most about 1,500 waiters, each up to 1 s |
| Hot-row queue bound | pool size - 1 | 9 waiters, each waiting at most 9 x 4.5 = 40.5 ms |

Week 02's admission lanes are not used in PocketBank (Week 02 already built them, [../../week-02/docs/19-CAPACITY-PLANNING.md](../../week-02/docs/19-CAPACITY-PLANNING.md)); in Week 03 the bounds are the three timeouts above, so overload ends as 503 or 504 with a bounded wait, never as an unbounded queue.

### 13.2 A payday spike at stage 2 (ILLUSTRATIVE)

ASSUMPTIONS: all 231 peak transfers per second of stage 2 arrive in the same second as a 10x burst (2,315 offered in one second), sustainable capacity mu = 1,538 per second (the pool bound at W = 6.5 ms), arrivals afterwards back at 231 per second.

| Quantity | Calculation | Value |
|---|---|---|
| Completed during the spike second | mu | 1,538 |
| Excess if everything queued without a bound | 2,315 - 1,538 | 777 |
| Wait of the newest queued request | 777 / 1,538 | 0.5 s (inside the 1 s pool timeout) |
| Drain time after the spike | 777 / (1,538 - 231) | 0.6 s |
| If the burst were 5,000 per second | excess 3,462, wait 2.25 s | the oldest 1 s of waiters time out: about 1,538 requests answer 503 `db_busy` |
| Retry storm if all rejected clients retry after exactly 1 s | arrivals in that second | 1,538 plus new arrivals: a second spike |
| Retries spread by jitter over 10 s | 1,538 / 10 | 154 per second, within the spare capacity of 1,538 - 231 = 1,307 per second |

With a hot row the spike is not the pool but the lock: the same 2,315 offered to one account against a ceiling of 222 per second leaves 2,093 in excess, a 9.4 s queue that never forms because the pool and `lock_timeout` cut it first (10 in the pool, the rest rejected after 1 s).

## 14. Sensitivity analysis (one assumption at a time; base: stage 1)

Base: 46.3 transfers and 694.4 reads per second, 1.23 busy connections (2.05 at 60 percent), hot-row ceiling 222 per second.

| Changed assumption | New value | Peak transfers per second | Busy connections | At 60 percent | Effect |
|---|---|---|---|---|---|
| A3 transfers per customer per day | 4 (from 2) | 92.6 | 0.60 + 0.93 = 1.53 | 2.55 | linear in transfers; a hot row is unaffected by customer count |
| A4 peak factor | 20 (from 10) | 92.6 | 2.46 | 4.1 | 2x connections |
| A9 transaction time W | 13 ms (from 6.5) | 46.3 | 0.60 + 0.93 = 1.53 | 2.55; pool bound halves to 769 | halving W doubles the pool bound |
| A10 first lock hold | 9 ms (from 4.5) | 46.3 | unchanged | unchanged | hot-row ceiling halves to 111 per second; connections unaffected |
| A7 round trip | 2 ms (a remote database; from 0.5) | 46.3 | W = 7 x 2 + 2 + 1 = 17 ms: 0.79 + 0.93 | 2.9 | pool bound 588 per second; hot ceiling 83 per second (section 10.3) |
| A8 commit | 10 ms (a slow virtual disk; from 2) | 46.3 | W = 14.5 ms: 0.67 + 0.93 | 2.7 | hot ceiling falls to 1 / (5 x 0.5 + 10) = 80 per second |
| Pool size N | 50 (from 10) | 46.3 | unchanged | unchanged | pool bound 7,692; hot ceiling unchanged: a bigger pool does not raise it |
| Hot share h at 100 percent offered load = bound | 0.5 | not applicable | not applicable | not applicable | total pool bound 388 (section 5.4) |
| A17 hot-row target | 60 percent (from 80) | 46.3 | unchanged | unchanged | usable hot rate 133 per second instead of 178 |
| A21 overhead factor | 1.6 (from 1.3) | 46.3 | unchanged | unchanged | storage per year 133 GB instead of 108 GB |

Ranking by swing: the lock hold (A10) and the commit time (A8) decide the hot-row ceiling and nothing else; W (A9 and A7) decides the pool bound; the number of customers and the peak factor decide the traffic; pool size decides only how much harm a bad row can do. Scrutinise A4 and A8 before tuning anything: a factor of 2 in the peak ratio and a factor of 5 in commit latency are plausible and change the answer more than the pool does. How to measure A10 locally: the lock wait evidence of `bash scripts/db.sh locks` under CMP-04 profile H, and the elapsed time of a hot-account run divided into the number of transfers (section 4.3).

## 15. Graceful degradation priorities (CAPACITY_MODEL, "Graceful degradation priorities")

Under overload shed from the bottom of the list upward. Money correctness cannot be sacrificed; reads may be slower or refused.

| Priority | Capability | Allowed degradation | Never sacrificed | What Week 03 implements |
|---|---|---|---|---|
| 1 | Ledger correctness (INV-TOTAL, INV-LEDGER, INV-PAIRED, INV-NONNEG) | a transfer may be refused (503, 504) | no money created or destroyed, no negative balance | one transaction per attempt, guarded UPDATE, CHECK constraints, reconciliation |
| 2 | Exactly-once effect of a transfer | a client may need a retry | one Idempotency-Key moves money at most once | unique constraint on `idempotency_key`; 503 `try_again` guarantees the money did not move |
| 3 | Transfer availability | admit fewer transfers: 503 with `Retry-After: 1` | protected correctness | bounded waits: 1 s pool, 3 s lock, 5 s transaction; bounded retry |
| 4 | Statement and balance reads | slower, stale on a replica (stage 3), refused | a read right after a transfer must see it (primary) | reads share the pool with transfers (a design gap: no separate lane, see the convoy of section 5.4) |
| 5 | Reconciliation | delayed, run on a replica | it must run and alarm | runs on request through `GET /audit/reconciliation` and `db.sh invariants`; no schedule yet |
| 6 | Lab endpoints | off | not applicable | 404 unless `--lab` |

Rules this design follows: shed early and explicitly (503 or 504 with a bounded wait rather than an unbounded queue); money is decided only by the database (never by a cache or a client-side balance); every retry is safe because of the idempotency key. Rules it does not yet follow: reads and transfers share one pool, so a hot row or a slow statement query degrades both (the isolation of pools per workload is a bulkhead topic, Week 12); the reconciliation is not scheduled.

## 16. Why laptop numbers diverge, and how to record a run

### 16.1 Divergence (CAPACITY_MODEL, "Why laptop numbers diverge from production", applied)

| Cause | Effect on a Week 03 result |
|---|---|
| Generator, JVM, Docker's VM and PostgreSQL share one machine | `TransferClient` threads compete with the server for cores; `percentiles_optimistic=true` flags dropped or timed-out requests |
| Docker Desktop VM CPU and memory limits (check C-18) | the database container has a 512 MB limit inside a VM of unknown size; two database containers when the Mongo profile runs |
| Docker Desktop port forwarding and virtual disk | A7 and A8 are larger than on a server: lock holds and W are inflated, so the hot-row ceiling is LOWER than a production database would show |
| Tiny fixture (2 to 20 accounts, a handful of ledger rows) | everything is cached; plans on the bank tables are sequential scans; no skew; the plan lab tables are the only data large enough to show an index |
| Loopback | zero network latency, so W is smaller than in production |
| JIT warm-up | the first seconds distort short runs (a 200-transfer batch is short); warm up and discard |
| `fsync` through the VM layer | commit latency may be unrepresentative of a server |
| Fixed-size closed batch | `TransferClient` offers N transfers at once, which is a synchronised burst, not a steady rate |

What local labs do prove: the invariants (the total of 2000000, the ledger identity, pairing, non-negative balances), the shape of saturation (which resource binds first, how a hot row serialises writers, how optimistic locking turns it into retries), relative effects of a change under the same workload (index versus none, isolation level, lock order), and the correctness of the failure paths (rollback, retry, idempotent replay). Carry forward ratios and shapes, never absolute laptop numbers.

### 16.2 Run header (blank)

| Field | Value |
|---|---|
| Week and scenario ID |  |
| Date |  |
| Hardware (model, RAM) and macOS version |  |
| Docker Desktop VM CPU and memory limits |  |
| Software versions (Java, Spring Boot, PostgreSQL image digest) |  |
| `start.sh` effective lines (persistence, lab, strategy, isolation, lock order, retry attempts, pool, heap, port) |  |
| Workload model (closed users, open rate, or a fixed batch), concurrency or rate, transfers, accounts |  |
| Warm-up and measured duration |  |
| Repeats |  |
| Load generator CPU during the run |  |
| Status | NOT EXECUTED |

## 17. Blank measured-results templates and assumption register

### 17.1 Results

| Run | Offered load or batch | Completed per second (`ok_per_s`, or committed / `elapsed_ms`) | p50 (ms) | p95 (ms) | p99 (ms) | 201 | 200 replay | 422 | 503 `try_again` | 503 `db_busy` | 504 | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |

### 17.2 Saturation evidence

| Resource | Metric | Value | Status |
|---|---|---|---|
| Connection pool | `GET /admin/stats` pool `active`, `idle`, `pending`, `total`, `max` |  | NOT EXECUTED |
| Retry and conflict counters | `attempts`, `committed`, `retries`, `serializationFailures`, `deadlocks`, `versionConflicts`, `lockTimeouts`, `exhausted` |  | NOT EXECUTED |
| Database | `app_connections`, `active_sessions`, `waiting_sessions` from `db.sh activity`; `waiting_sessions`, `blocking_pids` from `db.sh locks`; lock waits above 500 ms in `docker logs pocketbank-w03-db` (`log_lock_waits=on`) |  | NOT EXECUTED |
| Storage | table and index sizes (section 8.4) |  | NOT EXECUTED |
| Plans | `db.sh plan`: node type, buffers, execution time |  | NOT EXECUTED |
| Application CPU | process CPU percent |  | NOT EXECUTED |
| Memory and GC | heap used after GC |  | NOT EXECUTED |
| Correctness | `db.sh invariants`: `inv_total_ok`, `inv_ledger_ok`, `inv_paired_ok`, `inv_nonneg_ok`; `GET /audit/reconciliation` `ok` |  | NOT EXECUTED |

### 17.3 CPU per request (CAPACITY_MODEL, "CPU and core estimates")

| Path | Measured CPU time per request | Source | Status |
|---|---|---|---|
| Transfer (application) |  |  | NOT EXECUTED |
| Transfer (database, per transaction) |  |  | NOT EXECUTED |
| Statement read (application) |  |  | NOT EXECUTED |
| Statement read (database) |  |  | NOT EXECUTED |

### 17.4 Before and after

| Change | Metric | Before | After | Regression observed |
|---|---|---|---|---|
|  |  |  |  |  |

Report regressions as well as improvements, and state the limitations of section 16.1.

### 17.5 Assumption register (CAPACITY_MODEL, "Blank measured-results templates", assumption register format)

| ID | Assumption | Value | Source | Sensitivity rank | Measured value | Owner |
|---|---|---|---|---|---|---|
| A4 | peak-to-average ratio | 10 | chosen | 1 |  |  |
| A8 | commit latency | 2 ms | chosen | 2 |  |  |
| A10 | first lock hold | 4.5 ms | derived from A7, A8 | 3 |  |  |
| A9 | transaction time W | 6.5 ms | derived from A7, A8 | 4 | blank (from `elapsed_ms` and `p50_ms`) |  |
| A3 | transfers per active customer per day | 2 | chosen | 5 |  |  |
| A7 | statement round trip | 0.5 ms | chosen | 6 |  |  |
| A15, A16 | CPU per transfer and per read | section 2 | chosen | 7 |  |  |
| A19, A20, A21 | row sizes, index entry sizes, overhead factor | section 8.1 | estimated | 8 | blank (section 8.4) |  |
| A18 | usable write capacity of one primary | 2,500 per second | chosen | 9 |  |  |
| A1, A2, A5, A6, A13, A14, A17, A22 | customers, active share, reads, read hold, connection limits, workers, targets, retention | section 2 | chosen | not ranked |  |  |
