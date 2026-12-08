# 09 - Scenarios (S06-01 .. S06-12)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled or run: no Maven, no JVM, no curl, no script, no scenario, no database. Every number below is labelled PREDICTED (derived from stated assumptions and from reading the scripts and the code), ILLUSTRATIVE (a worked example) or ESTIMATE. Measured-result tables are blank on purpose.
Commands that depend on macOS, Docker, PostgreSQL 16, Maven resolution, ArchUnit 1.4.1, or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac" and tied to a check id in [17-VERIFICATION.md](17-VERIFICATION.md) (check ids C-01 .. C-20). Defects and limits found by reading are listed there and cited here as "17 section 8 item N".
All data is fictional and simulated: the bank "PocketBank Architecture Lab", Asha Rao (`ACC-A`) and Bala Iyer (`ACC-B`), INR 1,000.00 (100000 minor units) each. No command in this document carries a secret: the database password is generated per run by `bash scripts/db-up.sh` into `.run/db-password` (mode 600) and reaches the JVMs and Compose only through the environment variable `PB_DB_PASSWORD`; it is never on a command line, in a URL or in a log.

Related documents: [08-RUNBOOK.md](08-RUNBOOK.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).

## 1. How the scenarios are built

Every scenario is a self-contained bash script [`scenarios/S06-NN.sh`](../scenarios/S06-01.sh) (bash 3.2 compatible, run as `bash scenarios/S06-NN.sh` or `bash scripts/run-scenario.sh S06-NN`, working directory `week-06`; the path of the project contains a space, so quote it). It drives the SAME black-box calls against four independent Spring Boot applications (layered 20601, clean 20602, hexagonal 20603, onion 20604, all `127.0.0.1`) or runs Maven and the Compare tool, prints evidence, evaluates assertions printed as `PASS` or `FAIL`, and ends with
`scenario_result=PASS|FAIL assertions=N failed=M` (exit 0 for PASS, non-zero for FAIL; exit 2 means a precondition is missing and nothing was asserted). The assertion helpers live in `scripts/lib.sh`: `assert_eq`, `assert_ne`, `assert_ge`, `assert_le`, `assert_contains`, `assert_not_contains`, `finish_assertions`. One rule matters for reading a FAIL: an EMPTY actual value is always a failure ("no value extracted"), so a scenario can never pass because both sides are empty.
Output is kept in `.run/results/S06-NN-<timestamp>.txt` (`result_file`); `run-scenario.sh` also keeps `.run/results/last-S06-NN.txt`. Each script puts its cleanup trap INSIDE the `tee` group, so the trap that stops the variants it started runs in the same shell that started them (`scenario_cleanup`: `kill_background_jobs`, then `stop_variant` for every variant in `STARTED`), also on failure and on Ctrl-C (`trap 'exit 130' INT TERM HUP`).
A PASS means "the scripted assertions held on that run on that machine"; it is never a performance claim and never a verdict on which architecture is better. The lesson of the week is the comparison of coupling, testability and transaction placement; the scenarios assert correctness and parity properties only (exact status codes and error codes, balances, audit counts, rollback, startup refusals, rule counts). No scenario compares throughput or latency and none may be read that way (brief section 8): the four variants share the same lock order and the same SQL shape.

Four facts shape every assertion:

1. One contract, four implementations. The scenarios never look inside an application; they compare what an HTTP client can see. A parity assertion therefore compares a "signature" string of the first variant (layered) with the signature of each later variant (clean, hexagonal, onion).
2. Message texts differ between variants on purpose (17 section 8 item 6), so the scenarios compare status and `error` code only (and, in S06-04, the SHAPE of the error body with a regular expression on its text).
3. The layered variant has no memory adapter by design ([ADR-003](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md)), so every scenario that starts layered runs it on `jdbc` and therefore needs PostgreSQL: S06-01 .. S06-07 and S06-10 call `require_db` first and exit 2 without it (17 section 8 item 23). Clean, hexagonal and onion run on `memory` (the default) unless a scenario says `jdbc`.
4. Every scenario that mutates state calls `POST /lab/reset` first (helper `lab_reset`), so transfer ids restart at `TRF-000001`, stored idempotency keys vanish and the failure point is `NONE`. Idempotency keys are made by `idem_key <prefix> <n>` as `<prefix>-<RUNTAG>-<n>` (`RUNTAG` = start time and shell pid), so two runs never collide on a key even without a reset.

The scenarios fall into four kinds, which decides what you must do before a single run:

| Kind | Scenarios | Behaviour | Exit 2 (precondition not met) |
|---|---|---|---|
| four JVMs, one run each | S06-01, S06-02, S06-03, S06-04, S06-10 | `begin_variant` stops a leftover instance of each variant, starts layered (jdbc), clean, hexagonal, onion (memory), all with `--lab`; stop them in the EXIT trap | no database (`require_db`: 127.0.0.1:20605 closed or `.run/db-password` missing), `curl` missing (S06-10 also `java`) |
| one JVM at a time on jdbc (or memory then jdbc) | S06-05, S06-06, S06-07 | start one variant with `--persistence jdbc --lab` (S06-06: layered refusal first, then clean, hexagonal, onion on memory and again on jdbc), stop it before the next | no database, `curl` missing |
| Maven and the Compare tool, no JVM of the application | S06-08, S06-09, S06-12 | `bash scripts/test.sh V -- -D...` per variant (offline: `test.sh` removes any ambient `PB_DB_PASSWORD`), S06-09 also `bash scripts/compare.sh --format flat` | `mvn` or `java` missing |
| startup refusals and lab gating, no database | S06-11 | `java -jar` of each jar on port 0 with a scrubbed environment (8 refusal runs, bounded to 120 s each), then clean, hexagonal and onion started WITHOUT `--lab` | `curl`, `java` or both `lsof` and `netstat` missing; jars missing and not buildable (`ensure_built`) |

Exit status 2 means "nothing was asserted": `run-scenario.sh` prints a hint, and `all` counts it as FAIL with the note `(exit 2: precondition missing)`. `run-scenario.sh all` NEVER starts a variant and NEVER starts the database (17 section 8 item 21): it stops every variant before each scenario and after the last one and runs the twelve scripts in order. Without `bash scripts/db-up.sh` the eight database scenarios (S06-01 .. S06-07, S06-10) exit 2 and `all` prints PREDICTED `passed=4 failed=8 skipped=0 total=12`. No scenario uses the SKIPPED convention (`skip_scenario` exists in `lib.sh` and none of the twelve calls it).

The failure-first workflow used by the scenarios (spec 7A.A), adapted to the architecture lab:

```mermaid
flowchart LR
    A["Known state: ACC-A and ACC-B at 100000, no transfers, fixture restored by a start or POST /lab/reset"] --> B["Baseline: the standard transfer, ACC-A to ACC-B, 10000 minor units"]
    B --> C["Fault injection: failure point AFTER_DEBIT or AFTER_CREDIT, replay and key reuse, 34 invalid requests, 20 parallel transfers, bogus configuration"]
    C --> D["Observation: HTTP status and error code, balances, audit summary, ledger, /lab/info, test.sh summary line, Compare tool keys"]
    D --> E["Hypotheses and the evidence that separates them"]
    E --> F["Root cause, fix in the variant, retest with the same script"]
    F --> G["Rollback and cleanup: POST /lab/reset, trap stops the variants, bash scripts/stop.sh all, bash scripts/db-down.sh"]
```

The system under test (SIMULATED infrastructure on one laptop: four JVMs on loopback plus one PostgreSQL 16 container; the memory adapter is an in-process map):

```mermaid
flowchart LR
    S["scenario script (bash, curl: simulated bank client)"] --> L["layered 20601 (jdbc only)"]
    S --> C["clean 20602 (memory or jdbc)"]
    S --> H["hexagonal 20603 (memory or jdbc)"]
    S --> O["onion 20604 (memory or jdbc)"]
    L --> P[("PostgreSQL 16 container pocketbank-w06-db, 127.0.0.1:20605, schemas pb_layered pb_clean pb_hexagonal pb_onion, SIMULATED bank database")]
    C -.->|"persistence=jdbc"| P
    H -.->|"persistence=jdbc"| P
    O -.->|"persistence=jdbc"| P
    C --> M["in-process memory adapter with snapshot rollback"]
    H --> M
    O --> M
    T["scenario script (Maven, Compare tool)"] --> R["variants/V sources, surefire reports, ArchUnit rules, tools/Compare.java"]
```

Index (assertion counts were RECOUNTED by reading the `assert_*` and `expect` lines of each script and agree with the script headers: 58 + 88 + 55 + 419 + 72 + 15 + 56 + 40 + 25 + 30 + 40 + 17 = 915; every assertion is unconditional):

| ID | Title | Script | Fault or control | Property proven | Kind | Asserted | Duration (ESTIMATE) |
|---|---|---|---|---|---|---|---|
| S06-01 | The standard transfer gives the same result in all four architectures | `scenarios/S06-01.sh` | the standard transfer 10000 | one contract, four implementations | four JVMs | 58 | 1 to 2 min |
| S06-02 | A failure in the middle of a transfer leaves no trace | `scenarios/S06-02.sh` | `AFTER_DEBIT`, `AFTER_CREDIT` | transaction placement differs, the rollback does not | four JVMs | 88 | 1 to 2 min |
| S06-03 | Idempotency behaves identically | `scenarios/S06-03.sh` | replay, other amount, swapped accounts | the fingerprint check can live in any ring | four JVMs | 55 | 1 to 2 min |
| S06-04 | Invalid requests are refused the same way | `scenarios/S06-04.sh` | 34 invalid requests per variant | error mapping parity and strict JSON | four JVMs | 419 | 1 to 3 min |
| S06-05 | A real PostgreSQL transaction rolls back | `scenarios/S06-05.sh` | both failure points on jdbc, a restart | the database transaction, durability | one JVM at a time | 72 | 2 to 4 min |
| S06-06 | Persistence swap and the layered refusal | `scenarios/S06-06.sh` | layered with memory, mini flow on memory then jdbc | the persistence adapter is a plug (three variants), layered has no such seam | one JVM at a time | 15 | 2 to 4 min |
| S06-07 | Twenty parallel transfers never lose money or deadlock | `scenarios/S06-07.sh` | 10 + 10 opposite transfers, 10 same-key transfers | ordered locking, one winner per key | one JVM at a time | 56 | 2 to 4 min |
| S06-08 | The architecture rules hold and each is proven to fail on a violation | `scenarios/S06-08.sh` | ArchUnit rules and probes | the dependency rule as an executable fitness function | Maven | 40 | 3 to 8 min |
| S06-09 | The business rules run without Spring in clean, hexagonal and onion | `scenarios/S06-09.sh` | `*PlainTest` and Compare | an inner ring is testable without a framework | Maven and Compare | 25 | 2 to 6 min |
| S06-10 | Where does the transaction live | `scenarios/S06-10.sh` | `/lab/info` and `transactional_sites` | transaction placement is observable and differs | four JVMs and Compare | 30 | 1 to 2 min |
| S06-11 | Misconfiguration is refused at startup, lab is off by default, loopback only | `scenarios/S06-11.sh` | bogus persistence, jdbc without password, lab off | fail fast and secure defaults | startup refusals | 40 | 2 to 5 min |
| S06-12 | The full unit suite runs offline and reports what it skipped | `scenarios/S06-12.sh` | `test.sh all` without a database | the suite is green on a laptop, DB tests skip visibly | Maven | 17 | 3 to 8 min |

