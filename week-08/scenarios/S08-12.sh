#!/usr/bin/env bash
# Scenario ID      : S08-12
# Title            : Startup safety and the lab guard: unsafe configuration is refused with a message that names the property and never a value, the lab is off by default and guarded when on
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : A ledger that starts with a typo in its storage mode, a snapshot interval of ten million, a bind to every network interface
#                    or a database URL that points to a stranger's machine fails later and in a confusing place, or worse starts and leaks.
#                    Failing fast at startup with a message that names the PROPERTY (never its value, which may be a secret or a hostile string)
#                    is cheaper. Three layers are checked from the outside: (1) scripts/start.sh refuses a bad option value before it builds,
#                    stops or starts anything; (2) the application itself (StartupChecks, a BeanFactoryPostProcessor that runs before any other
#                    bean) refuses bad properties when its jar is started directly (start.sh always passes a loopback address, so those cases run
#                    java -jar with a bounded wait of 60 s each, the ambient environment scrubbed, port 0): the exit status is non-zero, the output
#                    names the property, does not echo the value and contains no database password; (3) the lab endpoints answer 404 not_found
#                    unless explicitly enabled (the flag is checked BEFORE the guard), and when enabled the guard answers 403 forbidden_host for a
#                    wrong Host and 400 lab_header_required for a POST without the custom header; no CORS header is ever sent; no password appears
#                    in the process list or in the application log. The database password used by three cases is a dummy generated at run time
#                    (never a literal, never on a command line); no real database or password is needed or read for a check, only compared against.
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of either
#                    app is stopped first); no database needed. The scenario starts apps itself (through scripts/start.sh, also WITHOUT --lab) and
#                    starts refusal cases directly with java -jar, and stops everything in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-12   or   bash scenarios/S08-12.sh)
# Commands         : bash scripts/start.sh with a bad --storage, --projection, --snapshot-every (twice) and with crud and --storage jdbc or
#                    --projection manual (all refused) ; java -jar apps/eventsourced/target/coinledger-eventsourced.jar --server.port=0 with
#                    --coinledger.storage=<bad>, --coinledger.projection.mode=<bad>, --coinledger.snapshot.every=<not a number>,
#                    --coinledger.projection.poll-ms=<out of range>, --coinledger.projection.batch=<not a number>, --server.address=<non-loopback>,
#                    --coinledger.storage=jdbc (no password), and with a dummy password: a non-loopback URL, a URL of another database kind and
#                    a URL with user info ; bash scripts/start.sh --app eventsourced and --app crud (no --lab): GET /actuator/health, GET
#                    /lab/info, POST /lab/reset (with and without the header), GET /lab/info with a hostile Host ; start_app eventsourced: refused
#                    guard requests, one accepted request, an OPTIONS preflight, ps and the application log
# Assertions       : 72 fixed assertions = 13 (start.sh refusals) + 40 (10 JVM refusals x 4) + 8 (lab off) + 11 (lab on).
#                    start.sh (13): eventsourced with --storage nosuch-storage exits with a failure status (1) and its message names --storage (1);
#                    --projection nosuch-mode exits non-zero (1) and names --projection (1); --snapshot-every abc-x exits non-zero (1) and names
#                    --snapshot-every (1); --snapshot-every 1001 exits non-zero (1) and names --snapshot-every (1); crud with --storage jdbc exits
#                    non-zero (1) and names --storage (1); crud with --projection manual exits non-zero (1); nothing was started: neither
#                    eventsourced (1) nor crud (1) answers health.
#                    JVM refusals (10 cases x 4 = 40): per case the JVM exits on its own with a failure status within the bound (1) (a start
#                    that succeeds or hangs is a failure); the output names the property or variable (1); the output does not echo the configured
#                    value (1); no generated or dummy database password appears in the output (1). The ten cases (property named, value that must
#                    not appear): 01 coinledger.storage=bogus-store; 02 coinledger.projection.mode=bogus-mode; 03 coinledger.snapshot.every=
#                    notanumber-snap; 04 coinledger.projection.poll-ms=31415926; 05 coinledger.projection.batch=notanumber-batch; 06
#                    server.address=203.0.113.9; 07 storage jdbc without CL_DB_PASSWORD (names CL_DB_PASSWORD; the default URL must not be echoed);
#                    08 jdbc with the URL jdbc:postgresql://203.0.113.9:5432/coinledger (coinledger.db.url; 203.0.113.9 must not appear); 09 jdbc
#                    with jdbc:mysql://127.0.0.1:3306/coinledger; 10 jdbc with jdbc:postgresql://uinfo-marker@127.0.0.1:20805/coinledger (user
#                    info; uinfo-marker must not appear).
#                    Lab off (8): eventsourced without --lab: /actuator/health answers 200 (1); GET /lab/info answers 404 (1) with error not_found
#                    (1); POST /lab/reset with the header answers 404 (1); POST /lab/reset without the header answers 404 (1); GET /lab/info with
#                    Host evil.example:20801 still answers 404 (1) (the flag is checked before the guard); crud without --lab: GET /lab/info 404
#                    (1) and POST /lab/reset 404 (1).
#                    Lab on (11): eventsourced with --lab: Host evil.example answers 403 (1) forbidden_host (1); POST /lab/reset without the header
#                    answers 400 (1) lab_header_required (1); POST /lab/reset with X-CoinLedger-Lab: 0 answers 400 (1) lab_header_required (1);
#                    /lab/info through Host localhost:20801 answers 200 (1); an OPTIONS preflight to /lab/reset carries no Access-Control-Allow-*
#                    header (1); the process list line of the JVM contains no PASSWORD (1); the application log contains no password assignment
#                    (1) and none of the generated database password if one exists (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): every refusal exits non-zero within seconds with a message that names the property and does not repeat
#                    the value; with the lab off every /lab/** call answers 404 while health works; with the lab on the guard answers 403 and 400
#                    to the unsafe requests; no password shows up anywhere.
# Diagnostic hypotheses: a hung case (bounded 60 s, then killed) means the application started although it must not (StartupChecks missing, too
#                    late, or the property is not checked); output without the property name means a bare stack trace instead of a clear
#                    message; a value in the output means the message concatenated it (or a binding error from the properties record came before
#                    StartupChecks); 200 for the hostile Host with the lab on means the guard reads the wrong header; 403 instead of 404 for the
#                    hostile Host with the lab off means the guard runs before the flag check.
# Fix              : validate every property in StartupChecks with a message that names it and never prints a value, run it as a
#                    BeanFactoryPostProcessor so that it precedes every other bean, gate the lab controllers on the flag BEFORE the guard, and run
#                    the guard (Host, then header) before any lab logic.
# Rollback         : n/a (nothing is changed; the lab apps are stopped by the trap).
# Cleanup          : the trap kills any refusal JVM still alive, stops every app this scenario started and removes the temporary folder. Full
#                    cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 2 to 5 minutes (ten refused JVM starts of a few seconds, three app starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-12 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-12 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-12)"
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
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/coinledger-s0812.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }
  # A dummy "password" for the cases that must get past the password check: random at run time, kept in a file (mode 600 through the
  # umask of lib.sh), never a literal, never on a command line. It is NOT a secret; it only lets the scenario prove that no password
  # value is ever echoed.
  printf 'dummy-%s' "$(od -An -N12 -tx1 /dev/urandom | tr -d ' \n')" > "$TMPD/dummy-pw"

  # start_refused <start.sh options...>: runs scripts/start.sh, sets R_RC (its exit status) and R_TXT (its output). Nothing may start.
  start_refused() {
    R_RC=0
    R_TXT="$(bash scripts/start.sh "$@" 2>&1)" || R_RC=$?
    printf '%s\n' "$R_TXT" | tail -n 2
  }

  # refuse_run <yes|no> <java args...>: starts the event-sourced jar in the background with the ambient environment removed (port 0), the
  # dummy password in CL_DB_PASSWORD when the first argument is yes, waits at most 60 s for it to exit and sets REFUSE_RC (its exit status,
  # or -1 when it was still running and had to be killed), REFUSE_LOG (its output) and REFUSE_LEAK (clean or leaked: whether the dummy
  # password, or the generated database password when .run/db-password exists, occurs in the output; compared through grep -f, so no
  # password is ever on a command line).
  refuse_run() {
    local withpw="$1" logf pid i=0 rc=0 jarf pwv=""
    shift
    jarf="apps/eventsourced/target/coinledger-eventsourced.jar"
    logf="$TMPD/refuse-$$-$RANDOM.log"
    if [ "$withpw" = "yes" ]; then pwv="$(cat "$TMPD/dummy-pw")"; fi
    export -n withpw logf jarf pwv TMPD RUN_DIR
    (
      for ev in $(compgen -A export || true); do
        case " PATH HOME LANG TMPDIR " in
          *" $ev "*) continue ;;
        esac
        unset "$ev" 2>/dev/null || true
      done
      if [ "$withpw" = "yes" ]; then export CL_DB_PASSWORD="$pwv"; fi
      exec java -Xmx256m -jar "$jarf" --server.port=0 "$@"
    ) >"$logf" 2>&1 &
    pid=$!
    REFUSE_PIDS="$pid"
    while kill -0 "$pid" 2>/dev/null && [ "$i" -lt 120 ]; do
      sleep 0.5
      i=$((i + 1))
    done
    if kill -0 "$pid" 2>/dev/null; then
      kill_background_jobs "$pid"
      wait "$pid" 2>/dev/null || true
      REFUSE_RC="-1"
    else
      wait "$pid" || rc=$?
      REFUSE_RC="$rc"
    fi
    REFUSE_PIDS=""
    REFUSE_LEAK="clean"
    if [ -s "$TMPD/dummy-pw" ] && grep -Fqf "$TMPD/dummy-pw" "$logf"; then REFUSE_LEAK="leaked"; fi
    if [ -s "$RUN_DIR/db-password" ] && grep -Fqf "$RUN_DIR/db-password" "$logf"; then REFUSE_LEAK="leaked"; fi
    REFUSE_LOG="$(cat "$logf" 2>/dev/null || true)"
    rm -f "$logf"
  }

  # refuse_case <label> <yes|no> <names regex> <value regex> <java args...>: four assertions on one refused start.
  refuse_case() {
    local label="$1" pw="$2" names="$3" value="$4" state
    shift 4
    refuse_run "$pw" "$@"
    if [ "$REFUSE_RC" = "-1" ]; then state="hung"; elif [ "$REFUSE_RC" = "0" ]; then state="started"; else state="refused"; fi
    echo "$label: exit status $REFUSE_RC ($state); first lines naming it:"
    printf '%s\n' "$REFUSE_LOG" | grep -E "$names" | head -n 2 || true
    assert_eq "$label: the JVM exits on its own with a failure status (not started, not hung)" "refused" "$state"
    assert_contains "$label: the output names the property" "$REFUSE_LOG" "$names"
    assert_not_contains "$label: the output does not echo the configured value" "$REFUSE_LOG" "$value"
    assert_eq "$label: no database password appears in the output" "clean" "$REFUSE_LEAK"
  }

  # expect2 <label> <status> <error>: two assertions on the last HTTP result.
  expect2() {
    assert_eq "$1, HTTP status" "$2" "$HTTP_CODE"
    assert_eq "$1, error code" "$3" "$(json_val "$HTTP_BODY" error)"
  }

  echo "== S08-12 startup safety, lab off by default, lab guard =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start.sh refuses bad option values before it starts anything --"
  stop_app eventsourced
  stop_app crud
  STARTED="$STARTED eventsourced crud"
  start_refused --app eventsourced --storage nosuch-storage --lab
  assert_ge "start.sh with a bad --storage exits with a failure status" 1 "$R_RC"
  assert_contains "start.sh names --storage in its message" "$R_TXT" '--storage'
  start_refused --app eventsourced --projection nosuch-mode --lab
  assert_ge "start.sh with a bad --projection exits with a failure status" 1 "$R_RC"
  assert_contains "start.sh names --projection in its message" "$R_TXT" '--projection'
  start_refused --app eventsourced --snapshot-every abc-x --lab
  assert_ge "start.sh with a non-numeric --snapshot-every exits with a failure status" 1 "$R_RC"
  assert_contains "start.sh names --snapshot-every in its message (not a number)" "$R_TXT" '--snapshot-every'
  start_refused --app eventsourced --snapshot-every 1001 --lab
  assert_ge "start.sh with --snapshot-every 1001 exits with a failure status" 1 "$R_RC"
  assert_contains "start.sh names --snapshot-every in its message (above 1000)" "$R_TXT" '--snapshot-every'
  start_refused --app crud --storage jdbc --lab
  assert_ge "start.sh refuses --storage jdbc for crud" 1 "$R_RC"
  assert_contains "start.sh names --storage in its message for crud" "$R_TXT" '--storage'
  start_refused --app crud --projection manual --lab
  assert_ge "start.sh refuses --projection for crud" 1 "$R_RC"
  if app_up eventsourced; then U1="up"; else U1="down"; fi
  if app_up crud; then U2="up"; else U2="down"; fi
  assert_eq "nothing was started: eventsourced does not answer health" "down" "$U1"
  assert_eq "nothing was started: crud does not answer health" "down" "$U2"

  echo
  echo "-- step 2: the jar refuses unsafe properties by itself (each case at most 60 s) --"
  refuse_case "01 storage" no 'coinledger\.storage' 'bogus-store' --coinledger.storage=bogus-store
  refuse_case "02 projection mode" no 'coinledger\.projection\.mode' 'bogus-mode' --coinledger.projection.mode=bogus-mode
  refuse_case "03 snapshot interval (not a number)" no 'coinledger\.snapshot\.every' 'notanumber-snap' --coinledger.snapshot.every=notanumber-snap
  refuse_case "04 poll interval (out of range)" no 'coinledger\.projection\.poll-ms' '31415926' --coinledger.projection.poll-ms=31415926
  refuse_case "05 batch size (not a number)" no 'coinledger\.projection\.batch' 'notanumber-batch' --coinledger.projection.batch=notanumber-batch
  refuse_case "06 server.address (not loopback)" no 'server\.address' '203\.0\.113\.9' --server.address=203.0.113.9
  refuse_case "07 jdbc without CL_DB_PASSWORD" no 'CL_DB_PASSWORD' 'jdbc:postgresql://127\.0\.0\.1:20805' --coinledger.storage=jdbc
  refuse_case "08 jdbc URL not on loopback" yes 'coinledger\.db\.url' '203\.0\.113\.9' --coinledger.storage=jdbc --coinledger.db.url=jdbc:postgresql://203.0.113.9:5432/coinledger
  refuse_case "09 jdbc URL of another database kind" yes 'coinledger\.db\.url' 'jdbc:mysql' --coinledger.storage=jdbc --coinledger.db.url=jdbc:mysql://127.0.0.1:3306/coinledger
  refuse_case "10 jdbc URL with user info" yes 'coinledger\.db\.url' 'uinfo-marker' --coinledger.storage=jdbc --coinledger.db.url=jdbc:postgresql://uinfo-marker@127.0.0.1:20805/coinledger

  echo
  echo "-- step 3: lab disabled (the default), eventsourced and crud --"
  A=eventsourced
  URL="$(url_of "$A")"
  PORT="$(port_of "$A")"
  bash scripts/start.sh --app "$A" || { echo "start of $A failed (see .run/$A.log)"; exit 1; }
  api "$A" GET /actuator/health
  L0="$HTTP_CODE"
  api "$A" GET /lab/info
  L1_CODE="$HTTP_CODE"
  L1_ERR="$(json_val "$HTTP_BODY" error)"
  api "$A" POST /lab/reset
  L2_CODE="$HTTP_CODE"
  http_call POST "$URL/lab/reset"
  L3_CODE="$HTTP_CODE"
  http_call GET "$URL/lab/info" -H "Host: evil.example:$PORT"
  L4_CODE="$HTTP_CODE"
  echo "eventsourced, lab off: health $L0, info $L1_CODE ${L1_ERR:-?}, reset $L2_CODE, reset without header $L3_CODE, evil host $L4_CODE"
  assert_eq "$A: the health endpoint still answers 200" "200" "$L0"
  assert_eq "$A: GET /lab/info answers 404 when the lab is off" "404" "$L1_CODE"
  assert_eq "$A: GET /lab/info error code" "not_found" "$L1_ERR"
  assert_eq "$A: POST /lab/reset with the header answers 404 when the lab is off" "404" "$L2_CODE"
  assert_eq "$A: POST /lab/reset without the header answers 404 (the flag comes before the guard)" "404" "$L3_CODE"
  assert_eq "$A: a hostile Host on /lab/info still answers 404 (the flag comes before the guard)" "404" "$L4_CODE"
  stop_app "$A"
  A=crud
  bash scripts/start.sh --app "$A" || { echo "start of $A failed (see .run/$A.log)"; exit 1; }
  api "$A" GET /lab/info
  B1_CODE="$HTTP_CODE"
  api "$A" POST /lab/reset
  B2_CODE="$HTTP_CODE"
  echo "crud, lab off: info $B1_CODE, reset $B2_CODE"
  assert_eq "$A: GET /lab/info answers 404 when the lab is off" "404" "$B1_CODE"
  assert_eq "$A: POST /lab/reset answers 404 when the lab is off" "404" "$B2_CODE"
  stop_app "$A"

  echo
  echo "-- step 4: lab enabled, the guard answers, nothing leaks --"
  A=eventsourced
  STARTED="$STARTED eventsourced"
  start_app "$A" || { echo "start of $A failed (see .run/$A.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  http_call GET "$URL/lab/info" -H "Host: evil.example:$PORT"
  expect2 "G1 Host evil.example" 403 forbidden_host
  http_call POST "$URL/lab/reset"
  expect2 "G2 POST without X-CoinLedger-Lab" 400 lab_header_required
  http_call POST "$URL/lab/reset" -H 'X-CoinLedger-Lab: 0'
  expect2 "G3 POST with X-CoinLedger-Lab: 0" 400 lab_header_required
  http_call GET "$URL/lab/info" -H "Host: localhost:$PORT"
  echo "accepted: /lab/info via localhost $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: /lab/info through Host localhost:$PORT answers 200" "200" "$HTTP_CODE"
  http_call OPTIONS "$URL/lab/reset" -H 'Origin: http://evil.example' -H 'Access-Control-Request-Method: POST'
  echo "preflight: HTTP $HTTP_CODE"
  assert_not_contains "$A: an OPTIONS preflight gets no Access-Control-Allow-* header (no CORS anywhere)" "$HTTP_HEADERS" '[Aa]ccess-[Cc]ontrol-[Aa]llow'
  PS_OURS="$(ps -A -o command= 2>/dev/null | grep 'coinledger-eventsourced.jar' | grep -v grep || true)"
  APP_LOG="$(cat "$RUN_DIR/eventsourced.log" 2>/dev/null || true)"
  LOG_LEAK="clean"
  if [ -s "$RUN_DIR/db-password" ] && grep -Fqf "$RUN_DIR/db-password" "$RUN_DIR/eventsourced.log" 2>/dev/null; then LOG_LEAK="leaked"; fi
  assert_not_contains "$A: the process list line of the JVM contains no PASSWORD" "$PS_OURS" 'PASSWORD'
  assert_not_contains "$A: the application log contains no password assignment" "$APP_LOG" '[Pp][Aa][Ss][Ss][Ww][Oo][Rr][Dd]=[^ ]'
  assert_eq "$A: the application log contains no generated database password" "clean" "$LOG_LEAK"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
