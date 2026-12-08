# Source listing C - scripts and scenarios

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-05` (run from the repository root).

Every shell script, scenario script and scenario fixture.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `scenarios/S05-01.sh` | 108 | `a8c081fd9015baa2fb3c0e7978604c0f4fe31277cf4817e9d06dd880ad1889a8` |
| 2 | `scenarios/S05-02.sh` | 148 | `db8d3fa315cbfb0fc9964724dc622fda51294ca2ef06d928498d2ee58c1afdbc` |
| 3 | `scenarios/S05-03.sh` | 119 | `e261da800f6c45b4d64de4749aad1cd1fe358756bcf69d2c8f10d1f92e57ad1b` |
| 4 | `scenarios/S05-04.sh` | 139 | `0b410d72ff3f64ac87889aba67a52a0b3dfed426a92b154161b150d4f6f0dd52` |
| 5 | `scenarios/S05-05.sh` | 141 | `10a866c4ff4b88e7fa1a9a105611d8e29a727c9ede569f35c5bf147d9b7e0331` |
| 6 | `scenarios/S05-06.sh` | 149 | `989bd9dba9a517258932dd1fa769ebd84775e1a4045d1ea8dd99e7196f435706` |
| 7 | `scenarios/S05-07.sh` | 171 | `be43b70c2f0b944e79a5ca19a789843708c2b930d27563a2184751d25377f040` |
| 8 | `scenarios/S05-08.sh` | 135 | `91fc4a25dee2aed94a3ccf05c6d2033c6ca7faa31088494d289fe97fe9868643` |
| 9 | `scenarios/S05-09.sh` | 155 | `dba5d121c9302a28a45c69c43e349a42a33ca5905bfbd4e93818d4890f27be94` |
| 10 | `scenarios/S05-10.sh` | 136 | `4b59b51497b387f45280ebab666fb8e0ef62435f35e37e647afbd2f6528b833b` |
| 11 | `scenarios/S05-11.sh` | 99 | `022aad04ffbb3aa1ab247f8f6056fee5cbb8ad9a34202bce0da0c7e8caae0ff9` |
| 12 | `scenarios/S05-12.sh` | 161 | `6a4dd3303c96219022c1b65ea15a2d231912467c4d0f8e980fca92a621241f08` |
| 13 | `scripts/build.sh` | 42 | `f591066fe891479c707543b3f1f95049a29dc02dc02de2264a946240469efa5a` |
| 14 | `scripts/health.sh` | 48 | `faf8e6f60708c11f7590ea4987e0ed5451c7b8862b3a79e11928f07b97245825` |
| 15 | `scripts/lib.sh` | 939 | `1f1dba9ef608d4c87731af2b981e211f29017fb0b4b5d0bf5cc403437b5d5ee1` |
| 16 | `scripts/reset.sh` | 41 | `9e721ec0d50a937c4f88fef1420b1888718cd4d20a073eb8f3dd60dbd2cf9e42` |
| 17 | `scripts/run-scenario.sh` | 159 | `07b4d0e8be1103ababdfb89a8b516f4651567fe864229ab72ca2fe7a1acae575` |
| 18 | `scripts/seed.sh` | 33 | `5617e412d7e7e9ef108a8b787583809c3fd8b7006fbe555c399905c8cf7eebf2` |
| 19 | `scripts/start.sh` | 244 | `686cfa384f8f5d22aabeccbce592676d15a0676f99753ec5b172c853bc58c2d5` |
| 20 | `scripts/stop.sh` | 23 | `03bbe5e871f1f2eb6a536f81f09a740acaa0dfc642d980678ab7d94471482d39` |
| 21 | `scripts/test.sh` | 80 | `81d390b905235171302a50ecea2ef733121bf5f9f19ef57909fa57c027882bea` |
| 22 | `scripts/tool.sh` | 23 | `65d20e6518a1201d329c3880feaf1ec809dbafad0d0adf72840085d3fdc50186` |

## `scenarios/S05-01.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-01
# Title            : Add a provider without changing the orchestration
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : The shop wants a fourth payment provider (ZenPay) because it is cheaper for cards. In a gateway built on if/else the new
#                    vendor means edits inside the payment code (and a new chance to break CardCo, UpiNet and Walletly). With Factory + registry +
#                    Adapter the new provider is one new blueprint class and one name in a configuration list; the orchestration core is not
#                    touched. This scenario proves it from the outside: the provider appears only when enabled, it takes a real payment, and a
#                    static scan finds no provider name and no vendor import in the core package (Open/Closed, Dependency Inversion).
# Prerequisites    : Java 21, Maven (first build), curl, port 20501 free. The scenario RESTARTS the application itself, twice
#                    (bash scripts/start.sh --lab, then bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay) and restores the
#                    default runtime (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-01   or   bash scenarios/S05-01.sh)
# Commands         : restart_runtime --lab ; lab_reset ; GET /api/v1/providers ; POST /api/v1/payments (O1, CARD, hint zenpay) ;
#                    restart_runtime --lab --providers cardco,upinet,walletly,zenpay ; lab_reset ; GET /api/v1/providers ;
#                    POST /api/v1/payments (O1, CARD, tok_card_ok_001, hint zenpay) ; GET /lab/vendors (zenpay charges) ;
#                    run_tool changecost --root .   (static text scan of src/main/java, no running application needed)
# Configuration key to change : payplay.providers.enabled (start.sh --providers a,b,c); the Open/Closed seam is the ProviderBlueprint
#                    interface (one @Component per provider, discovered by component scan, selected by name in ProviderFactory).
# Assertions       : 11 fixed assertions: default runtime: provider list has 3 names (1), a zenpay hint answers 400 with error code
#                    unsupported_provider (2); with zenpay enabled: provider list has 4 names (1) and contains zenpay (1), the payment answers 201
#                    with status SUCCEEDED and provider zenpay (3), the zenpay vendor ledger shows 1 charge (1); changecost: core_provider_mentions
#                    0 and core_vendor_imports 0 (2).
# Predicted outcome (PREDICTED, not measured): default: names cardco, upinet, walletly; the hint is rejected 400 unsupported_provider before any
#                    side effect. Enabled: four names; the card payment is routed to zenpay by the hint, approved at once (201 SUCCEEDED), zenpay
#                    charges=1; the core scan prints core_provider_mentions=0 and core_vendor_imports=0 because the core only knows the ports.
# Diagnostic hypotheses: 3 names with zenpay enabled means start.sh did not pass --providers (check .run/providers); 422 provider_not_capable means
#                    the ZenPay blueprint does not declare CARD; core_provider_mentions > 0 names a provider in a core class (a leak of vendor
#                    knowledge into the orchestration: look for the name in src/main/java/com/senior/payplay/core); zenpay charges=0 with status
#                    SUCCEEDED means the payment went to another provider (the hint was not honoured by routing).
# Fix              : keep provider-specific code in one adapter plus one blueprint per provider, let the core depend on ChargePort/RefundPort/
#                    StatusPort only, and select providers by configuration name through the factory.
# Rollback         : bash scripts/start.sh --lab  (the default runtime without zenpay).
# Cleanup          : the trap kills background jobs and restores the default runtime (restore_default_runtime). Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 3 minutes (two application starts, a first build when target/ is missing).
# Production adaptation: register providers through a plugin or service-loader mechanism with a contract test every adapter must pass, enable a new
#                    provider per merchant or per percentage of traffic, and keep the vendor SDK dependency inside the adapter module.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
OUT="$(result_file S05-01)"
status=0
# count_of <text> <fixed string>: number of occurrences, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
{
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs
    # subshell: restore_default_runtime may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-01 add a provider without changing the orchestration =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: default runtime (cardco, upinet, walletly) --"
  RESTARTED=1
  restart_runtime --lab || { echo "restart_runtime --lab failed"; exit 1; }
  refresh_urls
  lab_reset || { echo "lab reset failed"; exit 1; }
  http_call GET "$BASE_URL/api/v1/providers"
  D_COUNT="$(count_of "$HTTP_BODY" '"name"')"
  echo "default providers ($D_COUNT): $HTTP_BODY"
  pay "$(idem_key s0501 1)" "$(pay_json O1 99900 CARD tok_card_ok_001 zenpay)"
  H_CODE="$HTTP_CODE"; H_ERR="$(json_val "$HTTP_BODY" error)"
  echo "payment with hint zenpay while zenpay is not enabled: HTTP $H_CODE error=${H_ERR:-?}"

  echo
  echo "-- step 2: restart with zenpay enabled (only the configuration changed, no code) --"
  restart_runtime --lab --providers cardco,upinet,walletly,zenpay || { echo "restart with zenpay failed"; exit 1; }
  refresh_urls
  lab_reset || { echo "lab reset failed"; exit 1; }
  http_call GET "$BASE_URL/api/v1/providers"
  E_COUNT="$(count_of "$HTTP_BODY" '"name"')"
  E_BODY="$HTTP_BODY"
  echo "providers with zenpay enabled ($E_COUNT): $E_BODY"
  pay "$(idem_key s0501 2)" "$(pay_json O1 99900 CARD tok_card_ok_001 zenpay)"
  P_CODE="$HTTP_CODE"; P_BODY="$HTTP_BODY"
  echo "payment of O1 with hint zenpay: HTTP $P_CODE $P_BODY"
  Z_CHARGES="$(vendor_stat zenpay charges || true)"
  echo "zenpay vendor ledger: charges=${Z_CHARGES:-?}"

  echo
  echo "-- step 3: change cost, static scan of the sources (the core must not know any provider) --"
  COST="$(run_tool changecost --root .)" || true
  echo "$COST"

  echo
  echo "== Assertions =="
  assert_eq "default runtime: the provider list has 3 names" "3" "$D_COUNT"
  assert_eq "default runtime: a zenpay hint answers 400" "400" "$H_CODE"
  assert_eq "default runtime: error code of the zenpay hint" "unsupported_provider" "$H_ERR"
  assert_eq "zenpay enabled: the provider list has 4 names" "4" "$E_COUNT"
  assert_contains "zenpay enabled: zenpay is in the provider list" "$E_BODY" '"zenpay"'
  assert_eq "zenpay enabled: the payment answers 201" "201" "$P_CODE"
  assert_eq "zenpay enabled: payment status" "SUCCEEDED" "$(json_val "$P_BODY" status)"
  assert_eq "zenpay enabled: payment provider" "zenpay" "$(json_val "$P_BODY" provider)"
  assert_eq "zenpay enabled: the zenpay vendor ledger shows 1 charge" "1" "$Z_CHARGES"
  assert_eq "changecost: the core mentions no provider name" "0" "$(kv "$COST" core_provider_mentions)"
  assert_eq "changecost: the core imports nothing from provider.vendor" "0" "$(kv "$COST" core_vendor_imports)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-02.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-02
# Title            : Strategy: payment method handlers, routing and fee strategies
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A shop that sells with cards, UPI and wallets needs three different input rules, three different fee policies and, as soon as a
#                    second card provider exists, a rule for which one gets the payment (cheapest, first by name, or the next one when the first
#                    is down). Written as nested if/else these rules grow into one unreadable method. As Strategy objects (MethodHandler,
#                    FeePolicy, RoutingStrategy) each rule is small, testable, and replaceable at run time: operations can switch the routing
#                    mode without a deploy. This scenario drives the strategies through the public API and the lab config switch.
# Prerequisites    : The application is running in its default mode with lab endpoints and WITHOUT zenpay: bash scripts/start.sh --lab
#                    Java 21 (lab tools), curl, port 20501 free. Part B RESTARTS the application with zenpay
#                    (bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay) and restores the default runtime in the EXIT trap.
#                    Not reachable, lab mode off, legacy engine or zenpay already enabled: exit status 2 with the start command.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-02   or   bash scenarios/S05-02.sh)
# Commands         : lab_reset before every payment ; POST /api/v1/payments for CARD tok_card_ok_001, UPI ok001@payplay (query waitMs=3000) and
#                    WALLET wal_ok_001 on order O1 ; three invalid instruments ; set_routing LOWEST_FEE (POST /lab/config?routing=) ;
#                    restart_runtime --lab --providers cardco,upinet,walletly,zenpay ; set_routing BY_METHOD|FAILOVER|LOWEST_FEE with and without
#                    the provider hint
# Configuration key to change : POST /lab/config?routing=BY_METHOD|FAILOVER|LOWEST_FEE (run time), payplay.routing (start), payplay.providers.enabled,
#                    the fee policies FlatFee/PercentFee in the provider blueprints, the instrument grammar in the three MethodHandler classes.
# Assertions       : 18 fixed assertions: part A: CARD, UPI, WALLET each answer 201 SUCCEEDED (3), are routed to cardco, upinet, walletly (3) and
#                    carry the fees 1998, 0, 999 (3); the three invalid instruments answer 400 invalid_instrument (3); LOWEST_FEE without zenpay
#                    still picks cardco (1); part B: LOWEST_FEE picks zenpay (1), BY_METHOD picks cardco (1), a hint wins in LOWEST_FEE (cardco),
#                    BY_METHOD (zenpay) and FAILOVER (zenpay) (3).
# Predicted outcome (PREDICTED, not measured): fees on O1 = 99900: cardco 2% = 1998, upinet flat 0, walletly 1% = 999. UPI is asynchronous: the
#                    confirmation arrives after 200 ms and waitMs=3000 holds the request until then, so it answers 201 SUCCEEDED. With zenpay
#                    enabled the CARD fee of zenpay is flat 1000 which beats 1998, so LOWEST_FEE picks zenpay; BY_METHOD keeps the first capable
#                    provider by name (cardco); a hint always routes to that provider alone.
# Diagnostic hypotheses: a wrong fee names the wrong FeePolicy in the blueprint (integer arithmetic, rounded down); 202 PENDING for the UPI payment
#                    means waitMs was ignored or the confirmation (webhook emitter) did not arrive; LOWEST_FEE choosing cardco with zenpay enabled
#                    means the strategy compares the wrong amount or ignores the registry; a hint that loses in one mode means that strategy forgot
#                    the hint rule; invalid_instrument missing means a MethodHandler accepts a grammar that is too wide.
# Fix              : one small class per rule behind an interface, a registry that the strategy asks, and a switch that changes the strategy
#                    object (not an if inside the orchestration).
# Rollback         : bash scripts/start.sh --lab  (default runtime); POST /lab/reset puts the routing mode back to BY_METHOD.
# Cleanup          : the trap kills background jobs and restores the default runtime after part B. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 2 minutes (one application start, a few short requests; the UPI wait is about 0.3 s).
# Production adaptation: drive the routing mode from a feature flag per merchant, add success-rate and latency to the routing inputs, and keep
#                    every strategy covered by a table-driven test so that a new fee schedule cannot silently change money.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
refresh_urls
if ! wait_ready 10; then
  echo "S05-02 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
case ",$PROVIDERS," in
  *,zenpay,*)
    echo "S05-02 precondition failed: zenpay is already enabled (providers: $PROVIDERS); part A needs the default provider list." >&2
    echo "  restart with:  bash scripts/start.sh --lab      then run this scenario again" >&2
    exit 2
    ;;
esac
OUT="$(result_file S05-02)"
status=0
# probe_provider <mode> <n> [hint]: reset, switch the routing mode, pay O1 by card, print the provider that got the payment.
# It runs in a command substitution, so a failed step simply prints nothing and the assertion on the empty value fails.
# (pay_wait, used for the UPI payment below, is the helper of scripts/lib.sh.)
probe_provider() {
  lab_reset >/dev/null || return 1
  set_routing "$1" >/dev/null || return 1
  pay "$(idem_key s0502 "$2")" "$(pay_json O1 99900 CARD tok_card_ok_001 "${3:-}")"
  json_val "$HTTP_BODY" provider
}
{
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs
    # subshell: restore_default_runtime / lab_reset may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then
      ( restore_default_runtime ) >/dev/null 2>&1 || true
    else
      # no restart yet: a failure in part A must not leave the routing mode on LOWEST_FEE in the default runtime
      ( lab_reset ) >/dev/null 2>&1 || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-02 strategy: method handlers, routing and fee strategies =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- part A: the three payment methods (default providers) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0502 1)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  C_CODE="$HTTP_CODE"; C_BODY="$HTTP_BODY"
  echo "CARD   : HTTP $C_CODE $C_BODY"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay_wait "$(idem_key s0502 2)" "$(pay_json O1 99900 UPI ok001@payplay)" 3000
  U_CODE="$HTTP_CODE"; U_BODY="$HTTP_BODY"
  echo "UPI    : HTTP $U_CODE $U_BODY"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0502 3)" "$(pay_json O1 99900 WALLET wal_ok_001)"
  W_CODE="$HTTP_CODE"; W_BODY="$HTTP_BODY"
  echo "WALLET : HTTP $W_CODE $W_BODY"
  echo "invalid instruments (validation happens before any provider is called):"
  pay "$(idem_key s0502 4)" "$(pay_json O1 99900 CARD not-a-card)"
  IC="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  pay "$(idem_key s0502 5)" "$(pay_json O1 99900 UPI not-a-upi-address)"
  IU="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  pay "$(idem_key s0502 6)" "$(pay_json O1 99900 WALLET x)"
  IW="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  echo "  CARD: $IC   UPI: $IU   WALLET: $IW"
  A_LOW="$(probe_provider LOWEST_FEE 7 || true)"
  echo "LOWEST_FEE without zenpay: provider ${A_LOW:-?}"

  echo
  echo "-- part B: restart with zenpay enabled, routing strategies --"
  RESTARTED=1
  restart_runtime --lab --providers cardco,upinet,walletly,zenpay || { echo "restart with zenpay failed"; exit 1; }
  refresh_urls
  B_LOW="$(probe_provider LOWEST_FEE 8 || true)"
  B_BY="$(probe_provider BY_METHOD 9 || true)"
  H_LOW="$(probe_provider LOWEST_FEE 10 cardco || true)"
  H_BY="$(probe_provider BY_METHOD 11 zenpay || true)"
  H_FO="$(probe_provider FAILOVER 12 zenpay || true)"
  echo "LOWEST_FEE: ${B_LOW:-?}   BY_METHOD: ${B_BY:-?}   hint cardco in LOWEST_FEE: ${H_LOW:-?}"
  echo "hint zenpay in BY_METHOD: ${H_BY:-?}   hint zenpay in FAILOVER: ${H_FO:-?}"

  echo
  echo "== Assertions =="
  assert_eq "CARD: 201 SUCCEEDED" "201 SUCCEEDED" "$C_CODE $(json_val "$C_BODY" status)"
  assert_eq "UPI with waitMs=3000: 201 SUCCEEDED" "201 SUCCEEDED" "$U_CODE $(json_val "$U_BODY" status)"
  assert_eq "WALLET: 201 SUCCEEDED" "201 SUCCEEDED" "$W_CODE $(json_val "$W_BODY" status)"
  assert_eq "CARD is routed to cardco" "cardco" "$(json_val "$C_BODY" provider)"
  assert_eq "UPI is routed to upinet" "upinet" "$(json_val "$U_BODY" provider)"
  assert_eq "WALLET is routed to walletly" "walletly" "$(json_val "$W_BODY" provider)"
  assert_eq "CARD fee (2% of 99900)" "1998" "$(json_num "$C_BODY" fee)"
  assert_eq "UPI fee (flat 0)" "0" "$(json_num "$U_BODY" fee)"
  assert_eq "WALLET fee (1% of 99900)" "999" "$(json_num "$W_BODY" fee)"
  assert_eq "invalid CARD instrument" "400 invalid_instrument" "$IC"
  assert_eq "invalid UPI instrument" "400 invalid_instrument" "$IU"
  assert_eq "invalid WALLET instrument" "400 invalid_instrument" "$IW"
  assert_eq "LOWEST_FEE with zenpay not enabled still picks cardco" "cardco" "$A_LOW"
  assert_eq "LOWEST_FEE with zenpay enabled picks zenpay (flat 1000 beats 1998)" "zenpay" "$B_LOW"
  assert_eq "BY_METHOD picks the first capable provider by name (cardco)" "cardco" "$B_BY"
  assert_eq "hint cardco wins in LOWEST_FEE" "cardco" "$H_LOW"
  assert_eq "hint zenpay wins in BY_METHOD" "zenpay" "$H_BY"
  assert_eq "hint zenpay wins in FAILOVER" "zenpay" "$H_FO"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-03.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-03
