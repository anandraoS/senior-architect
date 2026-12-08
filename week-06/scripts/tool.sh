#!/usr/bin/env bash
# tool.sh - runs the Compare tool (tools/Compare.java) with the arguments you give:
#   java tools/Compare.java ARGS      (JDK 21 only, single-file source program: no build step)
#
# Usage (from week-06):  bash scripts/tool.sh --variants variants [--format flat|table]
# Examples:
#   bash scripts/tool.sh --variants variants
#   bash scripts/tool.sh --variants variants --format table
# The working directory of the tool is the project root, so '--variants variants' works from anywhere. Standard output is the tool's
# output; the tool never writes files. For the default invocation use: bash scripts/compare.sh
# Exit status: the tool's (0 ran, 2 usage error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac

run_tool "$@"
