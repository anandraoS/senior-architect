#!/usr/bin/env bash
# Scenario ID      : S04-11
# Title            : Backward-compatible contract evolution
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : Partners integrate against the response shape, not against your source code. Adding a field must never break them; renaming or
#                    removing one does. Consumer-driven contracts record the fields each partner really depends on, so the producing team can
#                    change everything else freely and finds out BEFORE release when a change would break a consumer. The same service runs in
#                    two runtimes (MVC and WebFlux): both must satisfy the same contracts.
# Prerequisites    : The application is running with lab endpoints (the scenario restarts it into the reactive runtime and back): bash scripts/start.sh --lab
#                    Java 21 (contract lab tool), curl, the folder contracts/ (consumer-v1-tracking.json, consumer-v1-history.json). Maven only for the
#                    optional unit-test step. Otherwise the scenario prints how to start it and exits with status 2. The scenario RESTARTS the application
#                    once (--runtime reactive) and restores the default runtime (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-11   or   bash scenarios/S04-11.sh [--with-tests])
# Commands         : run_lab contract --base $BASE_URL --contracts contracts            (runtime 1: the one that is running, normally mvc-platform)
#                    run_lab contract --base $BASE_URL --contracts contracts --mutate   (renames status to state in the actual response: must be detected)
#                    restart_runtime --lab --runtime reactive ; the same two commands against the reactive runtime ;
#                    optional, only with the argument --with-tests (off by default because it runs Maven): bash scripts/test.sh --module core
#                    (the unit tests of the contract checker and of additive evolution; the proto unknown-field tolerance is covered by the gRPC
#                    contract tests, bash scripts/test.sh --module grpc-contract)
# Configuration key to change : contracts/consumer-v1-*.json (what the consumers depend on), the response records in core (EventView, TrackingView,
#                    HistoryPage), contracts/openapi-v1.yaml. The additive v1.1 fields (courierId, estimatedDelivery, weightGrams) are NOT in the contracts.
# Assertions       : 8 fixed assertions plus 1 conditional: per runtime (default, reactive): checks >= 1, failures = 0, contract_ok = true,
#                    mutation_detected = true (8); conditional (only with --with-tests): the core unit tests exit with 0 (1).
# Predicted outcome (PREDICTED, not measured): both runtimes satisfy both consumer contracts (failures 0, contract_ok true) although their responses
#                    carry extra fields the consumers never asked for (tolerant reader); the mutated response (status renamed to state) is
#                    reported as a violation in both runtimes (mutation_detected true), which proves that the checker can fail.
# Diagnostic hypotheses: failures > 0 with a text naming a field means a response lost or renamed a required field or changed its type (read the
#                    'failure=' lines of the tool output); mutation_detected false means the checker is too lax (for example it only checks
#                    presence of the object, not of its fields); a difference between the two runtimes means the WebFlux adapter serializes a
#                    record differently (property order is not part of the contract, null handling is).
# Fix              : evolve additively (new optional fields, new endpoints, new enum values announced in advance), never rename or retype in v1,
#                    and run the consumer contracts of every known partner in the producer's build.
# Rollback         : n/a (read only); the application is restored to the default runtime by the trap.
# Cleanup          : the trap restores the default runtime (restore_default_runtime) and kills background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 2 minutes without --with-tests (one application restart); 3 to 6 minutes with it (Maven).
# Production adaptation: publish the consumer contracts from each partner (Pact-style) to a broker, verify them in the provider's pipeline, document a
#                    deprecation window for any breaking change, and version the API (v2) instead of mutating v1.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

WITH_TESTS=0
for arg in "$@"; do
  case "$arg" in
    --with-tests) WITH_TESTS=1 ;;
    *) echo "S04-11: unknown argument '$arg' (only --with-tests is supported)" >&2; exit 2 ;;
  esac
done
need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-11 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
if [ ! -f contracts/consumer-v1-tracking.json ] || [ ! -f contracts/consumer-v1-history.json ]; then
  echo "S04-11 precondition failed: contracts/consumer-v1-tracking.json or contracts/consumer-v1-history.json is missing." >&2
  exit 2
fi
OUT="$(result_file S04-11)"
status=0
CONTRACTS_DIR="$(pwd)/contracts"
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restore_default_runtime may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-11 backward-compatible contract evolution =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- runtime 1: $RUNTIME_MODE (the runtime that was running) --"
  MODE1="$RUNTIME_MODE"
  C1="$(run_lab contract --base "$BASE_URL" --contracts "$CONTRACTS_DIR")" || true
  echo "$C1"
  M1="$(run_lab contract --base "$BASE_URL" --contracts "$CONTRACTS_DIR" --mutate)" || true
  echo "$M1"

  echo
  echo "-- runtime 2: reactive (restart) --"
  RESTARTED=1
  restart_runtime --lab --runtime reactive || { echo "restart_runtime --lab --runtime reactive failed"; exit 1; }
  refresh_urls
  MODE2="$RUNTIME_MODE"
  echo "mode: $MODE2   base: $BASE_URL"
  C2="$(run_lab contract --base "$BASE_URL" --contracts "$CONTRACTS_DIR")" || true
  echo "$C2"
  M2="$(run_lab contract --base "$BASE_URL" --contracts "$CONTRACTS_DIR" --mutate)" || true
  echo "$M2"

  TESTS_RC=""
  if [ "$WITH_TESTS" = "1" ]; then
    echo
    echo "-- optional: unit tests of the core module (contract checker, additive evolution); runs Maven --"
    TESTS_RC=0
    bash scripts/test.sh --module core || TESTS_RC=$?
    echo "scripts/test.sh --module core exit code: $TESTS_RC"
  else
    echo
    echo "note unit tests skipped: pass --with-tests to run bash scripts/test.sh --module core (needs Maven)"
  fi

  echo
  echo "== Assertions =="
  assert_ge "runtime 1 ($MODE1): the contract run evaluated at least one check" "1" "$(kv "$C1" checks)"
  assert_eq "runtime 1 ($MODE1): failures" "0" "$(kv "$C1" failures)"
  assert_eq "runtime 1 ($MODE1): contract_ok" "true" "$(kv "$C1" contract_ok)"
  assert_eq "runtime 1 ($MODE1): the breaking mutation (status renamed to state) is detected" "true" "$(kv "$M1" mutation_detected)"
  assert_ge "runtime 2 ($MODE2): the contract run evaluated at least one check" "1" "$(kv "$C2" checks)"
  assert_eq "runtime 2 ($MODE2): failures" "0" "$(kv "$C2" failures)"
  assert_eq "runtime 2 ($MODE2): contract_ok" "true" "$(kv "$C2" contract_ok)"
  assert_eq "runtime 2 ($MODE2): the breaking mutation (status renamed to state) is detected" "true" "$(kv "$M2" mutation_detected)"
  if [ "$WITH_TESTS" = "1" ]; then
    assert_eq "core unit tests (contract checker, additive evolution) pass" "0" "$TESTS_RC"
  fi
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