# Title            : Duplicate payment produces one charge
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A shopper double-clicks "Pay", a mobile client retries after a lost response, two browser tabs pay the same order. Each of these
#                    arrives as several requests within milliseconds. If every request is a new payment the shopper is charged twice and support
#                    refunds by hand. Two guards stop it: the Idempotency-Key (the same request answered again, never executed again) and the
#                    order-level guard (a different request for an order that is already paid or being paid is refused). This scenario fires
#                    20 truly concurrent requests of each kind and counts the charges at the VENDOR, which is the only count that matters.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Java 21 (lab tools: run_tool duplicates releases all requests together through a latch), curl, port 20501 free.
#                    Not reachable, lab mode off or legacy engine: the scenario prints how to start it and exits with status 2.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-03   or   bash scenarios/S05-03.sh)
# Commands         : lab_reset ; run_tool duplicates --base $BASE_URL --order O1 --count 20 --mode same-key ; vendor_stat cardco charges ;
#                    lab_reset ; run_tool duplicates ... --mode different-keys ; GET /api/v1/payments?orderId=O1 ; vendor_stat cardco charges ;
#                    lab_reset ; pay (201), the same pay again (200 replay, header Idempotent-Replay: true), the same key with another order
#                    and amount (422)
# Configuration key to change : payplay.idempotency.wait-ms (how long a duplicate waits for the first request, default 3000), the fingerprint
#                    (orderId|amount|currency|method|instrument|providerHint) in IdempotencyRegistry, the order guard in PaymentService.
# Assertions       : 15 fixed assertions: same key x 20: exactly 1 created (201 or 202) (1), 19 replays (200) (1), no other status (1), 1 distinct
#                    payment id (1), vendor charges 1 (1); different keys x 20: exactly 1 created (1), 19 conflicts 409 (1), exactly 1 SUCCEEDED
#                    payment for O1 (1), vendor charges 1 (1); sequential: first 201 (1), replay 200 (1), replay header (1), same payment id (1),
#                    the same key with another order and amount answers 422 (1) with error idempotency_key_reused (1).
# Predicted outcome (PREDICTED, not measured): same key: the claim is atomic, so one request creates and charges, the other 19 wait for its result
#                    and answer 200 with the same payment id (distinct_payment_ids=1), cardco charges=1. Different keys: one request wins the order
#                    guard and pays (201); the others get 409 payment_in_progress (while the winner is working) or order_already_paid (after);
#                    nothing is created for them, cardco charges=1. The key-reuse check compares fingerprints, so another order and amount under
#                    the same key is refused 422 idempotency_key_reused (an amount that differs from the order total alone would be refused
#                    earlier with 422 amount_mismatch, because validation precedes the claim; the other order O2 passes validation).
# Diagnostic hypotheses: charges > 1 with replay_200 < 19 means the claim is not atomic (check-then-act race in IdempotencyRegistry); charges 1 but
#                    503 request_in_progress in 'other' means payplay.idempotency.wait-ms is shorter than the payment; created_201 > 1 in the
#                    different-keys run means the per-order lock does not cover the check and the creation together; a 409 count below 19 with
#                    a second SUCCEEDED payment is the double charge this scenario exists to catch.
# Fix              : atomic claim (putIfAbsent) before any side effect, a per-order lock around check-and-create (never around the provider
#                    call), and idempotency in the vendor call as the last line of defence (merchantRef = payment id).
# Rollback         : n/a (the scenario only creates payments in memory); POST /lab/reset or bash scripts/seed.sh clears them.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 to 30 seconds (three 20-request bursts; the first call includes the lab tools build).
# Production adaptation: store keys durably with expiry (a database unique constraint), give the key a scope per merchant and endpoint, return the
#                    original response for a replay, and run the same burst against a staging environment with real providers in the pipeline.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S05-03 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
OUT="$(result_file S05-03)"
status=0
# count_of <text> <fixed string>: number of occurrences, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-03 duplicate payment produces one charge =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: 20 concurrent requests with the SAME idempotency key --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  DUP_A="$(run_tool duplicates --base "$BASE_URL" --order O1 --count 20 --mode same-key --method CARD --instrument tok_card_ok_001)" || true
  echo "$DUP_A"
  A_CREATED=$(( $(kv_or_zero "$DUP_A" created_201) + $(kv_or_zero "$DUP_A" accepted_202) ))
  A_CHARGES="$(vendor_stat cardco charges || true)"
  echo "created (201+202)=$A_CREATED   cardco charges=${A_CHARGES:-?}"

  echo
  echo "-- step 2: 20 concurrent requests with DIFFERENT keys for the same order --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  DUP_B="$(run_tool duplicates --base "$BASE_URL" --order O1 --count 20 --mode different-keys --method CARD --instrument tok_card_ok_001)" || true
  echo "$DUP_B"
  B_CREATED=$(( $(kv_or_zero "$DUP_B" created_201) + $(kv_or_zero "$DUP_B" accepted_202) ))
  http_call GET "$BASE_URL/api/v1/payments?orderId=O1"
  B_SUCCEEDED="$(count_of "$HTTP_BODY" '"status":"SUCCEEDED"')"
  B_CHARGES="$(vendor_stat cardco charges || true)"
  echo "created (201+202)=$B_CREATED   SUCCEEDED payments for O1=$B_SUCCEEDED   cardco charges=${B_CHARGES:-?}"

  echo
  echo "-- step 3: sequential replay after success, and key reuse with a different request --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  KEY="$(idem_key s0503 1)"
  pay "$KEY" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  F_CODE="$HTTP_CODE"; F_ID="$(json_val "$HTTP_BODY" paymentId)"
  echo "first request : HTTP $F_CODE payment=${F_ID:-?}"
  pay "$KEY" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  R_CODE="$HTTP_CODE"; R_ID="$(json_val "$HTTP_BODY" paymentId)"; R_HEADERS="$HTTP_HEADERS"
  echo "second request: HTTP $R_CODE payment=${R_ID:-?}"
  pay "$KEY" "$(pay_json O2 250000 CARD tok_card_ok_001)"
  K_CODE="$HTTP_CODE"; K_ERR="$(json_val "$HTTP_BODY" error)"
  echo "same key, order O2 and amount 250000: HTTP $K_CODE error=${K_ERR:-?}"

  echo
  echo "== Assertions =="
  assert_eq "same key: exactly 1 request created the payment" "1" "$A_CREATED"
  assert_eq "same key: 19 requests answered as replay (200)" "19" "$(kv_or_zero "$DUP_A" replay_200)"
  assert_eq "same key: no other status" "0" "$(kv_or_zero "$DUP_A" other)"
  assert_eq "same key: one distinct payment id" "1" "$(kv "$DUP_A" distinct_payment_ids)"
  assert_eq "same key: the vendor charged once" "1" "$A_CHARGES"
  assert_eq "different keys: exactly 1 request created a payment" "1" "$B_CREATED"
  assert_eq "different keys: 19 requests refused with 409" "19" "$(kv_or_zero "$DUP_B" conflict_409)"
  assert_eq "different keys: exactly 1 SUCCEEDED payment for O1" "1" "$B_SUCCEEDED"
  assert_eq "different keys: the vendor charged once" "1" "$B_CHARGES"
  assert_eq "sequential: the first request answers 201" "201" "$F_CODE"
  assert_eq "sequential: the replay answers 200" "200" "$R_CODE"
  assert_contains "sequential: the replay carries Idempotent-Replay: true" "$R_HEADERS" '^[Ii]dempotent-[Rr]eplay: *true'
  assert_eq "sequential: the replay returns the same payment id" "$F_ID" "$R_ID"
  assert_eq "key reuse with another order and amount answers 422" "422" "$K_CODE"
  assert_eq "key reuse: error code" "idempotency_key_reused" "$K_ERR"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-04.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-04
