#!/usr/bin/env bash
# Scenario ID      : S04-04
# Title            : Courier updates, transitions and duplicate suppression
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : Couriers' handheld scanners post status events over flaky mobile networks, so the same scan is often sent twice. The service
#                    must apply it once (idempotent by eventId), refuse a different scan that reuses the id, refuse impossible state changes
#                    (a delivered parcel cannot go back in transit) and refuse anyone without the courier token. Otherwise customers see
#                    duplicated scans, parcels that "un-deliver" themselves, or forged statuses.
# Prerequisites    : The application is running in its default mode with lab endpoints (the scenario resets the fixture): bash scripts/start.sh --lab
#                    (any runtime, REST only), curl, and the courier token file .run/courier-token. Otherwise it prints how to start it and exits 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-04   or   bash scenarios/S04-04.sh)
# Commands         : POST /lab/reset ; tracking of PP-000030 (CREATED, 1 event) ;
#                    courier_event PP-000030 IN_TRANSIT (new eventId) -> 201 ; the same request again -> 200 replayed ; the same eventId with another
#                    location -> 409 event_id_reused ; courier_event PP-000100 (DELIVERED) IN_TRANSIT -> 409 invalid_transition ;
#                    courier_event PP-000031 (IN_TRANSIT) DELIVERED -> 201, then IN_TRANSIT again -> 409 invalid_transition ;
#                    http_call POST with the header 'X-Courier-Token: not-the-token' (a fixed fake value, not a secret) -> 401 unauthorized ;
#                    GET tracking after every step (status and eventCount).
# Configuration key to change : ParcelStatus.canBeFollowedBy (the transition table) and the event id rule in core; parcelpath.courier-token.
# Assertions       : 24 fixed assertions: lab reset (1); initial state of PP-000030 (2); first event: 201, replayed false, status, count (4); replay: 200,
#                    replayed true, count (3); id reuse: 409, code, count (3); delivered parcel: 409, code, status stays (3); PP-000031: 201, status
#                    DELIVERED, then 409 and code (4); wrong token: 401, code, count unchanged (3); plus the final state of PP-000030 once more (1).
# Predicted outcome (PREDICTED, not measured): PP-000030 goes CREATED -> IN_TRANSIT with eventCount 1 -> 2 on the first post; the replay answers 200
#                    with replayed true and the count stays 2; the same eventId with another location answers 409 event_id_reused and the count
#                    stays 2; the delivered parcel PP-000100 refuses IN_TRANSIT with 409 invalid_transition and stays DELIVERED; PP-000031 accepts
#                    DELIVERED (201) and then refuses IN_TRANSIT (409); the wrong token answers 401 unauthorized and appends nothing.
# Diagnostic hypotheses: 201 for the replay means the idempotency lookup is missing or per-request; a replay count of 3 means the duplicate was
#                    appended before it was recognised; 200 for the id reuse means only the eventId is compared, not the content; 409 instead of
#                    401 for the wrong token means the authorisation check runs after the transition check (wrong order); a counter that moves
#                    after a refusal means the append is not atomic with the validation.
# Fix              : validate everything, then append and record the eventId in one atomic step; compare the stored content on a repeated eventId;
#                    check the token first.
# Rollback         : the scenario ends with POST /lab/reset; bash scripts/seed.sh does the same at any time.
# Cleanup          : no application restart, nothing left running. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 5 seconds.
# Production adaptation: make the idempotency record durable and shared (database unique key on the eventId), expire old ids deliberately, use one
#                    credential per courier with rotation, and alert on bursts of refused transitions (a sign of a buggy scanner firmware).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
refresh_urls
if ! wait_ready 10; then
  echo "S04-04 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
