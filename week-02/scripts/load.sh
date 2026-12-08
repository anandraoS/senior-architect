#!/usr/bin/env bash
# load.sh - thin wrapper over the bounded Java load generator (loopback targets only); saves the output under .run/results/.
#
# Usage (from week-02):
#   bash scripts/load.sh [--name NAME] -- <LoadGenerator arguments>
#   bash scripts/load.sh [--name NAME] <LoadGenerator arguments>      (the '--' is optional when the first argument is a tool option)
# Examples:
#   bash scripts/load.sh --name reads -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 50 --duration 15 --warmup 2
#   bash scripts/load.sh --name open  -- --base http://127.0.0.1:20201 --path /products/PHONE-001 --rate 50 --duration 15
# NAME (letters, digits, _ and -; default "load") only names the result file .run/results/load-NAME-<timestamp>.txt.
# LoadGenerator options: --base URL --path /p [--method GET|POST|PUT] [--header Name=Value]... [--body T] [--content-type T]
#   [--token-env NAME] [--users 1..200 | --rate 1..2000 [--max-inflight 1..1024]] [--duration 1..120] [--warmup 0..60]
#   [--requests 1..1000000] [--timeout-ms 100..60000] [--label T] [--expect-statuses 200,503]
# The output (key=value lines) is printed AND saved; the exit status is the tool's. Never run more than 200 users locally.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21

NAME="load"
if [ "${1:-}" = "--name" ]; then
  [ $# -ge 2 ] || die "--name needs a value"
  NAME="$2"
  shift 2
fi
case "$NAME" in
  ''|*[!A-Za-z0-9_-]*) die "--name may only contain letters, digits, _ and -" ;;
esac
if [ "${1:-}" = "--" ]; then shift; fi
if [ $# -eq 0 ]; then
  sed -n '2,14p' "$0" >&2
  die "no LoadGenerator arguments given"
fi

OUT="$(result_file "load-$NAME")"
status=0
run_load "$@" 2>&1 | tee "$OUT" || status=$?
echo "load_result_file=${OUT#"$PROJECT_DIR"/}"
exit "$status"
