#!/usr/bin/env bash
# Scenario ID      : S01-02
# Title            : Allocation pressure - garbage-collection activity under a light and a heavy allocation rate
# Business impact  : A hot path that allocates many large temporary objects (for example building big response
#                    buffers) makes the collector run constantly: CPU goes to GC instead of requests and latency
#                    gets spiky even though nothing is "wrong" in the business logic.
# Prerequisites    : Java 21, nothing on port 20101. Uses the lab-only endpoint /lab/allocate (lab mode, 127.0.0.1).
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-02   or   bash scenarios/S01-02.sh)
# Configuration key to change : scripts/start.sh --heap 256m --gc-log FILE; endpoint caps are in LabController
#                    (kb 1..1024, count 1..10000, kb x count <= 65536).
# Predicted symptoms (PREDICTED, not measured): the heavy phase (256 KiB x 200 blocks per request, 4 users) triggers
#                    many more young collections than the light phase (64 KiB x 10 blocks, 1 user). The two phases use
#                    DIFFERENT request rates and sizes on purpose; the comparison shows direction, not a ratio.
# Diagnostic hypotheses: (1) allocation rate is high; (2) live set is large (it is not: /lab/allocate keeps nothing).
#                    Evidence: GC log pause count, heap after GC stays low while pause count rises.
# Fix              : allocate less (reuse buffers, stream instead of materialising), size young generation, or accept.
# Rollback         : stop the app; nothing persistent changed.
# Cleanup          : the scenario stops the app (trap); delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: watch allocation rate (jdk.ObjectAllocationSample, jvm.gc.* metrics), GC pause p99 and
#                    CPU split between application and GC threads; fix the allocation site before tuning the collector.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-02)"
GCLOG=".run/logs/gc-s0102.log"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-02 allocation pressure (heap 256m, G1, GC log $GCLOG) =="
  mkdir -p .run/logs
  rm -f "$GCLOG"
  bash scripts/start.sh --heap 256m --lab --gc-log "$GCLOG" || { echo "start.sh failed"; exit 1; }

  count_pauses() {
    if [ -f "$GCLOG" ]; then grep -Ec 'Pause Young.*[0-9]ms *$' "$GCLOG" || true; else echo 0; fi
  }

  BEFORE_LIGHT="$(count_pauses)"
  LIGHT="$(bash scripts/load.sh --url "$BASE_URL/lab/allocate?kb=64&count=10" --users 1 --requests 200 --duration 120)"
  echo "-- light phase: 1 user, 200 requests, 640 KiB per request --"
  echo "$LIGHT"
  AFTER_LIGHT="$(count_pauses)"
  HEAVY="$(bash scripts/load.sh --url "$BASE_URL/lab/allocate?kb=256&count=200" --users 4 --requests 400 --duration 180 --timeout-ms 20000)"
  echo "-- heavy phase: 4 users, 400 requests, 50 MiB per request --"
  echo "$HEAVY"
  AFTER_HEAVY="$(count_pauses)"
  LIVE_MIB="$(heap_used_mib)"
  echo
  echo "completed young collections during the light phase : $((AFTER_LIGHT - BEFORE_LIGHT))"
  echo "completed young collections during the heavy phase : $((AFTER_HEAVY - AFTER_LIGHT))"
  echo "live heap after a forced GC                        : ${LIVE_MIB:-unknown} MiB (heap limit 256 MiB)"
  bash scripts/stop.sh

  echo
  echo "== Assertions =="
  assert_eq "light phase: no failed requests" "0" "$(kv "$LIGHT" errors)"
  assert_eq "heavy phase: no failed requests" "0" "$(kv "$HEAVY" errors)"
  assert_ge "heavy phase has at least as many young collections as the light phase (PREDICTED)" \
    "$((AFTER_LIGHT - BEFORE_LIGHT))" "$((AFTER_HEAVY - AFTER_LIGHT))"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
