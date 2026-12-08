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
