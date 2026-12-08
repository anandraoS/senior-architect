# 16 - Daily Lessons (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. Every command below was written but never run. Every output is a PREDICTION from reading the code, labelled PREDICTED, ESTIMATE or UNVERIFIED; where a command depends on macOS, Docker Desktop, PostgreSQL behaviour, JDK output formats or Spring Boot 4 / Spring 7 / Jackson 3 behaviour it is marked "verify on the Mac". Measurement tables are blank. Learning mastery is a separate status from generation (see [../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md)); nothing here is complete until you have done the work.

Six sessions of 90 minutes plus one optional revision day. Every session has the same five blocks:

| Block | Minutes | Purpose |
|---|---|---|
| Concepts | 20 | Specific reading, then say the idea in your own words |
| Design | 20 | A paper or Markdown exercise that produces an artefact |
| Code | 30 | Exact commands and file reading in this repository |
| Failure simulation | 10 | A bounded, safe fault and its diagnosis |
| Communication and interview | 10 | Speak the answer aloud; use [13-QUESTIONS.md](13-QUESTIONS.md) |

## How to use this file

1. Working directory is `week-02` for every command unless stated. From the repository root run `cd "week-02"`. The parent folder name contains a space, so quote any path you type that includes it.
2. Core work is exactly the five blocks (90 minutes). Optional extended exercises are listed separately at the end of each day. They are NOT part of the 90 minutes and do not pretend to fit: scenarios start an application, warm it up, run load for 10 to 30 seconds and shut it down, which takes minutes each, and the first Maven build needs internet and time. Do them on another day or skip them.
3. Setup is not counted in the session. Before Day 1 follow [02-SETUP.md](02-SETUP.md): Java 21 on `PATH`, Maven 3.9.x, Docker Desktop running, curl, a first successful `bash scripts/test.sh` (118 tests predicted in 14 classes, see [10-TESTING.md](10-TESTING.md) and check C-14 in [17-VERIFICATION.md](17-VERIFICATION.md)). If the first build or the first database start has not been done, do it before the session, not inside it. The PostgreSQL image download alone can take longer than a session block (verify on the Mac, check C-02).
4. Only one lab runs at a time. Ports 20201 (app), 20202 (PostgreSQL) and 20203 (flawed baseline instance) must be free or already belong to this project (check C-08). End every day with `bash scripts/stop.sh`; the database container stays up unless you stop it.
5. `.run/` holds logs, JFR files, thread dumps, results, the per-run admin token and the generated database passwords. Treat it as sensitive; delete what you do not need. `bash scripts/reset.sh --yes` is DESTRUCTIVE (it removes the containers, the data volume and `.run/`) and appears only on the Revision day.
6. Never put the admin token or a database password on a command line. The scripts read them from `.run/` themselves. Where a day needs an admin call, use the helper through a throwaway `bash -c` shown below; it sends the token through curl's stdin configuration.
7. Keep a notebook. At the end of each session write three lines: what I predicted, what happened (or "not run"), what I would check next.
8. Every number printed here is a PREDICTION or ILLUSTRATIVE arithmetic. Replace each with your own observation, or write "not run".

Helpers used on several days (copy into your terminal, not into a file):

```bash
BASE=http://127.0.0.1:20201
BASE_BAD=http://127.0.0.1:20203
# admin calls without the token on a command line (verify on the Mac); the helper sends it through curl's stdin configuration
admin_stats() { bash -c '. scripts/lib.sh; admin_get "http://127.0.0.1:20201/admin/stats"'; echo; }
admin_expire() { bash -c '. scripts/lib.sh; admin_call POST "http://127.0.0.1:20201/admin/expire"; echo "$HTTP_CODE $HTTP_BODY"'; }
```

Reading references that exist outside this repository (look them up; they are standard): the PostgreSQL documentation chapters on concurrency control (transaction isolation, explicit locking) and on `UPDATE`; Brian Goetz et al., Java Concurrency in Practice, chapters 5 to 8 (blocking, thread pools, saturation policies); the HikariCP wiki page "About Pool Sizing"; JEP 444 (Virtual Threads) and the "pinning" section; JEP 446 (Scoped Values, preview in Java 21); Martin Kleppmann, Designing Data-Intensive Applications, chapter 7 (transactions); John Little's law as taught in any queueing text; Gil Tene's talk on measuring latency (coordinated omission).

## Scenario integration map

The ten labs S02-01 to S02-10 are spread over the six days. Each day has a core part that fits the 90 minutes (mostly by hand, with at most one short script) and an optional part (the full scripted scenario). The durations are ESTIMATES for a first run on the Mac, including the application start.

| Scenario | Topic | Day | Core part (inside the 90 minutes) | Optional full scenario (outside) | Estimated full run |
|---|---|---|---|---|---|
| S02-01 | Healthy flash sale | Day 1 | Ten carts, `FlashSaleClient`, `db.sh invariants` by hand | `bash scripts/run-scenario.sh S02-01` | 3 to 6 minutes |
| S02-03 | Unsafe baseline versus atomic | Day 2 | One shot on each instance by hand, compare `db.sh invariants` | `bash scripts/run-scenario.sh S02-03` (two instances, warm-up, repeats) | 6 to 12 minutes |
| S02-02 | Duplicate idempotency key | Day 3 | Sequential duplicate and key reuse by hand | Full scenario with six concurrent duplicates | 3 to 6 minutes |
| S02-04 | Reservation expiry | Day 3 | Short TTL, one sweep, a late confirm | Full scenario with the confirm-versus-expire race | 4 to 8 minutes |
| S02-06 | Pool size sweep 2, 5, 10 | Day 4 | `LittleLaw` arithmetic only | Three restarts and three loads of 12 s | 10 to 15 minutes |
| S02-08 | Slow SQL and pool timeout | Day 4 | Pool 2, one 12 s load, `db.sh activity`, one checkout during the load | The scripted assertions and recovery | 4 to 8 minutes |
| S02-09 | Pinning on Java 21 | Day 5 | 20 requests to `/lab/pin` and `/lab/nopin` with two carriers | Full scenario with JFR and the pinned-event count | 5 to 10 minutes |
| S02-05 | Platform versus virtual threads | Day 5 | The Little's Law prediction and one switch of `--vthreads` read from the code | Two restarts, two 15 s loads with 50 users | 8 to 12 minutes |
| S02-10 | Context, deadline, disconnect | Day 6 | `/lab/context`, `/lab/slow` with a deadline, `db.sh activity` | Full scenario with the disconnect part | 4 to 8 minutes |
| S02-07 | Bounded versus unbounded admission | Day 6 | Read-lane shedding with a small load and one checkout | Two restarts, two loads of 100 users | 8 to 12 minutes |