# Title            : Provider failure: fail fast, or fail over only when nothing was charged
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A card provider goes down during a sale. Without a second provider every card payment fails (acceptable if it fails fast
#                    and honestly). With a second provider the gateway can fail over, BUT only when the first provider certainly did nothing
#                    (NOT_PROCESSED). If the first provider timed out, it may have charged: trying the second one risks a double charge. A declined
#                    card is a business answer, not a failure: never retried elsewhere. This scenario shows all three situations.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Java 21, curl, port 20501 free. Part B RESTARTS the application with zenpay
#                    (bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay) and restores the default runtime in the EXIT trap.
#                    Not reachable, lab mode off or legacy engine: exit status 2 with the start command.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-04   or   bash scenarios/S05-04.sh)
# Commands         : part A: lab_reset ; vendor_mode cardco DOWN ; pay (O1, CARD, tok_card_ok_001) with routing BY_METHOD ; vendor_stat cardco charges ;
#                    part B: restart_runtime --lab --providers cardco,upinet,walletly,zenpay ; for each case lab_reset, set_routing FAILOVER, then
#                    (1) vendor_mode cardco DOWN + tok_card_ok_001, (2) tok_card_late_001, (3) tok_card_decline_001 ; vendor_stat cardco|zenpay
#                    charges ; lab_stat bus.byType.payment.failover (the event bus counter behind the audit trail)
# Configuration key to change : POST /lab/config?routing=FAILOVER, POST /lab/vendors/{name}/mode?mode=DOWN, payplay.provider.timeout-ms (default 800),
#                    payplay.providers.enabled (zenpay is the second card provider).
# Assertions       : 15 fixed assertions: part A (no failover possible): 201 FAILED (1), a failureCode is present (1), cardco charges 0 (1);
#                    part B1 (cardco DOWN, FAILOVER): 201 SUCCEEDED (1), provider zenpay (1), cardco charges 0 (1), zenpay charges 1 (1), failover
#                    events >= 1 (1); B2 (late card, FAILOVER): 202 UNKNOWN (1), zenpay charges 0 (1), cardco charges 1 (1), failover events 0 (1);
#                    B3 (declined card, FAILOVER): 201 DECLINED (1), zenpay charges 0 (1), failover events 0 (1).
# Predicted outcome (PREDICTED, not measured): A: the vendor refuses the connection, the adapter answers NOT_PROCESSED, there is no second candidate,
#                    so the payment is FAILED at once with the vendor's code; nothing was charged. B1: cardco is NOT_PROCESSED, the next candidate by
#                    name is zenpay, which approves; one payment.failover event; cardco 0 and zenpay 1 charges. B2: tok_card_late_001 records the
#                    charge at CardCo and answers after 1500 ms, the 800 ms guard returns UNKNOWN, the payment is UNKNOWN and NEVER fails over:
#                    zenpay 0, cardco 1 (a charge exists that the gateway does not yet know about; S05-05 resolves it). B3: DECLINED is final.
# Diagnostic hypotheses: zenpay charges 1 in B2 means the failover rule treats UNKNOWN like NOT_PROCESSED (the double-charge defect); FAILED in
#                    B1 means routing is not FAILOVER or zenpay is not enabled (check /lab/config); cardco charges 0 in B2 means the late
#                    vendor does not record before sleeping; failover events > 0 in B3 means a decline is mistaken for a failure.
# Fix              : classify provider outcomes (approved, declined, not processed, unknown), fail over on NOT_PROCESSED only, treat UNKNOWN as an
#                    explicit state resolved by reconciliation, and make every vendor call idempotent by merchantRef.
# Rollback         : bash scripts/start.sh --lab  (default runtime); POST /lab/reset resets vendor modes and the routing mode.
# Cleanup          : the trap kills background jobs and restores the default runtime after part B. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 2 minutes (one application start; the late-card request takes about 0.8 s).
# Production adaptation: add health-based circuit breakers per provider, per-provider timeouts from measured latency, an alert on UNKNOWN payments
#                    older than a threshold, and an automatic reconciliation job; never retry a charge without an idempotency key at the vendor.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
refresh_urls
if ! wait_ready 10; then
  echo "S05-04 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
OUT="$(result_file S05-04)"
status=0
# bus_count <event type>: counter of the event bus from /lab/stats (flat path bus.byType.<type>), 0 when the type was never published.
bus_count() { local v; v="$(lab_stat "bus.byType.$1" 2>/dev/null || true)"; printf '%s' "${v:-0}"; }
{
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs
    # subshell: restore_default_runtime / lab_reset may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then
      ( restore_default_runtime ) >/dev/null 2>&1 || true
    else
      # no restart yet: a failure in part A must not leave cardco DOWN in the default runtime (lab reset sets every vendor UP)
      ( lab_reset ) >/dev/null 2>&1 || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-04 provider failure: fail fast, fail over only when nothing was charged =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- part A: cardco DOWN, routing BY_METHOD (one candidate, no failover possible) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  vendor_mode cardco DOWN || { echo "vendor_mode cardco DOWN failed"; exit 1; }
  pay "$(idem_key s0504 1)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  A_CODE="$HTTP_CODE"; A_BODY="$HTTP_BODY"
  A_CHARGES="$(vendor_stat cardco charges || true)"
  echo "payment: HTTP $A_CODE $A_BODY"
  echo "cardco charges=${A_CHARGES:-?}"

  echo
  echo "-- part B: restart with zenpay enabled, routing FAILOVER (cardco first, then zenpay) --"
  RESTARTED=1
  restart_runtime --lab --providers cardco,upinet,walletly,zenpay || { echo "restart with zenpay failed"; exit 1; }
  refresh_urls

  echo "B1: cardco DOWN, card tok_card_ok_001"
  lab_reset || { echo "lab reset failed"; exit 1; }
  set_routing FAILOVER || { echo "set_routing FAILOVER failed"; exit 1; }
  vendor_mode cardco DOWN || { echo "vendor_mode cardco DOWN failed"; exit 1; }
  pay "$(idem_key s0504 2)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  B1_CODE="$HTTP_CODE"; B1_BODY="$HTTP_BODY"
  B1_CARDCO="$(vendor_stat cardco charges || true)"; B1_ZENPAY="$(vendor_stat zenpay charges || true)"
  B1_FAILOVER="$(bus_count payment.failover)"
  echo "  HTTP $B1_CODE $B1_BODY"
  echo "  cardco charges=${B1_CARDCO:-?} zenpay charges=${B1_ZENPAY:-?} payment.failover events=$B1_FAILOVER"

  echo "B2: cardco up, card tok_card_late_001 (the charge is recorded, the answer is late)"
  lab_reset || { echo "lab reset failed"; exit 1; }
  set_routing FAILOVER || { echo "set_routing FAILOVER failed"; exit 1; }
  pay "$(idem_key s0504 3)" "$(pay_json O1 99900 CARD tok_card_late_001)"
  B2_CODE="$HTTP_CODE"; B2_BODY="$HTTP_BODY"
  B2_CARDCO="$(vendor_stat cardco charges || true)"; B2_ZENPAY="$(vendor_stat zenpay charges || true)"
  B2_FAILOVER="$(bus_count payment.failover)"
  echo "  HTTP $B2_CODE $B2_BODY"
  echo "  cardco charges=${B2_CARDCO:-?} zenpay charges=${B2_ZENPAY:-?} payment.failover events=$B2_FAILOVER"

  echo "B3: declined card tok_card_decline_001"
  lab_reset || { echo "lab reset failed"; exit 1; }
  set_routing FAILOVER || { echo "set_routing FAILOVER failed"; exit 1; }
  pay "$(idem_key s0504 4)" "$(pay_json O1 99900 CARD tok_card_decline_001)"
  B3_CODE="$HTTP_CODE"; B3_BODY="$HTTP_BODY"
  B3_ZENPAY="$(vendor_stat zenpay charges || true)"
  B3_FAILOVER="$(bus_count payment.failover)"
  echo "  HTTP $B3_CODE $B3_BODY"
  echo "  zenpay charges=${B3_ZENPAY:-?} payment.failover events=$B3_FAILOVER"

  echo
  echo "== Assertions =="
  assert_eq "A: cardco down, no second provider: 201 FAILED" "201 FAILED" "$A_CODE $(json_val "$A_BODY" status)"
  assert_ne "A: the payment carries the vendor's failure code" "null" "$(json_val "$A_BODY" failureCode)"
  assert_eq "A: nothing was charged at cardco" "0" "$A_CHARGES"
  assert_eq "B1: cardco down, FAILOVER: 201 SUCCEEDED" "201 SUCCEEDED" "$B1_CODE $(json_val "$B1_BODY" status)"
  assert_eq "B1: the payment was completed by zenpay" "zenpay" "$(json_val "$B1_BODY" provider)"
  assert_eq "B1: cardco charges" "0" "$B1_CARDCO"
  assert_eq "B1: zenpay charges" "1" "$B1_ZENPAY"
  assert_ge "B1: a payment.failover event was published (audit trail)" "1" "$B1_FAILOVER"
  assert_eq "B2: late card: 202 UNKNOWN (explicit unknown state)" "202 UNKNOWN" "$B2_CODE $(json_val "$B2_BODY" status)"
  assert_eq "B2: NO failover after a timeout: zenpay charges" "0" "$B2_ZENPAY"
  assert_eq "B2: the charge exists at cardco although the gateway does not know" "1" "$B2_CARDCO"
  assert_eq "B2: no payment.failover event" "0" "$B2_FAILOVER"
  assert_eq "B3: declined card: 201 DECLINED" "201 DECLINED" "$B3_CODE $(json_val "$B3_BODY" status)"
  assert_eq "B3: a decline never fails over: zenpay charges" "0" "$B3_ZENPAY"
  assert_eq "B3: no payment.failover event" "0" "$B3_FAILOVER"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-05.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-05
# Title            : Provider timeout: explicit unknown state and reconciliation
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : The worst answer in payments is "I do not know". The provider is slow, the gateway gives up, and the money may or may not have
#                    moved. Treating the timeout as a failure invites the customer to pay again (a double charge, see S05-06 baseline); treating it
#                    as a success ships goods that were never paid. PayPlay records an explicit UNKNOWN state, refuses a second payment of the order
#                    while it is unresolved, answers the client's retry with the same unknown state, and resolves it by asking the provider
#                    (reconciliation): the late charge becomes SUCCEEDED, the never-recorded one becomes FAILED. This scenario shows both outcomes.
# Prerequisites    : Java 21, Maven (first build), curl, port 20501 free. The scenario RESTARTS the application itself with a short provider timeout
#                    (bash scripts/start.sh --lab --timeout-ms 300) and restores the default runtime (bash scripts/start.sh --lab) at the end,
#                    also on failure or Ctrl-C. The admin token comes from .run/admin-token (generated by start.sh; never printed).
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-05   or   bash scenarios/S05-05.sh)
# Commands         : restart_runtime --lab --timeout-ms 300 ; part 1: lab_reset ; pay (O1, CARD, tok_card_late_001) ; vendor_stat cardco charges ;
#                    the same pay again (replay) ; pay with a new key (O1) ; admin_reconcile ; GET /api/v1/payments/{id} ;
#                    part 2: lab_reset ; pay (O2, CARD, tok_card_timeout_001) ; admin_reconcile ; GET payment ; vendor_stat cardco charges ;
#                    part 3: POST /api/v1/admin/reconcile without the X-Admin-Token header
# Configuration key to change : payplay.provider.timeout-ms (here 300, default 800), payplay.reconcile.min-age-ms (0: every unresolved payment is
#                    examined at once), payplay.admin-token (blank means the endpoint answers 503 admin_disabled).
# Assertions       : 20 fixed assertions: part 1 (late charge, 12): 202 (1), UNKNOWN (1), answered in under 2500 ms (1), vendor charges 1 (1), replay
#                    answers 200 (1) and is still UNKNOWN (1) with charges still 1 (1), a new key for O1 answers 409 (1) with payment_in_progress (1),
#                    reconcile answers 200 (1), the payment is SUCCEEDED (1), ledgerMismatches is empty (1); part 2 (never recorded, 6): 202 UNKNOWN
#                    (1), vendor charges 0 (1), reconcile answers 200 (1), the payment is FAILED (1) with failureCode not_found_at_provider (1) and
#                    vendor charges still 0 (1); part 3 (2): reconcile without a token answers 401 (1) with error unauthorized (1).
# Predicted outcome (PREDICTED, not measured): the late card is recorded by the vendor at once and answers after 1500 ms; the 300 ms guard cancels
#                    the wait and the payment is UNKNOWN (202) after about 300 ms (asserted under 2500 ms for slack). The charge exists (1). The retry
#                    with the same key is a replay (200, still UNKNOWN); a new key is refused 409 payment_in_progress. Reconciliation asks the
#                    vendor (APPROVED) and moves the payment to SUCCEEDED; the gateway and the vendor ledger agree. The timeout card sleeps 5000 ms
#                    without recording: after the cancel nothing exists at the vendor, so reconciliation moves the payment to FAILED
#                    not_found_at_provider. Without the token the endpoint answers 401 before doing anything.
# Diagnostic hypotheses: status FAILED right after the first call means the timeout is mapped to failure (the legacy flaw); charges 0 for the late
#                    card means the vendor records after sleeping (the interrupt then loses the charge); a second payment for O1 accepted (201) means
#                    the order guard ignores UNKNOWN; reconcile resolved=0 with min-age-ms > 0 means the payment is still younger than the minimum
#                    age; 503 admin_disabled means start.sh did not pass the admin token to the JVM; ledgerMismatches not empty names the payment
#                    whose gateway status and vendor ledger disagree.
# Fix              : model UNKNOWN as a first-class state, block new charges for the same order while it exists, never retry blindly, and resolve
#                    by querying the provider by merchant reference (idempotent status query), then alert on payments stuck in UNKNOWN.
# Rollback         : bash scripts/start.sh --lab  (default runtime with the 800 ms timeout).
# Cleanup          : the trap kills background jobs and restores the default runtime (restore_default_runtime). Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 2 minutes (one application start; the timed requests take about 0.3 s each).
# Production adaptation: run reconciliation on a schedule with backoff, compare against the provider's settlement files, page an operator when
#                    a payment stays UNKNOWN longer than the provider's documented processing window, and keep the reconciliation endpoint behind
#                    real authentication with per-operator identity (known defect 10).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
OUT="$(result_file S05-05)"
status=0
{
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs
    # subshell: restore_default_runtime may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-05 provider timeout: explicit unknown state and reconciliation =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: restart with a 300 ms provider timeout --"
  RESTARTED=1
  restart_runtime --lab --timeout-ms 300 || { echo "restart_runtime --lab --timeout-ms 300 failed"; exit 1; }
  refresh_urls
  echo "base: $BASE_URL   engine: $ENGINE   routing: $ROUTING"

  echo
  echo "-- part 1: tok_card_late_001 (the vendor records the charge, then answers late) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  KEY="$(idem_key s0505 1)"
  BODY="$(pay_json O1 99900 CARD tok_card_late_001)"
  pay "$KEY" "$BODY"
  L_CODE="$HTTP_CODE"; L_BODY="$HTTP_BODY"; L_MS="$HTTP_TIME_MS"
  L_ID="$(json_val "$L_BODY" paymentId)"
  L_CHARGES="$(vendor_stat cardco charges || true)"
  echo "first call: HTTP $L_CODE in ${L_MS:-?} ms $L_BODY"
  echo "cardco charges=${L_CHARGES:-?} (a charge exists although the gateway does not know)"
  pay "$KEY" "$BODY"
  R_CODE="$HTTP_CODE"; R_STATUS="$(json_val "$HTTP_BODY" status)"
  R_CHARGES="$(vendor_stat cardco charges || true)"
  echo "replay of the same key: HTTP $R_CODE status=${R_STATUS:-?} cardco charges=${R_CHARGES:-?}"
  pay "$(idem_key s0505 2)" "$BODY"
  N_CODE="$HTTP_CODE"; N_ERR="$(json_val "$HTTP_BODY" error)"
  echo "new key, same order: HTTP $N_CODE error=${N_ERR:-?}"
  admin_reconcile
  C_CODE="$HTTP_CODE"; C_BODY="$HTTP_BODY"
  echo "reconcile: HTTP $C_CODE $C_BODY"
  http_call GET "$BASE_URL/api/v1/payments/$L_ID"
  L_FINAL="$(json_val "$HTTP_BODY" status)"
  echo "payment $L_ID after reconcile: ${L_FINAL:-?}"

  echo
  echo "-- part 2: tok_card_timeout_001 on O2 (the vendor never records the charge) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0505 3)" "$(pay_json O2 250000 CARD tok_card_timeout_001)"
  T_CODE="$HTTP_CODE"; T_BODY="$HTTP_BODY"; T_ID="$(json_val "$T_BODY" paymentId)"
  T_CHARGES="$(vendor_stat cardco charges || true)"
  echo "first call: HTTP $T_CODE $T_BODY   cardco charges=${T_CHARGES:-?}"
  admin_reconcile
  TC_CODE="$HTTP_CODE"
  echo "reconcile: HTTP $TC_CODE $HTTP_BODY"
  http_call GET "$BASE_URL/api/v1/payments/$T_ID"
  T_FINAL="$(json_val "$HTTP_BODY" status)"; T_FAILURE="$(json_val "$HTTP_BODY" failureCode)"
  T_CHARGES_AFTER="$(vendor_stat cardco charges || true)"
  echo "payment $T_ID after reconcile: ${T_FINAL:-?} failureCode=${T_FAILURE:-?}   cardco charges=${T_CHARGES_AFTER:-?}"

  echo
  echo "-- part 3: reconcile without the admin token --"
  # Content-Length: 0 and a JSON media type, so that the size and media type filters (which run first) pass and the token check decides.
  http_call POST "$BASE_URL/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data ''
  U_CODE="$HTTP_CODE"; U_ERR="$(json_val "$HTTP_BODY" error)"
  echo "no token: HTTP $U_CODE error=${U_ERR:-?}"

  echo
  echo "== Assertions =="
  assert_eq "late card: the request answers 202 (created, not final)" "202" "$L_CODE"
  assert_eq "late card: explicit status UNKNOWN" "UNKNOWN" "$(json_val "$L_BODY" status)"
  assert_lt "late card: the answer arrives in under 2500 ms (timeout 300 ms)" "2500" "$L_MS"
  assert_eq "late card: the vendor holds 1 charge" "1" "$L_CHARGES"
  assert_eq "replay of the same key answers 200" "200" "$R_CODE"
  assert_eq "replay: still UNKNOWN" "UNKNOWN" "$R_STATUS"
  assert_eq "replay: vendor charges still 1" "1" "$R_CHARGES"
  assert_eq "new key for the same order answers 409" "409" "$N_CODE"
  assert_eq "new key: error code" "payment_in_progress" "$N_ERR"
  assert_eq "reconcile answers 200" "200" "$C_CODE"
  assert_eq "reconcile resolved the late charge to SUCCEEDED" "SUCCEEDED" "$L_FINAL"
  assert_contains "reconcile: the ledgers agree (ledgerMismatches is empty)" "$C_BODY" '"ledgerMismatches" *: *\[ *\]'
  assert_eq "timeout card: 202 UNKNOWN" "202 UNKNOWN" "$T_CODE $(json_val "$T_BODY" status)"
  assert_eq "timeout card: no charge was recorded" "0" "$T_CHARGES"
  assert_eq "timeout card: reconcile answers 200" "200" "$TC_CODE"
  assert_eq "timeout card: reconciled to FAILED" "FAILED" "$T_FINAL"
  assert_eq "timeout card: failureCode" "not_found_at_provider" "$T_FAILURE"
  assert_eq "timeout card: vendor charges still 0" "0" "$T_CHARGES_AFTER"
  assert_eq "reconcile without a token answers 401" "401" "$U_CODE"
  assert_eq "reconcile without a token: error code" "unauthorized" "$U_ERR"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-06.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-06
# Title            : Coupled baseline versus refactor
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : The old payment code is one class with if (CARD) ... else if (UPI) ... else if (WALLET): it works on the happy path, so nobody
#                    dares to touch it. Its hidden costs show up under stress: no idempotency (a double click charges twice), a timeout treated
#                    as a failure (the customer's retry charges again), and every new provider is another branch inside the same method. The
#                    refactored engine implements the same PaymentFacade seam, so the SAME request sequence can be run against both and the
#                    difference measured at the vendor ledger. Same behaviour on the happy path, different behaviour where money is at risk.
# Prerequisites    : Java 21, Maven (first build), curl, port 20501 free. The scenario RESTARTS the application itself, twice
#                    (bash scripts/start.sh --lab, then bash scripts/start.sh --engine legacy --lab) and restores the default runtime
#                    (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C. The legacy engine is lab only (known defect 6).
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-06   or   bash scenarios/S05-06.sh)
# Commands         : the identical function happy_table runs nine cases (CARD, UPI, WALLET x ok, decline, invalid instrument) against each engine,
#                    resetting before every case ; run_tool duplicates --order O1 --count 20 --mode same-key (both engines) ; vendor_stat cardco
#                    charges ; run_tool changecost --root . ; legacy only: tok_card_late_001, then a retry with a new key and tok_card_ok_001,
#                    vendor_stat cardco charges and uniqueMerchantRefs
# Configuration key to change : payplay.engine=refactored|legacy (start.sh --engine, legacy needs --lab); the seam is the PaymentFacade interface.
# Assertions       : 11 fixed assertions: the refactored runtime reports engine refactored (1) and the nine-case table equals the expected status
#                    classes (1); the refactored same-key burst charges exactly once (1); changecost: core_provider_mentions 0 (1) and
#                    legacy_provider_mentions >= 1 (1); the legacy runtime reports engine legacy (1) and its nine-case table equals the refactored
#                    one (1); the legacy same-key burst charges at least twice (1); legacy timeout: the payment is FAILED (1), the retry makes
#                    vendor charges 2 (1) with uniqueMerchantRefs 2 (1).
# Predicted outcome (PREDICTED, not measured): table of status classes for (CARD ok, decline, invalid), (UPI ok, fail, invalid), (WALLET ok, low,
#                    invalid) = "2xx 2xx 4xx 2xx 2xx 4xx 2xx 2xx 4xx" on both engines (the refactored UPI answers 202 PENDING and the legacy one
#                    blocks and answers 201, both 2xx). Same-key burst x 20: refactored charges 1; legacy has no idempotency, so charges equals the
#                    request count (20 predicted, 2 or more asserted). Legacy timeout: the 800 ms timeout is treated as FAILED (201 FAILED) while the
#                    vendor holds the charge; the customer's retry with a new key charges again: charges 2, uniqueMerchantRefs 2 (LEG-1, LEG-2).
#                    changecost: the core mentions no provider name, the legacy class mentions them many times (the line and branch counts are
#                    REPORT ONLY: they are indicative, not a quality metric).
# Diagnostic hypotheses: a different class in the table names the case in the printed table (compare position by position with the list in
#                    Commands); legacy charges 1 for the burst means the legacy class gained idempotency (then it is no longer the baseline);
#                    legacy late card UNKNOWN or 202 means the baseline was "fixed"; a table of empty classes means the engine did not start
#                    (check .run/logs/app.log); legacy_provider_mentions 0 means changecost scans the wrong root.
# Fix              : replace the branch chain by Strategy + Factory + Adapter behind the same seam, add the idempotency claim and the UNKNOWN state
#                    first (they stop real money loss), then move providers one by one; keep the old engine only as a characterisation baseline.
# Rollback         : bash scripts/start.sh --lab  (the default refactored engine).
# Cleanup          : the trap kills background jobs and restores the default runtime (restore_default_runtime). Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 2 to 4 minutes (two application starts; the legacy UPI cases block up to a few seconds each).
# Production adaptation: put characterisation tests around the legacy path before refactoring, route a small share of traffic to the new engine
#                    behind a flag (strangler pattern), and compare ledgers, not only HTTP statuses, as this scenario does.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
OUT="$(result_file S05-06)"
status=0
EXPECTED_TABLE="2xx 2xx 4xx 2xx 2xx 4xx 2xx 2xx 4xx"
# case_class <method> <instrument> <n>: reset, pay O1 once, wait (bounded, 40 x 0.2 s) until the payment is no longer CREATED or PENDING so that a
# late UPI confirmation cannot reach the next case after the reset, and print the status class of the pay answer ("2xx", "4xx", ...).
case_class() {
  local code="" id="" st="" n=0
  lab_reset >/dev/null || return 1
  pay "$(idem_key s0506 "$3")" "$(pay_json O1 99900 "$1" "$2")"
  code="$HTTP_CODE"
  id="$(json_val "$HTTP_BODY" paymentId)"
  if [ -n "$id" ]; then
    while [ "$n" -lt 40 ]; do
      http_call GET "$BASE_URL/api/v1/payments/$id"
      st="$(json_val "$HTTP_BODY" status)"
      if [ "$st" != "CREATED" ] && [ "$st" != "PENDING" ]; then break; fi
      n=$((n + 1))
      sleep 0.2
    done
  fi
  printf '%sxx' "${code%??}"
}
# happy_table: the SAME nine requests for whichever engine is running; prints the status classes separated by blanks.
happy_table() {
  local out="" n=0 pair c
  for pair in "CARD tok_card_ok_001" "CARD tok_card_decline_001" "CARD not-a-card" \
              "UPI ok001@payplay" "UPI fail001@payplay" "UPI not-a-upi-address" \
              "WALLET wal_ok_001" "WALLET wal_low_001" "WALLET x"; do
    n=$((n + 1))
    # ${pair} is split on purpose into method and instrument (no blanks or glob characters inside)
    c="$(case_class ${pair} "$n")" || c="err"
    out="${out}${c} "
  done
  printf '%s' "${out% }"
}
{
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs
    # subshell: restore_default_runtime may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-06 coupled baseline versus refactor =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- part A: the refactored engine (default runtime) --"
  RESTARTED=1
  restart_runtime --lab || { echo "restart_runtime --lab failed"; exit 1; }
  refresh_urls
  http_call GET "$BASE_URL/lab/config"
  A_ENGINE="$(json_val "$HTTP_BODY" engine)"
  A_TABLE="$(happy_table)"
  echo "engine=${A_ENGINE:-?}   status classes: $A_TABLE"
  lab_reset || { echo "lab reset failed"; exit 1; }
  DUP_A="$(run_tool duplicates --base "$BASE_URL" --order O1 --count 20 --mode same-key --method CARD --instrument tok_card_ok_001)" || true
  A_CHARGES="$(vendor_stat cardco charges || true)"
  echo "same-key burst x 20: created=$(kv_or_zero "$DUP_A" created_201) replay=$(kv_or_zero "$DUP_A" replay_200)   cardco charges=${A_CHARGES:-?}"
  COST="$(run_tool changecost --root .)" || true
  echo "$COST"
  echo "REPORT core_lines=$(kv "$COST" core_lines) legacy_lines=$(kv "$COST" legacy_lines) core_branches=$(kv "$COST" core_branches) legacy_branches=$(kv "$COST" legacy_branches) provider_files=$(kv "$COST" provider_files)"

  echo
  echo "-- part B: the coupled legacy engine (BASELINE, FLAWED ON PURPOSE) --"
  restart_runtime --engine legacy --lab || { echo "restart_runtime --engine legacy --lab failed"; exit 1; }
  refresh_urls
  http_call GET "$BASE_URL/lab/config"
  B_ENGINE="$(json_val "$HTTP_BODY" engine)"
  B_TABLE="$(happy_table)"
  echo "engine=${B_ENGINE:-?}   status classes: $B_TABLE"
  lab_reset || { echo "lab reset failed"; exit 1; }
  DUP_B="$(run_tool duplicates --base "$BASE_URL" --order O1 --count 20 --mode same-key --method CARD --instrument tok_card_ok_001)" || true
  B_CHARGES="$(vendor_stat cardco charges || true)"
  echo "same-key burst x 20: created=$(kv_or_zero "$DUP_B" created_201) replay=$(kv_or_zero "$DUP_B" replay_200)   cardco charges=${B_CHARGES:-?}"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0506 21)" "$(pay_json O1 99900 CARD tok_card_late_001)"
  L_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "legacy late card: HTTP $HTTP_CODE status=${L_STATUS:-?} (a timeout is treated as a failure)"
  pay "$(idem_key s0506 22)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  echo "customer retry with a new key: HTTP $HTTP_CODE $HTTP_BODY"
  L_CHARGES="$(vendor_stat cardco charges || true)"
  L_UNIQUE="$(vendor_stat cardco uniqueMerchantRefs || true)"
  echo "cardco charges=${L_CHARGES:-?} uniqueMerchantRefs=${L_UNIQUE:-?}"

  echo
  echo "== Assertions =="
  assert_eq "refactored: /lab/config reports the refactored engine" "refactored" "$A_ENGINE"
  assert_eq "refactored: nine-case status classes" "$EXPECTED_TABLE" "$A_TABLE"
  assert_eq "refactored: 20 same-key requests charge exactly once" "1" "$A_CHARGES"
  assert_eq "changecost: the core mentions no provider name" "0" "$(kv "$COST" core_provider_mentions)"
  assert_ge "changecost: the legacy class mentions provider names" "1" "$(kv "$COST" legacy_provider_mentions)"
  assert_eq "legacy: /lab/config reports the legacy engine" "legacy" "$B_ENGINE"
  assert_eq "legacy: nine-case status classes are identical to the refactored engine" "$A_TABLE" "$B_TABLE"
  assert_ge "legacy: 20 same-key requests charge at least twice (no idempotency)" "2" "$B_CHARGES"
  assert_eq "legacy: a provider timeout is treated as FAILED" "FAILED" "$L_STATUS"
  assert_eq "legacy: the customer's retry makes the vendor charge count 2" "2" "$L_CHARGES"
  assert_eq "legacy: two different merchant references were charged for one order" "2" "$L_UNIQUE"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-07.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-07
# Title            : Synchronous versus asynchronous confirmation
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A card answers inside the request ("approved"). A UPI collect request only says "accepted": the shopper confirms on a phone
#                    and the provider calls back later (a webhook), or never (a lost callback). A gateway that pretends everything is synchronous
#                    either blocks request threads for seconds or reports success it does not have. PayPlay returns 202 PENDING for an accepted
#                    asynchronous payment, lets the client poll or ask the gateway to wait a bounded time (waitMs), and resolves a lost callback
#                    by reconciliation. This scenario compares the modes and prints the elapsed times (they are REPORT ONLY, because timings on a
#                    laptop are not a contract).
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Java 21 (lab tools: run_tool timeline polls the payment), curl, port 20501 free. The admin token comes from .run/admin-token
#                    (never printed). Not reachable, lab mode off or legacy engine: exit status 2 with the start command.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-07   or   bash scenarios/S05-07.sh)
# Commands         : lab_reset before every case ; (1) pay CARD tok_card_ok_001 ; (2) pay UPI slow001@payplay without waiting, then
#                    run_tool timeline --payment-id ID --timeout-ms 8000 ; (3) POST /api/v1/payments?waitMs=3000 UPI slow001@payplay ;
#                    (4) ?waitMs=300 UPI slow001@payplay, then poll GET /api/v1/payments/{id} (at most 40 x 0.25 s) ; (5) pay UPI never001@payplay,
#                    poll, admin_reconcile ; (6) pay UPI fail001@payplay, poll until DECLINED
# Configuration key to change : the query parameter waitMs (0..5000, default 0), the confirmation delay of the simulated UpiNet (200 ms for ok and
#                    fail, 1500 ms for slow, never emits), payplay.reconcile.min-age-ms (0).
# Assertions       : 16 fixed assertions: (1) card: 201 SUCCEEDED (code and status in one assertion, the status again in a second) (2); (2) UPI slow
#                    without wait: 202 (1), PENDING (1), timeline final_status SUCCEEDED (1), wall clock from just before the request until the
#                    timeline saw the final status >= 1000 ms (1; not the tool's own elapsed_ms, which starts after the JVM start); (3) waitMs=3000:
#                    201 SUCCEEDED in two assertions (2); (4) waitMs=300: 202 (1), PENDING (1), later SUCCEEDED (1); (5) never001: 202 (1), still
#                    PENDING after one second (1), reconcile answers 200 (1), payment SUCCEEDED (1); (6) fail001: ends DECLINED (1).
# Predicted outcome (PREDICTED, not measured): card: 201 SUCCEEDED in a few milliseconds. UPI slow001 without waiting: 202 PENDING at once, the
#                    confirmation arrives after about 1500 ms (asserted at least 1000 ms, the timeline starts a moment after the request) and the
#                    payment becomes SUCCEEDED. With waitMs=3000 the request is held until the confirmation (about 1500 ms) and answers 201
#                    SUCCEEDED. With waitMs=300 the wait ends first: 202 PENDING, SUCCEEDED later. never001 records the success at the vendor but
#                    never calls back: PENDING stays; reconciliation asks the vendor (APPROVED) and the payment becomes SUCCEEDED. fail001 is
#                    confirmed as declined after about 200 ms: DECLINED.
# Diagnostic hypotheses: 201 instead of 202 without waiting means the façade blocks for the confirmation (the thread-holding design this lab warns
#                    about); a timeline that ends before 1000 ms means the vendor delay is not applied; a never001 payment that leaves PENDING by
#                    itself means a webhook was emitted (the lost-callback simulation is off); reconcile resolved 0 means the vendor query did not
#                    see the charge; DECLINED never reached means the webhook was rejected (check webhooks.rejected in /lab/stats).
# Fix              : accept asynchronous payments with 202 and a status resource, bound any server-side wait, authenticate and deduplicate the
#                    callbacks, and reconcile payments whose callback never arrives.
# Rollback         : n/a (in-memory payments only); POST /lab/reset clears them.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 15 to 30 seconds (three waits of about 1.5 s, two short ones, one second for the lost-callback check).
# Production adaptation: prefer polling or push (server-sent events, a client webhook) over holding a request open, cap the number of waiting
#                    requests, expire pending payments, and monitor the age of the oldest PENDING payment as the callback-health signal.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S05-07 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
ensure_built   # a Maven build must never run inside the timed part (the timeline tool is the first run_tool call)
OUT="$(result_file S05-07)"
status=0
# now_ms: wall clock in milliseconds. perl (on macOS and most systems) gives millisecond resolution; without it the clock has one-second
# resolution, which keeps the assertion that uses it sound: a difference of two such readings is never smaller than the whole seconds
# that really passed, so it can pass a little early but never fail on a correct run.
now_ms() {
  local t=""
  if command -v perl >/dev/null 2>&1; then
    t="$(perl -MTime::HiRes=time -e 'printf "%d", time() * 1000' 2>/dev/null || true)"
  fi
  if ! is_uint "$t"; then t="$(( $(date +%s) * 1000 ))"; fi
  printf '%s' "$t"
}
# wait_status <payment id> <wanted status> [max tries]: bounded poll (default 40 x 0.25 s = 10 s); prints the last status seen.
wait_status() {
  local n=0 st="" max="${3:-40}"
  while [ "$n" -lt "$max" ]; do
    http_call GET "$BASE_URL/api/v1/payments/$1"
    st="$(json_val "$HTTP_BODY" status)"
    if [ "$st" = "$2" ]; then break; fi
    n=$((n + 1))
    sleep 0.25
  done
  printf '%s' "$st"
}
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-07 synchronous versus asynchronous confirmation =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- case 1: card (synchronous) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0507 1)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  S_CODE="$HTTP_CODE"; S_STATUS="$(json_val "$HTTP_BODY" status)"; S_MS="$HTTP_TIME_MS"
  echo "card: HTTP $S_CODE status=${S_STATUS:-?}"

  echo
  echo "-- case 2: UPI slow001@payplay without waiting (asynchronous, polled by the timeline tool) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  T0="$(now_ms)"
  pay "$(idem_key s0507 2)" "$(pay_json O1 99900 UPI slow001@payplay)"
  N_CODE="$HTTP_CODE"; N_STATUS="$(json_val "$HTTP_BODY" status)"; N_MS="$HTTP_TIME_MS"; N_ID="$(json_val "$HTTP_BODY" paymentId)"
  echo "UPI no wait: HTTP $N_CODE status=${N_STATUS:-?} payment=${N_ID:-?}"
  TL="$(run_tool timeline --base "$BASE_URL" --payment-id "$N_ID" --timeout-ms 8000)" || true
  T1="$(now_ms)"
  CONFIRM_MS=$((T1 - T0))
  echo "$TL"
  echo "wall clock from just before the request until the timeline saw the final status: $CONFIRM_MS ms"

  echo
  echo "-- case 3: UPI slow001@payplay with waitMs=3000 (the request waits for the confirmation) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay_wait "$(idem_key s0507 3)" "$(pay_json O1 99900 UPI slow001@payplay)" 3000
  W_CODE="$HTTP_CODE"; W_STATUS="$(json_val "$HTTP_BODY" status)"; W_MS="$HTTP_TIME_MS"
  echo "UPI waitMs=3000: HTTP $W_CODE status=${W_STATUS:-?}"

  echo
  echo "-- case 4: UPI slow001@payplay with waitMs=300 (the wait ends before the confirmation) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay_wait "$(idem_key s0507 4)" "$(pay_json O1 99900 UPI slow001@payplay)" 300
  P_CODE="$HTTP_CODE"; P_STATUS="$(json_val "$HTTP_BODY" status)"; P_MS="$HTTP_TIME_MS"; P_ID="$(json_val "$HTTP_BODY" paymentId)"
  P_LATER="$(wait_status "$P_ID" SUCCEEDED)"
  echo "UPI waitMs=300: HTTP $P_CODE status=${P_STATUS:-?}; later status=${P_LATER:-?}"

  echo
  echo "-- case 5: UPI never001@payplay (the callback is lost) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0507 5)" "$(pay_json O1 99900 UPI never001@payplay)"
  V_CODE="$HTTP_CODE"; V_ID="$(json_val "$HTTP_BODY" paymentId)"
  sleep 1
  http_call GET "$BASE_URL/api/v1/payments/$V_ID"
  V_STILL="$(json_val "$HTTP_BODY" status)"
  admin_reconcile
  V_REC="$HTTP_CODE"
  http_call GET "$BASE_URL/api/v1/payments/$V_ID"
  V_FINAL="$(json_val "$HTTP_BODY" status)"
  echo "never001: HTTP $V_CODE; after 1 s: ${V_STILL:-?}; reconcile HTTP $V_REC; then: ${V_FINAL:-?}"

  echo
  echo "-- case 6: UPI fail001@payplay (the provider confirms a decline) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0507 6)" "$(pay_json O1 99900 UPI fail001@payplay)"
  F_ID="$(json_val "$HTTP_BODY" paymentId)"
  F_FINAL="$(wait_status "$F_ID" DECLINED)"
  echo "fail001: final status ${F_FINAL:-?}"

  echo
  echo "REPORT ONLY (not asserted): card ${S_MS:-?} ms; UPI without wait ${N_MS:-?} ms to the 202; UPI waitMs=3000 ${W_MS:-?} ms; UPI waitMs=300 ${P_MS:-?} ms"
  echo "REPORT ONLY: timeline polls=$(kv "$TL" polls) elapsed_ms=$(kv "$TL" elapsed_ms)"

  echo
  echo "== Assertions =="
  assert_eq "card: 201 SUCCEEDED in the request" "201 SUCCEEDED" "$S_CODE $S_STATUS"
  assert_eq "card: status" "SUCCEEDED" "$S_STATUS"
  assert_eq "UPI without wait: 202 (accepted, not final)" "202" "$N_CODE"
  assert_eq "UPI without wait: status PENDING" "PENDING" "$N_STATUS"
  assert_eq "UPI without wait: the timeline ends SUCCEEDED" "SUCCEEDED" "$(kv "$TL" final_status)"
  assert_ge "UPI slow001: from the request to the final status at least 1000 ms (predicted about 1500)" "1000" "$CONFIRM_MS"
  assert_eq "UPI waitMs=3000: the request answers 201" "201" "$W_CODE"
  assert_eq "UPI waitMs=3000: status SUCCEEDED" "SUCCEEDED" "$W_STATUS"
  assert_eq "UPI waitMs=300: the request answers 202" "202" "$P_CODE"
  assert_eq "UPI waitMs=300: status PENDING when the wait ended" "PENDING" "$P_STATUS"
  assert_eq "UPI waitMs=300: SUCCEEDED later" "SUCCEEDED" "$P_LATER"
  assert_eq "never001: the request answers 202" "202" "$V_CODE"
  assert_eq "never001: still PENDING after one second (lost callback)" "PENDING" "$V_STILL"
  assert_eq "never001: reconcile answers 200" "200" "$V_REC"
  assert_eq "never001: reconciliation resolved the payment to SUCCEEDED" "SUCCEEDED" "$V_FINAL"
  assert_eq "fail001: the provider's decline arrives, payment DECLINED" "DECLINED" "$F_FINAL"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-08.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-08
# Title            : Invalid refunds are rejected
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A refund moves money OUT. The merchant (or an attacker with a stolen session, or a buggy client that retries) must never be able
#                    to refund a payment that did not succeed, refund more than was captured, or refund the same amount twice because a request
#                    was repeated. The rules live in the payment aggregate (status and remaining amount) and in the idempotency registry (a
#                    repeated request is answered, not executed again). This scenario tries every wrong refund and checks the vendor's own
#                    refund ledger, not only the HTTP answers.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    curl, port 20501 free. Not reachable, lab mode off or legacy engine (the legacy engine has the over-refund defect on purpose):
#                    the scenario prints how to start it and exits with status 2.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-08   or   bash scenarios/S05-08.sh)
# Commands         : lab_reset ; pay UPI never001@payplay on O1 (stays PENDING) and CARD tok_card_decline_001 on O2 (DECLINED) ; refund_pay on both ;
#                    lab_reset ; pay CARD tok_card_ok_001 on O1 ; refund_pay amounts 0, 100000, 30000, 69900, 100 ; replay of the 30000 request with
#                    the same key ; vendor_stat cardco refundedTotal ; GET /api/v1/payments/{id} ; refund_pay of PAY-999999
# Configuration key to change : refund rules in Payment.addRefund (status, refundable = amount - refundedAmount), the reason length 1..100 and the
#                    amount check in PaymentService.refund; idempotency scope "refund" in IdempotencyRegistry.
# Assertions       : 15 fixed assertions: refund of a PENDING payment 409 invalid_refund_state (1) and of a DECLINED payment the same (1); amount 0
#                    400 invalid_refund_amount (1); amount 100000 above the captured 99900: 422 refund_exceeds_captured (1); partial 30000: 201
#                    PARTIALLY_REFUNDED (1) with refundedAmount 30000 (1); the rest 69900: 201 REFUNDED (1) with refundedAmount 99900 (1); a
#                    further refund 409 invalid_refund_state (1); vendor refund total 99900 (1); replay of the 30000 request answers 200 (1) with
#                    Idempotent-Replay: true (1) and the vendor refund total is unchanged (1); the gateway refundedAmount is not above the
#                    amount (1); refund of an unknown payment 404 payment_not_found (1).
# Predicted outcome (PREDICTED, not measured): a PENDING or DECLINED payment accepts no refund (409). Amount 0 fails validation (400) before any
#                    state check; 100000 > refundable 99900 is 422. 30000 gives PARTIALLY_REFUNDED with refundedAmount 30000; 69900 brings the total
#                    to 99900 and the payment to REFUNDED (terminal); the next refund is 409. The replay of the first refund (same key, same body)
#                    returns the stored result (200) although the payment is REFUNDED now, because the idempotency claim precedes the state check;
#                    the vendor's refundedTotal stays 99900. An unknown but well-formed id is 404.
# Diagnostic hypotheses: refundedTotal above 99900 means a repeated request refunded again (the claim does not cover the refund) or the cumulative
#                    check uses the original amount only (the legacy defect); a 409 for the replay means the state check runs before the idempotency
#                    claim; 201 for the further refund means REFUNDED is not terminal; a 502 for a normal refund means the vendor refund failed
#                    (check vendor mode); amount 0 answering 422 means validation runs after the lookups.
# Fix              : keep refundable money in the aggregate and check it under the payment lock, claim the idempotency key before any provider call,
#                    send the vendor a refund reference derived from the gateway's own id (idempotent at the vendor), and record only confirmed refunds.
# Rollback         : n/a (in-memory payments only); POST /lab/reset clears them.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 5 to 15 seconds.
# Production adaptation: require a second approver above a threshold, rate-limit refunds per operator, reconcile refund ledgers with the provider
#                    daily, and keep a separate permission for refunds so that creating payments does not imply refunding them.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
refresh_urls
if ! wait_ready 10; then
  echo "S05-08 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
