#!/usr/bin/env bash
# Scenario ID      : S06-11
# Title            : Misconfiguration is refused at startup, lab endpoints are off by default, and the server listens on loopback only
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A bank service that starts with a typo in its persistence setting, or with a database configured but no password, fails
#                    later and in a confusing place (the first customer request). Failing fast at startup with a clear message is cheaper.
#                    The lab endpoints (reset, failure injection) can destroy a ledger, so they must answer 404 unless explicitly enabled
#                    (pocketbank.lab.enabled=true), and the application must listen on 127.0.0.1 only (no authentication exists in this lab,
#                    brief section 9 item 5). This scenario checks all four from the outside.
# Prerequisites    : Java 21, curl, the four jars (built first by ensure_built when missing or stale, which needs Maven then), and one of the
#                    tools lsof or netstat (to read the listening address). No database is needed: the refusals happen before any connection, the lab-off check uses the memory adapter.
#                    The scenario starts the refusal cases directly with java -jar (port 0, loopback, the ambient SPRING_*, POCKETBANK_* and
#                    PB_*, SERVER_*, MANAGEMENT_* and JAVA_TOOL_OPTIONS variables removed, no password) and bounds each by 120 s; it starts the lab-off cases with scripts/start.sh WITHOUT
#                    --lab, one variant at a time. Ports 20602..20604 free. Missing jars or tools: exit status 2.
#                    Not covered (needs a database): the lab-off check of the layered variant, because layered starts only with jdbc.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-11   or   bash scenarios/S06-11.sh)
# Commands         : java -jar variants/V/target/pocketbank-V.jar --pocketbank.persistence=bogus (x4) ; the same with --pocketbank.persistence=jdbc
#                    and no PB_DB_PASSWORD (x4) ; for clean, hexagonal, onion: bash scripts/start.sh --variant V --persistence memory (no --lab) ;
#                    GET /lab/info ; POST /lab/reset ; POST /lab/failure?at=NONE ; GET /actuator/health ; GET /api/v1/accounts ; lsof or netstat
# Configuration key to change : pocketbank.persistence, pocketbank.lab.enabled, server.address (StartupChecks, ADR-014).
# Assertions       : 40 fixed assertions. Unknown persistence value on each of 4 variants x 2 = 8: the JVM exits with a status of at least 1
#                    (1), its output mentions persistence (1). jdbc without password on each of 4 variants x 2 = 8: exit status at least 1 (1),
#                    output mentions password (1). Lab off on each of clean, hexagonal, onion x 6 = 18: GET /lab/info 404 (1) with error
#                    not_found (1), POST /lab/reset 404 (1), POST /lab/failure?at=NONE 404 (1), GET /actuator/health 200 (1), GET
#                    /api/v1/accounts 200 (1). Loopback on each of clean, hexagonal, onion x 2 = 6: the listener address list contains
#                    127.0.0.1:PORT (1) and no wildcard address with that port (1).
# Predicted outcome (PREDICTED, not measured): all eight refusals exit with status 1 and a message naming the property or the password; with the
#                    lab off every /lab/** call answers 404 not_found while the API and the health endpoint work; the listener is 127.0.0.1 only.
# Diagnostic hypotheses: a refusal case that times out (exit status -1 in the log) means the application started although it must not
#                    (StartupChecks missing or too late); output without the word persistence or password means a bare stack trace instead
#                    of a clear message; /lab/info answering 200 with the lab off means the gate is missing in LabController; a wildcard
#                    listener means server.address is not set to 127.0.0.1.
# Fix              : validate the property in StartupChecks (fail fast with a one-line message), gate LabController on pocketbank.lab.enabled,
#                    set server.address=127.0.0.1 in application.properties.
# Rollback         : n/a (nothing is changed).
# Cleanup          : the trap kills any refusal JVM still alive, stops the variant in flight and removes the temporary log folder.
# Expected runtime (ESTIMATE): 2 to 5 minutes (eight short JVM attempts and three JVM starts).
# Production adaptation: add the same startup checks to the deployment pipeline (a smoke start with a broken configuration must fail) and put
#                    authentication in front of any administrative endpoint instead of relying on loopback.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

for t in curl java; do
  command -v "$t" >/dev/null 2>&1 || { echo "S06-11 precondition failed: '$t' was not found on PATH." >&2; exit 2; }
done
if ! command -v lsof >/dev/null 2>&1 && ! command -v netstat >/dev/null 2>&1; then
  echo "S06-11 precondition failed: neither lsof nor netstat was found (needed to read the listening address)." >&2
  exit 2
fi
# Builds a jar only when it is missing or stale (Maven must never run inside a timed refusal wait); the build output goes to standard error.
# (ensure_built ends its shell with die when Maven is missing or a build fails: the subshell turns that into the documented status 2)
( ensure_built all ) || { echo "S06-11 precondition failed: the four jars are missing or stale and could not be built (needs JDK 21 and Maven; see above)." >&2; exit 2; }
for V in $VARIANTS; do
  if [ ! -f "variants/$V/target/pocketbank-$V.jar" ]; then
    echo "S06-11 precondition failed: variants/$V/target/pocketbank-$V.jar is missing. Build first: bash scripts/build.sh all" >&2
    exit 2
  fi