Recommended order for a first run on the Mac (verify on the Mac): the offline, database-free scenarios first (S06-12, S06-09, S06-08, then S06-11), then `bash scripts/db-up.sh`, then the database scenarios in cheap-first order S06-10, S06-01, S06-02, S06-03, S06-04, S06-06, S06-05, S06-07, then `bash scripts/run-scenario.sh all` for the full table. Run ONE scenario at a time: they share ports 20601..20605 and `.run/`. Expected total for `all` (ESTIMATE): 25 to 50 minutes after the first Maven download; Maven runs (S06-08, S06-09, S06-12) and JVM starts (about 30 starts in total, 5 to 20 s each, 60 s limit) dominate.

Reading the result tables: `bash scripts/run-scenario.sh all` ends with `passed=N failed=M skipped=K total=12`. PREDICTED (UNVERIFIED until run, database up): `passed=12 failed=0 skipped=0 total=12`. The prediction would be wrong if the build or a dependency does not resolve (C-01, C-02, C-03), if a Boot 4 / Jackson 3 / Spring 7 behaviour differs (strict JSON, error mapping: S06-04), if Docker or PostgreSQL does not behave as assumed (C-10, C-11), if a macOS tool differs (`lsof`, `/dev/tcp`, `ps -p`: 17 section 8 item 21), or if a test-count minimum of S06-08, S06-09 or S06-12 is not met.

## 2. S06-01 The standard transfer gives the same result in all four architectures

### 2.1 Purpose and business impact

Asha Rao (`ACC-A`) sends INR 100.00 to Bala Iyer (`ACC-B`). Whatever architecture a team picks (layered, clean, hexagonal, onion) the customer must see the same money movement: 1000.00 and 1000.00 before, 900.00 and 1100.00 after, the bank total unchanged at 2000.00, an audit that says "balanced", and a ledger with one DEBIT on the sender and one CREDIT on the receiver. The scenario drives the same HTTP calls against four independent applications and compares the outcomes.
Proves: one contract implemented four ways ([ADR-010](adr/ADR-010-shared-black-box-contract-suite.md)); the transfer rules (amount range, funds, ledger pair, audit invariant) live somewhere in every architecture and behave alike. It does NOT prove that the four are equally easy to change; that is S06-08, S06-09 and S06-10.

### 2.2 How to run

```bash
# working directory: week-06 (quote the path: it contains a space)
bash scripts/build.sh all                  # four jars (-Dmaven.test.skip=true): variants/V/target/pocketbank-V.jar
bash scripts/db-up.sh                      # PostgreSQL 16 on 127.0.0.1:20605, needed because layered runs on jdbc
bash scripts/run-scenario.sh S06-01        # starts and stops the four variants itself
bash scenarios/S06-01.sh                   # the same, directly
```

Prerequisites: Java 21, Maven only for the build, `curl`, Docker for the database, ports 20601..20604 free. Without the database the script exits 2 with one line. The trap stops the four variants also on failure or Ctrl-C.

### 2.3 Steps

1. For each variant: `stop_variant` (a leftover instance), then `start_variant V` (`bash scripts/start.sh --variant V --persistence <jdbc for layered, else memory> --lab`).
2. For each variant in order layered, clean, hexagonal, onion: `lab_reset V`; `GET /api/v1/accounts/ACC-A` and `ACC-B` (before); `POST /api/v1/transfers` with key `s0601-<RUNTAG>-<n>`, body `{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}`; `GET` of both accounts (after); `GET /api/v1/audit/summary`; `GET /api/v1/accounts/ACC-A/ledger` and `ACC-B/ledger` (the DEBIT and CREDIT objects are counted with `grep -oE`).
3. The transfer signature `status|status text|amountMinor|fromBalanceMinor|toBalanceMinor|transferId` and the audit body of the first variant are kept; each later variant's values are compared with them.

### 2.4 Fixed assertions (58, from the script: 4 x 13 + 6)

Per variant (13):

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | before, ACC-A balance | `100000` |
| 2 | before, ACC-B balance | `100000` |
| 3 | the transfer answers | `201` |
| 4 | transferId after a lab reset | `TRF-000001` |
| 5 | transfer status | `COMPLETED` |
| 6 | after, ACC-A balance | `90000` |
| 7 | after, ACC-B balance | `110000` |
| 8 | the total of both accounts is unchanged | `200000` |
| 9 | audit `balanced` | `true` |
| 10 | audit `transfers` | `1` |
| 11 | audit `ledgerEntries` | `2` |
| 12 | the ACC-A ledger has exactly one DEBIT | `1` |
| 13 | the ACC-B ledger has exactly one CREDIT | `1` |

Parity (6 = 2 for each of the three variants after the first):

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| P1 | clean: transfer signature equals layered | `201|COMPLETED|10000|90000|110000|TRF-000001` |
| P2 | clean: audit body equals layered | `{"accounts":2,"totalMinor":200000,"openingTotalMinor":200000,"balanced":true,"transfers":1,"ledgerEntries":2}` |
| P3, P4 | hexagonal: the same two | same |
| P5, P6 | onion: the same two | same |

### 2.5 PREDICTED outcome

All four variants answer 201 with `TRF-000001`, `COMPLETED`, balances 90000 and 110000, and the audit body above, byte for byte (field order is fixed by the contract and pinned by the shared suite). The ledger of `ACC-A` holds one `DEBIT` of 10000 with `balanceAfterMinor` 90000, the ledger of `ACC-B` one `CREDIT` of 10000 with 110000. Timing (ESTIMATE): four JVM starts of 5 to 20 s each.
Known qualifications: layered adds a `Location` header on 201 that the contract does not test (17 section 8 item 20); transfer ids after a jdbc rollback can have gaps (item 18) but this scenario has no rollback.

### 2.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| a variant does not start | missing jar (`bash scripts/build.sh all`) or a busy port | `.run/V.log`, `bash scripts/health.sh` |
| `transferId` other than `TRF-000001` | `/lab/reset` did not restart the sequence (jdbc: sequence `transfer_seq`; memory: counter) | `ContractSuite.labResetRestoresFixtureAndRestartsTheSequence` |
| ledger counts of 0 or 1 | the ledger entries were not written in the same unit of work as the balances | S06-02 (rollback) and `audit/summary` `ledgerEntries` |
| parity failure | names the first variant that differs: compare its transfer code (layered `TransferService`, clean `TransferMoneyInteractor`, hexagonal `TransferMoneyService` with `TransferPolicy`, onion `TransferApplicationService` with `TransferDomainService`) | the two signature strings printed in the output |
| exit 2 | database not running | `bash scripts/db-up.sh` |

### 2.7 Property proven, fix, rollback

Property: behavioural equivalence of four structures behind one contract; the cost of the structures is not visible here. Fix when it fails: keep the transfer rules in one place per variant and the contract (brief section 3) identical; re-run the contract suite (`bash scripts/test.sh V`). Rollback: n/a (the lab reset restores the fixture; nothing outside `.run/` is written). Cleanup: the trap; full cleanup `bash scripts/stop.sh all`, then `bash scripts/db-down.sh` when finished.
Production adaptation: run the same black-box calls against each candidate service in a staging environment before a migration between styles.

### 2.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Assertions passed / failed | |
| Transfer signature observed (layered) | |
| Audit body observed (layered) | |
| Variant start times observed (REPORT ONLY) | |
| Notes | |

## 3. S06-02 A failure in the middle of a transfer leaves no trace

### 3.1 Purpose and business impact

If the system fails after taking INR 100.00 from Asha but before giving it to Bala (`AFTER_DEBIT`), or after both sides and both ledger entries were applied but before the commit (`AFTER_CREDIT`), the bank must not lose or invent money and must not leave half a transfer behind. Each architecture puts the transaction boundary in a different place (service annotation, use-case port, decorator, unit of work); the customer-visible result must be the same: HTTP 500 `transfer_failed`, both balances unchanged, no transfer, no ledger entry, and a retry with the SAME idempotency key (after the failure is cleared) succeeds because the key was rolled back together with the transfer.
Proves: the `FaultPoint` seam ([ADR-011](adr/ADR-011-fault-point-seam-for-failure-injection.md)) is reached inside the transaction scope in every variant; rollback (snapshot restore on memory, database transaction on jdbc) covers balances, transfer row, ledger rows and the stored key ([ADR-007](adr/ADR-007-transaction-placement-per-variant.md), [ADR-008](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md)).

### 3.2 How to run

```bash
# working directory: week-06
bash scripts/db-up.sh                      # layered needs PostgreSQL
bash scripts/run-scenario.sh S06-02        # starts and stops the four variants itself
```

Prerequisites as S06-01. Exit 2 without the database.

### 3.3 Steps

For each variant (layered jdbc, clean, hexagonal, onion memory) and each failure point in the order `AFTER_DEBIT`, `AFTER_CREDIT` (eight runs, numbered 1 to 8 in the output as `step 2.N`):

1. `lab_reset V`; `lab_failure V AT` (`POST /lab/failure?at=AT`).
2. `POST /api/v1/transfers` ACC-A to ACC-B 10000 with key `s0602-<RUNTAG>-<N>`: the failed transfer.
3. `GET` both accounts; `GET /api/v1/transfers/TRF-000001`; `GET /api/v1/audit/summary`.
4. `lab_failure V NONE`; the SAME request with the SAME key (the retry); `GET` both accounts.

