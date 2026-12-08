#!/usr/bin/env bash
# Scenario ID      : S01-05
# Title            : Thread dump - threads BLOCKED on one monitor
# Business impact  : One slow critical section guarded by synchronized turns a multi-threaded server into a single-lane
#                    road: latency rises while CPU stays low, which looks like "the server is idle but slow".
# Prerequisites    : Java 21 with jcmd, nothing on port 20101. Uses the lab-only endpoint /lab/contend (capped at 200 ms).
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-05   or   bash scenarios/S01-05.sh)
# Configuration key to change : scripts/start.sh --lab; hold time via /lab/contend?holdMs=150 (0..200).
# Predicted symptoms (PREDICTED, not measured): with 8 concurrent callers each holding the monitor 150 ms, one thread is
#                    RUNNABLE/TIMED_WAITING inside LabController.contend and most others are BLOCKED waiting for the
#                    same monitor; throughput is capped near 1 / 0.150 s = about 6-7 requests per second whatever the
#                    number of callers (Little's Law style bound, not a measurement).
# Diagnostic hypotheses: lock contention vs slow downstream vs CPU saturation. Evidence: thread dump (BLOCKED, "waiting to
#                    lock <0x...>" with the owner's stack), low CPU, flat throughput as concurrency grows.
# Fix              : shorten or remove the critical section, use finer-grained locks or lock-free structures.
# Rollback         : stop the app; nothing persistent changed.
# Cleanup          : the scenario stops the app and the background load (trap); delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: capture 3 dumps 5-10 s apart (jcmd PID Thread.print) and compare; use JFR jdk.JavaMonitorEnter
#                    for contention over time; virtual threads do not remove this contention (and can pin on monitors).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd jcmd
OUT="$(result_file S01-05)"
LOAD_PID=""
cleanup() {
  if [ -n "$LOAD_PID" ]; then kill "$LOAD_PID" 2>/dev/null || true; fi
  bash scripts/stop.sh >/dev/null 2>&1 || true
}
trap cleanup EXIT
status=0
{
  echo "== S01-05 thread dump under monitor contention (8 callers, hold 150 ms) =="
  bash scripts/start.sh --heap 512m --lab || { echo "start.sh failed"; exit 1; }
  mkdir -p .run/results
  bash scripts/load.sh --url "$BASE_URL/lab/contend?holdMs=150" --users 8 --duration 8 --warmup 0 > .run/results/s0105-load.txt 2>&1 &
  LOAD_PID=$!
  sleep 3
  DUMP_OUT="$(bash scripts/thread-dump.sh)"
  echo "$DUMP_OUT"
  DUMP_FILE="$(kv "$DUMP_OUT" thread_dump_file)"
  wait "$LOAD_PID" || true
  LOAD_PID=""
  echo "-- load generator output --"
  cat .run/results/s0105-load.txt
  bash scripts/stop.sh

  echo
  echo "-- excerpt: first BLOCKED thread --"
  if [ -f "$DUMP_FILE" ]; then
    awk '/java.lang.Thread.State: BLOCKED/ { show = 8 } show > 0 { print; show-- }' "$DUMP_FILE" | sed -n '1,10p' || true
  fi

  echo
  echo "== Assertions =="
  assert_ge "at least one BLOCKED thread in the dump" 1 "$(kv "$DUMP_OUT" blocked_threads)"
  assert_file_contains "the dump shows LabController.contend frames" "$DUMP_FILE" 'LabController'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
