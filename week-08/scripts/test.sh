#!/usr/bin/env bash
# test.sh - runs the tests of one or all CoinLedger apps with Maven and prints a short summary per app and in total.
#
# Usage (from week-08):
#   bash scripts/test.sh [eventsourced|crud|all] [--with-db] [--tests PATTERN] [--offline] [-- <maven arguments>]
#     (no app = all)  mvn -q -f apps/<name>/pom.xml test
#   bash scripts/test.sh eventsourced --tests '*PlainTest'          only the plain tests of the event-sourced app
#   bash scripts/test.sh all --tests 'EventSourcedContractTest,CrudContractTest'
#   --tests PATTERN   becomes -Dtest=PATTERN and -Dsurefire.failIfNoSpecifiedTests=false (an app may have no test that matches: it then
#                     shows tests_run=0). PATTERN may contain letters, digits and . _ * # , ! | only.
#   --with-db         hands .run/db-password to the Maven process of the eventsourced app as the environment variable CL_DB_PASSWORD
#                     (environment only, never a command line) so that the database tests (*AdapterTest, *JdbcBehaviourTest) run; they
#                     also need the database: bash scripts/db-up.sh. This option REQUIRES the database to be up and the password file
#                     to exist (otherwise exit 1 before Maven starts). WITHOUT this flag every ambient CL_DB_PASSWORD is removed, so a
#                     default run needs no database and the database-gated tests count as skipped.
#   --offline         adds Maven's -o (use only when every dependency and plugin is already in ~/.m2; by default Maven may download).
# The Maven arguments after '--' are limited to -Dname=value properties and the flags -q -B -e -o (nothing that could point Maven at
# another pom or settings file).
#
# "Offline" in the sense of this lab: no running app, no database and no network service is needed. The Spring tests start their OWN
# server on a random port, so they do not collide with ports 20801 and 20802 and a running app is not touched. Every ambient setting
# that Spring would read from the process environment (SPRING_*, SERVER_*, MANAGEMENT_*, COINLEDGER_*, CL_*) is removed first. The
# first run needs internet access for the dependencies (UNVERIFIED, C-01, C-02, C-03). Output of every app is also saved under
# .run/results/ (it contains no secret).
# Summary: before Maven starts a marker file is created; afterwards only the surefire report files NEWER than the marker
# (apps/<name>/target/surefire-reports/*.txt written by THIS run, never a stale one) are added up and printed as:
#   app=NAME tests_run=N failures=N errors=N skipped=N
#   app=NAME maven_exit_status=N
#   total tests_run=N failures=N errors=N skipped=N
# Exit status: 0 every selected app's Maven run succeeded and no test failed or errored; 1 otherwise (a failing test, a compile error,
# a Maven failure, --with-db without the database); 2 usage error (unknown argument, refused Maven argument, bad pattern).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SEL=""
PATTERN=""
OFFLINE="false"
WITH_DB="false"
EXTRA=()
while [ $# -gt 0 ]; do
  case "$1" in
    --tests)
      if [ "$#" -lt 2 ] || [ "${2#--}" != "$2" ]; then echo "--tests needs a pattern" >&2; exit 2; fi
      PATTERN="$2"; shift 2 ;;
    --offline) OFFLINE="true"; shift ;;
    --with-db) WITH_DB="true"; shift ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    --) shift; if [ $# -gt 0 ]; then EXTRA=("$@"); fi; break ;;
    eventsourced|crud|all)
      [ -z "$SEL" ] || { usage_of "$0" >&2; echo "only one app selector is accepted" >&2; exit 2; }
      SEL="$1"; shift ;;
    *) usage_of "$0" >&2; echo "unknown argument: $1" >&2; exit 2 ;;
  esac
done
[ -n "$SEL" ] || SEL="all"

if [ -n "$PATTERN" ]; then
  printf '%s' "$PATTERN" | grep -Eq '^[A-Za-z0-9_.*#,!|]{1,200}$' || { echo "refused test pattern (letters, digits and . _ * # , ! | only): $PATTERN" >&2; exit 2; }
fi

# Maven arguments: only -Dname=value (letters, digits and . _ - * # , ! | in the value) or one of -q -B -e -o.
HAS_TEST_FILTER="false"
if [ -n "$PATTERN" ]; then HAS_TEST_FILTER="true"; fi
if [ "${#EXTRA[@]}" -gt 0 ]; then
  for arg in "${EXTRA[@]}"; do
    case "$arg" in
      -q|-B|-e|-o) ;;
      -D*)
        printf '%s' "$arg" | grep -Eq '^-D[A-Za-z][A-Za-z0-9_.-]*(=[A-Za-z0-9_.*#,!|-]*)?$' || { echo "refused Maven argument: $arg" >&2; exit 2; }
        case "$arg" in -Dtest=*|-Dtest) HAS_TEST_FILTER="true" ;; esac
        ;;
      *) echo "refused Maven argument (only -Dname=value, -q, -B, -e, -o are accepted): $arg" >&2; exit 2 ;;
    esac
  done
