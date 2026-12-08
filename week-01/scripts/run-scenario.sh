#!/usr/bin/env bash
# run-scenario.sh - runs one Week 01 scenario, lists them, or runs them all in sequence.
#
# Usage (from week-01):
#   bash scripts/run-scenario.sh list          one line per scenario (id and title)
#   bash scripts/run-scenario.sh S01-07        run a single scenario (ids S01-01 .. S01-10)
#   bash scripts/run-scenario.sh all           run S01-01 .. S01-10 sequentially and print a PASS/FAIL table
#
# Scenarios start and stop their own app instance and are bounded by their own durations. Only one runs at a time.
# A scenario exits 0 for PASS and non-zero for FAIL. A PASS here means the scripted assertions held on that run on
# that machine; it is not a performance claim. Output is saved under .run/results/.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-}"
[ -n "$ARG" ] || { sed -n '2,10p' "$0" >&2; die "missing argument: list, all or a scenario id like S01-01"; }

title_of() {
  awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
}

list_scenarios() {
  local f id
  for f in "$PROJECT_DIR"/scenarios/S01-[0-9][0-9].sh; do
    [ -f "$f" ] || continue
    id="$(basename "$f" .sh)"
    printf '%s  %s\n' "$id" "$(title_of "$f")"
  done
}

run_one() { # id -> exit status of the scenario
  local id="$1" status=0
  printf '%s' "$id" | grep -Eq '^S01-(0[1-9]|10)$' || die "invalid scenario id: $id (expected S01-01 .. S01-10)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  bash "$PROJECT_DIR/scenarios/$id.sh" || status=$?
  return "$status"
}

case "$ARG" in
  list) list_scenarios ;;
  all)
    SUMMARY=""
    FAILED=0
    for f in "$PROJECT_DIR"/scenarios/S01-[0-9][0-9].sh; do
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