OUT="$(result_file S05-08)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-08 invalid refunds are rejected =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: refunds before success (PENDING and DECLINED payments) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0508 1)" "$(pay_json O1 99900 UPI never001@payplay)"
  PEND_ID="$(json_val "$HTTP_BODY" paymentId)"
  echo "pending payment: HTTP $HTTP_CODE id=${PEND_ID:-?} status=$(json_val "$HTTP_BODY" status)"
  pay "$(idem_key s0508 2)" "$(pay_json O2 250000 CARD tok_card_decline_001)"
  DECL_ID="$(json_val "$HTTP_BODY" paymentId)"
  echo "declined payment: HTTP $HTTP_CODE id=${DECL_ID:-?} status=$(json_val "$HTTP_BODY" status)"
  refund_pay "$PEND_ID" "$(idem_key s0508 3)" 1000 damaged
  R_PEND="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  refund_pay "$DECL_ID" "$(idem_key s0508 4)" 1000 damaged
  R_DECL="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  echo "refund of the pending payment: $R_PEND   refund of the declined payment: $R_DECL"

  echo
  echo "-- step 2: a succeeded payment of 99900 and wrong or partial refunds --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0508 5)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  ID="$(json_val "$HTTP_BODY" paymentId)"
  echo "payment: HTTP $HTTP_CODE id=${ID:-?} status=$(json_val "$HTTP_BODY" status)"
  refund_pay "$ID" "$(idem_key s0508 6)" 0 damaged
  R_ZERO="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  refund_pay "$ID" "$(idem_key s0508 7)" 100000 damaged
  R_OVER="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  echo "amount 0: $R_ZERO   amount 100000: $R_OVER"
  KEY1="$(idem_key s0508 8)"
  refund_pay "$ID" "$KEY1" 30000 damaged
  R1_CODE="$HTTP_CODE"; R1_STATUS="$(json_val "$HTTP_BODY" paymentStatus)"; R1_TOTAL="$(json_num "$HTTP_BODY" refundedAmount)"
  echo "refund 30000: HTTP $R1_CODE $HTTP_BODY"
  refund_pay "$ID" "$(idem_key s0508 9)" 69900 damaged
  R2_CODE="$HTTP_CODE"; R2_STATUS="$(json_val "$HTTP_BODY" paymentStatus)"; R2_TOTAL="$(json_num "$HTTP_BODY" refundedAmount)"
  echo "refund 69900: HTTP $R2_CODE $HTTP_BODY"
  refund_pay "$ID" "$(idem_key s0508 10)" 100 damaged
  R_MORE="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  echo "a further refund of 100: $R_MORE"
  V_BEFORE="$(vendor_stat cardco refundedTotal || true)"
  echo "vendor refundedTotal before the replay: ${V_BEFORE:-?}"

  echo
  echo "-- step 3: replay of the first refund request, unknown payment --"
  refund_pay "$ID" "$KEY1" 30000 damaged
  RP_CODE="$HTTP_CODE"; RP_HEADERS="$HTTP_HEADERS"
  echo "replay (same key, same body): HTTP $RP_CODE"
  V_AFTER="$(vendor_stat cardco refundedTotal || true)"
  echo "vendor refundedTotal after the replay: ${V_AFTER:-?}"
  http_call GET "$BASE_URL/api/v1/payments/$ID"
  G_REFUNDED="$(json_num "$HTTP_BODY" refundedAmount)"
  echo "gateway: payment $ID refundedAmount=${G_REFUNDED:-?} status=$(json_val "$HTTP_BODY" status)"
  refund_pay PAY-999999 "$(idem_key s0508 11)" 1000 damaged
  R_UNKNOWN="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  echo "unknown payment: $R_UNKNOWN"

  echo
  echo "== Assertions =="
  assert_eq "refund of a PENDING payment is refused" "409 invalid_refund_state" "$R_PEND"
  assert_eq "refund of a DECLINED payment is refused" "409 invalid_refund_state" "$R_DECL"
  assert_eq "refund amount 0 is refused" "400 invalid_refund_amount" "$R_ZERO"
  assert_eq "refund above the captured amount is refused" "422 refund_exceeds_captured" "$R_OVER"
  assert_eq "partial refund 30000: 201 PARTIALLY_REFUNDED" "201 PARTIALLY_REFUNDED" "$R1_CODE $R1_STATUS"
  assert_eq "partial refund: refundedAmount" "30000" "$R1_TOTAL"
  assert_eq "refund of the rest 69900: 201 REFUNDED" "201 REFUNDED" "$R2_CODE $R2_STATUS"
  assert_eq "refund of the rest: refundedAmount equals the captured amount" "99900" "$R2_TOTAL"
  assert_eq "a further refund of a REFUNDED payment is refused" "409 invalid_refund_state" "$R_MORE"
  assert_eq "vendor refund total equals the captured amount" "99900" "$V_BEFORE"
  assert_eq "replay of the first refund answers 200" "200" "$RP_CODE"
  assert_contains "replay carries Idempotent-Replay: true" "$RP_HEADERS" '^[Ii]dempotent-[Rr]eplay: *true'
  assert_eq "replay did not refund again at the vendor" "99900" "$V_AFTER"
  assert_le "gateway refunded total never exceeds the captured amount" "99900" "$G_REFUNDED"
  assert_eq "refund of an unknown payment" "404 payment_not_found" "$R_UNKNOWN"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-09.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-09
# Title            : The state machine and webhook safety
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A payment moves through a small set of states and the history must show exactly how it got there (support and audit read it).
#                    Providers call back by webhook, possibly twice, possibly late, possibly forged. A forged "payment succeeded" would ship goods
#                    for free; a duplicate must not apply twice; a late "failed" must not turn a succeeded payment into a failed one; a callback
#                    from the wrong provider must not touch someone else's payment. The State pattern makes illegal moves impossible, the HMAC
#                    signature and the remembered event id make the callbacks safe. Every webhook answers 2xx when it is merely useless, so the
#                    provider stops retrying.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Java 21 (lab tools: run_tool webhook signs the body from the file .run/webhook-secret; the secret is never printed or placed
#                    on a command line), curl, port 20501 free. Not reachable, lab mode off or legacy engine: exit status 2 with the start command.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-09   or   bash scenarios/S05-09.sh)
# Commands         : lab_reset ; pay CARD tok_card_ok_001 ; GET /api/v1/payments/{id}/events ; lab_reset ; pay UPI ok001@payplay with waitMs=3000 ;
#                    GET events ; lab_stat webhooks.applied ; lab_reset ; pay UPI never001@payplay on O1 and never002@payplay on O2 (both PENDING) ;
#                    run_tool webhook --provider upinet --merchant-ref ID --event payment.succeeded --event-id EID --secret-file .run/webhook-secret ;
#                    the same again, a late payment.failed, a bad signature (--bad-signature), provider walletly, provider nosuchpay
# Configuration key to change : the transition table in domain.state (PaymentStates), payplay.webhook-secret (generated by start.sh), the webhook
#                    rules in PaymentService.webhook (duplicate event id, provider mismatch, illegal transition).
# Assertions       : 18 fixed assertions: card events: CREATED->PENDING (1), PENDING->SUCCEEDED (1), exactly 2 events (1); UPI events: ends
#                    SUCCEEDED (1), exactly 2 events (1), webhooks.applied 1 (the transition came from the webhook) (1); on a PENDING never001
#                    payment: signed webhook applied (1), status SUCCEEDED (1), the same signed webhook is duplicate (1), a late payment.failed is
#                    ignored (1) with reason illegal_transition (1) and the status stays SUCCEEDED (1); on a PENDING never002 payment: a bad
#                    signature answers 401 (1), the status stays PENDING (1), webhooks.rejected >= 1 (1), a signed webhook sent as provider walletly
#                    is ignored (1) with reason provider_mismatch (1); an unknown provider answers 404 (1).
# Predicted outcome (PREDICTED, not measured): the card history is seq 1 CREATED->PENDING (SENT) and seq 2 PENDING->SUCCEEDED (PROVIDER_SUCCESS). The
#                    UPI history has the same two events, the second caused by the provider's callback (the simulator confirms after 200 ms and
#                    the in-process emitter signs and delivers it). The first signed webhook for the never001 payment is applied; repeating the
#                    same event id is a duplicate; payment.failed for a SUCCEEDED payment is not an allowed transition and is answered 200 ignored
#                    illegal_transition (a provider must get 2xx so that it stops retrying); a wrong signature is 401 and changes nothing; a
#                    correctly signed callback that arrives on the walletly path for an upinet payment is ignored provider_mismatch; a path with
#                    no such provider is 404 unknown_provider.
# Diagnostic hypotheses: a status other than SUCCEEDED after the late payment.failed means the state table allows SUCCEEDED -> FAILED; a duplicate
#                    answered applied means the event id is stored after the transition and not before the next request (or not stored per
#                    provider); 200 instead of 401 for the bad signature means the verify step is skipped or not constant-time compared to the
#                    wrong value; webhooks.applied 0 for the UPI payment means the simulator's confirmation did not reach the facade (check the
#                    webhook emitter and /lab/stats webhooks.rejected).
# Fix              : keep the transition table in one place (one class per state), verify the HMAC over the raw bytes before parsing, remember event
#                    ids per provider, answer useless callbacks 2xx with a reason, and audit every ignored one.
# Rollback         : n/a (in-memory payments only); POST /lab/reset clears them.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 15 to 30 seconds (the first call includes the lab tools build; one UPI wait of about 0.2 s).
# Production adaptation: add a timestamp to the signed material and a replay window, one secret per provider with rotation, a bounded event-id
#                    store with expiry, and a dead-letter queue plus alert for callbacks that are ignored as illegal transitions.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S05-09 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
OUT="$(result_file S05-09)"
status=0
# count_of <text> <fixed string>: number of occurrences, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
# signed_webhook <provider> <merchantRef> <event> <eventId>: the lab tool signs the body with the secret read from .run/webhook-secret.
signed_webhook() {
  run_tool webhook --base "$BASE_URL" --provider "$1" --merchant-ref "$2" --event "$3" --event-id "$4" --secret-file .run/webhook-secret || true
}
# status_of <payment id>: prints the current status.
status_of() { http_call GET "$BASE_URL/api/v1/payments/$1"; json_val "$HTTP_BODY" status; }
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-09 the state machine and webhook safety =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: event history of a card payment --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0509 1)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  C_ID="$(json_val "$HTTP_BODY" paymentId)"
  http_call GET "$BASE_URL/api/v1/payments/$C_ID/events"
  C_EVENTS="$HTTP_BODY"
  echo "card $C_ID events: $C_EVENTS"

  echo
  echo "-- step 2: event history of a UPI payment confirmed by the provider's callback --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay_wait "$(idem_key s0509 2)" "$(pay_json O1 99900 UPI ok001@payplay)" 3000
  U_ID="$(json_val "$HTTP_BODY" paymentId)"
  http_call GET "$BASE_URL/api/v1/payments/$U_ID/events"
  U_EVENTS="$HTTP_BODY"
  # The waiting request is released the moment the payment turns SUCCEEDED; the webhook counter is written a moment later by the
  # callback thread (after the listeners ran), so poll it (bounded: 20 x 0.1 s) instead of reading it once.
  U_APPLIED=""
  POLLS=0
  while [ "$POLLS" -lt 20 ]; do
    U_APPLIED="$(lab_stat webhooks.applied || true)"
    if [ "$U_APPLIED" = "1" ]; then break; fi
    POLLS=$((POLLS + 1))
    sleep 0.1
  done
  echo "UPI $U_ID events: $U_EVENTS"
  echo "webhooks.applied=${U_APPLIED:-?}"

  echo
  echo "-- step 3: webhook rules on two PENDING payments (never001 on O1, never002 on O2: the vendor sends no callback) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0509 3)" "$(pay_json O1 99900 UPI never001@payplay)"
  P1="$(json_val "$HTTP_BODY" paymentId)"
  echo "O1: HTTP $HTTP_CODE id=${P1:-?} status=$(json_val "$HTTP_BODY" status)"
  pay "$(idem_key s0509 4)" "$(pay_json O2 250000 UPI never002@payplay)"
  P2="$(json_val "$HTTP_BODY" paymentId)"
  echo "O2: HTTP $HTTP_CODE id=${P2:-?} status=$(json_val "$HTTP_BODY" status)"
  E1="$(idem_key s0509-evt 1)"
  W1="$(signed_webhook upinet "$P1" payment.succeeded "$E1")"
  S1="$(status_of "$P1")"
  echo "signed payment.succeeded: result=$(kv "$W1" result) status=${S1:-?}"
  W2="$(signed_webhook upinet "$P1" payment.succeeded "$E1")"
  echo "the same event id again: result=$(kv "$W2" result)"
  W3="$(signed_webhook upinet "$P1" payment.failed "$(idem_key s0509-evt 2)")"
  S3="$(status_of "$P1")"
  echo "late payment.failed: result=$(kv "$W3" result) reason=$(kv "$W3" reason) status=${S3:-?}"
  W4="$(run_tool webhook --base "$BASE_URL" --provider upinet --merchant-ref "$P2" --event payment.succeeded --event-id "$(idem_key s0509-evt 3)" --bad-signature)" || true
  S4="$(status_of "$P2")"
  REJECTED="$(lab_stat webhooks.rejected || true)"
  echo "bad signature on $P2: http_status=$(kv "$W4" http_status) status=${S4:-?} webhooks.rejected=${REJECTED:-?}"
  W5="$(signed_webhook walletly "$P2" payment.succeeded "$(idem_key s0509-evt 4)")"
  echo "signed callback on the walletly path for an upinet payment: result=$(kv "$W5" result) reason=$(kv "$W5" reason)"
  W6="$(signed_webhook nosuchpay "$P2" payment.succeeded "$(idem_key s0509-evt 5)")"
  echo "unknown provider: http_status=$(kv "$W6" http_status)"

  echo
  echo "== Assertions =="
  assert_contains "card history: CREATED -> PENDING" "$C_EVENTS" '"from" *: *"CREATED" *, *"to" *: *"PENDING"'
  assert_contains "card history: PENDING -> SUCCEEDED" "$C_EVENTS" '"from" *: *"PENDING" *, *"to" *: *"SUCCEEDED"'
  assert_eq "card history: exactly 2 events (seq 1 and 2)" "2" "$(count_of "$C_EVENTS" '"seq"')"
  assert_contains "UPI history: ends SUCCEEDED" "$U_EVENTS" '"to" *: *"SUCCEEDED"'
  assert_eq "UPI history: exactly 2 events" "2" "$(count_of "$U_EVENTS" '"seq"')"
  assert_eq "UPI: the transition was applied through the webhook" "1" "$U_APPLIED"
  assert_eq "signed webhook on a PENDING payment is applied" "applied" "$(kv "$W1" result)"
  assert_eq "after the webhook the payment is SUCCEEDED" "SUCCEEDED" "$S1"
  assert_eq "the same signed webhook again is a duplicate" "duplicate" "$(kv "$W2" result)"
  assert_eq "late payment.failed for a SUCCEEDED payment is ignored" "ignored" "$(kv "$W3" result)"
  assert_eq "late payment.failed: reason" "illegal_transition" "$(kv "$W3" reason)"
  assert_eq "late payment.failed: the status stays SUCCEEDED" "SUCCEEDED" "$S3"
  assert_eq "bad signature answers 401" "401" "$(kv "$W4" http_status)"
  assert_eq "bad signature: the payment stays PENDING" "PENDING" "$S4"
  assert_ge "bad signature: webhooks.rejected counted" "1" "$REJECTED"
  assert_eq "webhook on another provider's path is ignored" "ignored" "$(kv "$W5" result)"
  assert_eq "webhook on another provider's path: reason" "provider_mismatch" "$(kv "$W5" reason)"
  assert_eq "webhook for an unknown provider answers 404" "404" "$(kv "$W6" http_status)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-10.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-10