### 3.4 Fixed assertions (88, from the script: 4 variants x 2 failure points x 11)

Per run (11), every assertion text starts with `V/AT:`:

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | the failed transfer answers | `500` |
| 2 | error code | `transfer_failed` |
| 3 | the body shows no exception class, package or file name (regex `Exception|com\.senior|\.java`) | absent |
| 4 | ACC-A is unchanged | `100000` |
| 5 | ACC-B is unchanged | `100000` |
| 6 | no transfer row exists (`GET /api/v1/transfers/TRF-000001`) | `404` |
| 7 | audit `transfers` | `0` |
| 8 | audit `ledgerEntries` | `0` |
| 9 | the retry with the same key answers | `201` |
| 10 | after the retry, ACC-A | `90000` |
| 11 | after the retry, ACC-B | `110000` |

### 3.5 PREDICTED outcome

All eight runs roll back completely. Where the rollback happens differs: layered and the jdbc adapters of the others roll back inside PostgreSQL (the exception leaves the `@Transactional` proxy, the `TransactionBoundary` port, the decorator's `TransactionExecutor` or the `UnitOfWork`); the memory adapters restore a deep-copied snapshot of all maps, lists and the id sequence under the global `ReentrantLock`. The retry answers 201 (not 200 replay, not 422) because the idempotency key lives in the same transaction as the transfer. Layered runs on jdbc in this scenario, so its rollback is the database's.
The scenario does NOT assert the id of the retried transfer: after a jdbc rollback the PostgreSQL sequence has already advanced, so the retry may be `TRF-000002` on jdbc while the memory adapter restores its sequence and answers `TRF-000001` (17 section 8 item 18). By reading the code (UNVERIFIED until run) the gap depends on where each variant takes the id: layered (`TransferService`) and clean (`TransferMoneyInteractor`) call `AFTER_DEBIT` before they take the id, so on jdbc an `AFTER_DEBIT` rollback burns no id in those two; hexagonal (`TransferMoneyService`) and onion (`TransferApplicationService`) take the id before the debit, so it burns one id there. After `AFTER_CREDIT` all four have taken the id and burn one on jdbc.

### 3.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| balances changed after the 500 | the exception was swallowed inside the transaction scope, or the snapshot was not restored, or the debit was written on a second connection | response of the failed transfer; `ContractSuite.failureAfterDebitRollsEverythingBack`; the adapter rollback tests of [10-TESTING.md](10-TESTING.md) |
| `ledgerEntries` above 0 with unchanged balances | the ledger write sits outside the unit of work | audit body |
| the retry answers 200 or 422 | the idempotency key survived the rollback (it was committed in another transaction or stored outside the snapshot) | retry response |
| an exception name in the body | a mapping defect: the 500 must be the contract body without class or stack | assertion 3 output |
| `TRF-000001` answers 200 | a partial transfer was persisted | `GET /api/v1/transfers/TRF-000001` |

### 3.7 Property proven, fix, rollback

Property: the same observable rollback with four different transaction placements (declarative annotation, port owned by the use-case ring, decorator in the composition root, unit of work owned by the domain ring). Fix when it fails: let the exception propagate out of the transaction scope, map it once in the web layer to `transfer_failed`, and keep the idempotency record inside the same transaction as the money movement. Rollback: n/a (the lab reset restores the fixture; the failure point is set back to `NONE` by each run and by the reset). Cleanup: the trap stops every variant it started.
Production adaptation: fault injection at named seams in a staging environment, plus a database-level test that kills the connection mid-transaction (S06-05 covers the in-application half on a real database).

### 3.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Assertions passed / failed | |
| First failing run (`V/AT`), if any | |
| Retry transfer id observed per variant (REPORT ONLY, see item 18) | |
| Notes | |

## 4. S06-03 Idempotency behaves identically in all four architectures

### 4.1 Purpose and business impact

A mobile app retries a transfer after a lost response. The bank must answer the retry with the ORIGINAL result and move no money a second time (200 plus the header `Idempotent-Replay: true`), and must refuse a DIFFERENT request that reuses the same key (422 `idempotency_key_reused`). The four architectures keep the fingerprint check (SHA-256 of `from|to|amount`) in different layers (layered `IdempotencyHasher` in the service layer, clean `RequestFingerprint` in the entity ring, hexagonal `TransferPolicy` in the domain, onion `IdempotencyHasher` in `core.service`); the customer must not be able to tell.
Proves: [ADR-012](adr/ADR-012-idempotency-fingerprint-and-replay.md): replay answers from the stored transfer (status 200, same body), reuse is judged by the request fingerprint, and the account ORDER is part of the request.

### 4.2 How to run

```bash
# working directory: week-06
bash scripts/db-up.sh
bash scripts/run-scenario.sh S06-03
```

### 4.3 Steps

Per variant: `lab_reset V`; the first request (key `s0603-<RUNTAG>-<n>`, ACC-A to ACC-B, 10000) with its headers; the SAME request again (replay); both balances; the same key with amount 20000; the same key with the accounts swapped (ACC-B to ACC-A, 10000); `GET` ACC-A; `GET /api/v1/audit/summary`. The signature `replayStatus|reuseStatus:code|swappedStatus:code` of the first variant is kept for the parity assertions.

### 4.4 Fixed assertions (55, from the script: 4 x 13 + 3)

Per variant (13):

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | the first request answers | `201` |
| 2 | the first answer has no `Idempotent-Replay` header | absent |
| 3 | the replay answers | `200` |
| 4 | the replay carries `Idempotent-Replay: true` | match |
| 5 | the replay body equals the first body (text equality) | equal |
| 6 | ACC-A after the replay | `90000` |
| 7 | ACC-B after the replay | `110000` |
| 8 | the same key with amount 20000 answers | `422` |
| 9 | its error code | `idempotency_key_reused` |
| 10 | the same key with swapped accounts answers | `422` |
| 11 | its error code | `idempotency_key_reused` |
| 12 | ACC-A is still | `90000` |
| 13 | audit `transfers` | `1` |

Parity (3, one per variant after the first): the signature equals the first variant's, PREDICTED `200|422:idempotency_key_reused|422:idempotency_key_reused`.

### 4.5 PREDICTED outcome

201 (no replay header), then 200 with `Idempotent-Replay: true` and an identical body (including `createdAt`, because the body is the stored transfer, not a rebuild), then 422 `idempotency_key_reused` for the other amount and for the swapped accounts. Money moved once: 90000 and 110000, one transfer in the audit.
Qualification: with a failure point armed a replay returns before the injection point; this scenario does not arm one (17 section 8 item 20). Idempotency keys have no expiry and no caller scope (item 4).

### 4.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| ACC-A 80000 | the replay path re-executed the transfer | assertion 6 and audit `transfers` 2 |
| replay body differs only in `createdAt` | the body is rebuilt instead of read from the stored transfer | the two bodies in the output |
| 201 instead of 422 for the swapped accounts | the fingerprint ignores the account order | `RequestFingerprintPlainTest`, `IdempotencyHasherPlainTest`, `TransferPolicyPlainTest` |
| the replay answers 201 | the lookup runs after the apply, or outside the transaction | `ContractSuite.replayAnswers200WithTheStoredBodyAndMovesNoMoney` |

### 4.7 Property proven, fix, rollback

Property: the same idempotency semantics regardless of which ring owns the check. Fix: compare the stored request hash inside the same transaction before any account is touched, and answer a replay from the stored transfer row. Rollback: n/a (the lab reset restores the fixture). Cleanup: the trap.
Production adaptation: scope keys per caller and endpoint, give them an expiry, and store the full original response.

### 4.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Assertions passed / failed | |
| Signature observed (layered) | |
| Replay headers observed | |
| Notes | |

## 5. S06-04 Invalid requests are refused the same way in all four architectures

### 5.1 Purpose and business impact

Client teams write one error handler. If the layered service answers a bad idempotency key with 400 and the onion service with 422, or one variant leaks a framework error page, every client needs special cases. The shared contract fixes status and error code for 34 kinds of invalid request and an error body of exactly three fields (`status`, `error`, `message`, in that order). The scenario sends the same table of bad requests to each variant and checks status, code, body shape, and that no money moved.
Proves: [ADR-013](adr/ADR-013-error-mapping-parity-and-strict-json.md): strict JSON reading (malformed JSON, trailing tokens, unknown and duplicate properties, wrong types, missing fields, an `amountMinor` that is not an integer fitting a `long`), the order of checks (media type, JSON shape, header present then valid, amount range, same account, then existence and funds), and one central error mapping per variant.

### 5.2 How to run

```bash
# working directory: week-06
bash scripts/db-up.sh
bash scripts/run-scenario.sh S06-04
```

Prerequisites as S06-01. The table is sent four times (4 x 34 requests); the whole scenario is the largest in the week (419 assertions).

### 5.3 Steps

Per variant: `lab_reset V`; the 34 requests of the table in section 5.4 in that order, each followed by `expect <label> <status> <error>` (three assertions and one signature element); then `GET /api/v1/audit/summary` and `GET /api/v1/accounts/ACC-A`. `GK` is the good key `s0604-<RUNTAG>-<n>`; `LONGKEY` is 65 zeros (`printf '%065d' 0`); `tb F T A` is the well-formed body `{"fromAccount":"F","toAccount":"T","amountMinor":A}`.

### 5.4 Fixed assertions (419, from the script: 4 x 104 + 3)

Per variant: 34 cases x 3 = 102 plus 2 = 104. The three assertions of every case: (a) HTTP status equals the expected status, (b) the `error` code equals the expected code, (c) the body matches `^\{"status":<status>,"error":"<code>","message":".*"\}$` (exactly the three fields, in that order). The 34 cases, identical on all four variants (PREDICTED: every variant answers every row as listed):

| # | Request | Expected status | Expected `error` |
|---|---|---|---|
| 01 | `GET /api/v1/accounts/bad_id` | 400 | `invalid_account_id` |
| 02 | `GET /api/v1/accounts/ACC-ZZ` | 404 | `account_not_found` |
| 03 | `GET /api/v1/accounts/bad_id/ledger` | 400 | `invalid_account_id` |
| 04 | `GET /api/v1/accounts/ACC-ZZ/ledger` | 404 | `account_not_found` |
| 05 | `GET /api/v1/transfers/TRF-999999` | 404 | `transfer_not_found` |
| 06 | `GET /api/v1/transfers/notanid` | 404 | `transfer_not_found` |
| 07 | `POST /api/v1/transfers`, valid body ACC-A to ACC-B 100, NO `Idempotency-Key` header (empty key argument) | 400 | `idempotency_key_required` |
| 08 | the same body, key `short` (5 characters) | 400 | `invalid_idempotency_key` |
| 09 | the same body, key `has space in it` | 400 | `invalid_idempotency_key` |
| 10 | the same body, key of 65 characters | 400 | `invalid_idempotency_key` |
| 11 | body `{"fromAccount":"ACC-A",` (malformed JSON), good key | 400 | `invalid_request` |
| 12 | valid body followed by ` {}` (trailing tokens) | 400 | `invalid_request` |
| 13 | valid body plus `"extra":1` (unknown property) | 400 | `invalid_request` |
| 14 | `fromAccount` written twice (duplicate property) | 400 | `invalid_request` |
| 15 | `"amountMinor":"100"` (amount as a string) | 400 | `invalid_request` |
| 16 | `"amountMinor":100.5` (fraction) | 400 | `invalid_request` |
| 17 | `"amountMinor":1e2` (exponent) | 400 | `invalid_request` |
| 18 | `"amountMinor":99999999999999999999` (beyond the `long` range) | 400 | `invalid_request` |
| 19 | body without `toAccount` (missing field) | 400 | `invalid_request` |
| 20 | empty body, `Content-Type: application/json`, good key | 400 | `invalid_request` |
| 21 | body `{bad` AND key `short` (the body is judged first) | 400 | `invalid_request` |
| 22 | amount 0 | 422 | `invalid_amount` |
| 23 | amount -5 | 422 | `invalid_amount` |
| 24 | amount 100000001 | 422 | `invalid_amount` |
| 25 | ACC-A to ACC-A (same account) | 422 | `same_account` |
| 26 | unknown sender `ACC-ZZ` | 404 | `account_not_found` |
| 27 | unknown receiver `ACC-ZZ` | 404 | `account_not_found` |
| 28 | sender id `bad_id` (does not match the account regex) | 404 | `account_not_found` |
| 29 | amount 100001 (one unit above the balance) | 422 | `insufficient_funds` |
| 30 | `Content-Type: text/plain` | 415 | `unsupported_media_type` |
| 31 | `Content-Type: application/json; charset=ISO-8859-1` | 415 | `unsupported_media_type` |
| 32 | `GET /api/v1/nothing-here` | 404 | `not_found` |
| 33 | `DELETE /api/v1/accounts` | 405 | `method_not_allowed` |
| 34 | `POST /lab/failure?at=BOGUS` | 400 | `invalid_request` |

The two extra assertions per variant: audit `transfers` is `0` (no invalid request moved money) and `ACC-A` is still `100000`. The three parity assertions (one per variant after the first): the concatenation `|status:error` of all 34 cases equals the first variant's.

### 5.5 PREDICTED outcome

All four variants answer all 34 rows identically, every body has exactly `status`, `error`, `message` in that order, the audit counts 0 transfers and ACC-A is 100000. Cases 26 to 29 are the only ones that pass validation and enter the transaction (existence, then funds; case 29 is the only one that reaches the funds check); case 28 shows that an id that fails the account regex is 404 on POST but 400 on GET (the contract). Message texts differ per variant and are not compared (17 section 8 item 6).
Qualifications: cases 09 and 10 send raw header values (spaces, 65 characters) that an HTTP stack could reject before the application sees them (17 section 8 item 22); hexagonal answers `invalid_request` for other framework 4xx statuses (406, 413) where the others answer `not_acceptable` or `request_error`, but none of the 34 rows exercises those (item 20). The same kinds of rows are also asserted as `ContractSuite` tests inside each variant (for example `invalidAccountIdAnswers400`, `wrongTypedValuesAnswer400InvalidRequest`, `nonJsonMediaTypeAnswers415`; see [10-TESTING.md](10-TESTING.md)); S06-04 adds the cross-variant comparison of the whole table.

### 5.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| a 500 or an HTML body for cases 11 to 20 | the variant relies on the framework's lenient JSON conversion instead of the strict reader | body of the failing case; `StrictBodyReaderPlainTest` (layered), `RequestBodiesPlainTest` (clean), `TransferRequestParserPlainTest` (hexagonal), `WebJsonPlainTest` (onion) |
| 400 instead of 404 in case 28 | the account regex is applied in the wrong place for POST | the case line in the output |
| 200 in case 17 or 18 | the amount is read through a double or truncated | `wrongTypedValuesAnswer400InvalidRequest` in the contract suite |
| a body with a fourth field or another field order | the error record is not the single `ApiError` | assertion (c) of the failing case |
| 400 `invalid_idempotency_key` instead of `invalid_request` in case 21 | the header is judged before the body | `malformedBodyIsJudgedBeforeTheIdempotencyKey` |
| 000 for cases 09 or 10 | the HTTP stack refused the raw header before the application (item 22), not a contract defect | `curl` exit text in the output |

### 5.7 Property proven, fix, rollback

Property: error mapping parity and strict JSON in four different web adapters (layered `ApiExceptionHandler` over `web`, clean presenter and `adapter.web`, hexagonal `adapter.in.web`, onion `infrastructure.web`). Fix: read POST bodies as a JSON tree with a strict mapper, check types from the tree, and map every framework exception to the one error body in one handler. Rollback: n/a (the scenario moves no money). Cleanup: the trap.
Production adaptation: generate this table from the API specification and run it as a consumer-driven contract test in the pipeline.

### 5.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Assertions passed / failed | |
| First failing case (`V: NN ...`), if any | |
| Cases that differ between variants | |
| Notes | |

## 6. S06-05 A real PostgreSQL transaction rolls back, in all four architectures

### 6.1 Purpose and business impact

The memory adapter proves the idea; the database proves the promise. With `persistence=jdbc` each variant must move the money in ONE database transaction: an exception after the debit or after the credit must roll back rows in `accounts`, `transfers` and `ledger_entries` together, and a restart of the application must find the committed transfer still there. The four architectures put the transaction boundary in different places (declarative `@Transactional`, the `TransactionBoundary` port, the decorator over the input port, the `UnitOfWork`); the database result must be identical.
Proves: real PostgreSQL rollback in all four variants, the idempotent schema script (`CREATE TABLE IF NOT EXISTS`, fixture inserted only when missing) and durability across a restart. Where S06-02 compares the observable result, S06-05 runs it on the real database for every variant, including the three that also support memory.

### 6.2 How to run

```bash
# working directory: week-06
bash scripts/db-up.sh                      # Compose project pocketbank-w06, 127.0.0.1:20605, password in .run/db-password (mode 600)
bash scripts/run-scenario.sh S06-05        # starts ONE variant at a time with --persistence jdbc --lab, restarts it once, stops it
```

Prerequisites: Java 21, `curl`, the jars (`bash scripts/build.sh all`), the database, ports 20601..20604 free. The password reaches each JVM only through `PB_DB_PASSWORD` set by `start.sh` from `.run/db-password`. Without the database the scenario exits 2. The database keeps running afterwards (`bash scripts/db-down.sh` stops it).

### 6.3 Steps

Per variant (layered, clean, hexagonal, onion; `step N`): `begin_variant V jdbc`; `lab_reset V`; transfer 10000 (key `s0605-<RUNTAG>-<N*10+1>`); both balances; `lab_failure V AFTER_DEBIT` and a transfer (key suffix `N*10+2`), both balances; `lab_failure V AFTER_CREDIT` and a transfer (suffix `N*10+3`), both balances; `lab_failure V NONE`; `GET /api/v1/audit/summary`; `GET /lab/info`; `stop_variant V`, `start_variant V jdbc` (a restart WITHOUT a lab reset); both balances, `GET /api/v1/transfers/TRF-000001`, `GET /api/v1/audit/summary`; `stop_variant V`.

### 6.4 Fixed assertions (72, from the script: 4 x 18)

Per variant (18):

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | the transfer answers | `201` |
| 2 | ACC-A after the transfer | `90000` |
| 3 | ACC-B after the transfer | `110000` |
| 4 | `AFTER_DEBIT` answers | `500` |
| 5 | `AFTER_DEBIT` error code | `transfer_failed` |
| 6 | `AFTER_DEBIT` left ACC-A (database rollback) | `90000` |
| 7 | `AFTER_DEBIT` left ACC-B (database rollback) | `110000` |
| 8 | `AFTER_CREDIT` answers | `500` |
| 9 | `AFTER_CREDIT` error code | `transfer_failed` |
| 10 | `AFTER_CREDIT` left ACC-A | `90000` |
| 11 | `AFTER_CREDIT` left ACC-B | `110000` |
| 12 | audit `balanced` | `true` |
| 13 | audit `transfers` (exactly the first one) | `1` |
| 14 | `/lab/info` `persistence` | `jdbc` |
| 15 | after the restart, ACC-A | `90000` |
| 16 | after the restart, ACC-B | `110000` |
| 17 | after the restart, `GET /api/v1/transfers/TRF-000001` | `200` |
| 18 | after the restart, audit `transfers` | `1` |

### 6.5 PREDICTED outcome

Per variant the database holds exactly one transfer and two ledger entries; both injected failures leave 90000 and 110000; after the restart the data is still there because the startup initializer's schema script is idempotent and the fixture rows are inserted only when missing. The two failing transfers of each variant consume sequence values (a PostgreSQL sequence is not transactional), so a transfer made after these failures would not be `TRF-000002` on jdbc; the scenario never asks (17 section 8 item 18). Each variant works in its own schema (`pb_layered`, `pb_clean`, `pb_hexagonal`, `pb_onion`, selected by the `currentSchema` JDBC URL parameter; 17 section 8 item 9) as the non-superuser role `pocketbank_app`.
Timing (ESTIMATE): eight JVM starts of 5 to 20 s each.

### 6.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| a start failure | the database is not up, `.run/db-password` is missing, or the role cannot create its schema objects | `.run/V.log`; checks C-10, C-11 |
| balances changed after a 500 | the transaction did not span both account updates (a second connection) or the exception was caught inside the transactional method | `JdbcAdapterTest.failureAfterDebitIsRolledBackByTheDatabase` (clean) and its siblings |
| data missing after the restart | the startup initializer re-seeded the fixture unconditionally, or the schema script is not idempotent | `SchemaScriptAdapterTest.everyShippedStatementIsIdempotent` (clean), `SchemaStatementsPlainTest` (hexagonal) |
| `/lab/info` says `memory` | `start.sh` did not pass `--persistence jdbc` | `.run/V.persistence` |
| `transfers` is 3 or 2 | a failed transfer committed part of its rows | audit body, `psql` count inside the container |

### 6.7 Property proven, fix, rollback

Property: one real database transaction around lock, check, both updates, transfer row and ledger rows, whatever ring opens it; durability of committed work. Fix: one transaction around the whole use case; seed the fixture with insert-if-missing only. Rollback: n/a (the lab reset restores the fixture rows; `bash scripts/db-down.sh --volumes` removes all lab data). Cleanup: the trap stops the variant in flight.
Production adaptation: run the same checks against a managed PostgreSQL of the same major version and kill the connection mid-transaction as well (the injected exception is the in-application half).

### 6.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| PostgreSQL image digest or version actually pulled (`docker image inspect`) | |
| `scenario_result` line | |
| Assertions passed / failed | |
| Per variant: transfers and ledger rows found by `psql` (optional) | |
| Notes | |

## 7. S06-06 Swapping memory for PostgreSQL changes nothing for the caller (and layered refuses memory)

### 7.1 Purpose and business impact

A team wants to start on an in-memory store and move to a database later without rewriting business code. In clean, hexagonal and onion the persistence adapter is a plug: the property `pocketbank.persistence` swaps it and the inner rings do not change, so the same sequence of requests must give the same answers on memory and on jdbc. The layered variant has no such seam (its `@Transactional` service is tied to the JDBC transaction manager and its repositories are concrete classes), so it must say so at startup instead of misbehaving: this is the documented finding of [ADR-003](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md).
Proves: the persistence adapter swap (C-15) in three architectures and its absence in the fourth. It does not measure the cost of the swap; it shows that the swap needed no change in an inner ring (the ring rules of S06-08 are the structural half of the proof).

### 7.2 How to run

```bash
# working directory: week-06
bash scripts/db-up.sh                      # the whole scenario exits 2 without the database, also for the memory half
bash scripts/run-scenario.sh S06-06
```

Seven JVM start attempts: layered (refused), then clean, hexagonal, onion on memory and on jdbc. The refusal is made by `scripts/start.sh` itself before any JVM starts (it dies with a message that names memory); `StartupChecks` inside the layered jar is the second line of defence and is exercised directly with `java -jar` by S06-11 (unknown persistence values) and by `StartupChecksPlainTest` in the layered tests.

### 7.3 Steps

1. `bash scripts/start.sh --variant layered --persistence memory --lab` captured with its exit status; the last 40 lines of `.run/layered.log` are read; `variant_up layered` is checked.
2. For `clean`, `hexagonal`, `onion` (`step 2.N`): `begin_variant V memory`; the mini flow with key base `N*10+1`; `GET /lab/info`; stop; `begin_variant V jdbc`; the mini flow with key base `N*10+4`; `GET /lab/info`; stop.
3. The mini flow: `lab_reset`; transfer 10000 (key A); the same key again; the same key with amount 20000; transfer 100000 with a new key (above the balance of 90000); `lab_failure AFTER_DEBIT` and a transfer with a new key; `lab_failure NONE`; both balances; the audit; the ledger of ACC-A. Its signature is `status:transferId|replay status|status:code|status:code|status:code|balanceA:balanceB|balanced:transfers:ledgerEntries|ledger entries of ACC-A`.

### 7.4 Fixed assertions (15, from the script: layered refusal 3 + 3 x 4)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| L1 | layered: `start.sh` with `--persistence memory` exits non-zero (`assert_ge` 1) | exit status 1 |
| L2 | layered: the refusal output or the variant log mentions `memory` | match |
| L3 | layered: nothing answers on the health endpoint afterwards | `down` |
| C1, H1, O1 | the variant's `/lab/info` persistence in the first run | `memory` |
| C2, H2, O2 | the same in the second run | `jdbc` |
| C3, H3, O3 | the memory signature equals the documented one | `201:TRF-000001|200|422:idempotency_key_reused|422:insufficient_funds|500:transfer_failed|90000:110000|true:1:2|1` |
| C4, H4, O4 | the jdbc signature equals the memory signature | equal |

(C, H, O stand for clean, hexagonal, onion; each of the three variants has four assertions, 12 in total, plus the three layered ones.)

### 7.5 PREDICTED outcome

The layered start is refused with a message naming memory (`start.sh` dies before any JVM starts, so no health endpoint answers); clean, hexagonal and onion give the documented signature on memory AND the same signature on jdbc, without any change in their inner rings (C-15). The signature carries no later transfer id, which is why the id gap after a jdbc rollback (17 section 8 item 18) cannot make the two modes differ here.
Timing (ESTIMATE): six JVM starts of 5 to 20 s each.

### 7.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| a signature that differs only on the jdbc side | a rollback or ordering difference of the adapters (a ledger written in another order, a sequence value consumed by a rolled-back transfer, an audit read at a different isolation level, items 18 and 19) | the two signatures printed side by side |
| a layered start that succeeds with memory | `start.sh` and `StartupChecks` both let it through | `.run/layered.log`, `StartupChecksPlainTest.memoryPersistenceIsRefusedWithAClearMessage` |
| a refusal message that does not mention memory | not a clear message | `REFUSE_OUT` in the output |
| the memory signature differs from the documented one | a behaviour difference already on memory (compare S06-02, S06-03) | the signature line |

### 7.7 Property proven, fix, rollback

Property: persistence behind a port is a plug in the inner-ring variants (clean `AccountGateway`, `TransferGateway`, `LedgerGateway` and `TransactionBoundary`; hexagonal output ports with a `TransactionExecutor`; onion repository interfaces with a `UnitOfWork`); the layered variant pays for its simplicity with no second adapter. Fix: keep the persistence ports in the inner ring and the SQL and the maps in the outer ring; make the memory adapter snapshot and restore all state in its unit of work. Rollback: n/a. Cleanup: the trap; the database keeps running.
Production adaptation: run the same contract suite against every adapter an inner ring claims to support, in the pipeline (see the gap noted in [10-TESTING.md](10-TESTING.md): the shared suite runs on memory only for clean, hexagonal and onion).

### 7.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Assertions passed / failed | |
| `start.sh` exit status and last output line for layered with memory | |
| Memory signature observed (clean, hexagonal, onion) | |
| Jdbc signature observed (clean, hexagonal, onion) | |
| Notes | |

## 8. S06-07 Twenty parallel transfers, in opposite directions, never lose money or deadlock

### 8.1 Purpose and business impact

Two customers pay each other at the same moment. A bank that locks the sender first deadlocks when the other request locks the receiver first; a bank without locks loses an update and the books stop balancing. Every adapter locks the two account rows in ASCENDING id order inside the transaction (`SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE`), so opposite transfers queue instead of deadlocking. A second burst fires the SAME idempotency key ten times at once: exactly one request may create the transfer, the others must be answered as replays, never as a 500 from a unique-key violation.
Proves: ordered locking and idempotency under contention on a real database ([ADR-008](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-012](adr/ADR-012-idempotency-fingerprint-and-replay.md)) in all four variants. It is a correctness scenario: no throughput or latency is asserted or compared (brief section 8). Isolation is PostgreSQL's default READ COMMITTED with row locks; serialization failures are not retried (17 section 8 item 10, Week 03 covers that).

### 8.2 How to run

```bash
# working directory: week-06
bash scripts/db-up.sh
bash scripts/run-scenario.sh S06-07        # one variant at a time with --persistence jdbc --lab
```

The bursts are released together through a barrier file in a temporary folder (`mktemp -d`, bounded wait of 20 s, no sleeps decide the result); the trap kills the background requests, stops the variant in flight and removes the temporary files.

### 8.3 Steps

Per variant: `begin_variant V jdbc`; burst 1: `lab_reset`, then 10 background `fire` calls A to B and 10 B to A, amount 1000, distinct keys, released by `touch go`; `wait`; count of 201 and of 5xx answers; both balances; the audit. Burst 2: `lab_reset`, then 10 background `fire` calls A to B, amount 1000, ONE key; count of 201, 200 and 5xx; both balances; the audit; `stop_variant`.

### 8.4 Fixed assertions (56, from the script: 4 x 14)

Per variant (14):

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | burst 1: all 20 transfers answered 201 | `20` |
| 2 | burst 1: no 5xx answer | `0` |
| 3 | burst 1: ACC-A is back at | `100000` |
| 4 | burst 1: ACC-B is back at | `100000` |
| 5 | burst 1: audit `balanced` | `true` |
| 6 | burst 1: audit `transfers` | `20` |
| 7 | burst 1: audit `ledgerEntries` | `40` |
| 8 | burst 1: audit `totalMinor` | `200000` |
| 9 | burst 2: no 5xx answer for ten requests with one key | `0` |
| 10 | burst 2: exactly one request created the transfer (201) | `1` |
| 11 | burst 2: nine requests were answered as replays (200) | `9` |
| 12 | burst 2: audit `transfers` | `1` |
| 13 | burst 2: ACC-A moved once | `99000` |
| 14 | burst 2: ACC-B moved once | `101000` |

### 8.5 PREDICTED outcome

Burst 1 ends with 100000 on each account (ten transfers each way of equal amount; the order in which they commit does not matter because every transfer is valid at any interleaving: the balances never fall below 90000) and 20 transfers with 40 ledger entries. Burst 2 creates one transfer and nine replays: layered and clean re-read the key after taking the row locks; hexagonal and onion do the same after the review round (17 section 8 item 24), so a same-key duplicate that waited on the lock is a replay, not `insufficient_funds` and not a unique-key 500.
Qualifications: `GET /audit/summary` is exact only while no transfer is running (17 section 8 item 19); this scenario reads it after `wait`. The memory adapters serialize all work under one global lock and are covered by the memory concurrency tests, not by this scenario (it runs on jdbc only).

### 8.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| a 5xx in burst 1 together with a deadlock message in `.run/V.log` | the lock order is not ascending or the rows are locked one at a time | `.run/V.log`, `lockForUpdate...InAscendingIdOrder` tests |
| `balanced` false or balances not 100000 | a lost update: no row lock, or the balance was read before the lock | audit body |
| a 5xx in burst 2 | the unique-key violation of `idempotency_key` is mapped to `transfer_failed` instead of being re-read and answered as a replay | the status counts printed as `burst 2: created= replays= server_errors=` |
| fewer than nine replays with no 5xx, or more than one 201 | the idempotency check ran outside the transaction or before the lock | `parallelRequestsWithTheSameKey...` tests |
| fewer than 20 answers of 201 without a 5xx (for example 429 or 000) | the machine or the pool refused requests; not a design finding, repeat on an idle machine | the codes in the temporary files, connection pool size |

### 8.7 Property proven, fix, rollback

Property: ascending-id row locking inside one transaction, and one winner per idempotency key, in four structures that share the same SQL shape. Fix: lock both rows in ascending id order in the same transaction as the idempotency check, and after a unique-key violation re-read the stored transfer in a new transaction. Rollback: n/a (the lab reset restores the fixture). Cleanup: the trap; the database keeps running.
Production adaptation: scale the burst with a load tool, add a connection-pool limit lower than the burst, and watch lock waits in `pg_stat_activity`.

### 8.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Assertions passed / failed | |
| Per variant: burst 1 created / server_errors | |
| Per variant: burst 2 created / replays / server_errors | |
| Repeat count (concurrency checks should be repeated three times) | |
| Notes | |

## 9. S06-08 The architecture rules hold, and each rule is proven to catch a violation

### 9.1 Purpose and business impact

An architecture drawn on a slide erodes the first time someone imports the wrong class under deadline. Each variant carries executable rules (ArchUnit): `ArchitectureTest` checks the production classes, `ArchitectureViolationProbeTest` feeds each rule a deliberately violating test-only class and requires the rule to FAIL, so a rule that silently checks nothing is caught too. The scenario runs both test classes for every variant and requires them to be green, not skipped and not empty.
Proves: the dependency rule as a fitness function ([ADR-009](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md)): layered downward dependencies and a passive model; clean concentric rings; hexagonal ports and adapters; onion rings. ArchUnit sees static class-file dependencies only (17 section 8 item 7); on rules that judge the accessed side, a probe must import both ends (item 17).

### 9.2 How to run

```bash
# working directory: week-06
bash scripts/run-scenario.sh S06-08        # no database, no running variant; needs mvn and java on PATH
bash scripts/test.sh clean -- -Dtest=ArchitectureTest     # the same run for one variant and one class, by hand
```

Prerequisites: JDK 21 and Maven on PATH (the first run downloads dependencies: C-01, C-02, C-03). `test.sh` removes any ambient `PB_DB_PASSWORD`, so the runs are offline; the shared contract classes are compiled into each variant but are not selected by `-Dtest=ArchitectureTest`.

### 9.3 Steps

Per variant, in order layered, clean, hexagonal, onion: `bash scripts/test.sh V -- -Dtest=ArchitectureTest` then `bash scripts/test.sh V -- -Dtest=ArchitectureViolationProbeTest`. `test.sh` adds `-Dsurefire.failIfNoSpecifiedTests=false`, sums the surefire report files NEWER than its start marker and prints `variant=V tests_run=N failures=N errors=N skipped=N`; the scenario parses that line.

### 9.4 Fixed assertions (40, from the script: 4 x 10)

Per variant and per class (two classes, five assertions each):

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | `scripts/test.sh` exits | `0` |
| 2 | `tests_run` at least the documented minimum (`assert_ge`) | at least 4 for `ArchitectureTest`, at least 3 for `ArchitectureViolationProbeTest` |
| 3 | `failures` | `0` |
| 4 | `errors` | `0` |
| 5 | `skipped` | `0` |

The minima are conservative floors (the brief lists at least four rules and at least three probes per variant), not the declared counts.

### 9.5 PREDICTED outcome

Both classes are green and nothing is skipped. The exact PREDICTED counts, recounted by reading the test classes (details in [10-TESTING.md](10-TESTING.md)):

| Variant | `ArchitectureTest` tests_run | of which rules | `ArchitectureViolationProbeTest` tests_run | of which probes that must fail |
|---|---|---|---|---|
| layered | 7 | 5 (+ 2 guards) | 5 | 5 |
| clean | 10 | 9 (+ 1 guard) | 15 | 13 (+ 1 guard, + 1 test that documents what R2 lets through) |
| hexagonal | 11 | 11 | 15 | 14 failing-rule probes + 1 cycle probe (15) |
| onion | 5 | 4 (+ 1 ring-population guard) | 6 | 6 (the cycle rule has no probe) |

Totals PREDICTED: 33 `ArchitectureTest` tests and 41 probe tests, 74 in all. Both exact numbers are stronger than the floors the script asserts, so a deleted test would NOT fail this scenario (17 section 8 item 22); the exact counts are checked by C-19.

### 9.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| `tests_run=0` | the class name differs from the contract or the run stopped before the test phase | the Maven output above the summary |
| errors on `ArchitectureTest` with a class-file exception | ArchUnit 1.4.1 cannot read Java 21 class files | C-02 |
| a failing `ArchitectureTest` rule | a production dependency crosses a ring: repair the dependency, not the rule | the `Rule '...' was violated` text names the class |
| a failing probe test | a rule does not detect the violation it claims to detect, or imports the wrong classes (17 section 8 item 17) | the probe class header names the rule it targets |
| exit status other than 0 with all counts 0 | Maven could not resolve a dependency (offline or wrong version) | C-01, C-02, C-03 |

### 9.7 Property proven, fix, rollback

Property: the dependency rule is checked by the build, and every rule is shown to be able to fail. Fix: repair the production dependency (not the rule) when `ArchitectureTest` fails; strengthen the rule when a probe is not caught. Rollback: n/a (nothing changes; `target/` folders are rebuilt by Maven). Cleanup: nothing is left running.
Production adaptation: run the same rules in the pipeline on every commit and fail the build on a violation.

### 9.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine, `java -version`, `mvn -version` | |
| `scenario_result` line | |
| Assertions passed / failed | |
| `ArchitectureTest` tests_run per variant (layered, clean, hexagonal, onion) | |
| `ArchitectureViolationProbeTest` tests_run per variant | |
| Notes | |

## 10. S06-09 The business rules run without Spring in clean, hexagonal and onion, and not in layered

### 10.1 Purpose and business impact

The practical payoff of an inner ring is a fast, framework-free test of the money rules: no application context, no database, no port. The scenario shows it from two sides. First it runs the plain tests of every variant (classes whose names end in `PlainTest`: no Spring context, and no `org.springframework` import in the plain tests of the three inner-ring variants) and requires them to be green. Then it asks the Compare tool to count `org.springframework` imports inside each variant's inner rings: 0 for clean (`entity`, `usecase`), hexagonal (`domain`, `application`) and onion (`core`, `application`); more than 0 for layered (`service`, `model`), whose service layer IS the business logic and uses Spring (`@Service`, `@Transactional`) and `JdbcClient` through concrete repositories. The numbers measure coupling; they are not a verdict on which style is better (17 section 8 item 1).
Proves: C-14 (inner-ring tests run without Spring) and the coupling metric `inner_spring_imports` ([ADR-015](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md)). The layered variant also has plain tests, but only for its passive pieces (hasher, validation, strict body reader, error shapes, startup rules); its transfer rules need a `JdbcClient` and are tested against a real database or through the contract suite ([10-TESTING.md](10-TESTING.md)).

### 10.2 How to run

```bash
# working directory: week-06
bash scripts/run-scenario.sh S06-09        # needs mvn and java on PATH; no database, no running variant
bash scripts/compare.sh --format table     # the Compare tool alone, human readable
bash scripts/compare.sh --format flat      # key=value lines, as the scenario reads them
```

### 10.3 Steps

1. Per variant: `bash scripts/test.sh V -- -Dtest=*PlainTest` (the scenario passes `-Dtest=*PlainTest`), parse `variant=V tests_run=N failures=N errors=N skipped=N`.
2. Once: `bash scripts/compare.sh --format flat`; read `variant.<name>.inner_files` and `variant.<name>.inner_spring_imports`.

### 10.4 Fixed assertions (25, from the script: 4 x 4 + 9)

Per variant (4): `test.sh` exits 0; `tests_run` at least the documented minimum; `failures` 0; `errors` 0. Compare (9):

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| V1..V4 | per variant: `test.sh` exits 0 | `0` |
| V5..V8 | per variant: `tests_run` at least the minimum (layered 3, clean 8, hexagonal 8, onion 8) | see 10.5 |
| V9..V12 | per variant: `failures` | `0` |
| V13..V16 | per variant: `errors` | `0` |
| K1 | `compare.sh` exits | `0` |
| K2..K5 | `inner_files` at least 1 for each variant (so that a zero below cannot come from scanning nothing) | layered 26, clean 40, hexagonal 25, onion 38 (PREDICTED, recounted by listing the inner packages) |
| K6, K7, K8 | `inner_spring_imports` of clean, hexagonal, onion | `0` |
| K9 | `inner_spring_imports` of layered, at least 1 | 10 (PREDICTED, recounted from the import lines of `service` and `model`) |

The minima are conservative floors. The assertions are numbered V1.. here for reading; in the script the per-variant four come together, variant by variant, followed by the nine Compare assertions.

### 10.5 PREDICTED outcome

All plain tests green. PREDICTED `tests_run` for `-Dtest=*PlainTest`, recounted from the test classes (details in [10-TESTING.md](10-TESTING.md)): layered 57 (8 classes), clean 100 (9 classes), hexagonal 75 (8 classes), onion 68 (6 classes), 300 in all. The scenario asserts only the floors 3, 8, 8, 8. Compare: `inner_spring_imports` layered 10, clean 0, hexagonal 0, onion 0; `inner_jdbc_imports` is printed but not asserted.
Qualifications: onion's `StartupChecksTest` imports Spring, so its name does not end in `PlainTest` and it is not counted here (it starts no Spring context); the count is by text and import lines after stripping comments, string literals and text blocks, so the figures are indicative (17 section 8 item 14).

### 10.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| `inner_spring_imports` above 0 in clean, hexagonal or onion | a leak: an annotation or a Spring type in the inner ring; open the file that the ring rule of `ArchitectureTest` should have caught first | the Compare listing, S06-08 |
| `inner_spring_imports` 0 for layered | the Compare tool scans the wrong folders | `inner_files` of layered, `tools/Compare.java` ring definition |
| `tests_run` below the minimum | plain tests were renamed or moved into a Spring test class | `ls variants/V/src/test/java` for `*PlainTest.java` |
| `test.sh` exit non-zero with failures | a business rule broke; read the surefire report named in the Maven output | `variants/V/target/surefire-reports` |
| exit 2 | `mvn` or `java` missing | `command -v mvn java` |

### 10.7 Property proven, fix, rollback

Property: an inner ring that imports no framework is testable without one; the metric makes the difference visible without a judgement. Fix: move the Spring type out of the inner ring (a port or interface stays inside, its implementation goes outside). Rollback: n/a (nothing changes). Cleanup: nothing is left running.
Production adaptation: publish the import counts per module on every build as a trend line and alert when an inner ring gains a framework import.

### 10.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Assertions passed / failed | |
| `*PlainTest` tests_run per variant (layered, clean, hexagonal, onion) | |
| `inner_files` per variant | |
| `inner_spring_imports` per variant | |
| Notes | |

## 11. S06-10 Where does the transaction live? Each architecture answers differently, and says so

### 11.1 Purpose and business impact

"Where is the transaction boundary?" is the first question in an incident review of a half-applied transfer. The four architectures answer differently: layered puts a framework annotation inside the business layer; clean lets the use case call a `TransactionBoundary` port that the use-case ring owns; hexagonal keeps the application core free of transactions and wraps the input port with a decorator in the composition root; onion lets the application service use a `UnitOfWork` interface owned by the domain ring. Each running variant reports its choice at `GET /lab/info` (`transactionPlacement`), and the Compare tool lists the source files that actually contain `@Transactional` or `TransactionTemplate` (`transactional_sites`), so the claim can be checked against the code.
Proves: transaction placement is observable and differs ([ADR-007](adr/ADR-007-transaction-placement-per-variant.md)); the claim made by the running application and the claim made by the source scan agree.

### 11.2 How to run

```bash
# working directory: week-06
bash scripts/db-up.sh                      # layered starts only with jdbc
bash scripts/run-scenario.sh S06-10        # starts the four variants, reads /lab/info, runs the Compare tool once
```

Prerequisites: Java 21 (the Compare tool is a single-file source program), `curl`, the jars, the database, ports 20601..20604 free.

### 11.3 Steps

1. `begin_variant V` for the four variants (layered jdbc, the others memory, all `--lab`).
2. `bash scripts/compare.sh --format flat` once; the `transactional_sites` lines are printed.
3. Per variant: `GET /lab/info`; the value `variant.V.transactional_sites` is split on `;` to count the files.

### 11.4 Fixed assertions (30, from the script: 4 x 7 + 2)

Per variant (7):

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | `GET /lab/info` answers | `200` |
| 2 | `/lab/info` `variant` | the variant name |
| 3 | `/lab/info` `transactionPlacement` equals the exact text | layered `declarative @Transactional on the service layer`; clean `use case calls the TransactionBoundary port (owned by the use-case ring)`; hexagonal `decorator on the input port, applied in the composition root`; onion `application service uses the UnitOfWork interface owned by the domain ring` |
| 4 | `/lab/info` `persistence` | layered `jdbc`, the others `memory` |
| 5 | the Compare tool finds at least one transactional site (number of `;`-separated paths, `assert_ge` 1) | at least 1 |
| 6 | the sites listing names the expected file | layered `TransferService`, clean `SpringTransactionBoundary`, hexagonal `SpringTransactionExecutor`, onion `SpringUnitOfWork` |
| 7 | the sites listing names no inner-ring or web class | layered: no `Controller` or `Repository`; clean: no `Interactor`; hexagonal: no `TransferMoneyService`; onion: no `TransferApplicationService` |

Plus two global assertions: `compare.sh` exits `0`, and the four placement texts are all different (`sort -u | wc -l` equals `4`).

### 11.5 PREDICTED outcome

Four different texts. PREDICTED `transactional_sites` (ESTIMATE: the tool counts code lines after stripping comments, string literals and text blocks, and skips import lines; paths are relative to `src/main/java`):

| Variant | PREDICTED value | Reading |
|---|---|---|
| layered | `8:` followed by three `;`-separated paths under `com/senior/pocketbank/service/` (`AccountService.java`, `AuditService.java`, `TransferService.java`) | eight `@Transactional` lines in the service layer: the annotation sits in the business layer, by design |
| clean | `2:com/senior/pocketbank/framework/config/SpringTransactionBoundary.java` | the template lives only in the outermost ring |
| hexagonal | `4:com/senior/pocketbank/bootstrap/SpringTransactionExecutor.java` | only the composition root; the decorator `TransactionalTransferUseCase` and the application services contain none |
| onion | `4:com/senior/pocketbank/infrastructure/config/SpringUnitOfWork.java` | only the infrastructure ring; the application service calls the domain ring's `UnitOfWork` interface |

Qualifications: the memory adapters of the three inner-ring variants have their own `MemoryTransactionBoundary`, `MemoryTransactionExecutor` and `MemoryUnitOfWork`, which are not Spring and so are not listed; the layered placement only exists on jdbc; `GET /lab/info` does not prove that the claim is true, the Compare scan does (and still only by text).

### 11.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| a text that differs by one word | the lab controller and the documentation drifted apart (the text is contractual; the shared suite pins it too) | `ContractSuite.labInfoDescribesTheVariantAndFollowsTheFailureSetting` |
| a transactional site in `TransferMoneyInteractor`, `TransferMoneyService` or `TransferApplicationService` | the inner ring was given a transaction annotation or template: the ring rule was bypassed | `ArchitectureTest` (S06-08) |
| an empty `transactional_sites` value | the Compare tool's key or file format changed | `tools/Compare.java`, `bash scripts/compare.sh --format flat` |
| fewer than four distinct texts | two variants report the same placement | the `/lab/info` bodies in the output |

### 11.7 Property proven, fix, rollback

Property: the same business operation, four different transaction owners (declarative annotation in the service, port owned by the use-case ring, decorator applied by the composition root, unit of work owned by the domain ring). Fix: keep the annotation or template in the outer ring (clean, hexagonal, onion) and expose the boundary through a port or decorator; accept the annotation in layered and document it (ADR-003, ADR-007). Rollback: n/a (nothing changes). Cleanup: the trap stops every variant it started.
Production adaptation: expose the architectural choice as build metadata and diff it in code review when a transaction boundary moves.

### 11.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine | |
| `scenario_result` line | |
| Assertions passed / failed | |
| `transactional_sites` observed per variant | |
| Placement texts observed per variant | |
| Notes | |

## 12. S06-11 Misconfiguration is refused at startup, lab endpoints are off by default, and the server listens on loopback only

### 12.1 Purpose and business impact

A bank service that starts with a typo in its persistence setting, or with a database configured but no password, fails later and in a confusing place (the first customer request). Failing fast at startup with a clear message is cheaper. The lab endpoints (reset, failure injection) can destroy a ledger, so they must answer 404 `not_found` unless explicitly enabled (`pocketbank.lab.enabled=true`), and the application must listen on `127.0.0.1` only (no authentication exists in this lab, 17 section 8 item 5).
Proves: [ADR-014](adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md): `StartupChecks` in every variant, lab gating and the loopback bind, observed from the outside. No database is needed: the refusals happen before any connection and the lab-off check uses the memory adapter.

### 12.2 How to run

```bash
# working directory: week-06
bash scripts/run-scenario.sh S06-11        # needs java, curl, lsof or netstat; builds missing or stale jars first (needs Maven then)
```

Prerequisites: the four jars (the script calls `ensure_built all` and exits 2 when they are missing and cannot be built), ports 20602..20604 free. The refusal cases are started DIRECTLY with `java -jar variants/V/target/pocketbank-V.jar --server.port=0 --server.address=127.0.0.1 ...` in a subshell that unsets ambient `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `POCKETBANK_*`, `PB_*`, `JDK_JAVA_OPTIONS` and `JAVA_TOOL_OPTIONS`, each bounded by 120 s; no password is given anywhere. The lab-off cases use `bash scripts/start.sh --variant V --persistence memory` WITHOUT `--lab`, one variant at a time. Not covered (needs a database): the lab-off check of layered, because layered starts only with jdbc.

### 12.3 Steps

1. Step 1, per variant (four runs): `--pocketbank.persistence=bogus --pocketbank.lab.enabled=true`; read the exit status and the output.
2. Step 2, per variant (four runs): `--pocketbank.persistence=jdbc --pocketbank.lab.enabled=true` with no `PB_DB_PASSWORD`; read the exit status and the output.
3. Step 3, per clean, hexagonal, onion: start without `--lab`; `GET /lab/info`, `POST /lab/reset`, `POST /lab/failure?at=NONE`, `GET /actuator/health`, `GET /api/v1/accounts`; read the listener lines of the port with `lsof -nP -iTCP:PORT -sTCP:LISTEN` (or `netstat -an`); stop.

### 12.4 Fixed assertions (40, from the script)

| Group | Count | Assertions | Expected (PREDICTED) |
|---|---|---|---|
| unknown persistence value, 4 variants x 2 | 8 | the JVM exits with a failure status (`assert_ge` 1); the output mentions `persistence` | exit 1; message names the property |
| jdbc without a password, 4 variants x 2 | 8 | exit status at least 1; the output mentions the password (`[Pp]assword` or `PB_DB_PASSWORD`) | exit 1; message names `PB_DB_PASSWORD`, never a value |
| lab off, clean, hexagonal, onion x 6 | 18 | `GET /lab/info` 404; its error code `not_found`; `POST /lab/reset` 404; `POST /lab/failure?at=NONE` 404; `GET /actuator/health` 200; `GET /api/v1/accounts` 200 | as listed |
| loopback, clean, hexagonal, onion x 2 | 6 | the listener lines contain `127.0.0.1:PORT`; no wildcard (`*`, `0.0.0.0`, `::`) listener on that port | as listed |

### 12.5 PREDICTED outcome

All eight refusals exit with status 1 and a one-line message naming the property or `PB_DB_PASSWORD`; with the lab off every `/lab/**` call answers 404 `not_found` while the API and the health endpoint work; the listener is `127.0.0.1` only. The assertion on the words "persistence" and "password" is weak by design: the exit status is the real gate (17 section 8 item 22). The scenario does not check the layered `StartupChecks` message for `memory` (that is S06-06 and `StartupChecksPlainTest`).
Timing (ESTIMATE): eight short JVM attempts and three JVM starts; a refusal that does NOT happen (the application starts) is detected as a 120 s timeout with exit status -1 in the log.

### 12.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| a refusal case that times out (status -1) | the application started although it must not: `StartupChecks` missing or too late | the refusal log lines printed with `grep -i persistence` |
| output without the word `persistence` or `password` | a bare stack trace instead of a clear message | the printed log lines |
| `/lab/info` answers 200 with the lab off | the gate is missing in `LabController` | `L1_CODE` line in the output |
| a wildcard listener | `server.address` is not set to `127.0.0.1` | `lsof` lines printed |
| exit 2 | a jar is missing and Maven could not build it, or neither `lsof` nor `netstat` exists | the precondition line |

### 12.7 Property proven, fix, rollback

Property: fail fast at startup with a clear message; lab endpoints off and loopback bind as secure defaults, in four structures. Fix: validate the property in `StartupChecks` (fail fast with a one-line message), gate `LabController` on `pocketbank.lab.enabled`, set `server.address=127.0.0.1` in `application.properties`. Rollback: n/a (nothing changes). Cleanup: the trap kills any refusal JVM still alive, stops the variant in flight and removes the temporary log folder.
Production adaptation: add the same startup checks to the deployment pipeline (a smoke start with a broken configuration must fail) and put authentication in front of any administrative endpoint instead of relying on loopback.

### 12.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine, `lsof` or `netstat` used | |
| `scenario_result` line | |
| Assertions passed / failed | |
| Exit status per refusal case (8 values) | |
| Listener lines per variant | |
| Notes | |

## 13. S06-12 The full unit suite of every variant runs offline and reports what it skipped

### 13.1 Purpose and business impact

A team must be able to run every test on a laptop on a train: no PostgreSQL, no secret, no network after the first Maven download. The suites must be green, and the tests that need a database (the layered contract run and service tests, the jdbc adapter tests of the other variants) must be SKIPPED visibly, not silently passed and not failing. The scenario runs the whole suite of all four variants with the database password removed from the environment and prints the totals per variant, including the skipped count that C-19 recounts against the documents.
Proves: the offline test strategy of [10-TESTING.md](10-TESTING.md): the database guard (`@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD")`), the shared contract sources compiled into each variant (C-03) and the green plain, architecture and memory tests.

### 13.2 How to run

```bash
# working directory: week-06
bash scripts/run-scenario.sh S06-12        # runs: bash scripts/test.sh all   (PB_DB_PASSWORD removed from the run)
bash scripts/test.sh all --with-db         # NOT this scenario: the database tests too (needs bash scripts/db-up.sh)
```

Prerequisites: JDK 21 and Maven on PATH, first-run internet access for dependencies (C-01, C-02, C-03). No database, no secret: even if `PB_DB_PASSWORD` is set in your shell, `test.sh` unsets it unless `--with-db` is given.

### 13.3 Steps

One call: `bash scripts/test.sh all`, which runs `mvn -q -f variants/V/pom.xml test` for the four variants in order and prints, per variant, `variant=V tests_run=N failures=N errors=N skipped=N` and a final `total tests_run=... skipped=...`. The scenario parses the per-variant lines.

### 13.4 Fixed assertions (17, from the script: 1 + 4 x 4)

| # | Assertion | Expected (PREDICTED) |
|---|---|---|
| 1 | `scripts/test.sh all` exits | `0` |
| per variant, 2 | `tests_run` at least the documented minimum | layered 15, clean 40, hexagonal 40, onion 40 |
| per variant, 3 | `failures` | `0` |
| per variant, 4 | `errors` | `0` |
| per variant, 5 | `skipped` is a number and at least the minimum | layered 1, clean 0, hexagonal 0, onion 0 |

### 13.5 PREDICTED outcome

Green offline run. The exact numbers are NOT predictable (17 section 8 item 15): the database-backed test classes are guarded only at class level, and surefire reports a class-level skip as one skipped container or as one skipped entry per method, depending on its version. The two PREDICTED readings (ESTIMATE, derived in [10-TESTING.md](10-TESTING.md); own declared tests 92, 161, 132, 112 plus the 48 shared contract tests per variant):

| Variant | `tests_run` if a skipped class counts once | `skipped` | `tests_run` if every method of a skipped class counts | `skipped` |
|---|---|---|---|---|
| layered | 72 | 3 | 140 | 71 |
| clean | 204 | 1 | 209 | 6 |
| hexagonal | 169 | 1 | 180 | 12 |
| onion | 152 | 1 | 160 | 9 |
| total | 597 | 6 | 689 | 98 |

Both readings satisfy every floor the script asserts. Layered's contract run is skipped without the database (the 48 contract tests do not run for layered offline); the contract tests of clean, hexagonal and onion run on the memory adapter.

### 13.6 What a failure would mean

| Observed | Meaning | Evidence |
|---|---|---|
| `tests_run` far below the minimum with 0 failures | a test class was not picked up (the name does not end in `Test`) or the shared contract sources were not added to the variant | C-03; `variants/V/target/surefire-reports` |
| `skipped` 0 for layered | its database tests lack the environment guard and would fail without a database | `VariantContractTest`, `JdbcAdapterTest`, `TransferServiceJdbcAdapterTest` of layered |
| errors on `VariantContractTest` | the Spring context did not start (read the surefire report), or `PB_DB_PASSWORD` leaked in and no database answers (item 15) | the report's stack trace |
| a timing-sensitive concurrency test fails once | a loaded machine; repeat before believing it (C-13 style) | the report |
| exit 2 | `mvn` or `java` missing | `command -v mvn java` |

### 13.7 Property proven, fix, rollback

Property: the whole suite is runnable offline, DB tests skip visibly, and the totals are reproducible once a skip convention is fixed. Fix: give every DB test the `PB_DB_PASSWORD` guard, keep the other tests free of any database, make the pom add `contract/src/test/java`; a TCP-check `ExecutionCondition` would also make a set-but-unreachable password skip instead of fail (item 15). Rollback: n/a. Cleanup: nothing is left running.
Production adaptation: run this offline suite on every commit and the DB-backed suite (`PB_DB_PASSWORD` set, a database service in the pipeline) nightly.

### 13.8 Results (blank)

| Field | Value |
|---|---|
| Date and machine, `java -version`, `mvn -version`, surefire version used | |
| `scenario_result` line | |
| Assertions passed / failed | |
| `tests_run`, `failures`, `errors`, `skipped` per variant | |
| `total` line | |
| Skip convention observed (class once, or every method) | |
| Notes | |

## 14. Running order, dependencies and summary

### 14.1 Dependencies

| Scenario | Needs the database | Starts variants | Needs Maven | Needs jars | Leaves running |
|---|---|---|---|---|---|
| S06-01, S06-02, S06-03, S06-04, S06-10 | yes (layered jdbc) | all four | no (S06-10 needs `java` for the Compare tool) | yes | nothing (trap) |
| S06-05, S06-06, S06-07 | yes | one at a time | no | yes | nothing (the database keeps running) |
| S06-08, S06-09, S06-12 | no | none | yes | no (tests compile their own classes) | nothing |
| S06-11 | no | refusal JVMs and three variants | only to build missing or stale jars | yes (built by `ensure_built`) | nothing (trap) |

The scenarios call `start.sh`, which itself builds a missing or stale jar (`ensure_built`) when Maven is available, so `bash scripts/build.sh all` before the first run is a convenience and a C-04 check, not a hard requirement for the JVM scenarios. Cleanup of everything: `bash scripts/stop.sh all`, `bash scripts/db-down.sh` (add `--volumes` to drop the data volume).

### 14.2 Troubleshooting a failing scenario (decision order)

1. Exit 2: read the one precondition line (database, tool, jar, port) and satisfy it; nothing was asserted.
2. A variant did not start: `.run/V.log`, `bash scripts/health.sh`, `lsof -nP -iTCP:2060N -sTCP:LISTEN` (a foreign process on the port: `start.sh` refuses and never kills it).
3. Database scenarios fail at start with a login error: `.run/db-password` and the volume are out of sync (17 section 8 item 21, C-10); `bash scripts/db-down.sh --volumes`, then `bash scripts/db-up.sh`.
4. A parity assertion names a variant: compare its signature with layered's printed line and read the matching class (section 2.6 lists them).
5. A concurrency assertion fails once: repeat on an idle machine three times before treating it as a finding (C-12).
6. A Maven-driven scenario shows `tests_run=0`: dependency resolution failed (C-01, C-02, C-03) or the class name filter matched nothing.

### 14.3 Summary table (blank for actual)

PREDICTED `bash scripts/run-scenario.sh all` with the database up and nothing running: `passed=12 failed=0 skipped=0 total=12`. PREDICTED without `bash scripts/db-up.sh`: `passed=4 failed=8 skipped=0 total=12` (S06-01 .. S06-07 and S06-10 exit 2 and count as FAIL).

| Scenario | Assertions | PREDICTED | Actual passed | Actual failed | Exit status | REPORT ONLY (durations) |
|---|---|---|---|---|---|---|
| S06-01 | 58 | 58 pass | | | | |
| S06-02 | 88 | 88 pass | | | | |
| S06-03 | 55 | 55 pass | | | | |
| S06-04 | 419 | 419 pass | | | | |
| S06-05 | 72 | 72 pass | | | | |
| S06-06 | 15 | 15 pass | | | | |
| S06-07 | 56 | 56 pass | | | | |
| S06-08 | 40 | 40 pass | | | | |
| S06-09 | 25 | 25 pass | | | | |
| S06-10 | 30 | 30 pass | | | | |
| S06-11 | 40 | 40 pass | | | | |
| S06-12 | 17 | 17 pass | | | | |
| total | 915 | 915 pass | | | | |
| `run-scenario.sh all` | n/a | `passed=12 failed=0 skipped=0 total=12` | | | | |
