# 16 - Daily Lessons (Week 07, OrderTown Modular Shop)

Status: GENERATED / NOT EXECUTED. Every command below was written but never run. Every output is a PREDICTION from reading the code, labelled PREDICTED, ESTIMATE or UNVERIFIED; where a command depends on macOS,
curl, Maven resolution, ArchUnit 1.4.1, the `build-helper-maven-plugin` or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour it is marked "verify on the Mac". Measurement tables are blank. Learning mastery is a
separate status from generation (see [../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md)); nothing here is complete until you have done the work. The 40 known items (all OPEN) are in
[17-VERIFICATION.md](17-VERIFICATION.md) section 8; they are cited as "17 section 8 item N". No day claims that the modular design is better, faster or simpler: each states a criterion and a PREDICTED direction, and the lab
shows no throughput or latency difference between the modular app and the baseline. The remote fulfilment mode adds a network call; its timing tables are BLANK.

Seven sessions of about 90 minutes plus one optional revision day. Every day has the same six blocks (the minutes are an ESTIMATE; they map to 20 minutes of concepts, 20 of design, 30 of code, 10 of failure simulation and 10 of
communication):

| Block | Minutes (ESTIMATE) | Purpose |
|---|---|---|
| Goal | 2 | One sentence: what you can do at the end that you could not at the start |
| Read | 18 | Concepts: sections of [04-CONCEPTS.md](04-CONCEPTS.md), ADRs, the real classes; then say the idea aloud with the kid-friendly picture |
| Think | 20 | Design: questions to answer on paper before reading the explanation |
| Do | 40 | Code: real scripts and commands of this repository (30 minutes), then a labelled failure simulation (10 minutes), each marked "verify on the Mac" |
| Expected (PREDICTED) | 0 (read it while you do) | What you should see and when the prediction would be wrong |
| Self-check | 10 | Communication: teach-back and questions to answer without notes; if you cannot, repeat the Read block |

The blocks appear in the order Goal, Read, Do, Think, Expected, Self-check on the page so that the commands sit next to their predictions; do the Think block BEFORE you run the commands of Do when it says "predict first".

## How to use this file

1. Working directory is `week-07` for every command unless stated. The parent folder name (`senior -architect`) contains a space: quote any path you type that includes it.
2. Setup is not counted in the session. Before Day 1 follow [02-SETUP.md](02-SETUP.md): Java 21 on the `PATH` (never export `JAVA_HOME` for this project; the scripts never read it), Maven 3.9.x, curl, and a first successful `bash scripts/build.sh all`.
   The first Maven build downloads Spring Boot and ArchUnit and can take longer than a session block (verify on the Mac). Check C-01 (Spring Boot 4.0.0 and its starters resolve), C-02 (ArchUnit 1.4.1) and C-03 (the shared contract
   sources compile into each app) before you trust any prediction below; known defect 9 (17 section 8 item 9) says Boot 4.0.0 could not be resolved on the generation machine.
3. There is no database, no Docker and no Compose this week. There is no secret anywhere: no password, no token, no key. Never add one to a command line, a file or a note.
4. The scripts target macOS (`ps -p`, `lsof`, `/dev/tcp`) and are not expected to work under Windows Git Bash (17 section 8 item 15). Run the lessons on the Mac.
5. Start every session with the apps of the day plus `--lab` (lab mode is needed for resets and failure injection); end every day with `bash scripts/stop.sh all`. The three apps may run at the same time (ports 20701, 20702, 20703); the lessons
   run one or two at a time to keep the output readable.
6. Keep a notebook. At the end of each session write three lines: what I predicted, what happened (or "not run"), what I would check next. Replace every number printed here by your own observation, or write "not run". Never write a result you did not see.
7. Core work fits the session. The full scripted scenarios (`bash scripts/run-scenario.sh S07-NN`) start and stop the apps themselves and are listed as optional extended exercises; their durations are ESTIMATES from the scenario headers.
   `run-scenario.sh all` never builds or starts anything itself and counts a missing precondition as FAIL (17 section 8 item 15), so run scenarios one at a time.
8. Never edit the shared sources to "make a lesson pass". The experiments that modify a file (Days 2, 4 and 7) are throwaway edits that you revert by hand and never commit.

Helpers used on several days (copy into your terminal, not into a file; verify on the Mac that they behave as written; the names start with `ot_` so they do not shadow shell commands):

```bash
# working directory: week-07
ot_port() { case "$1" in modular) echo 20701;; baseline) echo 20702;; fulfilment) echo 20703;; esac; }
ot_url()  { echo "http://127.0.0.1:$(ot_port "$1")"; }
# ot_order APP CUSTOMER LINES_JSON -> status line and body
ot_order() { curl -sS -i -H 'Content-Type: application/json' --data-raw "{\"customerId\":\"$2\",\"lines\":$3}" "$(ot_url "$1")/api/v1/orders" | sed -n '1p;$p'; echo; }
ot_std()    { ot_order "$1" C-100 '[{"productId":"P1","quantity":2}]'; }     # the standard order of the story
ot_get()    { curl -sS "$(ot_url "$1")$2"; echo; }                            # ot_get modular /api/v1/stock/P1
ot_lab()    { curl -sS -X POST -H 'X-OrderTown-Lab: 1' "$(ot_url "$1")$2"; echo; }   # ot_lab modular /lab/reset
ot_fail()   { ot_lab "$1" "/lab/fail?listener=$2"; }                          # billing | fulfilment | inventory | ordering | none
ot_mode()   { ot_lab fulfilment "/lab/mode?name=$1"; }                        # NORMAL | FAIL | SLOW | EVOLVED (service only)
ot_cancel() { curl -sS -X POST "$(ot_url "$1")/api/v1/orders/$2/cancel"; echo; }
ot_stock()  { ot_get "$1" /api/v1/stock/P1; }
ot_cons()   { ot_get "$1" /lab/consistency; }
```

Fixture and fixed facts: `P1` "Notebook" 25000 stock 5, `P2` "Desk Lamp" 120000 stock 1, customer `C-100`; the standard order is 2 x `P1`: order total 50000, tax 9000, invoice `INV-000001` total 59000, shipment `SHP-000001` tracking `TRK-000001`, final state
`SHIPPED`, stock on hand 3, reserved 0, available 3; on a fresh reset the events are `EVT-000001` `OrderConfirmed`, `EVT-000002` `InvoiceIssued`, `EVT-000003` `OrderShipped`, each with 4 delivery records. Lab POSTs need `X-OrderTown-Lab: 1` and a
`Host` of `127.0.0.1:<port>` or `localhost:<port>`; the helpers handle both. Everything is fictional.

Reading references that exist outside this repository (look them up; they are standard): Neal Ford, Rebecca Parsons and Patrick Kua, "Building Evolutionary Architectures" (fitness functions); Simon Brown on modular monoliths; Eric Evans on bounded contexts and the shared
kernel (Domain-Driven Design); Martin Fowler on the strangler fig application and on the tolerant reader; Sam Newman, "Monolith to Microservices"; Gregor Hohpe and Bobby Woolf, "Enterprise Integration Patterns" (idempotent receiver, guaranteed delivery); the ArchUnit
user guide (slices and `noClasses()` rules); the `java.net.http` documentation on `HttpClient` timeouts.

## Scenario integration map

The twelve labs S07-01 to S07-12 are spread over the seven days. Each day has a core part that fits the session (short commands) and an optional full scenario. Durations are ESTIMATES from the scenario headers for a first run on the Mac including JVM starts.
A scenario passing means its scripted assertions held on that run on that machine; it is not a performance claim.

