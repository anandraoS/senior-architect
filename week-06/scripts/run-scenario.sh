#!/usr/bin/env bash
# run-scenario.sh - runs one Week 06 scenario, lists them, or runs all twelve in sequence.
#
# Usage (from week-06):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S06-07       run a single scenario (ids S06-01 .. S06-12): bash scenarios/S06-07.sh
#   bash scripts/run-scenario.sh all          run S06-01 .. S06-12 in order and print a PASS / FAIL / SKIPPED table
#
# A single run uses what is ALREADY running. A scenario whose precondition is missing (a variant that is not running, no database)
# prints one explanatory line and exits 2, with nothing asserted; start what it names first, for example
#   bash scripts/start.sh --variant clean --lab        bash scripts/db-up.sh
# Scenarios that need another configuration start and stop variants themselves and leave nothing running when they finish.
# 'all' gives every scenario a clean slate: it stops all variants before each scenario and after the last one (it does NOT start any
# variant and does not start the database: the scenarios start the variants they need; the database scenarios S06-05, S06-06 (jdbc
# half) and S06-07 need 'bash scripts/db-up.sh' first and exit 2 without it). It keeps going after a failure. The table reads the last
# line of each run,
#   scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M
# together with the exit status (0 pass or skipped, 1 an assertion failed, 2 a precondition is missing and counts as FAIL in 'all'
# because nothing was proven; a missing scenario script counts as FAIL too, so the total is always 12). A SKIPPED scenario is listed
# as SKIPPED, never as PASS, and does not make 'all' fail. 'all' prints  passed=N failed=M skipped=K total=12  and exits 1 when any
# scenario failed, else 0. A PASS means the scripted assertions held on that run on that machine; it is not a performance claim.
# Output of every run is kept in .run/results/last-<id>.txt and (by the scenario itself) in .run/results/<id>-<timestamp>.txt.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"
IDS="S06-01 S06-02 S06-03 S06-04 S06-05 S06-06 S06-07 S06-08 S06-09 S06-10 S06-11 S06-12"

# title_of <file>: the text after '# Title' in the scenario header (same header layout as the earlier weeks); empty for a missing file.
title_of() {
  if [ -f "$1" ]; then
    awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
  fi
}

list_scenarios() {
  local id found=0
  for id in $IDS; do
    [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || continue
    found=1
    printf '%s  %s\n' "$id" "$(title_of "$PROJECT_DIR/scenarios/$id.sh")"
  done
  if [ "$found" -eq 0 ]; then echo "no scenarios found under scenarios/ (S06-01.sh .. S06-12.sh)" >&2; fi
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
  printf '%s' "$id" | grep -Eq '^S06-(0[1-9]|1[0-2])$' || die "invalid scenario id: $id (expected S06-01 .. S06-12)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  LAST_CAPTURE="$RUN_DIR/results/last-$id.txt"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  ( cd "$PROJECT_DIR" && bash "scenarios/$id.sh" ) 2>&1 | tee "$LAST_CAPTURE" || status=$?
  if [ "$status" -eq 2 ]; then
    {
      echo "HINT: $id exited with status 2: a precondition is not met (nothing was asserted, this is not a FAIL of the scenario itself)."
      echo "      Read the message above. Start what it names (a variant: bash scripts/start.sh --variant <name> --lab; the database: bash scripts/db-up.sh)."
    } >&2
  fi
  return "$status"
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
    for id in $IDS; do
      COUNT=$((COUNT + 1))
      rc=0
      word=""
      counts=""
      ran="no"
      if [ -f "$PROJECT_DIR/scenarios/$id.sh" ]; then
        # clean slate: nothing of an earlier scenario may be left running
        bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
        run_one "$id" || rc=$?
        ran="yes"
        word="$(result_word "$LAST_CAPTURE")"
        counts="$(result_counts "$LAST_CAPTURE")"
      fi
      if [ "$ran" = "no" ]; then
        verdict="FAIL"; counts="(scenario script missing)"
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
      SUMMARY="$SUMMARY$id  $verdict  $counts  $(title_of "$PROJECT_DIR/scenarios/$id.sh")
"
    done
    bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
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
