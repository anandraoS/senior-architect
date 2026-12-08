#!/usr/bin/env bash
# Scenario ID      : S02-04
# Title            : Reservation expiry - the sweep returns exactly one unit; confirm versus expire is mutually exclusive
# Business impact  : A shopper who reserves a phone and walks away must not hold it forever, otherwise the shop sells out to ghosts.
#                    The sweep must give back exactly the reserved unit (once), a late payment must be refused after expiry, and
#                    a payment that races with the sweep must end in exactly one of CONFIRMED or EXPIRED, never both.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 30 seconds (it waits for a 6-second time to live twice).
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-04   or   bash scenarios/S02-04.sh)
# Commands         : bash scripts/start.sh --ttl-seconds 6 --no-worker     (the worker is off: the scenario sweeps with POST /admin/expire)
#                    bash scripts/seed.sh --stock 3 ; PUT carts ; POST /checkout/S001/reserve ; POST /checkout/S002/reserve
#                    POST /reservations/{id}/confirm ; POST /admin/expire ; bash scripts/db.sh invariants
# Configuration key to change : phonerush.reservation.ttl-seconds (start.sh --ttl-seconds N), phonerush.expiry.worker-enabled
#                    (start.sh --no-worker), phonerush.expiry.interval-ms and batch for the worker.
# Predicted outcome (PREDICTED, not measured): a sweep before the TTL expires 0; S002 confirms (200 CONFIRMED) before the TTL; after the TTL
#                    the sweep expires exactly 1 (S001), available goes 1 -> 2 and stays 2 on a second sweep; confirming S001 now gives
#                    409 reservation_expired; in the race part every reservation ends CONFIRMED (confirm 200) or EXPIRED (confirm 409),
#                    never both, and INV-STOCK holds. Which side wins near the boundary is timing dependent and is only reported.
# Diagnostic hypotheses: double release (stock above total) means the sweep is not guarded by status; a confirmed AND expired row
#                    means confirm and expire are not mutually exclusive. Evidence: GET /reservations/{id}, db.sh invariants.
# Fix              : the two guarded UPDATEs (status = 'RESERVED' AND expires_at > :now for confirm, <= :now for expiry).
# Rollback         : bash scripts/seed.sh --stock 3 resets the fixture.
# Cleanup          : the scenario kills any background curls and stops the app (trap inside the output group); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: sweep in small batches with SKIP LOCKED, expose the oldest-due age as a metric, take time from one clock
#                    source (here the injected Clock; clock skew between replicas is an ADR 006 trade-off).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-04)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
TTL=6
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where BG_PIDS and the background jobs are
  # visible): it kills the recorded background pids (with their children) and then stops the app. The exit status is unchanged.
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-04 reservation expiry (ttl ${TTL}s, worker off, sweeps by POST /admin/expire) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  bash scripts/start.sh --ttl-seconds "$TTL" --no-worker || { echo "start.sh failed"; exit 1; }
  refresh_urls
  fixture_reset 3 || { echo "fixture reset failed"; exit 1; }
  mkdir -p .run/results
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  cart_put "$BASE_URL" S001
  cart_put "$BASE_URL" S002

  echo
  echo "-- part A: two reservations, confirm one, sweep too early --"
  reserve_as "$BASE_URL" S001 "s0204-a-$RUN_ID"
  R1_CODE="$HTTP_CODE"; R1_ID="$(json_val "$HTTP_BODY" reservationId)"
  reserve_as "$BASE_URL" S002 "s0204-b-$RUN_ID"
  R2_CODE="$HTTP_CODE"; R2_ID="$(json_val "$HTTP_BODY" reservationId)"
  echo "reserve S001: HTTP $R1_CODE id=$R1_ID ; reserve S002: HTTP $R2_CODE id=$R2_ID"
  confirm_as "$BASE_URL" "${R2_ID:-none}"
  CONF2_CODE="$HTTP_CODE"; CONF2_BODY="$HTTP_BODY"
  echo "confirm S002 before expiry: HTTP $CONF2_CODE $CONF2_BODY"
  admin_call POST "$BASE_URL/admin/expire"
  EARLY_CODE="$HTTP_CODE"; EARLY_EXPIRED="$(json_num "$HTTP_BODY" expired)"
  echo "sweep before the TTL: HTTP $EARLY_CODE expired=$EARLY_EXPIRED"
  INV_A="$(api_get "$BASE_URL/inventory/$SKU")" || INV_A=""
  echo "inventory: $INV_A"

  echo
  echo "-- part B: wait past the TTL, sweep, confirm too late, sweep again --"
  sleep $((TTL + 1))
  admin_call POST "$BASE_URL/admin/expire"
  SW1_CODE="$HTTP_CODE"; SW1_EXPIRED="$(json_num "$HTTP_BODY" expired)"
  echo "sweep after the TTL: HTTP $SW1_CODE expired=$SW1_EXPIRED"
  INV_B="$(api_get "$BASE_URL/inventory/$SKU")" || INV_B=""
  echo "inventory: $INV_B"
  confirm_as "$BASE_URL" "${R1_ID:-none}"
  LATE_CODE="$HTTP_CODE"; LATE_BODY="$HTTP_BODY"
  echo "confirm S001 after expiry: HTTP $LATE_CODE $LATE_BODY"
  admin_call POST "$BASE_URL/admin/expire"
  SW2_CODE="$HTTP_CODE"; SW2_EXPIRED="$(json_num "$HTTP_BODY" expired)"
  echo "second sweep: HTTP $SW2_CODE expired=$SW2_EXPIRED"
  INV_B2="$(api_get "$BASE_URL/inventory/$SKU")" || INV_B2=""
  echo "inventory: $INV_B2"
  INVS_B="$(db_invariants phonerush)" || INVS_B=""
  echo "$INVS_B"

  echo
  echo "-- part C: confirm versus sweep around the expiry boundary (5 reservations, stock 5) --"
  fixture_reset 5 || { echo "fixture reset failed"; exit 1; }
  RACE_IDS=""
  i=1
  while [ "$i" -le 5 ]; do
    cart_put "$BASE_URL" "$(shopper_id "$i")"
    reserve_as "$BASE_URL" "$(shopper_id "$i")" "s0204-r$i-$RUN_ID"
    rid="$(json_val "$HTTP_BODY" reservationId)"
    echo "reserve $(shopper_id "$i"): HTTP $HTTP_CODE id=$rid"
    RACE_IDS="$RACE_IDS$rid "
    i=$((i + 1))
  done
  N_IDS="$(printf '%s\n' $RACE_IDS | grep -c . || true)"
  # Confirms are staggered from 5.0 s to 6.6 s after the last reserve (the TTL is 6 s from each reserve), while a sweeper calls
  # /admin/expire every 0.1 s from 5 s to 8 s: some confirms land before their reservation is due, some after.
  TOKEN="$(admin_token)"
  i=1
  for rid in $RACE_IDS; do
    delay="$(awk -v i="$i" 'BEGIN { printf "%.1f", 5 + (i - 1) * 0.4 }')"
    ( sleep "$delay"; curl -sS --max-time 20 -w '\n%{http_code}' -X POST "$BASE_URL/reservations/$rid/confirm" \
        -H 'Content-Type: application/json' --data '{"paymentMethod":"SIMULATED_OK"}' > ".run/results/s0204-confirm-$i.txt" 2>/dev/null ) &
    BG_PIDS="$BG_PIDS $!"
    i=$((i + 1))
  done
  (
    sleep 5
    j=0
    while [ "$j" -lt 30 ]; do
      curl_with_token "$TOKEN" -sS --max-time 5 -X POST "$BASE_URL/admin/expire" >/dev/null 2>&1 || true
      sleep 0.1
      j=$((j + 1))
    done
  ) &
  BG_PIDS="$BG_PIDS $!"
  unset TOKEN
  wait
  BG_PIDS=""
  admin_call POST "$BASE_URL/admin/expire"
  echo "final sweep: HTTP $HTTP_CODE expired=$(json_num "$HTTP_BODY" expired)"
  bad=0; c200=0; c409=0; st_confirmed=0; st_expired=0; st_other=0; i=1
  for rid in $RACE_IDS; do
    f=".run/results/s0204-confirm-$i.txt"
    ccode=""
    if [ -s "$f" ]; then ccode="$(tail -n 1 "$f")"; fi
    http_call "$BASE_URL/reservations/$rid"
    st="$(json_val "$HTTP_BODY" status)"
    echo "reservation $i: confirm HTTP ${ccode:-none}, final status ${st:-unknown}"
    case "$ccode" in 200) c200=$((c200 + 1)) ;; 409) c409=$((c409 + 1)) ;; *) bad=$((bad + 1)) ;; esac
    case "$st" in
      CONFIRMED) st_confirmed=$((st_confirmed + 1)); if [ "$ccode" != "200" ]; then bad=$((bad + 1)); fi ;;
      EXPIRED) st_expired=$((st_expired + 1)); if [ "$ccode" != "409" ]; then bad=$((bad + 1)); fi ;;
      *) st_other=$((st_other + 1)) ;;
    esac
    i=$((i + 1))
  done
  mixed="false"
  if [ "$st_confirmed" -gt 0 ] && [ "$st_expired" -gt 0 ]; then mixed="true"; fi
  echo "race_confirmed=$st_confirmed race_expired=$st_expired race_other=$st_other confirm_200=$c200 confirm_409=$c409 race_boundary_mixed=$mixed"
  if [ "$mixed" != "true" ]; then echo "NOTE: every reservation fell on the same side of the boundary this time; that is allowed (timing dependent)."; fi
  INVS_C="$(db_invariants phonerush)" || INVS_C=""
  echo "$INVS_C"
  bash scripts/stop.sh

  echo
  echo "== Assertions =="
  assert_eq "reserve S001" "201" "$R1_CODE"
  assert_eq "reserve S002" "201" "$R2_CODE"
  assert_eq "confirm S002 before the TTL" "200" "$CONF2_CODE"
  assert_eq "confirmed reservation status" "CONFIRMED" "$(json_val "$CONF2_BODY" status)"
  assert_eq "sweep before the TTL answers 200" "200" "$EARLY_CODE"
  assert_eq "sweep before the TTL expires nothing" "0" "$EARLY_EXPIRED"
  assert_eq "before expiry: available 1 (3 - 2 reserved)" "1" "$(json_num "$INV_A" available)"
  assert_eq "sweep after the TTL expires exactly one reservation" "1" "$SW1_EXPIRED"
  assert_eq "after the sweep: available 2 (exactly one unit returned)" "2" "$(json_num "$INV_B" available)"
  assert_eq "confirm after expiry is 409" "409" "$LATE_CODE"
  assert_eq "confirm after expiry: error code" "reservation_expired" "$(json_val "$LATE_BODY" error)"
  assert_eq "second sweep expires nothing (idempotent)" "0" "$SW2_EXPIRED"
  assert_eq "second sweep: available still 2" "2" "$(json_num "$INV_B2" available)"
  assert_eq "SQL INV-STOCK after part B" "true" "$(kv "$INVS_B" inv_stock_ok)"
  assert_eq "SQL: one CONFIRMED unit after part B" "1" "$(kv "$INVS_B" confirmed)"
  assert_eq "race: all 5 reservations were created (ids captured)" "5" "$N_IDS"
  assert_eq "race: every confirm answered 200 or 409 and matched the final status" "0" "$bad"
  assert_eq "race: no reservation left RESERVED or unknown" "0" "$st_other"
  assert_eq "race: confirm 200 count equals CONFIRMED count" "$st_confirmed" "$c200"
  assert_eq "race: SQL INV-STOCK holds" "true" "$(kv "$INVS_C" inv_stock_ok)"
  assert_eq "race: SQL reserved quantity is 0" "0" "$(kv "$INVS_C" reserved)"
  assert_eq "race: SQL confirmed equals the CONFIRMED count" "$st_confirmed" "$(kv "$INVS_C" confirmed)"
  assert_eq "race: available = 5 - confirmed" "$((5 - st_confirmed))" "$(kv "$INVS_C" available)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
