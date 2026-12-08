#!/usr/bin/env bash
# lookup-bench.sh - ArrayList scan vs HashMap get vs ArrayList index on the synthetic books.
#
# Usage (from week-01):  bash scripts/lookup-bench.sh [--size 10000] [--lookups 2000] [--rounds 5]
# Arguments are passed straight to com.senior.booknest.lab.LookupBenchmark. Results are INDICATIVE only (hand-written
# timing harness, not JMH; see docs/18 and ADR-009).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21
ensure_classes
cd "$PROJECT_DIR"
exec java -cp target/classes com.senior.booknest.lab.LookupBenchmark "$@"
