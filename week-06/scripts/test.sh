#!/usr/bin/env bash
# test.sh - runs the tests of one or all variants with Maven and prints a short summary per variant and in total.
#
# Usage (from week-06):
#   bash scripts/test.sh [layered|clean|hexagonal|onion|all] [--with-db] [-- <maven arguments>]
#     (no variant = all)  mvn -q -f variants/V/pom.xml test
#   bash scripts/test.sh clean -- -Dtest='*PlainTest'                 only the plain inner-ring tests of clean
#   bash scripts/test.sh all -- -Dtest='Architecture*Test'            only the architecture tests of every variant
#   --with-db   hands .run/db-password to Maven as the environment variable PB_DB_PASSWORD (environment only, never a command line)
#               so that the database tests run (they also need the database: bash scripts/db-up.sh). WITHOUT this flag every
#               ambient PB_DB_PASSWORD is removed, so a default run is offline and the skipped counts are reproducible.
# The Maven arguments after '--' are limited to -Dname=value properties and the flags -q -B -e -o (nothing that could point Maven at
# another pom or settings file). When -Dtest is used, -Dsurefire.failIfNoSpecifiedTests=false is added (a variant may have no test
# that matches); a run where nothing matched shows as tests_run=0.
#
# The Spring tests start their OWN server on a random port with the memory adapter, so they need no running variant and do not collide
# with ports 20601..20604; a running variant is not touched. Every ambient setting that Spring would read from the process environment
# (SPRING_*, SERVER_*, MANAGEMENT_*, POCKETBANK_*) is removed first. The first run needs internet access (UNVERIFIED, C-01, C-02, C-03).
# Output of every variant is also saved under .run/results/ (it contains no secret).
# Summary: before Maven starts a marker file is created; afterwards only the surefire report files NEWER than the marker
# (variants/V/target/surefire-reports/*.txt written by THIS run, never a stale one) are added up and printed as:
#   variant=V tests_run=N failures=N errors=N skipped=N
#   variant=V maven_exit_status=N
#   total tests_run=N failures=N errors=N skipped=N
# Exit status: 0 every selected variant's Maven run succeeded and no test failed or errored; 1 otherwise; 2 usage error.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SEL=""
WITH_DB="false"
EXTRA=()
while [ $# -gt 0 ]; do
  case "$1" in
    --with-db) WITH_DB="true"; shift ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    --) shift; EXTRA=("$@"); break ;;
    layered|clean|hexagonal|onion|all)
      [ -z "$SEL" ] || { usage_of "$0" >&2; echo "only one variant selector is accepted" >&2; exit 2; }
      SEL="$1"; shift ;;
    *) usage_of "$0" >&2; echo "unknown argument: $1" >&2; exit 2 ;;
  esac
done
[ -n "$SEL" ] || SEL="all"

# Maven arguments: only -Dname=value (letters, digits and . _ - * # , ! | in the value) or one of -q -B -e -o.
HAS_TEST_FILTER="false"
if [ "${#EXTRA[@]}" -gt 0 ]; then
  for a in "${EXTRA[@]}"; do
    case "$a" in
      -q|-B|-e|-o) ;;
      -D*)
        printf '%s' "$a" | grep -Eq '^-D[A-Za-z][A-Za-z0-9_.-]*(=[A-Za-z0-9_.*#,!|-]*)?$' || { echo "refused Maven argument: $a" >&2; exit 2; }
        case "$a" in -Dtest=*|-Dtest) HAS_TEST_FILTER="true" ;; esac
        ;;
      *) echo "refused Maven argument (only -Dname=value, -q, -B, -e, -o are accepted): $a" >&2; exit 2 ;;
    esac
  done
fi

require_java21
need_cmd mvn

# Ambient settings that would change what the tests expect.
for _prefix in SPRING_ SERVER_ MANAGEMENT_ POCKETBANK_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done
unset PB_DB_PASSWORD PB_DB_ADMIN_PASSWORD 2>/dev/null || true
if [ "$WITH_DB" = "true" ]; then
  [ -s "$DB_PASSWORD_FILE" ] || die "--with-db needs .run/db-password: start the database first with: bash scripts/db-up.sh"
  port_in_use "$DB_PORT" || die "--with-db needs the database on 127.0.0.1:$DB_PORT: bash scripts/db-up.sh"
  PB_DB_PASSWORD="$(cat "$DB_PASSWORD_FILE")"
  export PB_DB_PASSWORD
fi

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
SELECTED="$(variants_of "$SEL")"
for v in $SELECTED; do
  pom="$PROJECT_DIR/variants/$v/pom.xml"
  [ -f "$pom" ] || die "missing $pom"
  OUT="$(result_file "test-$v")"
  MVN_ARGS=(-q -f "$pom" test)
  if [ "${#EXTRA[@]}" -gt 0 ]; then MVN_ARGS+=("${EXTRA[@]}"); fi
  if [ "$HAS_TEST_FILTER" = "true" ]; then MVN_ARGS+=("-Dsurefire.failIfNoSpecifiedTests=false"); fi
  log "$v: mvn ${MVN_ARGS[*]}"
  status=0
  ( cd "$PROJECT_DIR" && mvn "${MVN_ARGS[@]}" ) 2>&1 | tee "$OUT" || status=$?

  echo "== $v: surefire summary (reports newer than the start of this run; quiet mode prints only failures above) =="
  counts="$(sum_reports "$PROJECT_DIR/variants/$v/target/surefire-reports")"
  set -- $counts
  r="$1"; f="$2"; e="$3"; s="$4"
  if [ "$r" -eq 0 ] && [ "$status" -eq 0 ]; then
    echo "note: no surefire report files from this run were found for $v (no test matched?)"
  fi
  echo "variant=$v tests_run=$r failures=$f errors=$e skipped=$s"
  echo "variant=$v maven_exit_status=$status"
  TOTAL_R=$((TOTAL_R + r)); TOTAL_F=$((TOTAL_F + f)); TOTAL_E=$((TOTAL_E + e)); TOTAL_S=$((TOTAL_S + s))
  if [ "$status" -ne 0 ] || [ "$f" -ne 0 ] || [ "$e" -ne 0 ]; then OVERALL=1; fi
done
rm -f "$MARKER"

echo "total tests_run=$TOTAL_R failures=$TOTAL_F errors=$TOTAL_E skipped=$TOTAL_S"
exit "$OVERALL"