| Scenario | Topic | Day | Core part (inside the session) | Optional full scenario | Assertions | Estimated full run |
|---|---|---|---|---|---|---|
| S07-01 | Standard order on modular and baseline | 1 | both apps by hand, field by field | `bash scripts/run-scenario.sh S07-01` | 50 | 1 to 2 minutes |
| S07-02 | Validation and error parity, lab guard | 1 (a few requests), 7 (guard) | five bad requests by hand on both apps | `bash scripts/run-scenario.sh S07-02` | 294 | 1 to 3 minutes |
| S07-05 | Module rules and probes | 2 (rules), 7 (probes) | `ModuleBoundaryTest` on Day 2, the probe class on Day 7 | `bash scripts/run-scenario.sh S07-05` | 10 | 2 to 6 minutes |
| S07-06 | Duplicate events, idempotent consumers | 3 | redeliver by hand and read the counters | `bash scripts/run-scenario.sh S07-06` | 31 | 1 minute |
| S07-03 | Inventory invariant, race for the last unit | 4 | rejections by hand, ten parallel orders | `bash scripts/run-scenario.sh S07-03` | 54 | 1 to 3 minutes |
| S07-04 | Order lifecycle, cancel releases stock | 4 | cancel cases by hand | `bash scripts/run-scenario.sh S07-04` | 52 | 1 to 2 minutes |
| S07-07 | Listener failure heals by redelivery; baseline stuck | 5 | arm, order, heal on modular; the baseline contrast | `bash scripts/run-scenario.sh S07-07` | 50 | 1 to 2 minutes |
| S07-08 | Cancelled order and late events (known defect 18) | 5 | Part A and Part B by hand | `bash scripts/run-scenario.sh S07-08` | 35 | 1 minute |
| S07-09 | Remote mode equals in-process mode | 6 | modular remote with the service, field by field | `bash scripts/run-scenario.sh S07-09` | 30 | 1 to 2 minutes |
| S07-10 | Failing or slow service, bounded time, recovery | 6 | FAIL and SLOW by hand | `bash scripts/run-scenario.sh S07-10` | 37 | 1 to 2 minutes |
| S07-11 | Contract evolution, tolerant reader | 6 | EVOLVED by hand | `bash scripts/run-scenario.sh S07-11` | 17 | 1 to 2 minutes |
| S07-12 | Coupling tool, startup refusals, lab off, lab guard | 1 (compare), 7 | `compare.sh`, one refused start | `bash scripts/run-scenario.sh S07-12` | 53 | 2 to 5 minutes |

Assertion counts follow the scenario headers; recount from the files (the total is 713). A scenario that finds its precondition missing exits 2 and asserts nothing. Question numbers and topics refer to [13-QUESTIONS.md](13-QUESTIONS.md); decision numbers to
[adr/README.md](adr/README.md) and [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md). The long explanations live in [04-CONCEPTS.md](04-CONCEPTS.md) and the cheat sheets in [05-NOTES.md](05-NOTES.md).

## Day 1

### Goal

Meet the contract and the tangle: run the standard order against the modular app and the baseline and see the SAME answers, then make the baseline fail and see what a synchronous chain leaves behind, and read the first coupling numbers. Theme: three ways to
cut a shop, the shared contract, the baseline. Scenarios S07-01, S07-02 (a few requests) and the compare part of S07-12.

### Read

1. Picture: a department store sorted by job (halls of cashiers, stackers, drivers) against a mall of five shops with back rooms. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "The three styles on one page" and "Three ways to cut a shop: layered, modular, microservices".
2. Read [adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md](adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md) (why a flawed baseline and a measuring tool) and
   [adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md) (why no database).
3. Open [../apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java](../apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java) and read the class comment (three BASELINE FLAWs), then `place`. Mark: the five
   repository fields, the `try` around `issueInvoice` and `ship`, the single catch that becomes `order_failed`. Then open [../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java](../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java)
   and read `place`: which other modules does it call, and what does it do after the order is stored?
4. Say aloud: why must both apps answer the same HTTP contract, and what would a comparison without a shared contract suite prove?

### Do

Build and start (verify on the Mac, checks C-04 and C-01 to C-03):

```bash
# working directory: week-07
bash scripts/build.sh all
bash scripts/start.sh --app modular --lab
bash scripts/start.sh --app baseline --lab
bash scripts/health.sh all
```

Define the helpers from "How to use this file". Then the standard order on both apps, field by field:

```bash
ot_get modular /lab/info
ot_get baseline /lab/info
ot_stock modular
ot_std modular
ot_std baseline
ot_get modular  /api/v1/invoices/ORD-000001
ot_get baseline /api/v1/invoices/ORD-000001
ot_get modular  /api/v1/shipments/ORD-000001
ot_get baseline /api/v1/shipments/ORD-000001
ot_stock modular
ot_stock baseline
ot_cons modular
ot_cons baseline
```

A few bad requests (the full table is S07-02): a wrong media type, a quantity of 0, the same product twice, an unknown product:

```bash
curl -sS -i -H 'Content-Type: text/plain' --data-raw 'x' "$(ot_url modular)/api/v1/orders" | sed -n '1p;$p'
ot_order modular C-100 '[{"productId":"P1","quantity":0}]'
ot_order baseline C-100 '[{"productId":"P1","quantity":1},{"productId":"P1","quantity":1}]'
ot_order baseline C-100 '[{"productId":"P9","quantity":1}]'
```

Failure simulation (10 minutes): break the baseline with the lab. Predict FIRST what the client and the stock will show, then run:

```bash
ot_lab baseline /lab/reset
ot_fail baseline billing
ot_std baseline
ot_get baseline /api/v1/orders
ot_stock baseline
ot_cancel baseline ORD-000001
ot_stock baseline
ot_fail baseline none
```

Read the first coupling numbers (the table is BLANK until you run it; check C-15):

```bash
bash scripts/compare.sh --format table
```

Optional extended (about 2 to 5 minutes): `bash scripts/run-scenario.sh S07-01` (50 assertions) and `bash scripts/run-scenario.sh S07-02` (294 assertions); each starts and stops both apps itself, so stop yours first with `bash scripts/stop.sh all`.

| Measured in your run (BLANK) | modular | baseline |
|---|---|---|
| `classes` | | |
| `area_edges` | | |
| `bidirectional_area_pairs` | | |
| `area_cycles` | | |
| `fan_out_max` | | |
| `cross_area_internal_refs` | | |

### Think

1. In `baseline` `OrderService.place`, what is already stored and reserved at the moment `issueInvoice` throws, and why does the client get a 500? (Hint: `Errors.orderFailed`, no compensation.)
2. What would the modular `place` do if billing threw? Who catches it, and what does the client see? (Hint: the bus isolates the delivery; do not look at the answer before you predict.)
3. Which of the five repositories does the baseline order service use that an order service should not? Name the area of each.
4. Why can both apps pass the same `OrderTownContract` and still be very different inside? What can the suite NOT see?
5. Predict the status and `error` code of the four bad requests before you run them.

### Expected (PREDICTED)

