#!/usr/bin/env bash
# Scenario ID      : S06-12
# Title            : The full unit suite of every variant runs offline and reports what it skipped
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A team must be able to run every test on a laptop on a train: no PostgreSQL, no secret, no network after the first Maven
#                    download. The suites must be green, and the tests that need a database (the layered contract run and service tests, the
#                    jdbc adapter tests of the other variants) must be SKIPPED visibly, not silently passed and not failing. This scenario runs
#                    the whole unit suite of all four variants with the database password removed from the environment and prints the totals
#                    per variant, including the skipped count that C-19 recounts against the documents.
# Prerequisites    : Java 21 and Maven on PATH (first run needs internet access for dependencies, UNVERIFIED C-01..C-03). No database, no secret:
#                    the run is executed with PB_DB_PASSWORD removed from its environment, so the DB tests are skipped even if the variable is set
#                    in your shell. Without mvn or java the scenario exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-12   or   bash scenarios/S06-12.sh)
# Commands         : bash scripts/test.sh all   (parsed lines: variant=<name> tests_run=N failures=N errors=N skipped=N)
# Configuration key to change : the skip conditions of the DB tests (EnabledIfEnvironmentVariable named PB_DB_PASSWORD) in each variant.
# Assertions       : 17 fixed assertions = test.sh exits 0 (1) + 4 variants x 4. Per variant (4): tests_run is at least the documented minimum (1),
#                    failures 0 (1), errors 0 (1), skipped numeric and at least the documented minimum (1). DOCUMENTED CONSERVATIVE MINIMA
#                    (not exact counts; the variant authors still decide the exact numbers and the documents recount them, C-19): tests_run
#                    layered 15 (its contract run is skipped without a database, so only its own tests count), clean 40, hexagonal 40, onion 40
#                    (about 30 shared contract tests plus about 45 own tests are declared per variant, brief section 4); skipped layered 1 (its
#                    DB-dependent tests), clean 0, hexagonal 0, onion 0 (their jdbc adapter tests are skipped without a database, the count is
#                    only required to be present as a number).
# Predicted outcome (PREDICTED, not measured): all four suites green; layered reports a positive skipped count; the totals are blank in the
#                    documents until this scenario has run.
# Diagnostic hypotheses: tests_run far below the minimum with 0 failures means a test class was not picked up (name does not end in Test) or the
#                    shared contract sources were not added to the variant (check C-03, build-helper-maven-plugin); skipped 0 for layered
#                    means its DB tests lack the EnabledIfEnvironmentVariable guard and would fail without a database; errors on the contract
#                    class usually mean the Spring context did not start (read the surefire report).
# Fix              : give every DB test the PB_DB_PASSWORD guard, keep the other tests free of any database, and make the pom add contract/src/test/java.
# Rollback         : n/a (nothing is changed; target/ folders are rebuilt by Maven).
# Cleanup          : nothing is left running.
# Expected runtime (ESTIMATE): 3 to 8 minutes (four Maven test runs; the first run downloads dependencies).
# Production adaptation: run this offline suite on every commit and the DB-backed suite (PB_DB_PASSWORD set, database service in the pipeline) nightly.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

for t in mvn java; do
  command -v "$t" >/dev/null 2>&1 || { echo "S06-12 precondition failed: '$t' was not found on PATH (needs JDK 21 and Maven)." >&2; exit 2; }
done
OUT="$(result_file S06-12)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # min_run <V>: documented conservative minimum of tests_run. min_skip <V>: documented minimum of skipped.
  min_run() {
    case "$1" in
      layered) printf '15' ;;
      *) printf '40' ;;
    esac
  }
  min_skip() {
    case "$1" in
      layered) printf '1' ;;
      *) printf '0' ;;
    esac
  }

  echo "== S06-12 the full unit suite per variant, offline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: bash scripts/test.sh all (PB_DB_PASSWORD removed from this run) --"
  TEST_RC=0
  TEST_OUT="$(bash scripts/test.sh all 2>&1)" || TEST_RC=$?
  printf '%s\n' "$TEST_OUT" | tail -n 40
  echo "test.sh exit status $TEST_RC"

  echo
  echo "== Assertions =="
  assert_eq "scripts/test.sh all exits 0" "0" "$TEST_RC"
  for V in $VARIANTS; do
    LINE="$(printf '%s\n' "$TEST_OUT" | grep -E "(^|[[:space:]])variant=$V[[:space:]]" | grep 'tests_run=' | tail -n 1 || true)"
    RUN="$(kv "$LINE" tests_run)"
    FAILS="$(kv "$LINE" failures)"
    ERRS="$(kv "$LINE" errors)"
    SKIPS="$(kv "$LINE" skipped)"
    echo "$V: tests_run=${RUN:-?} failures=${FAILS:-?} errors=${ERRS:-?} skipped=${SKIPS:-?}"
    assert_ge "$V: tests_run is at least $(min_run "$V") (documented minimum)" "$(min_run "$V")" "$RUN"
    assert_eq "$V: failures" "0" "$FAILS"
    assert_eq "$V: errors" "0" "$ERRS"
    assert_ge "$V: skipped is a number and at least $(min_skip "$V") (DB tests skipped without a database)" "$(min_skip "$V")" "$SKIPS"
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
