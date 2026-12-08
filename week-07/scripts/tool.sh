#!/usr/bin/env bash
# tool.sh - runs the Coupling tool (tools/Coupling.java) with the arguments you give:
#   java tools/Coupling.java ARGS      (JDK 21 only, single-file source program: no build step)
#
# Usage (from week-07):  bash scripts/tool.sh --app NAME=PATH:STYLE [--app ...] [--format flat|table]
# Examples:
#   bash scripts/tool.sh --app modular=apps/modular:package
#   bash scripts/tool.sh --app modular=apps/modular:package --app baseline=apps/baseline:name --format table
# PATH is an app directory relative to the project root; STYLE is 'package' or 'name'. The working directory of the tool is the project
# root, so the relative paths work from anywhere. Standard output is the tool's output; the tool never writes files. For the default
# invocation use: bash scripts/compare.sh
# Exit status: the tool's (0 ran, 1 an unreadable source file, 2 usage error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac

run_tool "$@"
