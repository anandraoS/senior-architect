#!/usr/bin/env bash
# run-scenario.sh - runs one Week 04 scenario, lists them, or runs them all in sequence.
#
# Usage (from week-04):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S04-07       run a single scenario (ids S04-01 .. S04-12): bash scenarios/S04-07.sh
#   bash scripts/run-scenario.sh all          run every scenarios/S04-*.sh in order and print a PASS / FAIL / SKIPPED table
#
# A single run uses the runtime that is ALREADY running: the scenarios that need lab mode or the default runtime exit 2 ("precondition
# not met", nothing asserted) when it is not reachable or in the wrong mode; start the default first with: bash scripts/start.sh --lab
# Scenarios that need another mode (S04-05, S04-08, S04-10, S04-11, S04-12 and others as their header says) restart the runtime
# themselves and restore the default (bash scripts/start.sh --lab) in their EXIT trap.
# 'all' prepares every scenario the same way: it stops what runs, starts the default (start.sh --lab), runs the scenario, keeps going
# after a failure, and stops everything at the end. The table reads the last line of each run,
#   scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M
# together with the exit status (0 pass or skipped, 1 an assertion failed, 2 a precondition is missing and counts as FAIL in 'all').
# A SKIPPED scenario is listed as SKIPPED, never as PASS, and does not make 'all' fail. Exit status of 'all': 1 when any scenario failed,
# else 0. A PASS means the scripted assertions held on that run on that machine; it is not a performance claim. Output of every run is
# kept in .run/results/last-<id>.txt and (by the scenario itself) in .run/results/<id>-<timestamp>.txt.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"

# title_of <file>: the text after '# Title' in the scenario header (same header layout as the Week 03 scenarios).
title_of() {
  awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
}

list_scenarios() {
  local f id found=0
  for f in "$PROJECT_DIR"/scenarios/S04-[0-9][0-9].sh; do
    [ -f "$f" ] || continue
    found=1
    id="$(basename "$f" .sh)"
    printf '%s  %s\n' "$id" "$(title_of "$f")"
  done
  if [ "$found" -eq 0 ]; then echo "no scenarios found under scenarios/ (S04-01.sh .. S04-12.sh)" >&2; fi
  return 0
}

# result_word <capture file>: PASS, FAIL or SKIPPED from the last scenario_result= line, empty when there is none.
result_word() {
  local line
  line="$(grep '^scenario_result=' "$1" 2>/dev/null | tail -n 1 || true)"
  line="${line#scenario_result=}"
  printf '%s' "${line%% *}"
}

# result_counts <capture file>: 'assertions=N failed=M' from the last scenario_result= line.
result_counts() {
  local line
  line="$(grep '^scenario_result=' "$1" 2>/dev/null | tail -n 1 || true)"
  line="${line#scenario_result=* }"
  printf '%s' "$line"
}

LAST_CAPTURE=""

# run_one <id>: runs the scenario script and tees its output to .run/results/last-<id>.txt (LAST_CAPTURE). Returns the scenario's status.
run_one() {
  local id="$1" status=0
  printf '%s' "$id" | grep -Eq '^S04-(0[1-9]|1[0-2])$' || die "invalid scenario id: $id (expected S04-01 .. S04-12)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  LAST_CAPTURE="$RUN_DIR/results/last-$id.txt"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  ( cd "$PROJECT_DIR" && bash "scenarios/$id.sh" ) 2>&1 | tee "$LAST_CAPTURE" || status=$?
  if [ "$status" -eq 2 ]; then
    {
      echo "HINT: $id exited with status 2: a precondition is not met (nothing was asserted, this is not a FAIL of the scenario itself)."
      echo "      Read the message above. Most scenarios need the default runtime already running:  bash scripts/start.sh --lab"
      echo "      or let 'bash scripts/run-scenario.sh all' prepare every scenario."
    } >&2
  fi
  return "$status"
}

# prepare_default <id>: stops everything and starts the default runtime (start.sh --lab). Returns 1 on failure.
prepare_default() {
  bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  echo "---- $1: starting the default runtime (bash scripts/start.sh --lab) ----"
  if bash "$PROJECT_DIR/scripts/start.sh" --lab && wait_ready 60; then
    refresh_urls
    return 0
  fi
  echo "---- $1: the runtime did not start or did not become healthy; the scenario is not run ----" >&2
  return 1
}

case "$ARG" in
  -h|--help) usage_of "$0" ;;
  list) list_scenarios ;;
  all)
    SUMMARY=""
    FAILED=0
    SKIPPED=0
    PASSED=0
    COUNT=0
    for f in "$PROJECT_DIR"/scenarios/S04-[0-9][0-9].sh; do
      [ -f "$f" ] || continue
      id="$(basename "$f" .sh)"
      COUNT=$((COUNT + 1))
      rc=0
      prep="ok"
      prepare_default "$id" || prep="failed"
      word=""
      counts=""
      if [ "$prep" = "ok" ]; then
        run_one "$id" || rc=$?
        word="$(result_word "$LAST_CAPTURE")"
        counts="$(result_counts "$LAST_CAPTURE")"
      fi
      if [ "$prep" != "ok" ]; then
        verdict="FAIL"; counts="(runtime did not start)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "SKIPPED" ]; then
        verdict="SKIPPED"
        SKIPPED=$((SKIPPED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "PASS" ]; then
        verdict="PASS"
        PASSED=$((PASSED + 1))
      elif [ "$rc" -eq 2 ]; then
        verdict="FAIL"; counts="(exit 2: precondition missing)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ]; then
        verdict="FAIL"; counts="(exit 0 but no scenario_result line)"
        FAILED=$((FAILED + 1))
      else
        verdict="FAIL"
        FAILED=$((FAILED + 1))
      fi
      SUMMARY="$SUMMARY$id  $verdict  $counts  $(title_of "$f")
"
    done
    bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
    [ "$COUNT" -gt 0 ] || die "no scenarios found under scenarios/"
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "passed=$PASSED failed=$FAILED skipped=$SKIPPED total=$COUNT"
    [ "$FAILED" -eq 0 ]
    ;;
  *)
    status=0
    run_one "$ARG" || status=$?
    exit "$status"
    ;;
esac
