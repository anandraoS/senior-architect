#!/usr/bin/env bash
# Scenario ID      : S04-12
# Title            : Courier outage and recovery
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : The ETA depends on a separate planning service that WILL be down sometimes. The tracking API must degrade, not collapse:
#                    the ETA answers a fast, honest 502 courier_unavailable, while the core features (tracking, history) keep working, and the ETA
#                    comes back by itself when the dependency returns. The second half of the scenario shows the other kind of outage: the
#                    application itself restarts and, because state lives only in memory (ADR-002, known defect 1), a courier event accepted
#                    before the restart is gone. That is acceptable for a lab and a serious defect for a product.
# Prerequisites    : Java 21, Maven (first build), curl, ports 20401 (or 20404), 20402, 20405 free, and the courier token that start.sh generates.
#                    The scenario RESTARTS the application itself (bash scripts/start.sh --lab, twice) and restores the default runtime
#                    (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C. The courier simulator is stopped and started by the scenario
#                    (bash scripts/courier.sh stop, then start).
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-12   or   bash scenarios/S04-12.sh)
# Commands         : restart_runtime --lab ; lab_stats_reset ; bash scripts/courier.sh stop ;
#                    GET eta of PP-000050 (HTTP_TIME_MS), tracking and history of PP-000050, lab_stat courier.unavailable ;
#                    bash scripts/courier.sh start ; GET eta again (bounded retry, at most 10 x 0.5 s) ;
#                    courier_event PP-000030 IN_TRANSIT (201, eventCount 2) ; restart_runtime --lab ; tracking of PP-000030 (eventCount back to 1)
# Configuration key to change : parcelpath.courier.base-url, parcelpath.courier.connect-timeout-ms (200), parcelpath.deadline.* ;
#                    the in-memory store is ADR-002 (a durable store is the fix for the second half).
# Assertions       : 12 fixed assertions: outage: ETA answers 502, error code courier_unavailable, ETA in under 1000 ms, tracking 200, history 200,
#                    lab courier.unavailable >= 1 (6); recovery: ETA answers 200 within the bounded retry, etaMinutes 35 (2); restart: the event was
#                    accepted (201) and eventCount was 2, after the restart eventCount is 1 again and PP-000030 is CREATED again (4).
# Predicted outcome (PREDICTED, not measured): with the simulator stopped the connection is refused immediately, so the ETA answers 502
#                    courier_unavailable in a few milliseconds (well under 1 s), while tracking and history are unaffected (200) and the lab counter
#                    courier.unavailable is at least 1. After the simulator is started again the next ETA answers 200 with etaMinutes 35 (15 +
#                    (50 * 7) % 165); no restart of the application is needed (the HttpClient opens a new connection per attempt). After the
#                    application restart the fixture is re-created: PP-000030 is CREATED with 1 event again, the accepted event is lost.
# Diagnostic hypotheses: a 504 instead of 502 means the connection attempt hung instead of being refused (a firewall drop or a wrong host; the
#                    connect timeout of 200 ms then decides); a 502 that persists after the courier restarted means the ETA path caches a failure
#                    or the simulator did not come back (bash scripts/courier.sh stats); a surviving event after the restart means state is
#                    persisted somewhere unexpected (not the case in this project).
# Fix              : first half: classify dependency failures (refused -> 502, timeout -> 504), fail fast, keep unrelated endpoints independent,
#                    add retries with a budget and a circuit breaker; second half: persist the events (database or log) and make restarts safe.
# Rollback         : bash scripts/courier.sh start (when the simulator was left stopped), bash scripts/start.sh --lab (default runtime).
# Cleanup          : the trap restores the default runtime (restore_default_runtime), which also starts the courier simulator, and kills background
#                    jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 3 minutes (two application starts, a few seconds for the outage and recovery steps).
# Production adaptation: health-check dependencies separately from the service's own liveness, degrade features (ETA) rather than the whole API,
#                    use a circuit breaker with half-open probes for recovery, and keep durable state so that a restart or a deploy never loses
#                    accepted business events.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
OUT="$(result_file S04-12)"
status=0
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restore_default_runtime may call die (exit). It stops and starts everything, including a courier simulator left stopped.
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-12 courier outage and recovery =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: fresh default runtime with lab endpoints --"
  RESTARTED=1
  restart_runtime --lab || { echo "restart_runtime --lab failed"; exit 1; }
  refresh_urls
  echo "runtime mode: $RUNTIME_MODE   base: $BASE_URL"
  lab_stats_reset || { echo "lab stats reset failed"; exit 1; }

  echo
  echo "-- step 2: courier outage (bash scripts/courier.sh stop) --"
  bash scripts/courier.sh stop || { echo "courier.sh stop failed"; exit 1; }
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/eta"
  O_CODE="$HTTP_CODE"; O_BODY="$HTTP_BODY"; O_MS="$HTTP_TIME_MS"
  echo "ETA during the outage: HTTP $O_CODE $O_BODY in ${O_MS:-?} ms"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/tracking"
  OT_CODE="$HTTP_CODE"
  echo "tracking during the outage: HTTP $OT_CODE"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20"
  OH_CODE="$HTTP_CODE"
  echo "history during the outage: HTTP $OH_CODE"
  UNAVAILABLE="$(lab_stat courier.unavailable || true)"
  echo "lab courier.unavailable: ${UNAVAILABLE:-?}"

  echo
  echo "-- step 3: recovery (bash scripts/courier.sh start), bounded retry of the ETA (at most 10 x 0.5 s) --"
  bash scripts/courier.sh start || { echo "courier.sh start failed"; exit 1; }
  i=0
  R_CODE=""
  R_BODY=""
  while [ "$i" -lt 10 ]; do
    http_call GET "$BASE_URL/api/v1/parcels/PP-000050/eta"
    R_CODE="$HTTP_CODE"; R_BODY="$HTTP_BODY"
    if [ "$R_CODE" = "200" ]; then break; fi
    i=$((i + 1))
    sleep 0.5
  done
  echo "ETA after the restart of the courier (after $i retries): HTTP $R_CODE $R_BODY"

  echo
  echo "-- step 4: in-memory state (known defect 1): add an event on PP-000030, then restart the application --"
  EID="$(event_id s0412 1)"
  courier_event PP-000030 "{\"eventId\":\"$EID\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"before the restart\"}"
  E_CODE="$HTTP_CODE"
  echo "event before the restart: HTTP $E_CODE $HTTP_BODY"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000030/tracking"
  B_COUNT="$(json_num "$HTTP_BODY" eventCount)"
  echo "PP-000030 before the restart: eventCount=${B_COUNT:-?}"
  restart_runtime --lab || { echo "restart_runtime --lab failed"; exit 1; }
  refresh_urls
  http_call GET "$BASE_URL/api/v1/parcels/PP-000030/tracking"
  A_COUNT="$(json_num "$HTTP_BODY" eventCount)"
  A_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "PP-000030 after the restart: status=${A_STATUS:-?} eventCount=${A_COUNT:-?}"
  echo "PREDICTED: the event is gone (known defect 1: state is in memory, ADR-002)."

  echo
  echo "== Assertions =="
  assert_eq "outage: ETA answers 502" "502" "$O_CODE"
  assert_eq "outage: ETA error code" "courier_unavailable" "$(json_val "$O_BODY" error)"
  assert_lt "outage: ETA fails fast (under 1000 ms)" "1000" "$O_MS"
  assert_eq "outage: tracking still answers 200" "200" "$OT_CODE"
  assert_eq "outage: history still answers 200" "200" "$OH_CODE"
  assert_ge "outage: lab courier.unavailable counted the failure" "1" "$UNAVAILABLE"
  assert_eq "recovery: ETA answers 200 after the courier is back (bounded retry)" "200" "$R_CODE"
  assert_eq "recovery: etaMinutes of PP-000050" "35" "$(json_num "$R_BODY" etaMinutes)"
  assert_eq "restart test: the courier event was accepted (201)" "201" "$E_CODE"
  assert_eq "restart test: eventCount of PP-000030 was 2 before the restart" "2" "$B_COUNT"
  assert_eq "restart test: documents a limitation (known defect 1): eventCount of PP-000030 is 1 again after the restart" "1" "$A_COUNT"
  assert_eq "restart test: documents a limitation (known defect 1): PP-000030 is CREATED again after the restart" "CREATED" "$A_STATUS"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
