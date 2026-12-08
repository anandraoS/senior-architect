# 16 - Daily Lessons (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. Every command below was written but never run. Every output is a PREDICTION from reading the code, labelled PREDICTED,
ESTIMATE or UNVERIFIED; where a command depends on macOS, curl, JDK output formats, Maven resolution or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3
behaviour it is marked "verify on the Mac". Measurement tables are blank. Learning mastery is a separate status from generation (see
[../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md)); nothing here is complete until you have done the work. The 27 known items (26 OPEN, 1
FIXED) are in [17-VERIFICATION.md](17-VERIFICATION.md) section 8; they are cited as "17 section 8 item N".

Six sessions of about 90 minutes plus one optional revision day. Every day has the same six blocks:

| Block | Minutes (ESTIMATE) | Purpose |
|---|---|---|
| Goal | 2 | One sentence: what you can do at the end that you could not at the start |
| Read | 20 | Specific reading (concept guide sections, ADRs, the real classes), then say the idea aloud with the kid-friendly picture |
| Do | 40 | Real scripts and commands of this repository, each marked "verify on the Mac" |
| Think | 15 | Questions to answer on paper before reading the explanation |
| Expected (PREDICTED) | 3 | What you should see and when the prediction would be wrong |
| Self-check | 10 | Questions to answer without notes; if you cannot, repeat the Read block |

## How to use this file

1. Working directory is `week-05` for every command unless stated. The parent folder name (`senior -architect`) contains a space: quote any path you type that
   includes it.
2. Setup is not counted in the session. Before Day 1 follow [02-SETUP.md](02-SETUP.md): Java 21 on the `PATH` (never export `JAVA_HOME` for this project),
   Maven 3.9.x, curl, a first successful `bash scripts/build.sh`. The first Maven build downloads Spring and can take longer than a session block (verify on the
   Mac). Check C-01 (Spring Boot 4.0.0 resolves; if not, 17 section 8 item 26 says to pin 4.0.3).
3. One application at a time, on 127.0.0.1:20501. End every day with `bash scripts/stop.sh`. Start every session with `bash scripts/start.sh --lab` unless the day
   says otherwise; lab mode is needed for resets, vendor modes and statistics.
4. `.run/` holds the per-start secrets (`.run/webhook-secret`, `.run/admin-token`, mode 600), logs and results. Never print them and never put either on a command
   line. The helpers below read them only through `curl -K -` stdin or the lab tool's `--secret-file`. `bash scripts/reset.sh --yes` is DESTRUCTIVE (it deletes
   `.run/`) and appears only on the Revision day.
5. State is in memory (17 section 8 item 1): a restart forgets payments, keys and event ids and re-creates the fixture O1=99900, O2=250000, O3=4950.
   `bash scripts/seed.sh` (or `POST /lab/reset`) does the same without a restart. Idempotency keys live until restart, so use a NEW key for each new intention
   or reset first.
6. Keep a notebook. At the end of each session write three lines: what I predicted, what happened (or "not run"), what I would check next. Replace every
   number printed here by your own observation, or write "not run". Never write a result you did not see.
7. Core work fits the session. The full scripted scenarios (`bash scripts/run-scenario.sh S05-NN`) restart the application and are listed as optional
   extended exercises at the end of each day; their durations are ESTIMATES.

Helpers used on several days (copy into your terminal, not into a file; verify on the Mac that `bash -c '. scripts/lib.sh; ...'` behaves as written):

```bash
# working directory: week-05
BASE=http://127.0.0.1:20501
# body ORDER AMOUNT METHOD INSTRUMENT [PROVIDER]  -> JSON body of POST /api/v1/payments
body() { if [ -n "$5" ]; then printf '{"orderId":"%s","amount":%s,"currency":"INR","method":"%s","instrument":"%s","provider":"%s"}' "$1" "$2" "$3" "$4" "$5"; \
         else printf '{"orderId":"%s","amount":%s,"currency":"INR","method":"%s","instrument":"%s"}' "$1" "$2" "$3" "$4"; fi; }
# pay KEY JSON [WAITMS]  -> status line, replay header (if any) and the body
pay()  { curl -sS -i -H "Idempotency-Key: $1" -H 'Content-Type: application/json' --data-raw "$2" "$BASE/api/v1/payments${3:+?waitMs=$3}" \
         | sed -n '1p;/^[Ii]dempotent-Replay/p;$p'; echo; }
get()  { curl -sS "$BASE/api/v1/payments/$1"; echo; }
events() { curl -sS "$BASE/api/v1/payments/$1/events"; echo; }
flat() { curl -sS "$BASE/lab/stats?format=flat"; }
vendors() { curl -sS "$BASE/lab/vendors"; echo; }
reset_lab() { curl -sS -X POST "$BASE/lab/reset"; echo; }          # {"status":"reset","orders":3}
# admin token goes through curl's stdin configuration inside lib.sh; the body is empty, the token never touches a command line
reconcile() { bash -c '. scripts/lib.sh; admin_reconcile; echo "HTTP $HTTP_CODE $HTTP_BODY"'; }
```

