#!/usr/bin/env bash
# Scenario ID      : S01-04
# Title            : CPU hotspot - linear search versus inverted-index search, found with JFR
# Business impact  : Search is the busiest endpoint. The linear engine re-tokenises every book on every query, burning CPU
#                    in string and list work; throughput collapses long before the network or database would matter.
# Prerequisites    : Java 21 with the jfr tool, nothing on port 20101. Needs lab mode for the ?engine= override.
# Working directory: week-01   (run: bash scripts/run-scenario.sh S01-04   or   bash scenarios/S01-04.sh)
# Configuration key to change : the engine is chosen per request with /books?engine=linear|indexed (lab mode only);
#                    production traffic always uses the indexed engine. JFR: scripts/start.sh --jfr .run/logs/FILE.jfr
# Predicted symptoms (PREDICTED, not measured): (1) both engines return identical totals and pages; (2) indexed
#                    throughput is greater than or equal to linear throughput; (3) the JFR CPU samples for the linear run
#                    contain LinearBookSearch.search frames (and Tokens.of below it).
# Diagnostic hypotheses: (1) CPU-bound in application code; (2) GC-bound; (3) lock contention. Evidence: ExecutionSample
#                    stacks (CPU), allocation samples and GC logs (GC), thread dump BLOCKED states (locks).
# Fix              : IndexedBookSearch (inverted index built once per snapshot, sorted posting lists intersected).
# Rollback         : n/a (the linear engine is a lab-only baseline and is not reachable without lab mode).
# Cleanup          : the scenario stops the app (trap); delete .run/ with: bash scripts/reset.sh --yes
# Production adaptation: profile in production-like conditions with low-overhead continuous profiling, fix the algorithm
#                    before scaling out, and keep a regression test proving old and new engines agree.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
OUT="$(result_file S01-04)"
JFR=".run/logs/s0104.jfr"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S01-04 linear vs indexed search under JFR (4 users, 10 s each after 2 s warm-up) =="
  mkdir -p .run/logs
  rm -f "$JFR"
  bash scripts/start.sh --heap 512m --lab --jfr "$JFR" || { echo "start.sh failed"; exit 1; }

  QUERY="q=garden+river&limit=20"
  LINEAR_LOAD="$(bash scripts/load.sh --url "$BASE_URL/books?$QUERY&engine=linear" --users 4 --duration 10 --warmup 2)"
  echo "-- linear engine --"
  echo "$LINEAR_LOAD"
  INDEXED_LOAD="$(bash scripts/load.sh --url "$BASE_URL/books?$QUERY&engine=indexed" --users 4 --duration 10 --warmup 2)"
  echo "-- indexed engine --"
  echo "$INDEXED_LOAD"
  LINEAR_BODY="$(api_get "$BASE_URL/books?$QUERY&engine=linear")"
  INDEXED_BODY="$(api_get "$BASE_URL/books?$QUERY&engine=indexed")"
  LINEAR_TOTAL="$(json_num "$LINEAR_BODY" total)"
  INDEXED_TOTAL="$(json_num "$INDEXED_BODY" total)"
  echo "totals: linear=$LINEAR_TOTAL indexed=$INDEXED_TOTAL"
  bash scripts/stop.sh

  echo
  echo "-- JFR CPU hotspots (recording covers both runs) --"
  HOT="$(bash scripts/jfr-hotspots.sh "$JFR" cpu)"
  echo "$HOT"

  echo
  echo "== Assertions =="
  assert_eq "both engines return identical total" "$LINEAR_TOTAL" "$INDEXED_TOTAL"
  assert_eq "linear run: no failed requests" "0" "$(kv "$LINEAR_LOAD" errors)"
  assert_eq "indexed run: no failed requests" "0" "$(kv "$INDEXED_LOAD" errors)"
  assert_float_ge "indexed throughput >= linear throughput (PREDICTED)" "$(kv "$INDEXED_LOAD" throughput_rps)" "$(kv "$LINEAR_LOAD" throughput_rps)"
  assert_ge "JFR recorded CPU samples" 1 "$(kv "$HOT" execution_samples)"
  assert_contains "JFR stacks contain LinearBookSearch.search (PREDICTED)" "$HOT" 'LinearBookSearch\.search'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
