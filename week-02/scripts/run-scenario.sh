#!/usr/bin/env bash
# run-scenario.sh - runs one Week 02 scenario, lists them, or runs them all in sequence.
#
# Usage (from week-02):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S02-07       run a single scenario (ids S02-01 .. S02-10)
#   bash scripts/run-scenario.sh all          run S02-01 .. S02-10 sequentially and print a PASS/FAIL table
#
# Scenarios start and stop their own application instance(s) through scripts/start.sh and scripts/stop.sh and are bounded by their
# own durations; the database container is started by scripts/db-up.sh and left running. Only one scenario runs at a time.
# A scenario exits 0 for PASS and non-zero for FAIL and prints a final line
#   scenario_result=PASS|FAIL assertions=N failed=M
# A PASS here means the scripted assertions held on that run on that machine; it is not a performance claim. Output is saved
# under .run/results/.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"

title_of() {
  awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
}

list_scenarios() {
  local f id
  for f in "$PROJECT_DIR"/scenarios/S02-[0-9][0-9].sh; do
    [ -f "$f" ] || continue
    id="$(basename "$f" .sh)"
    printf '%s  %s\n' "$id" "$(title_of "$f")"
  done
}

run_one() { # id -> exit status of the scenario
  local id="$1" status=0
  printf '%s' "$id" | grep -Eq '^S02-(0[1-9]|10)$' || die "invalid scenario id: $id (expected S02-01 .. S02-10)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  bash "$PROJECT_DIR/scenarios/$id.sh" || status=$?
  return "$status"
}

case "$ARG" in
  -h|--help) sed -n '2,15p' "$0" ;;
  list) list_scenarios ;;
  all)
    SUMMARY=""
    FAILED=0
    for f in "$PROJECT_DIR"/scenarios/S02-[0-9][0-9].sh; do
      id="$(basename "$f" .sh)"
      rc=0
      run_one "$id" || rc=$?
      bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
      if [ "$rc" -eq 0 ]; then verdict="PASS"; else verdict="FAIL"; FAILED=$((FAILED + 1)); fi
      SUMMARY="$SUMMARY$id  $verdict  $(title_of "$f")
"
    done
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "failed=$FAILED"
    [ "$FAILED" -eq 0 ]
    ;;
  *) run_one "$ARG" ;;
esac
