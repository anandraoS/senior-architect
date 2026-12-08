#!/usr/bin/env bash
# run-scenario.sh - runs one Week 08 scenario, lists them, or runs all twelve in sequence.
#
# Usage (from week-08):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S08-07       run a single scenario (ids S08-01 .. S08-12): bash scenarios/S08-07.sh
#   bash scripts/run-scenario.sh all          run S08-01 .. S08-12 in order and print a table plus totals
#
# A single run uses what is ALREADY running. A scenario whose precondition is missing (an app that is not running, no database, no
# java) prints one explanatory line and exits 2, with nothing asserted; start what it names first, for example
#   bash scripts/start.sh --app eventsourced --lab        or        bash scripts/db-up.sh
# Scenarios that need another configuration start and stop apps themselves and leave nothing running when they finish.
# 'all' NEVER builds or starts anything on its own account: only what each scenario starts itself. It gives every scenario a clean
# slate by stopping all apps before each scenario and after the last one (stopping is not starting; the database container is never
# touched). It keeps going after a failure.
# The table reads the last line of each run,
#   scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M
# together with the exit status (0 pass or skipped, 1 an assertion failed, 2 a precondition is missing and counts as FAIL in 'all'
# because nothing was proven; a missing scenario script counts as FAIL too, so the total is always 12). A SKIPPED scenario is listed
# as SKIPPED, never as PASS, and does not make 'all' fail. 'all' prints one row per scenario of the form
#   S08-NN  scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M  <title>
# and then  passed=N failed=M skipped=K total=12 assertions=A assertion_failures=B  and exits 1 when any scenario failed, else 0.
# A PASS means the scripted assertions held on that run on that machine; it is not a performance claim.
# Output of every run is kept in .run/results/last-<id>.txt and (by the scenario itself) in .run/results/<id>-<timestamp>.txt.
# Exit status of a single run: the scenario's (0, 1, 2); 1 for an invalid id.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"
[ "$#" -le 1 ] || die "at most one argument is accepted (list, all or a scenario id S08-01 .. S08-12)"
IDS="S08-01 S08-02 S08-03 S08-04 S08-05 S08-06 S08-07 S08-08 S08-09 S08-10 S08-11 S08-12"

# title_of <file>: the text after '# Title:' (or '# Purpose:') in the scenario header; when neither exists, the first comment line
# after the shebang. Empty for a missing file.
title_of() {
  local t=""
  if [ -f "$1" ]; then
    t="$(awk '/^# *(Title|TITLE|Purpose|PURPOSE) *:/ { sub(/^# *[A-Za-z]+ *: */, ""); print; exit }' "$1")"
    if [ -z "$t" ]; then
      t="$(sed -n '2s/^# *//p' "$1")"
    fi
  fi
  printf '%s' "$t"
}

# list_scenarios: one line per existing scenario script: id, two spaces, title.
list_scenarios() {
  local id found=0
  for id in $IDS; do
    [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || continue
    found=1
    printf '%s  %s\n' "$id" "$(title_of "$PROJECT_DIR/scenarios/$id.sh")"
  done
  if [ "$found" -eq 0 ]; then echo "no scenarios found under scenarios/ (S08-01.sh .. S08-12.sh)" >&2; fi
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
  case "$line" in
    *" "*) line="${line#scenario_result=* }" ;;
    *) line="" ;;
  esac
  printf '%s' "$line"
}

LAST_CAPTURE=""

# run_one <id>: runs the scenario script and tees its output to .run/results/last-<id>.txt (LAST_CAPTURE). Returns the scenario's status.
run_one() {
  local id="$1" status=0
  printf '%s' "$id" | grep -Eq '^S08-(0[1-9]|1[0-2])$' || die "invalid scenario id: $id (expected S08-01 .. S08-12)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  LAST_CAPTURE="$RUN_DIR/results/last-$id.txt"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  ( cd "$PROJECT_DIR" && bash "scenarios/$id.sh" ) 2>&1 | tee "$LAST_CAPTURE" || status=$?
  if [ "$status" -eq 2 ]; then
    {
      echo "HINT: $id exited with status 2: a precondition is not met (nothing was asserted, this is not a FAIL of the scenario itself)."
      echo "      Read the message above. Start what it names (an app: bash scripts/start.sh --app <name> --lab; the database: bash scripts/db-up.sh)."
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
    SUM_ASSERT=0
    SUM_FAILED_ASSERT=0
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
        n="$(kv_or_zero "$counts" assertions)"
        m="$(kv_or_zero "$counts" failed)"
        if is_uint "$n" && is_uint "$m"; then
          SUM_ASSERT=$((SUM_ASSERT + n))
          SUM_FAILED_ASSERT=$((SUM_FAILED_ASSERT + m))
        fi
      fi
      if [ "$ran" = "no" ]; then
        verdict="FAIL"; counts="assertions=0 failed=0 (scenario script missing)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "SKIPPED" ]; then
        verdict="SKIPPED"
        SKIPPED=$((SKIPPED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "PASS" ]; then
        verdict="PASS"
        PASSED=$((PASSED + 1))
      elif [ "$rc" -eq 2 ]; then
        verdict="FAIL"; counts="assertions=0 failed=0 (exit 2: precondition missing)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ]; then
        verdict="FAIL"; counts="assertions=0 failed=0 (exit 0 but no scenario_result line)"
        FAILED=$((FAILED + 1))
      else
        verdict="FAIL"
        if [ -z "$counts" ]; then counts="assertions=0 failed=0 (exit $rc, no scenario_result line)"; fi
        FAILED=$((FAILED + 1))
      fi
      SUMMARY="$SUMMARY$id  scenario_result=$verdict $counts  $(title_of "$PROJECT_DIR/scenarios/$id.sh")
"
    done
    bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "passed=$PASSED failed=$FAILED skipped=$SKIPPED total=$COUNT assertions=$SUM_ASSERT assertion_failures=$SUM_FAILED_ASSERT"
    [ "$FAILED" -eq 0 ]
    ;;
  *)
    status=0
    run_one "$ARG" || status=$?
    exit "$status"
    ;;
esac
