#!/usr/bin/env bash
# test.sh - starts the Compose database, runs the unit and integration tests with Maven and prints a short summary.
#
# Usage (from week-03):  bash scripts/test.sh [--mongo]
# The tests need a REAL PostgreSQL (never H2): this script runs 'bash scripts/db-up.sh' first, then exports
#   POCKETBANK_TEST_JDBC_URL = jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test   (a fixed value)
#   PB_DB_PASSWORD           = the generated application password (environment only, never a command line)
# and nothing else: every other POCKETBANK_*, SPRING_*, SERVER_*, MANAGEMENT_* and PB_* variable is removed from the environment
# first, because Spring reads the process environment (relaxed binding) and a leftover value from .env, a start.sh experiment or
# your shell would silently change what the tests expect. An unreachable database makes the tests FAIL loudly (never skip).
#   --mongo  (UNVERIFIED, checks C-13 and C-14) also starts the MongoDB replica-set container (db-up.sh --mongo) and exports, for
#            the opt-in Mongo test class: POCKETBANK_TEST_MONGO_PASSWORD and PB_MONGO_ROOT_PASSWORD (the generated root password,
#            environment only), POCKETBANK_TEST_MONGO_URI (mongodb://pb_mongo_admin@127.0.0.1:20303/?authSource=admin&directConnection=true,
#            no password inside) and POCKETBANK_TEST_MONGO_DATABASE (pocketbank_test, so the tests never touch the application's
#            database). Without --mongo the Mongo test class is reported SKIPPED, never passed.
# The first run needs internet access so Maven can download the pinned dependencies. The exit status is Maven's. Output is also
# saved under .run/results/ (it contains no secret: passwords are only in the environment).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

WITH_MONGO="false"
case "${1:-}" in
  '') ;;
  --mongo) WITH_MONGO="true" ;;
  -h|--help) sed -n '2,17p' "$0"; exit 0 ;;
  *) sed -n '2,17p' "$0" >&2; die "unknown option: $1" ;;
esac
[ $# -le 1 ] || die "at most one option is accepted"
require_java21

if [ "$WITH_MONGO" = "true" ]; then
  bash "$PROJECT_DIR/scripts/db-up.sh" --mongo || die "the test databases could not be started (see above)"
else
  bash "$PROJECT_DIR/scripts/db-up.sh" || die "the test database could not be started (see above)"
fi
TEST_PASSWORD="$(cat "$RUN_DIR/db-app-password")"
[ -n "$TEST_PASSWORD" ] || die "empty .run/db-app-password"
MONGO_PASSWORD=""
if [ "$WITH_MONGO" = "true" ]; then
  MONGO_PASSWORD="$(cat "$RUN_DIR/mongo-root-password")"
  [ -n "$MONGO_PASSWORD" ] || die "empty .run/mongo-root-password"
fi

for _prefix in POCKETBANK_ SERVER_ SPRING_ MANAGEMENT_ PB_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done
export POCKETBANK_TEST_JDBC_URL="jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test"
export PB_DB_PASSWORD="$TEST_PASSWORD"
unset TEST_PASSWORD
if [ "$WITH_MONGO" = "true" ]; then
  export POCKETBANK_TEST_MONGO_PASSWORD="$MONGO_PASSWORD"
  export PB_MONGO_ROOT_PASSWORD="$MONGO_PASSWORD"
  export POCKETBANK_TEST_MONGO_URI="mongodb://pb_mongo_admin@127.0.0.1:20303/?authSource=admin&directConnection=true"
  export POCKETBANK_TEST_MONGO_DATABASE="pocketbank_test"
fi
unset MONGO_PASSWORD

OUT="$(result_file test)"
status=0
bash "$PROJECT_DIR/scripts/_mvn.sh" test 2>&1 | tee "$OUT" || status=$?
echo
echo "== Surefire summary (from $OUT) =="
grep -E 'Tests run:|BUILD (SUCCESS|FAILURE)|ERROR\]' "$OUT" | tail -n 15 || true
echo "maven_exit_status=$status"
exit "$status"