- `/lab/info`: `{"application":"modular","fulfilmentMode":"in-process","failingListener":"none","labEnabled":true}` and the same for `baseline` with `"application":"baseline"` (the baseline's `fulfilmentMode` is always `in-process`).
- The standard order answers `HTTP/1.1 201` and a body starting `{"orderId":"ORD-000001","customerId":"C-100","status":"SHIPPED","lines":[{"productId":"P1","quantity":2,"unitPriceMinor":25000,"lineTotalMinor":50000}],"totalMinor":50000,"currency":"INR","createdAt":` on both
  apps; the invoice is `INV-000001` with `subtotalMinor` 50000, `taxMinor` 9000, `totalMinor` 59000; the shipment is `SHP-000001` with `trackingCode` `TRK-000001`; stock P1 is on hand 3, reserved 0, available 3; consistency says `"consistent":true`.
- The four bad requests answer 415 `unsupported_media_type`, 422 `invalid_quantity`, 422 `invalid_lines` and 404 `product_not_found`, the same on both apps.
- Baseline failure: `{"failingListener":"billing"}`; the order answers 500 with `"error":"order_failed"`; `GET /api/v1/orders` shows one `CONFIRMED` order; stock P1 on hand 5, reserved 2, available 3; the cancel answers 200 `CANCELLED` and stock returns to reserved 0, available 5.
- `compare.sh` prints one row per app. PREDICTED directions (hand estimates, UNVERIFIED): modular `area_cycles` 0, `bidirectional_area_pairs` 0, `cross_area_internal_refs` 0, `area_edges` 2; baseline `area_cycles` 1, `bidirectional_area_pairs` about 3, `cross_area_internal_refs` about 13, `area_edges` about 8.
- Wrong if: the two apps differ in any status or error code (a contract defect: check C-05), the baseline answers 201 after the billing failure (the failure was not armed or was fixed in code), or the tool fails with exit 2 (a usage error in the arguments).

### Self-check

1. What are the three BASELINE FLAWs of `OrderService`? (Reach-through repositories, one synchronous chain without compensation, cycles.)
2. Which two facts about the modular app can only be seen by running the tool or the architecture tests, not by the contract suite?
3. What is the `status` of a freshly placed order on each app, and when could it differ? (`SHIPPED`; on the modular app `CONFIRMED` or `INVOICED` if a listener failed; the baseline answers 500 instead.)
4. State, in one sentence each, what layered, modular and microservices put at the boundary between parts (a package convention, a public/internal rule checked by tests, a network).
5. Why is the comparison of speed deliberately absent from the lab? (Same contract and locks; any number would need a measurement that is BLANK.)

---

## Day 2

### Goal

Draw the module map from the code, prove with imports and a test run that the boundaries hold, then break one on purpose and see which rules complain. Theme: module boundaries, public API versus `internal`, the shared kernel, the rules MR1, MR3, MR5. Scenario S07-05 (the rules part).

### Read

1. Picture: the shop front and the staff-only back room; the poster every shop agrees on. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "Module boundaries: the shop front and the staff-only back room", "The shared kernel: the menu every shop agrees on",
   "Public API versus `internal`: three rules, three reasons" and "The allowed edges, and why only two calls exist".
2. Read [adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [adr/ADR-003-module-public-api-and-internal-package-convention.md](adr/ADR-003-module-public-api-and-internal-package-convention.md) and
   [adr/ADR-004-shared-kernel-and-the-published-language-of-events.md](adr/ADR-004-shared-kernel-and-the-published-language-of-events.md).
3. Open [../apps/modular/src/test/java/com/senior/ordertown/architecture/ArchitectureRules.java](../apps/modular/src/test/java/com/senior/ordertown/architecture/ArchitectureRules.java) and read the class comment, `internalIsPrivate`, `onlyDeclaredDependencies` and
   `mr3OrderingDependsOnCatalogInventoryAndSharedOnly`. Then open [../apps/modular/src/main/java/com/senior/ordertown/ordering/OrderingApi.java](../apps/modular/src/main/java/com/senior/ordertown/ordering/OrderingApi.java).
4. Say aloud: why does MR1 not stop `catalog` from calling the public API of `ordering`, and which rule does?

### Do

List the project imports of three classes and compare with the module map (verify on the Mac):

```bash
# working directory: week-07
find apps/modular/src/main/java/com/senior/ordertown -maxdepth 1 -type d | sort
grep -h "^import com.senior.ordertown" apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java | sort
grep -h "^import com.senior.ordertown" apps/modular/src/main/java/com/senior/ordertown/billing/internal/BillingSubscriber.java | sort
grep -rl "import com.senior.ordertown.ordering.internal" apps/modular/src/main/java
grep -rl "org.springframework" apps/modular/src/main/java/com/senior/ordertown/shared
```

Run the rules (offline after the first resolution; check C-08, C-02):

```bash
bash scripts/test.sh modular --tests ModuleBoundaryTest
```

Failure simulation (10 minutes): break a boundary on purpose, a THROWAWAY edit that you revert by hand and never commit.

```bash
# working directory: week-07
# edit 1: in apps/modular/src/main/java/com/senior/ordertown/billing/internal/InvoiceService.java
#   add the line:   import com.senior.ordertown.ordering.internal.Order;      (unused import only)
bash scripts/test.sh modular --tests ModuleBoundaryTest
# edit 2: directly below the field declarations of the same class add:   private Order lastOrder;
bash scripts/test.sh modular --tests ModuleBoundaryTest
# revert BOTH edits by hand, then confirm the file is back to normal
bash scripts/test.sh modular --tests ModuleBoundaryTest
```

### Think

1. Which modules does `OrderService` (ordering) import, and why exactly those? What would it need to ask billing, and which mechanism does it use instead?
2. Why is `OrderStatus` a public enum inside `internal`, and how does the API tell callers the state? (Hint: the `status` String of `OrderView`.)
3. Why does the shared kernel have to be framework-free outside `shared.web`, and what does the exemption cost (17 section 8 item 25)?
4. Why are the package patterns of `ArchitectureRules` fully qualified? What would a loose `..web..` match?
5. You must add a sixth module `notification` that reacts to `OrderShipped`. List every file that changes and every rule that must be extended ([04-CONCEPTS.md](04-CONCEPTS.md) I1).

### Expected (PREDICTED)

- The `find` prints the root folder `.../ordertown` first, then `billing`, `catalog`, `fulfilment`, `inventory`, `ordering`, `platform`, `shared`. The project imports of `OrderService`: `catalog.CatalogApi`, `catalog.ProductView`, `inventory.InventoryApi`, `ordering.OrderLineView`, `ordering.OrderView`, `ordering.OrderingApi`,
  `ordering.PlaceOrderCommand`, `shared.EventPublisher`, `shared.OrderCancelled`, `shared.OrderConfirmed`, `shared.StockLine`. Those of `BillingSubscriber`: only `shared.*` (`EventEnvelope`, `EventPublisher`, `EventSubscriber`, `InvoiceIssued`, `OrderCancelled`, `OrderConfirmed`).
- The `grep -rl` for `ordering.internal` imports lists only files whose path starts with `ordering/` (by reading the code, PREDICTED: just `ordering/internal/web/OrderController.java`, the web part of the same module). The Spring `grep` in `shared` lists only a file under
  `shared/web` (PREDICTED: `ApiJson.java`); nothing outside `shared/web` may appear (rule MR4).
- The first test run prints `app=modular tests_run=27 failures=0 errors=0 skipped=0` (21 rules and 6 guards).
- After edit 1 the run stays green (an unused import is not in the class file). After edit 2 exactly two tests fail: `mr1OrderingInternalIsPrivate` and `mr3BillingDependsOnSharedOnly`; `mr2TopLevelSlicesAreFreeOfCycles` stays green (ordering does not depend on billing, so no cycle). After the revert the run is green again.
- Wrong if: more than two fail (another edit slipped in), none fails after edit 2 (the field was removed, or a rule judges an empty selection: the guards `guardEveryModuleHasApiAndInternalClasses` should then fail), or Maven cannot resolve ArchUnit (C-02, UNVERIFIED).

### Self-check

1. What are the two sides of every module and which package convention separates them?
2. Name the allowed edges of the module map and the only two synchronous calls.
3. What does each of MR1, MR5 and MR8 catch that the others do not?
4. Why does an unused import not fail a rule, and what does that tell you about ArchUnit?
5. Draw the module map from memory and mark the arrows that the build forbids.

---

## Day 3

### Goal

Watch one order become three events and twelve delivery records, redeliver them on purpose, and show that every subscriber ignores what it already handled. Theme: domain events, the in-process bus (FIFO, isolation, redelivery), idempotent consumers. Scenario S07-06.

### Read

1. Picture: the notice board and its caretaker; the lift button pressed five times. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "Domain events and the event bus: the notice board and its caretaker", "Idempotency: the lift button", "The bus in detail: FIFO, isolation, a sticky switch,
   redelivery" and "Idempotent consumers: two keys, and when to write them down".
2. Read [adr/ADR-005-synchronous-module-calls-versus-domain-events.md](adr/ADR-005-synchronous-module-calls-versus-domain-events.md), [adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md) and
   [adr/ADR-007-idempotent-consumers-and-duplicate-events.md](adr/ADR-007-idempotent-consumers-and-duplicate-events.md).
3. Open [../apps/modular/src/main/java/com/senior/ordertown/platform/bus/InProcessEventBus.java](../apps/modular/src/main/java/com/senior/ordertown/platform/bus/InProcessEventBus.java): `publish`, `drain`, `deliver`, `redeliver`, `redeliverFailed`. Mark: where a failure is caught,
   where the loop starts, why `subscribers()` is lazy. Then [../apps/modular/src/main/java/com/senior/ordertown/billing/internal/InvoiceService.java](../apps/modular/src/main/java/com/senior/ordertown/billing/internal/InvoiceService.java) `issueFor` and
   [../apps/modular/src/main/java/com/senior/ordertown/billing/internal/BillingSubscriber.java](../apps/modular/src/main/java/com/senior/ordertown/billing/internal/BillingSubscriber.java).
4. Say aloud: the order of delivery of one event to the four subscribers, and what happens to an event that a handler publishes while another event is being delivered.

### Do

Part A, one order and its log (verify on the Mac; checks C-06, C-09):

```bash
# working directory: week-07
bash scripts/stop.sh all
bash scripts/start.sh --app modular --lab
ot_lab modular /lab/reset
ot_std modular
ot_get modular /lab/events
ot_cons modular
```

Part B, redeliver each event once, then the first event twice more. After each step read the counters in `/lab/consistency` and compare with the table in [04-CONCEPTS.md](04-CONCEPTS.md) I5 (predict first):

```bash
ot_lab modular '/lab/redeliver?eventId=EVT-000001'
ot_lab modular '/lab/redeliver?eventId=EVT-000002'
ot_lab modular '/lab/redeliver?eventId=EVT-000003'
ot_cons modular
ot_lab modular '/lab/redeliver?eventId=EVT-000001'
ot_lab modular '/lab/redeliver?eventId=EVT-000001'
ot_cons modular
ot_get modular /api/v1/invoices
ot_get modular /api/v1/shipments
ot_stock modular
ot_lab modular '/lab/redeliver?eventId=EVT-000099'
ot_lab modular '/lab/redeliver?eventId=EVT-1'
```

Failure simulation (10 minutes): the instruments that prove the bus and the consumers, with injected failures, in plain JUnit (no Spring context; checks C-17):

```bash
bash scripts/test.sh modular --tests 'InProcessEventBusPlainTest,BillingSubscriberPlainTest,InventorySubscriberPlainTest,OrderSubscriberPlainTest,FulfilmentSubscriberPlainTest'
```

Optional extended (about 1 minute): `bash scripts/stop.sh all` then `bash scripts/run-scenario.sh S07-06` (31 assertions).

### Think

1. In which order do the four subscribers see `OrderConfirmed`, and why? (Hint: `Comparator.comparing(EventSubscriber::name)`.)
2. Why is `InvoiceIssued` delivered AFTER `OrderConfirmed` has reached all four subscribers, although billing publishes it while handling `OrderConfirmed`?
3. If you deleted `store.markProcessed(eventId)` from `InvoiceService.issueFor`, which second key would still stop a double invoice? (The invoice for the order already exists.) Which tests would notice, and which counter would change?
4. Why does `BillingSubscriber` take an `EventPublisher` and not the bus class? Which rule would complain otherwise?
5. Predict the four `duplicateEventsIgnored` values after Part B step by step, using the handler code (not the table).

### Expected (PREDICTED)

- `GET /lab/events` lists three events oldest first: `EVT-000001` `OrderConfirmed`, `EVT-000002` `InvoiceIssued`, `EVT-000003` `OrderShipped`, each for `ORD-000001`, each with four deliveries in the order `billing`, `fulfilment`, `inventory`, `ordering`, all `DELIVERED`.
- After the standard order the report shows `"duplicateEventsIgnored":{"billing":0,"fulfilment":0,"inventory":0,"ordering":0}`.
- Each `redeliver` answers `{"eventId":"EVT-00000N","deliveries":4}`. After one redelivery of each event the counters are billing 1, fulfilment 2, inventory 1, ordering 2 (derived in 04 I5). After two more redeliveries of `EVT-000001`: billing 3, fulfilment 4, inventory 1, ordering 2.
- Invoices stay exactly one (`INV-000001`), shipments exactly one (`SHP-000001`), stock P1 on hand 3, reserved 0, available 3, consistent true.
- `EVT-000099` answers 404 `event_not_found`; `EVT-1` answers 400 `invalid_request`.
- The plain test run prints a `tests_run` that is the sum of the five classes (PREDICTED to pass, no skipped); the exact total is recounted in [10-TESTING.md](10-TESTING.md).
- Wrong if: a second invoice appears (a consumer is not idempotent: S07-06 would also fail), the counters stay 0 (late deliveries were dropped silently: right behaviour, wrong metric), or a redelivery changes the order status (the state machine was bypassed).

### Self-check

1. In what order does the bus deliver, and what is FIFO here?
2. What is recorded when a subscriber throws, and does the publisher or the HTTP client ever see it?
3. What are the two keys of an idempotent consumer, and when is the event id written down (and which subscriber deviates, known defect 23)?
4. What does `POST /lab/redeliver` do that `POST /lab/redeliver-failed` does not?
5. Why does the bus not hold the processed-event sets? (They belong to the consumer: the effect and the memory must change together.)

---

## Day 4

### Goal

Make the order state machine and the stock invariant do their work: refuse transitions, reserve all or nothing, and survive ten parallel orders for the last unit. Theme: the state machine, the reservation invariant, the lifecycle. Scenarios S07-04 and S07-03.

### Read

1. Picture: the board game path; the baker's bag of cupcakes. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "The state machine: the board game path", "The reservation invariant: all of the cupcakes or none" and "The reservation under concurrency, and the one lock order".
2. Read [adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md](adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md) and
   [adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md](adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md).
3. Open [../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderStatus.java](../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderStatus.java), `Order.moveTo` in
   [../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/Order.java](../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/Order.java), and `reserve`, `commit`, `release` in
   [../apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InMemoryInventory.java](../apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InMemoryInventory.java). Mark the two phases of `reserve` and the lock.
4. Say aloud: why does a rejected order reserve nothing, and which two events change stock after the reservation?

### Do

Part A, rejections and all-or-nothing (predict each answer first; verify on the Mac, check C-07):

```bash
# working directory: week-07
bash scripts/stop.sh all
bash scripts/start.sh --app modular --lab
ot_lab modular /lab/reset
ot_order modular C-100 '[{"productId":"P1","quantity":1},{"productId":"P2","quantity":2}]'
ot_get modular /api/v1/stock
ot_order modular C-100 '[{"productId":"P2","quantity":1}]'
ot_order modular C-100 '[{"productId":"P2","quantity":1}]'
ot_order modular C-100 '[{"productId":"P1","quantity":1},{"productId":"P1","quantity":1}]'
ot_get modular /api/v1/stock
```

Part B, the lifecycle: cancel cases and the release of stock (arming billing keeps an order `CONFIRMED`):

```bash
ot_lab modular /lab/reset
ot_std modular
ot_cancel modular ORD-000001
ot_cancel modular ORD-000999
ot_fail modular billing
ot_std modular
ot_stock modular
ot_cancel modular ORD-000002
ot_stock modular
ot_cancel modular ORD-000002
ot_fail modular none
ot_cons modular
```

Part C, ten parallel orders for the one unit of `P2` (the output order is not deterministic; count the codes):

```bash
ot_lab modular /lab/reset
for i in 1 2 3 4 5 6 7 8 9 10; do
  curl -sS -o /dev/null -w '%{http_code}\n' -H 'Content-Type: application/json' --data-raw '{"customerId":"C-100","lines":[{"productId":"P2","quantity":1}]}' http://127.0.0.1:20701/api/v1/orders &
done | sort | uniq -c
ot_get modular /api/v1/stock/P2
ot_get modular /api/v1/orders
ot_cons modular
```

Failure simulation (10 minutes, a THROWAWAY edit, revert by hand, never commit): in `InMemoryInventory.reserve` replace the line `synchronized (lock) {` by a plain `{` (an ordinary block, so the braces still balance), stop the app, rebuild with `bash scripts/build.sh modular`, start it again with `--lab`, repeat Part C three times, then revert the edit by hand and rebuild.
Write down how many 201 you saw each time. A race may hide: three clean runs do not prove the lock is unnecessary.

Optional extended (about 2 to 5 minutes): `bash scripts/stop.sh all`, then `bash scripts/run-scenario.sh S07-04` (52 assertions) and `bash scripts/run-scenario.sh S07-03` (54 assertions).

### Think

1. Why does the first request of Part A (P1 x 1 and P2 x 2) leave P1 untouched? Which assertion of S07-03 step B checks it?
2. Why is `invalid_lines` for the same product twice answered BEFORE the stock check, and what does the inventory do on its own if it ever sees a product twice? (It counts them together.)
3. Which transitions of the state machine are allowed, and what does a refused event do (and which counter grows)?
4. After the cancel of a `CONFIRMED` order, who releases the stock: the ordering module or the inventory subscriber, and through what?
5. Why does a lock-free `reserve` risk `reserved > onHand`, and which consistency invariant would say so?

### Expected (PREDICTED)

- Part A: the first request answers 422 `insufficient_stock` and stock is unchanged (P1 on hand 5, reserved 0; P2 on hand 1, reserved 0). `P2` x 1 answers 201 (and, normally, the order is `SHIPPED`), the second `P2` x 1 answers 422, `P1` twice answers 422 `invalid_lines`; at the end P2 is on hand 0, reserved 0.
- Part B: the standard order `SHIPPED`; its cancel answers 409 `invalid_transition`; the cancel of `ORD-000999` answers 404 `order_not_found`; with billing armed the second order is `CONFIRMED` with stock P1 on hand 3, reserved 2, available 1 (the first order shipped: on hand 3);
  the cancel answers 200 `CANCELLED` and P1 returns to on hand 3, reserved 0, available 3; the second cancel answers 409; after `none` consistency is true.
- Part C: one line `1 201` and one line `9 422`; P2 on hand 0, reserved 0; exactly one order exists; consistency true (`"violations":[]`).
- The lock-free experiment may print more than one `201` on some runs and, if so, consistency reports a violation (`reserved` above `onHand`); it may also print exactly one every time. After the revert the original behaviour returns.
- Wrong if: P1 shows reserved 1 after the first request (no atomicity), more than one `201` appears with the lock in place (a check-then-act race: C-07), or any request answers 5xx.

### Self-check

1. List the four states and the three allowed transitions of an order.
2. What is the inventory invariant, and what makes the reservation atomic?
3. Which request is refused first when it has both a repeated product and a quantity of 0? (`invalid_lines`.)
4. What event commits stock and what event releases it?
5. Why is one global lock acceptable in this lab and not in production (17 section 8 item 17)?

---

## Day 5

### Goal

Make a listener fail, watch the order stop halfway, heal it by redelivery, and then meet the hazard of known defect 18 on purpose. Theme: eventual consistency, recovery, causality of redelivery. Scenarios S07-07 and S07-08.

### Read

1. Picture: the register tidied after the bell; two notes read in the wrong order. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "Eventual consistency: the register that is tidied after the bell" and "Redelivery order and causality: the hazard of known defect 18".
2. Re-read [adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md) and [adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md](adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md); read
   the items 4, 18, 20 and 23 of [17-VERIFICATION.md](17-VERIFICATION.md) section 8.
3. Open [../apps/modular/src/main/java/com/senior/ordertown/platform/consistency/ConsistencyReport.java](../apps/modular/src/main/java/com/senior/ordertown/platform/consistency/ConsistencyReport.java) (the invariants in the class comment) and the `ship` method of
   [../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriber.java](../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriber.java).
4. Say aloud: the difference between `stuckOrders` and a violation, and why a failed `inventory` listener is worse than a failed `billing` listener.

### Do

Part A, billing armed, then heal (predict first; checks C-10, C-11):

```bash
# working directory: week-07
bash scripts/stop.sh all
bash scripts/start.sh --app modular --lab
ot_lab modular /lab/reset
ot_fail modular billing
ot_std modular
ot_stock modular
ot_cons modular
ot_get modular /lab/events
ot_fail modular none
ot_lab modular /lab/redeliver-failed
ot_get modular /api/v1/orders/ORD-000001
ot_stock modular
ot_cons modular
ot_lab modular /lab/redeliver-failed
```

Part B, the other listeners (do each from a reset; write the consistency answer BEFORE you read the next line):

```bash
for L in fulfilment inventory ordering; do
  ot_lab modular /lab/reset
  ot_fail modular $L
  ot_std modular
  ot_get modular /api/v1/orders/ORD-000001
  ot_stock modular
  ot_cons modular
  ot_fail modular none
  ot_lab modular /lab/redeliver-failed
  ot_cons modular
done
```

Part C, the cancelled order and late events, both parts of S07-08:

```bash
# PART A: the cancellation is seen first
ot_lab modular /lab/reset
ot_fail modular billing
ot_std modular
ot_cancel modular ORD-000001
ot_fail modular none
ot_lab modular '/lab/redeliver?eventId=EVT-000002'
ot_lab modular '/lab/redeliver?eventId=EVT-000001'
ot_get modular /api/v1/invoices
ot_cons modular
# PART B, the hazard of known defect 18: recovery in log order
ot_lab modular /lab/reset
ot_fail modular billing
ot_std modular
ot_cancel modular ORD-000001
ot_fail modular none
ot_lab modular /lab/redeliver-failed
ot_get modular /api/v1/invoices/ORD-000001
ot_get modular /api/v1/orders/ORD-000001
ot_cons modular
```

Failure simulation (10 minutes): the baseline contrast of S07-07, where nothing heals:

```bash
bash scripts/start.sh --app baseline --lab
ot_lab baseline /lab/reset
ot_fail baseline billing
ot_std baseline
ot_fail baseline none
ot_get baseline /api/v1/orders/ORD-000001
ot_stock baseline
ot_lab baseline /lab/redeliver-failed
ot_cancel baseline ORD-000001
bash scripts/stop.sh all
```

Optional extended: `bash scripts/run-scenario.sh S07-07` (50 assertions, 1 to 2 minutes) and `bash scripts/run-scenario.sh S07-08` (35 assertions, 1 minute).

### Think

1. After Part A step 3, which listener is missing which delivery, and why does the report say consistent true although stock is reserved? (Reserved equals the quantity in `CONFIRMED` orders.)
2. For Part B, predict for each of fulfilment, inventory and ordering: the order status, the stock, and whether the report shows a violation. Write your table, then compare with the table in [04-CONCEPTS.md](04-CONCEPTS.md) "Eventual consistency".
3. In Part C (hazard), why does billing issue the invoice even though the order is `CANCELLED`? Why do fulfilment and ordering NOT act on the resulting `InvoiceIssued`?
4. Which three fixes keep the module rule MR3 intact, and which fix would break it ([04-CONCEPTS.md](04-CONCEPTS.md) A5)?
5. Why does `redeliver-failed` answer `stillFailing` above 0 while a listener is still armed?

### Expected (PREDICTED)

- Part A: the order answers 201 `CONFIRMED`; stock P1 on hand 5, reserved 2, available 3; consistency true with `"stuckOrders":1`; the event log shows `"subscriber":"billing","status":"FAILED"` for `EVT-000001`. After `none` and `redeliver-failed`: `"redelivered":1` and `"stillFailing":0`
  (the script asserts at least 1); the order is `SHIPPED`, stock on hand 3, reserved 0, available 3, consistent true, `stuckOrders` 0; a second `redeliver-failed` answers `"redelivered":0,"stillFailing":0`.
- Part B (hand-derived from the invariants; recount on the Mac): fulfilment armed gives `INVOICED`, reserved 2, consistent true, stuckOrders 1, healed by recovery; inventory armed gives `SHIPPED` with on hand 5 and reserved 2 and a consistency violation (consistent false) until recovery; ordering armed gives `CONFIRMED` while an invoice and a
  shipment exist, stock on hand 3 reserved 0, consistent false until recovery replays `InvoiceIssued` then `OrderShipped`.
- Part C, PART A: `{"invoices":[]}`; consistent true with `"violations":[]`; billing and fulfilment ignored counters grew. PART B: the invoice list holds `INV-000001` for `ORD-000001`; the order is still `CANCELLED`; consistency answers `"consistent":false` with a violation text that mentions `ORD-000001`.
- Baseline: the order answers 500 `order_failed`; after `none` the order is still `CONFIRMED` and stock reserved 2; `/lab/redeliver-failed` answers 404 `not_found` (modular only); only the cancel releases the stock.
- Wrong if: Part C PART B shows no invoice and consistent true (known defect 18 was fixed: update the Part B expectations of S07-08 and `ModularBehaviourTest` together), the order is `SHIPPED` at once in Part A (billing not armed), or Part B inventory shows consistent true (the report or the invariant changed).

### Self-check

1. What does the client see when billing fails, and what is recorded for it?
2. Which orders count as stuck, and is a stuck order a violation?
3. Why is a failed `inventory` or `ordering` listener a real violation until healed, while billing and fulfilment are not?
4. Explain the hazard of known defect 18 in two sentences, with the kid's picture.
5. Why can the baseline not heal, and what is the only way out? (There is no event to redeliver; a manual cancel.)

---

## Day 6

### Goal

Move fulfilment into its own process without touching the subscriber: run the modular app in `remote` mode against the service, compare it with in-process mode, then break the service three ways (failing, slow, evolving) and see the bounded timeout, the recovery without a duplicate shipment and the tolerant reader.
Theme: extraction behind `FulfilmentPort`, tolerant reader, timeouts, recovery by redelivery. Scenarios S07-09, S07-10, S07-11.

### Read

1. Picture: moving the delivery bay to another town behind the same window; the parcel with a new sticker; the egg timer at a closed shop. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "Timeouts: the egg timer at a closed shop", "Extraction behind `FulfilmentPort`: the strangler move",
   "Tolerant reader and backward-compatible evolution" and "Remote failure semantics: the ambiguous timeout".
2. Read [adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md](adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md) and
   [adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md).
3. Open [../apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentPort.java](../apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentPort.java),
   [../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/PortSelection.java](../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/PortSelection.java) and
   [../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPort.java](../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPort.java): the timeouts, `parse`, `required`. Then
   [../apps/fulfilment-service/src/main/java/com/senior/fulfilment/domain/ShipmentRules.java](../apps/fulfilment-service/src/main/java/com/senior/fulfilment/domain/ShipmentRules.java) `decide`.
4. Say aloud: what changes when you set `ordertown.fulfilment.mode=remote`, and what does NOT change (the subscriber, the events, every other module).

### Do

Part A, the same order in remote mode (the service first; verify on the Mac, checks C-12, C-04):

```bash
# working directory: week-07
bash scripts/stop.sh all
bash scripts/start.sh --app fulfilment --lab
bash scripts/start.sh --app modular --lab --fulfilment-mode remote
bash scripts/health.sh all
ot_lab fulfilment /lab/reset
ot_lab modular /lab/reset
ot_get modular /lab/info
ot_get fulfilment /lab/info
ot_std modular
ot_get modular /api/v1/shipments/ORD-000001
ot_get fulfilment /api/v1/shipments/ORD-000001
```

Part B, the service fails, then recovers (S07-10, FAIL part; check C-13):

```bash
ot_mode FAIL
ot_std modular
ot_get modular /api/v1/orders/ORD-000002
ot_get modular /api/v1/shipments/ORD-000002
ot_get fulfilment /actuator/health
ot_cons modular
ot_mode NORMAL
ot_lab modular /lab/redeliver-failed
ot_get modular /api/v1/orders/ORD-000002
ot_get fulfilment /api/v1/shipments/ORD-000002
```

Part C, the service is slow (4000 ms against the 2000 ms request timeout). The order of 1 x `P1` is timed; then wait for the service to finish the abandoned request and recover:

```bash
ot_mode SLOW
curl -sS -o /dev/null -w 'http=%{http_code} seconds=%{time_total}\n' -H 'Content-Type: application/json' --data-raw '{"customerId":"C-100","lines":[{"productId":"P1","quantity":1}]}' http://127.0.0.1:20701/api/v1/orders
ot_get modular /api/v1/orders/ORD-000003
sleep 5
ot_mode NORMAL
ot_lab modular /lab/redeliver-failed
ot_get modular /api/v1/orders/ORD-000003
curl -sS -i -H 'Content-Type: application/json' --data-raw '{"orderId":"ORD-000003","lines":[{"productId":"P1","quantity":1}]}' http://127.0.0.1:20703/api/v1/shipments | sed -n '1p;/^[Ii]dempotent-Replay/p;$p'
curl -sS -i -H 'Content-Type: application/json' --data-raw '{"orderId":"ORD-000003","lines":[{"productId":"P1","quantity":2}]}' http://127.0.0.1:20703/api/v1/shipments | sed -n '1p;$p'
```

Part D, contract evolution (S07-11; check C-14):

```bash
ot_lab modular /lab/reset
ot_lab fulfilment /lab/reset
ot_mode EVOLVED
curl -sS -H 'Content-Type: application/json' --data-raw '{"orderId":"ORD-000900","lines":[{"productId":"P1","quantity":1}]}' http://127.0.0.1:20703/api/v1/shipments; echo
ot_std modular
ot_get fulfilment /api/v1/shipments/ORD-000001
ot_get modular /api/v1/shipments/ORD-000001
ot_mode NORMAL
```

Failure simulation (10 minutes): the service is not running at all, and two startup refusals (a bad mode, a non-loopback URL; `192.0.2.10` is a documentation address that is never contacted because the start is refused):

```bash
bash scripts/stop.sh fulfilment
ot_lab modular /lab/reset
ot_std modular
ot_get modular /api/v1/orders/ORD-000001
bash scripts/start.sh --app fulfilment --lab
ot_lab modular /lab/redeliver-failed
ot_get modular /api/v1/orders/ORD-000001
bash scripts/stop.sh modular
bash scripts/start.sh --app modular --lab --fulfilment-mode bogus; echo "exit status: $?"
bash scripts/start.sh --app modular --lab --fulfilment-mode remote --fulfilment-url http://192.0.2.10:20703; echo "exit status: $?"
tail -n 5 .run/modular.log
bash scripts/stop.sh all
```

Optional measurement (BLANK; single laptop runs are noise, this is for your own observation and proves no claim): time `ot_std` three times in in-process mode and three times in remote mode with the service healthy and write the seconds `curl -w '%{time_total}'` printed.

| Mode (your run, BLANK) | run 1 (s) | run 2 (s) | run 3 (s) |
|---|---|---|---|
| in-process | | | |
| remote, service healthy | | | |
| remote, service not running | | | |
| remote, `SLOW` mode | | | |

Optional extended: `bash scripts/stop.sh all`, then `bash scripts/run-scenario.sh S07-09` (30 assertions), `S07-10` (37) and `S07-11` (17); each starts the apps it needs (three JVM starts for S07-09), 1 to 2 minutes each (ESTIMATES).

### Think

1. In Part A, where do the two shipments live, and why do their `shipmentId` and `trackingCode` agree? (The monolith records the receipt the service returned.) Which fields does the monolith's view have that the service's does not (`shippedAt`)?
2. In Part B, why is the client answer still 201, and what exactly is recorded? Why is the order `INVOICED` and not `CONFIRMED`?
3. In Part C, after the abandoned request: which attempt created the shipment, and what makes the second attempt safe? What would the service answer with the same `orderId` and different lines?
4. Why does the monolith not show `estimatedDeliveryDays` after Part D? Which class decides?
5. List the three new failure modes of remote mode and say which timeout bounds each (refused connection: connect timeout; silent service: request timeout; 503: none needed).

### Expected (PREDICTED)

- Part A: `fulfilmentMode` `remote` in the modular `/lab/info`; the service's `/lab/info` `{"service":"fulfilment","mode":"NORMAL","labEnabled":true}`; the order `SHIPPED`; the service holds `{"shipmentId":"SHP-000001","orderId":"ORD-000001","carrier":"SIMPOST","trackingCode":"TRK-000001","status":"SHIPPED"}` and the monolith's view holds the same ids plus `shippedAt`.
- Part B: with `FAIL` the order answers 201 and `GET .../orders/ORD-000002` shows `INVOICED`; `GET .../shipments/ORD-000002` answers 404 `shipment_not_found`; the service health is 200; consistency true with `"stuckOrders":1`; after `NORMAL` and `redeliver-failed` the order is `SHIPPED` and the service holds the shipment too.
- Part C: `http=201 seconds` about 2 (ESTIMATE; the script asserts at least 1.5 and at most 9.999 seconds); the order is `INVOICED`; after `NORMAL` and recovery `SHIPPED`; the replay answers `HTTP/1.1 200` with `Idempotent-Replay: true` and the same body; the other lines answer `HTTP/1.1 409` with `shipment_conflict`.
- Part D: the direct POST answers 201 with `"status":"SHIPPED","estimatedDeliveryDays":2` (the new field after `status`); the monolith still ships the order and its own shipment view has NO `estimatedDeliveryDays`; the service's view of `ORD-000001` has it.
- Failure simulation: with the service stopped the order answers 201 `INVOICED` quickly (connection refused); after the service is started and `redeliver-failed` runs the order is `SHIPPED`. The bogus mode and the non-loopback URL both end with a non-zero exit status (1) and `.run/modular.log` names `ordertown.fulfilment.mode` or `ordertown.fulfilment.url`.
- Wrong if: the client gets a 5xx for a fulfilment failure (the bus must isolate it: C-13), the SLOW order takes about 4 seconds or more (the request timeout is not applied), a second shipment appears after recovery (the service is not idempotent per order id), or the evolved field shows in the monolith's view (it should not leak).

### Self-check

1. What does the subscriber know about the adapter? (Nothing: it uses `FulfilmentPort`.) Which class is the only one allowed to use `java.net.http`, and which rule says so (MR6)?
2. What are the default connect and request timeouts, and which range does `StartupChecks` accept?
3. Why is a timeout ambiguous, and what makes a retry safe here?
4. What is a tolerant reader and where is it strict? (Ignores unknown fields; requires five fields, status 200 or 201, the same order id, a body of at most 64 KiB.)
5. Name two costs of remote mode that the in-process mode did not have, and one gap between the local port and the service (known defect 24).

---

## Day 7

### Goal

Prove that your instruments can fail, read the coupling numbers with their limits, check the safe defaults, and write a one-page defence of "stay modular or extract" that states criteria, a PREDICTED direction and the evidence that would change your mind.
Theme: fitness functions and probes, coupling metrics, startup and lab safety, deciding. Scenarios S07-05 (probes), S07-12, S07-02 (the guard part).

### Read

1. Picture: the guard at the staff-only door and the friend without a pass; the wires that cross the walls. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "ArchUnit as a fitness function, and why you must try to break it", "Coupling metrics: counting the wires between rooms", "Fitness-function blind spots", "What the Coupling numbers do not say"
   and "The cost of modularity, and when to stay or extract".
2. Read [adr/ADR-013-lab-guard-host-header-and-custom-header.md](adr/ADR-013-lab-guard-host-header-and-custom-header.md), [adr/ADR-014-coupling-tool-metrics-and-their-limits.md](adr/ADR-014-coupling-tool-metrics-and-their-limits.md) and
   [adr/ADR-016-when-to-stay-modular-and-when-to-extract.md](adr/ADR-016-when-to-stay-modular-and-when-to-extract.md), then [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) (read it AFTER you wrote your own answer in the Do block).
3. Open [../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryViolationProbeTest.java](../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryViolationProbeTest.java) (the class comment explains the import technique), the probe
   [../apps/modular/src/test/java/com/senior/ordertown/billing/internal/probe/BillingTouchesOrderingInternal.java](../apps/modular/src/test/java/com/senior/ordertown/billing/internal/probe/BillingTouchesOrderingInternal.java) and
   [../apps/modular/src/test/java/com/senior/ordertown/catalog/probe/CatalogDependsOnOrdering.java](../apps/modular/src/test/java/com/senior/ordertown/catalog/probe/CatalogDependsOnOrdering.java).
4. Say aloud: what ArchUnit cannot see (reflection, wiring by interface, events as a dependency everyone may have, what was not imported) and which other instrument covers part of the gap.

### Do

Part A, the probes (verify on the Mac, checks C-08, C-02):

```bash
# working directory: week-07
bash scripts/test.sh modular --tests ModuleBoundaryViolationProbeTest
```

Part B, the coupling numbers and their limits (checks C-15; the table is BLANK until you run it):

```bash
bash scripts/compare.sh
bash scripts/compare.sh --format table
bash scripts/tool.sh --app modular=apps/modular:package --format table
```

Copy your numbers into the Day 1 table style and mark each PREDICTED direction as confirmed, contradicted or not comparable (package style and name style are different area definitions).

Part C, startup safety and the lab guard (checks C-16; lab OFF first, then ON):

```bash
bash scripts/stop.sh all
bash scripts/start.sh --app modular
curl -sS -i http://127.0.0.1:20701/lab/info | sed -n '1p;$p'
curl -sS -i -X POST http://127.0.0.1:20701/lab/reset | sed -n '1p;$p'
ot_get modular /api/v1/products
bash scripts/stop.sh modular
bash scripts/start.sh --app modular --lab
curl -sS -i -H 'Host: evil.example:20701' http://127.0.0.1:20701/lab/info | sed -n '1p;$p'
curl -sS -i -X POST http://127.0.0.1:20701/lab/reset | sed -n '1p;$p'
curl -sS -i -H 'Host: localhost:20701' http://127.0.0.1:20701/lab/info | sed -n '1p;$p'
ot_lab modular /lab/reset
```

Part D, write your defence (no commands): scenario of [04-CONCEPTS.md](04-CONCEPTS.md) A3 (8 engineers, fulfilment releases daily, a slow carrier API). State (a) criteria, (b) stay modular or extract, (c) the PREDICTED direction per criterion, (d) the evidence that would change your mind, (e) the cost you accept. One page. Then compare with
[22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md).

Failure simulation (10 minutes, a THROWAWAY edit, revert by hand, never commit): remove the cancelled-order check of billing and watch Part A of S07-08 go wrong. In `InvoiceService.issueFor` delete the condition `store.isCancelled(orderId) ||` (keep the invoice-exists test), stop the app, `bash scripts/build.sh modular`, start with `--lab` and run PART A of Day 5 Part C
(arm billing, order, cancel, disarm, redeliver `EVT-000002` then `EVT-000001`). Then revert and rebuild. Note which instrument noticed: the scenario, the behaviour test, the consistency report.

Optional extended: `bash scripts/stop.sh all`, then `bash scripts/run-scenario.sh S07-05` (10 assertions, 2 to 6 minutes), `S07-12` (53 assertions, 2 to 5 minutes) and, for the guard cases in bulk, `S07-02` (294 assertions).

### Think

1. Why must the probe test import the production classes AND the probe? What would importing the probe package alone show for MR1 and for MR2?
2. Why does `mr1AcceptsTheCatalogProbeBecauseItUsesOnlyAnApi` exist? Which two rules reject that probe, and why are both needed?
3. Which cell of the coupling table can a design improve without improving the system, and how (coupling pushed into `shared`)?
4. Why is the order of the lab guard flag, then Host, then header, and what does a browser-based attacker need to get past each? (Known defect 5: the guard is not authentication.)
5. Which evidence would make you extract fulfilment, and which evidence would make you merge two modules back?

### Expected (PREDICTED)

- Part A: `app=modular tests_run=13 failures=0 errors=0 skipped=0` (the control test, the isolation test and 11 rejections or acceptances over 7 probes), all PREDICTED to pass; whether ArchUnit 1.4.1 behaves as the class comment assumes is UNVERIFIED (C-02).
- Part B: flat output has keys `app.modular.classes`, `app.modular.areas_with_classes`, ..., `app.baseline.tests_with_spring`; PREDICTED directions: modular `area_cycles` 0, `bidirectional_area_pairs` 0, `cross_area_internal_refs` 0, `area_edges` 2, `fan_out_max` about 3, `classes` about 70; baseline `area_cycles` 1, `bidirectional_area_pairs` about 3, `cross_area_internal_refs` about 13, `area_edges` about 8,
  `fan_out_max` about 7, about 37 main files. These are hand estimates (UNVERIFIED); write your numbers instead.
- Part C: with the lab off, `/lab/info` and a POST to `/lab/reset` both answer 404 (`not_found`) and the business API answers 200; with the lab on, the evil Host answers 403 `forbidden_host`, the POST without the header answers 400 `lab_header_required`, the `localhost:20701` Host answers 200, and the helper reset answers `{"status":"reset"}`.
- Failure simulation: the late `OrderConfirmed` now issues an invoice for the cancelled order (a violation: consistent false). Wrong if nothing changes: the edit did not apply, or another subscriber condition also protects (check `store.findByOrder` and the order of the conditions).
- Wrong if: a probe test passes without the rule failing (the probe leaked into production, or the rule judges an empty selection), `compare.sh` exits 1 (an unreadable source file), or the modular `area_cycles` is above 0 (a real boundary problem: MR2 would also be red).

### Self-check

1. Name the control test, the isolation test and the three kinds of test a rule needs to be evidence (guard, control, probe).
2. Which metric would you watch in a pull request, and which two limits stop you from using it as a score?
3. What does the lab guard protect against and what does it not (authentication)?
4. State your decision rule for extraction in one sentence with a criterion and a measurable threshold.
5. What does the lab show about speed? (Nothing: every table is BLANK.)

---

## Revision day (optional)

Goal: consolidate the seven days into something you can teach and defend. Use the day for whatever your self-checks showed was weak. Suggested blocks (ESTIMATE 90 to 120 minutes; every command "verify on the Mac"):

1. Teach-back (20 minutes). Explain to an imaginary 12-year-old, in two minutes each, the three pictures (halls by job, shops with back rooms, shops in other towns), the shop front and the back room, the poster every shop agrees on, the notice board and its caretaker, the lift button,
   the board game path, the baker's bag, the register tidied after the bell, the egg timer, the parcel with a new sticker, and the guard and the friend without a pass. Then draw from memory the module map of [05-NOTES.md](05-NOTES.md) section "Module map and allowed edges" and mark the two synchronous arrows.
2. Scenarios in order (45 minutes, one at a time, each starts and stops the apps itself). Write the exit status and the last line of each in the blank table. A scenario that exits 2 has asserted nothing.

```bash
# working directory: week-07
bash scripts/stop.sh all
bash scripts/run-scenario.sh S07-01
bash scripts/run-scenario.sh S07-06
bash scripts/run-scenario.sh S07-07
bash scripts/run-scenario.sh S07-08
bash scripts/run-scenario.sh S07-10
bash scripts/run-scenario.sh S07-12
bash scripts/stop.sh all
```

| Scenario | Exit status | Last line | Assertions passed / total (from the header) | Notes |
|---|---|---|---|---|
| S07-01 | | | | |
| S07-06 | | | | |
| S07-07 | | | | |
| S07-08 | | | | |
| S07-10 | | | | |
| S07-12 | | | | |

3. The full unit suite (30 minutes; the first run needs the network; verify on the Mac, C-19):

```bash
bash scripts/test.sh all
```

| App | tests_run | failures | errors | skipped |
|---|---|---|---|---|
| modular | | | | |
| baseline | | | | |
| fulfilment | | | | |
| total | | | | |

   ESTIMATE from the count recounted from the files: own declared tests 460 (modular 344, baseline 56, service 60); the shared suites add `OrderTownContract` 60 to each of modular and baseline and `ShipmentContract` 20 to the service, so 404, 116 and 80, which sum to 600 declared executions. There is no database, so nothing is skipped for lack of one.
   Write the numbers you see, not the ones above; [10-TESTING.md](10-TESTING.md) explains the counting.
4. The change-request drill (15 minutes, reading only, no edits): "tax becomes 20 percent" and "add a notification module that reacts to `OrderShipped`" ([04-CONCEPTS.md](04-CONCEPTS.md) I1). For each name the files that change, the rule that guards it, the plain test you edit first and the contract or scenario numbers that must change.
5. Question bank (20 minutes): answer five questions of [13-QUESTIONS.md](13-QUESTIONS.md) aloud, two about module boundaries, one about events and idempotency, one about remote failure and timeouts, one about when NOT to extract.
6. Cleanup: `bash scripts/stop.sh all`. The logs stay in `.run/`; there is nothing else to remove (no database, no volume).

## Mastery rubric

Self-assessment, honest and evidence-based. Mastery is a status of YOU, not of the generated files; record the date and one line of evidence per row (a command output, a diagram you drew, a paragraph you wrote). A row is "Working" only when you can do it with the notes open, "Mastered" when you can do it without them and explain the limits.

| # | Skill | Not yet | Working | Mastered | Evidence you keep |
|---|---|---|---|---|---|
| 1 | Compare layered, modular and microservices styles | uses them as synonyms | names the boundary of each | states what enforces the boundary, what each costs, and a criterion with a PREDICTED direction for each | the Day 1 notes and the table of [04-CONCEPTS.md](04-CONCEPTS.md) |
| 2 | Define and enforce module boundaries | cannot say what is public | names API versus `internal` and MR1 | explains MR1, MR3, MR5, MR8 and why each exists, and what the guards add | the Day 2 import listing and test output |
| 3 | Explain the shared kernel and the published language | thinks it is a utility package | names its contents | states its rules (framework-free, no module), its cost, and the coupling it hides | a written paragraph |
| 4 | Use domain events and the bus correctly | cannot trace an order | traces the three events and the four subscribers | explains FIFO, isolation, the sticky switch and redelivery, and what the bus does not give (no outbox) | the Day 3 log reading |
| 5 | Build and test idempotent consumers | thinks duplicates cannot happen | names the two keys | explains when to write the id down, predicts the counters, and names the deviation of billing (known defect 23) | Day 3 Part B and the counters table |
| 6 | Model the order state machine and the late events | lists states only | lists transitions and refusals | explains ignored-and-counted events and the hazard of known defect 18 with the fix options | Day 5 Part C output and the A5 notes |
| 7 | Keep the reservation invariant under concurrency | cannot state the invariant | states it and the two phases | explains the lock order, the race without the lock, and the limits (defects 17 and 20) | Day 4 Part C and the sabotage notes |
| 8 | Reason about eventual consistency | says "eventually" without a mechanism | separates `stuckOrders` from violations | predicts the report for each armed listener and the recovery | Day 5 Part B table |
| 9 | Extract a module behind a port | cannot say what changes | names the adapter and the property | explains what does not change, the three failure modes, the parity gap, and when NOT to extract | Day 6 Parts A to C and the notes |
| 10 | Apply a tolerant reader and timeouts | accepts anything or nothing | ignores unknown fields, requires known ones | explains the ambiguous timeout, idempotency per order id, and the compatible and incompatible changes | Day 6 Parts C and D |
| 11 | Use fitness functions and coupling metrics honestly | quotes a number as a verdict | quotes a number with its caveat | ties each number to a criterion and a PREDICTED direction, names every blind spot, and writes a new rule with its probe | Day 7 Parts A and B |
| 12 | Defend a choice and keep the lab safe | repeats fashion; puts a secret on a command line | states criteria; uses the scripts | states criteria, evidence, cost accepted and the change-of-mind trigger, refuses to claim a speed difference, and explains the lab guard and its limits (known defect 5) | the defence compared with [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) and a paragraph from [12-SECURITY.md](12-SECURITY.md) |

Scoring guide: eight or more rows at Working and four at Mastered is a reasonable bar for moving to Week 08 (event sourcing builds on the event vocabulary of this week) and Week 09 (real multi-service ownership); fewer means repeat the days that map to the weakest rows (rows 1 to 3 Days 1 and 2, rows 4 to 6 Days 3 to 5, rows 7 and 8 Days 4 and 5,
rows 9 and 10 Day 6, rows 11 and 12 Day 7). Update [../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md) only with a status you earned.
