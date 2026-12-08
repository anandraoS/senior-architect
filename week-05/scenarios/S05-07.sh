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