`bash scripts/run-scenario.sh list` prints one line per scenario; `bash scripts/run-scenario.sh all` runs all ten in sequence and is far beyond a single day (Revision day). Scenario durations are sequential: only one runs at a time.

## Day 1

Theme: orientation, the data model, the stock invariant and the atomic reservation.

Goal: leave able to draw the tables, state `INV-STOCK`, explain why one conditional UPDATE decides who gets a phone, and show that the secure defaults hold. Scenario S02-01 (core part).

Prerequisites: setup done, tests green once (or at least built), Docker Desktop running, nothing foreign on ports 20201 to 20203.

### Concepts (20 minutes)

Read, in this order, and keep to the clock:
1. [../README.md](../README.md), business story and architecture summary (5 min).
2. [04-CONCEPTS.md](04-CONCEPTS.md): the sections on transactions, row locks and the atomic conditional update (10 min).
3. Source: `src/main/resources/db/schema.sql` (tables, CHECK constraints, the partial unique index `reservations_one_active_per_shopper`), `InventoryRepository.tryDecrement`, the Javadoc of `AtomicCheckoutStrategy` (5 min).

Be able to say: the invariant is `available + sum(RESERVED) + sum(CONFIRMED) = total` with `0 <= available <= total`; the cart never touches stock (ADR-005); one statement, `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty`, checks and changes under the row lock, and the affected-row count (0 or 1) is the answer.

### Design (20 minutes)

Artefact: one page in your notebook.
1. Draw the five tables (`products`, `inventory`, `carts`, `reservations`, `stock_events`) with keys and constraints. Mark which constraint stops a shopper holding two units (the partial unique index) and which stops a duplicate request (the unique `idempotency_key`).
2. PREDICT the outcome of ten simultaneous reserves against stock 3: how many 201, how many 409 `out_of_stock`, what `GET /inventory/PHONE-001` shows, and what the stock events sum to. Write the formula for each.
3. Write the Context and Decision paragraphs of ADR-003 from memory in five sentences each, then compare with [adr/ADR-003-atomic-conditional-update.md](adr/ADR-003-atomic-conditional-update.md).

### Code (30 minutes)

Start the stack and run the healthy flash sale by hand. The first `bash scripts/start.sh` also starts the database through `scripts/db-up.sh` if it is not running (verify on the Mac, checks C-02, C-03, C-09).

```bash
bash scripts/start.sh --checkout-max-wait-ms 5000
bash scripts/health.sh
curl -s http://127.0.0.1:20201/products/PHONE-001
```

Expected (PREDICTED; JSON field order and spacing may differ, check C-04): `health.sh` prints `health=UP` and `database_container=true`; the product response carries `"sku":"PHONE-001"`, `"name":"PhoneRush X1"`, `"priceMinor":4999900`, `"currency":"INR"`, `"available":3`.

Warm up the JVM with a throwaway shopper, then reset the fixture (a cold JVM can exceed the 500 ms lane wait on the first concurrent burst, 17 section 8 item 9; the 5000 ms wait above is the scripted remedy):

```bash
curl -s -X PUT "$BASE/carts/S900/items/PHONE-001" -H 'Content-Type: application/json' --data '{"qty":1}'
curl -s -X POST "$BASE/checkout/S900/reserve" -H 'Idempotency-Key: warmup-day1-0001' --data-binary ''
bash scripts/seed.sh --stock 3
```

Expected: the cart response is `{"shopperId":"S900","sku":"PHONE-001","qty":1}`; the reserve is 201 with `"status":"RESERVED"`; `seed.sh` prints `seed_stock=3` and the server's answer (`"stock":3`, `"shoppers":10`) after deleting S900's rows.

Ten cart adds, then confirm that no stock moved:

```bash
for n in 1 2 3 4 5 6 7 8 9 10; do
  s="$(printf 'S%03d' "$n")"
  printf '%s ' "$s"
  curl -s -o /dev/null -w '%{http_code}\n' -X PUT "$BASE/carts/$s/items/PHONE-001" \
    -H 'Content-Type: application/json' --data '{"qty":1}'
done
curl -s "$BASE/inventory/PHONE-001"
```

Expected: ten lines `S001 200` to `S010 200`; the inventory shows `"total":3`, `"available":3`, `"reserved":0`, `"confirmed":0`, `"reconciled":true`.

The rush, the invariant, the plan:

```bash
java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 10 --stock-check --key-mode unique
bash scripts/db.sh invariants
bash scripts/db.sh plan
```

Expected (PREDICTED): `reserved=3`, `out_of_stock=7`, `other=0`, `distinct_reservation_ids=3`; `inv_stock_ok=true`, `oversold=false`, `available=0`, `reserved=3`, `confirmed=0`; the plan output shows the conditional UPDATE using the primary key of `inventory` (verify on the Mac, check C-10). Which three shoppers won is not predictable: say why.

Read next, with the service still up: `CheckoutService` (admission then strategy), `AtomicCheckoutStrategy.doReserve` step by step, `ApiExceptionHandler` (one error shape, no stack traces).

### Failure simulation (10 minutes)

Secure defaults refusing unsafe requests.

```bash
curl -s -i "$BASE/lab/hold?ms=100" | head -n 1
curl -s -i "$BASE/products/PHONE-001?holdMs=100" | head -n 1
curl -s -i "$BASE/admin/stats" | head -n 1
curl -s -i "$BASE/actuator/env" | head -n 1
bash scripts/stop.sh
bash scripts/start.sh --unbounded
```

Expected (PREDICTED): 404 for `/lab/hold` (the controller does not exist outside lab mode); 400 with `lab_only` for `holdMs`; 401 for `/admin/stats` without a token (the 503 `admin_disabled` answer appears only while no token is configured at all, which `AdminDisabledApiTest` covers); 404 for `/actuator/env`; and the last command fails at once because `--unbounded` needs `--lab` (nothing is started). Restart normally afterwards if you continue.

### Communication and interview (10 minutes)

Say aloud, two minutes each: Q9 (atomic UPDATE versus `FOR UPDATE` versus a version column) and Q19 (write the conditional decrement) from [13-QUESTIONS.md](13-QUESTIONS.md). Then write five lines: "what makes three phones for ten people safe, and what does it not make fair".

### Expected learning

- You can draw the schema and name the invariant and the constraint behind each rule.
- You can explain why checking and changing stock in one statement removes the race, in terms of the row lock.
- You know the layered refusals (lab flag, token, loopback, actuator exposure) and which test covers each.

### Homework (45 to 60 minutes, outside the session)

