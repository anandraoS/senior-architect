#!/usr/bin/env bash
# Scenario ID      : S02-09
# Title            : synchronized pinning of virtual threads on Java 21 versus ReentrantLock (small carrier pool)
# Business impact  : Virtual threads are cheap only while they can unmount from their carrier thread when they block. On Java 21 a
#                    blocking call inside a synchronized block PINS the virtual thread: it keeps its carrier, and with a small carrier
#                    pool a handful of such requests stalls everything else. The symptom is latency with idle CPU after "just turning on
#                    virtual threads". The same wait written with a ReentrantLock does not pin.
# Prerequisites    : Java 21 on PATH with jcmd and jfr, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202
#                    free. Runtime about 1 minute.
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-09   or   bash scenarios/S02-09.sh)
# Commands         : bash scripts/start.sh --lab --vthreads --carriers 2 --unbounded --jfr .run/s0209.jfr --trace-pinned
#                    bash scripts/load.sh --name s0209-nopin -- --base URL --path '/lab/nopin?ms=300' --users 20 --requests 20 --duration 30
#                        --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-nopin      (and the same with /lab/pin)
#                    bash scripts/thread-dump.sh --json (while /lab/pin is loaded) ; bash scripts/jfr.sh dump .run/s0209-dump.jfr ;
#                    bash scripts/jfr.sh pinned .run/s0209-dump.jfr
#                    --unbounded switches the admission lanes off so that rejections cannot confound the timing (it changes nothing
#                    if the pin endpoints bypass the lanes).
# Configuration key to change : spring.threads.virtual.enabled (--vthreads); -Djdk.virtualThreadScheduler.parallelism and maxPoolSize
#                    (--carriers N); the endpoints /lab/pin?ms= (synchronized) and /lab/nopin?ms= (ReentrantLock), ms capped at 5000.
# Predicted outcome (PREDICTED, ILLUSTRATIVE, not measured): with 2 carriers and 20 simultaneous requests that each wait 300 ms, /lab/nopin
#                    finishes in about 0.3-0.6 s (waiting virtual threads unmount) while /lab/pin needs about 20 x 0.3 s / 2 = 3 s
#                    (each waiting request keeps a carrier). JFR shows jdk.VirtualThreadPinned events whose stack contains the lab
#                    controller. Timing is only REPORTED; the assertions are about correctness and the evidence being produced.
# Diagnostic hypotheses: pinning (synchronized or native frame) versus a saturated downstream versus too few carriers. Evidence: the
#                    thread dump (carrier threads parked inside the pinned frames), JFR jdk.VirtualThreadPinned, -Djdk.tracePinnedThreads.
# Fix              : replace synchronized around blocking calls with java.util.concurrent locks; upgrade to a JDK without monitor pinning
#                    (JDK 24 and later, JEP 491); never shrink the carrier pool to "protect" something.
# Rollback         : restart without --vthreads / --carriers.
# Cleanup          : the scenario stops the app and the background load (trap); the database keeps running. JFR files may contain
#                    sensitive data: delete .run/ with bash scripts/reset.sh --yes
# Production adaptation: scan code for synchronized blocks around I/O, watch jdk.VirtualThreadPinned in continuous JFR, alert on carrier
#                    starvation (low CPU, rising latency), and keep the default scheduler sizes unless you can prove a need.
#
# Assertions are correctness and evidence-production checks; they are NOT performance claims. Timing and the JFR event count are reported only.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
need_cmd jcmd
need_cmd jfr
OUT="$(result_file S02-09)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where LOAD_PID and the background job are
  # visible): it kills the background load (with its children) and then stops the app. The exit status is unchanged.
  LOAD_PID=""
  scenario_cleanup() { kill_background_jobs "$LOAD_PID"; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-09 pinning: /lab/pin (synchronized) versus /lab/nopin (ReentrantLock), 2 carriers, 20 concurrent requests of 300 ms =="
  echo "Expectations are PREDICTIONS (ILLUSTRATIVE); the measured values below are what this run produced."
  rm -f .run/s0209.jfr .run/s0209-dump.jfr
  bash scripts/start.sh --lab --vthreads --carriers 2 --unbounded --jfr .run/s0209.jfr --trace-pinned || { echo "start.sh failed"; exit 1; }
  refresh_urls
  ensure_classes   # Maven must never run inside a timed or loaded window: the load tools start java from target/classes
  mkdir -p .run/results
  MODE="$(read_first_line .run/mode)"
  echo "instance mode: $MODE"
  STATS="$(admin_get "$BASE_URL/admin/stats")"
  echo "/admin/stats: $STATS"

  echo
  echo "-- warm-up (not measured) --"
  bash scripts/load.sh --name s0209-warm -- --base "$BASE_URL" --path '/lab/nopin?ms=50' --users 5 --requests 10 --duration 15 \
    --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-warm >/dev/null 2>&1 || echo "(warm-up failed; continuing)"

  echo
  echo "-- measured: /lab/nopin (ReentrantLock) --"
  NOPIN="$(bash scripts/load.sh --name s0209-nopin -- --base "$BASE_URL" --path '/lab/nopin?ms=300' --users 20 --requests 20 \
    --duration 30 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-nopin)" || NOPIN=""
  echo "$NOPIN"
  echo
  echo "-- measured: /lab/pin (synchronized) --"
  PIN="$(bash scripts/load.sh --name s0209-pin -- --base "$BASE_URL" --path '/lab/pin?ms=300' --users 20 --requests 20 \
    --duration 30 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-pin)" || PIN=""
  echo "$PIN"

  echo
  echo "-- evidence run: /lab/pin under load for 6 s, thread dump after 2 s --"
  EVFILE=".run/results/s0209-evidence-load.txt"
  bash scripts/load.sh --name s0209-evidence -- --base "$BASE_URL" --path '/lab/pin?ms=300' --users 20 --duration 6 \
    --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-evidence > "$EVFILE" 2>&1 &
  LOAD_PID=$!
  sleep 2
  DUMP_RC=0
  DUMP_OUT="$(bash scripts/thread-dump.sh --json)" || DUMP_RC=$?
  echo "$DUMP_OUT"
  DUMP_FILE="$(kv "$DUMP_OUT" thread_dump_file)"
  wait "$LOAD_PID" || true
  LOAD_PID=""

  echo
  echo "-- JFR evidence: dump the running recording, then count pinned events --"
  JFR_RC=0
  JFR_DUMP="$(bash scripts/jfr.sh dump .run/s0209-dump.jfr)" || JFR_RC=$?
  echo "$JFR_DUMP"
  PINNED_OUT=""
  if [ "$JFR_RC" -eq 0 ]; then
    PINNED_OUT="$(bash scripts/jfr.sh pinned .run/s0209-dump.jfr)" || PINNED_OUT=""
  fi
  echo "$PINNED_OUT"
  TRACED="$(grep -c 'onPinned' .run/logs/phonerush.log 2>/dev/null || true)"
  echo "trace_pinned_log_lines=${TRACED:-0} (jdk.tracePinnedThreads output in .run/logs/phonerush.log; cumulative over runs)"
  bash scripts/stop.sh

  pin_max="$(kv "$PIN" max_ms)"
  nopin_max="$(kv "$NOPIN" max_ms)"
  echo
  echo "== Comparison (PREDICTED direction, reported only) =="
  echo "nopin: measured_seconds=$(kv "$NOPIN" measured_seconds) p50_ms=$(kv "$NOPIN" p50_ms) max_ms=${nopin_max:-unknown}"
  echo "pin:   measured_seconds=$(kv "$PIN" measured_seconds) p50_ms=$(kv "$PIN" p50_ms) max_ms=${pin_max:-unknown}"
  slower="unknown"
  if is_num "${pin_max:-}" && is_num "${nopin_max:-}"; then
    slower="$(awk -v p="$pin_max" -v n="$nopin_max" 'BEGIN { if (p + 0 > n + 0) print "true"; else print "false" }')"
  fi
  echo "predicted_pin_slower_than_nopin=$slower"
  if [ "$slower" != "true" ]; then
    echo "NOTE: /lab/pin was not slower on this run (is the JVM really on Java 21 with --carriers 2? is the endpoint's monitor shared?). Record it as measured."
  fi
  pinned_events="$(kv "$PINNED_OUT" virtual_thread_pinned_events)"
  echo "jfr_pinned_events=${pinned_events:-unknown} (PREDICTED >= 1 on Java 21)"
  if is_uint "${pinned_events:-}" && [ "$pinned_events" -ge 1 ]; then
    echo "jfr_pinned_event_observed=true"
  else
    echo "jfr_pinned_event_observed=false"
    echo "NOTE: no jdk.VirtualThreadPinned event was found; check C-06 (event name, threshold 20 ms, JDK version) before drawing conclusions."
  fi
  if [ -n "${DUMP_FILE:-}" ] && [ -f "$DUMP_FILE" ] && grep -q 'LabController' "$DUMP_FILE"; then
    echo "thread_dump_mentions_lab_controller=true"
  else
    echo "thread_dump_mentions_lab_controller=false (Thread.print does not list virtual threads; open the JSON dump for those)"
  fi

  echo
  echo "== Assertions =="
  assert_eq "instance really runs 2 carrier threads (mode file)" "2" "$(kv "$MODE" carriers)"
  assert_eq "instance really runs virtual threads (mode file)" "true" "$(kv "$MODE" vthreads)"
  assert_eq "/admin/stats reports virtualThreads=true" "true" "$(json_val "$STATS" virtualThreads)"
  assert_ge "nopin: the load generator completed requests" 1 "$(kv "$NOPIN" measured_completed)"
  assert_ge "pin: the load generator completed requests" 1 "$(kv "$PIN" measured_completed)"
  assert_eq "nopin: all 20 requests answered 200" "20" "$(kv "$NOPIN" status_200)"
  assert_eq "pin: all 20 requests answered 200" "20" "$(kv "$PIN" status_200)"
  assert_eq "nopin: generator reports no unexpected status" "0" "$(kv "$NOPIN" unexpected)"
  assert_eq "pin: generator reports no unexpected status" "0" "$(kv "$PIN" unexpected)"
  assert_eq "thread-dump.sh exit status" "0" "$DUMP_RC"
  assert_file_contains "the thread dump file is a real jcmd Thread.print output" "${DUMP_FILE:-/nonexistent}" 'Full thread dump'
  assert_eq "jfr.sh dump exit status" "0" "$JFR_RC"
  assert_eq "jfr.sh dump reported the recording file" ".run/s0209-dump.jfr" "$(kv "$JFR_DUMP" jfr_file)"
  assert_ge "jfr.sh pinned produced a count (even 0 is a valid count)" 0 "$(kv "$PINNED_OUT" virtual_thread_pinned_events)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