Reading references that exist outside this repository (look them up; they are standard): the "Gang of Four" book or any catalogue chapter on Strategy,
Factory Method, Adapter, Template Method, Decorator, Observer, Builder and State; Robert Martin's SOLID articles; Craig Larman's GRASP chapters; the public
documentation of idempotency keys in payment APIs (the idea, not a vendor's contract); RFC 2104 (HMAC) and FIPS 198-1; RFC 9110 for status codes 200, 201, 202,
409 and 422; JEP 444 for virtual threads (the guard's executor).

## Scenario integration map

The twelve labs S05-01 to S05-12 are spread over the six days. Each day has a core part that fits the session (short commands) and an optional full scenario.
Durations are ESTIMATES for a first run on the Mac including application restarts; no scenario has been run. A scenario passing means its scripted assertions
held on that run on that machine; it is not a performance claim.

| Scenario | Topic | Day | Core part (inside the session) | Optional full scenario | Estimated full run |
|---|---|---|---|---|---|
| S05-06 | Coupled baseline versus refactor | 1 | legacy burst and late card by hand, then the refactored burst; `changecost` | `bash scripts/run-scenario.sh S05-06` (11 assertions, two restarts) | 1 to 3 minutes |
| S05-01 | Add a provider without changing the orchestration | 2 | providers list, restart with zenpay, hint, `changecost` | `bash scripts/run-scenario.sh S05-01` (11 assertions, one restart) | 1 to 2 minutes |
| S05-02 | Strategy: methods, routing, fees | 2 | three methods, fees, invalid instruments, routing switch | `bash scripts/run-scenario.sh S05-02` (18 assertions, one restart) | 1 to 2 minutes |
| S05-03 | Duplicate payment produces one charge | 3 | replay, key reuse, `duplicates` in both modes | `bash scripts/run-scenario.sh S05-03` (15 assertions) | 10 to 30 seconds |
| S05-08 | Invalid refunds are rejected | 3 | partial, over-refund, full, replay | `bash scripts/run-scenario.sh S05-08` (15 assertions) | 10 to 30 seconds |
| S05-04 | Failure: fail fast or fail over only when nothing was charged | 4 | DOWN, FAILOVER, late with FAILOVER | `bash scripts/run-scenario.sh S05-04` (15 assertions, restarts) | 1 to 3 minutes |
| S05-05 | Provider timeout: unknown state and reconciliation | 4 | late card, timeout card, reconcile, 401 | `bash scripts/run-scenario.sh S05-05` (20 assertions, one restart) | 1 to 2 minutes |
| S05-07 | Synchronous versus asynchronous confirmation | 5 | `waitMs` 0, 300, 3000 and `timeline` | `bash scripts/run-scenario.sh S05-07` (16 assertions) | 20 to 60 seconds |
| S05-09 | State machine and webhook safety | 5 | manual signed webhooks: applied, duplicate, ignored, 401 | `bash scripts/run-scenario.sh S05-09` (18 assertions) | 10 to 40 seconds |
| S05-10 | Observer: listeners observe, never break the payment | 5 | faulty listener, receipts, stats | `bash scripts/run-scenario.sh S05-10` (15 assertions) | 10 to 30 seconds |
| S05-11 | Every pattern has code and a test | 6 | `/lab/patterns`, `ArchitectureRulesTest` | `bash scripts/run-scenario.sh S05-11` (17 assertions) | 1 to 2 minutes (runs one test class) |
| S05-12 | Input hardening and secrets | 6 | six of the twelve bad inputs by hand | `bash scripts/run-scenario.sh S05-12` (19 assertions) | 10 to 30 seconds |

Assertion counts follow the scenario headers; recount from the files (the total is 190). A scenario that needs another configuration restarts the application
itself and restores the default runtime (`bash scripts/start.sh --lab`) in its EXIT trap. A scenario that finds its precondition missing exits 2 and asserts
nothing (17 section 8 item 22 notes that `run-scenario.sh all` counts that as FAIL).

Question numbers and topics refer to [13-QUESTIONS.md](13-QUESTIONS.md). Decision numbers refer to [adr/README.md](adr/README.md) and
[22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md). The long explanations live in [04-CONCEPTS.md](04-CONCEPTS.md) and the cheat sheets in
[05-NOTES.md](05-NOTES.md).

## Day 1

### Goal

Feel the cost of coupling: run the legacy engine and the refactored engine against the same requests, see a double charge and a timeout-as-failure, and name
the five outcomes that the refactor introduces. Theme: coupling and the legacy baseline. Scenario S05-06.

### Read

1. Picture: a toy box that knows how to open every toy's lid (the legacy `pay` method) against a box that says "open yourself" (an interface). Read
   [04-CONCEPTS.md](04-CONCEPTS.md) sections "Coupling: the if/else that grows", "An interface is a promise; polymorphism is keeping it", "A payment is a lifecycle,
   and I do not know is a valid answer" and "The double click".
2. Open `src/main/java/com/senior/payplay/legacy/LegacyPaymentProcessor.java` and read the class comment (the ten deliberate defects) and then the `pay` method. Count the
   places that know a vendor by name; count the places that handle a timeout.
3. Read [adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md): why a bad design is kept on purpose.
4. Say aloud, in your own words: why does the same HTTP contract sit on both engines (`core.PaymentFacade`)? What would you lose if the legacy class had its
   own controller?

### Do

Start the LEGACY engine (lab only) and break it:

```bash
# working directory: week-05
bash scripts/start.sh --engine legacy --lab
curl -sS "$BASE/lab/config"; echo
bash scripts/seed.sh
bash scripts/tool.sh duplicates --base "$BASE" --order O1 --count 20 --mode same-key
vendors
```

Then the legacy timeout: a card that the vendor charges but answers late (the default guard of the legacy class is 800 ms):

```bash
bash scripts/seed.sh
pay day1-late-0001 "$(body O1 99900 CARD tok_card_late_001)"
pay day1-late-0002 "$(body O1 99900 CARD tok_card_ok_001)"
vendors
```

Now the refactored engine against the same burst:

```bash
bash scripts/start.sh --lab
bash scripts/seed.sh
bash scripts/tool.sh duplicates --base "$BASE" --order O1 --count 20 --mode same-key
vendors
bash scripts/tool.sh changecost --root .
```

All commands: verify on the Mac (`start.sh` builds on first use; JDK, curl and sed behaviour on macOS).

### Think

1. In the legacy burst, which defect makes 20 identical requests charge 20 times: the missing key, the fresh merchant reference per request, or the missing
   order guard? Which one would still allow a double charge if you fixed only the other two?
2. In the legacy late-card test the first payment is FAILED and the second SUCCEEDED. What does the merchant believe, what does the vendor ledger say, and which
   party can find out?
3. Write the nine-case table (CARD, UPI, WALLET times ok, decline, bad instrument) and say why S05-06 compares status CLASSES instead of exact codes (hint: the
   legacy UPI blocks for up to 2500 ms and answers 201, the refactored one answers 202).
4. `changecost` counts text. Name two ways it can mislead (comments and string literals are counted; fewer lines is not "better").

### Expected (PREDICTED)

- `start.sh` prints one line `started engine=legacy routing=BY_METHOD providers=cardco,upinet,walletly lab=true url=http://127.0.0.1:20501` and `/lab/config` shows
  `"engine":"legacy"`.
- Legacy burst: `requests=20`, `created_201=20` (every request creates and finishes), `replay_200=0`, `conflict_409=0`, `distinct_payment_ids=20`,
  then `result=done`. `vendors` shows cardco with `charges` 20 and `uniqueMerchantRefs` 20 (PREDICTED; the scenario asserts only at least 2). Total moved:
  `20 x 99900 = 1,998,000` minor units.
- Legacy late card: the first answer is `HTTP/1.1 201` with `"status":"FAILED"` and `"failureCode":"provider_timeout"`; the second is `201 SUCCEEDED` (no order
  guard); `vendors` shows cardco `charges` 2 and `uniqueMerchantRefs` 2 for one order.
- Refactored burst: `created_201=1`, `replay_200=19`, `distinct_payment_ids=1`, vendor `charges` 1, `uniqueMerchantRefs` 1.
- `changecost`: `core_provider_mentions=0`, `core_vendor_imports=0`, `legacy_provider_mentions` clearly above 0, `legacy_vendor_imports` above 0, and the
  `provider_*` group with many more files than `legacy_files`. The line and branch counts are REPORT ONLY.

The predictions would be wrong if: the legacy burst shows fewer than 20 charges because the vendor is idempotent by reference (it is not: each request has its own
`LEG-<n>`); the refactored burst shows two charges (then the claim is not atomic, see 17 section 8 item 19 and check C-08); `/lab/config` says `refactored` (the
legacy start failed or the old process still ran: `bash scripts/stop.sh` and start again).

### Self-check

1. List five defects of the legacy engine from memory and the scenario or test that shows each.
2. Which interface lets two engines share one web layer? Which package may not import the legacy package (`ArchitectureRulesTest`)?
3. Why is the refactored engine NOT free: what does it cost (files, indirection) and what justifies it?
4. Say in one breath why a timeout must not be FAILED.

Optional extended exercises (outside the session): `bash scripts/run-scenario.sh S05-06` (restarts twice; ESTIMATE 1 to 3 minutes);
`bash scripts/test.sh --class LegacyPaymentProcessorTest` and `--class LegacyParityTest` (PREDICTED `failures=0 errors=0`; 24 and 2 declared tests; verify on the Mac).

## Day 2

### Goal

Add a provider without touching the orchestration and explain, for each of Strategy, Factory and Adapter, the pain it removes and when you would not use it.
Theme: Strategy, Factory, Adapter. Scenarios S05-01 and S05-02.

### Read

1. Picture: a menu (Strategy), a kitchen door (Factory) and a plug converter (Adapter). Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "Strategy: one job, swappable
   ways", "Factory and registry: who builds the object", "Adapter: a plug converter" and "Template Method: a fixed recipe with blanks".
2. Open `core/method/MethodHandler.java`, `CardHandler.java`, `MethodHandlers.java`; `provider/ProviderFactory.java`, `CardCoBlueprint.java`, `ProviderRegistry.java`;
   `provider/CardCoAdapter.java` and `provider/AbstractProviderAdapter.java`. For each, write one line: the pain it removes.
3. Read [adr/ADR-003-strategy-for-methods-routing-and-fees.md](adr/ADR-003-strategy-for-methods-routing-and-fees.md),
   [adr/ADR-004-factory-and-registry-for-provider-creation.md](adr/ADR-004-factory-and-registry-for-provider-creation.md) and
   [adr/ADR-005-adapter-per-vendor-with-template-method.md](adr/ADR-005-adapter-per-vendor-with-template-method.md).
4. Say aloud the difference between Strategy and State (both swap behaviour): who decides the swap, the caller or the object itself?

### Do

```bash
# working directory: week-05
bash scripts/start.sh --lab
curl -sS "$BASE/api/v1/providers"; echo
reset_lab
pay day2-card-0001 "$(body O1 99900 CARD tok_card_ok_001)"
reset_lab
pay day2-upi-0001 "$(body O1 99900 UPI ok001@payplay)" 3000
reset_lab
pay day2-wal-0001 "$(body O1 99900 WALLET wal_ok_001)"
reset_lab
pay day2-bad-0001 "$(body O1 99900 CARD not-a-token)"
pay day2-zen-0001 "$(body O1 99900 CARD tok_card_ok_001 zenpay)"
```

Then the new provider, without any code change:

```bash
bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay
curl -sS "$BASE/api/v1/providers"; echo
pay day2-zen-0002 "$(body O1 99900 CARD tok_card_ok_001 zenpay)"
vendors
bash scripts/tool.sh changecost --root .
```

And the routing strategies at run time (zenpay still enabled):

```bash
reset_lab
curl -sS -X POST "$BASE/lab/config?routing=LOWEST_FEE"; echo
pay day2-low-0001 "$(body O1 99900 CARD tok_card_ok_001)"
reset_lab
curl -sS -X POST "$BASE/lab/config?routing=BY_METHOD"; echo
pay day2-by-0001 "$(body O1 99900 CARD tok_card_ok_001)"
curl -sS "$BASE/lab/patterns" | head -c 700; echo
```

All commands: verify on the Mac (`curl -X POST` without a body on `/lab`, `head -c`, `sed` on macOS).

### Think

1. Why is the 400 `unsupported_provider` for the hint `zenpay` in the default run the SAME code path as an unknown provider name, and why does it become 201 after the restart
   without any Java change?
2. `LOWEST_FEE` picked zenpay for O1. At what amount would cardco win? Which order of the fixture is below that amount?
3. List every file you would add or touch to add a fifth provider (call it PayRail) and every file you would NOT touch. Where is the one place that still names the providers
   (hint: a script)?
4. Why do adapters translate a vendor's "cannot connect" exception to NOT_PROCESSED but a failed status query to UNKNOWN?

### Expected (PREDICTED)

- Default `GET /api/v1/providers`: `{"items":[` cardco (methods CARD, asynchronous false, fee "2.00 percent of the amount"), upinet (UPI, asynchronous true, "flat 0 minor units"),
  walletly (WALLET, false, "1.00 percent of the amount") `]}`, ascending by name.
- Card: `HTTP/1.1 201`, `"provider":"cardco"`, `"fee":1998`, `"status":"SUCCEEDED"`, `"instrumentMask":"***001"`. UPI with `waitMs=3000`: `201 SUCCEEDED`, `"provider":"upinet"`, `"fee":0`
  after about 200 ms. Wallet: `201 SUCCEEDED`, `"provider":"walletly"`, `"fee":999`, mask `***001`.
- Bad instrument: `HTTP/1.1 400` with `"error":"invalid_instrument"`, and the response body does not contain `not-a-token`.
- Hint `zenpay` in the default run: `400` `unsupported_provider`.
- After the restart: four providers ascending (cardco, upinet, walletly, zenpay); the zenpay payment is `201 SUCCEEDED` with `"provider":"zenpay"` and `"fee":1000`; `vendors` shows zenpay `charges` 1 and cardco 0;
  `changecost` still prints `core_provider_mentions=0` and `core_vendor_imports=0`.
- `LOWEST_FEE`: `"provider":"zenpay"`, `"fee":1000`. `BY_METHOD`: `"provider":"cardco"`, `"fee":1998`. `/lab/patterns` begins with `{"patterns":[{"pattern":"Strategy","classes":[{"class":"com.senior.payplay.core.method.MethodHandler","exists":true}`.

The predictions would be wrong if the component scan did not find `ZenPayBlueprint` (check C-17: the provider list would stay at three), if `start.sh` rejects a provider name it does not know, or
if `/lab/patterns` shows `"exists":false` for a class inside the fat jar (check C-20).

### Self-check

1. Draw the three decorators-and-adapter layers a card payment passes: `MeteredProvider(TimeoutGuardProvider(CardCoAdapter))` and say what each adds.
2. Say what `PaymentService.validate` does instead of `if (method == CARD)`.
3. Name one situation where each of Strategy, Factory and Adapter would be over-engineering ([04-CONCEPTS.md](04-CONCEPTS.md) section "When each pattern does NOT earn its place").
4. Explain why the vendor classes live in `provider.vendor` and why `core` may not import them.

Optional extended exercises: `bash scripts/run-scenario.sh S05-01` and `bash scripts/run-scenario.sh S05-02` (each restarts the application; ESTIMATE 1 to 2 minutes);
`bash scripts/test.sh --class ExtensibilityTest`, `--class ProviderFactoryTest`, `--class RoutingStrategiesTest` (PREDICTED `failures=0 errors=0`; verify on the Mac).

## Day 3

### Goal

Prove that a duplicate payment produces one charge, read a payment's life as an event history, and explain the state table (19 accepted cells of 80) and the three
layers of duplicate defence. Theme: State and idempotency. Scenarios S05-03 and S05-08.

### Read

1. Picture: a traffic light (State) and a cloakroom ticket (idempotency). Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "State: the object behaves according to where it is",
   "Idempotency: the cloakroom ticket", "The order guard: a second defence for a different mistake".
2. Open `domain/state/AbstractPaymentState.java`, `PendingState.java`, `UnknownState.java`, `domain/Payment.java` (`apply`, `addRefund`, `awaitSettled`), `idempotency/IdempotencyRegistry.java`
   and, in `core/PaymentService.java`, the methods `pay`, `createUnderOrderGuard`, `guardOrder`, `refund`. Mark where the claim is completed or abandoned.
3. Read [adr/ADR-007-state-pattern-for-payment-lifecycle.md](adr/ADR-007-state-pattern-for-payment-lifecycle.md) and
   [adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md](adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md).
4. Say aloud: the difference between an idempotency key, a fingerprint and the order guard, each in one sentence.

### Do

Sequential: replay, key reuse, a different key, and the event history.

```bash
# working directory: week-05
bash scripts/start.sh --lab
reset_lab
pay day3-a-0001 "$(body O1 99900 CARD tok_card_ok_001)"
pay day3-a-0001 "$(body O1 99900 CARD tok_card_ok_001)"
pay day3-a-0001 "$(body O1 99900 CARD tok_card_decline_001)"
pay day3-b-0001 "$(body O1 99900 CARD tok_card_ok_001)"
events PAY-000001
curl -sS "$BASE/api/v1/payments?orderId=O1"; echo
```

Concurrent: twenty requests released together, with the same key and then with different keys:

```bash
reset_lab
bash scripts/tool.sh duplicates --base "$BASE" --order O1 --count 20 --mode same-key
vendors
reset_lab
bash scripts/tool.sh duplicates --base "$BASE" --order O1 --count 20 --mode different-keys
vendors
```

Refunds walk the second half of the state table (SUCCEEDED, PARTIALLY_REFUNDED, REFUNDED):

```bash
reset_lab
pay day3-r-0001 "$(body O1 99900 CARD tok_card_ok_001)"
refund() { curl -sS -i -H "Idempotency-Key: $2" -H 'Content-Type: application/json' --data-raw "$3" "$BASE/api/v1/payments/$1/refunds" \
           | sed -n '1p;/^[Ii]dempotent-Replay/p;$p'; echo; }
refund PAY-000001 day3-rf-0001 '{"amount":30000,"reason":"damaged item"}'
refund PAY-000001 day3-rf-0002 '{"amount":70000,"reason":"too much"}'
refund PAY-000001 day3-rf-0003 '{"amount":69900,"reason":"the rest"}'
refund PAY-000001 day3-rf-0004 '{"amount":1,"reason":"one more"}'
refund PAY-000001 day3-rf-0001 '{"amount":30000,"reason":"damaged item"}'
get PAY-000001
vendors
```

All commands: verify on the Mac (concurrency timing, `sed` and `curl -i` output on macOS; check C-08 for the reliability of 20 concurrent requests).

### Think

1. In the five-step conversation, why is the first request `201` and the second `200`? Which header tells a client it was a replay? Why does the replay show the CURRENT state?
2. The third request used the same key with another instrument. Which part of the fingerprint changed, and why is refusing better than silently replaying the first payment?
3. The fourth request (new key, same order) fails although nothing is wrong with it. Which of the three defences answered, and why is its claim abandoned instead of stored?
4. In the different-keys burst, some of the 19 losers see `payment_in_progress` and some `order_already_paid`. Why are both 409, and why can the split change from run to run?
5. Why is the refund id allocated only after the status and amount checks? What would an over-refund of 70000 have burned otherwise?
6. Why does UNKNOWN accept every provider and reconciliation trigger but not `PROVIDER_TIMEOUT`?

### Expected (PREDICTED)

- Sequential: first `HTTP/1.1 201` and a body with `"status":"SUCCEEDED"`, `"provider":"cardco"`, `"fee":1998`; second `HTTP/1.1 200` plus `Idempotent-Replay: true` and the same `paymentId` `PAY-000001`;
  third `HTTP/1.1 422` with `"error":"idempotency_key_reused"`; fourth `HTTP/1.1 409` with `"error":"order_already_paid"`.
- `events PAY-000001`: `{"paymentId":"PAY-000001","items":[` seq 1 `CREATED` to `PENDING` trigger `SENT`, seq 2 `PENDING` to `SUCCEEDED` trigger `PROVIDER_SUCCESS` `]}`; the list for O1 holds one payment.
- Same-key burst: `requests=20`, `created_201=1`, `replay_200=19`, `distinct_payment_ids=1`; `vendors`: cardco `charges` 1, `uniqueMerchantRefs` 1.
- Different-keys burst: `created_201=1`, `conflict_409=19`, `other=0`; cardco `charges` 1.
- Refunds: `201` for `RFD-000001` (payment now `PARTIALLY_REFUNDED`, `refundedAmount` 30000, so 69900 remains); `422` `refund_exceeds_captured`; `201` for `RFD-000002` (payment `REFUNDED`, refunded 99900); `409`
  `invalid_refund_state`; the replay of the first key is `200` with `Idempotent-Replay: true`. `get PAY-000001` shows `REFUNDED`, `refundedAmount` 99900; `vendors` shows cardco `refunds` 2, `refundedTotal` 99900 (the replay did not reach the vendor).

The predictions would be wrong if: the same-key burst shows more than one created request (a broken claim, see `IdempotencyRegistryTest` and check C-08); the 409 split is all one kind in your run (fine: it depends on timing);
`distinct_payment_ids` counts something other than payment ids in the different-keys case (how the tool counts non-payment bodies is UNVERIFIED, verify on the Mac).

### Self-check

1. Write the 19 accepted cells by state from memory (2, 7, 6, 2, 2) and name the test that proves all 80 cells.
2. Say what `abandon` does and what a waiting duplicate receives.
3. Why is a DECLINED payment `201`? Why does a DECLINED or FAILED payment not block a new attempt for the order?
4. Why does `Payment.addRefund` check the amount and apply the transition under one monitor?

Optional extended exercises: `bash scripts/run-scenario.sh S05-03` and `S05-08`; `bash scripts/test.sh --class PaymentStateTableTest` (PREDICTED `tests_run=9 failures=0 errors=0 skipped=0`) and `--class IdempotencyRegistryTest`
(PREDICTED `tests_run=13`); verify on the Mac.

## Day 4

### Goal

Handle the worst answer in payments, "I do not know": produce an UNKNOWN payment, show that a retry and a second provider are both dangerous, and resolve the payment by reconciliation.
Theme: failure, unknown outcomes, failover, reconcile. Scenarios S05-04 and S05-05.

### Read

1. Picture: a locked shop door with a sound behind it. Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "Unknown outcomes and reconciliation" and "Failover: only when nothing was processed".
2. Open `provider/decorator/TimeoutGuardProvider.java`, `provider/AbstractProviderAdapter.java` (the private `failure` method), `provider/vendor/CardCoClient.java` (the `late` and `timeout` behaviours),
   `core/PaymentService.java` (`charge`, `applyOutcome`) and `core/Reconciler.java`.
3. Read [adr/ADR-012-unknown-state-and-reconciliation.md](adr/ADR-012-unknown-state-and-reconciliation.md) and [adr/ADR-013-failover-only-on-not-processed.md](adr/ADR-013-failover-only-on-not-processed.md).
4. Say aloud why NOT_PROCESSED is a fact and UNKNOWN is not; why a failed status query is UNKNOWN, not NOT_PROCESSED.

### Do

Part A, the late card (the vendor charges, then answers after 1500 ms; the default guard is 800 ms):

```bash
# working directory: week-05
bash scripts/start.sh --lab
reset_lab
time pay day4-late-0001 "$(body O1 99900 CARD tok_card_late_001)"
vendors
pay day4-late-0001 "$(body O1 99900 CARD tok_card_late_001)"
pay day4-late-0002 "$(body O1 99900 CARD tok_card_late_001)"
reconcile
get PAY-000001
events PAY-000001
flat | grep -E '^(receipts|bus\.byType)'
```

Part B, the timeout card (the vendor sleeps 5000 ms and never records anything):

```bash
reset_lab
pay day4-to-0001 "$(body O2 250000 CARD tok_card_timeout_001)"
vendors
reconcile
get PAY-000001
```

Part C, failover and fail fast (lab routing is reset by `reset_lab`, so set it after the reset):

```bash
bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay
curl -sS -X POST "$BASE/lab/config?routing=FAILOVER"; echo
curl -sS -X POST "$BASE/lab/vendors/cardco/mode?mode=DOWN"; echo
pay day4-fo-0001 "$(body O1 99900 CARD tok_card_ok_001)"
events PAY-000001
vendors
flat | grep -E 'bus\.byType\.payment\.failover'
reset_lab
curl -sS -X POST "$BASE/lab/config?routing=FAILOVER"; echo
pay day4-fo-0002 "$(body O1 99900 CARD tok_card_late_001)"
vendors
reset_lab
curl -sS -X POST "$BASE/lab/vendors/cardco/mode?mode=DOWN"; echo
pay day4-ff-0001 "$(body O1 99900 CARD tok_card_ok_001)"
```

All commands: verify on the Mac (`time` applied to a shell function, timing tolerances, check C-13).

### Think

1. In part A the gateway answered `202 UNKNOWN` in about 800 ms, yet the vendor holds a charge. List three wrong things the gateway could have done at the 800 ms mark and the loss each would cause.
2. The second request used the SAME key and the third a NEW key. Why do they get different answers, and what does each protect?
3. In part B reconciliation turns the payment into FAILED `not_found_at_provider`. What real-world condition would make that answer wrong, and which setting (`payplay.reconcile.min-age-ms`) and which production practice mitigate it?
4. In part C the failover event is not in `events PAY-000001`. Where is it recorded and why is `SENT` applied only once?
5. With `FAILOVER` and the late card, zenpay would have been tried if UNKNOWN allowed failover. Compute the loss in minor units and in rupees.
6. Part C's last call (BY_METHOD, cardco DOWN) ends FAILED. Why is that safe for the customer, and what should the customer do next?

### Expected (PREDICTED)

- Part A: the first call returns `HTTP/1.1 202` with `"status":"UNKNOWN"` after about 0.8 s (tolerance, check C-13); `vendors`: cardco `charges` 1, `uniqueMerchantRefs` 1. Replay: `HTTP/1.1 200`, `Idempotent-Replay: true`, still UNKNOWN. New key:
  `HTTP/1.1 409` `payment_in_progress`. `reconcile`: `HTTP 200` and a report with `examined` 1, `resolved` 1, `stillUnknown` 0, one item `UNKNOWN` to `SUCCEEDED` with reason `vendor_approved`, `ledgerMismatches` empty. `get`: `SUCCEEDED`.
  `events`: seq 1 `SENT`, seq 2 `PROVIDER_TIMEOUT`, seq 3 `RECONCILED_SUCCESS`. The flat statistics show `receipts.issued=1` and `bus.byType.payment.state_changed=3`.
- Part B: `202 UNKNOWN` after about 0.8 s; `vendors`: cardco `charges` 0; `reconcile`: item `UNKNOWN` to `FAILED`, reason `not_found_at_provider`; `get`: `FAILED`, `failureCode` `not_found_at_provider`.
- Part C: failover call `201 SUCCEEDED` with `"provider":"zenpay"` and `"fee":1998` (the fee of the FIRST candidate, not updated after a failover); `events`: `SENT` then `PROVIDER_SUCCESS`; `vendors`: cardco `charges` 0, zenpay 1;
  `bus.byType.payment.failover=1`. Late card with FAILOVER: `202 UNKNOWN`, cardco `charges` 1, zenpay `charges` 0. BY_METHOD with cardco DOWN: `201` with `"status":"FAILED"` and `"failureCode":"provider_down"`.
- Loss if failover had followed the UNKNOWN: `2 x 99900 = 199800` minor units, INR 1998.00 for one order.

The predictions would be wrong if: part A answers FAILED (a timeout mapped to failure, the legacy flaw); `charges` is 0 for the late card (the vendor then records after sleeping, so the interrupt loses the charge); the new key in part A is accepted (the order guard
ignores UNKNOWN); `resolved` is 0 (the payment is younger than `--min-age-ms`, or the vendor mode is not UP).

### Self-check

1. Fill the table: outcome (APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED, UNKNOWN) against payment next state and whether failover is allowed.
2. Say what `ledgerMismatches` reports and one way it can show a false line (17 section 8 item 16).
3. Why can a refund timeout not be hidden? What does the client get (502 `provider_unavailable`) and why is a retry with the same key safe (17 section 8 item 9)?
4. What are the two limits of reconciliation here (17 section 8 items 4 and 17)?

Optional extended exercises: `bash scripts/run-scenario.sh S05-04` and `bash scripts/run-scenario.sh S05-05` (restarts; ESTIMATE 1 to 3 minutes each);
`bash scripts/test.sh --class FailoverTest` and `--class ReconciliationTest` (PREDICTED `failures=0 errors=0`; 7 and 11 declared tests; verify on the Mac).

## Day 5

### Goal

Turn an asynchronous provider into a safe, bounded experience: see the three shapes of `waitMs`, send signed callbacks by hand (applied, duplicate, ignored, rejected), and show that a failing
listener never breaks a payment. Theme: Observer, Decorator, webhooks, `waitMs`. Scenarios S05-07, S05-09 and S05-10.

### Read

1. Picture: a food-court buzzer (the bounded wait), a doorbell that may ring twice (webhook), a school bell (Observer) and gift wrapping (Decorator). Read [04-CONCEPTS.md](04-CONCEPTS.md) sections
   "Observer: shout it once, whoever cares will listen", "Decorator: wrap it without changing it", "Asynchronous providers, webhooks and the bounded wait" and "Webhooks: at-least-once delivery, signed".
2. Open `observer/PaymentEventBus.java`, `ReceiptListener.java`, `FaultyListener.java`, `core/Transitions.java`, `provider/decorator/MeteredProvider.java`, `provider/vendor/UpiNetGateway.java`,
   `config/InProcessWebhookEmitter.java`, `core/WebhookProcessor.java`, `core/WebhookSigner.java` and `Payment.awaitSettled`. Number the nine checks of `WebhookProcessor.process` in order.
3. Read [adr/ADR-006-decorators-for-timeout-and-metrics.md](adr/ADR-006-decorators-for-timeout-and-metrics.md), [adr/ADR-008-observer-event-bus-with-failure-isolation.md](adr/ADR-008-observer-event-bus-with-failure-isolation.md)
   and [adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md](adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md).
4. Say aloud: why does the handler answer 200 `ignored` for an authentic message it will not apply, and what would a real provider do on a 409?

### Do

Part A, the bounded wait (UPI `slow` confirms after 1500 ms):

```bash
# working directory: week-05
bash scripts/start.sh --lab
reset_lab
pay day5-u1-0001 "$(body O1 99900 UPI slow001@payplay)"
bash scripts/tool.sh timeline --base "$BASE" --payment-id PAY-000001
reset_lab
pay day5-u2-0001 "$(body O1 99900 UPI slow001@payplay)" 300
sleep 2
get PAY-000001
reset_lab
time pay day5-u3-0001 "$(body O1 99900 UPI slow001@payplay)" 3000
```

Part B, signed callbacks by hand. `never001@payplay` records the success at the vendor but never calls back, so the payment stays PENDING and YOU play the provider. The tool reads the secret from a file; the secret is never on a command line:

```bash
reset_lab
pay day5-n-0001 "$(body O1 99900 UPI never001@payplay)"
get PAY-000001
WH="bash scripts/tool.sh webhook --base $BASE --merchant-ref PAY-000001 --secret-file .run/webhook-secret"
$WH --provider upinet --event payment.succeeded --event-id evt-manual-0001
$WH --provider upinet --event payment.succeeded --event-id evt-manual-0001
$WH --provider upinet --event payment.failed    --event-id evt-manual-0002
$WH --provider walletly --event payment.succeeded --event-id evt-manual-0003
$WH --provider zenpay --event payment.succeeded --event-id evt-manual-0004
bash scripts/tool.sh webhook --base "$BASE" --provider upinet --merchant-ref PAY-000001 --event payment.succeeded --event-id evt-manual-0005 --bad-signature
events PAY-000001
flat | grep -E '^(webhooks|receipts)\.'
```

Part C, a lost callback resolved by reconciliation, and the observer isolation:

```bash
reset_lab
pay day5-n-0002 "$(body O1 99900 UPI never001@payplay)"
reconcile
reset_lab
curl -sS -X POST "$BASE/lab/listeners/faulty?enabled=true"; echo
pay day5-f-0001 "$(body O1 99900 CARD tok_card_ok_001)"
flat | grep -E '^(bus\.|receipts\.)'
curl -sS -X POST "$BASE/lab/listeners/faulty?enabled=false"; echo
flat | grep -E '^providers\.'
```

All commands: verify on the Mac (timing, `sleep`, the flat key names under `providers.` are UNVERIFIED, the tool's output format, check C-07 for the JDK `HttpClient`).

### Think

1. Predict, before running, what each of the six webhook calls answers and what the payment status is after each one.
2. The second call repeated the same event id. Which check caught it, and what does the set of seen ids cost in memory (17 section 8 item 3)?
3. The third call was a late `payment.failed`. Why is `illegal_transition` answered with 200, not 409?
4. The `walletly` call was signed correctly. Why was it not applied? And why is the `zenpay` call a 404 in the default run?
5. With `waitMs=300` the answer was `202 PENDING` and the payment became SUCCEEDED later. Was anything wrong? What did the request thread cost during the 300 ms?
6. With the faulty listener on, the payment still succeeded. Which counter proves a listener failed? Which defect remains even with this isolation (17 section 8 item 11)?
7. The metered decorator is outermost. What does a timed-out call look like in the provider counters, and why?

### Expected (PREDICTED)

- Part A, no wait: `HTTP/1.1 202` `PENDING`; `timeline` prints `first_status=PENDING`, `final_status=SUCCEEDED`, a `polls` value near 30 (about 1500 ms at a 50 ms interval, ILLUSTRATIVE), `elapsed_ms` near 1500, then `result=done`. `waitMs=300`: `202 PENDING` after about 0.3 s;
  after 2 s `get` shows `SUCCEEDED`. `waitMs=3000`: `201 SUCCEEDED` after about 1.5 s (`time` real value near 1.5 s).
- Part B: `get` shows `PENDING`. Webhook 1: `http_status=200`, `result=applied` (status becomes SUCCEEDED, receipt `RCT-000001` issued). Webhook 2: `http_status=200`, `result=duplicate`. Webhook 3: `http_status=200`, `result=ignored`, `reason=illegal_transition` (status stays SUCCEEDED).
  Webhook 4 (provider `walletly`): `result=ignored`, `reason=provider_mismatch`. Webhook 5 (provider `zenpay`, not enabled): `http_status=404` (`unknown_provider`). Bad signature: `http_status=401` (`webhook_signature_invalid`) and the event id is NOT consumed.
  `events`: seq 1 `SENT`, seq 2 `PROVIDER_SUCCESS` (detail starts with `webhook evt-manual-0001`). Flat statistics: `webhooks.applied=1`, `webhooks.rejected=2` (the 404 and the 401; counted from the HTTP answers), `receipts.issued=1`. The tool prints the first `result=` line as the webhook's own result and `result=done` last.
- Part C: `reconcile` resolves the lost callback: item `PENDING` to `SUCCEEDED` with reason `vendor_approved`. With the faulty listener: `201 SUCCEEDED`; `bus.listenerFailures=3` (PREDICTED: three published events, one failure each), `bus.byType.payment.created=1`, `bus.byType.payment.state_changed=2`, `receipts.issued=1` (the other listeners still worked).
  The `providers.` lines show counters per provider and operation, for cardco at least one `charge` call approved (exact key spelling UNVERIFIED).

The predictions would be wrong if: the first webhook is `ignored` `already_applied` (the in-process confirmation already decided the payment: you used `ok001@payplay` instead of `never001@payplay`); a signed call answers 401 (the secret file belongs to an earlier start: restart, or the tool read another
file); the `bus.listenerFailures` count differs (the number of listeners that throw, or events published, differs from the model).

### Self-check

1. List the nine webhook checks in order and the answer of each.
2. Explain `waitMs` in one breath including its upper bound and its cost (Little's law with your own rate).
3. Why is the receipt exactly once even when a webhook, a reconciliation and a duplicate all reach SUCCEEDED?
4. Name two limits of the event bus and two limits of the webhook design (17 section 8 items 3 and 11).

Optional extended exercises: `bash scripts/run-scenario.sh S05-07`, `S05-09`, `S05-10`; `bash scripts/test.sh --class WebhookTest`, `--class AsyncConfirmationTest`, `--class ListenersTest`, `--class PaymentEventBusTest` (PREDICTED `failures=0 errors=0`; 12, 6, 11 and 8 declared tests; verify on the Mac).

## Day 6

### Goal

Show that the architecture is enforced, not promised: run the architecture rules, read the change-cost numbers honestly, rehearse the hostile-input cases, and defend one decision with a measurable reversal trigger. Theme: architecture rules,
change cost and defence. Scenarios S05-11 and S05-12.

### Read

1. Picture: building rules with an inspector who reads blueprints (`ArchitectureRulesTest`). Read [04-CONCEPTS.md](04-CONCEPTS.md) sections "SOLID mapped to real classes (with the honest gaps)", "GRASP mapped to real classes", "Dependency Inversion as an executable rule", "Change cost: the reason for all of it"
   and "When each pattern does NOT earn its place".
2. Open `src/test/java/com/senior/payplay/ArchitectureRulesTest.java` and `config/PatternCatalog.java`. Then read [adr/README.md](adr/README.md), [adr/ADR-010-dependency-inversion-ports-and-architecture-test.md](adr/ADR-010-dependency-inversion-ports-and-architecture-test.md) and
   [adr/ADR-016-loopback-secrets-and-lab-endpoints.md](adr/ADR-016-loopback-secrets-and-lab-endpoints.md). Skim [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) and [12-SECURITY.md](12-SECURITY.md).
3. Read the numbered list in [17-VERIFICATION.md](17-VERIFICATION.md) section 8 (27 items, 26 OPEN, 1 FIXED). Pick six and say, for each, who is hurt and what you would do.
4. Say aloud, for two patterns, the smallest trigger that would justify them and what you would do instead today.

### Do

```bash
# working directory: week-05
bash scripts/start.sh --lab
curl -sS "$BASE/lab/patterns" | head -c 1500; echo
bash scripts/test.sh --class ArchitectureRulesTest
bash scripts/tool.sh changecost --root .
```

Six hostile inputs by hand (S05-12 runs twelve). Each must answer in the contract body, with no stack trace and no class name:

```bash
H='Content-Type: application/json'
G="$(body O1 99900 CARD tok_card_ok_001)"
curl -sS -i -H 'Idempotency-Key: short' -H "$H" --data-raw "$G" "$BASE/api/v1/payments" | sed -n '1p;$p'; echo
curl -sS -i -H 'Idempotency-Key: day6-hostile-01' -H "$H" --data-raw "$G" "$BASE/api/v1/payments?waitMs=6000" | sed -n '1p;$p'; echo
curl -sS -i -H 'Idempotency-Key: day6-hostile-02' -H "$H" --data-raw '{"orderId":' "$BASE/api/v1/payments" | sed -n '1p;$p'; echo
curl -sS -i -H 'Idempotency-Key: day6-hostile-03' -H 'Content-Type: text/plain' --data-raw "$G" "$BASE/api/v1/payments" | sed -n '1p;$p'; echo
curl -sS -i -H 'Idempotency-Key: day6-hostile-04' -H "$H" --data-raw "$(body O1 99900 CARD 4111111111111111)" "$BASE/api/v1/payments" | sed -n '1p;$p'; echo
curl -sS -i -X POST -H 'Idempotency-Key: day6-hostile-05' -H "$H" -H 'Transfer-Encoding: chunked' --data-raw "$G" "$BASE/api/v1/payments" | sed -n '1p;$p'; echo
```

(The 16-digit string is an invented test number, not a real card; it exists only to prove that a PAN-like value is rejected and never echoed.) Optional and reversible experiment: add the single line
`import com.senior.payplay.provider.vendor.CardCoClient;` to any file in `src/main/java/com/senior/payplay/core`, run `bash scripts/test.sh --class ArchitectureRulesTest`, read the failure, and REMOVE the line again. Never leave the edit in place.

All commands: verify on the Mac (macOS curl and chunked uploads, C-15 for the 411 behaviour, C-20 for `/lab/patterns` inside the fat jar).

### Think

1. For each row of the SOLID table in [04-CONCEPTS.md](04-CONCEPTS.md), name the gap and say whether you would close it. Which gap is only a convenience copy (`start.sh` provider names)?
2. `core_provider_mentions=0` is a statement about the core. What does it NOT say about the whole system? Why does the refactored side have more files and more lines in total, and is that a failure?
3. The rules test is a text scan. Name one violation it cannot see (reflection) and one it deliberately allows (the `provider` and `provider.vendor` cycle, 17 section 8 item 25).
4. Pick one decision (idempotency in memory, failover only on NOT_PROCESSED, the lab-only legacy engine, the synchronous event bus). Write its context, decision, consequences and a MEASURABLE reversal trigger (for example "move to a durable store when we run more than one instance").
5. Which of the 27 items would you fix first in a real product, and which would you refuse to fix because it is a teaching artefact?

### Expected (PREDICTED)

- `/lab/patterns` lists 11 groups (Strategy, Factory, Adapter, Decorator, Observer, Builder, State, Template Method, Dependency Inversion, SOLID, GRASP), each class with `"exists":true`.
- `test.sh` prints `tests_run=7 failures=0 errors=0 skipped=0` for `ArchitectureRulesTest` (7 declared tests, PREDICTED; verify on the Mac).
- `changecost`: as on Day 1 and Day 2: `core_provider_mentions=0`, `core_vendor_imports=0`; `legacy_*` values above 0; line and branch counts REPORT ONLY.
- Hostile inputs, in order: `400` `invalid_idempotency_key`; `400` `invalid_wait`; `400` `malformed_json`; `415` `unsupported_media_type`; `400` `invalid_instrument` with no sign of the 16 digits in the body; `411` `length_required` for the chunked request (the size and media filters answer before any token or JSON check;
  an unexpected extra code such as `request_error` would be 17 section 8 item 15). Every body has exactly `status`, `error` and `message`.
- With the experimental import added, the rules test fails naming the file and line (`refers to provider.vendor`); after removal it passes again.

The predictions would be wrong if: the chunked request is answered by the container (a different body, 17 section 8 item 15 and C-15); the rules test passes with the forbidden import (the extractor or the working directory is wrong: the first test of the class guards against a vacuous pass, so it would fail first).

### Self-check

1. Say what `ArchitectureRulesTest` enforces in five rules and one thing it cannot enforce.
2. Give two examples where a pattern in this project is not justified for its size and the trigger that would justify it.
3. Defend one ADR in five minutes aloud with a timer and a reversal trigger.
4. State the honest gaps: 27 items, 26 OPEN, 1 FIXED; what OPEN means (a known limit, not necessarily a defect to fix in a teaching lab).

Optional extended exercises: `bash scripts/run-scenario.sh S05-11` and `S05-12`; `bash scripts/test.sh --class PatternCatalogTest` and `--class InputHardeningTest` (PREDICTED `failures=0 errors=0`; 3 and 11 declared tests; verify on the Mac).

## Revision day (optional)

A full review session without new material. Allow 2 to 3 hours; none of it is part of the six sessions.

1. Re-run the safety properties end to end with the scripts (each restarts the application as needed):

```bash
# working directory: week-05
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh all
```

PREDICTED: a table of PASS, FAIL and SKIPPED and a final line `passed=12 failed=0 skipped=0 total=12`. A FAIL is information, not a mistake of yours: read the result file under `.run/results/` and the scenario header's diagnostic hypotheses. A scenario that exits 2 (precondition missing) is counted as FAIL by `all`
(17 section 8 item 22). `all` can take 15 to 30 minutes on a first run (ESTIMATE); it starts the default runtime before each scenario and stops everything at the end.

2. Run the whole test suite once: `bash scripts/test.sh`. PREDICTED line: `tests_run=479 failures=0 errors=0 skipped=2` (ESTIMATE: 437 declared test methods; the 14 provider contract tests run once per adapter, so the 115 declared provider tests execute as 157, which is 437 minus 115 plus 157; two UPI contract tests skip by design,
17 section 8 item 21; recount in [10-TESTING.md](10-TESTING.md)). Never claim a number you did not see.
3. Re-answer all questions of [13-QUESTIONS.md](13-QUESTIONS.md) aloud with a timer: 2 minutes for debugging, 3 for design, 5 for coding on paper, 2 for scenario questions.
4. Walk the review exercises of [15-LEADERSHIP.md](15-LEADERSHIP.md) and find, without reading the answers, the defect in each fragment.
5. Pick six items from the honest-gaps list of [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) and explain them to someone who has not seen the project.
6. Redraw from memory: the state table (19 of 80), the five outcomes against failover, the nine webhook checks, the three duplicate defences.
7. Fill any blank measurement table of [11-PERFORMANCE.md](11-PERFORMANCE.md) with your own numbers, or write "not run".
8. Cleanup (DESTRUCTIVE, optional, only when you are finished): `bash scripts/stop.sh`, then `bash scripts/reset.sh --yes` deletes `.run/` (the per-start webhook secret, the admin token, logs and results go with it); sources and `target/` stay.

## Mastery rubric

Score yourself honestly after each day and again after the revision day: 0 (cannot), 1 (with notes), 2 (without notes and with an example), 3 (can teach it and name the failure mode and the cost). A day is mastered only when every row is 2 or more and the evidence column is something you produced, not something you read.
Evidence is your own notes or your own observed command output, never the predictions in this file.

| Skill | Day | Evidence you must hold | 0-3 |
|---|---|---|---|
| Explain coupling and show its cost with the legacy engine | 1 | Your notebook lines with the legacy burst and late-card observations (or "not run") | |
| Name the legacy engine's defects and the test or scenario that shows each | 1 | Your list of five or more with a pointer for each | |
| Explain Strategy, Factory and Adapter, each with its pain and when NOT to use it | 2 | Your three one-line pains and three limits | |
| List the touch list for adding a provider and show `core_provider_mentions` | 2 | Your PayRail file list and your `changecost` output (or "not run") | |
| Explain Template Method and why NOT_PROCESSED differs from UNKNOWN in the adapter | 2 | Your two-column table (charge versus status query) | |
| Draw the state table from memory (19 of 80) | 3 | Your drawing compared with `PaymentStateTableTest` | |
| Explain key, fingerprint and order guard and what each protects | 3 | Your three sentences and your burst outputs (or "not run") | |
| Walk refunds: cumulative guard, replay, REFUNDED terminal | 3 | Your refund table with ids and statuses | |
| Handle UNKNOWN: replay, order guard, no blind retry | 4 | Your answers to the six Think questions | |
| State the failover rule and prove it with the late card | 4 | Your outcome table and the `charges` numbers (or "not run") | |
| Run and explain reconciliation and `ledgerMismatches`, with its limits | 4 | Your reconcile output and the items 4, 16, 17 explanation | |
| List the nine webhook checks and their answers | 5 | Your numbered list compared with `WebhookProcessor` | |
| Explain `waitMs` with Little's law and its bound | 5 | Your arithmetic with an assumed rate, every cell labelled ILLUSTRATIVE | |
| Explain Observer failure isolation and its limit (a slow listener) | 5 | Your listenerFailures observation (or "not run") and the item 11 note | |
| Explain the decorator order and what each layer adds | 5 | Your layer diagram and the counter reasoning | |
| Map SOLID and GRASP to real classes, including the honest gaps | 6 | Your table with one gap per principle | |
| Explain Dependency Inversion as an executable rule and its limits | 6 | Your five rules and the cycle caveat | |
| Read `changecost` honestly (indicative, not a quality metric) | 6 | Your list of what the numbers do and do not say | |
| Defend one ADR in five minutes with a measurable reversal trigger | 6 | A timed spoken defence | |
| State the honest gaps: 27 items, 26 OPEN and 1 FIXED, and what each status means | 6 | Six items explained | |

Total possible: 20 skills times 3 = 60. Under 32 means repeat the days that scored low before moving on; 32 to 47 means revisit the weak rows; 48 or more means ready for the mock interview. These thresholds are ESTIMATES of a study plan, not a certification, and generating this document counts for none of it.

