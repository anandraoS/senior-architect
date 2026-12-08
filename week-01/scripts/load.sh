#!/usr/bin/env bash
# Thin wrapper over the bounded Java load generator (loopback targets only).
#
# Usage (from week-01):
#   bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=the+garden' --users 4 --duration 15
#   bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden' --mode open --rate 50 --duration 15
#   bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=s{n}' --users 8 --requests 3000
# Placeholders: {n} = request sequence number, {c} = customer id 1..100. Run with --help for the full option list.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21
if [ $# -eq 0 ] || [ "${1:-}" = "-h" ] || [ "${1:-}" = "--help" ]; then
  sed -n '2,9p' "$0"
  echo "Options: --url URL [--mode closed|open] [--users 1..64] [--rate 1..2000] [--duration 1..300] [--warmup 0..60]"
  echo "         [--requests 1..1000000 (closed only)] [--timeout-ms 100..60000] [--max-inflight 1..1024]"
  exit 0
fi
run_load "$@"