1. Read `SchemaConstraintsTest` (11 tests) and list which rule each test protects.
2. Read `AtomicCheckoutTest.tenShoppersAndStockThreeGiveExactlyThreeReservationsAndSevenOutOfStock` and `Concurrent`: how is the burst made simultaneous without sleeping?
3. Write half a page: "what would stop working if the cart reserved stock (ADR-005)".

### Optional extended exercises (not in the 90 minutes)

- E1.1 (10 to 15 min): run the full scenario `bash scripts/run-scenario.sh S02-01`; compare its assertions with your hand run. A PASS means the scripted assertions held on that run on that machine; it is not a performance claim.
- E1.2 (20 min): connect with `bash scripts/db.sh psql` and run `SELECT * FROM stock_events ORDER BY id;` and `\d reservations`; explain each row.
- E1.3 (30 min): run all 118 tests with `bash scripts/test.sh` and read the Surefire summary (verify the count, check C-14).

Cleanup: `bash scripts/stop.sh`.

## Day 2

Theme: the race condition, the flawed baseline and isolation levels. Scenario S02-03 (core part).

Goal: leave able to show a lost update, explain why the CHECK constraints do not catch it, and say what each isolation level would and would not change.

Prerequisites: Day 1 done; the database container running.

### Concepts (20 minutes)

1. [04-CONCEPTS.md](04-CONCEPTS.md): lost update, read-modify-write, isolation levels, optimistic and pessimistic locking (10 min).
2. [adr/ADR-003-atomic-conditional-update.md](adr/ADR-003-atomic-conditional-update.md) options and rejected alternatives (5 min).
3. Source: `UnsafeCheckoutStrategy` (the Javadoc is the lesson) and `StrategyConfig` (how the unsafe choice is refused without lab mode) (5 min).

Be able to say: the unsafe version reads `available`, decides in Java, then writes the ABSOLUTE value `read - qty`; two buyers that both read 3 both write 2. The race exists without the gap; `--gap-ms` only widens it. READ COMMITTED is enough for the atomic statement; REPEATABLE READ would turn conflicts into 40001 errors and retries; SERIALIZABLE is for rules spanning rows.

### Design (20 minutes)

Artefact: a table in your notebook.
1. Fill three columns for the unsafe strategy, the atomic strategy and an optimistic version-column strategy: statements per reserve, lock hold time, what happens with ten contenders, retry code needed, what a CHECK constraint catches. For the optimistic column compute the attempts for k = 10 contenders on one row (about k(k+1)/2 = 55, ILLUSTRATIVE).
2. Write the interleaving of two buyers on the unsafe code on two timelines (read 3, read 3, write 2, write 2, two inserts) and mark the lost unit.
3. Decide: under which isolation level would the unsafe code stop overselling, and what would the client then see? (Answer in your own words, then check Q12.)

### Code (30 minutes)

Start the second, flawed instance next to the normal one. It uses schema `baseline`, port 20203, `phonerush.reservation.mode=unsafe` and a 50 ms read-to-write gap:

```bash
bash scripts/start.sh --checkout-max-wait-ms 5000
bash scripts/start.sh --baseline --gap-ms 50 --checkout-max-wait-ms 5000
bash scripts/health.sh
bash scripts/health.sh --baseline
```

Expected: both `health=UP`. Warm up both instances with S900 (as on Day 1, using `$BASE` and `$BASE_BAD`), then reset both:

```bash
bash scripts/seed.sh --stock 3
bash scripts/seed.sh --baseline --stock 3
```

Run the same ten-buyer rush against each and check the invariant of each schema:

```bash
java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --base "$BASE" --shoppers 10 --stock-check --key-mode unique
bash scripts/db.sh invariants phonerush
java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --base "$BASE_BAD" --shoppers 10 --stock-check --key-mode unique
bash scripts/db.sh invariants baseline
```

Expected (PREDICTED; the race is probabilistic): the atomic instance prints `reserved=3`, `out_of_stock=7`, and `inv_stock_ok=true`, `oversold=false`. The baseline usually prints a `reserved` above 3 and/or `inv_stock_ok=false` (with a 50 ms gap and ten buyers reading before the first write, many buyers read 3 and each writes 2). If your run shows no violation on the baseline, that proves nothing about safety: run it again. Note `distinct_reservation_ids` and the audit trail: in the baseline schema `stock_events` carries reason `UNSAFE_RESERVE`.

Check that a sequential run looks correct (the flaw is a race): reset the baseline, run `FlashSaleClient --base "$BASE_BAD" --shoppers 10 --sequential --stock-check` (verify the option, `--sequential`), and expect exactly three reservations.

### Failure simulation (10 minutes)

Look at the unsafe evidence from the database side:

```bash
bash scripts/db.sh psql --schema baseline -- -c "SELECT reason, sum(delta), count(*) FROM stock_events GROUP BY reason;"
bash scripts/db.sh psql --schema baseline -- -c "SELECT total, available FROM inventory;"
```

Expected (PREDICTED): events with reason `UNSAFE_RESERVE` whose count exceeds 3 when the race was observed; `available` that no longer equals `total` minus the sum of reserved quantities. The CHECK constraints never fired: say why.

### Communication and interview (10 minutes)

Say aloud: Q1 (five reservations for three units), Q12 (isolation levels) and the answer to D2 (a deliberately broken class in the repository) from [13-QUESTIONS.md](13-QUESTIONS.md). Then write: "what I would say to a colleague who proposes `synchronized` as the fix".

### Expected learning

- You can reproduce (probabilistically) and explain a lost update.
- You can say why constraints and isolation settings are not substitutes for an atomic statement.
- You know that a passing concurrency test proves little and why a failing baseline is the instrument that shows the test can detect the flaw.

### Homework (45 to 60 minutes)

1. Read `UnsafeCheckoutTest` (6 tests): which of them are probabilistic, and how does each guard against a false pass?
2. Read `AtomicCheckoutStrategy.reserve` and write the order of events for two threads with the same key and one remaining unit (17 section 8 item 2).
3. Write a version-column variant on paper: the `UPDATE` statement, the retry loop, the failure you would map to HTTP.

### Optional extended exercises (not in the 90 minutes)

- E2.1 (10 to 20 min): `bash scripts/run-scenario.sh S02-03` and read the `baseline_race_observed` line.
- E2.2 (20 min): start the baseline with `--gap-ms 0` and repeat the rush five times; count how often the race is observed (17 section 8 item 25).
- E2.3 (20 min): in `db.sh psql`, open two sessions by hand: `BEGIN; UPDATE inventory SET available = available - 1 WHERE sku='PHONE-001' AND available >= 1;` in one and the same in the other, then commit the first; watch the second wait, then re-evaluate (verify on the Mac, PostgreSQL behaviour). Do not do this against a running app.