# Title            : Observer: listeners observe, never break the payment
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : Around a payment there are side jobs: an audit trail, a receipt for the shopper, metrics counters. If the payment code calls
#                    each of them directly, a bug in the receipt printer can fail a payment that the provider has already approved (money taken,
#                    order not confirmed). With the Observer pattern the payment publishes domain events and the listeners subscribe; a listener
#                    that throws is caught and counted, the payment and the other listeners carry on. The receipt must also be issued exactly
#                    once even if the same SUCCEEDED transition is reported again by a duplicate callback.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Java 21 (lab tools: run_tool webhook, secret read from .run/webhook-secret, never printed), curl, port 20501 free.
#                    Not reachable, lab mode off or legacy engine: exit status 2 with the start command.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-10   or   bash scenarios/S05-10.sh)
# Commands         : lab_reset ; pay CARD tok_card_ok_001 ; lab_stat bus.byType.payment.created, bus.byType.payment.state_changed, receipts.issued ;
#                    lab_reset ; POST /lab/listeners/faulty?enabled=true ; pay CARD ; lab_stat bus.listenerFailures and the same counters ;
#                    lab_reset ; pay UPI never001@payplay ; run_tool webhook (payment.succeeded, the same event id again, a new event id) ;
#                    lab_stat receipts.issued
#                    (the audit trail of one payment is held by the AuditTrailListener; the scenario reads the event bus counters that the same
#                    event stream feeds, because the trail itself has no HTTP endpoint)
# Configuration key to change : POST /lab/listeners/faulty?enabled=true|false (lab only), the subscription list in ServiceBeans, the receipt rule
#                    in ReceiptListener (one receipt per payment on its first state change to SUCCEEDED).
# Assertions       : 15 fixed assertions: one card payment publishes payment.created once (1), payment.state_changed twice (1) and issues 1
#                    receipt (1); faulty listener: enabling answers 200 (1), the payment still answers 201 (1) and is SUCCEEDED (1),
#                    bus.listenerFailures >= 1 (1), the other listeners still saw payment.created once (1), payment.state_changed twice (1) and
#                    issued 1 receipt (1); receipts: after a signed webhook applied to a PENDING UPI payment receipts.issued is 1 (1) and
#                    applied was the answer (1), the duplicate event id is answered duplicate (1), a new event id for the same status is ignored (1),
#                    receipts.issued is still 1 (1).
# Predicted outcome (PREDICTED, not measured): a card payment publishes payment.created, then payment.state_changed (CREATED->PENDING) and
#                    payment.state_changed (PENDING->SUCCEEDED); the receipt listener issues one receipt. With the faulty listener enabled, it
#                    throws on every event, the bus counts the failures (at least 3) and keeps calling the remaining listeners, so counters and
#                    receipt are unchanged and the payment is 201 SUCCEEDED. The UPI payment gets its single receipt when the first signed callback
#                    moves it to SUCCEEDED; the duplicate callback and a second callback with a new event id publish no new SUCCEEDED transition,
#                    so the receipt count stays 1.
# Diagnostic hypotheses: a 500 for the payment with the faulty listener on means the bus propagates a listener exception (the coupling this
#                    pattern removes); counters lower than without the fault mean the bus stops at the first failing listener; receipts.issued 2
#                    means the receipt listener issues on every SUCCEEDED event instead of on the first one per payment; byType counters missing
#                    entirely mean the flat key names differ (open GET /lab/stats?format=flat and compare with bus.byType.<type>).
# Fix              : catch and count every listener exception at the bus, keep listener work off the payment's critical section, make listeners
#                    idempotent per payment, and alert on listenerFailures (known defect 11: the bus is synchronous, so a SLOW listener still
#                    slows the payment; only failures are isolated).
# Rollback         : POST /lab/listeners/faulty?enabled=false (POST /lab/reset also turns the faulty listener off).
# Cleanup          : the trap switches the faulty listener off again and kills background jobs; no application restart. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 to 25 seconds (the first call includes the lab tools build).
# Production adaptation: publish events to a durable queue so that listeners run asynchronously with retry and a dead-letter queue, version the
#                    event schema, and make the receipt service consume events idempotently by payment id.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S05-10 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
OUT="$(result_file S05-10)"
status=0
# bus_count <event type>: counter of the event bus from /lab/stats (flat path bus.byType.<type>), 0 when the type was never published.
bus_count() { local v; v="$(lab_stat "bus.byType.$1" 2>/dev/null || true)"; printf '%s' "${v:-0}"; }
{
  scenario_cleanup() {
    kill_background_jobs
    # the faulty listener is lab state; leave it off whatever happened (POST /lab/reset would do the same)
    ( http_call POST "$BASE_URL/lab/listeners/faulty?enabled=false" ) >/dev/null 2>&1 || true
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-10 observer: listeners observe, never break the payment =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: one card payment, events seen by the listeners --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0510 1)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  echo "payment: HTTP $HTTP_CODE status=$(json_val "$HTTP_BODY" status)"
  N_CREATED="$(bus_count payment.created)"
  N_CHANGED="$(bus_count payment.state_changed)"
  N_RECEIPTS="$(lab_stat receipts.issued || true)"
  echo "payment.created=$N_CREATED payment.state_changed=$N_CHANGED receipts.issued=${N_RECEIPTS:-?}"

  echo
  echo "-- step 2: the faulty listener throws on every event; the payment must still succeed --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  http_call POST "$BASE_URL/lab/listeners/faulty?enabled=true"
  F_ENABLE="$HTTP_CODE"
  echo "enable faulty listener: HTTP $F_ENABLE $HTTP_BODY"
  pay "$(idem_key s0510 2)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  F_CODE="$HTTP_CODE"; F_STATUS="$(json_val "$HTTP_BODY" status)"
  F_FAILURES="$(lab_stat bus.listenerFailures || true)"
  F_CREATED="$(bus_count payment.created)"
  F_CHANGED="$(bus_count payment.state_changed)"
  F_RECEIPTS="$(lab_stat receipts.issued || true)"
  echo "payment: HTTP $F_CODE status=${F_STATUS:-?}   listenerFailures=${F_FAILURES:-?}"
  echo "payment.created=$F_CREATED payment.state_changed=$F_CHANGED receipts.issued=${F_RECEIPTS:-?}"
  http_call POST "$BASE_URL/lab/listeners/faulty?enabled=false"

  echo
  echo "-- step 3: one receipt per payment, also after duplicate callbacks --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0510 3)" "$(pay_json O1 99900 UPI never001@payplay)"
  P_ID="$(json_val "$HTTP_BODY" paymentId)"
  echo "UPI never001: HTTP $HTTP_CODE id=${P_ID:-?} status=$(json_val "$HTTP_BODY" status)"
  EID="$(idem_key s0510-evt 1)"
  W1="$(run_tool webhook --base "$BASE_URL" --provider upinet --merchant-ref "$P_ID" --event payment.succeeded --event-id "$EID" --secret-file .run/webhook-secret)" || true
  R_ONE="$(lab_stat receipts.issued || true)"
  echo "first callback: result=$(kv "$W1" result)   receipts.issued=${R_ONE:-?}"
  W2="$(run_tool webhook --base "$BASE_URL" --provider upinet --merchant-ref "$P_ID" --event payment.succeeded --event-id "$EID" --secret-file .run/webhook-secret)" || true
  echo "same event id again: result=$(kv "$W2" result)"
  W3="$(run_tool webhook --base "$BASE_URL" --provider upinet --merchant-ref "$P_ID" --event payment.succeeded --event-id "$(idem_key s0510-evt 2)" --secret-file .run/webhook-secret)" || true
  R_AFTER="$(lab_stat receipts.issued || true)"
  echo "new event id, same status: result=$(kv "$W3" result) reason=$(kv "$W3" reason)   receipts.issued=${R_AFTER:-?}"

  echo
  echo "== Assertions =="
  assert_eq "card payment: payment.created published once" "1" "$N_CREATED"
  assert_eq "card payment: payment.state_changed published twice" "2" "$N_CHANGED"
  assert_eq "card payment: one receipt issued" "1" "$N_RECEIPTS"
  assert_eq "faulty listener: enabling answers 200" "200" "$F_ENABLE"
  assert_eq "faulty listener: the payment still answers 201" "201" "$F_CODE"
  assert_eq "faulty listener: the payment is SUCCEEDED" "SUCCEEDED" "$F_STATUS"
  assert_ge "faulty listener: failures were counted, not propagated" "1" "$F_FAILURES"
  assert_eq "faulty listener: the other listeners still saw payment.created" "1" "$F_CREATED"
  assert_eq "faulty listener: the other listeners still saw payment.state_changed twice" "2" "$F_CHANGED"
  assert_eq "faulty listener: the receipt was still issued" "1" "$F_RECEIPTS"
  assert_eq "receipt: the first signed callback is applied" "applied" "$(kv "$W1" result)"
  assert_eq "receipt: one receipt after the callback moved the payment to SUCCEEDED" "1" "$R_ONE"
  assert_eq "receipt: the same event id is a duplicate" "duplicate" "$(kv "$W2" result)"
  assert_eq "receipt: a new event id for the same status is ignored" "ignored" "$(kv "$W3" result)"
  assert_eq "receipt: still exactly one receipt after the duplicate callbacks" "1" "$R_AFTER"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-11.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-11
# Title            : Every pattern has code and a test
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A design that is described in a document but not found in the code (or found in the code but not guarded by a test) rots: the
#                    next change quietly breaks the structure that made the gateway cheap to extend. This scenario asks the RUNNING application
#                    which design pattern each class implements (the lab pattern catalogue checks every class name with Class.forName inside the
#                    packaged jar) and runs the architecture rules test, which reads the sources and fails when a package imports something it
#                    must not know (domain knows nobody, core never imports a vendor, api never imports the legacy engine).
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Java 21, Maven (the architecture rules test is run through bash scripts/test.sh --class ArchitectureRulesTest, about a minute
#                    on a cold build), curl, port 20501 free. The full test suite is NOT run here (bash scripts/test.sh does that).
#                    Not reachable, lab mode off or legacy engine: exit status 2 with the start command.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-11   or   bash scenarios/S05-11.sh)
# Commands         : GET /lab/patterns ; bash scripts/test.sh --class ArchitectureRulesTest (prints tests_run=N failures=N errors=N skipped=N)
# Configuration key to change : the pattern catalogue in the lab controller (class names per pattern), the import rules in ArchitectureRulesTest.
# Assertions       : 17 fixed assertions: GET /lab/patterns answers 200 (1); the catalogue names each of the 11 groups: Strategy, Factory, Adapter,
#                    Decorator, Observer, Builder, State, Template Method, Dependency Inversion, SOLID, GRASP (11); no listed class has exists
#                    false (1); at least 11 entries have exists true (1); the architecture test reports failures 0 (1), errors 0 (1) and tests_run
#                    >= 1 (1).
# Predicted outcome (PREDICTED, not measured): the catalogue lists the eleven groups with fully qualified class names, every class is found in the
#                    fat jar (exists true, check C-20), none is missing; the architecture rules test runs a handful of tests and all pass.
# Diagnostic hypotheses: an "exists":false entry names a class that was renamed or removed (the catalogue and the code drifted apart) or a class
#                    that Class.forName cannot see in the fat jar (a repackaging problem); failures > 0 in the architecture test means a forbidden import was added
#                    (the last 25 lines of the test output are printed above the assertions and name the rule); tests_run 0 means the test class was not
#                    found (wrong class name) or surefire did not run; a missing group name means the catalogue was edited without the pattern.
# Fix              : keep the catalogue next to the code it describes, make the architecture test part of every build, and fix the dependency, not
#                    the rule, when it fails.
# Rollback         : n/a (read only; the test run only writes under target/).
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 30 seconds to 2 minutes (the test run compiles when target/ is stale).
# Production adaptation: use an architecture-testing library (for example ArchUnit) in a real project, publish the rule set as part of the
#                    engineering handbook, and track the number of rule violations waived by exception.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
if ! command -v mvn >/dev/null 2>&1; then
  echo "S05-11 precondition failed: mvn (Maven) is not on the PATH; the architecture rules test needs it." >&2
  exit 2
fi
refresh_urls
if ! wait_ready 10; then
  echo "S05-11 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
OUT="$(result_file S05-11)"
status=0
# count_of <text> <extended regex>: number of matches, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-11 every pattern has code and a test =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: the pattern catalogue of the running application (GET /lab/patterns) --"
  http_call GET "$BASE_URL/lab/patterns"
  P_CODE="$HTTP_CODE"; P_BODY="$HTTP_BODY"
  P_MISSING="$(count_of "$P_BODY" '"exists" *: *false')"
  P_FOUND="$(count_of "$P_BODY" '"exists" *: *true')"
  echo "HTTP $P_CODE   classes found=$P_FOUND   classes missing=$P_MISSING"
  echo "$P_BODY"

  echo
  echo "-- step 2: the architecture rules test (bash scripts/test.sh --class ArchitectureRulesTest) --"
  T_OUT="$(bash scripts/test.sh --class ArchitectureRulesTest 2>&1)" || true
  echo "$T_OUT" | tail -n 25

  echo
  echo "== Assertions =="
  assert_eq "GET /lab/patterns answers 200" "200" "$P_CODE"
  # The group name must stand alone as a word: a class name such as RoutingStrategy or PaymentState must not satisfy the check.
  assert_contains "catalogue group: Strategy" "$P_BODY" '(^|[^A-Za-z])Strategy([^A-Za-z]|$)'
  assert_contains "catalogue group: Factory" "$P_BODY" '(^|[^A-Za-z])Factory([^A-Za-z]|$)'
  assert_contains "catalogue group: Adapter" "$P_BODY" '(^|[^A-Za-z])Adapter([^A-Za-z]|$)'
  assert_contains "catalogue group: Decorator" "$P_BODY" '(^|[^A-Za-z])Decorator([^A-Za-z]|$)'
  assert_contains "catalogue group: Observer" "$P_BODY" '(^|[^A-Za-z])Observer([^A-Za-z]|$)'
  assert_contains "catalogue group: Builder" "$P_BODY" '(^|[^A-Za-z])Builder([^A-Za-z]|$)'
  assert_contains "catalogue group: State" "$P_BODY" '(^|[^A-Za-z])State([^A-Za-z]|$)'
  assert_contains "catalogue group: Template Method" "$P_BODY" 'Template Method'
  assert_contains "catalogue group: Dependency Inversion" "$P_BODY" 'Dependency Inversion'
  assert_contains "catalogue group: SOLID" "$P_BODY" 'SOLID'
  assert_contains "catalogue group: GRASP" "$P_BODY" 'GRASP'
  assert_eq "no listed class is missing (exists false)" "0" "$P_MISSING"
  assert_ge "at least 11 listed classes exist (exists true)" "11" "$P_FOUND"
  assert_eq "architecture rules test: failures" "0" "$(kv "$T_OUT" failures)"
  assert_eq "architecture rules test: errors" "0" "$(kv "$T_OUT" errors)"
  assert_ge "architecture rules test: tests_run" "1" "$(kv "$T_OUT" tests_run)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S05-12.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S05-12
# Title            : Input hardening and secrets
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A payment API is attacked first at its edges: oversized bodies, ambiguous JSON, wrong media types, forged callbacks, and
#                    probes that try to make the server reveal itself (stack traces, class names) or the shopper's instrument (echoed card number
#                    in an error message, which then lands in logs and support tickets). Every bad input must get the same predictable error body
#                    (status, error code, message) and nothing more. The two secrets of the gateway (webhook secret, admin token) must never travel
#                    in a response or reach the log. This scenario sends twelve bad inputs and then searches everything it received, and the
#                    application log, for the secrets (without ever printing them).
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    curl, port 20501 free, and the files .run/webhook-secret, .run/admin-token (mode 600, written by start.sh) and
#                    .run/logs/app.log. The secrets are only read by grep -f (patterns from a file) and by admin_reconcile (curl -K - stdin):
#                    they never appear on a command line or in this scenario's output. Not reachable, lab mode off, legacy engine or a file
#                    missing: exit status 2 with the start command.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-12   or   bash scenarios/S05-12.sh)
# Commands         : twelve requests (pay with a bad Idempotency-Key, waitMs=99999, truncated JSON, an unknown property, amount as a string, a body of
#                    about 5000 bytes, Transfer-Encoding: chunked (no Content-Length), Content-Type text/plain, unknown order O9, amount 5000 for
#                    O1, a 16-digit instrument for CARD, and POST /webhooks/upinet with a wrong signature) ; admin_reconcile ; grep -c -F -f
#                    .run/webhook-secret and .run/admin-token over the collected responses and over .run/logs/app.log
# Configuration key to change : the 4096-byte limit and the Content-Length rule in BodyLimitFilter, the strict mapper in the web layer,
#                    payplay.webhook-secret / payplay.admin-token (environment PAYPLAY_WEBHOOK_SECRET / PAYPLAY_ADMIN_TOKEN, generated by start.sh).
# Assertions       : 19 fixed assertions: the twelve bad inputs, each as one assertion on the exact status and error code: 400 invalid_idempotency_key,
#                    400 invalid_wait, 400 malformed_json, 400 invalid_request (unknown property), 400 invalid_request (wrong type), 413
#                    payload_too_large, 411 length_required, 415 unsupported_media_type, 404 unknown_order, 422 amount_mismatch, 400
#                    invalid_instrument, 401 webhook_signature_invalid (12); the PAN-like value is not echoed in its error body (1); no response
#                    body contains a stack trace or class name (1); the admin reconcile with the token from the file answers 200 (1); the webhook
#                    secret and the admin token each occur 0 times in all collected responses (2) and in .run/logs/app.log (2).
# Predicted outcome (PREDICTED, not measured): the size and length filter answers first (413, 411), then the media type (415), then the JSON syntax
#                    (400 malformed_json) and shape (400 invalid_request for an unknown property or a wrong type), then the headers (400
#                    invalid_idempotency_key, 400 invalid_wait), then business validation in the contract order (404 unknown_order, 422
#                    amount_mismatch, 400 invalid_instrument). The instrument is never in a message. A wrong webhook signature is 401 before the
#                    body is interpreted. No body has a stack trace, package name or class name. Both secret counters are 0 in the responses and
#                    in the log.
# Diagnostic hypotheses: 400 instead of 413 for the large body means the body is parsed before the size check; 500 for malformed JSON means a raw
#                    parser exception reaches the handler (the contract says every error has the same body); a secret count above 0 names the
#                    file: a response header or body that echoes configuration, or a log line from a startup banner or a debug statement; an
#                    instrument echo means a validation message includes the input value.
# Fix              : one exception handler that maps every failure to the fixed error body, validation messages that never include user input
#                    or secrets, size and media-type checks before any parsing, and secrets only through the environment or files with mode 600.
# Rollback         : n/a (the scenario creates no payment: every request is refused before a payment exists).
# Cleanup          : the trap kills background jobs and deletes the temporary file with the collected responses. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 seconds.
# Production adaptation: add a secret scanner to the pipeline and to log shipping, rotate secrets, run a fuzzer (schema-based) against the
#                    API in CI, and terminate TLS in front of the service because this lab speaks cleartext HTTP on loopback only (known defect 14).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
refresh_urls
if ! wait_ready 10; then
  echo "S05-12 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
for f in .run/webhook-secret .run/admin-token .run/logs/app.log; do
  if [ ! -s "$f" ]; then
    echo "S05-12 precondition failed: $f is missing or empty (start the runtime with: bash scripts/start.sh --lab)." >&2
    exit 2
  fi
done
OUT="$(result_file S05-12)"
status=0
RESP=".run/results/s0512-$$-responses.txt"
GOOD='{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
PAN="1234567890123456"
# rec: append the headers and body of the last http_call to the collection that is searched for secrets and stack traces at the end.
rec() { printf '%s\n%s\n' "$HTTP_HEADERS" "$HTTP_BODY" >> "$RESP"; }
# The requests below use pay and pay_wait of scripts/lib.sh: they add 'Content-Type: application/json' only when no extra Content-Type
# header is given (curl would otherwise send BOTH headers and the server would see the first, the JSON one, so the text/plain case
# would never reach the 415 check).
{
  scenario_cleanup() {
    kill_background_jobs
    rm -f "$RESP"
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-12 input hardening and secrets =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  mkdir -p .run/results
  : > "$RESP"

  echo
  echo "-- step 1: twelve bad inputs --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "short" "$GOOD"; rec
  R1="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  pay_wait "$(idem_key s0512 2)" "$GOOD" 99999; rec
  R2="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  pay "$(idem_key s0512 3)" '{"orderId":"O1","amount":'; rec
  R3="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  pay "$(idem_key s0512 4)" '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001","bogus":1}'; rec
  R4="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  pay "$(idem_key s0512 5)" '{"orderId":"O1","amount":"99900","currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'; rec
  R5="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  PAD="$(printf '%05000d' 0)"
  pay "$(idem_key s0512 6)" "{\"orderId\":\"O1\",\"padding\":\"$PAD\"}"; rec
  R6="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  # chunked transfer: curl sends no Content-Length, which the gateway must refuse before it looks at anything else
  pay "$(idem_key s0512 7)" "$GOOD" -H 'Transfer-Encoding: chunked'; rec
  R7="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  pay "$(idem_key s0512 8)" "$GOOD" -H 'Content-Type: text/plain'; rec
  R8="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  pay "$(idem_key s0512 9)" "$(pay_json O9 99900 CARD tok_card_ok_001)"; rec
  R9="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  pay "$(idem_key s0512 10)" "$(pay_json O1 5000 CARD tok_card_ok_001)"; rec
  R10="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  pay "$(idem_key s0512 11)" "$(pay_json O1 99900 CARD "$PAN")"; rec
  R11="$HTTP_CODE $(json_val "$HTTP_BODY" error)"; PAN_BODY="$HTTP_BODY"
  BAD_SIG="$(printf '%064d' 0)"
  http_call POST "$BASE_URL/webhooks/upinet" -H "X-Provider-Signature: $BAD_SIG" -H 'Content-Type: application/json' \
    --data '{"eventId":"s0512-evt-0001","merchantRef":"PAY-000001","event":"payment.succeeded"}'; rec
  R12="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  echo "1 bad key: $R1"; echo "2 bad wait: $R2"; echo "3 truncated JSON: $R3"; echo "4 unknown property: $R4"
  echo "5 amount as string: $R5"; echo "6 oversize body: $R6"; echo "7 chunked, no Content-Length: $R7"; echo "8 text/plain: $R8"
  echo "9 unknown order: $R9"; echo "10 amount mismatch: $R10"; echo "11 16-digit instrument: $R11"; echo "12 bad webhook signature: $R12"

  echo
  echo "-- step 2: admin endpoint with the token from the file (the token is sent through curl -K - stdin) --"
  admin_reconcile; rec
  ADMIN_CODE="$HTTP_CODE"
  echo "admin reconcile: HTTP $ADMIN_CODE"

  echo
  echo "-- step 3: search everything received, and the application log, for the two secrets (counts only; values never printed) --"
  ALL_TEXT="$(cat "$RESP")"
  # grep -f reads the pattern from the file: the secret is never an argument. -c counts matching lines; grep exits 1 when there are none.
  WS_RESP="$(grep -c -F -f .run/webhook-secret "$RESP" || true)"
  AT_RESP="$(grep -c -F -f .run/admin-token "$RESP" || true)"
  WS_LOG="$(grep -c -F -f .run/webhook-secret .run/logs/app.log || true)"
  AT_LOG="$(grep -c -F -f .run/admin-token .run/logs/app.log || true)"
  echo "webhook secret: responses=${WS_RESP:-?} log=${WS_LOG:-?}   admin token: responses=${AT_RESP:-?} log=${AT_LOG:-?}"

  echo
  echo "== Assertions =="
  assert_eq "1 bad Idempotency-Key" "400 invalid_idempotency_key" "$R1"
  assert_eq "2 waitMs out of range" "400 invalid_wait" "$R2"
  assert_eq "3 truncated JSON" "400 malformed_json" "$R3"
  assert_eq "4 unknown property" "400 invalid_request" "$R4"
  assert_eq "5 amount given as a string" "400 invalid_request" "$R5"
  assert_eq "6 body above 4096 bytes" "413 payload_too_large" "$R6"
  assert_eq "7 no Content-Length (chunked)" "411 length_required" "$R7"
  assert_eq "8 media type text/plain" "415 unsupported_media_type" "$R8"
  assert_eq "9 unknown order" "404 unknown_order" "$R9"
  assert_eq "10 amount differs from the order total" "422 amount_mismatch" "$R10"
  assert_eq "11 16-digit instrument for CARD" "400 invalid_instrument" "$R11"
  assert_eq "12 wrong webhook signature" "401 webhook_signature_invalid" "$R12"
  assert_not_contains "the PAN-like instrument is not echoed in its error body" "$PAN_BODY" "$PAN"
  assert_not_contains "no response contains a stack trace or class name" "$ALL_TEXT" 'Exception|[A-Za-z]+Error:|(^|[^A-Za-z])at [a-z]+\.[a-z]+\.|com\.senior|org\.springframework|java\.(lang|util|io)|jakarta\.|tools\.jackson|\.java:[0-9]+'
  assert_eq "admin reconcile with the token from the file answers 200" "200" "$ADMIN_CODE"
  assert_eq "the webhook secret occurs in no response" "0" "$WS_RESP"
  assert_eq "the admin token occurs in no response" "0" "$AT_RESP"
  assert_eq "the webhook secret occurs nowhere in .run/logs/app.log" "0" "$WS_LOG"
  assert_eq "the admin token occurs nowhere in .run/logs/app.log" "0" "$AT_LOG"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scripts/build.sh`

`````bash
#!/usr/bin/env bash
# build.sh - builds the PayPlay module once: mvn -q -Dmaven.test.skip=true package (from the project root).
#
# Usage (from week-05):  bash scripts/build.sh
# Needs JDK 21 and Maven (whatever 'java' and 'mvn' are on PATH; JAVA_HOME is never read or changed) and, on the first run, internet
# access so Maven can download the pinned dependencies. No Maven Wrapper is committed.
# Expected artefacts (printed, and checked after the build):
#   target/payplay.jar                                      Spring Boot repackaged jar (java -jar, REST 20501)
#   target/classes/com/senior/payplay/lab/Cli.class         lab tools (java -cp target/classes, JDK classes only)
# Idempotent: running it again rebuilds only what Maven finds changed. The artefacts are touched afterwards so that lib.sh ensure_built
# (which compares source and pom.xml times with the artefacts) does not rebuild an unchanged tree.
# Tests are neither compiled nor run here (-Dmaven.test.skip=true, so a broken test source never blocks the lab); run them with: bash scripts/test.sh
# Exit status: 0 built and all artefacts present; 1 build failed or an artefact is missing.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

require_java21
need_cmd mvn

log "building: mvn -q -Dmaven.test.skip=true package   (in $PROJECT_DIR)"
if ! ( cd "$PROJECT_DIR" && mvn -q -Dmaven.test.skip=true package ); then
  die "Maven build failed; see the output above (first run: internet access is needed; check C-01 in docs/17-VERIFICATION.md)"
fi

missing=0
while IFS= read -r art; do
  if [ -e "$art" ]; then
    touch "$art"
    log "artefact ok:      ${art#"$PROJECT_DIR"/}"
  else
    log "artefact MISSING: ${art#"$PROJECT_DIR"/}"
    missing=1
  fi
done < <(build_artefacts)
[ "$missing" -eq 0 ] || die "the build finished but some artefacts are missing (see above)"
log "build complete"
`````

## `scripts/health.sh`

`````bash
#!/usr/bin/env bash
# health.sh - prints the health of the PayPlay application.
#
# Usage (from week-05):  bash scripts/health.sh
# Output (one key=value per line):
#   engine=<refactored|legacy|none>   routing=<mode|none>   providers=<list|none>   lab=<true|false>   (from .run/, the values at start)
#   app=UP|DOWN    GET /actuator/health on 127.0.0.1:20501 answers {"status":"UP"}
# Exit status: 0 when the application is UP; 1 when it is recorded as started (pid file) or running but does not answer UP;
#              2 when it is not running at all (no pid file, no live process).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

refresh_urls
RECORDED="false"
ALIVE="false"
[ -f "$APP_PID_FILE" ] && RECORDED="true"
if app_pid >/dev/null 2>&1; then ALIVE="true"; fi

APP="DOWN"
if [ "$RECORDED" = "true" ] || [ "$ALIVE" = "true" ]; then
  if printf '%s' "$(curl -sS --max-time 3 "$BASE_URL/actuator/health" 2>/dev/null || true)" | grep -Eq '"status" *: *"UP"'; then
    APP="UP"
  fi
fi

echo "engine=$ENGINE"
echo "routing=$ROUTING"
echo "providers=$PROVIDERS"
echo "lab=$LAB_ENABLED"
echo "app=$APP"

if [ "$RECORDED" = "false" ] && [ "$ALIVE" = "false" ]; then
  echo "not running (start it with: bash scripts/start.sh --lab)" >&2
  exit 2
fi
if [ "$APP" != "UP" ]; then
  echo "UNHEALTHY: the application is started but does not answer UP (log: .run/logs/app.log)" >&2
  exit 1
fi
echo "HEALTHY"
exit 0
`````

## `scripts/lib.sh`

`````bash
#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 05 (PayPlay) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no mapfile, no ${var,,}; no empty-array expansion under set -u).
# GENERATED / NOT EXECUTED: verify on the Mac (docs/17-VERIFICATION.md, checks C-09, C-10, C-11). Nothing here needs sudo or touches
# anything outside the project folder, and no secret is ever stored in a script or placed on a command line: the webhook secret and the
# admin token travel through files with mode 600 under .run/, environment variables of the JVM (set inside a subshell, never through
# the argument list of 'env'), the lab Cli option --secret-file and curl's stdin configuration (-K -) only.
#
# One application (no courier simulator, no gRPC, no TLS). Files under .run/ (created by start.sh, folder mode 700, files mode 600):
#   app.pid  port  lab (true|false)  engine (refactored|legacy)  routing  providers (comma list)  webhook-secret  admin-token
#   logs/app.log  results/
# The port is fixed: 20501 (127.0.0.1 only).

if [ -n "${PAYPLAY_LIB_LOADED:-}" ]; then
  return 0
fi
PAYPLAY_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Files created from here on (.run/, secrets, logs, result files) are readable by this user only. This umask also applies to the
# sourcing script and to the programs it starts (Maven output, the JVM's log).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi

APP_PORT="20501"

# Build artefacts (relative to the project root), see GENERATION_BRIEF section 5.
JAR_REL="target/payplay.jar"
CLASSES_REL="target/classes"
CLI_CLASS_REL="target/classes/com/senior/payplay/lab/Cli.class"

APP_PID_FILE="$RUN_DIR/app.pid"
APP_LOG="$RUN_DIR/logs/app.log"
WEBHOOK_SECRET_FILE="$RUN_DIR/webhook-secret"
ADMIN_TOKEN_FILE="$RUN_DIR/admin-token"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
HTTP_TIME_MS=""
HTTP_HEADERS=""
HTTP_CURL_EXIT=""
WEBHOOK_OUT=""
WH_STATUS=""
WH_RESULT=""
WH_REASON=""
WH_BODY=""
# One tag per sourcing shell (seconds since the epoch followed by the shell's pid), fixed at load time so that two calls of idem_key
# made through $(...) with the same arguments print the SAME key. Distinct scenario runs get distinct tags.
RUNTAG="$(date +%s)$$"

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[payplay] %s\n' "$*" >&2; }
die() { printf '[payplay] ERROR: %s\n' "$*" >&2; exit 1; }
note() { printf 'NOTE  %s\n' "$*"; }
need_cmd() { command -v "$1" >/dev/null 2>&1 || die "required command not found: $1"; }

# Strict signed integer: only -?[0-9]+ and at most 18 characters (so test(1) can never overflow).
is_int() {
  case "${1:-}" in
    ''|-|*[!0-9-]*|?*-*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# Strict unsigned integer.
is_uint() {
  case "${1:-}" in
    ''|*[!0-9]*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# TCP port 1024..65535.
is_port() {
  is_uint "${1:-}" || return 1
  [ "$1" -ge 1024 ] && [ "$1" -le 65535 ]
}

# Plain decimal number (optional sign and fraction).
is_num() {
  printf '%s' "${1:-}" | grep -Eq '^-?[0-9]+(\.[0-9]+)?$'
}

read_first_line() { if [ -f "$1" ]; then sed -n '1p' "$1"; fi; }

# usage_of <script>: prints the header comment of a script (everything between the shebang and the first 'set -euo pipefail' line)
# without the leading '# '.
usage_of() {
  awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { sub(/^# ?/, ""); print }' "$1"
}

# need_val <option> [value...]: the option needs a value that does not look like another option. Call it as: need_val "$@"
need_val() {
  [ "$#" -ge 2 ] && [ "${2#--}" = "$2" ] || die "$1 needs a value"
}

# range_check <name> <value> <min> <max>: dies unless value is an integer within the range.
range_check() {
  is_int "$2" || die "$1 must be an integer"
  { [ "$2" -ge "$3" ] && [ "$2" -le "$4" ]; } || die "$1 must be between $3 and $4"
}

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and NEVER sourced, so it
# cannot execute code. A value must consist of letters, digits, dot, underscore or dash. A variable that is already exported in the
# environment always wins over the file. Secrets are never read from it (the webhook secret and the admin token are generated).
ENV_KEYS="PAYPLAY_HEAP"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints the source of every setting.
ENV_FROM_FILE=""

# load_env_file: reads the documented keys from .env into the environment (never overriding an exported variable).
# Sets ENV_FROM_FILE. Prints nothing except a log line for an ignored value.
load_env_file() {
  local file="$PROJECT_DIR/.env" line key value current
  [ -f "$file" ] || return 0
  while IFS= read -r line || [ -n "$line" ]; do
    case "$line" in
      ''|'#'*) continue ;;
    esac
    case "$line" in
      *=*) ;;
      *) continue ;;
    esac
    key="${line%%=*}"
    value="${line#*=}"
    key="$(printf '%s' "$key" | tr -d ' \t')"
    case " $ENV_KEYS " in
      *" $key "*) ;;
      *) continue ;;
    esac
    value="${value%\"}"
    value="${value#\"}"
    case "$value" in
      ''|*[!A-Za-z0-9._-]*)
        log "ignoring .env value for $key (empty or unsupported characters)"
        continue
        ;;
    esac
    current="${!key:-}"
    if [ -z "$current" ]; then
      export "$key=$value"
      ENV_FROM_FILE="$ENV_FROM_FILE $key"
    fi
  done < "$file"
  return 0
}
load_env_file

# --------------------------------------------------------------------------------- URLs, engine and requirements

# refresh_urls: sets BASE_URL (port from .run/port, default 20501), ENGINE (refactored|legacy, "none" when no runtime is recorded),
# ROUTING (BY_METHOD|FAILOVER|LOWEST_FEE or "none"), PROVIDERS (comma list or "none") and LAB_ENABLED (true|false) from the files
# start.sh wrote. The files exist only while a runtime is started, so they always win. ROUTING is the value at start (set_routing and
# lab_reset keep the file in step with the runtime).
refresh_urls() {
  local p v
  p="$(read_first_line "$RUN_DIR/port")"
  is_port "$p" || p="$APP_PORT"
  BASE_URL="http://127.0.0.1:$p"
  v="$(read_first_line "$RUN_DIR/engine")"
  case "$v" in
    refactored|legacy) ENGINE="$v" ;;
    *) ENGINE="none" ;;
  esac
  v="$(read_first_line "$RUN_DIR/routing")"
  case "$v" in
    BY_METHOD|FAILOVER|LOWEST_FEE) ROUTING="$v" ;;
    *) ROUTING="none" ;;
  esac
  v="$(read_first_line "$RUN_DIR/providers")"
  if [ -n "$v" ]; then PROVIDERS="$v"; else PROVIDERS="none"; fi
  v="$(read_first_line "$RUN_DIR/lab")"
  if [ "$v" = "true" ]; then LAB_ENABLED="true"; else LAB_ENABLED="false"; fi
  return 0
}
refresh_urls

