#!/usr/bin/env bash
# run-scenario.sh - runs one Week 03 scenario, lists them, or runs them all in sequence.
#
# Usage (from week-03):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S03-07       run a single scenario (ids S03-01 .. S03-12) against the application that is ALREADY running
#   bash scripts/run-scenario.sh all          run S03-01 .. S03-12 sequentially and print a PASS / FAIL / SKIPPED table
#
# Two kinds of scenario (this matters for a single run):
#   - DEPENDENT scenarios use the application that is already running and exit 2 ("precondition not met", nothing asserted) when it is
#     not reachable or is in the wrong mode: S03-01, S03-02, S03-04 need the default mode (lab mode is fine too); S03-05, S03-07,
#     S03-08 and S03-09 need lab mode (bash scripts/start.sh --lab). Start the right instance yourself before a single run.
#   - SELF-RESTARTING scenarios (S03-03, S03-06, S03-10, S03-11, S03-12) stop and start the application themselves from whatever state
#     it is in, and restore the default mode (jdbc, no lab) at the end. S03-12 additionally needs the UNVERIFIED MongoDB container
#     (bash scripts/db-up.sh --mongo); without it the scenario is SKIPPED (no assertion evaluated, exit 0).
# 'all' prepares each scenario itself: it stops any running instance, starts a fresh one for a dependent scenario (bash scripts/start.sh,
# with --lab for S03-05, S03-07, S03-08, S03-09), runs the scenario and stops the instance afterwards; for a self-restarting scenario
# it just runs it and stops whatever is left running afterwards. The database container is started by scripts/start.sh (db-up.sh) and
# left running.
# A scenario exits 0 for PASS (or SKIPPED) and non-zero for FAIL and prints a final line
#   scenario_result=PASS|FAIL assertions=N failed=M      (S03-12 without the mongo container: scenario_result=SKIPPED assertions=0 failed=0)
# A PASS here means the scripted assertions held on that run on that machine; it is not a performance claim. A SKIPPED scenario is
# listed as SKIPPED, never as PASS, and does not make 'all' fail. Output is saved under .run/results/.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"

usage() { awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { print }' "$0"; }

title_of() {
  awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
}

list_scenarios() {
  local f id
  for f in "$PROJECT_DIR"/scenarios/S03-[0-9][0-9].sh; do
    [ -f "$f" ] || continue
    id="$(basename "$f" .sh)"
    printf '%s  %s\n' "$id" "$(title_of "$f")"
  done
}

# mode_of <id>: how 'all' prepares the application: default (start.sh), lab (start.sh --lab) or self (the scenario restarts it itself).
mode_of() {
  case "$1" in
    S03-01|S03-02|S03-04) printf 'default' ;;
    S03-05|S03-07|S03-08|S03-09) printf 'lab' ;;
    *) printf 'self' ;;
  esac
}

LAST_SKIPPED=0

# run_one <id>: runs the scenario script, tee-ing its output to .run/results/last-<id>.txt so that 'scenario_result=SKIPPED' can be
# recognised afterwards (sets LAST_SKIPPED). Returns the scenario's exit status. Exit 2 gets a hint.
run_one() {
  local id="$1" status=0 cap
  printf '%s' "$id" | grep -Eq '^S03-(0[1-9]|1[0-2])$' || die "invalid scenario id: $id (expected S03-01 .. S03-12)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  mkdir -p "$RUN_DIR/results"
  cap="$RUN_DIR/results/last-$id.txt"
  LAST_SKIPPED=0
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  bash "$PROJECT_DIR/scenarios/$id.sh" 2>&1 | tee "$cap" || status=$?
  if grep -q '^scenario_result=SKIPPED' "$cap" 2>/dev/null; then LAST_SKIPPED=1; fi
  if [ "$status" -eq 2 ]; then
    {
      echo "HINT: $id exited with status 2: a precondition is not met (nothing was asserted, this is not a FAIL of the scenario itself)."
      echo "      Read the message above. Dependent scenarios need the application already running:"
      echo "        default mode:  bash scripts/start.sh            (S03-01, S03-02, S03-04)"
      echo "        lab mode:      bash scripts/start.sh --lab      (S03-05, S03-07, S03-08, S03-09)"
      echo "      or let 'bash scripts/run-scenario.sh all' start the right instance for every scenario."
    } >&2
  fi
  return "$status"
}

# prepare_app <id> [start.sh flags]: stops any running instance, starts a fresh one and waits until it is healthy. Returns 1 on failure.
prepare_app() {
  local id="$1"
  shift
  bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  echo "---- $id: starting the application (bash scripts/start.sh $*) ----"
  if bash "$PROJECT_DIR/scripts/start.sh" "$@" && wait_ready 90; then
    refresh_urls
    return 0
  fi
  echo "---- $id: the application did not start or did not become healthy; the scenario is not run ----" >&2
  return 1
}

case "$ARG" in
  -h|--help) usage ;;
  list) list_scenarios ;;
  all)
    SUMMARY=""
    FAILED=0
    SKIPPED=0
    for f in "$PROJECT_DIR"/scenarios/S03-[0-9][0-9].sh; do
      [ -f "$f" ] || continue
      id="$(basename "$f" .sh)"
      rc=0
      prep="ok"
      case "$(mode_of "$id")" in
        default) prepare_app "$id" || prep="failed" ;;
        lab) prepare_app "$id" --lab || prep="failed" ;;
        *) ;;
      esac
      if [ "$prep" = "ok" ]; then
        run_one "$id" || rc=$?
      else
        rc=1
      fi
      bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
      if [ "$prep" != "ok" ]; then
        verdict="FAIL (application did not start)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ] && [ "$LAST_SKIPPED" -eq 1 ]; then
        verdict="SKIPPED"
        SKIPPED=$((SKIPPED + 1))
      elif [ "$rc" -eq 0 ]; then
        verdict="PASS"
      elif [ "$rc" -eq 2 ]; then
        verdict="FAIL (precondition not met)"
        FAILED=$((FAILED + 1))
      else
        verdict="FAIL"
        FAILED=$((FAILED + 1))
      fi
      SUMMARY="$SUMMARY$id  $verdict  $(title_of "$f")
"
    done
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "failed=$FAILED skipped=$SKIPPED"
    [ "$FAILED" -eq 0 ]
    ;;
  *) run_one "$ARG" ;;
esac