Cleanup: `bash scripts/stop.sh` (stops both instances; verify on the Mac that it does).

## Day 3

Theme: idempotency and expiry. Scenarios S02-02 and S02-04 (core parts).

Goal: leave able to explain exactly what a retry does, what is and is not stored, and how a reservation ends as CONFIRMED or EXPIRED but never both.

Prerequisites: Day 2 done; the baseline instance stopped.

### Concepts (20 minutes)

1. [04-CONCEPTS.md](04-CONCEPTS.md): idempotency, unique constraints, guarded updates, clocks (10 min).
2. [adr/ADR-004-idempotency-key-with-unique-constraint.md](adr/ADR-004-idempotency-key-with-unique-constraint.md) and [adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md](adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md) (5 min).
3. Source: `ReservationRepository` (`insert`, `confirm`, `expireOne`), `ExpiryService`, `ConfirmService` (5 min).

Be able to say: the key is stored with the reservation row under a UNIQUE constraint; same key, same shopper replays (200, `replayed:true`); another shopper's key is 422; rejections are not stored; confirm needs `status='RESERVED' AND expires_at > now`, expiry needs `status='RESERVED' AND expires_at <= now`, so they cannot both win.

### Design (20 minutes)

Artefact: two state diagrams and a table.
1. A state diagram of a reservation (RESERVED, CONFIRMED, EXPIRED) with the SQL guard on every arrow.
2. A table of every reserve outcome (201 new, 200 replay, 409 `out_of_stock`, 409 `already_reserved`, 422 `idempotency_key_reused`, 404 `cart_empty`, 503, 504) with "stored?" and "safe to retry?" columns.
3. Draw the confirm-versus-expire race at exactly the deadline and show why `>` and `<=` leave no gap.

### Code (30 minutes)

Restart with a short TTL and without the background worker so that the sweep is deterministic:

```bash
bash scripts/stop.sh
bash scripts/start.sh --ttl-seconds 6 --no-worker --checkout-max-wait-ms 5000
bash scripts/seed.sh --stock 3
for s in S001 S002 S003; do
  curl -s -o /dev/null -X PUT "$BASE/carts/$s/items/PHONE-001" -H 'Content-Type: application/json' --data '{"qty":1}'
done
```

Idempotency by hand (S02-02, sequential part):

```bash
curl -s -i -X POST "$BASE/checkout/S001/reserve" -H 'Idempotency-Key: day3-key-0001' --data-binary ''
curl -s -i -X POST "$BASE/checkout/S001/reserve" -H 'Idempotency-Key: day3-key-0001' --data-binary ''
curl -s -i -X POST "$BASE/checkout/S002/reserve" -H 'Idempotency-Key: day3-key-0001' --data-binary ''
curl -s "$BASE/inventory/PHONE-001"
```

Expected (PREDICTED): the first call is 201 with `"replayed":false`; the second is 200 with `"replayed":true` and the SAME `reservationId`; the third is 422 with `idempotency_key_reused`; the inventory shows `available` 2, `reserved` 1.

Six concurrent duplicates (the same part of S02-02, but through the client; verify the option name):

```bash
bash scripts/seed.sh --stock 3
java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 1 --repeat-same-key 6 --key-mode unique --stock-check
```

Expected (PREDICTED): `reserved=1`, `replayed=5`, `distinct_reservation_ids=1`, and `available` 2. If another tally line is non-zero (`other`, `already_reserved`), the interleaving differed from the prediction: read the line and the saved reservation ids before concluding anything.

Expiry by hand (S02-04, core part). Reserve for S001 and S002 (new keys), confirm S002, wait for the TTL, sweep:

```bash
bash scripts/seed.sh --stock 3
curl -s -o /dev/null -X PUT "$BASE/carts/S001/items/PHONE-001" -H 'Content-Type: application/json' --data '{"qty":1}'
curl -s -o /dev/null -X PUT "$BASE/carts/S002/items/PHONE-001" -H 'Content-Type: application/json' --data '{"qty":1}'
curl -s -X POST "$BASE/checkout/S001/reserve" -H 'Idempotency-Key: day3-s001-0001' --data-binary ''
curl -s -X POST "$BASE/checkout/S002/reserve" -H 'Idempotency-Key: day3-s002-0001' --data-binary ''
admin_expire
sleep 8
admin_expire
admin_expire
bash scripts/db.sh invariants
```

Expected (PREDICTED): the first sweep before the TTL answers `200 {"expired":0}`; after 8 seconds the sweep releases both reservations (`{"expired":2}`) because neither was confirmed in this variant; the next sweep answers 0; `available` is back to 3 and `inv_stock_ok=true`. To see confirm win, confirm one reservation id (from the reserve response) before the sleep and expect `{"expired":1}` after it:

```bash
curl -s -X POST "$BASE/reservations/RESERVATION_ID/confirm" -H 'Content-Type: application/json' --data '{"paymentMethod":"SIMULATED_OK"}'
```

Replace `RESERVATION_ID` with the id printed by the reserve call; a confirm after expiry is 409 `reservation_expired`.

### Failure simulation (10 minutes)

Confirm after the deadline, and a declined payment:

```bash
curl -s -i -X POST "$BASE/reservations/RESERVATION_ID/confirm" -H 'Content-Type: application/json' --data '{"paymentMethod":"SIMULATED_OK"}' | head -n 1
curl -s -i -X POST "$BASE/reservations/RESERVATION_ID/confirm" -H 'Content-Type: application/json' --data '{"paymentMethod":"SIMULATED_DECLINE"}' | head -n 1
```

Expected (PREDICTED): 409 for an expired reservation (`reservation_expired`); 402 `payment_declined` for a decline on a RESERVED reservation (state unchanged). Then answer: if the authorisation had been a real one, what happens to the money when the first call returns 409? (Q30, 17 section 8 item 31.)

### Communication and interview (10 minutes)

Say aloud: Q10 (idempotency semantics and replay of rejections), Q16 (expiry races) and Q30 (the customer paid but the reservation expired). Write the support script for `reservation_expired` in two sentences.

### Expected learning

- You can state exactly what the idempotency key guarantees and what it does not (no request fingerprint, rejections not stored, expired replay).
- You can show that confirm and expiry are mutually exclusive without locks.
- You know where the payment gap is.

### Homework (45 to 60 minutes)