# Requires Java 21 on PATH. Never reads or changes JAVA_HOME (the user's rule: use whatever 'java' and 'mvn' are on PATH).
require_java21() {
  need_cmd java
  local out first major
  out="$(java -version 2>&1 || true)"
  # first line that carries the version (an ambient JAVA_TOOL_OPTIONS makes java print a "Picked up ..." line before it)
  first="$(printf '%s\n' "$out" | grep -m 1 ' version "' || true)"
  major="$(printf '%s\n' "$first" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
  if [ -z "$major" ]; then
    die "could not parse 'java -version' output: $first"
  fi
  if [ "$major" != "21" ]; then
    die "Java 21 is required but found major version $major ($first). Select a Java 21 JDK on PATH and retry."
  fi
}

# require_lab: exit 2 (precondition missing) unless the application is running with the lab endpoints on.
require_lab() {
  refresh_urls
  if ! app_pid >/dev/null 2>&1; then
    echo "precondition failed: the application is not running. Start it with: bash scripts/start.sh --lab" >&2
    exit 2
  fi
  if [ "$LAB_ENABLED" != "true" ]; then
    echo "precondition failed: the lab endpoints are off. Restart with: bash scripts/start.sh --lab" >&2
    exit 2
  fi
  return 0
}

# require_engine <refactored|legacy>: exit 2 unless the application is running with that engine.
require_engine() {
  local want="${1:-}"
  refresh_urls
  if ! app_pid >/dev/null 2>&1; then
    echo "precondition failed: the application is not running. Start it with: bash scripts/start.sh --engine $want --lab" >&2
    exit 2
  fi
  if [ "$ENGINE" != "$want" ]; then
    echo "precondition failed: the running engine is '$ENGINE', this scenario needs '$want'. Start it with: bash scripts/start.sh --engine $want --lab" >&2
    exit 2
  fi
  return 0
}

# ---------------------------------------------------------------------------------------------- processes

# _cmd_matches <command line> <pattern...>: true when the command line contains one of the patterns.
_cmd_matches() {
  local cmd="$1" pat
  shift
  for pat in "$@"; do
    case "$cmd" in
      *"$pat"*) return 0 ;;
    esac
  done
  return 1
}

# live_pid <pidfile> <pattern...>: prints the pid and returns 0 when the pid file names a live process whose command line contains one
# of the patterns (guards against a pid reused by an unrelated process after a reboot); returns 1 otherwise.
live_pid() {
  local f="$1" pid cmd
  shift
  [ -f "$f" ] || return 1
  pid="$(sed -n '1p' "$f")"
  is_uint "$pid" || return 1
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  _cmd_matches "$cmd" "$@" || return 1
  printf '%s' "$pid"
}

# app_pid: pid of the running application (java -jar target/payplay.jar), or return 1.
app_pid() { live_pid "$APP_PID_FILE" "payplay.jar"; }

# port_in_use <port>: true when something accepts TCP connections on 127.0.0.1:<port> (bash /dev/tcp, no extra tools).
port_in_use() {
  ( exec 3<>"/dev/tcp/127.0.0.1/$1" ) 2>/dev/null
}

# port_owner_hint <port>: prints (stderr) which process listens on the port when lsof exists. Never kills anything.
port_owner_hint() {
  if command -v lsof >/dev/null 2>&1; then
    lsof -nP -iTCP:"$1" -sTCP:LISTEN 2>/dev/null | sed -n '1,3p' >&2 || true
  fi
  return 0
}

# _scrub_environment: for use INSIDE a subshell right before 'exec java': unsets every exported variable except PATH, HOME, LANG and
# TMPDIR, so the JVM inherits no SPRING_*, SERVER_*, PAYPLAY_*, JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS or other ambient setting.
# This is 'env -i' without putting anything on a command line (a secret exported afterwards stays out of every argument list).
_scrub_environment() {
  local v
  for v in $(compgen -A export || true); do
    case " PATH HOME LANG TMPDIR " in
      *" $v "*) continue ;;
    esac
    unset "$v" 2>/dev/null || true
  done
  return 0
}

# descendants_of <pid>: prints the pids of every descendant of <pid> (children, grandchildren, ...), one per line, found with
# 'ps -A -o pid= -o ppid=' only (no pkill, no killall). At most 8 generations.
descendants_of() {
  local table frontier next p kids depth=0
  table="$(ps -A -o pid= -o ppid= 2>/dev/null || true)"
  frontier="$1"
  while [ -n "$frontier" ] && [ "$depth" -lt 8 ]; do
    next=""
    for p in $frontier; do
      kids="$(awk -v p="$p" '$2 == p { print $1 }' <<<"$table")"
      if [ -n "$kids" ]; then
        printf '%s\n' "$kids"
        next="$next $(printf '%s' "$kids" | tr '\n' ' ')"
      fi
    done
    frontier="$next"
    depth=$((depth + 1))
  done
}

# _signal_tree <SIGNAL> <pid>: sends the signal (TERM, KILL, ...) to <pid> and to all of its descendants, nothing else.
_signal_tree() {
  local sig="$1" root="${2:-}" p
  is_uint "$root" || return 0
  for p in $root $(descendants_of "$root"); do
    kill "-$sig" "$p" 2>/dev/null || true
  done
  return 0
}

# kill_tree <pid>: SIGTERM to <pid> and to all of its descendants (a background 'bash scripts/x.sh' has java and tee below it).
kill_tree() { _signal_tree TERM "${1:-}"; }

# kill_background_jobs [extra pids...]: kill_tree for every background job of THIS shell and for each extra pid given. Tolerates empty
# or already finished pids. Scenarios call it from the cleanup trap inside their { ... } group.
kill_background_jobs() {
  local p list
  list="$(jobs -p 2>/dev/null || true)"
  for p in $list "$@"; do
    case "$p" in
      ''|*[!0-9]*) continue ;;
    esac
    kill_tree "$p"
  done
  return 0
}

# stop_process <label> <pidfile> <wait seconds> <pattern...>: idempotent stop of the process named by the pid file. SIGTERM (graceful),
# a bounded wait, then SIGKILL of that pid tree only. Refuses to signal a pid whose command line does not contain one of the patterns.
# Removes the pid file. Always returns 0.
stop_process() {
  local label="$1" pf="$2" wait_s="$3" pid cmd i=0 limit
  shift 3
  if [ ! -f "$pf" ]; then
    log "$label: not running (no pid file)"
    return 0
  fi
  pid="$(sed -n '1p' "$pf")"
  if ! is_uint "$pid"; then
    rm -f "$pf"
    log "$label: removed an invalid pid file"
    return 0
  fi
  if ! kill -0 "$pid" 2>/dev/null; then
    rm -f "$pf"
    log "$label: not running (stale pid file removed)"
    return 0
  fi
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  if ! _cmd_matches "$cmd" "$@"; then
    rm -f "$pf"
    log "$label: pid $pid is not the expected process; refusing to signal it, pid file removed"
    return 0
  fi
  log "$label: stopping pid $pid (SIGTERM)"
  kill -TERM "$pid" 2>/dev/null || true
  limit=$((wait_s * 2))
  while [ "$i" -lt "$limit" ]; do
    kill -0 "$pid" 2>/dev/null || break
    i=$((i + 1))
    sleep 0.5
  done
  if kill -0 "$pid" 2>/dev/null; then
    log "$label: still running after $wait_s s: SIGKILL of its process tree"
    _signal_tree KILL "$pid"
    i=0
    while [ "$i" -lt 10 ] && kill -0 "$pid" 2>/dev/null; do
      i=$((i + 1))
      sleep 0.5
    done
  fi
  rm -f "$pf"
  log "$label: stopped"
  return 0
}

# ------------------------------------------------------------------------------------------------ HTTP

# http_status <url> [max seconds]: prints the HTTP status code, or 000 when the connection fails.
http_status() {
  curl -sS -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

# api_get <url>: prints the body of a GET; fails (non-zero) on an HTTP error or a connection failure.
api_get() { curl -fsS --max-time 20 "$1"; }

# _http_parse <raw>: raw is "<body>\n<code> <time_total>" as produced by curl -w '\n%{http_code} %{time_total}'.
# Sets HTTP_CODE, HTTP_BODY, HTTP_TIME (seconds, as curl prints it) and HTTP_TIME_MS (integer milliseconds).
_http_parse() {
  local raw="$1" last
  if [ -z "$raw" ]; then
    HTTP_CODE="000"; HTTP_BODY=""; HTTP_TIME="0"; HTTP_TIME_MS="0"
    return 0
  fi
  last="${raw##*$'\n'}"
  HTTP_CODE="${last%% *}"
  HTTP_TIME="${last#* }"
  if [ "$last" = "$raw" ]; then HTTP_BODY=""; else HTTP_BODY="${raw%$'\n'*}"; fi
  if is_num "$HTTP_TIME"; then
    HTTP_TIME_MS="$(awk -v t="$HTTP_TIME" 'BEGIN { printf "%d", t * 1000 + 0.5 }')"
  else
    HTTP_TIME_MS="0"
  fi
  return 0
}

# http_call <METHOD> <URL> [extra curl args...]: sets HTTP_CODE (000 on connection failure), HTTP_BODY, HTTP_TIME, HTTP_TIME_MS,
# HTTP_HEADERS (the response header block, CR removed; with redirects or interim responses the blocks follow each other) and
# HTTP_CURL_EXIT (curl's exit status, 28 = timeout). Always returns 0.
# The default total timeout is 30 s; an extra '--max-time N' wins because curl keeps the last one. Standard input is passed on to
# curl, so a caller can feed '-K -' (see admin_reconcile): http_call POST URL -K - < <(admin_token_config)
http_call() {
  local method="$1" url="$2" raw hdr rc=0
  shift 2
  hdr="$(mktemp "${TMPDIR:-/tmp}/payplay-hdr.XXXXXX")" || die "could not create a temporary file"
  if [ "$method" = "HEAD" ]; then
    # -I would print the headers on standard output: discard them there (-D keeps them in the header file).
    raw="$(curl -sS --max-time 30 -I -o /dev/null -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
  else
    raw="$(curl -sS --max-time 30 -X "$method" -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
  fi
  HTTP_HEADERS="$(tr -d '\r' < "$hdr" 2>/dev/null || true)"
  rm -f "$hdr"
  HTTP_CURL_EXIT="$rc"
  _http_parse "$raw"
  return 0
}

# http_header <NAME>: prints the value of a header of the last http_call (case-insensitive, last occurrence), empty when absent.
http_header() {
  awk -v n="$(printf '%s' "$1" | tr 'A-Z' 'a-z')" '
    { k = $0; sub(/:.*/, "", k); if (tolower(k) == n) { v = $0; sub(/^[^:]*:[ \t]*/, "", v); last = v } }
    END { print last }' <<<"$HTTP_HEADERS"
}

# admin_token_config: prints the curl configuration line that carries the admin token (read from .run/admin-token). Use it ONLY as
# standard input of 'curl -K -' (process substitution), so the token never appears in a process argument list.
admin_token_config() {
  local token
  [ -s "$ADMIN_TOKEN_FILE" ] || die "no admin token file ($ADMIN_TOKEN_FILE): start the application with 'bash scripts/start.sh' first"
  token="$(cat "$ADMIN_TOKEN_FILE")"
  printf 'header = "X-Admin-Token: %s"\n' "$token"
}

# wait_ready [seconds]: bounded wait (default 60) until GET /actuator/health of the running application answers UP. Returns 1 at once
# when no application is started or its JVM died; start.sh records the pid of a subshell that only BECOMES java a moment later (exec),
# so a live recorded pid is accepted for the first 5 seconds even when its command line does not match yet.
wait_ready() {
  local limit="${1:-60}" start deadline body rec
  refresh_urls
  start="$(date +%s)"
  deadline=$((start + limit))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    if ! app_pid >/dev/null 2>&1; then
      rec="$(read_first_line "$APP_PID_FILE")"
      if ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null || [ $(( $(date +%s) - start )) -ge 5 ]; then return 1; fi
    fi
    body="$(curl -sS --max-time 2 "$BASE_URL/actuator/health" 2>/dev/null || true)"
    if printf '%s' "$body" | grep -Eq '"status" *: *"UP"'; then return 0; fi
    sleep 0.5
  done
  return 1
}

# ------------------------------------------------------------------------------------------ extraction

# json_num <json> <field>: the first integer value of "field":<number>, empty when absent.
json_num() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      sub(/^[ \t]+/, "", s)
      if (match(s, /^-?[0-9]+/)) { print substr(s, 1, RLENGTH); exit }
    }
  }' <<<"$1"
}

# json_val <json> <field>: the first value of "field": - a quoted string without its quotes, or a bare token such as
# true, false, null or a number. Empty when the field is absent. Does not understand escapes or nested objects.
json_val() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      sub(/^[ \t]+/, "", s)
      if (substr(s, 1, 1) == "\"") {
        s = substr(s, 2)
        j = index(s, "\"")
        print substr(s, 1, j - 1)
        exit
      }
      j = match(s, /[,}\]]/)
      if (j > 0) s = substr(s, 1, j - 1)
      print s
      exit
    }
  }' <<<"$1"
}

# kv <text> <key>: the value of the first "key=value" token (space or newline separated), empty when absent.
kv() {
  awk -v k="$2" '{
    n = length(k) + 1
    for (i = 1; i <= NF; i++) {
      if (substr($i, 1, n) == k "=") { print substr($i, n + 1); exit }
    }
  }' <<<"$1"
}

# kv_or_zero <text> <key>: like kv, but prints 0 when the key is absent.
kv_or_zero() {
  local v
  v="$(kv "$1" "$2")"
  if [ -z "$v" ]; then v="0"; fi
  printf '%s' "$v"
}

# ------------------------------------------------------------------------------------------- assertions
# Every helper returns 0 so 'set -e' never aborts a scenario half way; failures are counted and reported at the end.
# An empty ACTUAL value is always a failure: it means the extraction (a key name, a JSON field) did not work, and an
# assertion must never pass just because both sides are empty.

pass() { PASS_COUNT=$((PASS_COUNT + 1)); printf 'PASS  %s\n' "$1"; }
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); printf 'FAIL  %s\n' "$1"; }

assert_eq() { # description expected actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted; expected '$2')"
  elif [ "$2" = "$3" ]; then
    pass "$1 (= $3)"
  else
    fail "$1 (expected '$2', got '$3')"
  fi
}

assert_ne() { # description unwanted actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted)"
  elif [ "$2" != "$3" ]; then
    pass "$1 ($3 != $2)"
  else
    fail "$1 (value must differ from '$2')"
  fi
}

assert_ge() { # description minimum actual (integers)
  if is_int "$3" && [ "$3" -ge "$2" ]; then pass "$1 ($3 >= $2)"; else fail "$1 (expected >= $2, got '$3')"; fi
}

assert_le() { # description maximum actual (integers)
  if is_int "$3" && [ "$3" -le "$2" ]; then pass "$1 ($3 <= $2)"; else fail "$1 (expected <= $2, got '$3')"; fi
}

assert_lt() { # description limit actual (integers): actual < limit
  if is_int "$3" && [ "$3" -lt "$2" ]; then pass "$1 ($3 < $2)"; else fail "$1 (expected < $2, got '$3')"; fi
}

assert_float_ge() { # description actual threshold (decimal numbers)
  if is_num "$2" && is_num "$3" && awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 >= b + 0) }'; then
    pass "$1 ($2 >= $3)"
  else
    fail "$1 (expected >= $3, got '$2')"
  fi
}

assert_float_le() { # description actual limit (decimal numbers)
  if is_num "$2" && is_num "$3" && awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 <= b + 0) }'; then
    pass "$1 ($2 <= $3)"
  else
    fail "$1 (expected <= $3, got '$2')"
  fi
}

assert_one_of() { # description "allowed values separated by spaces" actual
  if [ -n "$3" ] && case " $2 " in *" $3 "*) true ;; *) false ;; esac; then
    pass "$1 ($3 in: $2)"
  else
    fail "$1 (expected one of: $2; got '$3')"
  fi
}

assert_contains() { # description text extended-regex
  if [ -n "$2" ] && grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

assert_not_contains() { # description text extended-regex (the text must be non-empty)
  if [ -n "$2" ] && ! grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern present or no text: $3)"; fi
}

assert_file_contains() { # description file extended-regex
  if [ -f "$2" ] && grep -Eq -- "$3" "$2"; then pass "$1"; else fail "$1 (pattern not found in $2: $3)"; fi
}

assert_status() { # description expected-status url (GET)
  local actual
  actual="$(http_status "$3" 15)"
  assert_eq "$1" "$2" "$actual"
}

# finish_assertions: prints  scenario_result=PASS|FAIL assertions=N failed=M  and returns 0 only for PASS.
finish_assertions() {
  local total=$((PASS_COUNT + FAIL_COUNT)) verdict="FAIL"
  if [ "$FAIL_COUNT" -eq 0 ] && [ "$total" -gt 0 ]; then verdict="PASS"; fi
  printf '\nscenario_result=%s assertions=%s failed=%s\n' "$verdict" "$total" "$FAIL_COUNT"
  [ "$verdict" = "PASS" ]
}

