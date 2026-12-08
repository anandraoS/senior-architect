#!/usr/bin/env bash
# test.sh - runs the unit and integration tests with Maven and prints a short summary.
#
# Usage (from week-05):
#   bash scripts/test.sh                  mvn -q test                 (every test class)
#   bash scripts/test.sh --class NAME     mvn -q test -Dtest=NAME -Dsurefire.failIfNoSpecifiedTests=false
#       NAME is a surefire -Dtest pattern: a simple class name (ArchitectureRulesTest), a comma list, or Class#method
#
# The Spring tests start their OWN server on a random port (RANDOM_PORT) with random secrets, so they need NO running lab and do not
# collide with port 20501. A running application is not touched.
# Every ambient setting that Spring would read from the process environment (PAYPLAY_*, SPRING_*, SERVER_*, MANAGEMENT_*) is removed
# first: a leftover value from .env, a start.sh experiment or your shell would silently change what the tests expect. The first run
# needs internet access so Maven can download the pinned dependencies. Output is also saved under .run/results/ (it contains no
# secret).
# Summary: before Maven starts a marker file is created; afterwards only the surefire report files NEWER than the marker
# (target/surefire-reports/*.txt written by THIS run, never a stale one) are added up and printed as one line:
#   tests_run=N failures=N errors=N skipped=N
# followed by maven_exit_status=N. The exit status is Maven's. Tests only prove what they assert; see docs/17-VERIFICATION.md.
# Exit status: 0 all tests passed; non-zero Maven's status; 1 usage error.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

CLASS=""
while [ $# -gt 0 ]; do
  case "$1" in
    --class) need_val "$@"; CLASS="$2"; shift 2 ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done
if [ -n "$CLASS" ]; then
  case "$CLASS" in
    -*|*[!A-Za-z0-9_.*#,]*) die "--class must be a class name pattern made of letters, digits, '_', '.', '*', '#' and ',' (got: $CLASS)" ;;
  esac
fi

require_java21
need_cmd mvn

for _prefix in PAYPLAY_ SPRING_ SERVER_ MANAGEMENT_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done

mkdir -p "$RUN_DIR/results"
chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
OUT="$(result_file test)"
MARKER="$RUN_DIR/results/.test-marker"
touch "$MARKER"
# one second of margin for file systems with a coarse time stamp: every report of this run is written well after the marker
sleep 1

log "note: the Spring tests start their own server on a random port and need no running lab (a running application is not touched)"
status=0
if [ -n "$CLASS" ]; then
  log "running: mvn -q test -Dtest=$CLASS -Dsurefire.failIfNoSpecifiedTests=false"
  ( cd "$PROJECT_DIR" && mvn -q test "-Dtest=$CLASS" -Dsurefire.failIfNoSpecifiedTests=false ) 2>&1 | tee "$OUT" || status=$?
else
  log "running: mvn -q test"
  ( cd "$PROJECT_DIR" && mvn -q test ) 2>&1 | tee "$OUT" || status=$?
fi

echo
echo "== Surefire summary (reports newer than the start of this run in target/surefire-reports; quiet mode prints only failures above) =="
REPORTS=""
if [ -d "$PROJECT_DIR/target/surefire-reports" ]; then
  REPORTS="$(find "$PROJECT_DIR/target/surefire-reports" -name '*.txt' -type f -newer "$MARKER" 2>/dev/null || true)"
fi
if [ -z "$REPORTS" ]; then
  echo "no surefire report files from this run were found (compilation error, or no test matched)"
fi
{ if [ -n "$REPORTS" ]; then printf '%s\n' "$REPORTS" | while IFS= read -r f; do grep -h '^Tests run:' "$f" || true; done; fi; } | awk '
  { for (i = 1; i <= NF; i++) {
      if ($i == "run:") r += $(i + 1) + 0
      if ($i == "Failures:") f += $(i + 1) + 0
      if ($i == "Errors:") e += $(i + 1) + 0
      if ($i == "Skipped:") s += $(i + 1) + 0 } }
  END { printf "tests_run=%d failures=%d errors=%d skipped=%d\n", r, f, e, s }'
rm -f "$MARKER"
echo "maven_exit_status=$status"
exit "$status"