1. Read `ExpiryTest` (10 tests): which tests control time with the mutable clock, and what do they prove at the deadline boundary?
2. Read `PhoneRushApiTest.replayingTheSameKeyReturns200WithReplayedTrueAndTheSameReservation` and `AtomicCheckoutTest.sameKeyFromTwoShoppersAtTheSameTimeLetsOneWinAndGivesTheOther422`.
3. Write the ADR paragraph: "why replaying an expired reservation returns 200 with status EXPIRED (17 section 8 item 24), and what you would do instead".

### Optional extended exercises (not in the 90 minutes)

- E3.1 (5 to 10 min each): `bash scripts/run-scenario.sh S02-02` and `bash scripts/run-scenario.sh S02-04`.
- E3.2 (20 min): the race part: read how `S02-04.sh` fires confirm and sweep together near the boundary and why the result per run is only reported, not asserted.
- E3.3 (20 min): re-run the expiry steps with the background worker on (`bash scripts/start.sh --ttl-seconds 6`) and watch the log for `expiry sweep released` lines.

Cleanup: `bash scripts/stop.sh`.

## Day 4

Theme: the connection pool, hold time and Little's Law. Scenarios S02-06 and S02-08 (core parts).

Goal: leave able to compute a pool's throughput ceiling from the hold time, to diagnose pool saturation from three angles, and to explain what protected the checkout.

Prerequisites: Day 3 done; no application instance running.

### Concepts (20 minutes)

