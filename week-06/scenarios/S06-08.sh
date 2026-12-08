#!/usr/bin/env bash
# Scenario ID      : S06-08
# Title            : The architecture rules hold, and each rule is proven to catch a violation (all four variants)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : An architecture drawn on a slide erodes the first time someone imports the wrong class under deadline. Each variant carries
#                    executable rules (ArchUnit): ArchitectureTest checks the production classes, ArchitectureViolationProbeTest feeds each rule
#                    a deliberately violating test-only class and requires the rule to FAIL, so a rule that silently checks nothing is caught
#                    too. This scenario runs both test classes for every variant and requires them to be green, not skipped, and not empty.
# Prerequisites    : Java 21 and Maven on PATH (first run needs internet access to download dependencies, UNVERIFIED C-01..C-03). No database, no
#                    network afterwards. The scenario runs bash scripts/test.sh V -- -Dtest=ArchitectureTest and then bash scripts/test.sh V --
#                    -Dtest=ArchitectureViolationProbeTest for each variant and parses the line 'variant=V tests_run=N failures=N errors=N
#                    skipped=N' of each run (test.sh removes any ambient PB_DB_PASSWORD, so the runs are offline). Without mvn or java the
#                    scenario exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-08   or   bash scenarios/S06-08.sh)
# Commands         : per variant: bash scripts/test.sh V -- -Dtest=ArchitectureTest ; bash scripts/test.sh V -- -Dtest=ArchitectureViolationProbeTest
# Configuration key to change : the rule factories in variants/V/src/test/java/.../ArchitectureRules.java and the probe classes under the probe package.
# Assertions       : 40 fixed assertions = 4 variants x 10. Per variant and per class (5, two classes): test.sh exits 0 (1); tests_run is at
#                    least the documented minimum (1), failures 0 (1), errors 0 (1), skipped 0 (1). DOCUMENTED CONSERVATIVE MINIMA, not the exact
#                    declared counts (the variant authors decide those and the documents recount them): ArchitectureTest at least 4 tests (one
#                    per rule; brief section 4 lists at least four rules for every variant), ArchitectureViolationProbeTest at least 3 tests
#                    (one per probe; brief section 4 lists at least three probes for every variant).
# Predicted outcome (PREDICTED, not measured): every rule passes on the production classes and every probe makes its rule throw an AssertionError,
#                    so both classes are green.
# Diagnostic hypotheses: tests_run=0 means the class name differs from the contract (ArchitectureTest, ArchitectureViolationProbeTest) or the run
#                    stopped before the test phase (see the Maven output above); errors on ArchitectureTest with a class-file exception usually
#                    mean ArchUnit cannot read Java 21 class files (check C-02); a failing probe test means a rule does not detect the violation
#                    it claims to detect: read the probe class header to see which rule it targets.
# Fix              : repair the production dependency (not the rule) when ArchitectureTest fails; strengthen the rule when a probe is not caught.
# Rollback         : n/a (nothing is changed; target/ folders are rebuilt by Maven).
# Cleanup          : nothing is left running. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 3 to 8 minutes (eight Maven test runs; the first run downloads dependencies).
# Production adaptation: run the same rules in the pipeline on every commit and fail the build on a violation.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

for t in mvn java; do
  command -v "$t" >/dev/null 2>&1 || { echo "S06-08 precondition failed: '$t' was not found on PATH (needs JDK 21 and Maven)." >&2; exit 2; }
done
OUT="$(result_file S06-08)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # run_class <V> <TestClass> <minimum tests>: runs one test class through test.sh and asserts five things about it.
  run_class() {
    local v="$1" cls="$2" min="$3" rc=0 txt line
    txt="$(bash scripts/test.sh "$v" -- "-Dtest=$cls" 2>&1)" || rc=$?
    printf '%s\n' "$txt" | tail -n 8
    line="$(printf '%s\n' "$txt" | grep -E "(^|[[:space:]])variant=$v[[:space:]]" | grep 'tests_run=' | tail -n 1 || true)"
    assert_eq "$v/$cls: scripts/test.sh exits 0" "0" "$rc"
    assert_ge "$v/$cls: ran at least $min tests (documented minimum)" "$min" "$(kv "$line" tests_run)"
    assert_eq "$v/$cls: failures" "0" "$(kv "$line" failures)"
    assert_eq "$v/$cls: errors" "0" "$(kv "$line" errors)"
    assert_eq "$v/$cls: skipped" "0" "$(kv "$line" skipped)"
  }

  echo "== S06-08 architecture rules and violation probes =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step $N.1: $V, ArchitectureTest (the rules on the production classes) --"
    run_class "$V" ArchitectureTest 4
    echo
    echo "-- step $N.2: $V, ArchitectureViolationProbeTest (each rule must catch its probe) --"
    run_class "$V" ArchitectureViolationProbeTest 3
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