done
OUT="$(result_file S06-11)"
status=0
{
  STARTED=""
  TMPD=""
  REFUSE_PIDS=""
  scenario_cleanup() {
    kill_background_jobs $REFUSE_PIDS
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
    if [ -n "$TMPD" ] && [ -d "$TMPD" ]; then
      rm -f "$TMPD"/* 2>/dev/null || true
      rmdir "$TMPD" 2>/dev/null || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/pocketbank-s0611.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

  # refuse_run <V> <java args...>: starts the jar of the variant in the background with a scrubbed environment (no PB_DB_PASSWORD), waits at most
  # 120 s for it to exit and sets REFUSE_RC (the exit status, or -1 when it was still running and had to be killed) and REFUSE_LOG (its output).
  refuse_run() {
    local v="$1" logf pid i=0 rc=0
    shift
    logf="$TMPD/refuse-$v-$$.log"
    (
      for ev in $(compgen -A export || true); do
        case "$ev" in
          SPRING_*|SERVER_*|MANAGEMENT_*|POCKETBANK_*|PB_*|JDK_JAVA_OPTIONS|JAVA_TOOL_OPTIONS) unset "$ev" 2>/dev/null || true ;;
        esac
      done
      exec java -Xmx256m -jar "variants/$v/target/pocketbank-$v.jar" --server.port=0 --server.address=127.0.0.1 "$@"
    ) >"$logf" 2>&1 &
    pid=$!
    REFUSE_PIDS="$pid"
    while kill -0 "$pid" 2>/dev/null && [ "$i" -lt 240 ]; do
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
  # listen_lines <port>: the lines that show who listens on the port (lsof when available, else netstat).
  listen_lines() {
    if command -v lsof >/dev/null 2>&1; then
      lsof -nP -iTCP:"$1" -sTCP:LISTEN 2>/dev/null || true
    else
      netstat -an 2>/dev/null | grep -E "[.:]$1[[:space:]]" | grep -i LISTEN || true
    fi
  }

  echo "== S06-11 startup refusal, lab gating, loopback =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: an unknown pocketbank.persistence value must stop the startup --"
  for V in $VARIANTS; do
    refuse_run "$V" --pocketbank.persistence=bogus --pocketbank.lab.enabled=true
    echo "$V: exit status $REFUSE_RC"
    printf '%s\n' "$REFUSE_LOG" | grep -iE 'persistence' | head -n 2 || true
    assert_ge "$V: bogus persistence value, the JVM exits with a failure status" 1 "$REFUSE_RC"
    assert_contains "$V: bogus persistence value, the output mentions persistence" "$REFUSE_LOG" 'persistence'
  done

  echo
  echo "-- step 2: jdbc without a password must stop the startup --"
  for V in $VARIANTS; do
    refuse_run "$V" --pocketbank.persistence=jdbc --pocketbank.lab.enabled=true
    echo "$V: exit status $REFUSE_RC"
    printf '%s\n' "$REFUSE_LOG" | grep -iE 'password' | head -n 2 || true
    assert_ge "$V: jdbc without password, the JVM exits with a failure status" 1 "$REFUSE_RC"
    assert_contains "$V: jdbc without password, the output mentions the password" "$REFUSE_LOG" '[Pp]assword|PB_DB_PASSWORD'
  done

  echo
  echo "-- step 3: lab disabled (default) and loopback bind, clean, hexagonal, onion --"
  for V in clean hexagonal onion; do
    echo
    echo "-- $V without --lab --"
    stop_variant "$V" >/dev/null 2>&1 || true
    STARTED="$STARTED $V"
    bash scripts/start.sh --variant "$V" --persistence memory || { echo "start of $V failed (see .run/$V.log)"; exit 1; }
    api "$V" GET /lab/info
    L1_CODE="$HTTP_CODE"; L1_ERR="$(json_val "$HTTP_BODY" error)"
    api "$V" POST /lab/reset
    L2_CODE="$HTTP_CODE"
    api "$V" POST "/lab/failure?at=NONE"
    L3_CODE="$HTTP_CODE"
    api "$V" GET /actuator/health
    H_CODE="$HTTP_CODE"
    api "$V" GET /api/v1/accounts
    A_CODE="$HTTP_CODE"
    PORT="$(port_of "$V")"
    LL="$(listen_lines "$PORT")"
    echo "$V: /lab/info $L1_CODE ${L1_ERR:-?}, /lab/reset $L2_CODE, /lab/failure $L3_CODE, health $H_CODE, accounts $A_CODE"
    printf '%s\n' "$LL" | head -n 3

    assert_eq "$V: GET /lab/info answers 404 when the lab is off" "404" "$L1_CODE"
    assert_eq "$V: GET /lab/info error code" "not_found" "$L1_ERR"
    assert_eq "$V: POST /lab/reset answers 404 when the lab is off" "404" "$L2_CODE"
    assert_eq "$V: POST /lab/failure answers 404 when the lab is off" "404" "$L3_CODE"
    assert_eq "$V: the health endpoint still answers 200" "200" "$H_CODE"
    assert_eq "$V: the accounts API still answers 200" "200" "$A_CODE"
    assert_contains "$V: the listener is bound to 127.0.0.1:$PORT" "$LL" "127\.0\.0\.1[:.]$PORT([^0-9]|\$)"
    assert_not_contains "$V: no wildcard listener on port $PORT" "$LL" "(\*|0\.0\.0\.0|::)[:.]$PORT([^0-9]|\$)"
    stop_variant "$V" >/dev/null 2>&1 || true
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
