#!/usr/bin/env bash
# Scenario ID      : S01-06
# Title            : JFR allocation analysis - who allocates the memory
# Business impact  : "The heap is churning" is not actionable. A Java Flight Recording names the allocation sites and
#                    classes, so the fix targets the real source instead of a guessed one.
# Prerequisites    : Java 21 with the jfr tool, nothing on port 20101. Uses the lab-only endpoint /lab/allocate.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-06   or   bash scenarios/S01-06.sh)
# Configuration key to change : scripts/start.sh --jfr .run/logs/s0106.jfr (profile settings, dumped on exit).
# Predicted symptoms (PREDICTED, not measured): the recording contains jdk.ObjectAllocationSample events whose stacks
#                    contain LabController.allocate and whose allocated class is byte[].
# Diagnostic hypotheses: allocation in request handling vs in framework code vs in start-up work. Evidence: top frames and
#                    inclusive application frames of the allocation samples, GC activity over time.
# Fix              : remove or reduce the hot allocation site (reuse, stream, smaller objects), then re-record.
# Rollback         : stop the app; nothing persistent changed.
# Cleanup          : the scenario stops the app (trap). The .jfr file may contain the process environment (including the
#                    admin token): delete it with bash scripts/reset.sh --yes when finished.
# Production adaptation: continuous low-overhead JFR (default or profile settings), ship recordings to a secured store,
#                    review them for sensitive data before sharing, open them in JDK Mission Control.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-06)"
JFR=".run/logs/s0106.jfr"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-06 JFR allocation analysis =="
  mkdir -p .run/logs
  rm -f "$JFR"
  bash scripts/start.sh --heap 512m --lab --jfr "$JFR" || { echo "start.sh failed"; exit 1; }
  LOAD="$(bash scripts/load.sh --url "$BASE_URL/lab/allocate?kb=128&count=100" --users 4 --duration 8 --warmup 1)"
  echo "$LOAD"
  bash scripts/stop.sh

  echo
  echo "-- jfr summary (event counts) --"
  SUMMARY="$(bash scripts/jfr-hotspots.sh "$JFR" summary || true)"
  printf '%s\n' "$SUMMARY" | sed -n '1,25p' || true
  echo
  echo "-- allocation hotspots --"
  ALLOC="$(bash scripts/jfr-hotspots.sh "$JFR" alloc)"
  echo "$ALLOC"

  echo
  echo "== Assertions =="
  if [ -f "$JFR" ]; then pass "the recording exists ($JFR)"; else fail "the recording was not written ($JFR)"; fi
  assert_eq "load run: no failed requests" "0" "$(kv "$LOAD" errors)"
  assert_ge "recording has allocation samples" 1 "$(kv "$ALLOC" allocation_samples)"
  assert_contains "allocation stacks contain LabController.allocate (PREDICTED)" "$ALLOC" 'LabController\.allocate'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