OUT="$(result_file S04-04)"
status=0
# ev_body <eventId> <status> <location> <note>: the JSON body of one courier event (all values are plain words and numbers, nothing to escape).
ev_body() { printf '{"eventId":"%s","status":"%s","location":"%s","note":"%s"}' "$1" "$2" "$3" "$4"; }
# track <parcel id>: GET tracking; sets TR_STATUS (status) and TR_COUNT (eventCount).
track() {
  http_call GET "$BASE_URL/api/v1/parcels/$1/tracking"
  TR_STATUS="$(json_val "$HTTP_BODY" status)"
  TR_COUNT="$(json_num "$HTTP_BODY" eventCount)"
}
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-04 courier updates, transitions and duplicate suppression (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 0: fixture and initial state of PP-000030 --"
  http_call POST "$BASE_URL/lab/reset"
  RESET_CODE="$HTTP_CODE"
  echo "lab reset: HTTP $RESET_CODE $HTTP_BODY"
  track PP-000030
  S0_STATUS="$TR_STATUS"; S0_COUNT="$TR_COUNT"
  echo "PP-000030 before: status=$S0_STATUS eventCount=$S0_COUNT"

  echo
  echo "-- step 1: first event CREATED -> IN_TRANSIT on PP-000030 --"
  E1="$(event_id s0404 1)"
  BODY1="$(ev_body "$E1" IN_TRANSIT "Aster Hub" "picked up")"
  courier_event PP-000030 "$BODY1"
  C1="$HTTP_CODE"; B1="$HTTP_BODY"
  echo "first post: HTTP $C1 $B1"
  track PP-000030
  S1_STATUS="$TR_STATUS"; S1_COUNT="$TR_COUNT"
  echo "PP-000030 after: status=$S1_STATUS eventCount=$S1_COUNT"

  echo
  echo "-- step 2: the same request again (a replay) --"
  courier_event PP-000030 "$BODY1"
  C2="$HTTP_CODE"; B2="$HTTP_BODY"
  echo "replay: HTTP $C2 $B2"
  track PP-000030
  S2_COUNT="$TR_COUNT"
  echo "eventCount after replay: $S2_COUNT"

  echo
  echo "-- step 3: the same eventId with a different location --"
  courier_event PP-000030 "$(ev_body "$E1" IN_TRANSIT "Birch Depot" "picked up")"
  C3="$HTTP_CODE"; B3="$HTTP_BODY"
  echo "id reuse: HTTP $C3 $B3"
  track PP-000030
  S3_COUNT="$TR_COUNT"
  echo "eventCount after id reuse: $S3_COUNT"

  echo
  echo "-- step 4: IN_TRANSIT on the delivered parcel PP-000100 --"
  E4="$(event_id s0404 4)"
  courier_event PP-000100 "$(ev_body "$E4" IN_TRANSIT "Cedar Hub" "should be refused")"
  C4="$HTTP_CODE"; B4="$HTTP_BODY"
  echo "delivered parcel: HTTP $C4 $B4"
  track PP-000100
  S4_STATUS="$TR_STATUS"
  echo "PP-000100 status: $S4_STATUS"

  echo
  echo "-- step 5: DELIVERED on PP-000031 (IN_TRANSIT), then IN_TRANSIT again --"
  E5="$(event_id s0404 5)"
  courier_event PP-000031 "$(ev_body "$E5" DELIVERED "Southgate" "handed over")"
  C5="$HTTP_CODE"; B5="$HTTP_BODY"
  echo "delivered post: HTTP $C5 $B5"
  track PP-000031
  S5_STATUS="$TR_STATUS"
  echo "PP-000031 status: $S5_STATUS"
  E6="$(event_id s0404 6)"
  courier_event PP-000031 "$(ev_body "$E6" IN_TRANSIT "Dune Depot" "after delivery")"
  C6="$HTTP_CODE"; B6="$HTTP_BODY"
  echo "in transit after delivered: HTTP $C6 $B6"

  echo
  echo "-- step 6: wrong token on PP-000030 (a fresh eventId, so only the token can be the reason) --"
  E7="$(event_id s0404 7)"
  http_call POST "$BASE_URL/api/v1/parcels/PP-000030/events" -H 'X-Courier-Token: not-the-token' -H 'Content-Type: application/json' \
    --data "$(ev_body "$E7" IN_TRANSIT "Elm Hub" "forged")"
  C7="$HTTP_CODE"; B7="$HTTP_BODY"
  echo "wrong token: HTTP $C7 $B7"
  track PP-000030
  S7_COUNT="$TR_COUNT"
  S7_STATUS="$TR_STATUS"
  echo "PP-000030: status=$S7_STATUS eventCount=$S7_COUNT"

  echo
  echo "-- restoring the fixture (POST /lab/reset) --"
  http_call POST "$BASE_URL/lab/reset"
  echo "lab reset: HTTP $HTTP_CODE"

  echo
  echo "== Assertions =="
  assert_eq "lab reset answers 200" "200" "$RESET_CODE"
  assert_eq "PP-000030 starts CREATED" "CREATED" "$S0_STATUS"
  assert_eq "PP-000030 starts with 1 event" "1" "$S0_COUNT"
  assert_eq "first event answers 201" "201" "$C1"
  assert_eq "first event: replayed is false" "false" "$(json_val "$B1" replayed)"
  assert_eq "first event: PP-000030 is IN_TRANSIT" "IN_TRANSIT" "$S1_STATUS"
  assert_eq "first event: eventCount 2" "2" "$S1_COUNT"
  assert_eq "replay answers 200" "200" "$C2"
  assert_eq "replay: replayed is true" "true" "$(json_val "$B2" replayed)"
  assert_eq "replay: eventCount unchanged (2)" "2" "$S2_COUNT"
  assert_eq "same eventId, different location answers 409" "409" "$C3"
  assert_eq "same eventId, different location: error code" "event_id_reused" "$(json_val "$B3" error)"
  assert_eq "id reuse: eventCount unchanged (2)" "2" "$S3_COUNT"
  assert_eq "IN_TRANSIT on a delivered parcel answers 409" "409" "$C4"
  assert_eq "IN_TRANSIT on a delivered parcel: error code" "invalid_transition" "$(json_val "$B4" error)"
  assert_eq "the delivered parcel PP-000100 stays DELIVERED" "DELIVERED" "$S4_STATUS"
  assert_eq "DELIVERED on PP-000031 answers 201" "201" "$C5"
  assert_eq "PP-000031 is DELIVERED" "DELIVERED" "$S5_STATUS"
  assert_eq "IN_TRANSIT after DELIVERED answers 409" "409" "$C6"
  assert_eq "IN_TRANSIT after DELIVERED: error code" "invalid_transition" "$(json_val "$B6" error)"
  assert_eq "wrong token answers 401" "401" "$C7"
  assert_eq "wrong token: error code" "unauthorized" "$(json_val "$B7" error)"
  assert_eq "wrong token: eventCount of PP-000030 unchanged (2)" "2" "$S7_COUNT"
  assert_eq "wrong token: PP-000030 is still IN_TRANSIT" "IN_TRANSIT" "$S7_STATUS"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
