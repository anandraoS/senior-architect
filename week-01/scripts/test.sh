#!/usr/bin/env bash
# test.sh - runs the unit and integration tests with Maven and prints a short summary.
#
# Usage (from week-01):  bash scripts/test.sh
# The first run needs internet access so Maven can download the pinned dependencies (offline afterwards, see
# docs/02-SETUP.md). The tests start their own Spring contexts on random loopback ports; no running app is needed.
# The exit status is Maven's. Output is also saved under .run/results/.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21

# The tests assume the shipped defaults. Spring reads the process environment (relaxed binding), so any BOOKNEST_*
# value loaded from .env or exported by the caller would change expected outcomes (for example the 503 admin test).
for _v in $(compgen -v BOOKNEST_ || true); do unset "$_v"; done

OUT="$(result_file test)"
status=0
bash "$PROJECT_DIR/scripts/_mvn.sh" test 2>&1 | tee "$OUT" || status=$?
echo
echo "== Surefire summary (from $OUT) =="
grep -E 'Tests run:|BUILD (SUCCESS|FAILURE)|ERROR\]' "$OUT" | tail -n 15 || true
echo "maven_exit_status=$status"
exit "$status"
