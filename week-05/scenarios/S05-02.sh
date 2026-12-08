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
