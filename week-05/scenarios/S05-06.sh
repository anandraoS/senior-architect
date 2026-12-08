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