# skip_scenario <reason>: prints the reason and scenario_result=SKIPPED assertions=0 failed=0, then exits the scenario with status 0.
skip_scenario() {
  printf 'SKIPPED  %s\n' "$*"
  printf '\nscenario_result=SKIPPED assertions=0 failed=0\n'
  exit 0
}

# --------------------------------------------------------------------------------------------- results

# result_file <name>: prints the path of a new timestamped result file under .run/results.
result_file() {
  case "$1" in
    ''|*[!A-Za-z0-9_-]*) die "invalid result name: $1" ;;
  esac
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  printf '%s/results/%s-%s.txt' "$RUN_DIR" "$1" "$(date +%Y%m%d-%H%M%S)"
}

# ------------------------------------------------------------------------------------------- building

# sources_newer_than <artefact>: true when the artefact is missing, or any runtime source (src/main) or pom.xml is newer.
# Tests (src/test) are deliberately NOT compared: they do not end up in the jar or in the lab tools (Week 03 lesson: counting them made
# Maven run again on every call).
sources_newer_than() {
  local art="$1" n
  [ -e "$art" ] || return 0
  if [ -d "$PROJECT_DIR/src/main" ]; then
    n="$(find "$PROJECT_DIR/src/main" -type f -newer "$art" 2>/dev/null | head -n 1 || true)"
    if [ -n "$n" ]; then return 0; fi
  fi
  if [ -f "$PROJECT_DIR/pom.xml" ] && [ "$PROJECT_DIR/pom.xml" -nt "$art" ]; then return 0; fi
  return 1
}

# build_artefacts: prints the files that build.sh must produce and ensure_built checks, one absolute path per line.
build_artefacts() {
  printf '%s\n' "$PROJECT_DIR/$JAR_REL" "$PROJECT_DIR/$CLI_CLASS_REL"
}

# ensure_built: runs scripts/build.sh when an artefact (the jar, the lab Cli class) is missing, or a pom.xml or a source file is newer
# than it. Call it once BEFORE a timed window: Maven must never run inside a measurement. The build output goes to standard error so
# that callers can capture the standard output of a tool.
ensure_built() {
  local need="false" a
  while IFS= read -r a; do
    if [ ! -e "$a" ] || sources_newer_than "$a"; then need="true"; fi
  done < <(build_artefacts)
  if [ "$need" = "true" ]; then
    log "an artefact is missing or stale: building (needs JDK 21, Maven and, on the first run, internet access)"
    bash "$PROJECT_DIR/scripts/build.sh" 1>&2 || die "build failed; see the Maven output above"
  fi
  while IFS= read -r a; do
    [ -e "$a" ] || die "build did not produce $a"
  done < <(build_artefacts)
  return 0
}

# run_tool <ARGS...>: builds when needed, then runs  java -cp target/classes com.senior.payplay.lab.Cli ARGS  from the project root
# (the same as: bash scripts/tool.sh ARGS). Standard output is the tool's output (key=value lines, last line result=done); the exit
# status is the tool's (0 ok, 2 usage error, 3 a request could not be made). The Cli uses JDK classes only: no class path beyond classes.
run_tool() {
  need_cmd java
  ensure_built
  ( cd "$PROJECT_DIR" && exec java -cp "$CLASSES_REL" com.senior.payplay.lab.Cli "$@" )
}

# ------------------------------------------------------------------------------------ PayPlay scenario helpers
# None of these prints a secret: the admin token is read from .run/admin-token and sent through curl's stdin configuration only; the
# webhook secret is read by the Cli from .run/webhook-secret (--secret-file) and never leaves that process.

# idem_key <prefix> <n>: prints a unique idempotency key '<prefix>-<RUNTAG>-<n>' of 8..64 characters from [A-Za-z0-9._-]. The prefix is
# sanitised (other characters become '-') and cut to 20 characters; n must be an unsigned integer. RUNTAG is fixed per sourcing
# shell, so the same arguments print the same key within one run and never collide with an earlier run (the application keeps keys
# until it restarts).
idem_key() {
  local p="${1:-key}" n="${2:-0}" k
  is_uint "$n" || die "idem_key: n must be an unsigned integer, got '$n'"
  p="$(printf '%s' "$p" | tr -c 'A-Za-z0-9._-' '-')"
  p="${p:0:20}"
  [ -n "$p" ] || p="key"
  k="$p-$RUNTAG-$n"
  { [ "${#k}" -ge 8 ] && [ "${#k}" -le 64 ]; } || die "idem_key: the key '$k' is not 8..64 characters"
  printf '%s' "$k"
}

# _json_safe <name> <value>: dies when the value cannot be placed inside a JSON string without escaping (quote, backslash, control
# character). The helpers build their bodies by hand; scenarios that need a hostile body write it themselves.
_json_safe() {
  case "$2" in
    *'"'*|*'\'*|*[[:cntrl:]]*) die "$1 contains a character that needs JSON escaping; build that body by hand" ;;
  esac
  return 0
}

# _id_safe <name> <value>: dies unless the value is made of [A-Za-z0-9._-] only (ids and keys that go into a URL or a header).
_id_safe() {
  case "$2" in
    ''|*[!A-Za-z0-9._-]*) die "$1 must consist of letters, digits, dot, underscore and dash only" ;;
  esac
  return 0
}

# pay_json <ORDER> <AMOUNT> <METHOD> <INSTRUMENT> [PROVIDER]: prints the JSON body of POST /api/v1/payments (currency INR; the
# "provider" property only when PROVIDER is given). AMOUNT must be an integer (minor units).
pay_json() {
  local order="${1:-}" amount="${2:-}" method="${3:-}" instrument="${4:-}" provider="${5:-}"
  is_int "$amount" || die "pay_json: AMOUNT must be an integer, got '$amount'"
  _json_safe order "$order"; _json_safe method "$method"; _json_safe instrument "$instrument"; _json_safe provider "$provider"
  if [ -n "$provider" ]; then
    printf '{"orderId":"%s","amount":%s,"currency":"INR","method":"%s","instrument":"%s","provider":"%s"}' \
      "$order" "$amount" "$method" "$instrument" "$provider"
  else
    printf '{"orderId":"%s","amount":%s,"currency":"INR","method":"%s","instrument":"%s"}' "$order" "$amount" "$method" "$instrument"
  fi
}

# _has_content_type <args...>: true when one of the curl arguments is a Content-Type header (then the helper does not add its own, so a
# scenario can send another media type: curl would otherwise send both headers).
_has_content_type() {
  local a
  for a in "$@"; do
    case "$a" in
      [Cc]ontent-[Tt]ype:*) return 0 ;;
    esac
  done
  return 1
}

# pay <KEY> <BODY> [extra curl args...]: POST $BASE_URL/api/v1/payments with Idempotency-Key KEY and Content-Type application/json
# (omitted when an extra '-H Content-Type: ...' is given). The body is sent with --data-raw, so a body that starts with '@' is not a
# file name. Extra args are curl options (for example '--max-time 60' or '-H X-Request-Id: abc'). For the waitMs query parameter use
# pay_wait. Sets HTTP_* (see http_call). Always returns 0.
pay() {
  local key="$1" body="$2"
  shift 2
  refresh_urls
  if _has_content_type "$@"; then
    http_call POST "$BASE_URL/api/v1/payments" -H "Idempotency-Key: $key" --data-raw "$body" "$@"
  else
    http_call POST "$BASE_URL/api/v1/payments" -H "Idempotency-Key: $key" -H 'Content-Type: application/json' --data-raw "$body" "$@"
  fi
  return 0
}

# pay_wait <KEY> <BODY> <WAIT_MS> [extra curl args...]: like pay, with the query parameter waitMs=WAIT_MS (the request waits for a
# final status; at most that long). The curl time limit is http_call's default of 30 s, which covers waitMs <= 5000.
pay_wait() {
  local key="$1" body="$2" wait_ms="$3"
  shift 3
  is_uint "$wait_ms" || die "pay_wait: WAIT_MS must be an unsigned integer, got '$wait_ms'"
  refresh_urls
  if _has_content_type "$@"; then
    http_call POST "$BASE_URL/api/v1/payments?waitMs=$wait_ms" -H "Idempotency-Key: $key" --data-raw "$body" "$@"
  else
    http_call POST "$BASE_URL/api/v1/payments?waitMs=$wait_ms" -H "Idempotency-Key: $key" -H 'Content-Type: application/json' --data-raw "$body" "$@"
  fi
  return 0
}

# refund_pay <PAYMENT_ID> <KEY> <AMOUNT> <REASON> [extra curl args...]: POST /api/v1/payments/<id>/refunds with Idempotency-Key KEY
# and the body {"amount":AMOUNT,"reason":"REASON"}. AMOUNT must be an integer; REASON must not contain a quote or a backslash.
refund_pay() {
  local pid="$1" key="$2" amount="$3" reason="$4"
  shift 4
  is_int "$amount" || die "refund_pay: AMOUNT must be an integer, got '$amount'"
  _id_safe payment_id "$pid"
  _json_safe reason "$reason"
  refresh_urls
  if _has_content_type "$@"; then
    http_call POST "$BASE_URL/api/v1/payments/$pid/refunds" -H "Idempotency-Key: $key" \
      --data-raw "$(printf '{"amount":%s,"reason":"%s"}' "$amount" "$reason")" "$@"
  else
    http_call POST "$BASE_URL/api/v1/payments/$pid/refunds" -H "Idempotency-Key: $key" -H 'Content-Type: application/json' \
      --data-raw "$(printf '{"amount":%s,"reason":"%s"}' "$amount" "$reason")" "$@"
  fi
  return 0
}

# admin_reconcile [extra curl args...]: POST /api/v1/admin/reconcile with the admin token from .run/admin-token, delivered through
# 'curl -K -' on standard input (never on a command line). The request carries 'Content-Type: application/json' and an empty body
# (Content-Length: 0), because the body-limit filter requires both on every POST. Sets HTTP_*; the body is the ReconcileReport.
admin_reconcile() {
  refresh_urls
  # checked here (not inside the process substitution) so that a missing token file stops the scenario with a clear message
  [ -s "$ADMIN_TOKEN_FILE" ] || die "no admin token file ($ADMIN_TOKEN_FILE): start the application with 'bash scripts/start.sh' first"
  http_call POST "$BASE_URL/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data-raw '' -K - "$@" < <(admin_token_config)
  return 0
}

# admin_reconcile_anon: the same request WITHOUT the token (for the 401 check). Sets HTTP_*.
admin_reconcile_anon() {
  refresh_urls
  http_call POST "$BASE_URL/api/v1/admin/reconcile" -H 'Content-Type: application/json' --data-raw ''
  return 0
}

# webhook_post <PROVIDER> <MERCHANT_REF> <EVENT> <EVENT_ID> [bad]: sends a simulated provider callback through the lab Cli
#   run_tool webhook --base URL --provider P --merchant-ref R --event E --event-id ID --secret-file .run/webhook-secret
# so the HMAC is computed inside the Cli and the secret is on no command line (--secret-file names a file). With the fifth argument
# 'bad' (or '--bad-signature') the Cli sends a wrong signature instead (--bad-signature). Sets WEBHOOK_OUT (the Cli output) and
# WH_STATUS, WH_RESULT, WH_REASON, WH_BODY (its keys http_status, result, reason, body), and mirrors them into HTTP_CODE and HTTP_BODY
# (HTTP_CODE is 000 when the Cli could not make the request). Always returns 0.
webhook_post() {
  local provider="$1" ref="$2" event="$3" eid="$4" mode="${5:-}" rc=0 out
  _id_safe provider "$provider"
  _id_safe merchant_ref "$ref"
  _id_safe event "$event"
  _id_safe event_id "$eid"
  refresh_urls
  [ -s "$WEBHOOK_SECRET_FILE" ] || die "no webhook secret file ($WEBHOOK_SECRET_FILE): start the application with 'bash scripts/start.sh' first"
  case "$mode" in
    bad|--bad-signature)
      out="$(run_tool webhook --base "$BASE_URL" --provider "$provider" --merchant-ref "$ref" --event "$event" --event-id "$eid" --bad-signature)" || rc=$?
      ;;
    '')
      out="$(run_tool webhook --base "$BASE_URL" --provider "$provider" --merchant-ref "$ref" --event "$event" --event-id "$eid" \
        --secret-file ".run/webhook-secret")" || rc=$?
      ;;
    *) die "webhook_post: the fifth argument must be 'bad' or absent" ;;
  esac
  WEBHOOK_OUT="$out"
  WH_STATUS="$(kv "$out" http_status)"
  WH_RESULT="$(kv "$out" result)"
  WH_REASON="$(kv "$out" reason)"
  WH_BODY="$(kv "$out" body)"
  # the Cli reports http_status whenever a response arrived, whatever its exit status; without it no request was made (exit 3, usage 2)
  if is_uint "$WH_STATUS"; then HTTP_CODE="$WH_STATUS"; else HTTP_CODE="000"; fi
  HTTP_BODY="$WH_BODY"
  return 0
}

# lab_reset: POST /lab/reset (payments, idempotency entries, vendor ledgers and modes, metrics, listeners, routing BY_METHOD).
# Dies unless the answer is 200 (is the application running with --lab?). Keeps .run/routing in step.
lab_reset() {
  refresh_urls
  http_call POST "$BASE_URL/lab/reset"
  if [ "$HTTP_CODE" != "200" ]; then die "lab reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is the application running with --lab?)"; fi
  if [ -d "$RUN_DIR" ]; then printf 'BY_METHOD\n' > "$RUN_DIR/routing"; fi
  return 0
}

# lab_stat <KEY>: prints the value of KEY (for example bus.listenerFailures, payments.total, requests.total) from
# GET $BASE_URL/lab/stats?format=flat; prints nothing when the request fails or the value is absent.
lab_stat() {
  refresh_urls
  http_call GET "$BASE_URL/lab/stats?format=flat"
  if [ "$HTTP_CODE" = "200" ]; then kv "$HTTP_BODY" "$1"; fi
  return 0
}

# vendor_stat <NAME> <FIELD>: prints FIELD (charges, chargedTotal, uniqueMerchantRefs, refunds, refundedTotal, mode, delayMs) of the
# vendor NAME (cardco, upinet, walletly, zenpay) from GET /lab/vendors; prints nothing when the request fails or the vendor is
# not listed. The snapshots are flat objects, so the body is cut at every '}' and the piece that names the vendor is read.
vendor_stat() {
  local name="${1:-}" field="${2:-}" piece
  case "$name" in
    ''|*[!a-z]*) die "vendor_stat: NAME must be lower-case letters, got '$name'" ;;
  esac
  _id_safe field "$field"
  refresh_urls
  http_call GET "$BASE_URL/lab/vendors"
  if [ "$HTTP_CODE" = "200" ]; then
    piece="$(awk -v n="\"name\":\"$name\"" 'BEGIN { RS = "}" } index($0, n) > 0 { print; exit }' <<<"$HTTP_BODY")"
    if [ -n "$piece" ]; then json_val "$piece" "$field"; fi
  fi
  return 0
}

# vendor_mode <NAME> <UP|DOWN|SLOW> [DELAY_MS]: POST /lab/vendors/<name>/mode?mode=MODE[&delayMs=N]. Dies unless the answer is 200.
vendor_mode() {
  local name="${1:-}" mode="${2:-}" delay="${3:-}" q
  case "$name" in
    ''|*[!a-z]*) die "vendor_mode: NAME must be lower-case letters, got '$name'" ;;
  esac
  case "$mode" in
    UP|DOWN|SLOW) ;;
    *) die "vendor_mode: MODE must be UP, DOWN or SLOW, got '$mode'" ;;
  esac
  q="mode=$mode"
  if [ -n "$delay" ]; then
    is_uint "$delay" || die "vendor_mode: DELAY_MS must be an unsigned integer, got '$delay'"
    q="$q&delayMs=$delay"
  fi
  refresh_urls
  http_call POST "$BASE_URL/lab/vendors/$name/mode?$q"
  if [ "$HTTP_CODE" != "200" ]; then die "vendor mode change failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  return 0
}

# set_routing <BY_METHOD|FAILOVER|LOWEST_FEE>: POST /lab/config?routing=MODE. Dies unless the answer is 200. Keeps .run/routing in step.
set_routing() {
  local mode="${1:-}"
  case "$mode" in
    BY_METHOD|FAILOVER|LOWEST_FEE) ;;
    *) die "set_routing: MODE must be BY_METHOD, FAILOVER or LOWEST_FEE, got '$mode'" ;;
  esac
  refresh_urls
  http_call POST "$BASE_URL/lab/config?routing=$mode"
  if [ "$HTTP_CODE" != "200" ]; then die "routing change failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  if [ -d "$RUN_DIR" ]; then printf '%s\n' "$mode" > "$RUN_DIR/routing"; fi
  return 0
}

# restart_runtime <start.sh flags...>: stop.sh (ignored when nothing runs), then bash scripts/start.sh <flags>, then refresh_urls.
# Returns start.sh's status (a failed start returns 1 instead of exiting, so 'if restart_runtime ...' works).
restart_runtime() {
  bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  if ! bash "$PROJECT_DIR/scripts/start.sh" "$@"; then
    log "start.sh failed (flags: $*)"
    refresh_urls
    return 1
  fi
  refresh_urls
  return 0
}

# restore_default_runtime: the documented default state of every scenario: bash scripts/start.sh --lab (refactored engine, BY_METHOD,
# cardco,upinet,walletly, lab endpoints on). Scenarios that restart the application call it from their EXIT trap.
restore_default_runtime() {
  restart_runtime --lab
}
`````

## `scripts/reset.sh`

`````bash
#!/usr/bin/env bash
# reset.sh - DESTRUCTIVE (local only): stops the PayPlay application and deletes the .run folder (pid file, logs, webhook secret, admin
# token, results). Opt-in only.
#
# Usage (from week-05):  bash scripts/reset.sh --yes
# Safety: without --yes nothing happens (exit 1). The folder to delete must be a real directory (not a symbolic link) whose real path,
# resolved with 'pwd -P', equals <project>/.run exactly, and the working copy must look like this project (pom.xml and
# src/main/java/com/senior/payplay exist); any other location is refused. target/ (the build) and the sources are kept; nothing outside
# .run is touched. There is no database and no container in this project.
# Exit status: 0 done (or nothing to delete); 1 refused or failed.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

if [ "${1:-}" != "--yes" ]; then
  usage_of "$0" >&2
  echo "Refusing without --yes. This would stop the application and delete: $RUN_DIR" >&2
  exit 1
fi
if [ ! -f "$PROJECT_DIR/pom.xml" ] || [ ! -d "$PROJECT_DIR/src/main/java/com/senior/payplay" ]; then
  die "$PROJECT_DIR does not look like the week-05 project folder (pom.xml or src/main/java/com/senior/payplay missing); refusing to delete anything"
fi
if [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR is a symbolic link; refusing to delete it"
fi

bash "$PROJECT_DIR/scripts/stop.sh" || true

if [ ! -e "$RUN_DIR" ]; then
  log "no .run folder to delete"
  exit 0
fi
if [ ! -d "$RUN_DIR" ]; then
  die "$RUN_DIR is not a directory; refusing to delete it"
fi
REAL="$(cd "$RUN_DIR" && pwd -P)"
EXPECTED="$(cd "$PROJECT_DIR" && pwd -P)/.run"
if [ "$REAL" != "$EXPECTED" ]; then
  die "refusing to delete unexpected path: $REAL (expected $EXPECTED)"
fi
rm -rf -- "$REAL"
log "removed $REAL"
`````

## `scripts/run-scenario.sh`

`````bash
#!/usr/bin/env bash
# run-scenario.sh - runs one Week 05 scenario, lists them, or runs all twelve in sequence.
#
# Usage (from week-05):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S05-07       run a single scenario (ids S05-01 .. S05-12): bash scenarios/S05-07.sh
#   bash scripts/run-scenario.sh all          run S05-01 .. S05-12 in order and print a PASS / FAIL / SKIPPED table
#
# A single run uses the application that is ALREADY running: the scenarios that need lab mode or the default configuration exit 2
# ("precondition not met", nothing asserted) when it is not reachable or configured differently; start the default first with:
#   bash scripts/start.sh --lab
# Scenarios that need another configuration (another provider list, the legacy engine, a shorter provider timeout) restart the
# application themselves and restore the default (bash scripts/start.sh --lab) in their EXIT trap.
# 'all' prepares every scenario the same way: it stops what runs, starts the default (start.sh --lab), runs the scenario, keeps going
# after a failure, and stops the application at the end. The table reads the last line of each run,
#   scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M
# together with the exit status (0 pass or skipped, 1 an assertion failed, 2 a precondition is missing and counts as FAIL in 'all'; a
# missing scenario script counts as FAIL too, so the total is always 12). A SKIPPED scenario is listed as SKIPPED, never as PASS, and
# does not make 'all' fail. 'all' prints  passed=N failed=M skipped=K total=12  and exits 1 when any scenario failed, else 0. A PASS
# means the scripted assertions held on that run on that machine; it is not a performance claim. Output of every run is kept in
# .run/results/last-<id>.txt and (by the scenario itself) in .run/results/<id>-<timestamp>.txt.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"
IDS="S05-01 S05-02 S05-03 S05-04 S05-05 S05-06 S05-07 S05-08 S05-09 S05-10 S05-11 S05-12"

# title_of <file>: the text after '# Title' in the scenario header (same header layout as the earlier weeks); empty for a missing file.
title_of() {
  if [ -f "$1" ]; then
    awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
  fi
}

list_scenarios() {
  local id found=0
  for id in $IDS; do
    [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || continue
    found=1
    printf '%s  %s\n' "$id" "$(title_of "$PROJECT_DIR/scenarios/$id.sh")"
  done
  if [ "$found" -eq 0 ]; then echo "no scenarios found under scenarios/ (S05-01.sh .. S05-12.sh)" >&2; fi
  return 0
}

# result_word <capture file>: PASS, FAIL or SKIPPED from the last scenario_result= line, empty when there is none.
result_word() {
  local line
  line="$(grep '^scenario_result=' "$1" 2>/dev/null | tail -n 1 || true)"
  line="${line#scenario_result=}"
  printf '%s' "${line%% *}"
}

# result_counts <capture file>: 'assertions=N failed=M' from the last scenario_result= line.
result_counts() {
  local line
  line="$(grep '^scenario_result=' "$1" 2>/dev/null | tail -n 1 || true)"
  line="${line#scenario_result=* }"
  printf '%s' "$line"
}

LAST_CAPTURE=""

# run_one <id>: runs the scenario script and tees its output to .run/results/last-<id>.txt (LAST_CAPTURE). Returns the scenario's status.
run_one() {
  local id="$1" status=0
  printf '%s' "$id" | grep -Eq '^S05-(0[1-9]|1[0-2])$' || die "invalid scenario id: $id (expected S05-01 .. S05-12)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  LAST_CAPTURE="$RUN_DIR/results/last-$id.txt"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  ( cd "$PROJECT_DIR" && bash "scenarios/$id.sh" ) 2>&1 | tee "$LAST_CAPTURE" || status=$?
  if [ "$status" -eq 2 ]; then
    {
      echo "HINT: $id exited with status 2: a precondition is not met (nothing was asserted, this is not a FAIL of the scenario itself)."
      echo "      Read the message above. Most scenarios need the default application already running:  bash scripts/start.sh --lab"
      echo "      or let 'bash scripts/run-scenario.sh all' prepare every scenario."
    } >&2
  fi
  return "$status"
}

# prepare_default <id>: stops everything and starts the default application (start.sh --lab). Returns 1 on failure.
prepare_default() {
  bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  echo "---- $1: starting the default application (bash scripts/start.sh --lab) ----"
  if bash "$PROJECT_DIR/scripts/start.sh" --lab && wait_ready 60; then
    refresh_urls
    return 0
  fi
  echo "---- $1: the application did not start or did not become healthy; the scenario is not run ----" >&2
  return 1
}

case "$ARG" in
  -h|--help) usage_of "$0" ;;
  list) list_scenarios ;;
  all)
    SUMMARY=""
    FAILED=0
    SKIPPED=0
    PASSED=0
    COUNT=0
    for id in $IDS; do
      COUNT=$((COUNT + 1))
      rc=0
      prep="ok"
      word=""
      counts=""
      if [ ! -f "$PROJECT_DIR/scenarios/$id.sh" ]; then
        prep="missing"
      else
        prepare_default "$id" || prep="failed"
      fi
      if [ "$prep" = "ok" ]; then
        run_one "$id" || rc=$?
        word="$(result_word "$LAST_CAPTURE")"
        counts="$(result_counts "$LAST_CAPTURE")"
      fi
      if [ "$prep" = "missing" ]; then
        verdict="FAIL"; counts="(scenario script missing)"
        FAILED=$((FAILED + 1))
      elif [ "$prep" != "ok" ]; then
        verdict="FAIL"; counts="(application did not start)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "SKIPPED" ]; then
        verdict="SKIPPED"
        SKIPPED=$((SKIPPED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "PASS" ]; then
        verdict="PASS"
        PASSED=$((PASSED + 1))
      elif [ "$rc" -eq 2 ]; then
        verdict="FAIL"; counts="(exit 2: precondition missing)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ]; then
        verdict="FAIL"; counts="(exit 0 but no scenario_result line)"
        FAILED=$((FAILED + 1))
      else
        verdict="FAIL"
        FAILED=$((FAILED + 1))
      fi
      SUMMARY="$SUMMARY$id  $verdict  $counts  $(title_of "$PROJECT_DIR/scenarios/$id.sh")
"
    done
    bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "passed=$PASSED failed=$FAILED skipped=$SKIPPED total=$COUNT"
    [ "$FAILED" -eq 0 ]
    ;;
  *)
    status=0
    run_one "$ARG" || status=$?
    exit "$status"
    ;;
