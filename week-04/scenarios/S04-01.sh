#!/usr/bin/env bash
# Scenario ID      : S04-01
# Title            : REST and gRPC return the same tracking result
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A partner system reads parcel tracking over REST today and wants to move to gRPC. If the two protocols ever disagree
#                    (a status mapped differently, a missing last event, a different page boundary) the partner shows customers the wrong
#                    parcel state and support cannot tell which protocol to believe. One shared service layer behind two thin adapters is
#                    meant to make that impossible; this scenario proves it over the whole fixture instead of a few samples.
# Prerequisites    : The application is already running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Runtime mvc-platform or mvc-virtual (gRPC exists only in tracking-mvc), Java 21 (lab tools), Maven for the first build,
#                    ports 20401, 20402, 20405 free. If the application is not reachable, lab mode is off or the runtime has no gRPC, the
#                    scenario prints how to start it and exits with status 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-01   or   bash scenarios/S04-01.sh)
# Commands         : POST /lab/reset  (re-creates the fixture, so earlier courier events cannot disturb the comparison)
#                    run_lab parity --rest $BASE_URL --grpc $GRPC_TARGET --parcels 100
#                    GET /api/v1/parcels?status=CREATED|IN_TRANSIT|DELIVERED&limit=100 and GET /api/v1/parcels?limit=100
#                    (the number of "parcelId" occurrences in each body is the number of parcels in the page)
# Configuration key to change : parcelpath.grpc.enabled / parcelpath.grpc.port (start.sh --grpc-off turns gRPC off: the scenario then exits 2).
# Assertions       : 11 fixed assertions: lab reset answers 200 (1), parity keys parcels_checked, tracking_mismatches, history_mismatches,
#                    rest_errors, grpc_errors, parity_ok (6), fixture counts CREATED, IN_TRANSIT, DELIVERED and the unfiltered page (4).
# Predicted outcome (PREDICTED, not measured): parcels_checked=100, both mismatch counters 0, both error counters 0, parity_ok=true; the status
#                    filter returns 30 CREATED, 40 IN_TRANSIT and 30 DELIVERED parcels and limit=100 returns all 100 in one page.
# Diagnostic hypotheses: tracking_mismatches > 0 with lines 'mismatch=...' naming one field means the gRPC mapper converts that field differently
#                    (the enum string, the empty-string-for-null rule of estimated_delivery, last_event); history_mismatches > 0 usually means a
#                    different effective limit or an off-by-one in next_cursor; grpc_errors > 0 means 20402 is not serving (check .run/logs/tracking.log);
#                    wrong status counts mean the fixture generator or the list filter changed.
# Fix              : keep the REST and gRPC adapters thin and let both call TrackingService with the same arguments; map enums in exactly one place.
# Rollback         : n/a (read only after the reset); bash scripts/seed.sh re-creates the fixture at any time.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 to 30 seconds (200 tracking calls and 100 history calls; the first call includes the lab tools build).
# Production adaptation: run a parity job like this one in the pipeline for every API that is exposed on two protocols, against production-shaped
#                    data, and make a mismatch block the release; generate both adapters from one contract where possible.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-01 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_runtime mvc-platform mvc-virtual
OUT="$(result_file S04-01)"
status=0
# count_of <text> <fixed string>: number of occurrences, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-01 REST and gRPC return the same tracking result (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: re-create the fixture (POST /lab/reset) --"
  http_call POST "$BASE_URL/lab/reset"
  RESET_CODE="$HTTP_CODE"
  echo "lab reset: HTTP $RESET_CODE $HTTP_BODY"

  echo
  echo "-- step 2: parity of tracking and history over 100 parcels, REST against gRPC --"
  PARITY="$(run_lab parity --rest "$BASE_URL" --grpc "$GRPC_TARGET" --parcels 100)" || true
  echo "$PARITY"

  echo
  echo "-- step 3: fixture counts through the status filter (limit=100, one page) --"
  http_call GET "$BASE_URL/api/v1/parcels?status=CREATED&limit=100"
  N_CREATED="$(count_of "$HTTP_BODY" '"parcelId"')"
  http_call GET "$BASE_URL/api/v1/parcels?status=IN_TRANSIT&limit=100"
  N_TRANSIT="$(count_of "$HTTP_BODY" '"parcelId"')"
  http_call GET "$BASE_URL/api/v1/parcels?status=DELIVERED&limit=100"
  N_DELIVERED="$(count_of "$HTTP_BODY" '"parcelId"')"
  http_call GET "$BASE_URL/api/v1/parcels?limit=100"
  N_ALL="$(count_of "$HTTP_BODY" '"parcelId"')"
  echo "CREATED=$N_CREATED IN_TRANSIT=$N_TRANSIT DELIVERED=$N_DELIVERED all=$N_ALL"

  echo
  echo "== Assertions =="
  assert_eq "lab reset answers 200" "200" "$RESET_CODE"
  assert_eq "parity: parcels_checked" "100" "$(kv "$PARITY" parcels_checked)"
  assert_eq "parity: tracking_mismatches" "0" "$(kv "$PARITY" tracking_mismatches)"
  assert_eq "parity: history_mismatches" "0" "$(kv "$PARITY" history_mismatches)"
  assert_eq "parity: rest_errors" "0" "$(kv "$PARITY" rest_errors)"
  assert_eq "parity: grpc_errors" "0" "$(kv "$PARITY" grpc_errors)"
  assert_eq "parity: parity_ok" "true" "$(kv "$PARITY" parity_ok)"
  assert_eq "fixture: 30 CREATED parcels" "30" "$N_CREATED"
  assert_eq "fixture: 40 IN_TRANSIT parcels" "40" "$N_TRANSIT"
  assert_eq "fixture: 30 DELIVERED parcels" "30" "$N_DELIVERED"
  assert_eq "fixture: limit=100 returns all 100 parcels in one page" "100" "$N_ALL"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