fi

require_java21
need_cmd mvn

# Ambient settings that would change what the tests expect (this also removes an ambient CL_DB_PASSWORD and CL_DB_ADMIN_PASSWORD).
for _prefix in SPRING_ SERVER_ MANAGEMENT_ COINLEDGER_ CL_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done

# The password is read into an UNEXPORTED variable and exported only inside the one subshell that runs Maven below.
DB_PW=""
if [ "$WITH_DB" = "true" ]; then
  [ -s "$DB_PASSWORD_FILE" ] || die "--with-db needs .run/db-password: start the database first with: bash scripts/db-up.sh"
  port_in_use "$DB_PORT" || die "--with-db needs the database on 127.0.0.1:$DB_PORT: bash scripts/db-up.sh"
  DB_PW="$(cat "$DB_PASSWORD_FILE")"
  printf '%s' "$DB_PW" | grep -Eq '^[A-Za-z0-9._-]{16,128}$' || die ".run/db-password has an unexpected format (letters, digits, dot, underscore, dash; 16..128 characters)"
fi
export -n DB_PW

mkdir -p "$RUN_DIR/results"
chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
MARKER="$RUN_DIR/results/.test-marker"
touch "$MARKER"
# one second of margin for file systems with a coarse time stamp: every report of this run is written well after the marker
sleep 1

# sum_reports <reports dir>: prints "run failures errors skipped" added up over the *.txt reports newer than the marker.
sum_reports() {
  local dir="$1" reports f
  reports=""
  if [ -d "$dir" ]; then
    reports="$(find "$dir" -name '*.txt' -type f -newer "$MARKER" 2>/dev/null || true)"
  fi
  if [ -z "$reports" ]; then
    echo "0 0 0 0"
    return 0
  fi
  { printf '%s\n' "$reports" | while IFS= read -r f; do grep -h '^Tests run:' "$f" || true; done; } | awk '
    { for (i = 1; i <= NF; i++) {
        if ($i == "run:") r += $(i + 1) + 0
        if ($i == "Failures:") f += $(i + 1) + 0
        if ($i == "Errors:") e += $(i + 1) + 0
        if ($i == "Skipped:") s += $(i + 1) + 0 } }
    END { printf "%d %d %d %d\n", r, f, e, s }'
}

TOTAL_R=0; TOTAL_F=0; TOTAL_E=0; TOTAL_S=0
OVERALL=0
SELECTED="$(apps_of "$SEL")"
for a in $SELECTED; do
  dir="$(app_dir_of "$a")"
  pom="$PROJECT_DIR/$dir/pom.xml"
  [ -f "$pom" ] || die "missing $pom"
  OUT="$(result_file "test-$a")"
  MVN_ARGS=(-q -f "$pom" test)
  if [ "$OFFLINE" = "true" ]; then MVN_ARGS+=(-o); fi
  if [ -n "$PATTERN" ]; then MVN_ARGS+=("-Dtest=$PATTERN"); fi
  if [ "${#EXTRA[@]}" -gt 0 ]; then MVN_ARGS+=("${EXTRA[@]}"); fi
  if [ "$HAS_TEST_FILTER" = "true" ]; then MVN_ARGS+=("-Dsurefire.failIfNoSpecifiedTests=false"); fi
  log "$a: mvn ${MVN_ARGS[*]}"
  status=0
  (
    cd "$PROJECT_DIR"
    # only the event-sourced app has database-gated tests; the crud app never receives the password
    if [ "$WITH_DB" = "true" ] && [ "$a" = "eventsourced" ]; then
      export CL_DB_PASSWORD="$DB_PW"
    fi
    exec mvn "${MVN_ARGS[@]}"
  ) 2>&1 | tee "$OUT" || status=$?

  echo "== $a: surefire summary (reports newer than the start of this run; quiet mode prints only failures above) =="
  counts="$(sum_reports "$PROJECT_DIR/$dir/target/surefire-reports")"
  set -- $counts
  r="$1"; f="$2"; e="$3"; s="$4"
  if [ "$r" -eq 0 ] && [ "$status" -eq 0 ]; then
    echo "note: no surefire report files from this run were found for $a (no test matched?)"
  fi
  echo "app=$a tests_run=$r failures=$f errors=$e skipped=$s"
  echo "app=$a maven_exit_status=$status"
  TOTAL_R=$((TOTAL_R + r)); TOTAL_F=$((TOTAL_F + f)); TOTAL_E=$((TOTAL_E + e)); TOTAL_S=$((TOTAL_S + s))
  if [ "$status" -ne 0 ] || [ "$f" -ne 0 ] || [ "$e" -ne 0 ]; then OVERALL=1; fi
done
rm -f "$MARKER"
DB_PW=""

echo "total tests_run=$TOTAL_R failures=$TOTAL_F errors=$TOTAL_E skipped=$TOTAL_S"
exit "$OVERALL"
