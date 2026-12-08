#!/usr/bin/env bash
# Scenario ID      : S07-12
# Title            : The Coupling tool measures the difference, and the shop refuses unsafe configuration, hides its lab by default and guards it when on
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Two claims of the week must be checked from the outside. (1) "The modular app is less coupled than the baseline" is only a
#                    slogan until a tool counts it: the Coupling tool (tools/Coupling.java, JDK only) reads both source trees and reports area
#                    cycles, bidirectional area pairs and references into another module's internals; the PREDICTED direction is zero for the
#                    modular app and above zero for the baseline (the numbers are indicative, known defect 14). (2) A shop that starts with a
#                    typo in its fulfilment mode, with a remote fulfilment URL that points to a stranger's machine, with a timeout of 5 ms or
#                    bound to every network interface fails later and in a confusing place; failing fast at startup with a message that names
#                    the property is cheaper, and the lab endpoints (reset, failure injection) must answer 404 unless explicitly enabled and
#                    must be guarded by a Host check and a custom header when enabled.
# Prerequisites    : Java 21, curl, the modular and baseline jars built (bash scripts/build.sh all). Ports 20701 and 20702 free. No Maven run. The
#                    scenario starts apps itself (through scripts/start.sh, also WITHOUT --lab) and starts refusal cases directly with java -jar
#                    (port 0, loopback, ambient SPRING_*, SERVER_*, MANAGEMENT_*, ORDERTOWN_*, FULFILMENT_*, OT_* and JAVA_TOOL_OPTIONS variables
#                    removed, lab off), each bounded by 60 s. Everything is stopped by the EXIT trap. A missing jar makes it exit with status 2.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-12   or   bash scenarios/S07-12.sh)
# Commands         : bash scripts/compare.sh --format flat ; bash scripts/start.sh --app modular --fulfilment-mode bogus --lab ; bash scripts/start.sh
#                    --app modular --lab --fulfilment-mode remote --fulfilment-url http://192.0.2.10:20703 ; java -jar apps/modular/target/
#                    ordertown-modular.jar with --ordertown.fulfilment.mode=bogus, --ordertown.fulfilment.read-timeout-ms=5, --server.address=0.0.0.0,
#                    and mode remote with a URL that has a path ; bash scripts/start.sh --app modular (no --lab) and --app baseline (no --lab) :
#                    GET /lab/info, POST /lab/reset, POST /lab/fail?listener=none, GET /lab/events, GET /lab/consistency, GET /actuator/health,
#                    GET /api/v1/products ; start_app modular : the five hostile or incomplete lab requests and two accepted ones
# Configuration key to change : ordertown.fulfilment.mode, ordertown.fulfilment.url, ordertown.fulfilment.read-timeout-ms, server.address
#                    (platform.config.StartupChecks), ordertown.lab.enabled (platform.web.LabController and the filter order), the guard
#                    (platform.web.LabGuardFilter); the tool options (scripts/compare.sh, tools/Coupling.java).
# Assertions       : 53 fixed assertions. Coupling tool (9): compare.sh exits 0 (1); modular classes at least 1 (1) and baseline classes at least 1
#                    (1) (the tool really read both trees); area_cycles is 0 for modular (1) and at least 1 for baseline (1);
#                    cross_area_internal_refs is 0 for modular (1) and at least 1 for baseline (1); bidirectional_area_pairs is 0 for modular (1)
#                    and at least 1 for baseline (1). Refusals (12 = 6 x 2): start.sh with --fulfilment-mode bogus exits at least 1 (1) and its
#                    message names --fulfilment-mode (1); start.sh with remote mode and the non-loopback URL http://192.0.2.10:20703 exits at least
#                    1 (1) and .run/modular.log names ordertown.fulfilment.url (1); java with --ordertown.fulfilment.mode=bogus exits at least 1
#                    (1) and the output names ordertown.fulfilment.mode (1); java with --ordertown.fulfilment.read-timeout-ms=5 exits at least 1
#                    (1) and the output names ordertown.fulfilment.read-timeout-ms (1); java with --server.address=0.0.0.0 exits at least 1 (1)
#                    and the output names server.address (1); java with remote mode and the URL http://127.0.0.1:20703/evil (a path) exits at
#                    least 1 (1) and the output names ordertown.fulfilment.url (1). Lab off (13): modular without --lab: GET /lab/info answers 404
#                    (1) with error not_found (1); POST /lab/reset 404 (1); POST /lab/fail?listener=none 404 (1); GET /lab/events 404 (1); GET
#                    /lab/consistency 404 (1); GET /lab/info with Host evil.example:20701 still 404 (1) (the flag is checked before the guard); GET
#                    /actuator/health 200 (1); GET /api/v1/products 200 (1); baseline without --lab: GET /lab/info 404 (1), POST /lab/reset 404
#                    (1), GET /lab/info with Host evil.example:20702 404 (1), GET /actuator/health 200 (1). Lab guard on (19): five refused requests
#                    x 3 = 15 (HTTP status (1), error code (1), body exactly {"status":N,"error":"...","message":"..."} (1)): Host
#                    evil.example:20701 (403 forbidden_host); Host 127.0.0.1:1 (403 forbidden_host); POST /lab/reset without the header (400
#                    lab_header_required); POST /lab/reset with X-OrderTown-Lab: 0 (400 lab_header_required); POST /lab/reset with the header but
#                    Host evil.example:20701 (403 forbidden_host); two accepted requests x 2 = 4 (GET /lab/info with Host localhost:20701 answers
#                    200 (1) and names modular (1); POST /lab/reset with the header and Host localhost:20701 answers 200 (1) and status reset (1)).
#                    9 + 12 + 13 + 19 = 53.
# Predicted outcome (PREDICTED, not measured): the tool reports area_cycles 0, cross_area_internal_refs 0 and bidirectional_area_pairs 0 for the
#                    modular app and values above 0 for the baseline; all six refusals exit non-zero with a message that names the property; with the
#                    lab off every /lab/** call answers 404 not_found while health and the API work; with the lab on the guard answers 403 or 400
#                    to the five unsafe requests and 200 to the two well-formed ones.
# Diagnostic hypotheses: a modular area_cycles above 0 or internal references above 0 means a real cross-area reference in src/main/java (the tool
#                    counts reference metrics from src/main only, so the test-only probe classes under src/test/java, which violate the rules on
#                    purpose, never count; look for the offending import with grep); a refusal that times out (exit status
#                    -1) means the application started although it must not (StartupChecks missing or too late); output without the property name
#                    means a bare stack trace instead of a clear message; /lab/info answering 200 with the lab off means the gate is missing; 200
#                    for the Host evil.example request means the guard is missing or reads the wrong header.
# Fix              : validate every property in StartupChecks with a message that names it, gate LabController on ordertown.lab.enabled BEFORE the
#                    guard, run the guard (Host, then header) before any lab logic, and keep the tool's area rules documented next to its numbers.
# Rollback         : n/a (nothing is changed; the final lab reset of the guard step restores the fixture).
# Cleanup          : the trap kills any refusal JVM still alive, stops every app this scenario started and removes the temporary folder. Full cleanup:
#                    bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 2 to 5 minutes (a few seconds of tool run, two refused starts through start.sh, four refused JVM attempts, three app starts).
# Production adaptation: add the same startup checks to the deployment pipeline (a smoke start with a broken configuration must fail), run the coupling
#                    report on every merge and watch the trend, and put authentication in front of any administrative endpoint.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
for j in modular baseline; do
  [ -f "$(jar_rel "$j")" ] || { echo "S07-12 precondition failed: $(jar_rel "$j") is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
done
OUT="$(result_file S07-12)"
status=0
{
  STARTED=""
  TMPD=""
  REFUSE_PIDS=""
  scenario_cleanup() {
    kill_background_jobs $REFUSE_PIDS
    local sa
    for sa in $STARTED; do ( stop_app "$sa" ) >/dev/null 2>&1 || true; done
    if [ -n "$TMPD" ] && [ -d "$TMPD" ]; then
      rm -f "$TMPD"/* 2>/dev/null || true
      rmdir "$TMPD" 2>/dev/null || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/ordertown-s0712.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

  # refuse_run <java args...>: starts the modular jar in the background with the ambient settings removed (port 0, loopback, lab off), waits at
  # most 60 s for it to exit and sets REFUSE_RC (the exit status, or -1 when it was still running and had to be killed) and REFUSE_LOG (its output).
  refuse_run() {
    local logf pid i=0 rc=0 jarf
    jarf="$(jar_rel modular)"
    logf="$TMPD/refuse-$$-$RANDOM.log"
    (
      for ev in $(compgen -A export || true); do
        case "$ev" in
          SPRING_*|SERVER_*|MANAGEMENT_*|ORDERTOWN_*|FULFILMENT_*|OT_*|JDK_JAVA_OPTIONS|JAVA_TOOL_OPTIONS|_JAVA_OPTIONS) unset "$ev" 2>/dev/null || true ;;
        esac
      done
      exec java -Xmx256m -jar "$jarf" --server.port=0 --server.address=127.0.0.1 "$@"
    ) >"$logf" 2>&1 &
    pid=$!
    REFUSE_PIDS="$pid"
    while kill -0 "$pid" 2>/dev/null && [ "$i" -lt 120 ]; do
      sleep 0.5
      i=$((i + 1))
    done
    if kill -0 "$pid" 2>/dev/null; then
      kill_tree "$pid"
      wait "$pid" 2>/dev/null || true
      REFUSE_RC="-1"
    else
      wait "$pid" || rc=$?
      REFUSE_RC="$rc"
    fi
    REFUSE_PIDS=""
    REFUSE_LOG="$(cat "$logf" 2>/dev/null || true)"
    rm -f "$logf"
  }
  # expect <label> <status> <error>: three assertions on the last HTTP result (the lab guard step uses it with A=modular).
  expect() {
    assert_eq "$A: $1, HTTP status" "$2" "$HTTP_CODE"
    assert_eq "$A: $1, error code" "$3" "$(json_val "$HTTP_BODY" error)"
    assert_contains "$A: $1, body is exactly status, error, message" "$HTTP_BODY" "^\{\"status\":$2,\"error\":\"$3\",\"message\":\".*\"\}\$"
  }

  echo "== S07-12 coupling numbers, startup refusal, lab off and lab guard =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: the Coupling tool on both trees (bash scripts/compare.sh --format flat) --"
  CMP_RC=0
  CMP="$(bash scripts/compare.sh --format flat)" || CMP_RC=$?
  printf '%s\n' "$CMP" | sed -n '1,40p'
  echo "compare.sh exit status $CMP_RC"
  assert_eq "compare.sh exits 0" "0" "$CMP_RC"
  assert_ge "the tool read the modular tree (classes at least 1)" 1 "$(kv "$CMP" app.modular.classes)"
  assert_ge "the tool read the baseline tree (classes at least 1)" 1 "$(kv "$CMP" app.baseline.classes)"
  assert_eq "modular: area_cycles" "0" "$(kv "$CMP" app.modular.area_cycles)"
  assert_ge "baseline: area_cycles at least 1" 1 "$(kv "$CMP" app.baseline.area_cycles)"
  assert_eq "modular: cross_area_internal_refs" "0" "$(kv "$CMP" app.modular.cross_area_internal_refs)"
  assert_ge "baseline: cross_area_internal_refs at least 1" 1 "$(kv "$CMP" app.baseline.cross_area_internal_refs)"
  assert_eq "modular: bidirectional_area_pairs" "0" "$(kv "$CMP" app.modular.bidirectional_area_pairs)"
  assert_ge "baseline: bidirectional_area_pairs at least 1" 1 "$(kv "$CMP" app.baseline.bidirectional_area_pairs)"

  echo
  echo "-- step 2: refused starts through scripts/start.sh --"
  stop_app modular
  STARTED="$STARTED modular"
  R1_RC=0
  R1_TXT="$(bash scripts/start.sh --app modular --fulfilment-mode bogus --lab 2>&1)" || R1_RC=$?
  printf '%s\n' "$R1_TXT" | tail -n 3
  assert_ge "start.sh with --fulfilment-mode bogus exits with a failure status" 1 "$R1_RC"
  assert_contains "start.sh names --fulfilment-mode in its message" "$R1_TXT" 'fulfilment-mode'
  stop_app modular
  R2_RC=0
  R2_TXT="$(bash scripts/start.sh --app modular --lab --fulfilment-mode remote --fulfilment-url http://192.0.2.10:20703 2>&1)" || R2_RC=$?
  printf '%s\n' "$R2_TXT" | tail -n 3
  R2_LOG="$(cat "$RUN_DIR/modular.log" 2>/dev/null || true)"
  echo "start.sh exit status $R2_RC; the application log names: $(printf '%s\n' "$R2_LOG" | grep -m 1 'ordertown.fulfilment.url' || echo '(nothing)')"
  assert_ge "start.sh with a non-loopback fulfilment URL exits with a failure status" 1 "$R2_RC"
  assert_contains "the application log names ordertown.fulfilment.url" "$R2_LOG" 'ordertown\.fulfilment\.url'
  stop_app modular

  echo
  echo "-- step 3: refused starts of the jar itself (each at most 60 s) --"
  refuse_run --ordertown.fulfilment.mode=bogus
  echo "bogus mode: exit status $REFUSE_RC"
  printf '%s\n' "$REFUSE_LOG" | grep -iE 'ordertown\.fulfilment\.mode' | head -n 2 || true
  assert_ge "bogus fulfilment mode: the JVM exits with a failure status" 1 "$REFUSE_RC"
  assert_contains "bogus fulfilment mode: the output names ordertown.fulfilment.mode" "$REFUSE_LOG" 'ordertown\.fulfilment\.mode'
  refuse_run --ordertown.fulfilment.read-timeout-ms=5
  echo "read timeout 5 ms: exit status $REFUSE_RC"
  printf '%s\n' "$REFUSE_LOG" | grep -iE 'read-timeout-ms' | head -n 2 || true
  assert_ge "read timeout of 5 ms: the JVM exits with a failure status" 1 "$REFUSE_RC"
  assert_contains "read timeout of 5 ms: the output names ordertown.fulfilment.read-timeout-ms" "$REFUSE_LOG" 'ordertown\.fulfilment\.read-timeout-ms'
  refuse_run --server.address=0.0.0.0
  echo "bind to every interface: exit status $REFUSE_RC"
  printf '%s\n' "$REFUSE_LOG" | grep -iE 'server\.address' | head -n 2 || true
  assert_ge "server.address 0.0.0.0: the JVM exits with a failure status" 1 "$REFUSE_RC"
  assert_contains "server.address 0.0.0.0: the output names server.address" "$REFUSE_LOG" 'server\.address'
  refuse_run --ordertown.fulfilment.mode=remote --ordertown.fulfilment.url=http://127.0.0.1:20703/evil
  echo "remote URL with a path: exit status $REFUSE_RC"
  printf '%s\n' "$REFUSE_LOG" | grep -iE 'ordertown\.fulfilment\.url' | head -n 2 || true
  assert_ge "remote URL with a path: the JVM exits with a failure status" 1 "$REFUSE_RC"
  assert_contains "remote URL with a path: the output names ordertown.fulfilment.url" "$REFUSE_LOG" 'ordertown\.fulfilment\.url'

  echo
  echo "-- step 4: lab disabled (the default), modular and baseline --"
  stop_app modular
  STARTED="$STARTED baseline"
  bash scripts/start.sh --app modular || { echo "start of modular failed (see .run/modular.log)"; exit 1; }
  api modular GET /lab/info
  L1_CODE="$HTTP_CODE"
  L1_ERR="$(json_val "$HTTP_BODY" error)"
  api modular POST /lab/reset
  L2_CODE="$HTTP_CODE"
  api modular POST "/lab/fail?listener=none"
  L3_CODE="$HTTP_CODE"
  api modular GET /lab/events
  L4_CODE="$HTTP_CODE"
  api modular GET /lab/consistency
  L5_CODE="$HTTP_CODE"
  api modular GET /lab/info '' -H 'Host: evil.example:20701'
  L6_CODE="$HTTP_CODE"
  api modular GET /actuator/health
  H_CODE="$HTTP_CODE"
  api modular GET /api/v1/products
  P_CODE="$HTTP_CODE"
  echo "modular, lab off: info $L1_CODE ${L1_ERR:-?}, reset $L2_CODE, fail $L3_CODE, events $L4_CODE, consistency $L5_CODE, evil host $L6_CODE, health $H_CODE, products $P_CODE"
  assert_eq "modular: GET /lab/info answers 404 when the lab is off" "404" "$L1_CODE"
  assert_eq "modular: GET /lab/info error code" "not_found" "$L1_ERR"
  assert_eq "modular: POST /lab/reset answers 404 when the lab is off" "404" "$L2_CODE"
  assert_eq "modular: POST /lab/fail answers 404 when the lab is off" "404" "$L3_CODE"
  assert_eq "modular: GET /lab/events answers 404 when the lab is off" "404" "$L4_CODE"
  assert_eq "modular: GET /lab/consistency answers 404 when the lab is off" "404" "$L5_CODE"
  assert_eq "modular: a hostile Host on /lab/info still answers 404 (flag before guard)" "404" "$L6_CODE"
  assert_eq "modular: the health endpoint still answers 200" "200" "$H_CODE"
  assert_eq "modular: the products API still answers 200" "200" "$P_CODE"
  stop_app modular
  bash scripts/start.sh --app baseline || { echo "start of baseline failed (see .run/baseline.log)"; exit 1; }
  api baseline GET /lab/info
  B1_CODE="$HTTP_CODE"
  api baseline POST /lab/reset
  B2_CODE="$HTTP_CODE"
  api baseline GET /lab/info '' -H 'Host: evil.example:20702'
  B3_CODE="$HTTP_CODE"
  api baseline GET /actuator/health
  B4_CODE="$HTTP_CODE"
  echo "baseline, lab off: info $B1_CODE, reset $B2_CODE, evil host $B3_CODE, health $B4_CODE"
  assert_eq "baseline: GET /lab/info answers 404 when the lab is off" "404" "$B1_CODE"
  assert_eq "baseline: POST /lab/reset answers 404 when the lab is off" "404" "$B2_CODE"
  assert_eq "baseline: a hostile Host on /lab/info still answers 404 (flag before guard)" "404" "$B3_CODE"
  assert_eq "baseline: the health endpoint still answers 200" "200" "$B4_CODE"
  stop_app baseline

  echo
  echo "-- step 5: lab enabled, the guard answers --"
  A=modular
  begin_app() {
    STARTED="$STARTED $1"
    start_app "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  begin_app modular
  api modular GET /lab/info '' -H 'Host: evil.example:20701'
  expect "G1 Host evil.example" 403 forbidden_host
  api modular GET /lab/info '' -H 'Host: 127.0.0.1:1'
  expect "G2 Host with the wrong port" 403 forbidden_host
  API_OMIT_LAB_HEADER=true api modular POST /lab/reset
  expect "G3 POST without X-OrderTown-Lab" 400 lab_header_required
  api modular POST /lab/reset '' -H 'X-OrderTown-Lab: 0'
  expect "G4 POST with X-OrderTown-Lab: 0" 400 lab_header_required
  api modular POST /lab/reset '' -H 'Host: evil.example:20701'
  expect "G5 POST with the header but Host evil.example" 403 forbidden_host
  api modular GET /lab/info '' -H 'Host: localhost:20701'
  G_CODE="$HTTP_CODE"
  G_APP="$(json_val "$HTTP_BODY" application)"
  api modular POST /lab/reset '' -H 'Host: localhost:20701'
  R_CODE="$HTTP_CODE"
  R_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "accepted: /lab/info via localhost $G_CODE ${G_APP:-?}, /lab/reset via localhost $R_CODE ${R_STATUS:-?}"
  assert_eq "modular: /lab/info through Host localhost:20701 answers 200" "200" "$G_CODE"
  assert_eq "modular: /lab/info names the application" "modular" "$G_APP"
  assert_eq "modular: POST /lab/reset with header and Host localhost:20701 answers 200" "200" "$R_CODE"
  assert_eq "modular: POST /lab/reset answers status reset" "reset" "$R_STATUS"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
