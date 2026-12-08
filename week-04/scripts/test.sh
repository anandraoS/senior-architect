#!/usr/bin/env bash
# test.sh - runs the unit and integration tests with Maven and prints a short summary.
#
# Usage (from week-04):
#   bash scripts/test.sh                       mvn -q test         (all modules)
#   bash scripts/test.sh --module NAME         mvn -q -pl backend/NAME -am test
#       NAME is one of: core, grpc-contract, tracking-mvc, tracking-reactive, courier-sim, lab-tools
#
# The Spring tests (tracking-mvc, tracking-reactive) start their OWN servers on ephemeral ports (server.port=0, gRPC and TLS port 0) with
# a fake courier on an ephemeral port, so they need NO running lab and do not collide with ports 20401-20405. A lab that is running does
# not matter for them.
# Every ambient setting that Spring would read from the process environment (PARCELPATH_*, SPRING_*, SERVER_*, MANAGEMENT_*, PB_*)
# is removed first: a leftover value from .env, a start.sh experiment or your shell would silently change what the
# tests expect. The first run needs internet access so Maven can download the pinned dependencies. Output is also saved under
# .run/results/ (it contains no secret). The exit status is Maven's. Tests only prove what they assert; see docs/17-VERIFICATION.md.
# Exit status: 0 all tests passed; non-zero Maven's status; 1 usage error.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

MODULE=""
while [ $# -gt 0 ]; do
  case "$1" in
    --module) need_val "$@"; MODULE="$2"; shift 2 ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done
case "$MODULE" in
  ''|core|grpc-contract|tracking-mvc|tracking-reactive|courier-sim|lab-tools) ;;
  *) die "--module must be one of: core, grpc-contract, tracking-mvc, tracking-reactive, courier-sim, lab-tools" ;;
esac

require_java21
need_cmd mvn

for _prefix in PARCELPATH_ SPRING_ SERVER_ MANAGEMENT_ PB_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done

log "note: the Spring tests start their own servers on ephemeral ports and need no running lab (a running lab is not touched)"
OUT="$(result_file test)"
status=0
if [ -n "$MODULE" ]; then
  log "running: mvn -q -pl backend/$MODULE -am test"
  ( cd "$PROJECT_DIR" && mvn -q -pl "backend/$MODULE" -am test ) 2>&1 | tee "$OUT" || status=$?
else
  log "running: mvn -q test   (all modules)"
  ( cd "$PROJECT_DIR" && mvn -q test ) 2>&1 | tee "$OUT" || status=$?
fi

echo
echo "== Surefire summary (module reports under backend/*/target/surefire-reports; quiet mode prints only failures above) =="
REPORTS="$(find "$PROJECT_DIR/backend" -path '*/target/surefire-reports/*.txt' -type f 2>/dev/null || true)"
if [ -n "$MODULE" ]; then
  REPORTS="$(printf '%s\n' "$REPORTS" | grep -F "/backend/$MODULE/" || true)"
fi
if [ -n "$REPORTS" ]; then
  printf '%s\n' "$REPORTS" | while IFS= read -r f; do grep -h '^Tests run:' "$f" || true; done | awk '
    { for (i = 1; i <= NF; i++) {
        if ($i == "run:") r += $(i + 1) + 0
        if ($i == "Failures:") f += $(i + 1) + 0
        if ($i == "Errors:") e += $(i + 1) + 0
        if ($i == "Skipped:") s += $(i + 1) + 0 } }
    END { printf "tests_run=%d failures=%d errors=%d skipped=%d\n", r, f, e, s }'
else
  echo "no surefire report files found"
fi
echo "maven_exit_status=$status"
exit "$status"
