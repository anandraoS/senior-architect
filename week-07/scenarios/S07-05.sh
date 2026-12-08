#!/usr/bin/env bash
# Scenario ID      : S07-05
# Title            : Module boundaries are enforced by tests: the rules pass on the production classes and every violation probe is caught
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A modular monolith stays modular only while someone notices the first wrong import. Under deadline a developer calls
#                    billing.internal from ordering, or lets two modules depend on each other, and the boundary is gone without any test failing.
#                    The modular app carries executable rules (ArchUnit, called from plain JUnit tests): ModuleBoundaryTest checks the production
#                    classes (nobody uses another module's internal package, no cycles between modules, only the declared dependencies, a
#                    framework-free shared kernel, java.net.http only in the remote fulfilment adapter, no module depends on platform, controllers
#                    live in web packages), and ModuleBoundaryViolationProbeTest feeds each rule a deliberately violating TEST-ONLY class and
#                    requires the rule to FAIL, so a rule that silently checks nothing is caught too. This scenario runs both classes and requires
#                    them to be green, not skipped and not empty.
# Prerequisites    : Java 21 and Maven on PATH (the first run needs internet access to download dependencies, UNVERIFIED C-01..C-03). No running app
#                    and no network afterwards. The scenario runs bash scripts/test.sh modular --tests ModuleBoundaryTest and then bash
#                    scripts/test.sh modular --tests ModuleBoundaryViolationProbeTest, and parses the line 'app=modular tests_run=N failures=N
#                    errors=N skipped=N' of each run (the Spring-free ArchUnit tests need no port). Without mvn or java the scenario exits with
#                    status 2.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-05   or   bash scenarios/S07-05.sh)
# Commands         : bash scripts/test.sh modular --tests ModuleBoundaryTest ; bash scripts/test.sh modular --tests ModuleBoundaryViolationProbeTest
# Configuration key to change : the rule factories in apps/modular/src/test/java/com/senior/ordertown/architecture/ArchitectureRules.java and the
#                    probe classes under the packages named probe (for example billing.internal.probe.BillingTouchesOrderingInternal).
# Assertions       : 10 fixed assertions = 2 test classes x 5. Per class (5): scripts/test.sh exits 0 (1); tests_run is at least the documented
#                    minimum (1); failures 0 (1); errors 0 (1); skipped 0 (1). DOCUMENTED ASSUMED MINIMA, not the exact declared counts (the test
#                    author decides those and the documents recount them, check C-19): ModuleBoundaryTest at least 8 tests (one per rule MR1..MR8,
#                    plus guard tests that each selection is non-empty), ModuleBoundaryViolationProbeTest at least 7 tests (one per probe class of
#                    brief section 4.5: BillingTouchesOrderingInternal, CatalogDependsOnOrdering, SharedKernelUsesSpring, OrderingApiLeaksInternal,
#                    OrderingUsesHttpClient, InventoryDependsOnPlatform, FulfilmentDependsOnBilling).
# Predicted outcome (PREDICTED, not measured): every rule passes on the production classes, and every probe makes its rule throw an AssertionError,
#                    so both classes are green with no failures, no errors and no skipped tests.
# Diagnostic hypotheses: tests_run=0 means the class name differs from the contract (ModuleBoundaryTest, ModuleBoundaryViolationProbeTest) or the
#                    run stopped before the test phase (see the Maven output above and .run/results/test-modular-*.txt); errors with a class-file
#                    exception usually mean ArchUnit cannot read Java 21 class files (check C-02); a failing ModuleBoundaryTest names the violated
#                    rule and the offending class: repair the production dependency, not the rule; a failing probe test means a rule does not
#                    detect the violation it claims to detect: read the probe class header to see which rule it targets, and remember that a rule
#                    that judges the accessed side only sees classes the test imported (both ends must be imported).
# Fix              : repair the production dependency when ModuleBoundaryTest fails; strengthen the rule (or import both ends in the probe test) when a
#                    probe is not caught.
# Rollback         : n/a (nothing is changed; the target/ folder is rebuilt by Maven).
# Manual experiment (documented, NOT executed by this script): in apps/modular/src/main/java/com/senior/ordertown/billing/internal add the line
#                    "import com.senior.ordertown.ordering.internal.OrderService;" to any billing class and use the type once, then run
#                    bash scripts/test.sh modular --tests ModuleBoundaryTest. Expected: the test class FAILS and names the module-internal rule
#                    and the billing class. Remove the import again and re-run: green. This is exactly what the probe classes automate.
# Cleanup          : nothing is left running. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 2 to 6 minutes (two Maven test runs; the first run downloads dependencies).
# Production adaptation: run the same rules in the pipeline on every commit and fail the build on a violation; see Spring Modulith as the framework route.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd mvn
require_cmd java
OUT="$(result_file S07-05)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # run_class <TestClass> <minimum tests>: runs one test class of the modular app through test.sh and asserts five things about it.
  run_class() {
    local cls="$1" min="$2" rc=0 txt line
    txt="$(bash scripts/test.sh modular --tests "$cls" 2>&1)" || rc=$?
    printf '%s\n' "$txt" | tail -n 12
    line="$(printf '%s\n' "$txt" | grep -E '(^|[[:space:]])app=modular[[:space:]]' | grep 'tests_run=' | tail -n 1 || true)"
    assert_eq "modular/$cls: scripts/test.sh exits 0" "0" "$rc"
    assert_ge "modular/$cls: ran at least $min tests (documented minimum)" "$min" "$(kv "$line" tests_run)"
    assert_eq "modular/$cls: failures" "0" "$(kv "$line" failures)"
    assert_eq "modular/$cls: errors" "0" "$(kv "$line" errors)"
    assert_eq "modular/$cls: skipped" "0" "$(kv "$line" skipped)"
  }

  echo "== S07-05 module boundary rules and violation probes =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: ModuleBoundaryTest (the rules on the production classes) --"
  run_class ModuleBoundaryTest 8
  echo
  echo "-- step 2: ModuleBoundaryViolationProbeTest (each rule must catch its probe) --"
  run_class ModuleBoundaryViolationProbeTest 7
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