esac
`````

## `scripts/seed.sh`

`````bash
#!/usr/bin/env bash
# seed.sh - re-creates the fixture (orders O1, O2, O3, no payments) in the running application.
#
# Usage (from week-05):  bash scripts/seed.sh
# With the lab endpoints on (bash scripts/start.sh --lab) it calls POST /lab/reset, which forgets every payment, idempotency key and
# event id, resets the vendor ledgers and modes, the metrics, the listeners and the routing mode (BY_METHOD), and prints the JSON
# answer ({"status":"reset","orders":3}).
# Without lab mode the state is in memory only (ADR-001): the fixture is created at every start and a restart re-creates it; the
# script says so and exits 2.
# Exit status: 0 reset done (HTTP 200); 1 the reset call failed; 2 nothing to do (lab mode is off or nothing is running).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

refresh_urls
if ! app_pid >/dev/null 2>&1; then
  echo "nothing is running: start the application first (bash scripts/start.sh --lab); the fixture is created at every start" >&2
  exit 2
fi
if [ "$LAB_ENABLED" != "true" ]; then
  echo "lab mode is off: the fixture lives in memory and a restart re-creates it (bash scripts/stop.sh, then bash scripts/start.sh)."
  echo "For POST /lab/reset without a restart, start with: bash scripts/start.sh --lab"
  exit 2
fi

lab_reset
echo "$HTTP_BODY"
`````

## `scripts/start.sh`

`````bash
#!/usr/bin/env bash
# start.sh - starts the ONE PayPlay application in the background (127.0.0.1:20501, cleartext HTTP, no other process).
#
# Usage (from week-05):
#   bash scripts/start.sh [--engine refactored|legacy] [--routing BY_METHOD|FAILOVER|LOWEST_FEE] [--providers a,b,c] [--lab]
#                         [--timeout-ms N] [--min-age-ms N] [--heap 512m]
#
#   --engine X        refactored (default: the pattern-based gateway) or legacy (the coupled if/else baseline; lab only: needs --lab)
#   --routing X       BY_METHOD (default), FAILOVER or LOWEST_FEE: the routing strategy at start (changeable at runtime in lab mode)
#   --providers LIST  enabled providers, a comma list of names from: cardco upinet walletly zenpay (default cardco,upinet,walletly;
#                     adding zenpay is the "new provider" of scenario S05-01)
#   --lab             enable the /lab/* endpoints and the lab-only options (payplay.lab.enabled=true)
#   --timeout-ms N    provider timeout of the guard decorator, 1..10000 (default: the application default, 800)
#   --min-age-ms N    minimum age of a PENDING/UNKNOWN payment before reconciliation examines it, 0..3600000 (default: application default, 0)
#   --heap 512m       -Xmx of the JVM (default PAYPLAY_HEAP from the environment or .env, else 512m)
# There is no --port: the port is fixed (20501).
#
# What it does, in order: validates every option (before anything is built or stopped), builds when an artefact is missing or stale,
# stops a running application, REFUSES to start when port 20501 is in use by a process that is not ours, prints the effective
# configuration (never a secret), generates NEW secrets into .run/webhook-secret and .run/admin-token (48 hex characters each from
# /dev/urandom, mode 600, .run mode 700) at EVERY start, starts the JVM and waits at most 60 seconds for GET /actuator/health. On
# success it prints one line:
#   started engine=<e> routing=<r> providers=<list> lab=<true|false> url=http://127.0.0.1:20501
# and records .run/app.pid, port, lab, engine, routing, providers. On failure it prints the last 30 log lines, stops what it started
# and exits 1. Exit status: 0 started, 1 any failure.
#
# ENVIRONMENT HYGIENE: the JVM starts with a cleaned environment: only PATH, HOME, LANG and TMPDIR are inherited, plus the two secret
# variables, so no ambient SPRING_*, SERVER_*, PAYPLAY_*, JAVA_TOOL_OPTIONS or JDK_JAVA_OPTIONS can change the behaviour. This is done
# by unsetting everything else inside a subshell right before exec (the effect of 'env -i') instead of 'env -i NAME=value java',
# because a value after 'env' would sit on a command line. Only non-secret settings are program arguments (--payplay.engine=...).
# SECRETS: the webhook secret goes to the JVM ONLY as environment variable PAYPLAY_WEBHOOK_SECRET and the admin token ONLY as
# PAYPLAY_ADMIN_TOKEN; neither is on a command line or printed. The lab Cli reads the webhook secret from the file (--secret-file) and
# curl gets the admin token through 'curl -K -' on stdin. Same-user visibility through 'ps eww' and the files under .run/ (mode 600)
# is an accepted local-lab residual risk (known defect 14, check C-11).
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

env_src() { # ENV_VAR_NAME -> ".env (NAME)" or "environment (NAME)" (the variable is known to be set)
  case " $ENV_FROM_FILE " in
    *" $1 "*) printf '.env (%s)' "$1" ;;
    *) printf 'environment (%s)' "$1" ;;
  esac
}

# validate_providers <list>: every name known, none empty, none twice. Dies with a clear message otherwise.
validate_providers() {
  local rest="$1," name seen=","
  while [ -n "$rest" ]; do
    name="${rest%%,*}"
    rest="${rest#*,}"
    case "$name" in
      cardco|upinet|walletly|zenpay) ;;
      '') die "--providers must be a comma list of names without empty entries (available: cardco, upinet, walletly, zenpay)" ;;
      *) die "--providers: unknown provider '$name' (available: cardco, upinet, walletly, zenpay)" ;;
    esac
    case "$seen" in
      *",$name,"*) die "--providers: '$name' is listed twice" ;;
    esac
    seen="$seen$name,"
  done
  return 0
}

# ---- 1. tunable defaults from the environment or .env (read BEFORE the scrub), then the flags
HEAP="${PAYPLAY_HEAP:-}"
HEAP_SRC="script default"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src PAYPLAY_HEAP)"; else HEAP="512m"; fi
OPT_ENGINE="refactored"
OPT_ROUTING="BY_METHOD"
OPT_PROVIDERS="cardco,upinet,walletly"
OPT_LAB="false"
OPT_TIMEOUT=""
OPT_MINAGE=""

while [ $# -gt 0 ]; do
  case "$1" in
    --engine) need_val "$@"; OPT_ENGINE="$2"; shift 2 ;;
    --routing) need_val "$@"; OPT_ROUTING="$2"; shift 2 ;;
    --providers) need_val "$@"; OPT_PROVIDERS="$2"; shift 2 ;;
    --lab) OPT_LAB="true"; shift ;;
    --timeout-ms) need_val "$@"; OPT_TIMEOUT="$2"; shift 2 ;;
    --min-age-ms) need_val "$@"; OPT_MINAGE="$2"; shift 2 ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port|--port=*) die "--port is not offered: the port is fixed (20501)" ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. validation (before anything is built or stopped)
case "$OPT_ENGINE" in
  refactored|legacy) ;;
  *) die "--engine must be refactored or legacy" ;;
esac
if [ "$OPT_ENGINE" = "legacy" ] && [ "$OPT_LAB" != "true" ]; then
  die "--engine legacy is the coupled lab baseline (defective on purpose): it is refused without --lab"
fi
case "$OPT_ROUTING" in
  BY_METHOD|FAILOVER|LOWEST_FEE) ;;
  *) die "--routing must be BY_METHOD, FAILOVER or LOWEST_FEE" ;;
esac
validate_providers "$OPT_PROVIDERS"
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 512m or 2g"
if [ -n "$OPT_TIMEOUT" ]; then range_check "--timeout-ms" "$OPT_TIMEOUT" 1 10000; fi
if [ -n "$OPT_MINAGE" ]; then range_check "--min-age-ms" "$OPT_MINAGE" 0 3600000; fi

require_java21
need_cmd curl
need_cmd od
need_cmd tr
ensure_built

# ---- 3. scrub the ambient environment of THIS script (exported variables only); the JVM gets a cleaned environment anyway
SCRUBBED=""
for _prefix in PAYPLAY_ SPRING_ SERVER_ MANAGEMENT_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      PAYPLAY_HEAP) ;;   # consumed above as a tunable default, not "ignored"
      *) SCRUBBED="$SCRUBBED $_v" ;;
    esac
    unset "$_v"
  done
done
for _v in JAVA_TOOL_OPTIONS JDK_JAVA_OPTIONS _JAVA_OPTIONS; do
  if [ -n "${!_v:-}" ]; then
    SCRUBBED="$SCRUBBED $_v"
    unset "$_v"
  fi
done

mkdir -p "$RUN_DIR/logs"
chmod 700 "$RUN_DIR" "$RUN_DIR/logs" 2>/dev/null || true

# ---- 4. stop a running application, then refuse to start when the port is used by something that is not ours
bash "$PROJECT_DIR/scripts/stop.sh" || true
if port_in_use "$APP_PORT"; then
  log "ERROR: port $APP_PORT is already in use by a process that is not ours (it has no matching .run/app.pid). Stop that process or free the port:"
  port_owner_hint "$APP_PORT"
  exit 1
fi

# ---- 5. report: effective settings (never a secret)
log "effective engine          = $OPT_ENGINE"
log "effective routing         = $OPT_ROUTING"
log "effective providers       = $OPT_PROVIDERS"
log "effective lab endpoints   = $OPT_LAB"
if [ -n "$OPT_TIMEOUT" ]; then
  log "effective provider timeout = $OPT_TIMEOUT ms (flag --timeout-ms)"
else
  log "effective provider timeout = application default (800 ms)"
fi
if [ -n "$OPT_MINAGE" ]; then
  log "effective reconcile min age = $OPT_MINAGE ms (flag --min-age-ms)"
else
  log "effective reconcile min age = application default (0 ms)"
fi
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
log "effective port            = $APP_PORT (127.0.0.1 only, cleartext HTTP)"
log "secrets                   = new webhook secret and admin token in .run/ (mode 600, never printed)"
if [ -n "$SCRUBBED" ]; then
  log "ignored inherited variables (names only, removed from this script; the JVM gets a cleaned environment):$SCRUBBED"
else
  log "ignored inherited variables: none"
fi

# abort_start <message>: prints the message and the last 30 log lines, stops what this call started, exits 1.
abort_start() {
  log "$1"
  if [ -f "$APP_LOG" ]; then
    log "last 30 lines of .run/logs/app.log:"
    tail -n 30 "$APP_LOG" >&2 || true
  fi
  bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  exit 1
}

# ---- 6. secrets of this start: NEW ones every time (48 hex characters each from /dev/urandom), files mode 600
WEBHOOK_SECRET="$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')"
ADMIN_TOKEN="$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')"
[ "${#WEBHOOK_SECRET}" -eq 48 ] || abort_start "could not generate the webhook secret"
[ "${#ADMIN_TOKEN}" -eq 48 ] || abort_start "could not generate the admin token"
printf '%s' "$WEBHOOK_SECRET" > "$WEBHOOK_SECRET_FILE"
chmod 600 "$WEBHOOK_SECRET_FILE"
printf '%s' "$ADMIN_TOKEN" > "$ADMIN_TOKEN_FILE"
chmod 600 "$ADMIN_TOKEN_FILE"

# ---- 7. the JVM command: only non-secret settings (arrays are never empty: bash 3.2 fails on an empty array under set -u)
JVM_OPTS=("-Xmx$HEAP")
APP_ARGS=("--payplay.engine=$OPT_ENGINE" "--payplay.routing=$OPT_ROUTING" "--payplay.providers.enabled=$OPT_PROVIDERS" "--payplay.lab.enabled=$OPT_LAB")
if [ -n "$OPT_TIMEOUT" ]; then APP_ARGS+=("--payplay.provider.timeout-ms=$OPT_TIMEOUT"); fi
if [ -n "$OPT_MINAGE" ]; then APP_ARGS+=("--payplay.reconcile.min-age-ms=$OPT_MINAGE"); fi

: > "$APP_LOG"
rm -f "$APP_PID_FILE"
# If an ambient exported variable happens to have the name of one of this script's variables (WEBHOOK_SECRET, ADMIN_TOKEN, JAR_REL ...),
# a plain assignment keeps it exported and the scrub in the subshell would unset it, so 'set -u' would then kill the subshell before
# java starts. 'export -n' drops the export attribute of OUR variables (their values stay) so that only foreign variables are scrubbed.
export -n WEBHOOK_SECRET ADMIN_TOKEN JAR_REL JVM_OPTS APP_ARGS PROJECT_DIR APP_LOG
# The environment is assembled inside a subshell that then exec's java, so the secrets live only in that process's environment (never
# in an argument list). $! is the pid of the subshell, which becomes the JVM a moment later.
(
  cd "$PROJECT_DIR"
  _scrub_environment
  export PAYPLAY_WEBHOOK_SECRET="$WEBHOOK_SECRET"
  export PAYPLAY_ADMIN_TOKEN="$ADMIN_TOKEN"
  exec nohup java "${JVM_OPTS[@]}" -jar "$JAR_REL" "${APP_ARGS[@]}" >> "$APP_LOG" 2>&1 < /dev/null
) &
APP_PID_NEW="$!"
echo "$APP_PID_NEW" > "$APP_PID_FILE"
unset WEBHOOK_SECRET ADMIN_TOKEN

printf '%s\n' "$APP_PORT" > "$RUN_DIR/port"
printf '%s\n' "$OPT_LAB" > "$RUN_DIR/lab"
printf '%s\n' "$OPT_ENGINE" > "$RUN_DIR/engine"
printf '%s\n' "$OPT_ROUTING" > "$RUN_DIR/routing"
printf '%s\n' "$OPT_PROVIDERS" > "$RUN_DIR/providers"

# ---- 8. bounded wait (60 s): GET /actuator/health answers UP
ready_now() {
  local body
  body="$(curl -sS --max-time 2 "http://127.0.0.1:$APP_PORT/actuator/health" 2>/dev/null || true)"
  printf '%s' "$body" | grep -Eq '"status" *: *"UP"'
}

START_TS="$(date +%s)"
DEADLINE=$((START_TS + 60))
READY="false"
while [ "$(date +%s)" -lt "$DEADLINE" ]; do
  if ! app_pid >/dev/null 2>&1; then
    # the recorded pid is the subshell that becomes java; accept it for the first 5 seconds, then insist on the jar name
    if ! kill -0 "$APP_PID_NEW" 2>/dev/null || [ $(( $(date +%s) - START_TS )) -ge 5 ]; then break; fi
  fi
  if ready_now; then READY="true"; break; fi
  sleep 0.5
done

if [ "$READY" != "true" ]; then
  abort_start "the application did not become ready within 60 seconds (or exited); engine=$OPT_ENGINE"
fi

log "pid $APP_PID_NEW, log .run/logs/app.log, secret files .run/webhook-secret and .run/admin-token (mode 600, never printed; delete .run with: bash scripts/reset.sh --yes)"
printf 'started engine=%s routing=%s providers=%s lab=%s url=http://127.0.0.1:%s\n' "$OPT_ENGINE" "$OPT_ROUTING" "$OPT_PROVIDERS" "$OPT_LAB" "$APP_PORT"
exit 0
`````

## `scripts/stop.sh`

`````bash
#!/usr/bin/env bash
# stop.sh - stops the PayPlay application recorded in .run/app.pid. Idempotent.
#
# Usage (from week-05):  bash scripts/stop.sh
#
# The process gets SIGTERM (graceful), a bounded wait of 10 seconds, then SIGKILL of that pid tree only, and only for the pid in the pid
# file after checking that the process really is ours (payplay.jar in the command line; guards against pid reuse). It never uses pkill
# or killall and never signals anything else. Removes .run/app.pid, port, lab, engine, routing and providers. The secret files
# (.run/webhook-secret, .run/admin-token, mode 600) and the logs are left in place until: bash scripts/reset.sh --yes
# Exit status: 0 always (nothing running is not an error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

while [ $# -gt 0 ]; do
  case "$1" in
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

stop_process "payplay" "$APP_PID_FILE" 10 "payplay.jar"
rm -f "$RUN_DIR/port" "$RUN_DIR/lab" "$RUN_DIR/engine" "$RUN_DIR/routing" "$RUN_DIR/providers"
exit 0
`````

## `scripts/test.sh`

`````bash
#!/usr/bin/env bash
# test.sh - runs the unit and integration tests with Maven and prints a short summary.
#
# Usage (from week-05):
#   bash scripts/test.sh                  mvn -q test                 (every test class)
#   bash scripts/test.sh --class NAME     mvn -q test -Dtest=NAME -Dsurefire.failIfNoSpecifiedTests=false
#       NAME is a surefire -Dtest pattern: a simple class name (ArchitectureRulesTest), a comma list, or Class#method
#
# The Spring tests start their OWN server on a random port (RANDOM_PORT) with random secrets, so they need NO running lab and do not
# collide with port 20501. A running application is not touched.
# Every ambient setting that Spring would read from the process environment (PAYPLAY_*, SPRING_*, SERVER_*, MANAGEMENT_*) is removed
# first: a leftover value from .env, a start.sh experiment or your shell would silently change what the tests expect. The first run
# needs internet access so Maven can download the pinned dependencies. Output is also saved under .run/results/ (it contains no
# secret).
# Summary: before Maven starts a marker file is created; afterwards only the surefire report files NEWER than the marker
# (target/surefire-reports/*.txt written by THIS run, never a stale one) are added up and printed as one line:
#   tests_run=N failures=N errors=N skipped=N
# followed by maven_exit_status=N. The exit status is Maven's. Tests only prove what they assert; see docs/17-VERIFICATION.md.
# Exit status: 0 all tests passed; non-zero Maven's status; 1 usage error.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

CLASS=""
while [ $# -gt 0 ]; do
  case "$1" in
    --class) need_val "$@"; CLASS="$2"; shift 2 ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done
if [ -n "$CLASS" ]; then
  case "$CLASS" in
    -*|*[!A-Za-z0-9_.*#,]*) die "--class must be a class name pattern made of letters, digits, '_', '.', '*', '#' and ',' (got: $CLASS)" ;;
  esac
fi

require_java21
need_cmd mvn

for _prefix in PAYPLAY_ SPRING_ SERVER_ MANAGEMENT_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done

mkdir -p "$RUN_DIR/results"
chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
OUT="$(result_file test)"
MARKER="$RUN_DIR/results/.test-marker"
touch "$MARKER"
# one second of margin for file systems with a coarse time stamp: every report of this run is written well after the marker
sleep 1

log "note: the Spring tests start their own server on a random port and need no running lab (a running application is not touched)"
status=0
if [ -n "$CLASS" ]; then
  log "running: mvn -q test -Dtest=$CLASS -Dsurefire.failIfNoSpecifiedTests=false"
  ( cd "$PROJECT_DIR" && mvn -q test "-Dtest=$CLASS" -Dsurefire.failIfNoSpecifiedTests=false ) 2>&1 | tee "$OUT" || status=$?
else
  log "running: mvn -q test"
  ( cd "$PROJECT_DIR" && mvn -q test ) 2>&1 | tee "$OUT" || status=$?
fi

echo
echo "== Surefire summary (reports newer than the start of this run in target/surefire-reports; quiet mode prints only failures above) =="
REPORTS=""
if [ -d "$PROJECT_DIR/target/surefire-reports" ]; then
  REPORTS="$(find "$PROJECT_DIR/target/surefire-reports" -name '*.txt' -type f -newer "$MARKER" 2>/dev/null || true)"
fi
if [ -z "$REPORTS" ]; then
  echo "no surefire report files from this run were found (compilation error, or no test matched)"
fi
{ if [ -n "$REPORTS" ]; then printf '%s\n' "$REPORTS" | while IFS= read -r f; do grep -h '^Tests run:' "$f" || true; done; fi; } | awk '
  { for (i = 1; i <= NF; i++) {
      if ($i == "run:") r += $(i + 1) + 0
      if ($i == "Failures:") f += $(i + 1) + 0
      if ($i == "Errors:") e += $(i + 1) + 0
      if ($i == "Skipped:") s += $(i + 1) + 0 } }
  END { printf "tests_run=%d failures=%d errors=%d skipped=%d\n", r, f, e, s }'
rm -f "$MARKER"
echo "maven_exit_status=$status"
exit "$status"
`````

## `scripts/tool.sh`

`````bash
#!/usr/bin/env bash
# tool.sh - runs the PayPlay lab tool (com.senior.payplay.lab.Cli): builds first when needed, then
#   java -cp target/classes com.senior.payplay.lab.Cli ARGS
#
# Usage (from week-05):  bash scripts/tool.sh <command> [options]
# Commands (see GENERATION_BRIEF section 5): duplicates, webhook, timeline, changecost. Examples:
#   bash scripts/tool.sh duplicates --base http://127.0.0.1:20501 --order O1 --count 20 --mode same-key
#   bash scripts/tool.sh timeline --base http://127.0.0.1:20501 --payment-id PAY-000001
#   bash scripts/tool.sh changecost --root .
#   bash scripts/tool.sh webhook --base http://127.0.0.1:20501 --provider upinet --merchant-ref PAY-000001 \
#        --event payment.succeeded --event-id evt-manual-0001 --secret-file .run/webhook-secret
# The webhook secret is given only as a FILE (--secret-file), never as a value on the command line. Standard output is the tool's
# key=value lines (last line result=done); build messages go to standard error. The working directory of the tool is the project root, so
# relative paths such as .run/webhook-secret and '--root .' work from anywhere.
# Exit status: the tool's (0 ok, 2 usage error, 3 a request could not be made); 1 when the build fails.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac

run_tool "$@"
`````

