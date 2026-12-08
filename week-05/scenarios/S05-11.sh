#!/usr/bin/env bash
# Scenario ID      : S05-11
# Title            : Every pattern has code and a test
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A design that is described in a document but not found in the code (or found in the code but not guarded by a test) rots: the
#                    next change quietly breaks the structure that made the gateway cheap to extend. This scenario asks the RUNNING application
#                    which design pattern each class implements (the lab pattern catalogue checks every class name with Class.forName inside the
#                    packaged jar) and runs the architecture rules test, which reads the sources and fails when a package imports something it
#                    must not know (domain knows nobody, core never imports a vendor, api never imports the legacy engine).
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Java 21, Maven (the architecture rules test is run through bash scripts/test.sh --class ArchitectureRulesTest, about a minute
#                    on a cold build), curl, port 20501 free. The full test suite is NOT run here (bash scripts/test.sh does that).
#                    Not reachable, lab mode off or legacy engine: exit status 2 with the start command.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-11   or   bash scenarios/S05-11.sh)
# Commands         : GET /lab/patterns ; bash scripts/test.sh --class ArchitectureRulesTest (prints tests_run=N failures=N errors=N skipped=N)
# Configuration key to change : the pattern catalogue in the lab controller (class names per pattern), the import rules in ArchitectureRulesTest.
# Assertions       : 17 fixed assertions: GET /lab/patterns answers 200 (1); the catalogue names each of the 11 groups: Strategy, Factory, Adapter,
#                    Decorator, Observer, Builder, State, Template Method, Dependency Inversion, SOLID, GRASP (11); no listed class has exists
#                    false (1); at least 11 entries have exists true (1); the architecture test reports failures 0 (1), errors 0 (1) and tests_run
#                    >= 1 (1).
# Predicted outcome (PREDICTED, not measured): the catalogue lists the eleven groups with fully qualified class names, every class is found in the
#                    fat jar (exists true, check C-20), none is missing; the architecture rules test runs a handful of tests and all pass.
# Diagnostic hypotheses: an "exists":false entry names a class that was renamed or removed (the catalogue and the code drifted apart) or a class
#                    that Class.forName cannot see in the fat jar (a repackaging problem); failures > 0 in the architecture test means a forbidden import was added
#                    (the last 25 lines of the test output are printed above the assertions and name the rule); tests_run 0 means the test class was not
#                    found (wrong class name) or surefire did not run; a missing group name means the catalogue was edited without the pattern.
# Fix              : keep the catalogue next to the code it describes, make the architecture test part of every build, and fix the dependency, not
#                    the rule, when it fails.
# Rollback         : n/a (read only; the test run only writes under target/).
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 30 seconds to 2 minutes (the test run compiles when target/ is stale).
# Production adaptation: use an architecture-testing library (for example ArchUnit) in a real project, publish the rule set as part of the
#                    engineering handbook, and track the number of rule violations waived by exception.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
if ! command -v mvn >/dev/null 2>&1; then
  echo "S05-11 precondition failed: mvn (Maven) is not on the PATH; the architecture rules test needs it." >&2
  exit 2
fi
refresh_urls
if ! wait_ready 10; then
  echo "S05-11 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
OUT="$(result_file S05-11)"
status=0
# count_of <text> <extended regex>: number of matches, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-11 every pattern has code and a test =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: the pattern catalogue of the running application (GET /lab/patterns) --"
  http_call GET "$BASE_URL/lab/patterns"
  P_CODE="$HTTP_CODE"; P_BODY="$HTTP_BODY"
  P_MISSING="$(count_of "$P_BODY" '"exists" *: *false')"
  P_FOUND="$(count_of "$P_BODY" '"exists" *: *true')"
  echo "HTTP $P_CODE   classes found=$P_FOUND   classes missing=$P_MISSING"
  echo "$P_BODY"

  echo
  echo "-- step 2: the architecture rules test (bash scripts/test.sh --class ArchitectureRulesTest) --"
  T_OUT="$(bash scripts/test.sh --class ArchitectureRulesTest 2>&1)" || true
  echo "$T_OUT" | tail -n 25

  echo
  echo "== Assertions =="
  assert_eq "GET /lab/patterns answers 200" "200" "$P_CODE"
  # The group name must stand alone as a word: a class name such as RoutingStrategy or PaymentState must not satisfy the check.
  assert_contains "catalogue group: Strategy" "$P_BODY" '(^|[^A-Za-z])Strategy([^A-Za-z]|$)'
  assert_contains "catalogue group: Factory" "$P_BODY" '(^|[^A-Za-z])Factory([^A-Za-z]|$)'
  assert_contains "catalogue group: Adapter" "$P_BODY" '(^|[^A-Za-z])Adapter([^A-Za-z]|$)'
  assert_contains "catalogue group: Decorator" "$P_BODY" '(^|[^A-Za-z])Decorator([^A-Za-z]|$)'
  assert_contains "catalogue group: Observer" "$P_BODY" '(^|[^A-Za-z])Observer([^A-Za-z]|$)'
  assert_contains "catalogue group: Builder" "$P_BODY" '(^|[^A-Za-z])Builder([^A-Za-z]|$)'
  assert_contains "catalogue group: State" "$P_BODY" '(^|[^A-Za-z])State([^A-Za-z]|$)'
  assert_contains "catalogue group: Template Method" "$P_BODY" 'Template Method'
  assert_contains "catalogue group: Dependency Inversion" "$P_BODY" 'Dependency Inversion'
  assert_contains "catalogue group: SOLID" "$P_BODY" 'SOLID'
  assert_contains "catalogue group: GRASP" "$P_BODY" 'GRASP'
  assert_eq "no listed class is missing (exists false)" "0" "$P_MISSING"
  assert_ge "at least 11 listed classes exist (exists true)" "11" "$P_FOUND"
  assert_eq "architecture rules test: failures" "0" "$(kv "$T_OUT" failures)"
  assert_eq "architecture rules test: errors" "0" "$(kv "$T_OUT" errors)"
  assert_ge "architecture rules test: tests_run" "1" "$(kv "$T_OUT" tests_run)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
