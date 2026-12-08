#!/usr/bin/env bash
# Scenario ID      : S06-09
# Title            : The business rules run without Spring in clean, hexagonal and onion, and not in layered
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : The practical payoff of an inner ring is a fast, framework-free test of the money rules: no application context, no database,
#                    no port. This scenario shows it from two sides. First it runs the plain tests of every variant (classes ending in
#                    PlainTest, no org.springframework import, no Spring context) and requires them to be green. Then it asks the Compare tool
#                    to count org.springframework imports inside each variant's inner rings: 0 for clean (entity, usecase), hexagonal (domain,
#                    application) and onion (core, application); more than 0 for layered, whose service layer IS the business logic and
#                    uses Spring (@Service, @Transactional) and JdbcClient through concrete repositories. The numbers are a measurement of
#                    coupling, not a verdict on which style is better (brief section 9, item 1).
# Prerequisites    : Java 21 and Maven on PATH (first run needs internet access for dependencies, UNVERIFIED C-01..C-03). No database. The scenario
#                    runs bash scripts/test.sh V -- -Dtest='*PlainTest' per variant (test.sh removes any ambient PB_DB_PASSWORD) and then
#                    bash scripts/compare.sh --format flat (the Compare tool: java tools/Compare.java). Without mvn or java it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-09   or   bash scenarios/S06-09.sh)
# Commands         : per variant: bash scripts/test.sh V -- -Dtest='*PlainTest' (parsed line: variant=V tests_run=N failures=N errors=N skipped=N) ;
#                    once: bash scripts/compare.sh --format flat (keys variant.<name>.inner_files and variant.<name>.inner_spring_imports)
# Configuration key to change : the inner ring packages that the Compare tool scans (layered service+model; clean entity+usecase; hexagonal
#                    domain+application; onion core+application).
# Assertions       : 25 fixed assertions = 4 variants x 4 + compare 9. Per variant (4): test.sh exits 0 (1); the PlainTest classes ran at least the
#                    documented minimum of tests (1), with 0 failures (1) and 0 errors (1). DOCUMENTED CONSERVATIVE MINIMA (not exact counts):
#                    layered 3, clean 8, hexagonal 8, onion 8 (layered has only the plain helpers, brief section 4.1; the other three test their
#                    whole core in plain JUnit, brief sections 4.2 to 4.4). Compare (9): the tool exits 0 (1); inner_files is at least 1 for each
#                    variant (4, so that a zero below cannot come from scanning nothing); inner_spring_imports is 0 for clean, hexagonal and
#                    onion (3) and at least 1 for layered (1).
# Predicted outcome (PREDICTED, not measured): all plain tests green; inner_spring_imports 0, 0, 0 and a positive number for layered.
# Diagnostic hypotheses: a positive inner_spring_imports in clean, hexagonal or onion names a leak (an annotation or a Spring type in the inner
#                    ring): open the file that the ArchitectureTest rule should have caught first; 0 for layered would mean the Compare tool
#                    scans the wrong folders; tests_run below the minimum means plain tests were renamed or moved into a Spring test class.
# Fix              : move the Spring type out of the inner ring (a port or interface stays inside, its implementation goes outside).
# Rollback         : n/a (nothing is changed).
# Cleanup          : nothing is left running.
# Expected runtime (ESTIMATE): 2 to 6 minutes (four Maven test runs; the first run downloads dependencies).
# Production adaptation: publish the import counts per module on every build as a trend line and alert when an inner ring gains a framework import.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

for t in mvn java; do
  command -v "$t" >/dev/null 2>&1 || { echo "S06-09 precondition failed: '$t' was not found on PATH (needs JDK 21 and Maven)." >&2; exit 2; }
done
OUT="$(result_file S06-09)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # min_plain <V>: the documented conservative minimum of PlainTest tests.
  min_plain() {
    case "$1" in
      layered) printf '3' ;;
      *) printf '8' ;;
    esac
  }

  echo "== S06-09 domain without Spring =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step $N: bash scripts/test.sh $V -- -Dtest='*PlainTest' --"
    TEST_RC=0
    TEST_OUT="$(bash scripts/test.sh "$V" -- '-Dtest=*PlainTest' 2>&1)" || TEST_RC=$?
    printf '%s\n' "$TEST_OUT" | tail -n 8
    LINE="$(printf '%s\n' "$TEST_OUT" | grep -E "(^|[[:space:]])variant=$V[[:space:]]" | grep 'tests_run=' | tail -n 1 || true)"
    MIN="$(min_plain "$V")"
    echo "test.sh exit status $TEST_RC; $LINE (documented minimum of tests: $MIN)"
    assert_eq "$V: scripts/test.sh exits 0" "0" "$TEST_RC"
    assert_ge "$V: the PlainTest classes ran at least $MIN tests" "$MIN" "$(kv "$LINE" tests_run)"
    assert_eq "$V: PlainTest failures" "0" "$(kv "$LINE" failures)"
    assert_eq "$V: PlainTest errors" "0" "$(kv "$LINE" errors)"
  done

  echo
  echo "-- step 5: bash scripts/compare.sh --format flat --"
  CMP_RC=0
  CMP="$(bash scripts/compare.sh --format flat)" || CMP_RC=$?
  printf '%s\n' "$CMP" | grep -E '\.(inner_files|inner_spring_imports)=' || true
  assert_eq "compare.sh exits 0" "0" "$CMP_RC"
  for V in $VARIANTS; do
    assert_ge "$V: the inner rings contain at least one file" 1 "$(kv "$CMP" "variant.$V.inner_files")"
  done
  for V in clean hexagonal onion; do
    assert_eq "$V: org.springframework imports inside the inner rings" "0" "$(kv "$CMP" "variant.$V.inner_spring_imports")"
  done
  assert_ge "layered: org.springframework imports inside the inner rings (service and model)" 1 "$(kv "$CMP" "variant.layered.inner_spring_imports")"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