1. [11-PERFORMANCE.md](11-PERFORMANCE.md): Little's Law, open versus closed workload, coordinated omission (10 min).
2. [adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md) and [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 3 and section 4 (5 min).
3. Source: `application.properties` (the Hikari block), `LabController.hold`, `ApiExceptionHandler.handleNoConnection` (5 min).

Be able to say: `L = lambda * W`; a pool of N connections held for W seconds completes at most N / W per second; waiting beyond `connection-timeout` (1000 ms) becomes 503 `db_busy`; the checkout and read lanes are separate permits, so the product page cannot take a checkout permit.

### Design (20 minutes)

Artefact: a worked table.
1. Compute the ceiling for pool sizes 2, 5 and 10 at hold 200 ms: 10, 25 and 50 per second. Then at hold 1,500 ms for pool 2: 1.33 per second. (ILLUSTRATIVE; check with `LittleLaw` below.)
2. For a checkout transaction with an ASSUMED 3 ms hold, compute the pool needed for 300 per second (0.9) and the same with a 800 ms payment call inside the transaction (240 connections): the case for ADR-015.
3. Write down which of "slow query", "lock wait" and "pool too small" each of these three evidence sources would show: `GET /admin/stats` pool `pending`, `bash scripts/db.sh activity`, `bash scripts/db.sh locks`.

### Code (30 minutes)

The arithmetic tool first (pure calculation, no network, ILLUSTRATIVE):

```bash
java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool 2 --hold-ms 200
java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool 5 --hold-ms 200
java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool 10 --hold-ms 200 --concurrency 50
```

Expected (PREDICTED): `ideal_max_tps=10.00`, `25.00`, `50.00`; with `--concurrency 50` the last prints `expected_wait_ms` and `last_completion_ms` from waves of 10 (five waves of 200 ms, `last_completion_ms=1000`).

Saturate a pool of 2 (S02-08, core part). Pool 2, 1,000 ms connection timeout, lanes 4/8/500 ms:

```bash
bash scripts/start.sh --lab --pool 2
bash scripts/seed.sh --stock 3
bash scripts/load.sh --name day4-hold -- --base "$BASE" --path '/lab/hold?ms=1500' --users 8 --duration 12 --warmup 1 --timeout-ms 10000 --expect-statuses 200,503 --label day4-hold &
sleep 4
bash scripts/db.sh activity
admin_stats
curl -s -i "$BASE/products/PHONE-001" | head -n 1
curl -s -o /dev/null -w '%{http_code}\n' -X PUT "$BASE/carts/S001/items/PHONE-001" -H 'Content-Type: application/json' --data '{"qty":1}'
curl -s -i -X POST "$BASE/checkout/S001/reserve" -H 'Idempotency-Key: day4-s001-0001' --data-binary '' | head -n 1
wait
```

Expected (PREDICTED, timing dependent): `db.sh activity` shows one or two application sessions in state `active` running `pg_sleep` (`app_connections` at most 2, `pg_sleep_sessions` 1 or 2); `/admin/stats` shows pool `max` 2 and `pending` above 0 at the sampled moment; the product read answers 503 (`admission_rejected` from the read lane, or `db_busy`); the checkout answers 201 or 503 `db_busy`, but never `admission_rejected` (separate lane). The load output ends with `status_200` at most about 1.33 x 12 = 16 and many `status_503`; the saved file is under `.run/results/`. Fixed sleep offsets can fall outside the load window on a slow machine (17 section 8 item 20): if `activity` shows nothing, run it again while the load is still running.

After the load ends, check recovery: `curl -s "$BASE/products/PHONE-001"` returns 200 and `db.sh activity` shows no `pg_sleep` session.

### Failure simulation (10 minutes)

A lock wait instead of a held connection (diagnosis contrast). With the app stopped, open a transaction by hand and hold the row, then try a reserve:

```bash
bash scripts/db.sh psql
```

In psql: `BEGIN; UPDATE inventory SET available = available WHERE sku = 'PHONE-001';` and leave it open. In another terminal, with the application running, attempt the reserve for a shopper with a cart and watch `bash scripts/db.sh locks` show an ungranted lock; after the statement timeout (5 s transaction timeout) the call answers 503 or 504 (verify on the Mac: `db_busy` for a lock failure, `deadline_exceeded` for a cancelled statement). Then `ROLLBACK;` in psql. Note the difference from the pool case: here `pending` stays low and the database shows `granted = false`. Do this only against this lab database.

### Communication and interview (10 minutes)

Say aloud: Q2 (503 `db_busy` with low CPU), Q13 (sizing from the hold time), Q11 (no connection held during a payment). Write a three-line status update for support using the template in [15-LEADERSHIP.md](15-LEADERSHIP.md) section 9.

### Expected learning

- You can compute `N / W` and use it to predict a ceiling.
- You can separate pool saturation, slow SQL and lock waits by evidence.
- You can explain why the checkout lane kept working while reads were rejected.

### Homework (45 to 60 minutes)

1. Read `PoolExhaustionTest` (3 tests) and `ReadLaneSheddingTest` (3 tests): list the claim each makes and how it avoids sleeping.
2. Compute, with stated ASSUMPTIONS, the pool you would choose for a checkout rate of 300 per second and a 95th percentile hold of 8 ms; write the headroom factor.
3. Draw the three timeouts a request meets (lane wait, Hikari timeout, statement and transaction timeout) and their order.

### Optional extended exercises (not in the 90 minutes)

- E4.1 (10 to 15 min): `bash scripts/run-scenario.sh S02-08` and check that the scripted assertions on `db_busy` and the separate lanes hold (17 section 8 item 10).
- E4.2 (10 to 15 min): `bash scripts/run-scenario.sh S02-06` (three restarts at pool 2, 5 and 10); fill the blank table in [11-PERFORMANCE.md](11-PERFORMANCE.md) with your own numbers and compare each with its ceiling.
- E4.3 (20 min): `bash scripts/db.sh psql -- -c "SELECT calls, mean_exec_time, left(query, 60) FROM pg_stat_statements ORDER BY calls DESC LIMIT 5;"` after a load (the extension is loaded by `compose.yaml`; verify on the Mac).

Cleanup: `bash scripts/stop.sh`.

## Day 5

Theme: platform threads, virtual threads and pinning on Java 21. Scenarios S02-09 (core part) and S02-05 (prediction in the core, full run optional).

Goal: leave able to explain why virtual threads do not add database capacity, to show carrier pinning and its evidence, and to state when each thread model is right.

Prerequisites: Day 4 done; JDK tools `jcmd` and `jfr` on `PATH` for the optional part (check C-20).

### Concepts (20 minutes)

1. [04-CONCEPTS.md](04-CONCEPTS.md) and [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md): platform versus virtual threads, carriers, pinning, thread-locals (10 min).
2. [adr/ADR-009-platform-threads-default-virtual-threads-switch.md](adr/ADR-009-platform-threads-default-virtual-threads-switch.md) (5 min).
3. Source: `LabController.pin` and `nopin`, `application.properties` (`spring.threads.virtual.enabled=false`), the `--vthreads` and `--carriers` flags in `scripts/start.sh` (5 min).

Be able to say: a pool of N connections bounds database throughput at N / W whatever the thread model; virtual threads make waiting cheap, they add waiters not capacity; on Java 21 a virtual thread blocking inside `synchronized` keeps its carrier, so with few carriers unrelated requests stall while the CPU is idle.

### Design (20 minutes)

Artefact: two predictions to compare later.
1. S02-05 prediction: pool 2, 50 users, `/lab/hold?ms=200`: ceiling 10 successful holds per second under both models; write the outcome you expect (counts of 200 and 503, p95) for each phase, and the one difference you expect in `/admin/stats` (`virtualThreads`).
2. S02-09 prediction: two carriers, 20 simultaneous 300 ms requests: `/lab/nopin` about 0.3 to 0.6 s in total, `/lab/pin` about 20 x 0.3 / 2 = 3 s (ILLUSTRATIVE). Write the formula and the assumption (carrier count equals parallelism).
3. List three production situations where virtual threads help and three where they do not.

### Code (30 minutes)

Pinning, reduced to one start (S02-09, core part). Two carriers, unbounded lanes so the lane does not mask the effect (lab only), pinned-thread tracing on:

```bash
bash scripts/start.sh --lab --vthreads --carriers 2 --unbounded --trace-pinned
curl -s "$BASE/lab/nopin?ms=50"
curl -s "$BASE/lab/pin?ms=50"
bash scripts/load.sh --name day5-nopin -- --base "$BASE" --path '/lab/nopin?ms=300' --users 20 --requests 20 --duration 30 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label day5-nopin
bash scripts/load.sh --name day5-pin -- --base "$BASE" --path '/lab/pin?ms=300' --users 20 --requests 20 --duration 30 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label day5-pin
```

Expected (PREDICTED, verify on the Mac, checks C-06, C-11): the two single calls return JSON with `"variant":"reentrantlock"` and `"variant":"synchronized"` and `"virtualThread":true`; the `nopin` load completes its 20 requests in about 0.3 to 0.6 s of wall time (`measured_seconds`), the `pin` load needs about 3 s; the application log (`.run/logs/phonerush.log`) contains lines from `-Djdk.tracePinnedThreads=short` naming `LabController.pin` (the exact text is JDK dependent). The scenario itself only REPORTS the timing (17 section 8 item 21), so judge the difference yourself.

Thread dump including virtual threads while `/lab/pin` runs:

```bash
bash scripts/load.sh --name day5-pin2 -- --base "$BASE" --path '/lab/pin?ms=2000' --users 10 --requests 10 --duration 20 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label day5-pin2 &
sleep 2
bash scripts/thread-dump.sh --json
wait
```

Expected: output keys `thread_dump_file`, `thread_dump_json_file`, `blocked_threads`, `runnable_threads`, `waiting_threads`; the JSON dump (not the plain one) lists virtual threads. Dumps contain thread names and stack traces; treat them as internal.

Read the S02-05 prediction against the code, not the machine: start with `bash scripts/stop.sh`, then read `scripts/start.sh` to find where `--vthreads` becomes `-Dspring.threads.virtual.enabled=true` and write the line.

### Failure simulation (10 minutes)

Make virtual threads the apparent cause of a database timeout and prove they are not. With the app stopped:

```bash
bash scripts/start.sh --lab --pool 2 --vthreads
bash scripts/load.sh --name day5-vt -- --base "$BASE" --path '/lab/hold?ms=200' --users 30 --duration 8 --warmup 1 --timeout-ms 10000 --expect-statuses 200,503 --label day5-vt
admin_stats
```

Expected (PREDICTED): at most about 10 x 8 = 80 successful holds in the window (the ceiling, ILLUSTRATIVE), most others 503 quickly (`admission_rejected` from the read lane or `db_busy`); `/admin/stats` shows `"virtualThreads":true` and pool `max` 2. Compare with the platform-thread run in the optional exercise.

### Communication and interview (10 minutes)

Say aloud: Q3 (virtual threads did not help), Q6 (idle CPU, rising latency after the switch) and the "virtual threads everywhere" proposal in [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) section 3.6. Then write the one sentence you would put in a design review: "virtual threads scale the number of waiting requests, not the database".

### Expected learning

- You can state Little's Law for a pool and use it to deflate a "just use virtual threads" proposal.
- You can produce evidence of pinning (timing, trace line, thread dump, JFR) and name the fix.
- You know what the scenarios report versus assert.

### Homework (45 to 60 minutes)

1. Read `LabEndpointsTest` (5 tests) and `SecureDefaultsTest.labEndpointsDoNotExistWhenLabModeIsOff`.
2. Find one other place in the code or its libraries that might block under a monitor (look for `synchronized` and `wait`), and describe how you would check the JDBC driver (verify the pinned driver version, check C-01).
3. Write half a page: "when I would turn virtual threads on in production".

### Optional extended exercises (not in the 90 minutes)

- E5.1 (15 to 20 min): `bash scripts/run-scenario.sh S02-09`; then `bash scripts/jfr.sh pinned .run/s0209.jfr` and read the stacks of `jdk.VirtualThreadPinned` (the scenario starts the recording; verify on the Mac, checks C-06, C-20). JFR files can contain the environment: treat as sensitive.
- E5.2 (10 to 15 min): `bash scripts/run-scenario.sh S02-05` (two restarts at pool 2, platform then virtual threads); fill the blank result table in [11-PERFORMANCE.md](11-PERFORMANCE.md).
- E5.3 (15 min): rerun the pinning load with `--carriers 8` and note how the gap shrinks.

Cleanup: `bash scripts/stop.sh`.

## Day 6

Theme: admission lanes, deadlines, cancellation, context propagation, and defending the design. Scenarios S02-10 (core part) and S02-07 (core part, small).

Goal: leave able to show load shedding with protected checkout, real cancellation versus a client disconnect, the loss of a thread-local, and to defend the key decisions in a review.

Prerequisites: Day 5 done; no application instance running.

### Concepts (20 minutes)

1. [04-CONCEPTS.md](04-CONCEPTS.md): bulkhead, load shedding, deadlines, cancellation, thread-locals (10 min).
2. [adr/ADR-010-bounded-admission-lanes.md](adr/ADR-010-bounded-admission-lanes.md) and [adr/ADR-011-deadlines-and-cancellation.md](adr/ADR-011-deadlines-and-cancellation.md) (5 min).
3. Source: `AdmissionGate.execute`, `RequestContext.wrapSupplier`, `RequestContextFilter`, `LabController.runSlow` (5 min).

Be able to say: the gate bounds in-flight work with a semaphore, a bounded queue and a bounded wait capped by the deadline; excess gets 503 with `Retry-After: 1`; the deadline header is cooperative; `SET LOCAL statement_timeout` makes PostgreSQL cancel for real (57014, 504); a client disconnect cancels nothing; a thread-local does not follow work to another thread.

### Design (20 minutes)

Artefact: a one-page defence brief.
1. Choose three ADRs (suggestion: ADR-003, ADR-008, ADR-010). For each write the stakeholder question, the 30-second answer, the competing proposal, the quantified trade-off with its label, and the reversal condition. Use [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) as the model, not as a script.
2. Draw the timeouts in order for one reserve call: client budget, lane wait (500 ms), Hikari wait (1,000 ms), statement or transaction timeout (5 s), and mark which cancel work and which only stop waiting.
3. List what you would tell Priya (product) about the 503 answers (section 2 of [15-LEADERSHIP.md](15-LEADERSHIP.md)).

### Code (30 minutes)

Context, deadline and cancellation (S02-10, core part):

```bash
bash scripts/start.sh --lab
curl -s "$BASE/lab/context" -H 'X-Request-Id: day6-trace-0001'
curl -s -i "$BASE/lab/slow?ms=3000&deadlineMs=300" | head -n 1
bash scripts/db.sh activity
curl -s -i "$BASE/products/PHONE-001" -H 'X-Deadline-Ms: 0' | head -n 1
curl -s -i "$BASE/products/PHONE-001" -H 'X-Deadline-Ms: 5000' | head -n 1
```

Expected (PREDICTED): `/lab/context` shows `requestThread` equal to `day6-trace-0001`, `naivePlatform` and `naiveVirtual` equal to `none`, and `wrappedPlatform` and `wrappedVirtual` equal to `day6-trace-0001`; the slow call returns 504 `deadline_exceeded` after about 0.3 s, not 3 s; `db.sh activity` shows no `pg_sleep` session afterwards; an out-of-range deadline header is 400 `invalid_request` (the allowed range is 1 to 30000); a valid one is 200.

The disconnect that cancels nothing (S02-10, second part; verify on the Mac):

```bash
curl -s --max-time 1 "$BASE/lab/slow?ms=4000" > /dev/null; echo "client gave up with status $?"
bash scripts/db.sh activity
sleep 4
bash scripts/db.sh activity
```

Expected (PREDICTED): curl exits with 28 (timeout); the first `activity` shows a `pg_sleep` session still active; the second, after the statement finished by itself, shows none. The server did not stop the work when the client left.

Load shedding with protected checkout (S02-07, small). With the lanes at their defaults (4 permits, queue 8, wait 500 ms) and a pool of 10:

```bash
bash scripts/seed.sh --stock 3
curl -s -o /dev/null -X PUT "$BASE/carts/S001/items/PHONE-001" -H 'Content-Type: application/json' --data '{"qty":1}'
bash scripts/load.sh --name day6-shed -- --base "$BASE" --path '/lab/hold?ms=500' --users 30 --duration 8 --warmup 1 --timeout-ms 10000 --expect-statuses 200,503 --label day6-shed &
sleep 3
curl -s -i -X POST "$BASE/checkout/S001/reserve" -H 'Idempotency-Key: day6-s001-0001' --data-binary '' | head -n 1
admin_stats
wait
```

Expected (PREDICTED): the load gets many fast 503 `admission_rejected` (the read lane has 4 permits and 8 queue slots); the checkout answers 201 because its lane is separate; `/admin/stats` shows the read lane with `rejectedQueueFull` and/or `rejectedWaitTimeout` above 0 and the checkout lane with `rejectedQueueFull` and `rejectedWaitTimeout` at 0.

### Failure simulation (10 minutes)

Stage a defence hostile review in two minutes: ask a partner (or yourself, aloud) "you are rejecting paying customers on purpose" (D4) and "why Postgres only" (D1), answer, then list the evidence you would want and do not have (nothing here has been run). Technical variant: stop the database with `docker stop phonerush-w02-db` (this project's container only), call `curl -s -i "$BASE/products/PHONE-001" | head -n 1`, and expect 503 `db_busy` within about the connection timeout; restart with `bash scripts/db-up.sh` and expect recovery without restarting the application (verify on the Mac; Hikari replaces broken connections).

### Communication and interview (10 minutes)

Say aloud: Q4 (cancellation), Q5 (context propagation), Q15 (bounded admission, 503 versus 429). Then deliver the three-ADR brief from the Design block in five minutes, ending each with its reversal condition.

### Expected learning

- You can show and explain load shedding with a protected path.
- You can distinguish a cooperative deadline, a client timeout and a server-side statement timeout.
- You can defend three decisions with quantified, labelled trade-offs and honest gaps.

### Homework (45 to 60 minutes)

1. Read `DeadlineCancellationTest` (5), `AdmissionGateTest` (10) and `RequestContextTest` (8).
2. Write the missing test from 17 section 8 item 30 that you think matters most (a description, not code): inputs, expected, why it fails today.
3. Prepare the 90-second answers to D1 to D5 in [13-QUESTIONS.md](13-QUESTIONS.md).

### Optional extended exercises (not in the 90 minutes)

- E6.1 (10 to 15 min): `bash scripts/run-scenario.sh S02-10`.
- E6.2 (10 to 15 min): `bash scripts/run-scenario.sh S02-07` (bounded then unbounded at 100 users); fill the blank table in [11-PERFORMANCE.md](11-PERFORMANCE.md) and compare rejection rate, p95 and checkout behaviour.
- E6.3 (30 min): write a one-page ADR proposal for "push the remaining deadline into `SET LOCAL statement_timeout` for every transaction" with options, cost and reversal trigger.

Cleanup: `bash scripts/stop.sh`.

## Revision day (optional)

Budget: a half day. Nothing here is needed to complete the six sessions.

1. Full test run (about 30 minutes plus the first Maven build, ESTIMATE): `bash scripts/test.sh`. Predicted 118 tests in 14 classes: SchemaConstraintsTest 11, AtomicCheckoutTest 14, UnsafeCheckoutTest 6, ExpiryTest 10, PhoneRushApiTest 23, AdminApiTest 8, AdminDisabledApiTest 3, PoolExhaustionTest 3, ReadLaneSheddingTest 3, DeadlineCancellationTest 5, SecureDefaultsTest 9, LabEndpointsTest 5, AdmissionGateTest 10, RequestContextTest 8. Compare with what Surefire reports (check C-14); record every difference in [17-VERIFICATION.md](17-VERIFICATION.md). A failure means a defect of the generated code or a wrong assumption: add it to your notebook with the failing test name and the evidence.
2. All scenarios (long, ESTIMATE one to two hours): `bash scripts/run-scenario.sh all`. It prints a PASS/FAIL table; a PASS means the scripted assertions held on that run on that machine, not a performance claim. Read the saved files under `.run/results/`.
3. Blank result tables: fill the tables in [11-PERFORMANCE.md](11-PERFORMANCE.md) from your own runs only.
4. Mock interview (45 minutes): a partner picks six questions from [13-QUESTIONS.md](13-QUESTIONS.md) (two debugging, two design, one coding, one scenario) and two of D1 to D5; answer each in two minutes without notes; score with the rubric below.
5. Defence of the three ADRs from Day 6 in front of a colleague; collect the questions you could not answer and map each to a document or an experiment.
6. Update the risk register in [15-LEADERSHIP.md](15-LEADERSHIP.md) section 6 with what you actually saw.
7. Clean start (DESTRUCTIVE, opt-in, only when you want a fresh database and fresh secrets):

```bash
bash scripts/stop.sh
bash scripts/reset.sh --yes
```

`reset.sh` stops both instances and the database container, removes this project's Compose containers, network and the data volume `phonerush-w02-pgdata`, and deletes `.run/` (logs, JFR files, dumps, results, token and passwords). It does not touch any other project. Run it only when the last command succeeded in the earlier steps; it refuses to delete `.run/` if the Compose teardown failed (17 section 8 item 13).

## Mastery rubric

Score each row from 0 to 3. 0 = not yet (cannot do it), 1 = recognises it (can follow an explanation), 2 = can do it with the notes, 3 = can do it from memory and teach it. Evidence is something you produced, not something you read. A score of 3 on a row that depends on running the lab requires that you actually ran it; while nothing has been run, the honest score for those rows is at most 1.

| # | Skill | 0 | 1 | 2 | 3 | Evidence to keep |
|---|---|---|---|---|---|---|
| 1 | State the stock invariant and the constraint behind each rule | cannot | recites INV-STOCK | draws schema and rules | explains what each CHECK and index does and does not stop | Day 1 page |
| 2 | Explain and reproduce a lost update | cannot | knows the term | reproduces on the baseline with help | reproduces, explains interleaving, says why constraints and isolation do not replace the atomic statement | Day 2 notebook, `db.sh invariants` output |
| 3 | Compare atomic UPDATE, `FOR UPDATE` and optimistic versions with numbers | cannot | names them | table with statements and hold time | quantifies contention (attempts, lock hold) and states when each wins | Day 2 table |
| 4 | Idempotency semantics | cannot | knows "retry safe" | states replay, 422 and storage rules | also states the gaps (no fingerprint, rejections not stored, expired replay) and the concurrent orderings | Day 3 outcome table, Q10 answer |
| 5 | Expiry and confirm exclusivity | cannot | knows TTL | draws the state machine and guards | explains the deadline boundary, two sweepers and the payment gap | Day 3 diagrams, Q16 and Q30 answers |
| 6 | Pool sizing with Little's Law | cannot | quotes `L = lambda W` | computes N / W | sizes a pool from hold time with headroom, labels every assumption, explains why a bigger pool can hurt | Day 4 table, Q13 and Q14 answers |
| 7 | Diagnose saturation from three angles | cannot | one tool | uses stats and activity | separates pool, slow SQL and lock waits and states the next step for each | Day 4 diagnosis notes |
| 8 | Virtual threads and pinning | cannot | knows the slogan | explains pinning | explains why they do not add database capacity, shows evidence of pinning, names the fix and the Java version caveat | Day 5 predictions and notes, Q3 and Q6 answers |
| 9 | Admission control | cannot | knows rate limiting | explains lanes and 503 | explains bulkheads, 503 versus 429, herd effects and the cost of shedding | Day 6 notes, Q15 and D4 answers |
| 10 | Deadlines, cancellation, context | cannot | knows timeouts exist | separates client timeout, JDBC and server-side timeouts | shows real cancellation versus disconnect and explains thread-local propagation with the fix | Day 6 outputs, Q4 and Q5 answers |
| 11 | Test design for concurrency | cannot | knows barriers | reads the tests | designs a deterministic race test without sleeps and states what it cannot prove | Day 1 and Day 6 homework |
| 12 | Defend a decision | cannot | repeats the ADR | gives context and decision | gives options, quantified trade-off, honest gaps and a measurable reversal condition in 90 seconds | Day 6 brief, D1 to D5 |
| 13 | Honest reporting | cannot | knows labels | labels predictions | never states a result that was not measured, reports gaps with their 17 section 8 numbers, and says what was not run | every day's three lines |

Scoring guidance (ILLUSTRATIVE): 0 to 13 not yet ready to discuss Week 02 in an interview; 14 to 26 can follow an explanation and answer common questions with notes; 27 to 34 can answer most questions from memory; 35 to 39 can teach the week and defend its decisions. These thresholds are a self-assessment aid, not a certification. Mastery is a separate status from generation: record yours in [../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md) only after you have done the work.
