#!/usr/bin/env bash
# test.sh - starts the Compose database, runs the unit and integration tests with Maven and prints a short summary.
#
# Usage (from week-02):  bash scripts/test.sh
# The tests need a REAL PostgreSQL (never H2): this script runs 'bash scripts/db-up.sh' first, then exports
#   PHONERUSH_TEST_JDBC_URL = jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush_test   (a fixed value)
#   PHONERUSH_DB_PASSWORD   = the generated application password (environment only, never a command line)
# and nothing else: every other PHONERUSH_* variable, and every SERVER_* and SPRING_* variable, is removed from the environment
# first, because Spring reads the process environment (relaxed binding) and a leftover value from .env, a start.sh experiment or
# your shell would silently change what the tests expect. An unreachable database makes the tests FAIL loudly (never skip).
# The first run needs internet access so Maven can download the pinned dependencies. The exit status is Maven's. Output is also
# saved under .run/results/ (it contains no secret: the password is only in the environment).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21

bash "$PROJECT_DIR/scripts/db-up.sh" || die "the test database could not be started (see above)"
TEST_PASSWORD="$(cat "$RUN_DIR/db-app-password")"
[ -n "$TEST_PASSWORD" ] || die "empty .run/db-app-password"

for _prefix in PHONERUSH_ SERVER_ SPRING_; do
  for _v in $(compgen -v "$_prefix" || true); do unset "$_v"; done
done
export PHONERUSH_TEST_JDBC_URL="jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush_test"
export PHONERUSH_DB_PASSWORD="$TEST_PASSWORD"
unset TEST_PASSWORD

OUT="$(result_file test)"
status=0
bash "$PROJECT_DIR/scripts/_mvn.sh" test 2>&1 | tee "$OUT" || status=$?
echo
echo "== Surefire summary (from $OUT) =="
grep -E 'Tests run:|BUILD (SUCCESS|FAILURE)|ERROR\]' "$OUT" | tail -n 15 || true
echo "maven_exit_status=$status"
exit "$status"
