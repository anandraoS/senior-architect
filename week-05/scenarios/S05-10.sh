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
